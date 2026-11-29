package com.hammoudalouai.coolraybattle.garage3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GlMesh(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val vertexCount: Int
) {
    fun duplicate(): GlMesh = GlMesh(
        vertexBuffer = vertexBuffer.duplicate().apply { position(0) },
        normalBuffer = normalBuffer.duplicate().apply { position(0) },
        vertexCount = vertexCount
    )
}

data class CoolrayMeshBundle(
    val bodyMesh: GlMesh,
    val hoodDomeMesh: GlMesh,
    val windshieldMesh: GlMesh,
    val rearGlassMesh: GlMesh,
    val frontWindowGlassMesh: GlMesh,
    val rearWindowGlassMesh: GlMesh,
    val doorPanelLeftMesh: GlMesh,
    val doorPanelRightMesh: GlMesh,
    val rearDoorLeftMesh: GlMesh,
    val rearDoorRightMesh: GlMesh,
    val tailgateMesh: GlMesh,
    val roofFrameMesh: GlMesh,
    val fenderArchMesh: GlMesh,
    val wheelWellMesh: GlMesh,
    val tireHighMesh: GlMesh,
    val tireMedMesh: GlMesh,
    val tireLowMesh: GlMesh,
    val wheelBarrelMesh: GlMesh,
    val wheelRotorMesh: GlMesh,
    val caliperMesh: GlMesh,
    val exhaustPipeMesh: GlMesh,
    val lightBeamMesh: GlMesh,
    val turntableMesh: GlMesh,
    val studioFloorMesh: GlMesh,
    val shadowDiskMesh: GlMesh,
    val accentRingMesh: GlMesh,
    val innerRingMesh: GlMesh,
    val trimBoxMesh: GlMesh,
    val shadowPlaneMesh: GlMesh,
    val studioBackdropMesh: GlMesh,
    val studioSoffitMesh: GlMesh
) {
    fun duplicateForRenderer(): CoolrayMeshBundle = CoolrayMeshBundle(
        bodyMesh = bodyMesh.duplicate(),
        hoodDomeMesh = hoodDomeMesh.duplicate(),
        windshieldMesh = windshieldMesh.duplicate(),
        rearGlassMesh = rearGlassMesh.duplicate(),
        frontWindowGlassMesh = frontWindowGlassMesh.duplicate(),
        rearWindowGlassMesh = rearWindowGlassMesh.duplicate(),
        doorPanelLeftMesh = doorPanelLeftMesh.duplicate(),
        doorPanelRightMesh = doorPanelRightMesh.duplicate(),
        rearDoorLeftMesh = rearDoorLeftMesh.duplicate(),
        rearDoorRightMesh = rearDoorRightMesh.duplicate(),
        tailgateMesh = tailgateMesh.duplicate(),
        roofFrameMesh = roofFrameMesh.duplicate(),
        fenderArchMesh = fenderArchMesh.duplicate(),
        wheelWellMesh = wheelWellMesh.duplicate(),
        tireHighMesh = tireHighMesh.duplicate(),
        tireMedMesh = tireMedMesh.duplicate(),
        tireLowMesh = tireLowMesh.duplicate(),
        wheelBarrelMesh = wheelBarrelMesh.duplicate(),
        wheelRotorMesh = wheelRotorMesh.duplicate(),
        caliperMesh = caliperMesh.duplicate(),
        exhaustPipeMesh = exhaustPipeMesh.duplicate(),
        lightBeamMesh = lightBeamMesh.duplicate(),
        turntableMesh = turntableMesh.duplicate(),
        studioFloorMesh = studioFloorMesh.duplicate(),
        shadowDiskMesh = shadowDiskMesh.duplicate(),
        accentRingMesh = accentRingMesh.duplicate(),
        innerRingMesh = innerRingMesh.duplicate(),
        trimBoxMesh = trimBoxMesh.duplicate(),
        shadowPlaneMesh = shadowPlaneMesh.duplicate(),
        studioBackdropMesh = studioBackdropMesh.duplicate(),
        studioSoffitMesh = studioSoffitMesh.duplicate()
    )
}

/**
 * High-resolution articulated 3D mesh generator modeled on the 2026 Geely Coolray L Battle
 * (Binyue L Battle Edition):
 * - 16-station × 12-point lofted SUV body with sculpted beltline crease, flared haunches & recessed cabin deck
 * - Open-aperture cabin architecture: separate raked windshield, sloped rear hatch glass, roof perimeter rails
 *   with a genuine panoramic sunroof cutout, articulated left/right contoured doors, and 4 independently
 *   sliding tumblehome-slanted door window panes!
 * - 3-tier Adaptive LOD rounded-sidewall tires (36 / 24 / 16 segments), deep barrels, curved calipers & quad pipes
 * - Volumetric LED headlight projection beams and chamfered obsidian studio turntable
 */
object CoolrayMeshBuilder {

    private val cachedBundle: CoolrayMeshBundle by lazy {
        CoolrayMeshBundle(
            bodyMesh = buildSculptedCoolrayBody(),
            hoodDomeMesh = buildHoodSculptMesh(),
            windshieldMesh = buildWindshieldGlass(),
            rearGlassMesh = buildRearHatchGlass(),
            frontWindowGlassMesh = buildSlantedSideWindowMesh(zFront = 0.72f, zRear = -0.15f, yBot = 0.50f, yTop = 0.90f),
            rearWindowGlassMesh = buildSlantedSideWindowMesh(zFront = -0.22f, zRear = -1.14f, yBot = 0.53f, yTop = 0.89f),
            doorPanelLeftMesh = buildSculptedFrontDoorPanel(sideSign = -1f),
            doorPanelRightMesh = buildSculptedFrontDoorPanel(sideSign = 1f),
            rearDoorLeftMesh = buildSculptedRearDoorPanel(sideSign = -1f),
            rearDoorRightMesh = buildSculptedRearDoorPanel(sideSign = 1f),
            tailgateMesh = buildSculptedTailgateMesh(),
            roofFrameMesh = buildOpenPanoramicRoofFrame(),
            fenderArchMesh = buildFenderArchMesh(segments = 24, innerR = 0.365f, outerR = 0.425f, width = 0.14f),
            wheelWellMesh = buildXCylinderMesh(segments = 24, radius = 0.375f, width = 0.32f),
            tireHighMesh = buildRoundedTireMesh(radialSegments = 36, outerR = 0.345f, rimR = 0.235f, width = 0.245f),
            tireMedMesh = buildRoundedTireMesh(radialSegments = 24, outerR = 0.345f, rimR = 0.235f, width = 0.245f),
            tireLowMesh = buildRoundedTireMesh(radialSegments = 16, outerR = 0.345f, rimR = 0.235f, width = 0.245f),
            wheelBarrelMesh = buildXCylinderMesh(segments = 28, radius = 0.238f, width = 0.21f),
            wheelRotorMesh = buildXCylinderMesh(segments = 24, radius = 0.195f, width = 0.045f),
            caliperMesh = buildCurvedCaliperMesh(),
            exhaustPipeMesh = buildHollowPipeZMesh(segments = 18, outerR = 0.052f, innerR = 0.040f, length = 0.18f),
            lightBeamMesh = buildHeadlightBeamMesh(),
            turntableMesh = buildYCylinderMesh(segments = 64, radius = 2.85f, height = 0.07f),
            studioFloorMesh = buildYCylinderMesh(segments = 64, radius = 26.0f, height = 0.02f),
            shadowDiskMesh = buildYCylinderMesh(segments = 40, radius = 1.0f, height = 0.004f),
            accentRingMesh = buildHorizontalRingMesh(segments = 72, innerR = 2.74f, outerR = 2.81f),
            innerRingMesh = buildHorizontalRingMesh(segments = 64, innerR = 1.95f, outerR = 1.98f),
            trimBoxMesh = buildUnitBoxMesh(),
            shadowPlaneMesh = buildShadowPlaneMesh(halfW = 2.3f, halfD = 3.1f),
            studioBackdropMesh = buildStudioCycloramaMesh(radius = 18.0f, height = 7.2f, segments = 48),
            studioSoffitMesh = buildStudioSoffitRibsMesh()
        )
    }

    fun acquireMeshBundle(): CoolrayMeshBundle = cachedBundle.duplicateForRenderer()

    fun buildSculptedCoolrayBody(): GlMesh {
        data class BodyStation(
            val z: Float,
            val wFloor: Float,
            val wSill: Float,
            val wFlare: Float,
            val wBelt: Float,
            val wShoulder: Float,
            val yFloor: Float,
            val ySill: Float,
            val yFlare: Float,
            val yBelt: Float,
            val yDeck: Float,
            val yCrown: Float
        )

        val stations = listOf(
            // Front nose & bumper chin (+Z = front)
            BodyStation( 2.16f, 0.50f, 0.62f, 0.68f, 0.64f, 0.56f, -0.15f, -0.08f, 0.06f, 0.22f, 0.27f, 0.29f),
            BodyStation( 2.04f, 0.66f, 0.78f, 0.84f, 0.80f, 0.72f, -0.17f, -0.09f, 0.09f, 0.28f, 0.35f, 0.38f),
            BodyStation( 1.84f, 0.74f, 0.82f, 0.89f, 0.86f, 0.79f, -0.18f, -0.08f, 0.14f, 0.34f, 0.41f, 0.44f),
            // Front wheel arch zone
            BodyStation( 1.56f, 0.66f, 0.68f, 0.88f, 0.89f, 0.82f, -0.16f, 0.08f, 0.26f, 0.39f, 0.46f, 0.49f),
            BodyStation( 1.34f, 0.64f, 0.66f, 0.87f, 0.90f, 0.83f, -0.15f, 0.14f, 0.30f, 0.41f, 0.48f, 0.51f),
            BodyStation( 1.08f, 0.66f, 0.70f, 0.88f, 0.89f, 0.82f, -0.16f, 0.05f, 0.24f, 0.42f, 0.50f, 0.52f),
            // Cabin door sills & recessed interior floor well (yCrown drops inside cabin so seats & console show cleanly!)
            BodyStation( 0.82f, 0.75f, 0.82f, 0.88f, 0.87f, 0.80f, -0.19f, -0.10f, 0.15f, 0.43f, 0.50f, 0.34f),
            BodyStation( 0.32f, 0.76f, 0.82f, 0.87f, 0.86f, 0.79f, -0.19f, -0.10f, 0.16f, 0.44f, 0.50f, 0.12f),
            BodyStation(-0.24f, 0.76f, 0.82f, 0.88f, 0.87f, 0.80f, -0.19f, -0.09f, 0.18f, 0.46f, 0.52f, 0.12f),
            BodyStation(-0.76f, 0.75f, 0.82f, 0.91f, 0.90f, 0.82f, -0.18f, -0.08f, 0.20f, 0.48f, 0.55f, 0.24f),
            // Rear wheel arch & muscular Coolray haunch
            BodyStation(-1.02f, 0.66f, 0.69f, 0.90f, 0.92f, 0.84f, -0.16f, 0.06f, 0.26f, 0.50f, 0.57f, 0.54f),
            BodyStation(-1.26f, 0.64f, 0.66f, 0.89f, 0.92f, 0.83f, -0.15f, 0.14f, 0.31f, 0.51f, 0.59f, 0.59f),
            BodyStation(-1.52f, 0.68f, 0.72f, 0.89f, 0.90f, 0.81f, -0.15f, 0.06f, 0.27f, 0.50f, 0.58f, 0.59f),
            // Rear quarter wrap & aggressive tailgate
            BodyStation(-1.82f, 0.74f, 0.80f, 0.86f, 0.85f, 0.77f, -0.14f, -0.05f, 0.22f, 0.48f, 0.56f, 0.58f),
            BodyStation(-1.98f, 0.68f, 0.75f, 0.81f, 0.80f, 0.72f, -0.12f, -0.03f, 0.20f, 0.45f, 0.53f, 0.55f),
            BodyStation(-2.09f, 0.58f, 0.66f, 0.73f, 0.72f, 0.64f, -0.10f, -0.01f, 0.17f, 0.41f, 0.48f, 0.50f)
        )

        fun ringOf(s: BodyStation): List<FloatArray> = listOf(
            floatArrayOf(-s.wFloor, s.yFloor, s.z),
            floatArrayOf( s.wFloor, s.yFloor, s.z),
            floatArrayOf( s.wSill, s.ySill, s.z),
            floatArrayOf( s.wFlare, s.yFlare, s.z),
            floatArrayOf( s.wBelt, s.yBelt, s.z),
            floatArrayOf( s.wShoulder, s.yDeck, s.z),
            floatArrayOf( s.wShoulder * 0.56f, s.yCrown, s.z),
            floatArrayOf(-s.wShoulder * 0.56f, s.yCrown, s.z),
            floatArrayOf(-s.wShoulder, s.yDeck, s.z),
            floatArrayOf(-s.wBelt, s.yBelt, s.z),
            floatArrayOf(-s.wFlare, s.yFlare, s.z),
            floatArrayOf(-s.wSill, s.ySill, s.z)
        )

        return buildLoftedHull(stations.map(::ringOf), capFront = true, capRear = true)
    }

    fun buildHoodSculptMesh(): GlMesh {
        data class HStation(val z: Float, val w: Float, val yBase: Float, val yTop: Float)
        val stations = listOf(
            HStation(1.98f, 0.50f, 0.365f, 0.395f),
            HStation(1.66f, 0.62f, 0.445f, 0.490f),
            HStation(1.26f, 0.66f, 0.492f, 0.535f),
            HStation(0.90f, 0.66f, 0.505f, 0.538f)
        )
        fun ringOf(s: HStation): List<FloatArray> = listOf(
            floatArrayOf(-s.w, s.yBase, s.z),
            floatArrayOf( s.w, s.yBase, s.z),
            floatArrayOf( s.w * 0.72f, s.yTop, s.z),
            floatArrayOf( 0f, s.yTop + 0.012f, s.z),
            floatArrayOf(-s.w * 0.72f, s.yTop, s.z)
        )
        return buildLoftedHull(stations.map(::ringOf), capFront = true, capRear = true)
    }

    /**
     * Curved raked panoramic front windshield glass pane (transparent clearcoat glass).
     */
    fun buildWindshieldGlass(): GlMesh {
        val verts = ArrayList<Float>(128)
        val norms = ArrayList<Float>(128)
        // Curved 4-segment front windshield from cowl (z=0.96, y=0.51) to roof header (z=0.38, y=0.93)
        val segs = 6
        for (i in 0 until segs) {
            val u0 = -1f + 2f * i / segs
            val u1 = -1f + 2f * (i + 1) / segs
            val curve0 = (1f - u0 * u0) * 0.06f
            val curve1 = (1f - u1 * u1) * 0.06f
            val bx0 = u0 * 0.72f; val bz0 = 0.94f + curve0; val by0 = 0.51f
            val bx1 = u1 * 0.72f; val bz1 = 0.94f + curve1; val by1 = 0.51f
            val tx0 = u0 * 0.58f; val tz0 = 0.36f + curve0 * 0.7f; val ty0 = 0.925f
            val tx1 = u1 * 0.58f; val tz1 = 0.36f + curve1 * 0.7f; val ty1 = 0.925f
            // Outward normal (+Y, +Z)
            val n = faceNormal(
                floatArrayOf(bx0, by0, bz0),
                floatArrayOf(bx1, by1, bz1),
                floatArrayOf(tx1, ty1, tz1)
            )
            addQuad(
                verts, norms,
                bx0, by0, bz0, n[0], n[1], n[2],
                bx1, by1, bz1, n[0], n[1], n[2],
                tx1, ty1, tz1, n[0], n[1], n[2],
                tx0, ty0, tz0, n[0], n[1], n[2]
            )
            // Back face so interior view through open sunroof/windows sees tinted glass
            addQuad(
                verts, norms,
                tx0, ty0, tz0, -n[0], -n[1], -n[2],
                tx1, ty1, tz1, -n[0], -n[1], -n[2],
                bx1, by1, bz1, -n[0], -n[1], -n[2],
                bx0, by0, bz0, -n[0], -n[1], -n[2]
            )
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Sloped fastback rear hatch window glass pane.
     */
    fun buildRearHatchGlass(): GlMesh {
        val verts = ArrayList<Float>(128)
        val norms = ArrayList<Float>(128)
        val segs = 6
        for (i in 0 until segs) {
            val u0 = -1f + 2f * i / segs
            val u1 = -1f + 2f * (i + 1) / segs
            val curve0 = (1f - u0 * u0) * 0.045f
            val curve1 = (1f - u1 * u1) * 0.045f
            val bx0 = u0 * 0.66f; val bz0 = -1.84f - curve0; val by0 = 0.56f
            val bx1 = u1 * 0.66f; val bz1 = -1.84f - curve1; val by1 = 0.56f
            val tx0 = u0 * 0.55f; val tz0 = -1.42f - curve0 * 0.6f; val ty0 = 0.89f
            val tx1 = u1 * 0.55f; val tz1 = -1.42f - curve1 * 0.6f; val ty1 = 0.89f
            val n = faceNormal(
                floatArrayOf(bx1, by1, bz1),
                floatArrayOf(bx0, by0, bz0),
                floatArrayOf(tx0, ty0, tz0)
            )
            addQuad(
                verts, norms,
                bx1, by1, bz1, n[0], n[1], n[2],
                bx0, by0, bz0, n[0], n[1], n[2],
                tx0, ty0, tz0, n[0], n[1], n[2],
                tx1, ty1, tz1, n[0], n[1], n[2]
            )
            addQuad(
                verts, norms,
                tx1, ty1, tz1, -n[0], -n[1], -n[2],
                tx0, ty0, tz0, -n[0], -n[1], -n[2],
                bx0, by0, bz0, -n[0], -n[1], -n[2],
                bx1, by1, bz1, -n[0], -n[1], -n[2]
            )
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Slanted tumblehome side window glass pane (built in local space on +X side; mirrored for -X).
     * Slides cleanly into the door cavity under GPU vertex-shader Mode 1 (WINDOW_SLIDE).
     */
    fun buildSlantedSideWindowMesh(
        zFront: Float,
        zRear: Float,
        yBot: Float,
        yTop: Float
    ): GlMesh {
        val verts = ArrayList<Float>(72)
        val norms = ArrayList<Float>(72)
        // Tumblehome inward slant from beltline (x = 0.795) to roof rail (x = 0.625)
        val xBot = 0.795f
        val xTop = 0.625f
        // Slight front A-pillar rake if this is the front window
        val zTopFront = if (zFront > 0.3f) zFront - 0.32f else zFront
        val zTopRear = if (zRear < -0.9f) zRear + 0.14f else zRear

        val n = faceNormal(
            floatArrayOf(xBot, yBot, zRear),
            floatArrayOf(xBot, yBot, zFront),
            floatArrayOf(xTop, yTop, zTopFront)
        )
        // Outer glass face
        addQuad(
            verts, norms,
            xBot, yBot, zRear, n[0], n[1], n[2],
            xBot, yBot, zFront, n[0], n[1], n[2],
            xTop, yTop, zTopFront, n[0], n[1], n[2],
            xTop, yTop, zTopRear, n[0], n[1], n[2]
        )
        // Inner glass face (visible from opposite side)
        addQuad(
            verts, norms,
            xTop, yTop, zTopRear, -n[0], -n[1], -n[2],
            xTop, yTop, zTopFront, -n[0], -n[1], -n[2],
            xBot, yBot, zFront, -n[0], -n[1], -n[2],
            xBot, yBot, zRear, -n[0], -n[1], -n[2]
        )
        return toGlMesh(verts, norms)
    }

    /**
     * Sculpted front door outer shell + inner trim card, positioned in world coordinates
     * so GPU Mode 3 (DOOR_HINGE_SWING) pivots it seamlessly around the A-pillar hinge (sideSign * 0.83, 0, +0.78).
     */
    fun buildSculptedFrontDoorPanel(sideSign: Float): GlMesh {
        val verts = ArrayList<Float>(256)
        val norms = ArrayList<Float>(256)
        val zF = 0.78f
        val zR = -0.18f
        val xOut = sideSign * 0.905f
        val xCrease = sideSign * 0.915f
        val xIn = sideSign * 0.825f
        val yLow = -0.09f
        val yMid = 0.22f
        val yHigh = 0.495f

        fun emitFace(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float
        ) {
            val n = faceNormal(floatArrayOf(ax, ay, az), floatArrayOf(bx, by, bz), floatArrayOf(cx, cy, cz))
            addQuad(
                verts, norms,
                ax, ay, az, n[0], n[1], n[2],
                bx, by, bz, n[0], n[1], n[2],
                cx, cy, cz, n[0], n[1], n[2],
                dx, dy, dz, n[0], n[1], n[2]
            )
        }

        if (sideSign > 0f) {
            // Right (+X) outer sculpted lower & upper panels
            emitFace(xOut, yLow, zR, xOut, yLow, zF, xCrease, yMid, zF, xCrease, yMid, zR)
            emitFace(xCrease, yMid, zR, xCrease, yMid, zF, xOut * 0.96f, yHigh, zF, xOut * 0.96f, yHigh, zR)
            // Inner door trim card
            emitFace(xIn, yLow, zF, xIn, yLow, zR, xIn, yHigh, zR, xIn, yHigh, zF)
            // Top windowsill edge
            emitFace(xIn, yHigh, zR, xOut * 0.96f, yHigh, zR, xOut * 0.96f, yHigh, zF, xIn, yHigh, zF)
            // Rear vertical jamb edge
            emitFace(xIn, yLow, zR, xOut, yLow, zR, xOut * 0.96f, yHigh, zR, xIn, yHigh, zR)
            // Front hinge edge
            emitFace(xOut, yLow, zF, xIn, yLow, zF, xIn, yHigh, zF, xOut * 0.96f, yHigh, zF)
        } else {
            // Left (-X) outer sculpted lower & upper panels (CCW outward -X)
            emitFace(xOut, yLow, zF, xOut, yLow, zR, xCrease, yMid, zR, xCrease, yMid, zF)
            emitFace(xCrease, yMid, zF, xCrease, yMid, zR, xOut * 0.96f, yHigh, zR, xOut * 0.96f, yHigh, zF)
            // Inner door trim card
            emitFace(xIn, yLow, zR, xIn, yLow, zF, xIn, yHigh, zF, xIn, yHigh, zR)
            // Top windowsill edge
            emitFace(xOut * 0.96f, yHigh, zR, xIn, yHigh, zR, xIn, yHigh, zF, xOut * 0.96f, yHigh, zF)
            // Rear vertical jamb edge
            emitFace(xOut, yLow, zR, xIn, yLow, zR, xIn, yHigh, zR, xOut * 0.96f, yHigh, zR)
            // Front hinge edge
            emitFace(xIn, yLow, zF, xOut, yLow, zF, xOut * 0.96f, yHigh, zF, xIn, yHigh, zF)
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Sculpted rear door outer shell + inner trim card, positioned in world coordinates
     * so GPU Mode 3 (DOOR_HINGE_SWING) pivots it seamlessly around the B-pillar hinge
     * (sideSign * 0.83, 0, -0.18). Mirrors the front-door panel treatment so all four
     * Coolray doors are real articulable geometry rather than static body shell.
     */
    fun buildSculptedRearDoorPanel(sideSign: Float): GlMesh {
        val verts = ArrayList<Float>(256)
        val norms = ArrayList<Float>(256)
        val zF = -0.18f
        val zR = -1.16f
        val xOut = sideSign * 0.905f
        val xCrease = sideSign * 0.913f
        val xIn = sideSign * 0.825f
        val yLow = -0.09f
        val yMid = 0.24f
        val yHigh = 0.505f

        fun emitFace(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float
        ) {
            val n = faceNormal(floatArrayOf(ax, ay, az), floatArrayOf(bx, by, bz), floatArrayOf(cx, cy, cz))
            addQuad(
                verts, norms,
                ax, ay, az, n[0], n[1], n[2],
                bx, by, bz, n[0], n[1], n[2],
                cx, cy, cz, n[0], n[1], n[2],
                dx, dy, dz, n[0], n[1], n[2]
            )
        }

        if (sideSign > 0f) {
            // Right (+X) outer sculpted lower & upper panels
            emitFace(xOut, yLow, zR, xOut, yLow, zF, xCrease, yMid, zF, xCrease, yMid, zR)
            emitFace(xCrease, yMid, zR, xCrease, yMid, zF, xOut * 0.96f, yHigh, zF, xOut * 0.96f, yHigh, zR)
            // Inner door trim card
            emitFace(xIn, yLow, zF, xIn, yLow, zR, xIn, yHigh, zR, xIn, yHigh, zF)
            // Top windowsill edge
            emitFace(xIn, yHigh, zR, xOut * 0.96f, yHigh, zR, xOut * 0.96f, yHigh, zF, xIn, yHigh, zF)
            // Front vertical jamb edge (B-pillar side)
            emitFace(xIn, yLow, zF, xOut, yLow, zF, xOut * 0.96f, yHigh, zF, xIn, yHigh, zF)
            // Rear vertical jamb edge
            emitFace(xOut, yLow, zR, xIn, yLow, zR, xIn, yHigh, zR, xOut * 0.96f, yHigh, zR)
        } else {
            // Left (-X) outer sculpted lower & upper panels (CCW outward -X)
            emitFace(xOut, yLow, zF, xOut, yLow, zR, xCrease, yMid, zR, xCrease, yMid, zF)
            emitFace(xCrease, yMid, zF, xCrease, yMid, zR, xOut * 0.96f, yHigh, zR, xOut * 0.96f, yHigh, zF)
            // Inner door trim card
            emitFace(xIn, yLow, zR, xIn, yLow, zF, xIn, yHigh, zF, xIn, yHigh, zR)
            // Top windowsill edge
            emitFace(xOut * 0.96f, yHigh, zR, xIn, yHigh, zR, xIn, yHigh, zF, xOut * 0.96f, yHigh, zF)
            // Front vertical jamb edge (B-pillar side)
            emitFace(xOut, yLow, zF, xIn, yLow, zF, xIn, yHigh, zF, xOut * 0.96f, yHigh, zF)
            // Rear vertical jamb edge
            emitFace(xIn, yLow, zR, xOut, yLow, zR, xOut * 0.96f, yHigh, zR, xIn, yHigh, zR)
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Articulated tailgate hatch shell: outer ski-slope panel with a matching inner trim
     * surface and vertical hinge jamb. Built in world space so the rear hinge rotation
     * (about the X axis at y≈0.88, z≈-1.42) lifts it upward around its roof-line pivot.
     */
    fun buildSculptedTailgateMesh(): GlMesh {
        val verts = ArrayList<Float>(256)
        val norms = ArrayList<Float>(256)

        fun emitFace(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float
        ) {
            val n = faceNormal(floatArrayOf(ax, ay, az), floatArrayOf(bx, by, bz), floatArrayOf(cx, cy, cz))
            addQuad(
                verts, norms,
                ax, ay, az, n[0], n[1], n[2],
                bx, by, bz, n[0], n[1], n[2],
                cx, cy, cz, n[0], n[1], n[2],
                dx, dy, dz, n[0], n[1], n[2]
            )
        }

        // Outer surface: from lower bumper lip (y≈-0.03, z≈-1.92) up the raked hatch to roof (y≈0.87, z≈-1.44)
        val xHalfOut = 0.72f
        val xHalfIn = 0.66f
        val yLowOut = -0.02f; val zLowOut = -1.93f
        val yMidOut = 0.46f; val zMidOut = -1.66f
        val yTopOut = 0.87f; val zTopOut = -1.44f
        // Outer skin (facing rear -Z)
        emitFace(
            -xHalfOut, yLowOut, zLowOut,
             xHalfOut, yLowOut, zLowOut,
             xHalfOut * 0.98f, yMidOut, zMidOut,
            -xHalfOut * 0.98f, yMidOut, zMidOut
        )
        emitFace(
            -xHalfOut * 0.98f, yMidOut, zMidOut,
             xHalfOut * 0.98f, yMidOut, zMidOut,
             xHalfOut * 0.92f, yTopOut, zTopOut,
            -xHalfOut * 0.92f, yTopOut, zTopOut
        )
        // Inner trim card (facing forward +Z)
        emitFace(
            -xHalfIn, yLowOut, zLowOut + 0.03f,
            -xHalfIn * 0.98f, yMidOut, zMidOut + 0.03f,
             xHalfIn * 0.98f, yMidOut, zMidOut + 0.03f,
             xHalfIn, yLowOut, zLowOut + 0.03f
        )
        emitFace(
            -xHalfIn * 0.98f, yMidOut, zMidOut + 0.03f,
            -xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f,
             xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f,
             xHalfIn * 0.98f, yMidOut, zMidOut + 0.03f
        )
        // Left jamb edge
        emitFace(
            -xHalfOut, yLowOut, zLowOut,
            -xHalfIn, yLowOut, zLowOut + 0.03f,
            -xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f,
            -xHalfOut * 0.92f, yTopOut, zTopOut
        )
        // Right jamb edge
        emitFace(
             xHalfIn, yLowOut, zLowOut + 0.03f,
             xHalfOut, yLowOut, zLowOut,
             xHalfOut * 0.92f, yTopOut, zTopOut,
             xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f
        )
        // Top roof-line edge
        emitFace(
            -xHalfOut * 0.92f, yTopOut, zTopOut,
             xHalfOut * 0.92f, yTopOut, zTopOut,
             xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f,
            -xHalfIn * 0.92f, yTopOut, zTopOut + 0.03f
        )
        return toGlMesh(verts, norms)
    }

    /**
     * Gloss-black floating roof perimeter frame with a GENUINE open panoramic sunroof cutout
     * (x in -0.44..+0.44, z in -0.78..+0.22) so sliding the sunroof exposes the real 3D cabin interior!
     */
    fun buildOpenPanoramicRoofFrame(): GlMesh {
        val verts = ArrayList<Float>(512)
        val norms = ArrayList<Float>(512)

        fun addBar(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
            val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
            // Top (+Y)
            addQuad(verts, norms,
                cx - hx, cy + hy, cz + hz, 0f, 1f, 0f,
                cx + hx, cy + hy, cz + hz, 0f, 1f, 0f,
                cx + hx, cy + hy, cz - hz, 0f, 1f, 0f,
                cx - hx, cy + hy, cz - hz, 0f, 1f, 0f
            )
            // Bottom (-Y)
            addQuad(verts, norms,
                cx - hx, cy - hy, cz - hz, 0f, -1f, 0f,
                cx + hx, cy - hy, cz - hz, 0f, -1f, 0f,
                cx + hx, cy - hy, cz + hz, 0f, -1f, 0f,
                cx - hx, cy - hy, cz + hz, 0f, -1f, 0f
            )
            // +X
            addQuad(verts, norms,
                cx + hx, cy - hy, cz + hz, 1f, 0f, 0f,
                cx + hx, cy - hy, cz - hz, 1f, 0f, 0f,
                cx + hx, cy + hy, cz - hz, 1f, 0f, 0f,
                cx + hx, cy + hy, cz + hz, 1f, 0f, 0f
            )
            // -X
            addQuad(verts, norms,
                cx - hx, cy - hy, cz - hz, -1f, 0f, 0f,
                cx - hx, cy - hy, cz + hz, -1f, 0f, 0f,
                cx - hx, cy + hy, cz + hz, -1f, 0f, 0f,
                cx - hx, cy + hy, cz - hz, -1f, 0f, 0f
            )
            // +Z
            addQuad(verts, norms,
                cx - hx, cy - hy, cz + hz, 0f, 0f, 1f,
                cx + hx, cy - hy, cz + hz, 0f, 0f, 1f,
                cx + hx, cy + hy, cz + hz, 0f, 0f, 1f,
                cx - hx, cy + hy, cz + hz, 0f, 0f, 1f
            )
            // -Z
            addQuad(verts, norms,
                cx + hx, cy - hy, cz - hz, 0f, 0f, -1f,
                cx - hx, cy - hy, cz - hz, 0f, 0f, -1f,
                cx - hx, cy + hy, cz - hz, 0f, 0f, -1f,
                cx + hx, cy + hy, cz - hz, 0f, 0f, -1f
            )
        }

        // Front roof header bridge (above windshield, z = 0.22..0.40)
        addBar(0f, 0.942f, 0.31f, 1.18f, 0.048f, 0.19f)
        // Rear roof deck behind panoramic sunroof (z = -1.48..-0.78)
        addBar(0f, 0.935f, -1.13f, 1.16f, 0.048f, 0.72f)
        // Left & Right structural roof cant-rails flanking the sunroof aperture
        addBar(-0.525f, 0.946f, -0.28f, 0.17f, 0.048f, 1.04f)
        addBar( 0.525f, 0.946f, -0.28f, 0.17f, 0.048f, 1.04f)

        return toGlMesh(verts, norms)
    }

    /**
     * Volumetric floor light beam fan projecting forward (+Z) from each LED headlamp onto the studio floor.
     */
    fun buildHeadlightBeamMesh(): GlMesh {
        val verts = ArrayList<Float>(36)
        val norms = ArrayList<Float>(36)
        addQuad(
            verts, norms,
            -0.14f, 0f, 0.0f, 0f, 1f, 0f,
             0.14f, 0f, 0.0f, 0f, 1f, 0f,
             0.58f, 0f, 2.15f, 0f, 1f, 0f,
            -0.58f, 0f, 2.15f, 0f, 1f, 0f
        )
        return toGlMesh(verts, norms)
    }

    fun buildFenderArchMesh(
        segments: Int = 24,
        innerR: Float = 0.365f,
        outerR: Float = 0.425f,
        width: Float = 0.14f
    ): GlMesh {
        val verts = ArrayList<Float>(segments * 72)
        val norms = ArrayList<Float>(segments * 72)
        val halfW = width * 0.5f
        val startAngle = -0.12f * PI.toFloat()
        val endAngle = 1.12f * PI.toFloat()

        for (i in 0 until segments) {
            val a0 = startAngle + (endAngle - startAngle) * i / segments
            val a1 = startAngle + (endAngle - startAngle) * (i + 1) / segments
            val cz0 = cos(a0); val sy0 = sin(a0)
            val cz1 = cos(a1); val sy1 = sin(a1)

            val iz0 = cz0 * innerR; val iy0 = sy0 * innerR
            val oz0 = cz0 * outerR; val oy0 = sy0 * outerR
            val iz1 = cz1 * innerR; val iy1 = sy1 * innerR
            val oz1 = cz1 * outerR; val oy1 = sy1 * outerR

            addQuad(verts, norms,
                 halfW, oy0, oz0, 0f, sy0, cz0,
                 halfW, oy1, oz1, 0f, sy1, cz1,
                -halfW, oy1, oz1, 0f, sy1, cz1,
                -halfW, oy0, oz0, 0f, sy0, cz0
            )
            addQuad(verts, norms,
                -halfW, iy0, iz0, 0f, -sy0, -cz0,
                -halfW, iy1, iz1, 0f, -sy1, -cz1,
                 halfW, iy1, iz1, 0f, -sy1, -cz1,
                 halfW, iy0, iz0, 0f, -sy0, -cz0
            )
            addQuad(verts, norms,
                halfW, iy1, iz1, 1f, 0f, 0f,
                halfW, oy1, oz1, 1f, 0f, 0f,
                halfW, oy0, oz0, 1f, 0f, 0f,
                halfW, iy0, iz0, 1f, 0f, 0f
            )
            addQuad(verts, norms,
                -halfW, iy0, iz0, -1f, 0f, 0f,
                -halfW, oy0, oz0, -1f, 0f, 0f,
                -halfW, oy1, oz1, -1f, 0f, 0f,
                -halfW, iy1, iz1, -1f, 0f, 0f
            )
        }
        return toGlMesh(verts, norms)
    }

    fun buildRoundedTireMesh(
        radialSegments: Int = 32,
        outerR: Float = 0.345f,
        rimR: Float = 0.235f,
        width: Float = 0.245f
    ): GlMesh {
        val hw = width * 0.5f
        val shoulderR = outerR - 0.022f
        val treadHalfW = hw * 0.78f

        val profile = listOf(
            floatArrayOf(-hw * 0.88f, rimR),
            floatArrayOf(-hw, rimR + (outerR - rimR) * 0.45f),
            floatArrayOf(-hw * 0.96f, shoulderR),
            floatArrayOf(-treadHalfW, outerR),
            floatArrayOf( treadHalfW, outerR),
            floatArrayOf( hw * 0.96f, shoulderR),
            floatArrayOf( hw, rimR + (outerR - rimR) * 0.45f),
            floatArrayOf( hw * 0.88f, rimR)
        )

        val pCount = profile.size
        val profNorms = Array(pCount) { i ->
            val prev = profile[(i - 1 + pCount) % pCount]
            val next = profile[(i + 1) % pCount]
            val dx = next[0] - prev[0]
            val dr = next[1] - prev[1]
            val nx = -dr
            val nr = dx
            val len = sqrt(nx * nx + nr * nr).coerceAtLeast(1e-5f)
            floatArrayOf(nx / len, nr / len)
        }

        val verts = ArrayList<Float>(radialSegments * pCount * 18)
        val norms = ArrayList<Float>(radialSegments * pCount * 18)

        for (i in 0 until radialSegments) {
            val a0 = (2.0 * PI * i / radialSegments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / radialSegments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            for (j in 0 until pCount - 1) {
                val p0 = profile[j]
                val p1 = profile[j + 1]
                val n0 = profNorms[j]
                val n1 = profNorms[j + 1]

                addQuad(
                    verts, norms,
                    p0[0], c0 * p0[1], s0 * p0[1], n0[0], c0 * n0[1], s0 * n0[1],
                    p0[0], c1 * p0[1], s1 * p0[1], n0[0], c1 * n0[1], s1 * n0[1],
                    p1[0], c1 * p1[1], s1 * p1[1], n1[0], c1 * n1[1], s1 * n1[1],
                    p1[0], c0 * p1[1], s0 * p1[1], n1[0], c0 * n1[1], s0 * n1[1]
                )
            }
        }
        return toGlMesh(verts, norms)
    }

    fun buildCurvedCaliperMesh(): GlMesh {
        return buildFenderArchMesh(
            segments = 10,
            innerR = 0.145f,
            outerR = 0.205f,
            width = 0.068f
        )
    }

    fun buildHollowPipeZMesh(
        segments: Int = 18,
        outerR: Float = 0.052f,
        innerR: Float = 0.040f,
        length: Float = 0.18f
    ): GlMesh {
        val verts = ArrayList<Float>(segments * 54)
        val norms = ArrayList<Float>(segments * 54)
        val halfL = length * 0.5f

        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            addQuad(verts, norms,
                c0 * outerR, s0 * outerR, -halfL, c0, s0, 0f,
                c1 * outerR, s1 * outerR, -halfL, c1, s1, 0f,
                c1 * outerR, s1 * outerR,  halfL, c1, s1, 0f,
                c0 * outerR, s0 * outerR,  halfL, c0, s0, 0f
            )
            addQuad(verts, norms,
                c0 * innerR, s0 * innerR, -halfL, 0f, 0f, -1f,
                c1 * innerR, s1 * innerR, -halfL, 0f, 0f, -1f,
                c1 * outerR, s1 * outerR, -halfL, 0f, 0f, -1f,
                c0 * outerR, s0 * outerR, -halfL, 0f, 0f, -1f
            )
        }
        return toGlMesh(verts, norms)
    }

    fun buildXCylinderMesh(segments: Int = 28, radius: Float = 0.5f, width: Float = 1.0f): GlMesh {
        val verts = ArrayList<Float>(segments * 36)
        val norms = ArrayList<Float>(segments * 36)
        val halfW = width * 0.5f

        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            val ny0 = cos(a0); val nz0 = sin(a0)
            val ny1 = cos(a1); val nz1 = sin(a1)

            addQuad(verts, norms,
                -halfW, y0, z0, 0f, ny0, nz0,
                -halfW, y1, z1, 0f, ny1, nz1,
                 halfW, y1, z1, 0f, ny1, nz1,
                 halfW, y0, z0, 0f, ny0, nz0
            )
            addTri(verts, norms,
                halfW, 0f, 0f, 1f, 0f, 0f,
                halfW, y0, z0, 1f, 0f, 0f,
                halfW, y1, z1, 1f, 0f, 0f
            )
            addTri(verts, norms,
                -halfW, 0f, 0f, -1f, 0f, 0f,
                -halfW, y1, z1, -1f, 0f, 0f,
                -halfW, y0, z0, -1f, 0f, 0f
            )
        }
        return toGlMesh(verts, norms)
    }

    fun buildYCylinderMesh(segments: Int = 56, radius: Float = 1.0f, height: Float = 0.1f): GlMesh {
        val verts = ArrayList<Float>(segments * 36)
        val norms = ArrayList<Float>(segments * 36)
        val halfH = height * 0.5f

        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius; val z1 = sin(a1) * radius
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)

            addQuad(verts, norms,
                x0, -halfH, z0, nx0, 0f, nz0,
                x1, -halfH, z1, nx1, 0f, nz1,
                x1,  halfH, z1, nx1, 0f, nz1,
                x0,  halfH, z0, nx0, 0f, nz0
            )
            addTri(verts, norms,
                0f, halfH, 0f, 0f, 1f, 0f,
                x1, halfH, z1, 0f, 1f, 0f,
                x0, halfH, z0, 0f, 1f, 0f
            )
        }
        return toGlMesh(verts, norms)
    }

    fun buildHorizontalRingMesh(segments: Int = 64, innerR: Float, outerR: Float): GlMesh {
        val verts = ArrayList<Float>(segments * 18)
        val norms = ArrayList<Float>(segments * 18)
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            addQuad(verts, norms,
                c0 * innerR, 0f, s0 * innerR, 0f, 1f, 0f,
                c1 * innerR, 0f, s1 * innerR, 0f, 1f, 0f,
                c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f,
                c0 * outerR, 0f, s0 * outerR, 0f, 1f, 0f
            )
        }
        return toGlMesh(verts, norms)
    }

    fun buildUnitBoxMesh(): GlMesh {
        val h = 0.5f
        val verts = floatArrayOf(
            -h, -h,  h,  h, -h,  h,  h,  h,  h,  -h, -h,  h,  h,  h,  h, -h,  h,  h,
             h, -h, -h, -h, -h, -h, -h,  h, -h,   h, -h, -h, -h,  h, -h,  h,  h, -h,
            -h, -h, -h, -h, -h,  h, -h,  h,  h,  -h, -h, -h, -h,  h,  h, -h,  h, -h,
             h, -h,  h,  h, -h, -h,  h,  h, -h,   h, -h,  h,  h,  h, -h,  h,  h,  h,
            -h,  h,  h,  h,  h,  h,  h,  h, -h,  -h,  h,  h,  h,  h, -h, -h,  h, -h,
            -h, -h, -h,  h, -h, -h,  h, -h,  h,  -h, -h, -h,  h, -h,  h, -h, -h,  h
        )
        val norms = floatArrayOf(
             0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,
             0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,
            -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f,
             1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,
             0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,  0f,  1f,  0f,
             0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f,  0f, -1f,  0f
        )
        return GlMesh(
            vertexBuffer = allocBuffer(verts),
            normalBuffer = allocBuffer(norms),
            vertexCount = 36
        )
    }

    private fun buildLoftedHull(
        rings: List<List<FloatArray>>,
        capFront: Boolean,
        capRear: Boolean
    ): GlMesh {
        val numRings = rings.size
        val ringLen = rings.first().size
        val smoothNormals = Array(numRings) { Array(ringLen) { FloatArray(3) } }
        val triangles = ArrayList<IntArray>((numRings - 1) * ringLen * 2)

        for (r in 0 until numRings - 1) {
            for (p in 0 until ringLen) {
                val pNext = (p + 1) % ringLen
                val a = rings[r][p]
                val b = rings[r][pNext]
                val c = rings[r + 1][pNext]
                val d = rings[r + 1][p]

                val n1 = faceNormal(a, c, b)
                val n2 = faceNormal(a, d, c)
                addVec(smoothNormals[r][p], n1); addVec(smoothNormals[r + 1][pNext], n1); addVec(smoothNormals[r][pNext], n1)
                addVec(smoothNormals[r][p], n2); addVec(smoothNormals[r + 1][p], n2); addVec(smoothNormals[r + 1][pNext], n2)

                triangles.add(intArrayOf(r, p, r + 1, pNext, r, pNext))
                triangles.add(intArrayOf(r, p, r + 1, p, r + 1, pNext))
            }
        }

        for (r in 0 until numRings) {
            for (p in 0 until ringLen) {
                normalizeInPlace(smoothNormals[r][p])
            }
        }

        val verts = ArrayList<Float>(triangles.size * 9 + 256)
        val norms = ArrayList<Float>(triangles.size * 9 + 256)

        for (t in triangles) {
            val v0 = rings[t[0]][t[1]]; val n0 = smoothNormals[t[0]][t[1]]
            val v1 = rings[t[2]][t[3]]; val n1 = smoothNormals[t[2]][t[3]]
            val v2 = rings[t[4]][t[5]]; val n2 = smoothNormals[t[4]][t[5]]
            addTri(
                verts, norms,
                v0[0], v0[1], v0[2], n0[0], n0[1], n0[2],
                v1[0], v1[1], v1[2], n1[0], n1[1], n1[2],
                v2[0], v2[1], v2[2], n2[0], n2[1], n2[2]
            )
        }

        if (capFront) {
            val front = rings.first()
            val center = centroid(front)
            for (p in 0 until ringLen) {
                val pNext = (p + 1) % ringLen
                val a = front[p]; val b = front[pNext]
                addTri(
                    verts, norms,
                    center[0], center[1], center[2], 0f, 0f, 1f,
                    a[0], a[1], a[2], 0f, 0f, 1f,
                    b[0], b[1], b[2], 0f, 0f, 1f
                )
            }
        }
        if (capRear) {
            val rear = rings.last()
            val center = centroid(rear)
            for (p in 0 until ringLen) {
                val pNext = (p + 1) % ringLen
                val a = rear[p]; val b = rear[pNext]
                addTri(
                    verts, norms,
                    center[0], center[1], center[2], 0f, 0f, -1f,
                    b[0], b[1], b[2], 0f, 0f, -1f,
                    a[0], a[1], a[2], 0f, 0f, -1f
                )
            }
        }

        return toGlMesh(verts, norms)
    }

    private fun centroid(pts: List<FloatArray>): FloatArray {
        val c = FloatArray(3)
        for (p in pts) { c[0] += p[0]; c[1] += p[1]; c[2] += p[2] }
        val inv = 1f / pts.size
        c[0] *= inv; c[1] *= inv; c[2] *= inv
        return c
    }

    private fun faceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        return floatArrayOf(nx / len, ny / len, nz / len)
    }

    private fun addVec(dst: FloatArray, src: FloatArray) {
        dst[0] += src[0]; dst[1] += src[1]; dst[2] += src[2]
    }

    private fun normalizeInPlace(v: FloatArray) {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(1e-6f)
        v[0] /= len; v[1] /= len; v[2] /= len
    }

    private fun addQuad(
        verts: MutableList<Float>, norms: MutableList<Float>,
        x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float,
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float
    ) {
        addTri(verts, norms, x0, y0, z0, nx0, ny0, nz0, x1, y1, z1, nx1, ny1, nz1, x2, y2, z2, nx2, ny2, nz2)
        addTri(verts, norms, x0, y0, z0, nx0, ny0, nz0, x2, y2, z2, nx2, ny2, nz2, x3, y3, z3, nx3, ny3, nz3)
    }

    private fun addTri(
        verts: MutableList<Float>, norms: MutableList<Float>,
        x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float,
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float
    ) {
        verts.add(x0); verts.add(y0); verts.add(z0)
        verts.add(x1); verts.add(y1); verts.add(z1)
        verts.add(x2); verts.add(y2); verts.add(z2)
        norms.add(nx0); norms.add(ny0); norms.add(nz0)
        norms.add(nx1); norms.add(ny1); norms.add(nz1)
        norms.add(nx2); norms.add(ny2); norms.add(nz2)
    }

    private fun toGlMesh(verts: List<Float>, norms: List<Float>): GlMesh {
        return GlMesh(
            vertexBuffer = allocBuffer(verts.toFloatArray()),
            normalBuffer = allocBuffer(norms.toFloatArray()),
            vertexCount = verts.size / 3
        )
    }

    fun buildShadowPlaneMesh(halfW: Float, halfD: Float): GlMesh {
        val verts = ArrayList<Float>(18)
        val norms = ArrayList<Float>(18)
        addQuad(
            verts, norms,
            -halfW, 0f, -halfD, 0f, 1f, 0f,
            -halfW, 0f, halfD, 0f, 1f, 0f,
            halfW, 0f, halfD, 0f, 1f, 0f,
            halfW, 0f, -halfD, 0f, 1f, 0f
        )
        return toGlMesh(verts, norms)
    }

    /**
     * Curved 360-degree architectural studio cyclorama cove & faceted wall panels
     * providing subtle structural depth in place of a flat black void.
     */
    fun buildStudioCycloramaMesh(radius: Float, height: Float, segments: Int): GlMesh {
        val verts = ArrayList<Float>(segments * 36)
        val norms = ArrayList<Float>(segments * 36)
        val yBase = -0.60f
        val yCove = 0.90f
        val rCove = radius * 0.94f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Inward normals pointing toward studio center
            val nx0 = -c0; val nz0 = -s0
            val nx1 = -c1; val nz1 = -s1

            // Lower cove transition bevel (yBase .. yCove)
            addQuad(
                verts, norms,
                rCove * c0, yBase, rCove * s0, nx0 * 0.7f, 0.7f, nz0 * 0.7f,
                radius * c0, yCove, radius * s0, nx0, 0f, nz0,
                radius * c1, yCove, radius * s1, nx1, 0f, nz1,
                rCove * c1, yBase, rCove * s1, nx1 * 0.7f, 0.7f, nz1 * 0.7f
            )
            // Architectural upper wall ring (yCove .. height)
            addQuad(
                verts, norms,
                radius * c0, yCove, radius * s0, nx0, 0f, nz0,
                radius * c0, height, radius * s0, nx0, 0f, nz0,
                radius * c1, height, radius * s1, nx1, 0f, nz1,
                radius * c1, yCove, radius * s1, nx1, 0f, nz1
            )
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Overhead elongated automotive light-tunnel soffit strips + horizon accent ribs
     * producing realistic longitudinal specular highlights across paint, roof & glass.
     */
    fun buildStudioSoffitRibsMesh(): GlMesh {
        val verts = ArrayList<Float>(256)
        val norms = ArrayList<Float>(256)
        val strips = listOf(
            // xCenter, yHeight, halfW, zLen
            floatArrayOf(-1.65f, 3.65f, 0.22f, 4.6f),
            floatArrayOf(0.0f, 3.85f, 0.34f, 5.2f),
            floatArrayOf(1.65f, 3.65f, 0.22f, 4.6f)
        )
        for (st in strips) {
            val xc = st[0]; val yh = st[1]; val hw = st[2]; val hl = st[3]
            addQuad(
                verts, norms,
                xc - hw, yh, -hl, 0f, -1f, 0f,
                xc - hw, yh, hl, 0f, -1f, 0f,
                xc + hw, yh, hl, 0f, -1f, 0f,
                xc + hw, yh, -hl, 0f, -1f, 0f
            )
        }
        return toGlMesh(verts, norms)
    }

    /**
     * Exact Geely Coolray door window glass geometry expressed in each Coolray door node's
     * native centimeter local space so it parents directly onto `Coolray_Door_FL`,
     * `Coolray__Door_FR`, `Coolray_Door_RL`, and `Coolray_Door_RL001` with 2.5mm bevel thickness.
     */
    fun buildExactCoolrayDoorWindowMesh(doorKey: String): GlMesh {
        val verts = ArrayList<Float>(512)
        val norms = ArrayList<Float>(512)
        // Profile points: (x, yBot, zBot, yTop, zTop) in native Coolray door-local cm space
        data class WinCol(val xBot: Float, val yBot: Float, val zBot: Float, val xTop: Float, val yTop: Float, val zTop: Float)

        val isFront = doorKey == "FL" || doorKey == "FR"
        val signY = if (doorKey == "FR") -1f else 1f
        val cols = if (isFront) {
            listOf(
                WinCol(15.5f, 7.8f * signY, 47.0f, 24.8f, 13.9f * signY, 74.5f),
                WinCol(33.5f, 7.5f * signY, 48.0f, 38.5f, 16.0f * signY, 81.8f),
                WinCol(50.0f, 7.1f * signY, 47.3f, 56.2f, 18.7f * signY, 88.6f),
                WinCol(68.1f, 6.5f * signY, 44.2f, 73.0f, 20.2f * signY, 92.1f),
                WinCol(81.0f, 7.0f * signY, 48.4f, 87.5f, 21.0f * signY, 93.5f),
                WinCol(94.4f, 7.3f * signY, 49.8f, 103.8f, 21.5f * signY, 94.2f)
            )
        } else {
            // Both RL and RR share positive local +Y in native door-local space because RR node carries mirror transform
            listOf(
                WinCol(9.5f, 6.2f, 10.2f, 10.2f, 19.5f, 50.0f),
                WinCol(26.5f, 6.2f, 7.9f, 23.2f, 19.7f, 49.8f),
                WinCol(39.7f, 6.4f, 6.8f, 37.3f, 19.9f, 49.2f),
                WinCol(50.8f, 6.7f, 5.8f, 47.8f, 20.0f, 48.8f),
                WinCol(59.0f, 7.9f, 10.8f, 60.6f, 20.2f, 47.7f),
                WinCol(75.2f, 9.7f, 14.5f, 69.6f, 20.2f, 46.9f)
            )
        }
        val thickY = 0.22f * signY
        for (i in 0 until cols.lastIndex) {
            val a = cols[i]
            val b = cols[i + 1]
            // Outer glass surface
            val nOut = faceNormal(
                floatArrayOf(a.xBot, a.yBot, a.zBot),
                floatArrayOf(b.xBot, b.yBot, b.zBot),
                floatArrayOf(b.xTop, b.yTop, b.zTop)
            )
            addQuad(
                verts, norms,
                a.xBot, a.yBot, a.zBot, nOut[0], nOut[1], nOut[2],
                b.xBot, b.yBot, b.zBot, nOut[0], nOut[1], nOut[2],
                b.xTop, b.yTop, b.zTop, nOut[0], nOut[1], nOut[2],
                a.xTop, a.yTop, a.zTop, nOut[0], nOut[1], nOut[2]
            )
            // Inner glass surface (2.2 mm inward thickness)
            addQuad(
                verts, norms,
                a.xTop, a.yTop - thickY, a.zTop, -nOut[0], -nOut[1], -nOut[2],
                b.xTop, b.yTop - thickY, b.zTop, -nOut[0], -nOut[1], -nOut[2],
                b.xBot, b.yBot - thickY, b.zBot, -nOut[0], -nOut[1], -nOut[2],
                a.xBot, a.yBot - thickY, a.zBot, -nOut[0], -nOut[1], -nOut[2]
            )
            // Top polished glass rim edge (visible when window slides partially down!)
            addQuad(
                verts, norms,
                a.xTop, a.yTop, a.zTop, 0f, 0f, 1f,
                b.xTop, b.yTop, b.zTop, 0f, 0f, 1f,
                b.xTop, b.yTop - thickY, b.zTop, 0f, 0f, 1f,
                a.xTop, a.yTop - thickY, a.zTop, 0f, 0f, 1f
            )
        }
        return toGlMesh(verts, norms)
    }

    private fun allocBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }
}
