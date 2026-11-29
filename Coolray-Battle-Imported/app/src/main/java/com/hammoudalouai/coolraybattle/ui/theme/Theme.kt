package com.hammoudalouai.coolraybattle.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
val LocalBattleHapticsEnabled = staticCompositionLocalOf { true }
val LocalUiCustomization = staticCompositionLocalOf { UiCustomizationConfig() }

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
 * Accessor providing live UI customization settings (theme, Liquid Glass optics, corner radii,
 * density, font scale, navigation chrome style, and motion intensity).
 */
val MaterialTheme.uiCustomization: UiCustomizationConfig
    @Composable
    @ReadOnlyComposable
    get() = LocalUiCustomization.current

/**
 * Builds the Material 3 [ColorScheme] anchored on COOLRAY BATTLE automotive design tokens
 * with full support for both Dark cockpit themes and Minimal Daylight light studio mode.
 */
fun coolrayBattleColorScheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    customAccentOverride: Color? = null,
    customization: UiCustomizationConfig? = null
): ColorScheme {
    val visualTheme = customization?.visualTheme
    val activeAccent = customAccentOverride
        ?: customization?.effectiveAccentColor
        ?: accentPreset.accent
    val onActiveAccent = computeReadableOnColor(activeAccent)

    if (visualTheme != null && visualTheme.isLightTheme) {
        val bg = visualTheme.background
        val surf = visualTheme.surface
        val surfElev = visualTheme.surfaceElevated
        val surfHigh = visualTheme.surfaceHighest
        val inkPrimary = Color(0xFF0F172A)
        val inkSecondary = Color(0xFF475569)
        return lightColorScheme(
            primary = activeAccent,
            onPrimary = onActiveAccent,
            primaryContainer = activeAccent.copy(alpha = 0.14f),
            onPrimaryContainer = inkPrimary,
            secondary = visualTheme.secondaryAccent,
            onSecondary = computeReadableOnColor(visualTheme.secondaryAccent),
            secondaryContainer = surfHigh,
            onSecondaryContainer = inkPrimary,
            tertiary = Color(0xFF0284C7),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE0F2FE),
            onTertiaryContainer = Color(0xFF0C4A6E),
            background = bg,
            onBackground = inkPrimary,
            surface = surf,
            onSurface = inkPrimary,
            surfaceVariant = surfElev,
            onSurfaceVariant = inkSecondary,
            surfaceContainerLowest = surf,
            surfaceContainerLow = surfElev,
            surfaceContainer = surfElev,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = Color(0xFFDCE4EE),
            surfaceTint = activeAccent,
            inverseSurface = Color(0xFF14181F),
            inverseOnSurface = GlacierWhite,
            inversePrimary = activeAccent,
            outline = visualTheme.borderColor,
            outlineVariant = visualTheme.borderColor.copy(alpha = 0.55f),
            scrim = Color(0x660F172A),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF7F1D1D)
        )
    }

    val bg = visualTheme?.background ?: accentPreset.surfaceObsidian
    val surf = customization?.effectiveSurfaceColor ?: visualTheme?.surface ?: accentPreset.surfaceGraphite
    val surfElev = visualTheme?.surfaceElevated ?: accentPreset.surfaceElevated
    val surfHigh = visualTheme?.surfaceHighest ?: GraphiteHighest
    val border = visualTheme?.borderColor ?: accentPreset.borderColor
    val secondary = visualTheme?.secondaryAccent ?: BrushedSilver
    val activeContainer = if (customAccentOverride != null || visualTheme != null) {
        activeAccent.copy(alpha = 0.24f)
    } else {
        accentPreset.accentContainer
    }

    return darkColorScheme(
        primary = activeAccent,
        onPrimary = onActiveAccent,
        primaryContainer = activeContainer,
        onPrimaryContainer = GlacierWhite,
        secondary = secondary,
        onSecondary = bg,
        secondaryContainer = surfElev,
        onSecondaryContainer = GlacierWhite,
        tertiary = StatusDeviceInfo,
        onTertiary = bg,
        tertiaryContainer = StatusDeviceInfoContainer,
        onTertiaryContainer = GlacierWhite,
        background = bg,
        onBackground = GlacierWhite,
        surface = surf,
        onSurface = GlacierWhite,
        surfaceVariant = surfElev,
        onSurfaceVariant = SlateTelemetry,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surf,
        surfaceContainer = surf,
        surfaceContainerHigh = surfElev,
        surfaceContainerHighest = surfHigh,
        surfaceTint = activeAccent,
        inverseSurface = GlacierWhite,
        inverseOnSurface = bg,
        inversePrimary = activeAccent,
        outline = border,
        outlineVariant = border.copy(alpha = 0.6f),
        scrim = LiquidGlassScrim,
        error = StatusFault,
        onError = GlacierWhite,
        errorContainer = StatusFaultContainer,
        onErrorContainer = GlacierWhite
    )
}

/**
 * Builds extended [BattleColorTokens] synchronized with the active [UiCustomizationConfig]
 * so every screen, card, widget, and status indicator adapts seamlessly across Dark, Liquid Glass,
 * AMOLED Stealth, and Minimal Daylight themes.
 */
fun buildBattleColorTokens(
    accentPreset: BattleAccentPreset,
    customAccentOverride: Color?,
    customization: UiCustomizationConfig
): BattleColorTokens {
    val vt = customization.visualTheme
    val activeAccent = customAccentOverride ?: customization.effectiveAccentColor
    val onActive = computeReadableOnColor(activeAccent)
    val customGlassTint = customization.glass.tintHex?.let { Color(it) } ?: vt.glassTint

    return if (vt.isLightTheme) {
        BattleColorTokens(
            obsidian = vt.background,
            obsidianLow = vt.surfaceElevated,
            obsidianGlass = vt.surface.copy(alpha = 0.86f),
            graphite = vt.surface,
            graphiteElevated = vt.surfaceElevated,
            graphiteHighest = vt.surfaceHighest,
            graphiteGlass = vt.surface.copy(alpha = 0.82f),
            glassHairline = Color(0x2A0F172A),
            hairlineBorder = vt.borderColor,
            subtleDivider = vt.borderColor.copy(alpha = 0.60f),
            liquidGlassCore = customGlassTint.copy(alpha = 0.82f),
            liquidGlassDeep = vt.surfaceElevated.copy(alpha = 0.90f),
            liquidGlassElevated = vt.surface.copy(alpha = 0.92f),
            liquidSpecularBright = Color(0xCCFFFFFF),
            liquidSpecularMid = Color(0x66FFFFFF),
            liquidSpecularSubtle = Color(0x33FFFFFF),
            liquidGlassInnerGlow = Color(0x99FFFFFF),
            liquidGlassAmbientShadow = Color(0x2A0F172A),
            liquidGlassScrim = Color(0x660F172A),
            liquidAgenticCyan = vt.secondaryAccent,
            liquidAgenticIndigo = Color(0xFF64748B),
            activeAccent = activeAccent,
            activeAccentContainer = activeAccent.copy(alpha = 0.14f),
            onActiveAccent = onActive,
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF334155),
            textTelemetry = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            statusVerified = Color(0xFF15803D),
            statusVerifiedContainer = Color(0xFFDCFCE7),
            statusDemo = Color(0xFFB45309),
            statusDemoContainer = Color(0xFFFEF3C7),
            statusFault = Color(0xFFDC2626),
            statusFaultContainer = Color(0xFFFEE2E2),
            statusUnavailable = Color(0xFF64748B),
            statusUnavailableContainer = Color(0xFFE2E8F0),
            statusDeviceInfo = Color(0xFF0284C7),
            statusDeviceInfoContainer = Color(0xFFE0F2FE)
        )
    } else {
        val surfaceColor = customization.effectiveSurfaceColor
        BattleColorTokens(
            obsidian = vt.background,
            obsidianLow = surfaceColor,
            obsidianGlass = vt.background.copy(alpha = 0.86f),
            graphite = surfaceColor,
            graphiteElevated = vt.surfaceElevated,
            graphiteHighest = vt.surfaceHighest,
            graphiteGlass = surfaceColor.copy(alpha = 0.80f),
            glassHairline = Color(0x28FFFFFF),
            hairlineBorder = vt.borderColor,
            subtleDivider = vt.borderColor.copy(alpha = 0.65f),
            liquidGlassCore = customGlassTint.copy(alpha = 0.72f),
            liquidGlassDeep = vt.background.copy(alpha = 0.78f),
            liquidGlassElevated = vt.surfaceElevated.copy(alpha = 0.76f),
            liquidAgenticCyan = vt.secondaryAccent,
            liquidAgenticIndigo = vt.ambientBloom.copy(alpha = 0.70f),
            activeAccent = activeAccent,
            activeAccentContainer = activeAccent.copy(alpha = 0.24f),
            onActiveAccent = onActive
        )
    }
}

/**
 * Canonical default dark Material 3 ColorScheme for COOLRAY BATTLE.
 */
val CoolrayBattleDarkColorScheme: ColorScheme = coolrayBattleColorScheme(BattleAccentPreset.BATTLE)

/**
 * Root Jetpack Compose Material 3 theme for COOLRAY BATTLE.
 * Propagates Material 3 colorScheme, scaled [CoolrayTypography], dynamic [CoolrayShapes],
 * extended [BattleColorTokens], [BattleShapeTokens], live [LiquidGlassTokens], active
 * [BattleAccentPreset], and [UiCustomizationConfig].
 */
@Composable
fun CoolrayBattleTheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    customAccentOverride: Color? = null,
    hapticsEnabled: Boolean = true,
    customization: UiCustomizationConfig = UiCustomizationConfig(
        visualTheme = BattleVisualTheme.fromAccentPreset(accentPreset)
    ),
    content: @Composable () -> Unit
) {
    val colorScheme = remember(accentPreset, customAccentOverride, customization) {
        if (accentPreset == BattleAccentPreset.BATTLE &&
            customAccentOverride == null &&
            customization == UiCustomizationConfig()
        ) {
            CoolrayBattleDarkColorScheme
        } else {
            coolrayBattleColorScheme(accentPreset, customAccentOverride, customization)
        }
    }
    val battleColors = remember(accentPreset, customAccentOverride, customization) {
        buildBattleColorTokens(accentPreset, customAccentOverride, customization)
    }
    val materialShapes = remember(customization.cornerRadiusStyle) {
        resolveCoolrayShapes(customization.cornerRadiusStyle)
    }
    val battleShapes = remember(customization.cornerRadiusStyle) {
        resolveBattleShapes(customization.cornerRadiusStyle)
    }
    val liquidGlass = remember(customization.glass, customization.visualTheme.isLightTheme) {
        resolveLiquidGlassTokens(customization.glass, customization.visualTheme.isLightTheme)
    }
    val typography = remember(customization.fontScale) {
        resolveScaledTypography(CoolrayTypography, customization.fontScale)
    }
    val selectionAccent = customAccentOverride ?: customization.effectiveAccentColor
    val selectionColors = remember(selectionAccent) {
        TextSelectionColors(
            handleColor = selectionAccent,
            backgroundColor = selectionAccent.copy(alpha = 0.28f)
        )
    }

    CompositionLocalProvider(
        LocalBattleAccentPreset provides accentPreset,
        LocalBattleColors provides battleColors,
        LocalBattleShapes provides battleShapes,
        LocalLiquidGlassTokens provides liquidGlass,
        LocalBattleHapticsEnabled provides hapticsEnabled,
        LocalUiCustomization provides customization,
        LocalTextSelectionColors provides selectionColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = materialShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

/**
 * Standardized application-wide Material 3 theme entry point applying COOLRAY BATTLE
 * Liquid Glass, Blackline, Daylight, and live customization tokens.
 */
@Composable
fun AppTheme(
    accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    customAccentOverride: Color? = null,
    hapticsEnabled: Boolean = true,
    customization: UiCustomizationConfig = UiCustomizationConfig(
        visualTheme = BattleVisualTheme.fromAccentPreset(accentPreset)
    ),
    content: @Composable () -> Unit
) {
    CoolrayBattleTheme(
        accentPreset = accentPreset,
        customAccentOverride = customAccentOverride,
        hapticsEnabled = hapticsEnabled,
        customization = customization,
        content = content
    )
}
