package com.hammoudalouai.coolraybattle.garage3d

import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Lock-free buffered input commands dispatched from Compose UI / touch handlers
 * to the 60Hz OpenGL ES render thread with zero mutex contention or dropped drags.
 */
sealed interface GlInputCommand {
    data class DragOrbit(val dx: Float, val dy: Float) : GlInputCommand
    data class PinchZoom(val scaleFactor: Float) : GlInputCommand
    data class SelectCameraPreset(val preset: CameraPreset) : GlInputCommand
    data object ResetCameraToHero : GlInputCommand
    data class SetAutoOrbit(val enabled: Boolean) : GlInputCommand
    data class SetRequestedLod(val tier: RenderLodTier) : GlInputCommand
}

/**
 * Active GPU detail tier dynamically governed by frame render time and user LOD preference.
 */
enum class ActiveGpuLod(val shortLabel: String) {
    HIGH("LOD HIGH"),
    MEDIUM("LOD BALANCED"),
    LOW("LOD ECO")
}

/**
 * Real-time 3D engine telemetry snapshot emitted at a low throttled rate (~4Hz) to HUD pills.
 */
data class RendererPerfStats(
    val fps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val activeLod: ActiveGpuLod = ActiveGpuLod.HIGH,
    val thermalLoad: ThermalLoad = ThermalLoad.NOMINAL,
    val qualitySummary: String = "2x MSAA • SHD VSM"
)

/**
 * Thread-safe, lock-free input event buffer that coalesces continuous pan/zoom events
 * per frame on the GL thread so camera orbits and gesture responses stay silky smooth.
 */
class GlInputEventBuffer {
    private val queue = ConcurrentLinkedQueue<GlInputCommand>()

    fun enqueue(command: GlInputCommand) {
        // Bound queue length defensively if the GL thread is paused
        if (queue.size > 128) {
            queue.poll()
        }
        queue.offer(command)
    }

    fun drainAndApply(
        onDrag: (dx: Float, dy: Float) -> Unit,
        onZoom: (scaleFactor: Float) -> Unit,
        onCameraPreset: (CameraPreset) -> Unit,
        onResetHero: () -> Unit,
        onAutoOrbit: (Boolean) -> Unit,
        onRequestedLod: (RenderLodTier) -> Unit
    ) {
        var accumDx = 0f
        var accumDy = 0f
        var hasDrag = false
        var accumZoom = 1f
        var hasZoom = false

        while (true) {
            val cmd = queue.poll() ?: break
            when (cmd) {
                is GlInputCommand.DragOrbit -> {
                    accumDx += cmd.dx
                    accumDy += cmd.dy
                    hasDrag = true
                }
                is GlInputCommand.PinchZoom -> {
                    if (cmd.scaleFactor > 0.01f) {
                        accumZoom *= cmd.scaleFactor
                        hasZoom = true
                    }
                }
                is GlInputCommand.SelectCameraPreset -> {
                    hasDrag = false
                    onCameraPreset(cmd.preset)
                }
                GlInputCommand.ResetCameraToHero -> {
                    hasDrag = false
                    hasZoom = false
                    onResetHero()
                }
                is GlInputCommand.SetAutoOrbit -> onAutoOrbit(cmd.enabled)
                is GlInputCommand.SetRequestedLod -> onRequestedLod(cmd.tier)
            }
        }

        if (hasDrag) {
            onDrag(accumDx, accumDy)
        }
        if (hasZoom) {
            onZoom(accumZoom)
        }
    }
}

/**
 * Adaptive Level-of-Detail governor that monitors exponential-moving-average GPU frame time
 * and automatically downshifts/upshifts mesh complexity to preserve frame-rate stability.
 */
class AdaptiveLodGovernor {
    @Volatile
    private var requestedTier: RenderLodTier = RenderLodTier.SHOWROOM_LOD

    private var emaFrameMs: Float = 14f
    private var activeLod: ActiveGpuLod = ActiveGpuLod.HIGH
    private var stableCounter: Int = 0

    fun setRequestedTier(tier: RenderLodTier) {
        requestedTier = tier
        activeLod = when (tier) {
            RenderLodTier.HOME_LOD -> ActiveGpuLod.MEDIUM
            RenderLodTier.SHOWROOM_LOD -> ActiveGpuLod.HIGH
        }
        stableCounter = 0
    }

    fun recordFrameTimeMs(
        frameRenderMs: Float,
        maxAllowedOverride: ActiveGpuLod? = null,
        thermalLoad: ThermalLoad = ThermalLoad.NOMINAL,
        qualitySummary: String = "2x MSAA • SHD VSM"
    ): RendererPerfStats {
        emaFrameMs = emaFrameMs * 0.88f + frameRenderMs.coerceIn(2f, 100f) * 0.12f

        val userMax = when (requestedTier) {
            RenderLodTier.HOME_LOD -> ActiveGpuLod.MEDIUM
            RenderLodTier.SHOWROOM_LOD -> ActiveGpuLod.HIGH
        }
        val maxAllowed = if (maxAllowedOverride != null && maxAllowedOverride.ordinal > userMax.ordinal) {
            maxAllowedOverride
        } else {
            userMax
        }

        // Immediately honor thermal LOD cap if active LOD exceeds allowed ceiling
        if (activeLod.ordinal < maxAllowed.ordinal) {
            activeLod = maxAllowed
            stableCounter = 0
        }

        // Downshift rapidly if frame time exceeds budget; upshift cautiously after sustained headroom
        if (emaFrameMs > 25f && activeLod != ActiveGpuLod.LOW) {
            stableCounter++
            if (stableCounter >= 12) {
                activeLod = if (activeLod == ActiveGpuLod.HIGH) ActiveGpuLod.MEDIUM else ActiveGpuLod.LOW
                stableCounter = 0
            }
        } else if (emaFrameMs < 13.5f && activeLod.ordinal > maxAllowed.ordinal) {
            stableCounter++
            if (stableCounter >= 45) {
                activeLod = when (activeLod) {
                    ActiveGpuLod.LOW -> if (maxAllowed == ActiveGpuLod.HIGH) ActiveGpuLod.MEDIUM else maxAllowed
                    ActiveGpuLod.MEDIUM -> maxAllowed
                    ActiveGpuLod.HIGH -> ActiveGpuLod.HIGH
                }
                stableCounter = 0
            }
        } else {
            stableCounter = 0
        }

        val fps = (1000f / emaFrameMs.coerceAtLeast(16.0f)).toInt().coerceIn(15, 60)
        return RendererPerfStats(
            fps = fps,
            frameTimeMs = emaFrameMs,
            activeLod = activeLod,
            thermalLoad = thermalLoad,
            qualitySummary = qualitySummary
        )
    }

    fun currentLod(): ActiveGpuLod = activeLod
}
