package com.hammoudalouai.coolraybattle

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hammoudalouai.coolraybattle.core.ai.BattleAiActionIntent
import com.hammoudalouai.coolraybattle.core.ai.OfflineLocalCommandEngine
import com.hammoudalouai.coolraybattle.core.automations.AutomationsEngine
import com.hammoudalouai.coolraybattle.data.local.BattleDatabase
import com.hammoudalouai.coolraybattle.data.local.BattleLocalRepository
import com.hammoudalouai.coolraybattle.data.local.BattlePreferencesStore
import com.hammoudalouai.coolraybattle.data.local.DriveCockpitLayout
import com.hammoudalouai.coolraybattle.data.local.MaintenanceReminderEntity
import com.hammoudalouai.coolraybattle.data.local.ShowroomLighting
import com.hammoudalouai.coolraybattle.data.local.TripRecordEntity
import com.hammoudalouai.coolraybattle.data.local.WheelFinishPreset
import com.hammoudalouai.coolraybattle.garage3d.GeelyCoolrayMaterialClassifier
import com.hammoudalouai.coolraybattle.garage3d.GeelyMaterialPreset
import com.hammoudalouai.coolraybattle.garage3d.VehicleRenderer
import com.hammoudalouai.coolraybattle.ui.theme.BattleAccentPreset
import com.hammoudalouai.coolraybattle.vehicle.obd.Elm327Protocol
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TransformationV3Test {

    @Test
    fun `design system 2_0 themes support 5 distinct presets and legacy migration aliases`() {
        assertEquals(5, BattleAccentPreset.entries.size)
        assertEquals(BattleAccentPreset.BATTLE, BattleAccentPreset.fromId("BATTLE"))
        assertEquals(BattleAccentPreset.TOURING, BattleAccentPreset.fromId("NIGHT"))
        assertEquals(BattleAccentPreset.OBSIDIAN, BattleAccentPreset.fromId("PURE"))
        assertEquals(BattleAccentPreset.OEM, BattleAccentPreset.fromId("ORIGINAL"))
        assertEquals(BattleAccentPreset.SPORT, BattleAccentPreset.fromId("SPORT"))
        assertEquals(BattleAccentPreset.TOURING, BattleAccentPreset.fromId("TOURING"))

        assertEquals(4, ShowroomLighting.entries.size)
        assertEquals(ShowroomLighting.OBSIDIAN, ShowroomLighting.fromName("OBSIDIAN_STUDIO"))
        assertEquals(ShowroomLighting.TOURING, ShowroomLighting.fromName("NIGHT_GARAGE"))
        assertEquals(ShowroomLighting.DAYLIGHT_STUDIO, ShowroomLighting.fromName("DAYLIGHT_STUDIO"))
    }

    @Test
    fun `cockpit 2_0 layouts wheel finishes drawer pins widgets and owner metadata persist across store restart`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store1 = BattlePreferencesStore(context)

        store1.setDriveCockpitLayout(DriveCockpitLayout.TOURING)
        store1.setWheelFinishId(WheelFinishPreset.BRONZE_TRACK.id)
        store1.setDrawerColumns(4)
        store1.setPinnedAppPackages(listOf("com.google.android.apps.maps", "com.spotify.music"))
        store1.setHomeWidgetOrder(listOf("MEDIA", "CLOCK", "NAV", "APPS", "TELEMETRY", "CONTROLS"))
        store1.setHapticsEnabled(false)
        store1.setReducedMotion(true)
        store1.saveOwnerVehicleMetadata(
            name = "My 2026 Coolray Battle",
            vin = "L6T79Z2E7PN000123",
            plate = "00123-126-16",
            odometerKm = 4250,
            notes = "First 5000km inspection booked"
        )

        val store2 = BattlePreferencesStore(context)
        val restored = store2.preferences.first()
        assertEquals(DriveCockpitLayout.TOURING, restored.driveCockpitLayout)
        assertEquals(WheelFinishPreset.BRONZE_TRACK.id, restored.wheelFinishId)
        assertEquals(4, restored.drawerColumns)
        assertEquals(listOf("com.google.android.apps.maps", "com.spotify.music"), restored.pinnedAppPackages)
        assertEquals(listOf("MEDIA", "CLOCK", "NAV", "APPS", "TELEMETRY", "CONTROLS"), restored.homeWidgetOrder)
        assertFalse(restored.hapticsEnabled)
        assertTrue(restored.reducedMotion)
        assertEquals("My 2026 Coolray Battle", restored.ownerVehicleName)
        assertEquals("L6T79Z2E7PN000123", restored.ownerVehicleVin)
        assertEquals("00123-126-16", restored.ownerVehiclePlate)
        assertEquals(4250, restored.ownerVehicleOdometerKm)
    }

    @Test
    fun `room v4 trips reminders and v2 json backup round-trip non-destructively`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BattleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = BattleLocalRepository(db)

            // Demo trips must be rejected cleanly
            val demoTripRes = repo.addVerifiedTripRecord(
                TripRecordEntity(label = "Demo Fake", startTimeMs = 1000L, endTimeMs = 2000L, distanceKm = 12f, avgSpeedKmh = 40f, maxSpeedKmh = 60f, sourceDomain = "DEMO"),
                fromDemoMode = true
            )
            assertTrue(demoTripRes.isFailure)

            val realTripRes = repo.addVerifiedTripRecord(
                TripRecordEntity(label = "Setif Highway", startTimeMs = 10_000L, endTimeMs = 610_000L, distanceKm = 14.5f, avgSpeedKmh = 87f, maxSpeedKmh = 112f, sourceDomain = "HOST_GPS"),
                fromDemoMode = false
            )
            assertTrue(realTripRes.isSuccess)

            repo.upsertMaintenanceReminder(
                MaintenanceReminderEntity(title = "10,000km Oil & Filter", category = "Oil Change", dueOdometerKm = 10_000)
            )

            val json = BattleLocalRepository.formatExportJson(
                activeProfileId = "OBSIDIAN",
                renderMode = "EXTERNAL_GLB",
                lodTier = "HOME_LOD",
                records = emptyList(),
                reminders = db.maintenanceReminderDao().observeAll().first(),
                trips = db.tripRecordDao().observeAll().first(),
                rules = AutomationsEngine.defaultPresetRules()
            )
            val parsed = BattleLocalRepository.parseBackupV2Json(json)
            assertNotNull(parsed)
            assertEquals(2, parsed!!.backupVersion)
            assertEquals(1, parsed.trips.size)
            assertEquals("Setif Highway", parsed.trips.first().label)
            assertEquals(1, parsed.reminders.size)
            assertTrue(parsed.rules.any { it.id == "preset_study_mode" })

            val importRes = repo.importBackupV2Json(json)
            assertTrue(importRes.isSuccess)
            assertEquals(2, db.tripRecordDao().observeAll().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `two-stage sunroof tilt and slide uses independent realistic timing and reverses smoothly`() {
        var progress = 0f
        // Tilt target (0.25) completes around ~1.25s (75 frames at 60fps)
        repeat(40) {
            progress = VehicleRenderer.advanceSunroofProgress(progress, 0.25f, 1f / 60f)
        }
        assertTrue("Tilt mid progress should be between 0.05 and 0.24, was $progress", progress in 0.05f..0.24f)
        repeat(40) {
            progress = VehicleRenderer.advanceSunroofProgress(progress, 0.25f, 1f / 60f)
        }
        assertEquals(0.25f, progress, 0.002f)

        // Slide target (1.0) takes additional ~2.20s across [0.25..1.0]
        repeat(70) {
            progress = VehicleRenderer.advanceSunroofProgress(progress, 1.0f, 1f / 60f)
        }
        assertTrue("Slide mid progress should exceed tilt split 0.25f and be below 1f, was $progress", progress in 0.40f..0.88f)
        repeat(70) {
            progress = VehicleRenderer.advanceSunroofProgress(progress, 1.0f, 1f / 60f)
        }
        assertEquals(1.0f, progress, 0.002f)

        // Closing reverses cleanly back to 0.0f
        repeat(240) {
            progress = VehicleRenderer.advanceSunroofProgress(progress, 0.0f, 1f / 60f)
        }
        assertEquals(0.0f, progress, 0.001f)
    }

    @Test
    fun `coolray material classifier distinguishes caliper rear glass and door body`() {
        assertEquals(
            GeelyMaterialPreset.CALIPER,
            GeelyCoolrayMaterialClassifier.classify("Coolray__Wheel_hub", primitiveIndex = 0)
        )
        assertEquals(
            GeelyMaterialPreset.GLASS,
            GeelyCoolrayMaterialClassifier.classify("Coolray_Trunk_parts", primitiveIndex = 4)
        )
        assertEquals(
            GeelyMaterialPreset.WHEEL,
            GeelyCoolrayMaterialClassifier.classify("Coolray__Wheel_hub", primitiveIndex = 2)
        )
    }

    @Test
    fun `elm327 protocol decodes mode 07 pending dtcs alongside mode 03`() {
        val pending = Elm327Protocol.decodePendingDtcs("47 02 99 03 00")
        assertEquals(listOf("P0299", "P0300"), pending)
    }

    @Test
    fun `automations engine validates condition expressions and includes study focus preset`() {
        assertTrue(AutomationsEngine.defaultPresetRules().any { it.id == "preset_study_mode" })
        assertTrue(AutomationsEngine.isValidConditionExpr("PARKED AND ONLINE"))
        assertFalse(AutomationsEngine.isValidConditionExpr("INVALID_TOKEN"))
    }

    @Test
    fun `offline local command engine routes new v2 screens and themes`() {
        val touring = OfflineLocalCommandEngine.detectActionIntent("switch to touring theme")
        assertEquals(BattleAiActionIntent.SwitchProfile("TOURING"), touring)

        val cockpit = OfflineLocalCommandEngine.detectActionIntent("open cockpit")
        assertTrue(cockpit is BattleAiActionIntent.NavigateRoute && cockpit.route == "drive")
    }
}
