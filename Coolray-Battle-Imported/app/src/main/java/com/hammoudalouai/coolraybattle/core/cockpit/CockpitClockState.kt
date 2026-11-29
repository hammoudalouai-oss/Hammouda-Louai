package com.hammoudalouai.coolraybattle.core.cockpit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Immutable snapshot of the cockpit digital clock and date.
 * Equality on these fields prevents redundant Compose recompositions.
 */
data class CockpitClockSnapshot(
    val clock24: String,
    val weekdayUpper: String,
    val monthDay: String,
    val epochMinute: Long,
    val timeZoneId: String
)

object CockpitClockHelper {

    fun msUntilNextMinute(nowMs: Long): Long {
        val remainder = Math.floorMod(nowMs, 60_000L)
        return (60_000L - remainder).coerceIn(1L, 60_000L)
    }

    fun msUntilNextSecond(nowMs: Long): Long {
        val remainder = Math.floorMod(nowMs, 1_000L)
        return (1_000L - remainder).coerceIn(1L, 1_000L)
    }

    fun snapshot(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): CockpitClockSnapshot {
        val date = Date(nowMs)
        val timeFmt = SimpleDateFormat("HH:mm", locale).apply { this.timeZone = timeZone }
        val dayFmt = SimpleDateFormat("EEEE", locale).apply { this.timeZone = timeZone }
        val dateFmt = SimpleDateFormat("MM/dd", locale).apply { this.timeZone = timeZone }
        return CockpitClockSnapshot(
            clock24 = timeFmt.format(date),
            weekdayUpper = dayFmt.format(date).uppercase(locale),
            monthDay = dateFmt.format(date),
            epochMinute = Math.floorDiv(nowMs, 60_000L),
            timeZoneId = timeZone.id
        )
    }
}

/**
 * Observes system time, timezone, and locale broadcasts plus a minute-aligned
 * coroutine fallback so the Home clock updates precisely at minute boundaries
 * without polling or unnecessary recomposition.
 */
@Composable
fun rememberCockpitClockSnapshot(): CockpitClockSnapshot {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var snapshot by remember { mutableStateOf(CockpitClockHelper.snapshot()) }

    val refreshIfChanged: () -> Unit = remember {
        {
            val next = CockpitClockHelper.snapshot()
            if (next != snapshot) {
                snapshot = next
            }
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshIfChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        context.registerReceiver(receiver, filter)

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshIfChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            refreshIfChanged()
            val waitMs = CockpitClockHelper.msUntilNextMinute(System.currentTimeMillis()) + 20L
            delay(waitMs)
        }
    }

    return snapshot
}
