package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.hammoudalouai.coolraybattle.ui.theme.AnimationIntensity
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.GlassUsageLevel
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassLayerStyle
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassTokens
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.battleShapes
import com.hammoudalouai.coolraybattle.ui.theme.liquidGlass
import com.hammoudalouai.coolraybattle.ui.theme.uiCustomization

/**
 * Optical density and depth variants for the COOLRAY BATTLE Liquid Glass design system.
 */
enum class LiquidGlassVariant {
    /** Standard translucent frosted panel for cards and widgets. */
    FROSTED_PANEL,
    /** Deep smoked floating capsule for docks, status ribbons, and pills. */
    FLOATING_CAPSULE,
    /** Elevated refractive tile for interactive controls, chips, and pressed surfaces. */
    REFRACTIVE_TILE,
    /** Agentic luminous glass with prismatic cyan/accent specular inner & edge glow. */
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
 * Smoothly dims underlying cockpit content whenever a modal Liquid Glass sheet or reveal
 * is open, using a zero-FBO GPU scrim pass so live EGL 3D TextureView/WebView surfaces never hit
 * HWUI RenderEffect `EglManager::fenceWait` stalls.
 */
fun Modifier.liquidBackdropBlur(
    blurred: Boolean,
    radius: Dp = 14.dp
): Modifier = composed {
    val customization = MaterialTheme.uiCustomization
    val scrimBase = MaterialTheme.liquidGlass.scrimColor
    val targetAlpha = if (blurred) (radius.value / 28f).coerceIn(0.32f, 0.68f) else 0f
    val duration = customization.motionDuration(200)
    val scrimAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = duration),
        label = "liquid_backdrop_frost"
    )
    if (scrimAlpha > 0.01f) {
        this.drawWithContent {
            drawContent()
            drawRect(color = scrimBase.copy(alpha = scrimAlpha))
        }
    } else {
        this
    }
}

/**
 * Sculpted Liquid Glass surface primitive governed live by `MaterialTheme.uiCustomization`,
 * `MaterialTheme.liquidGlass`, and `MaterialTheme.battleColors`.
 *
 * Renders all four optical layers in a single GPU-cached pass (zero offscreen RenderEffect FBO
 * blur passes so 20+ floating overlays composite at 60 FPS cleanly over live Filament/WebGL2 3D
 * surfaces without HWUI fence stalls), while adapting in real time to:
 * - Solid vs Minimal vs Balanced vs Full Glass usage levels
 * - User transparency, intensity, specular reflection, edge highlight & glass tint sliders
 * - Dark cockpit themes, AMOLED Stealth, Liquid Glass quartz, and Minimal Daylight light mode
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    variant: LiquidGlassVariant = LiquidGlassVariant.FROSTED_PANEL,
    shape: Shape = MaterialTheme.battleShapes.cockpitPanel,
    accentGlowColor: Color? = null,
    containerTintOverride: Color? = null,
    borderWidth: Dp? = null,
    elevationOverride: Dp? = null,
    enableBackdropBlur: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val battleColors = MaterialTheme.battleColors
    val glassTokens = MaterialTheme.liquidGlass
    val customization = MaterialTheme.uiCustomization
    val glassCfg = customization.glass
    val isLight = customization.visualTheme.isLightTheme
    val isSolid = glassCfg.usageLevel == GlassUsageLevel.SOLID
    val style = glassTokens.styleFor(variant)
    val primary = accentGlowColor ?: MaterialTheme.colorScheme.primary
    val effectiveBorderWidth = borderWidth ?: style.borderWidth
    val effectiveElevation = elevationOverride ?: style.shadowElevation
    val applyOuterShadow = effectiveElevation >= 6.dp && variant != LiquidGlassVariant.REFRACTIVE_TILE

    val customGlassBase = remember(glassCfg.tintHex, battleColors.graphite, battleColors.liquidGlassCore) {
        glassCfg.tintHex?.let { Color(it) } ?: battleColors.liquidGlassCore.copy(alpha = 1f)
    }

    val fillTop = containerTintOverride ?: if (isSolid) {
        when (variant) {
            LiquidGlassVariant.FROSTED_PANEL -> battleColors.graphite
            LiquidGlassVariant.FLOATING_CAPSULE -> battleColors.graphiteElevated
            LiquidGlassVariant.REFRACTIVE_TILE -> battleColors.graphiteElevated
            LiquidGlassVariant.AGENTIC_GLOW -> battleColors.graphiteElevated
            LiquidGlassVariant.MODAL_OVERLAY -> battleColors.graphite
        }
    } else {
        when (variant) {
            LiquidGlassVariant.FROSTED_PANEL -> customGlassBase.copy(alpha = style.fillTopAlpha)
            LiquidGlassVariant.FLOATING_CAPSULE -> battleColors.obsidianLow.copy(alpha = (style.fillTopAlpha + 0.06f).coerceIn(0.36f, 0.94f))
            LiquidGlassVariant.REFRACTIVE_TILE -> battleColors.graphiteElevated.copy(alpha = (style.fillTopAlpha - 0.04f).coerceIn(0.32f, 0.90f))
            LiquidGlassVariant.AGENTIC_GLOW -> primary.copy(alpha = if (isLight) 0.16f else (0.14f + glassCfg.glassIntensity * 0.10f).coerceIn(0.10f, 0.28f))
            LiquidGlassVariant.MODAL_OVERLAY -> battleColors.obsidianLow.copy(alpha = (style.fillTopAlpha + 0.14f).coerceIn(0.72f, 0.96f))
        }
    }

    val fillBottom = containerTintOverride?.copy(alpha = (containerTintOverride.alpha * 0.92f).coerceIn(0.45f, 0.98f)) ?: if (isSolid) {
        when (variant) {
            LiquidGlassVariant.FROSTED_PANEL -> battleColors.graphite
            LiquidGlassVariant.FLOATING_CAPSULE -> battleColors.graphite
            LiquidGlassVariant.REFRACTIVE_TILE -> battleColors.graphite
            LiquidGlassVariant.AGENTIC_GLOW -> battleColors.graphite
            LiquidGlassVariant.MODAL_OVERLAY -> battleColors.obsidianLow
        }
    } else {
        when (variant) {
            LiquidGlassVariant.FROSTED_PANEL -> battleColors.obsidianLow.copy(alpha = style.fillBottomAlpha)
            LiquidGlassVariant.FLOATING_CAPSULE -> battleColors.obsidian.copy(alpha = (style.fillBottomAlpha + 0.04f).coerceIn(0.50f, 0.96f))
            LiquidGlassVariant.REFRACTIVE_TILE -> customGlassBase.copy(alpha = style.fillBottomAlpha)
            LiquidGlassVariant.AGENTIC_GLOW -> battleColors.obsidianLow.copy(alpha = style.fillBottomAlpha)
            LiquidGlassVariant.MODAL_OVERLAY -> battleColors.obsidian.copy(alpha = (style.fillBottomAlpha + 0.08f).coerceIn(0.82f, 0.98f))
        }
    }

    val edgeStrength = glassCfg.edgeHighlight.coerceIn(0f, 1f)
    val rimLight = if (isLight) Color.White else Color.White
    val rimMuted = if (isLight) battleColors.hairlineBorder else Color.White.copy(alpha = 0.08f)

    val specularBorder = remember(variant, primary, accentGlowColor, isSolid, isLight, edgeStrength, battleColors.hairlineBorder) {
        if (isSolid) {
            Brush.linearGradient(
                colors = listOf(
                    if (variant == LiquidGlassVariant.AGENTIC_GLOW || accentGlowColor != null) primary.copy(alpha = 0.72f) else battleColors.hairlineBorder,
                    battleColors.hairlineBorder
                )
            )
        } else {
            val topAlpha = (if (isLight) 0.85f else (0.14f + edgeStrength * 0.34f)).coerceIn(0.10f, 0.90f)
            val midAlpha = (if (isLight) 0.42f else (0.05f + edgeStrength * 0.14f)).coerceIn(0.04f, 0.55f)
            when (variant) {
                LiquidGlassVariant.AGENTIC_GLOW -> Brush.linearGradient(
                    colors = listOf(
                        rimLight.copy(alpha = (topAlpha + 0.12f).coerceAtMost(0.95f)),
                        primary.copy(alpha = (0.45f + edgeStrength * 0.35f).coerceAtMost(0.85f)),
                        if (isLight) battleColors.hairlineBorder else rimLight.copy(alpha = midAlpha)
                    )
                )
                LiquidGlassVariant.FLOATING_CAPSULE,
                LiquidGlassVariant.MODAL_OVERLAY -> Brush.linearGradient(
                    colors = listOf(
                        rimLight.copy(alpha = topAlpha),
                        if (isLight) battleColors.hairlineBorder.copy(alpha = 0.75f) else rimLight.copy(alpha = midAlpha),
                        if (accentGlowColor != null) primary.copy(alpha = 0.42f) else rimMuted
                    )
                )
                else -> Brush.linearGradient(
                    colors = listOf(
                        rimLight.copy(alpha = topAlpha * 0.85f),
                        if (isLight) battleColors.hairlineBorder.copy(alpha = 0.65f) else rimLight.copy(alpha = midAlpha * 0.85f),
                        if (accentGlowColor != null) primary.copy(alpha = 0.34f) else rimMuted
                    )
                )
            }
        }
    }

    val layeredModifier = if (applyOuterShadow) {
        modifier.shadow(
            elevation = effectiveElevation.coerceAtMost(12.dp),
            shape = shape,
            ambientColor = glassTokens.ambientShadowColor,
            spotColor = if (isLight) Color(0x240F172A) else Color.Black.copy(alpha = 0.48f),
            clip = false
        )
    } else {
        modifier
    }

    val diffusionFactor = if (enableBackdropBlur && !isSolid && style.backdropBlurRadius > 0.dp) {
        (0.75f + (style.backdropBlurRadius.value / 44f)).coerceIn(0.75f, 1.35f)
    } else {
        0.75f
    }

    val surfaceBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .clip(shape)
                .drawWithCache {
                    val bodyBrush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
                    if (isSolid) {
                        onDrawBehind {
                            drawRect(brush = bodyBrush)
                        }
                    } else {
                        val causticBrush = Brush.radialGradient(
                            colors = listOf(
                                if (variant == LiquidGlassVariant.AGENTIC_GLOW || accentGlowColor != null) {
                                    primary.copy(alpha = (style.causticAlpha * 0.85f).coerceAtMost(0.24f))
                                } else {
                                    battleColors.liquidAgenticCyan.copy(alpha = (style.causticAlpha * 0.32f).coerceAtMost(0.10f))
                                },
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.86f, size.height * 0.90f),
                            radius = size.maxDimension.coerceAtLeast(1f) * 0.75f * diffusionFactor
                        )
                        val sheenColor = if (isLight) Color.White else Color.White
                        val sheenBrush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to sheenColor.copy(alpha = (style.topSpecularAlpha * (if (isLight) 1.35f else 0.72f)).coerceAtMost(0.45f)),
                                0.22f to sheenColor.copy(alpha = (style.topSpecularAlpha * 0.18f).coerceAtMost(0.10f)),
                                0.52f to Color.Transparent
                            )
                        )
                        val innerGlowOutline = shape.createOutline(size, layoutDirection, this)
                        val innerGlowStrokePx = (style.innerGlowWidth.toPx() * 0.85f).coerceAtLeast(1f)
                        val innerGlowBrush = Brush.verticalGradient(
                            colors = listOf(
                                sheenColor.copy(alpha = (style.innerGlowAlpha * (if (isLight) 1.15f else 0.52f)).coerceAtMost(0.38f)),
                                Color.Transparent,
                                if (variant == LiquidGlassVariant.AGENTIC_GLOW) {
                                    primary.copy(alpha = 0.20f)
                                } else {
                                    sheenColor.copy(alpha = (style.innerGlowAlpha * 0.16f).coerceAtMost(0.10f))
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
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(effectiveBorderWidth, specularBorder),
            content = surfaceBody
        )
    } else {
        Surface(
            modifier = layeredModifier,
            shape = shape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(effectiveBorderWidth, specularBorder),
            content = surfaceBody
        )
    }
}

/**
 * Luminous multi-layered Agentic Glass Orb symbolizing active AI intelligence across the cockpit.
 * Supports subtle breathing pulse respecting `AnimationIntensity` & `reducedMotion`.
 */
@Composable
fun AgenticPulseOrb(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    active: Boolean = true,
    animated: Boolean = false
) {
    val colors = MaterialTheme.battleColors
    val primary = MaterialTheme.colorScheme.primary
    val customization = MaterialTheme.uiCustomization
    val shouldAnimate = animated && active && !customization.reducedMotion && customization.animationIntensity != AnimationIntensity.REDUCED

    val pulseScale = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "agentic_orb_pulse")
        val duration = customization.motionDuration(1600).coerceAtLeast(800)
        val animatedScale by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_scale"
        )
        animatedScale
    } else {
        1.0f
    }

    val haloColor = (if (active) colors.liquidAgenticCyan else colors.textTelemetry).copy(alpha = 0.58f * pulseScale)
    val primaryHaloColor = primary.copy(alpha = 0.36f * pulseScale)
    val specularDotColor = Color.White.copy(alpha = 0.90f)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .drawWithCache {
                val r = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val haloBrush = Brush.radialGradient(
                    colors = listOf(haloColor, primaryHaloColor, Color.Transparent),
                    center = center,
                    radius = r.coerceAtLeast(1f)
                )
                val coreBrush = Brush.linearGradient(
                    colors = listOf(colors.liquidAgenticCyan, colors.liquidAgenticIndigo, primary),
                    start = Offset(center.x - r * 0.6f, center.y - r * 0.6f),
                    end = Offset(center.x + r * 0.6f, center.y + r * 0.6f)
                )
                val dotCenter = Offset(center.x - r * 0.22f, center.y - r * 0.22f)
                onDrawBehind {
                    drawCircle(brush = haloBrush, radius = r, center = center)
                    drawCircle(brush = coreBrush, radius = r * 0.62f * pulseScale, center = center)
                    drawCircle(color = specularDotColor, radius = r * 0.22f, center = dotCenter)
                }
            }
    )
}

/**
 * Atmospheric Liquid Glass backdrop adapting dynamically to the active [BattleVisualTheme]
 * and user glass intensity (pitch-black for AMOLED Stealth, bright airy caustics for Minimal
 * Daylight, deep sapphire refraction for Liquid Glass, and Obsidian Graphite for Blackline).
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val battleColors = MaterialTheme.battleColors
    val customization = MaterialTheme.uiCustomization
    val vt = customization.visualTheme
    val isAmoled = vt == BattleVisualTheme.AMOLED_STEALTH
    val isLight = vt.isLightTheme
    val glassBoost = if (customization.glass.usageLevel == GlassUsageLevel.SOLID) {
        0.15f
    } else {
        (0.45f + customization.glass.glassIntensity * 0.75f).coerceIn(0.35f, 1.25f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawWithCache {
                if (isAmoled) {
                    onDrawBehind { }
                } else {
                    val primaryBloomAlpha = (if (isLight) 0.10f else 0.16f) * glassBoost
                    val secondaryBloomAlpha = (if (isLight) 0.12f else 0.11f) * glassBoost
                    val primaryBloom = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = primaryBloomAlpha.coerceAtMost(0.26f)),
                            primary.copy(alpha = (primaryBloomAlpha * 0.28f).coerceAtMost(0.08f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.84f, size.height * 0.14f),
                        radius = size.maxDimension * 0.62f
                    )
                    val glacialBloom = Brush.radialGradient(
                        colors = listOf(
                            battleColors.liquidAgenticCyan.copy(alpha = secondaryBloomAlpha.coerceAtMost(0.22f)),
                            battleColors.liquidAgenticIndigo.copy(alpha = (secondaryBloomAlpha * 0.45f).coerceAtMost(0.10f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.84f),
                        radius = size.maxDimension * 0.58f
                    )
                    val centerDepth = Brush.radialGradient(
                        colors = listOf(
                            if (isLight) Color.White.copy(alpha = 0.55f) else battleColors.graphite.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = size.maxDimension * 0.66f
                    )
                    onDrawBehind {
                        drawRect(brush = centerDepth)
                        drawRect(brush = primaryBloom)
                        drawRect(brush = glacialBloom)
                    }
                }
            },
        content = content
    )
}
