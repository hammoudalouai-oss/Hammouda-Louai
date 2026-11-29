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
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.DriveCockpitLayout
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDeviceInfo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.viewmodel.ActiveTripRecorderState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Cockpit 2.0 — Adaptive Driving Experience with 4 persisted layouts:
 * Minimal, Performance, Touring, and Everyday + Real Trip Recorder & Weather.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriveScreen(
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    mediaState: MediaDeckState,
    weatherState: WeatherSnapshot = WeatherSnapshot(),
    activeTripState: ActiveTripRecorderState = ActiveTripRecorderState(),
    onSelectDriveLayout: (DriveCockpitLayout) -> Unit = {},
    onStartTrip: () -> Unit = {},
    onStopAndSaveTrip: (String) -> Unit = {},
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
    val colors = MaterialTheme.battleColors
    var destinationInput by rememberSaveable { mutableStateOf("") }
    var editingShortcuts by rememberSaveable { mutableStateOf(false) }
    var homeInput by remember(preferences.homeNavAddress) { mutableStateOf(preferences.homeNavAddress) }
    var workInput by remember(preferences.workNavAddress) { mutableStateOf(preferences.workNavAddress) }

    val layout = preferences.driveCockpitLayout
    val telemetry = vehicleTelemetry
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && telemetry != null
    val isConnected = operatingMode == OperatingMode.CONNECTED_VERIFIED && telemetry != null
    val primarySpeedValue = when {
        (isDemo || isConnected) && telemetry != null -> telemetry.speedKmh?.roundToInt()?.toString() ?: "--"
        deviceTelemetry.gpsSpeedKmh != null -> deviceTelemetry.gpsSpeedKmh.roundToInt().toString()
        else -> "--"
    }
    val speedSourceLabel = when {
        isConnected -> "VEHICLE SPEED • VERIFIED OBD-II"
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text("COCKPIT 2.0 • ${layout.label.uppercase()}", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = layout.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.slateTelemetry
                        )
                    }
                    OperatingModePill(mode = operatingMode)
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DriveCockpitLayout.entries.forEach { option ->
                        androidx.compose.material3.FilterChip(
                            selected = layout == option,
                            onClick = { onSelectDriveLayout(option) },
                            label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("drive_layout_${option.name.lowercase()}")
                        )
                    }
                }
            }

            // Active Trip Recorder Card (shown in Performance, Touring, and Everyday)
            if (layout != DriveCockpitLayout.MINIMAL) {
                item {
                    AutomotiveCard(
                        borderColor = if (activeTripState.isRecording) StatusVerified.copy(alpha = 0.6f) else colors.borderHairline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeTripState.isRecording) "TRIP RECORDER ACTIVE (${activeTripState.sourceDomain})" else "TRIP RECORDER",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (activeTripState.isRecording) StatusVerified else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (activeTripState.isRecording) {
                                        "${String.format(Locale.US, "%.2f", activeTripState.distanceKm)} km • Avg ${String.format(Locale.US, "%.1f", activeTripState.avgSpeedKmh)} km/h • Max ${String.format(Locale.US, "%.0f", activeTripState.maxSpeedKmh)} km/h (${activeTripState.elapsedSec}s)"
                                    } else {
                                        "Records real GPS/OBD distance & speed locally. Paused in Demo Mode."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.slateTelemetry
                                )
                            }
                            if (activeTripState.isRecording) {
                                Button(
                                    onClick = { onStopAndSaveTrip("${layout.label} Drive") },
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Text("STOP & SAVE", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onStartTrip,
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Text("START TRIP", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Layout-specific Hero Telemetry + Media / Touring Forecast
            item {
                when (layout) {
                    DriveCockpitLayout.MINIMAL -> {
                        DriveSpeedAndCompassCard(
                            speedText = primarySpeedValue,
                            speedSource = speedSourceLabel,
                            isDemo = isDemo,
                            deviceTelemetry = deviceTelemetry,
                            vehicleTelemetry = vehicleTelemetry
                        )
                    }
                    DriveCockpitLayout.PERFORMANCE -> {
                        val hasVehicle = isDemo || isConnected
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DriveSpeedAndCompassCard(
                                speedText = primarySpeedValue,
                                speedSource = speedSourceLabel,
                                isDemo = isDemo,
                                deviceTelemetry = deviceTelemetry,
                                vehicleTelemetry = vehicleTelemetry
                            )
                            AutomotiveCard {
                                Text("1.5TD POWERTRAIN & THERMAL HUD", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("BOOST", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                        Text(
                                            text = if (hasVehicle) vehicleTelemetry?.boostKpa?.let { "${String.format(Locale.US, "%.2f", it / 100f)} bar" } ?: "-- bar" else "-- bar",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Column {
                                        Text("RPM", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                        Text(text = if (hasVehicle) "${vehicleTelemetry?.engineRpm ?: "--"}" else "--", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Column {
                                        Text("COOLANT", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                        Text(text = if (hasVehicle) "${vehicleTelemetry?.coolantTempC ?: "--"}°C" else "--°C", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Column {
                                        Text("12V BUS", style = MaterialTheme.typography.labelSmall, color = colors.slateTelemetry)
                                        Text(
                                            text = if (hasVehicle) vehicleTelemetry?.vehicleBatteryVolts?.let { "${String.format(Locale.US, "%.1f", it)} V" } ?: "-- V" else "-- V",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                    DriveCockpitLayout.TOURING -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                DriveSpeedAndCompassCard(
                                    speedText = primarySpeedValue,
                                    speedSource = speedSourceLabel,
                                    isDemo = isDemo,
                                    deviceTelemetry = deviceTelemetry,
                                    vehicleTelemetry = vehicleTelemetry,
                                    modifier = Modifier.weight(1.2f)
                                )
                                AutomotiveCard(modifier = Modifier.weight(0.8f)) {
                                    Text("ROUTE WEATHER", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = weatherState.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°C",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(weatherState.conditionLabel, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = weatherState.windKmh?.let { "Wind ${it.roundToInt()} km/h" } ?: weatherState.locationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.slateTelemetry
                                    )
                                }
                            }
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
                    DriveCockpitLayout.EVERYDAY -> {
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
                }
            }

            if (layout != DriveCockpitLayout.PERFORMANCE) {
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
    val colors = MaterialTheme.battleColors

    AutomotiveCard(
        modifier = modifier,
        borderColor = if (isDemo) StatusDemo.copy(alpha = 0.6f) else colors.borderHairline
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
                        color = colors.slateTelemetry,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "GEAR: ${vehicleTelemetry?.gearPosition ?: "--"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.slateTelemetry
                    )
                    Text(
                        text = "RPM: ${vehicleTelemetry?.engineRpm ?: "--"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.slateTelemetry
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
            color = MaterialTheme.battleColors.slateTelemetry
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolDown, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = "Volume down", tint = MaterialTheme.battleColors.slateTelemetry)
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
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume up", tint = MaterialTheme.battleColors.slateTelemetry)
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
                Text(address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.battleColors.slateTelemetry, maxLines = 1)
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
