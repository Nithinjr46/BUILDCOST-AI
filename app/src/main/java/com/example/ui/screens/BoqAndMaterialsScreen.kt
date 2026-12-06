package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ConstructionEngine
import com.example.model.BoqItemRecord
import com.example.model.EngineeringAssumptions
import com.example.model.EstimateCalculationResult
import com.example.model.MaterialRateRecord
import com.example.model.ProjectRecord
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.EngineeringDisclaimerBanner
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft

@Composable
fun BoqAndMaterialsScreen(
    activeProject: ProjectRecord?,
    boqItems: List<BoqItemRecord>,
    materialRates: List<MaterialRateRecord>,
    activeEstimate: EstimateCalculationResult?,
    assumptions: EngineeringAssumptions,
    onAddBoqItem: (category: String, description: String, qty: Double, unit: String, matRate: Double, labRate: Double) -> Unit,
    onUpdateBoqItem: (BoqItemRecord) -> Unit,
    onDeleteBoqItem: (String) -> Unit,
    onUpdateTaxContingency: (gst: Double, contingency: Double) -> Unit,
    onUpdateMaterialRate: (MaterialRateRecord) -> Unit,
    onAddCustomMaterial: (name: String, category: String, unit: String, matRate: Double, labRate: Double, location: String) -> Unit,
    onUpdateAssumptions: (EngineeringAssumptions) -> Unit,
    onOpenPdfReport: () -> Unit
) {
    // 0 = BOQ, 1 = Materials Rate DB, 2 = Quantities & Formulas
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddBoqDialog by remember { mutableStateOf(false) }
    var editingBoqItem by remember { mutableStateOf<BoqItemRecord?>(null) }
    var showTaxDialog by remember { mutableStateOf(false) }
    var editingRate by remember { mutableStateOf<MaterialRateRecord?>(null) }
    var showAddRateDialog by remember { mutableStateOf(false) }
    var showAssumptionsDialog by remember { mutableStateOf(false) }

    val materialTotal = boqItems.sumOf { it.quantity * it.materialRate }
    val labourTotal = boqItems.sumOf { it.quantity * it.labourRate }
    val subtotal = materialTotal + labourTotal
    val gstPct = activeProject?.gstPercent ?: 0.0
    val contPct = activeProject?.contingencyPercent ?: 5.0
    val gstAmount = subtotal * (gstPct / 100.0)
    val contAmount = subtotal * (contPct / 100.0)
    val grandTotal = subtotal + gstAmount + contAmount

    val categories = boqItems.groupBy { it.category }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("boq_materials_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BOQ & Materials", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = activeProject?.let { "${it.name} • ${it.builtUpAreaSqFt.toInt()} sq ft" } ?: "Select a project",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeProject?.demoData == true) {
                    DemoDataBadge("Sample")
                }
            }
        }

        // Segmented Tabs (BOQ | Materials | Formulas)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("BOQ", "Materials", "Quantities").forEachIndexed { idx, title ->
                        val selected = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            color = if (selected) ConstructionOrange else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("boq_tab_${title.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==================== TAB 0: BILL OF QUANTITIES ====================
        if (selectedTab == 0) {
            item {
                BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Itemized Bill of Quantities", style = MaterialTheme.typography.titleMedium)
                            Row {
                                TextButton(onClick = { showTaxDialog = true }, modifier = Modifier.testTag("boq_tax_button")) {
                                    Text("Tax/Cont.")
                                }
                                TextButton(onClick = { showAddBoqDialog = true }, modifier = Modifier.testTag("boq_add_item_button")) {
                                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                                    Text("Add")
                                }
                            }
                        }

                        if (boqItems.isEmpty()) {
                            Text(
                                "No BOQ items yet. Tap 'Add' or create a New Estimate to auto-generate items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            // Column headers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Item", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.6f))
                                Text("Qty", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.75f))
                                Text("Amount", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider()

                            boqItems.forEach { item ->
                                val rowAmt = item.quantity * (item.materialRate + item.labourRate)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.6f)) {
                                        Text(
                                            text = "${item.itemNumber}. ${item.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.category} • Mat ${ConstructionEngine.formatInr(item.materialRate)} + Lab ${ConstructionEngine.formatInr(item.labourRate)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${ConstructionEngine.formatQty(item.quantity, 1)}\n${item.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = ConstructionEngine.formatInr(rowAmt),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary
                                        )
                                        Row {
                                            IconButton(
                                                onClick = { editingBoqItem = item },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Outlined.Edit, "Edit item", tint = SkyBlueAccent, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { onDeleteBoqItem(item.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, "Delete item", tint = CrimsonError, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }

            // Category Subtotals + Grand Total Card (Matching Reference Screen 6!)
            item {
                BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Category Subtotals", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        categories.forEach { (cat, list) ->
                            val catSum = list.sumOf { it.quantity * (it.materialRate + it.labourRate) }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(ConstructionEngine.formatInr(catSum), style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        SummaryLine("Total Material Cost", ConstructionEngine.formatInr(materialTotal))
                        SummaryLine("Total Labour Cost", ConstructionEngine.formatInr(labourTotal))
                        SummaryLine("Contingency (${contPct.toInt()}%)", ConstructionEngine.formatInr(contAmount))
                        if (gstPct > 0.0) {
                            SummaryLine("GST (${gstPct.toInt()}%)", ConstructionEngine.formatInr(gstAmount))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = ConstructionOrangeSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ConstructionOrange.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Grand Total", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                Text(
                                    text = ConstructionEngine.formatInr(grandTotal),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NavyPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showAddBoqDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Add Item") }
                            Button(
                                onClick = onOpenPdfReport,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("boq_download_pdf_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download PDF")
                            }
                        }
                    }
                }
            }
        }

        // ==================== TAB 1: EDITABLE MATERIAL RATE DATABASE ====================
        if (selectedTab == 1) {
            item {
                EngineeringDisclaimerBanner(
                    text = "Sample Illustrative Rates (Shivamogga, Karnataka) — Not live dealer feeds. Tap any material to edit rates; matching BOQ totals recalculate automatically!"
                )
            }
            item {
                OutlinedButton(
                    onClick = { showAddRateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_custom_material_button")
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Custom Material Rate")
                }
            }
            items(materialRates, key = { it.id.ifBlank { it.name } }) { rate ->
                BuildCostCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { editingRate = rate }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(rate.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (rate.sampleRate) {
                                    DemoDataBadge("Sample")
                                }
                            }
                            Text(
                                text = "${rate.category} • ${rate.location}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${ConstructionEngine.formatInr(rate.materialRate)} / ${rate.unit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ConstructionOrange
                            )
                            if (rate.labourRate > 0) {
                                Text(
                                    text = "+ Labour ${ConstructionEngine.formatInr(rate.labourRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyBlueAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==================== TAB 2: DETERMINISTIC QUANTITY ENGINE & FORMULAS ====================
        if (selectedTab == 2) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Deterministic Quantities", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showAssumptionsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("edit_assumptions_button")
                    ) {
                        Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Assumptions")
                    }
                }
            }
            item {
                EngineeringDisclaimerBanner(
                    text = "Preliminary quantities calculated deterministically in Kotlin (never AI-guessed). Engineer-approved structural drawings are required before purchasing."
                )
            }
            val quantities = activeEstimate?.quantities.orEmpty()
            items(quantities, key = { it.id }) { q ->
                BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(q.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                "${ConstructionEngine.formatQty(q.quantity, 1)} ${q.unit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ConstructionOrange
                            )
                        }
                        Surface(color = SkyBlueSoft, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Formula: ${q.formula}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = NavyPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Text("Inputs: ${q.inputMeasurements}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Assumptions: ${q.assumptions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Est. Cost: ${ConstructionEngine.formatInr(q.totalAmount)} (Mat ${ConstructionEngine.formatInr(q.materialAmount)} + Lab ${ConstructionEngine.formatInr(q.labourAmount)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // ==================== DIALOGS ====================

    if (showAddBoqDialog || editingBoqItem != null) {
        val editing = editingBoqItem
        var desc by remember(editing) { mutableStateOf(editing?.description ?: "") }
        var cat by remember(editing) { mutableStateOf(editing?.category ?: "Finishing") }
        var qtyTxt by remember(editing) { mutableStateOf(editing?.quantity?.toString() ?: "100") }
        var unit by remember(editing) { mutableStateOf(editing?.unit ?: "sq.ft") }
        var matTxt by remember(editing) { mutableStateOf(editing?.materialRate?.toString() ?: "50") }
        var labTxt by remember(editing) { mutableStateOf(editing?.labourRate?.toString() ?: "25") }

        AlertDialog(
            onDismissRequest = { showAddBoqDialog = false; editingBoqItem = null },
            title = { Text(if (editing == null) "Add BOQ Item" else "Edit BOQ Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Work Description") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtyTxt, onValueChange = { qtyTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = matTxt, onValueChange = { matTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Mat Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = labTxt, onValueChange = { labTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Lab Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = qtyTxt.toDoubleOrNull() ?: 0.0
                    val mr = matTxt.toDoubleOrNull() ?: 0.0
                    val lr = labTxt.toDoubleOrNull() ?: 0.0
                    if (desc.trim().length >= 2) {
                        if (editing == null) {
                            onAddBoqItem(cat.ifBlank { "General" }, desc.trim(), q, unit.ifBlank { "Nos" }, mr, lr)
                        } else {
                            onUpdateBoqItem(editing.copy(category = cat, description = desc.trim(), quantity = q, unit = unit, materialRate = mr, labourRate = lr, totalAmount = q * (mr + lr)))
                        }
                        showAddBoqDialog = false
                        editingBoqItem = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBoqDialog = false; editingBoqItem = null }) { Text("Cancel") }
            }
        )
    }

    if (showTaxDialog) {
        var gstTxt by remember { mutableStateOf(gstPct.toInt().toString()) }
        var contTxt by remember { mutableStateOf(contPct.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showTaxDialog = false },
            title = { Text("Tax & Contingency Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = gstTxt, onValueChange = { gstTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("GST % (0–28%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = contTxt, onValueChange = { contTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Contingency Buffer % (0–30%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateTaxContingency(
                        (gstTxt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 28.0),
                        (contTxt.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 30.0)
                    )
                    showTaxDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showTaxDialog = false }) { Text("Cancel") } }
        )
    }

    if (editingRate != null || showAddRateDialog) {
        val rate = editingRate
        var name by remember(rate) { mutableStateOf(rate?.name ?: "") }
        var cat by remember(rate) { mutableStateOf(rate?.category ?: "Civil") }
        var unit by remember(rate) { mutableStateOf(rate?.unit ?: "Bag") }
        var matRateTxt by remember(rate) { mutableStateOf(rate?.materialRate?.toString() ?: "") }
        var labRateTxt by remember(rate) { mutableStateOf(rate?.labourRate?.toString() ?: "0") }
        var loc by remember(rate) { mutableStateOf(rate?.location ?: "Shivamogga, Karnataka") }

        AlertDialog(
            onDismissRequest = { editingRate = null; showAddRateDialog = false },
            title = { Text(if (rate == null) "Add Custom Material" else "Edit Local Market Rate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Material Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = matRateTxt, onValueChange = { matRateTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Material Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = labRateTxt, onValueChange = { labRateTxt = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Labour Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("City / Market Location") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mr = matRateTxt.toDoubleOrNull() ?: 0.0
                    val lr = labRateTxt.toDoubleOrNull() ?: 0.0
                    if (name.trim().length >= 2) {
                        if (rate == null) {
                            onAddCustomMaterial(name.trim(), cat.ifBlank { "Civil" }, unit.ifBlank { "Nos" }, mr, lr, loc.trim())
                        } else {
                            onUpdateMaterialRate(rate.copy(name = name.trim(), category = cat, unit = unit, materialRate = mr, labourRate = lr, location = loc.trim(), sampleRate = false))
                        }
                        editingRate = null
                        showAddRateDialog = false
                    }
                }) { Text("Save & Sync BOQ") }
            },
            dismissButton = { TextButton(onClick = { editingRate = null; showAddRateDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAssumptionsDialog) {
        var cementF by remember { mutableStateOf(assumptions.cementBagsPerSqFt.toString()) }
        var steelF by remember { mutableStateOf(assumptions.steelKgPerSqFt.toString()) }
        var brickF by remember { mutableStateOf(assumptions.bricksPerSqFt.toString()) }
        var labourF by remember { mutableStateOf(assumptions.labourRatePerSqFt.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showAssumptionsDialog = false },
            title = { Text("Edit Engineering Assumptions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cementF, onValueChange = { cementF = it }, label = { Text("Cement (Bags / sq ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = steelF, onValueChange = { steelF = it }, label = { Text("Steel (kg / sq ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = brickF, onValueChange = { brickF = it }, label = { Text("Bricks (Nos / sq ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = labourF, onValueChange = { labourF = it }, label = { Text("Labour Rate (₹ / sq ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAssumptions(
                        assumptions.copy(
                            cementBagsPerSqFt = (cementF.toDoubleOrNull() ?: 0.42).coerceIn(0.2, 1.2),
                            steelKgPerSqFt = (steelF.toDoubleOrNull() ?: 4.0).coerceIn(2.0, 8.0),
                            bricksPerSqFt = (brickF.toDoubleOrNull() ?: 9.0).coerceIn(4.0, 20.0),
                            labourRatePerSqFt = (labourF.toDoubleOrNull() ?: 380.0).coerceIn(150.0, 1200.0)
                        )
                    )
                    showAssumptionsDialog = false
                }) { Text("Save Assumptions") }
            },
            dismissButton = { TextButton(onClick = { showAssumptionsDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
    }
}
