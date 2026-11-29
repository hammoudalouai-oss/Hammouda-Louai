package com.hammoudalouai.coolraybattle.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Roofing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomController
import com.hammoudalouai.coolraybattle.garage3d.CoolrayThreeShowroomView
import com.hammoudalouai.coolraybattle.garage3d.FilamentVehicleSurface
import com.hammoudalouai.coolraybattle.garage3d.ProjectedHotspot
import com.hammoudalouai.coolraybattle.garage3d.VehicleHotspotProjection
import com.hammoudalouai.coolraybattle.garage3d.VehicleProxyVisualState
import com.hammoudalouai.coolraybattle.ui.components.AnalogAutomotiveClockWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedLightingWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedMediaWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedNavSearchWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedQuickControlsWidget
import com.hammoudalouai.coolraybattle.ui.components.FrostedTelemetryRingWidget
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.vehicle.demo.VehicleControlTarget
import kotlin.math.roundToInt

enum class GarageStatCategory(val labelRes: Int) {
    TELEMETRY(R.string.garage_stats_telemetry),
    POWERTRAIN(R.string.garage_stats_powertrain),
    CABIN(R.string.garage_stats_cabin)
}

/**
 * Pure formatting helper for the Garage Dashboard vehicle stat overlays.
 * Guarantees honest telemetry provenance: never fabricates numeric car data when disconnected.
 */
object GarageStatsFormatter {
    data class StatDisplayItem(
        val key: String,
        val label: String,
        val value: String,
        val unit: String = ""
    )

    fun buildTelemetryItems(telemetry: VehicleTelemetrySnapshot?): List<StatDisplayItem> {
        return listOf(
            StatDisplayItem(
                key = "speed",
                label = "SPEED",
                value = telemetry?.speedKmh?.roundToInt()?.toString() ?: "--",
                unit = "km/h"
            ),
            StatDisplayItem(
                key = "rpm",
                label = "ENGINE",
                value = telemetry?.engineRpm?.toString() ?: "--",
                unit = "rpm"
            ),
            StatDisplayItem(
                key = "boost",
                label = "TURBO",
                value = telemetry?.boostKpa?.let { String.format("%.2f", it / 100f) } ?: "--",
                unit = "bar"
            ),
            StatDisplayItem(
                key = "coolant",
                label = "COOLANT",
                value = telemetry?.coolantTempC?.toString() ?: "--",
                unit = "°C"
            ),
            StatDisplayItem(
                key = "fuel",
                label = "FUEL",
                value = telemetry?.fuelLevelPercent?.toString() ?: "--",
                unit = "%"
            ),
            StatDisplayItem(
                key = "battery",
                label = "12V BUS",
                value = telemetry?.vehicleBatteryVolts?.let { String.format("%.1f", it) } ?: "--",
                unit = "V"
            )
        )
    }

    fun buildPowertrainSpecs(
        deviceTelemetry: DeviceTelemetrySnapshot,
        verifiedRecordsCount: Int
    ): List<StatDisplayItem> = listOf(
        StatDisplayItem("engine", "ENGINE", "1.5TD", "4-Cyl Turbo"),
        StatDisplayItem("power", "OUTPUT", "174", "HP / 290 Nm"),
        StatDisplayItem("gearbox", "GEARBOX", "7DCT", "Wet Dual-Clutch"),
        StatDisplayItem("sprint", "0–100", "7.6", "sec"),
        StatDisplayItem("thermal", "HOST GPU", deviceTelemetry.thermalStatusLabel.uppercase(), deviceTelemetry.openGlEsVersion),
        StatDisplayItem("logs", "CARE LOGS", verifiedRecordsCount.toString(), "Verified")
    )
}

/**
 * Flagship Full-Bleed Automotive Garage Dashboard Screen faithfully following the calm luxury
 * head-unit reference layout:
 * - Edge-to-edge unobstructed 3D 2026 Coolray Battle stage with soft translucent white-dot hotspots
 * - Borderless ultra-light top-left clock / weekday / date / ✦ Theme typography
 * - Bottom horizontal strip of 6 smoked frosted-glass cards (Clock, Search, Media, Telemetry Ring,
 *   Driver Comfort, Lighting) floating cleanly above the full-width automotive bottom dock
 * - On-demand floating Vehicle Stats Inspector glass drawer (hidden by default for zero clutter;
 *   opens smoothly on tap of the Telemetry Ring card or top-right Stats button).
 */
@Composable
fun GarageDashboardScreen(
    clock24: String,
    weekdayUpper: String,
    monthDay: String,
    operatingMode: OperatingMode,
    preferences: BattlePreferences,
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    mediaState: MediaDeckState,
    weatherState: WeatherSnapshot,
    verifiedRecordsCount: Int,
    hotspotFeedback: String?,
    assetPackManager: CoolrayAssetPackManager,
    assetPackState: CoolrayAssetPackState,
    threeController: CoolrayThreeShowroomController,
    onSelectCamera: (CameraPreset) -> Unit,
    onImportSingleGlb: (Uri) -> Unit,
    onImportAssetPack: () -> Unit,
    onSwitchToSplit: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenShowroom: () -> Unit,
    onOpenDrive: () -> Unit,
    onOpenCare: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onResetCamera: () -> Unit,
    onTriggerHotspot: (String, () -> Unit) -> Unit,
    onToggleHotspotTarget: (VehicleControlTarget) -> Unit,
    onDoubleTapHotspotTarget: (VehicleControlTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    // Hidden on launch so the 3D Coolray stage stays 100% open & serene like the reference photo;
    // opens smoothly when tapping the Telemetry Ring card or the subtle top-right Stats icon.
    var statsInspectorOpen by rememberSaveable { mutableStateOf(false) }
    var activeStatCategory by rememberSaveable { mutableStateOf(GarageStatCategory.TELEMETRY) }

    val hotspotsState = remember { mutableStateOf(VehicleHotspotProjection()) }
    val telemetryItems = remember(vehicleTelemetry) {
        GarageStatsFormatter.buildTelemetryItems(vehicleTelemetry)
    }
    val powertrainItems = remember(deviceTelemetry, verifiedRecordsCount) {
        GarageStatsFormatter.buildPowertrainSpecs(deviceTelemetry, verifiedRecordsCount)
    }
    val threeLive = threeController.liveState

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .testTag("garage_dashboard_root")
    ) {
        val stageWidthPx = constraints.maxWidth.toFloat()
        val stageHeightPx = constraints.maxHeight.toFloat()
        val isCompactHeight = maxHeight < 480.dp

        // 1. Full-bleed edge-to-edge 3D Coolray Battle stage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("garage_central_3d_stage")
        ) {
            if (assetPackState.isInstalled) {
                CoolrayThreeShowroomView(
                    assetPackManager = assetPackManager,
                    assetPackState = assetPackState,
                    controller = threeController,
                    selectedCamera = selectedCamera,
                    lighting = preferences.showroomLighting,
                    autoOrbit = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                FilamentVehicleSurface(
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    lodTier = proxyState.lodTier,
                    onHotspotsProjected = { projection -> hotspotsState.value = projection },
                    onDoubleTapReset = onResetCamera,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Soft horizon readability gradient along top & bottom edges only
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Obsidian.copy(alpha = 0.36f),
                            0.18f to Color.Transparent,
                            0.68f to Color.Transparent,
                            1.0f to Obsidian.copy(alpha = 0.78f)
                        )
                    )
            )
        }

        // 2. Soft translucent circular white-dot 3D hotspots floating over car parts (reference photo style)
        if (!assetPackState.isInstalled) {
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.sunroof },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = proxyState.sunroofOpenPct > 0.1f,
                contentDescription = "Toggle Panoramic Sunroof",
                onClick = {
                    onTriggerHotspot("Panoramic Sunroof") {
                        onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF)
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.frontWindow },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = proxyState.frontLeftWindowOpenPct > 0.1f,
                contentDescription = "Toggle Front Window",
                onClick = {
                    onTriggerHotspot("Front Window") {
                        onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW)
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.headlights },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = proxyState.headlightsOn,
                contentDescription = "Toggle LED Headlights",
                onClick = {
                    onTriggerHotspot("LED Headlights") {
                        onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS)
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.rearWing },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = false,
                contentDescription = "Open 3D Showroom Studio",
                onClick = onOpenShowroom
            )
        }

        // 3. Borderless Top-Left Editorial Thin Clock / Weekday / Date / ✦ Theme (exact reference typography)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(
                    start = 24.dp,
                    top = if (isCompactHeight) 44.dp else 52.dp
                ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = clock24,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = if (isCompactHeight) 30.sp else 38.sp,
                    lineHeight = if (isCompactHeight) 34.sp else 42.sp,
                    letterSpacing = 0.5.sp
                ),
                color = GlacierWhite.copy(alpha = 0.96f)
            )
            Text(
                text = weekdayUpper,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = if (isCompactHeight) 22.sp else 28.sp,
                    lineHeight = if (isCompactHeight) 26.sp else 32.sp,
                    letterSpacing = 1.6.sp
                ),
                color = GlacierWhite.copy(alpha = 0.90f)
            )
            Text(
                text = monthDay,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = if (isCompactHeight) 22.sp else 28.sp,
                    lineHeight = if (isCompactHeight) 26.sp else 32.sp,
                    letterSpacing = 1.2.sp
                ),
                color = GlacierWhite.copy(alpha = 0.88f)
            )
            Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenQuickPanel)
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("stage_theme_trigger")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Theme & Quick Controls",
                    tint = GlacierWhite.copy(alpha = 0.88f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Light),
                    color = GlacierWhite.copy(alpha = 0.90f)
                )
            }
        }

        // 4. Discreet Top-Right Floating Controls (Stats Inspector trigger + Import .ZIP + Split toggle)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 20.dp, top = if (isCompactHeight) 44.dp else 52.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!assetPackState.isInstalled) {
                LiquidGlassSurface(
                    onClick = onImportAssetPack,
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape,
                    modifier = Modifier.testTag("home_import_zip_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = "Import 3D ZIP or GLB", tint = GlacierWhite.copy(alpha = 0.88f), modifier = Modifier.size(15.dp))
                        Text("IMPORT 3D", style = MaterialTheme.typography.labelSmall, color = GlacierWhite.copy(alpha = 0.92f))
                    }
                }
            }

            LiquidGlassSurface(
                onClick = { statsInspectorOpen = !statsInspectorOpen },
                variant = if (statsInspectorOpen) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("garage_toggle_stats_hud_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Insights, contentDescription = stringResource(R.string.cd_toggle_stats_overlay), tint = GlacierWhite.copy(alpha = 0.90f), modifier = Modifier.size(15.dp))
                    Text("STATS", style = MaterialTheme.typography.labelSmall, color = GlacierWhite.copy(alpha = 0.92f))
                }
            }

            LiquidGlassSurface(
                onClick = onSwitchToSplit,
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("home_switch_split_btn")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Dashboard, contentDescription = "Switch to Split Cockpit", tint = GlacierWhite.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
                }
            }
        }

        // 5. On-Demand Floating Vehicle Stats Inspector Overlay (slides cleanly from right when requested)
        AnimatedVisibility(
            visible = statsInspectorOpen,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 2 }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 2 }),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(end = 20.dp, top = 88.dp, bottom = 192.dp)
        ) {
            VehicleStatsInspectorOverlay(
                activeCategory = activeStatCategory,
                onSelectCategory = { activeStatCategory = it },
                operatingMode = operatingMode,
                gearLabel = vehicleTelemetry?.gearPosition ?: if (operatingMode == OperatingMode.DEMO_SIMULATED) "P" else "--",
                telemetryItems = telemetryItems,
                powertrainItems = powertrainItems,
                headlightsOn = if (assetPackState.isInstalled) threeLive.headlightsOn else proxyState.headlightsOn,
                sunroofOpen = if (assetPackState.isInstalled) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                driverDoorOpen = if (assetPackState.isInstalled) threeLive.doorFL else proxyState.driverDoorOpen,
                passengerDoorOpen = if (assetPackState.isInstalled) threeLive.doorFR else proxyState.passengerDoorOpen,
                onClose = { statsInspectorOpen = false },
                onToggleDemoMode = onToggleDemoMode,
                onToggleHeadlights = {
                    if (assetPackState.isInstalled) threeController.toggleLight("head")
                    onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                },
                onToggleSunroof = {
                    if (assetPackState.isInstalled) threeController.togglePart("sun")
                    onTriggerHotspot("Panoramic Sunroof") { onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF) }
                },
                onToggleDriverDoor = {
                    if (assetPackState.isInstalled) threeController.togglePart("door:FL")
                    onTriggerHotspot("Driver Door") { onToggleHotspotTarget(VehicleControlTarget.DRIVER_DOOR) }
                },
                onTogglePassengerDoor = {
                    if (assetPackState.isInstalled) threeController.togglePart("door:FR")
                    onTriggerHotspot("Passenger Door") { onToggleHotspotTarget(VehicleControlTarget.PASSENGER_DOOR) }
                },
                onOpenCare = onOpenCare,
                modifier = Modifier
                    .width(288.dp)
                    .testTag("garage_stats_inspector_overlay")
            )
        }

        // Transient interaction / import feedback pill
        val statusText = when {
            assetPackState.isImporting -> assetPackState.importStatus.ifBlank { "Importing 3D vehicle asset…" }
            hotspotFeedback != null -> hotspotFeedback
            else -> null
        }
        if (statusText != null) {
            LiquidGlassSurface(
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isCompactHeight) 186.dp else 196.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = GlacierWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // 6. Bottom Horizontal Frosted Dark-Glass Widget Dock (6 reference cards floating cleanly above bottom bar)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = if (isCompactHeight) 66.dp else 72.dp)
                .testTag("stage_widget_carousel")
        ) {
            item {
                AnalogAutomotiveClockWidget()
            }
            item {
                FrostedNavSearchWidget(
                    homeAddress = preferences.homeNavAddress,
                    workAddress = preferences.workNavAddress,
                    onOpenDrive = onOpenDrive,
                    onNavigateMaps = onNavigateMaps,
                    onSearchFuel = { onSearchPoi("Gas Station") }
                )
            }
            item {
                FrostedMediaWidget(
                    mediaState = mediaState,
                    onPrev = onMediaPrev,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext
                )
            }
            item {
                FrostedTelemetryRingWidget(
                    operatingMode = operatingMode,
                    deviceTelemetry = deviceTelemetry,
                    vehicleTelemetry = vehicleTelemetry,
                    weatherState = weatherState,
                    onRefreshWeather = {
                        onRefreshWeather()
                        statsInspectorOpen = true
                    }
                )
            }
            item {
                FrostedQuickControlsWidget(
                    headlightsOn = if (assetPackState.isInstalled) threeLive.headlightsOn else proxyState.headlightsOn,
                    sunroofOpen = if (assetPackState.isInstalled) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                    windowOpen = if (assetPackState.isInstalled) threeLive.doorFL else proxyState.frontLeftWindowOpenPct > 0.1f,
                    onToggleHeadlights = {
                        if (assetPackState.isInstalled) threeController.toggleLight("head")
                        onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                    },
                    onToggleSunroof = {
                        if (assetPackState.isInstalled) threeController.togglePart("sun")
                        onTriggerHotspot("Panoramic Sunroof") { onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF) }
                    },
                    onToggleWindow = {
                        if (assetPackState.isInstalled) threeController.togglePart("door:FL")
                        onTriggerHotspot("Front Window / Door") { onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW) }
                    },
                    onOpenShowroom = onOpenShowroom
                )
            }
            item {
                FrostedLightingWidget(
                    headlightsOn = if (assetPackState.isInstalled) threeLive.headlightsOn else proxyState.headlightsOn,
                    onToggleHeadlights = {
                        if (assetPackState.isInstalled) threeController.toggleLight("head")
                        onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                    },
                    onOpenShowroom = onOpenShowroom,
                    onImportZip = onImportAssetPack
                )
            }
        }
    }
}

/**
 * Translucent soft frosted-circle white-dot interactive hotspot matching the exact reference aesthetic.
 */
@Composable
private fun SoftGlassHotspotDot(
    hotspotProvider: () -> ProjectedHotspot,
    stageWidthPx: Float,
    stageHeightPx: Float,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val halfSize = 20.dp
    Box(
        modifier = Modifier
            .offset {
                val hotspot = hotspotProvider()
                if (!hotspot.visible || stageWidthPx <= 0f || stageHeightPx <= 0f) {
                    IntOffset(-10_000, -10_000)
                } else {
                    val px = (hotspot.nx * stageWidthPx).roundToInt() - halfSize.roundToPx()
                    val py = (hotspot.ny * stageHeightPx).roundToInt() - halfSize.roundToPx()
                    IntOffset(px, py)
                }
            }
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                else Color.White.copy(alpha = 0.18f)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else GlacierWhite)
        )
    }
}

@Composable
private fun VehicleStatsInspectorOverlay(
    activeCategory: GarageStatCategory,
    onSelectCategory: (GarageStatCategory) -> Unit,
    operatingMode: OperatingMode,
    gearLabel: String,
    telemetryItems: List<GarageStatsFormatter.StatDisplayItem>,
    powertrainItems: List<GarageStatsFormatter.StatDisplayItem>,
    headlightsOn: Boolean,
    sunroofOpen: Boolean,
    driverDoorOpen: Boolean,
    passengerDoorOpen: Boolean,
    onClose: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleSunroof: () -> Unit,
    onToggleDriverDoor: () -> Unit,
    onTogglePassengerDoor: () -> Unit,
    onOpenCare: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        variant = LiquidGlassVariant.MODAL_OVERLAY,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "VEHICLE STATS",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.0.sp),
                        color = GlacierWhite
                    )
                    Text(
                        text = when (operatingMode) {
                            OperatingMode.CONNECTED_VERIFIED -> "· LIVE $gearLabel"
                            OperatingMode.DEMO_SIMULATED -> "· DEMO $gearLabel"
                            OperatingMode.UNIVERSAL_STANDALONE -> "· STANDBY"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = when (operatingMode) {
                            OperatingMode.CONNECTED_VERIFIED -> StatusVerified
                            OperatingMode.DEMO_SIMULATED -> StatusDemo
                            OperatingMode.UNIVERSAL_STANDALONE -> SlateTelemetry
                        }
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close stats inspector", tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GarageStatCategory.entries.forEach { cat ->
                    val selected = activeCategory == cat
                    LiquidGlassSurface(
                        onClick = { onSelectCategory(cat) },
                        variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(12.dp),
                        accentGlowColor = if (selected) MaterialTheme.colorScheme.primary else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("garage_stat_tab_${cat.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            Text(
                                text = stringResource(cat.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = if (selected) GlacierWhite else SlateTelemetry,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when (activeCategory) {
                GarageStatCategory.TELEMETRY -> {
                    StatGridTwoColumn(
                        items = telemetryItems,
                        iconForKey = { key ->
                            when (key) {
                                "speed" -> Icons.Rounded.Speed
                                "rpm" -> Icons.Rounded.Tune
                                "boost" -> Icons.Rounded.AutoAwesome
                                "coolant" -> Icons.Rounded.DeviceThermostat
                                "fuel" -> Icons.Rounded.LocalGasStation
                                else -> Icons.Rounded.BatteryChargingFull
                            }
                        }
                    )
                    if (operatingMode == OperatingMode.UNIVERSAL_STANDALONE) {
                        LiquidGlassSurface(
                            onClick = { onToggleDemoMode(true) },
                            variant = LiquidGlassVariant.AGENTIC_GLOW,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                                .testTag("garage_enable_demo_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(
                                    text = stringResource(R.string.garage_enable_demo_preview),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlacierWhite
                                )
                            }
                        }
                    } else if (operatingMode == OperatingMode.DEMO_SIMULATED) {
                        Text(
                            text = "Simulated demo telemetry active · Tap to disable",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = StatusDemo,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleDemoMode(false) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                GarageStatCategory.POWERTRAIN -> {
                    StatGridTwoColumn(
                        items = powertrainItems,
                        iconForKey = { key ->
                            when (key) {
                                "engine", "power" -> Icons.Rounded.DirectionsCar
                                "logs" -> Icons.Rounded.Build
                                else -> Icons.Rounded.Speed
                            }
                        }
                    )
                    LiquidGlassSurface(
                        onClick = onOpenCare,
                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .testTag("garage_open_care_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text(
                                text = "OPEN MAINTENANCE & DIAGNOSTICS",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlacierWhite
                            )
                        }
                    }
                }

                GarageStatCategory.CABIN -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "HEADLIGHTS",
                                status = if (headlightsOn) "ON" else "OFF",
                                active = headlightsOn,
                                icon = Icons.Rounded.LightMode,
                                onClick = onToggleHeadlights,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_headlights")
                            )
                            CabinInspectTile(
                                label = "SUNROOF",
                                status = if (sunroofOpen) "OPEN" else "CLOSED",
                                active = sunroofOpen,
                                icon = Icons.Rounded.Roofing,
                                onClick = onToggleSunroof,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_sunroof")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "DOOR FL",
                                status = if (driverDoorOpen) "OPEN" else "SHUT",
                                active = driverDoorOpen,
                                icon = Icons.Rounded.MeetingRoom,
                                onClick = onToggleDriverDoor,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_door_fl")
                            )
                            CabinInspectTile(
                                label = "DOOR FR",
                                status = if (passengerDoorOpen) "OPEN" else "SHUT",
                                active = passengerDoorOpen,
                                icon = Icons.Rounded.MeetingRoom,
                                onClick = onTogglePassengerDoor,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_door_fr")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatGridTwoColumn(
    items: List<GarageStatsFormatter.StatDisplayItem>,
    iconForKey: (String) -> ImageVector
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowItems.forEach { item ->
                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = iconForKey(item.key),
                                    contentDescription = null,
                                    tint = SlateTelemetry,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
                                    color = SlateTelemetry,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = GlacierWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.unit.isNotBlank()) {
                                    Text(
                                        text = item.unit,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = SlateTelemetry,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CabinInspectTile(
    label: String,
    status: String,
    active: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        onClick = onClick,
        variant = if (active) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(14.dp),
        accentGlowColor = if (active) MaterialTheme.colorScheme.primary else null,
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.primary else SlateTelemetry,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (active) StatusVerified else SlateTelemetry
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GlacierWhite,
                maxLines = 1
            )
        }
    }
}
