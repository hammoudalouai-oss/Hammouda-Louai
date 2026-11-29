package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.core.capabilities.FeatureCapability
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.core.capabilities.VehicleFeature
import com.hammoudalouai.coolraybattle.core.telemetry.VehicleTelemetrySnapshot
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.components.OperatingModePill
import com.hammoudalouai.coolraybattle.ui.theme.BattleCrimson
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusUnavailable
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.SubtleDivider
import com.hammoudalouai.coolraybattle.vehicle.vision.BattleVisionCapabilityTier
import com.hammoudalouai.coolraybattle.vehicle.vision.BattleVisionEngine
import com.hammoudalouai.coolraybattle.vehicle.vision.BattleVisionSnapshot
import com.hammoudalouai.coolraybattle.vehicle.vision.SensorHealthStatus

private enum class VisionSubTab(val label: String) {
    VISION("BATTLE VISION"),
    SENSE("BATTLE SENSE"),
    PARK("BATTLE PARK")
}

/**
 * Capability-gated BATTLE VISION / BATTLE SENSE / BATTLE PARK workspace (Sections 9, 10, 11).
 * Strictly preserves factory ADAS / reverse cameras and never fabricates objects outside Demo Mode.
 */
@Composable
fun BattleVisionScreen(
    operatingMode: OperatingMode,
    capabilities: Map<VehicleFeature, FeatureCapability>,
    vehicleTelemetry: VehicleTelemetrySnapshot?,
    onToggleDemoMode: (Boolean) -> Unit,
    onOpenCapabilities: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(VisionSubTab.VISION) }
    var demoParkingActive by rememberSaveable { mutableStateOf(false) }

    val snapshot = remember(operatingMode, capabilities, vehicleTelemetry, demoParkingActive) {
        BattleVisionEngine.buildSnapshot(
            operatingMode = operatingMode,
            capabilities = capabilities,
            vehicleTelemetry = vehicleTelemetry,
            demoParkingMode = demoParkingActive
        )
    }

    val effectiveTab = if (snapshot.isParkingWorkspaceActive) VisionSubTab.PARK else activeTab

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("battle_vision_screen"),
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
                    Text("BATTLE VISION • SENSE • PARK", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = snapshot.tier.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (snapshot.isDemo) StatusDemo else SlateTelemetry
                    )
                }
                OperatingModePill(mode = operatingMode)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VisionSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = effectiveTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        item {
            AutomotiveCard(
                borderColor = if (snapshot.isDemo) StatusDemo else HairlineBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.bannerMessage, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Informational only — never disables factory ADAS, BSD lights, or R-camera overlays.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                    if (!snapshot.isDemo) {
                        OutlinedButton(onClick = { onToggleDemoMode(true) }) {
                            Text("PREVIEW DEMO", style = MaterialTheme.typography.labelSmall)
                        }
                    } else if (effectiveTab == VisionSubTab.PARK || demoParkingActive) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("R-Gear", style = MaterialTheme.typography.labelSmall, color = StatusDemo)
                            Switch(checked = demoParkingActive, onCheckedChange = { demoParkingActive = it })
                        }
                    }
                }
            }
        }

        when (effectiveTab) {
            VisionSubTab.VISION -> {
                item {
                    SurroundingsRadarCanvasCard(snapshot = snapshot)
                }
            }
            VisionSubTab.SENSE -> {
                items(snapshot.sensorHealthList, key = { it.feature.name }) { sensor ->
                    AutomotiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sensor.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${sensor.hardwareLocation} • ${sensor.protocolOrBus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTelemetry
                                )
                            }
                            val badgeColor = when (sensor.status) {
                                SensorHealthStatus.LIVE -> StatusVerified
                                SensorHealthStatus.DEMO -> StatusDemo
                                SensorHealthStatus.STALE -> StatusFault
                                else -> StatusUnavailable
                            }
                            Text(
                                text = "${sensor.status.label} (${sensor.freshnessLabel})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(sensor.detail, style = MaterialTheme.typography.bodySmall, color = SlateTelemetry)
                    }
                }
            }
            VisionSubTab.PARK -> {
                item {
                    AutomotiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (snapshot.tier == BattleVisionCapabilityTier.UNAVAILABLE) {
                                    Icons.Rounded.VideocamOff
                                } else {
                                    Icons.Rounded.LocalParking
                                },
                                contentDescription = null,
                                tint = if (snapshot.isDemo) StatusDemo else SlateTelemetry
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("360° / 540° SURROUND & PDC PARK FEED", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (snapshot.isDemo) {
                                        "Demo Reverse Gear Active — Showing simulated ultrasonic PDC distances (Rear L/C/R: ${snapshot.radarZones.rearLeftCm} / ${snapshot.radarZones.rearCenterCm} / ${snapshot.radarZones.rearRightCm} cm)."
                                    } else {
                                        "Factory 360°/540° LVDS camera streams stay routed to Flyme Auto native display HAL. Standard Android apps do not receive factory surround video feeds."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateTelemetry
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SurroundingsRadarCanvasCard(snapshot = snapshot)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenCapabilities,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null)
                            Text("INSPECT CAPABILITY & HARDWARE MATRIX", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurroundingsRadarCanvasCard(snapshot: BattleVisionSnapshot) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth().height(310.dp),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = RoundedCornerShape(22.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val laneOffset = size.width * 0.19f

                // Subtle reference lane lines only when real lane detections or Demo active
                if (snapshot.laneLeftDetected || snapshot.laneRightDetected) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(22f, 18f))
                    drawLine(
                        color = Color(0x55FFFFFF),
                        start = Offset(cx - laneOffset, 12f),
                        end = Offset(cx - laneOffset, size.height - 12f),
                        strokeWidth = 3f,
                        pathEffect = dash
                    )
                    drawLine(
                        color = Color(0x55FFFFFF),
                        start = Offset(cx + laneOffset, 12f),
                        end = Offset(cx + laneOffset, size.height - 12f),
                        strokeWidth = 3f,
                        pathEffect = dash
                    )
                }

                // Ego 2026 Coolray Battle top-down silhouette
                val carW = 68f
                val carH = 128f
                drawRoundRect(
                    color = if (snapshot.leftBsdAlert || snapshot.rctaAlert) BattleCrimson.copy(alpha = 0.28f) else Color(0x28FFFFFF),
                    topLeft = Offset(cx - carW / 2f, cy - carH / 2f),
                    size = Size(carW, carH),
                    cornerRadius = CornerRadius(16f, 16f),
                    style = Stroke(width = 3f)
                )
                drawRoundRect(
                    color = GlacierWhite.copy(alpha = 0.85f),
                    topLeft = Offset(cx - (carW - 14f) / 2f, cy - (carH - 16f) / 2f),
                    size = Size(carW - 14f, carH - 16f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // BSD corner arc indicator
                if (snapshot.leftBsdAlert) {
                    drawArc(
                        color = BattleCrimson,
                        startAngle = 140f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(cx - 110f, cy - 30f),
                        size = Size(90f, 120f),
                        style = Stroke(width = 6f)
                    )
                }

                // Detected objects ONLY when present (never fabricated!)
                snapshot.objectTracks.forEach { obj ->
                    val px = (cx + obj.lateralMeters * 28f).coerceIn(28f, size.width - 28f)
                    val py = (cy - obj.longitudinalMeters * 5.2f).coerceIn(28f, size.height - 28f)
                    drawRoundRect(
                        color = if (obj.kind.contains("BSD")) BattleCrimson else StatusDemo,
                        topLeft = Offset(px - 22f, py - 34f),
                        size = Size(44f, 68f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                // Parking radar arcs if available
                snapshot.radarZones.rearCenterCm?.let { cm ->
                    drawArc(
                        color = if (cm < 80) BattleCrimson else StatusDemo,
                        startAngle = 35f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - 70f, cy + 38f),
                        size = Size(140f, 70f),
                        style = Stroke(width = 5f)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, tint = GlacierWhite)
                    Text("COOLRAY SURROUNDINGS VIEW", style = MaterialTheme.typography.titleSmall, color = GlacierWhite)
                }
                Text(
                    text = if (snapshot.objectTracks.isEmpty()) {
                        "0 verified object tracks (No OEM ADAS stream connected)"
                    } else {
                        "${snapshot.objectTracks.size} ${if (snapshot.isDemo) "simulated demo" else "verified"} object(s)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTelemetry
                )
            }
        }
    }
}
