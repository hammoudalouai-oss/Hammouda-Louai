package com.hammoudalouai.coolraybattle.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Optical depth specification for a single elevation layer in the COOLRAY BATTLE
 * Liquid Glass Compose design system.
 */
@Immutable
data class LiquidGlassLayerStyle(
    val fillTopAlpha: Float,
    val fillBottomAlpha: Float,
    val backdropBlurRadius: Dp,
    val shadowElevation: Dp,
    val innerGlowWidth: Dp,
    val innerGlowAlpha: Float,
    val topSpecularAlpha: Float,
    val causticAlpha: Float,
    val borderWidth: Dp = 1.dp
)

/**
 * Centralized Liquid Glass theme tokens governing semi-transparent surface opacity,
 * backdrop blur radius, subtle inner glows, and multi-tier layered depth across all
 * surface components in the Compose design system.
 */
@Immutable
data class LiquidGlassTokens(
    val frostedPanel: LiquidGlassLayerStyle = LiquidGlassLayerStyle(
        fillTopAlpha = 0.54f,
        fillBottomAlpha = 0.72f,
        backdropBlurRadius = 14.dp,
        shadowElevation = 6.dp,
        innerGlowWidth = 1.6.dp,
        innerGlowAlpha = 0.22f,
        topSpecularAlpha = 0.14f,
        causticAlpha = 0.10f
    ),
    val refractiveTile: LiquidGlassLayerStyle = LiquidGlassLayerStyle(
        fillTopAlpha = 0.58f,
        fillBottomAlpha = 0.76f,
        backdropBlurRadius = 16.dp,
        shadowElevation = 8.dp,
        innerGlowWidth = 1.8.dp,
        innerGlowAlpha = 0.26f,
        topSpecularAlpha = 0.17f,
        causticAlpha = 0.12f
    ),
    val floatingCapsule: LiquidGlassLayerStyle = LiquidGlassLayerStyle(
        fillTopAlpha = 0.62f,
        fillBottomAlpha = 0.80f,
        backdropBlurRadius = 20.dp,
        shadowElevation = 14.dp,
        innerGlowWidth = 2.0.dp,
        innerGlowAlpha = 0.30f,
        topSpecularAlpha = 0.18f,
        causticAlpha = 0.14f
    ),
    val agenticGlow: LiquidGlassLayerStyle = LiquidGlassLayerStyle(
        fillTopAlpha = 0.28f,
        fillBottomAlpha = 0.78f,
        backdropBlurRadius = 22.dp,
        shadowElevation = 16.dp,
        innerGlowWidth = 2.4.dp,
        innerGlowAlpha = 0.42f,
        topSpecularAlpha = 0.22f,
        causticAlpha = 0.22f
    ),
    val modalOverlay: LiquidGlassLayerStyle = LiquidGlassLayerStyle(
        fillTopAlpha = 0.68f,
        fillBottomAlpha = 0.86f,
        backdropBlurRadius = 26.dp,
        shadowElevation = 22.dp,
        innerGlowWidth = 2.4.dp,
        innerGlowAlpha = 0.34f,
        topSpecularAlpha = 0.18f,
        causticAlpha = 0.14f
    ),
    val modalBackdropBlurRadius: Dp = 14.dp,
    val ambientShadowColor: Color = LiquidGlassAmbientShadow,
    val scrimColor: Color = LiquidGlassScrim
)

/**
 * Material 3 shape scale tuned for flagship automotive hardware bezels,
 * frosted cockpit widgets, and tactile touch controls.
 */
val CoolrayShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Extended automotive geometry tokens propagated via [LocalBattleShapes]
 * and accessible from any Composable via `MaterialTheme.battleShapes`.
 */
@Immutable
data class BattleShapeTokens(
    val dockSquircle: Shape = RoundedCornerShape(13.dp),
    val controlTile: Shape = RoundedCornerShape(12.dp),
    val cockpitPanel: Shape = RoundedCornerShape(22.dp),
    val frostedWidget: Shape = RoundedCornerShape(22.dp),
    val heroStage: Shape = RoundedCornerShape(24.dp),
    val statusPill: Shape = CircleShape
)

val LocalBattleAccentPreset = staticCompositionLocalOf { BattleAccentPreset.BATTLE }
val LocalBattleColors = staticCompositionLocalOf { BattleColorTokens() }
val LocalBattleShapes = staticCompositionLocalOf { BattleShapeTokens() }
val LocalLiquidGlassTokens = staticCompositionLocalOf { LiquidGlassTokens() }

/**
 * Accessor allowing any Composable inside [CoolrayBattleTheme] to inherit Obsidian (#0A0A0A),
 * Graphite (#1F1F1F), Battle Crimson (#B22222), and semantic truth tokens via `MaterialTheme.battleColors`.
 */
val MaterialTheme.battleColors: BattleColorTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalBattleColors.current

/**
 * Accessor allowing any Composable inside [CoolrayBattleTheme] to inherit standardized automotive
 * squircle, frosted widget, and cockpit panel shapes via `MaterialTheme.battleShapes`.
 */
val MaterialTheme.battleShapes: BattleShapeTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalBattleShapes.current

/**
 * Accessor allowing any Composable inside [CoolrayBattleTheme] to inherit centralized Liquid Glass
 * backdrop blur radii, semi-transparent alphas, inner glows, and layered elevation depth via
 * `MaterialTheme.liquidGlass`.
 */
val MaterialTheme.liquidGlass: LiquidGlassTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalLiquidGlassTokens.current

/**
 * Builds the Material 3 dark [ColorScheme] anchored on the Obsidian (#0A0A0A),
 * Graphite (#1F1F1F), and Battle Crimson (#B22222) automotive design system.
 */
fun coolrayBattleColorScheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE
): ColorScheme = darkColorScheme(
    primary = accentPreset.accent,
    onPrimary = accentPreset.onAccent,
    primaryContainer = accentPreset.accentContainer,
    onPrimaryContainer = GlacierWhite,
    secondary = BrushedSilver,
    onSecondary = Obsidian,
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = GlacierWhite,
    tertiary = StatusDeviceInfo,
    onTertiary = Obsidian,
    tertiaryContainer = StatusDeviceInfoContainer,
    onTertiaryContainer = GlacierWhite,
    background = Obsidian,
    onBackground = GlacierWhite,
    surface = Graphite,
    onSurface = GlacierWhite,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = SlateTelemetry,
    surfaceContainerLowest = Obsidian,
    surfaceContainerLow = ObsidianLow,
    surfaceContainer = Graphite,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = GraphiteHighest,
    surfaceTint = accentPreset.accent,
    inverseSurface = GlacierWhite,
    inverseOnSurface = Obsidian,
    inversePrimary = BattleCrimsonBright,
    outline = GraphiteBorder,
    outlineVariant = GraphiteDivider,
    scrim = LiquidGlassScrim,
    error = StatusFault,
    onError = GlacierWhite,
    errorContainer = StatusFaultContainer,
    onErrorContainer = GlacierWhite
)

/**
 * Canonical default dark Material 3 ColorScheme for COOLRAY BATTLE.
 */
val CoolrayBattleDarkColorScheme: ColorScheme = coolrayBattleColorScheme(BattleAccentPreset.BATTLE)

/**
 * Root Jetpack Compose Material 3 theme for COOLRAY BATTLE.
 * Propagates Material 3 colorScheme, [CoolrayTypography], [CoolrayShapes], extended [BattleColorTokens],
 * extended [BattleShapeTokens], [LiquidGlassTokens], active [BattleAccentPreset], and accent-matched
 * text selection styling.
 */
@Composable
fun CoolrayBattleTheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(accentPreset) {
        if (accentPreset == BattleAccentPreset.BATTLE) {
            CoolrayBattleDarkColorScheme
        } else {
            coolrayBattleColorScheme(accentPreset)
        }
    }
    val battleColors = remember(accentPreset) { accentPreset.toBattleColorTokens() }
    val battleShapes = remember { BattleShapeTokens() }
    val liquidGlass = remember { LiquidGlassTokens() }
    val selectionColors = remember(accentPreset) {
        TextSelectionColors(
            handleColor = accentPreset.accent,
            backgroundColor = accentPreset.accent.copy(alpha = 0.28f)
        )
    }

    CompositionLocalProvider(
        LocalBattleAccentPreset provides accentPreset,
        LocalBattleColors provides battleColors,
        LocalBattleShapes provides battleShapes,
        LocalLiquidGlassTokens provides liquidGlass,
        LocalTextSelectionColors provides selectionColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CoolrayTypography,
            shapes = CoolrayShapes,
            content = content
        )
    }
}

/**
 * Standardized application-wide Material 3 theme entry point applying the canonical
 * Obsidian (#0A0A0A), Graphite (#1F1F1F), Battle Crimson (#B22222), and Liquid Glass design tokens.
 */
@Composable
fun AppTheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    content: @Composable () -> Unit
) {
    CoolrayBattleTheme(
        accentPreset = accentPreset,
        content = content
    )
}
