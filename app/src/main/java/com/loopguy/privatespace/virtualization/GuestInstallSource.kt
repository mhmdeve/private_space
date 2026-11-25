package com.loopguy.privatespace.virtualization

import android.net.Uri

/**
 * User-selected APK content. URIs must come from SAF or another explicit user selection;
 * the engine must not scan arbitrary storage or download executable packages itself.
 */
sealed interface GuestInstallSource {
    data class SingleApk(val apkUri: Uri) : GuestInstallSource

    data class SplitApkSet(
        val baseApkUri: Uri,
        val splitApkUris: List<Uri>
    ) : GuestInstallSource {
        init {
            require(splitApkUris.isNotEmpty()) {
                "A split APK set must contain at least one configuration split"
            }
            require(splitApkUris.distinct().size == splitApkUris.size) {
                "A split APK set cannot contain duplicate URIs"
            }
            require(baseApkUri !in splitApkUris) {
                "The base APK must not also appear as a split"
            }
        }
    }
}
