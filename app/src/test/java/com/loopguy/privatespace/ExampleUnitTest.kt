package com.loopguy.privatespace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockPolicyTest {
    @Test
    fun acceptsExactlySixAsciiDigits() {
        assertTrue(PinLockPolicy.isValidPin("012345"))
        assertFalse(PinLockPolicy.isValidPin("12345"))
        assertFalse(PinLockPolicy.isValidPin("1234567"))
        assertFalse(PinLockPolicy.isValidPin("12ab56"))
        assertFalse(PinLockPolicy.isValidPin("۱۲۳۴۵۶"))
    }

    @Test
    fun lockoutStartsAtFifthFailure() {
        assertEquals(0L, PinLockPolicy.lockoutDurationMs(4))
        assertEquals(30_000L, PinLockPolicy.lockoutDurationMs(5))
    }

    @Test
    fun lockoutBackoffIsCapped() {
        assertEquals(60_000L, PinLockPolicy.lockoutDurationMs(6))
        assertEquals(PinLockPolicy.MAX_LOCKOUT_MS, PinLockPolicy.lockoutDurationMs(20))
    }

    @Test
    fun monotonicLockoutExpiresOnlyAfterElapsedDeadlineOnSameBoot() {
        assertEquals(12_000L, PinLockPolicy.lockoutRemainingMs(42_000L, 30_000L, 8, 30_000L, 8))
        assertEquals(0L, PinLockPolicy.lockoutRemainingMs(42_000L, 30_000L, 8, 43_000L, 8))
    }

    @Test
    fun activeLockoutRestartsAfterReboot() {
        assertEquals(30_000L, PinLockPolicy.lockoutRemainingMs(42_000L, 30_000L, 8, 2_000L, 9))
    }
}
