package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LineWeight
import androidx.compose.material.icons.outlined.SquareFoot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.ConstructionEngine
import com.example.model.ConstructionQuality
import com.example.ui.components.BuildCostCard
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft

private enum class CalcType(val label: String, val icon: ImageVector) {
    CONCRETE("Concrete", Icons.Outlined.Inventory2),
    CEMENT("Cement", Icons.Outlined.Construction),
    STEEL("Steel", Icons.Outlined.LineWeight),
    BRICK("Brick", Icons.Outlined.GridView),
    SAND("Sand", Icons.Outlined.Grain),
    PAINT("Paint", Icons.Outlined.FormatPaint),
    FLOORING("Flooring", Icons.Outlined.SquareFoot),
    LABOUR("Labour", Icons.Outlined.Engineering),
    COST_SQFT("Cost / Sq Ft", Icons.Outlined.Calculate)
}

@Composable
fun CostCalculatorScreen(
    onBack: () -> Unit
) {
    var selectedCalc by remember { mutableStateOf(CalcType.CONCRETE) }

    // Concrete inputs
    var cLen by remember { mutableStateOf("10") }
    var cWid by remember { mutableStateOf("8") }
    var cHgt by remember { mutableStateOf("0.15") }
    var cGrade by remember { mutableStateOf("M20") }

    // Cement inputs
    var cemVol by remember { mutableStateOf("12") }
    var cemRatio by remember { mutableStateOf("1:1.5:3") }
    var cemRate by remember { mutableStateOf("395") }

    // Steel inputs
    var stDia by remember { mutableStateOf("12") }
    var stLen by remember { mutableStateOf("12") }
    var stCount by remember { mutableStateOf("40") }
    var stRate by remember { mutableStateOf("68") }

    // Brick inputs
    var brLen by remember { mutableStateOf("40") }
    var brHgt by remember { mutableStateOf("10") }
    var brThick by remember { mutableStateOf("9") }
    var brRate by remember { mutableStateOf("9.5") }

    // Sand inputs
    var snLen by remember { mutableStateOf("15") }
    var snWid by remember { mutableStateOf("12") }
    var snDep by remember { mutableStateOf("2") }
    var snRate by remember { mutableStateOf("58") }

    // Paint inputs
    var ptArea by remember { mutableStateOf("2400") }
    var ptCoats by remember { mutableStateOf("2") }
    var ptCov by remember { mutableStateOf("110") }
    var ptRate by remember { mutableStateOf("360") }

    // Flooring inputs
    var flLen by remember { mutableStateOf("20") }
    var flWid by remember { mutableStateOf("16") }
    var flTile by remember { mutableStateOf("2") }
    var flRate by remember { mutableStateOf("75") }

    // Labour inputs
    var lbArea by remember { mutableStateOf("1200") }
    var lbRate by remember { mutableStateOf("380") }

    // Cost per sq ft inputs
    var csArea by remember { mutableStateOf("1200") }
    var csFloors by remember { mutableStateOf("1") }
    var csQuality by remember { mutableStateOf(ConstructionQuality.STANDARD) }

    val output = when (selectedCalc) {
        CalcType.CONCRETE -> ConstructionEngine.calculateConcrete(
            cLen.toDoubleOrNull() ?: 0.0,
            cWid.toDoubleOrNull() ?: 0.0,
            cHgt.toDoubleOrNull() ?: 0.0,
            cGrade
        )
        CalcType.CEMENT -> ConstructionEngine.calculateCement(
            cemVol.toDoubleOrNull() ?: 0.0,
            cemRatio,
            cemRate.toDoubleOrNull() ?: 395.0
        )
        CalcType.STEEL -> ConstructionEngine.calculateSteel(
            stDia.toDoubleOrNull() ?: 12.0,
            stLen.toDoubleOrNull() ?: 0.0,
            stCount.toIntOrNull() ?: 0,
            stRate.toDoubleOrNull() ?: 68.0
        )
        CalcType.BRICK -> ConstructionEngine.calculateBricks(
            brLen.toDoubleOrNull() ?: 0.0,
            brHgt.toDoubleOrNull() ?: 0.0,
            brThick.toDoubleOrNull() ?: 9.0,
            brRate.toDoubleOrNull() ?: 9.5
        )
        CalcType.SAND -> ConstructionEngine.calculateSand(
            snLen.toDoubleOrNull() ?: 0.0,
            snWid.toDoubleOrNull() ?: 0.0,
            snDep.toDoubleOrNull() ?: 0.0,
            snRate.toDoubleOrNull() ?: 58.0
        )
        CalcType.PAINT -> ConstructionEngine.calculatePaint(
            ptArea.toDoubleOrNull() ?: 0.0,
            ptCoats.toIntOrNull() ?: 2,
            ptCov.toDoubleOrNull() ?: 110.0,
            ptRate.toDoubleOrNull() ?: 360.0
        )
        CalcType.FLOORING -> ConstructionEngine.calculateFlooring(
            flLen.toDoubleOrNull() ?: 0.0,
            flWid.toDoubleOrNull() ?: 0.0,
            flTile.toDoubleOrNull() ?: 2.0,
            flRate.toDoubleOrNull() ?: 75.0
        )
        CalcType.LABOUR -> ConstructionEngine.calculateLabour(
            lbArea.toDoubleOrNull() ?: 0.0,
            lbRate.toDoubleOrNull() ?: 380.0
        )
        CalcType.COST_SQFT -> ConstructionEngine.calculateCostPerSqFt(
            csArea.toDoubleOrNull() ?: 0.0,
            csQuality,
            csFloors.toIntOrNull() ?: 1
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cost_calculator_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("calculator_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text("Cost Calculator", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("9 deterministic construction calculators with live formulas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Horizontal Icon Tabs (Matching Reference Screen 7!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalcType.entries.forEach { type ->
                    val selected = selectedCalc == type
                    Surface(
                        onClick = { selectedCalc = type },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ConstructionOrangeSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, if (selected) ConstructionOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("calc_tab_${type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = type.icon,
                                contentDescription = type.label,
                                tint = if (selected) ConstructionOrange else NavyPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ConstructionOrange else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Input Measurements Card
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${selectedCalc.label} Inputs", style = MaterialTheme.typography.titleMedium)

                    when (selectedCalc) {
                        CalcType.CONCRETE -> {
                            CalcNumberField("Length (m)", cLen) { cLen = it }
                            CalcNumberField("Width (m)", cWid) { cWid = it }
                            CalcNumberField("Thickness / Height (m)", cHgt) { cHgt = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("M15", "M20", "M25").forEach { g ->
                                    FilterChip(selected = cGrade == g, onClick = { cGrade = g }, label = { Text(g) })
                                }
                            }
                        }
                        CalcType.CEMENT -> {
                            CalcNumberField("Concrete / Mortar Wet Volume (m³)", cemVol) { cemVol = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("1:1.5:3", "1:2:4", "1:1:2", "1:6").forEach { r ->
                                    FilterChip(selected = cemRatio == r, onClick = { cemRatio = r }, label = { Text(r) })
                                }
                            }
                            CalcNumberField("Rate per 50kg Bag (₹)", cemRate) { cemRate = it }
                        }
                        CalcType.STEEL -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("8", "10", "12", "16", "20").forEach { d ->
                                    FilterChip(selected = stDia == d, onClick = { stDia = d }, label = { Text("${d}mm") })
                                }
                            }
                            CalcNumberField("Length per Bar (m)", stLen) { stLen = it }
                            CalcNumberField("Number of Bars", stCount) { stCount = it }
                            CalcNumberField("Steel Rate (₹ / kg)", stRate) { stRate = it }
                        }
                        CalcType.BRICK -> {
                            CalcNumberField("Wall Length (ft)", brLen) { brLen = it }
                            CalcNumberField("Wall Height (ft)", brHgt) { brHgt = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("4.5" to "4.5\" Partition", "9" to "9\" Main Wall").forEach { (v, lbl) ->
                                    FilterChip(selected = brThick == v, onClick = { brThick = v }, label = { Text(lbl) })
                                }
                            }
                            CalcNumberField("Rate per Brick (₹)", brRate) { brRate = it }
                        }
                        CalcType.SAND -> {
                            CalcNumberField("Length (ft)", snLen) { snLen = it }
                            CalcNumberField("Width (ft)", snWid) { snWid = it }
                            CalcNumberField("Depth (ft)", snDep) { snDep = it }
                            CalcNumberField("Rate (₹ / cu.ft)", snRate) { snRate = it }
                        }
                        CalcType.PAINT -> {
                            CalcNumberField("Total Wall/Ceiling Area (sq ft)", ptArea) { ptArea = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("1", "2", "3").forEach { c ->
                                    FilterChip(selected = ptCoats == c, onClick = { ptCoats = c }, label = { Text("$c Coat(s)") })
                                }
                            }
                            CalcNumberField("Coverage (sq ft / Litre)", ptCov) { ptCov = it }
                            CalcNumberField("Paint Price (₹ / Litre)", ptRate) { ptRate = it }
                        }
                        CalcType.FLOORING -> {
                            CalcNumberField("Room Length (ft)", flLen) { flLen = it }
                            CalcNumberField("Room Width (ft)", flWid) { flWid = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("2" to "2×2 ft", "2.6" to "2.6×2.6 ft", "4" to "4×2 ft").forEach { (s, lbl) ->
                                    FilterChip(selected = flTile == s, onClick = { flTile = s }, label = { Text(lbl) })
                                }
                            }
                            CalcNumberField("Tile Rate (₹ / sq ft)", flRate) { flRate = it }
                        }
                        CalcType.LABOUR -> {
                            CalcNumberField("Built-up Area (sq ft)", lbArea) { lbArea = it }
                            CalcNumberField("Local Civil Labour Rate (₹ / sq ft)", lbRate) { lbRate = it }
                        }
                        CalcType.COST_SQFT -> {
                            CalcNumberField("Built-up Area (sq ft)", csArea) { csArea = it }
                            CalcNumberField("Number of Floors", csFloors) { csFloors = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ConstructionQuality.entries.forEach { q ->
                                    FilterChip(selected = csQuality == q, onClick = { csQuality = q }, label = { Text(q.label) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Instant Output Card (Matching Reference Screen 7!)
        item {
            BuildCostCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NavyPrimary
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = output.primaryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = output.primaryValue,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = output.secondaryValue,
                        style = MaterialTheme.typography.titleMedium,
                        color = ConstructionOrange,
                        fontWeight = FontWeight.Bold
                    )

                    if (output.breakdownItems.isNotEmpty()) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        output.breakdownItems.forEach { (k, v) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                                Text(v, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Formula & Engineering Assumptions Card
        item {
            Surface(
                color = SkyBlueSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SkyBlueAccent.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = SkyBlueAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Formula & Assumptions", style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                    }
                    Text(output.formula, style = MaterialTheme.typography.labelMedium, fontFamily = MonoFontFamily, color = NavyPrimary)
                    Text("Inputs: ${output.inputsUsed}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Assumptions: ${output.assumptions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CalcNumberField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter { c -> c.isDigit() || c == '.' }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
