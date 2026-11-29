package com.hammoudalouai.coolraybattle.garage3d

import android.opengl.Matrix
import android.os.Build
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.Utils
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * High-performance Google Filament PBR 3D VehicleRenderer for the 2026 Geely Coolray Battle digital twin.
 *
 * Replaces raw OpenGL ES placeholder logic with:
 * - Filament physically based rendering (Engine, Renderer, Scene, View, FXAA, IBL, multi-light studio rig)
 * - CoolrayGltfAssetLoader supporting glTF 2.0 / .glb digital twins, multi-LOD transitions, and progressive texture streaming
 * - TransformManager real-time 60 FPS articulation (4 windows, 2-stage panoramic sunroof, hinged doors, spinning wheels)
 * - Live MaterialInstance clearcoat paint, brake caliper, and LED headlight/taillight PBR updates
 * - Lock-free GlInputEventBuffer and AdaptiveLodGovernor for frame-rate stability
 * - Safe TextureView + UiHelper lifecycle eliminating SurfaceSyncGroup 1000ms timeouts and BufferQueue errors.
 */
class VehicleRenderer : Choreographer.FrameCallback {

    val inputBuffer = GlInputEventBuffer()
    val performanceManager = PerformanceManager()
    val qualityAdapter = RenderQualityAdapter()
    private val lodGovernor = AdaptiveLodGovernor()
    private val choreographer: Choreographer = Choreographer.getInstance()

    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var camera: Camera? = null
    private var cameraEntity: Int = 0
    private var swapChain: SwapChain? = null
    private var uiHelper: UiHelper? = null

    private var skybox: Skybox? = null
    private var indirectLight: IndirectLight? = null
    private var keyLightEntity: Int = 0
    private var rimLightEntity: Int = 0
    private var cabinLightEntity: Int = 0

    private var assetLoader: CoolrayGltfAssetLoader? = null

    private var isInitialized = false
    private var isDestroyed = false
    private var isFrameLoopRunning = false
    private var attachedTextureView: TextureView? = null
    private var textureLayoutListener: android.view.View.OnLayoutChangeListener? = null
    private var desiredSurfaceW = 0
    private var desiredSurfaceH = 0
    private var activeMaxSurfaceDimPx = MAX_RENDER_DIMENSION_PX

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastLightingApplied: ShowroomLighting? = null
    private var lastAccentApplied: BattleAccentPreset? = null
    private var lastHeadlightEmitValue = -1f
    private var lastAssetGeneration = -1

    // Dirty tracking & smart frame pacing (0% idle GPU, 30Hz auto-orbit, 60Hz active interaction)
    @Volatile private var sceneDirty = true
    private var transformsDirty = true
    private var lastSubmittedFrameNs = 0L

    // Camera orbital & preset interpolation state
    @Volatile var yawDeg: Float = CameraPreset.THREE_QUARTER.yawDeg
    @Volatile var pitchDeg: Float = CameraPreset.THREE_QUARTER.pitchDeg
    @Volatile var zoomDistance: Float = CameraPreset.THREE_QUARTER.zoom
    @Volatile var targetY: Float = CameraPreset.THREE_QUARTER.targetY

    private var goalYawDeg: Float = CameraPreset.THREE_QUARTER.yawDeg
    private var goalPitchDeg: Float = CameraPreset.THREE_QUARTER.pitchDeg
    private var goalZoom: Float = CameraPreset.THREE_QUARTER.zoom
    private var goalTargetY: Float = CameraPreset.THREE_QUARTER.targetY
    private var isTransitioningPreset = false
    private var yawVelocity = 0f
    private var userPausedAutoOrbit = false

    // Smoothly interpolated 60Hz vehicle actuators
    private var animFlWindow = 0f
    private var animFrWindow = 0f
    private var animRlWindow = 0f
    private var animRrWindow = 0f
    private var animSunroof = 0f
    private var animDriverDoor = 0f
    private var animPassengerDoor = 0f
    private var animHeadlights = 1f
    private var wheelSpinDeg = 0f

    // Reusable matrices for zero-allocation 60 FPS transforms & hotspot projection
    private val tmpMat = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val tmpVec4 = FloatArray(4)
    private val tmpClip4 = FloatArray(4)

    private var lastFrameNs = System.nanoTime()
    private var lastHotspotEmitMs = 0L
    private var lastPerfEmitMs = 0L
    private var hasEmittedInitialHotspots = false
    private var lastProjectedYaw = Float.NaN
    private var lastProjectedPitch = Float.NaN
    private var lastProjectedZoom = Float.NaN
    private var lastProjectedW = -1
    private var lastProjectedH = -1

    @Volatile
    var visualState: VehicleProxyVisualState = VehicleProxyVisualState()
        set(value) {
            if (field != value) {
                field = value
                sceneDirty = true
            }
        }
    @Volatile var onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null
    @Volatile var onPerfStatsUpdated: ((RendererPerfStats) -> Unit)? = null
    @Volatile var onAssetTelemetryUpdated: ((GltfAssetTelemetry) -> Unit)? = null

    fun applyCameraPreset(preset: CameraPreset) {
        inputBuffer.enqueue(GlInputCommand.SelectCameraPreset(preset))
        sceneDirty = true
    }

    fun setAutoOrbitEnabled(enabled: Boolean) {
        inputBuffer.enqueue(GlInputCommand.SetAutoOrbit(enabled))
        sceneDirty = true
    }

    fun setRequestedLodTier(tier: RenderLodTier) {
        inputBuffer.enqueue(GlInputCommand.SetRequestedLod(tier))
        sceneDirty = true
    }

    fun onDragOrbit(dx: Float, dy: Float) {
        inputBuffer.enqueue(GlInputCommand.DragOrbit(dx, dy))
        sceneDirty = true
    }

    fun onZoomScale(scaleFactor: Float) {
        inputBuffer.enqueue(GlInputCommand.PinchZoom(scaleFactor))
        sceneDirty = true
    }

    fun resetCameraToHero() {
        inputBuffer.enqueue(GlInputCommand.ResetCameraToHero)
        sceneDirty = true
    }

    fun loadExternalGlb(bytes: ByteArray, displayName: String): Boolean {
        val ok = assetLoader?.loadExternalGlbBytes(bytes, displayName) ?: false
        if (ok) {
            transformsDirty = true
            sceneDirty = true
        }
        return ok
    }

    fun clearExternalGlb() {
        assetLoader?.clearExternalGlb()
        transformsDirty = true
        sceneDirty = true
    }

    /**
     * Initializes Filament Engine, PBR Studio Scene, IBL, Lights, glTF AssetLoader,
     * and binds UiHelper to the supplied TextureView. Must be called on the UI thread.
     */
    fun attachToTextureView(textureView: TextureView) {
        if (isDestroyed) return
        if (attachedTextureView === textureView && isInitialized) {
            resume()
            return
        }

        try {
            ensureFilamentNativeInitialized()
            performanceManager.attach(textureView.context)
            if (!isInitialized) {
                initFilamentPipeline()
            }

            detachLayoutListener()
            attachedTextureView = textureView
            uiHelper?.detach()

            val helper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                isOpaque = true
                renderCallback = object : UiHelper.RendererCallback {
                    override fun onNativeWindowChanged(surface: Surface) {
                        val eng = engine ?: return
                        swapChain?.let { eng.destroySwapChain(it) }
                        swapChain = eng.createSwapChain(surface)
                        sceneDirty = true
                    }

                    override fun onDetachedFromSurface() {
                        val eng = engine ?: return
                        swapChain?.let {
                            eng.destroySwapChain(it)
                        }
                        swapChain = null
                    }

                    override fun onResized(width: Int, height: Int) {
                        viewportWidth = width.coerceAtLeast(1)
                        viewportHeight = height.coerceAtLeast(1)
                        updateViewportAndProjection(viewportWidth, viewportHeight)
                        sceneDirty = true
                    }
                }
                attachTo(textureView)
            }
            uiHelper = helper

            // Scale Filament backbuffer proportionally based on RenderQualityAdapter's active thermal cap
            val layoutListener = android.view.View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
                updateDesiredRenderSize(right - left, bottom - top)
            }
            textureLayoutListener = layoutListener
            textureView.addOnLayoutChangeListener(layoutListener)
            if (textureView.width > 0 && textureView.height > 0) {
                updateDesiredRenderSize(textureView.width, textureView.height)
            }

            sceneDirty = true
            resume()
        } catch (t: Throwable) {
            Log.e(TAG, "Filament initialization failed safely: ${t.message}", t)
        }
    }

    private fun detachLayoutListener() {
        val listener = textureLayoutListener
        if (listener != null) {
            attachedTextureView?.removeOnLayoutChangeListener(listener)
            textureLayoutListener = null
        }
        desiredSurfaceW = 0
        desiredSurfaceH = 0
    }

    private fun updateDesiredRenderSize(viewW: Int, viewH: Int) {
        if (viewW <= 0 || viewH <= 0) return
        val maxDim = activeMaxSurfaceDimPx
        val scale = if (viewW >= viewH) {
            (maxDim.toFloat() / viewW).coerceAtMost(1f)
        } else {
            (maxDim.toFloat() / viewH).coerceAtMost(1f)
        }
        val targetW = ((viewW * scale).toInt() and 1.inv()).coerceAtLeast(160)
        val targetH = ((viewH * scale).toInt() and 1.inv()).coerceAtLeast(120)
        if (targetW != desiredSurfaceW || targetH != desiredSurfaceH) {
            desiredSurfaceW = targetW
            desiredSurfaceH = targetH
            uiHelper?.setDesiredSize(targetW, targetH)
            sceneDirty = true
        }
    }

    fun resume() {
        if (isDestroyed || !isInitialized) return
        sceneDirty = true
        if (!isFrameLoopRunning) {
            isFrameLoopRunning = true
            lastFrameNs = System.nanoTime()
            choreographer.postFrameCallback(this)
        }
    }

    fun pause() {
        if (isFrameLoopRunning) {
            isFrameLoopRunning = false
            choreographer.removeFrameCallback(this)
        }
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        pause()
        performanceManager.detach()
        qualityAdapter.reset()

        val eng = engine
        try {
            detachLayoutListener()
            uiHelper?.detach()
            uiHelper = null
            attachedTextureView = null

            assetLoader?.destroy()
            assetLoader = null

            if (eng != null) {
                swapChain?.let { eng.destroySwapChain(it) }
                swapChain = null

                scene?.let { sc ->
                    if (keyLightEntity != 0) sc.removeEntity(keyLightEntity)
                    if (rimLightEntity != 0) sc.removeEntity(rimLightEntity)
                    if (cabinLightEntity != 0) sc.removeEntity(cabinLightEntity)
                }
                if (keyLightEntity != 0) { eng.destroyEntity(keyLightEntity); EntityManager.get().destroy(keyLightEntity); keyLightEntity = 0 }
                if (rimLightEntity != 0) { eng.destroyEntity(rimLightEntity); EntityManager.get().destroy(rimLightEntity); rimLightEntity = 0 }
                if (cabinLightEntity != 0) { eng.destroyEntity(cabinLightEntity); EntityManager.get().destroy(cabinLightEntity); cabinLightEntity = 0 }

                indirectLight?.let { eng.destroyIndirectLight(it) }
                indirectLight = null
                skybox?.let { eng.destroySkybox(it) }
                skybox = null

                view?.let { eng.destroyView(it) }
                view = null
                scene?.let { eng.destroyScene(it) }
                scene = null
                renderer?.let { eng.destroyRenderer(it) }
                renderer = null

                if (cameraEntity != 0) {
                    eng.destroyCameraComponent(cameraEntity)
                    EntityManager.get().destroy(cameraEntity)
                    cameraEntity = 0
                }
                camera = null
                eng.destroy()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Filament teardown completed with warning: ${t.message}")
        } finally {
            engine = null
            isInitialized = false
        }
    }

    private fun initFilamentPipeline() {
        val eng = Engine.create()
        val rend = eng.createRenderer()
        val sc = eng.createScene()
        val vw = eng.createView()
        val camEntity = EntityManager.get().create()
        val cam = eng.createCamera(camEntity)

        vw.scene = sc
        vw.camera = cam

        engine = eng
        renderer = rend
        scene = sc
        view = vw
        camera = cam
        cameraEntity = camEntity

        setupStudioLights(eng, sc)
        applyStudioLightingRig(visualState.lighting)

        // Apply initial thermal-aware Filament shadow & MSAA quality profile
        val initialProfile = clampProfileForRuntimeGpu(
            qualityAdapter.resolveProfile(
                snapshot = performanceManager.snapshot.value,
                requestedLod = visualState.lodTier
            )
        )
        activeMaxSurfaceDimPx = initialProfile.maxSurfaceDimensionPx
        qualityAdapter.applyToFilament(vw, eng, keyLightEntity, initialProfile)

        val loader = CoolrayGltfAssetLoader(eng, sc)
        lodGovernor.setRequestedTier(visualState.lodTier)
        loader.preloadInitialDigitalTwin(lodGovernor.currentLod())
        assetLoader = loader
        isInitialized = true
    }

    private fun setupStudioLights(eng: Engine, sc: Scene) {
        val em = EntityManager.get()

        // Studio Overhead Softbox Key Light (shadow options pre-configured for dynamic RenderQualityAdapter toggle)
        val shadowOpts = LightManager.ShadowOptions().apply {
            mapSize = 1024
            shadowCascades = 1
        }
        keyLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.98f, 0.99f, 1.0f)
            .intensity(95_000f)
            .direction(-0.42f, -0.82f, -0.38f)
            .shadowOptions(shadowOpts)
            .castShadows(false)
            .build(eng, keyLightEntity)
        sc.addEntity(keyLightEntity)

        // Architectural Rim / Accent Backlight
        rimLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.86f, 0.90f, 1.0f)
            .intensity(42_000f)
            .direction(0.55f, -0.45f, 0.70f)
            .castShadows(false)
            .build(eng, rimLightEntity)
        sc.addEntity(rimLightEntity)

        // Dynamic Interior Courtesy Dome Point Light (illuminates cabin when doors open)
        cabinLightEntity = em.create()
        LightManager.Builder(LightManager.Type.POINT)
            .color(1.0f, 0.94f, 0.88f)
            .intensity(1_200f)
            .position(0.0f, 0.76f, -0.15f)
            .falloff(2.4f)
            .build(eng, cabinLightEntity)
        sc.addEntity(cabinLightEntity)
    }

    private fun applyStudioLightingRig(lighting: ShowroomLighting) {
        val eng = engine ?: return
        val sc = scene ?: return
        if (lastLightingApplied == lighting) return
        lastLightingApplied = lighting

        val skyColor: FloatArray
        val shIrradiance: FloatArray
        val rimRgb: FloatArray
        val iblIntensity: Float

        when (lighting) {
            ShowroomLighting.OBSIDIAN_STUDIO -> {
                skyColor = floatArrayOf(0.036f, 0.040f, 0.052f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.82f, 0.86f, 0.94f,   // L0,0 ambient softbox
                    0.35f, 0.37f, 0.42f,   // L1,-1 top-down studio light
                    0.12f, 0.13f, 0.16f,   // L1,0
                    0.18f, 0.19f, 0.22f,   // L1,1
                    0.06f, 0.06f, 0.08f,   // L2,-2
                    0.08f, 0.08f, 0.10f,   // L2,-1
                    0.14f, 0.15f, 0.18f,   // L2,0
                    0.05f, 0.05f, 0.07f,   // L2,1
                    0.09f, 0.10f, 0.12f    // L2,2
                )
                rimRgb = floatArrayOf(0.84f, 0.90f, 1.0f)
                iblIntensity = 36_000f
            }
            ShowroomLighting.NIGHT_GARAGE -> {
                skyColor = floatArrayOf(0.024f, 0.034f, 0.056f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.58f, 0.68f, 0.86f,
                    0.26f, 0.32f, 0.44f,
                    0.10f, 0.14f, 0.22f,
                    0.14f, 0.18f, 0.26f,
                    0.04f, 0.06f, 0.10f,
                    0.06f, 0.08f, 0.12f,
                    0.10f, 0.12f, 0.18f,
                    0.04f, 0.05f, 0.08f,
                    0.06f, 0.08f, 0.12f
                )
                rimRgb = floatArrayOf(0.55f, 0.76f, 1.0f)
                iblIntensity = 29_000f
            }
            ShowroomLighting.CRIMSON_TRACK -> {
                skyColor = floatArrayOf(0.052f, 0.022f, 0.028f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.92f, 0.62f, 0.64f,
                    0.38f, 0.24f, 0.26f,
                    0.18f, 0.08f, 0.09f,
                    0.22f, 0.10f, 0.12f,
                    0.08f, 0.04f, 0.05f,
                    0.10f, 0.05f, 0.06f,
                    0.16f, 0.09f, 0.10f,
                    0.06f, 0.03f, 0.04f,
                    0.10f, 0.05f, 0.06f
                )
                rimRgb = floatArrayOf(1.0f, 0.30f, 0.32f)
                iblIntensity = 34_000f
            }
        }

        skybox?.let { eng.destroySkybox(it) }
        skybox = Skybox.Builder()
            .color(skyColor[0], skyColor[1], skyColor[2], skyColor[3])
            .build(eng)
        sc.skybox = skybox

        indirectLight?.let { eng.destroyIndirectLight(it) }
        indirectLight = IndirectLight.Builder()
            .irradiance(3, shIrradiance)
            .intensity(iblIntensity)
            .build(eng)
        sc.indirectLight = indirectLight

        val lm = eng.lightManager
        val rimInst = lm.getInstance(rimLightEntity)
        if (rimInst != 0) {
            lm.setColor(rimInst, rimRgb[0], rimRgb[1], rimRgb[2])
        }
    }

    private fun updateViewportAndProjection(width: Int, height: Int) {
        val vw = view ?: return
        val cam = camera ?: return
        vw.viewport = Viewport(0, 0, width, height)
        val aspect = width.toDouble() / height.coerceAtLeast(1).toDouble()
        val minHorizHalfRad = Math.toRadians(28.5)
        val computedVertFov = Math.toDegrees(2.0 * atan(tan(minHorizHalfRad) / aspect))
        val finalFovY = computedVertFov.coerceIn(33.0, 58.0)
        cam.setProjection(finalFovY, aspect, 0.25, 55.0, Camera.Fov.VERTICAL)
        Matrix.perspectiveM(projMatrix, 0, finalFovY.toFloat(), aspect.toFloat(), 0.25f, 55f)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isFrameLoopRunning || isDestroyed) return
        choreographer.postFrameCallback(this)

        val helper = uiHelper ?: return
        val eng = engine ?: return
        val scSwap = swapChain ?: return
        val rend = renderer ?: return
        val vw = view ?: return
        val loader = assetLoader ?: return

        if (!helper.isReadyToRender) return

        // 1. Drain lock-free buffered touch/camera/LOD commands
        val hadInput = drainInputCommands()
        if (hadInput) sceneDirty = true

        // 2. Dynamically adapt Filament shadow quality & MSAA from live thermal load & frame pacing
        val state = visualState
        val currentPerfSnap = performanceManager.snapshot.value
        val qualityProfile = clampProfileForRuntimeGpu(
            qualityAdapter.resolveProfile(currentPerfSnap, state.lodTier)
        )
        if (qualityAdapter.applyToFilament(vw, eng, keyLightEntity, qualityProfile)) {
            activeMaxSurfaceDimPx = qualityProfile.maxSurfaceDimensionPx
            attachedTextureView?.let { tv ->
                if (tv.width > 0 && tv.height > 0) {
                    updateDesiredRenderSize(tv.width, tv.height)
                }
            }
            sceneDirty = true
        }

        // 3. Tick glTF asset loader (async ResourceLoader streaming + progressive textures + LOD swaps)
        val desiredLod = lodGovernor.currentLod()
        if (loader.telemetry.activeLod != desiredLod && !loader.telemetry.isExternalAsset) {
            loader.transitionToLod(desiredLod)
            sceneDirty = true
        }
        val assetChanged = loader.tickFrame()
        if (assetChanged) {
            sceneDirty = true
        }
        if (loader.assetGeneration != lastAssetGeneration) {
            lastAssetGeneration = loader.assetGeneration
            lastAccentApplied = null
            lastHeadlightEmitValue = -1f
            transformsDirty = true
            sceneDirty = true
        }

        val isAutoOrbiting = state.autoOrbit && !userPausedAutoOrbit && !isTransitioningPreset && abs(yawVelocity) <= 0.35f
        val hasActiveAnimation = isTransitioningPreset ||
            abs(yawVelocity) > 0.35f ||
            state.speedKmh > 0.5f ||
            hasPendingActuatorMotion(state) ||
            loader.hasPendingWork()

        // Smart on-demand idle skip: 0% GPU/CPU when the car & camera are completely at rest
        if (!sceneDirty && !hasActiveAnimation && !isAutoOrbiting) {
            lastFrameNs = System.nanoTime()
            return
        }

        // Dynamic thermal & auto-orbit frame pacing to prevent GPU queue lag and overheating
        val minIntervalNs = if (isAutoOrbiting && !sceneDirty && !hasActiveAnimation) {
            maxOf(AUTO_ORBIT_FRAME_INTERVAL_NS, currentPerfSnap.recommendedMinFrameIntervalNs)
        } else {
            currentPerfSnap.recommendedMinFrameIntervalNs
        }
        if (!hadInput && frameTimeNanos - lastSubmittedFrameNs < minIntervalNs) {
            return
        }

        val workStartNs = System.nanoTime()
        val dtSec = ((workStartNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.06f)
        lastFrameNs = workStartNs

        applyStudioLightingRig(state.lighting)
        updateCameraOrbit(dtSec, state)
        val actuatorsMoved = updateActuatorInterpolation(dtSec, state)
        if (transformsDirty || actuatorsMoved) {
            applyArticulatedTransforms()
            transformsDirty = false
        }
        applyDynamicMaterials(state)

        // 4. Submit Filament frame cleanly
        if (rend.beginFrame(scSwap, frameTimeNanos)) {
            rend.render(vw)
            rend.endFrame()
            lastSubmittedFrameNs = frameTimeNanos
            sceneDirty = false
        }

        // 5. Update PerformanceManager frame pacing, Adaptive LOD governor & throttled HUD telemetry
        val renderMs = (System.nanoTime() - workStartNs) / 1_000_000f
        val updatedPerfSnap = performanceManager.recordFrameSample(frameTimeNanos, renderMs)
        val perf = lodGovernor.recordFrameTimeMs(
            frameRenderMs = renderMs,
            maxAllowedOverride = qualityProfile.maxAllowedLod,
            thermalLoad = updatedPerfSnap.thermalLoad,
            qualitySummary = qualityProfile.hudSummary
        )
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastPerfEmitMs >= 400L) {
            lastPerfEmitMs = nowMs
            onPerfStatsUpdated?.invoke(perf)
            onAssetTelemetryUpdated?.invoke(loader.telemetry)
        }
        if (onHotspotsProjected != null) {
            val cameraMoved = !hasEmittedInitialHotspots ||
                abs(yawDeg - lastProjectedYaw) > 0.25f ||
                abs(pitchDeg - lastProjectedPitch) > 0.20f ||
                abs(zoomDistance - lastProjectedZoom) > 0.015f ||
                viewportWidth != lastProjectedW ||
                viewportHeight != lastProjectedH
            if (cameraMoved && (!hasEmittedInitialHotspots || nowMs - lastHotspotEmitMs >= 80L)) {
                lastHotspotEmitMs = nowMs
                hasEmittedInitialHotspots = true
                lastProjectedYaw = yawDeg
                lastProjectedPitch = pitchDeg
                lastProjectedZoom = zoomDistance
                lastProjectedW = viewportWidth
                lastProjectedH = viewportHeight
                emitProjectedHotspots()
            }
        }
    }

    private fun hasPendingActuatorMotion(state: VehicleProxyVisualState): Boolean {
        val targetDriver = if (state.driverDoorOpen) 1f else 0f
        val targetPass = if (state.passengerDoorOpen) 1f else 0f
        val targetLight = if (state.headlightsOn) 1f else 0f
        return abs(state.frontLeftWindowOpenPct.coerceIn(0f, 1f) - animFlWindow) > ACTUATOR_EPS ||
            abs(state.frontRightWindowOpenPct.coerceIn(0f, 1f) - animFrWindow) > ACTUATOR_EPS ||
            abs(state.rearLeftWindowOpenPct.coerceIn(0f, 1f) - animRlWindow) > ACTUATOR_EPS ||
            abs(state.rearRightWindowOpenPct.coerceIn(0f, 1f) - animRrWindow) > ACTUATOR_EPS ||
            abs(state.sunroofOpenPct.coerceIn(0f, 1f) - animSunroof) > ACTUATOR_EPS ||
            abs(targetDriver - animDriverDoor) > ACTUATOR_EPS ||
            abs(targetPass - animPassengerDoor) > ACTUATOR_EPS ||
            abs(targetLight - animHeadlights) > ACTUATOR_EPS
    }

    private fun drainInputCommands(): Boolean {
        var anyCommand = false
        inputBuffer.drainAndApply(
            onDrag = { dx, dy ->
                anyCommand = true
                isTransitioningPreset = false
                userPausedAutoOrbit = true
                val deltaYaw = dx * 0.34f
                yawDeg = normalizeAngle(yawDeg + deltaYaw)
                yawVelocity = (deltaYaw * 14f).coerceIn(-180f, 180f)
                pitchDeg = (pitchDeg + dy * 0.22f).coerceIn(6f, 62f)
            },
            onZoom = { scaleFactor ->
                anyCommand = true
                isTransitioningPreset = false
                zoomDistance = (zoomDistance / scaleFactor).coerceIn(3.4f, 7.6f)
            },
            onCameraPreset = { preset ->
                anyCommand = true
                goalYawDeg = preset.yawDeg
                goalPitchDeg = preset.pitchDeg
                goalZoom = preset.zoom
                goalTargetY = preset.targetY
                yawVelocity = 0f
                isTransitioningPreset = true
            },
            onResetHero = {
                anyCommand = true
                userPausedAutoOrbit = false
                goalYawDeg = CameraPreset.THREE_QUARTER.yawDeg
                goalPitchDeg = CameraPreset.THREE_QUARTER.pitchDeg
                goalZoom = CameraPreset.THREE_QUARTER.zoom
                goalTargetY = CameraPreset.THREE_QUARTER.targetY
                yawVelocity = 0f
                isTransitioningPreset = true
            },
            onAutoOrbit = { enabled ->
                anyCommand = true
                userPausedAutoOrbit = !enabled
            },
            onRequestedLod = { tier ->
                anyCommand = true
                lodGovernor.setRequestedTier(tier)
                assetLoader?.transitionToLod(lodGovernor.currentLod())
            }
        )
        return anyCommand
    }

    private fun updateCameraOrbit(dtSec: Float, state: VehicleProxyVisualState) {
        val cam = camera ?: return
        if (isTransitioningPreset) {
            val k = (1f - kotlin.math.exp((-6.5f * dtSec).toDouble())).toFloat()
            val yawDiff = shortestAngleDelta(yawDeg, goalYawDeg)
            yawDeg = normalizeAngle(yawDeg + yawDiff * k)
            pitchDeg += (goalPitchDeg - pitchDeg) * k
            zoomDistance += (goalZoom - zoomDistance) * k
            targetY += (goalTargetY - targetY) * k
            if (abs(yawDiff) < 0.25f && abs(goalPitchDeg - pitchDeg) < 0.25f && abs(goalZoom - zoomDistance) < 0.02f) {
                yawDeg = goalYawDeg
                pitchDeg = goalPitchDeg
                zoomDistance = goalZoom
                targetY = goalTargetY
                isTransitioningPreset = false
            }
        } else {
            if (abs(yawVelocity) > 0.35f) {
                yawDeg = normalizeAngle(yawDeg + yawVelocity * dtSec)
                yawVelocity *= kotlin.math.exp((-4.6f * dtSec).toDouble()).toFloat()
                if (abs(yawVelocity) <= 0.35f) yawVelocity = 0f
            } else if (state.autoOrbit && !userPausedAutoOrbit) {
                yawDeg = normalizeAngle(yawDeg + 7.5f * dtSec)
            }
        }

        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val horizDist = zoomDistance * cos(pitchRad)
        val eyeX = (horizDist * sin(yawRad)).toDouble()
        val eyeY = (targetY + zoomDistance * sin(pitchRad)).toDouble()
        val eyeZ = (horizDist * cos(yawRad)).toDouble()

        cam.lookAt(eyeX, eyeY, eyeZ, 0.0, targetY.toDouble(), 0.04, 0.0, 1.0, 0.0)
        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX.toFloat(), eyeY.toFloat(), eyeZ.toFloat(),
            0f, targetY, 0.04f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    private fun smoothStep(current: Float, target: Float, alpha: Float): Float {
        val diff = target - current
        return if (abs(diff) <= ACTUATOR_EPS) target else current + diff * alpha
    }

    private fun updateActuatorInterpolation(dtSec: Float, state: VehicleProxyVisualState): Boolean {
        val alphaWin = (1f - kotlin.math.exp((-11.0f * dtSec).toDouble())).toFloat()
        val alphaDoor = (1f - kotlin.math.exp((-7.2f * dtSec).toDouble())).toFloat()
        val alphaLight = (1f - kotlin.math.exp((-14.0f * dtSec).toDouble())).toFloat()

        val prevFl = animFlWindow
        val prevFr = animFrWindow
        val prevRl = animRlWindow
        val prevRr = animRrWindow
        val prevRoof = animSunroof
        val prevDrv = animDriverDoor
        val prevPass = animPassengerDoor
        val prevLight = animHeadlights
        val prevWheel = wheelSpinDeg

        animFlWindow = smoothStep(animFlWindow, state.frontLeftWindowOpenPct.coerceIn(0f, 1f), alphaWin)
        animFrWindow = smoothStep(animFrWindow, state.frontRightWindowOpenPct.coerceIn(0f, 1f), alphaWin)
        animRlWindow = smoothStep(animRlWindow, state.rearLeftWindowOpenPct.coerceIn(0f, 1f), alphaWin)
        animRrWindow = smoothStep(animRrWindow, state.rearRightWindowOpenPct.coerceIn(0f, 1f), alphaWin)
        animSunroof = smoothStep(animSunroof, state.sunroofOpenPct.coerceIn(0f, 1f), alphaWin)

        animDriverDoor = smoothStep(animDriverDoor, if (state.driverDoorOpen) 1f else 0f, alphaDoor)
        animPassengerDoor = smoothStep(animPassengerDoor, if (state.passengerDoorOpen) 1f else 0f, alphaDoor)
        animHeadlights = smoothStep(animHeadlights, if (state.headlightsOn) 1f else 0f, alphaLight)

        if (state.speedKmh > 0.5f) {
            val degPerSec = (state.speedKmh / 3.6f / 0.34f) * (180f / PI.toFloat())
            wheelSpinDeg = (wheelSpinDeg + degPerSec * dtSec) % 360f
        }

        return prevFl != animFlWindow ||
            prevFr != animFrWindow ||
            prevRl != animRlWindow ||
            prevRr != animRrWindow ||
            prevRoof != animSunroof ||
            prevDrv != animDriverDoor ||
            prevPass != animPassengerDoor ||
            prevLight != animHeadlights ||
            prevWheel != wheelSpinDeg
    }

    private fun applyWheelTransform(tm: com.google.android.filament.TransformManager, entity: Int, wx: Float, wz: Float) {
        if (entity == 0) return
        val inst = tm.getInstance(entity)
        if (inst != 0) {
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, wx, -0.255f, wz)
            Matrix.rotateM(tmpMat, 0, wheelSpinDeg, 1f, 0f, 0f)
            tm.setTransform(inst, tmpMat)
        }
    }

    private fun applyArticulatedTransforms() {
        val eng = engine ?: return
        val bindings = assetLoader?.nodeBindings ?: return
        val tm = eng.transformManager

        // 1. Driver Door Pivot (-0.835, 0, +0.78) swings outward (+54 deg around Y)
        if (bindings.driverDoorPivot != 0) {
            val inst = tm.getInstance(bindings.driverDoorPivot)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, -0.835f, 0f, 0.78f)
                Matrix.rotateM(tmpMat, 0, 54f * animDriverDoor, 0f, 1f, 0f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 2. Passenger Door Pivot (+0.835, 0, +0.78) swings outward (-54 deg around Y)
        if (bindings.passengerDoorPivot != 0) {
            val inst = tm.getInstance(bindings.passengerDoorPivot)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0.835f, 0f, 0.78f)
                Matrix.rotateM(tmpMat, 0, -54f * animPassengerDoor, 0f, 1f, 0f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 3. Coupled Front Door Windows slide smoothly into door pockets
        if (bindings.frontLeftWindow != 0) {
            val inst = tm.getInstance(bindings.frontLeftWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0.07f, -0.35f * animFlWindow, -0.78f)
                Matrix.scaleM(tmpMat, 0, -1f, 1f, 1f)
                tm.setTransform(inst, tmpMat)
            }
        }
        if (bindings.frontRightWindow != 0) {
            val inst = tm.getInstance(bindings.frontRightWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, -0.07f, -0.35f * animFrWindow, -0.78f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 4. Rear Windows slide smoothly down into rear doors
        if (bindings.rearLeftWindow != 0) {
            val inst = tm.getInstance(bindings.rearLeftWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, -0.765f, -0.34f * animRlWindow, 0f)
                Matrix.scaleM(tmpMat, 0, -1f, 1f, 1f)
                tm.setTransform(inst, tmpMat)
            }
        }
        if (bindings.rearRightWindow != 0) {
            val inst = tm.getInstance(bindings.rearRightWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0.765f, -0.34f * animRrWindow, 0f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 5. 2-Stage Panoramic Sunroof (0..22% rear-edge tilt vent, 22..100% elevated rear slide)
        if (bindings.sunroofPivot != 0) {
            val inst = tm.getInstance(bindings.sunroofPivot)
            if (inst != 0) {
                val p = animSunroof.coerceIn(0f, 1f)
                val tiltStage = (p / 0.22f).coerceIn(0f, 1f)
                val slideStage = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                val tiltDeg = (tiltStage * (1f - slideStage * 0.78f)) * 9.5f
                val liftY = slideStage * 0.042f
                val slideZ = -slideStage * 0.86f
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0f, 0.892f + liftY, 0.20f + slideZ)
                Matrix.rotateM(tmpMat, 0, tiltDeg, 1f, 0f, 0f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 6. Rotating 18" Battle Alloy Wheels synchronized with speedKmh (zero allocations)
        applyWheelTransform(tm, bindings.wheelFl, -0.81f, 1.275f)
        applyWheelTransform(tm, bindings.wheelFr, 0.81f, 1.275f)
        applyWheelTransform(tm, bindings.wheelRl, -0.81f, -1.275f)
        applyWheelTransform(tm, bindings.wheelRr, 0.81f, -1.275f)

        // 7. Volumetric Headlight Floor Projection Cones scale smoothly with LED state
        if (bindings.headlightBeams != 0) {
            val inst = tm.getInstance(bindings.headlightBeams)
            if (inst != 0) {
                val s = animHeadlights.coerceIn(0.001f, 1f)
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.scaleM(tmpMat, 0, s, s, s)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 8. Automatic Cabin Courtesy Dome Illumination ramps up when either door opens
        val lm = eng.lightManager
        val cabinInst = lm.getInstance(cabinLightEntity)
        if (cabinInst != 0) {
            val doorFactor = maxOf(animDriverDoor, animPassengerDoor)
            lm.setIntensity(cabinInst, 900f + doorFactor * 14_000f)
        }
    }

    private fun applyDynamicMaterials(state: VehicleProxyVisualState) {
        val mats = assetLoader?.materialBindings ?: return

        if (lastAccentApplied != state.accentPreset && mats.paintPrimary.isNotEmpty()) {
            lastAccentApplied = state.accentPreset
            val bodyRgb = hexToLinearRgb(state.accentPreset.bodyHex)
            val caliperRgb = hexToLinearRgb(state.accentPreset.caliperHex)

            for (mi in mats.paintPrimary) {
                safeSetFloat4(mi, "baseColorFactor", bodyRgb[0], bodyRgb[1], bodyRgb[2], 1f)
            }
            for (mi in mats.caliperAccent) {
                safeSetFloat4(mi, "baseColorFactor", caliperRgb[0], caliperRgb[1], caliperRgb[2], 1f)
            }
        }

        if (abs(animHeadlights - lastHeadlightEmitValue) > 0.02f) {
            lastHeadlightEmitValue = animHeadlights
            val glow = 0.08f + animHeadlights * 0.92f
            for (mi in mats.headlightLed) {
                safeSetFloat3(mi, "emissiveFactor", glow * 0.96f, glow * 0.99f, glow)
            }
            for (mi in mats.taillightLed) {
                val tailGlow = 0.28f + animHeadlights * 0.72f
                safeSetFloat3(mi, "emissiveFactor", tailGlow * 0.95f, tailGlow * 0.10f, tailGlow * 0.14f)
            }
        }
    }

    private fun safeSetFloat4(mi: com.google.android.filament.MaterialInstance, name: String, x: Float, y: Float, z: Float, w: Float) {
        try {
            if (mi.material.hasParameter(name)) {
                mi.setParameter(name, x, y, z, w)
            }
        } catch (_: Throwable) {
            // Parameter absent on custom external glTF material
        }
    }

    private fun safeSetFloat3(mi: com.google.android.filament.MaterialInstance, name: String, x: Float, y: Float, z: Float) {
        try {
            if (mi.material.hasParameter(name)) {
                mi.setParameter(name, x, y, z)
            }
        } catch (_: Throwable) {
            // Parameter absent on custom external glTF material
        }
    }

    private fun emitProjectedHotspots() {
        val cb = onHotspotsProjected ?: return
        cb(
            VehicleHotspotProjection(
                sunroof = projectWorldPoint(0.0f, 0.94f, -0.26f),
                frontWindow = projectWorldPoint(-0.78f, 0.56f, 0.34f),
                headlights = projectWorldPoint(-0.56f, 0.24f, 2.04f),
                rearWing = projectWorldPoint(0.0f, 0.92f, -1.96f)
            )
        )
    }

    private fun projectWorldPoint(wx: Float, wy: Float, wz: Float): ProjectedHotspot {
        tmpVec4[0] = wx; tmpVec4[1] = wy; tmpVec4[2] = wz; tmpVec4[3] = 1f
        Matrix.multiplyMV(tmpClip4, 0, vpMatrix, 0, tmpVec4, 0)
        val w = tmpClip4[3]
        if (w <= 0.05f) return ProjectedHotspot(0.5f, 0.5f, false)
        val ndcX = tmpClip4[0] / w
        val ndcY = tmpClip4[1] / w
        val nx = (ndcX * 0.5f) + 0.5f
        val ny = 0.5f - (ndcY * 0.5f)
        val visible = nx in 0.06f..0.94f && ny in 0.08f..0.88f
        return ProjectedHotspot(nx, ny, visible)
    }

    private fun hexToLinearRgb(argb: Long): FloatArray {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return floatArrayOf(r * r, g * g, b * b)
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle % 360f
        if (a < 0f) a += 360f
        return a
    }

    private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    companion object {
        private const val TAG = "VehicleRenderer"
        private const val MAX_RENDER_DIMENSION_PX = 896
        private const val AUTO_ORBIT_FRAME_INTERVAL_NS = 32_000_000L
        private const val ACTUATOR_EPS = 0.002f
        private val nativeInitialized = AtomicBoolean(false)

        private val isVirtualizedGpuEmulator: Boolean by lazy {
            val fp = Build.FINGERPRINT.lowercase()
            val hw = Build.HARDWARE.lowercase()
            val model = Build.MODEL.lowercase()
            fp.contains("generic") ||
                fp.contains("emulator") ||
                hw.contains("ranchu") ||
                hw.contains("goldfish") ||
                hw.contains("cutf") ||
                model.contains("emulator") ||
                model.contains("sdk_gphone")
        }

        private fun clampProfileForRuntimeGpu(profile: FilamentQualityProfile): FilamentQualityProfile {
            if (!isVirtualizedGpuEmulator) return profile
            // Avoid multi-pass VSM/PCF shadow maps & 4x MSAA on software/virtualized emulator GPUs
            // to guarantee EGL fences always signal well inside HWUI's 3000ms budget.
            return profile.copy(
                shadowQuality = FilamentShadowQuality.OFF,
                msaaQuality = FilamentMsaaQuality.FXAA_ONLY,
                hdrQuality = View.QualityLevel.LOW,
                dynamicResMinScale = profile.dynamicResMinScale.coerceAtMost(0.55f),
                dynamicResMaxScale = profile.dynamicResMaxScale.coerceAtMost(0.75f),
                maxSurfaceDimensionPx = profile.maxSurfaceDimensionPx.coerceAtMost(640)
            )
        }

        fun ensureFilamentNativeInitialized() {
            if (nativeInitialized.compareAndSet(false, true)) {
                Utils.init()
            }
        }
    }
}

/**
 * Composable Filament 3D Vehicle host surface with:
 * - Deferred surface attachment (200ms post-first-frame) to completely eliminate
 *   Android 14/15/16 SurfaceSyncGroup 1000ms window-sync timeouts.
 * - Lock-free buffered drag-orbit, pinch-zoom, and double-tap reset gestures.
 * - Lifecycle-aware resume/pause/destroy handling.
 */
@Composable
fun FilamentVehicleSurface(
    proxyState: VehicleProxyVisualState,
    selectedCamera: CameraPreset,
    lodTier: RenderLodTier,
    modifier: Modifier = Modifier,
    resetSignal: Int = 0,
    externalGlbBytes: Pair<String, ByteArray>? = null,
    onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null,
    onPerfStatsUpdated: ((RendererPerfStats) -> Unit)? = null,
    onAssetTelemetryUpdated: ((GltfAssetTelemetry) -> Unit)? = null,
    onDoubleTapReset: () -> Unit = {}
) {
    val vehicleRenderer = remember { VehicleRenderer() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceReady by remember { mutableStateOf(false) }

    // Defer TextureView creation briefly so MainActivity's initial SurfaceSyncGroup commits cleanly
    LaunchedEffect(Unit) {
        delay(200L)
        surfaceReady = true
    }

    LaunchedEffect(proxyState) {
        vehicleRenderer.visualState = proxyState
    }

    LaunchedEffect(proxyState.autoOrbit) {
        vehicleRenderer.setAutoOrbitEnabled(proxyState.autoOrbit)
    }

    LaunchedEffect(selectedCamera) {
        vehicleRenderer.applyCameraPreset(selectedCamera)
    }

    LaunchedEffect(lodTier) {
        vehicleRenderer.setRequestedLodTier(lodTier)
    }

    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) {
            vehicleRenderer.resetCameraToHero()
        }
    }

    LaunchedEffect(externalGlbBytes, surfaceReady) {
        if (!surfaceReady) return@LaunchedEffect
        if (externalGlbBytes != null) {
            vehicleRenderer.loadExternalGlb(externalGlbBytes.second, externalGlbBytes.first)
        } else {
            vehicleRenderer.clearExternalGlb()
        }
    }

    DisposableEffect(vehicleRenderer, onHotspotsProjected, onPerfStatsUpdated, onAssetTelemetryUpdated) {
        vehicleRenderer.onHotspotsProjected = onHotspotsProjected
        vehicleRenderer.onPerfStatsUpdated = onPerfStatsUpdated
        vehicleRenderer.onAssetTelemetryUpdated = onAssetTelemetryUpdated
        onDispose {
            vehicleRenderer.onHotspotsProjected = null
            vehicleRenderer.onPerfStatsUpdated = null
            vehicleRenderer.onAssetTelemetryUpdated = null
        }
    }

    DisposableEffect(lifecycleOwner, vehicleRenderer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> vehicleRenderer.resume()
                Lifecycle.Event.ON_PAUSE -> vehicleRenderer.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vehicleRenderer.destroy()
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        vehicleRenderer.resetCameraToHero()
                        onDoubleTapReset()
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val activeChanges = event.changes.filter { it.pressed }
                        if (activeChanges.isNotEmpty()) {
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            if (pan.x != 0f || pan.y != 0f) {
                                vehicleRenderer.onDragOrbit(pan.x, pan.y)
                            }
                            if (zoom != 1f) {
                                vehicleRenderer.onZoomScale(zoom)
                            }
                            activeChanges.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        if (surfaceReady) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { tv ->
                        vehicleRenderer.attachToTextureView(tv)
                    }
                },
                onRelease = {
                    vehicleRenderer.pause()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
