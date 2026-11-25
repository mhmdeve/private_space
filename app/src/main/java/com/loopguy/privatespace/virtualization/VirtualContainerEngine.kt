package com.loopguy.privatespace.virtualization

import android.app.Activity

/**
 * Boundary between Private Space UI/domain code and a concrete virtual-app runtime.
 *
 * Implementations must document their actual isolation guarantees. A virtual runtime
 * must never be represented as an Android OS profile or independent Linux sandbox.
 */
interface VirtualContainerEngine {
    suspend fun initialize(): EngineResult<Unit>

    suspend fun installedApps(): EngineResult<List<GuestApp>>

    suspend fun install(source: GuestInstallSource): EngineResult<GuestApp>

    fun launch(activity: Activity, guestId: String): EngineResult<Unit>

    suspend fun stop(guestId: String): EngineResult<Unit>

    suspend fun uninstall(guestId: String): EngineResult<Unit>
}

sealed interface EngineResult<out T> {
    data class Success<T>(val value: T) : EngineResult<T>

    data class Failure(
        val code: String,
        val userMessage: String
    ) : EngineResult<Nothing>

    data class Unsupported(
        val reason: String
    ) : EngineResult<Nothing>
}

/**
 * Used until a reviewed runtime is integrated. It fails closed and never falls back
 * to pretending that a managed-profile app is a virtual guest.
 */
class UnavailableVirtualContainerEngine(
    private val reason: String = "No virtual runtime has been integrated yet."
) : VirtualContainerEngine {
    override suspend fun initialize() = EngineResult.Unsupported(reason)

    override suspend fun installedApps() = EngineResult.Unsupported(reason)

    override suspend fun install(source: GuestInstallSource) = EngineResult.Unsupported(reason)

    override fun launch(activity: Activity, guestId: String) =
        EngineResult.Unsupported(reason)

    override suspend fun stop(guestId: String) = EngineResult.Unsupported(reason)

    override suspend fun uninstall(guestId: String) = EngineResult.Unsupported(reason)
}
