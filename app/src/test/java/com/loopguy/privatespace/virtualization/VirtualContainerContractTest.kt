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
