package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.ui.theme.battleColors

/**
 * 2026 Geely Coolray L Battle — Flyme Auto 14.6" Central Head Unit (1920×1080, 16:9) Viewport Simulator.
 *
 * Wraps the cockpit inside a floating brushed-aluminum 16:9 automotive head-unit frame and scales
 * Compose logical density to exact 14.6" automotive tablet dimensions (1120dp × 630dp), keeping
 * the hardware bezel badge cleanly above the 16:9 screen so it never overlaps the top status bar.
 */
@Composable
fun FlymeAutoHeadUnitViewport(
    simulateFlymeHu: Boolean,
    onToggleSimulateHu: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.battleColors
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPortraitHost = maxHeight > maxWidth
        if (!simulateFlymeHu || isPortraitHost) {
            Box(modifier = Modifier.fillMaxSize().background(scheme.background)) {
                content()
            }
            return@BoxWithConstraints
        }

        val hostDensity = LocalDensity.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(colors.obsidianLow, scheme.background)
                    )
                )
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("flyme_auto_hu_viewport_host"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Slim hardware dimension bar cleanly OUTSIDE the 16:9 display so it never obscures the status bar
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.obsidianGlass,
            border = BorderStroke(0.75.dp, colors.glassHairline),
            modifier = Modifier
                .padding(bottom = 2.dp)
                .clickable(onClick = onToggleSimulateHu)
                .testTag("flyme_hu_dimension_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                )
                Icon(
                    imageVector = Icons.Rounded.Tablet,
                    contentDescription = null,
                    tint = colors.textTelemetry,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "FLYME AUTO 14.6\" • 1920×1080 (16:9)",
                    color = scheme.onSurface.copy(alpha = 0.82f),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "Toggle Native Fullscreen",
                    tint = colors.textTelemetry,
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        // Exact 16:9 (1920×1080) Flyme Auto Coolray Floating Display Frame
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val availWpx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val availHpx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            val huAspect = 16f / 9f
            val targetWpx: Float
            val targetHpx: Float
            if (availWpx / availHpx > huAspect) {
                targetHpx = availHpx
                targetWpx = availHpx * huAspect
            } else {
                targetWpx = availWpx
                targetHpx = availWpx / huAspect
            }

            val frameWidthDp = with(hostDensity) { targetWpx.toDp() }
            val frameHeightDp = with(hostDensity) { targetHpx.toDp() }

            // Logical 14.6" Flyme Auto tablet canvas: 1120dp × 630dp (exact 16:9 automotive density)
            val bezelPaddingPx = with(hostDensity) { 6.dp.toPx() }
            val innerWidthPx = (targetWpx - bezelPaddingPx).coerceAtLeast(1f)
            val virtualDensityScale = (innerWidthPx / FLYME_HU_LOGICAL_WIDTH_DP).coerceIn(0.65f, 3.5f)
            val virtualDensity = Density(density = virtualDensityScale, fontScale = hostDensity.fontScale)

            Box(
                modifier = Modifier
                    .width(frameWidthDp)
                    .height(frameHeightDp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.obsidianLow)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(colors.hairlineBorder, scheme.surface, colors.graphiteHighest)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(3.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(scheme.background)
                    .testTag("flyme_auto_14_6_bezel")
            ) {
                CompositionLocalProvider(LocalDensity provides virtualDensity) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
        }
    }
}

private const val FLYME_HU_LOGICAL_WIDTH_DP = 1120f
