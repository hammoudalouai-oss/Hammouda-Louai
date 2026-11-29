package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.cockpit.MediaDeckState
import com.hammoudalouai.coolraybattle.core.cockpit.WeatherSnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.DeviceTelemetrySnapshot
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimson
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.GlassHairline
import com.hammoudalouai.coolraybattle.ui.theme.Graphite
import com.hammoudalouai.coolraybattle.ui.theme.GraphiteGlass
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val FrostedWidgetBg = GraphiteGlass
private val FrostedWidgetBorder = GlassHairline

/**
 * Minimalist frosted-glass analog watch widget (inspired by Reference Image 2 bottom-left).
 */
@Composable
fun AnalogAutomotiveClockWidget(
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    LiquidGlassSurface(
        modifier = modifier.size(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "12",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = GlacierWhite.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Text(
                text = "6",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = GlacierWhite.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            Text(
                text = "9",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = GlacierWhite.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp)
            )
            Text(
                text = "3",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = GlacierWhite.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp)
            )

            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.48f

                // Subtle subtle minor ticks
                for (i in 0 until 12) {
                    if (i % 3 == 0) continue
                    val angle = (i * 30.0 - 90.0) * PI / 180.0
                    val inner = r * 0.88f
                    drawLine(
                        color = SlateTelemetry.copy(alpha = 0.35f),
                        start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                        end = Offset(cx + cos(angle).toFloat() * r, cy + sin(angle).toFloat() * r),
                        strokeWidth = 1.2f,
                        cap = StrokeCap.Round
                    )
                }

                // Hour hand
                val hourAngle = ((hour + minute / 60f) * 30.0 - 90.0) * PI / 180.0
                drawLine(
                    color = GlacierWhite,
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(hourAngle).toFloat() * r * 0.56f, cy + sin(hourAngle).toFloat() * r * 0.56f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )

                // Minute hand
                val minAngle = ((minute + second / 60f) * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = GlacierWhite.copy(alpha = 0.92f),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(minAngle).toFloat() * r * 0.82f, cy + sin(minAngle).toFloat() * r * 0.82f),
                    strokeWidth = 1.8f,
                    cap = StrokeCap.Round
                )

                // Warm amber/crimson second hand
                val secAngle = (second * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = Color(0xFFD4A34A),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(secAngle).toFloat() * r * 0.86f, cy + sin(secAngle).toFloat() * r * 0.86f),
                    strokeWidth = 1.2f,
                    cap = StrokeCap.Round
                )

                drawCircle(color = Color(0xFFD4A34A), radius = 3.0f, center = Offset(cx, cy))
            }
        }
    }
}

/**
 * Frosted glass Navigation Search + Home / Work / Fuel shortcuts widget (Reference Image 2).
 */
@Composable
fun FrostedNavSearchWidget(
    homeAddress: String,
    workAddress: String,
    onOpenDrive: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchFuel: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .width(214.dp)
            .height(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LiquidGlassSurface(
                onClick = onOpenDrive,
                variant = LiquidGlassVariant.REFRACTIVE_TILE,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("widget_nav_search_bar")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTelemetry
                    )
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Open Drive Navigation",
                        tint = SlateTelemetry,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onNavigateMaps(homeAddress) },
                    modifier = Modifier.size(44.dp).testTag("widget_nav_home")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = "Navigate Home", tint = GlacierWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onNavigateMaps(workAddress) },
                    modifier = Modifier.size(44.dp).testTag("widget_nav_work")
                ) {
                    Icon(Icons.Rounded.Work, contentDescription = "Navigate Work", tint = GlacierWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onSearchFuel,
                    modifier = Modifier.size(44.dp).testTag("widget_nav_fuel")
                ) {
                    Icon(Icons.Rounded.LocalGasStation, contentDescription = "Nearest Fuel", tint = GlacierWhite, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Compact frosted-glass Media Bridge widget for the Cinematic Stage bottom strip (Reference Image 2).
 */
@Composable
fun FrostedMediaWidget(
    mediaState: MediaDeckState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .width(244.dp)
            .height(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF23352D), BattleCrimson.copy(alpha = 0.85f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isAudioPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = GlacierWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mediaState.isAudioPlaying) "Active Audio" else "System Media",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = GlacierWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Vol ${mediaState.volumePercent}% • Android",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = SlateTelemetry,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Thin volume/playback bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((mediaState.volumePercent / 100f).coerceIn(0.08f, 1f))
                        .fillMaxHeight()
                        .background(GlacierWhite)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = SlateTelemetry,
                    modifier = Modifier.size(16.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = GlacierWhite,
                        modifier = Modifier.size(22.dp).clickable(onClick = onPrev)
                    )
                    Icon(
                        imageVector = if (mediaState.isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = GlacierWhite,
                        modifier = Modifier.size(24.dp).clickable(onClick = onPlayPause)
                    )
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = GlacierWhite,
                        modifier = Modifier.size(22.dp).clickable(onClick = onNext)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
        }
    }
}

/**
 * Frosted glass Trip / Range / Ring Gauge widget (Reference Image 2).
 * Strictly honest: displays Demo fuel/range in Demo Mode, or real Host Device Battery & GPS outside Demo Mode.
 */
@Composable
fun FrostedTelemetryRingWidget(
    operatingMode: OperatingMode,
    deviceTelemetry: DeviceTelemetrySnapshot,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    weatherState: WeatherSnapshot,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDemo = operatingMode == OperatingMode.DEMO_SIMULATED && vehicleTelemetry != null
    val ringPct = if (isDemo) {
        (vehicleTelemetry?.fuelLevelPercent ?: 0) / 100f
    } else {
        (deviceTelemetry.phoneBatteryPercent ?: 0) / 100f
    }.coerceIn(0f, 1f)
    val ringColor = if (isDemo) StatusVerified else StatusVerified

    LiquidGlassSurface(
        modifier = modifier
            .width(240.dp)
            .height(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp),
        onClick = onRefreshWeather
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (isDemo) "${vehicleTelemetry?.speedKmh?.roundToInt() ?: 0} km/h"
                    else weatherState.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°C",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                    color = GlacierWhite
                )
                Text(
                    text = if (isDemo) "${vehicleTelemetry?.engineRpm ?: 0} rpm"
                    else weatherState.conditionLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = GlacierWhite.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isDemo) "${vehicleTelemetry?.coolantTempC ?: "--"}°C · DEMO" else "Tap to inspect stats",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isDemo) StatusDemo else SlateTelemetry,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = Color(0x28FFFFFF),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ringPct,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(ringPct * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = GlacierWhite
                    )
                    Text(
                        text = if (isDemo) "Fuel" else "Charge",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = SlateTelemetry
                    )
                }
            }
        }
    }
}

/**
 * Frosted glass Quick Vehicle Preview & Lighting card (inspired by Reference Image 2 "Driver comfort" / "Lighting").
 * Clearly interacts with the 3D Showroom preview / Demo Mode without claiming physical CAN control.
 */
@Composable
fun FrostedQuickControlsWidget(
    headlightsOn: Boolean,
    sunroofOpen: Boolean,
    windowOpen: Boolean,
    onToggleHeadlights: () -> Unit,
    onToggleSunroof: () -> Unit,
    onToggleWindow: () -> Unit,
    onOpenShowroom: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .width(232.dp)
            .height(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Driver comfort",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
                    color = GlacierWhite.copy(alpha = 0.92f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickSquareToggle(Icons.Rounded.LightMode, "Headlights", headlightsOn, onToggleHeadlights)
                QuickSquareToggle(Icons.Rounded.WbSunny, "Sunroof", sunroofOpen, onToggleSunroof)
                QuickSquareToggle(Icons.Rounded.Window, "Doors & Windows", windowOpen, onToggleWindow)
                QuickSquareToggle(Icons.Rounded.DirectionsCar, "3D Studio", false, onOpenShowroom)
            }
        }
    }
}

/**
 * Peeking Lighting & 3D Studio frosted glass card matching the far-right card in the reference image.
 */
@Composable
fun FrostedLightingWidget(
    headlightsOn: Boolean,
    onToggleHeadlights: () -> Unit,
    onOpenShowroom: () -> Unit,
    onImportZip: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .width(184.dp)
            .height(114.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Lighting",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
                color = GlacierWhite.copy(alpha = 0.92f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSquareToggle(Icons.Rounded.WbSunny, "Beam Lights", headlightsOn, onToggleHeadlights)
                QuickSquareToggle(Icons.Rounded.LightMode, "3D Studio", false, onOpenShowroom)
                QuickSquareToggle(Icons.Rounded.AutoAwesome, "Import 3D Pack", false, onImportZip)
            }
        }
    }
}

@Composable
private fun QuickSquareToggle(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        onClick = onClick,
        variant = if (active) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(14.dp),
        accentGlowColor = if (active) MaterialTheme.colorScheme.primary else null,
        modifier = Modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.onSurface else SlateTelemetry,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Full-height Dark Automotive Map Card for the 3-Pane Split Cockpit (matching Reference Image 1 center pane).
 * Features a sleek stylized dark-mode road/highway canvas, navigation puck, 2D/Compass controls,
 * and floating bottom search bar with 1-tap Home, Work, Favorites, Fuel, and Parking Google Maps intents.
 */
@Composable
fun DarkAutomotiveMapCard(
    homeAddress: String,
    workAddress: String,
    locationLabel: String,
    onOpenDrive: () -> Unit,
    onNavigateMaps: (String) -> Unit,
    onSearchPoi: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .testTag("split_cockpit_map_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Stylized dark automotive vector map backdrop (clean, high-contrast, zero clutter)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onOpenDrive)
            ) {
                val w = size.width
                val h = size.height

                // Deep dark map water/park zones
                drawRect(color = Color(0xFF0E1117))
                val parkPath = Path().apply {
                    moveTo(0f, h * 0.12f)
                    lineTo(w * 0.34f, h * 0.24f)
                    lineTo(w * 0.28f, h * 0.56f)
                    lineTo(0f, h * 0.48f)
                    close()
                }
                drawPath(parkPath, color = Color(0xFF131A22))

                val waterPath = Path().apply {
                    moveTo(w * 0.62f, 0f)
                    cubicTo(w * 0.52f, h * 0.32f, w * 0.72f, h * 0.68f, w * 0.56f, h)
                    lineTo(w * 0.68f, h)
                    cubicTo(w * 0.82f, h * 0.68f, w * 0.62f, h * 0.32f, w * 0.74f, 0f)
                    close()
                }
                drawPath(waterPath, color = Color(0xFF111C2A))

                // Subtle urban street grid
                val gridColor = Color(0xFF1B212C)
                for (i in 1..6) {
                    val y = h * (i / 7f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 2f)
                }
                for (i in 1..4) {
                    val x = w * (i / 5f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 2f)
                }

                // Secondary arterial roads
                drawLine(Color(0xFF283142), Offset(w * 0.08f, 0f), Offset(w * 0.85f, h), strokeWidth = 7f)
                drawLine(Color(0xFF242D3D), Offset(0f, h * 0.36f), Offset(w, h * 0.42f), strokeWidth = 6f)

                // Primary expressway spine through center (matches Image 1 highway artery)
                val highway = Path().apply {
                    moveTo(w * 0.42f, 0f)
                    cubicTo(w * 0.38f, h * 0.30f, w * 0.56f, h * 0.55f, w * 0.48f, h)
                }
                drawPath(highway, color = Color(0xFF2D394E), style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(highway, color = Color(0xFF3E4F6B), style = Stroke(width = 3f, cap = StrokeCap.Round))

                // Active blue route preview line from puck upward
                val activeRoute = Path().apply {
                    moveTo(w * 0.49f, h * 0.68f)
                    cubicTo(w * 0.52f, h * 0.50f, w * 0.41f, h * 0.28f, w * 0.42f, h * 0.06f)
                }
                drawPath(activeRoute, color = Color(0xFF3B82F6), style = Stroke(width = 7f, cap = StrokeCap.Round))

                // Navigation halo ring around vehicle puck
                drawCircle(
                    color = Color(0x333B82F6),
                    radius = 28.dp.toPx(),
                    center = Offset(w * 0.49f, h * 0.68f)
                )
            }

            // Center blue-white navigation chevron puck
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 86.dp)
                    .size(38.dp),
                shape = CircleShape,
                color = GlacierWhite,
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "Current heading",
                        tint = Color(0xFF1D6CE0),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Top-right floating 2D & Compass pills (matching Reference Image 1)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenDrive,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.battleColors.graphiteGlass,
                    border = BorderStroke(1.dp, MaterialTheme.battleColors.glassHairline),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("2D", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    onClick = onOpenDrive,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.battleColors.graphiteGlass,
                    border = BorderStroke(1.dp, MaterialTheme.battleColors.glassHairline),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = "Compass",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Location pill above bottom search bar
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 70.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.battleColors.obsidianGlass,
                border = BorderStroke(1.dp, MaterialTheme.battleColors.glassHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(13.dp))
                    Text(locationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // Floating bottom search + quick POI dock inside the Map Card (matching Reference Image 1)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.battleColors.graphiteGlass,
                border = BorderStroke(1.dp, MaterialTheme.battleColors.glassHairline)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenDrive)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateTelemetry, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Where to?",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTelemetry,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        MapBarIcon(Icons.Rounded.Home, "Home") { onNavigateMaps(homeAddress) }
                        MapBarIcon(Icons.Rounded.Work, "Work") { onNavigateMaps(workAddress) }
                        MapBarIcon(Icons.Rounded.Star, "Saved") { onOpenDrive() }
                        MapBarIcon(Icons.Rounded.LocalGasStation, "Fuel") { onSearchPoi("Gas Station") }
                        MapBarIcon(Icons.Rounded.LocalParking, "Parking") { onSearchPoi("Parking") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapBarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(icon, contentDescription = label, tint = GlacierWhite.copy(alpha = 0.88f), modifier = Modifier.size(17.dp))
    }
}

/**
 * Full-height Atmospheric Media Player Card for the 3-Pane Split Cockpit (matching Reference Image 1 right pane).
 */
@Composable
fun FullHeightSplitMediaCard(
    mediaState: MediaDeckState,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxHeight()
            .testTag("split_cockpit_media_card"),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(26.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Bluetooth / System Audio badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.battleColors.battleCrimsonSoft)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "Bluetooth & System Audio",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${mediaState.volumePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTelemetry
                    )
                }

                // Centered Album Art Tile + Track / Bridge Status
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(116.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.battleColors.glassHairline),
                        shadowElevation = 12.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.battleColors.battleCrimsonSoft
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (mediaState.isAudioPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = GlacierWhite.copy(alpha = 0.90f),
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }

                    Text(
                        text = if (mediaState.isAudioPlaying) "Now Playing" else "System Media Ready",
                        style = MaterialTheme.typography.titleLarge,
                        color = GlacierWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mediaState.lastActionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTelemetry,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Progress / Volume bar + Clean Transport Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color(0x2EFFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((mediaState.volumePercent / 100f).coerceIn(0.1f, 1f))
                                .fillMaxHeight()
                                .background(Color(0xFF60A5FA))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = GlacierWhite, modifier = Modifier.size(28.dp))
                        }
                        IconButton(onClick = onPlayPause, modifier = Modifier.size(56.dp)) {
                            Icon(
                                imageVector = if (mediaState.isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or Pause",
                                tint = GlacierWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = GlacierWhite, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}
