package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.core.branding.CreatorWatermarkFooter
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfo
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dedicated Driving Workspace prioritizing high-legibility navigation (Google Maps),
 * real host-device GPS & compass telemetry (strictly separated from vehicle telemetry),
 * and glove-friendly Android system media transport controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriveScreen(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    mediaState: MediaDeckState,
    onLaunchNavigation: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onSaveNavShortcuts: (String, String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaVolUp: () -> Unit,
    onMediaVolDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    var destinationInput by remember { mutableStateOf("") }
    var editingShortcuts by remember { mutableStateOf(false) }
    var homeInput by remember(preferences.homeNavAddress) { mutableStateOf(preferences.homeNavAddress) }
    var workInput by remember(preferences.workNavAddress) { mutableStateOf(preferences.workNavAddress) }

    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && vehicleTelemetry != null
    val primarySpeedValue = when {
        isDemo -> vehicleTelemetry?.speedKmh?.roundToInt()?.toString() ?: "--"
        deviceTelemetry.gpsSpeedKmh != null -> deviceTelemetry.gpsSpeedKmh.roundToInt().toString()
        else -> "--"
    }
    val speedSourceLabel = when {
        isDemo -> "VEHICLE SPEED • DEMO SIMULATED"
        deviceTelemetry.gpsSpeedKmh != null -> "HOST DEVICE GPS SPEED • NOT VEHICLE CAN"
        else -> "SPEED UNAVAILABLE • NO GPS LOCK / VEHICLE"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drive_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DRIVE COCKPIT", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Google Maps Navigation • Readable Telemetry • Media",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry
                        )
                    }
                    OperatingModePill(mode = operatingMode)
                }
            }

            // Primary Speed & Tactical Compass Cluster + Media Deck
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DriveSpeedAndCompassCard(
                            speedText = primarySpeedValue,
                            speedSource = speedSourceLabel,
                            isDemo = isDemo,
                            deviceTelemetry = deviceTelemetry,
                            vehicleTelemetry = vehicleTelemetry,
                            modifier = Modifier.weight(1.1f)
                        )
                        DriveMediaDeckCard(
                            media = mediaState,
                            onPrev = onMediaPrev,
                            onPlayPause = onMediaPlayPause,
                            onNext = onMediaNext,
                            onVolUp = onMediaVolUp,
                            onVolDown = onMediaVolDown,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DriveSpeedAndCompassCard(
                            speedText = primarySpeedValue,
                            speedSource = speedSourceLabel,
                            isDemo = isDemo,
                            deviceTelemetry = deviceTelemetry,
                            vehicleTelemetry = vehicleTelemetry
                        )
                        DriveMediaDeckCard(
                            media = mediaState,
                            onPrev = onMediaPrev,
                            onPlayPause = onMediaPlayPause,
                            onNext = onMediaNext,
                            onVolUp = onMediaVolUp,
                            onVolDown = onMediaVolDown
                        )
                    }
                }
            }

            // Google Maps Navigation & Destination Command Card
            item {
                AutomotiveCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("GOOGLE MAPS NAVIGATION", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(
                            onClick = onOpenGoogleMaps,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("drive_open_google_maps_btn")
                        ) {
                            Text("OPEN MAPS", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = destinationInput,
                            onValueChange = { destinationInput = it },
                            label = { Text("Enter destination or city") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drive_destination_input")
                        )
                        Button(
                            onClick = {
                                if (destinationInput.isNotBlank()) {
                                    onLaunchNavigation(destinationInput)
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .testTag("drive_start_nav_btn")
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = "Start Navigation")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Home & Work Quick Routes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DriveQuickRouteCard(
                            icon = Icons.Rounded.Home,
                            title = "HOME",
                            address = preferences.homeNavAddress,
                            onClick = { onLaunchNavigation(preferences.homeNavAddress) },
                            modifier = Modifier.weight(1f)
                        )
                        DriveQuickRouteCard(
                            icon = Icons.Rounded.Work,
                            title = "WORK",
                            address = preferences.workNavAddress,
                            onClick = { onLaunchNavigation(preferences.workNavAddress) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DrivePoiChip(Icons.Rounded.LocalGasStation, "Fuel Station") { onSearchPoi("gas station near me") }
                        DrivePoiChip(Icons.Rounded.Build, "Geely Service") { onSearchPoi("Geely service center") }
                        DrivePoiChip(Icons.Rounded.LocalParking, "Parking") { onSearchPoi("parking near me") }
                        DrivePoiChip(Icons.Rounded.LocalCafe, "Coffee Stop") { onSearchPoi("cafe near me") }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    if (editingShortcuts) {
                        OutlinedTextField(
                            value = homeInput,
                            onValueChange = { homeInput = it },
                            label = { Text("Saved Home Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = workInput,
                            onValueChange = { workInput = it },
                            label = { Text("Saved Work Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSaveNavShortcuts(homeInput, workInput)
                                    editingShortcuts = false
                                }
                            ) {
                                Text("SAVE SHORTCUTS")
                            }
                            OutlinedButton(onClick = { editingShortcuts = false }) {
                                Text("CANCEL")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { editingShortcuts = true },
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text("EDIT HOME / WORK ADDRESSES", style = MaterialTheme.typography.labelSmall)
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
}

@Composable
private fun DriveSpeedAndCompassCard(
    speedText: String,
    speedSource: String,
    isDemo: Boolean,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    modifier: Modifier = Modifier
) {
    val accent = if (isDemo) StatusDemo else MaterialTheme.colorScheme.primary
    val heading = deviceTelemetry.compassHeadingDeg ?: 0f

    AutomotiveCard(
        modifier = modifier,
        borderColor = if (isDemo) StatusDemo.copy(alpha = 0.6f) else HairlineBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.REFRACTIVE_TILE,
                    shape = RoundedCornerShape(8.dp),
                    accentGlowColor = if (isDemo) StatusDemo else StatusDeviceInfo,
                    elevationOverride = 3.dp
                ) {
                    Text(
                        text = speedSource,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDemo) StatusDemo else StatusDeviceInfo,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = speedText,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                        color = if (isDemo) StatusDemo else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "KM/H",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateTelemetry,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "GEAR: ${vehicleTelemetry?.gearPosition ?: "--"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateTelemetry
                    )
                    Text(
                        text = "RPM: ${vehicleTelemetry?.engineRpm ?: "--"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateTelemetry
                    )
                }
            }

            // Precision Tactical Compass Dial (driven by real device magnetometer)
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                val compassRingColor = MaterialTheme.colorScheme.outline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.44f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = compassRingColor,
                        radius = r,
                        center = center,
                        style = Stroke(width = 3f)
                    )
                    val rad = Math.toRadians((heading - 90f).toDouble())
                    val tip = Offset(
                        x = center.x + (cos(rad) * r * 0.85f).toFloat(),
                        y = center.y + (sin(rad) * r * 0.85f).toFloat()
                    )
                    drawLine(
                        color = accent,
                        start = center,
                        end = tip,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = deviceTelemetry.compassHeadingDeg?.let { "${it.roundToInt()}°" } ?: "--°",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "HDG",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTelemetry
                    )
                }
            }
        }
    }
}

@Composable
private fun DriveMediaDeckCard(
    media: MediaDeckState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onVolUp: () -> Unit,
    onVolDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    AutomotiveCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("IN-CAR MEDIA DECK", style = MaterialTheme.typography.titleSmall)
            Text(
                text = if (media.isAudioPlaying) "PLAYING • ${media.volumePercent}%" else "READY • ${media.volumePercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = media.lastActionNote,
            style = MaterialTheme.typography.bodySmall,
            color = SlateTelemetry
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolDown, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.VolumeDown, contentDescription = "Volume down", tint = SlateTelemetry)
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(30.dp))
            }
            LiquidGlassSurface(
                onClick = onPlayPause,
                variant = LiquidGlassVariant.AGENTIC_GLOW,
                shape = CircleShape,
                accentGlowColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(58.dp)
                    .testTag("drive_media_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (media.isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onVolUp, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume up", tint = SlateTelemetry)
            }
        }
    }
}

@Composable
private fun DriveQuickRouteCard(
    icon: ImageVector,
    title: String,
    address: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 66.dp),
        variant = LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(address, style = MaterialTheme.typography.labelSmall, color = SlateTelemetry, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DrivePoiChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        onClick = onClick,
        variant = LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
