package com.loopguy.privatespace

internal object PinLockPolicy {
    const val PIN_LENGTH = 6
    const val MAX_ATTEMPTS = 5
    const val BASE_LOCKOUT_MS = 30_000L
    const val MAX_LOCKOUT_MS = 15 * 60_000L

    fun lockoutDurationMs(failedAttempts: Int): Long {
        if (failedAttempts < MAX_ATTEMPTS) return 0L
        val exponent = (failedAttempts - MAX_ATTEMPTS).coerceAtMost(5)
        val multiplier = 1L shl exponent
        return (BASE_LOCKOUT_MS * multiplier).coerceAtMost(MAX_LOCKOUT_MS)
    }

    fun lockoutRemainingMs(
        storedDeadlineElapsedMs: Long,
        storedDurationMs: Long,
        storedBootCount: Int,
        currentElapsedMs: Long,
        currentBootCount: Int
    ): Long {
        if (storedDurationMs <= 0L) return 0L
        return if (storedBootCount == currentBootCount) {
            (storedDeadlineElapsedMs - currentElapsedMs).coerceAtLeast(0L)
        } else {
            // Monotonic elapsed time resets at reboot. Conservatively restart the
            // active lockout rather than allowing a wall-clock change to bypass it.
            storedDurationMs
        }
    }

    fun isValidPin(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }
}
