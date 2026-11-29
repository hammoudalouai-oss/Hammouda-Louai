package com.hammoudalouai.coolraybattle.garage3d

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicReference

/**
 * Normalized device thermal pressure derived from Android's [PowerManager] thermal status APIs
 * (API 29+) with safe [NOMINAL] fallback on older platforms or virtualized environments.
 */
enum class ThermalLoad(val shortLabel: String, val severityRank: Int) {
    NOMINAL("COOL", 0),
    LIGHT("WARM", 1),
    MODERATE("THRM", 2),
    SEVERE("HOT", 3);

    companion object {
        fun fromAndroidThermalStatus(status: Int): ThermalLoad = when (status) {
            PowerManager.THERMAL_STATUS_NONE -> NOMINAL
            PowerManager.THERMAL_STATUS_LIGHT -> LIGHT
            PowerManager.THERMAL_STATUS_MODERATE -> MODERATE
            PowerManager.THERMAL_STATUS_SEVERE,
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> SEVERE
            else -> NOMINAL
        }
    }
}

/**
 * Real-time frame pacing health computed from rolling Choreographer intervals and GPU/CPU frame work.
 */
enum class FramePacingTier(val label: String) {
    SMOOTH_60("SMOOTH"),
    PRESSURED("PRESSURED"),
    CONSTRAINED("CONSTRAINED")
}

/**
 * Immutable runtime performance snapshot emitted by [PerformanceManager] to drive
 * [RenderQualityAdapter], [AdaptiveLodGovernor], and live cockpit telemetry pills.
 */
data class PerformanceSnapshot(
    val thermalLoad: ThermalLoad = ThermalLoad.NOMINAL,
    val framePacingTier: FramePacingTier = FramePacingTier.SMOOTH_60,
    val fps: Int = 60,
    val emaFrameTimeMs: Float = 14.0f,
    val emaFrameIntervalMs: Float = 16.6f,
    val jankRatio: Float = 0f,
    val recommendedMinFrameIntervalNs: Long = 16_000_000L
)

/**
 * Monitors Android device thermal status ([PowerManager]) and real-time 3D frame pacing
 * (rolling jank ratio + exponential moving average frame duration & vsync delta).
 *
 * Thread-safe and allocation-free on the hot [recordFrameSample] path.
 */
class PerformanceManager {

    private val _snapshot = MutableStateFlow(PerformanceSnapshot())
    val snapshot: StateFlow<PerformanceSnapshot> = _snapshot.asStateFlow()

    private val thermalLoadRef = AtomicReference(ThermalLoad.NOMINAL)
    private var powerManager: PowerManager? = null
    private var thermalListener: Any? = null

    // Zero-allocation rolling 30-frame jank window
    private val jankWindow = BooleanArray(JANK_WINDOW_SIZE)
    private var jankCursor = 0
    private var jankFilled = 0
    private var jankCount = 0

    private var emaWorkMs = 14.0f
    private var emaIntervalMs = 16.6f
    private var lastSampleFrameNs = 0L

    /**
     * Attaches to Android [PowerManager] thermal status callbacks (API 29+).
     * Safe to call multiple times or on emulators where thermal sensors are absent.
     */
    fun attach(context: Context) {
        if (powerManager != null) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return
            powerManager = pm
            updateThermalLoad(ThermalLoad.fromAndroidThermalStatus(pm.currentThermalStatus))
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                updateThermalLoad(ThermalLoad.fromAndroidThermalStatus(status))
            }
            pm.addThermalStatusListener(listener)
            thermalListener = listener
        } catch (t: Throwable) {
            Log.w(TAG, "Thermal status listener unavailable: ${t.message}")
        }
    }

    /**
     * Releases the [PowerManager] thermal listener cleanly.
     */
    fun detach() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = powerManager
            val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
            if (pm != null && listener != null) {
                try {
                    pm.removeThermalStatusListener(listener)
                } catch (_: Throwable) {
                    // Ignore teardown exceptions
                }
            }
        }
        thermalListener = null
        powerManager = null
    }

    /**
     * Updates the current [ThermalLoad] and immediately recomputes the published [PerformanceSnapshot].
     */
    fun updateThermalLoad(load: ThermalLoad): PerformanceSnapshot {
        thermalLoadRef.set(load)
        return publishSnapshot()
    }

    fun currentThermalLoad(): ThermalLoad = thermalLoadRef.get()

    /**
     * Records a submitted frame's Choreographer timestamp and CPU/GPU submission time.
     * Long pauses (>150ms, e.g., when idle frame skipping was active) do not pollute frame pacing stats.
     */
    fun recordFrameSample(frameTimeNanos: Long, renderWorkMs: Float): PerformanceSnapshot {
        val clampedWork = renderWorkMs.coerceIn(1.0f, 120.0f)
        emaWorkMs = emaWorkMs * 0.85f + clampedWork * 0.15f

        var measuredIntervalMs = 16.6f
        if (lastSampleFrameNs > 0L && frameTimeNanos > lastSampleFrameNs) {
            val deltaMs = (frameTimeNanos - lastSampleFrameNs) / 1_000_000f
            // Only measure frame-to-frame interval during continuous rendering (ignore idle skips)
            if (deltaMs in 4f..150f) {
                measuredIntervalMs = deltaMs
                emaIntervalMs = emaIntervalMs * 0.85f + deltaMs * 0.15f
            }
        }
        lastSampleFrameNs = frameTimeNanos

        // A frame is considered janky if CPU/GPU work exceeds budget OR consecutive frame interval spikes
        val isJanky = clampedWork > JANK_WORK_BUDGET_MS || measuredIntervalMs > JANK_INTERVAL_BUDGET_MS
        if (jankFilled == JANK_WINDOW_SIZE && jankWindow[jankCursor]) {
            jankCount--
        }
        jankWindow[jankCursor] = isJanky
        if (isJanky) jankCount++
        jankCursor = (jankCursor + 1) % JANK_WINDOW_SIZE
        if (jankFilled < JANK_WINDOW_SIZE) jankFilled++

        return publishSnapshot()
    }

    fun resetPacingHistory() {
        jankWindow.fill(false)
        jankCursor = 0
        jankFilled = 0
        jankCount = 0
        emaWorkMs = 14.0f
        emaIntervalMs = 16.6f
        lastSampleFrameNs = 0L
        publishSnapshot()
    }

    private fun publishSnapshot(): PerformanceSnapshot {
        val thermal = thermalLoadRef.get()
        val jankRatio = if (jankFilled > 0) jankCount.toFloat() / jankFilled.toFloat() else 0f
        val effectiveFrameMs = maxOf(emaWorkMs, emaIntervalMs * 0.85f)

        val pacingTier = when {
            emaWorkMs > 28f || jankRatio >= 0.35f -> FramePacingTier.CONSTRAINED
            emaWorkMs > 18.5f || jankRatio >= 0.15f -> FramePacingTier.PRESSURED
            else -> FramePacingTier.SMOOTH_60
        }

        val recommendedIntervalNs = when {
            thermal == ThermalLoad.SEVERE -> INTERVAL_30_FPS_NS
            thermal == ThermalLoad.MODERATE -> INTERVAL_40_FPS_NS
            pacingTier == FramePacingTier.CONSTRAINED -> INTERVAL_30_FPS_NS
            else -> INTERVAL_60_FPS_NS
        }

        val fps = (1000f / effectiveFrameMs.coerceAtLeast(16.0f)).toInt().coerceIn(15, 60)
        val snap = PerformanceSnapshot(
            thermalLoad = thermal,
            framePacingTier = pacingTier,
            fps = fps,
            emaFrameTimeMs = emaWorkMs,
            emaFrameIntervalMs = emaIntervalMs,
            jankRatio = jankRatio,
            recommendedMinFrameIntervalNs = recommendedIntervalNs
        )
        _snapshot.value = snap
        return snap
    }

    companion object {
        private const val TAG = "PerformanceManager"
        private const val JANK_WINDOW_SIZE = 30
        private const val JANK_WORK_BUDGET_MS = 20.0f
        private const val JANK_INTERVAL_BUDGET_MS = 26.0f
        private const val INTERVAL_60_FPS_NS = 16_000_000L
        private const val INTERVAL_40_FPS_NS = 24_500_000L
        private const val INTERVAL_30_FPS_NS = 32_500_000L
    }
}
