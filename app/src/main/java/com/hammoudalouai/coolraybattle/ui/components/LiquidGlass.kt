package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassLayerStyle
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassTokens
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.liquidGlass

/**
 * Optical density and depth variants for the COOLRAY BATTLE Liquid Glass design system.
 */
enum class LiquidGlassVariant {
    /** Standard translucent smoked-graphite panel for cards and widgets. */
    FROSTED_PANEL,
    /** Deep smoked-obsidian floating capsule for docks, status ribbons, and pills. */
    FLOATING_CAPSULE,
    /** Elevated refractive tile for interactive controls, chips, and pressed surfaces. */
    REFRACTIVE_TILE,
    /** Agentic luminous glass with prismatic cyan/crimson specular inner & edge glow. */
    AGENTIC_GLOW,
    /** Deep layered modal overlay glass for bottom sheets and overlay dialogs. */
    MODAL_OVERLAY
}

fun LiquidGlassTokens.styleFor(variant: LiquidGlassVariant): LiquidGlassLayerStyle = when (variant) {
    LiquidGlassVariant.FROSTED_PANEL -> frostedPanel
    LiquidGlassVariant.FLOATING_CAPSULE -> floatingCapsule
    LiquidGlassVariant.REFRACTIVE_TILE -> refractiveTile
    LiquidGlassVariant.AGENTIC_GLOW -> agenticGlow
    LiquidGlassVariant.MODAL_OVERLAY -> modalOverlay
}

/**
 * Smoothly dims and frosts underlying cockpit content whenever a modal Liquid Glass sheet or reveal
 * is open, using a zero-FBO GPU scrim pass so live EGL 3D TextureView/WebView surfaces never hit
 * HWUI RenderEffect `EglManager::fenceWait` stalls.
 */
fun Modifier.liquidBackdropBlur(
    blurred: Boolean,
    radius: Dp = 14.dp
): Modifier = composed {
    val targetAlpha = if (blurred) (radius.value / 28f).coerceIn(0.32f, 0.68f) else 0f
    val scrimAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 200),
        label = "liquid_backdrop_frost"
    )
    if (scrimAlpha > 0.01f) {
        this.drawWithContent {
            drawContent()
            drawRect(color = Obsidian.copy(alpha = scrimAlpha))
        }
    } else {
        this
    }
}

/**
 * Sculpted Liquid Glass surface primitive governed by `MaterialTheme.liquidGlass` and
 * `MaterialTheme.battleColors`, rendering all four optical layers in a single GPU-cached pass
 * (zero offscreen RenderEffect FBO blur passes so 20+ floating overlays composite at 60 FPS
 * cleanly over live Filament/WebGL2 3D surfaces without HWUI fence stalls):
 * 1. **Layered Depth Shadow**: Applied selectively on top-level floating panels, capsules, and modals.
 * 2. **Translucent Frosted Optical Field**: Multi-stop smoked-graphite depth gradient + diffused mist
 *    + accent caustic bloom scaled by `style.backdropBlurRadius`.
 * 3. **Subtle Inner Glow & Specular Sheen**: Shape-accurate inset contour inner glow (`drawOutline`
 *    stroke) and curved top-edge liquid reflection cached via `drawWithCache`.
 * 4. **Crisp Prismatic Rim Border**: Diagonal specular outer hairline border with Material 3 ripple feedback.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    variant: LiquidGlassVariant = LiquidGlassVariant.FROSTED_PANEL,
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlowColor: Color? = null,
    borderWidth: Dp? = null,
    elevationOverride: Dp? = null,
    enableBackdropBlur: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val battleColors = MaterialTheme.battleColors
    val glassTokens = MaterialTheme.liquidGlass
    val style = glassTokens.styleFor(variant)
    val primary = accentGlowColor ?: MaterialTheme.colorScheme.primary
    val effectiveBorderWidth = borderWidth ?: style.borderWidth
    val effectiveElevation = elevationOverride ?: style.shadowElevation
    val applyOuterShadow = effectiveElevation >= 8.dp && variant != LiquidGlassVariant.REFRACTIVE_TILE

    val fillTop = when (variant) {
        LiquidGlassVariant.FROSTED_PANEL -> Color(0xBA1A1D22)
        LiquidGlassVariant.FLOATING_CAPSULE -> Color(0xB814171B)
        LiquidGlassVariant.REFRACTIVE_TILE -> Color(0x99262A31)
        LiquidGlassVariant.AGENTIC_GLOW -> Color(0xC620191C)
        LiquidGlassVariant.MODAL_OVERLAY -> Color(0xE014161A)
    }
    val fillBottom = when (variant) {
        LiquidGlassVariant.FROSTED_PANEL -> Color(0xC4101216)
        LiquidGlassVariant.FLOATING_CAPSULE -> Color(0xC80D0F12)
        LiquidGlassVariant.REFRACTIVE_TILE -> Color(0xA6191C21)
        LiquidGlassVariant.AGENTIC_GLOW -> Color(0xCC131114)
        LiquidGlassVariant.MODAL_OVERLAY -> Color(0xEC0C0D10)
    }

    val specularBorder = when (variant) {
        LiquidGlassVariant.AGENTIC_GLOW -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                primary.copy(alpha = 0.58f),
                Color.White.copy(alpha = 0.12f)
            )
        )
        LiquidGlassVariant.FLOATING_CAPSULE,
        LiquidGlassVariant.MODAL_OVERLAY -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.08f),
                if (accentGlowColor != null) primary.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.05f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.06f),
                if (accentGlowColor != null) primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.04f)
            )
        )
    }

    val layeredModifier = if (applyOuterShadow) {
        modifier.shadow(
            elevation = effectiveElevation.coerceAtMost(10.dp),
            shape = shape,
            ambientColor = glassTokens.ambientShadowColor,
            spotColor = Color.Black.copy(alpha = 0.45f),
            clip = false
        )
    } else {
        modifier
    }

    val diffusionFactor = if (enableBackdropBlur && style.backdropBlurRadius > 0.dp) {
        (0.75f + (style.backdropBlurRadius.value / 48f)).coerceIn(0.75f, 1.25f)
    } else {
        0.75f
    }

    val surfaceBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .clip(shape)
                .drawWithCache {
                    val bodyBrush = Brush.verticalGradient(
                        colors = listOf(fillTop, fillBottom)
                    )
                    val causticBrush = Brush.radialGradient(
                        colors = listOf(
                            if (variant == LiquidGlassVariant.AGENTIC_GLOW || accentGlowColor != null) {
                                primary.copy(alpha = (style.causticAlpha * 0.75f).coerceAtMost(0.18f))
                            } else {
                                Color.White.copy(alpha = 0.03f)
                            },
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.90f),
                        radius = size.maxDimension.coerceAtLeast(1f) * 0.72f * diffusionFactor
                    )
                    val sheenBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = (style.topSpecularAlpha * 0.52f).coerceAtMost(0.11f)),
                            0.24f to Color.White.copy(alpha = 0.025f),
                            0.50f to Color.Transparent
                        )
                    )
                    val innerGlowOutline = shape.createOutline(size, layoutDirection, this)
                    val innerGlowStrokePx = (style.innerGlowWidth.toPx() * 0.85f).coerceAtLeast(1f)
                    val innerGlowBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (style.innerGlowAlpha * 0.42f).coerceAtMost(0.14f)),
                            Color.Transparent,
                            if (variant == LiquidGlassVariant.AGENTIC_GLOW) {
                                primary.copy(alpha = 0.16f)
                            } else {
                                Color.White.copy(alpha = 0.04f)
                            }
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = bodyBrush)
                        drawRect(brush = causticBrush)
                        drawRect(brush = sheenBrush)
                        drawOutline(
                            outline = innerGlowOutline,
                            brush = innerGlowBrush,
                            style = Stroke(width = innerGlowStrokePx * 2f)
                        )
                    }
                },
            content = content
        )
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = layeredModifier,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(effectiveBorderWidth, specularBorder),
            content = surfaceBody
        )
    } else {
        Surface(
            modifier = layeredModifier,
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(effectiveBorderWidth, specularBorder),
            content = surfaceBody
        )
    }
}

/**
 * Luminous multi-layered Agentic Glass Orb symbolizing active AI intelligence across the cockpit.
 * Uses cached optical radial gradients with zero per-frame recomposition overhead.
 */
@Composable
fun AgenticPulseOrb(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    active: Boolean = true
) {
    val colors = MaterialTheme.battleColors
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer iridescent glass halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (active) colors.liquidAgenticCyan else colors.textTelemetry).copy(alpha = 0.58f),
                        primary.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )

            // Inner prismatic liquid core
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        colors.liquidAgenticCyan,
                        colors.liquidAgenticIndigo,
                        primary
                    ),
                    start = Offset(center.x - r * 0.6f, center.y - r * 0.6f),
                    end = Offset(center.x + r * 0.6f, center.y + r * 0.6f)
                ),
                radius = r * 0.62f,
                center = center
            )

            // Top-left crystal specular highlight dot
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = r * 0.22f,
                center = Offset(center.x - r * 0.22f, center.y - r * 0.22f)
            )
        }
    }
}

/**
 * Atmospheric Obsidian (#0A0A0A) Agentic Liquid Glass backdrop with whisper-soft
 * Battle Crimson and cool glacial optical light caustics drawn once into GPU cache.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val battleColors = MaterialTheme.battleColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawWithCache {
                val crimsonBloom = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.18f),
                        primary.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.84f, size.height * 0.14f),
                    radius = size.maxDimension * 0.60f
                )
                val glacialBloom = Brush.radialGradient(
                    colors = listOf(
                        battleColors.liquidAgenticCyan.copy(alpha = 0.10f),
                        battleColors.liquidAgenticIndigo.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.82f),
                    radius = size.maxDimension * 0.56f
                )
                val centerDepth = Brush.radialGradient(
                    colors = listOf(
                        battleColors.graphite.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.maxDimension * 0.65f
                )
                onDrawBehind {
                    drawRect(brush = centerDepth)
                    drawRect(brush = crimsonBloom)
                    drawRect(brush = glacialBloom)
                }
            },
        content = content
    )
}
