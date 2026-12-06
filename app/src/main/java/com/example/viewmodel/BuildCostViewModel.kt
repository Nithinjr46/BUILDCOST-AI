package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.BuildCostAiService
import com.example.data.BuildCostRepository
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.engine.ConstructionEngine
import com.example.model.AiChatMessage
import com.example.model.AppLanguage
import com.example.model.BlueprintAnalysisResult
import com.example.model.BoqItemRecord
import com.example.model.BuildingType
import com.example.model.ConstructionQuality
import com.example.model.EngineeringAssumptions
import com.example.model.EstimateCalculationResult
import com.example.model.ExpenseRecord
import com.example.model.ExtractedRoom
import com.example.model.MaterialRateRecord
import com.example.model.ProjectRecord
import com.example.model.ProjectStatus
import com.example.model.QuotationRecord
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "BuildCostVM"

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface BlueprintUiState {
    data object Idle : BlueprintUiState
    data object Analyzing : BlueprintUiState
    data class Ready(val result: BlueprintAnalysisResult, val fileLabel: String) : BlueprintUiState
    data class Error(val message: String) : BlueprintUiState
}

class BuildCostViewModel(
    private val repository: BuildCostRepository,
    private val preferencesRepository: PreferencesRepository,
    private val aiService: BuildCostAiService,
    val currentUserId: String
) : ViewModel() {

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    private fun <T> Flow<T>.asDataState(label: String): StateFlow<DataState<T>> =
        this.map<T, DataState<T>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(DataState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val projectsState: StateFlow<DataState<List<ProjectRecord>>> =
        repository.observeProjects(currentUserId).asDataState("projects")

    val boqItemsState: StateFlow<DataState<List<BoqItemRecord>>> =
        repository.observeBoqItems(currentUserId).asDataState("BOQ items")

    val materialRatesState: StateFlow<DataState<List<MaterialRateRecord>>> =
        repository.observeMaterialRates(currentUserId).asDataState("material rates")

    val quotationsState: StateFlow<DataState<List<QuotationRecord>>> =
        repository.observeQuotations(currentUserId).asDataState("quotations")

    val expensesState: StateFlow<DataState<List<ExpenseRecord>>> =
        repository.observeExpenses(currentUserId).asDataState("expenses")

    val projects: StateFlow<List<ProjectRecord>> = projectsState
        .map { (it as? DataState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val materialRates: StateFlow<List<MaterialRateRecord>> = materialRatesState
        .map { state ->
            val list = (state as? DataState.Success)?.data.orEmpty()
            list.ifEmpty { ConstructionEngine.defaultSampleMaterialRates(currentUserId) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            ConstructionEngine.defaultSampleMaterialRates(currentUserId)
        )

    val activeProject: StateFlow<ProjectRecord?> = combine(projects, selectedProjectId) { list, selectedId ->
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeBoqItems: StateFlow<List<BoqItemRecord>> = combine(boqItemsState, activeProject) { state, proj ->
        val all = (state as? DataState.Success)?.data.orEmpty()
        if (proj == null) emptyList() else all.filter { it.projectId == proj.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeQuotations: StateFlow<List<QuotationRecord>> = combine(quotationsState, activeProject) { state, proj ->
        val all = (state as? DataState.Success)?.data.orEmpty()
        if (proj == null) all else all.filter { it.projectId == proj.id || it.projectId.isBlank() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeExpenses: StateFlow<List<ExpenseRecord>> = combine(expensesState, activeProject) { state, proj ->
        val all = (state as? DataState.Success)?.data.orEmpty()
        if (proj == null) emptyList() else all.filter { it.projectId == proj.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeEstimate: StateFlow<EstimateCalculationResult?> = combine(
        activeProject,
        materialRates,
        preferences
    ) { proj, rates, prefs ->
        proj?.let {
            ConstructionEngine.calculateEstimate(
                builtUpAreaSqFt = it.builtUpAreaSqFt,
                floors = it.floors,
                quality = ConstructionQuality.fromName(it.quality),
                buildingType = BuildingType.fromName(it.buildingType),
                rates = rates,
                assumptions = prefs.assumptions.copy(
                    gstPercent = it.gstPercent,
                    contingencyPercent = it.contingencyPercent
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Blueprint Analyzer State
    private val _blueprintState = MutableStateFlow<BlueprintUiState>(BlueprintUiState.Idle)
    val blueprintState: StateFlow<BlueprintUiState> = _blueprintState.asStateFlow()

    private val _selectedBlueprintUri = MutableStateFlow<Uri?>(null)
    val selectedBlueprintUri: StateFlow<Uri?> = _selectedBlueprintUri.asStateFlow()

    private val _usingSampleBlueprint = MutableStateFlow(false)
    val usingSampleBlueprint: StateFlow<Boolean> = _usingSampleBlueprint.asStateFlow()

    // AI Construction Expert Chat State
    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome_ai",
                fromUser = false,
                text = "Hello! I'm your BuildCost AI Construction Cost Expert.\n\nAsk me about cement & steel quantities, BOQ explanations, M20 vs M25 concrete, contractor quotation risks, or ways to optimize your home budget. I'm grounded in your active project data.",
                timestampLabel = "Ready"
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDemoWorkspaceIfEmpty(currentUserId)
        }
    }

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // =========================================================================
    // ESTIMATE & PROJECT ACTIONS
    // =========================================================================

    fun createNewEstimateProject(
        name: String,
        buildingType: BuildingType,
        location: String,
        plotAreaSqFt: Double,
        builtUpAreaSqFt: Double,
        floors: Int,
        bedrooms: Int,
        bathrooms: Int,
        quality: ConstructionQuality,
        expectedBudget: Double,
        stage: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val rates = materialRates.value
            val prefs = preferences.value
            val estimate = ConstructionEngine.calculateEstimate(
                builtUpAreaSqFt = builtUpAreaSqFt,
                floors = floors,
                quality = quality,
                buildingType = buildingType,
                rates = rates,
                assumptions = prefs.assumptions
            )
            val thumb = when (buildingType) {
                BuildingType.FARM_HOUSE -> "farm"
                BuildingType.COMMERCIAL -> "shop"
                else -> "villa"
            }
            val newProject = ProjectRecord(
                userId = currentUserId,
                name = name.trim(),
                buildingType = buildingType.name,
                location = location.trim().ifBlank { prefs.defaultLocation },
                plotAreaSqFt = plotAreaSqFt,
                builtUpAreaSqFt = builtUpAreaSqFt,
                floors = floors,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                quality = quality.name,
                expectedBudget = expectedBudget,
                stage = stage.ifBlank { "Planning & Estimation" },
                status = ProjectStatus.PLANNING.name,
                estimatedMaterialCost = estimate.totalMaterialCost,
                estimatedLabourCost = estimate.totalLabourCost,
                estimatedOtherCost = estimate.contingencyAmount + estimate.gstAmount,
                estimatedTotalCost = estimate.grandTotal,
                costPerSqFt = estimate.costPerSqFt,
                actualSpent = 0.0,
                gstPercent = prefs.assumptions.gstPercent,
                contingencyPercent = prefs.assumptions.contingencyPercent,
                thumbnailKey = thumb,
                demoData = false
            )
            val boq = ConstructionEngine.buildBoqItemsFromEstimate(
                userId = currentUserId,
                projectId = "",
                result = estimate,
                demoData = false
            )
            val result = repository.createProjectWithBoq(currentUserId, newProject, boq)
            result.onSuccess { newId ->
                _selectedProjectId.value = newId
                _statusMessage.value = "Estimate generated & saved for ${newProject.name}"
                onCreated(newId)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save estimate"
            }
        }
    }

    fun updateProjectDetails(project: ProjectRecord) {
        viewModelScope.launch {
            repository.updateProject(currentUserId, project)
                .onSuccess { _statusMessage.value = "Project updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update project" }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(currentUserId, projectId)
                .onSuccess {
                    if (_selectedProjectId.value == projectId) _selectedProjectId.value = null
                    _statusMessage.value = "Project removed"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // =========================================================================
    // BOQ & MATERIAL RATE ACTIONS
    // =========================================================================

    fun addBoqItem(
        category: String,
        description: String,
        quantity: Double,
        unit: String,
        materialRate: Double,
        labourRate: Double
    ) {
        val proj = activeProject.value ?: return
        val nextNo = (activeBoqItems.value.maxOfOrNull { it.itemNumber } ?: 0) + 1
        viewModelScope.launch {
            val item = BoqItemRecord(
                userId = currentUserId,
                projectId = proj.id,
                itemNumber = nextNo,
                category = category,
                description = description,
                quantity = quantity,
                unit = unit,
                materialRate = materialRate,
                labourRate = labourRate,
                totalAmount = quantity * (materialRate + labourRate),
                formulaNote = "Custom BOQ line item",
                demoData = false
            )
            repository.addBoqItem(currentUserId, item)
                .onSuccess {
                    recalculateProjectTotalsFromBoq(proj, activeBoqItems.value + item)
                    _statusMessage.value = "Added BOQ item"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to add BOQ item" }
        }
    }

    fun updateBoqItem(item: BoqItemRecord) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateBoqItem(currentUserId, item)
                .onSuccess {
                    val updatedList = activeBoqItems.value.map { if (it.id == item.id) item else it }
                    recalculateProjectTotalsFromBoq(proj, updatedList)
                    _statusMessage.value = "BOQ item updated"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteBoqItem(itemId: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            repository.deleteBoqItem(currentUserId, itemId)
                .onSuccess {
                    val updatedList = activeBoqItems.value.filterNot { it.id == itemId }
                    recalculateProjectTotalsFromBoq(proj, updatedList)
                    _statusMessage.value = "BOQ item deleted"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun updateProjectTaxAndContingency(gstPercent: Double, contingencyPercent: Double) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            val updatedProj = proj.copy(gstPercent = gstPercent, contingencyPercent = contingencyPercent)
            recalculateProjectTotalsFromBoq(updatedProj, activeBoqItems.value)
            _statusMessage.value = "Updated GST (${gstPercent.toInt()}%) & Contingency (${contingencyPercent.toInt()}%)"
        }
    }

    private suspend fun recalculateProjectTotalsFromBoq(project: ProjectRecord, items: List<BoqItemRecord>) {
        if (items.isEmpty()) {
            repository.updateProject(currentUserId, project)
            return
        }
        val matTotal = items.sumOf { it.quantity * it.materialRate }
        val labTotal = items.sumOf { it.quantity * it.labourRate }
        val subtotal = matTotal + labTotal
        val other = subtotal * ((project.gstPercent + project.contingencyPercent) / 100.0)
        val grand = subtotal + other
        val perSqFt = if (project.builtUpAreaSqFt > 0) grand / project.builtUpAreaSqFt else 0.0
        repository.updateProject(
            currentUserId,
            project.copy(
                estimatedMaterialCost = matTotal,
                estimatedLabourCost = labTotal,
                estimatedOtherCost = other,
                estimatedTotalCost = grand,
                costPerSqFt = perSqFt
            )
        )
    }

    fun updateMaterialRateAndSyncBoq(rate: MaterialRateRecord) {
        viewModelScope.launch {
            repository.updateMaterialRate(currentUserId, rate)
                .onSuccess {
                    // Automatically sync matching BOQ items in the active project!
                    val keyword = rate.name.substringBefore(" ").trim()
                    val matchingBoq = activeBoqItems.value.filter { boq ->
                        boq.description.contains(keyword, ignoreCase = true)
                    }
                    if (matchingBoq.isNotEmpty()) {
                        val updatedItems = activeBoqItems.value.map { boq ->
                            if (boq.description.contains(keyword, ignoreCase = true)) {
                                val updated = boq.copy(
                                    materialRate = rate.materialRate,
                                    labourRate = if (rate.labourRate > 0) rate.labourRate else boq.labourRate,
                                    totalAmount = boq.quantity * (rate.materialRate + (if (rate.labourRate > 0) rate.labourRate else boq.labourRate))
                                )
                                repository.updateBoqItem(currentUserId, updated)
                                updated
                            } else boq
                        }
                        activeProject.value?.let { recalculateProjectTotalsFromBoq(it, updatedItems) }
                    }
                    _statusMessage.value = "Updated ${rate.name} rate & refreshed BOQ"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update rate" }
        }
    }

    fun addCustomMaterialRate(
        name: String,
        category: String,
        unit: String,
        materialRate: Double,
        labourRate: Double,
        location: String
    ) {
        viewModelScope.launch {
            val record = MaterialRateRecord(
                userId = currentUserId,
                name = name,
                category = category,
                unit = unit,
                materialRate = materialRate,
                labourRate = labourRate,
                location = location,
                sampleRate = false
            )
            repository.addMaterialRate(currentUserId, record)
                .onSuccess { _statusMessage.value = "Added custom material rate" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to add material" }
        }
    }

    // =========================================================================
    // QUOTATIONS & EXPENSES ACTIONS
    // =========================================================================

    fun addQuotation(
        contractorName: String,
        materialCost: Double,
        labourCost: Double,
        completionDays: Int,
        warrantyYears: Int,
        includedWork: String,
        excludedWork: String,
        paymentTerms: String
    ) {
        val projId = activeProject.value?.id.orEmpty()
        viewModelScope.launch {
            val quote = QuotationRecord(
                userId = currentUserId,
                projectId = projId,
                contractorName = contractorName,
                totalCost = materialCost + labourCost,
                materialCost = materialCost,
                labourCost = labourCost,
                completionDays = completionDays,
                warrantyYears = warrantyYears,
                includedWork = includedWork,
                excludedWork = excludedWork,
                paymentTerms = paymentTerms,
                demoData = false
            )
            repository.addQuotation(currentUserId, quote)
                .onSuccess { _statusMessage.value = "Saved quotation from $contractorName" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save quotation" }
        }
    }

    fun deleteQuotation(id: String) {
        viewModelScope.launch {
            repository.deleteQuotation(currentUserId, id)
                .onSuccess { _statusMessage.value = "Quotation deleted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun addExpense(title: String, category: String, amount: Double, notes: String) {
        val proj = activeProject.value ?: return
        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        viewModelScope.launch {
            val expense = ExpenseRecord(
                userId = currentUserId,
                projectId = proj.id,
                title = title,
                category = category,
                amount = amount,
                dateLabel = dateLabel,
                notes = notes,
                demoData = false
            )
            repository.addExpense(currentUserId, expense)
                .onSuccess {
                    val newSpent = proj.actualSpent + amount
                    repository.updateProject(currentUserId, proj.copy(actualSpent = newSpent))
                    _statusMessage.value = "Recorded expense ${ConstructionEngine.formatInr(amount)}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to log expense" }
        }
    }

    fun deleteExpense(expense: ExpenseRecord) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            repository.deleteExpense(currentUserId, expense.id)
                .onSuccess {
                    val updatedSpent = (proj.actualSpent - expense.amount).coerceAtLeast(0.0)
                    repository.updateProject(currentUserId, proj.copy(actualSpent = updatedSpent))
                    _statusMessage.value = "Expense removed"
                }
        }
    }

    // =========================================================================
    // BLUEPRINT ANALYZER (FIREBASE AI LOGIC MULTIMODAL)
    // =========================================================================

    fun analyzeUploadedBlueprint(context: Context, uri: Uri, fileName: String) {
        _selectedBlueprintUri.value = uri
        _usingSampleBlueprint.value = false
        _blueprintState.value = BlueprintUiState.Analyzing
        viewModelScope.launch {
            try {
                val bitmap = aiService.loadBlueprintBitmap(context, uri)
                val result = aiService.analyzeBlueprintBitmap(bitmap)
                _blueprintState.value = BlueprintUiState.Ready(result, fileName)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Blueprint analysis timed out", e)
                _blueprintState.value = BlueprintUiState.Error(
                    "Drawing analysis timed out. Please try a clearer image or tap 'Load Sample Analysis'."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Blueprint analysis failed", e)
                _blueprintState.value = BlueprintUiState.Error(
                    e.localizedMessage ?: "Could not analyze blueprint. Check connection or try Sample Analysis."
                )
            }
        }
    }

    fun analyzeBundledSampleWithGemini(context: Context) {
        _selectedBlueprintUri.value = null
        _usingSampleBlueprint.value = true
        _blueprintState.value = BlueprintUiState.Analyzing
        viewModelScope.launch {
            try {
                val bitmap: Bitmap = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeResource(context.resources, R.drawable.img_sample_blueprint_1796477212247)
                }
                val result = aiService.analyzeBlueprintBitmap(bitmap)
                _blueprintState.value = BlueprintUiState.Ready(result, "Sample 1200 sq ft CAD Plan (Gemini AI)")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sample blueprint AI analysis timed out", e)
                _blueprintState.value = BlueprintUiState.Error("Analysis timed out. You can retry or inspect the illustrative sample.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sample blueprint AI analysis failed", e)
                _blueprintState.value = BlueprintUiState.Error(e.localizedMessage ?: "Gemini vision analysis failed.")
            }
        }
    }

    fun loadIllustrativeSampleBlueprint() {
        _selectedBlueprintUri.value = null
        _usingSampleBlueprint.value = true
        _blueprintState.value = BlueprintUiState.Ready(
            result = aiService.sampleDemoBlueprintAnalysis(),
            fileLabel = "Demo_Residential_1200sqft_Plan.pdf (Sample Data)"
        )
    }

    fun updateExtractedRoom(index: Int, updatedRoom: ExtractedRoom) {
        val current = _blueprintState.value as? BlueprintUiState.Ready ?: return
        val rooms = current.result.rooms.toMutableList()
        if (index in rooms.indices) {
            rooms[index] = updatedRoom
            val confirmedAreaSum = rooms.mapNotNull { it.areaSqFt }.sum()
            val newArea = if (confirmedAreaSum > 100.0) confirmedAreaSum else current.result.detectedFloorAreaSqFt
            _blueprintState.value = current.copy(
                result = current.result.copy(rooms = rooms, detectedFloorAreaSqFt = newArea)
            )
        }
    }

    fun updateBlueprintSummaryMetrics(areaSqFt: Double?, doors: Int?, windows: Int?, floors: Int?, scale: String) {
        val current = _blueprintState.value as? BlueprintUiState.Ready ?: return
        _blueprintState.value = current.copy(
            result = current.result.copy(
                detectedFloorAreaSqFt = areaSqFt,
                doorCount = doors,
                windowCount = windows,
                floorCount = floors,
                drawingScale = scale
            )
        )
    }

    // =========================================================================
    // AI CONSTRUCTION EXPERT (STREAMING MULTI-TURN CHAT)
    // =========================================================================

    fun sendExpertQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank() || _chatBusy.value) return

        val timeLabel = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        val userMsg = AiChatMessage(UUID.randomUUID().toString(), fromUser = true, text = trimmed, timestampLabel = timeLabel)
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = AiChatMessage(assistantMsgId, fromUser = false, text = "", timestampLabel = timeLabel, streaming = true)

        _chatMessages.value = _chatMessages.value + userMsg + placeholderMsg
        _chatBusy.value = true
        _chatError.value = null

        val contextSummary = buildProjectContextForAi()

        viewModelScope.launch {
            try {
                val reply = aiService.streamExpertReply(
                    history = chatHistory.toList(),
                    userQuestion = trimmed,
                    projectContextSummary = contextSummary,
                    onPartialText = { partial ->
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = partial, streaming = true) else msg
                        }
                    }
                )
                chatHistory.add(content("user") { text(trimmed) })
                chatHistory.add(content("model") { text(reply) })
                if (chatHistory.size > 12) {
                    chatHistory.removeAt(0)
                    chatHistory.removeAt(0)
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == assistantMsgId) msg.copy(text = reply, streaming = false) else msg
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Expert chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId }
                _chatError.value = "Response timed out. Please retry your question."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Expert chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId }
                _chatError.value = e.localizedMessage ?: "AI Expert request failed."
            } finally {
                _chatBusy.value = false
            }
        }
    }

    private fun buildProjectContextForAi(): String {
        val proj = activeProject.value ?: return ""
        val boq = activeBoqItems.value
        val quotes = activeQuotations.value
        val sb = StringBuilder()
        sb.appendLine("Active Project: ${proj.name} (${BuildingType.fromName(proj.buildingType).label}, ${proj.location})")
        sb.appendLine("Built-up Area: ${proj.builtUpAreaSqFt.toInt()} sq ft | Floors: ${proj.floors} | Quality: ${ConstructionQuality.fromName(proj.quality).label}")
        sb.appendLine("Estimated Total: ${ConstructionEngine.formatInr(proj.estimatedTotalCost)} (${ConstructionEngine.formatInr(proj.costPerSqFt)}/sq ft)")
        sb.appendLine("Materials: ${ConstructionEngine.formatInr(proj.estimatedMaterialCost)} | Labour: ${ConstructionEngine.formatInr(proj.estimatedLabourCost)} | Planned Budget: ${ConstructionEngine.formatInr(proj.expectedBudget)}")
        if (boq.isNotEmpty()) {
            sb.appendLine("Top BOQ Items: " + boq.take(6).joinToString("; ") {
                "${it.description}: ${ConstructionEngine.formatQty(it.quantity, 1)} ${it.unit} (${ConstructionEngine.formatInr(it.totalAmount)})"
            })
        }
        if (quotes.isNotEmpty()) {
            sb.appendLine("Contractor Quotes: " + quotes.joinToString("; ") {
                "${it.contractorName}: ${ConstructionEngine.formatInr(it.totalCost)}, ${it.completionDays} days, ${it.warrantyYears}yr warranty, Excludes: ${it.excludedWork.take(60)}"
            })
        }
        return sb.toString()
    }

    // =========================================================================
    // SETTINGS & PREFERENCES
    // =========================================================================

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkTheme(enabled) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifications(enabled) }
    }

    fun updateAssumptions(assumptions: EngineeringAssumptions) {
        viewModelScope.launch {
            preferencesRepository.updateAssumptions(assumptions)
            _statusMessage.value = "Updated calculation assumptions"
        }
    }
}
