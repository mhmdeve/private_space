package com.loopguy.privatespace

internal enum class ManagedProfileState {
    NOT_PROVISIONED,
    ACTIVE,
    PAUSED,
    PROFILE_UNAVAILABLE,
    STATUS_UNKNOWN
}

/** Pure state mapping to keep profile lifecycle decisions unit-testable. */
internal object ManagedProfileStateResolver {
    fun resolve(
        profileFound: Boolean,
        privateSpaceAppInstalled: Boolean,
        quietModeEnabled: Boolean,
        lookupFailed: Boolean = false
    ): ManagedProfileState = when {
        lookupFailed -> ManagedProfileState.STATUS_UNKNOWN
        !profileFound -> ManagedProfileState.NOT_PROVISIONED
        quietModeEnabled -> ManagedProfileState.PAUSED
        !privateSpaceAppInstalled -> ManagedProfileState.PROFILE_UNAVAILABLE
        else -> ManagedProfileState.ACTIVE
    }
}
