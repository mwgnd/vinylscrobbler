package dev.lsy.vinylscrobbler.data.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementTest {

    private val day = 24L * 60L * 60L * 1000L
    private val start = 1_700_000_000_000L

    @Test
    fun `trial is inactive until it has been started`() {
        assertFalse(Entitlement.trialActive(startMillis = 0L, now = start))
    }

    @Test
    fun `trial is active inside the window and expires at the boundary`() {
        assertTrue(Entitlement.trialActive(start, start))
        assertTrue(Entitlement.trialActive(start, start + 29 * day))
        assertFalse(Entitlement.trialActive(start, start + 30 * day))
        assertFalse(Entitlement.trialActive(start, start + 31 * day))
    }

    @Test
    fun `days left counts down and clamps at zero`() {
        assertEquals(30, Entitlement.daysLeft(start, start))
        assertEquals(29, Entitlement.daysLeft(start, start + day))
        assertEquals(1, Entitlement.daysLeft(start, start + 29 * day))
        assertEquals(0, Entitlement.daysLeft(start, start + 30 * day))
        assertEquals(0, Entitlement.daysLeft(start, start + 90 * day))
    }

    @Test
    fun `an unstarted trial reports the full length`() {
        assertEquals(Entitlement.TRIAL_DAYS, Entitlement.daysLeft(startMillis = 0L, now = start))
    }
}
