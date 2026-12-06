package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.UserPreferences
import com.example.model.AppLanguage
import com.example.model.EngineeringAssumptions
import com.example.ui.auth.signOutUser
import com.example.ui.components.BuildCostCard
import com.example.ui.components.skyBackdropBrush
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isDark: Boolean,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onUpdateAssumptions: (EngineeringAssumptions) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user = Firebase.auth.currentUser

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAssumptionsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Profile Card matching reference screen 11
            item {
                BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val photoUrl = user?.photoUrl?.toString()
                        val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Builder"
                        val email = user?.email.orEmpty()

                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                color = NavyPrimary,
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = displayName.first().uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = email.ifBlank { "Google Account Connected" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Cloud Firestore Sync Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyBlueAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Preferences Card matching reference screen 11
            item {
                BuildCostCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Language,
                            title = "Language",
                            trailingText = preferences.language.label,
                            testTag = "settings_language_row",
                            onClick = { showLanguageDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsActionRow(
                            icon = Icons.Outlined.CurrencyRupee,
                            title = "Currency",
                            trailingText = "INR (₹)",
                            testTag = "settings_currency_row",
                            onClick = { }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsSwitchRow(
                            icon = Icons.Outlined.DarkMode,
                            title = "Dark Mode",
                            checked = preferences.darkTheme,
                            testTag = "settings_dark_mode_switch",
                            onCheckedChange = onSetDarkTheme
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsSwitchRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications",
                            checked = preferences.notificationsEnabled,
                            testTag = "settings_notifications_switch",
                            onCheckedChange = onSetNotifications
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsActionRow(
                            icon = Icons.Outlined.Engineering,
                            title = "Engineering Assumptions",
                            trailingText = "Edit Rates",
                            testTag = "settings_assumptions_row",
                            onClick = { showAssumptionsDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsActionRow(
                            icon = Icons.Outlined.Security,
                            title = "Data & Privacy",
                            trailingText = "",
                            testTag = "settings_privacy_row",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        SettingsActionRow(
                            icon = Icons.Outlined.Info,
                            title = "About BuildCost AI",
                            trailingText = "v1.0",
                            testTag = "settings_about_row",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }

            // Sign Out Button
            item {
                OutlinedButton(
                    onClick = {
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select App Language", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        Surface(
                            color = if (preferences.language == lang) ConstructionOrange.copy(alpha = 0.14f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (preferences.language == lang) ConstructionOrange else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (preferences.language == lang) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAssumptionsDialog) {
        AssumptionsEditorDialog(
            current = preferences.assumptions,
            onDismiss = { showAssumptionsDialog = false },
            onSave = { updated ->
                onUpdateAssumptions(updated)
                showAssumptionsDialog = false
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Data & Privacy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your projects, BOQ items, custom rates, contractor quotations, and site expenses are stored privately under your authenticated Google account in Cloud Firestore.\n\n" +
                        "Uploaded floor plans are analyzed on demand by Gemini multimodal vision and are never shared with other users. Sample demo projects and market rates are clearly labelled as illustrative demo data."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About BuildCost AI", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "BuildCost AI — Your AI Construction Cost Expert.\n\n" +
                        "Built for Homingo Edition 01 — Track C1: The $15-an-hour expert.\n\n" +
                        "Mission: Make transparent, deterministic construction cost estimation, blueprint analysis, BOQ preparation, and contractor quotation comparisons accessible to homeowners, small builders, and civil engineering students."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    trailingText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NavyPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (trailingText.isNotBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = SkyBlueAccent,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NavyPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = SkyBlueAccent),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AssumptionsEditorDialog(
    current: EngineeringAssumptions,
    onDismiss: () -> Unit,
    onSave: (EngineeringAssumptions) -> Unit
) {
    var cement by remember { mutableStateOf(current.cementBagsPerSqFt.toString()) }
    var steel by remember { mutableStateOf(current.steelKgPerSqFt.toString()) }
    var bricks by remember { mutableStateOf(current.bricksPerSqFt.toString()) }
    var labourRate by remember { mutableStateOf(current.labourRatePerSqFt.toInt().toString()) }
    var contingency by remember { mutableStateOf(current.contingencyPercent.toString()) }
    var gst by remember { mutableStateOf(current.gstPercent.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Engineering Assumptions", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Customize thumb-rule coefficients used by the deterministic quantity engine:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = cement,
                    onValueChange = { cement = it },
                    label = { Text("Cement (Bags / sq ft)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = steel,
                    onValueChange = { steel = it },
                    label = { Text("Steel (kg / sq ft)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bricks,
                    onValueChange = { bricks = it },
                    label = { Text("Bricks (Nos / sq ft)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = labourRate,
                    onValueChange = { labourRate = it },
                    label = { Text("Base Labour Rate (₹ / sq ft)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contingency,
                        onValueChange = { contingency = it },
                        label = { Text("Contingency (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gst,
                        onValueChange = { gst = it },
                        label = { Text("GST (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            cementBagsPerSqFt = cement.toDoubleOrNull()?.coerceIn(0.2, 1.0) ?: current.cementBagsPerSqFt,
                            steelKgPerSqFt = steel.toDoubleOrNull()?.coerceIn(2.0, 8.0) ?: current.steelKgPerSqFt,
                            bricksPerSqFt = bricks.toDoubleOrNull()?.coerceIn(4.0, 18.0) ?: current.bricksPerSqFt,
                            labourRatePerSqFt = labourRate.toDoubleOrNull()?.coerceIn(150.0, 1200.0) ?: current.labourRatePerSqFt,
                            contingencyPercent = contingency.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: current.contingencyPercent,
                            gstPercent = gst.toDoubleOrNull()?.coerceIn(0.0, 28.0) ?: current.gstPercent
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ConstructionOrange)
            ) {
                Text("Save Assumptions")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
