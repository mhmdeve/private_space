package com.loopguy.privatespace

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.io.File

internal data class PersonalAppEntry(
    val packageName: String,
    val label: String,
    val icon: Bitmap?,
    val hasSplitApks: Boolean
)

internal class PersonalAppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val contentResolver = appContext.contentResolver

    fun getLaunchablePersonalApps(): List<PersonalAppEntry> = runCatching {
        packageManager.getInstalledApplications(0)
            .asSequence()
            .filter { it.packageName != appContext.packageName }
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
            .map { info ->
                val label = runCatching { info.loadLabel(packageManager).toString() }
                    .getOrDefault(info.packageName)
                val icon = runCatching {
                    val drawable = info.loadIcon(packageManager)
                    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
                    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
                    val scale = minOf(1f, 160f / maxOf(width, height))
                    val bitmap = Bitmap.createBitmap(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    drawable.setBounds(0, 0, bitmap.width, bitmap.height)
                    drawable.draw(Canvas(bitmap))
                    bitmap
                }.getOrNull()
                PersonalAppEntry(
                    packageName = info.packageName,
                    label = label,
                    icon = icon,
                    hasSplitApks = !info.splitSourceDirs.isNullOrEmpty()
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }.getOrDefault(emptyList())

    /**
     * Copies only a single-file APK to shared Downloads. Split APKs are rejected
     * rather than exporting an incomplete package that Android cannot install.
     */
    fun exportApk(entry: PersonalAppEntry): Uri {
        require(!entry.hasSplitApks) {
            "This app uses split APKs. Import it from the managed profile's Play Store instead."
        }
        val appInfo = packageManager.getApplicationInfo(entry.packageName, 0)
        val source = File(appInfo.sourceDir)
        require(source.isFile && source.canRead()) { "Android did not allow reading this app's APK." }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "${entry.packageName}.apk")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/PrivateSpace"
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create an APK file in Downloads.")

        try {
            contentResolver.openOutputStream(uri, "w")?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IllegalStateException("Could not write the exported APK.")
            val ready = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            contentResolver.update(uri, ready, null, null)
            return uri
        } catch (error: Exception) {
            contentResolver.delete(uri, null, null)
            throw error
        }
    }
}
