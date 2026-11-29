package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.core.branding.CreatorWatermarkFooter
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import com.hammoudalouai.coolraybattle.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickPanelSheet(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    accentPreset: BattleAccentPreset,
    isLauncherAliasEnabled: Boolean,
    simulateFlymeHu: Boolean,
    onDismiss: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleSimulateFlymeHu: (Boolean) -> Unit,
    onSelectProfile: (String) -> Unit,
    onSetShowroomLighting: (ShowroomLighting) -> Unit,
    onToggleLauncherAlias: (Boolean) -> Unit,
    onOpenCapabilities: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenNativeSettings: () -> Unit
) {
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = Color.Transparent,
        scrimColor = MaterialTheme.liquidGlass.scrimColor,
        dragHandle = null
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            variant = LiquidGlassVariant.MODAL_OVERLAY,
            shape = sheetShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag("battle_quick_panel"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BATTLE QUICK PANEL", style = MaterialTheme.typography.titleLarge)
                OperatingModePill(mode = operatingMode)
            }

            HorizontalDivider(color = SubtleDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Demo Mode (Simulated)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Isolated simulated vehicle data for phone & emulator testing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                }
                Switch(
                    checked = operatingMode == OperatingMode.DEMO_SIMULATED,
                    onCheckedChange = onToggleDemoMode,
                    modifier = Modifier.testTag("quick_panel_demo_switch")
                )
            }

            Column {
                Text("FINISH & ACCENT PROFILE", style = MaterialTheme.typography.labelMedium, color = SlateTelemetry)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BattleAccentPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = accentPreset == preset,
                            onClick = { onSelectProfile(preset.id) },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            Column {
                Text("3D SHOWROOM LIGHTING RIG", style = MaterialTheme.typography.labelMedium, color = SlateTelemetry)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowroomLighting.entries.forEach { rig ->
                        FilterChip(
                            selected = preferences.showroomLighting == rig,
                            onClick = { onSetShowroomLighting(rig) },
                            label = { Text(rig.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Flyme Auto 14.6\" HU Frame", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (simulateFlymeHu) "Simulating 1920×1080 (16:9) Coolray head-unit proportions" else "Using native host display bounds",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                }
                Switch(
                    checked = simulateFlymeHu,
                    onCheckedChange = onToggleSimulateFlymeHu,
                    modifier = Modifier.testTag("quick_panel_flyme_hu_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Default Launcher Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isLauncherAliasEnabled) "HOME intent alias enabled" else "Standalone App Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry
                    )
                }
                Switch(
                    checked = isLauncherAliasEnabled,
                    onCheckedChange = onToggleLauncherAlias
                )
            }

            HorizontalDivider(color = SubtleDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenCapabilities()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_panel_capabilities_btn")
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SCAN", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenSystemSettings()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_panel_system_btn")
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CARE & SYSTEM", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenNativeSettings()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("quick_panel_android_settings_btn")
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("NATIVE ANDROID SETTINGS FALLBACK", style = MaterialTheme.typography.labelMedium)
            }

                CreatorWatermarkFooter(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
