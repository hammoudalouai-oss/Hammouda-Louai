package com.hammoudalouai.coolraybattle

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hammoudalouai.coolraybattle.data.local.BattlePreferencesStore
import com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer
import com.hammoudalouai.coolraybattle.launcher.GestureConfigEngine
import com.hammoudalouai.coolraybattle.launcher.GestureRecognitionConfig
import com.hammoudalouai.coolraybattle.launcher.GestureTargetAction
import com.hammoudalouai.coolraybattle.launcher.LauncherGestureRecognizer
import com.hammoudalouai.coolraybattle.launcher.LauncherGestureSlot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1BGestureTest {

    @Test
    fun `gesture mappings persist across store restart without resetting other preferences`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store1 = BattlePreferencesStore(context)

        store1.setActiveProfile("ORIGINAL")
        val updated = GestureConfigEngine.defaultMappings.toMutableMap().apply {
            this[LauncherGestureSlot.SWIPE_UP] = GestureTargetAction.OPEN_BATTLE_AI
            this[LauncherGestureSlot.SWIPE_DOWN] = GestureTargetAction.NONE
            this[LauncherGestureSlot.DOUBLE_TAP] = GestureTargetAction.TOGGLE_HOME_STATS
            this[LauncherGestureSlot.RIGHT_EDGE] = GestureTargetAction.OPEN_APP_DRAWER
        }
        store1.setGestureMappingsRaw(GestureConfigEngine.serialize(updated))

        // Fresh BattlePreferencesStore instance simulating app restart
        val store2 = BattlePreferencesStore(context)
        val restoredPrefs = store2.preferences.first()
        val restoredMappings = GestureConfigEngine.parse(restoredPrefs.gestureMappingsRaw)

        assertEquals(GestureTargetAction.OPEN_BATTLE_AI, restoredMappings[LauncherGestureSlot.SWIPE_UP])
        assertEquals(GestureTargetAction.NONE, restoredMappings[LauncherGestureSlot.SWIPE_DOWN])
        assertEquals(GestureTargetAction.TOGGLE_HOME_STATS, restoredMappings[LauncherGestureSlot.DOUBLE_TAP])
        assertEquals(GestureTargetAction.OPEN_APP_DRAWER, restoredMappings[LauncherGestureSlot.RIGHT_EDGE])
        assertEquals("ORIGINAL", restoredPrefs.activeProfileId)
    }

    @Test
    fun `vertical swipes only trigger from launcher safe zones and never from 3D vehicle area`() {
        val config = GestureRecognitionConfig(
            swipeThresholdPx = 120f,
            edgeZonePx = 60f,
            topSafeZonePx = 220f,
            bottomSafeZonePx = 240f
        )
        val mappings = GestureConfigEngine.defaultMappings

        // Touch starting inside 3D vehicle area (middle of 1220x2712 screen) must NEVER trigger SWIPE_UP or SWIPE_DOWN
        assertNull(
            LauncherGestureRecognizer.classifyDragGesture(
                startX = 610f, startY = 1350f, endX = 610f, endY = 900f,
                containerWidthPx = 1220f, containerHeightPx = 2712f,
                pointerCount = 1, cancelled = false, config = config, mappings = mappings
            )
        )
        assertNull(
            LauncherGestureRecognizer.classifyDragGesture(
                startX = 610f, startY = 1350f, endX = 610f, endY = 1800f,
                containerWidthPx = 1220f, containerHeightPx = 2712f,
                pointerCount = 1, cancelled = false, config = config, mappings = mappings
            )
        )

        // Touch starting in bottom launcher safe area swiping up triggers SWIPE_UP
        assertEquals(
            LauncherGestureSlot.SWIPE_UP,
            LauncherGestureRecognizer.classifyDragGesture(
                startX = 610f, startY = 2600f, endX = 610f, endY = 2350f,
                containerWidthPx = 1220f, containerHeightPx = 2712f,
                pointerCount = 1, cancelled = false, config = config, mappings = mappings
            )
        )

        // Touch starting in top launcher safe area swiping down triggers SWIPE_DOWN
        assertEquals(
            LauncherGestureSlot.SWIPE_DOWN,
            LauncherGestureRecognizer.classifyDragGesture(
                startX = 610f, startY = 120f, endX = 610f, endY = 360f,
                containerWidthPx = 1220f, containerHeightPx = 2712f,
                pointerCount = 1, cancelled = false, config = config, mappings = mappings
            )
        )
    }

    @Test
    fun `vehicle actuator interpolation uses realistic multi-second cubic ease-in-out`() {
        var progress = 0f
        // Simulate 60fps for 0.725s (half of DOOR_DURATION_SEC = 1.45s) -> should be ~0.5 linear
        repeat(44) {
            progress = VehicleRenderer.advanceLinearProgress(progress, 1f, 1f / 60f, VehicleRenderer.DOOR_DURATION_SEC)
        }
        assertTrue("Mid-animation progress should be around 0.5, was $progress", progress in 0.45f..0.56f)
        val easedMid = VehicleRenderer.easeInOutCubic(progress)
        assertTrue("Eased mid value should be near 0.5, was $easedMid", easedMid in 0.40f..0.60f)

        // Complete the rest of the 1.45s animation
        repeat(50) {
            progress = VehicleRenderer.advanceLinearProgress(progress, 1f, 1f / 60f, VehicleRenderer.DOOR_DURATION_SEC)
        }
        assertEquals(1f, progress, 0.001f)
        assertEquals(1f, VehicleRenderer.easeInOutCubic(progress), 0.001f)

        // Reverse from mid-way smoothly returns to exact 0f
        var reverseProgress = 0.5f
        repeat(60) {
            reverseProgress = VehicleRenderer.advanceLinearProgress(reverseProgress, 0f, 1f / 60f, VehicleRenderer.DOOR_DURATION_SEC)
        }
        assertEquals(0f, reverseProgress, 0.001f)
    }
}
