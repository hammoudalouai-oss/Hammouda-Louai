package com.hammoudalouai.coolraybattle.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Pure threshold & geometry configuration for launcher gesture recognition.
 * Kept unit-testable outside Compose runtime.
 */
data class GestureRecognitionConfig(
    val swipeThresholdPx: Float,
    val edgeZonePx: Float,
    val topSafeZonePx: Float = 0f,
    val bottomSafeZonePx: Float = 0f,
    val directionDominanceRatio: Float = 1.65f
)

/**
 * Pure classifier for drag-based launcher gestures (`LEFT_EDGE`, `RIGHT_EDGE`, `SWIPE_UP`, `SWIPE_DOWN`).
 * Uses explicit launcher safe zones so touches starting inside the 3D vehicle area or interactive widgets
 * never trigger launcher navigation regardless of swipe speed or duration.
 */
object LauncherGestureRecognizer {

    fun isInVerticalSafeZone(
        startY: Float,
        containerHeightPx: Float,
        config: GestureRecognitionConfig,
        isSwipeUp: Boolean
    ): Boolean {
        if (containerHeightPx <= 0f) return false
        return if (isSwipeUp) {
            config.bottomSafeZonePx > 0f && startY >= (containerHeightPx - config.bottomSafeZonePx)
        } else {
            config.topSafeZonePx > 0f && startY <= config.topSafeZonePx
        }
    }

    fun classifyDragGesture(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        containerWidthPx: Float,
        containerHeightPx: Float,
        pointerCount: Int,
        cancelled: Boolean,
        config: GestureRecognitionConfig,
        mappings: Map<LauncherGestureSlot, GestureTargetAction>
    ): LauncherGestureSlot? {
        if (cancelled || pointerCount > 1) return null

        val dx = endX - startX
        val dy = endY - startY
        val absDx = abs(dx)
        val absDy = abs(dy)

        // 1. Edge swipes (only if mapped to an active action so system edge nav isn't shadowed unnecessarily)
        val leftMapped = (mappings[LauncherGestureSlot.LEFT_EDGE] ?: GestureTargetAction.NONE) != GestureTargetAction.NONE
        if (leftMapped &&
            startX <= config.edgeZonePx &&
            dx >= config.swipeThresholdPx &&
            absDx >= absDy * config.directionDominanceRatio
        ) {
            return LauncherGestureSlot.LEFT_EDGE
        }

        val rightMapped = (mappings[LauncherGestureSlot.RIGHT_EDGE] ?: GestureTargetAction.NONE) != GestureTargetAction.NONE
        if (rightMapped &&
            containerWidthPx > 0f &&
            startX >= (containerWidthPx - config.edgeZonePx) &&
            dx <= -config.swipeThresholdPx &&
            absDx >= absDy * config.directionDominanceRatio
        ) {
            return LauncherGestureSlot.RIGHT_EDGE
        }

        // 2. Vertical swipes: ONLY originate from the top/bottom launcher safe areas, never from the 3D vehicle area.
        if (absDy >= config.swipeThresholdPx &&
            absDy >= absDx * config.directionDominanceRatio
        ) {
            return if (dy < 0f) {
                val upMapped = (mappings[LauncherGestureSlot.SWIPE_UP] ?: GestureTargetAction.NONE) != GestureTargetAction.NONE
                if (upMapped && isInVerticalSafeZone(startY, containerHeightPx, config, isSwipeUp = true)) {
                    LauncherGestureSlot.SWIPE_UP
                } else {
                    null
                }
            } else {
                val downMapped = (mappings[LauncherGestureSlot.SWIPE_DOWN] ?: GestureTargetAction.NONE) != GestureTargetAction.NONE
                if (downMapped && isInVerticalSafeZone(startY, containerHeightPx, config, isSwipeUp = false)) {
                    LauncherGestureSlot.SWIPE_DOWN
                } else {
                    null
                }
            }
        }

        return null
    }

    fun resolveAction(
        slot: LauncherGestureSlot?,
        mappings: Map<LauncherGestureSlot, GestureTargetAction>
    ): GestureTargetAction? {
        if (slot == null) return null
        val action = mappings[slot] ?: GestureTargetAction.NONE
        return if (action == GestureTargetAction.NONE) null else action
    }
}

/**
 * Attaches non-interfering launcher swipe gesture detection (`SWIPE_UP`, `SWIPE_DOWN`, `LEFT_EDGE`, `RIGHT_EDGE`)
 * to the Home container. Normal taps, horizontal carousels, and horizontal 3D orbit drags pass through untouched.
 */
fun Modifier.launcherSwipeGestures(
    enabled: Boolean,
    mappings: Map<LauncherGestureSlot, GestureTargetAction>,
    onTriggerAction: (LauncherGestureSlot, GestureTargetAction) -> Unit
): Modifier = composed {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentMappings by rememberUpdatedState(mappings)
    val currentOnTrigger by rememberUpdatedState(onTriggerAction)
    val density = LocalDensity.current
    val baseConfig = androidx.compose.runtime.remember(density) {
        GestureRecognitionConfig(
            swipeThresholdPx = with(density) { 64.dp.toPx() },
            edgeZonePx = with(density) { 36.dp.toPx() },
            topSafeZonePx = with(density) { 128.dp.toPx() },
            bottomSafeZonePx = with(density) { 132.dp.toPx() },
            directionDominanceRatio = 1.65f
        )
    }

    this.pointerInput(baseConfig) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            if (!currentEnabled) return@awaitEachGesture

            val startX = down.position.x
            val startY = down.position.y
            val containerWidth = size.width.toFloat()
            val containerHeight = size.height.toFloat()
            val config = baseConfig.copy(
                topSafeZonePx = minOf(baseConfig.topSafeZonePx, containerHeight * 0.18f),
                bottomSafeZonePx = minOf(baseConfig.bottomSafeZonePx, containerHeight * 0.18f)
            )
            var anyChildConsumed = false
            var triggeredThisGesture = false

            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Final)
                if (event.changes.any { it.isConsumed && it.position != it.previousPosition }) {
                    anyChildConsumed = true
                }
                val activePointers = event.changes.count { it.pressed }
                val primaryChange = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()

                if (primaryChange == null || activePointers > 1 || anyChildConsumed) {
                    // Multi-touch (e.g. pinch) or child-owned interaction (3D stage, buttons, widgets, lists)
                    // cancels launcher swipe recognition cleanly.
                    break
                }

                if (!primaryChange.pressed) {
                    if (!triggeredThisGesture) {
                        val slot = LauncherGestureRecognizer.classifyDragGesture(
                            startX = startX,
                            startY = startY,
                            endX = primaryChange.position.x,
                            endY = primaryChange.position.y,
                            containerWidthPx = containerWidth,
                            containerHeightPx = containerHeight,
                            pointerCount = 1,
                            cancelled = false,
                            config = config,
                            mappings = currentMappings
                        )
                        val action = LauncherGestureRecognizer.resolveAction(slot, currentMappings)
                        if (slot != null && action != null) {
                            triggeredThisGesture = true
                            currentOnTrigger(slot, action)
                        }
                    }
                    break
                }

                if (!triggeredThisGesture) {
                    val slot = LauncherGestureRecognizer.classifyDragGesture(
                        startX = startX,
                        startY = startY,
                        endX = primaryChange.position.x,
                        endY = primaryChange.position.y,
                        containerWidthPx = containerWidth,
                        containerHeightPx = containerHeight,
                        pointerCount = activePointers,
                        cancelled = false,
                        config = config,
                        mappings = currentMappings
                    )
                    val action = LauncherGestureRecognizer.resolveAction(slot, currentMappings)
                    if (slot != null && action != null) {
                        triggeredThisGesture = true
                        currentOnTrigger(slot, action)
                        break
                    }
                }
            }
        }
    }
}
