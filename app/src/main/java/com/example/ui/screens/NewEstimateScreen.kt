package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Bathtub
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ConstructionEngine
import com.example.model.AreaUnit
import com.example.model.BuildingType
import com.example.model.ConstructionQuality
import com.example.model.EngineeringAssumptions
import com.example.model.MaterialRateRecord
import com.example.ui.components.BuildCostCard
import com.example.ui.components.EngineeringDisclaimerBanner
import com.example.ui.components.ProjectThumbnailImage
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.NavyPrimary

@Composable
fun NewEstimateScreen(
    materialRates: List<MaterialRateRecord>,
    assumptions: EngineeringAssumptions,
    prefillAreaSqFt: Double? = null,
    prefillFloors: Int? = null,
    onBack: () -> Unit,
    onGenerateEstimate: (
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
        stage: String
    ) -> Unit
) {
    var areaUnit by remember { mutableStateOf(AreaUnit.SQ_FT) }
    var projectName by remember { mutableStateOf("My Dream Home") }
    var buildingType by remember { mutableStateOf(BuildingType.RESIDENTIAL) }
    var location by remember { mutableStateOf("Shivamogga, Karnataka, India") }
    var plotAreaText by remember { mutableStateOf("1500") }
    var builtUpAreaText by remember { mutableStateOf((prefillAreaSqFt?.toInt() ?: 1200).toString()) }
    var floors by remember { mutableIntStateOf(prefillFloors ?: 1) }
    var bedrooms by remember { mutableIntStateOf(3) }
    var bathrooms by remember { mutableIntStateOf(2) }
    var quality by remember { mutableStateOf(ConstructionQuality.STANDARD) }
    var budgetText by remember { mutableStateOf("2200000") }
    var stage by remember { mutableStateOf("Planning & Estimation") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var stageMenuExpanded by remember { mutableStateOf(false) }

    val stages = listOf(
        "Planning & Estimation",
        "Blueprint & Approval",
        "Excavation & Foundation",
        "Superstructure & Slab",
        "Plastering & Finishing"
    )

    val parsedBuiltUp = builtUpAreaText.toDoubleOrNull() ?: 1200.0
    val builtUpSqFt = if (areaUnit == AreaUnit.SQ_FT) parsedBuiltUp else ConstructionEngine.sqMToSqFt(parsedBuiltUp)
    val parsedPlot = plotAreaText.toDoubleOrNull() ?: 1500.0
    val plotSqFt = if (areaUnit == AreaUnit.SQ_FT) parsedPlot else ConstructionEngine.sqMToSqFt(parsedPlot)

    // Real-time deterministic preview calculation
    val liveEstimate = remember(builtUpSqFt, floors, quality, buildingType, materialRates, assumptions) {
        ConstructionEngine.calculateEstimate(
            builtUpAreaSqFt = builtUpSqFt.coerceIn(100.0, 200000.0),
            floors = floors,
            quality = quality,
            buildingType = buildingType,
            rates = materialRates,
            assumptions = assumptions
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("new_estimate_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("new_estimate_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New Estimate",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Sq Ft / Sq m Segmented Toggle (Matches Reference Image!)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    AreaUnit.entries.forEach { unit ->
                        val selected = areaUnit == unit
                        Surface(
                            onClick = {
                                if (areaUnit != unit) {
                                    val curBuilt = builtUpAreaText.toDoubleOrNull()
                                    val curPlot = plotAreaText.toDoubleOrNull()
                                    if (curBuilt != null) {
                                        val converted = if (unit == AreaUnit.SQ_M) {
                                            ConstructionEngine.sqFtToSqM(curBuilt)
                                        } else {
                                            ConstructionEngine.sqMToSqFt(curBuilt)
                                        }
                                        builtUpAreaText = String.format(java.util.Locale.US, "%.0f", converted)
                                    }
                                    if (curPlot != null) {
                                        val converted = if (unit == AreaUnit.SQ_M) {
                                            ConstructionEngine.sqFtToSqM(curPlot)
                                        } else {
                                            ConstructionEngine.sqMToSqFt(curPlot)
                                        }
                                        plotAreaText = String.format(java.util.Locale.US, "%.0f", converted)
                                    }
                                    areaUnit = unit
                                }
                            },
                            color = if (selected) NavyPrimary else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("unit_toggle_${unit.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = unit.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Project Name & Location Card
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it; validationError = null },
                        label = { Text("Project Name") },
                        leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("estimate_project_name")
                    )

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location (City, State)") },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("estimate_location")
                    )

                    Text(
                        text = "Building Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BuildingType.entries.take(2).forEach { type ->
                            FilterChip(
                                selected = buildingType == type,
                                onClick = { buildingType = type },
                                label = { Text(type.label, maxLines = 1) },
                                leadingIcon = { Icon(Icons.Outlined.Apartment, null, Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = ConstructionOrange
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BuildingType.entries.drop(2).forEach { type ->
                            FilterChip(
                                selected = buildingType == type,
                                onClick = { buildingType = type },
                                label = { Text(type.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Dimensions & Floor Plan Specs Card
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = plotAreaText,
                            onValueChange = { plotAreaText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Plot Area (${areaUnit.label})") },
                            leadingIcon = { Icon(Icons.Outlined.CropSquare, null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("estimate_plot_area")
                        )
                        OutlinedTextField(
                            value = builtUpAreaText,
                            onValueChange = { builtUpAreaText = it.filter { c -> c.isDigit() || c == '.' }; validationError = null },
                            label = { Text("Built-up (${areaUnit.label})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("estimate_builtup_area")
                        )
                    }

                    // Floors / Bedrooms / Bathrooms Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CounterPill("Floors", floors, Icons.Outlined.Layers, { if (floors > 1) floors-- }, { if (floors < 10) floors++ }, Modifier.weight(1f))
                        CounterPill("Beds", bedrooms, Icons.Outlined.Bed, { if (bedrooms > 0) bedrooms-- }, { if (bedrooms < 12) bedrooms++ }, Modifier.weight(1f))
                        CounterPill("Baths", bathrooms, Icons.Outlined.Bathtub, { if (bathrooms > 1) bathrooms-- }, { if (bathrooms < 12) bathrooms++ }, Modifier.weight(1f))
                    }

                    // Quality Tier Selector
                    Text(
                        text = "Construction Quality",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConstructionQuality.entries.forEach { tier ->
                            val selected = quality == tier
                            Surface(
                                onClick = { quality = tier },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ConstructionOrangeSoft else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) ConstructionOrange else Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quality_${tier.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = tier.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ConstructionOrange else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "≈₹${tier.baseRatePerSqFt.toInt()}/sf",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = quality.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Budget & Construction Stage
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { c -> c.isDigit() } },
                        label = { Text("Expected Budget (₹ INR)") },
                        leadingIcon = { Icon(Icons.Outlined.CurrencyRupee, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("estimate_expected_budget")
                    )

                    Box {
                        Surface(
                            onClick = { stageMenuExpanded = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Verified, null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Construction Stage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(stage, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Text("Change", style = MaterialTheme.typography.labelMedium, color = ConstructionOrange)
                            }
                        }
                        DropdownMenu(
                            expanded = stageMenuExpanded,
                            onDismissRequest = { stageMenuExpanded = false }
                        ) {
                            stages.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = { stage = st; stageMenuExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (validationError != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Live Preview Card (Matching Reference Image Bottom Card!)
        item {
            BuildCostCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = ConstructionOrangeSoft,
                borderColor = ConstructionOrange.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val thumb = when (buildingType) {
                        BuildingType.FARM_HOUSE -> "farm"
                        BuildingType.COMMERCIAL -> "shop"
                        else -> "villa"
                    }
                    ProjectThumbnailImage(
                        thumbnailKey = thumb,
                        contentDescription = "Estimated building",
                        modifier = Modifier
                            .size(width = 104.dp, height = 78.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Preliminary Estimate",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyPrimary
                        )
                        Text(
                            text = ConstructionEngine.formatInrCompact(liveEstimate.grandTotal),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NavyPrimary
                        )
                        Text(
                            text = "${ConstructionEngine.formatInr(liveEstimate.costPerSqFt)}/sq ft • ${liveEstimate.quantities.size} BOQ items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Submit Button
        item {
            Button(
                onClick = {
                    val trimmedName = projectName.trim()
                    val budget = budgetText.toDoubleOrNull() ?: liveEstimate.grandTotal
                    when {
                        trimmedName.length < 2 -> validationError = "Please enter a project name (at least 2 characters)."
                        builtUpSqFt < 100.0 -> validationError = "Built-up area must be at least 100 sq ft (9.3 sq m)."
                        builtUpSqFt > 200000.0 -> validationError = "Built-up area cannot exceed 200,000 sq ft."
                        else -> {
                            validationError = null
                            onGenerateEstimate(
                                trimmedName,
                                buildingType,
                                location.trim(),
                                plotSqFt.coerceAtLeast(builtUpSqFt),
                                builtUpSqFt,
                                floors,
                                bedrooms,
                                bathrooms,
                                quality,
                                budget,
                                stage
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ConstructionOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_estimate_submit_button")
            ) {
                Text(
                    text = "Generate Estimate & Full BOQ",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }

        item {
            EngineeringDisclaimerBanner(
                text = "Preliminary deterministic calculation using your editable local material rates. Final structural quantities require licensed civil engineer validation."
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CounterPill(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = NavyPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onDec,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("−", fontWeight = FontWeight.Bold) }
                }
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = onInc,
                    shape = RoundedCornerShape(8.dp),
                    color = NavyPrimary,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("+", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
