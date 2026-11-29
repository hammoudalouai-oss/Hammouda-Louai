package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.BuildConfig
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.ai.AiModelSlotConfig
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.branding.CreatorBranding
import com.hammoudalouai.coolraybattle.data.local.AuditLogEntity
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemSettingsScreen(
    isLauncherAliasEnabled: Boolean,
    aiModelConfigs: List<AiModelSlotConfig>,
    verifiedRecords: List<VerifiedMaintenanceEntity>,
    auditLogs: List<AuditLogEntity>,
    exportedConfigJson: String?,
    onToggleLauncherAlias: (Boolean) -> Unit,
    onOpenHomeChooser: () -> Unit,
    onOpenNativeSettings: () -> Unit,
    onAddVerifiedRecord: (String, String, String, String, String, String, String) -> Unit,
    onDeleteVerifiedRecord: (Long) -> Unit,
    onUpdateAiModelOverride: (AiWorkloadSlot, String) -> Unit,
    onResetAiModelOverrides: () -> Unit,
    onGenerateExportPreview: () -> Unit,
    onDismissExportPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddRecordDialog by remember { mutableStateOf(false) }
    var editingAiSlot by remember { mutableStateOf<AiModelSlotConfig?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "SYSTEM, DATA & CREATOR",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Launcher mode, verified Room logbook, AI Model Registry & official attribution",
                style = MaterialTheme.typography.bodySmall,
                color = SlateTelemetry
            )
        }

        // Official Creator Attribution Section (Mandatory)
        item {
            AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Official Creator Attribution",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ABOUT & OFFICIAL CREATOR",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = CreatorBranding.PRODUCT_NAME,
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.creator_attribution),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("settings_creator_attribution")
                )
                Spacer(modifier = Modifier.height(10.dp))
                MetaLine("Original Creator", CreatorBranding.CREATOR_IDENTITY)
                MetaLine("Application ID", BuildConfig.APPLICATION_ID)
                MetaLine("Version", "${BuildConfig.VERSION_NAME} (Milestone 1 Foundation)")
                MetaLine("Target Vehicle", "2026 Geely Coolray Battle (Algeria / Flyme Auto)")
                MetaLine("Privacy Posture", "100% Offline Core • Zero Tracking • Zero Ads")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onGenerateExportPreview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_config_json_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("EXPORT CONFIG & RECORDS JSON", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Standalone App Mode vs Optional Default Launcher Mode
        item {
            AutomotiveCard {
                Text("STANDALONE & LAUNCHER MODE", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLauncherAliasEnabled) "Optional Default Launcher Enabled" else "Standalone App Mode (Default)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "No privileged Android or automotive permissions required. Toggle off anytime to revert cleanly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry
                        )
                    }
                    Switch(
                        checked = isLauncherAliasEnabled,
                        onCheckedChange = onToggleLauncherAlias,
                        modifier = Modifier.testTag("launcher_mode_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenHomeChooser,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_home_chooser_btn")
                    ) {
                        Text("HOME CHOOSER", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onOpenNativeSettings,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_android_settings_btn")
                    ) {
                        Text("ANDROID SETTINGS", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Local-First Verified Ownership Persistence (Room BATTLE DATA)
        item {
            AutomotiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BATTLE DATA — LOCAL LOGBOOK", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Verified Room SQLite records • Quarantined from Demo Mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry
                        )
                    }
                    Button(
                        onClick = { showAddRecordDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_verified_record_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add verified log")
                        Text("LOG", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (verifiedRecords.isEmpty()) {
                    Text(
                        text = "No verified ownership entries yet. Tap LOG to test local offline Room persistence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                } else {
                    verifiedRecords.take(6).forEach { record ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${record.category}: ${record.title}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val details = buildList {
                                    record.odometerKm?.let { add("$it km") }
                                    record.brand?.let { add(it) }
                                    record.specification?.let { add(it) }
                                    record.costDzd?.let { add("$it DZD") }
                                }.joinToString(" • ").ifEmpty { "Manual entry" }
                                Text(details, style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
                            }
                            IconButton(onClick = { onDeleteVerifiedRecord(record.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record", tint = SlateTelemetry)
                            }
                        }
                        HorizontalDivider(color = SubtleDivider)
                    }
                }
            }
        }

        // Configurable AI Model Registry (Verified Defaults + Graceful Fallbacks)
        item {
            AutomotiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CONFIGURABLE AI MODEL REGISTRY", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Optional Cloud AI (wires in Milestone 4) • Verified defaults with offline fallback chain",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry
                        )
                    }
                    IconButton(
                        onClick = onResetAiModelOverrides,
                        modifier = Modifier.testTag("reset_ai_registry_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset AI model registry")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                aiModelConfigs.forEach { cfg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cfg.slot.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { editingAiSlot = cfg }) {
                                Text("EDIT", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            text = "Model: ${cfg.activeModelId}${if (cfg.isUserOverridden) " (Custom)" else " (Verified Default)"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cfg.isUserOverridden) StatusDemo else StatusVerified
                        )
                        Text(
                            text = "Fallback: ${cfg.fallbackChain.joinToString(" → ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                        Text(
                            text = cfg.billingRequirement,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                    HorizontalDivider(color = SubtleDivider)
                }
            }
        }

        // Local Security & Mode Audit Log
        item {
            Text("RECENT AUDIT LOGS", style = MaterialTheme.typography.titleSmall)
        }
        items(auditLogs.take(10), key = { it.id }) { log ->
            val ts = remember(log.timestampMs) {
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestampMs))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(ts, style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                Text("[${log.category}]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(log.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showAddRecordDialog) {
        AddVerifiedRecordDialog(
            onDismiss = { showAddRecordDialog = false },
            onConfirm = { cat, title, odo, brand, spec, cost, notes ->
                onAddVerifiedRecord(cat, title, odo, brand, spec, cost, notes)
                showAddRecordDialog = false
            }
        )
    }

    editingAiSlot?.let { slotConfig ->
        EditAiModelDialog(
            config = slotConfig,
            onDismiss = { editingAiSlot = null },
            onSave = { newId ->
                onUpdateAiModelOverride(slotConfig.slot, newId)
                editingAiSlot = null
            }
        )
    }

    exportedConfigJson?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExportPreview,
            title = { Text("Exported Configuration (Creator Credited)") },
            text = {
                Text(
                    text = json,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissExportPreview) {
                    Text("CLOSE")
                }
            }
        )
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AddVerifiedRecordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf("Oil Change") }
    var title by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Verified Ownership Log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Leave unknown fields blank — COOLRAY BATTLE never invents missing mileage or specs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTelemetry
                )
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (Required)") },
                    singleLine = true,
                    modifier = Modifier.testTag("record_title_input")
                )
                OutlinedTextField(value = odometer, onValueChange = { odometer = it }, label = { Text("Odometer (km, optional)") }, singleLine = true)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand (optional)") }, singleLine = true)
                OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Spec (e.g. 5W-30, optional)") }, singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost DZD (optional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(category, title, odometer, brand, spec, cost, notes) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_verified_record_btn")
            ) {
                Text("SAVE LOCALLY")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@Composable
private fun EditAiModelDialog(
    config: AiModelSlotConfig,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var modelId by remember(config) { mutableStateOf(config.activeModelId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure AI Model ID") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(config.slot.title, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Verified default: ${config.slot.verifiedDefaultModelId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTelemetry
                )
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model Identifier") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(modelId) }) { Text("APPLY") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}
