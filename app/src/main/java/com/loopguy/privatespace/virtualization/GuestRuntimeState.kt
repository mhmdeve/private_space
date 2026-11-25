package com.loopguy.privatespace.virtualization

enum class GuestRuntimeState {
    NOT_INITIALIZED,
    INITIALIZING,
    READY,
    INSTALLING,
    LAUNCHING,
    RUNNING,
    STOPPING,
    ERROR,
    UNSUPPORTED
}

/**
 * Pure transition policy so UI state cannot accidentally claim a guest is running
 * before the engine reports a successful launch.
 */
object GuestRuntimeStateTransitions {
    private val allowed = mapOf(
        GuestRuntimeState.NOT_INITIALIZED to setOf(
            GuestRuntimeState.INITIALIZING,
            GuestRuntimeState.UNSUPPORTED
        ),
        GuestRuntimeState.INITIALIZING to setOf(
            GuestRuntimeState.READY,
            GuestRuntimeState.ERROR,
            GuestRuntimeState.UNSUPPORTED
        ),
        GuestRuntimeState.READY to setOf(
            GuestRuntimeState.INSTALLING,
            GuestRuntimeState.LAUNCHING,
            GuestRuntimeState.NOT_INITIALIZED,
            GuestRuntimeState.ERROR
        ),
        GuestRuntimeState.INSTALLING to setOf(
            GuestRuntimeState.READY,
            GuestRuntimeState.ERROR
        ),
        GuestRuntimeState.LAUNCHING to setOf(
            GuestRuntimeState.RUNNING,
            GuestRuntimeState.READY,
            GuestRuntimeState.ERROR
        ),
        GuestRuntimeState.RUNNING to setOf(
            GuestRuntimeState.STOPPING,
            GuestRuntimeState.ERROR
        ),
        GuestRuntimeState.STOPPING to setOf(
            GuestRuntimeState.READY,
            GuestRuntimeState.ERROR
        ),
        GuestRuntimeState.ERROR to setOf(
            GuestRuntimeState.INITIALIZING,
            GuestRuntimeState.NOT_INITIALIZED
        ),
        GuestRuntimeState.UNSUPPORTED to setOf(
            GuestRuntimeState.NOT_INITIALIZED
        )
    )

    fun canTransition(
        current: GuestRuntimeState,
        next: GuestRuntimeState
    ): Boolean = next in allowed[current].orEmpty()
}
