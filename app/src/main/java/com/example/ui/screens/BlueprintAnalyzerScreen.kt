package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.ConstructionEngine
import com.example.model.ExtractedRoom
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.EngineeringDisclaimerBanner
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft
import com.example.viewmodel.BlueprintUiState

@Composable
fun BlueprintAnalyzerScreen(
    blueprintState: BlueprintUiState,
    selectedUri: Uri?,
    usingSample: Boolean,
    onUploadFile: (Uri, String) -> Unit,
    onAnalyzeSampleWithAi: () -> Unit,
    onLoadSampleExtraction: () -> Unit,
    onUpdateRoom: (Int, ExtractedRoom) -> Unit,
    onUpdateSummary: (Double?, Int?, Int?, Int?, String) -> Unit,
    onProceedToEstimate: (Double, Int) -> Unit
) {
    val context = LocalContext.current
    var editingRoomIndex by remember { mutableStateOf<Int?>(null) }
    var editingRoom by remember { mutableStateOf<ExtractedRoom?>(null) }
    var showEditSummaryDialog by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var displayName = "Uploaded_Blueprint"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIdx >= 0) {
                    displayName = cursor.getString(nameIdx) ?: displayName
                }
            }
            onUploadFile(uri, displayName)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("blueprint_analyzer_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Blueprint Analyzer",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Upload architectural floor plans (PDF, JPG or PNG) for Gemini multimodal extraction.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Upload Box Card (Matching Reference Screen 5!)
        item {
            BuildCostCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SkyBlueSoft.copy(alpha = 0.55f),
                borderColor = SkyBlueAccent.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(54.dp),
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = "Upload blueprint",
                                tint = SkyBlueAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Upload Blueprint",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "PDF, JPG or PNG (Max 20 MB)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            filePicker.launch(arrayOf("image/jpeg", "image/png", "application/pdf"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("blueprint_choose_file_button")
                    ) {
                        Text("Choose File", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAnalyzeSampleWithAi,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("blueprint_ai_sample_button")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = ConstructionOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Scan Sample", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onLoadSampleExtraction,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("blueprint_demo_sample_button")
                        ) {
                            Text("Sample Result", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Blueprint Preview Image
        if (selectedUri != null || usingSample) {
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
                        if (selectedUri != null) {
                            val mime = context.contentResolver.getType(selectedUri).orEmpty()
                            if (mime.contains("pdf")) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Outlined.CloudUpload, null, tint = NavyPrimary, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("PDF Floor Plan Loaded (Page 1 Rendered for AI)", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                AsyncImage(
                                    model = selectedUri,
                                    contentDescription = "Uploaded floor plan",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_sample_blueprint_1796477212247),
                                contentDescription = "Sample floor plan",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // State Rendering
        when (blueprintState) {
            is BlueprintUiState.Idle -> {
                item {
                    EngineeringDisclaimerBanner(
                        text = "Engineering Rule: BuildCost AI never invents missing dimensions. Unreadable text, wall thickness, and foundation depth are always flagged for manual confirmation."
                    )
                }
            }
            is BlueprintUiState.Analyzing -> {
                item {
                    BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = ConstructionOrange, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Gemini AI Analyzing Blueprint...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Identifying room labels, visible dimensions, openings & uncertainties", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            is BlueprintUiState.Error -> {
                item {
                    Surface(
                        color = CrimsonSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Blueprint Analysis Error", style = MaterialTheme.typography.titleSmall, color = CrimsonError, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(blueprintState.message, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(onClick = onLoadSampleExtraction) {
                                Text("View Clearly Labelled Sample Analysis")
                            }
                        }
                    }
                }
            }
            is BlueprintUiState.Ready -> {
                val res = blueprintState.result
                item {
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Analysis Complete!", style = MaterialTheme.typography.titleSmall, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    val areaLabel = res.detectedFloorAreaSqFt?.let { "${ConstructionEngine.formatQty(it, 0)} sq ft" } ?: "Area not printed"
                                    Text(
                                        "Rooms: ${res.rooms.size} | Area: $areaLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NavyPrimary
                                    )
                                }
                            }
                            if (res.sampleAnalysis) {
                                DemoDataBadge("Sample")
                            }
                        }
                    }
                }

                // Editable Summary Metrics Card
                item {
                    BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Drawing Summary", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { showEditSummaryDialog = true }) {
                                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                            }
                            Text(res.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricMini("Floor Area", res.detectedFloorAreaSqFt?.let { "${it.toInt()} sq ft" } ?: "Unreadable")
                                MetricMini("Doors / Win", "${res.doorCount ?: "?"} / ${res.windowCount ?: "?"}")
                                MetricMini("Floors", "${res.floorCount ?: 1}")
                            }
                            Text(
                                text = "Scale: ${res.drawingScale}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = SkyBlueAccent
                            )
                        }
                    }
                }

                // Editable Extracted Rooms
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Extracted Rooms (Tap to Edit / Confirm)", style = MaterialTheme.typography.titleMedium)
                    }
                }

                itemsIndexed(res.rooms) { index, room ->
                    BuildCostCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            editingRoomIndex = index
                            editingRoom = room
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(room.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Surface(
                                        color = if (room.userConfirmed) EmeraldSoft else SkyBlueSoft,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (room.userConfirmed) "User Confirmed" else "AI Detected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (room.userConfirmed) EmeraldSuccess else SkyBlueAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = room.dimensionsText + (room.areaSqFt?.let { " (${it.toInt()} sq ft)" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (room.uncertaintyNote.isNotBlank()) {
                                    Text(
                                        text = "Note: ${room.uncertaintyNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberWarning
                                    )
                                }
                            }
                            IconButton(onClick = { editingRoomIndex = index; editingRoom = room }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit room", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Unreadable Measurements & Clarification Questions
                if (res.unreadableItems.isNotEmpty() || res.clarificationQuestions.isNotEmpty()) {
                    item {
                        Surface(
                            color = AmberSoft,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.WarningAmber, null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Unreadable / Missing Measurements", style = MaterialTheme.typography.titleSmall, color = Color(0xFF92400E), fontWeight = FontWeight.Bold)
                                }
                                res.unreadableItems.forEach { missing ->
                                    Text("• $missing", style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                                }
                                if (res.clarificationQuestions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.HelpOutline, null, tint = SkyBlueAccent, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Confirm Before Estimating", style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                                    }
                                    res.clarificationQuestions.forEach { q ->
                                        Text("? $q", style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Proceed to Deterministic Estimation CTA
                item {
                    Button(
                        onClick = {
                            onProceedToEstimate(res.detectedFloorAreaSqFt ?: 1200.0, res.floorCount ?: 1)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("blueprint_create_estimate_button")
                    ) {
                        Text("Create Deterministic Estimate from Blueprint")
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    EngineeringDisclaimerBanner(text = res.engineeringDisclaimer)
                }
            }
        }
    }

    // Room Edit Dialog
    if (editingRoom != null && editingRoomIndex != null) {
        val room = editingRoom!!
        var name by remember(room) { mutableStateOf(room.name) }
        var dims by remember(room) { mutableStateOf(room.dimensionsText) }
        var areaTxt by remember(room) { mutableStateOf(room.areaSqFt?.toInt()?.toString().orEmpty()) }

        AlertDialog(
            onDismissRequest = { editingRoom = null; editingRoomIndex = null },
            title = { Text("Confirm Room Dimensions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room Name") }, singleLine = true)
                    OutlinedTextField(value = dims, onValueChange = { dims = it }, label = { Text("Dimensions (e.g. 14' × 17')") }, singleLine = true)
                    OutlinedTextField(
                        value = areaTxt,
                        onValueChange = { areaTxt = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Confirmed Area (sq ft)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateRoom(
                        editingRoomIndex!!,
                        room.copy(
                            name = name.trim().ifBlank { room.name },
                            dimensionsText = dims.trim(),
                            areaSqFt = areaTxt.toDoubleOrNull(),
                            userConfirmed = true,
                            uncertaintyNote = ""
                        )
                    )
                    editingRoom = null
                    editingRoomIndex = null
                }) { Text("Save & Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { editingRoom = null; editingRoomIndex = null }) { Text("Cancel") }
            }
        )
    }

    // Summary Edit Dialog
    if (showEditSummaryDialog && blueprintState is BlueprintUiState.Ready) {
        val res = blueprintState.result
        var areaText by remember(res) { mutableStateOf(res.detectedFloorAreaSqFt?.toInt()?.toString() ?: "1200") }
        var doorsText by remember(res) { mutableStateOf((res.doorCount ?: 6).toString()) }
        var winText by remember(res) { mutableStateOf((res.windowCount ?: 6).toString()) }
        var floorsText by remember(res) { mutableStateOf((res.floorCount ?: 1).toString()) }
        var scaleText by remember(res) { mutableStateOf(res.drawingScale) }

        AlertDialog(
            onDismissRequest = { showEditSummaryDialog = false },
            title = { Text("Confirm Drawing Specs") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = areaText, onValueChange = { areaText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Total Floor Area (sq ft)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = doorsText, onValueChange = { doorsText = it.filter { c -> c.isDigit() } }, label = { Text("Doors") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = winText, onValueChange = { winText = it.filter { c -> c.isDigit() } }, label = { Text("Windows") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = floorsText, onValueChange = { floorsText = it.filter { c -> c.isDigit() } }, label = { Text("Floors") }, singleLine = true)
                    OutlinedTextField(value = scaleText, onValueChange = { scaleText = it }, label = { Text("Drawing Scale") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSummary(
                        areaText.toDoubleOrNull(),
                        doorsText.toIntOrNull(),
                        winText.toIntOrNull(),
                        floorsText.toIntOrNull(),
                        scaleText.trim()
                    )
                    showEditSummaryDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showEditSummaryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
    }
}
