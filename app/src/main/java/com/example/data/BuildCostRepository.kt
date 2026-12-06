package com.example.data

import android.content.Context
import com.example.R
import com.example.engine.ConstructionEngine
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BoqItemRecord
import com.example.model.ExpenseRecord
import com.example.model.MaterialRateRecord
import com.example.model.ProjectRecord
import com.example.model.QuotationRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BuildCostRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // =========================================================================
    // REALTIME OBSERVATION FLOWS
    // =========================================================================

    fun observeProjects(userId: String): Flow<List<ProjectRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/projects"
        emitAll(
            userRoot(uid).collection("projects")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProjectRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrowFlowError(error, uid, path) }
        )
    }

    fun observeBoqItems(userId: String): Flow<List<BoqItemRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/boqItems"
        emitAll(
            userRoot(uid).collection("boqItems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BoqItemRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.itemNumber }
                }
                .catch { error -> logAndRethrowFlowError(error, uid, path) }
        )
    }

    fun observeMaterialRates(userId: String): Flow<List<MaterialRateRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/materialRates"
        emitAll(
            userRoot(uid).collection("materialRates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MaterialRateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.category + it.name }
                }
                .catch { error -> logAndRethrowFlowError(error, uid, path) }
        )
    }

    fun observeQuotations(userId: String): Flow<List<QuotationRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/quotations"
        emitAll(
            userRoot(uid).collection("quotations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuotationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.totalCost }
                }
                .catch { error -> logAndRethrowFlowError(error, uid, path) }
        )
    }

    fun observeExpenses(userId: String): Flow<List<ExpenseRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/expenses"
        emitAll(
            userRoot(uid).collection("expenses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrowFlowError(error, uid, path) }
        )
    }

    private fun logAndRethrowFlowError(error: Throwable, uid: String, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    // =========================================================================
    // DEMO WORKSPACE SEEDING (IDEMPOTENT ON FIRST LOGIN)
    // =========================================================================

    suspend fun seedDemoWorkspaceIfEmpty(userId: String): Result<Unit> {
        val path = "users/$userId/projects"
        return try {
            val uid = requireUserId(userId)
            val existingProjects = userRoot(uid).collection("projects").limit(1).get().await()
            val existingRates = userRoot(uid).collection("materialRates").limit(1).get().await()

            val rates = ConstructionEngine.defaultSampleMaterialRates(uid)
            if (existingRates.isEmpty) {
                rates.forEach { rate ->
                    saveMaterialRateInternal(uid, rate)
                }
            }

            if (existingProjects.isEmpty) {
                val (demoHouse, demoBoq, demoQuotes) = ConstructionEngine.createDemoResidentialProject(uid, rates)
                saveProjectInternal(uid, demoHouse)
                demoBoq.forEach { item -> saveBoqItemInternal(uid, item) }
                demoQuotes.forEach { quote -> saveQuotationInternal(uid, quote) }
                ConstructionEngine.createDemoExpenses(uid, demoHouse.id).forEach { exp ->
                    saveExpenseInternal(uid, exp)
                }
                ConstructionEngine.createAdditionalDemoProjects(uid, rates).forEach { proj ->
                    saveProjectInternal(uid, proj)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // PROJECTS CRUD
    // =========================================================================

    suspend fun createProjectWithBoq(
        userId: String,
        project: ProjectRecord,
        boqItems: List<BoqItemRecord>
    ): Result<String> {
        var docPath = "users/$userId/projects"
        return try {
            val uid = requireUserId(userId)
            require(project.name.trim().length in 2..120) { "Project name must be 2–120 characters." }
            require(project.builtUpAreaSqFt in 50.0..500000.0) { "Built-up area must be between 50 and 500,000 sq ft." }

            val col = userRoot(uid).collection("projects")
            val docRef = if (project.id.isNotBlank() && project.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                col.document(project.id)
            } else {
                col.document()
            }
            docPath = docRef.path
            val finalProjectId = docRef.id

            val payload = projectCreateMap(uid, project)
            docRef.set(payload).await()

            boqItems.forEachIndexed { idx, item ->
                val itemDoc = userRoot(uid).collection("boqItems").document()
                val itemPayload = boqItemCreateMap(
                    uid = uid,
                    item = item.copy(projectId = finalProjectId, itemNumber = idx + 1)
                )
                itemDoc.set(itemPayload).await()
            }
            Result.success(finalProjectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(userId: String, project: ProjectRecord): Result<Unit> {
        val docPath = "users/$userId/projects/${project.id}"
        return try {
            val uid = requireUserId(userId)
            require(project.id.isNotBlank()) { "Project ID is required for update." }
            require(project.name.trim().length in 2..120) { "Project name must be 2–120 characters." }

            val updates = mapOf(
                "name" to project.name.trim().take(120),
                "buildingType" to project.buildingType.take(40),
                "location" to project.location.trim().take(120),
                "plotAreaSqFt" to project.plotAreaSqFt.coerceAtLeast(0.0),
                "builtUpAreaSqFt" to project.builtUpAreaSqFt.coerceAtLeast(50.0),
                "floors" to project.floors.coerceIn(1, 20),
                "bedrooms" to project.bedrooms.coerceIn(0, 30),
                "bathrooms" to project.bathrooms.coerceIn(0, 30),
                "quality" to project.quality.take(30),
                "expectedBudget" to project.expectedBudget.coerceAtLeast(0.0),
                "stage" to project.stage.trim().take(80),
                "status" to project.status.take(30),
                "estimatedMaterialCost" to project.estimatedMaterialCost.coerceAtLeast(0.0),
                "estimatedLabourCost" to project.estimatedLabourCost.coerceAtLeast(0.0),
                "estimatedOtherCost" to project.estimatedOtherCost.coerceAtLeast(0.0),
                "estimatedTotalCost" to project.estimatedTotalCost.coerceAtLeast(0.0),
                "costPerSqFt" to project.costPerSqFt.coerceAtLeast(0.0),
                "actualSpent" to project.actualSpent.coerceAtLeast(0.0),
                "gstPercent" to project.gstPercent.coerceIn(0.0, 28.0),
                "contingencyPercent" to project.contingencyPercent.coerceIn(0.0, 30.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRoot(uid).collection("projects").document(project.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        val docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId(userId)
            require(projectId.isNotBlank()) { "Project ID must not be blank." }
            userRoot(uid).collection("projects").document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun saveProjectInternal(uid: String, project: ProjectRecord) {
        val docRef = if (project.id.isNotBlank()) {
            userRoot(uid).collection("projects").document(project.id)
        } else {
            userRoot(uid).collection("projects").document()
        }
        docRef.set(projectCreateMap(uid, project)).await()
    }

    private fun projectCreateMap(uid: String, project: ProjectRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to project.name.trim().take(120),
        "buildingType" to project.buildingType.take(40),
        "location" to project.location.trim().take(120),
        "plotAreaSqFt" to project.plotAreaSqFt.coerceAtLeast(0.0),
        "builtUpAreaSqFt" to project.builtUpAreaSqFt.coerceAtLeast(50.0),
        "floors" to project.floors.coerceIn(1, 20),
        "bedrooms" to project.bedrooms.coerceIn(0, 30),
        "bathrooms" to project.bathrooms.coerceIn(0, 30),
        "quality" to project.quality.take(30),
        "expectedBudget" to project.expectedBudget.coerceAtLeast(0.0),
        "stage" to project.stage.trim().take(80),
        "status" to project.status.take(30),
        "estimatedMaterialCost" to project.estimatedMaterialCost.coerceAtLeast(0.0),
        "estimatedLabourCost" to project.estimatedLabourCost.coerceAtLeast(0.0),
        "estimatedOtherCost" to project.estimatedOtherCost.coerceAtLeast(0.0),
        "estimatedTotalCost" to project.estimatedTotalCost.coerceAtLeast(0.0),
        "costPerSqFt" to project.costPerSqFt.coerceAtLeast(0.0),
        "actualSpent" to project.actualSpent.coerceAtLeast(0.0),
        "gstPercent" to project.gstPercent.coerceIn(0.0, 28.0),
        "contingencyPercent" to project.contingencyPercent.coerceIn(0.0, 30.0),
        "thumbnailKey" to project.thumbnailKey.take(30),
        "demoData" to project.demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // =========================================================================
    // BOQ ITEMS CRUD
    // =========================================================================

    suspend fun addBoqItem(userId: String, item: BoqItemRecord): Result<Unit> {
        var docPath = "users/$userId/boqItems"
        return try {
            val uid = requireUserId(userId)
            require(item.description.trim().length in 2..160) { "Description must be 2–160 characters." }
            require(item.quantity >= 0.0) { "Quantity cannot be negative." }
            val docRef = userRoot(uid).collection("boqItems").document()
            docPath = docRef.path
            docRef.set(boqItemCreateMap(uid, item)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBoqItem(userId: String, item: BoqItemRecord): Result<Unit> {
        val docPath = "users/$userId/boqItems/${item.id}"
        return try {
            val uid = requireUserId(userId)
            require(item.id.isNotBlank()) { "BOQ item ID required for update." }
            require(item.description.trim().length in 2..160) { "Description must be 2–160 characters." }
            val total = (item.quantity * (item.materialRate + item.labourRate)).coerceAtLeast(0.0)
            val updates = mapOf(
                "itemNumber" to item.itemNumber.coerceIn(1, 500),
                "category" to item.category.trim().take(50),
                "description" to item.description.trim().take(160),
                "quantity" to item.quantity.coerceAtLeast(0.0),
                "unit" to item.unit.trim().take(24),
                "materialRate" to item.materialRate.coerceAtLeast(0.0),
                "labourRate" to item.labourRate.coerceAtLeast(0.0),
                "totalAmount" to total,
                "formulaNote" to item.formulaNote.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRoot(uid).collection("boqItems").document(item.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBoqItem(userId: String, itemId: String): Result<Unit> {
        val docPath = "users/$userId/boqItems/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "BOQ item ID required." }
            userRoot(uid).collection("boqItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun saveBoqItemInternal(uid: String, item: BoqItemRecord) {
        val docRef = if (item.id.isNotBlank()) {
            userRoot(uid).collection("boqItems").document(item.id)
        } else {
            userRoot(uid).collection("boqItems").document()
        }
        docRef.set(boqItemCreateMap(uid, item)).await()
    }

    private fun boqItemCreateMap(uid: String, item: BoqItemRecord): Map<String, Any> {
        val total = (item.quantity * (item.materialRate + item.labourRate)).coerceAtLeast(0.0)
        return mapOf(
            "userId" to uid,
            "projectId" to item.projectId.take(128),
            "itemNumber" to item.itemNumber.coerceIn(1, 500),
            "category" to item.category.trim().take(50),
            "description" to item.description.trim().take(160),
            "quantity" to item.quantity.coerceAtLeast(0.0),
            "unit" to item.unit.trim().take(24),
            "materialRate" to item.materialRate.coerceAtLeast(0.0),
            "labourRate" to item.labourRate.coerceAtLeast(0.0),
            "totalAmount" to total,
            "formulaNote" to item.formulaNote.trim().take(200),
            "demoData" to item.demoData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    // =========================================================================
    // MATERIAL RATES CRUD
    // =========================================================================

    suspend fun addMaterialRate(userId: String, rate: MaterialRateRecord): Result<Unit> {
        var docPath = "users/$userId/materialRates"
        return try {
            val uid = requireUserId(userId)
            require(rate.name.trim().length in 2..120) { "Material name must be 2–120 characters." }
            val docRef = userRoot(uid).collection("materialRates").document()
            docPath = docRef.path
            docRef.set(materialRateCreateMap(uid, rate.copy(sampleRate = false))).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMaterialRate(userId: String, rate: MaterialRateRecord): Result<Unit> {
        val docPath = "users/$userId/materialRates/${rate.id}"
        return try {
            val uid = requireUserId(userId)
            require(rate.id.isNotBlank()) { "Material rate ID required." }
            require(rate.name.trim().length in 2..120) { "Material name must be 2–120 characters." }
            val updates = mapOf(
                "name" to rate.name.trim().take(120),
                "category" to rate.category.trim().take(50),
                "unit" to rate.unit.trim().take(24),
                "materialRate" to rate.materialRate.coerceAtLeast(0.0),
                "labourRate" to rate.labourRate.coerceAtLeast(0.0),
                "location" to rate.location.trim().take(120),
                "sampleRate" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRoot(uid).collection("materialRates").document(rate.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun saveMaterialRateInternal(uid: String, rate: MaterialRateRecord) {
        val docRef = if (rate.id.isNotBlank()) {
            userRoot(uid).collection("materialRates").document(rate.id)
        } else {
            userRoot(uid).collection("materialRates").document()
        }
        docRef.set(materialRateCreateMap(uid, rate)).await()
    }

    private fun materialRateCreateMap(uid: String, rate: MaterialRateRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to rate.name.trim().take(120),
        "category" to rate.category.trim().take(50),
        "unit" to rate.unit.trim().take(24),
        "materialRate" to rate.materialRate.coerceAtLeast(0.0),
        "labourRate" to rate.labourRate.coerceAtLeast(0.0),
        "location" to rate.location.trim().take(120),
        "sampleRate" to rate.sampleRate,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // =========================================================================
    // CONTRACTOR QUOTATIONS CRUD
    // =========================================================================

    suspend fun addQuotation(userId: String, quote: QuotationRecord): Result<Unit> {
        var docPath = "users/$userId/quotations"
        return try {
            val uid = requireUserId(userId)
            require(quote.contractorName.trim().length in 2..120) { "Contractor name must be 2–120 characters." }
            val docRef = userRoot(uid).collection("quotations").document()
            docPath = docRef.path
            docRef.set(quotationCreateMap(uid, quote)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuotation(userId: String, quotationId: String): Result<Unit> {
        val docPath = "users/$userId/quotations/$quotationId"
        return try {
            val uid = requireUserId(userId)
            require(quotationId.isNotBlank()) { "Quotation ID required." }
            userRoot(uid).collection("quotations").document(quotationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun saveQuotationInternal(uid: String, quote: QuotationRecord) {
        val docRef = if (quote.id.isNotBlank()) {
            userRoot(uid).collection("quotations").document(quote.id)
        } else {
            userRoot(uid).collection("quotations").document()
        }
        docRef.set(quotationCreateMap(uid, quote)).await()
    }

    private fun quotationCreateMap(uid: String, quote: QuotationRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "projectId" to quote.projectId.take(128),
        "contractorName" to quote.contractorName.trim().take(120),
        "totalCost" to quote.totalCost.coerceAtLeast(0.0),
        "materialCost" to quote.materialCost.coerceAtLeast(0.0),
        "labourCost" to quote.labourCost.coerceAtLeast(0.0),
        "completionDays" to quote.completionDays.coerceIn(1, 3650),
        "warrantyYears" to quote.warrantyYears.coerceIn(0, 25),
        "includedWork" to quote.includedWork.trim().take(500),
        "excludedWork" to quote.excludedWork.trim().take(500),
        "paymentTerms" to quote.paymentTerms.trim().take(300),
        "demoData" to quote.demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // =========================================================================
    // EXPENSES CRUD
    // =========================================================================

    suspend fun addExpense(userId: String, expense: ExpenseRecord): Result<Unit> {
        var docPath = "users/$userId/expenses"
        return try {
            val uid = requireUserId(userId)
            require(expense.title.trim().length in 2..120) { "Expense title must be 2–120 characters." }
            require(expense.amount > 0.0) { "Expense amount must be positive." }
            val docRef = userRoot(uid).collection("expenses").document()
            docPath = docRef.path
            docRef.set(expenseCreateMap(uid, expense)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        val docPath = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank()) { "Expense ID required." }
            userRoot(uid).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun saveExpenseInternal(uid: String, expense: ExpenseRecord) {
        val docRef = if (expense.id.isNotBlank()) {
            userRoot(uid).collection("expenses").document(expense.id)
        } else {
            userRoot(uid).collection("expenses").document()
        }
        docRef.set(expenseCreateMap(uid, expense)).await()
    }

    private fun expenseCreateMap(uid: String, expense: ExpenseRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "projectId" to expense.projectId.take(128),
        "title" to expense.title.trim().take(120),
        "category" to expense.category.trim().take(50),
        "amount" to expense.amount.coerceAtLeast(0.0),
        "dateLabel" to expense.dateLabel.trim().take(40),
        "notes" to expense.notes.trim().take(300),
        "demoData" to expense.demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
