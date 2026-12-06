package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.engine.ConstructionEngine
import com.example.model.BoqItemRecord
import com.example.model.BuildingType
import com.example.model.ConstructionQuality
import com.example.model.EstimateCalculationResult
import com.example.model.ProjectRecord
import com.example.report.PdfReportGenerator
import com.example.ui.components.BuildCostCard
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.EngineeringDisclaimerBanner
import com.example.ui.components.skyBackdropBrush
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectReportScreen(
    project: ProjectRecord?,
    estimate: EstimateCalculationResult?,
    boqItems: List<BoqItemRecord>,
    isDark: Boolean,
    onStatusMessage: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }

    val effectiveProject = project ?: ProjectRecord(
        id = "demo",
        name = "Demo Residential House",
        buildingType = BuildingType.RESIDENTIAL.name,
        location = "Shivamogga, Karnataka, India",
        plotAreaSqFt = 1500.0,
        builtUpAreaSqFt = 1200.0,
        floors = 1,
        quality = ConstructionQuality.STANDARD.name,
        expectedBudget = 2200000.0,
        demoData = true
    )
    val effectiveEstimate = estimate ?: remember(effectiveProject) {
        ConstructionEngine.calculateEstimate(
            builtUpAreaSqFt = effectiveProject.builtUpAreaSqFt,
            floors = effectiveProject.floors,
            quality = ConstructionQuality.fromName(effectiveProject.quality),
            buildingType = BuildingType.fromName(effectiveProject.buildingType),
            rates = ConstructionEngine.defaultSampleMaterialRates("preview")
        )
    }
    val effectiveBoq = remember(boqItems, effectiveEstimate) {
        boqItems.ifEmpty {
            ConstructionEngine.buildBoqItemsFromEstimate("", effectiveProject.id, effectiveEstimate, effectiveProject.demoData)
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            exporting = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PdfReportGenerator.writeReportToStream(
                                project = effectiveProject,
                                estimate = effectiveEstimate,
                                boqItems = effectiveBoq,
                                outputStream = out
                            )
                        } ?: throw IllegalStateException("Could not open file output stream")
                    }
                    onStatusMessage("Construction Estimate PDF saved successfully")
                } catch (e: Exception) {
                    onStatusMessage(e.localizedMessage ?: "Failed to save PDF report")
                } finally {
                    exporting = false
                }
            }
        }
    }

    val dateStr = remember { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
    val matTotal = effectiveBoq.sumOf { it.quantity * it.materialRate }
    val labTotal = effectiveBoq.sumOf { it.quantity * it.labourRate }
    val subtotal = matTotal + labTotal
    val contingencyAmt = subtotal * (effectiveProject.contingencyPercent / 100.0)
    val gstAmt = subtotal * (effectiveProject.gstPercent / 100.0)
    val grandTotal = subtotal + contingencyAmt + gstAmt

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
                            modifier = Modifier.testTag("report_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Project Report",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "PDF Ready (2 Pages)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Document Sheet Preview Card matching reference screen 13
            item {
                BuildCostCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // Report Navy Banner Header
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavyPrimary)
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = null,
                                        tint = ConstructionOrange,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "BuildCost AI",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Construction Estimate & Bill of Quantities (BOQ)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(ConstructionOrange)
                        )

                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = effectiveProject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (effectiveProject.demoData) {
                                    DemoDataBadge(label = "Demo Project")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${BuildingType.fromName(effectiveProject.buildingType).label} • ${effectiveProject.builtUpAreaSqFt.toInt()} sq ft • ${effectiveProject.floors} Floor(s) • ${ConstructionQuality.fromName(effectiveProject.quality).label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Location: ${effectiveProject.location}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Cost Summary Box
                            Surface(
                                color = ConstructionOrangeSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ConstructionOrange.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    ReportSummaryRow("Materials Subtotal", ConstructionEngine.formatInr(matTotal))
                                    ReportSummaryRow("Labour Subtotal", ConstructionEngine.formatInr(labTotal))
                                    ReportSummaryRow(
                                        "Contingency (${effectiveProject.contingencyPercent.toInt()}%)",
                                        ConstructionEngine.formatInr(contingencyAmt)
                                    )
                                    if (effectiveProject.gstPercent > 0.0) {
                                        ReportSummaryRow(
                                            "GST (${effectiveProject.gstPercent.toInt()}%)",
                                            ConstructionEngine.formatInr(gstAmt)
                                        )
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = ConstructionOrange.copy(alpha = 0.3f)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Grand Total",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary
                                        )
                                        Text(
                                            text = ConstructionEngine.formatInr(grandTotal),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ConstructionOrange
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Included BOQ Line Items (${effectiveBoq.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            effectiveBoq.take(8).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.itemNumber}. ${item.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${ConstructionEngine.formatQty(item.quantity, 1)} ${item.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = ConstructionEngine.formatInr(item.quantity * (item.materialRate + item.labourRate)),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyBlueAccent
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            }

                            if (effectiveBoq.size > 8) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "+ ${effectiveBoq.size - 8} more line items + full formulas, engineering assumptions & exclusions on Page 2 of the PDF.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Primary Action Buttons matching reference screen 13: Download + Share
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val safeName = effectiveProject.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28)
                            createPdfLauncher.launch("BuildCostAI_${safeName}_Estimate.pdf")
                        },
                        enabled = !exporting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("download_pdf_button")
                    ) {
                        if (exporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download PDF", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            exporting = true
                            scope.launch {
                                try {
                                    val pdfFile = withContext(Dispatchers.IO) {
                                        PdfReportGenerator.generateTempReportFile(
                                            context = context,
                                            project = effectiveProject,
                                            estimate = effectiveEstimate,
                                            boqItems = effectiveBoq
                                        )
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        pdfFile
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "BuildCost AI Estimate — ${effectiveProject.name}")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Construction Estimate PDF"))
                                } catch (e: Exception) {
                                    onStatusMessage(e.localizedMessage ?: "Could not share PDF")
                                } finally {
                                    exporting = false
                                }
                            }
                        },
                        enabled = !exporting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, NavyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                    }
                }
            }

            item {
                EngineeringDisclaimerBanner(
                    text = "This PDF report provides a preliminary deterministic estimate based on editable rates and IS thumb-rule assumptions. Exclusions (sanction fees, borewell, compound wall, interiors) are detailed on Page 2."
                )
            }
        }
    }
}

@Composable
private fun ReportSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = NavyPrimary.copy(alpha = 0.85f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = NavyPrimary)
    }
}
