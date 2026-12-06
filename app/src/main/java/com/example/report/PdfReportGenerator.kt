package com.example.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.engine.ConstructionEngine
import com.example.model.BoqItemRecord
import com.example.model.BuildingType
import com.example.model.ConstructionQuality
import com.example.model.EstimateCalculationResult
import com.example.model.ProjectRecord
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595  // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    /**
     * Generates a professional multi-page A4 Construction Estimate & BOQ PDF report
     * and writes it to [outputStream].
     */
    fun writeReportToStream(
        project: ProjectRecord,
        estimate: EstimateCalculationResult,
        boqItems: List<BoqItemRecord>,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

        val navyPaint = Paint().apply { color = Color.parseColor("#0F1E3A"); style = Paint.Style.FILL }
        val orangePaint = Paint().apply { color = Color.parseColor("#F97316"); style = Paint.Style.FILL }
        val lightBgPaint = Paint().apply { color = Color.parseColor("#F4F7FB"); style = Paint.Style.FILL }
        val warmBgPaint = Paint().apply { color = Color.parseColor("#FFF7ED"); style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F1E3A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            typeface = Typeface.SANS_SERIF
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F1E3A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F1E3A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        // ==================== PAGE 1: SUMMARY & BOQ ====================
        val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page1 = document.startPage(page1Info)
        val c1: Canvas = page1.canvas

        // Header banner
        c1.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 86f, navyPaint)
        c1.drawRect(0f, 82f, PAGE_WIDTH.toFloat(), 86f, orangePaint)
        c1.drawText("BuildCost AI", MARGIN, 36f, titlePaint)
        c1.drawText("PRELIMINARY CONSTRUCTION ESTIMATE & BILL OF QUANTITIES (BOQ)", MARGIN, 54f, subtitlePaint)
        c1.drawText("Estimate Date: $dateStr", MARGIN, 70f, subtitlePaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F97316")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        c1.drawText(
            if (project.demoData) "ILLUSTRATIVE DEMO REPORT" else "PRELIMINARY ESTIMATE",
            PAGE_WIDTH - MARGIN,
            36f,
            badgePaint
        )

        var y = 108f

        // Project details box
        c1.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f, 8f, 8f, lightBgPaint)
        c1.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f, 8f, 8f, borderPaint)

        val leftX = MARGIN + 12f
        val midX = PAGE_WIDTH / 2f + 10f
        c1.drawText("Project: ${project.name.take(36)}", leftX, y + 20f, bodyBoldPaint)
        c1.drawText("Location: ${project.location.take(36)}", leftX, y + 36f, bodyPaint)
        c1.drawText("Building Type: ${BuildingType.fromName(project.buildingType).label}", leftX, y + 52f, bodyPaint)
        c1.drawText("Quality Tier: ${ConstructionQuality.fromName(project.quality).label}", leftX, y + 68f, bodyPaint)

        c1.drawText("Built-up Area: ${ConstructionEngine.formatQty(project.builtUpAreaSqFt, 0)} sq ft", midX, y + 20f, bodyBoldPaint)
        c1.drawText("Plot Area: ${ConstructionEngine.formatQty(project.plotAreaSqFt, 0)} sq ft  |  Floors: ${project.floors}", midX, y + 36f, bodyPaint)
        c1.drawText("Est. Cost / Sq Ft: ${ConstructionEngine.formatInr(estimate.costPerSqFt)}", midX, y + 52f, bodyBoldPaint)
        c1.drawText("Planned Budget: ${ConstructionEngine.formatInr(project.expectedBudget)}", midX, y + 68f, bodyPaint)

        y += 104f

        // Cost Breakdown Highlight Row
        val boqMatTotal = if (boqItems.isNotEmpty()) boqItems.sumOf { it.quantity * it.materialRate } else estimate.totalMaterialCost
        val boqLabTotal = if (boqItems.isNotEmpty()) boqItems.sumOf { it.quantity * it.labourRate } else estimate.totalLabourCost
        val boqSubtotal = boqMatTotal + boqLabTotal
        val contingencyAmt = boqSubtotal * (project.contingencyPercent / 100.0)
        val gstAmt = boqSubtotal * (project.gstPercent / 100.0)
        val grandTotal = boqSubtotal + contingencyAmt + gstAmt

        c1.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f, 8f, 8f, warmBgPaint)
        c1.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f, 8f, 8f, borderPaint)
        c1.drawText("Materials: ${ConstructionEngine.formatInr(boqMatTotal)}", leftX, y + 20f, bodyBoldPaint)
        c1.drawText("Labour: ${ConstructionEngine.formatInr(boqLabTotal)}", leftX + 175f, y + 20f, bodyBoldPaint)
        c1.drawText("Contingency (${project.contingencyPercent.toInt()}%): ${ConstructionEngine.formatInr(contingencyAmt)}", leftX, y + 36f, mutedPaint)
        if (project.gstPercent > 0.0) {
            c1.drawText("GST (${project.gstPercent.toInt()}%): ${ConstructionEngine.formatInr(gstAmt)}", leftX + 175f, y + 36f, mutedPaint)
        }
        val grandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EA580C")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        c1.drawText("Grand Total", PAGE_WIDTH - MARGIN - 12f, y + 18f, mutedPaint.apply { textAlign = Paint.Align.RIGHT })
        mutedPaint.textAlign = Paint.Align.LEFT
        c1.drawText(ConstructionEngine.formatInr(grandTotal), PAGE_WIDTH - MARGIN - 12f, y + 38f, grandPaint)

        y += 68f
        c1.drawText("1. Bill of Quantities (BOQ)", MARGIN, y, sectionPaint)
        y += 12f

        // Table Header
        c1.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, navyPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c1.drawText("#", MARGIN + 6f, y + 14f, thPaint)
        c1.drawText("Work Description", MARGIN + 24f, y + 14f, thPaint)
        c1.drawText("Qty", MARGIN + 255f, y + 14f, thPaint)
        c1.drawText("Unit", MARGIN + 305f, y + 14f, thPaint)
        c1.drawText("Mat Rate", MARGIN + 350f, y + 14f, thPaint)
        c1.drawText("Lab Rate", MARGIN + 405f, y + 14f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        c1.drawText("Amount (₹)", PAGE_WIDTH - MARGIN - 6f, y + 14f, thPaint)
        thPaint.textAlign = Paint.Align.LEFT
        y += 22f

        val rowsToRender = if (boqItems.isNotEmpty()) {
            boqItems
        } else {
            ConstructionEngine.buildBoqItemsFromEstimate("", project.id, estimate, project.demoData)
        }

        rowsToRender.take(18).forEachIndexed { index, item ->
            if (index % 2 == 1) {
                c1.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, lightBgPaint)
            }
            c1.drawText("${item.itemNumber}", MARGIN + 6f, y + 13f, bodyPaint)
            c1.drawText(item.description.take(38), MARGIN + 24f, y + 13f, bodyPaint)
            c1.drawText(ConstructionEngine.formatQty(item.quantity, 1), MARGIN + 255f, y + 13f, bodyPaint)
            c1.drawText(item.unit.take(8), MARGIN + 305f, y + 13f, bodyPaint)
            c1.drawText(ConstructionEngine.formatInr(item.materialRate), MARGIN + 350f, y + 13f, bodyPaint)
            c1.drawText(ConstructionEngine.formatInr(item.labourRate), MARGIN + 405f, y + 13f, bodyPaint)
            val amt = item.quantity * (item.materialRate + item.labourRate)
            c1.drawText(ConstructionEngine.formatInr(amt), PAGE_WIDTH - MARGIN - 6f, y + 13f, amountPaint)
            y += 20f
        }

        // Footer Page 1
        c1.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, borderPaint)
        c1.drawText("Generated by BuildCost AI — Deterministic Construction Estimation Engine", MARGIN, PAGE_HEIGHT - 20f, mutedPaint)
        c1.drawText("Page 1 of 2", PAGE_WIDTH - MARGIN - 50f, PAGE_HEIGHT - 20f, mutedPaint)
        document.finishPage(page1)

        // ==================== PAGE 2: FORMULAS, ASSUMPTIONS & EXCLUSIONS ====================
        val page2Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page2 = document.startPage(page2Info)
        val c2: Canvas = page2.canvas

        c2.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, navyPaint)
        c2.drawText("BuildCost AI — Quantity Formulas, Assumptions & Exclusions", MARGIN, 28f, titlePaint.apply { textSize = 13f })

        var y2 = 68f
        c2.drawText("2. Key Material Quantities & Deterministic Formulas", MARGIN, y2, sectionPaint)
        y2 += 16f

        estimate.quantities.take(10).forEach { q ->
            c2.drawText("• ${q.name}: ${ConstructionEngine.formatQty(q.quantity, 1)} ${q.unit}", MARGIN + 4f, y2, bodyBoldPaint)
            y2 += 13f
            c2.drawText("  Formula: ${q.formula} | Inputs: ${q.inputMeasurements}", MARGIN + 8f, y2, mutedPaint)
            y2 += 12f
            c2.drawText("  Assumptions: ${q.assumptions.take(92)}", MARGIN + 8f, y2, mutedPaint)
            y2 += 16f
        }

        y2 += 8f
        c2.drawText("3. Engineering Assumptions & Standard Exclusions", MARGIN, y2, sectionPaint)
        y2 += 16f

        val assumptions = listOf(
            "• All calculations are preliminary quantity estimates based on IS standard thumb rules & editable rates.",
            "• Foundation depth assumed at 1.5 m in ordinary soil; rocky strata or black cotton soil requires redesign.",
            "• Material rates are local illustrative rates unless updated by the user with verified dealer quotes.",
            "• Exclusions: Plan sanction fees, BESCOM/BWSSB deposits, borewell, compound wall, sump/overhead tank, and interior furniture.",
            "• Disclaimer: Do not execute structural steel/footing construction without a licensed structural engineer's sign-off."
        )
        assumptions.forEach { line ->
            c2.drawText(line, MARGIN + 4f, y2, bodyPaint)
            y2 += 16f
        }

        c2.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, borderPaint)
        c2.drawText("BuildCost AI • Your AI Construction Cost Expert • $dateStr", MARGIN, PAGE_HEIGHT - 20f, mutedPaint)
        c2.drawText("Page 2 of 2", PAGE_WIDTH - MARGIN - 50f, PAGE_HEIGHT - 20f, mutedPaint)
        document.finishPage(page2)

        document.writeTo(outputStream)
        document.close()
    }

    fun generateTempReportFile(
        context: Context,
        project: ProjectRecord,
        estimate: EstimateCalculationResult,
        boqItems: List<BoqItemRecord>
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "Estimate" }
        val outFile = File(reportsDir, "BuildCostAI_${safeName}.pdf")
        FileOutputStream(outFile).use { fos ->
            writeReportToStream(project, estimate, boqItems, fos)
        }
        return outFile
    }
}
