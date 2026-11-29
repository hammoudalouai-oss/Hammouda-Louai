package com.hammoudalouai.coolraybattle.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.AmbientSoundEnvironment
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.MediaSessionBridgeSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.GlassUsageLevel
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.battleShapes
import com.hammoudalouai.coolraybattle.ui.theme.liquidGlass
import com.hammoudalouai.coolraybattle.ui.theme.rememberBattleHapticTrigger
import com.hammoudalouai.coolraybattle.ui.theme.uiCustomization
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickPanelSheet(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    accentPreset: BattleAccentPreset,
    isLauncherAliasEnabled: Boolean,
    simulateFlymeHu: Boolean,
    mediaBridgeState: MediaSessionBridgeSnapshot = MediaSessionBridgeSnapshot(),
    deviceTelemetry: DeviceTelemetrySnapshot = DeviceTelemetrySnapshot(),
    mediaState: MediaDeckState = MediaDeckState(),
    onDismiss: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleSimulateFlymeHu: (Boolean) -> Unit,
    onSelectProfile: (String) -> Unit,
    onSetShowroomLighting: (ShowroomLighting) -> Unit,
    onSelectPersonality: (CockpitPersonality) -> Unit = {},
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    onSetMediaVolumePercent: (Int) -> Unit = {},
    onToggleMediaMute: () -> Unit = {},
    onSetAmbientSound: (AmbientSoundEnvironment) -> Unit = {},
    onToggleLauncherAlias: (Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit = {},
    onOpenShowroom: () -> Unit = {},
    onOpenDrive: () -> Unit = {},
    onOpenAi: () -> Unit = {},
    onOpenVision: () -> Unit = {},
    onOpenAutomations: () -> Unit = {},
    onOpenCapabilities: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenNativeSettings: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onSelectVisualTheme: (BattleVisualTheme) -> Unit = {},
    onSelectGlassLevel: (GlassUsageLevel) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = MaterialTheme.battleColors
    val customization = MaterialTheme.uiCustomization
    val haptic = rememberBattleHapticTrigger()
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    val initialBrightness = remember {
        runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 140) / 255f
        }.getOrDefault(0.55f)
    }
    var brightnessFraction by remember { mutableFloatStateOf(initialBrightness) }
    val audioMgr = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var volumePct by remember(mediaState.volumePercent) {
        val currentVol = mediaState.volumePercent.takeIf { it > 0 } ?: run {
            val max = audioMgr?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
            val cur = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
            ((cur * 100f) / max).roundToInt()
        }
        mutableFloatStateOf(currentVol.toFloat())
    }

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
                    Column {
                        Text(
                            text = stringResource(R.string.quick_panel_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val bat = deviceTelemetry.phoneBatteryPercent?.let { "$it% battery" } ?: "Host ready"
                        Text(
                            text = "2026 Coolray Battle • $bat",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.slateTelemetry
                        )
                    }
                    OperatingModePill(mode = operatingMode)
                }

                // Direct entry into the live UI Customization Studio
                LiquidGlassSurface(
                    onClick = { haptic(true); onDismiss(); onOpenStudio() },
                    variant = LiquidGlassVariant.AGENTIC_GLOW,
                    shape = MaterialTheme.battleShapes.controlTile,
                    accentGlowColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_panel_open_studio_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.studio_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${customization.visualTheme.displayName} • ${customization.glass.usageLevel.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.slateTelemetry
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.quick_panel_open_studio),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // System connectivity toggles (launch native Android panels cleanly)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic(true)
                            val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                Settings.Panel.ACTION_WIFI
                            } else {
                                Settings.ACTION_WIFI_SETTINGS
                            }
                            runCatching {
                                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Wi-Fi", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            haptic(true)
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bluetooth", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            haptic(true)
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AirplanemodeActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Airplane", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Brightness & Media Volume sliders
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.BrightnessMedium, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Display Brightness", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${(brightnessFraction * 100f).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                    }
                    Slider(
                        value = brightnessFraction,
                        onValueChange = { next ->
                            brightnessFraction = next
                            if (Settings.System.canWrite(context)) {
                                runCatching {
                                    Settings.System.putInt(
                                        context.contentResolver,
                                        Settings.System.SCREEN_BRIGHTNESS,
                                        (next * 255f).roundToInt().coerceIn(8, 255)
                                    )
                                }
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { haptic(true); onToggleMediaMute() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (volumePct <= 1f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Mute or unmute volume",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text("Media Volume", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${volumePct.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                    }
                    Slider(
                        value = volumePct,
                        valueRange = 0f..100f,
                        onValueChange = { next ->
                            volumePct = next
                            onSetMediaVolumePercent(next.roundToInt())
                        }
                    )
                }

                HorizontalDivider(color = colors.borderHairline)

                Column {
                    Text("COCKPIT PERSONALITY", style = MaterialTheme.typography.labelMedium, color = colors.slateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CockpitPersonality.entries.forEach { pers ->
                            FilterChip(
                                selected = preferences.cockpitPersonality == pers,
                                onClick = { haptic(true); onSelectPersonality(pers) },
                                label = { Text(pers.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Column {
                    Text("VISUAL THEME & LIQUID GLASS", style = MaterialTheme.typography.labelMedium, color = colors.slateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            BattleVisualTheme.COOLRAY_BLACKLINE,
                            BattleVisualTheme.LIQUID_GLASS,
                            BattleVisualTheme.TITANIUM_COCKPIT,
                            BattleVisualTheme.REDLINE_SPORT,
                            BattleVisualTheme.AMOLED_STEALTH,
                            BattleVisualTheme.MINIMAL_DAYLIGHT
                        ).forEach { theme ->
                            FilterChip(
                                selected = customization.visualTheme == theme,
                                onClick = {
                                    haptic(true)
                                    onSelectVisualTheme(theme)
                                    onSelectProfile(theme.linkedAccentPreset.id)
                                },
                                label = { Text(theme.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassUsageLevel.entries.forEach { level ->
                            FilterChip(
                                selected = customization.glass.usageLevel == level,
                                onClick = { haptic(true); onSelectGlassLevel(level) },
                                label = { Text(level.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Column {
                    Text("3D STUDIO ENVIRONMENT", style = MaterialTheme.typography.labelMedium, color = colors.slateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShowroomLighting.entries.forEach { rig ->
                            FilterChip(
                                selected = preferences.showroomLighting == rig,
                                onClick = { haptic(true); onSetShowroomLighting(rig) },
                                label = { Text(rig.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Column {
                    Text("AMBIENT SOUNDSCAPE", style = MaterialTheme.typography.labelMedium, color = colors.slateTelemetry)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmbientSoundEnvironment.entries.forEach { env ->
                            FilterChip(
                                selected = preferences.ambientSoundEnv == env,
                                onClick = { haptic(true); onSetAmbientSound(env) },
                                label = { Text(env.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.borderHairline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Demo Simulation Mode", style = MaterialTheme.typography.titleSmall)
                        Text("Simulated car telemetry for offline showroom & testing.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    }
                    Switch(
                        checked = operatingMode == OperatingMode.DEMO_SIMULATED,
                        onCheckedChange = { haptic(true); onToggleDemoMode(it) },
                        modifier = Modifier.testTag("quick_panel_demo_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = colors.slateTelemetry, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Restrained Haptic Feedback", style = MaterialTheme.typography.titleSmall)
                            Text("Subtle tactile confirmation on switches & presets.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                        }
                    }
                    Switch(
                        checked = preferences.hapticsEnabled,
                        onCheckedChange = { onSetHapticsEnabled(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Flyme Auto 14.6\" Viewport", style = MaterialTheme.typography.titleSmall)
                        Text("1920x1080 head-unit bezel aspect simulation.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    }
                    Switch(
                        checked = simulateFlymeHu,
                        onCheckedChange = { haptic(true); onToggleSimulateFlymeHu(it) },
                        modifier = Modifier.testTag("quick_panel_flyme_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Android Default HOME Launcher", style = MaterialTheme.typography.titleSmall)
                        Text("Opt-in launcher alias (reversible anytime).", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    }
                    Switch(
                        checked = isLauncherAliasEnabled,
                        onCheckedChange = { haptic(true); onToggleLauncherAlias(it) },
                        modifier = Modifier.testTag("quick_panel_launcher_switch")
                    )
                }

                if (!mediaBridgeState.listenerAccessGranted) {
                    OutlinedButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                    ) {
                        Text("ENABLE MEDIA TRACKS & NOTIFICATION FEED", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Compact Launchpad
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { onDismiss(); onOpenShowroom() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Showroom", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenDrive() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Cockpit", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenAi() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Battle AI", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenCapabilities() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Intelligence", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenVision() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Vision", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenAutomations() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Automations", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { onDismiss(); onOpenSystemSettings() }, modifier = Modifier.heightIn(min = 46.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Settings", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = onOpenNativeSettings, modifier = Modifier.heightIn(min = 46.dp)) {
                        Text("Android Settings", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
