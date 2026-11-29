package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.branding.CreatorWatermarkFooter
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.HubPanelId
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import kotlin.math.roundToInt

/**
 * Configurable Cockpit Hub with user-reordered & toggleable functional panels
 * (persisted in DataStore) rather than a static wall of buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HubScreen(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    installedApps: List<InstalledAppInfo>,
    mediaState: MediaDeckState,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    onTogglePanelVisibility: (HubPanelId) -> Unit,
    onMovePanel: (HubPanelId, Boolean) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenFullAppDrawer: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenCapabilities: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenVision: () -> Unit = {},
    onOpenAutomations: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var editMode by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.battleColors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("hub_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("COMMAND HUB", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (editMode) "Reorder or toggle your cockpit panels" else "Configurable automotive workspace",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateTelemetry
                    )
                }
                OutlinedButton(
                    onClick = { editMode = !editMode },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hub_edit_layout_btn")
                ) {
                    Icon(
                        imageVector = if (editMode) Icons.Rounded.Done else Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                    Text(if (editMode) "DONE" else "CONFIGURE", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenVision,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("hub_open_vision_btn")
                ) {
                    Text("VISION", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenAutomations,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("hub_open_automations_btn")
                ) {
                    Text("AUTO", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                Button(
                    onClick = onOpenStudio,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("hub_open_studio_btn")
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                    Text(stringResource(R.string.nav_studio).uppercase(), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }

        if (editMode) {
            item {
                AutomotiveCard {
                    Text("PANEL LAYOUT MANAGER", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Changes are saved locally to your profile preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateTelemetry
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    preferences.hubPanelOrder.forEachIndexed { index, panel ->
                        val isVisible = panel !in preferences.hiddenHubPanels
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            variant = LiquidGlassVariant.REFRACTIVE_TILE,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(panel.title, style = MaterialTheme.typography.titleSmall)
                                    Text(panel.description, style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMovePanel(panel, true) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(
                                        onClick = { onMovePanel(panel, false) },
                                        enabled = index < preferences.hubPanelOrder.lastIndex,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                    }
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { onTogglePanelVisibility(panel) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val activePanels = preferences.hubPanelOrder.filter { it !in preferences.hiddenHubPanels }
            if (activePanels.isEmpty()) {
                item {
                    AutomotiveCard {
                        Text("All panels are currently hidden.", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(onClick = { editMode = true }) {
                            Text("ENABLE PANELS")
                        }
                    }
                }
            } else {
                activePanels.forEach { panel ->
                    item(key = panel.name) {
                        when (panel) {
                            HubPanelId.NAVIGATION -> {
                                AutomotiveCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("NAVIGATION SHORTCUTS", style = MaterialTheme.typography.titleSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onNavigateMaps(preferences.homeNavAddress) },
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                        ) {
                                            Text("HOME", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onNavigateMaps(preferences.workNavAddress) },
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                        ) {
                                            Text("WORK", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            HubPanelId.MEDIA -> {
                                AutomotiveCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("MEDIA TRANSPORT", style = MaterialTheme.typography.titleSmall)
                                        }
                                        Text("VOL ${mediaState.volumePercent}%", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        IconButton(onClick = onMediaPrev) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous") }
                                        IconButton(onClick = onMediaPlayPause) {
                                            Icon(
                                                if (mediaState.isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = "Play/Pause",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = onMediaNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next") }
                                    }
                                }
                            }

                            HubPanelId.PINNED_APPS -> {
                                AutomotiveCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("QUICK LAUNCH APPS", style = MaterialTheme.typography.titleSmall)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenFullAppDrawer,
                                            modifier = Modifier.heightIn(min = 38.dp).testTag("hub_open_all_apps_btn")
                                        ) {
                                            Text("ALL (${installedApps.size})", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        installedApps.take(6).forEach { app ->
                                            LiquidGlassSurface(
                                                onClick = { onLaunchApp(app.packageName) },
                                                variant = LiquidGlassVariant.REFRACTIVE_TILE,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HubPanelId.VEHICLE_SUMMARY -> {
                                val telemetry = vehicleTelemetry
                                val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && telemetry != null
                                val isConnected = operatingMode == OperatingMode.CONNECTED_VERIFIED && telemetry != null
                                AutomotiveCard(
                                    borderColor = when {
                                        isConnected -> StatusVerified.copy(alpha = 0.55f)
                                        isDemo -> StatusDemo.copy(alpha = 0.55f)
                                        else -> colors.borderHairline
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(
                                                Icons.Rounded.Security,
                                                contentDescription = null,
                                                tint = when {
                                                    isConnected -> StatusVerified
                                                    isDemo -> StatusDemo
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                            Text("VEHICLE STATUS", style = MaterialTheme.typography.titleSmall)
                                        }
                                        OutlinedButton(onClick = onOpenCapabilities, modifier = Modifier.heightIn(min = 38.dp)) {
                                            Text("SCAN", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = when {
                                            isConnected && telemetry != null -> "VERIFIED OBD-II • ${telemetry.speedKmh?.roundToInt() ?: 0} km/h • RPM ${telemetry.engineRpm ?: 0}"
                                            isDemo && telemetry != null -> "DEMO SIMULATED • ${telemetry.speedKmh?.roundToInt() ?: 0} km/h • Gear ${telemetry.gearPosition}"
                                            else -> "No physical Coolray Battle connected. Zero telemetry fabricated."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            isConnected -> StatusVerified
                                            isDemo -> StatusDemo
                                            else -> colors.slateTelemetry
                                        }
                                    )
                                }
                            }

                            HubPanelId.HOST_DEVICE -> {
                                AutomotiveCard(borderColor = StatusDeviceInfo.copy(alpha = 0.35f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = StatusDeviceInfo)
                                        Text("HOST DEVICE ONLY", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Battery ${deviceTelemetry.phoneBatteryPercent ?: "--"}% • RAM ${deviceTelemetry.ramUsedMb}/${deviceTelemetry.ramTotalMb}MB • ${deviceTelemetry.thermalStatusLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.slateTelemetry
                                    )
                                }
                            }

                            HubPanelId.BATTLE_AI_QUICK -> {
                                AutomotiveCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column {
                                                Text("BATTLE AI CO-PILOT", style = MaterialTheme.typography.titleSmall)
                                                Text("Gemini multi-turn chat & live voice", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                            }
                                        }
                                        Button(onClick = onOpenAi, modifier = Modifier.heightIn(min = 42.dp)) {
                                            Text("OPEN AI", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            CreatorWatermarkFooter(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
