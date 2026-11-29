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

// Restrained Coolray Battle Orange signature accent (used as highlight, not full-screen fill)
val BattleOrange = Color(0xFFE25A1C)
val BattleOrangeBright = Color(0xFFF07137)
val BattleOrangeSoft = Color(0xFF33190B)
val BattleOrangeGlow = Color(0x40E25A1C)

// 1b. Agentic Liquid Glass Optical Refraction, Inner Glow & Depth Tokens
val LiquidGlassCore = Color(0x9E1B1E23)           // Smoked Graphite optical body
val LiquidGlassDeep = Color(0xBA0B0D10)           // Smoked Obsidian deep glass capsule
val LiquidGlassElevated = Color(0xB8252930)       // Elevated refractive glass card
val LiquidSpecularBright = Color(0x66FFFFFF)      // Top-left crystal specular highlight
val LiquidSpecularMid = Color(0x24FFFFFF)         // Mid-edge refraction
val LiquidSpecularSubtle = Color(0x12FFFFFF)      // Subtle inner sheen
val LiquidGlassInnerGlow = Color(0x33FFFFFF)      // Translucent perimeter inner glow
val LiquidGlassAmbientShadow = Color(0xBD000000)  // Layered depth ambient shadow
val LiquidGlassScrim = Color(0x8F06070A)          // Modal translucent backdrop scrim
val LiquidAgenticCyan = Color(0xFFB8C4D4)         // Restrained silver-slate secondary refraction
val LiquidAgenticIndigo = Color(0xFF6B788C)       // Restrained metallic shadow caustic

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
) {
    val slateTelemetry: Color get() = textTelemetry
    val elevatedSurface: Color get() = graphiteElevated
    val borderHairline: Color get() = hairlineBorder
}

enum class BattleAccentPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val surfaceObsidian: Color,
    val surfaceGraphite: Color,
    val surfaceElevated: Color,
    val borderColor: Color,
    val bodyHex: Long,
    val roofHex: Long,
    val caliperHex: Long
) {
    BATTLE(
        id = "BATTLE",
        label = "BATTLE",
        subtitle = "Graphite • Black Metallic • Restrained Orange",
        accent = BattleOrange,
        accentContainer = BattleOrangeSoft,
        onAccent = GlacierWhite,
        surfaceObsidian = Color(0xFF0A0B0D),
        surfaceGraphite = Color(0xFF1A1C21),
        surfaceElevated = Color(0xFF24272E),
        borderColor = Color(0xFF343841),
        bodyHex = 0xFFEFF3F8,
        roofHex = 0xFF14181F,
        caliperHex = 0xFFC81E24
    ),
    OBSIDIAN(
        id = "OBSIDIAN",
        label = "OBSIDIAN",
        subtitle = "Minimal Stealth Black • Cool Neutral Silver",
        accent = Color(0xFF94A7BD),
        accentContainer = Color(0xFF1E242D),
        onAccent = Obsidian,
        surfaceObsidian = Color(0xFF07080A),
        surfaceGraphite = Color(0xFF14161A),
        surfaceElevated = Color(0xFF1D2026),
        borderColor = Color(0xFF2D313A),
        bodyHex = 0xFFE6ECF2,
        roofHex = 0xFF0E1015,
        caliperHex = 0xFF8A96A6
    ),
    SPORT(
        id = "SPORT",
        label = "SPORT",
        subtitle = "Carbon Charcoal • Performance Crimson",
        accent = BattleCrimsonBright,
        accentContainer = BattleCrimsonSoft,
        onAccent = GlacierWhite,
        surfaceObsidian = Color(0xFF0B0A0C),
        surfaceGraphite = Color(0xFF1D1B1E),
        surfaceElevated = Color(0xFF282428),
        borderColor = Color(0xFF3D3438),
        bodyHex = 0xFFF2F4F7,
        roofHex = 0xFF12151B,
        caliperHex = 0xFFD62828
    ),
    TOURING(
        id = "TOURING",
        label = "TOURING",
        subtitle = "Balanced Slate • Warm Amber Comfort",
        accent = NightAmber,
        accentContainer = NightAmberSoft,
        onAccent = Obsidian,
        surfaceObsidian = Color(0xFF0C0E12),
        surfaceGraphite = Color(0xFF1C2027),
        surfaceElevated = Color(0xFF262B34),
        borderColor = Color(0xFF383F4B),
        bodyHex = 0xFFE2E7EE,
        roofHex = 0xFF1A1F28,
        caliperHex = 0xFFD9822B
    ),
    OEM(
        id = "OEM",
        label = "OEM",
        subtitle = "Factory Infotainment • Steel Slate Blue",
        accent = OriginalCobalt,
        accentContainer = OriginalCobaltSoft,
        onAccent = GlacierWhite,
        surfaceObsidian = Color(0xFF0A0D12),
        surfaceGraphite = Color(0xFF191F27),
        surfaceElevated = Color(0xFF222A35),
        borderColor = Color(0xFF323C4B),
        bodyHex = 0xFFF4F6F9,
        roofHex = 0xFF14181F,
        caliperHex = 0xFF5A8AC6
    );

    val accentHex: Long
        get() = ((accent.value shr 32) and 0xFFFFFFFFUL).toLong()

    fun toBattleColorTokens(): BattleColorTokens = BattleColorTokens(
        obsidian = surfaceObsidian,
        obsidianLow = surfaceGraphite,
        obsidianGlass = surfaceObsidian.copy(alpha = 0.84f),
        graphite = surfaceGraphite,
        graphiteElevated = surfaceElevated,
        graphiteGlass = surfaceGraphite.copy(alpha = 0.80f),
        hairlineBorder = borderColor,
        subtleDivider = borderColor.copy(alpha = 0.65f),
        activeAccent = accent,
        activeAccentContainer = accentContainer,
        onActiveAccent = onAccent
    )

    companion object {
        // Legacy aliases preserved for backward-compatible saved profile restoration
        val ORIGINAL: BattleAccentPreset get() = OEM
        val PURE: BattleAccentPreset get() = OBSIDIAN
        val NIGHT: BattleAccentPreset get() = TOURING

        fun fromId(id: String): BattleAccentPreset = when (id.uppercase()) {
            "ORIGINAL" -> OEM
            "PURE" -> OBSIDIAN
            "NIGHT" -> TOURING
            else -> entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BATTLE
        }
    }
}
