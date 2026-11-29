package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimson
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimsonBright
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified

/**
 * Borderless, ultra-clean flagship automotive top status bar matching the Flyme Auto / Li Auto
 * reference aesthetic: crisp white icons floating directly over the upper sky/horizon with zero
 * heavy pill boxes.
 */
@Composable
fun AutomotiveTopStatusBar(
    operatingMode: OperatingMode,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    onOpenCapabilities: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onSearchApps: () -> Unit,
    applySystemInsets: Boolean = true,
    transparentOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && vehicleTelemetry != null
    val batteryText = when {
        isDemo -> "${vehicleTelemetry?.fuelLevelPercent ?: "--"}%"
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
                            0.0f to Obsidian.copy(alpha = 0.42f),
                            1.0f to Color.Transparent
                        )
                    )
                } else {
                    Modifier.background(Obsidian.copy(alpha = 0.88f))
                }
            )
            .then(if (applySystemInsets) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("automotive_top_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left minimal automotive status icons (Profile, Battery/Fuel %, Lock, Diagnostics, Camera)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Driver Profile",
                tint = GlacierWhite.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onOpenQuickPanel)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.clickable(onClick = onOpenQuickPanel)
            ) {
                Icon(
                    imageVector = if (deviceTelemetry.phoneCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    contentDescription = if (isDemo) "Demo Fuel Level" else "Host Device Battery",
                    tint = GlacierWhite.copy(alpha = 0.92f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = batteryText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = GlacierWhite.copy(alpha = 0.95f)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Vehicle Security Status",
                tint = GlacierWhite.copy(alpha = 0.86f),
                modifier = Modifier
                    .size(17.dp)
                    .clickable(onClick = onOpenCapabilities)
            )
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = "Diagnostics & Care",
                tint = if (isDemo) StatusDemo else GlacierWhite.copy(alpha = 0.86f),
                modifier = Modifier
                    .size(17.dp)
                    .clickable(onClick = onOpenCapabilities)
            )
            // Dashcam / 3D Studio indicator with subtle crimson recording dot
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onSearchApps),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Camera & Apps",
                    tint = GlacierWhite.copy(alpha = 0.86f),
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
                                OperatingMode.UNIVERSAL_STANDALONE -> BattleCrimsonBright
                            }
                        )
                )
            }
        }

        // Right minimal connectivity icons (Bluetooth, Wi-Fi, Notifications, Shield)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isDemo) {
                Text(
                    text = "DEMO",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = StatusDemo,
                    modifier = Modifier
                        .clickable(onClick = onOpenQuickPanel)
                        .testTag("top_bar_mode_pill")
                )
            }
            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = "Bluetooth",
                tint = if (deviceTelemetry.hasBluetoothAdapter) GlacierWhite.copy(alpha = 0.90f) else SlateTelemetry,
                modifier = Modifier.size(18.dp)
            )
            Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = "Wi-Fi",
                tint = GlacierWhite.copy(alpha = 0.90f),
                modifier = Modifier.size(18.dp)
            )
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = "Quick Panel & Alerts",
                tint = GlacierWhite.copy(alpha = 0.90f),
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onOpenQuickPanel)
            )
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = "Capability Scan",
                tint = GlacierWhite.copy(alpha = 0.90f),
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onOpenCapabilities)
            )
        }
    }
}

private data class DockAppItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val bgTop: Color,
    val bgBottom: Color,
    val iconTint: Color = GlacierWhite
)

/**
 * Sleek full-width automotive bottom dock faithfully matching the reference image:
 * - Far Left: Home button + Honest Climate `< --° / 24° >` + Comfort/Air shortcuts
 * - Center: Crisp iconic rounded-square automotive app icons with generous spacing
 * - Far Right: Quick Panel + Passenger Climate `< --° / 24° >` + Volume control
 */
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
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED
    val centerApps = remember {
        listOf(
            DockAppItem(
                route = "showroom",
                label = "3D Studio",
                icon = Icons.Rounded.DirectionsCar,
                bgTop = Color(0xFFE03131),
                bgBottom = BattleCrimson
            ),
            DockAppItem(
                route = "system",
                label = "Care & Settings",
                icon = Icons.Rounded.Settings,
                bgTop = Color(0xFF8C929C),
                bgBottom = Color(0xFF565B64)
            ),
            DockAppItem(
                route = "drive",
                label = "Drive Maps",
                icon = Icons.Rounded.Navigation,
                bgTop = Color(0xFF34C759),
                bgBottom = Color(0xFF1E8E3E)
            ),
            DockAppItem(
                route = "ai",
                label = "Battle AI",
                icon = Icons.Rounded.AutoAwesome,
                bgTop = Color(0xFF28CD41),
                bgBottom = Color(0xFF159A43)
            ),
            DockAppItem(
                route = "hub",
                label = "Apps Hub",
                icon = Icons.Rounded.Apps,
                bgTop = Color(0xFFF3F4F6),
                bgBottom = Color(0xFFD5D9E0),
                iconTint = Color(0xFF1F242C)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (transparentOverlay) {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to Obsidian.copy(alpha = 0.72f),
                        1.0f to Obsidian.copy(alpha = 0.94f)
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Obsidian.copy(alpha = 0.94f),
                        1.0f to Obsidian
                    )
                }
            )
            .then(if (applySystemInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .testTag("automotive_bottom_dock")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 620.dp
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
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate("home") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_item_home")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Home",
                                tint = if (currentRoute == "home") GlacierWhite else GlacierWhite.copy(alpha = 0.70f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenQuickPanel)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                            Text(
                                text = tempText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Light,
                                    fontSize = 20.sp
                                ),
                                color = GlacierWhite.copy(alpha = 0.92f)
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = onOpenQuickPanel,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Air,
                                contentDescription = "Cabin Climate & Quick Controls",
                                tint = GlacierWhite.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // Center iconic rounded-square app icons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        centerApps.forEach { item ->
                            val selected = currentRoute == item.route ||
                                (item.route == "hub" && currentRoute == "apps")
                            ReferenceAppTile(
                                item = item,
                                selected = selected,
                                onClick = { onNavigate(item.route) }
                            )
                        }
                    }

                    // Right flanking cluster: Capabilities/Quick Panel + Passenger Climate + Volume
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate("capabilities") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_item_capabilities")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Capabilities & Diagnostics",
                                tint = if (currentRoute == "capabilities") GlacierWhite else GlacierWhite.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenQuickPanel)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("dock_quick_panel_btn")
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                            Text(
                                text = tempText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Light,
                                    fontSize = 20.sp
                                ),
                                color = GlacierWhite.copy(alpha = 0.92f)
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = { onVolumeAdjust(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dock_volume_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Raise media volume",
                                tint = GlacierWhite.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            } else {
                // Compact portrait layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onNavigate("home") },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("nav_item_home")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Home",
                            tint = if (currentRoute == "home") GlacierWhite else SlateTelemetry,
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
                            onClick = { onNavigate(item.route) }
                        )
                    }
                    IconButton(
                        onClick = onOpenQuickPanel,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dock_quick_panel_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Quick Panel",
                            tint = GlacierWhite.copy(alpha = 0.88f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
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
    val tileSize = if (compact) 38.dp else 40.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(horizontal = if (compact) 4.dp else 0.dp)
            .clickable(onClick = onClick)
            .testTag("nav_item_${item.route}")
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(item.bgTop, item.bgBottom)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = item.iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 16.dp else 0.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(GlacierWhite.copy(alpha = 0.90f))
        )
    }
}
