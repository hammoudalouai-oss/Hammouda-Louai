package com.hammoudalouai.coolraybattle.garage3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.hammoudalouai.coolraybattle.data.local.RenderLodTier
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class CameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val zoom: Float,
    val targetY: Float = 0.04f
) {
    THREE_QUARTER("Hero 3/4", 38f, 13f, 5.20f, 0.04f),
    FRONT("Front", 4f, 9f, 4.95f, 0.04f),
    FRONT_LEFT("Front L", 322f, 12f, 5.15f, 0.04f),
    FRONT_RIGHT("Front R", 42f, 12f, 5.15f, 0.04f),
    SIDE("Side", 90f, 8f, 5.45f, 0.04f),
    REAR_LEFT("Rear L", 218f, 13f, 5.15f, 0.06f),
    REAR_RIGHT("Rear R", 142f, 13f, 5.15f, 0.06f),
    REAR("Rear", 176f, 12f, 5.05f, 0.06f),
    TOP("Top", 32f, 54f, 6.20f, 0.0f),
    ROOF("Sunroof", 46f, 36f, 4.20f, 0.45f)
}

data class ProjectedHotspot(
    val nx: Float, // 0..1 normalized screen X
    val ny: Float, // 0..1 normalized screen Y (top=0, bottom=1)
    val visible: Boolean
)

data class VehicleHotspotProjection(
    val sunroof: ProjectedHotspot = ProjectedHotspot(0.50f, 0.34f, false),
    val frontWindow: ProjectedHotspot = ProjectedHotspot(0.46f, 0.48f, false),
    val headlights: ProjectedHotspot = ProjectedHotspot(0.32f, 0.56f, false),
    val rearWing: ProjectedHotspot = ProjectedHotspot(0.68f, 0.42f, false)
)

data class VehicleProxyVisualState(
    val accentPreset: BattleAccentPreset = BattleAccentPreset.BATTLE,
    val lighting: ShowroomLighting = ShowroomLighting.BATTLE_STUDIO,
    val frontLeftWindowOpenPct: Float = 0f,
    val frontRightWindowOpenPct: Float = 0f,
    val rearLeftWindowOpenPct: Float = 0f,
    val rearRightWindowOpenPct: Float = 0f,
    val sunroofOpenPct: Float = 0f,
    val driverDoorOpen: Boolean = false,
    val passengerDoorOpen: Boolean = false,
    val headlightsOn: Boolean = true,
    val speedKmh: Float = 0f,
    val autoOrbit: Boolean = true,
    val showroomHighDetail: Boolean = true,
    val lodTier: RenderLodTier = RenderLodTier.SHOWROOM_LOD,
    val rearLeftDoorOpen: Boolean = false,
    val rearRightDoorOpen: Boolean = false,
    val tailgateOpen: Boolean = false,
    val taillightsOn: Boolean = true,
    val lightStripsOn: Boolean = false,
    val customPaintHex: Int? = null,
    val customPaintName: String? = null,
    val wheelFinishId: String = "BATTLE_AXE_DARK"
)

private class GpuMeshVbo(
    val posVbo: Int,
    val normVbo: Int,
    val vertexCount: Int
)

private class CoolrayGpuBundle(
    val body: GpuMeshVbo,
    val hoodDome: GpuMeshVbo,
    val windshield: GpuMeshVbo,
    val rearGlass: GpuMeshVbo,
    val frontWindowGlass: GpuMeshVbo,
    val rearWindowGlass: GpuMeshVbo,
    val doorPanelLeft: GpuMeshVbo,
    val doorPanelRight: GpuMeshVbo,
    val roofFrame: GpuMeshVbo,
    val fenderArch: GpuMeshVbo,
    val wheelWell: GpuMeshVbo,
    val tireHigh: GpuMeshVbo,
    val tireMed: GpuMeshVbo,
    val tireLow: GpuMeshVbo,
    val wheelBarrel: GpuMeshVbo,
    val wheelRotor: GpuMeshVbo,
    val caliper: GpuMeshVbo,
    val exhaustPipe: GpuMeshVbo,
    val lightBeam: GpuMeshVbo,
    val turntable: GpuMeshVbo,
    val studioFloor: GpuMeshVbo,
    val shadowDisk: GpuMeshVbo,
    val accentRing: GpuMeshVbo,
    val innerRing: GpuMeshVbo,
    val trimBox: GpuMeshVbo
)

/**
 * Flagship Real-Time 60 FPS GPU-Driven OpenGL ES 3D Engine for the 2026 Geely Coolray L Battle.
 *
 * Key architecture features:
 * - Hardware GPU Vertex Buffer Objects (VBOs) uploaded once per EGL context for zero per-frame CPU copy.
 * - GPU Vertex-Shader Articulation (uAnimMode / uAnimProgress / uAnimAux):
 *     * Mode 1 (WINDOW_SLIDE): Smoothly slides all 4 slanted side windows into the door pockets.
 *     * Mode 2 (SUNROOF_TILT_SLIDE): Authentic 2-stage Coolray panoramic sunroof (0..22% tilt vent, 22..100% slide).
 *     * Mode 3 (DOOR_HINGE_SWING): Smoothly swings sculpted Driver & Passenger doors + mirrors + glass around A-pillar hinges.
 * - Full 3D recessed dark-leather/crimson-bolster cabin interior, steering wheel, and glowing 14.6" Flyme Auto display
 *   visible whenever windows, doors, or panoramic sunroof are opened.
 * - Lock-free Input Event Buffering (GlInputEventBuffer) & Adaptive Level-of-Detail Governor (AdaptiveLodGovernor).
 * - Live 3D-to-2D vehicle hotspot projection and smooth headlight/taillight volumetric beams.
 */
class CoolrayProxyRenderer : GLSurfaceView.Renderer {

    val inputBuffer = GlInputEventBuffer()
    private val lodGovernor = AdaptiveLodGovernor()

    @Volatile var yawDeg: Float = CameraPreset.THREE_QUARTER.yawDeg
    @Volatile var pitchDeg: Float = CameraPreset.THREE_QUARTER.pitchDeg
    @Volatile var zoomDistance: Float = CameraPreset.THREE_QUARTER.zoom
    @Volatile var targetY: Float = CameraPreset.THREE_QUARTER.targetY

    private var goalYawDeg: Float = CameraPreset.THREE_QUARTER.yawDeg
    private var goalPitchDeg: Float = CameraPreset.THREE_QUARTER.pitchDeg
    private var goalZoom: Float = CameraPreset.THREE_QUARTER.zoom
    private var goalTargetY: Float = CameraPreset.THREE_QUARTER.targetY
    private var isTransitioningPreset: Boolean = false
    private var yawVelocity: Float = 0f
    private var userPausedAutoOrbit: Boolean = false

    // Smoothly interpolated real-time vehicle actuator states (0..1) evaluated at 60Hz on GL thread
    private var animFlWindow: Float = 0f
    private var animFrWindow: Float = 0f
    private var animRlWindow: Float = 0f
    private var animRrWindow: Float = 0f
    private var animSunroof: Float = 0f
    private var animDriverDoor: Float = 0f
    private var animPassengerDoor: Float = 0f
    private var animHeadlights: Float = 1f
    private var wheelSpinDeg: Float = 0f

    @Volatile var visualState: VehicleProxyVisualState = VehicleProxyVisualState()
    @Volatile var onHotspotsProjected: ((VehicleHotspotProjection) -> Unit)? = null
    @Volatile var onPerfStatsUpdated: ((RendererPerfStats) -> Unit)? = null

    private var program = 0
    private var aPosition = 0
    private var aNormal = 0
    private var uMvpMatrix = 0
    private var uModelMatrix = 0
    private var uNormalMatrix = 0
    private var uCameraPos = 0
    private var uColor = 0
    private var uRimColor = 0
    private var uKeyLightDir = 0
    private var uShininess = 0
    private var uSpecularStrength = 0
    private var uFresnelStrength = 0
    private var uEmissive = 0
    private var uReflectivity = 0
    // GPU-driven articulation uniforms
    private var uAnimMode = 0
    private var uAnimProgress = 0
    private var uAnimAux = 0
    private var uAnimAux2 = 0

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val invModelMatrix = FloatArray(16)
    private val normalMatrix4 = FloatArray(16)
    private val normalMatrix3 = FloatArray(9)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val tmpVec4 = FloatArray(4)
    private val tmpClip4 = FloatArray(4)

    private var gpuMeshes: CoolrayGpuBundle? = null

    private var lastFrameNs = System.nanoTime()
    private var pulsePhase = 0f
    private var lastHotspotEmitMs = 0L
    private var lastPerfEmitMs = 0L

    fun applyCameraPreset(preset: CameraPreset) {
        inputBuffer.enqueue(GlInputCommand.SelectCameraPreset(preset))
    }

    fun setAutoOrbitEnabled(enabled: Boolean) {
        inputBuffer.enqueue(GlInputCommand.SetAutoOrbit(enabled))
    }

    fun setRequestedLodTier(tier: RenderLodTier) {
        inputBuffer.enqueue(GlInputCommand.SetRequestedLod(tier))
    }

    fun onDragOrbit(dx: Float, dy: Float) {
        inputBuffer.enqueue(GlInputCommand.DragOrbit(dx, dy))
    }

    fun onZoomScale(scaleFactor: Float) {
        inputBuffer.enqueue(GlInputCommand.PinchZoom(scaleFactor))
    }

    fun resetCameraToHero() {
        inputBuffer.enqueue(GlInputCommand.ResetCameraToHero)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val cpuBundle = CoolrayMeshBuilder.acquireMeshBundle()
        gpuMeshes = uploadBundleToGpu(cpuBundle)

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uNormalMatrix = GLES20.glGetUniformLocation(program, "uNormalMatrix")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uRimColor = GLES20.glGetUniformLocation(program, "uRimColor")
        uKeyLightDir = GLES20.glGetUniformLocation(program, "uKeyLightDir")
        uShininess = GLES20.glGetUniformLocation(program, "uShininess")
        uSpecularStrength = GLES20.glGetUniformLocation(program, "uSpecularStrength")
        uFresnelStrength = GLES20.glGetUniformLocation(program, "uFresnelStrength")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uReflectivity = GLES20.glGetUniformLocation(program, "uReflectivity")
        uAnimMode = GLES20.glGetUniformLocation(program, "uAnimMode")
        uAnimProgress = GLES20.glGetUniformLocation(program, "uAnimProgress")
        uAnimAux = GLES20.glGetUniformLocation(program, "uAnimAux")
        uAnimAux2 = GLES20.glGetUniformLocation(program, "uAnimAux2")

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        // Calibrated for 16:9 automotive head-unit viewports (~34° vertical FOV at 16:9),
        // smoothly adapting on narrower/wider screens so the vehicle remains centered and unclipped.
        val minHorizHalfRad = Math.toRadians(28.5)
        val computedVertFov = Math.toDegrees(2.0 * atan(tan(minHorizHalfRad) / aspect.toDouble())).toFloat()
        val finalFovY = computedVertFov.coerceIn(33f, 60f)
        Matrix.perspectiveM(projectionMatrix, 0, finalFovY, aspect, 0.25f, 55f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val bundle = gpuMeshes ?: return
        val frameStartNs = System.nanoTime()
        val dtSec = ((frameStartNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.06f)
        lastFrameNs = frameStartNs
        pulsePhase = (pulsePhase + dtSec * 1.4f) % (2f * PI.toFloat())

        // 1. Drain buffered input events atomically (lock-free coalesced drag/zoom/preset commands)
        inputBuffer.drainAndApply(
            onDrag = { dx, dy ->
                isTransitioningPreset = false
                userPausedAutoOrbit = true
                val deltaYaw = dx * 0.34f
                yawDeg = normalizeAngle(yawDeg + deltaYaw)
                yawVelocity = (deltaYaw * 14f).coerceIn(-180f, 180f)
                pitchDeg = (pitchDeg + dy * 0.22f).coerceIn(6f, 62f)
            },
            onZoom = { scaleFactor ->
                isTransitioningPreset = false
                zoomDistance = (zoomDistance / scaleFactor).coerceIn(3.4f, 7.6f)
            },
            onCameraPreset = { preset ->
                goalYawDeg = preset.yawDeg
                goalPitchDeg = preset.pitchDeg
                goalZoom = preset.zoom
                goalTargetY = preset.targetY
                yawVelocity = 0f
                isTransitioningPreset = true
            },
            onResetHero = {
                userPausedAutoOrbit = false
                goalYawDeg = CameraPreset.THREE_QUARTER.yawDeg
                goalPitchDeg = CameraPreset.THREE_QUARTER.pitchDeg
                goalZoom = CameraPreset.THREE_QUARTER.zoom
                goalTargetY = CameraPreset.THREE_QUARTER.targetY
                yawVelocity = 0f
                isTransitioningPreset = true
            },
            onAutoOrbit = { enabled ->
                userPausedAutoOrbit = !enabled
            },
            onRequestedLod = { tier ->
                lodGovernor.setRequestedTier(tier)
            }
        )

        val state = visualState
        updateCamera(dtSec, state)
        updateActuatorAnimations(dtSec, state)

        val activeLod = lodGovernor.currentLod()

        when (state.lighting) {
            ShowroomLighting.BATTLE_STUDIO -> GLES20.glClearColor(0.050f, 0.030f, 0.025f, 1.0f)
            ShowroomLighting.OBSIDIAN -> GLES20.glClearColor(0.028f, 0.032f, 0.042f, 1.0f)
            ShowroomLighting.TOURING -> GLES20.glClearColor(0.032f, 0.040f, 0.052f, 1.0f)
            ShowroomLighting.DAYLIGHT_STUDIO -> GLES20.glClearColor(0.18f, 0.21f, 0.25f, 1.0f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val pivotZ = 0.04f
        val eyeX = (zoomDistance * cos(pitchRad) * sin(yawRad)).toFloat()
        val eyeY = (zoomDistance * sin(pitchRad) + targetY).toFloat()
        val eyeZ = (zoomDistance * cos(pitchRad) * cos(yawRad) + pivotZ).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, targetY, pivotZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uCameraPos, eyeX, eyeY, eyeZ)

        val accentRgb = argbToRgb(state.accentPreset.caliperHex)
        when (state.lighting) {
            ShowroomLighting.BATTLE_STUDIO -> {
                GLES20.glUniform3f(uKeyLightDir, 0.44f, 0.86f, 0.36f)
                GLES20.glUniform3f(uRimColor, 0.96f, 0.44f, 0.20f)
            }
            ShowroomLighting.OBSIDIAN -> {
                GLES20.glUniform3f(uKeyLightDir, 0.32f, 0.94f, 0.44f)
                GLES20.glUniform3f(uRimColor, 0.66f, 0.76f, 0.92f)
            }
            ShowroomLighting.TOURING -> {
                GLES20.glUniform3f(uKeyLightDir, -0.28f, 0.90f, 0.50f)
                GLES20.glUniform3f(uRimColor, 0.85f, 0.72f, 0.52f)
            }
            ShowroomLighting.DAYLIGHT_STUDIO -> {
                GLES20.glUniform3f(uKeyLightDir, 0.36f, 0.96f, 0.40f)
                GLES20.glUniform3f(uRimColor, 0.96f, 0.98f, 1.00f)
            }
        }

        val bodyRgb = argbToRgb(state.accentPreset.bodyHex)
        val roofRgb = argbToRgb(state.accentPreset.roofHex)
        val caliperRgb = accentRgb

        // =========================================================================
        // 1. ARCHITECTURAL STUDIO FLOOR, TURNTABLE & CONTACT SHADOWS
        // =========================================================================
        drawVbo(bundle.studioFloor, ty = -0.56f, r = 0.040f, g = 0.044f, b = 0.054f, shininess = 48f, spec = 0.32f, fresnel = 0.30f, reflectivity = 0.25f)
        drawVbo(bundle.turntable, ty = -0.525f, r = 0.070f, g = 0.076f, b = 0.090f, shininess = 68f, spec = 0.48f, fresnel = 0.34f, reflectivity = 0.35f)
        drawVbo(bundle.innerRing, ty = -0.488f, r = 0.28f, g = 0.31f, b = 0.38f, a = 0.45f, shininess = 32f, spec = 0.2f, fresnel = 0.1f, emissive = 0.12f, reflectivity = 0.1f)
        val ringGlow = 0.62f + 0.14f * sin(pulsePhase)
        drawVbo(bundle.accentRing, ty = -0.487f, r = accentRgb[0], g = accentRgb[1], b = accentRgb[2], a = 0.92f, shininess = 16f, spec = 0.1f, fresnel = 0.1f, emissive = ringGlow, reflectivity = 0.05f)
        drawVbo(bundle.shadowDisk, ty = -0.486f, sx = 1.16f, sz = 2.34f, r = 0.008f, g = 0.010f, b = 0.012f, a = 0.56f, shininess = 2f, spec = 0f, fresnel = 0f, reflectivity = 0f)
        drawVbo(bundle.shadowDisk, ty = -0.484f, sx = 0.90f, sz = 1.98f, r = 0.004f, g = 0.005f, b = 0.006f, a = 0.85f, shininess = 2f, spec = 0f, fresnel = 0f, reflectivity = 0f)

        // =========================================================================
        // 2. SCULPTED 2026 COOLRAY BATTLE CLEARCOAT BODY, HOOD & ROCKER SKIRTS
        // =========================================================================
        drawVbo(bundle.body, r = bodyRgb[0], g = bodyRgb[1], b = bodyRgb[2], shininess = 100f, spec = 0.92f, fresnel = 0.46f, reflectivity = 0.60f)
        drawVbo(bundle.hoodDome, r = bodyRgb[0], g = bodyRgb[1], b = bodyRgb[2], shininess = 108f, spec = 0.96f, fresnel = 0.48f, reflectivity = 0.64f)

        if (activeLod != ActiveGpuLod.LOW) {
            drawRotatedBox(bundle.trimBox, -0.58f, 0.495f, 1.38f, 0.14f, 0.018f, 0.24f, 8f, -6f, -6f, 0.04f, 0.045f, 0.055f, shininess = 72f, spec = 0.65f, reflectivity = 0.35f)
            drawRotatedBox(bundle.trimBox,  0.58f, 0.495f, 1.38f, 0.14f, 0.018f, 0.24f, 8f,  6f,  6f, 0.04f, 0.045f, 0.055f, shininess = 72f, spec = 0.65f, reflectivity = 0.35f)
        }

        // Aerodynamic lower rocker skirts + Battle Crimson side blades
        drawBox(bundle.trimBox, 0f, -0.175f, 0.04f, 1.72f, 0.095f, 1.88f, 0.042f, 0.046f, 0.054f, shininess = 42f, spec = 0.35f, reflectivity = 0.22f)
        drawBox(bundle.trimBox, -0.875f, -0.145f, 0.04f, 0.025f, 0.026f, 1.76f, caliperRgb[0], caliperRgb[1], caliperRgb[2], shininess = 60f, spec = 0.55f, emissive = 0.20f, reflectivity = 0.3f)
        drawBox(bundle.trimBox,  0.875f, -0.145f, 0.04f, 0.025f, 0.026f, 1.76f, caliperRgb[0], caliperRgb[1], caliperRgb[2], shininess = 60f, spec = 0.55f, emissive = 0.20f, reflectivity = 0.3f)

        // Rear door handles (static)
        drawBox(bundle.trimBox, -0.905f, 0.37f, -0.68f, 0.026f, 0.032f, 0.16f, 0.72f, 0.76f, 0.82f, shininess = 110f, spec = 0.9f, reflectivity = 0.65f)
        drawBox(bundle.trimBox,  0.905f, 0.37f, -0.68f, 0.026f, 0.032f, 0.16f, 0.72f, 0.76f, 0.82f, shininess = 110f, spec = 0.9f, reflectivity = 0.65f)

        // =========================================================================
        // 3. REAL 3D RECESSED CABIN INTERIOR (VISIBLE THROUGH SUNROOF, WINDOWS & DOORS!)
        // =========================================================================
        val cabinGlowBoost = ((animDriverDoor + animPassengerDoor) * 0.55f + animSunroof * 0.40f +
            (animFlWindow + animFrWindow) * 0.15f).coerceIn(0f, 1f)
        renderCabinInterior(bundle, accentRgb, cabinGlowBoost, activeLod)

        // =========================================================================
        // 4. STRUCTURAL PILLARS (A, B, C, D) & OPEN PANORAMIC ROOF FRAME
        // =========================================================================
        renderCabinPillarsAndRoof(bundle, roofRgb)

        // =========================================================================
        // 5. GPU-ARTICULATED DRIVER & PASSENGER FRONT DOORS (MODE 3: DOOR_HINGE_SWING)
        //    Includes contoured door panel, flush handle, mirror, crimson sill, and coupled front window!
        // =========================================================================
        renderArticulatedFrontDoor(
            bundle = bundle,
            sideSign = -1f, // Driver side (-X)
            doorOpenProgress = animDriverDoor,
            windowOpenProgress = animFlWindow,
            bodyRgb = bodyRgb,
            roofRgb = roofRgb,
            caliperRgb = caliperRgb
        )
        renderArticulatedFrontDoor(
            bundle = bundle,
            sideSign = 1f, // Passenger side (+X)
            doorOpenProgress = animPassengerDoor,
            windowOpenProgress = animFrWindow,
            bodyRgb = bodyRgb,
            roofRgb = roofRgb,
            caliperRgb = caliperRgb
        )

        // =========================================================================
        // 6. FRONT FASCIA (BATTLE SLATTED GRILLE + LED DRL BLADES) & REAR FASCIA
        // =========================================================================
        renderFrontAndRearFascia(bundle, roofRgb, caliperRgb, animHeadlights, activeLod)

        // =========================================================================
        // 7. WIDEBODY ARCHES & 18" BATTLE ALLOY WHEELS (ADAPTIVE LOD + LIVE SPIN)
        // =========================================================================
        renderWheelsAndArches(bundle, caliperRgb, activeLod)

        // =========================================================================
        // 8. TRANSPARENT & GPU-ARTICULATED GLASS PASS (DEPTH-WRITES OFF FOR CRISP GLASS)
        // =========================================================================
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Fixed curved front windshield & fastback rear hatch glass
        drawVbo(bundle.windshield, r = 0.07f, g = 0.11f, b = 0.16f, a = 0.58f, shininess = 148f, spec = 1.0f, fresnel = 0.90f, reflectivity = 0.88f)
        drawVbo(bundle.rearGlass, r = 0.05f, g = 0.08f, b = 0.12f, a = 0.68f, shininess = 148f, spec = 1.0f, fresnel = 0.86f, reflectivity = 0.85f)

        // Rear-Left & Rear-Right GPU-sliding side windows (Mode 1: WINDOW_SLIDE)
        drawVbo(
            vbo = bundle.rearWindowGlass,
            sx = -1f, // mirror to -X
            r = 0.06f, g = 0.10f, b = 0.15f, a = 0.62f,
            shininess = 140f, spec = 1.0f, fresnel = 0.85f, reflectivity = 0.85f,
            animMode = ANIM_MODE_WINDOW_SLIDE,
            animProgress = animRlWindow,
            animAux = -1f
        )
        drawVbo(
            vbo = bundle.rearWindowGlass,
            sx = 1f, // +X side
            r = 0.06f, g = 0.10f, b = 0.15f, a = 0.62f,
            shininess = 140f, spec = 1.0f, fresnel = 0.85f, reflectivity = 0.85f,
            animMode = ANIM_MODE_WINDOW_SLIDE,
            animProgress = animRrWindow,
            animAux = 1f
        )

        // Front-Left & Front-Right GPU-sliding windows coupled with door hinge swing (Mode 4: DOOR_WINDOW_COMBINED)
        drawVbo(
            vbo = bundle.frontWindowGlass,
            sx = -1f,
            r = 0.07f, g = 0.12f, b = 0.18f, a = 0.56f,
            shininess = 145f, spec = 1.0f, fresnel = 0.88f, reflectivity = 0.88f,
            animMode = ANIM_MODE_DOOR_AND_WINDOW,
            animProgress = animFlWindow,
            animAux = -1f,
            animAux2 = animDriverDoor
        )
        drawVbo(
            vbo = bundle.frontWindowGlass,
            sx = 1f,
            r = 0.07f, g = 0.12f, b = 0.18f, a = 0.56f,
            shininess = 145f, spec = 1.0f, fresnel = 0.88f, reflectivity = 0.88f,
            animMode = ANIM_MODE_DOOR_AND_WINDOW,
            animProgress = animFrWindow,
            animAux = 1f,
            animAux2 = animPassengerDoor
        )

        // GPU-Driven 2-Stage Articulated Panoramic Sunroof Glass Panel (Mode 2: SUNROOF_TILT_SLIDE)
        // 0..22%: Rear edge tilts up into vent mode; 22..100%: Glides smoothly backward over roof!
        drawBox(
            vbo = bundle.trimBox,
            tx = 0f, ty = 0.962f, tz = -0.28f,
            sx = 0.88f, sy = 0.018f, sz = 0.98f,
            r = 0.05f, g = 0.09f, b = 0.14f, a = 0.72f,
            shininess = 152f, spec = 1.0f, fresnel = 0.92f, reflectivity = 0.92f,
            animMode = ANIM_MODE_SUNROOF_TILT_SLIDE,
            animProgress = animSunroof
        )

        // Volumetric LED Headlight Floor Projection Cones & Rear Crimson Studio Floor Wash
        if (animHeadlights > 0.04f && activeLod != ActiveGpuLod.LOW) {
            val beamA = 0.24f * animHeadlights
            drawVbo(bundle.lightBeam, tx = -0.60f, ty = -0.478f, tz = 2.08f, r = 0.86f, g = 0.94f, b = 1.0f, a = beamA, emissive = 0.90f, spec = 0f, reflectivity = 0f)
            drawVbo(bundle.lightBeam, tx =  0.60f, ty = -0.478f, tz = 2.08f, r = 0.86f, g = 0.94f, b = 1.0f, a = beamA, emissive = 0.90f, spec = 0f, reflectivity = 0f)
            // Crimson rear ground glow under the taillight bar
            drawVbo(bundle.shadowDisk, tx = 0f, ty = -0.478f, tz = -2.32f, sx = 0.95f, sz = 0.52f, r = 0.96f, g = 0.10f, b = 0.16f, a = 0.18f * animHeadlights, emissive = 0.85f, spec = 0f, reflectivity = 0f)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)

        // =========================================================================
        // 9. THROTTLED 3D-TO-2D HOTSPOT PROJECTION & ADAPTIVE LOD PERF TELEMETRY
        // =========================================================================
        val nowMs = System.currentTimeMillis()
        val hotspotListener = onHotspotsProjected
        if (hotspotListener != null && nowMs - lastHotspotEmitMs >= 40L) {
            lastHotspotEmitMs = nowMs
            val windowX = if (eyeX >= 0f) 0.82f else -0.82f
            val headlightX = if (eyeX >= 0f) 0.62f else -0.62f
            hotspotListener(
                VehicleHotspotProjection(
                    sunroof = projectWorldPoint(0f, 1.02f, -0.22f),
                    frontWindow = projectWorldPoint(windowX, 0.72f, 0.28f),
                    headlights = projectWorldPoint(headlightX, 0.33f, 2.02f),
                    rearWing = projectWorldPoint(0f, 0.98f, -1.66f)
                )
            )
        }

        val frameRenderMs = (System.nanoTime() - frameStartNs) / 1_000_000f
        val stats = lodGovernor.recordFrameTimeMs(frameRenderMs)
        val perfListener = onPerfStatsUpdated
        if (perfListener != null && nowMs - lastPerfEmitMs >= 260L) {
            lastPerfEmitMs = nowMs
            perfListener(stats)
        }
    }

    private fun renderCabinInterior(
        bundle: CoolrayGpuBundle,
        accentRgb: FloatArray,
        cabinGlow: Float,
        lod: ActiveGpuLod
    ) {
        val trimEmissive = 0.16f + cabinGlow * 0.42f
        val interiorLift = 0.04f * cabinGlow

        // Dark cabin floor pan & sculpted center console tunnel
        drawBox(bundle.trimBox, 0f, 0.14f, -0.18f, 1.38f, 0.06f, 1.80f, 0.045f + interiorLift, 0.048f + interiorLift, 0.056f + interiorLift, shininess = 24f, spec = 0.15f, reflectivity = 0.08f)
        drawBox(bundle.trimBox, 0f, 0.30f, 0.04f, 0.24f, 0.26f, 1.32f, 0.065f + interiorLift, 0.070f + interiorLift, 0.082f + interiorLift, shininess = 36f, spec = 0.25f, reflectivity = 0.12f)
        // Illuminated Battle Crimson center console ambient blade
        drawBox(bundle.trimBox, 0f, 0.435f, 0.12f, 0.25f, 0.015f, 0.86f, accentRgb[0], accentRgb[1], accentRgb[2], emissive = trimEmissive)

        // Sculpted upper dashboard cowl
        drawBox(bundle.trimBox, 0f, 0.47f, 0.66f, 1.44f, 0.22f, 0.42f, 0.055f + interiorLift, 0.060f + interiorLift, 0.072f + interiorLift, shininess = 34f, spec = 0.25f, reflectivity = 0.14f)
        // Signature glowing 14.6" Flyme Auto floating central touchscreen inside the cabin!
        drawRotatedBox(bundle.trimBox, 0f, 0.60f, 0.56f, 0.36f, 0.20f, 0.025f, -12f, 0f, 0f, 0.14f, 0.42f, 0.88f, emissive = 0.55f + cabinGlow * 0.35f, shininess = 120f, spec = 0.9f, reflectivity = 0.6f)
        // Digital driver instrument cluster screen
        drawRotatedBox(bundle.trimBox, -0.40f, 0.57f, 0.62f, 0.28f, 0.12f, 0.025f, -8f, 0f, 0f, accentRgb[0] * 0.85f, accentRgb[1] * 0.6f + 0.18f, 0.28f, emissive = 0.45f + cabinGlow * 0.25f)

        // Sport flat-bottom steering wheel (driver left side)
        drawRotatedBox(bundle.trimBox, -0.40f, 0.56f, 0.44f, 0.26f, 0.24f, 0.036f, -22f, 0f, 0f, 0.08f, 0.085f, 0.095f, shininess = 56f, spec = 0.45f, reflectivity = 0.2f)
        drawRotatedBox(bundle.trimBox, -0.40f, 0.675f, 0.40f, 0.05f, 0.025f, 0.042f, -22f, 0f, 0f, accentRgb[0], accentRgb[1], accentRgb[2], emissive = 0.35f)

        // Front Sport Bucket Seats (Left Driver & Right Passenger) with Battle Crimson shoulder bolsters
        for (sx in listOf(-0.38f, 0.38f)) {
            // Seat base cushion
            drawBox(bundle.trimBox, sx, 0.27f, 0.06f, 0.42f, 0.12f, 0.46f, 0.075f + interiorLift, 0.080f + interiorLift, 0.092f + interiorLift, shininess = 28f, spec = 0.2f, reflectivity = 0.1f)
            // Reclined backrest
            drawRotatedBox(bundle.trimBox, sx, 0.52f, -0.15f, 0.40f, 0.46f, 0.11f, -15f, 0f, 0f, 0.078f + interiorLift, 0.082f + interiorLift, 0.095f + interiorLift, shininess = 30f, spec = 0.22f, reflectivity = 0.1f)
            // Integrated headrest + crimson sport accent stripe
            drawRotatedBox(bundle.trimBox, sx, 0.77f, -0.22f, 0.24f, 0.16f, 0.09f, -10f, 0f, 0f, 0.075f + interiorLift, 0.080f + interiorLift, 0.092f + interiorLift, shininess = 28f, spec = 0.2f, reflectivity = 0.1f)
            drawRotatedBox(bundle.trimBox, sx, 0.65f, -0.14f, 0.38f, 0.045f, 0.125f, -15f, 0f, 0f, accentRgb[0], accentRgb[1], accentRgb[2], emissive = 0.18f + cabinGlow * 0.28f)
        }

        // Rear Bench Seat (visible through open rear windows & panoramic sunroof)
        if (lod != ActiveGpuLod.LOW) {
            drawBox(bundle.trimBox, 0f, 0.29f, -0.74f, 1.24f, 0.14f, 0.44f, 0.070f + interiorLift, 0.075f + interiorLift, 0.088f + interiorLift, shininess = 24f, spec = 0.18f, reflectivity = 0.08f)
            drawRotatedBox(bundle.trimBox, 0f, 0.54f, -0.96f, 1.22f, 0.44f, 0.12f, -14f, 0f, 0f, 0.072f + interiorLift, 0.078f + interiorLift, 0.090f + interiorLift, shininess = 24f, spec = 0.18f, reflectivity = 0.08f)
        }

        // Warm overhead dome LED glow strip when doors or sunroof open
        if (cabinGlow > 0.05f) {
            drawBox(bundle.trimBox, 0f, 0.915f, 0.24f, 0.28f, 0.016f, 0.05f, 1.0f, 0.96f, 0.88f, emissive = 0.90f * cabinGlow)
        }
    }

    private fun renderCabinPillarsAndRoof(bundle: CoolrayGpuBundle, roofRgb: FloatArray) {
        // Gloss-black open panoramic roof perimeter shell (real open sunroof aperture in center!)
        drawVbo(bundle.roofFrame, r = roofRgb[0], g = roofRgb[1], b = roofRgb[2], shininess = 115f, spec = 0.95f, fresnel = 0.56f, reflectivity = 0.72f)

        // Brushed-silver roof rails flanking the panoramic roof
        drawBox(bundle.trimBox, -0.575f, 0.980f, -0.46f, 0.036f, 0.036f, 1.54f, 0.68f, 0.72f, 0.78f, shininess = 100f, spec = 0.85f, reflectivity = 0.6f)
        drawBox(bundle.trimBox,  0.575f, 0.980f, -0.46f, 0.036f, 0.036f, 1.54f, 0.68f, 0.72f, 0.78f, shininess = 100f, spec = 0.85f, reflectivity = 0.6f)
        // Shark-fin antenna
        drawRotatedBox(bundle.trimBox, 0f, 0.975f, -1.24f, 0.032f, 0.085f, 0.16f, -22f, 0f, 0f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 90f, spec = 0.8f, reflectivity = 0.5f)

        // Sculpted glossy black A-pillars (raked along windshield sides)
        drawRotatedBox(bundle.trimBox, -0.68f, 0.72f, 0.65f, 0.055f, 0.055f, 0.72f, -36f, 11f, -15f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 108f, spec = 0.88f, reflectivity = 0.62f)
        drawRotatedBox(bundle.trimBox,  0.68f, 0.72f, 0.65f, 0.055f, 0.055f, 0.72f, -36f, -11f,  15f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 108f, spec = 0.88f, reflectivity = 0.62f)

        // Gloss-black B-pillars (between front & rear doors)
        drawRotatedBox(bundle.trimBox, -0.715f, 0.71f, -0.18f, 0.042f, 0.44f, 0.105f, 0f, 0f, -21f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 104f, spec = 0.86f, reflectivity = 0.55f)
        drawRotatedBox(bundle.trimBox,  0.715f, 0.71f, -0.18f, 0.042f, 0.44f, 0.105f, 0f, 0f,  21f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 104f, spec = 0.86f, reflectivity = 0.55f)

        // Floating gloss-black C/D-pillars (signature Coolray L Battle floating rear roof line)
        drawRotatedBox(bundle.trimBox, -0.685f, 0.73f, -1.36f, 0.052f, 0.40f, 0.34f, 22f, -6f, -18f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 110f, spec = 0.90f, reflectivity = 0.65f)
        drawRotatedBox(bundle.trimBox,  0.685f, 0.73f, -1.36f, 0.052f, 0.40f, 0.34f, 22f,  6f,  18f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 110f, spec = 0.90f, reflectivity = 0.65f)
    }

    /**
     * Renders an articulated 3D front door assembly (Driver or Passenger) pivoted smoothly
     * on the GPU around its A-pillar hinge via ANIM_MODE_DOOR_HINGE_SWING.
     */
    private fun renderArticulatedFrontDoor(
        bundle: CoolrayGpuBundle,
        sideSign: Float,
        doorOpenProgress: Float,
        windowOpenProgress: Float,
        bodyRgb: FloatArray,
        roofRgb: FloatArray,
        caliperRgb: FloatArray
    ) {
        val doorMesh = if (sideSign < 0f) bundle.doorPanelLeft else bundle.doorPanelRight

        // Sculpted outer clearcoat door panel + inner trim card
        drawVbo(
            vbo = doorMesh,
            r = bodyRgb[0], g = bodyRgb[1], b = bodyRgb[2],
            shininess = 102f, spec = 0.92f, fresnel = 0.46f, reflectivity = 0.60f,
            animMode = ANIM_MODE_DOOR_HINGE_SWING,
            animProgress = doorOpenProgress,
            animAux = sideSign
        )

        // Flush satin door handle mounted on the swinging door
        drawBox(
            vbo = bundle.trimBox,
            tx = sideSign * 0.922f, ty = 0.34f, tz = 0.06f,
            sx = 0.026f, sy = 0.032f, sz = 0.16f,
            r = 0.74f, g = 0.78f, b = 0.84f,
            shininess = 115f, spec = 0.92f, reflectivity = 0.68f,
            animMode = ANIM_MODE_DOOR_HINGE_SWING,
            animProgress = doorOpenProgress,
            animAux = sideSign
        )

        // Lower Battle Crimson door trim strip moving with the door
        drawBox(
            vbo = bundle.trimBox,
            tx = sideSign * 0.916f, ty = -0.04f, tz = 0.30f,
            sx = 0.018f, sy = 0.024f, sz = 0.90f,
            r = caliperRgb[0], g = caliperRgb[1], b = caliperRgb[2],
            emissive = 0.16f + doorOpenProgress * 0.35f,
            animMode = ANIM_MODE_DOOR_HINGE_SWING,
            animProgress = doorOpenProgress,
            animAux = sideSign
        )

        // Gloss-black aerodynamic wing mirror stalk + housing moving with the door!
        drawRotatedBox(
            vbo = bundle.trimBox,
            tx = sideSign * 0.89f, ty = 0.55f, tz = 0.54f,
            sx = 0.10f, sy = 0.038f, sz = 0.06f,
            rx = 0f, ry = -sideSign * 10f, rz = -sideSign * 12f,
            r = roofRgb[0], g = roofRgb[1], b = roofRgb[2],
            shininess = 90f, spec = 0.8f, reflectivity = 0.45f,
            animMode = ANIM_MODE_DOOR_HINGE_SWING,
            animProgress = doorOpenProgress,
            animAux = sideSign
        )
        drawRotatedBox(
            vbo = bundle.trimBox,
            tx = sideSign * 0.98f, ty = 0.59f, tz = 0.50f,
            sx = 0.17f, sy = 0.088f, sz = 0.13f,
            rx = 0f, ry = -sideSign * 14f, rz = -sideSign * 5f,
            r = roofRgb[0], g = roofRgb[1], b = roofRgb[2],
            shininess = 110f, spec = 0.9f, reflectivity = 0.65f,
            animMode = ANIM_MODE_DOOR_HINGE_SWING,
            animProgress = doorOpenProgress,
            animAux = sideSign
        )

        // Glowing crimson door-open puddle/safety sill accent on body when door swings open
        if (doorOpenProgress > 0.08f) {
            drawBox(
                vbo = bundle.trimBox,
                tx = sideSign * 0.78f, ty = -0.05f, tz = 0.28f,
                sx = 0.04f, sy = 0.02f, sz = 0.84f,
                r = caliperRgb[0], g = caliperRgb[1], b = caliperRgb[2],
                emissive = 0.85f * doorOpenProgress
            )
        }
    }

    private fun renderFrontAndRearFascia(
        bundle: CoolrayGpuBundle,
        roofRgb: FloatArray,
        caliperRgb: FloatArray,
        hlAlpha: Float,
        lod: ActiveGpuLod
    ) {
        // Wide trapezoidal black Battle grille recess + horizontal gloss-graphite slats
        drawBox(bundle.trimBox, 0f, 0.04f, 2.08f, 1.24f, 0.34f, 0.14f, 0.028f, 0.032f, 0.040f, shininess = 42f, spec = 0.38f, reflectivity = 0.25f)
        val slatRange = if (lod == ActiveGpuLod.LOW) listOf(-2, 0, 2) else (-2..2).toList()
        for (row in slatRange) {
            val slatW = 1.18f - abs(row) * 0.04f
            drawBox(bundle.trimBox, 0f, 0.04f + row * 0.056f, 2.155f, slatW, 0.017f, 0.028f, 0.11f, 0.125f, 0.145f, shininess = 78f, spec = 0.72f, reflectivity = 0.45f)
        }
        drawBox(bundle.trimBox, 0f, -0.145f, 2.13f, 1.48f, 0.036f, 0.16f, 0.048f, 0.052f, 0.062f, shininess = 52f, spec = 0.45f, reflectivity = 0.30f)
        drawBox(bundle.trimBox, 0f, -0.165f, 2.205f, 1.32f, 0.015f, 0.032f, caliperRgb[0], caliperRgb[1], caliperRgb[2], emissive = 0.28f)
        // Upper slim black grille bridge + chrome Geely shield badge
        drawBox(bundle.trimBox, 0f, 0.30f, 2.05f, 1.02f, 0.082f, 0.10f, 0.032f, 0.036f, 0.045f, shininess = 68f, spec = 0.65f, reflectivity = 0.4f)
        drawBox(bundle.trimBox, 0f, 0.30f, 2.106f, 0.18f, 0.058f, 0.020f, 0.80f, 0.84f, 0.90f, shininess = 128f, spec = 1.0f, reflectivity = 0.85f)

        // Smoothly interpolated LED headlamps & triple-dash DRL signature
        val hlGlow = 0.10f + hlAlpha * 0.96f
        val hlR = 0.28f + hlAlpha * 0.68f
        val hlG = 0.32f + hlAlpha * 0.66f
        val hlB = 0.38f + hlAlpha * 0.62f
        drawRotatedBox(bundle.trimBox, -0.62f, 0.315f, 1.98f, 0.42f, 0.088f, 0.16f, 0f, -20f, 4f, 0.03f, 0.038f, 0.05f, shininess = 128f, spec = 1.0f, fresnel = 0.8f, reflectivity = 0.85f)
        drawRotatedBox(bundle.trimBox,  0.62f, 0.315f, 1.98f, 0.42f, 0.088f, 0.16f, 0f,  20f, -4f, 0.03f, 0.038f, 0.05f, shininess = 128f, spec = 1.0f, fresnel = 0.8f, reflectivity = 0.85f)
        drawRotatedBox(bundle.trimBox, -0.63f, 0.352f, 2.02f, 0.41f, 0.020f, 0.045f, 0f, -20f, 4f, hlR, hlG, hlB, emissive = 0.24f + hlAlpha * 0.80f)
        drawRotatedBox(bundle.trimBox,  0.63f, 0.352f, 2.02f, 0.41f, 0.020f, 0.045f, 0f,  20f, -4f, hlR, hlG, hlB, emissive = 0.24f + hlAlpha * 0.80f)
        drawRotatedBox(bundle.trimBox, -0.56f, 0.305f, 2.04f, 0.09f, 0.036f, 0.03f, 0f, -20f, 4f, hlR, hlG, hlB, emissive = hlGlow)
        drawRotatedBox(bundle.trimBox, -0.70f, 0.315f, 1.99f, 0.09f, 0.036f, 0.03f, 0f, -20f, 4f, hlR, hlG, hlB, emissive = hlGlow)
        drawRotatedBox(bundle.trimBox,  0.56f, 0.305f, 2.04f, 0.09f, 0.036f, 0.03f, 0f,  20f, -4f, hlR, hlG, hlB, emissive = hlGlow)
        drawRotatedBox(bundle.trimBox,  0.70f, 0.315f, 1.99f, 0.09f, 0.036f, 0.03f, 0f,  20f, -4f, hlR, hlG, hlB, emissive = hlGlow)

        // Iconic 2026 Coolray Battle Twin-Deck Split Rear Wing Spoiler + Endplates
        drawRotatedBox(bundle.trimBox, 0f, 0.965f, -1.66f, 1.38f, 0.034f, 0.23f, -9f, 0f, 0f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 115f, spec = 0.95f, reflectivity = 0.72f)
        drawRotatedBox(bundle.trimBox, -0.675f, 0.92f, -1.62f, 0.042f, 0.19f, 0.28f, 0f, 0f, 8f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 110f, spec = 0.90f, reflectivity = 0.65f)
        drawRotatedBox(bundle.trimBox,  0.675f, 0.92f, -1.62f, 0.042f, 0.19f, 0.28f, 0f, 0f, -8f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 110f, spec = 0.90f, reflectivity = 0.65f)
        drawBox(bundle.trimBox, -0.20f, 0.90f, -1.58f, 0.036f, 0.12f, 0.15f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 95f, spec = 0.8f, reflectivity = 0.5f)
        drawBox(bundle.trimBox,  0.20f, 0.90f, -1.58f, 0.036f, 0.12f, 0.15f, roofRgb[0], roofRgb[1], roofRgb[2], shininess = 95f, spec = 0.8f, reflectivity = 0.5f)

        // Full-width smoked crimson LED taillight bar + fangs
        val tailGlow = 0.34f + hlAlpha * 0.72f
        drawBox(bundle.trimBox, 0f, 0.470f, -2.02f, 1.48f, 0.072f, 0.06f, 0.12f, 0.02f, 0.03f, shininess = 128f, spec = 0.95f, reflectivity = 0.75f)
        drawBox(bundle.trimBox, 0f, 0.470f, -2.052f, 1.44f, 0.034f, 0.025f, 0.98f, 0.10f, 0.14f, emissive = tailGlow)
        drawRotatedBox(bundle.trimBox, -0.74f, 0.455f, -1.94f, 0.065f, 0.082f, 0.24f, 0f, 16f, 0f, 0.96f, 0.10f, 0.14f, emissive = tailGlow)
        drawRotatedBox(bundle.trimBox,  0.74f, 0.455f, -1.94f, 0.065f, 0.082f, 0.24f, 0f, -16f, 0f, 0.96f, 0.10f, 0.14f, emissive = tailGlow)

        // Rear diffuser + aero strakes + F1 center lamp + Quad Chrome Exhaust Pipes
        drawBox(bundle.trimBox, 0f, -0.07f, -2.02f, 1.46f, 0.17f, 0.16f, 0.040f, 0.044f, 0.052f, shininess = 48f, spec = 0.42f, reflectivity = 0.28f)
        for (fx in listOf(-0.30f, -0.11f, 0.11f, 0.30f)) {
            drawBox(bundle.trimBox, fx, -0.11f, -2.09f, 0.024f, 0.13f, 0.11f, 0.085f, 0.092f, 0.105f, shininess = 60f, spec = 0.5f, reflectivity = 0.3f)
        }
        drawBox(bundle.trimBox, 0f, -0.095f, -2.115f, 0.15f, 0.030f, 0.022f, 0.96f, 0.12f, 0.16f, emissive = 0.82f)
        for (ex in listOf(-0.58f, -0.45f, 0.45f, 0.58f)) {
            drawVbo(bundle.exhaustPipe, tx = ex, ty = -0.092f, tz = -2.06f, r = 0.84f, g = 0.87f, b = 0.92f, shininess = 136f, spec = 1.0f, fresnel = 0.75f, reflectivity = 0.88f)
        }
    }

    private fun renderWheelsAndArches(
        bundle: CoolrayGpuBundle,
        caliperRgb: FloatArray,
        lod: ActiveGpuLod
    ) {
        val tireVbo = when (lod) {
            ActiveGpuLod.HIGH -> bundle.tireHigh
            ActiveGpuLod.MEDIUM -> bundle.tireMed
            ActiveGpuLod.LOW -> bundle.tireLow
        }
        val wheelCoords = listOf(
            Triple(-0.83f, -0.142f,  1.34f),
            Triple( 0.83f, -0.142f,  1.34f),
            Triple(-0.83f, -0.142f, -1.26f),
            Triple( 0.83f, -0.142f, -1.26f)
        )
        wheelCoords.forEach { (wx, wy, wz) ->
            val sideSign = if (wx < 0f) -1f else 1f
            drawVbo(bundle.shadowDisk, tx = wx, ty = -0.483f, tz = wz, sx = 0.20f, sz = 0.36f, r = 0.002f, g = 0.002f, b = 0.003f, a = 0.92f, shininess = 2f, spec = 0f, fresnel = 0f, reflectivity = 0f)
            drawVbo(bundle.wheelWell, tx = wx - sideSign * 0.14f, ty = wy + 0.02f, tz = wz, r = 0.015f, g = 0.016f, b = 0.018f, shininess = 6f, spec = 0.04f, fresnel = 0f, reflectivity = 0f)
            drawVbo(bundle.fenderArch, tx = wx + sideSign * 0.048f, ty = wy + 0.01f, tz = wz, r = 0.036f, g = 0.040f, b = 0.048f, shininess = 88f, spec = 0.72f, fresnel = 0.38f, reflectivity = 0.45f)

            // Rotating tire & barrel (rotates smoothly with vehicle speedKmh!)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, wy, wz)
            if (wheelSpinDeg != 0f) Matrix.rotateM(modelMatrix, 0, wheelSpinDeg, 1f, 0f, 0f)
            renderVbo(tireVbo, 0.052f, 0.055f, 0.062f, 1f, 18f, 0.20f, 0.12f, 0f, 0.08f)

            drawVbo(bundle.wheelBarrel, tx = wx - sideSign * 0.015f, ty = wy, tz = wz, r = 0.025f, g = 0.028f, b = 0.035f, shininess = 56f, spec = 0.48f, fresnel = 0.25f, reflectivity = 0.28f)
            drawVbo(bundle.wheelRotor, tx = wx + sideSign * 0.032f, ty = wy, tz = wz, r = 0.52f, g = 0.56f, b = 0.62f, shininess = 105f, spec = 0.90f, fresnel = 0.42f, reflectivity = 0.65f)

            // Curved Battle Crimson brake caliper (stays fixed while wheel spins!)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx + sideSign * 0.062f, wy, wz)
            val caliperAngle = if (wz > 0f) 118f else 22f
            Matrix.rotateM(modelMatrix, 0, caliperAngle, 1f, 0f, 0f)
            renderVbo(bundle.caliper, caliperRgb[0], caliperRgb[1], caliperRgb[2], 1f, 95f, 0.88f, 0.36f, 0.16f, 0.45f)

            // Gloss-black 18" Battle 5-twin-spoke alloy spokes (spin smoothly with wheelSpinDeg)
            val spokeStep = if (lod == ActiveGpuLod.LOW) 1 else 2
            for (spoke in 0 until 5) {
                val baseAngle = spoke * 72f + 10f + wheelSpinDeg
                drawRotatedBox(bundle.trimBox, wx + sideSign * 0.106f, wy, wz, 0.026f, 0.45f, 0.024f, baseAngle - 6f, 0f, 0f, 0.065f, 0.072f, 0.088f, shininess = 118f, spec = 0.95f, fresnel = 0.48f, reflectivity = 0.65f)
                if (spokeStep == 2) {
                    drawRotatedBox(bundle.trimBox, wx + sideSign * 0.106f, wy, wz, 0.026f, 0.45f, 0.024f, baseAngle + 6f, 0f, 0f, 0.065f, 0.072f, 0.088f, shininess = 118f, spec = 0.95f, fresnel = 0.48f, reflectivity = 0.65f)
                }
            }

            // Center alloy hub cap with Battle Crimson emblem dot
            drawVbo(bundle.wheelRotor, tx = wx + sideSign * 0.108f, ty = wy, tz = wz, sx = 0.48f, sy = 0.25f, sz = 0.25f, r = 0.12f, g = 0.13f, b = 0.16f, shininess = 115f, spec = 0.92f, fresnel = 0.42f, reflectivity = 0.6f)
            drawVbo(bundle.wheelRotor, tx = wx + sideSign * 0.118f, ty = wy, tz = wz, sx = 0.22f, sy = 0.12f, sz = 0.12f, r = caliperRgb[0], g = caliperRgb[1], b = caliperRgb[2], shininess = 90f, spec = 0.8f, fresnel = 0.3f, emissive = 0.24f, reflectivity = 0.4f)
        }
    }

    private fun updateActuatorAnimations(dtSec: Float, state: VehicleProxyVisualState) {
        val windowRate = (dtSec * 8.5f).coerceIn(0f, 1f)
        val sunroofRate = (dtSec * 6.5f).coerceIn(0f, 1f)
        val doorRate = (dtSec * 5.8f).coerceIn(0f, 1f)
        val lightRate = (dtSec * 9.5f).coerceIn(0f, 1f)

        animFlWindow += (state.frontLeftWindowOpenPct.coerceIn(0f, 1f) - animFlWindow) * windowRate
        animFrWindow += (state.frontRightWindowOpenPct.coerceIn(0f, 1f) - animFrWindow) * windowRate
        animRlWindow += (state.rearLeftWindowOpenPct.coerceIn(0f, 1f) - animRlWindow) * windowRate
        animRrWindow += (state.rearRightWindowOpenPct.coerceIn(0f, 1f) - animRrWindow) * windowRate
        animSunroof += (state.sunroofOpenPct.coerceIn(0f, 1f) - animSunroof) * sunroofRate

        val targetDriverDoor = if (state.driverDoorOpen) 1f else 0f
        val targetPassDoor = if (state.passengerDoorOpen) 1f else 0f
        val targetLights = if (state.headlightsOn) 1f else 0f

        animDriverDoor += (targetDriverDoor - animDriverDoor) * doorRate
        animPassengerDoor += (targetPassDoor - animPassengerDoor) * doorRate
        animHeadlights += (targetLights - animHeadlights) * lightRate

        if (state.speedKmh > 0.5f) {
            // Convert km/h to angular wheel rotation deg/sec (tire radius = 0.345m)
            val mps = state.speedKmh / 3.6f
            val degPerSec = ((mps / 0.345f) * (180.0 / PI)).toFloat()
            wheelSpinDeg = (wheelSpinDeg + degPerSec * dtSec) % 360f
        }
    }

    private fun updateCamera(dtSec: Float, state: VehicleProxyVisualState) {
        if (isTransitioningPreset) {
            val factor = (dtSec * 7.2f).coerceIn(0f, 1f)
            yawDeg = lerpAngle(yawDeg, goalYawDeg, factor)
            pitchDeg += (goalPitchDeg - pitchDeg) * factor
            zoomDistance += (goalZoom - zoomDistance) * factor
            targetY += (goalTargetY - targetY) * factor

            if (abs(angleDelta(yawDeg, goalYawDeg)) < 0.22f &&
                abs(pitchDeg - goalPitchDeg) < 0.18f &&
                abs(zoomDistance - goalZoom) < 0.015f
            ) {
                yawDeg = goalYawDeg
                pitchDeg = goalPitchDeg
                zoomDistance = goalZoom
                targetY = goalTargetY
                isTransitioningPreset = false
            }
        } else {
            if (abs(yawVelocity) > 0.15f) {
                yawDeg = normalizeAngle(yawDeg + yawVelocity * dtSec)
                yawVelocity *= (1f - (dtSec * 4.5f).coerceIn(0f, 0.92f))
            } else if (state.autoOrbit && !userPausedAutoOrbit) {
                val speed = if (state.showroomHighDetail) 6.5f else 4.0f
                yawDeg = normalizeAngle(yawDeg + dtSec * speed)
            }
        }
    }

    private fun projectWorldPoint(wx: Float, wy: Float, wz: Float): ProjectedHotspot {
        tmpVec4[0] = wx
        tmpVec4[1] = wy
        tmpVec4[2] = wz
        tmpVec4[3] = 1f
        Matrix.multiplyMV(tmpClip4, 0, vpMatrix, 0, tmpVec4, 0)
        val w = tmpClip4[3]
        if (w <= 0.1f) return ProjectedHotspot(0.5f, 0.5f, false)
        val ndcX = tmpClip4[0] / w
        val ndcY = tmpClip4[1] / w
        val nx = (ndcX * 0.5f) + 0.5f
        val ny = 0.5f - (ndcY * 0.5f)
        val onScreen = nx in 0.08f..0.92f && ny in 0.10f..0.78f
        return ProjectedHotspot(nx, ny, onScreen)
    }

    private fun drawVbo(
        vbo: GpuMeshVbo,
        tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        r: Float, g: Float, b: Float, a: Float = 1f,
        shininess: Float = 64f,
        spec: Float = 0.65f,
        fresnel: Float = 0.28f,
        emissive: Float = 0f,
        reflectivity: Float = 0.35f,
        animMode: Int = ANIM_MODE_NONE,
        animProgress: Float = 0f,
        animAux: Float = 0f,
        animAux2: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        renderVbo(vbo, r, g, b, a, shininess, spec, fresnel, emissive, reflectivity, animMode, animProgress, animAux, animAux2)
    }

    private fun drawBox(
        vbo: GpuMeshVbo,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        shininess: Float = 64f,
        spec: Float = 0.60f,
        fresnel: Float = 0.26f,
        emissive: Float = 0f,
        reflectivity: Float = 0.35f,
        animMode: Int = ANIM_MODE_NONE,
        animProgress: Float = 0f,
        animAux: Float = 0f,
        animAux2: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        renderVbo(vbo, r, g, b, a, shininess, spec, fresnel, emissive, reflectivity, animMode, animProgress, animAux, animAux2)
    }

    private fun drawRotatedBox(
        vbo: GpuMeshVbo,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        rx: Float, ry: Float, rz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        shininess: Float = 68f,
        spec: Float = 0.65f,
        fresnel: Float = 0.28f,
        emissive: Float = 0f,
        reflectivity: Float = 0.38f,
        animMode: Int = ANIM_MODE_NONE,
        animProgress: Float = 0f,
        animAux: Float = 0f,
        animAux2: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        renderVbo(vbo, r, g, b, a, shininess, spec, fresnel, emissive, reflectivity, animMode, animProgress, animAux, animAux2)
    }

    private fun computeNormalMatrix3() {
        if (Matrix.invertM(invModelMatrix, 0, modelMatrix, 0)) {
            Matrix.transposeM(normalMatrix4, 0, invModelMatrix, 0)
        } else {
            System.arraycopy(modelMatrix, 0, normalMatrix4, 0, 16)
        }
        normalMatrix3[0] = normalMatrix4[0]; normalMatrix3[1] = normalMatrix4[1]; normalMatrix3[2] = normalMatrix4[2]
        normalMatrix3[3] = normalMatrix4[4]; normalMatrix3[4] = normalMatrix4[5]; normalMatrix3[5] = normalMatrix4[6]
        normalMatrix3[6] = normalMatrix4[8]; normalMatrix3[7] = normalMatrix4[9]; normalMatrix3[8] = normalMatrix4[10]
    }

    private fun renderVbo(
        vbo: GpuMeshVbo,
        r: Float, g: Float, b: Float, a: Float,
        shininess: Float, spec: Float, fresnel: Float, emissive: Float, reflectivity: Float,
        animMode: Int = ANIM_MODE_NONE,
        animProgress: Float = 0f,
        animAux: Float = 0f,
        animAux2: Float = 0f
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        computeNormalMatrix3()

        GLES20.glUniformMatrix4fv(uMvpMatrix, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix3fv(uNormalMatrix, 1, false, normalMatrix3, 0)
        GLES20.glUniform4f(uColor, r, g, b, a)
        GLES20.glUniform1f(uShininess, shininess)
        GLES20.glUniform1f(uSpecularStrength, spec)
        GLES20.glUniform1f(uFresnelStrength, fresnel)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uReflectivity, reflectivity)
        GLES20.glUniform1i(uAnimMode, animMode)
        GLES20.glUniform1f(uAnimProgress, animProgress)
        GLES20.glUniform1f(uAnimAux, animAux)
        GLES20.glUniform1f(uAnimAux2, animAux2)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo.posVbo)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo.normVbo)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vbo.vertexCount)

        GLES20.glDisableVertexAttribArray(aPosition)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun uploadBundleToGpu(b: CoolrayMeshBundle): CoolrayGpuBundle = CoolrayGpuBundle(
        body = uploadMeshToVbo(b.bodyMesh),
        hoodDome = uploadMeshToVbo(b.hoodDomeMesh),
        windshield = uploadMeshToVbo(b.windshieldMesh),
        rearGlass = uploadMeshToVbo(b.rearGlassMesh),
        frontWindowGlass = uploadMeshToVbo(b.frontWindowGlassMesh),
        rearWindowGlass = uploadMeshToVbo(b.rearWindowGlassMesh),
        doorPanelLeft = uploadMeshToVbo(b.doorPanelLeftMesh),
        doorPanelRight = uploadMeshToVbo(b.doorPanelRightMesh),
        roofFrame = uploadMeshToVbo(b.roofFrameMesh),
        fenderArch = uploadMeshToVbo(b.fenderArchMesh),
        wheelWell = uploadMeshToVbo(b.wheelWellMesh),
        tireHigh = uploadMeshToVbo(b.tireHighMesh),
        tireMed = uploadMeshToVbo(b.tireMedMesh),
        tireLow = uploadMeshToVbo(b.tireLowMesh),
        wheelBarrel = uploadMeshToVbo(b.wheelBarrelMesh),
        wheelRotor = uploadMeshToVbo(b.wheelRotorMesh),
        caliper = uploadMeshToVbo(b.caliperMesh),
        exhaustPipe = uploadMeshToVbo(b.exhaustPipeMesh),
        lightBeam = uploadMeshToVbo(b.lightBeamMesh),
        turntable = uploadMeshToVbo(b.turntableMesh),
        studioFloor = uploadMeshToVbo(b.studioFloorMesh),
        shadowDisk = uploadMeshToVbo(b.shadowDiskMesh),
        accentRing = uploadMeshToVbo(b.accentRingMesh),
        innerRing = uploadMeshToVbo(b.innerRingMesh),
        trimBox = uploadMeshToVbo(b.trimBoxMesh)
    )

    private fun uploadMeshToVbo(mesh: GlMesh): GpuMeshVbo {
        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        mesh.vertexBuffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            mesh.vertexBuffer.capacity() * 4,
            mesh.vertexBuffer,
            GLES20.GL_STATIC_DRAW
        )
        mesh.normalBuffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[1])
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            mesh.normalBuffer.capacity() * 4,
            mesh.normalBuffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GpuMeshVbo(posVbo = ids[0], normVbo = ids[1], vertexCount = mesh.vertexCount)
    }

    private fun normalizeAngle(deg: Float): Float {
        var a = deg % 360f
        if (a < 0f) a += 360f
        return a
    }

    private fun angleDelta(from: Float, to: Float): Float {
        var diff = (to - from) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        return normalizeAngle(from + angleDelta(from, to) * t)
    }

    private fun argbToRgb(argb: Long): FloatArray {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return floatArrayOf(r, g, b)
    }

    private fun createProgram(vsCode: String, fsCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, code: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
        }
    }

    companion object {
        private const val ANIM_MODE_NONE = 0
        private const val ANIM_MODE_WINDOW_SLIDE = 1
        private const val ANIM_MODE_SUNROOF_TILT_SLIDE = 2
        private const val ANIM_MODE_DOOR_HINGE_SWING = 3
        private const val ANIM_MODE_DOOR_AND_WINDOW = 4

        /**
         * GPU-Driven Vertex Shader with real-time articulation for windows, 2-stage panoramic sunroof,
         * and hinged front doors (evaluates directly in world space before VP projection for 60 FPS stability).
         */
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat3 uNormalMatrix;
            uniform int uAnimMode;
            uniform float uAnimProgress;
            uniform float uAnimAux;
            uniform float uAnimAux2;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;

            void main() {
                vec4 worldPos = uModelMatrix * aPosition;
                vec3 worldNorm = normalize(uNormalMatrix * aNormal);

                if (uAnimMode == 1) {
                    // WINDOW_SLIDE: retract tinted side glass smoothly down into door along tumblehome slope
                    float p = clamp(uAnimProgress, 0.0, 1.0);
                    worldPos.x += uAnimAux * 0.145 * p;
                    worldPos.y -= 0.37 * p;
                } else if (uAnimMode == 2) {
                    // SUNROOF_TILT_SLIDE: 0..0.22 = rear tilt vent, 0.22..1.0 = elevated rear panoramic slide
                    float p = clamp(uAnimProgress, 0.0, 1.0);
                    float tiltFactor = clamp(p / 0.22, 0.0, 1.0);
                    float slideFactor = clamp((p - 0.22) / 0.78, 0.0, 1.0);
                    float pivotZ = 0.20;
                    float pivotY = 0.962;
                    // Tilt up smoothly around front edge, flatten slightly as it slides back over roof rails
                    float tiltRad = mix(tiltFactor * 0.155, 0.055, slideFactor);
                    float dz = worldPos.z - pivotZ;
                    float dy = worldPos.y - pivotY;
                    float c = cos(tiltRad);
                    float s = sin(tiltRad);
                    worldPos.y = pivotY + dy * c - dz * s + slideFactor * 0.036;
                    worldPos.z = pivotZ + dy * s + dz * c - slideFactor * 0.58;
                    float ny = worldNorm.y * c - worldNorm.z * s;
                    float nz = worldNorm.y * s + worldNorm.z * c;
                    worldNorm = normalize(vec3(worldNorm.x, ny, nz));
                } else if (uAnimMode == 3) {
                    // DOOR_HINGE_SWING: rotate sculpted door assembly outward around A-pillar hinge
                    float p = clamp(uAnimProgress, 0.0, 1.0);
                    float angle = -uAnimAux * p * 0.94; // ~54 degrees outward swing
                    float hx = uAnimAux * 0.835;
                    float hz = 0.78;
                    float rx = worldPos.x - hx;
                    float rz = worldPos.z - hz;
                    float c = cos(angle);
                    float s = sin(angle);
                    worldPos.x = hx + rx * c + rz * s;
                    worldPos.z = hz - rx * s + rz * c;
                    float nx = worldNorm.x * c + worldNorm.z * s;
                    float nz = -worldNorm.x * s + worldNorm.z * c;
                    worldNorm = normalize(vec3(nx, worldNorm.y, nz));
                } else if (uAnimMode == 4) {
                    // DOOR_AND_WINDOW: slide front door glass down first, then swing with front door hinge!
                    float wp = clamp(uAnimProgress, 0.0, 1.0);
                    worldPos.x += uAnimAux * 0.145 * wp;
                    worldPos.y -= 0.37 * wp;
                    float dp = clamp(uAnimAux2, 0.0, 1.0);
                    if (dp > 0.001) {
                        float angle = -uAnimAux * dp * 0.94;
                        float hx = uAnimAux * 0.835;
                        float hz = 0.78;
                        float rx = worldPos.x - hx;
                        float rz = worldPos.z - hz;
                        float c = cos(angle);
                        float s = sin(angle);
                        worldPos.x = hx + rx * c + rz * s;
                        worldPos.z = hz - rx * s + rz * c;
                        float nx = worldNorm.x * c + worldNorm.z * s;
                        float nz = -worldNorm.x * s + worldNorm.z * c;
                        worldNorm = normalize(vec3(nx, worldNorm.y, nz));
                    }
                }

                vWorldPos = worldPos.xyz;
                vWorldNormal = worldNorm;
                gl_Position = uMvpMatrix * worldPos;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uCameraPos;
            uniform vec3 uRimColor;
            uniform vec3 uKeyLightDir;
            uniform float uShininess;
            uniform float uSpecularStrength;
            uniform float uFresnelStrength;
            uniform float uEmissive;
            uniform float uReflectivity;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;

            vec3 sampleStudioEnv(vec3 R, vec3 rimCol) {
                float y = clamp(R.y, -1.0, 1.0);
                vec3 ground = vec3(0.035, 0.040, 0.052);
                vec3 horizon = mix(vec3(0.18, 0.21, 0.27), rimCol * 0.38, 0.42);
                vec3 zenith = vec3(0.10, 0.12, 0.16);
                vec3 env = y < 0.0
                    ? mix(horizon, ground, smoothstep(0.0, -0.45, y))
                    : mix(horizon, zenith, smoothstep(0.0, 0.72, y));

                float stripA = smoothstep(0.60, 0.74, y) * smoothstep(0.32, 0.06, abs(R.x - 0.24));
                float stripB = smoothstep(0.56, 0.72, y) * smoothstep(0.30, 0.06, abs(R.x + 0.30));
                float softbox = clamp(stripA * 1.15 + stripB * 0.85, 0.0, 1.35);
                float horizonBand = exp(-abs(y - 0.06) * 14.0) * 0.42;

                env += vec3(0.95, 0.97, 1.0) * softbox + rimCol * horizonBand;
                return env;
            }

            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L1 = normalize(uKeyLightDir);
                vec3 L2 = normalize(vec3(-0.68, 0.40, -0.58));
                vec3 R = reflect(-V, N);

                float hemi = 0.5 * N.y + 0.5;
                vec3 ambient = mix(vec3(0.12, 0.14, 0.18), vec3(0.34, 0.38, 0.45), hemi);

                float diff1 = max(dot(N, L1), 0.0);
                float diff2 = max(dot(N, L2), 0.0) * 0.30;

                vec3 H1 = normalize(L1 + V);
                float specBroad = pow(max(dot(N, H1), 0.0), max(uShininess * 0.25, 10.0)) * (uSpecularStrength * 0.32);
                float specClear = pow(max(dot(N, H1), 0.0), uShininess) * uSpecularStrength;
                vec3 H2 = normalize(L2 + V);
                float specFill = pow(max(dot(N, H2), 0.0), max(uShininess * 0.45, 12.0)) * (uSpecularStrength * 0.30);

                float ndotv = max(dot(N, V), 0.0);
                float fresnel = pow(1.0 - ndotv, 3.4);

                vec3 envRefl = sampleStudioEnv(R, uRimColor);
                float reflFactor = clamp(uReflectivity * (0.20 + 0.80 * fresnel), 0.0, 0.92);

                vec3 baseLit = uColor.rgb * (ambient + vec3(0.78) * diff1 + uRimColor * diff2);
                vec3 lit = mix(baseLit, envRefl, reflFactor)
                    + vec3(0.96, 0.98, 1.0) * (specClear + specBroad)
                    + uRimColor * (specFill + fresnel * uFresnelStrength * 0.48)
                    + uColor.rgb * uEmissive;

                lit = (lit * (2.2 * lit + 0.14)) / (lit * (2.1 * lit + 0.62) + 0.08);
                gl_FragColor = vec4(clamp(lit, 0.0, 1.0), uColor.a);
            }
        """
    }
}
