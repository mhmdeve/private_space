package com.loopguy.privatespace

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Process
import android.os.UserManager

/**
 * Inspects profiles visible to this user. The app identifies its own DPC copy
 * in a secondary profile; it never enumerates or reads other apps' private data.
 */
internal data class ManagedAppEntry(
    val packageName: String,
    val label: String,
    val componentName: ComponentName,
    val icon: Bitmap?
)

private fun LauncherActivityInfo.toManagedAppEntry(): ManagedAppEntry {
    val appLabel = label?.toString()
        ?.takeIf(String::isNotBlank)
        ?: applicationInfo.packageName

    val appIcon = runCatching {
        val drawable = getBadgedIcon(0)
        val sourceWidth = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val sourceHeight = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val scale = minOf(1f, 192f / maxOf(sourceWidth, sourceHeight))
        val width = (sourceWidth * scale).toInt().coerceAtLeast(1)
        val height = (sourceHeight * scale).toInt().coerceAtLeast(1)
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            drawable.setBounds(0, 0, width, height)
            drawable.draw(Canvas(bitmap))
        }
    }.getOrNull()

    return ManagedAppEntry(
        packageName = applicationInfo.packageName,
        label = appLabel,
        componentName = componentName,
        icon = appIcon
    )
}

internal class ManagedProfileRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps =
        appContext.getSystemService(LauncherApps::class.java)
    private val userManager =
        appContext.getSystemService(UserManager::class.java)

    private fun findPrivateProfile() =
        launcherApps.profiles.firstOrNull { profile ->
            profile != Process.myUserHandle() && runCatching {
                launcherApps.getApplicationInfo(appContext.packageName, 0, profile)
            }.isSuccess
        }

    fun getLaunchableApps(): List<ManagedAppEntry> {
        return try {
            val profile = findPrivateProfile() ?: return emptyList()
            if (userManager.isQuietModeEnabled(profile)) return emptyList()

            launcherApps.getActivityList(null, profile)
                .filter { it.applicationInfo.packageName != appContext.packageName }
                .map(LauncherActivityInfo::toManagedAppEntry)
                .distinctBy(ManagedAppEntry::packageName)
                .sortedBy(ManagedAppEntry::label)
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: RuntimeException) {
            emptyList()
        }
    }

    fun launchApp(app: ManagedAppEntry) {
        val profile = findPrivateProfile()
            ?: throw IllegalStateException("Private profile is not available")
        if (userManager.isQuietModeEnabled(profile)) {
            throw IllegalStateException("Private profile is paused")
        }
        launcherApps.startMainActivity(app.componentName, profile, null, null)
    }

    /** Launches this app's helper activity inside the managed profile. */
    fun openPrivateSpaceManager(): Boolean {
        val profile = findPrivateProfile() ?: return false
        if (userManager.isQuietModeEnabled(profile)) return false
        val managerActivity = launcherApps
            .getActivityList(appContext.packageName, profile)
            .firstOrNull() ?: return false
        launcherApps.startMainActivity(managerActivity.componentName, profile, null, null)
        return true
    }

    /**
     * Opens the Play Store activity that belongs to the managed profile.
     * Installation remains an explicit action performed by the user in Play Store.
     */
    fun openManagedPlayStore(): Boolean {
        val profile = findPrivateProfile() ?: return false
        if (userManager.isQuietModeEnabled(profile)) return false

        val storeActivity = launcherApps
            .getActivityList("com.android.vending", profile)
            .firstOrNull() ?: return false

        launcherApps.startMainActivity(storeActivity.componentName, profile, null, null)
        return true
    }

    fun getState(): ManagedProfileState {
        return try {
            val currentUser = Process.myUserHandle()
            val hasAssociatedProfile = launcherApps.profiles.any { it != currentUser }
            val profile = findPrivateProfile()
                ?: return if (hasAssociatedProfile) {
                    ManagedProfileState.PROFILE_UNAVAILABLE
                } else {
                    ManagedProfileState.NOT_PROVISIONED
                }

            val quietMode = userManager.isQuietModeEnabled(profile)
            val appInfo = try {
                launcherApps.getApplicationInfo(appContext.packageName, 0, profile)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
            ManagedProfileStateResolver.resolve(
                profileFound = true,
                privateSpaceAppInstalled = appInfo != null,
                quietModeEnabled = quietMode
            )
        } catch (_: SecurityException) {
            ManagedProfileStateResolver.resolve(
                profileFound = true,
                privateSpaceAppInstalled = false,
                quietModeEnabled = false,
                lookupFailed = true
            )
        } catch (_: RuntimeException) {
            ManagedProfileStateResolver.resolve(
                profileFound = false,
                privateSpaceAppInstalled = false,
                quietModeEnabled = false,
                lookupFailed = true
            )
        }
    }
}
