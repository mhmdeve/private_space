package com.loopguy.privatespace.virtualization

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualContainerContractTest {
    @Test
    fun guestAppAcceptsValidPackageIdentity() {
        val guest = GuestApp(
            guestId = "guest-001",
            packageName = "com.example.notes",
            label = "Notes"
        )

        assertTrue(guest.packageName == "com.example.notes")
    }

    @Test(expected = IllegalArgumentException::class)
    fun guestAppRejectsMalformedPackageIdentity() {
        GuestApp(
            guestId = "guest-001",
            packageName = "com..example",
            label = "Invalid"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun guestAppRejectsBlankGuestIdentity() {
        GuestApp(
            guestId = " ",
            packageName = "com.example.notes",
            label = "Notes"
        )
    }

    @Test
    fun runtimeOnlyReportsRunningAfterLaunchTransition() {
        assertTrue(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.LAUNCHING,
                GuestRuntimeState.RUNNING
            )
        )
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.READY,
                GuestRuntimeState.RUNNING
            )
        )
    }

    @Test
    fun runtimeCannotInstallBeforeInitialization() {
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.NOT_INITIALIZED,
                GuestRuntimeState.INSTALLING
            )
        )
        assertTrue(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.READY,
                GuestRuntimeState.INSTALLING
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun guestAppRejectsBlankLabel() {
        GuestApp(
            guestId = "guest-002",
            packageName = "com.example.notes",
            label = " "
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun guestAppRejectsPackageWithoutDomainSegment() {
        GuestApp(
            guestId = "guest-003",
            packageName = "notes",
            label = "Notes"
        )
    }

    @Test
    fun runtimeRejectsSkippingRequiredLifecycleStates() {
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.NOT_INITIALIZED,
                GuestRuntimeState.RUNNING
            )
        )
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.LAUNCHING,
                GuestRuntimeState.STOPPING
            )
        )
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.STOPPING,
                GuestRuntimeState.RUNNING
            )
        )
    }

    @Test
    fun unsupportedEngineCanOnlyReturnToNotInitialized() {
        assertTrue(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.UNSUPPORTED,
                GuestRuntimeState.NOT_INITIALIZED
            )
        )
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.UNSUPPORTED,
                GuestRuntimeState.READY
            )
        )
    }

    @Test
    fun runningGuestMustStopBeforeReturningToReady() {
        assertTrue(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.RUNNING,
                GuestRuntimeState.STOPPING
            )
        )
        assertFalse(
            GuestRuntimeStateTransitions.canTransition(
                GuestRuntimeState.RUNNING,
                GuestRuntimeState.READY
            )
        )
    }
}
