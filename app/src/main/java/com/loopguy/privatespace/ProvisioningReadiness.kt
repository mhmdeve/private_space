package com.loopguy.privatespace

/** Pure decision model for managed-profile provisioning preflight. */
internal enum class ProvisioningState {
    READY,
    UNSUPPORTED_DEVICE,
    PROVISIONING_BLOCKED,
    SYSTEM_FLOW_UNAVAILABLE
}

internal object ProvisioningReadiness {
    fun evaluate(
        managedUsersSupported: Boolean,
        provisioningAllowed: Boolean,
        systemFlowAvailable: Boolean
    ): ProvisioningState = when {
        !managedUsersSupported -> ProvisioningState.UNSUPPORTED_DEVICE
        !systemFlowAvailable -> ProvisioningState.SYSTEM_FLOW_UNAVAILABLE
        !provisioningAllowed -> ProvisioningState.PROVISIONING_BLOCKED
        else -> ProvisioningState.READY
    }
}
