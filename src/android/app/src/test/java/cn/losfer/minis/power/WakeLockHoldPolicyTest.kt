package cn.losfer.minis.power

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [LOSFER-build48-wakelock] + [LOSFER-1.16-wakelock] Stall caps and edge cases. */
class WakeLockHoldPolicyTest {

    // 60 minutes of uptime: enough room to place a signal before the 45-minute cap.
    private val now = 60L * 60L * 1000L

    @Test
    fun `lock is not stalled before the 45 minute working cap`() {
        assertFalse(WakeLockHoldPolicy.isStalled(now, now - WakeLockHoldPolicy.NO_PROGRESS_CAP_MS + 1))
        assertFalse(WakeLockHoldPolicy.isStalled(now, now))
    }

    @Test
    fun `lock is stalled at and after the 45 minute working cap`() {
        assertTrue(WakeLockHoldPolicy.isStalled(now, now - WakeLockHoldPolicy.NO_PROGRESS_CAP_MS))
        assertTrue(WakeLockHoldPolicy.isStalled(now, now - WakeLockHoldPolicy.NO_PROGRESS_CAP_MS - 1))
    }

    @Test
    fun `idle state uses the two minute grace instead`() {
        assertEquals(2L * 60L * 1000L, WakeLockHoldPolicy.IDLE_GRACE_MS)
        assertFalse(WakeLockHoldPolicy.isStalled(now, now - WakeLockHoldPolicy.IDLE_GRACE_MS + 1, working = false))
        assertTrue(WakeLockHoldPolicy.isStalled(now, now - WakeLockHoldPolicy.IDLE_GRACE_MS, working = false))
    }

    @Test
    fun `a short idle is fine while working but stalled when idle`() {
        val last = now - 5L * 60L * 1000L
        assertFalse(WakeLockHoldPolicy.isStalled(now, last, working = true))
        assertTrue(WakeLockHoldPolicy.isStalled(now, last, working = false))
    }

    @Test
    fun `an uninitialised anchor is never treated as stalled`() {
        assertFalse(WakeLockHoldPolicy.isStalled(now, 0L))
        assertFalse(WakeLockHoldPolicy.isStalled(now, -1L))
        assertFalse(WakeLockHoldPolicy.isStalled(now, 0L, working = false))
    }

    @Test
    fun `clock going backwards does not mark the lock stalled`() {
        assertFalse(WakeLockHoldPolicy.isStalled(now, now + 5_000L))
        assertFalse(WakeLockHoldPolicy.isStalled(now, now + 5_000L, working = false))
    }

    @Test
    fun `presence alone does not justify holding the lock`() {
        assertFalse(WakeLockHoldPolicy.shouldHold(false, false))
        assertTrue(WakeLockHoldPolicy.shouldHold(true, false))
        assertTrue(WakeLockHoldPolicy.shouldHold(false, true))
    }

    @Test
    fun `hard timeout and tick cadence match upstream 1_16`() {
        assertEquals(4L * 60L * 60L * 1000L, WakeLockHoldPolicy.HARD_TIMEOUT_MS)
        assertEquals(30L * 1000L, WakeLockHoldPolicy.TICK_MS)
    }
}
