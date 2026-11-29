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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.IBLPrefilterContext
import com.google.android.filament.utils.Utils
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import kotlinx.coroutines.delay
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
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
    private var skyboxCubemapTexture: Texture? = null
    private var indirectLight: IndirectLight? = null
    private var iblReflectionsTexture: Texture? = null
    private var colorGrading: ColorGrading? = null
    private var keyLightEntity: Int = 0
    private var rimLightEntity: Int = 0
    private var cabinLightEntity: Int = 0

    private var assetLoader: CoolrayGltfAssetLoader? = null

    private var isInitialized = false
    private var isDestroyed = false
    private var isFrameLoopRunning = false
    private var attachedTextureView: TextureView? = null
    private var lastLoadedExternalName: String? = null
    private var lastLoadedExternalSize: Int = -1

    fun isAttachedTo(textureView: TextureView): Boolean = attachedTextureView === textureView

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastLightingApplied: ShowroomLighting? = null
    private var lastAccentApplied: BattleAccentPreset? = null
    private var lastPaintHexApplied: Int? = null
    private var lastWheelFinishApplied: String? = null
    private var lastStudioMaterialLighting: ShowroomLighting? = null
    private var lastHeadlightEmitValue = -1f
    private var lastTaillightEmitValue = -1f
    private var lastStripEmitValue = -1f
    private var lastAssetGeneration = -1

    // Dirty tracking & smart frame pacing (0% idle GPU, 30Hz auto-orbit, 60Hz active interaction)
    @Volatile private var sceneDirty = true
    @Volatile private var frameScheduled = false
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var transformsDirty = true
    private var lastSubmittedFrameNs = 0L
    private var warmupFramesRemaining = 8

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

    // Smoothly interpolated 60Hz vehicle actuators (raw linear progress 0..1 -> cubic ease-in/out anim)
    private var rawFlWindow = 0f
    private var rawFrWindow = 0f
    private var rawRlWindow = 0f
    private var rawRrWindow = 0f
    private var rawSunroof = 0f
    private var rawDriverDoor = 0f
    private var rawPassengerDoor = 0f
    private var rawRearLeftDoor = 0f
    private var rawRearRightDoor = 0f
    private var rawTailgate = 0f
    private var rawHeadlights = 1f
    private var rawTaillights = 1f
    private var rawStrips = 0f

    private var animFlWindow = 0f
    private var animFrWindow = 0f
    private var animRlWindow = 0f
    private var animRrWindow = 0f
    private var animSunroof = 0f
    private var animDriverDoor = 0f
    private var animPassengerDoor = 0f
    private var animRearLeftDoor = 0f
    private var animRearRightDoor = 0f
    private var animTailgate = 0f
    private var animHeadlights = 1f
    private var animTaillights = 1f
    private var animStrips = 0f
    private var wheelSpinDeg = 0f

    // Reusable matrices for zero-allocation 60 FPS transforms & hotspot projection
    private val tmpMat = FloatArray(16)
    private val extDeltaMat = FloatArray(16)
    private val extLinearMat = FloatArray(16)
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
                scheduleFrame()
            }
        }
    @Volatile var onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null
    @Volatile var onPerfStatsUpdated: ((RendererPerfStats) -> Unit)? = null
    @Volatile var onAssetTelemetryUpdated: ((GltfAssetTelemetry) -> Unit)? = null

    private fun scheduleFrame(delayMs: Long = 0L) {
        if (!isFrameLoopRunning || isDestroyed || frameScheduled) return
        frameScheduled = true
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            if (delayMs > 0L) {
                choreographer.postFrameCallbackDelayed(this, delayMs)
            } else {
                choreographer.postFrameCallback(this)
            }
        } else {
            mainHandler.post {
                if (isFrameLoopRunning && !isDestroyed) {
                    if (delayMs > 0L) {
                        choreographer.postFrameCallbackDelayed(this, delayMs)
                    } else {
                        choreographer.postFrameCallback(this)
                    }
                } else {
                    frameScheduled = false
                }
            }
        }
    }

    fun applyCameraPreset(preset: CameraPreset) {
        inputBuffer.enqueue(GlInputCommand.SelectCameraPreset(preset))
        sceneDirty = true
        scheduleFrame()
    }

    fun setAutoOrbitEnabled(enabled: Boolean) {
        inputBuffer.enqueue(GlInputCommand.SetAutoOrbit(enabled))
        sceneDirty = true
        scheduleFrame()
    }

    fun setRequestedLodTier(tier: RenderLodTier) {
        inputBuffer.enqueue(GlInputCommand.SetRequestedLod(tier))
        sceneDirty = true
        scheduleFrame()
    }

    fun onDragOrbit(dx: Float, dy: Float) {
        inputBuffer.enqueue(GlInputCommand.DragOrbit(dx, dy))
        sceneDirty = true
        scheduleFrame()
    }

    fun onZoomScale(scaleFactor: Float) {
        inputBuffer.enqueue(GlInputCommand.PinchZoom(scaleFactor))
        sceneDirty = true
        scheduleFrame()
    }

    fun resetCameraToHero() {
        inputBuffer.enqueue(GlInputCommand.ResetCameraToHero)
        sceneDirty = true
        scheduleFrame()
    }

    fun loadExternalGlb(bytes: ByteArray, displayName: String): Boolean {
        if (assetLoader?.telemetry?.isExternalAsset == true &&
            lastLoadedExternalName == displayName &&
            lastLoadedExternalSize == bytes.size
        ) {
            return true
        }
        val ok = assetLoader?.loadExternalGlbBytes(bytes, displayName) ?: false
        if (ok) {
            lastLoadedExternalName = displayName
            lastLoadedExternalSize = bytes.size
            CoolrayRendererLifecycleTracker.recordFilamentGlbLoad(displayName)
            transformsDirty = true
            sceneDirty = true
            scheduleFrame()
        }
        return ok
    }

    fun clearExternalGlb() {
        lastLoadedExternalName = null
        lastLoadedExternalSize = -1
        assetLoader?.clearExternalGlb()
        transformsDirty = true
        sceneDirty = true
        scheduleFrame()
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

            attachedTextureView = textureView
            uiHelper?.detach()

            val helper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                isOpaque = true
                renderCallback = object : UiHelper.RendererCallback {
                    override fun onNativeWindowChanged(surface: Surface) {
                        val eng = engine ?: return
                        swapChain?.let {
                            runCatching { eng.flushAndWait() }
                            eng.destroySwapChain(it)
                        }
                        swapChain = eng.createSwapChain(surface)
                        sceneDirty = true
                        warmupFramesRemaining = 8
                    }

                    override fun onDetachedFromSurface() {
                        val eng = engine ?: return
                        swapChain?.let {
                            runCatching { eng.flushAndWait() }
                            eng.destroySwapChain(it)
                        }
                        swapChain = null
                    }

                    override fun onResized(width: Int, height: Int) {
                        viewportWidth = width.coerceAtLeast(1)
                        viewportHeight = height.coerceAtLeast(1)
                        updateViewportAndProjection(viewportWidth, viewportHeight)
                        sceneDirty = true
                        warmupFramesRemaining = 8
                        Log.i(TAG, "Filament onResized: ${viewportWidth}x${viewportHeight} tv=${attachedTextureView?.width}x${attachedTextureView?.height}")
                    }
                }
                attachTo(textureView)
            }
            uiHelper = helper

            sceneDirty = true
            resume()
        } catch (t: Throwable) {
            Log.e(TAG, "Filament initialization failed safely: ${t.message}", t)
        }
    }

    fun resume() {
        if (isDestroyed || !isInitialized) return
        sceneDirty = true
        if (!isFrameLoopRunning) {
            isFrameLoopRunning = true
            lastFrameNs = System.nanoTime()
            scheduleFrame()
            CoolrayRendererLifecycleTracker.recordFilamentResumed()
        } else {
            scheduleFrame()
        }
    }

    fun pause() {
        if (isFrameLoopRunning) {
            isFrameLoopRunning = false
            frameScheduled = false
            choreographer.removeFrameCallback(this)
            CoolrayRendererLifecycleTracker.recordFilamentPaused()
        }
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        CoolrayRendererLifecycleTracker.recordFilamentDestroyed()
        pause()
        performanceManager.detach()
        qualityAdapter.reset()

        val eng = engine
        try {
            uiHelper?.detach()
            uiHelper = null
            attachedTextureView = null

            if (eng != null) {
                runCatching { eng.flushAndWait() }
                swapChain?.let { eng.destroySwapChain(it) }
                swapChain = null
            }

            assetLoader?.destroy()
            assetLoader = null

            if (eng != null) {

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
                iblReflectionsTexture?.let { eng.destroyTexture(it) }
                iblReflectionsTexture = null
                skybox?.let { eng.destroySkybox(it) }
                skybox = null
                skyboxCubemapTexture?.let { eng.destroyTexture(it) }
                skyboxCubemapTexture = null

                view?.colorGrading = null
                colorGrading?.let { eng.destroyColorGrading(it) }
                colorGrading = null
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

        colorGrading = ColorGrading.Builder()
            .toneMapper(ToneMapper.ACES())
            .exposure(0.04f)
            .contrast(1.04f)
            .saturation(1.06f)
            .build(eng)
        vw.colorGrading = colorGrading

        setupStudioLights(eng, sc)
        applyStudioLightingRig(visualState.lighting)

        // Apply initial thermal-aware Filament shadow & MSAA quality profile
        val initialProfile = clampProfileForRuntimeGpu(
            qualityAdapter.resolveProfile(
                snapshot = performanceManager.snapshot.value,
                requestedLod = visualState.lodTier
            )
        )
        qualityAdapter.applyToFilament(vw, eng, keyLightEntity, initialProfile)

        val loader = CoolrayGltfAssetLoader(eng, sc)
        lodGovernor.setRequestedTier(visualState.lodTier)
        loader.preloadInitialDigitalTwin(lodGovernor.currentLod())
        assetLoader = loader
        isInitialized = true
        CoolrayRendererLifecycleTracker.recordFilamentCreated()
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
            .intensity(55_000f)
            .direction(-0.42f, -0.82f, -0.38f)
            .shadowOptions(shadowOpts)
            .castShadows(false)
            .build(eng, keyLightEntity)
        sc.addEntity(keyLightEntity)

        // Architectural Rim / Accent Backlight
        rimLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.86f, 0.90f, 1.0f)
            .intensity(26_000f)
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
        lastStudioMaterialLighting = null

        val skyColor: FloatArray
        val shIrradiance: FloatArray
        val keyRgb: FloatArray
        val keyIntensity: Float
        val rimRgb: FloatArray
        val rimIntensity: Float
        val iblIntensity: Float
        val fogDist: Float
        val fogDensity: Float

        when (lighting) {
            ShowroomLighting.BATTLE_STUDIO -> {
                // Dark graphite architectural studio with restrained Coolray Battle orange rim highlights
                skyColor = floatArrayOf(0.018f, 0.020f, 0.026f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.96f, 0.94f, 0.95f,
                    0.42f, 0.40f, 0.41f,
                    0.16f, 0.14f, 0.14f,
                    0.22f, 0.19f, 0.18f,
                    0.07f, 0.06f, 0.06f,
                    0.10f, 0.09f, 0.09f,
                    0.18f, 0.17f, 0.18f,
                    0.06f, 0.05f, 0.06f,
                    0.11f, 0.10f, 0.10f
                )
                keyRgb = floatArrayOf(1.00f, 0.98f, 0.96f)
                keyIntensity = 68_000f
                rimRgb = floatArrayOf(0.96f, 0.42f, 0.16f)
                rimIntensity = 27_000f
                iblIntensity = 25_000f
                fogDist = 18.0f
                fogDensity = 0.08f
            }
            ShowroomLighting.OBSIDIAN -> {
                // Dark stealth luxury studio: cool neutral softbox, controlled reflections
                skyColor = floatArrayOf(0.011f, 0.013f, 0.018f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.86f, 0.90f, 0.98f,
                    0.38f, 0.40f, 0.45f,
                    0.13f, 0.14f, 0.18f,
                    0.19f, 0.20f, 0.24f,
                    0.06f, 0.07f, 0.09f,
                    0.09f, 0.10f, 0.12f,
                    0.16f, 0.17f, 0.20f,
                    0.05f, 0.06f, 0.07f,
                    0.10f, 0.11f, 0.13f
                )
                keyRgb = floatArrayOf(0.95f, 0.97f, 1.00f)
                keyIntensity = 60_000f
                rimRgb = floatArrayOf(0.78f, 0.86f, 1.00f)
                rimIntensity = 21_000f
                iblIntensity = 22_500f
                fogDist = 16.5f
                fogDensity = 0.10f
            }
            ShowroomLighting.TOURING -> {
                // Neutral balanced twilight studio: comfortable contrast & accurate color response
                skyColor = floatArrayOf(0.022f, 0.027f, 0.036f, 1.0f)
                shIrradiance = floatArrayOf(
                    0.98f, 0.99f, 1.00f,
                    0.42f, 0.43f, 0.45f,
                    0.15f, 0.16f, 0.18f,
                    0.20f, 0.21f, 0.23f,
                    0.07f, 0.07f, 0.08f,
                    0.10f, 0.10f, 0.11f,
                    0.16f, 0.17f, 0.19f,
                    0.06f, 0.06f, 0.07f,
                    0.10f, 0.10f, 0.11f
                )
                keyRgb = floatArrayOf(1.00f, 0.97f, 0.93f)
                keyIntensity = 64_000f
                rimRgb = floatArrayOf(0.68f, 0.80f, 0.96f)
                rimIntensity = 22_000f
                iblIntensity = 25_000f
                fogDist = 20.0f
                fogDensity = 0.065f
            }
            ShowroomLighting.DAYLIGHT_STUDIO -> {
                // Bright controlled neutral architectural showroom for high paint/trim color accuracy
                skyColor = floatArrayOf(0.165f, 0.185f, 0.215f, 1.0f)
                shIrradiance = floatArrayOf(
                    1.28f, 1.30f, 1.34f,
                    0.56f, 0.57f, 0.60f,
                    0.18f, 0.19f, 0.21f,
                    0.22f, 0.23f, 0.24f,
                    0.08f, 0.08f, 0.09f,
                    0.12f, 0.12f, 0.13f,
                    0.22f, 0.22f, 0.24f,
                    0.08f, 0.08f, 0.09f,
                    0.14f, 0.14f, 0.15f
                )
                keyRgb = floatArrayOf(1.00f, 0.98f, 0.95f)
                keyIntensity = 86_000f
                rimRgb = floatArrayOf(0.92f, 0.96f, 1.00f)
                rimIntensity = 24_000f
                iblIntensity = 36_000f
                fogDist = 26.0f
                fogDensity = 0.045f
            }
        }

        val (newReflTex, newSkyCubeTex) = buildStudioCubemaps(eng, lighting)
        skybox?.let { eng.destroySkybox(it) }
        skyboxCubemapTexture?.let { eng.destroyTexture(it) }
        skyboxCubemapTexture = newSkyCubeTex
        skybox = if (newSkyCubeTex != null) {
            Skybox.Builder().environment(newSkyCubeTex).build(eng)
        } else {
            Skybox.Builder().color(skyColor[0], skyColor[1], skyColor[2], skyColor[3]).build(eng)
        }
        sc.skybox = skybox

        indirectLight?.let { eng.destroyIndirectLight(it) }
        iblReflectionsTexture?.let { eng.destroyTexture(it) }
        iblReflectionsTexture = newReflTex

        val iblBuilder = IndirectLight.Builder()
            .irradiance(3, shIrradiance)
            .intensity(iblIntensity)
        if (newReflTex != null) {
            iblBuilder.reflections(newReflTex)
        }
        indirectLight = iblBuilder.build(eng)
        sc.indirectLight = indirectLight

        val lm = eng.lightManager
        val keyInst = lm.getInstance(keyLightEntity)
        if (keyInst != 0) {
            lm.setColor(keyInst, keyRgb[0], keyRgb[1], keyRgb[2])
            lm.setIntensity(keyInst, keyIntensity)
        }
        val rimInst = lm.getInstance(rimLightEntity)
        if (rimInst != 0) {
            lm.setColor(rimInst, rimRgb[0], rimRgb[1], rimRgb[2])
            lm.setIntensity(rimInst, rimIntensity)
        }

        view?.fogOptions = View.FogOptions().apply {
            enabled = true
            color = floatArrayOf(skyColor[0], skyColor[1], skyColor[2])
            distance = fogDist
            cutOffDistance = 120f
            density = fogDensity
            maximumOpacity = 0.85f
            height = 0.25f
            heightFalloff = 0.45f
            fogColorFromIbl = false
        }
    }

    private fun smoothStepRange(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /**
     * Synthesizes paired HDR equirectangular textures -> cubemaps:
     * 1) Filtered specular cubemap with elongated overhead softbox ceiling & rim strips for sharp clearcoat reflection
     * 2) Unfiltered architectural gradient skybox cubemap eliminating any flat black void.
     */
    private fun buildStudioCubemaps(eng: Engine, lighting: ShowroomLighting): Pair<Texture?, Texture?> {
        return runCatching {
            val w = 256
            val h = 128
            val mipLevels = 9
            val useFloat16 = Texture.isTextureFormatSupported(eng, Texture.InternalFormat.RGBA16F) &&
                Texture.isTextureFormatMipmappable(eng, Texture.InternalFormat.RGBA16F)
            val useRgba8Fallback = !useFloat16 &&
                Texture.isTextureFormatMipmappable(eng, Texture.InternalFormat.RGBA8)
            if (!useFloat16 && !useRgba8Fallback) return@runCatching (null to null)

            val hdrPixels = FloatArray(w * h * 3)
            val skyPixels = FloatArray(w * h * 3)
            for (y in 0 until h) {
                val theta = ((y + 0.5f) / h) * PI.toFloat()
                val sinT = sin(theta)
                val cosT = cos(theta)
                for (x in 0 until w) {
                    val phi = (((x + 0.5f) / w) - 0.5f) * (2f * PI.toFloat())
                    val dx = sinT * cos(phi)
                    val dy = cosT
                    val dz = sinT * sin(phi)

                    var r: Float
                    var g: Float
                    var b: Float
                    val skyBase: FloatArray
                    when (lighting) {
                        ShowroomLighting.BATTLE_STUDIO -> {
                            skyBase = floatArrayOf(0.065f, 0.072f, 0.088f)
                        }
                        ShowroomLighting.OBSIDIAN -> {
                            skyBase = floatArrayOf(0.042f, 0.048f, 0.062f)
                        }
                        ShowroomLighting.TOURING -> {
                            skyBase = floatArrayOf(0.075f, 0.088f, 0.112f)
                        }
                        ShowroomLighting.DAYLIGHT_STUDIO -> {
                            skyBase = floatArrayOf(0.42f, 0.46f, 0.52f)
                        }
                    }

                    val domeT = ((dy + 0.25f) / 1.25f).coerceIn(0f, 1f)
                    val domeGain = if (lighting == ShowroomLighting.DAYLIGHT_STUDIO) 0.55f + 0.45f * domeT else 0.45f + 0.65f * domeT
                    r = skyBase[0] * domeGain
                    g = skyBase[1] * domeGain
                    b = skyBase[2] * domeGain

                    val idx = (y * w + x) * 3
                    skyPixels[idx] = r
                    skyPixels[idx + 1] = g
                    skyPixels[idx + 2] = b

                    // Smooth overhead softbox strips (two elongated parallel light rails + center diffuse canopy)
                    val railLeft = (1f - smoothStepRange(0.18f, 0.34f, abs(dx - 0.38f))) * smoothStepRange(0.58f, 0.80f, dy)
                    val railRight = (1f - smoothStepRange(0.18f, 0.34f, abs(dx + 0.38f))) * smoothStepRange(0.58f, 0.80f, dy)
                    val centerStrip = (1f - smoothStepRange(0.14f, 0.30f, abs(dx))) * smoothStepRange(0.68f, 0.86f, dy)
                    val overheadStrength = (railLeft + railRight + centerStrip * 1.15f) *
                        if (lighting == ShowroomLighting.DAYLIGHT_STUDIO) 6.5f else 9.0f
                    r += overheadStrength
                    g += overheadStrength * 0.99f
                    b += overheadStrength * 1.02f

                    // Smooth architectural side horizon strips
                    val sideHorizon = smoothStepRange(0.02f, 0.16f, dy) *
                        (1f - smoothStepRange(0.20f, 0.36f, dy)) *
                        smoothStepRange(0.52f, 0.82f, abs(dx))
                    if (sideHorizon > 0f) {
                        val rim = when (lighting) {
                            ShowroomLighting.BATTLE_STUDIO -> floatArrayOf(5.8f, 2.2f, 0.95f)
                            ShowroomLighting.OBSIDIAN -> floatArrayOf(5.0f, 5.5f, 6.4f)
                            ShowroomLighting.TOURING -> floatArrayOf(4.6f, 5.2f, 6.6f)
                            ShowroomLighting.DAYLIGHT_STUDIO -> floatArrayOf(4.2f, 4.4f, 4.7f)
                        }
                        r += rim[0] * sideHorizon; g += rim[1] * sideHorizon; b += rim[2] * sideHorizon
                    }

                    // Key light softbox along hero 3/4 direction
                    val keyDot = (dx * 0.48f + dy * 0.56f + dz * 0.67f)
                    val keySoft = smoothStepRange(0.78f, 0.96f, keyDot) * 7.8f
                    r += keySoft * 1.02f; g += keySoft; b += keySoft * 0.97f

                    // Subtle rear studio rim bar (-Z)
                    val rearBar = smoothStepRange(0.08f, 0.22f, dy) *
                        (1f - smoothStepRange(0.28f, 0.42f, dy)) *
                        smoothStepRange(0.68f, 0.92f, -dz)
                    if (rearBar > 0f) {
                        val accent = when (lighting) {
                            ShowroomLighting.BATTLE_STUDIO -> floatArrayOf(5.2f, 1.9f, 0.8f)
                            ShowroomLighting.OBSIDIAN -> floatArrayOf(3.8f, 4.2f, 5.2f)
                            ShowroomLighting.TOURING -> floatArrayOf(4.8f, 4.2f, 3.4f)
                            ShowroomLighting.DAYLIGHT_STUDIO -> floatArrayOf(3.6f, 3.8f, 4.0f)
                        }
                        r += accent[0] * rearBar; g += accent[1] * rearBar; b += accent[2] * rearBar
                    }

                    hdrPixels[idx] = r
                    hdrPixels[idx + 1] = g
                    hdrPixels[idx + 2] = b
                }
            }

            fun uploadEquirect(pixels: FloatArray): Texture {
                val tex = Texture.Builder()
                    .width(w)
                    .height(h)
                    .levels(mipLevels)
                    .sampler(Texture.Sampler.SAMPLER_2D)
                    .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
                    .format(if (useFloat16) Texture.InternalFormat.RGBA16F else Texture.InternalFormat.RGBA8)
                    .build(eng)
                if (useFloat16) {
                    val buf = ByteBuffer.allocateDirect(w * h * 4 * 2).order(ByteOrder.nativeOrder())
                    val oneHalf = floatToHalfBits(1.0f)
                    for (p in 0 until (w * h)) {
                        val i = p * 3
                        buf.putShort(floatToHalfBits(pixels[i]))
                        buf.putShort(floatToHalfBits(pixels[i + 1]))
                        buf.putShort(floatToHalfBits(pixels[i + 2]))
                        buf.putShort(oneHalf)
                    }
                    buf.flip()
                    tex.setImage(eng, 0, Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.HALF))
                } else {
                    val buf = ByteBuffer.allocateDirect(w * h * 4)
                    for (p in 0 until (w * h)) {
                        val i = p * 3
                        buf.put(((pixels[i] / (1f + pixels[i])) * 255f).toInt().coerceIn(0, 255).toByte())
                        buf.put(((pixels[i + 1] / (1f + pixels[i + 1])) * 255f).toInt().coerceIn(0, 255).toByte())
                        buf.put(((pixels[i + 2] / (1f + pixels[i + 2])) * 255f).toInt().coerceIn(0, 255).toByte())
                        buf.put(255.toByte())
                    }
                    buf.flip()
                    tex.setImage(eng, 0, Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.UBYTE))
                }
                tex.generateMipmaps(eng)
                return tex
            }

            val ctx = IBLPrefilterContext(eng)
            val eqToCube = IBLPrefilterContext.EquirectangularToCubemap(ctx)

            val equirectHdr = uploadEquirect(hdrPixels)
            val rawHdrCube = eqToCube.run(equirectHdr)
            eng.destroyTexture(equirectHdr)

            val specFilter = IBLPrefilterContext.SpecularFilter(ctx)
            val filteredIbl = specFilter.run(rawHdrCube)
            specFilter.destroy()
            eng.destroyTexture(rawHdrCube)

            val equirectSky = uploadEquirect(skyPixels)
            val skyCube = eqToCube.run(equirectSky)
            eng.destroyTexture(equirectSky)

            eqToCube.destroy()
            ctx.destroy()
            filteredIbl to skyCube
        }.getOrElse { null to null }
    }

    private fun floatToHalfBits(value: Float): Short {
        val fbits = value.toRawBits()
        val sign = (fbits ushr 16) and 0x8000
        val exp = ((fbits ushr 23) and 0xFF) - 127 + 15
        val mant = (fbits ushr 13) and 0x3FF
        return when {
            exp <= 0 -> sign.toShort()
            exp >= 31 -> (sign or 0x7C00).toShort()
            else -> (sign or (exp shl 10) or mant).toShort()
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
        frameScheduled = false
        if (!isFrameLoopRunning || isDestroyed) return

        val helper = uiHelper ?: return
        val eng = engine ?: return
        val scSwap = swapChain ?: return
        val rend = renderer ?: return
        val vw = view ?: return
        val loader = assetLoader ?: return

        if (!helper.isReadyToRender) {
            scheduleFrame(16L)
            return
        }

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
            warmupFramesRemaining = maxOf(warmupFramesRemaining, 6)
        }
        if (loader.assetGeneration != lastAssetGeneration) {
            lastAssetGeneration = loader.assetGeneration
            lastAccentApplied = null
            lastPaintHexApplied = null
            lastWheelFinishApplied = null
            lastStudioMaterialLighting = null
            lastHeadlightEmitValue = -1f
            lastTaillightEmitValue = -1f
            lastStripEmitValue = -1f
            transformsDirty = true
            sceneDirty = true
            warmupFramesRemaining = 8
        }

        val isAutoOrbiting = state.autoOrbit && !userPausedAutoOrbit && !isTransitioningPreset && abs(yawVelocity) <= 0.35f
        val hasActiveAnimation = isTransitioningPreset ||
            abs(yawVelocity) > 0.35f ||
            state.speedKmh > 0.5f ||
            hasPendingActuatorMotion(state) ||
            loader.hasPendingWork() ||
            warmupFramesRemaining > 0

        // Smart on-demand idle skip: 0% GPU/CPU and 0 Choreographer wakeups when completely at rest
        if (!sceneDirty && !hasActiveAnimation && !isAutoOrbiting) {
            lastFrameNs = System.nanoTime()
            return
        }

        // Schedule next frame only while actively dirty, animating, or auto-orbiting
        if (isAutoOrbiting && !sceneDirty && !hasActiveAnimation) {
            scheduleFrame(delayMs = 33L)
        } else {
            scheduleFrame()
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
            if (warmupFramesRemaining > 0) {
                warmupFramesRemaining -= 1
            }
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
        val targetRearLeft = if (state.rearLeftDoorOpen) 1f else 0f
        val targetRearRight = if (state.rearRightDoorOpen) 1f else 0f
        val targetTailgate = if (state.tailgateOpen) 1f else 0f
        val targetHead = if (state.headlightsOn) 1f else 0f
        val targetTail = if (state.taillightsOn) 1f else 0f
        val targetStrips = if (state.lightStripsOn) 1f else 0f
        return abs(state.frontLeftWindowOpenPct.coerceIn(0f, 1f) - rawFlWindow) > ACTUATOR_EPS ||
            abs(state.frontRightWindowOpenPct.coerceIn(0f, 1f) - rawFrWindow) > ACTUATOR_EPS ||
            abs(state.rearLeftWindowOpenPct.coerceIn(0f, 1f) - rawRlWindow) > ACTUATOR_EPS ||
            abs(state.rearRightWindowOpenPct.coerceIn(0f, 1f) - rawRrWindow) > ACTUATOR_EPS ||
            abs(state.sunroofOpenPct.coerceIn(0f, 1f) - rawSunroof) > ACTUATOR_EPS ||
            abs(targetDriver - rawDriverDoor) > ACTUATOR_EPS ||
            abs(targetPass - rawPassengerDoor) > ACTUATOR_EPS ||
            abs(targetRearLeft - rawRearLeftDoor) > ACTUATOR_EPS ||
            abs(targetRearRight - rawRearRightDoor) > ACTUATOR_EPS ||
            abs(targetTailgate - rawTailgate) > ACTUATOR_EPS ||
            abs(targetHead - rawHeadlights) > ACTUATOR_EPS ||
            abs(targetTail - rawTaillights) > ACTUATOR_EPS ||
            abs(targetStrips - rawStrips) > ACTUATOR_EPS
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
                zoomDistance = (zoomDistance / scaleFactor).coerceIn(2.6f, 8.8f)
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
        val eyeX = horizDist * sin(yawRad)
        val eyeY = targetY + zoomDistance * sin(pitchRad)
        val eyeZ = horizDist * cos(yawRad)

        cam.lookAt(eyeX, eyeY, eyeZ, 0.0, targetY.toDouble(), 0.04, 0.0, 1.0, 0.0)
        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX.toFloat(), eyeY.toFloat(), eyeZ.toFloat(),
            0f, targetY, 0.04f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    private fun updateActuatorInterpolation(dtSec: Float, state: VehicleProxyVisualState): Boolean {
        val prevFl = rawFlWindow
        val prevFr = rawFrWindow
        val prevRl = rawRlWindow
        val prevRr = rawRrWindow
        val prevRoof = rawSunroof
        val prevDrv = rawDriverDoor
        val prevPass = rawPassengerDoor
        val prevRearL = rawRearLeftDoor
        val prevRearR = rawRearRightDoor
        val prevTail = rawTailgate
        val prevHead = rawHeadlights
        val prevTailLight = rawTaillights
        val prevStrips = rawStrips
        val prevWheel = wheelSpinDeg

        rawFlWindow = advanceLinearProgress(rawFlWindow, state.frontLeftWindowOpenPct.coerceIn(0f, 1f), dtSec, WINDOW_DURATION_SEC)
        rawFrWindow = advanceLinearProgress(rawFrWindow, state.frontRightWindowOpenPct.coerceIn(0f, 1f), dtSec, WINDOW_DURATION_SEC)
        rawRlWindow = advanceLinearProgress(rawRlWindow, state.rearLeftWindowOpenPct.coerceIn(0f, 1f), dtSec, WINDOW_DURATION_SEC)
        rawRrWindow = advanceLinearProgress(rawRrWindow, state.rearRightWindowOpenPct.coerceIn(0f, 1f), dtSec, WINDOW_DURATION_SEC)
        rawSunroof = advanceSunroofProgress(rawSunroof, state.sunroofOpenPct.coerceIn(0f, 1f), dtSec)

        rawDriverDoor = advanceLinearProgress(rawDriverDoor, if (state.driverDoorOpen) 1f else 0f, dtSec, DOOR_DURATION_SEC)
        rawPassengerDoor = advanceLinearProgress(rawPassengerDoor, if (state.passengerDoorOpen) 1f else 0f, dtSec, DOOR_DURATION_SEC)
        rawRearLeftDoor = advanceLinearProgress(rawRearLeftDoor, if (state.rearLeftDoorOpen) 1f else 0f, dtSec, DOOR_DURATION_SEC)
        rawRearRightDoor = advanceLinearProgress(rawRearRightDoor, if (state.rearRightDoorOpen) 1f else 0f, dtSec, DOOR_DURATION_SEC)
        rawTailgate = advanceLinearProgress(rawTailgate, if (state.tailgateOpen) 1f else 0f, dtSec, TAILGATE_DURATION_SEC)
        rawHeadlights = advanceLinearProgress(rawHeadlights, if (state.headlightsOn) 1f else 0f, dtSec, LIGHT_DURATION_SEC)
        rawTaillights = advanceLinearProgress(rawTaillights, if (state.taillightsOn) 1f else 0f, dtSec, LIGHT_DURATION_SEC)
        rawStrips = advanceLinearProgress(rawStrips, if (state.lightStripsOn) 1f else 0f, dtSec, LIGHT_DURATION_SEC)

        animFlWindow = easeInOutCubic(rawFlWindow)
        animFrWindow = easeInOutCubic(rawFrWindow)
        animRlWindow = easeInOutCubic(rawRlWindow)
        animRrWindow = easeInOutCubic(rawRrWindow)
        val tiltRaw = (rawSunroof / SUNROOF_TILT_SPLIT).coerceIn(0f, 1f)
        val slideRaw = ((rawSunroof - SUNROOF_TILT_SPLIT) / (1f - SUNROOF_TILT_SPLIT)).coerceIn(0f, 1f)
        // Composite normalized progress keeping stage 1 (0..0.25) and stage 2 (0.25..1.0) separately cubic-eased
        animSunroof = if (rawSunroof <= SUNROOF_TILT_SPLIT) {
            easeInOutCubic(tiltRaw) * SUNROOF_TILT_SPLIT
        } else {
            SUNROOF_TILT_SPLIT + easeInOutCubic(slideRaw) * (1f - SUNROOF_TILT_SPLIT)
        }
        animDriverDoor = easeInOutCubic(rawDriverDoor)
        animPassengerDoor = easeInOutCubic(rawPassengerDoor)
        animRearLeftDoor = easeInOutCubic(rawRearLeftDoor)
        animRearRightDoor = easeInOutCubic(rawRearRightDoor)
        animTailgate = easeInOutCubic(rawTailgate)
        animHeadlights = easeInOutCubic(rawHeadlights)
        animTaillights = easeInOutCubic(rawTaillights)
        animStrips = easeInOutCubic(rawStrips)

        if (state.speedKmh > 0.5f) {
            val degPerSec = (state.speedKmh / 3.6f / 0.34f) * (180f / PI.toFloat())
            wheelSpinDeg = (wheelSpinDeg + degPerSec * dtSec) % 360f
        }

        return prevFl != rawFlWindow ||
            prevFr != rawFrWindow ||
            prevRl != rawRlWindow ||
            prevRr != rawRrWindow ||
            prevRoof != rawSunroof ||
            prevDrv != rawDriverDoor ||
            prevPass != rawPassengerDoor ||
            prevRearL != rawRearLeftDoor ||
            prevRearR != rawRearRightDoor ||
            prevTail != rawTailgate ||
            prevHead != rawHeadlights ||
            prevTailLight != rawTaillights ||
            prevStrips != rawStrips ||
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
        val loader = assetLoader ?: return
        val bindings = loader.nodeBindings
        val tm = eng.transformManager

        if (loader.telemetry.isExternalAsset) {
            applyExternalArticulatedTransforms(tm, bindings, eng)
            return
        }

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
                Matrix.translateM(tmpMat, 0, 0.835f, -0.35f * animFlWindow, -0.78f)
                Matrix.scaleM(tmpMat, 0, -1f, 1f, 1f)
                tm.setTransform(inst, tmpMat)
            }
        }
        if (bindings.frontRightWindow != 0) {
            val inst = tm.getInstance(bindings.frontRightWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, -0.835f, -0.35f * animFrWindow, -0.78f)
                tm.setTransform(inst, tmpMat)
            }
        }

        // 4. Rear Windows slide smoothly down into rear doors
        if (bindings.rearLeftWindow != 0) {
            val inst = tm.getInstance(bindings.rearLeftWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0f, -0.34f * animRlWindow, 0f)
                Matrix.scaleM(tmpMat, 0, -1f, 1f, 1f)
                tm.setTransform(inst, tmpMat)
            }
        }
        if (bindings.rearRightWindow != 0) {
            val inst = tm.getInstance(bindings.rearRightWindow)
            if (inst != 0) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0f, -0.34f * animRrWindow, 0f)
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

    private fun applyExternalParentPivotRotation(
        tm: com.google.android.filament.TransformManager,
        bindings: ArticulatedNodeBindings,
        entity: Int,
        angleDeg: Float,
        ax: Float,
        ay: Float,
        az: Float
    ) {
        if (entity == 0) return
        val base = bindings.initialTransforms[entity] ?: return
        val inst = tm.getInstance(entity)
        if (inst == 0) return
        if (abs(angleDeg) <= 0.05f) {
            tm.setTransform(inst, base)
        } else {
            System.arraycopy(base, 0, extLinearMat, 0, 16)
            extLinearMat[12] = 0f; extLinearMat[13] = 0f; extLinearMat[14] = 0f
            Matrix.setIdentityM(extDeltaMat, 0)
            Matrix.translateM(extDeltaMat, 0, base[12], base[13], base[14])
            Matrix.rotateM(extDeltaMat, 0, angleDeg, ax, ay, az)
            Matrix.multiplyMM(tmpMat, 0, extDeltaMat, 0, extLinearMat, 0)
            tm.setTransform(inst, tmpMat)
        }
    }

    private fun applyExternalWindowSlide(
        tm: com.google.android.filament.TransformManager,
        bindings: ArticulatedNodeBindings,
        entity: Int,
        openFraction: Float,
        pocketDyCm: Float,
        pocketDzCm: Float
    ) {
        if (entity == 0) return
        val base = bindings.initialTransforms[entity] ?: return
        val inst = tm.getInstance(entity)
        if (inst == 0) return
        if (openFraction <= 0.002f) {
            tm.setTransform(inst, base)
        } else {
            System.arraycopy(base, 0, tmpMat, 0, 16)
            tmpMat[13] = base[13] + openFraction * pocketDyCm
            tmpMat[14] = base[14] + openFraction * pocketDzCm
            tm.setTransform(inst, tmpMat)
        }
    }

    /**
     * Preserves factory GLB local transforms on external Geely Coolray assets, applying only
     * relative delta hinge rotations/slides when open so parts never detach from the chassis.
     */
    private fun applyExternalArticulatedTransforms(
        tm: com.google.android.filament.TransformManager,
        bindings: ArticulatedNodeBindings,
        eng: Engine
    ) {
        applyExternalParentPivotRotation(tm, bindings, bindings.driverDoorPivot, -54f * animDriverDoor, 0f, 0f, 1f)
        applyExternalParentPivotRotation(tm, bindings, bindings.passengerDoorPivot, 54f * animPassengerDoor, 0f, 0f, 1f)
        applyExternalParentPivotRotation(tm, bindings, bindings.rearLeftDoorPivot, -54f * animRearLeftDoor, 0f, 0f, 1f)
        applyExternalParentPivotRotation(tm, bindings, bindings.rearRightDoorPivot, 54f * animRearRightDoor, 0f, 0f, 1f)
        applyExternalParentPivotRotation(tm, bindings, bindings.tailgatePivot, -76f * animTailgate, 0f, 1f, 0f)

        // Independent Coolray door-local pocket slide vectors (parented in door cm coordinates)
        applyExternalWindowSlide(tm, bindings, bindings.frontLeftWindow, animFlWindow, pocketDyCm = -13.5f, pocketDzCm = -43.5f)
        applyExternalWindowSlide(tm, bindings, bindings.frontRightWindow, animFrWindow, pocketDyCm = 13.5f, pocketDzCm = -43.5f)
        applyExternalWindowSlide(tm, bindings, bindings.rearLeftWindow, animRlWindow, pocketDyCm = -12.5f, pocketDzCm = -38.5f)
        applyExternalWindowSlide(tm, bindings, bindings.rearRightWindow, animRrWindow, pocketDyCm = -12.5f, pocketDzCm = -38.5f)

        if (abs(wheelSpinDeg) > 0.05f) {
            applyExternalParentPivotRotation(tm, bindings, bindings.wheelFl, wheelSpinDeg, 1f, 0f, 0f)
            applyExternalParentPivotRotation(tm, bindings, bindings.wheelFr, wheelSpinDeg, 1f, 0f, 0f)
            applyExternalParentPivotRotation(tm, bindings, bindings.wheelRl, wheelSpinDeg, 1f, 0f, 0f)
            applyExternalParentPivotRotation(tm, bindings, bindings.wheelRr, wheelSpinDeg, 1f, 0f, 0f)
        }

        if (bindings.sunroofPivot != 0) {
            val base = bindings.initialTransforms[bindings.sunroofPivot]
            val inst = tm.getInstance(bindings.sunroofPivot)
            if (base != null && inst != 0) {
                val p = animSunroof.coerceIn(0f, 1f)
                if (p <= 0.002f) {
                    tm.setTransform(inst, base)
                } else {
                    val tiltStage = (p / SUNROOF_TILT_SPLIT).coerceIn(0f, 1f)
                    val slideStage = ((p - SUNROOF_TILT_SPLIT) / (1f - SUNROOF_TILT_SPLIT)).coerceIn(0f, 1f)
                    val tiltDeg = tiltStage * (1f - slideStage * 0.65f) * -4.6f
                    val tiltLiftZ = tiltStage * (1f - slideStage) * 1.4f
                    val liftZ = tiltLiftZ + slideStage * 3.8f
                    val slideX = slideStage * 40f
                    System.arraycopy(base, 0, extLinearMat, 0, 16)
                    extLinearMat[12] = 0f; extLinearMat[13] = 0f; extLinearMat[14] = 0f
                    Matrix.setIdentityM(extDeltaMat, 0)
                    Matrix.translateM(extDeltaMat, 0, base[12] + slideX, base[13], base[14] + liftZ)
                    Matrix.rotateM(extDeltaMat, 0, tiltDeg, 0f, 1f, 0f)
                    Matrix.multiplyMM(tmpMat, 0, extDeltaMat, 0, extLinearMat, 0)
                    tm.setTransform(inst, tmpMat)
                }
            }
        }

        val lm = eng.lightManager
        val cabinInst = lm.getInstance(cabinLightEntity)
        if (cabinInst != 0) {
            val doorFactor = maxOf(
                animDriverDoor, animPassengerDoor,
                animRearLeftDoor, animRearRightDoor, animTailgate
            )
            lm.setIntensity(cabinInst, 900f + doorFactor * 14_000f)
        }
    }

    private fun applyDynamicMaterials(state: VehicleProxyVisualState) {
        val mats = assetLoader?.materialBindings ?: return

        if (lastStudioMaterialLighting != state.lighting &&
            (mats.studioFloor.isNotEmpty() || mats.studioWall.isNotEmpty() || mats.studioSoffit.isNotEmpty())
        ) {
            lastStudioMaterialLighting = state.lighting
            when (state.lighting) {
                ShowroomLighting.BATTLE_STUDIO -> {
                    for (mi in mats.studioFloor) {
                        safeSetFloat4(mi, "baseColorFactor", 0.048f, 0.052f, 0.062f, 1f)
                        safeSetFloat(mi, "metallicFactor", 0.16f)
                        safeSetFloat(mi, "roughnessFactor", 0.22f)
                    }
                    for (mi in mats.studioWall) {
                        safeSetFloat4(mi, "baseColorFactor", 0.045f, 0.048f, 0.058f, 1f)
                    }
                    for (mi in mats.studioSoffit) {
                        safeSetFloat3(mi, "emissiveFactor", 0.92f, 0.88f, 0.84f)
                        safeSetFloat(mi, "emissiveStrength", 2.2f)
                    }
                    for (mi in mats.studioRing) {
                        safeSetFloat3(mi, "emissiveFactor", 0.90f, 0.34f, 0.12f)
                        safeSetFloat(mi, "emissiveStrength", 1.8f)
                    }
                }
                ShowroomLighting.OBSIDIAN -> {
                    for (mi in mats.studioFloor) {
                        safeSetFloat4(mi, "baseColorFactor", 0.024f, 0.028f, 0.036f, 1f)
                        safeSetFloat(mi, "metallicFactor", 0.20f)
                        safeSetFloat(mi, "roughnessFactor", 0.18f)
                    }
                    for (mi in mats.studioWall) {
                        safeSetFloat4(mi, "baseColorFactor", 0.022f, 0.025f, 0.032f, 1f)
                    }
                    for (mi in mats.studioSoffit) {
                        safeSetFloat3(mi, "emissiveFactor", 0.82f, 0.88f, 0.98f)
                        safeSetFloat(mi, "emissiveStrength", 1.6f)
                    }
                    for (mi in mats.studioRing) {
                        safeSetFloat3(mi, "emissiveFactor", 0.36f, 0.42f, 0.52f)
                        safeSetFloat(mi, "emissiveStrength", 0.9f)
                    }
                }
                ShowroomLighting.TOURING -> {
                    for (mi in mats.studioFloor) {
                        safeSetFloat4(mi, "baseColorFactor", 0.058f, 0.064f, 0.076f, 1f)
                        safeSetFloat(mi, "metallicFactor", 0.12f)
                        safeSetFloat(mi, "roughnessFactor", 0.26f)
                    }
                    for (mi in mats.studioWall) {
                        safeSetFloat4(mi, "baseColorFactor", 0.056f, 0.065f, 0.082f, 1f)
                    }
                    for (mi in mats.studioSoffit) {
                        safeSetFloat3(mi, "emissiveFactor", 0.95f, 0.92f, 0.86f)
                        safeSetFloat(mi, "emissiveStrength", 1.9f)
                    }
                    for (mi in mats.studioRing) {
                        safeSetFloat3(mi, "emissiveFactor", 0.65f, 0.52f, 0.32f)
                        safeSetFloat(mi, "emissiveStrength", 1.1f)
                    }
                }
                ShowroomLighting.DAYLIGHT_STUDIO -> {
                    for (mi in mats.studioFloor) {
                        safeSetFloat4(mi, "baseColorFactor", 0.24f, 0.26f, 0.30f, 1f)
                        safeSetFloat(mi, "metallicFactor", 0.05f)
                        safeSetFloat(mi, "roughnessFactor", 0.44f)
                    }
                    for (mi in mats.studioWall) {
                        safeSetFloat4(mi, "baseColorFactor", 0.28f, 0.31f, 0.36f, 1f)
                    }
                    for (mi in mats.studioSoffit) {
                        safeSetFloat3(mi, "emissiveFactor", 1.0f, 1.0f, 1.0f)
                        safeSetFloat(mi, "emissiveStrength", 2.8f)
                    }
                    for (mi in mats.studioRing) {
                        safeSetFloat3(mi, "emissiveFactor", 0.32f, 0.36f, 0.42f)
                        safeSetFloat(mi, "emissiveStrength", 0.6f)
                    }
                }
            }
        }

        if (lastWheelFinishApplied != state.wheelFinishId && mats.wheelRim.isNotEmpty()) {
            lastWheelFinishApplied = state.wheelFinishId
            val wheelPreset = com.hammoudalouai.coolraybattle.data.local.WheelFinishPreset.fromId(state.wheelFinishId)
            val tint = wheelPreset.tintRgb
            for (mi in mats.wheelRim) {
                safeSetFloat4(mi, "baseColorFactor", tint[0], tint[1], tint[2], 1f)
                safeSetFloat(mi, "metallicFactor", wheelPreset.metallic)
                safeSetFloat(mi, "roughnessFactor", wheelPreset.roughness)
            }
        }

        if ((lastAccentApplied != state.accentPreset || lastPaintHexApplied != state.customPaintHex) &&
            (mats.paintPrimary.isNotEmpty() || mats.caliperAccent.isNotEmpty())
        ) {
            lastAccentApplied = state.accentPreset
            lastPaintHexApplied = state.customPaintHex
            val paintArgb = state.customPaintHex?.let { 0xFF000000L or (it.toLong() and 0xFFFFFFL) }
                ?: state.accentPreset.bodyHex
            val bodyRgb = hexToLinearRgb(paintArgb)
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
            val glow = animHeadlights * 0.95f
            val strength = animHeadlights * 3.4f
            for (mi in mats.headlightLed) {
                safeSetFloat3(mi, "emissiveFactor", glow * 0.96f, glow * 0.99f, glow)
                safeSetFloat(mi, "emissiveStrength", strength)
            }
        }

        if (abs(animTaillights - lastTaillightEmitValue) > 0.02f) {
            lastTaillightEmitValue = animTaillights
            val tailGlow = animTaillights
            for (mi in mats.taillightLed) {
                safeSetFloat3(mi, "emissiveFactor", tailGlow * 0.98f, tailGlow * 0.06f, tailGlow * 0.10f)
                safeSetFloat(mi, "emissiveStrength", tailGlow * 3.8f)
            }
        }

        if (abs(animStrips - lastStripEmitValue) > 0.02f) {
            lastStripEmitValue = animStrips
            val stripGlow = animStrips
            for (mi in mats.lightStripLed) {
                safeSetFloat3(mi, "emissiveFactor", stripGlow * 0.98f, stripGlow * 0.92f, stripGlow * 0.78f)
                safeSetFloat(mi, "emissiveStrength", stripGlow * 2.6f)
            }
        }
    }

    private fun safeSetFloat(mi: com.google.android.filament.MaterialInstance, name: String, v: Float) {
        try {
            if (mi.material.hasParameter(name)) {
                mi.setParameter(name, v)
            }
        } catch (_: Throwable) {
            // Parameter absent on custom external glTF material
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
        val sideSign = if (assetLoader?.telemetry?.isExternalAsset == true) 1f else -1f
        cb(
            VehicleHotspotProjection(
                sunroof = projectWorldPoint(0.0f, 0.94f, -0.26f),
                frontWindow = projectWorldPoint(sideSign * 0.78f, 0.56f, 0.34f),
                headlights = projectWorldPoint(sideSign * 0.56f, 0.24f, 2.04f),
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
        private const val AUTO_ORBIT_FRAME_INTERVAL_NS = 32_000_000L
        private const val ACTUATOR_EPS = 0.002f
        const val DOOR_DURATION_SEC = 1.45f
        const val WINDOW_DURATION_SEC = 1.85f
        const val SUNROOF_TILT_SPLIT = 0.25f
        const val SUNROOF_TILT_DURATION_SEC = 1.25f
        const val SUNROOF_SLIDE_DURATION_SEC = 2.20f
        const val SUNROOF_DURATION_SEC = 2.20f
        const val TAILGATE_DURATION_SEC = 2.20f
        const val LIGHT_DURATION_SEC = 0.35f
        private val nativeInitialized = AtomicBoolean(false)

        fun easeInOutCubic(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            return if (c < 0.5f) {
                4f * c * c * c
            } else {
                val inv = -2f * c + 2f
                1f - (inv * inv * inv) / 2f
            }
        }

        fun advanceSunroofProgress(current: Float, target: Float, dtSec: Float): Float {
            val clampedTarget = target.coerceIn(0f, 1f)
            val diff = clampedTarget - current
            if (abs(diff) <= ACTUATOR_EPS) return clampedTarget
            val inTiltZone = (current < SUNROOF_TILT_SPLIT && diff > 0f) ||
                (current <= SUNROOF_TILT_SPLIT + ACTUATOR_EPS && diff < 0f)
            val ratePerSec = if (inTiltZone) {
                SUNROOF_TILT_SPLIT / SUNROOF_TILT_DURATION_SEC
            } else {
                (1f - SUNROOF_TILT_SPLIT) / SUNROOF_SLIDE_DURATION_SEC
            }
            val maxStep = (dtSec * ratePerSec).coerceAtLeast(0f)
            return if (abs(diff) <= maxStep) {
                clampedTarget
            } else {
                (current + if (diff > 0f) maxStep else -maxStep).coerceIn(0f, 1f)
            }
        }

        fun advanceLinearProgress(current: Float, target: Float, dtSec: Float, durationSec: Float): Float {
            val clampedTarget = target.coerceIn(0f, 1f)
            val diff = clampedTarget - current
            if (abs(diff) <= ACTUATOR_EPS) return clampedTarget
            val maxStep = (dtSec / durationSec.coerceAtLeast(0.05f)).coerceAtLeast(0f)
            return if (abs(diff) <= maxStep) {
                clampedTarget
            } else {
                (current + if (diff > 0f) maxStep else -maxStep).coerceIn(0f, 1f)
            }
        }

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
    isVisible: Boolean = true,
    resetSignal: Int = 0,
    externalGlbBytes: Pair<String, ByteArray>? = null,
    onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null,
    onPerfStatsUpdated: ((RendererPerfStats) -> Unit)? = null,
    onAssetTelemetryUpdated: ((GltfAssetTelemetry) -> Unit)? = null,
    resetOnDoubleTap: Boolean = true,
    respectLauncherSafeZones: Boolean = false,
    sharedRenderer: VehicleRenderer? = null,
    onDoubleTapReset: () -> Unit = {}
) {
    val ownRenderer = sharedRenderer == null
    val vehicleRenderer = remember(sharedRenderer) { sharedRenderer ?: VehicleRenderer() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsVisible by rememberUpdatedState(isVisible)
    var surfaceReady by remember { mutableStateOf(false) }
    var hostTextureView by remember { mutableStateOf<TextureView?>(null) }

    LaunchedEffect(isVisible, surfaceReady, hostTextureView) {
        val tv = hostTextureView
        if (isVisible) {
            if (surfaceReady && tv != null && !vehicleRenderer.isAttachedTo(tv)) {
                vehicleRenderer.attachToTextureView(tv)
            }
            vehicleRenderer.resume()
        } else if (ownRenderer || (tv != null && vehicleRenderer.isAttachedTo(tv))) {
            vehicleRenderer.pause()
        }
    }

    // Defer TextureView creation briefly so MainActivity's initial SurfaceSyncGroup commits cleanly
    LaunchedEffect(Unit) {
        if (ownRenderer) {
            delay(200L)
        }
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

    DisposableEffect(lifecycleOwner, vehicleRenderer, ownRenderer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (currentIsVisible) vehicleRenderer.resume()
                Lifecycle.Event.ON_PAUSE -> vehicleRenderer.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (ownRenderer) {
                vehicleRenderer.destroy()
            }
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val topSafePx = with(density) { 128.dp.toPx() }
    val bottomSafePx = with(density) { 132.dp.toPx() }
    val edgeSafePx = with(density) { 36.dp.toPx() }
    val tapSlopSqPx = with(density) { 14.dp.toPx() }.let { it * it }

    Box(
        modifier = modifier
            .pointerInput(respectLauncherSafeZones, topSafePx, bottomSafePx, edgeSafePx, tapSlopSqPx) {
                var lastTapUpMs = 0L
                var lastTapX = 0f
                var lastTapY = 0f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val containerW = size.width.toFloat()
                    val containerH = size.height.toFloat()
                    val topZone = minOf(topSafePx, containerH * 0.18f)
                    val bottomZone = minOf(bottomSafePx, containerH * 0.18f)
                    val ownsTouch = !respectLauncherSafeZones || (
                        down.position.y > topZone &&
                            down.position.y < (containerH - bottomZone) &&
                            down.position.x > edgeSafePx &&
                            down.position.x < (containerW - edgeSafePx)
                        )
                    if (!ownsTouch) {
                        var pinchStarted = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break
                            if (activeChanges.size > 1) pinchStarted = true
                            if (pinchStarted) {
                                val pan = event.calculatePan()
                                val zoom = event.calculateZoom()
                                if (pan.x != 0f || pan.y != 0f) vehicleRenderer.onDragOrbit(pan.x, pan.y)
                                if (zoom != 1f) vehicleRenderer.onZoomScale(zoom)
                                activeChanges.forEach { it.consume() }
                            }
                        }
                        return@awaitEachGesture
                    }

                    // 3D vehicle interaction area owns the gesture from down until release/cancel.
                    var maxDistSq = 0f
                    var usedMultiTouch = false
                    var lastCentroidX = down.position.x
                    var lastCentroidY = down.position.y
                    var lastPressedCount = 1
                    var loggedOrbit = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val activeChanges = event.changes.filter { it.pressed }
                        if (activeChanges.isEmpty()) break
                        if (activeChanges.size > 1) usedMultiTouch = true

                        var sumX = 0f
                        var sumY = 0f
                        for (c in activeChanges) {
                            sumX += c.position.x
                            sumY += c.position.y
                            val dx0 = c.position.x - down.position.x
                            val dy0 = c.position.y - down.position.y
                            val dSq = dx0 * dx0 + dy0 * dy0
                            if (dSq > maxDistSq) maxDistSq = dSq
                        }
                        val cx = sumX / activeChanges.size
                        val cy = sumY / activeChanges.size
                        if (activeChanges.size == lastPressedCount) {
                            val panX = cx - lastCentroidX
                            val panY = cy - lastCentroidY
                            if (abs(panX) > 0.1f || abs(panY) > 0.1f) {
                                if (!loggedOrbit) {
                                    loggedOrbit = true
                                    Log.i("VehicleRenderer", "3D orbit drag active dx=$panX dy=$panY")
                                }
                                vehicleRenderer.onDragOrbit(panX, panY)
                            }
                        }
                        lastCentroidX = cx
                        lastCentroidY = cy
                        lastPressedCount = activeChanges.size

                        val zoom = event.calculateZoom()
                        if (zoom != 1f) {
                            vehicleRenderer.onZoomScale(zoom)
                        }
                        activeChanges.forEach { it.consume() }
                    }

                    if (!usedMultiTouch && maxDistSq <= tapSlopSqPx) {
                        val now = System.currentTimeMillis()
                        val tapDistSq = (down.position.x - lastTapX).let { it * it } +
                            (down.position.y - lastTapY).let { it * it }
                        if (now - lastTapUpMs <= 340L && tapDistSq <= tapSlopSqPx * 4f) {
                            lastTapUpMs = 0L
                            if (resetOnDoubleTap) {
                                vehicleRenderer.resetCameraToHero()
                            }
                            onDoubleTapReset()
                        } else {
                            lastTapUpMs = now
                            lastTapX = down.position.x
                            lastTapY = down.position.y
                        }
                    }
                }
            }
    ) {
        if (surfaceReady) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { tv ->
                        hostTextureView = tv
                        if (currentIsVisible) {
                            vehicleRenderer.attachToTextureView(tv)
                        }
                    }
                },
                onRelease = { tv ->
                    if (ownRenderer || vehicleRenderer.isAttachedTo(tv)) {
                        vehicleRenderer.pause()
                    }
                    if (hostTextureView === tv) {
                        hostTextureView = null
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
