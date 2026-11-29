package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.battleShapes
import com.hammoudalouai.coolraybattle.ui.theme.rememberBattleHapticTrigger
import com.hammoudalouai.coolraybattle.ui.theme.uiCustomization

/**
 * Borderless, adaptive flagship automotive top status bar with theme-aware contrast,
 * Liquid Glass transparency on the 3D stage, and 1-tap access to Quick Panel, Scan, Studio, and Apps.
 */
@Composable
fun AutomotiveTopStatusBar(
    operatingMode: OperatingMode,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    onOpenCapabilities: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onSearchApps: () -> Unit,
    onOpenStudio: (() -> Unit)? = null,
    applySystemInsets: Boolean = true,
    transparentOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.battleColors
    val onSurface = if (transparentOverlay) Color.White else MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val haptic = rememberBattleHapticTrigger()
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && vehicleTelemetry != null
    val batteryText = when {
        isDemo -> "${vehicleTelemetry.fuelLevelPercent ?: "--"}%"
        deviceTelemetry.phoneBatteryPercent != null -> "${deviceTelemetry.phoneBatteryPercent}%"
        else -> "--%"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (transparentOverlay) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.44f),
                            1.0f to Color.Transparent
                        )
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = 0.90f))
                }
            )
            .then(if (applySystemInsets) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("automotive_top_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left minimal automotive status icons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = { haptic(true); onOpenQuickPanel() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = stringResource(R.string.cd_open_quick_panel),
                    tint = onSurface.copy(alpha = 0.92f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { haptic(true); onOpenQuickPanel() }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (deviceTelemetry.phoneCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    contentDescription = if (isDemo) "Demo Fuel Level" else "Host Device Battery",
                    tint = onSurface.copy(alpha = 0.92f),
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = if (isDemo) "FUEL $batteryText" else "DEV $batteryText",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = if (isDemo) StatusDemo else onSurface.copy(alpha = 0.95f)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenCapabilities() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Vehicle Security Status",
                    tint = onSurface.copy(alpha = 0.86f),
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenCapabilities() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = "Diagnostics & Care",
                    tint = if (isDemo) StatusDemo else onSurface.copy(alpha = 0.86f),
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onSearchApps() },
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = stringResource(R.string.cd_search_apps),
                        tint = onSurface.copy(alpha = 0.86f),
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when (operatingMode) {
                                    OperatingMode.CONNECTED_VERIFIED -> StatusVerified
                                    OperatingMode.DEMO_SIMULATED -> StatusDemo
                                    OperatingMode.UNIVERSAL_STANDALONE -> accent
                                }
                            )
                    )
                }
            }
        }

        // Right connectivity + Studio trigger
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isDemo) {
                Text(
                    text = "DEMO",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = StatusDemo,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { haptic(true); onOpenQuickPanel() }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("top_bar_mode_pill")
                )
            }
            if (onOpenStudio != null) {
                IconButton(
                    onClick = { haptic(true); onOpenStudio() },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("top_bar_studio_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.cd_open_studio),
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(
                onClick = { haptic(true); onOpenQuickPanel() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = if (deviceTelemetry.hasBluetoothAdapter) onSurface.copy(alpha = 0.90f) else colors.slateTelemetry,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenQuickPanel() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = onSurface.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenQuickPanel() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = stringResource(R.string.cd_open_quick_panel),
                    tint = onSurface.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenCapabilities() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Capability Scan",
                    tint = onSurface.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class DockAppItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

/**
 * Adaptive start-edge Liquid Glass Navigation Rail for wide landscape automotive displays when
 * the user selects `NavigationChromeStyle.ADAPTIVE_RAIL` in UI Customization Studio.
 */
@Composable
fun AutomotiveNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberBattleHapticTrigger()
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val navItems = remember {
        listOf(
            DockAppItem("home", R.string.nav_home, Icons.Rounded.Home),
            DockAppItem("showroom", R.string.nav_showroom, Icons.Rounded.DirectionsCar),
            DockAppItem("drive", R.string.nav_drive, Icons.Rounded.Navigation),
            DockAppItem("ai", R.string.nav_ai, Icons.Rounded.AutoAwesome),
            DockAppItem("hub", R.string.nav_hub, Icons.Rounded.Apps),
            DockAppItem("capabilities", R.string.nav_capabilities, Icons.Rounded.Tune),
            DockAppItem("system", R.string.nav_system, Icons.Rounded.Settings)
        )
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxHeight()
            .width(74.dp)
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("automotive_navigation_rail"),
        variant = LiquidGlassVariant.FLOATING_CAPSULE,
        shape = MaterialTheme.battleShapes.cockpitPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            navItems.forEach { item ->
                val selected = currentRoute == item.route || (item.route == "hub" && currentRoute == "apps")
                ReferenceAppTile(
                    item = item,
                    selected = selected,
                    compact = true,
                    onClick = { haptic(true); onNavigate(item.route) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = { haptic(true); onOpenStudio() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("rail_studio_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = stringResource(R.string.cd_open_studio),
                    tint = if (currentRoute == "studio") accent else onSurface.copy(alpha = 0.80f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = { haptic(true); onOpenQuickPanel() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("rail_quick_panel_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Air,
                    contentDescription = stringResource(R.string.cd_open_quick_panel),
                    tint = onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AutomotiveBottomDock(
    currentRoute: String,
    operatingMode: OperatingMode,
    onNavigate: (String) -> Unit,
    onOpenQuickPanel: () -> Unit,
    onVolumeAdjust: (Boolean) -> Unit,
    applySystemInsets: Boolean = true,
    transparentOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.battleColors
    val customization = MaterialTheme.uiCustomization
    val navStyle = customization.navigationStyle
    val isFloatingStyle = navStyle == NavigationChromeStyle.FLOATING_DOCK
    val isCompactStyle = navStyle == NavigationChromeStyle.COMPACT_BAR
    val onSurface = if (transparentOverlay && !isFloatingStyle) Color.White else MaterialTheme.colorScheme.onSurface
    val haptic = rememberBattleHapticTrigger()
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED
    val centerApps = remember {
        listOf(
            DockAppItem(route = "showroom", labelRes = R.string.nav_showroom, icon = Icons.Rounded.DirectionsCar),
            DockAppItem(route = "drive", labelRes = R.string.nav_drive, icon = Icons.Rounded.Navigation),
            DockAppItem(route = "ai", labelRes = R.string.nav_ai, icon = Icons.Rounded.AutoAwesome),
            DockAppItem(route = "system", labelRes = R.string.nav_system, icon = Icons.Rounded.Settings),
            DockAppItem(route = "hub", labelRes = R.string.nav_apps, icon = Icons.Rounded.Apps)
        )
    }

    val dockContent: @Composable () -> Unit = {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompactStyle) 12.dp else 16.dp,
                    vertical = if (isCompactStyle) 4.dp else 7.dp
                )
        ) {
            val isWide = maxWidth >= 780.dp
            val tempText = if (isDemo) "24°" else "--°"

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left flanking cluster: Home + Driver Climate + Fan/Comfort
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = { haptic(true); onNavigate("home") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_item_home")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.nav_home),
                                tint = if (currentRoute == "home") MaterialTheme.colorScheme.primary else onSurface.copy(alpha = 0.72f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (!isCompactStyle) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { haptic(true); onOpenQuickPanel() }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = colors.slateTelemetry, modifier = Modifier.size(16.dp))
                                Text(
                                    text = tempText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Light,
                                        fontSize = 19.sp
                                    ),
                                    color = onSurface.copy(alpha = 0.92f)
                                )
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.slateTelemetry, modifier = Modifier.size(16.dp))
                            }

                            IconButton(
                                onClick = { haptic(true); onOpenQuickPanel() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = stringResource(R.string.cd_open_quick_panel),
                                    tint = onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    // Center iconic rounded-square app tiles
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        centerApps.forEach { item ->
                            val selected = currentRoute == item.route ||
                                (item.route == "hub" && currentRoute == "apps")
                            ReferenceAppTile(
                                item = item,
                                selected = selected,
                                compact = isCompactStyle,
                                onClick = { haptic(true); onNavigate(item.route) }
                            )
                        }
                    }

                    // Right flanking cluster: Capabilities + Passenger Climate + Volume
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = { haptic(true); onNavigate("capabilities") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_item_capabilities")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.nav_capabilities),
                                tint = if (currentRoute == "capabilities") MaterialTheme.colorScheme.primary else onSurface.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        if (!isCompactStyle) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { haptic(true); onOpenQuickPanel() }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("dock_quick_panel_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = colors.slateTelemetry, modifier = Modifier.size(16.dp))
                                Text(
                                    text = tempText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Light,
                                        fontSize = 19.sp
                                    ),
                                    color = onSurface.copy(alpha = 0.92f)
                                )
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.slateTelemetry, modifier = Modifier.size(16.dp))
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { haptic(true); onVolumeAdjust(false) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dock_volume_down_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                                    contentDescription = stringResource(R.string.cd_volume_down),
                                    tint = colors.slateTelemetry,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { haptic(true); onVolumeAdjust(true) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dock_volume_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_volume_up),
                                    tint = onSurface.copy(alpha = 0.90f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Ergonomic portrait bottom navigation layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { haptic(true); onNavigate("home") },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("nav_item_home")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = stringResource(R.string.nav_home),
                            tint = if (currentRoute == "home") MaterialTheme.colorScheme.primary else colors.slateTelemetry,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    centerApps.forEach { item ->
                        val selected = currentRoute == item.route ||
                            (item.route == "hub" && currentRoute == "apps")
                        ReferenceAppTile(
                            item = item,
                            selected = selected,
                            compact = true,
                            onClick = { haptic(true); onNavigate(item.route) }
                        )
                    }
                    IconButton(
                        onClick = { haptic(true); onOpenQuickPanel() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dock_quick_panel_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.cd_open_quick_panel),
                            tint = onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isFloatingStyle) {
                    Modifier
                        .then(if (applySystemInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                } else {
                    Modifier
                        .background(
                            if (transparentOverlay) {
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.32f to colors.obsidian.copy(alpha = 0.72f),
                                    1.0f to colors.obsidian.copy(alpha = 0.94f)
                                )
                            } else {
                                Brush.verticalGradient(
                                    0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                    1.0f to MaterialTheme.colorScheme.background
                                )
                            }
                        )
                        .then(if (applySystemInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                }
            )
            .testTag("automotive_bottom_dock")
    ) {
        if (isFloatingStyle) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                variant = LiquidGlassVariant.FLOATING_CAPSULE,
                shape = MaterialTheme.battleShapes.cockpitPanel
            ) {
                dockContent()
            }
        } else {
            dockContent()
        }
    }
}

@Composable
private fun ReferenceAppTile(
    item: DockAppItem,
    selected: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val tileSize = if (compact) 40.dp else 44.dp
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val colors = MaterialTheme.battleColors
    val tileShape = MaterialTheme.battleShapes.dockSquircle
    val label = stringResource(item.labelRes)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(horizontal = if (compact) 3.dp else 0.dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag("nav_item_${item.route}")
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .clip(tileShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (selected) {
                            listOf(accent.copy(alpha = 0.30f), colors.graphite)
                        } else {
                            listOf(colors.elevatedSurface, colors.graphite)
                        }
                    )
                )
                .border(
                    width = if (selected) 1.2.dp else 0.75.dp,
                    color = if (selected) accent.copy(alpha = 0.80f) else colors.borderHairline,
                    shape = tileShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = label,
                tint = if (selected) onSurface else onSurface.copy(alpha = 0.76f),
                modifier = Modifier.size(if (compact) 19.dp else 20.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 18.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(accent)
        )
    }
}
