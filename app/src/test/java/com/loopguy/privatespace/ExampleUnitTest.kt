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
