package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.engine.ConstructionEngine
import com.example.model.BuildingType
import com.example.model.ConstructionQuality
import com.example.model.EngineeringAssumptions
import com.example.model.ProjectRecord
import com.example.model.ProjectStatus
import com.example.report.PdfReportGenerator
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.DonutCostChart
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft
import kotlin.math.roundToInt

private data class DemoStepMeta(
    val number: Int,
    val title: String,
    val subtitle: String
)

private val DEMO_STEPS = listOf(
    DemoStepMeta(1, "Upload Blueprint", "Add your floor plan (PDF, JPG or PNG)"),
    DemoStepMeta(2, "AI Drawing Analysis", "Identify rooms, doors, windows & missing data"),
    DemoStepMeta(3, "Quantity Estimation", "Calculate cement, steel, bricks, concrete & sand"),
    DemoStepMeta(4, "Material & Labour Pricing", "Apply editable Shivamogga local market rates"),
    DemoStepMeta(5, "Generate BOQ", "Detailed item-wise Bill of Quantities sheet"),
    DemoStepMeta(6, "Budget Analysis", "Category breakdown & overrun alerts"),
    DemoStepMeta(7, "Download Report", "Export professional construction estimate PDF")
)

@Composable
fun HowItWorksScreen(
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val context = LocalContext.current
    // Step 0 = Overview screen (matching reference screen 3), Steps 1..7 = Interactive Walkthrough!
    var currentStep by remember { mutableIntStateOf(0) }

    // Interactive sample project state (100% deterministic, works offline without API keys!)
    var demoAreaSqFt by remember { mutableDoubleStateOf(1200.0) }
    var cementRate by remember { mutableDoubleStateOf(395.0) }
    var steelRate by remember { mutableDoubleStateOf(68.0) }
    var labourRate by remember { mutableDoubleStateOf(380.0) }
    var targetBudget by remember { mutableDoubleStateOf(2200000.0) }
    var pdfFeedback by remember { mutableStateOf<String?>(null) }

    val sampleRates = remember(cementRate, steelRate) {
        ConstructionEngine.defaultSampleMaterialRates("demo").map { rate ->
            when {
                rate.name.contains("Cement", ignoreCase = true) -> rate.copy(materialRate = cementRate)
                rate.name.contains("Steel", ignoreCase = true) -> rate.copy(materialRate = steelRate)
                else -> rate
            }
        }
    }

    val liveEstimate = remember(demoAreaSqFt, sampleRates, labourRate) {
        ConstructionEngine.calculateEstimate(
            builtUpAreaSqFt = demoAreaSqFt,
            floors = 1,
            quality = ConstructionQuality.STANDARD,
            buildingType = BuildingType.RESIDENTIAL,
            rates = sampleRates,
            assumptions = EngineeringAssumptions(labourRatePerSqFt = labourRate)
        )
    }

    val demoProject = remember(liveEstimate, targetBudget) {
        ProjectRecord(
            id = "demo_sample",
            name = "Demo Residential House",
            buildingType = BuildingType.RESIDENTIAL.name,
            location = "Shivamogga, Karnataka, India",
            plotAreaSqFt = 1500.0,
            builtUpAreaSqFt = demoAreaSqFt,
            floors = 1,
            bedrooms = 3,
            bathrooms = 2,
            quality = ConstructionQuality.STANDARD.name,
            expectedBudget = targetBudget,
            stage = "Interactive Demo",
            status = ProjectStatus.COMPLETED.name,
            estimatedMaterialCost = liveEstimate.totalMaterialCost,
            estimatedLabourCost = liveEstimate.totalLabourCost,
            estimatedOtherCost = liveEstimate.contingencyAmount,
            estimatedTotalCost = liveEstimate.grandTotal,
            costPerSqFt = liveEstimate.costPerSqFt,
            contingencyPercent = 5.0,
            demoData = true
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("how_it_works_screen")
    ) {
        // Dark Navy Demo Mode Header Banner (matching reference interactive demo bar)
        Surface(
            color = NavyPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("demo_exit_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit Demo", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Interactive Product Demonstration — Sample Project",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "Demo Residential House • ${demoAreaSqFt.toInt()} sq ft • Shivamogga, India",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }

                    if (currentStep > 0) {
                        IconButton(
                            onClick = {
                                currentStep = 1
                                demoAreaSqFt = 1200.0
                                cementRate = 395.0
                                steelRate = 68.0
                                labourRate = 380.0
                                targetBudget = 2200000.0
                                pdfFeedback = null
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("demo_restart_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Restart Demo", tint = ConstructionOrange)
                        }
                    }
                }

                if (currentStep > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step $currentStep of 7 • ${DEMO_STEPS[currentStep - 1].title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ConstructionOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${((currentStep / 7f) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { currentStep / 7f },
                        color = ConstructionOrange,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // Main Interactive Content Area
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = currentStep, label = "demo_step") { step ->
                when (step) {
                    0 -> DemoOverviewContent(
                        onStartDemo = { currentStep = 1 },
                        onSelectStep = { currentStep = it }
                    )
                    1 -> DemoStep1UploadBlueprint()
                    2 -> DemoStep2AiAnalysis()
                    3 -> DemoStep3Quantities(
                        areaSqFt = demoAreaSqFt,
                        onAreaChange = { demoAreaSqFt = it },
                        estimate = liveEstimate
                    )
                    4 -> DemoStep4Pricing(
                        cementRate = cementRate,
                        onCementChange = { cementRate = it },
                        steelRate = steelRate,
                        onSteelChange = { steelRate = it },
                        labourRate = labourRate,
                        onLabourChange = { labourRate = it },
                        estimate = liveEstimate
                    )
                    5 -> DemoStep5Boq(estimate = liveEstimate)
                    6 -> DemoStep6Budget(
                        targetBudget = targetBudget,
                        onBudgetChange = { targetBudget = it },
                        estimate = liveEstimate
                    )
                    else -> DemoStep7Report(
                        project = demoProject,
                        estimate = liveEstimate,
                        pdfFeedback = pdfFeedback,
                        onGeneratePdf = {
                            try {
                                val boq = ConstructionEngine.buildBoqItemsFromEstimate("demo", demoProject.id, liveEstimate, true)
                                val file = PdfReportGenerator.generateTempReportFile(context, demoProject, liveEstimate, boq)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, "BuildCost AI — Sample Estimate Report")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Sample Estimate PDF"))
                                pdfFeedback = "Sample PDF generated (${file.length() / 1024} KB) and ready to share!"
                            } catch (e: Exception) {
                                pdfFeedback = "PDF saved locally: ${e.localizedMessage}"
                            }
                        }
                    )
                }
            }
        }

        // Bottom Interactive Controls Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (currentStep == 0) {
                Button(
                    onClick = { currentStep = 1 },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .height(52.dp)
                        .testTag("demo_start_button")
                ) {
                    Text("Start Interactive Demo", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("demo_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Previous")
                    }

                    // Step Dots
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (1..7).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == currentStep) 10.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            idx == currentStep -> ConstructionOrange
                                            idx < currentStep -> NavyPrimary
                                            else -> Color(0xFFCBD5E1)
                                        }
                                    )
                                    .clickable { currentStep = idx }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (currentStep < 7) currentStep++ else onExit()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentStep == 7) ConstructionOrange else NavyPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("demo_next_button")
                    ) {
                        Text(if (currentStep == 7) "Finish Demo" else "Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoOverviewContent(
    onStartDemo: () -> Unit,
    onSelectStep: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "7 Simple Steps to Your Construction Estimate",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_villa_1796477210938),
                        contentDescription = "Sample project preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(NavyPrimary.copy(alpha = 0.78f), Color.Transparent)))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                    ) {
                        DemoDataBadge("Sample Project • 1,200 sq ft")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Demo Residential House",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Shivamogga, Karnataka • Standard Tier",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        DEMO_STEPS.forEach { step ->
            item {
                BuildCostCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("demo_overview_step_${step.number}"),
                    onClick = { onSelectStep(step.number) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ConstructionOrange,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${step.number}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(step.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(step.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStep1UploadBlueprint() {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 1 of 7 • Blueprint Upload")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Upload Your Construction Drawing", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Homeowners and contractors upload architectural floor plans as PDF, JPG, or PNG directly from their phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Demo_Residential_1200sqft_Plan.pdf", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(color = EmeraldSoft, shape = RoundedCornerShape(50)) {
                            Text("Loaded", color = EmeraldSuccess, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_sample_blueprint_1796477212247),
                        contentDescription = "Sample 1200 sq ft floor plan",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PDF Blueprint", "JPG / PNG Photo", "Scale: 1/4\" = 1'-0\"").forEach { chip ->
                            Surface(color = SkyBlueSoft, shape = RoundedCornerShape(8.dp)) {
                                Text(chip, style = MaterialTheme.typography.labelSmall, color = SkyBlueAccent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStep2AiAnalysis() {
    val infinite = rememberInfiniteTransition(label = "scan")
    val scanRatio by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "scan_line"
    )

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 2 of 7 • Gemini Vision Extraction")
            Spacer(modifier = Modifier.height(6.dp))
            Text("AI Drawing Analysis", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Gemini multimodal vision identifies visible rooms, doors, windows, and explicitly flags missing structural data without inventing numbers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sample_blueprint_1796477212247),
                        contentDescription = "Scanning floor plan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Animated scanning beam
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = (190 * scanRatio).dp)
                            .height(4.dp)
                            .background(ConstructionOrange)
                    )
                    Surface(
                        color = NavyPrimary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Detected: 7 Rooms • 7 Doors • 6 Windows • 1,200 sq ft",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Extracted Rooms (AI Detected — Editable)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    listOf(
                        "Living Room" to "14'-0\" × 17'-0\" (238 sq ft)",
                        "Kitchen & Dining" to "12'-0\" × 11'-0\" (220 sq ft)",
                        "Bedroom 1 & 2" to "11'-0\" × 12'-0\" each",
                        "Ensuite Bath" to "5'-0\" × 9'-0\" (45 sq ft)"
                    ).forEach { (room, dim) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(room, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(dim, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily, color = SkyBlueAccent)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Transparent Engineering Guardrail: Foundation depth & wall thickness are not printed on this 2D plan and require user/engineer confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF92400E)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStep3Quantities(
    areaSqFt: Double,
    onAreaChange: (Double) -> Unit,
    estimate: com.example.model.EstimateCalculationResult
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 3 of 7 • Deterministic Math Engine")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Interactive Quantity Estimation", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Slide the Built-up Area below to see our deterministic Kotlin engine recalculate every material quantity live — never guessed by AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(containerColor = ConstructionOrangeSoft, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sample Built-up Area", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${areaSqFt.toInt()} sq ft", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ConstructionOrange)
                    }
                    Slider(
                        value = areaSqFt.toFloat(),
                        onValueChange = { onAreaChange((it / 50f).roundToInt() * 50.0) },
                        valueRange = 800f..2400f,
                        colors = SliderDefaults.colors(thumbColor = ConstructionOrange, activeTrackColor = ConstructionOrange)
                    )
                }
            }
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    estimate.quantities.take(7).forEach { q ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(q.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Text(q.formula, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${ConstructionEngine.formatQty(q.quantity, 1)} ${q.unit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStep4Pricing(
    cementRate: Double,
    onCementChange: (Double) -> Unit,
    steelRate: Double,
    onSteelChange: (Double) -> Unit,
    labourRate: Double,
    onLabourChange: (Double) -> Unit,
    estimate: com.example.model.EstimateCalculationResult
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 4 of 7 • Illustrative Local Rates")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Adjust Local Market Rates", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Edit Shivamogga sample material and labour rates below to watch the total estimate update immediately.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RateSliderRow("Cement (50 kg Bag)", cementRate, "₹/bag", 320f..520f, onCementChange)
                    RateSliderRow("TMT Steel (Fe-550D)", steelRate, "₹/kg", 55f..95f, onSteelChange)
                    RateSliderRow("Civil Labour Rate", labourRate, "₹/sq ft", 280f..550f, onLabourChange)
                }
            }
        }
        item {
            BuildCostCard(containerColor = NavyPrimary, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Live Estimated Total", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
                        Text(ConstructionEngine.formatInr(estimate.grandTotal), style = MaterialTheme.typography.headlineMedium, color = ConstructionOrange, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Cost / Sq Ft", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                        Text(ConstructionEngine.formatInr(estimate.costPerSqFt), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun RateSliderRow(label: String, value: Double, unit: String, range: ClosedFloatingPointRange<Float>, onChange: (Double) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("${ConstructionEngine.formatInr(value)} $unit", style = MaterialTheme.typography.titleSmall, color = ConstructionOrange, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().toDouble()) },
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = NavyPrimary, activeTrackColor = NavyPrimary)
        )
    }
}

@Composable
private fun DemoStep5Boq(estimate: com.example.model.EstimateCalculationResult) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DemoDataBadge("Step 5 of 7 • Auto-Generated BOQ")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Bill of Quantities (BOQ)", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Every quantity from Step 3 is multiplied by your rates from Step 4 to generate a transparent BOQ table.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Work Item", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                        Text("Qty", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                        Text("Amount", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    estimate.quantities.take(9).forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(q.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.4f), maxLines = 1)
                            Text("${ConstructionEngine.formatQty(q.quantity, 0)} ${q.unit}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, modifier = Modifier.weight(0.7f))
                            Text(ConstructionEngine.formatInr(q.totalAmount), style = MaterialTheme.typography.labelMedium, fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Surface(color = ConstructionOrangeSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Grand Total (incl. 5% Contingency)", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                            Text(ConstructionEngine.formatInr(estimate.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ConstructionOrange)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStep6Budget(
    targetBudget: Double,
    onBudgetChange: (Double) -> Unit,
    estimate: com.example.model.EstimateCalculationResult
) {
    val total = estimate.grandTotal.coerceAtLeast(1.0)
    val matPct = (estimate.totalMaterialCost / total).toFloat()
    val labPct = (estimate.totalLabourCost / total).toFloat()
    val othPct = (1f - matPct - labPct).coerceAtLeast(0.04f)
    val overrun = estimate.grandTotal - targetBudget

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 6 of 7 • Cost & Overrun Intelligence")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Budget Analysis", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Compare your estimated BOQ against your planned budget to catch cost overruns before construction starts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DonutCostChart(matPct, labPct, othPct)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Your Planned Budget", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(ConstructionEngine.formatInrCompact(targetBudget), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    }
                    Slider(
                        value = targetBudget.toFloat(),
                        onValueChange = { onBudgetChange((it / 50000f).roundToInt() * 50000.0) },
                        valueRange = 1200000f..4000000f,
                        colors = SliderDefaults.colors(thumbColor = SkyBlueAccent, activeTrackColor = SkyBlueAccent)
                    )
                }
            }
        }
        item {
            Surface(
                color = if (overrun > 0) CrimsonSoft else EmeraldSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (overrun > 0) CrimsonError.copy(alpha = 0.4f) else EmeraldSuccess.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (overrun > 0) "Potential Budget Overrun Alert" else "Within Your Planned Budget!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (overrun > 0) CrimsonError else EmeraldSuccess
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (overrun > 0) {
                            "Estimated cost exceeds planned budget by ${ConstructionEngine.formatInr(overrun)}. Consider optimizing flooring/finishing tier or switching to solid blocks."
                        } else {
                            "You have a healthy buffer of ${ConstructionEngine.formatInr(-overrun)} remaining below your ${ConstructionEngine.formatInrCompact(targetBudget)} budget."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoStep7Report(
    project: ProjectRecord,
    estimate: com.example.model.EstimateCalculationResult,
    pdfFeedback: String?,
    onGeneratePdf: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoDataBadge("Step 7 of 7 • Client-Ready PDF Export")
            Spacer(modifier = Modifier.height(6.dp))
            Text("Download Professional Report", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Export a crisp 2-page A4 Construction Estimate & BOQ PDF with formulas, assumptions, and exclusions ready for bank loans or contractor bidding.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = NavyPrimary, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("BuildCost AI — Construction Estimate", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${project.name} • ${project.builtUpAreaSqFt.toInt()} sq ft • ${project.location}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Total Materials", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ConstructionEngine.formatInr(estimate.totalMaterialCost), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Grand Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ConstructionEngine.formatInr(estimate.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ConstructionOrange)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Description, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                        Text("Includes BOQ Table, Quantity Formulas, Assumptions & Exclusions", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                    Button(
                        onClick = onGeneratePdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("demo_download_pdf_button")
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate & Share Sample PDF")
                    }
                    if (pdfFeedback != null) {
                        Text(pdfFeedback, style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                }
            }
        }
    }
}
