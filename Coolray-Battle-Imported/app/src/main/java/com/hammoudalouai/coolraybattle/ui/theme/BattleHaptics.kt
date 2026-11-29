package com.hammoudalouai.coolraybattle.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Centralized restrained automotive haptics helper that respects the persisted user setting.
 */
object BattleHaptics {
    fun tap(haptic: HapticFeedback, enabled: Boolean) {
        if (enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun confirm(haptic: HapticFeedback, enabled: Boolean) {
        if (enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

@Composable
fun rememberBattleHapticTrigger(): (Boolean) -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled = LocalBattleHapticsEnabled.current
    return { strong ->
        if (enabled) {
            haptic.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }
}
