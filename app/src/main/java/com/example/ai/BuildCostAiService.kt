package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Log
import com.example.model.BlueprintAnalysisResult
import com.example.model.ExtractedRoom
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.min

private const val TAG = "BuildCostAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class BuildCostAiService {

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief architectural summary of what is visible in the drawing"),
            "detectedFloorAreaSqFt" to Schema.double(description = "Total floor area in sq ft ONLY if explicitly readable or directly computable from labeled dimensions, otherwise null", nullable = true),
            "wallLengthFt" to Schema.double(description = "Approximate total visible wall length in feet if readable, otherwise null", nullable = true),
            "doorCount" to Schema.integer(description = "Number of visible door swings/openings, otherwise null", nullable = true),
            "windowCount" to Schema.integer(description = "Number of visible windows, otherwise null", nullable = true),
            "floorCount" to Schema.integer(description = "Number of floors shown in the plan, otherwise null", nullable = true),
            "drawingScale" to Schema.string(description = "Exact scale text printed on drawing, or 'Not provided / Unreadable'"),
            "rooms" to Schema.array(
                description = "List of rooms visibly labeled in the blueprint",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Room label e.g. Living Room, Bedroom 1"),
                        "dimensionsText" to Schema.string(description = "Exact visible dimension text e.g. 14'-0\" x 17'-0\" or 'Not labeled'"),
                        "areaSqFt" to Schema.double(description = "Computed area in sq ft ONLY if both length and width are visibly legible, otherwise null", nullable = true),
                        "uncertaintyNote" to Schema.string(description = "Any blurriness, missing dimension, or ambiguity note")
                    ),
                    optionalProperties = listOf("areaSqFt", "uncertaintyNote")
                )
            ),
            "unreadableItems" to Schema.array(
                items = Schema.string(),
                description = "Specific dimensions, structural depths, wall thicknesses, or labels that are unreadable or absent"
            ),
            "clarificationQuestions" to Schema.array(
                items = Schema.string(),
                description = "Questions to ask the homeowner/contractor (e.g., confirm drawing scale, ceiling height, wall thickness)"
            )
        ),
        optionalProperties = listOf("detectedFloorAreaSqFt", "wallLengthFt", "doorCount", "windowCount", "floorCount")
    )

    private val blueprintSystemInstruction = content {
        text(
            """
            You are BuildCost AI's Architectural Drawing & Quantity Extraction Assistant.
            STRICT ENGINEERING INTEGRITY RULES:
            1. NEVER invent or fabricate dimensions that are not visibly printed on the blueprint.
            2. If a room has no readable dimensions, set dimensionsText to "Not labeled" and areaSqFt to null.
            3. Explicitly list unreadable text, missing scale, unknown foundation depth, or missing wall thickness in unreadableItems.
            4. Ask practical confirmation questions in clarificationQuestions whenever scale or dimensions are missing.
            5. Never claim engineering-grade structural accuracy without licensed civil engineer verification.
            """.trimIndent()
        )
    }

    private val expertSystemInstruction = content {
        text(
            """
            You are BuildCost AI — a helpful, transparent Construction Cost Expert assisting Indian homeowners, small contractors, and civil engineering students.
            GUIDELINES:
            1. Explain construction concepts (M20 vs M25 concrete, BOQ line items, cement/steel thumb rules, quotation red flags, cost optimization) in clear, non-technical language using Indian conventions (₹, sq ft, bags, MT, brass).
            2. Ground your explanations in the active project context provided in the prompt when available.
            3. Show clear assumptions and remind users that final quantities must be verified using BuildCost AI's deterministic calculators.
            4. SAFETY RULE: Never present AI-generated structural designs, reinforcement bar schedules, footing depths, or load-bearing specifications as engineer-approved advice. Always recommend verification by a licensed structural engineer for safety-critical work.
            5. Keep answers structured, concise, and easy to scan on a mobile screen using bullet points.
            """.trimIndent()
        )
    }

    private fun createBlueprintModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = blueprintSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = blueprintSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = expertSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryBlueprintModel by lazy {
        createBlueprintModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackBlueprintModel by lazy {
        createBlueprintModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Decodes a user-selected image OR renders page 1 of a PDF blueprint into a scaled Bitmap (< 1600px max edge)
     * so inline payloads remain well below the 20MB Firebase AI Logic limit.
     */
    suspend fun loadBlueprintBitmap(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val isPdf = mime.contains("pdf") || uri.toString().lowercase().endsWith(".pdf")

        val rawBitmap = if (isPdf) {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalArgumentException("Could not open selected PDF file.")
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount == 0) throw IllegalArgumentException("Selected PDF has no pages.")
                    renderer.openPage(0).use { page ->
                        val scale = min(1600f / page.width.coerceAtLeast(1), 1600f / page.height.coerceAtLeast(1)).coerceIn(0.5f, 2.0f)
                        val width = (page.width * scale).toInt().coerceAtLeast(400)
                        val height = (page.height * scale).toInt().coerceAtLeast(400)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalArgumentException("Could not read selected blueprint image.")
        }

        scaleBitmapSafely(rawBitmap, 1536)
    }

    fun scaleBitmapSafely(bitmap: Bitmap, maxDim: Int = 1536): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    suspend fun analyzeBlueprintBitmap(bitmap: Bitmap): BlueprintAnalysisResult {
        val scaled = scaleBitmapSafely(bitmap, 1400)
        val prompt = content {
            image(scaled)
            text(
                "Analyze this construction floor plan / architectural drawing. Extract only visibly readable room labels, dimensions, floor area, wall lengths, door/window counts, number of floors, and drawing scale. Explicitly list any missing or unreadable measurements and ask clarification questions."
            )
        }

        val jsonString = runWithFallback(
            primary = primaryBlueprintModel,
            fallback = fallbackBlueprintModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty blueprint analysis response.")
        }

        return parseBlueprintJson(jsonString)
    }

    private fun parseBlueprintJson(jsonString: String): BlueprintAnalysisResult {
        val json = JSONObject(jsonString)
        val roomsArr = json.optJSONArray("rooms")
        val rooms = mutableListOf<ExtractedRoom>()
        if (roomsArr != null) {
            for (i in 0 until roomsArr.length()) {
                val obj = roomsArr.optJSONObject(i) ?: continue
                val area = if (obj.isNull("areaSqFt")) null else obj.optDouble("areaSqFt").takeIf { !it.isNaN() && it > 0.0 }
                rooms.add(
                    ExtractedRoom(
                        name = obj.optString("name", "Room ${i + 1}"),
                        dimensionsText = obj.optString("dimensionsText", "Not labeled"),
                        areaSqFt = area,
                        aiDetected = true,
                        userConfirmed = false,
                        uncertaintyNote = obj.optString("uncertaintyNote", "")
                    )
                )
            }
        }

        val unreadable = mutableListOf<String>()
        val unreadableArr = json.optJSONArray("unreadableItems")
        if (unreadableArr != null) {
            for (i in 0 until unreadableArr.length()) {
                unreadableArr.optString(i).takeIf { it.isNotBlank() }?.let { unreadable.add(it) }
            }
        }

        val questions = mutableListOf<String>()
        val qArr = json.optJSONArray("clarificationQuestions")
        if (qArr != null) {
            for (i in 0 until qArr.length()) {
                qArr.optString(i).takeIf { it.isNotBlank() }?.let { questions.add(it) }
            }
        }

        return BlueprintAnalysisResult(
            summary = json.optString("summary", "Drawing analyzed. Review extracted rooms and confirm dimensions."),
            detectedFloorAreaSqFt = if (json.isNull("detectedFloorAreaSqFt")) null else json.optDouble("detectedFloorAreaSqFt").takeIf { !it.isNaN() && it > 0.0 },
            wallLengthFt = if (json.isNull("wallLengthFt")) null else json.optDouble("wallLengthFt").takeIf { !it.isNaN() && it > 0.0 },
            doorCount = if (json.isNull("doorCount")) null else json.optInt("doorCount"),
            windowCount = if (json.isNull("windowCount")) null else json.optInt("windowCount"),
            floorCount = if (json.isNull("floorCount")) null else json.optInt("floorCount"),
            drawingScale = json.optString("drawingScale", "Not provided / Unreadable"),
            rooms = rooms,
            unreadableItems = unreadable,
            clarificationQuestions = questions,
            sampleAnalysis = false
        )
    }

    suspend fun streamExpertReply(
        history: List<Content>,
        userQuestion: String,
        projectContextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val groundedPrompt = if (projectContextSummary.isNotBlank()) {
            """
            [ACTIVE PROJECT CONTEXT — USE FOR GROUNDING]
            $projectContextSummary

            [USER QUESTION]
            $userQuestion
            """.trimIndent()
        } else {
            userQuestion
        }

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(groundedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            val result = accumulated.toString()
            if (result.isBlank()) {
                throw IllegalStateException("AI Construction Expert returned an empty response.")
            }
            result
        }
    }

    /** Clearly labelled illustrative sample blueprint extraction for the Demo Residential House */
    fun sampleDemoBlueprintAnalysis(): BlueprintAnalysisResult = BlueprintAnalysisResult(
        summary = "Illustrative Sample Extraction — Single-floor 1,200 sq ft (37'-6\" × 32'-0\") Residential Floor Plan showing Living Room, Dining, Kitchen, 3 Bedrooms, 2 Bathrooms, Laundry & Front Porch.",
        detectedFloorAreaSqFt = 1200.0,
        wallLengthFt = 294.0,
        doorCount = 7,
        windowCount = 6,
        floorCount = 1,
        drawingScale = "1/4\" = 1'-0\" (Printed in title block)",
        rooms = listOf(
            ExtractedRoom("Living Room", "14'-0\" × 17'-0\"", 238.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Kitchen & Dining", "12'-0\" × 11'-0\" + Dining", 220.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Bedroom 1 (Master)", "11'-0\" × 12'-0\"", 132.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Bedroom 2", "11'-0\" × 12'-0\"", 132.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Bedroom 3 / Rear", "11'-0\" × 11'-0\"", 121.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Ensuite Bathroom", "5'-0\" × 9'-0\"", 45.0, aiDetected = true, userConfirmed = false),
            ExtractedRoom("Common Bathroom", "5'-0\" × 8'-0\" (Estimated)", null, aiDetected = true, userConfirmed = false, uncertaintyNote = "Width printed partially; verify dimension on CAD")
        ),
        unreadableItems = listOf(
            "Foundation depth & soil bearing capacity (not shown in 2D floor plan)",
            "Exterior & partition wall thickness (assumed 230mm exterior / 115mm interior)",
            "Floor-to-ceiling slab height (assumed 10 ft / 3.05 m)",
            "Common bathroom exact length label partially obstructed"
        ),
        clarificationQuestions = listOf(
            "Confirm standard ceiling height (10 ft or 10.5 ft)?",
            "Will walls use 9-inch red clay bricks or 6-inch concrete solid blocks?",
            "Confirm if the front porch area is included in the 1,200 sq ft built-up area?"
        ),
        sampleAnalysis = true
    )
}
