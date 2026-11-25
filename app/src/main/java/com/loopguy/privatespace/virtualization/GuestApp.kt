package com.loopguy.privatespace.virtualization

/**
 * Metadata for an application installed by the virtual runtime.
 *
 * [guestId] is an engine-owned identity. It is deliberately not an Android UserHandle,
 * UID, or package name.
 */
data class GuestApp(
    val guestId: String,
    val packageName: String,
    val label: String,
    val versionName: String? = null
) {
    init {
        require(guestId.isNotBlank()) { "Guest ID must not be blank" }
        require(PACKAGE_NAME_PATTERN.matches(packageName)) {
            "Package name is not a valid Android-style application ID"
        }
        require(label.isNotBlank()) { "Guest label must not be blank" }
    }

    companion object {
        private val PACKAGE_NAME_PATTERN =
            Regex("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")
    }
}
