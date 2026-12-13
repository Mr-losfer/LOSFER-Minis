package cn.losfer.minis.power

/**
 * [LOSFER-build48-wakelock] + [LOSFER-1.16-wakelock] Pure decision rules for
 * the inference wake lock.
 *
 * The foreground service used to acquire a `PARTIAL_WAKE_LOCK` with no timeout
 * and only released it in `onDestroy`. When a chat got stuck (or the user
 * simply never came back), the CPU stayed awake for hours and drained the
 * battery overnight. Upstream capped the hold at 45 minutes without progress
 * in `0-beta-build48`, then refined it in the stable `1.16` release with a
 * short idle window: with nothing actually running, the lock is let go after
 * two minutes. This object mirrors that final rule.
 *
 * Kept free of Android dependencies so the edge cases can be unit tested on
 * the JVM. `nowElapsedMs` values come from `SystemClock.elapsedRealtime()`
 * (monotonic), never from wall-clock time.
 */
object WakeLockHoldPolicy {

    /** Maximum time a *working* run may go without a real progress signal. */
    const val NO_PROGRESS_CAP_MS: Long = 45L * 60L * 1000L

    /** Backwards-compatible alias used by the earlier 1.29 implementation. */
    const val MAX_HOLD_MS: Long = NO_PROGRESS_CAP_MS

    /**
     * [LOSFER-1.16-wakelock] With nothing running (a chat left open, a chat
     * waiting on a scheduled task, a completion capsule) the window shrinks
     * to two minutes. Measured upstream on a Pixel 4a: a finished chat left
     * open behind the lock screen kept the CPU awake for 49m32s.
     */
    const val IDLE_GRACE_MS: Long = 2L * 60L * 1000L

    /** [LOSFER-1.16-wakelock] The cap is checked every 30 s, not every minute. */
    const val TICK_MS: Long = 30L * 1000L

    /**
     * Platform-level hard timeout on the non-reference-counted lock. A
     * second `acquire(timeout)` restarts this deadline, so a genuinely long
     * run is never cut off by the wall clock while progress keeps arriving.
     */
    const val HARD_TIMEOUT_MS: Long = 4L * 60L * 60L * 1000L

    /** Window that applies to the current state. */
    fun windowMs(working: Boolean): Long = if (working) NO_PROGRESS_CAP_MS else IDLE_GRACE_MS

    /**
     * True when the lock has been held (or since the last progress signal)
     * for at least the applicable window. A zero/negative anchor means
     * "never held", deliberately not considered stalled.
     */
    fun isStalled(
        nowElapsedMs: Long,
        lastProgressElapsedMs: Long,
        working: Boolean = true,
    ): Boolean {
        if (lastProgressElapsedMs <= 0L) return false
        val idleMs = nowElapsedMs - lastProgressElapsedMs
        if (idleMs < 0L) return false // clock went backwards
        return idleMs >= windowMs(working)
    }

    /**
     * Whether a progress signal justifies (re)acquiring the lock. Presence
     * alone — the user reading a chat with no work in flight — is not work.
     */
    fun shouldHold(hasActiveSessions: Boolean, hasScheduledWork: Boolean): Boolean =
        hasActiveSessions || hasScheduledWork
}
