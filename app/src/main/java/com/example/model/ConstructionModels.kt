package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AreaUnit(val label: String) {
    SQ_FT("Sq Ft"),
    SQ_M("Sq m");

    companion object {
        fun fromName(raw: String): AreaUnit = entries.firstOrNull { it.name == raw } ?: SQ_FT
    }
}

enum class LengthUnit(val label: String) {
    FEET("ft"),
    METRES("m");

    companion object {
        fun fromName(raw: String): LengthUnit = entries.firstOrNull { it.name == raw } ?: FEET
    }
}

enum class ConstructionQuality(
    val label: String,
    val baseRatePerSqFt: Double,
    val steelKgPerSqFt: Double,
    val finishMultiplier: Double,
    val description: String
) {
    BASIC("Basic", 1450.0, 3.5, 0.85, "Economical finishes, standard ceramic tiles & ISI fixtures"),
    STANDARD("Standard", 1780.0, 4.0, 1.0, "Vitrified tiles, Teak main door, modular switches & branded cement"),
    PREMIUM("Premium", 2350.0, 4.6, 1.28, "Granite/Italian flooring, premium sanitaryware, UPVC windows & rich exterior");

    companion object {
        fun fromName(raw: String): ConstructionQuality = entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class ProjectStatus(val label: String) {
    PLANNING("Planning"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromName(raw: String): ProjectStatus = entries.firstOrNull { it.name == raw } ?: PLANNING
    }
}

enum class BuildingType(val label: String, val structuralMultiplier: Double) {
    RESIDENTIAL("Residential", 1.0),
    VILLA("Duplex Villa", 1.12),
    FARM_HOUSE("Farm House", 0.94),
    COMMERCIAL("Shop / Commercial", 1.15);

    companion object {
        fun fromName(raw: String): BuildingType = entries.firstOrNull { it.name == raw } ?: RESIDENTIAL
    }
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    KANNADA("kn", "ಕನ್ನಡ (Kannada)");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

@Keep
@IgnoreExtraProperties
data class ProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val buildingType: String = BuildingType.RESIDENTIAL.name,
    val location: String = "Shivamogga, Karnataka, India",
    val plotAreaSqFt: Double = 1500.0,
    val builtUpAreaSqFt: Double = 1200.0,
    val floors: Int = 1,
    val bedrooms: Int = 3,
    val bathrooms: Int = 2,
    val quality: String = ConstructionQuality.STANDARD.name,
    val expectedBudget: Double = 2200000.0,
    val stage: String = "Planning & Estimation",
    val status: String = ProjectStatus.PLANNING.name,
    val estimatedMaterialCost: Double = 0.0,
    val estimatedLabourCost: Double = 0.0,
    val estimatedOtherCost: Double = 0.0,
    val estimatedTotalCost: Double = 0.0,
    val costPerSqFt: Double = 0.0,
    val actualSpent: Double = 0.0,
    val gstPercent: Double = 0.0,
    val contingencyPercent: Double = 5.0,
    val thumbnailKey: String = "villa",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BoqItemRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val itemNumber: Int = 1,
    val category: String = "Structure",
    val description: String = "",
    val quantity: Double = 0.0,
    val unit: String = "Nos",
    val materialRate: Double = 0.0,
    val labourRate: Double = 0.0,
    val totalAmount: Double = 0.0,
    val formulaNote: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialRateRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Civil",
    val unit: String = "Bag",
    val materialRate: Double = 0.0,
    val labourRate: Double = 0.0,
    val location: String = "Shivamogga, Karnataka",
    val sampleRate: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuotationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val contractorName: String = "",
    val totalCost: Double = 0.0,
    val materialCost: Double = 0.0,
    val labourCost: Double = 0.0,
    val completionDays: Int = 120,
    val warrantyYears: Int = 1,
    val includedWork: String = "",
    val excludedWork: String = "",
    val paymentTerms: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val category: String = "Materials",
    val amount: Double = 0.0,
    val dateLabel: String = "",
    val notes: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain / Calculation Models (In-Memory)

data class EngineeringAssumptions(
    val cementBagsPerSqFt: Double = 0.42,
    val sandCuFtPerSqFt: Double = 1.80,
    val aggregateCuFtPerSqFt: Double = 1.35,
    val steelKgPerSqFt: Double = 4.0,
    val bricksPerSqFt: Double = 9.0,
    val concreteCuMPer100SqFt: Double = 3.8,
    val excavationCuMPer100SqFt: Double = 4.2,
    val plasterMultiplier: Double = 3.6,
    val flooringFactor: Double = 0.85,
    val paintAreaMultiplier: Double = 3.2,
    val labourRatePerSqFt: Double = 380.0,
    val gstPercent: Double = 0.0,
    val contingencyPercent: Double = 5.0
)

data class QuantityBreakdownItem(
    val id: String,
    val name: String,
    val category: String,
    val formula: String,
    val inputMeasurements: String,
    val quantity: Double,
    val unit: String,
    val assumptions: String,
    val materialUnitRate: Double,
    val labourUnitRate: Double,
    val materialAmount: Double,
    val labourAmount: Double
) {
    val totalAmount: Double get() = materialAmount + labourAmount
}

data class EstimateCalculationResult(
    val builtUpAreaSqFt: Double,
    val quality: ConstructionQuality,
    val buildingType: BuildingType,
    val floors: Int,
    val quantities: List<QuantityBreakdownItem>,
    val totalMaterialCost: Double,
    val totalLabourCost: Double,
    val finishingAndServicesCost: Double,
    val subtotalBeforeTax: Double,
    val contingencyAmount: Double,
    val gstAmount: Double,
    val grandTotal: Double,
    val costPerSqFt: Double
)

data class ExtractedRoom(
    val name: String,
    val dimensionsText: String,
    val areaSqFt: Double?,
    val aiDetected: Boolean = true,
    val userConfirmed: Boolean = false,
    val uncertaintyNote: String = ""
)

data class BlueprintAnalysisResult(
    val summary: String,
    val detectedFloorAreaSqFt: Double?,
    val wallLengthFt: Double?,
    val doorCount: Int?,
    val windowCount: Int?,
    val floorCount: Int?,
    val drawingScale: String,
    val rooms: List<ExtractedRoom>,
    val unreadableItems: List<String>,
    val clarificationQuestions: List<String>,
    val sampleAnalysis: Boolean = false,
    val engineeringDisclaimer: String = "AI extraction is preliminary and requires manual verification of drawing scale and dimensions by a licensed engineer."
)

data class CalculatorOutput(
    val primaryLabel: String,
    val primaryValue: String,
    val secondaryValue: String,
    val formula: String,
    val inputsUsed: String,
    val assumptions: String,
    val breakdownItems: List<Pair<String, String>> = emptyList()
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val streaming: Boolean = false
)
