package com.loopguy.privatespace

import org.junit.Assert.assertEquals
import org.junit.Test

class ProvisioningReadinessTest {
    @Test
    fun unsupportedDeviceTakesPriority() {
        assertEquals(ProvisioningState.UNSUPPORTED_DEVICE,
            ProvisioningReadiness.evaluate(false, true, true))
    }

    @Test
    fun missingSystemFlowIsReported() {
        assertEquals(ProvisioningState.SYSTEM_FLOW_UNAVAILABLE,
            ProvisioningReadiness.evaluate(true, true, false))
    }

    @Test
    fun blockedProvisioningIsReported() {
        assertEquals(ProvisioningState.PROVISIONING_BLOCKED,
            ProvisioningReadiness.evaluate(true, false, true))
    }

    @Test
    fun eligibleDeviceIsReady() {
        assertEquals(ProvisioningState.READY,
            ProvisioningReadiness.evaluate(true, true, true))
    }
}

class ManagedProfileStateResolverTest {
    @Test
    fun noSecondaryProfileMeansNotProvisioned() {
        assertEquals(
            ManagedProfileState.NOT_PROVISIONED,
            ManagedProfileStateResolver.resolve(false, false, false)
        )
    }

    @Test
    fun installedDpcInAvailableProfileMeansActive() {
        assertEquals(
            ManagedProfileState.ACTIVE,
            ManagedProfileStateResolver.resolve(true, true, false)
        )
    }

    @Test
    fun quietModeMeansPaused() {
        assertEquals(
            ManagedProfileState.PAUSED,
            ManagedProfileStateResolver.resolve(true, true, true)
        )
    }

    @Test
    fun profileWithoutDpcIsUnavailable() {
        assertEquals(
            ManagedProfileState.PROFILE_UNAVAILABLE,
            ManagedProfileStateResolver.resolve(true, false, false)
        )
    }

    @Test
    fun securityOrPlatformFailureIsUnknown() {
        assertEquals(
            ManagedProfileState.STATUS_UNKNOWN,
            ManagedProfileStateResolver.resolve(true, false, false, lookupFailed = true)
        )
    }
}

class PinLockPolicyTest {
    @Test
    fun acceptsExactlySixDigits() {
        assertEquals(true, PinLockPolicy.isValidPin("012345"))
        assertEquals(false, PinLockPolicy.isValidPin("12345"))
        assertEquals(false, PinLockPolicy.isValidPin("1234567"))
        assertEquals(false, PinLockPolicy.isValidPin("12ab56"))
        assertEquals(false, PinLockPolicy.isValidPin("۱۲۳۴۵۶"))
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
        assertEquals(
            12_000L,
            PinLockPolicy.lockoutRemainingMs(
                storedDeadlineElapsedMs = 42_000L,
                storedDurationMs = 30_000L,
                storedBootCount = 8,
                currentElapsedMs = 30_000L,
                currentBootCount = 8
            )
        )
        assertEquals(
            0L,
            PinLockPolicy.lockoutRemainingMs(42_000L, 30_000L, 8, 43_000L, 8)
        )
    }

    @Test
    fun activeLockoutRestartsAfterReboot() {
        assertEquals(
            30_000L,
            PinLockPolicy.lockoutRemainingMs(
                storedDeadlineElapsedMs = 42_000L,
                storedDurationMs = 30_000L,
                storedBootCount = 8,
                currentElapsedMs = 2_000L,
                currentBootCount = 9
            )
        )
    }
}
