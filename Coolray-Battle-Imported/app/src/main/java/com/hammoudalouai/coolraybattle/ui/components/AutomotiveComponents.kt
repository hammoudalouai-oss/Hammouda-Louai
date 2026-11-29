package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.core.capabilities.CapabilityStatus
import com.hammoudalouai.coolraybattle.core.capabilities.OperatingMode
import com.hammoudalouai.coolraybattle.ui.theme.GraphiteSurface
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.ObsidianCanvas
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemo
import com.hammoudalouai.coolraybattle.ui.theme.StatusDemoContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusFaultContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusUnavailable
import com.hammoudalouai.coolraybattle.ui.theme.StatusUnavailableContainer
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerifiedContainer
import com.hammoudalouai.coolraybattle.ui.theme.TitaniumElevated
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.uiCustomization
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AutomotiveCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val isCustomAccent = borderColor != MaterialTheme.colorScheme.outline && borderColor != HairlineBorder
    val useCustomBg = containerColor != MaterialTheme.colorScheme.surface
    val cardPadding = MaterialTheme.uiCustomization.cardPadding
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        variant = LiquidGlassVariant.FROSTED_PANEL,
        shape = MaterialTheme.shapes.large,
        accentGlowColor = if (isCustomAccent) borderColor else null,
        containerTintOverride = if (useCustomBg) containerColor else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            content = content
        )
    }
}

@Composable
fun OperatingModePill(
    mode: OperatingMode,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (bg, fg, dot) = when (mode) {
        OperatingMode.UNIVERSAL_STANDALONE -> Triple(StatusUnavailableContainer, MaterialTheme.colorScheme.onSurface, StatusUnavailable)
        OperatingMode.DEMO_SIMULATED -> Triple(StatusDemoContainer, StatusDemo, StatusDemo)
        OperatingMode.CONNECTED_VERIFIED -> Triple(StatusVerifiedContainer, StatusVerified, StatusVerified)
    }
    LiquidGlassSurface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .testTag("operating_mode_pill"),
        variant = LiquidGlassVariant.FLOATING_CAPSULE,
        shape = CircleShape,
        accentGlowColor = dot,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Text(
                text = mode.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun CapabilityStatusBadge(
    status: CapabilityStatus,
    modifier: Modifier = Modifier
) {
    val fg = when (status) {
        CapabilityStatus.SUPPORTED -> StatusVerified
        CapabilityStatus.PERMISSION_DENIED -> StatusFault
        CapabilityStatus.UNSUPPORTED -> StatusFault
        CapabilityStatus.DISCONNECTED -> StatusDemo
        CapabilityStatus.NOT_YET_TESTED -> StatusUnavailable
    }
    LiquidGlassSurface(
        modifier = modifier,
        variant = LiquidGlassVariant.REFRACTIVE_TILE,
        shape = RoundedCornerShape(8.dp),
        accentGlowColor = fg,
        elevationOverride = 3.dp
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Implements the mandatory window & sunroof gesture model:
 * - Hold Open / Hold Close: moves continuously while finger remains pressed
 * - Release finger: immediately stops movement
 * - Double-tap card: requests full open or full closed
 */
@Composable
fun HoldMoveApertureCard(
    title: String,
    openPercent: Float,
    modeTag: String,
    isDemoMode: Boolean,
    testTagPrefix: String,
    onHoldStart: (openDirection: Boolean) -> Unit,
    onHoldStop: () -> Unit,
    onDoubleTapFull: () -> Unit,
    modifier: Modifier = Modifier,
    stageLabel: String? = null
) {
    val pctInt = (openPercent * 100f).roundToInt()
    val accent = if (isDemoMode) StatusDemo else MaterialTheme.colorScheme.primary

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapFull() }
                )
            },
        variant = LiquidGlassVariant.REFRACTIVE_TILE,
        shape = MaterialTheme.shapes.large,
        accentGlowColor = accent
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Double-tap Express Open/Close  •  $modeTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.battleColors.slateTelemetry
                    )
                }
                Text(
                    text = stageLabel ?: "$pctInt%",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { openPercent.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.background
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HoldActionButton(
                    label = "HOLD CLOSE",
                    accentColor = accent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_hold_close"),
                    onPressStart = { onHoldStart(false) },
                    onPressEnd = onHoldStop
                )
                HoldActionButton(
                    label = "HOLD OPEN",
                    accentColor = accent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_hold_open"),
                    onPressStart = { onHoldStart(true) },
                    onPressEnd = onHoldStop
                )
            }
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit
) {
    var isHolding by remember { mutableStateOf(false) }
    LiquidGlassSurface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        onPressStart()
                        try {
                            tryAwaitRelease()
                        } finally {
                            isHolding = false
                            onPressEnd()
                        }
                    }
                )
            },
        variant = if (isHolding) LiquidGlassVariant.AGENTIC_GLOW else LiquidGlassVariant.FLOATING_CAPSULE,
        shape = RoundedCornerShape(14.dp),
        accentGlowColor = if (isHolding) accentColor else null
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Elegant, skippable, sub-1-second startup brand reveal featuring the official creator signature.
 * Never blocks Android system functions and auto-dismisses smoothly.
 */
@Composable
fun StartupBrandReveal(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(900L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        LiquidGlassBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
                .testTag("startup_brand_reveal")
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                variant = LiquidGlassVariant.AGENTIC_GLOW,
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 40.dp, vertical = 30.dp)
                ) {
                    AgenticPulseOrb(size = 34.dp, active = true, animated = true)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "COOLRAY BATTLE",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.creator_attribution),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                        color = MaterialTheme.battleColors.slateTelemetry
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "AGENTIC LIQUID GLASS  •  TAP TO ENTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.battleColors.slateTelemetry.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}
