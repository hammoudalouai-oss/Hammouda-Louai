package com.hammoudalouai.coolraybattle.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// COOLRAY BATTLE — CANONICAL AUTOMOTIVE DESIGN TOKENS
// DESIGNED & DEVELOPED BY HAMMOUDA LOUAI
// ============================================================================

// 1. Primary Signature Tokens: Obsidian, Graphite, Battle Crimson
val Obsidian = Color(0xFF0A0A0A)
val ObsidianLow = Color(0xFF141414)
val ObsidianGlass = Color(0xD60A0A0A)

val Graphite = Color(0xFF1F1F1F)
val GraphiteElevated = Color(0xFF2A2A2A)
val GraphiteHighest = Color(0xFF353535)
val GraphiteGlass = Color(0xCC1F1F1F)
val GraphiteBorder = Color(0xFF383838)
val GraphiteDivider = Color(0xFF2B2B2B)
val GlassHairline = Color(0x28FFFFFF)

val BattleCrimson = Color(0xFFB22222)
val BattleCrimsonBright = Color(0xFFD63636)
val BattleCrimsonSoft = Color(0xFF381212)
val BattleCrimsonGlow = Color(0x4DB22222)

// 1b. Agentic Liquid Glass Optical Refraction, Inner Glow & Depth Tokens
val LiquidGlassCore = Color(0x9E1F1F1F)           // Smoked Graphite optical body
val LiquidGlassDeep = Color(0xBA0A0A0A)           // Smoked Obsidian deep glass capsule
val LiquidGlassElevated = Color(0xB82A2A2A)       // Elevated refractive glass card
val LiquidSpecularBright = Color(0x75FFFFFF)      // Top-left crystal specular highlight
val LiquidSpecularMid = Color(0x28FFFFFF)         // Mid-edge refraction
val LiquidSpecularSubtle = Color(0x14FFFFFF)      // Subtle inner sheen
val LiquidGlassInnerGlow = Color(0x3DFFFFFF)      // Translucent perimeter inner glow
val LiquidGlassAmbientShadow = Color(0xBD000000)  // Layered depth ambient shadow
val LiquidGlassScrim = Color(0x8A050609)          // Modal translucent backdrop scrim
val LiquidAgenticCyan = Color(0xFF5EEAD4)         // Iridescent agentic optical accent
val LiquidAgenticIndigo = Color(0xFF818CF8)       // Secondary prismatic caustic accent

// Semantic Surface Aliases (preserved for concise cockpit usage)
val ObsidianCanvas = Obsidian
val GraphiteSurface = Graphite
val TitaniumElevated = GraphiteElevated
val GlassOverlay = GraphiteGlass
val HairlineBorder = GraphiteBorder
val SubtleDivider = GraphiteDivider

// 2. Typography & Foreground Hierarchy
val GlacierWhite = Color(0xFFF0F4F8)
val BrushedSilver = Color(0xFFC2CCD8)
val SlateTelemetry = Color(0xFF8A96A6)
val MutedGraphite = Color(0xFF5A6575)

// 3. Profile-Driven Adaptive Accents
val OriginalCobalt = Color(0xFF5A8AC6)
val OriginalCobaltSoft = Color(0xFF15253A)
val PureTitanium = Color(0xFFD6DEE8)
val PureTitaniumSoft = Color(0xFF252D38)
val NightAmber = Color(0xFFD9822B)
val NightAmberSoft = Color(0xFF332211)

// 4. Strict Semantic Truth & Capability Status Colors
val StatusVerified = Color(0xFF22C55E)
val StatusVerifiedContainer = Color(0xFF0F291A)
val StatusDemo = Color(0xFFF59E0B)
val StatusDemoContainer = Color(0xFF332409)
val StatusFault = Color(0xFFEF4444)
val StatusFaultContainer = Color(0xFF331214)
val StatusUnavailable = Color(0xFF64748B)
val StatusUnavailableContainer = Color(0xFF181F29)
val StatusDeviceInfo = Color(0xFF38BDF8)
val StatusDeviceInfoContainer = Color(0xFF0E2534)

/**
 * Immutable extended automotive color tokens propagated via [LocalBattleColors]
 * and accessible from any Composable via `MaterialTheme.battleColors`.
 */
@Immutable
data class BattleColorTokens(
    val obsidian: Color = Obsidian,
    val obsidianLow: Color = ObsidianLow,
    val obsidianGlass: Color = ObsidianGlass,
    val graphite: Color = Graphite,
    val graphiteElevated: Color = GraphiteElevated,
    val graphiteHighest: Color = GraphiteHighest,
    val graphiteGlass: Color = GraphiteGlass,
    val glassHairline: Color = GlassHairline,
    val hairlineBorder: Color = GraphiteBorder,
    val subtleDivider: Color = GraphiteDivider,
    val battleCrimson: Color = BattleCrimson,
    val battleCrimsonBright: Color = BattleCrimsonBright,
    val battleCrimsonSoft: Color = BattleCrimsonSoft,
    val battleCrimsonGlow: Color = BattleCrimsonGlow,
    val liquidGlassCore: Color = LiquidGlassCore,
    val liquidGlassDeep: Color = LiquidGlassDeep,
    val liquidGlassElevated: Color = LiquidGlassElevated,
    val liquidSpecularBright: Color = LiquidSpecularBright,
    val liquidSpecularMid: Color = LiquidSpecularMid,
    val liquidSpecularSubtle: Color = LiquidSpecularSubtle,
    val liquidGlassInnerGlow: Color = LiquidGlassInnerGlow,
    val liquidGlassAmbientShadow: Color = LiquidGlassAmbientShadow,
    val liquidGlassScrim: Color = LiquidGlassScrim,
    val liquidAgenticCyan: Color = LiquidAgenticCyan,
    val liquidAgenticIndigo: Color = LiquidAgenticIndigo,
    val activeAccent: Color = BattleCrimson,
    val activeAccentContainer: Color = BattleCrimsonSoft,
    val onActiveAccent: Color = GlacierWhite,
    val textPrimary: Color = GlacierWhite,
    val textSecondary: Color = BrushedSilver,
    val textTelemetry: Color = SlateTelemetry,
    val textMuted: Color = MutedGraphite,
    val statusVerified: Color = StatusVerified,
    val statusVerifiedContainer: Color = StatusVerifiedContainer,
    val statusDemo: Color = StatusDemo,
    val statusDemoContainer: Color = StatusDemoContainer,
    val statusFault: Color = StatusFault,
    val statusFaultContainer: Color = StatusFaultContainer,
    val statusUnavailable: Color = StatusUnavailable,
    val statusUnavailableContainer: Color = StatusUnavailableContainer,
    val statusDeviceInfo: Color = StatusDeviceInfo,
    val statusDeviceInfoContainer: Color = StatusDeviceInfoContainer
)

enum class BattleAccentPreset(
    val id: String,
    val label: String,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val bodyHex: Long,
    val roofHex: Long,
    val caliperHex: Long
) {
    BATTLE(
        id = "BATTLE",
        label = "BATTLE",
        accent = BattleCrimson,
        accentContainer = BattleCrimsonSoft,
        onAccent = GlacierWhite,
        bodyHex = 0xFFEFF3F8,
        roofHex = 0xFF14181F,
        caliperHex = 0xFFB22222
    ),
    ORIGINAL(
        id = "ORIGINAL",
        label = "ORIGINAL",
        accent = OriginalCobalt,
        accentContainer = OriginalCobaltSoft,
        onAccent = GlacierWhite,
        bodyHex = 0xFFE6ECF2,
        roofHex = 0xFF181D24,
        caliperHex = 0xFF5A8AC6
    ),
    PURE(
        id = "PURE",
        label = "PURE",
        accent = PureTitanium,
        accentContainer = PureTitaniumSoft,
        onAccent = Obsidian,
        bodyHex = 0xFFF4F7FA,
        roofHex = 0xFF1D222B,
        caliperHex = 0xFFD6DEE8
    ),
    NIGHT(
        id = "NIGHT",
        label = "NIGHT",
        accent = NightAmber,
        accentContainer = NightAmberSoft,
        onAccent = Obsidian,
        bodyHex = 0xFF242A33,
        roofHex = 0xFF0D1015,
        caliperHex = 0xFFD9822B
    );

    fun toBattleColorTokens(): BattleColorTokens = BattleColorTokens(
        activeAccent = accent,
        activeAccentContainer = accentContainer,
        onActiveAccent = onAccent
    )

    companion object {
        fun fromId(id: String): BattleAccentPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BATTLE
    }
}
