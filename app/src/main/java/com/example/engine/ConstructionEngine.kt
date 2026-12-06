package com.example.engine

import com.example.model.BoqItemRecord
import com.example.model.BuildingType
import com.example.model.CalculatorOutput
import com.example.model.ConstructionQuality
import com.example.model.EngineeringAssumptions
import com.example.model.EstimateCalculationResult
import com.example.model.ExpenseRecord
import com.example.model.MaterialRateRecord
import com.example.model.ProjectRecord
import com.example.model.ProjectStatus
import com.example.model.QuantityBreakdownItem
import com.example.model.QuotationRecord
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object ConstructionEngine {

    const val SQ_M_TO_SQ_FT = 10.7639
    const val METRE_TO_FEET = 3.28084

    fun sqMToSqFt(sqM: Double): Double = sqM * SQ_M_TO_SQ_FT
    fun sqFtToSqM(sqFt: Double): Double = sqFt / SQ_M_TO_SQ_FT
    fun metresToFeet(m: Double): Double = m * METRE_TO_FEET
    fun feetToMetres(ft: Double): Double = ft / METRE_TO_FEET

    /** Formats Indian Rupees with standard Indian lakh/crore comma grouping: ₹18,50,000 */
    fun formatInr(amount: Double): String {
        val rounded = amount.roundToLong()
        val negative = rounded < 0
        val absVal = kotlin.math.abs(rounded).toString()
        val formatted = if (absVal.length <= 3) {
            absVal
        } else {
            val lastThree = absVal.takeLast(3)
            val remaining = absVal.dropLast(3)
            val grouped = remaining.reversed().chunked(2).joinToString(",").reversed()
            "$grouped,$lastThree"
        }
        return if (negative) "-₹$formatted" else "₹$formatted"
    }

    /** Formats compact Indian Rupees: ₹18.50L, ₹1.24Cr, ₹72,000 */
    fun formatInrCompact(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000.0 -> "${sign}₹${String.format(Locale.US, "%.2f", absVal / 10_000_000.0)}Cr"
            absVal >= 100_000.0 -> "${sign}₹${String.format(Locale.US, "%.2f", absVal / 100_000.0)}L"
            else -> formatInr(amount)
        }
    }

    fun formatQty(value: Double, decimals: Int = 1): String {
        return if (value % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", value)
        } else {
            String.format(Locale.US, "%,.${decimals}f", value)
        }
    }

    /** Illustrative local market rate table (Shivamogga, Karnataka) — clearly marked as sample rates */
    fun defaultSampleMaterialRates(userId: String = ""): List<MaterialRateRecord> = listOf(
        MaterialRateRecord(
            id = "rate_cement",
            userId = userId,
            name = "Cement (OPC 53 / PPC 50kg)",
            category = "Structure",
            unit = "Bag",
            materialRate = 395.0,
            labourRate = 0.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_steel",
            userId = userId,
            name = "TMT Steel Bars (Fe-550D)",
            category = "Structure",
            unit = "kg",
            materialRate = 68.0,
            labourRate = 12.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_sand",
            userId = userId,
            name = "M-Sand / River Sand",
            category = "Structure",
            unit = "cu.ft",
            materialRate = 58.0,
            labourRate = 0.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_aggregate",
            userId = userId,
            name = "20mm Crushed Aggregate (Jelly)",
            category = "Structure",
            unit = "cu.ft",
            materialRate = 46.0,
            labourRate = 0.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_bricks",
            userId = userId,
            name = "Red Clay Bricks / Solid Blocks",
            category = "Masonry",
            unit = "Nos",
            materialRate = 9.5,
            labourRate = 3.5,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_blocks",
            userId = userId,
            name = "6-inch Concrete Solid Blocks",
            category = "Masonry",
            unit = "Nos",
            materialRate = 48.0,
            labourRate = 14.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_tiles",
            userId = userId,
            name = "Vitrified Flooring Tiles (2x2 ft)",
            category = "Finishing",
            unit = "sq.ft",
            materialRate = 75.0,
            labourRate = 42.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_paint",
            userId = userId,
            name = "Interior & Exterior Emulsion Paint",
            category = "Finishing",
            unit = "sq.ft",
            materialRate = 16.0,
            labourRate = 14.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_electrical",
            userId = userId,
            name = "Electrical Wiring, Conduits & DB",
            category = "MEP Services",
            unit = "sq.ft",
            materialRate = 92.0,
            labourRate = 48.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        ),
        MaterialRateRecord(
            id = "rate_plumbing",
            userId = userId,
            name = "Plumbing CPVC/PVC & Sanitary Fixtures",
            category = "MEP Services",
            unit = "sq.ft",
            materialRate = 105.0,
            labourRate = 55.0,
            location = "Shivamogga, Karnataka",
            sampleRate = true
        )
    )

    private fun findRate(rates: List<MaterialRateRecord>, keyword: String, fallbackMat: Double, fallbackLab: Double): Pair<Double, Double> {
        val found = rates.firstOrNull { it.name.contains(keyword, ignoreCase = true) }
        return if (found != null) found.materialRate to found.labourRate else fallbackMat to fallbackLab
    }

    /**
     * Deterministic Quantity & Cost Calculation Engine.
     * Computes all 11 construction work elements with transparent formulas and editable assumptions.
     */
    fun calculateEstimate(
        builtUpAreaSqFt: Double,
        floors: Int,
        quality: ConstructionQuality,
        buildingType: BuildingType,
        rates: List<MaterialRateRecord>,
        assumptions: EngineeringAssumptions = EngineeringAssumptions()
    ): EstimateCalculationResult {
        val safeArea = builtUpAreaSqFt.coerceAtLeast(100.0)
        val safeFloors = floors.coerceIn(1, 10)
        val structMult = buildingType.structuralMultiplier
        val finishMult = quality.finishMultiplier
        val floorSteelBonus = 1.0 + (safeFloors - 1) * 0.08

        val (cementRate, _) = findRate(rates, "Cement", 395.0, 0.0)
        val (steelRate, steelLab) = findRate(rates, "Steel", 68.0, 12.0)
        val (sandRate, _) = findRate(rates, "Sand", 58.0, 0.0)
        val (aggRate, _) = findRate(rates, "Aggregate", 46.0, 0.0)
        val (brickRate, brickLab) = findRate(rates, "Brick", 9.5, 3.5)
        val (tileRate, tileLab) = findRate(rates, "Tile", 75.0, 42.0)
        val (paintRate, paintLab) = findRate(rates, "Paint", 16.0, 14.0)
        val (elecRate, elecLab) = findRate(rates, "Electrical", 92.0, 48.0)
        val (plumbRate, plumbLab) = findRate(rates, "Plumbing", 105.0, 55.0)

        // 1. Excavation (Earthwork for footings & plinth trenches)
        val footprintSqFt = safeArea / safeFloors
        val excavationCuM = (footprintSqFt / 100.0) * assumptions.excavationCuMPer100SqFt * structMult
        val excavationMat = 0.0
        val excavationLab = excavationCuM * 420.0

        // 2. Concrete Volume (M20 RCC footings, columns, beams, slab)
        val concreteCuM = (safeArea / 100.0) * assumptions.concreteCuMPer100SqFt * structMult
        val concreteFormworkLab = concreteCuM * 1850.0 // centering, shuttering & concreting labour

        // 3. Cement Quantity (Bags of 50 kg)
        val cementBags = ceil(safeArea * assumptions.cementBagsPerSqFt * structMult)
        val cementMat = cementBags * cementRate

        // 4. Sand Quantity (cu.ft)
        val sandCuFt = (safeArea * assumptions.sandCuFtPerSqFt * structMult).roundToInt().toDouble()
        val sandMat = sandCuFt * sandRate

        // 5. Coarse Aggregate (cu.ft)
        val aggCuFt = (safeArea * assumptions.aggregateCuFtPerSqFt * structMult).roundToInt().toDouble()
        val aggMat = aggCuFt * aggRate

        // 6. Steel Reinforcement (kg)
        val effectiveSteelPerSqFt = (if (assumptions.steelKgPerSqFt != 4.0) assumptions.steelKgPerSqFt else quality.steelKgPerSqFt) * floorSteelBonus * structMult
        val steelKg = (safeArea * effectiveSteelPerSqFt).roundToInt().toDouble()
        val steelMat = steelKg * steelRate
        val steelLabTotal = steelKg * steelLab

        // 7. Bricks / Masonry Units (Nos)
        val bricksNos = (safeArea * assumptions.bricksPerSqFt).roundToInt().toDouble()
        val bricksMat = bricksNos * brickRate
        val bricksLabTotal = bricksNos * brickLab

        // 8. Plastering Area (Internal 12mm + External 15mm)
        val plasterSqFt = (safeArea * assumptions.plasterMultiplier).roundToInt().toDouble()
        val plasterMat = plasterSqFt * 12.0 // bonding agents, scaffolding & curing sundries
        val plasterLab = plasterSqFt * 28.0

        // 9. Flooring Area (Carpet + 8% wastage)
        val flooringSqFt = (safeArea * assumptions.flooringFactor * 1.08).roundToInt().toDouble()
        val flooringMat = flooringSqFt * tileRate * finishMult
        val flooringLab = flooringSqFt * tileLab

        // 10. Painting Area (2 coats putty + primer + emulsion)
        val paintSqFt = (safeArea * assumptions.paintAreaMultiplier).roundToInt().toDouble()
        val paintMat = paintSqFt * paintRate * finishMult
        val paintLabTotal = paintSqFt * paintLab

        // 11. Doors, Windows, Electrical & Plumbing Finishing Package
        val elecMat = safeArea * elecRate * finishMult
        val elecLabTotal = safeArea * elecLab
        val plumbMat = safeArea * plumbRate * finishMult
        val plumbLabTotal = safeArea * plumbLab
        val doorsWindowsMat = safeArea * 155.0 * finishMult
        val doorsWindowsLab = safeArea * 45.0

        // 12. General Mason / Site Supervision & Misc Civil Labour
        val coreLabourDays = ceil(safeArea * 0.18).toInt() // ~0.18 man-days per sq ft for civil supervision/curing/misc
        val siteMiscLabour = safeArea * (assumptions.labourRatePerSqFt * 0.28)

        val items = listOf(
            QuantityBreakdownItem(
                id = "q_excavation",
                name = "Excavation & Earthwork",
                category = "Substructure",
                formula = "(Footprint / 100) × ${assumptions.excavationCuMPer100SqFt} m³ × Type Factor",
                inputMeasurements = "Footprint: ${formatQty(footprintSqFt, 0)} sq ft ($safeFloors floor)",
                quantity = (excavationCuM * 10).roundToInt() / 10.0,
                unit = "m³",
                assumptions = "1.5m footing depth in ordinary soil; mechanical + manual trenching @ ₹420/m³",
                materialUnitRate = 0.0,
                labourUnitRate = 420.0,
                materialAmount = excavationMat,
                labourAmount = excavationLab
            ),
            QuantityBreakdownItem(
                id = "q_concrete",
                name = "RCC Concrete Work (M20 Shuttering & Pour)",
                category = "Structure",
                formula = "(Built-up Area / 100) × ${assumptions.concreteCuMPer100SqFt} m³",
                inputMeasurements = "Built-up Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = (concreteCuM * 10).roundToInt() / 10.0,
                unit = "m³",
                assumptions = "M20 (1:1.5:3) footings, columns, beams & 125mm slab; ingredients itemized below",
                materialUnitRate = 0.0,
                labourUnitRate = 1850.0,
                materialAmount = 0.0,
                labourAmount = concreteFormworkLab
            ),
            QuantityBreakdownItem(
                id = "q_cement",
                name = "Cement (50 kg Bags)",
                category = "Structure",
                formula = "Built-up Area × ${assumptions.cementBagsPerSqFt} bags/sq ft",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = cementBags,
                unit = "Bags",
                assumptions = "Covers RCC M20 concrete, brick mortar (1:6) & plastering (1:5); rate ₹${cementRate.roundToInt()}/bag",
                materialUnitRate = cementRate,
                labourUnitRate = 0.0,
                materialAmount = cementMat,
                labourAmount = 0.0
            ),
            QuantityBreakdownItem(
                id = "q_sand",
                name = "Sand (M-Sand & Plastering Sand)",
                category = "Structure",
                formula = "Built-up Area × ${assumptions.sandCuFtPerSqFt} cu.ft/sq ft",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = sandCuFt,
                unit = "cu.ft",
                assumptions = "Includes 1.54 dry-to-wet concrete factor + masonry & plastering mortar",
                materialUnitRate = sandRate,
                labourUnitRate = 0.0,
                materialAmount = sandMat,
                labourAmount = 0.0
            ),
            QuantityBreakdownItem(
                id = "q_aggregate",
                name = "Coarse Aggregate (20mm & 40mm)",
                category = "Structure",
                formula = "Built-up Area × ${assumptions.aggregateCuFtPerSqFt} cu.ft/sq ft",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = aggCuFt,
                unit = "cu.ft",
                assumptions = "PCC bed + RCC footings, columns, beams, lintels & roof slab",
                materialUnitRate = aggRate,
                labourUnitRate = 0.0,
                materialAmount = aggMat,
                labourAmount = 0.0
            ),
            QuantityBreakdownItem(
                id = "q_steel",
                name = "TMT Reinforcement Steel (Fe-550D)",
                category = "Structure",
                formula = "Area × ${String.format(Locale.US, "%.2f", effectiveSteelPerSqFt)} kg/sq ft",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft, ${quality.label}, $safeFloors fl",
                quantity = steelKg,
                unit = "kg",
                assumptions = "Includes 8% cutting/lapping wastage + bar-bending labour @ ₹${steelLab.roundToInt()}/kg",
                materialUnitRate = steelRate,
                labourUnitRate = steelLab,
                materialAmount = steelMat,
                labourAmount = steelLabTotal
            ),
            QuantityBreakdownItem(
                id = "q_bricks",
                name = "Brick / Block Masonry Walls",
                category = "Masonry",
                formula = "Built-up Area × ${assumptions.bricksPerSqFt} Nos/sq ft",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft (230mm ext / 115mm int)",
                quantity = bricksNos,
                unit = "Nos",
                assumptions = "Deductions made for standard 15% door/window openings; mason labour included",
                materialUnitRate = brickRate,
                labourUnitRate = brickLab,
                materialAmount = bricksMat,
                labourAmount = bricksLabTotal
            ),
            QuantityBreakdownItem(
                id = "q_plastering",
                name = "Internal & External Plastering",
                category = "Finishing",
                formula = "Built-up Area × ${assumptions.plasterMultiplier} sq ft factor",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft (walls + ceiling)",
                quantity = plasterSqFt,
                unit = "sq.ft",
                assumptions = "12mm internal CM 1:5 + 15mm external CM 1:4; cement & sand counted in core items",
                materialUnitRate = 12.0,
                labourUnitRate = 28.0,
                materialAmount = plasterMat,
                labourAmount = plasterLab
            ),
            QuantityBreakdownItem(
                id = "q_flooring",
                name = "Flooring, Skirting & Dado Tiles",
                category = "Finishing",
                formula = "Area × ${assumptions.flooringFactor} × 1.08 (8% wastage)",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft (${quality.label} tier)",
                quantity = flooringSqFt,
                unit = "sq.ft",
                assumptions = "Tile adhesive/mortar bed + laying labour @ ₹${tileLab.roundToInt()}/sq.ft",
                materialUnitRate = (tileRate * finishMult).roundToInt().toDouble(),
                labourUnitRate = tileLab,
                materialAmount = flooringMat,
                labourAmount = flooringLab
            ),
            QuantityBreakdownItem(
                id = "q_painting",
                name = "Putty, Primer & Emulsion Painting",
                category = "Finishing",
                formula = "Built-up Area × ${assumptions.paintAreaMultiplier} sq ft factor",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = paintSqFt,
                unit = "sq.ft",
                assumptions = "2 coats wall putty + 1 primer + 2 coats emulsion paint",
                materialUnitRate = (paintRate * finishMult).roundToInt().toDouble(),
                labourUnitRate = paintLab,
                materialAmount = paintMat,
                labourAmount = paintLabTotal
            ),
            QuantityBreakdownItem(
                id = "q_mep_doors",
                name = "Electrical, Plumbing, Doors & Windows",
                category = "MEP & Joinery",
                formula = "Area × (Elec + Plumb + Joinery ${quality.label} rates)",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = safeArea,
                unit = "sq.ft",
                assumptions = "Concealed FR copper wiring, CPVC/PVC plumbing, main teak door & UPVC/wood windows",
                materialUnitRate = ((elecMat + plumbMat + doorsWindowsMat) / safeArea).roundToInt().toDouble(),
                labourUnitRate = ((elecLabTotal + plumbLabTotal + doorsWindowsLab) / safeArea).roundToInt().toDouble(),
                materialAmount = elecMat + plumbMat + doorsWindowsMat,
                labourAmount = elecLabTotal + plumbLabTotal + doorsWindowsLab
            ),
            QuantityBreakdownItem(
                id = "q_labour_supervision",
                name = "Site Curing, Backfilling & Misc Civil Labour",
                category = "Labour",
                formula = "Area × 0.18 man-days (~$coreLabourDays man-days)",
                inputMeasurements = "Area: ${formatQty(safeArea, 0)} sq ft",
                quantity = coreLabourDays.toDouble(),
                unit = "Man-Days",
                assumptions = "Water curing, scaffolding shifting, anti-termite & site housekeeping labour",
                materialUnitRate = 0.0,
                labourUnitRate = (siteMiscLabour / coreLabourDays).roundToInt().toDouble(),
                materialAmount = 0.0,
                labourAmount = siteMiscLabour
            )
        )

        val totalMaterial = items.sumOf { it.materialAmount }
        val totalLabour = items.sumOf { it.labourAmount }
        val subtotal = totalMaterial + totalLabour
        val contingency = subtotal * (assumptions.contingencyPercent / 100.0)
        val gst = subtotal * (assumptions.gstPercent / 100.0)
        val grandTotal = subtotal + contingency + gst
        val costPerSqFt = grandTotal / safeArea
        val finishingAndServices = items.filter { it.category == "Finishing" || it.category == "MEP & Joinery" }.sumOf { it.totalAmount }

        return EstimateCalculationResult(
            builtUpAreaSqFt = safeArea,
            quality = quality,
            buildingType = buildingType,
            floors = safeFloors,
            quantities = items,
            totalMaterialCost = totalMaterial,
            totalLabourCost = totalLabour,
            finishingAndServicesCost = finishingAndServices,
            subtotalBeforeTax = subtotal,
            contingencyAmount = contingency,
            gstAmount = gst,
            grandTotal = grandTotal,
            costPerSqFt = costPerSqFt
        )
    }

    fun buildBoqItemsFromEstimate(
        userId: String,
        projectId: String,
        result: EstimateCalculationResult,
        demoData: Boolean = false
    ): List<BoqItemRecord> {
        return result.quantities.mapIndexed { idx, item ->
            BoqItemRecord(
                id = "${projectId}_boq_${idx + 1}",
                userId = userId,
                projectId = projectId,
                itemNumber = idx + 1,
                category = item.category,
                description = item.name,
                quantity = item.quantity,
                unit = item.unit,
                materialRate = item.materialUnitRate,
                labourRate = item.labourUnitRate,
                totalAmount = item.totalAmount,
                formulaNote = item.formula,
                demoData = demoData
            )
        }
    }

    /** Sample Demo Residential House (1,200 sq ft, 1 Floor, Standard, Shivamogga, Karnataka) */
    fun createDemoResidentialProject(userId: String, rates: List<MaterialRateRecord> = defaultSampleMaterialRates(userId)): Triple<ProjectRecord, List<BoqItemRecord>, List<QuotationRecord>> {
        val estimate = calculateEstimate(
            builtUpAreaSqFt = 1200.0,
            floors = 1,
            quality = ConstructionQuality.STANDARD,
            buildingType = BuildingType.RESIDENTIAL,
            rates = rates
        )
        val projectId = "demo_residential_house"
        val project = ProjectRecord(
            id = projectId,
            userId = userId,
            name = "Demo Residential House",
            buildingType = BuildingType.RESIDENTIAL.name,
            location = "Shivamogga, Karnataka, India",
            plotAreaSqFt = 1500.0,
            builtUpAreaSqFt = 1200.0,
            floors = 1,
            bedrooms = 3,
            bathrooms = 2,
            quality = ConstructionQuality.STANDARD.name,
            expectedBudget = 2200000.0,
            stage = "BOQ & Estimation Ready",
            status = ProjectStatus.COMPLETED.name,
            estimatedMaterialCost = estimate.totalMaterialCost,
            estimatedLabourCost = estimate.totalLabourCost,
            estimatedOtherCost = estimate.contingencyAmount + estimate.gstAmount,
            estimatedTotalCost = estimate.grandTotal,
            costPerSqFt = estimate.costPerSqFt,
            actualSpent = estimate.grandTotal * 0.42,
            gstPercent = 0.0,
            contingencyPercent = 5.0,
            thumbnailKey = "villa",
            demoData = true
        )
        val boqItems = buildBoqItemsFromEstimate(userId, projectId, estimate, demoData = true)
        val baseTotal = estimate.grandTotal
        val quotations = listOf(
            QuotationRecord(
                id = "demo_quote_1",
                userId = userId,
                projectId = projectId,
                contractorName = "A1 Builders",
                totalCost = (baseTotal * 0.96).roundToLong().toDouble(),
                materialCost = (estimate.totalMaterialCost * 0.97).roundToLong().toDouble(),
                labourCost = (estimate.totalLabourCost * 0.95).roundToLong().toDouble(),
                completionDays = 165,
                warrantyYears = 2,
                includedWork = "Excavation, RCC M20, Red Bricks, Plastering, Vitrified Tiles, CPVC Plumbing, Concealed Wiring",
                excludedWork = "Compound wall, Borewell, Modular kitchen woodwork, Plan sanction fees",
                paymentTerms = "15% Advance • 25% Plinth • 25% Slab • 20% Plaster • 15% Handover",
                demoData = true
            ),
            QuotationRecord(
                id = "demo_quote_2",
                userId = userId,
                projectId = projectId,
                contractorName = "Sri Constructions",
                totalCost = (baseTotal * 1.03).roundToLong().toDouble(),
                materialCost = (estimate.totalMaterialCost * 1.04).roundToLong().toDouble(),
                labourCost = (estimate.totalLabourCost * 1.02).roundToLong().toDouble(),
                completionDays = 150,
                warrantyYears = 3,
                includedWork = "Full Civil, Waterproofing, Anti-Termite, Teak Main Door, Premium Electrical & Sanitary, Elevation Paint",
                excludedWork = "Borewell, Interior wardrobes, BESCOM/MESCOM deposit",
                paymentTerms = "10% Advance • 30% Foundation • 30% Roof • 20% Finishing • 10% Handover",
                demoData = true
            ),
            QuotationRecord(
                id = "demo_quote_3",
                userId = userId,
                projectId = projectId,
                contractorName = "Dream Build",
                totalCost = (baseTotal * 0.89).roundToLong().toDouble(),
                materialCost = (estimate.totalMaterialCost * 0.88).roundToLong().toDouble(),
                labourCost = (estimate.totalLabourCost * 0.91).roundToLong().toDouble(),
                completionDays = 195,
                warrantyYears = 1,
                includedWork = "Basic Civil Structure, Concrete Blocks, Plastering, Standard Ceramic Flooring",
                excludedWork = "Painting, Sanitary fittings, Electrical fixtures, Compound wall, Waterproofing, Staircase railing",
                paymentTerms = "25% Advance • 35% Plinth & Slab • 40% Finishing",
                demoData = true
            )
        )
        return Triple(project, boqItems, quotations)
    }

    fun createAdditionalDemoProjects(userId: String, rates: List<MaterialRateRecord>): List<ProjectRecord> {
        val farmEst = calculateEstimate(850.0, 1, ConstructionQuality.BASIC, BuildingType.FARM_HOUSE, rates)
        val shopEst = calculateEstimate(1100.0, 2, ConstructionQuality.STANDARD, BuildingType.COMMERCIAL, rates)
        return listOf(
            ProjectRecord(
                id = "demo_farm_house",
                userId = userId,
                name = "Farm House (Demo)",
                buildingType = BuildingType.FARM_HOUSE.name,
                location = "Thirthahalli, Karnataka",
                plotAreaSqFt = 2400.0,
                builtUpAreaSqFt = 850.0,
                floors = 1,
                bedrooms = 2,
                bathrooms = 2,
                quality = ConstructionQuality.BASIC.name,
                expectedBudget = 1400000.0,
                stage = "Superstructure Masonry",
                status = ProjectStatus.IN_PROGRESS.name,
                estimatedMaterialCost = farmEst.totalMaterialCost,
                estimatedLabourCost = farmEst.totalLabourCost,
                estimatedOtherCost = farmEst.contingencyAmount,
                estimatedTotalCost = farmEst.grandTotal,
                costPerSqFt = farmEst.costPerSqFt,
                actualSpent = farmEst.grandTotal * 0.55,
                gstPercent = 0.0,
                contingencyPercent = 5.0,
                thumbnailKey = "farm",
                demoData = true
            ),
            ProjectRecord(
                id = "demo_shop_building",
                userId = userId,
                name = "Shop Building (Demo)",
                buildingType = BuildingType.COMMERCIAL.name,
                location = "Shivamogga Main Road, Karnataka",
                plotAreaSqFt = 1000.0,
                builtUpAreaSqFt = 1100.0,
                floors = 2,
                bedrooms = 0,
                bathrooms = 2,
                quality = ConstructionQuality.STANDARD.name,
                expectedBudget = 2400000.0,
                stage = "Foundation Planning",
                status = ProjectStatus.PLANNING.name,
                estimatedMaterialCost = shopEst.totalMaterialCost,
                estimatedLabourCost = shopEst.totalLabourCost,
                estimatedOtherCost = shopEst.contingencyAmount,
                estimatedTotalCost = shopEst.grandTotal,
                costPerSqFt = shopEst.costPerSqFt,
                actualSpent = 185000.0,
                gstPercent = 0.0,
                contingencyPercent = 5.0,
                thumbnailKey = "shop",
                demoData = true
            )
        )
    }

    fun createDemoExpenses(userId: String, projectId: String): List<ExpenseRecord> = listOf(
        ExpenseRecord(
            id = "demo_exp_1",
            userId = userId,
            projectId = projectId,
            title = "Excavation & Footing PCC Concrete",
            category = "Substructure",
            amount = 245000.0,
            dateLabel = "12 Oct 2026",
            notes = "JCB trenching + 40mm jelly PCC bed",
            demoData = true
        ),
        ExpenseRecord(
            id = "demo_exp_2",
            userId = userId,
            projectId = projectId,
            title = "TMT Steel Lot 1 (Fe-550D — 2.5 Tons)",
            category = "Materials",
            amount = 172500.0,
            dateLabel = "28 Oct 2026",
            notes = "12mm & 16mm columns + 8mm stirrups",
            demoData = true
        ),
        ExpenseRecord(
            id = "demo_exp_3",
            userId = userId,
            projectId = projectId,
            title = "OPC 53 Cement (220 Bags) + M-Sand",
            category = "Materials",
            amount = 158000.0,
            dateLabel = "09 Nov 2026",
            notes = "Delivered to Shivamogga site",
            demoData = true
        ),
        ExpenseRecord(
            id = "demo_exp_4",
            userId = userId,
            projectId = projectId,
            title = "Plinth Beam Shuttering & Bar Bending",
            category = "Labour",
            amount = 118000.0,
            dateLabel = "21 Nov 2026",
            notes = "Mason & bar bender stage payment",
            demoData = true
        )
    )

    // =========================================================================
    // INDEPENDENT DETERMINISTIC COST & QUANTITY CALCULATORS (9 CALCULATORS)
    // =========================================================================

    fun calculateConcrete(lengthM: Double, widthM: Double, thicknessM: Double, grade: String = "M20"): CalculatorOutput {
        val wetVol = (lengthM * widthM * thicknessM).coerceAtLeast(0.0)
        val dryVol = wetVol * 1.54
        val (cPart, sPart, aPart) = when (grade) {
            "M15" -> Triple(1.0, 2.0, 4.0)
            "M25" -> Triple(1.0, 1.0, 2.0)
            else -> Triple(1.0, 1.5, 3.0) // M20 default
        }
        val sumParts = cPart + sPart + aPart
        val cementVol = (cPart / sumParts) * dryVol
        val cementBags = ceil(cementVol / 0.0347)
        val sandCuFt = ((sPart / sumParts) * dryVol) * 35.3147
        val aggCuFt = ((aPart / sumParts) * dryVol) * 35.3147

        return CalculatorOutput(
            primaryLabel = "Concrete Volume ($grade)",
            primaryValue = "${String.format(Locale.US, "%.2f", wetVol)} m³",
            secondaryValue = "≈ ${cementBags.toInt()} Bags Cement",
            formula = "Wet Vol = L × W × H | Dry Vol = Wet × 1.54 | Ratio ${cPart.toInt()}:$sPart:${aPart.toInt()}",
            inputsUsed = "L = ${formatQty(lengthM, 2)} m, W = ${formatQty(widthM, 2)} m, H = ${formatQty(thicknessM, 2)} m",
            assumptions = "1 cement bag (50 kg) = 0.0347 m³; Dry factor = 1.54 for shrinkage & voids.",
            breakdownItems = listOf(
                "Dry Volume" to "${String.format(Locale.US, "%.2f", dryVol)} m³",
                "Cement (50 kg)" to "${cementBags.toInt()} Bags",
                "Sand" to "${formatQty(sandCuFt, 1)} cu.ft",
                "Coarse Aggregate" to "${formatQty(aggCuFt, 1)} cu.ft"
            )
        )
    }

    fun calculateCement(volumeCuM: Double, mixRatio: String = "1:1.5:3", bagRate: Double = 395.0): CalculatorOutput {
        val dryVol = (volumeCuM * 1.54).coerceAtLeast(0.0)
        val totalParts = when (mixRatio) {
            "1:2:4" -> 7.0
            "1:1:2" -> 4.0
            "1:4" -> 5.0
            "1:6" -> 7.0
            else -> 5.5
        }
        val cementVol = dryVol / totalParts
        val bags = ceil(cementVol / 0.0347)
        val weightKg = bags * 50.0
        val cost = bags * bagRate
        return CalculatorOutput(
            primaryLabel = "Cement Required",
            primaryValue = "${bags.toInt()} Bags",
            secondaryValue = "Est. Cost ${formatInr(cost)} (${weightKg.toInt()} kg)",
            formula = "Bags = ((Volume × 1.54) ÷ $totalParts) ÷ 0.0347 m³/bag",
            inputsUsed = "Wet Vol = ${formatQty(volumeCuM, 2)} m³, Mix = $mixRatio, Rate = ${formatInr(bagRate)}/bag",
            assumptions = "Standard 50 kg bag = 1440 kg/m³ bulk density (0.0347 m³).",
            breakdownItems = listOf(
                "Dry Volume" to "${String.format(Locale.US, "%.2f", dryVol)} m³",
                "Total Weight" to "${formatQty(weightKg, 0)} kg",
                "Estimated Cost" to formatInr(cost)
            )
        )
    }

    fun calculateSteel(diameterMm: Double, lengthPerBarM: Double, barCount: Int, ratePerKg: Double = 68.0): CalculatorOutput {
        val unitWeightPerM = (diameterMm * diameterMm) / 162.2
        val totalLengthM = (lengthPerBarM * barCount).coerceAtLeast(0.0)
        val totalKg = unitWeightPerM * totalLengthM
        val totalCost = totalKg * ratePerKg
        return CalculatorOutput(
            primaryLabel = "Steel Weight (${diameterMm.toInt()} mm)",
            primaryValue = "${String.format(Locale.US, "%.1f", totalKg)} kg",
            secondaryValue = "Est. Cost ${formatInr(totalCost)}",
            formula = "Weight = (D² ÷ 162.2) × Length (m) × Bars",
            inputsUsed = "Dia = ${diameterMm.toInt()} mm, Length = ${formatQty(lengthPerBarM, 2)} m × $barCount bars",
            assumptions = "Steel density = 7850 kg/m³ (IS 1786). Add 5–8% extra for lapping & bends.",
            breakdownItems = listOf(
                "Unit Weight" to "${String.format(Locale.US, "%.3f", unitWeightPerM)} kg/m",
                "Total Bar Length" to "${formatQty(totalLengthM, 1)} m",
                "Weight in Metric Tons" to "${String.format(Locale.US, "%.3f", totalKg / 1000.0)} MT",
                "Estimated Cost" to formatInr(totalCost)
            )
        )
    }

    fun calculateBricks(wallLengthFt: Double, wallHeightFt: Double, wallThicknessInch: Double = 9.0, ratePerBrick: Double = 9.5): CalculatorOutput {
        val volCuFt = (wallLengthFt * wallHeightFt * (wallThicknessInch / 12.0)).coerceAtLeast(0.0)
        val volCuM = volCuFt / 35.3147
        // Standard modular Indian brick with 10mm mortar = 0.20 × 0.10 × 0.10 = 0.002 m³ -> 500 bricks/m³
        val bricks = ceil(volCuM * 500.0 * 1.05) // includes 5% breakage wastage
        val mortarCuM = volCuM * 0.28 * 1.33 // dry mortar
        val cementBags = ceil((mortarCuM / 7.0) / 0.0347) // 1:6 mortar
        val sandCuFt = (mortarCuM * (6.0 / 7.0)) * 35.3147
        val estCost = bricks * ratePerBrick
        return CalculatorOutput(
            primaryLabel = "Bricks Required",
            primaryValue = "${formatQty(bricks, 0)} Nos",
            secondaryValue = "Est. Bricks Cost ${formatInr(estCost)}",
            formula = "Bricks = (L × H × T in m³) × 500 × 1.05 (5% wastage)",
            inputsUsed = "Wall ${formatQty(wallLengthFt, 1)} ft × ${formatQty(wallHeightFt, 1)} ft × ${wallThicknessInch.toInt()}\" thick",
            assumptions = "Standard Indian brick (190×90×90 mm) with 10mm 1:6 cement mortar & 5% breakage.",
            breakdownItems = listOf(
                "Wall Volume" to "${String.format(Locale.US, "%.2f", volCuM)} m³",
                "Mortar Cement (1:6)" to "${cementBags.toInt()} Bags",
                "Mortar Sand" to "${formatQty(sandCuFt, 1)} cu.ft",
                "Bricks Cost" to formatInr(estCost)
            )
        )
    }

    fun calculateSand(lengthFt: Double, widthFt: Double, depthFt: Double, ratePerCuFt: Double = 58.0): CalculatorOutput {
        val volCuFt = (lengthFt * widthFt * depthFt).coerceAtLeast(0.0)
        val brass = volCuFt / 100.0
        val cuM = volCuFt / 35.3147
        val tons = cuM * 1.60
        val estCost = volCuFt * ratePerCuFt
        return CalculatorOutput(
            primaryLabel = "Sand Quantity",
            primaryValue = "${formatQty(volCuFt, 1)} cu.ft",
            secondaryValue = "${String.format(Locale.US, "%.2f", brass)} Brass • ${formatInr(estCost)}",
            formula = "Volume = L × W × D (cu.ft) | 1 Brass = 100 cu.ft | 1 m³ ≈ 1.60 Tons",
            inputsUsed = "${formatQty(lengthFt, 1)} × ${formatQty(widthFt, 1)} × ${formatQty(depthFt, 2)} ft",
            assumptions = "Dry M-Sand/River sand bulk density ~1600 kg/m³. Rate ${formatInr(ratePerCuFt)}/cu.ft.",
            breakdownItems = listOf(
                "Volume (m³)" to "${String.format(Locale.US, "%.2f", cuM)} m³",
                "In Brass" to "${String.format(Locale.US, "%.2f", brass)} Brass",
                "Approx. Weight" to "${String.format(Locale.US, "%.2f", tons)} Tons",
                "Estimated Cost" to formatInr(estCost)
            )
        )
    }

    fun calculatePaint(areaSqFt: Double, coats: Int = 2, coverageSqFtPerL: Double = 110.0, ratePerLitre: Double = 360.0): CalculatorOutput {
        val safeArea = areaSqFt.coerceAtLeast(0.0)
        val safeCoats = coats.coerceIn(1, 4)
        val safeCov = coverageSqFtPerL.coerceAtLeast(40.0)
        val litres = ceil((safeArea * safeCoats) / safeCov)
        val primerLitres = ceil(safeArea / 130.0)
        val puttyKg = ceil(safeArea / 14.0)
        val totalCost = (litres * ratePerLitre) + (primerLitres * 210.0) + (puttyKg * 32.0)
        return CalculatorOutput(
            primaryLabel = "Emulsion Paint Needed",
            primaryValue = "${litres.toInt()} Litres",
            secondaryValue = "Est. Material Cost ${formatInr(totalCost)}",
            formula = "Litres = (Paint Area × Coats) ÷ Coverage (sq.ft/L)",
            inputsUsed = "Area = ${formatQty(safeArea, 0)} sq ft, $safeCoats coats, ${safeCov.toInt()} sq ft/L",
            assumptions = "Includes 1 coat wall primer (130 sq ft/L) & 2 coats putty (14 sq ft/kg).",
            breakdownItems = listOf(
                "Emulsion Paint" to "${litres.toInt()} L",
                "Wall Primer (1 Coat)" to "${primerLitres.toInt()} L",
                "Wall Putty (2 Coats)" to "${puttyKg.toInt()} kg",
                "Est. Paint Materials" to formatInr(totalCost)
            )
        )
    }

    fun calculateFlooring(lengthFt: Double, widthFt: Double, tileSizeFt: Double = 2.0, ratePerSqFt: Double = 75.0): CalculatorOutput {
        val netArea = (lengthFt * widthFt).coerceAtLeast(0.0)
        val areaWithWastage = netArea * 1.10
        val singleTileArea = (tileSizeFt * tileSizeFt).coerceAtLeast(0.5)
        val tilesCount = ceil(areaWithWastage / singleTileArea)
        val boxes = ceil(tilesCount / 4.0)
        val cost = areaWithWastage * ratePerSqFt
        return CalculatorOutput(
            primaryLabel = "Tiles Required (+10% Wastage)",
            primaryValue = "${tilesCount.toInt()} Tiles",
            secondaryValue = "${boxes.toInt()} Boxes • ${formatInr(cost)}",
            formula = "Tiles = (L × W × 1.10) ÷ (Tile Size²)",
            inputsUsed = "Room ${formatQty(lengthFt, 1)} × ${formatQty(widthFt, 1)} ft | Tile ${tileSizeFt}×${tileSizeFt} ft",
            assumptions = "Includes 10% skirting & corner cutting wastage; 4 tiles per box typical.",
            breakdownItems = listOf(
                "Net Floor Area" to "${formatQty(netArea, 1)} sq ft",
                "Order Area (+10%)" to "${formatQty(areaWithWastage, 1)} sq ft",
                "Tile Boxes (4/box)" to "${boxes.toInt()} Boxes",
                "Est. Tile Material" to formatInr(cost)
            )
        )
    }

    fun calculateLabour(builtUpAreaSqFt: Double, ratePerSqFt: Double = 380.0): CalculatorOutput {
        val safeArea = builtUpAreaSqFt.coerceAtLeast(0.0)
        val totalCost = safeArea * ratePerSqFt
        val masonDays = ceil(safeArea * 0.22).toInt()
        val helperDays = ceil(safeArea * 0.34).toInt()
        return CalculatorOutput(
            primaryLabel = "Estimated Labour Cost",
            primaryValue = formatInr(totalCost),
            secondaryValue = "$masonDays Mason + $helperDays Helper Days",
            formula = "Labour Cost = Built-up Area × Local Labour Rate (₹/sq ft)",
            inputsUsed = "Area = ${formatQty(safeArea, 0)} sq ft @ ${formatInr(ratePerSqFt)}/sq ft",
            assumptions = "Covers civil masonry, shuttering, bar bending, plastering & curing labour.",
            breakdownItems = listOf(
                "Skilled Mason Days" to "$masonDays Days",
                "Helper / Unskilled Days" to "$helperDays Days",
                "Approx. Crew Duration" to "${ceil((masonDays / 4.0)).toInt()} Work Days (4 Masons)",
                "Total Labour Budget" to formatInr(totalCost)
            )
        )
    }

    fun calculateCostPerSqFt(builtUpAreaSqFt: Double, quality: ConstructionQuality, floors: Int = 1): CalculatorOutput {
        val safeArea = builtUpAreaSqFt.coerceAtLeast(0.0)
        val floorAdj = 1.0 + (floors.coerceIn(1, 10) - 1) * 0.04
        val rate = quality.baseRatePerSqFt * floorAdj
        val total = safeArea * rate
        return CalculatorOutput(
            primaryLabel = "Thumb-Rule Project Cost",
            primaryValue = formatInrCompact(total),
            secondaryValue = "${formatInr(rate)} / sq ft (${quality.label})",
            formula = "Total = Built-up Area × Base Rate × Floor Factor (${String.format(Locale.US, "%.2f", floorAdj)})",
            inputsUsed = "${formatQty(safeArea, 0)} sq ft • ${quality.label} • $floors Floor(s)",
            assumptions = "Illustrative turnkey ballpark (${quality.description}). Generate full BOQ for item-wise precision.",
            breakdownItems = listOf(
                "Material Share (~58%)" to formatInr(total * 0.58),
                "Labour Share (~32%)" to formatInr(total * 0.32),
                "Contingency & Services (~10%)" to formatInr(total * 0.10),
                "Exact Total" to formatInr(total)
            )
        )
    }
}
