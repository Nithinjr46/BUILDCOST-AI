package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.engine.ConstructionEngine
import com.example.model.ProjectRecord
import com.example.model.QuotationRecord
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.skyBackdropBrush
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft

@Composable
fun QuotationsScreen(
    activeProject: ProjectRecord?,
    quotations: List<QuotationRecord>,
    isDark: Boolean,
    onAddQuotation: (
        contractorName: String,
        materialCost: Double,
        labourCost: Double,
        completionDays: Int,
        warrantyYears: Int,
        includedWork: String,
        excludedWork: String,
        paymentTerms: String
    ) -> Unit,
    onDeleteQuotation: (String) -> Unit,
    onAskAiCompare: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showDetailedCards by remember { mutableStateOf(true) }

    val minPriceQuote = remember(quotations) { quotations.minByOrNull { it.totalCost } }
    val longestWarrantyQuote = remember(quotations) { quotations.maxByOrNull { it.warrantyYears } }
    val fewestExclusionsQuote = remember(quotations) {
        quotations.minByOrNull { quote ->
            quote.excludedWork.split(",").count { it.trim().isNotEmpty() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skyBackdropBrush(isDark))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("quotations_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Column {
                            Text(
                                text = "Quotations",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = activeProject?.name ?: "Contractor Comparison",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_quotation_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Quote", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (quotations.any { it.demoData }) {
                item {
                    DemoDataBadge(label = "Sample Contractor Quotations — Add Your Own Quotes")
                }
            }

            if (quotations.isEmpty()) {
                item {
                    BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Balance,
                                contentDescription = null,
                                tint = ConstructionOrange,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No contractor quotations yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add 2 or more contractor bids to compare material vs labour costs, completion timelines, warranties, and missing scope items side by side.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Add First Quotation")
                            }
                        }
                    }
                }
            } else {
                // Side-by-Side Comparison Matrix Card (matches reference screen 8)
                item {
                    BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Side-by-Side Matrix",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            val hScroll = rememberScrollState()
                            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                                // Header row
                                Row(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Parameter",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(116.dp)
                                    )
                                    quotations.forEach { q ->
                                        Text(
                                            text = q.contractorName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .width(120.dp)
                                                .padding(horizontal = 4.dp)
                                        )
                                    }
                                }

                                MatrixRow(
                                    label = "Total Cost",
                                    values = quotations.map { ConstructionEngine.formatInrCompact(it.totalCost) },
                                    highlightIndices = setOfNotNull(
                                        quotations.indexOfFirst { it.id == minPriceQuote?.id }.takeIf { it >= 0 }
                                    ),
                                    boldValues = true
                                )
                                MatrixRow(
                                    label = "Materials",
                                    values = quotations.map { ConstructionEngine.formatInrCompact(it.materialCost) }
                                )
                                MatrixRow(
                                    label = "Labour",
                                    values = quotations.map { ConstructionEngine.formatInrCompact(it.labourCost) }
                                )
                                MatrixRow(
                                    label = "Completion",
                                    values = quotations.map { "${it.completionDays} days" }
                                )
                                MatrixRow(
                                    label = "Warranty",
                                    values = quotations.map { "${it.warrantyYears} ${if (it.warrantyYears == 1) "yr" else "yrs"}" },
                                    highlightIndices = setOfNotNull(
                                        quotations.indexOfFirst { it.id == longestWarrantyQuote?.id }.takeIf { it >= 0 }
                                    )
                                )
                                MatrixRow(
                                    label = "Exclusions",
                                    values = quotations.map { q ->
                                        val count = q.excludedWork.split(",").count { it.trim().isNotEmpty() }
                                        if (count == 0) "None listed" else "$count excluded"
                                    }
                                )
                            }
                        }
                    }
                }

                // Objective Scope & Trade-off Analysis (Explicitly NEVER auto-labels cheapest as best!)
                item {
                    val lowest = minPriceQuote
                    val broadest = fewestExclusionsQuote
                    val lowestExclusions = lowest?.excludedWork.orEmpty()
                    val priceGap = if (lowest != null && broadest != null && broadest.totalCost > lowest.totalCost) {
                        broadest.totalCost - lowest.totalCost
                    } else 0.0

                    BuildCostCard(
                        containerColor = AmberSoft,
                        borderColor = AmberWarning.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = "Scope warning",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Objective Scope & Value Check",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            if (lowest != null && broadest != null && lowest.id != broadest.id) {
                                Text(
                                    text = "${lowest.contractorName} has the lowest quoted price (${ConstructionEngine.formatInr(lowest.totalCost)}), " +
                                        "but excludes: $lowestExclusions. Meanwhile, ${broadest.contractorName} (${ConstructionEngine.formatInr(broadest.totalCost)}, " +
                                        "+${ConstructionEngine.formatInr(priceGap)}) offers broader scope & ${broadest.warrantyYears}-year warranty.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NavyPrimary
                                )
                            } else if (lowest != null) {
                                Text(
                                    text = "Always compare included brands, steel grade (Fe 550D), curing responsibility, and excluded items before selecting any contractor. Lower quotes often shift painting, electrical, or waterproofing costs to the owner.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NavyPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "BuildCost AI does not automatically rank the cheapest bid as best — verify excluded works and payment milestones first.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showDetailedCards = !showDetailedCards },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("toggle_detailed_comparison_button")
                                ) {
                                    Text(
                                        text = if (showDetailedCards) "Hide Details" else "View Details",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Button(
                                    onClick = {
                                        onAskAiCompare(
                                            "Compare my ${quotations.size} contractor quotations objectively. Identify hidden costs, scope exclusions, and negotiation points without assuming the cheapest is best."
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ask_ai_compare_quotes_button")
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ask AI Expert", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Detailed Breakdown Cards per Contractor
                if (showDetailedCards) {
                    items(quotations.size) { index ->
                        val q = quotations[index]
                        val excludedList = q.excludedWork.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val vsEstimateDiff = activeProject?.let { q.totalCost - it.estimatedTotalCost }

                        BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = q.contractorName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${q.completionDays} days • ${q.warrantyYears} yr structural warranty",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ConstructionEngine.formatInr(q.totalCost),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ConstructionOrange
                                        )
                                        IconButton(
                                            onClick = { onDeleteQuotation(q.id) },
                                            modifier = Modifier.testTag("delete_quote_${index}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete quotation",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (vsEstimateDiff != null && activeProject.estimatedTotalCost > 0.0) {
                                    val above = vsEstimateDiff > 0
                                    Surface(
                                        color = if (above) CrimsonSoft else EmeraldSoft,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = if (above) {
                                                "${ConstructionEngine.formatInr(vsEstimateDiff)} above BOQ estimate"
                                            } else {
                                                "${ConstructionEngine.formatInr(-vsEstimateDiff)} below BOQ estimate — verify exclusions"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (above) CrimsonError else EmeraldSuccess,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Materials: ${ConstructionEngine.formatInr(q.materialCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Labour: ${ConstructionEngine.formatInr(q.labourCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                                Text(
                                    text = "Included Work",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = q.includedWork.ifBlank { "Not specified" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Excluded / Missing Work (${excludedList.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrimsonError,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = if (excludedList.isNotEmpty()) CrimsonSoft else SkyBlueSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (excludedList.isNotEmpty()) CrimsonError.copy(alpha = 0.25f) else SkyBlueAccent.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = q.excludedWork.ifBlank { "No exclusions declared — confirm in signed contract." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (excludedList.isNotEmpty()) CrimsonError else NavyPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                if (q.paymentTerms.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Payment Terms: ${q.paymentTerms}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddQuotationDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, mat, lab, days, warranty, inc, exc, terms ->
                onAddQuotation(name, mat, lab, days, warranty, inc, exc, terms)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun MatrixRow(
    label: String,
    values: List<String>,
    highlightIndices: Set<Int> = emptySet(),
    boldValues: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(116.dp)
            )
            values.forEachIndexed { i, value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (boldValues || i in highlightIndices) FontWeight.Bold else FontWeight.Medium,
                    color = if (i in highlightIndices) ConstructionOrange else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(120.dp)
                        .padding(horizontal = 4.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    }
}

@Composable
private fun AddQuotationDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, Int, Int, String, String, String) -> Unit
) {
    var contractorName by remember { mutableStateOf("") }
    var materialCost by remember { mutableStateOf("1450000") }
    var labourCost by remember { mutableStateOf("650000") }
    var completionDays by remember { mutableStateOf("180") }
    var warrantyYears by remember { mutableStateOf("2") }
    var includedWork by remember { mutableStateOf("RCC structure, masonry, plastering, flooring, plumbing & electrical") }
    var excludedWork by remember { mutableStateOf("Compound wall, borewell, plan approval") }
    var paymentTerms by remember { mutableStateOf("20% advance, 30% roof slab, 30% plastering, 20% handover") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Contractor Quotation", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = contractorName,
                    onValueChange = { contractorName = it; error = null },
                    label = { Text("Contractor / Builder Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_contractor_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = materialCost,
                        onValueChange = { materialCost = it },
                        label = { Text("Materials (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = labourCost,
                        onValueChange = { labourCost = it },
                        label = { Text("Labour (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = completionDays,
                        onValueChange = { completionDays = it },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = warrantyYears,
                        onValueChange = { warrantyYears = it },
                        label = { Text("Warranty (Yrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = includedWork,
                    onValueChange = { includedWork = it },
                    label = { Text("Included Work") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = excludedWork,
                    onValueChange = { excludedWork = it },
                    label = { Text("Excluded Work (comma-separated)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentTerms,
                    onValueChange = { paymentTerms = it },
                    label = { Text("Payment Terms") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mat = materialCost.toDoubleOrNull() ?: 0.0
                    val lab = labourCost.toDoubleOrNull() ?: 0.0
                    val days = completionDays.toIntOrNull() ?: 120
                    val warranty = warrantyYears.toIntOrNull() ?: 1
                    if (contractorName.isBlank()) {
                        error = "Please enter contractor name"
                    } else if (mat + lab <= 0.0) {
                        error = "Enter a valid positive cost"
                    } else {
                        onSave(contractorName.trim(), mat, lab, days, warranty, includedWork.trim(), excludedWork.trim(), paymentTerms.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                modifier = Modifier.testTag("save_quote_confirm_button")
            ) {
                Text("Save Quote")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
