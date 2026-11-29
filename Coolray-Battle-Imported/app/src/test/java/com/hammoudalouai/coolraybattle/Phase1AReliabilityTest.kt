package com.hammoudalouai.coolraybattle

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hammoudalouai.coolraybattle.core.security.PinVerifyResult
import com.hammoudalouai.coolraybattle.core.security.SecurityPinManager
import com.hammoudalouai.coolraybattle.data.local.BattlePreferencesStore
import com.hammoudalouai.coolraybattle.data.local.CockpitPersonality
import com.hammoudalouai.coolraybattle.data.local.HomeLayoutStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1AReliabilityTest {

    @Test
    fun `personality and home layout persist without resetting unrelated preferences`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store1 = BattlePreferencesStore(context)

        store1.setActiveProfile("NIGHT")
        store1.setNavShortcuts("Oran Port", "Algiers Airport")
        store1.setHomeLayoutStyle(HomeLayoutStyle.SPLIT_COCKPIT)
        store1.setCockpitPersonality(CockpitPersonality.CINEMATIC)

        // Simulate app restart with a fresh BattlePreferencesStore instance
        val store2 = BattlePreferencesStore(context)
        val restored = store2.preferences.first()

        assertEquals(HomeLayoutStyle.SPLIT_COCKPIT, restored.homeLayoutStyle)
        assertEquals(CockpitPersonality.CINEMATIC, restored.cockpitPersonality)
        assertEquals("NIGHT", restored.activeProfileId)
        assertEquals("Oran Port", restored.homeNavAddress)
        assertEquals("Algiers Airport", restored.workNavAddress)
    }

    @Test
    fun `security pin setup validation verification lockout and clear work end to end`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = SecurityPinManager(context)
        manager.clearPin()

        assertFalse(manager.isPinConfigured())
        assertFalse(manager.setPin("123"))       // too short
        assertFalse(manager.setPin("123456789")) // too long
        assertFalse(manager.setPin("12ab"))      // non-numeric
        assertFalse(manager.isPinConfigured())

        assertTrue(manager.setPin("2026"))
        assertTrue(manager.isPinConfigured())
        assertEquals(PinVerifyResult.Verified, manager.verifyPin("2026", nowMs = 1_000_000L))

        // Failed attempts and lockout
        for (attempt in 1..4) {
            val res = manager.verifyPin("0000", nowMs = 1_000_000L + attempt)
            assertEquals(PinVerifyResult.Invalid(5 - attempt), res)
        }
        val fifthFail = manager.verifyPin("0000", nowMs = 1_000_005L)
        assertEquals(PinVerifyResult.Invalid(0), fifthFail)

        val locked = manager.verifyPin("2026", nowMs = 1_000_010L)
        assertTrue(locked is PinVerifyResult.LockedOut)

        // Clear resets configuration and lockout
        manager.clearPin()
        assertFalse(manager.isPinConfigured())
        assertEquals(PinVerifyResult.Verified, manager.verifyPin(""))
    }
}
