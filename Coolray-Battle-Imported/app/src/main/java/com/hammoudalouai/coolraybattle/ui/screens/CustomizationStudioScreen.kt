package com.hammoudalouai.coolraybattle.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.data.local.BattlePreferences
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.data.local.DriveCockpitLayout
import com.hammoudalouai.coolraybattle.data.local.HomeLayoutStyle
import com.hammoudalouai.coolraybattle.ui.components.AgenticPulseOrb
import com.hammoudalouai.coolraybattle.ui.components.BattleMetricTile
import com.hammoudalouai.coolraybattle.ui.components.BattleSectionHeader
import com.hammoudalouai.coolraybattle.ui.components.BattleSliderControl
import com.hammoudalouai.coolraybattle.ui.components.BattleStatusPill
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassSurface
import com.hammoudalouai.coolraybattle.ui.components.LiquidGlassVariant
import com.hammoudalouai.coolraybattle.ui.theme.AnimationIntensity
import com.hammoudalouai.coolraybattle.ui.theme.BattleVisualTheme
import com.hammoudalouai.coolraybattle.ui.theme.CornerRadiusStyle
import com.hammoudalouai.coolraybattle.ui.theme.GlassUsageLevel
import com.hammoudalouai.coolraybattle.ui.theme.LiquidGlassSettings
import com.hammoudalouai.coolraybattle.ui.theme.NavigationChromeStyle
import com.hammoudalouai.coolraybattle.ui.theme.StudioAccentPalette
import com.hammoudalouai.coolraybattle.ui.theme.StudioDesignPreset
import com.hammoudalouai.coolraybattle.ui.theme.UiCustomizationConfig
import com.hammoudalouai.coolraybattle.ui.theme.UiDensityMode
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.battleShapes
import com.hammoudalouai.coolraybattle.ui.theme.computeReadableOnColor
import com.hammoudalouai.coolraybattle.ui.theme.rememberBattleHapticTrigger
import kotlin.math.roundToInt

private enum class StudioTab(val labelRes: Int, val icon: ImageVector) {
    THEMES(R.string.studio_tab_themes, Icons.Rounded.AutoAwesome),
    GLASS(R.string.studio_tab_glass, Icons.Rounded.Layers),
    COLORS(R.string.studio_tab_colors, Icons.Rounded.ColorLens),
    LAYOUT(R.string.studio_tab_layout, Icons.Rounded.DashboardCustomize),
    STYLE(R.string.studio_tab_motion, Icons.Rounded.Tune),
    PROFILES(R.string.studio_tab_profiles, Icons.Rounded.Style)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationStudioScreen(
    preferences: BattlePreferences,
    customization: UiCustomizationConfig,
    onSelectVisualTheme: (BattleVisualTheme) -> Unit,
    onUpdateGlass: (LiquidGlassSettings) -> Unit,
    onSetCustomAccent: (Long?, Boolean) -> Unit,
    onSetCustomSurface: (Long?) -> Unit,
    onSetCornerStyle: (CornerRadiusStyle) -> Unit,
    onSetDensityMode: (UiDensityMode) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetNavigationStyle: (NavigationChromeStyle) -> Unit,
    onSetAnimationIntensity: (AnimationIntensity) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetHomeLayoutStyle: (HomeLayoutStyle) -> Unit,
    onSetCockpitPersonality: (CockpitPersonality) -> Unit,
    onSetDriveCockpitLayout: (DriveCockpitLayout) -> Unit,
    onSetHomeWidgetOrder: (List<String>) -> Unit,
    onSetHomeWidgetHidden: (String, Boolean) -> Unit,
    onSetDrawerColumns: (Int) -> Unit,
    onApplyStudioPreset: (StudioDesignPreset) -> Unit,
    onSaveCustomProfile: (String, Long, String) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(StudioTab.THEMES) }
    val haptic = rememberBattleHapticTrigger()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("customization_studio_screen")
    ) {
        val isWide = maxWidth >= 780.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left sticky Live Cockpit Preview & Quick Reset pane
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BattleSectionHeader(
                        eyebrow = "COOLRAY OS • DESIGN ENGINE",
                        title = stringResource(R.string.studio_title),
                        subtitle = stringResource(R.string.studio_subtitle)
                    )
                    LiveCockpitPreviewCard(customization = customization, preferences = preferences)
                    StudioQuickResetBar(
                        onResetDefaults = {
                            haptic(true)
                            onResetDefaults()
                        }
                    )
                }

                // Right scrollable Studio Tabs & Controls
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioTabStrip(
                        activeTab = activeTab,
                        onSelectTab = { haptic(true); activeTab = it }
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            StudioTabContent(
                                activeTab = activeTab,
                                preferences = preferences,
                                customization = customization,
                                onSelectVisualTheme = onSelectVisualTheme,
                                onUpdateGlass = onUpdateGlass,
                                onSetCustomAccent = onSetCustomAccent,
                                onSetCustomSurface = onSetCustomSurface,
                                onSetCornerStyle = onSetCornerStyle,
                                onSetDensityMode = onSetDensityMode,
                                onSetFontScale = onSetFontScale,
                                onSetNavigationStyle = onSetNavigationStyle,
                                onSetAnimationIntensity = onSetAnimationIntensity,
                                onSetHapticsEnabled = onSetHapticsEnabled,
                                onSetHomeLayoutStyle = onSetHomeLayoutStyle,
                                onSetCockpitPersonality = onSetCockpitPersonality,
                                onSetDriveCockpitLayout = onSetDriveCockpitLayout,
                                onSetHomeWidgetOrder = onSetHomeWidgetOrder,
                                onSetHomeWidgetHidden = onSetHomeWidgetHidden,
                                onSetDrawerColumns = onSetDrawerColumns,
                                onApplyStudioPreset = onApplyStudioPreset,
                                onSaveCustomProfile = onSaveCustomProfile,
                                onResetDefaults = onResetDefaults
                            )
                        }
                    }
                }
            }
        } else {
            // Adaptive Portrait Layout: Live Preview + Horizontally Scrollable Tabs + Controls
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    BattleSectionHeader(
                        eyebrow = "COOLRAY OS • DESIGN ENGINE",
                        title = stringResource(R.string.studio_title),
                        subtitle = stringResource(R.string.studio_subtitle)
                    )
                }
                item {
                    LiveCockpitPreviewCard(customization = customization, preferences = preferences)
                }
                item {
                    StudioTabStrip(
                        activeTab = activeTab,
                        onSelectTab = { haptic(true); activeTab = it }
                    )
                }
                item {
                    StudioTabContent(
                        activeTab = activeTab,
                        preferences = preferences,
                        customization = customization,
                        onSelectVisualTheme = onSelectVisualTheme,
                        onUpdateGlass = onUpdateGlass,
                        onSetCustomAccent = onSetCustomAccent,
                        onSetCustomSurface = onSetCustomSurface,
                        onSetCornerStyle = onSetCornerStyle,
                        onSetDensityMode = onSetDensityMode,
                        onSetFontScale = onSetFontScale,
                        onSetNavigationStyle = onSetNavigationStyle,
                        onSetAnimationIntensity = onSetAnimationIntensity,
                        onSetHapticsEnabled = onSetHapticsEnabled,
                        onSetHomeLayoutStyle = onSetHomeLayoutStyle,
                        onSetCockpitPersonality = onSetCockpitPersonality,
                        onSetDriveCockpitLayout = onSetDriveCockpitLayout,
                        onSetHomeWidgetOrder = onSetHomeWidgetOrder,
                        onSetHomeWidgetHidden = onSetHomeWidgetHidden,
                        onSetDrawerColumns = onSetDrawerColumns,
                        onApplyStudioPreset = onApplyStudioPreset,
                        onSaveCustomProfile = onSaveCustomProfile,
                        onResetDefaults = onResetDefaults
                    )
                }
                item {
                    StudioQuickResetBar(
                        onResetDefaults = {
                            haptic(true)
                            onResetDefaults()
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LiveCockpitPreviewCard(
    customization: UiCustomizationConfig,
    preferences: BattlePreferences
) {
    val colors = MaterialTheme.battleColors
    val accent = MaterialTheme.colorScheme.primary
    val vt = customization.visualTheme

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_live_preview_card"),
        variant = LiquidGlassVariant.AGENTIC_GLOW,
        shape = MaterialTheme.battleShapes.heroStage,
        accentGlowColor = accent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (vt.isLightTheme) 0.14f else 0.22f),
                            colors.liquidAgenticCyan.copy(alpha = if (vt.isLightTheme) 0.12f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
                .padding(customization.cardPadding)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(customization.itemSpacing)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AgenticPulseOrb(size = 22.dp, active = true, animated = true)
                        Column {
                            Text(
                                text = stringResource(R.string.studio_live_preview),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = colors.textTelemetry
                            )
                            Text(
                                text = vt.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    BattleStatusPill(
                        label = customization.glass.usageLevel.label,
                        dotColor = accent
                    )
                }

                // Live interactive nested glass tiles reflecting corner radius, density, typography & glass sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BattleMetricTile(
                        label = "Glass",
                        value = "${(customization.glass.glassIntensity * 100f).roundToInt()}",
                        unit = "%",
                        statusColor = accent,
                        icon = Icons.Rounded.Layers,
                        modifier = Modifier.weight(1f)
                    )
                    BattleMetricTile(
                        label = "Scale",
                        value = "${(customization.fontScale * 100f).roundToInt()}",
                        unit = "%",
                        statusColor = colors.liquidAgenticCyan,
                        icon = Icons.Rounded.Speed,
                        modifier = Modifier.weight(1f)
                    )
                }

                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LiquidGlassVariant.FLOATING_CAPSULE,
                    shape = MaterialTheme.battleShapes.controlTile
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${customization.navigationStyle.label} • ${customization.densityMode.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${customization.cornerRadiusStyle.label} corners • ${customization.animationIntensity.label} motion • ${preferences.homeLayoutStyle.name.replace("_", " ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTelemetry,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabStrip(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            LiquidGlassSurface(
                onClick = { onSelectTab(tab) },
                variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.REFRACTIVE_TILE,
                shape = CircleShape,
                accentGlowColor = if (selected) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("studio_tab_${tab.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.battleColors.textTelemetry,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.battleColors.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioTabContent(
    activeTab: StudioTab,
    preferences: BattlePreferences,
    customization: UiCustomizationConfig,
    onSelectVisualTheme: (BattleVisualTheme) -> Unit,
    onUpdateGlass: (LiquidGlassSettings) -> Unit,
    onSetCustomAccent: (Long?, Boolean) -> Unit,
    onSetCustomSurface: (Long?) -> Unit,
    onSetCornerStyle: (CornerRadiusStyle) -> Unit,
    onSetDensityMode: (UiDensityMode) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetNavigationStyle: (NavigationChromeStyle) -> Unit,
    onSetAnimationIntensity: (AnimationIntensity) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetHomeLayoutStyle: (HomeLayoutStyle) -> Unit,
    onSetCockpitPersonality: (CockpitPersonality) -> Unit,
    onSetDriveCockpitLayout: (DriveCockpitLayout) -> Unit,
    onSetHomeWidgetOrder: (List<String>) -> Unit,
    onSetHomeWidgetHidden: (String, Boolean) -> Unit,
    onSetDrawerColumns: (Int) -> Unit,
    onApplyStudioPreset: (StudioDesignPreset) -> Unit,
    onSaveCustomProfile: (String, Long, String) -> Unit,
    onResetDefaults: () -> Unit
) {
    val haptic = rememberBattleHapticTrigger()
    val colors = MaterialTheme.battleColors

    when (activeTab) {
        StudioTab.THEMES -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BattleVisualTheme.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { theme ->
                            val selected = customization.visualTheme == theme
                            LiquidGlassSurface(
                                onClick = { haptic(true); onSelectVisualTheme(theme) },
                                variant = if (selected) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FROSTED_PANEL,
                                shape = MaterialTheme.battleShapes.cockpitPanel,
                                accentGlowColor = if (selected) theme.primaryAccent else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_theme_${theme.id.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.background)
                                                    .border(1.dp, theme.borderColor, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.primaryAccent)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.secondaryAccent)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (theme.isLightTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (theme.isLightTheme) "Light theme" else "Dark theme",
                                            tint = if (selected) theme.primaryAccent else colors.textTelemetry,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = theme.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = theme.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTelemetry,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        StudioTab.GLASS -> {
            val g = customization.glass
            val slidersEnabled = g.usageLevel != GlassUsageLevel.SOLID
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                variant = LiquidGlassVariant.FROSTED_PANEL,
                shape = MaterialTheme.battleShapes.cockpitPanel
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.studio_glass_usage),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTelemetry
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassUsageLevel.entries.forEach { level ->
                            FilterChip(
                                selected = g.usageLevel == level,
                                onClick = {
                                    haptic(true)
                                    onUpdateGlass(g.copy(usageLevel = level))
                                },
                                label = { Text(level.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("studio_glass_level_${level.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = g.usageLevel.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTelemetry
                    )

                    HorizontalDivider(color = colors.subtleDivider)

                    BattleSliderControl(
                        label = stringResource(R.string.studio_glass_intensity),
                        valueText = "${(g.glassIntensity * 100f).roundToInt()}%",
                        value = g.glassIntensity,
                        enabled = slidersEnabled,
                        onValueChange = { onUpdateGlass(g.copy(glassIntensity = it)) }
                    )
                    BattleSliderControl(
                        label = stringResource(R.string.studio_glass_transparency),
                        valueText = "${(g.transparency * 100f).roundToInt()}%",
                        value = g.transparency,
                        enabled = slidersEnabled,
                        onValueChange = { onUpdateGlass(g.copy(transparency = it)) }
                    )
                    BattleSliderControl(
                        label = stringResource(R.string.studio_glass_reflection),
                        valueText = "${(g.reflectionIntensity * 100f).roundToInt()}%",
                        value = g.reflectionIntensity,
                        enabled = slidersEnabled,
                        onValueChange = { onUpdateGlass(g.copy(reflectionIntensity = it)) }
                    )
                    BattleSliderControl(
                        label = stringResource(R.string.studio_glass_edge),
                        valueText = "${(g.edgeHighlight * 100f).roundToInt()}%",
                        value = g.edgeHighlight,
                        enabled = slidersEnabled,
                        onValueChange = { onUpdateGlass(g.copy(edgeHighlight = it)) }
                    )

                    HorizontalDivider(color = colors.subtleDivider)

                    Text(
                        text = stringResource(R.string.studio_glass_tint),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTelemetry
                    )
                    val glassTints = remember {
                        listOf<Pair<String, Long?>>(
                            "Auto" to null,
                            "Quartz" to 0xFF1A2B42L,
                            "Obsidian" to 0xFF14161BL,
                            "Sapphire" to 0xFF10243EL,
                            "Bronze" to 0xFF282018L,
                            "Emerald" to 0xFF122723L
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        glassTints.forEach { (label, hex) ->
                            FilterChip(
                                selected = g.tintHex == hex,
                                onClick = {
                                    haptic(true)
                                    onUpdateGlass(g.copy(tintHex = hex))
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        StudioTab.COLORS -> {
            var hexInput by rememberSaveable(customization.customAccentHex) {
                mutableStateOf(
                    customization.customAccentHex?.let { StudioAccentPalette.formatHex(it) } ?: "#E25A1C"
                )
            }
            var hexError by remember { mutableStateOf(false) }

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                variant = LiquidGlassVariant.FROSTED_PANEL,
                shape = MaterialTheme.battleShapes.cockpitPanel
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.studio_accent_color),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTelemetry
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioAccentPalette.presets.forEach { swatch ->
                            val selected = customization.customAccentHex == swatch.hex && customization.colorOverrideLocked
                            val swatchColor = Color(swatch.hex)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else colors.hairlineBorder,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        haptic(true)
                                        hexInput = StudioAccentPalette.formatHex(swatch.hex)
                                        hexError = false
                                        onSetCustomAccent(swatch.hex, true)
                                    }
                                    .testTag("studio_swatch_${swatch.name.lowercase().replace(" ", "_")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = swatch.name,
                                        tint = computeReadableOnColor(swatchColor),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = {
                                hexInput = it
                                hexError = false
                            },
                            label = { Text(stringResource(R.string.studio_custom_hex_hint)) },
                            isError = hexError,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = StudioAccentPalette.parseHexOrNull(hexInput)
                                if (parsed != null) {
                                    haptic(true)
                                    hexError = false
                                    onSetCustomAccent(parsed, true)
                                } else {
                                    hexError = true
                                }
                            },
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Text(stringResource(R.string.studio_apply_hex), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.studio_lock_color),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = customization.colorOverrideLocked,
                            onCheckedChange = { locked ->
                                haptic(true)
                                onSetCustomAccent(
                                    if (locked) customization.customAccentHex ?: StudioAccentPalette.presets.first().hex else null,
                                    locked
                                )
                            }
                        )
                    }

                    HorizontalDivider(color = colors.subtleDivider)

                    Text(
                        text = "CUSTOM STUDIO SURFACE BASE",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textTelemetry
                    )
                    val surfacePresets = remember {
                        listOf<Pair<String, Long?>>(
                            "Default" to null,
                            "Midnight Slate" to 0xFF141923L,
                            "Carbon Matte" to 0xFF18181BL,
                            "Deep Navy" to 0xFF101B2DL,
                            "Forest Ink" to 0xFF11201CL
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        surfacePresets.forEach { (label, hex) ->
                            FilterChip(
                                selected = customization.customSurfaceHex == hex,
                                onClick = {
                                    haptic(true)
                                    if (hex != null && customization.visualTheme != BattleVisualTheme.CUSTOM_STUDIO) {
                                        onSelectVisualTheme(BattleVisualTheme.CUSTOM_STUDIO)
                                    }
                                    onSetCustomSurface(hex)
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        StudioTab.LAYOUT -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LiquidGlassVariant.FROSTED_PANEL,
                    shape = MaterialTheme.battleShapes.cockpitPanel
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.studio_nav_chrome), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NavigationChromeStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = customization.navigationStyle == style,
                                    onClick = { haptic(true); onSetNavigationStyle(style) },
                                    label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("studio_nav_${style.name.lowercase()}")
                                )
                            }
                        }
                        Text(customization.navigationStyle.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textTelemetry)

                        HorizontalDivider(color = colors.subtleDivider)

                        Text(stringResource(R.string.studio_home_layout), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = preferences.homeLayoutStyle == HomeLayoutStyle.CINEMATIC_STAGE,
                                onClick = { haptic(true); onSetHomeLayoutStyle(HomeLayoutStyle.CINEMATIC_STAGE) },
                                label = { Text("Cinematic 3D Stage", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = preferences.homeLayoutStyle == HomeLayoutStyle.SPLIT_COCKPIT,
                                onClick = { haptic(true); onSetHomeLayoutStyle(HomeLayoutStyle.SPLIT_COCKPIT) },
                                label = { Text("3-Pane Split Cockpit", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        Text("COCKPIT PERSONALITY", style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CockpitPersonality.entries.forEach { p ->
                                FilterChip(
                                    selected = preferences.cockpitPersonality == p,
                                    onClick = { haptic(true); onSetCockpitPersonality(p) },
                                    label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("DRIVE COCKPIT LAYOUT", style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DriveCockpitLayout.entries.forEach { dl ->
                                FilterChip(
                                    selected = preferences.driveCockpitLayout == dl,
                                    onClick = { haptic(true); onSetDriveCockpitLayout(dl) },
                                    label = { Text(dl.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text("APPS DRAWER COLUMNS", style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 5, 6).forEach { cols ->
                                FilterChip(
                                    selected = preferences.drawerColumns == cols,
                                    onClick = { haptic(true); onSetDrawerColumns(cols) },
                                    label = { Text("$cols cols", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // Home Widget Strip Reordering & Visibility
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LiquidGlassVariant.FROSTED_PANEL,
                    shape = MaterialTheme.battleShapes.cockpitPanel
                ) {
                    val allKeys = listOf("CLOCK", "NAV", "MEDIA", "TELEMETRY", "APPS", "CONTROLS")
                    val ordered = (preferences.homeWidgetOrder.filter { it in allKeys } + allKeys).distinct()
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.studio_home_widgets), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                        ordered.forEachIndexed { idx, key ->
                            val label = when (key) {
                                "CLOCK" -> "Analog Clock"
                                "NAV" -> "Navigation Shortcuts"
                                "MEDIA" -> "Media Deck"
                                "TELEMETRY" -> "Telemetry & Weather Ring"
                                "APPS" -> "Pinned Quick Apps"
                                "CONTROLS" -> "Vehicle Comfort & Lighting"
                                else -> key
                            }
                            val visible = key !in preferences.hiddenHomeWidgets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            haptic(true)
                                            val next = ordered.toMutableList()
                                            val tmp = next[idx - 1]
                                            next[idx - 1] = next[idx]
                                            next[idx] = tmp
                                            onSetHomeWidgetOrder(next)
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move widget up")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < ordered.lastIndex) {
                                            haptic(true)
                                            val next = ordered.toMutableList()
                                            val tmp = next[idx + 1]
                                            next[idx + 1] = next[idx]
                                            next[idx] = tmp
                                            onSetHomeWidgetOrder(next)
                                        }
                                    },
                                    enabled = idx < ordered.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move widget down")
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = { show ->
                                        haptic(true)
                                        onSetHomeWidgetHidden(key, !show)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        StudioTab.STYLE -> {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                variant = LiquidGlassVariant.FROSTED_PANEL,
                shape = MaterialTheme.battleShapes.cockpitPanel
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(stringResource(R.string.studio_corner_radius), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerRadiusStyle.entries.forEach { corner ->
                            FilterChip(
                                selected = customization.cornerRadiusStyle == corner,
                                onClick = { haptic(true); onSetCornerStyle(corner) },
                                label = { Text(corner.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("studio_corner_${corner.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = colors.subtleDivider)

                    Text(stringResource(R.string.studio_density), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiDensityMode.entries.forEach { density ->
                            FilterChip(
                                selected = customization.densityMode == density,
                                onClick = { haptic(true); onSetDensityMode(density) },
                                label = { Text(density.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("studio_density_${density.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = colors.subtleDivider)

                    BattleSliderControl(
                        label = stringResource(R.string.studio_font_scale),
                        valueText = "${(customization.fontScale * 100f).roundToInt()}%",
                        value = customization.fontScale,
                        valueRange = 0.85f..1.25f,
                        steps = 7,
                        onValueChange = { onSetFontScale(it) }
                    )

                    HorizontalDivider(color = colors.subtleDivider)

                    Text(stringResource(R.string.studio_motion_intensity), style = MaterialTheme.typography.titleSmall, color = colors.textTelemetry)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationIntensity.entries.forEach { motion ->
                            FilterChip(
                                selected = customization.animationIntensity == motion,
                                onClick = { haptic(true); onSetAnimationIntensity(motion) },
                                label = { Text(motion.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("studio_motion_${motion.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.studio_haptics), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = preferences.hapticsEnabled,
                            onCheckedChange = { onSetHapticsEnabled(it) }
                        )
                    }
                }
            }
        }

        StudioTab.PROFILES -> {
            var customProfileName by rememberSaveable { mutableStateOf("") }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.studio_profiles_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTelemetry
                )
                StudioDesignPreset.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val isMatching = customization.visualTheme == preset.visualTheme &&
                                customization.navigationStyle == preset.navStyle &&
                                customization.cornerRadiusStyle == preset.cornerStyle
                            LiquidGlassSurface(
                                onClick = { haptic(true); onApplyStudioPreset(preset) },
                                variant = if (isMatching) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FROSTED_PANEL,
                                shape = MaterialTheme.battleShapes.cockpitPanel,
                                accentGlowColor = if (isMatching) preset.visualTheme.primaryAccent else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_preset_${preset.id.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(preset.visualTheme.primaryAccent)
                                        )
                                    }
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTelemetry,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LiquidGlassVariant.FROSTED_PANEL,
                    shape = MaterialTheme.battleShapes.cockpitPanel
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.studio_save_custom_profile),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textTelemetry
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customProfileName,
                                onValueChange = { customProfileName = it },
                                label = { Text("Profile Name (e.g. Night Cruise)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    haptic(true)
                                    val accent = customization.customAccentHex
                                        ?: ((customization.effectiveAccentColor.value shr 32) and 0xFFFFFFFFUL).toLong()
                                    onSaveCustomProfile(
                                        customProfileName.ifBlank { customization.visualTheme.displayName },
                                        accent,
                                        preferences.showroomLighting.name
                                    )
                                    customProfileName = ""
                                },
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioQuickResetBar(onResetDefaults: () -> Unit) {
    OutlinedButton(
        onClick = onResetDefaults,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("studio_reset_defaults_btn")
    ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.studio_reset_defaults), style = MaterialTheme.typography.labelMedium)
    }
}
