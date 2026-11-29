package com.hammoudalouai.coolraybattle.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.BuildConfig
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.ai.AiModelSlotConfig
import com.hammoudalouai.coolraybattle.core.ai.AiWorkloadSlot
import com.hammoudalouai.coolraybattle.core.ai.BattleAiMode
import com.hammoudalouai.coolraybattle.core.branding.CreatorBranding
import com.hammoudalouai.coolraybattle.core.cockpit.AmbientSoundEnvironment
import com.hammoudalouai.coolraybattle.core.link.BattleLinkState
import com.hammoudalouai.coolraybattle.core.security.PinVerifyResult
import com.hammoudalouai.coolraybattle.data.local.AuditLogEntity
import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.CareDraftExtractor
import com.hammoudalouai.coolraybattle.data.local.CareEventDraft
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.data.local.VehicleProfileEntity
import com.hammoudalouai.coolraybattle.data.local.VerifiedMaintenanceEntity
import com.hammoudalouai.coolraybattle.data.local.WheelFinishPreset
import com.hammoudalouai.coolraybattle.launcher.GestureConfigEngine
import com.hammoudalouai.coolraybattle.launcher.GestureTargetAction
import com.hammoudalouai.coolraybattle.launcher.LauncherGestureSlot
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.SecurityPinDialog
import com.hammoudalouai.coolraybattle.ui.components.SecurityPinDialogMode
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsTab(val label: String) {
    APPEARANCE("Appearance"),
    EXPERIENCE("Experience"),
    VEHICLE("Vehicle & Care"),
    AI("AI & Voice"),
    AUTOMATION("Automation"),
    SYSTEM("System & Backup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemSettingsScreen(
    isLauncherAliasEnabled: Boolean,
    preferences: BattlePreferences = BattlePreferences(),
    profiles: List<VehicleProfileEntity> = emptyList(),
    aiModelConfigs: List<AiModelSlotConfig>,
    verifiedRecords: List<VerifiedMaintenanceEntity>,
    auditLogs: List<AuditLogEntity>,
    exportedConfigJson: String?,
    pendingCareDraft: CareEventDraft? = null,
    battleLinkState: BattleLinkState = BattleLinkState(),
    isPinConfigured: Boolean = false,
    isCloudAllowed: Boolean = true,
    onToggleLauncherAlias: (Boolean) -> Unit,
    onOpenHomeChooser: () -> Unit,
    onOpenNativeSettings: () -> Unit,
    onAddVerifiedRecord: (String, String, String, String, String, String, String, String?, String) -> Unit,
    onDeleteVerifiedRecord: (Long) -> Unit,
    onPrepareCareDraftFromText: (String) -> Unit = {},
    onPrepareCareDraftFromReceipt: (Uri) -> Unit = {},
    onDismissPendingCareDraft: () -> Unit = {},
    onSelectProfile: (String) -> Unit = {},
    onApplySavedProfile: (VehicleProfileEntity) -> Unit = {},
    onDeleteCustomProfile: (String) -> Unit = {},
    onSaveCustomDesignProfile: (String, Long, String) -> Unit = { _, _, _ -> },
    onSetShowroomLighting: (ShowroomLighting) -> Unit = {},
    onSelectWheelFinish: (String) -> Unit = {},
    onSetAmbientSound: (AmbientSoundEnvironment) -> Unit = {},
    onSetAudioMixing: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    onSetReducedMotion: (Boolean) -> Unit = {},
    onSetSimulateFlymeHu: (Boolean) -> Unit = {},
    onSetDrawerColumns: (Int) -> Unit = {},
    onSetGestureMapping: (LauncherGestureSlot, GestureTargetAction) -> Unit = { _, _ -> },
    onResetGestureMappings: () -> Unit = {},
    onToggleHomeWidget: (String, Boolean) -> Unit = { _, _ -> },
    onSetAiMode: (BattleAiMode) -> Unit = {},
    onSetAiVoicePreferences: (String, Boolean) -> Unit = { _, _ -> },
    onOpenAutomations: () -> Unit = {},
    onOpenVehicleIntelligence: () -> Unit = {},
    onVerifySecurityPin: (String) -> PinVerifyResult = { PinVerifyResult.Verified },
    onConfigureSecurityPin: (String) -> Boolean = { false },
    onClearSecurityPin: () -> Unit = {},
    onSetCloudPrivacyAllowed: (Boolean) -> Unit = {},
    onSyncBattleLink: () -> Unit = {},
    onSignOutBattleLink: () -> Unit = {},
    onSaveBackupToUri: (Uri) -> Unit = {},
    onImportBackupJson: (Uri) -> Unit = {},
    onUpdateAiModelOverride: (AiWorkloadSlot, String) -> Unit,
    onResetAiModelOverrides: () -> Unit,
    onGenerateExportPreview: () -> Unit,
    onDismissExportPreview: () -> Unit,
    onOpenStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.battleColors

    var activeTab by rememberSaveable { mutableStateOf(SettingsTab.APPEARANCE) }
    var showAddRecordDialog by remember { mutableStateOf(false) }
    var editingAiSlot by remember { mutableStateOf<AiModelSlotConfig?>(null) }
    var selectedCareFilter by remember { mutableStateOf("All") }
    var smartCareInput by remember { mutableStateOf("") }
    var customProfileName by remember { mutableStateOf("") }
    var pinDialogMode by remember { mutableStateOf<SecurityPinDialogMode?>(null) }
    var pinActionDescription by remember { mutableStateOf<String?>(null) }
    var pendingVerifiedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val runWithPinCheck: (String, () -> Unit) -> Unit = { description, action ->
        if (isPinConfigured) {
            pinActionDescription = description
            pendingVerifiedAction = action
            pinDialogMode = SecurityPinDialogMode.VERIFY
        } else {
            action()
        }
    }

    val receiptOcrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPrepareCareDraftFromReceipt(uri)
        }
    }

    val jsonExportSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onSaveBackupToUri(uri)
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runWithPinCheck("Enter your Security PIN to import a backup file.") {
                onImportBackupJson(uri)
            }
        }
    }

    val careAnalytics = remember(verifiedRecords) {
        BattleLocalRepository.computeCareAnalytics(verifiedRecords)
    }
    val careIntelligence = remember(verifiedRecords) {
        CareDraftExtractor.computeMaintenanceIntelligence(verifiedRecords)
    }
    val gestureMappings = remember(preferences.gestureMappingsRaw) {
        GestureConfigEngine.parse(preferences.gestureMappingsRaw)
    }
    val gestureConflicts = remember(gestureMappings) {
        GestureConfigEngine.detectConflicts(gestureMappings)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SETTINGS & SYSTEM",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Organized cockpit customization, ownership memory, AI routing, and backup",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateTelemetry
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (activeTab) {
            SettingsTab.APPEARANCE -> {
                item {
                    AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.studio_title).uppercase(),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.studio_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.slateTelemetry
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenStudio,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_open_studio_btn")
                            ) {
                                Text(stringResource(R.string.nav_studio).uppercase(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                item {
                    AutomotiveCard {
                        Text("SYSTEM THEMES (5 PROFILES)", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BattleAccentPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = BattleAccentPreset.fromId(preferences.activeProfileId) == preset,
                                    onClick = { onSelectProfile(preset.id) },
                                    label = { Text("${preset.label} Edition", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("3D STUDIO ENVIRONMENT", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShowroomLighting.entries.forEach { rig ->
                                FilterChip(
                                    selected = preferences.showroomLighting == rig,
                                    onClick = { onSetShowroomLighting(rig) },
                                    label = { Text(rig.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("ALLOY WHEEL FINISH", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WheelFinishPreset.entries.forEach { wf ->
                                FilterChip(
                                    selected = preferences.wheelFinishId.equals(wf.id, ignoreCase = true),
                                    onClick = { onSelectWheelFinish(wf.id) },
                                    label = { Text(wf.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                item {
                    AutomotiveCard {
                        Text("SAVED PROFILES & CUSTOM PRESETS", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customProfileName,
                                onValueChange = { customProfileName = it },
                                label = { Text("Save Custom Profile Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (customProfileName.isNotBlank()) {
                                        onSaveCustomDesignProfile(
                                            customProfileName,
                                            BattleAccentPreset.fromId(preferences.activeProfileId).accentHex,
                                            preferences.showroomLighting.name
                                        )
                                        customProfileName = ""
                                    }
                                },
                                enabled = customProfileName.isNotBlank(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("SAVE", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (profiles.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            profiles.forEach { prof ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prof.name, style = MaterialTheme.typography.bodyMedium)
                                        Text("${prof.accentPresetId} • ${prof.environmentPreset}", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                    }
                                    Row {
                                        TextButton(onClick = { onApplySavedProfile(prof) }) {
                                            Text("APPLY", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (prof.id.startsWith("CUSTOM_")) {
                                            IconButton(onClick = { onDeleteCustomProfile(prof.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete custom profile", tint = colors.slateTelemetry)
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = SubtleDivider)
                            }
                        }
                    }
                }
            }

            SettingsTab.EXPERIENCE -> {
                item {
                    AutomotiveCard {
                        Text("INTERACTION, HAPTICS & VIEWPORT", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Restrained Haptic Feedback", style = MaterialTheme.typography.bodyMedium)
                                Text("Subtle tactile confirmation on switches & presets.", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                            }
                            Switch(checked = preferences.hapticsEnabled, onCheckedChange = onSetHapticsEnabled)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reduced Motion", style = MaterialTheme.typography.bodyMedium)
                                Text("Minimizes screen transitions across panels.", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                            }
                            Switch(checked = preferences.reducedMotion, onCheckedChange = onSetReducedMotion)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Flyme Auto 14.6\" Head-Unit Frame", style = MaterialTheme.typography.bodyMedium)
                                Text("Simulate 1920x1080 widescreen cabin display.", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                            }
                            Switch(checked = preferences.simulateFlymeHu, onCheckedChange = onSetSimulateFlymeHu)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("App Drawer Grid Columns: ${preferences.drawerColumns}", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 5, 6).forEach { cols ->
                                FilterChip(
                                    selected = preferences.drawerColumns == cols,
                                    onClick = { onSetDrawerColumns(cols) },
                                    label = { Text("$cols Cols", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Acoustic Mixing & Ambient Profile", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AmbientSoundEnvironment.entries.forEach { env ->
                                FilterChip(
                                    selected = preferences.ambientSoundEnv == env,
                                    onClick = { onSetAmbientSound(env) },
                                    label = { Text(env.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Text("Ambient Level: ${(preferences.ambientVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = preferences.ambientVolume,
                            onValueChange = { onSetAudioMixing(it, preferences.interactionCuesVolume, preferences.quietDrivingMode) }
                        )
                        Text("UI Cues Volume: ${(preferences.interactionCuesVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = preferences.interactionCuesVolume,
                            onValueChange = { onSetAudioMixing(preferences.ambientVolume, it, preferences.quietDrivingMode) }
                        )
                    }
                }

                item {
                    AutomotiveCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("LAUNCHER GESTURES (CONFLICT-CHECKED)", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = onResetGestureMappings, modifier = Modifier.testTag("reset_gestures_btn")) {
                                Text("RESET DEFAULTS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        gestureMappings.forEach { (slot, act) ->
                            var menuExpanded by remember(slot) { mutableStateOf(false) }
                            val isDisabled = act == GestureTargetAction.NONE
                            val isDuplicate = act in gestureConflicts.duplicateActions
                            val isEdgeConflict = slot.systemEdgeConflictRisk && !isDisabled
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.label, style = MaterialTheme.typography.bodySmall)
                                    val slotStatusHint = when {
                                        isDuplicate -> "Duplicate assignment"
                                        isEdgeConflict -> "May conflict with system Back gesture"
                                        isDisabled -> "Disabled — no runtime trigger"
                                        else -> "Active on Home"
                                    }
                                    Text(
                                        text = slotStatusHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isDuplicate -> StatusFault
                                            isEdgeConflict -> StatusDemo
                                            else -> colors.slateTelemetry
                                        }
                                    )
                                }
                                Box {
                                    OutlinedButton(onClick = { menuExpanded = true }, modifier = Modifier.testTag("gesture_slot_${slot.name}")) {
                                        Text(act.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        GestureTargetAction.entries.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.label, style = MaterialTheme.typography.bodySmall) },
                                                onClick = { menuExpanded = false; onSetGestureMapping(slot, option) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("HOME WIDGET VISIBILITY", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CLOCK", "NAV", "MEDIA", "TELEMETRY", "APPS", "CONTROLS").forEach { key ->
                                val visible = key !in preferences.hiddenHomeWidgets
                                FilterChip(
                                    selected = visible,
                                    onClick = { onToggleHomeWidget(key, visible) },
                                    label = { Text(key, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            SettingsTab.VEHICLE -> {
                item {
                    AutomotiveCard {
                        Text("STANDALONE & LAUNCHER MODE", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isLauncherAliasEnabled) "Optional Default Launcher Enabled" else "Standalone App Mode (Default)", style = MaterialTheme.typography.titleMedium)
                                Text("Toggle off anytime to revert cleanly.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                            }
                            Switch(checked = isLauncherAliasEnabled, onCheckedChange = onToggleLauncherAlias, modifier = Modifier.testTag("launcher_mode_switch"))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenHomeChooser, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_home_chooser_btn")) {
                                Text("HOME CHOOSER", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = onOpenVehicleIntelligence, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("VEHICLE PROFILE", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                item {
                    AutomotiveCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BATTLE CARE — OWNERSHIP LOGBOOK", style = MaterialTheme.typography.titleSmall)
                                Text("Verified Room SQLite records • Quarantined from Demo Mode", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                            }
                            Button(onClick = { showAddRecordDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_verified_record_btn")) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add verified log")
                                Text("LOG", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MetaLine("Total Spend (DZD)", "${careAnalytics.totalDzd} DZD (${careAnalytics.recordCount} entries)")
                        careAnalytics.topCategory?.let { topCat ->
                            MetaLine("Top Cost Category", "$topCat (${careAnalytics.categoryTotalsDzd[topCat] ?: 0L} DZD)")
                        }
                        careIntelligence.lastOilKm?.let { lastKm ->
                            MetaLine("Oil Intelligence", "Last $lastKm km -> Next ~${careIntelligence.recommendedNextOilKm} km")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = smartCareInput,
                            onValueChange = { smartCareInput = it },
                            label = { Text("Smart Darija / FR / EN entry") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("care_smart_input")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (smartCareInput.isNotBlank()) {
                                        onPrepareCareDraftFromText(smartCareInput)
                                        smartCareInput = ""
                                    }
                                },
                                enabled = smartCareInput.isNotBlank(),
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("care_draft_text_btn")
                            ) { Text("PREPARE DRAFT", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { receiptOcrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("care_ocr_receipt_btn")
                            ) { Text("SCAN RECEIPT OCR", style = MaterialTheme.typography.labelSmall) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("All", "Oil Change", "Tires", "Brakes", "Filter", "Repair", "Wash").forEach { cat ->
                                FilterChip(
                                    selected = selectedCareFilter == cat,
                                    onClick = { selectedCareFilter = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val visibleRecords = remember(verifiedRecords, selectedCareFilter) {
                            if (selectedCareFilter == "All") verifiedRecords
                            else verifiedRecords.filter { it.category.equals(selectedCareFilter, ignoreCase = true) }
                        }
                        if (visibleRecords.isEmpty()) {
                            Text("No verified entries yet. Tap LOG to record services or DZD receipts.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                        } else {
                            visibleRecords.take(15).forEach { record ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${record.category}: ${record.title}", style = MaterialTheme.typography.titleMedium)
                                            if (!record.receiptPhotoUri.isNullOrBlank()) {
                                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "Receipt", tint = StatusVerified)
                                            }
                                        }
                                        val details = buildList {
                                            record.odometerKm?.let { add("$it km") }
                                            record.brand?.let { add(it) }
                                            record.costDzd?.let { add("$it DZD") }
                                        }.joinToString(" • ").ifEmpty { "Manual entry" }
                                        Text(details, style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                                    }
                                    IconButton(onClick = {
                                        runWithPinCheck("Enter your Security PIN to delete '${record.title}'.") {
                                            onDeleteVerifiedRecord(record.id)
                                        }
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete record", tint = colors.slateTelemetry)
                                    }
                                }
                                HorizontalDivider(color = SubtleDivider)
                            }
                        }
                    }
                }
            }

            SettingsTab.AI -> {
                item {
                    AutomotiveCard {
                        Text("BATTLE AI PREFERENCES & VOICE", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Allow Cloud AI & BATTLE LINK", style = MaterialTheme.typography.bodyMedium)
                                Text("Disable anytime for 100% offline privacy.", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                            }
                            Switch(checked = isCloudAllowed, onCheckedChange = onSetCloudPrivacyAllowed)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Default Reasoning Mode", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BattleAiMode.entries.forEach { m ->
                                FilterChip(
                                    selected = preferences.aiModeName == m.name,
                                    onClick = { onSetAiMode(m) },
                                    label = { Text(m.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Voice Language (Speech & TTS)", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("en-US" to "English", "fr-FR" to "Français", "ar-DZ" to "العربية").forEach { (tag, label) ->
                                FilterChip(
                                    selected = preferences.voiceLocaleTag.equals(tag, ignoreCase = true),
                                    onClick = { onSetAiVoicePreferences(tag, preferences.ttsMuted) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                item {
                    AutomotiveCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AI MODEL REGISTRY", style = MaterialTheme.typography.titleSmall)
                                Text("Verified defaults with automatic offline fallback chain", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                            }
                            IconButton(onClick = onResetAiModelOverrides, modifier = Modifier.testTag("reset_ai_registry_btn")) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset AI model registry")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        aiModelConfigs.forEach { cfg ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(cfg.slot.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { editingAiSlot = cfg }) {
                                        Text("EDIT", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    text = "Model: ${cfg.activeModelId}${if (cfg.isUserOverridden) " (Custom)" else " (Default)"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (cfg.isUserOverridden) StatusDemo else StatusVerified
                                )
                                Text("Fallback: ${cfg.fallbackChain.joinToString(" -> ")}", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                            }
                            HorizontalDivider(color = SubtleDivider)
                        }
                    }
                }
            }

            SettingsTab.AUTOMATION -> {
                item {
                    AutomotiveCard {
                        Text("BATTLE AUTOMATIONS & ALERTS", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Event-driven offline triggers monitor OBD-II Bluetooth connections, parked/driving state, network availability, and battery level automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.slateTelemetry
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onOpenAutomations, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("OPEN AUTOMATIONS", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        } else {
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("ALERTS PERMS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            SettingsTab.SYSTEM -> {
                item {
                    AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = "Official Creator Attribution", tint = MaterialTheme.colorScheme.primary)
                            Text("ABOUT, SECURITY PIN & JSON v2 BACKUP", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(CreatorBranding.PRODUCT_NAME, style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Bold))
                        Text(
                            text = stringResource(R.string.creator_attribution),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_creator_attribution")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MetaLine("Original Creator", CreatorBranding.CREATOR_IDENTITY)
                        MetaLine("Application ID", BuildConfig.APPLICATION_ID)
                        MetaLine("Version", BuildConfig.VERSION_NAME)
                        MetaLine("Target Vehicle", "2026 Geely Coolray Battle (Algeria / Flyme Auto)")
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    jsonExportSaver.launch("coolray_battle_backup_$stamp.json")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Text("SAVE BACKUP", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { jsonImportLauncher.launch("application/json") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_config_json_btn")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                Text("IMPORT JSON", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onGenerateExportPreview,
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("export_config_json_btn")
                            ) {
                                Text("PREVIEW / SHARE JSON", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = onOpenNativeSettings, modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("open_android_settings_btn")) {
                                Text("ANDROID SETTINGS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                item {
                    AutomotiveCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local Security PIN", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (isPinConfigured) "Active (PBKDF2 hashed) • Protects DTC clear, delete & import" else "Optional 4-8 digit PIN for destructive actions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPinConfigured) StatusVerified else colors.slateTelemetry
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isPinConfigured) {
                                    OutlinedButton(onClick = { pinActionDescription = null; pendingVerifiedAction = null; pinDialogMode = SecurityPinDialogMode.CHANGE }, modifier = Modifier.testTag("change_pin_btn")) {
                                        Text("CHANGE PIN", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { pinActionDescription = null; pendingVerifiedAction = null; pinDialogMode = SecurityPinDialogMode.REMOVE }, modifier = Modifier.testTag("remove_pin_btn")) {
                                        Text("REMOVE", style = MaterialTheme.typography.labelSmall, color = StatusFault)
                                    }
                                } else {
                                    OutlinedButton(onClick = { pinActionDescription = null; pendingVerifiedAction = null; pinDialogMode = SecurityPinDialogMode.SETUP }, modifier = Modifier.testTag("set_pin_btn")) {
                                        Text("SET PIN", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        MetaLine("BATTLE LINK Status", battleLinkState.lastSyncNote)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onSyncBattleLink, enabled = !battleLinkState.isSyncing && isCloudAllowed, modifier = Modifier.weight(1f).heightIn(min = 42.dp)) {
                                Text(if (battleLinkState.isSyncing) "SYNCING..." else "SYNC CLOUD BACKUP", style = MaterialTheme.typography.labelSmall)
                            }
                            if (battleLinkState.isSignedIn) {
                                TextButton(onClick = onSignOutBattleLink) {
                                    Text("SIGN OUT", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                item { Text("RECENT AUDIT LOGS", style = MaterialTheme.typography.titleSmall) }
                items(auditLogs.take(12), key = { it.id }) { log ->
                    val ts = remember(log.timestampMs) {
                        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(log.timestampMs))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ts, style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                        Text("[${log.category}]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(log.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddRecordDialog || pendingCareDraft != null) {
        AddVerifiedRecordDialog(
            initialDraft = pendingCareDraft,
            onDismiss = { showAddRecordDialog = false; onDismissPendingCareDraft() },
            onConfirm = { cat, title, odo, brand, spec, cost, notes, receiptUri, origin ->
                onAddVerifiedRecord(cat, title, odo, brand, spec, cost, notes, receiptUri, origin)
                showAddRecordDialog = false
                onDismissPendingCareDraft()
            }
        )
    }

    editingAiSlot?.let { slotConfig ->
        EditAiModelDialog(
            config = slotConfig,
            onDismiss = { editingAiSlot = null },
            onSave = { newId -> onUpdateAiModelOverride(slotConfig.slot, newId); editingAiSlot = null }
        )
    }

    pinDialogMode?.let { activeMode ->
        SecurityPinDialog(
            mode = activeMode,
            actionDescription = pinActionDescription,
            onVerifyPin = onVerifySecurityPin,
            onConfigurePin = onConfigureSecurityPin,
            onClearPin = onClearSecurityPin,
            onVerified = { pendingVerifiedAction?.invoke() },
            onDismiss = { pinDialogMode = null; pinActionDescription = null; pendingVerifiedAction = null }
        )
    }

    exportedConfigJson?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExportPreview,
            containerColor = colors.graphite,
            title = { Text("Backup JSON v2 (Creator Credited)") },
            text = {
                Box(modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    Text(text = json, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(json)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Text("COPY")
                    }
                    TextButton(onClick = {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_TEXT, json)
                                putExtra(Intent.EXTRA_SUBJECT, "COOLRAY BATTLE JSON Backup")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share COOLRAY BATTLE Backup").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Text("SHARE")
                    }
                    TextButton(onClick = onDismissExportPreview) { Text("CLOSE") }
                }
            }
        )
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AddVerifiedRecordDialog(
    initialDraft: CareEventDraft? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, String?, String) -> Unit
) {
    var category by remember(initialDraft) { mutableStateOf(initialDraft?.category ?: "Oil Change") }
    var title by remember(initialDraft) { mutableStateOf(initialDraft?.title ?: "") }
    var odometer by remember(initialDraft) { mutableStateOf(initialDraft?.odometerKm?.toString() ?: "") }
    var brand by remember(initialDraft) { mutableStateOf(initialDraft?.brand ?: "") }
    var spec by remember(initialDraft) { mutableStateOf(initialDraft?.specification ?: "") }
    var cost by remember(initialDraft) { mutableStateOf(initialDraft?.costDzd?.toString() ?: "") }
    var notes by remember(initialDraft) { mutableStateOf(initialDraft?.notes ?: "") }
    var receiptPhotoUri by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) receiptPhotoUri = uri.toString() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Verified Ownership Log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Leave unknown fields blank — COOLRAY BATTLE never invents missing mileage or specs.", style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (Required)") }, singleLine = true, modifier = Modifier.testTag("record_title_input"))
                OutlinedTextField(value = odometer, onValueChange = { odometer = it }, label = { Text("Odometer (km, optional)") }, singleLine = true)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand (optional)") }, singleLine = true)
                OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Spec (optional)") }, singleLine = true)
                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost DZD (optional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                OutlinedButton(
                    onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().testTag("attach_receipt_photo_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(if (receiptPhotoUri == null) "ATTACH RECEIPT PHOTO" else "RECEIPT PHOTO ATTACHED", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(category, title, odometer, brand, spec, cost, notes, receiptPhotoUri, initialDraft?.inputOrigin ?: "MANUAL") },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_verified_record_btn")
            ) { Text(if (initialDraft != null) "CONFIRM & SAVE" else "SAVE LOCALLY") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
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
                Text("Verified default: ${config.slot.verifiedDefaultModelId}", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                OutlinedTextField(value = modelId, onValueChange = { modelId = it }, label = { Text("Model Identifier") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { onSave(modelId) }) { Text("APPLY") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}
