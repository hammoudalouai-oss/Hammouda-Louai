package com.hammoudalouai.coolraybattle

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.ui.theme.AnimationIntensity
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.CoolrayTypography
import com.hammoudalouai.coolraybattle.ui.theme.CornerRadiusStyle
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.GlassUsageLevel
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassSettings
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.StudioAccentPalette
import com.hammoudalouai.coolraybattle.ui.theme.StudioDesignPreset
import com.hammoudalouai.coolraybattle.ui.theme.UiCustomizationConfig
import com.hammoudalouai.coolraybattle.ui.theme.UiDensityMode
import com.hammoudalouai.coolraybattle.ui.theme.computeReadableOnColor
import com.hammoudalouai.coolraybattle.ui.theme.coolrayBattleColorScheme
import com.hammoudalouai.coolraybattle.ui.theme.resolveBattleShapes
import com.hammoudalouai.coolraybattle.ui.theme.resolveCoolrayShapes
import com.hammoudalouai.coolraybattle.ui.theme.resolveLiquidGlassTokens
import com.hammoudalouai.coolraybattle.ui.theme.resolveMotionDuration
import com.hammoudalouai.coolraybattle.ui.theme.resolveScaledTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pure-JVM verification suite for the COOLRAY BATTLE UI/UX Transformation:
 * visual theme catalog, Liquid Glass optical token resolver, WCAG foreground contrast,
 * custom HEX parsing, typography/shape/motion resolvers, DataStore preference projection,
 * and EN/FR/AR string resource parity.
 */
class UiCustomizationSystemTest {

    @Test
    fun legacyAccentPresetCountPreservedAndAllTenVisualThemesAvailable() {
        assertEquals(5, BattleAccentPreset.entries.size)
        assertEquals(10, BattleVisualTheme.entries.size)
        assertTrue(BattleVisualTheme.MINIMAL_DAYLIGHT.isLightTheme)
        assertFalse(BattleVisualTheme.COOLRAY_BLACKLINE.isLightTheme)
        assertFalse(BattleVisualTheme.LIQUID_GLASS.isLightTheme)
        assertEquals(Color(0xFF000000), BattleVisualTheme.AMOLED_STEALTH.background)
        assertEquals(BattleVisualTheme.COOLRAY_BLACKLINE, BattleVisualTheme.fromId("unknown_id"))
        assertEquals(BattleVisualTheme.LIQUID_GLASS, BattleVisualTheme.fromId("liquid_glass"))
    }

    @Test
    fun accentPresetMapsBijectivelyToCoreVisualThemes() {
        BattleAccentPreset.entries.forEach { preset ->
            val mapped = BattleVisualTheme.fromAccentPreset(preset)
            assertEquals(preset, mapped.linkedAccentPreset)
        }
    }

    @Test
    fun liquidGlassSolidModeDisablesBlurAndSpecularForOpaqueReadability() {
        val solidTokens = resolveLiquidGlassTokens(
            glass = LiquidGlassSettings(usageLevel = GlassUsageLevel.SOLID),
            isLightTheme = false
        )
        assertEquals(0.dp, solidTokens.frostedPanel.backdropBlurRadius)
        assertEquals(0f, solidTokens.frostedPanel.innerGlowAlpha, 0.0001f)
        assertEquals(0f, solidTokens.frostedPanel.topSpecularAlpha, 0.0001f)
        assertEquals(0f, solidTokens.frostedPanel.causticAlpha, 0.0001f)
        assertTrue(solidTokens.frostedPanel.fillTopAlpha >= 0.95f)
        assertFalse(LiquidGlassSettings(usageLevel = GlassUsageLevel.SOLID).isGlassEnabled)
    }

    @Test
    fun liquidGlassFullExceedsMinimalInOpticalIntensityAndPreservesLightContrastFloor() {
        val fullDark = resolveLiquidGlassTokens(
            glass = LiquidGlassSettings(
                usageLevel = GlassUsageLevel.FULL,
                glassIntensity = 0.9f,
                transparency = 0.7f,
                reflectionIntensity = 0.9f,
                edgeHighlight = 0.9f
            ),
            isLightTheme = false
        )
        val minimalDark = resolveLiquidGlassTokens(
            glass = LiquidGlassSettings(
                usageLevel = GlassUsageLevel.MINIMAL,
                glassIntensity = 0.35f,
                transparency = 0.25f,
                reflectionIntensity = 0.35f,
                edgeHighlight = 0.35f
            ),
            isLightTheme = false
        )
        assertTrue(fullDark.frostedPanel.topSpecularAlpha > minimalDark.frostedPanel.topSpecularAlpha)
        assertTrue(fullDark.frostedPanel.innerGlowAlpha > minimalDark.frostedPanel.innerGlowAlpha)
        assertTrue(fullDark.frostedPanel.fillTopAlpha >= 0.34f)

        val lightGlass = resolveLiquidGlassTokens(
            glass = LiquidGlassSettings(usageLevel = GlassUsageLevel.FULL, transparency = 1.0f),
            isLightTheme = true
        )
        assertTrue(lightGlass.frostedPanel.fillTopAlpha >= 0.66f)
        assertTrue(lightGlass.frostedPanel.fillBottomAlpha >= 0.78f)
    }

    @Test
    fun readableOnColorAdaptsToDarkAndLightBackgrounds() {
        val onLight = computeReadableOnColor(Color(0xFFF8FAFC))
        val onDark = computeReadableOnColor(Color(0xFF0A0B0D))
        assertEquals(Color(0xFF0A0D12), onLight)
        assertEquals(GlacierWhite, onDark)
    }

    @Test
    fun lightAndDarkColorSchemesResolveCleanly() {
        val lightScheme = coolrayBattleColorScheme(
            customization = UiCustomizationConfig(visualTheme = BattleVisualTheme.MINIMAL_DAYLIGHT)
        )
        val darkScheme = coolrayBattleColorScheme(
            customization = UiCustomizationConfig(visualTheme = BattleVisualTheme.LIQUID_GLASS)
        )
        assertEquals(BattleVisualTheme.MINIMAL_DAYLIGHT.background, lightScheme.background)
        assertEquals(BattleVisualTheme.LIQUID_GLASS.background, darkScheme.background)
        assertTrue(lightScheme.onBackground != GlacierWhite)
        assertEquals(GlacierWhite, darkScheme.onBackground)
    }

    @Test
    fun customHexParsingAndFormattingHandleValidAndInvalidInputs() {
        assertEquals(0xFFE25A1CL, StudioAccentPalette.parseHexOrNull("#E25A1C"))
        assertEquals(0xFFE25A1CL, StudioAccentPalette.parseHexOrNull("e25a1c"))
        assertEquals(0xFF5EB8FFL, StudioAccentPalette.parseHexOrNull("0xFF5EB8FF"))
        assertNull(StudioAccentPalette.parseHexOrNull("#12345"))
        assertNull(StudioAccentPalette.parseHexOrNull("ZZZZZZ"))
        assertEquals("#5EB8FF", StudioAccentPalette.formatHex(0xFF5EB8FFL))
        assertTrue(StudioAccentPalette.presets.size >= 8)
    }

    @Test
    fun typographyShapesAndMotionRespectCustomizationAndAccessibility() {
        val scaled = resolveScaledTypography(CoolrayTypography, 1.2f)
        assertTrue(scaled.bodyMedium.fontSize.value > CoolrayTypography.bodyMedium.fontSize.value)
        val clampedHigh = resolveScaledTypography(CoolrayTypography, 4.0f)
        assertEquals(CoolrayTypography.bodyMedium.fontSize.value * 1.25f, clampedHigh.bodyMedium.fontSize.value, 0.05f)

        assertNotNull(resolveCoolrayShapes(CornerRadiusStyle.SHARP))
        assertNotNull(resolveBattleShapes(CornerRadiusStyle.PILL))

        assertEquals(0, resolveMotionDuration(220, AnimationIntensity.FULL, reducedMotion = true))
        assertEquals(0, resolveMotionDuration(220, AnimationIntensity.REDUCED, reducedMotion = false))
        assertEquals(220, resolveMotionDuration(220, AnimationIntensity.FULL, reducedMotion = false))
        assertTrue(resolveMotionDuration(220, AnimationIntensity.SUBTLE, reducedMotion = false) < 220)
    }

    @Test
    fun battlePreferencesProjectsToUiCustomizationConfigAccurately() {
        val prefs = BattlePreferences(
            visualThemeId = BattleVisualTheme.CUSTOM_STUDIO.id,
            glassUsageLevel = GlassUsageLevel.FULL,
            glassIntensity = 0.85f,
            glassTransparency = 0.55f,
            glassReflection = 0.80f,
            glassEdgeHighlight = 0.78f,
            glassTintHex = 0xFF1A2B42L,
            cornerRadiusStyle = CornerRadiusStyle.SOFT,
            uiDensityMode = UiDensityMode.COMFORTABLE,
            uiFontScale = 1.1f,
            navigationStyle = NavigationChromeStyle.ADAPTIVE_RAIL,
            animationIntensity = AnimationIntensity.SUBTLE,
            customAccentHex = 0xFF22D3EEL,
            customSurfaceHex = 0xFF111428L,
            colorOverrideLocked = true,
            reducedMotion = false
        )
        val config: UiCustomizationConfig = prefs.toUiCustomizationConfig()
        assertEquals(BattleVisualTheme.CUSTOM_STUDIO, config.visualTheme)
        assertEquals(GlassUsageLevel.FULL, config.glass.usageLevel)
        assertEquals(Color(0xFF22D3EEL), config.effectiveAccentColor)
        assertEquals(Color(0xFF111428L), config.effectiveSurfaceColor)
        assertEquals(NavigationChromeStyle.ADAPTIVE_RAIL, config.navigationStyle)
        assertEquals(20.dp, config.cardPadding)
        assertEquals(6, StudioDesignPreset.entries.size)
    }

    @Test
    fun multilingualStringResourcesHaveFullKeyParityAcrossEnFrAndAr() {
        val resDir = listOf(
            File("src/main/res"),
            File("app/src/main/res")
        ).firstOrNull { it.isDirectory }
        assertNotNull("Android res directory should be discoverable from unit test cwd", resDir)
        val baseDir = resDir!!

        val keyRegex = Regex("""<string\s+name="([^"]+)"""")
        fun extractKeys(relativePath: String): Set<String> {
            val file = File(baseDir, relativePath)
            assertTrue("Expected string resource file: ${file.path}", file.exists())
            return keyRegex.findAll(file.readText()).map { it.groupValues[1] }.toSet()
        }

        val enKeys = extractKeys("values/strings.xml")
        val frKeys = extractKeys("values-fr/strings.xml")
        val arKeys = extractKeys("values-ar/strings.xml")

        assertTrue("English strings must not be empty", enKeys.isNotEmpty())
        assertEquals("French strings missing keys vs English: ${enKeys - frKeys}", emptySet<String>(), enKeys - frKeys)
        assertEquals("Arabic strings missing keys vs English: ${enKeys - arKeys}", emptySet<String>(), enKeys - arKeys)
    }
}
