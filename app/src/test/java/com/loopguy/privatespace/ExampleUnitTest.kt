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
