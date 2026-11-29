package com.hammoudalouai.coolraybattle.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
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
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.ui.components.FrostedQuickAppsWidget
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.rememberBattleHapticTrigger
import com.hammoudalouai.coolraybattle.vehicle.gateway.CoolrayVehicleInterfaceSpec
import java.util.Locale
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.garage3d.CameraPreset
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackManager
import com.hammoudalouai.coolraybattle.garage3d.CoolrayAssetPackState
import com.hammoudalouai.coolraybattle.garage3d.CoolrayPhotorealStudioStage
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
                value = telemetry?.boostKpa?.let { String.format(Locale.US, "%.2f", it / 100f) } ?: "--",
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
                value = telemetry?.vehicleBatteryVolts?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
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
    importedGlbPayload: Pair<String, ByteArray>? = null,
    threeController: CoolrayThreeShowroomController,
    isVisible: Boolean = true,
    statsInspectorOpen: Boolean = false,
    resetOnDoubleTap: Boolean = true,
    onSetStatsInspectorOpen: (Boolean) -> Unit = {},
    onSelectCamera: (CameraPreset) -> Unit,
    onImportSingleGlb: (Uri) -> Unit,
    onImportAssetPack: () -> Unit,
    onSwitchToSplit: () -> Unit,
    onSelectPersonality: (CockpitPersonality) -> Unit = {},
    onOpenQuickPanel: () -> Unit,
    onOpenStudio: () -> Unit = onOpenQuickPanel,
    onOpenAi: () -> Unit,
    onOpenShowroom: () -> Unit,
    onOpenDrive: () -> Unit,
    onOpenAppsDrawer: () -> Unit = {},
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
    onSetControlTargetValue: (VehicleControlTarget, Float) -> Unit = { _, _ -> },
    installedApps: List<InstalledAppInfo> = emptyList(),
    onLaunchApp: (String) -> Unit = {},
    onSetHomeWidgetOrder: (List<String>) -> Unit = {},
    onSetHomeWidgetHidden: (String, Boolean) -> Unit = { _, _ -> },
    sharedRenderer: com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer? = null,
    modifier: Modifier = Modifier
) {
    // Hidden on launch so the 3D Coolray stage stays 100% open & serene;
    // opens smoothly when tapping the Telemetry Ring card or top-right INSPECT pill.
    var activeStatCategory by rememberSaveable { mutableStateOf(GarageStatCategory.TELEMETRY) }
    var useFilamentProxyStage by rememberSaveable { mutableStateOf(false) }
    var showWidgetCustomizer by rememberSaveable { mutableStateOf(false) }
    val personality = preferences.cockpitPersonality
    val haptic = rememberBattleHapticTrigger()
    val colors = MaterialTheme.battleColors

    val glbGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onImportSingleGlb(uri)
        }
    }

    val isFullThreePack = assetPackState.isInstalled && (
        assetPackState.basisCount > 0 ||
            assetPackState.glbCount > 1 ||
            assetPackState.hasSunroofClips ||
            assetPackState.hasTailgateClips
        )
    val usingThreeEngineOnStage = isFullThreePack && importedGlbPayload == null && !useFilamentProxyStage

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
        val isCompactWidth = maxWidth < 600.dp

        // 1. Full-bleed edge-to-edge 2026 Coolray Battle stage:
        //    - Full multi-asset Geely .zip/.basis pack -> interactive WebGL2 Three.js Showroom
        //    - Standalone .glb (via GetContent) or user-toggled 3D Twin -> offline native Filament PBR
        //    - Default prior to import -> Photorealistic 360° 2026 Coolray Battle Studio Stage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("garage_central_3d_stage")
        ) {
            when {
                importedGlbPayload != null ||
                    useFilamentProxyStage ||
                    preferences.renderMode == com.hammoudalouai.coolraybattle.data.local.VehicleRenderMode.EXTERNAL_GLB -> {
                    FilamentVehicleSurface(
                        proxyState = proxyState,
                        selectedCamera = selectedCamera,
                        lodTier = proxyState.lodTier,
                        isVisible = isVisible,
                        externalGlbBytes = importedGlbPayload,
                        onHotspotsProjected = { projection -> hotspotsState.value = projection },
                        resetOnDoubleTap = resetOnDoubleTap,
                        respectLauncherSafeZones = true,
                        sharedRenderer = sharedRenderer,
                        onDoubleTapReset = onResetCamera,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                isFullThreePack -> {
                    CoolrayThreeShowroomView(
                        assetPackManager = assetPackManager,
                        assetPackState = assetPackState,
                        controller = threeController,
                        selectedCamera = selectedCamera,
                        lighting = preferences.showroomLighting,
                        autoOrbit = false,
                        isVisible = isVisible,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    CoolrayPhotorealStudioStage(
                        proxyState = proxyState,
                        selectedCamera = selectedCamera,
                        allowAutoOrbit = false,
                        fitInsideContainer = true,
                        carVerticalOffsetFraction = -0.055f,
                        resetOnDoubleTap = resetOnDoubleTap,
                        onHotspotsProjected = { projection -> hotspotsState.value = projection },
                        onDoubleTapReset = onResetCamera,
                        modifier = Modifier.fillMaxSize()
                    )
                }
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

        // 2. Subtle floating interactive hotspots in Automotive personality (works for BOTH Proxy & Full 3D Pack)
        if (personality == CockpitPersonality.AUTOMOTIVE) {
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.sunroof },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = if (usingThreeEngineOnStage) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                contentDescription = "Toggle Panoramic Sunroof",
                onClick = {
                    if (usingThreeEngineOnStage) threeController.togglePart("sun")
                    onTriggerHotspot("Panoramic Sunroof") {
                        onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF)
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.frontWindow },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = when {
                    usingThreeEngineOnStage -> threeLive.doorFL
                    importedGlbPayload != null -> proxyState.driverDoorOpen
                    else -> proxyState.frontLeftWindowOpenPct > 0.1f
                },
                contentDescription = "Toggle Front Door / Window",
                onClick = {
                    when {
                        usingThreeEngineOnStage -> {
                            threeController.togglePart("door:FL")
                            onTriggerHotspot("Front Door FL") {
                                onToggleHotspotTarget(VehicleControlTarget.DRIVER_DOOR)
                            }
                        }
                        importedGlbPayload != null -> {
                            onTriggerHotspot("Front Door FL") {
                                onToggleHotspotTarget(VehicleControlTarget.DRIVER_DOOR)
                            }
                        }
                        else -> {
                            onTriggerHotspot("Front Window") {
                                onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW)
                            }
                        }
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.headlights },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = if (usingThreeEngineOnStage) threeLive.headlightsOn else proxyState.headlightsOn,
                contentDescription = "Toggle LED Headlights",
                onClick = {
                    if (usingThreeEngineOnStage) threeController.toggleLight("head")
                    onTriggerHotspot("LED Headlights") {
                        onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS)
                    }
                }
            )
            SoftGlassHotspotDot(
                hotspotProvider = { hotspotsState.value.rearWing },
                stageWidthPx = stageWidthPx,
                stageHeightPx = stageHeightPx,
                active = if (usingThreeEngineOnStage) threeLive.tailgateOpen else proxyState.tailgateOpen,
                contentDescription = "Toggle Rear Tailgate",
                onClick = {
                    when {
                        usingThreeEngineOnStage -> {
                            threeController.togglePart("tail")
                            onTriggerHotspot("Rear Tailgate") {
                                onToggleHotspotTarget(VehicleControlTarget.TAILGATE)
                            }
                        }
                        importedGlbPayload != null -> {
                            onTriggerHotspot("Rear Tailgate") {
                                onToggleHotspotTarget(VehicleControlTarget.TAILGATE)
                            }
                        }
                        else -> onOpenShowroom()
                    }
                }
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
                    .clickable { haptic(true); onOpenStudio() }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("stage_theme_trigger")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_open_studio),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.garage_theme_studio),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = GlacierWhite.copy(alpha = 0.94f)
                )
            }
        }

        // 4. Discreet Top-Right Floating Controls (adapts compactly on portrait phones to avoid overlapping the clock)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(8f)
                .statusBarsPadding()
                .padding(end = if (isCompactWidth) 12.dp else 20.dp, top = if (isCompactHeight) 44.dp else 52.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isCompactWidth) {
                LiquidGlassSurface(
                    onClick = {
                        haptic(true)
                        val entries = CockpitPersonality.entries
                        onSelectPersonality(entries[(entries.indexOf(personality) + 1) % entries.size])
                    },
                    variant = if (personality == CockpitPersonality.CINEMATIC) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape,
                    modifier = Modifier.testTag("home_personality_btn")
                ) {
                    Text(
                        text = personality.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            LiquidGlassSurface(
                onClick = { haptic(true); showWidgetCustomizer = true },
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("home_customize_widgets_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isCompactWidth) 10.dp else 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize Home Widgets", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                    if (!isCompactWidth) {
                        Text(stringResource(R.string.garage_widgets_btn), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            LiquidGlassSurface(
                onClick = { haptic(true); onSetStatsInspectorOpen(!statsInspectorOpen) },
                variant = if (statsInspectorOpen) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("garage_toggle_stats_hud_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isCompactWidth) 10.dp else 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Insights, contentDescription = stringResource(R.string.cd_toggle_stats_overlay), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                    if (!isCompactWidth) {
                        Text(stringResource(R.string.garage_inspect_btn), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            LiquidGlassSurface(
                onClick = { haptic(true); onSwitchToSplit() },
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = CircleShape,
                modifier = Modifier.testTag("home_switch_split_btn")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = if (isCompactWidth) 10.dp else 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Dashboard, contentDescription = "Switch to Split Cockpit", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
            }
        }

        // 5. On-Demand Floating Vehicle Stats Inspector Overlay (slides cleanly from right when requested)
        AnimatedVisibility(
            visible = statsInspectorOpen,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) + slideInHorizontally(initialOffsetX = { it / 2 }),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(140)) + slideOutHorizontally(targetOffsetX = { it / 2 }),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(8f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    end = 20.dp,
                    top = if (isCompactHeight) 80.dp else 88.dp,
                    bottom = if (isCompactHeight) 74.dp else 84.dp
                )
        ) {
            VehicleStatsInspectorOverlay(
                activeCategory = activeStatCategory,
                onSelectCategory = { activeStatCategory = it },
                operatingMode = operatingMode,
                gearLabel = vehicleTelemetry?.gearPosition ?: if (operatingMode == OperatingMode.DEMO_SIMULATED) "P" else "--",
                telemetryItems = telemetryItems,
                powertrainItems = powertrainItems,
                headlightsOn = if (usingThreeEngineOnStage) threeLive.headlightsOn else proxyState.headlightsOn,
                taillightsOn = if (usingThreeEngineOnStage) threeLive.taillightsOn else proxyState.taillightsOn,
                lightStripsOn = if (usingThreeEngineOnStage) threeLive.stripsOn else proxyState.lightStripsOn,
                sunroofPct = if (usingThreeEngineOnStage) (if (threeLive.sunroofOpen) 1f else 0f) else proxyState.sunroofOpenPct,
                sunroofOpen = if (usingThreeEngineOnStage) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                tailgateOpen = if (usingThreeEngineOnStage) threeLive.tailgateOpen else proxyState.tailgateOpen,
                driverDoorOpen = if (usingThreeEngineOnStage) threeLive.doorFL else proxyState.driverDoorOpen,
                passengerDoorOpen = if (usingThreeEngineOnStage) threeLive.doorFR else proxyState.passengerDoorOpen,
                rearLeftDoorOpen = if (usingThreeEngineOnStage) threeLive.doorRL else proxyState.rearLeftDoorOpen,
                rearRightDoorOpen = if (usingThreeEngineOnStage) threeLive.doorRR else proxyState.rearRightDoorOpen,
                windowsSupported = !usingThreeEngineOnStage,
                frontLeftWinPct = proxyState.frontLeftWindowOpenPct,
                frontRightWinPct = proxyState.frontRightWindowOpenPct,
                rearLeftWinPct = proxyState.rearLeftWindowOpenPct,
                rearRightWinPct = proxyState.rearRightWindowOpenPct,
                selectedCamera = selectedCamera,
                onSelectCamera = { cam ->
                    onSelectCamera(cam)
                    threeController.setCamera(cam)
                },
                onClose = { onSetStatsInspectorOpen(false) },
                onToggleDemoMode = onToggleDemoMode,
                onToggleHeadlights = {
                    if (usingThreeEngineOnStage) threeController.toggleLight("head")
                    onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                },
                onToggleTaillights = {
                    if (usingThreeEngineOnStage) threeController.toggleLight("tail")
                    onTriggerHotspot("LED Taillights") { onToggleHotspotTarget(VehicleControlTarget.TAILLIGHTS) }
                },
                onToggleLightStrips = {
                    if (usingThreeEngineOnStage) threeController.toggleLight("strip")
                    onTriggerHotspot("Ambient Strips") { onToggleHotspotTarget(VehicleControlTarget.LIGHT_STRIPS) }
                },
                onSetSunroofStage = { pct ->
                    if (usingThreeEngineOnStage) threeController.togglePart("sun")
                    onTriggerHotspot(CoolrayVehicleInterfaceSpec.formatSunroofStage(pct)) {
                        onSetControlTargetValue(VehicleControlTarget.PANORAMIC_SUNROOF, pct)
                    }
                },
                onToggleTailgate = {
                    if (usingThreeEngineOnStage) threeController.togglePart("tail")
                    onTriggerHotspot("Rear Tailgate") { onToggleHotspotTarget(VehicleControlTarget.TAILGATE) }
                },
                onToggleDriverDoor = {
                    if (usingThreeEngineOnStage) threeController.togglePart("door:FL")
                    onTriggerHotspot("Driver Door") { onToggleHotspotTarget(VehicleControlTarget.DRIVER_DOOR) }
                },
                onTogglePassengerDoor = {
                    if (usingThreeEngineOnStage) threeController.togglePart("door:FR")
                    onTriggerHotspot("Passenger Door") { onToggleHotspotTarget(VehicleControlTarget.PASSENGER_DOOR) }
                },
                onToggleRearLeftDoor = {
                    if (usingThreeEngineOnStage) threeController.togglePart("door:RL")
                    onTriggerHotspot("Rear-Left Door") { onToggleHotspotTarget(VehicleControlTarget.REAR_LEFT_DOOR) }
                },
                onToggleRearRightDoor = {
                    if (usingThreeEngineOnStage) threeController.togglePart("door:RR")
                    onTriggerHotspot("Rear-Right Door") { onToggleHotspotTarget(VehicleControlTarget.REAR_RIGHT_DOOR) }
                },
                onSetControlTargetValue = onSetControlTargetValue,
                onToggleWindowTarget = { target, label ->
                    onTriggerHotspot(label) { onDoubleTapHotspotTarget(target) }
                },
                onOpenCare = onOpenCare,
                modifier = Modifier
                    .width(if (isCompactWidth) (maxWidth - 28.dp).coerceAtMost(320.dp) else 308.dp)
                    .testTag("garage_stats_inspector_overlay")
            )
        }

        // Transient interaction / import feedback pill
        val statusText = when {
            assetPackState.isImporting -> assetPackState.importStatus.ifBlank { "Importing 3D vehicle asset…" }
            hotspotFeedback != null -> hotspotFeedback
            else -> null
        }
        AnimatedVisibility(
            visible = statusText != null,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(160)),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (isCompactHeight) 186.dp else 196.dp)
        ) {
            if (statusText != null) {
                LiquidGlassSurface(
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = GlacierWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // 6. Bottom Horizontal Frosted Dark-Glass Widget Dock (hidden cleanly in Cinematic personality for full-bleed showcase)
        val hiddenWidgets = preferences.hiddenHomeWidgets
        val allHomeWidgetKeys = listOf("CLOCK", "NAV", "MEDIA", "TELEMETRY", "APPS", "CONTROLS")
        val orderedWidgetKeys = remember(preferences.homeWidgetOrder) {
            (preferences.homeWidgetOrder.filter { it in allHomeWidgetKeys } + allHomeWidgetKeys).distinct()
        }
        val pinnedAppPairs = remember(installedApps, preferences.pinnedAppPackages) {
            val byPkg = installedApps.associateBy { it.packageName }
            preferences.pinnedAppPackages.mapNotNull { byPkg[it]?.let { app -> app.packageName to app.label } }
        }
        if (personality != CockpitPersonality.CINEMATIC && !statsInspectorOpen) {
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
                orderedWidgetKeys.filter { it !in hiddenWidgets }.forEach { widgetKey ->
                    item(key = widgetKey) {
                        when (widgetKey) {
                            "CLOCK" -> AnalogAutomotiveClockWidget()
                            "NAV" -> FrostedNavSearchWidget(
                                homeAddress = preferences.homeNavAddress,
                                workAddress = preferences.workNavAddress,
                                onOpenDrive = onOpenDrive,
                                onNavigateMaps = onNavigateMaps,
                                onSearchFuel = { onSearchPoi("Gas Station") }
                            )
                            "MEDIA" -> FrostedMediaWidget(
                                mediaState = mediaState,
                                onPrev = onMediaPrev,
                                onPlayPause = onMediaPlayPause,
                                onNext = onMediaNext
                            )
                            "TELEMETRY" -> FrostedTelemetryRingWidget(
                                operatingMode = operatingMode,
                                deviceTelemetry = deviceTelemetry,
                                vehicleTelemetry = vehicleTelemetry,
                                weatherState = weatherState,
                                onRefreshWeather = onRefreshWeather,
                                onOpenInspector = { onSetStatsInspectorOpen(true) }
                            )
                            "APPS" -> FrostedQuickAppsWidget(
                                appLabels = pinnedAppPairs,
                                onLaunchApp = onLaunchApp,
                                onOpenAppsDrawer = onOpenAppsDrawer
                            )
                            "CONTROLS" -> FrostedQuickControlsWidget(
                                headlightsOn = if (usingThreeEngineOnStage) threeLive.headlightsOn else proxyState.headlightsOn,
                                sunroofOpen = if (usingThreeEngineOnStage) threeLive.sunroofOpen else proxyState.sunroofOpenPct > 0.1f,
                                windowOpen = when {
                                    usingThreeEngineOnStage -> threeLive.doorFL
                                    else -> proxyState.driverDoorOpen || proxyState.frontLeftWindowOpenPct > 0.1f
                                },
                                onToggleHeadlights = {
                                    if (usingThreeEngineOnStage) threeController.toggleLight("head")
                                    onTriggerHotspot("LED Headlights") { onToggleHotspotTarget(VehicleControlTarget.HEADLIGHTS) }
                                },
                                onToggleSunroof = {
                                    if (usingThreeEngineOnStage) threeController.togglePart("sun")
                                    onTriggerHotspot("Panoramic Sunroof") { onDoubleTapHotspotTarget(VehicleControlTarget.PANORAMIC_SUNROOF) }
                                },
                                onToggleWindow = {
                                    if (usingThreeEngineOnStage) {
                                        threeController.togglePart("door:FL")
                                        onTriggerHotspot("Front Door FL") { onToggleHotspotTarget(VehicleControlTarget.DRIVER_DOOR) }
                                    } else {
                                        onTriggerHotspot("Front Window") { onDoubleTapHotspotTarget(VehicleControlTarget.FRONT_LEFT_WINDOW) }
                                    }
                                },
                                onOpenShowroom = onOpenShowroom
                            )
                        }
                    }
                }
            }
        }

        if (showWidgetCustomizer) {
            AlertDialog(
                onDismissRequest = { showWidgetCustomizer = false },
                containerColor = colors.graphite,
                title = { Text("Customize Home Strip", style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Toggle or reorder frosted strip cards on the Home cockpit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.slateTelemetry
                        )
                        orderedWidgetKeys.forEachIndexed { idx, key ->
                            val label = when (key) {
                                "CLOCK" -> "Analog Clock"
                                "NAV" -> "Navigation Shortcuts"
                                "MEDIA" -> "Media Deck"
                                "TELEMETRY" -> "Weather & Telemetry Ring"
                                "APPS" -> "Quick Pinned Apps"
                                "CONTROLS" -> "Driver Comfort & Lighting"
                                else -> key
                            }
                            val visible = key !in hiddenWidgets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val swapped = orderedWidgetKeys.toMutableList()
                                            val tmp = swapped[idx - 1]
                                            swapped[idx - 1] = swapped[idx]
                                            swapped[idx] = tmp
                                            onSetHomeWidgetOrder(swapped)
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < orderedWidgetKeys.lastIndex) {
                                            val swapped = orderedWidgetKeys.toMutableList()
                                            val tmp = swapped[idx + 1]
                                            swapped[idx + 1] = swapped[idx]
                                            swapped[idx] = tmp
                                            onSetHomeWidgetOrder(swapped)
                                        }
                                    },
                                    enabled = idx < orderedWidgetKeys.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = { onSetHomeWidgetHidden(key, !it) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showWidgetCustomizer = false }) { Text("Done") }
                }
            )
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
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val halfSize = 24.dp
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
            .size(48.dp)
            .clip(CircleShape)
            .semantics {
                this.contentDescription = contentDescription
            }
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                else Color.White.copy(alpha = 0.16f)
            )
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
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
    taillightsOn: Boolean,
    lightStripsOn: Boolean,
    sunroofPct: Float,
    sunroofOpen: Boolean,
    tailgateOpen: Boolean,
    driverDoorOpen: Boolean,
    passengerDoorOpen: Boolean,
    rearLeftDoorOpen: Boolean,
    rearRightDoorOpen: Boolean,
    windowsSupported: Boolean,
    frontLeftWinPct: Float,
    frontRightWinPct: Float,
    rearLeftWinPct: Float,
    rearRightWinPct: Float,
    selectedCamera: CameraPreset,
    onSelectCamera: (CameraPreset) -> Unit,
    onClose: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleTaillights: () -> Unit,
    onToggleLightStrips: () -> Unit,
    onSetSunroofStage: (Float) -> Unit,
    onToggleTailgate: () -> Unit,
    onToggleDriverDoor: () -> Unit,
    onTogglePassengerDoor: () -> Unit,
    onToggleRearLeftDoor: () -> Unit,
    onToggleRearRightDoor: () -> Unit,
    onSetControlTargetValue: (VehicleControlTarget, Float) -> Unit,
    onToggleWindowTarget: (VehicleControlTarget, String) -> Unit,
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
                        text = "VEHICLE INSPECT",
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
                                label = "TAILLIGHTS",
                                status = if (taillightsOn) "ON" else "OFF",
                                active = taillightsOn,
                                icon = Icons.Rounded.LightMode,
                                onClick = onToggleTaillights,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_taillights")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "STRIPS",
                                status = if (lightStripsOn) "ON" else "OFF",
                                active = lightStripsOn,
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = onToggleLightStrips,
                                modifier = Modifier.weight(1f)
                            )
                            CabinInspectTile(
                                label = "TAILGATE",
                                status = if (tailgateOpen) "OPEN" else "SHUT",
                                active = tailgateOpen,
                                icon = Icons.Rounded.DirectionsCar,
                                onClick = onToggleTailgate,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_tailgate")
                            )
                        }
                        // Two-Stage Sunroof Vent Tilt / Slide / Close
                        LiquidGlassSurface(
                            variant = LiquidGlassVariant.REFRACTIVE_TILE,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("PANORAMIC SUNROOF", style = MaterialTheme.typography.labelSmall, color = SlateTelemetry)
                                    Text(
                                        text = CoolrayVehicleInterfaceSpec.formatSunroofStage(sunroofPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sunroofOpen) MaterialTheme.colorScheme.primary else GlacierWhite
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("CLOSE" to 0f, "TILT" to 0.25f, "SLIDE" to 1f).forEach { (label, pct) ->
                                        val isActive = when {
                                            pct == 0f -> sunroofPct <= 0.03f
                                            pct in 0.2f..0.3f -> sunroofPct in 0.12f..0.32f
                                            else -> sunroofPct >= 0.85f
                                        }
                                        FilterChip(
                                            selected = isActive,
                                            onClick = { onSetSunroofStage(pct) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "DOOR RL",
                                status = if (rearLeftDoorOpen) "OPEN" else "SHUT",
                                active = rearLeftDoorOpen,
                                icon = Icons.Rounded.MeetingRoom,
                                onClick = onToggleRearLeftDoor,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_door_rl")
                            )
                            CabinInspectTile(
                                label = "DOOR RR",
                                status = if (rearRightDoorOpen) "OPEN" else "SHUT",
                                active = rearRightDoorOpen,
                                icon = Icons.Rounded.MeetingRoom,
                                onClick = onToggleRearRightDoor,
                                modifier = Modifier.weight(1f).testTag("garage_inspect_door_rr")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "WIN FL",
                                status = "${(frontLeftWinPct * 100f).roundToInt()}%",
                                active = frontLeftWinPct > 0.05f,
                                enabled = windowsSupported,
                                icon = Icons.Rounded.DirectionsCar,
                                onClick = { onToggleWindowTarget(VehicleControlTarget.FRONT_LEFT_WINDOW, "Window FL") },
                                modifier = Modifier.weight(1f).testTag("garage_inspect_win_fl")
                            )
                            CabinInspectTile(
                                label = "WIN FR",
                                status = "${(frontRightWinPct * 100f).roundToInt()}%",
                                active = frontRightWinPct > 0.05f,
                                enabled = windowsSupported,
                                icon = Icons.Rounded.DirectionsCar,
                                onClick = { onToggleWindowTarget(VehicleControlTarget.FRONT_RIGHT_WINDOW, "Window FR") },
                                modifier = Modifier.weight(1f).testTag("garage_inspect_win_fr")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CabinInspectTile(
                                label = "WIN RL",
                                status = "${(rearLeftWinPct * 100f).roundToInt()}%",
                                active = rearLeftWinPct > 0.05f,
                                enabled = windowsSupported,
                                icon = Icons.Rounded.DirectionsCar,
                                onClick = { onToggleWindowTarget(VehicleControlTarget.REAR_LEFT_WINDOW, "Window RL") },
                                modifier = Modifier.weight(1f).testTag("garage_inspect_win_rl")
                            )
                            CabinInspectTile(
                                label = "WIN RR",
                                status = "${(rearRightWinPct * 100f).roundToInt()}%",
                                active = rearRightWinPct > 0.05f,
                                enabled = windowsSupported,
                                icon = Icons.Rounded.DirectionsCar,
                                onClick = { onToggleWindowTarget(VehicleControlTarget.REAR_RIGHT_WINDOW, "Window RR") },
                                modifier = Modifier.weight(1f).testTag("garage_inspect_win_rr")
                            )
                        }
                        if (windowsSupported) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("50% WIN" to 0.5f, "CLOSE WIN" to 0f).forEach { (label, pct) ->
                                    LiquidGlassSurface(
                                        onClick = {
                                            onSetControlTargetValue(VehicleControlTarget.FRONT_LEFT_WINDOW, pct)
                                            onSetControlTargetValue(VehicleControlTarget.FRONT_RIGHT_WINDOW, pct)
                                            onSetControlTargetValue(VehicleControlTarget.REAR_LEFT_WINDOW, pct)
                                            onSetControlTargetValue(VehicleControlTarget.REAR_RIGHT_WINDOW, pct)
                                        },
                                        variant = LiquidGlassVariant.REFRACTIVE_TILE,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).testTag(if (pct == 0f) "garage_inspect_win_close_all" else "garage_inspect_windows")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = GlacierWhite)
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                CameraPreset.THREE_QUARTER,
                                CameraPreset.FRONT,
                                CameraPreset.SIDE,
                                CameraPreset.REAR,
                                CameraPreset.TOP,
                                CameraPreset.ROOF
                            ).forEach { cam ->
                                FilterChip(
                                    selected = selectedCamera == cam,
                                    onClick = { onSelectCamera(cam) },
                                    label = { Text(cam.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.6.sp),
                                    color = SlateTelemetry,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    LiquidGlassSurface(
        onClick = if (enabled) onClick else null,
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
                    tint = when {
                        !enabled -> SlateTelemetry.copy(alpha = 0.45f)
                        active -> MaterialTheme.colorScheme.primary
                        else -> SlateTelemetry
                    },
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = when {
                        !enabled -> SlateTelemetry.copy(alpha = 0.6f)
                        active -> StatusVerified
                        else -> SlateTelemetry
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) GlacierWhite else SlateTelemetry,
                maxLines = 1
            )
        }
    }
}
