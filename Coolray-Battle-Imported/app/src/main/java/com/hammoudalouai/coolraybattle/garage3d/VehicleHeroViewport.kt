package com.hammoudalouai.coolraybattle.garage3d

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.branding.ShowroomCreatorSignature
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.GlassOverlay
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.ObsidianCanvas
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemoContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified

/**
 * Flagship Filament PBR Interactive 3D Vehicle Studio Stage for the 2026 Geely Coolray L Battle.
 *
 * Defaults to Google Filament's real-time PBR glTF 2.0 renderer (`VehicleRenderer` +
 * `CoolrayGltfAssetLoader`) with multi-LOD transitions, progressive texture streaming,
 * live paint/caliper updates, 4 sliding windows, 2-stage panoramic sunroof, and hinged doors,
 * with a 1-tap toggle to the studio photo reference turntable.
 */
@Composable
fun VehicleHeroViewport(
    lodTier: RenderLodTier,
    operatingMode: OperatingMode,
    proxyState: VehicleProxyVisualState,
    importedGlbName: String?,
    importedGlbSummary: String?,
    selectedCamera: CameraPreset,
    modifier: Modifier = Modifier,
    height: Dp? = null,
    viewportAspectRatio: Float? = 16f / 9f,
    showSignatureInBar: Boolean = false,
    externalGlbPayload: Pair<String, ByteArray>? = null,
    trailingBottomAction: (@Composable () -> Unit)? = null,
    sharedRenderer: VehicleRenderer? = null,
    onOpenShowroom: (() -> Unit)? = null,
    onResetCamera: () -> Unit
) {
    var usePhotoTurntableMode by rememberSaveable { mutableStateOf(false) }
    var resetSignal by remember { mutableIntStateOf(0) }
    val perfStatsState = remember { mutableStateOf(RendererPerfStats()) }
    val assetTelemetryState = remember { mutableStateOf(GltfAssetTelemetry()) }

    val sizeModifier = when {
        height != null -> modifier
            .fillMaxWidth()
            .height(height)
        viewportAspectRatio != null && viewportAspectRatio > 0f -> modifier
            .fillMaxWidth()
            .aspectRatio(viewportAspectRatio, matchHeightConstraintsFirst = true)
        else -> modifier.fillMaxSize()
    }

    Surface(
        modifier = sizeModifier
            .testTag("vehicle_hero_viewport"),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianCanvas,
        border = BorderStroke(
            width = 1.dp,
            color = if (operatingMode == OperatingMode.DEMO_SIMULATED) {
                StatusDemo.copy(alpha = 0.65f)
            } else {
                HairlineBorder
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
        ) {
            if (!usePhotoTurntableMode) {
                // DEFAULT: Filament PBR glTF 2.0 Digital Twin Engine with LOD transitions & texture streaming
                FilamentVehicleSurface(
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    lodTier = lodTier,
                    resetSignal = resetSignal,
                    externalGlbBytes = externalGlbPayload,
                    sharedRenderer = sharedRenderer,
                    onPerfStatsUpdated = { stats -> perfStatsState.value = stats },
                    onAssetTelemetryUpdated = { tel -> assetTelemetryState.value = tel },
                    onDoubleTapReset = onResetCamera,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CoolrayPhotorealStudioStage(
                    proxyState = proxyState,
                    selectedCamera = selectedCamera,
                    allowAutoOrbit = proxyState.autoOrbit,
                    fitInsideContainer = true,
                    carVerticalOffsetFraction = -0.02f,
                    resetSignal = resetSignal,
                    onDoubleTapReset = onResetCamera,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Subtle vignette frame so overlays remain crisp without obstructing the car
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianCanvas.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Transparent,
                                ObsidianCanvas.copy(alpha = 0.62f)
                            )
                        )
                    )
            )

            // Top HUD bar: shared full-width Row prevents pill collisions on compact viewports
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.weight(1f, fill = false),
                    variant = if (operatingMode == OperatingMode.DEMO_SIMULATED) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = CircleShape,
                    accentGlowColor = if (operatingMode == OperatingMode.DEMO_SIMULATED) StatusDemo else MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = null,
                            tint = if (operatingMode == OperatingMode.DEMO_SIMULATED) StatusDemo else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        val assetLabel = when {
                            operatingMode == OperatingMode.DEMO_SIMULATED -> "DEMO SIMULATED • FILAMENT 3D"
                            importedGlbName != null -> "FILAMENT • $importedGlbName"
                            usePhotoTurntableMode -> "2026 COOLRAY • PHOTO REF"
                            else -> "FILAMENT PBR • ${proxyState.accentPreset.label}"
                        }
                        Text(
                            text = assetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (operatingMode == OperatingMode.DEMO_SIMULATED) StatusDemo else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.01f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!usePhotoTurntableMode) {
                        ViewportPerfTelemetryPill(
                            perfStatsState = perfStatsState,
                            assetTelemetryState = assetTelemetryState
                        )
                    }

                    LiquidGlassSurface(
                        onClick = { usePhotoTurntableMode = !usePhotoTurntableMode },
                        variant = LiquidGlassVariant.FLOATING_CAPSULE,
                        shape = CircleShape,
                        modifier = Modifier.testTag("viewport_toggle_gl_mode")
                    ) {
                        Text(
                            text = if (usePhotoTurntableMode) "FILAMENT 3D" else "PHOTO REF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }

                    LiquidGlassSurface(
                        variant = LiquidGlassVariant.FLOATING_CAPSULE,
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = {
                                resetSignal += 1
                                onResetCamera()
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("viewport_reset_camera_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = stringResource(R.string.cd_reset_camera),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Bottom floating glass stage strip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSignatureInBar) {
                    ShowroomCreatorSignature()
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    color = if (importedGlbName != null) StatusVerified else MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = importedGlbSummary ?: "2026 COOLRAY BATTLE • FILAMENT glTF 2.0 • DRAG 360° • PINCH ZOOM",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (trailingBottomAction != null) {
                        trailingBottomAction()
                    }
                    if (onOpenShowroom != null) {
                        LiquidGlassSurface(
                            onClick = onOpenShowroom,
                            variant = LiquidGlassVariant.AGENTIC_GLOW,
                            shape = RoundedCornerShape(12.dp),
                            accentGlowColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("home_launch_showroom_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = "Open 3D Showroom",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "SHOWROOM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = selectedCamera.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewportPerfTelemetryPill(
    perfStatsState: State<RendererPerfStats>,
    assetTelemetryState: State<GltfAssetTelemetry>
) {
    val perfStats = perfStatsState.value
    val assetTelemetry = assetTelemetryState.value
    val thermalTint = when (perfStats.thermalLoad) {
        ThermalLoad.NOMINAL -> StatusVerified
        ThermalLoad.LIGHT, ThermalLoad.MODERATE -> StatusDemo
        ThermalLoad.SEVERE -> StatusFault
    }
    LiquidGlassSurface(
        variant = LiquidGlassVariant.FLOATING_CAPSULE,
        shape = CircleShape,
        accentGlowColor = thermalTint,
        modifier = Modifier.testTag("viewport_perf_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = thermalTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${perfStats.fps} FPS • ${perfStats.qualitySummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
