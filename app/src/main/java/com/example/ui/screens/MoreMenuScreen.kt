package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AddChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.BuildCostCard
import com.example.ui.components.skyBackdropBrush
import com.example.ui.i18n.LocalizedCopy
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.ConstructionOrangeSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft

@Composable
fun MoreMenuScreen(
    strings: LocalizedCopy,
    isDark: Boolean,
    onOpenHowItWorks: () -> Unit,
    onOpenNewEstimate: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenQuotations: () -> Unit,
    onOpenAiExpert: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenSettings: () -> Unit
) {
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Tools & Modules",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "All BuildCost AI calculators, comparisons & settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Highlighted Interactive 7-Step Demo Banner
            item {
                BuildCostCard(
                    containerColor = NavyPrimary,
                    borderColor = ConstructionOrange.copy(alpha = 0.5f),
                    onClick = onOpenHowItWorks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("more_how_it_works_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "INTERACTIVE PRODUCT DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ConstructionOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "How BuildCost AI Works",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Walk through all 7 live steps from floor plan upload to PDF estimate in under 2 minutes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenHowItWorks,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange),
                            modifier = Modifier.testTag("more_start_demo_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch 7-Step Demo", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                MoreMenuItemCard(
                    title = strings.newEstimate,
                    subtitle = "Create a deterministic house or shop estimate with Sq Ft / Sq m units",
                    icon = Icons.Outlined.AddChart,
                    iconBg = ConstructionOrangeSoft,
                    iconTint = ConstructionOrange,
                    testTag = "more_new_estimate",
                    onClick = onOpenNewEstimate
                )
            }

            item {
                MoreMenuItemCard(
                    title = strings.costCalculator,
                    subtitle = "9 independent calculators: Concrete, Cement, Steel, Bricks, Sand, Paint, Flooring, Labour",
                    icon = Icons.Outlined.Calculate,
                    iconBg = SkyBlueSoft,
                    iconTint = SkyBlueAccent,
                    testTag = "more_cost_calculator",
                    onClick = onOpenCalculator
                )
            }

            item {
                MoreMenuItemCard(
                    title = strings.quotations,
                    subtitle = "Side-by-side contractor bid comparison with scope-gap & exclusion warnings",
                    icon = Icons.Outlined.Balance,
                    iconBg = EmeraldSoft,
                    iconTint = EmeraldSuccess,
                    testTag = "more_quotations",
                    onClick = onOpenQuotations
                )
            }

            item {
                MoreMenuItemCard(
                    title = strings.aiExpert,
                    subtitle = "Ask Gemini about cement grades, BOQ items, steel schedules & cost savings",
                    icon = Icons.Outlined.AutoAwesome,
                    iconBg = ConstructionOrangeSoft,
                    iconTint = ConstructionOrange,
                    testTag = "more_ai_expert",
                    onClick = onOpenAiExpert
                )
            }

            item {
                MoreMenuItemCard(
                    title = strings.projectReport,
                    subtitle = "Preview, download & share a 2-page professional Construction Estimate PDF",
                    icon = Icons.Outlined.PictureAsPdf,
                    iconBg = SkyBlueSoft,
                    iconTint = SkyBlueAccent,
                    testTag = "more_project_report",
                    onClick = onOpenReport
                )
            }

            item {
                MoreMenuItemCard(
                    title = strings.settings,
                    subtitle = "Profile, English / ಕನ್ನಡ language, Dark mode, engineering assumptions & sign out",
                    icon = Icons.Outlined.Settings,
                    iconBg = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    testTag = "more_settings",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun MoreMenuItemCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    BuildCostCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
