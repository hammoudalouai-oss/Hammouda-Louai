package com.hammoudalouai.coolraybattle.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First-class COOLRAY BATTLE Visual Theme presets.
 * Composes cleanly with [BattleAccentPreset] (preserving 3D vehicle sync & legacy profile IDs)
 * while adding Liquid Glass, Cyber Nocturne, AMOLED Stealth, Minimal Daylight (light mode),
 * and Custom Studio visual systems.
 */
enum class BattleVisualTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isLightTheme: Boolean,
    val linkedAccentPreset: BattleAccentPreset,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighest: Color,
    val borderColor: Color,
    val glassTint: Color,
    val ambientBloom: Color,
    val recommendedGlass: LiquidGlassSettings
) {
    COOLRAY_BLACKLINE(
        id = "COOLRAY_BLACKLINE",
        displayName = "Coolray Blackline",
        subtitle = "Obsidian Graphite • Restrained Battle Orange",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.BATTLE,
        primaryAccent = BattleOrange,
        secondaryAccent = Color(0xFFB8C4D4),
        background = Color(0xFF0A0B0D),
        surface = Color(0xFF1A1C21),
        surfaceElevated = Color(0xFF24272E),
        surfaceHighest = Color(0xFF30353F),
        borderColor = Color(0xFF343841),
        glassTint = Color(0xFF1B1E24),
        ambientBloom = BattleOrange,
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.BALANCED,
            glassIntensity = 0.68f,
            transparency = 0.44f,
            reflectionIntensity = 0.62f,
            edgeHighlight = 0.60f
        )
    ),
    LIQUID_GLASS(
        id = "LIQUID_GLASS",
        displayName = "Liquid Glass",
        subtitle = "Luminous Smoked Quartz • Glacial Sapphire Refraction",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.OEM,
        primaryAccent = Color(0xFF5EB8FF),
        secondaryAccent = Color(0xFF9BE7FF),
        background = Color(0xFF070C14),
        surface = Color(0xFF131E2E),
        surfaceElevated = Color(0xFF1B2B40),
        surfaceHighest = Color(0xFF253954),
        borderColor = Color(0xFF3A5270),
        glassTint = Color(0xFF1A2B42),
        ambientBloom = Color(0xFF5EB8FF),
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.FULL,
            glassIntensity = 0.90f,
            transparency = 0.64f,
            reflectionIntensity = 0.88f,
            edgeHighlight = 0.85f
        )
    ),
    TITANIUM_COCKPIT(
        id = "TITANIUM_COCKPIT",
        displayName = "Titanium Cockpit",
        subtitle = "Minimal Stealth Black • Precision Brushed Silver",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.OBSIDIAN,
        primaryAccent = Color(0xFFA8BACF),
        secondaryAccent = Color(0xFFD6E0EC),
        background = Color(0xFF07080A),
        surface = Color(0xFF14171C),
        surfaceElevated = Color(0xFF1E222A),
        surfaceHighest = Color(0xFF2A303B),
        borderColor = Color(0xFF313742),
        glassTint = Color(0xFF171B21),
        ambientBloom = Color(0xFF94A7BD),
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.BALANCED,
            glassIntensity = 0.62f,
            transparency = 0.40f,
            reflectionIntensity = 0.72f,
            edgeHighlight = 0.66f
        )
    ),
    REDLINE_SPORT(
        id = "REDLINE_SPORT",
        displayName = "Redline Sport",
        subtitle = "Carbon Charcoal • Performance Battle Crimson",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.SPORT,
        primaryAccent = BattleCrimsonBright,
        secondaryAccent = Color(0xFFFF7A7A),
        background = Color(0xFF0B090B),
        surface = Color(0xFF1C181B),
        surfaceElevated = Color(0xFF282226),
        surfaceHighest = Color(0xFF362D33),
        borderColor = Color(0xFF42343A),
        glassTint = Color(0xFF221A1E),
        ambientBloom = BattleCrimsonBright,
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.BALANCED,
            glassIntensity = 0.72f,
            transparency = 0.42f,
            reflectionIntensity = 0.66f,
            edgeHighlight = 0.68f
        )
    ),
    TOURING_HORIZON(
        id = "TOURING_HORIZON",
        displayName = "Touring Horizon",
        subtitle = "Calm Evening Slate • Warm Night Amber",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.TOURING,
        primaryAccent = NightAmber,
        secondaryAccent = Color(0xFFF3BA74),
        background = Color(0xFF0B0D12),
        surface = Color(0xFF1B1F27),
        surfaceElevated = Color(0xFF252B36),
        surfaceHighest = Color(0xFF313947),
        borderColor = Color(0xFF39414F),
        glassTint = Color(0xFF1E222B),
        ambientBloom = NightAmber,
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.BALANCED,
            glassIntensity = 0.60f,
            transparency = 0.42f,
            reflectionIntensity = 0.52f,
            edgeHighlight = 0.54f
        )
    ),
    OEM_FACTORY(
        id = "OEM_FACTORY",
        displayName = "OEM Factory",
        subtitle = "Clean Infotainment • Steel Slate Cobalt",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.OEM,
        primaryAccent = OriginalCobalt,
        secondaryAccent = Color(0xFF9AC0EB),
        background = Color(0xFF0A0D12),
        surface = Color(0xFF181F28),
        surfaceElevated = Color(0xFF222B37),
        surfaceHighest = Color(0xFF2D3847),
        borderColor = Color(0xFF333E4E),
        glassTint = Color(0xFF1A222C),
        ambientBloom = OriginalCobalt,
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.MINIMAL,
            glassIntensity = 0.45f,
            transparency = 0.28f,
            reflectionIntensity = 0.44f,
            edgeHighlight = 0.48f
        )
    ),
    CYBER_NOCTURNE(
        id = "CYBER_NOCTURNE",
        displayName = "Cyber Nocturne",
        subtitle = "Midnight Indigo Void • Electric Cyan Telemetry",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.OBSIDIAN,
        primaryAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFA78BFA),
        background = Color(0xFF060711),
        surface = Color(0xFF111428),
        surfaceElevated = Color(0xFF1A1F3B),
        surfaceHighest = Color(0xFF252C52),
        borderColor = Color(0xFF313B6B),
        glassTint = Color(0xFF141A36),
        ambientBloom = Color(0xFF22D3EE),
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.FULL,
            glassIntensity = 0.85f,
            transparency = 0.56f,
            reflectionIntensity = 0.82f,
            edgeHighlight = 0.80f
        )
    ),
    AMOLED_STEALTH(
        id = "AMOLED_STEALTH",
        displayName = "AMOLED Stealth",
        subtitle = "True Pitch Black • Zero-Glare Night Driving",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.OBSIDIAN,
        primaryAccent = Color(0xFFE25A1C),
        secondaryAccent = Color(0xFF9CA3AF),
        background = Color(0xFF000000),
        surface = Color(0xFF0C0D10),
        surfaceElevated = Color(0xFF15171C),
        surfaceHighest = Color(0xFF1F2229),
        borderColor = Color(0xFF282C34),
        glassTint = Color(0xFF0B0C0F),
        ambientBloom = Color(0xFFE25A1C),
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.MINIMAL,
            glassIntensity = 0.36f,
            transparency = 0.22f,
            reflectionIntensity = 0.40f,
            edgeHighlight = 0.46f
        )
    ),
    MINIMAL_DAYLIGHT(
        id = "MINIMAL_DAYLIGHT",
        displayName = "Minimal Daylight",
        subtitle = "Porcelain Studio Light • High-Contrast Sun Clarity",
        isLightTheme = true,
        linkedAccentPreset = BattleAccentPreset.OEM,
        primaryAccent = Color(0xFFC84511),
        secondaryAccent = Color(0xFF2563EB),
        background = Color(0xFFEEF2F6),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF6F8FB),
        surfaceHighest = Color(0xFFE4EAF1),
        borderColor = Color(0xFFCBD5E1),
        glassTint = Color(0xFFF8FAFC),
        ambientBloom = Color(0xFF38BDF8),
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.BALANCED,
            glassIntensity = 0.70f,
            transparency = 0.42f,
            reflectionIntensity = 0.72f,
            edgeHighlight = 0.64f
        )
    ),
    CUSTOM_STUDIO(
        id = "CUSTOM_STUDIO",
        displayName = "Custom Studio",
        subtitle = "Personal Accent, Surface & Glass Optics",
        isLightTheme = false,
        linkedAccentPreset = BattleAccentPreset.BATTLE,
        primaryAccent = BattleOrange,
        secondaryAccent = Color(0xFF5EB8FF),
        background = Color(0xFF090B0F),
        surface = Color(0xFF171B22),
        surfaceElevated = Color(0xFF212630),
        surfaceHighest = Color(0xFF2C3240),
        borderColor = Color(0xFF363E4D),
        glassTint = Color(0xFF1B202A),
        ambientBloom = BattleOrange,
        recommendedGlass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.FULL,
            glassIntensity = 0.78f,
            transparency = 0.50f,
            reflectionIntensity = 0.74f,
            edgeHighlight = 0.70f
        )
    );

    companion object {
        fun fromId(id: String?): BattleVisualTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: COOLRAY_BLACKLINE

        fun fromAccentPreset(preset: BattleAccentPreset): BattleVisualTheme = when (preset) {
            BattleAccentPreset.BATTLE -> COOLRAY_BLACKLINE
            BattleAccentPreset.OBSIDIAN -> TITANIUM_COCKPIT
            BattleAccentPreset.SPORT -> REDLINE_SPORT
            BattleAccentPreset.TOURING -> TOURING_HORIZON
            BattleAccentPreset.OEM -> OEM_FACTORY
        }
    }
}

enum class GlassUsageLevel(val label: String, val subtitle: String) {
    FULL("Full Glass", "Rich refraction, layered specular rims & caustics"),
    BALANCED("Balanced", "Automotive clarity with refined optical depth"),
    MINIMAL("Minimal", "Subtle translucent glaze for maximum legibility"),
    SOLID("Solid Matte", "Opaque high-contrast surfaces, zero glass translucency");

    companion object {
        fun fromName(name: String?): GlassUsageLevel =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BALANCED
    }
}

enum class NavigationChromeStyle(val label: String, val subtitle: String) {
    FLOATING_DOCK("Floating Dock", "Sculpted glass bar with quick climate & volume"),
    ADAPTIVE_RAIL("Adaptive Rail", "Side rail on landscape, ergonomic dock on portrait"),
    COMPACT_BAR("Compact Bar", "Ultra-slim unobtrusive navigation ribbon");

    companion object {
        fun fromName(name: String?): NavigationChromeStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FLOATING_DOCK
    }
}

enum class UiDensityMode(val label: String, val spacingMultiplier: Float, val cardPaddingDp: Int) {
    COMPACT("Compact", 0.85f, 12),
    BALANCED("Balanced", 1.0f, 16),
    COMFORTABLE("Comfortable", 1.18f, 20);

    companion object {
        fun fromName(name: String?): UiDensityMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BALANCED
    }
}

enum class CornerRadiusStyle(val label: String, val scale: Float) {
    SHARP("Precision", 0.55f),
    AUTOMOTIVE("Automotive", 1.0f),
    SOFT("Soft Glass", 1.28f),
    PILL("Fluid Pill", 1.50f);

    companion object {
        fun fromName(name: String?): CornerRadiusStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTOMOTIVE
    }
}

enum class AnimationIntensity(val label: String, val durationMultiplier: Float) {
    FULL("Fluid", 1.0f),
    SUBTLE("Subtle", 0.55f),
    REDUCED("Reduced", 0.0f);

    companion object {
        fun fromName(name: String?): AnimationIntensity =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FULL
    }
}

@Immutable
data class LiquidGlassSettings(
    val usageLevel: GlassUsageLevel = GlassUsageLevel.BALANCED,
    val glassIntensity: Float = 0.68f,
    val transparency: Float = 0.44f,
    val reflectionIntensity: Float = 0.62f,
    val edgeHighlight: Float = 0.60f,
    val tintHex: Long? = null
) {
    val isGlassEnabled: Boolean get() = usageLevel != GlassUsageLevel.SOLID
}

@Immutable
data class UiCustomizationConfig(
    val visualTheme: BattleVisualTheme = BattleVisualTheme.COOLRAY_BLACKLINE,
    val glass: LiquidGlassSettings = LiquidGlassSettings(),
    val cornerRadiusStyle: CornerRadiusStyle = CornerRadiusStyle.AUTOMOTIVE,
    val densityMode: UiDensityMode = UiDensityMode.BALANCED,
    val fontScale: Float = 1.0f,
    val navigationStyle: NavigationChromeStyle = NavigationChromeStyle.FLOATING_DOCK,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val customAccentHex: Long? = null,
    val customSurfaceHex: Long? = null,
    val colorOverrideLocked: Boolean = false,
    val reducedMotion: Boolean = false
) {
    val effectiveAccentColor: Color
        get() = if ((colorOverrideLocked || visualTheme == BattleVisualTheme.CUSTOM_STUDIO) && customAccentHex != null) {
            Color(customAccentHex)
        } else {
            visualTheme.primaryAccent
        }

    val effectiveSurfaceColor: Color
        get() = if (customSurfaceHex != null && visualTheme == BattleVisualTheme.CUSTOM_STUDIO) {
            Color(customSurfaceHex)
        } else {
            visualTheme.surface
        }

    val cardPadding: Dp get() = densityMode.cardPaddingDp.dp
    val sectionSpacing: Dp get() = (14f * densityMode.spacingMultiplier).dp
    val itemSpacing: Dp get() = (10f * densityMode.spacingMultiplier).dp

    fun motionDuration(baseMs: Int): Int =
        resolveMotionDuration(baseMs, animationIntensity, reducedMotion)
}

/**
 * Curated one-tap OS Profiles available in the UI Customization Studio.
 */
enum class StudioDesignPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val visualTheme: BattleVisualTheme,
    val glass: LiquidGlassSettings,
    val cornerStyle: CornerRadiusStyle,
    val density: UiDensityMode,
    val navStyle: NavigationChromeStyle,
    val animation: AnimationIntensity
) {
    LIQUID_SHOWROOM(
        id = "LIQUID_SHOWROOM",
        title = "Liquid Glass OS",
        subtitle = "Full refractive glass, fluid corners & floating dock",
        visualTheme = BattleVisualTheme.LIQUID_GLASS,
        glass = BattleVisualTheme.LIQUID_GLASS.recommendedGlass,
        cornerStyle = CornerRadiusStyle.SOFT,
        density = UiDensityMode.BALANCED,
        navStyle = NavigationChromeStyle.FLOATING_DOCK,
        animation = AnimationIntensity.FULL
    ),
    BLACKLINE_DAILY(
        id = "BLACKLINE_DAILY",
        title = "Blackline Daily",
        subtitle = "Signature Coolray graphite & orange with balanced glass",
        visualTheme = BattleVisualTheme.COOLRAY_BLACKLINE,
        glass = BattleVisualTheme.COOLRAY_BLACKLINE.recommendedGlass,
        cornerStyle = CornerRadiusStyle.AUTOMOTIVE,
        density = UiDensityMode.BALANCED,
        navStyle = NavigationChromeStyle.FLOATING_DOCK,
        animation = AnimationIntensity.FULL
    ),
    DRIVING_FOCUS(
        id = "DRIVING_FOCUS",
        title = "Driving Focus",
        subtitle = "Comfortable targets, adaptive rail & subtle motion",
        visualTheme = BattleVisualTheme.TITANIUM_COCKPIT,
        glass = LiquidGlassSettings(
            usageLevel = GlassUsageLevel.MINIMAL,
            glassIntensity = 0.42f,
            transparency = 0.24f,
            reflectionIntensity = 0.42f,
            edgeHighlight = 0.56f
        ),
        cornerStyle = CornerRadiusStyle.AUTOMOTIVE,
        density = UiDensityMode.COMFORTABLE,
        navStyle = NavigationChromeStyle.ADAPTIVE_RAIL,
        animation = AnimationIntensity.SUBTLE
    ),
    NIGHT_STEALTH(
        id = "NIGHT_STEALTH",
        title = "Night Stealth",
        subtitle = "True AMOLED black, low-glare optics & compact bar",
        visualTheme = BattleVisualTheme.AMOLED_STEALTH,
        glass = BattleVisualTheme.AMOLED_STEALTH.recommendedGlass,
        cornerStyle = CornerRadiusStyle.SHARP,
        density = UiDensityMode.BALANCED,
        navStyle = NavigationChromeStyle.COMPACT_BAR,
        animation = AnimationIntensity.SUBTLE
    ),
    PERFORMANCE_REDLINE(
        id = "PERFORMANCE_REDLINE",
        title = "Redline Track",
        subtitle = "Carbon crimson cockpit, sharp bevels & high contrast",
        visualTheme = BattleVisualTheme.REDLINE_SPORT,
        glass = BattleVisualTheme.REDLINE_SPORT.recommendedGlass,
        cornerStyle = CornerRadiusStyle.SHARP,
        density = UiDensityMode.COMPACT,
        navStyle = NavigationChromeStyle.ADAPTIVE_RAIL,
        animation = AnimationIntensity.FULL
    ),
    DAYLIGHT_STUDIO(
        id = "DAYLIGHT_STUDIO",
        title = "Minimal Daylight",
        subtitle = "Bright daylight studio contrast for direct sunlight",
        visualTheme = BattleVisualTheme.MINIMAL_DAYLIGHT,
        glass = BattleVisualTheme.MINIMAL_DAYLIGHT.recommendedGlass,
        cornerStyle = CornerRadiusStyle.SOFT,
        density = UiDensityMode.COMFORTABLE,
        navStyle = NavigationChromeStyle.FLOATING_DOCK,
        animation = AnimationIntensity.FULL
    )
}

/**
 * Curated automotive accent swatches offered in the Customization Studio.
 */
object StudioAccentPalette {
    data class Swatch(val name: String, val hex: Long)

    val presets: List<Swatch> = listOf(
        Swatch("Battle Orange", 0xFFE25A1C),
        Swatch("Battle Crimson", 0xFFD63636),
        Swatch("Glacier Sapphire", 0xFF5EB8FF),
        Swatch("Cyber Cyan", 0xFF22D3EE),
        Swatch("Titanium Silver", 0xFFA8BACF),
        Swatch("Touring Amber", 0xFFD9822B),
        Swatch("Emerald Telemetry", 0xFF22C55E),
        Swatch("OEM Cobalt", 0xFF5A8AC6),
        Swatch("Ultraviolet", 0xFF8B5CF6),
        Swatch("Porcelain Gold", 0xFFEAB308)
    )

    fun parseHexOrNull(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> cleaned.toLongOrNull(16)
            else -> null
        }
    }

    fun formatHex(colorHex: Long): String {
        val rgb = colorHex and 0xFFFFFFL
        return "#%06X".format(java.util.Locale.US, rgb)
    }
}

/**
 * Computes a WCAG-readable foreground color (near-white or deep obsidian) for any arbitrary
 * user-selected custom accent or surface background.
 */
fun computeReadableOnColor(background: Color): Color {
    return if (background.luminance() > 0.42f) Color(0xFF0A0D12) else GlacierWhite
}

/**
 * Resolves live [LiquidGlassTokens] from user [LiquidGlassSettings] while maintaining
 * strict layered hierarchy and accessibility contrast in both Dark and Light themes.
 */
fun resolveLiquidGlassTokens(
    glass: LiquidGlassSettings,
    isLightTheme: Boolean = false
): LiquidGlassTokens {
    val base = LiquidGlassTokens()
    if (glass.usageLevel == GlassUsageLevel.SOLID) {
        val solidLayer = { elevation: Dp ->
            LiquidGlassLayerStyle(
                fillTopAlpha = 0.98f,
                fillBottomAlpha = 1.0f,
                backdropBlurRadius = 0.dp,
                shadowElevation = elevation,
                innerGlowWidth = 1.dp,
                innerGlowAlpha = 0.0f,
                topSpecularAlpha = 0.0f,
                causticAlpha = 0.0f,
                borderWidth = 1.dp
            )
        }
        return LiquidGlassTokens(
            frostedPanel = solidLayer(4.dp),
            refractiveTile = solidLayer(5.dp),
            floatingCapsule = solidLayer(8.dp),
            agenticGlow = solidLayer(10.dp),
            modalOverlay = solidLayer(16.dp),
            modalBackdropBlurRadius = 10.dp,
            ambientShadowColor = if (isLightTheme) Color(0x2E0F172A) else LiquidGlassAmbientShadow,
            scrimColor = if (isLightTheme) Color(0x660F172A) else LiquidGlassScrim
        )
    }

    val usageFactor = when (glass.usageLevel) {
        GlassUsageLevel.FULL -> 1.18f
        GlassUsageLevel.BALANCED -> 1.0f
        GlassUsageLevel.MINIMAL -> 0.68f
        GlassUsageLevel.SOLID -> 0f
    }
    val intensity = glass.glassIntensity.coerceIn(0f, 1f) * usageFactor
    val transparency = glass.transparency.coerceIn(0f, 1f)
    val reflection = glass.reflectionIntensity.coerceIn(0f, 1f) * usageFactor
    val edge = glass.edgeHighlight.coerceIn(0f, 1f) * usageFactor

    // Higher transparency lowers fill alpha while preserving readable contrast floor
    val alphaShift = (0.44f - transparency) * 0.42f
    val minTop = if (isLightTheme) 0.66f else 0.34f
    val minBottom = if (isLightTheme) 0.78f else 0.50f

    fun adjust(style: LiquidGlassLayerStyle): LiquidGlassLayerStyle {
        val top = (style.fillTopAlpha + alphaShift).coerceIn(minTop, 0.95f)
        val bottom = (style.fillBottomAlpha + alphaShift * 0.85f).coerceIn(minBottom, 0.97f)
        return style.copy(
            fillTopAlpha = top,
            fillBottomAlpha = bottom,
            backdropBlurRadius = (style.backdropBlurRadius.value * (0.65f + intensity * 0.60f)).dp,
            innerGlowAlpha = (style.innerGlowAlpha * (0.40f + edge * 0.95f)).coerceIn(0.04f, 0.65f),
            topSpecularAlpha = (style.topSpecularAlpha * (0.30f + reflection * 1.15f)).coerceIn(0.03f, 0.48f),
            causticAlpha = (style.causticAlpha * (0.35f + intensity * 1.05f)).coerceIn(0.02f, 0.38f),
            borderWidth = (0.75f + edge * 0.65f).coerceIn(0.75f, 1.75f).dp
        )
    }

    return LiquidGlassTokens(
        frostedPanel = adjust(base.frostedPanel),
        refractiveTile = adjust(base.refractiveTile),
        floatingCapsule = adjust(base.floatingCapsule),
        agenticGlow = adjust(base.agenticGlow),
        modalOverlay = adjust(base.modalOverlay),
        modalBackdropBlurRadius = (10f + intensity * 10f).coerceIn(8f, 24.0f).dp,
        ambientShadowColor = if (isLightTheme) Color(0x300F172A) else LiquidGlassAmbientShadow,
        scrimColor = if (isLightTheme) Color(0x660F172A) else LiquidGlassScrim
    )
}

fun resolveCoolrayShapes(style: CornerRadiusStyle): Shapes {
    val s = style.scale
    return Shapes(
        extraSmall = RoundedCornerShape((6f * s).coerceIn(3f, 14f).dp),
        small = RoundedCornerShape((10f * s).coerceIn(5f, 20f).dp),
        medium = RoundedCornerShape((16f * s).coerceIn(8f, 28f).dp),
        large = RoundedCornerShape((22f * s).coerceIn(10f, 34f).dp),
        extraLarge = RoundedCornerShape((28f * s).coerceIn(14f, 40f).dp)
    )
}

fun resolveBattleShapes(style: CornerRadiusStyle): BattleShapeTokens {
    val s = style.scale
    return BattleShapeTokens(
        dockSquircle = RoundedCornerShape((13f * s).coerceIn(7f, 24f).dp),
        controlTile = RoundedCornerShape((12f * s).coerceIn(6f, 22f).dp),
        cockpitPanel = RoundedCornerShape((22f * s).coerceIn(10f, 34f).dp),
        frostedWidget = RoundedCornerShape((22f * s).coerceIn(10f, 34f).dp),
        heroStage = RoundedCornerShape((24f * s).coerceIn(12f, 36f).dp),
        statusPill = CircleShape
    )
}

fun resolveScaledTypography(base: Typography, scale: Float): Typography {
    val clamped = scale.coerceIn(0.85f, 1.25f)
    if (clamped == 1.0f) return base
    fun TextStyle.scaled(): TextStyle = copy(
        fontSize = if (fontSize != TextUnit.Unspecified) (fontSize.value * clamped).sp else fontSize,
        lineHeight = if (lineHeight != TextUnit.Unspecified) (lineHeight.value * clamped).sp else lineHeight
    )
    return Typography(
        displayLarge = base.displayLarge.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelSmall = base.labelSmall.scaled()
    )
}

fun resolveMotionDuration(
    baseMs: Int,
    intensity: AnimationIntensity,
    reducedMotion: Boolean
): Int {
    if (reducedMotion || intensity == AnimationIntensity.REDUCED || baseMs <= 0) return 0
    return (baseMs * intensity.durationMultiplier).toInt().coerceAtLeast(16)
}
