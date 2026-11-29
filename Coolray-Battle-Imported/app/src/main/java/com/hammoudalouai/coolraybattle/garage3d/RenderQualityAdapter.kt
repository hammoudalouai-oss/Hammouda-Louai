package com.hammoudalouai.coolraybattle.garage3d

import com.google.android.filament.Engine
import com.google.android.filament.View
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier

/**
 * Filament shadow pipeline tier dynamically chosen by [RenderQualityAdapter].
 */
enum class FilamentShadowQuality(val label: String) {
    PCF_HIGH("SHD PCF"),
    VSM_BALANCED("SHD VSM"),
    OFF("SHD OFF")
}

/**
 * Filament anti-aliasing / MSAA tier dynamically chosen by [RenderQualityAdapter].
 */
enum class FilamentMsaaQuality(val sampleCount: Int, val label: String) {
    MSAA_4X(4, "4x MSAA"),
    MSAA_2X(2, "2x MSAA"),
    FXAA_ONLY(1, "FXAA"),
    OFF(1, "AA OFF")
}

/**
 * Complete Filament render quality configuration produced by [RenderQualityAdapter].
 */
data class FilamentQualityProfile(
    val tierName: String,
    val shadowQuality: FilamentShadowQuality,
    val msaaQuality: FilamentMsaaQuality,
    val dynamicResMinScale: Float,
    val dynamicResMaxScale: Float,
    val hdrQuality: View.QualityLevel,
    val maxSurfaceDimensionPx: Int,
    val maxAllowedLod: ActiveGpuLod
) {
    val shadowsEnabled: Boolean
        get() = shadowQuality != FilamentShadowQuality.OFF

    val hudSummary: String
        get() = "${msaaQuality.label} • ${shadowQuality.label}"
}

/**
 * Dynamically adapts Filament's shadow pipeline, MSAA sample count, dynamic resolution bounds,
 * HDR color buffer quality, and LOD ceiling based on [PerformanceManager]'s live thermal load
 * and frame pacing state.
 *
 * Guarantees idempotent GPU state transitions: native Filament View/LightManager calls only run
 * when the resolved [FilamentQualityProfile] actually changes.
 */
class RenderQualityAdapter {

    private var lastAppliedProfile: FilamentQualityProfile? = null

    fun currentProfile(): FilamentQualityProfile? = lastAppliedProfile

    /**
     * Pure deterministic policy mapping [PerformanceSnapshot] + user [RenderLodTier] to a
     * [FilamentQualityProfile]. Safe to test directly on the JVM without native Filament libs.
     */
    fun resolveProfile(
        snapshot: PerformanceSnapshot,
        requestedLod: RenderLodTier
    ): FilamentQualityProfile {
        val thermal = snapshot.thermalLoad
        val pacing = snapshot.framePacingTier

        return when {
            // 1. Severe thermal throttling -> aggressive cooling mode (shadows OFF, MSAA OFF, LOW LOD)
            thermal == ThermalLoad.SEVERE -> FilamentQualityProfile(
                tierName = "THERMAL_SAFE",
                shadowQuality = FilamentShadowQuality.OFF,
                msaaQuality = FilamentMsaaQuality.OFF,
                dynamicResMinScale = 0.45f,
                dynamicResMaxScale = 0.62f,
                hdrQuality = View.QualityLevel.LOW,
                maxSurfaceDimensionPx = 720,
                maxAllowedLod = ActiveGpuLod.LOW
            )

            // 2. Moderate thermal load or constrained frame pacing -> disable shadows & MSAA to recover FPS
            thermal == ThermalLoad.MODERATE || pacing == FramePacingTier.CONSTRAINED -> FilamentQualityProfile(
                tierName = "PERFORMANCE",
                shadowQuality = FilamentShadowQuality.OFF,
                msaaQuality = FilamentMsaaQuality.OFF,
                dynamicResMinScale = 0.50f,
                dynamicResMaxScale = 0.72f,
                hdrQuality = View.QualityLevel.LOW,
                maxSurfaceDimensionPx = 800,
                maxAllowedLod = ActiveGpuLod.MEDIUM
            )

            // 3. Light thermal load or pressured pacing -> drop MSAA to FXAA and use lightweight/off shadows
            thermal == ThermalLoad.LIGHT || pacing == FramePacingTier.PRESSURED -> FilamentQualityProfile(
                tierName = "BALANCED",
                shadowQuality = if (pacing == FramePacingTier.PRESSURED) {
                    FilamentShadowQuality.OFF
                } else {
                    FilamentShadowQuality.VSM_BALANCED
                },
                msaaQuality = FilamentMsaaQuality.FXAA_ONLY,
                dynamicResMinScale = 0.55f,
                dynamicResMaxScale = 0.80f,
                hdrQuality = View.QualityLevel.LOW,
                maxSurfaceDimensionPx = 896,
                maxAllowedLod = ActiveGpuLod.MEDIUM
            )

            // 4. Cool device + smooth 60Hz pacing + Showroom high-detail headroom -> 4x MSAA + PCF shadows
            requestedLod == RenderLodTier.SHOWROOM_LOD && snapshot.emaFrameTimeMs <= 12.0f -> FilamentQualityProfile(
                tierName = "ULTRA",
                shadowQuality = FilamentShadowQuality.PCF_HIGH,
                msaaQuality = FilamentMsaaQuality.MSAA_4X,
                dynamicResMinScale = 0.70f,
                dynamicResMaxScale = 0.92f,
                hdrQuality = View.QualityLevel.MEDIUM,
                maxSurfaceDimensionPx = 1024,
                maxAllowedLod = ActiveGpuLod.HIGH
            )

            // 5. Cool device + smooth pacing -> 2x MSAA + balanced VSM shadows
            else -> FilamentQualityProfile(
                tierName = "HIGH",
                shadowQuality = FilamentShadowQuality.VSM_BALANCED,
                msaaQuality = FilamentMsaaQuality.MSAA_2X,
                dynamicResMinScale = 0.60f,
                dynamicResMaxScale = 0.85f,
                hdrQuality = View.QualityLevel.LOW,
                maxSurfaceDimensionPx = 896,
                maxAllowedLod = if (requestedLod == RenderLodTier.SHOWROOM_LOD) {
                    ActiveGpuLod.HIGH
                } else {
                    ActiveGpuLod.MEDIUM
                }
            )
        }
    }

    /**
     * Applies [profile] to Filament's [View] and primary directional light caster ONLY if changed.
     *
     * @return true if Filament settings were updated, false if already up to date.
     */
    fun applyToFilament(
        view: View,
        engine: Engine,
        keyLightEntity: Int,
        profile: FilamentQualityProfile
    ): Boolean {
        if (profile == lastAppliedProfile) return false
        lastAppliedProfile = profile

        // 1. MSAA + post-process Anti-Aliasing configuration
        val msaaOptions = View.MultiSampleAntiAliasingOptions().apply {
            enabled = profile.msaaQuality.sampleCount > 1
            sampleCount = profile.msaaQuality.sampleCount
        }
        view.multiSampleAntiAliasingOptions = msaaOptions
        view.antiAliasing = when (profile.msaaQuality) {
            FilamentMsaaQuality.FXAA_ONLY -> View.AntiAliasing.FXAA
            FilamentMsaaQuality.MSAA_4X,
            FilamentMsaaQuality.MSAA_2X,
            FilamentMsaaQuality.OFF -> View.AntiAliasing.NONE
        }

        // 2. Shadow pipeline quality & primary directional light shadow caster toggle
        view.setShadowingEnabled(profile.shadowsEnabled)
        when (profile.shadowQuality) {
            FilamentShadowQuality.PCF_HIGH -> {
                view.setShadowType(View.ShadowType.PCF)
            }
            FilamentShadowQuality.VSM_BALANCED -> {
                view.setShadowType(View.ShadowType.VSM)
                view.vsmShadowOptions = View.VsmShadowOptions().apply {
                    anisotropy = 0
                    mipmapping = false
                    msaaSamples = 1
                }
            }
            FilamentShadowQuality.OFF -> {
                view.setShadowType(View.ShadowType.PCF)
            }
        }
        if (keyLightEntity != 0) {
            val lm = engine.lightManager
            val lightInst = lm.getInstance(keyLightEntity)
            if (lightInst != 0) {
                lm.setShadowCaster(lightInst, profile.shadowsEnabled)
            }
        }

        // 3. Disable bloom & sub-rect dynamic resolution scaling to avoid non-16-aligned FBO
        // mip edge artifacts on Mali GPUs while maintaining smooth native frame times via LOD/MSAA.
        view.dithering = View.Dithering.NONE
        view.ambientOcclusionOptions = View.AmbientOcclusionOptions().apply { enabled = false }
        view.bloomOptions = View.BloomOptions().apply {
            enabled = false
        }
        view.renderQuality = View.RenderQuality().apply {
            hdrColorBuffer = profile.hdrQuality
        }
        // Disable Filament sub-rect dynamic resolution scaling to prevent edge texel smear on Mali GPUs;
        // surface sizing and thermal LOD/MSAA/shadow adaptation already manage frame times cleanly.
        view.dynamicResolutionOptions = View.DynamicResolutionOptions().apply {
            enabled = false
            homogeneousScaling = true
            minScale = 1.0f
            maxScale = 1.0f
            quality = View.QualityLevel.MEDIUM
        }

        return true
    }

    fun reset() {
        lastAppliedProfile = null
    }
}
