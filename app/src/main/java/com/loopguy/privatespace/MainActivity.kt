package com.loopguy.privatespace

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.drawable.toBitmap
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.GmsCore
import java.util.concurrent.Executors

data class VirtualAppItem(val packageName: String, val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap?)
data class InstalledHostApp(val packageName: String, val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap?)

class MainActivity : FragmentActivity() {
    private val pinLockRepository by lazy { PinLockRepository(this) }
    private val worker = Executors.newSingleThreadExecutor()

    private var isUnlocked by mutableStateOf(true)
    private var guests by mutableStateOf<List<VirtualAppItem>>(emptyList())
    private var hostApps by mutableStateOf<List<InstalledHostApp>>(emptyList())
    private var googleServicesAvailable by mutableStateOf(false)
    private var googleServicesInstalled by mutableStateOf(false)
    private var googleServicesMissingOnHost by mutableStateOf<List<String>>(emptyList())
    private var googleServicesMissingInGuest by mutableStateOf<List<String>>(emptyList())
    private var runtimeMessage by mutableStateOf("Starting virtual runtime…")
    private var biometricEnabled by mutableStateOf(false)
    private var biometricAvailable by mutableStateOf(false)
    private var biometricMessage by mutableStateOf<String?>(null)
    private var biometricAttemptedForCurrentLock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val notificationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (!granted) {
                runtimeMessage = "Notifications are disabled. Private Space remains usable, but runtime notifications may be hidden."
            }
        }
        isUnlocked = !pinLockRepository.isConfigured()
        biometricEnabled = pinLockRepository.isBiometricEnabled()
        setContent {
            PrivateSpaceTheme {
                if (isUnlocked) {
                    VirtualSpaceScreen(
                        guests = guests,
                        hostApps = hostApps,
                        googleServicesAvailable = googleServicesAvailable,
                        googleServicesInstalled = googleServicesInstalled,
                        googleServicesMissingOnHost = googleServicesMissingOnHost,
                        googleServicesMissingInGuest = googleServicesMissingInGuest,
                        runtimeMessage = runtimeMessage,
                        pinLockRepository = pinLockRepository,
                        biometricEnabled = biometricEnabled,
                        biometricAvailable = biometricAvailable,
                        onImportApk = ::importApk,
                        onImportInstalledApp = ::importInstalledApp,
                        onRemoveApp = ::removeVirtualApp,
                        onInstallGoogleServices = ::installGoogleServices,
                        onRefresh = ::refreshGuests,
                        onLaunch = { runGuestAction(it, launch = true) },
                        onStop = { runGuestAction(it, launch = false) },
                        onSetBiometric = ::setBiometric,
                        onCustomizeApp = ::saveAppAppearance,
                        onPinCreated = { isUnlocked = true }
                    )
                } else {
                    PinUnlockScreen(
                        onUnlock = ::unlockWithPin,
                        onBiometricUnlock = if (biometricEnabled && biometricAvailable) {
                            { requestBiometricUnlock() }
                        } else null,
                        biometricMessage = biometricMessage
                    )
                }
            }
        }
        refreshGuests()
        refreshHostApps()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val preferences = getSharedPreferences("private_space_permissions", MODE_PRIVATE)
            if (!preferences.getBoolean("notification_permission_requested", false)) {
                preferences.edit().putBoolean("notification_permission_requested", true).apply()
                window.decorView.post {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        biometricEnabled = pinLockRepository.isBiometricEnabled()
        biometricAvailable = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
        if (!isUnlocked && biometricEnabled && biometricAvailable && !biometricAttemptedForCurrentLock) {
            biometricAttemptedForCurrentLock = true
            window.decorView.post { requestBiometricUnlock() }
        }
        refreshGuests()
        refreshHostApps()
    }

    override fun onStop() {
        super.onStop()
        if (pinLockRepository.isConfigured()) {
            isUnlocked = false
            biometricAttemptedForCurrentLock = false
        }
    }

    private fun refreshGuests() {
        if (!BlackBoxApplication.isRuntimeReady()) {
            runtimeMessage = "Virtual runtime unavailable: " + BlackBoxApplication.getInitializationFailure()
            guests = emptyList()
            return
        }
        runtimeMessage = "Refreshing virtual apps…"
        worker.execute {
            try {
                val installed = BlackBoxCore.get().getInstalledApplications(0, 0)
                val apps = installed.orEmpty().filterNotNull()
                    .filter { it.packageName != packageName }.distinctBy { it.packageName }
                    .map { info ->
                        val hostApp = hostApps.firstOrNull { it.packageName == info.packageName }
                        val defaultLabel = hostApp?.label
                            ?: runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(info.packageName).ifBlank { info.packageName }
                        val appearance = getSharedPreferences("private_space_app_appearance", MODE_PRIVATE)
                        val label = appearance.getString("label_${info.packageName}", null)?.takeIf { it.isNotBlank() } ?: defaultLabel
                        val icon = loadCustomAppIcon(info.packageName)
                            ?: hostApp?.icon
                            ?: runCatching { info.loadIcon(packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                        VirtualAppItem(info.packageName, label, icon)
                    }.sortedBy { it.label.lowercase() }
                val requiredGooglePackages = listOf(GmsCore.GMS_PKG, GmsCore.GSF_PKG, GmsCore.VENDING_PKG)
                val missingGooglePackages = requiredGooglePackages.filterNot { packageName ->
                    runCatching { BlackBoxCore.get().isInstalled(packageName, 0) }.getOrDefault(false)
                }
                runOnUiThread {
                    guests = apps
                    googleServicesMissingInGuest = missingGooglePackages
                    googleServicesInstalled = missingGooglePackages.isEmpty()
                    runtimeMessage = if (apps.isEmpty()) {
                        "Runtime ready. Import an APK to create your first virtual app."
                    } else {
                        "Runtime ready · ${apps.size} virtual app(s)"
                    }
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    runtimeMessage = "Could not enumerate virtual apps: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
                }
            }
        }
    }

    private fun loadCustomAppIcon(packageName: String): androidx.compose.ui.graphics.ImageBitmap? {
        val iconFile = java.io.File(filesDir, "app-appearance/${packageName.replace('.', '_')}.png")
        return if (iconFile.isFile) runCatching { BitmapFactory.decodeFile(iconFile.absolutePath)?.asImageBitmap() }.getOrNull() else null
    }

    private fun saveAppAppearance(packageName: String, label: String, iconUri: Uri?) {
        worker.execute {
            try {
                val appearance = getSharedPreferences("private_space_app_appearance", MODE_PRIVATE)
                val editor = appearance.edit()
                if (label.isBlank()) editor.remove("label_${packageName}")
                else editor.putString("label_${packageName}", label.trim().take(40))
                if (iconUri != null) {
                    val bitmap = contentResolver.openInputStream(iconUri)?.use { BitmapFactory.decodeStream(it) }
                        ?: throw IllegalArgumentException("The selected image could not be read")
                    val directory = java.io.File(filesDir, "app-appearance").apply { mkdirs() }
                    val iconFile = java.io.File(directory, "${packageName.replace('.', '_')}.png")
                    java.io.FileOutputStream(iconFile).use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
                }
                if (!editor.commit()) throw IllegalStateException("Could not save app appearance")
                runOnUiThread {
                    runtimeMessage = "Updated the Private Space name and icon for $packageName"
                    refreshGuests()
                }
            } catch (error: Throwable) {
                runOnUiThread { runtimeMessage = "Could not update app appearance: ${error.message.orEmpty()}" }
            }
        }
    }

    private fun refreshHostApps() {
        worker.execute {
            try {
                val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val apps = packageManager.queryIntentActivities(launcher, 0)
                    .mapNotNull { it.activityInfo?.applicationInfo }.filter { it.packageName != packageName }
                    .distinctBy { it.packageName }.map { info ->
                        val label = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(info.packageName).ifBlank { info.packageName }
                        val icon = runCatching { info.loadIcon(packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                        InstalledHostApp(info.packageName, label, icon)
                    }.sortedBy { it.label.lowercase() }
                val requiredGooglePackages = listOf(GmsCore.GMS_PKG, GmsCore.GSF_PKG, GmsCore.VENDING_PKG)
                val availableGooglePackages = requiredGooglePackages.filter { packageName ->
                    runCatching { packageManager.getApplicationInfo(packageName, 0); true }.getOrDefault(false)
                }
                val missingGooglePackages = requiredGooglePackages.filterNot { it in availableGooglePackages }
                runOnUiThread {
                    hostApps = apps
                    googleServicesAvailable = GmsCore.GMS_PKG in availableGooglePackages
                    googleServicesMissingOnHost = missingGooglePackages
                }
            } catch (_: Throwable) { runOnUiThread { hostApps = emptyList() } }
        }
    }

    private fun importInstalledApp(packageName: String) {
        runtimeMessage = "Adding installed app to Private Space…"
        worker.execute {
            try {
                val wasInstalled = BlackBoxCore.get().isInstalled(packageName, 0)
                val result = BlackBoxCore.get().installPackageAsUser(packageName, 0)
                runOnUiThread {
                    runtimeMessage = if (result.success) {
                        if (wasInstalled) "Updated $packageName in Private Space" else "Added $packageName to Private Space"
                    } else "Could not add or update app: ${result.msg}"
                    refreshGuests()
                }
            } catch (error: Throwable) {
                runOnUiThread { runtimeMessage = "Import error: ${error.javaClass.simpleName}: ${error.message.orEmpty()}" }
            }
        }
    }

    private fun removeVirtualApp(packageName: String) {
        runtimeMessage = "Removing $packageName from Private Space…"
        worker.execute {
            try {
                BlackBoxCore.get().stopPackage(packageName, 0)
                BlackBoxCore.get().uninstallPackageAsUser(packageName, 0)
                runOnUiThread {
                    runtimeMessage = "Removed $packageName from Private Space"
                    refreshGuests()
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    runtimeMessage = "Could not remove app: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
                }
            }
        }
    }

    private fun installGoogleServices() {
        runtimeMessage = "Setting up Google Play services in Private Space…"
        worker.execute {
            try {
                if (!googleServicesAvailable) {
                    runOnUiThread {
                        runtimeMessage = "Google Play services are not installed on the host device. Install or update them on Android first."
                    }
                    return@execute
                }
                val result = GmsCore.installGApps(0)
                val requiredGooglePackages = listOf(GmsCore.GMS_PKG, GmsCore.GSF_PKG, GmsCore.VENDING_PKG)
                val missingInGuest = requiredGooglePackages.filterNot { packageName ->
                    runCatching { BlackBoxCore.get().isInstalled(packageName, 0) }.getOrDefault(false)
                }
                runOnUiThread {
                    googleServicesMissingInGuest = missingInGuest
                    googleServicesInstalled = result.success && missingInGuest.isEmpty()
                    runtimeMessage = when {
                        !result.success -> "Google services setup failed: ${result.msg}"
                        missingInGuest.isEmpty() -> "Google Play services, Google Services Framework and Play Store are installed in Private Space."
                        else -> "Google setup is incomplete. Missing in Private Space: ${missingInGuest.joinToString()}. Install these apps on the phone first, then retry."
                    }
                    refreshGuests()
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    runtimeMessage = "Google services setup error: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
                }
            }
        }
    }

    private fun importApk(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // A temporary SAF grant is still valid for this import operation.
        }
        runtimeMessage = "Importing selected APK…"
        worker.execute {
            try {
                val result = BlackBoxCore.get().installPackageAsUser(uri, 0)
                runOnUiThread {
                    runtimeMessage = if (result.success) {
                        "Imported virtual app: ${result.packageName}"
                    } else {
                        "Import failed: ${result.msg}"
                    }
                    refreshGuests()
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    runtimeMessage = "Import error: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
                }
            }
        }
    }

    private fun runGuestAction(packageName: String, launch: Boolean) {
        runtimeMessage = (if (launch) "Launching " else "Stopping ") + packageName + "…"
        worker.execute {
            try {
                if (launch) {
                    val started = BlackBoxCore.get().launchApk(packageName, 0)
                    runOnUiThread {
                        runtimeMessage = if (started) "Launch requested: $packageName"
                        else "BlackBox could not launch $packageName"
                    }
                } else {
                    BlackBoxCore.get().stopPackage(packageName, 0)
                    runOnUiThread { runtimeMessage = "Stop requested: $packageName" }
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    runtimeMessage = "Guest action failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
                }
            }
        }
    }

    private fun unlockWithPin(pin: String): String? = when (val result = pinLockRepository.verify(pin)) {
        PinCheckResult.Success -> {
            isUnlocked = true
            biometricMessage = null
            null
        }
        PinCheckResult.Incorrect -> "Incorrect PIN."
        is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
        PinCheckResult.NotConfigured -> {
            isUnlocked = true
            null
        }
        PinCheckResult.KeyUnavailable -> "Secure PIN key is unavailable. The lock has not been reset."
        PinCheckResult.InvalidNewPin -> "Enter a valid six-digit PIN."
    }

    private fun setBiometric(pin: String, enabled: Boolean): String? {
        return when (val result = pinLockRepository.setBiometricEnabled(pin, enabled)) {
            PinCheckResult.Success -> {
                biometricEnabled = enabled
                null
            }
            PinCheckResult.Incorrect -> "Current PIN is incorrect."
            is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
            PinCheckResult.NotConfigured -> "Set up the app PIN before enabling biometrics."
            PinCheckResult.KeyUnavailable -> "Could not securely update biometric settings."
            PinCheckResult.InvalidNewPin -> "Invalid PIN."
        }
    }

    private fun requestBiometricUnlock() {
        if (!pinLockRepository.isBiometricEnabled()) return
        if (BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) !=
            BiometricManager.BIOMETRIC_SUCCESS
        ) {
            biometricMessage = "Strong biometrics are unavailable. Use your app PIN."
            return
        }
        val cipher = pinLockRepository.createBiometricCipher()
        if (cipher == null) {
            pinLockRepository.disableBiometricAfterKeyFailure()
            biometricEnabled = false
            biometricMessage = "Biometric key is unavailable or invalidated. Unlock with your PIN."
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    val authenticatedCipher = result.cryptoObject?.cipher
                    if (authenticatedCipher != null &&
                        pinLockRepository.completeBiometricAuthentication(authenticatedCipher)
                    ) {
                        biometricMessage = null
                        isUnlocked = true
                    } else {
                        pinLockRepository.disableBiometricAfterKeyFailure()
                        biometricEnabled = false
                        biometricMessage = "Biometric verification failed. Use your app PIN."
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    biometricMessage = "Biometric not recognized. Try again or use your PIN."
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    biometricMessage = "Biometric authentication ended. Use your app PIN."
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Space")
            .setSubtitle("Authenticate with a strong enrolled biometric")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}

@Composable
private fun VirtualSpaceScreen(
    guests: List<VirtualAppItem>,
    hostApps: List<InstalledHostApp>,
    googleServicesAvailable: Boolean,
    googleServicesInstalled: Boolean,
    googleServicesMissingOnHost: List<String>,
    googleServicesMissingInGuest: List<String>,
    runtimeMessage: String,
    pinLockRepository: PinLockRepository,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onImportApk: (Uri) -> Unit,
    onImportInstalledApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onInstallGoogleServices: () -> Unit,
    onRefresh: () -> Unit,
    onLaunch: (String) -> Unit,
    onStop: (String) -> Unit,
    onSetBiometric: (String, Boolean) -> String?,
    onCustomizeApp: (String, String, Uri?) -> Unit,
    onPinCreated: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var appSearch by remember { mutableStateOf("") }
    var appPendingRemoval by remember { mutableStateOf<VirtualAppItem?>(null) }
    var appPendingCustomization by remember { mutableStateOf<VirtualAppItem?>(null) }
    var customAppName by remember { mutableStateOf("") }
    var customAppIconUri by remember { mutableStateOf<Uri?>(null) }
    val appIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> customAppIconUri = uri }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportApk(uri)
    }
    val filteredHostApps = remember(hostApps, appSearch) {
        hostApps.filter {
            it.label.contains(appSearch, ignoreCase = true) ||
                it.packageName.contains(appSearch, ignoreCase = true)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                    icon = { androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null) },
                    label = { Text("My apps") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                    icon = { androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null) },
                    label = { Text("Installed") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 },
                    icon = { androidx.compose.material3.Icon(Icons.Rounded.Fingerprint, contentDescription = null) },
                    label = { Text("Security") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 },
                    icon = { androidx.compose.material3.Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Settings") })
            }
        }
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Space", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("Your virtual apps", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${guests.size}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(runtimeMessage, style = MaterialTheme.typography.bodyMedium)
                                Text("Apps added here are separate virtual copies.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = onRefresh) { Text("Refresh") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { selectedTab = 1 }, modifier = Modifier.weight(1f)) { Text("Add installed app") }
                        OutlinedButton(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) }, modifier = Modifier.weight(1f)) { Text("Import APK") }
                    }
                    if (guests.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Your Private Space is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Add an app from the Installed tab or import an APK.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = { selectedTab = 1 }) { Text("Browse installed apps") }
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(guests, key = { it.packageName }) { app ->
                                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (app.icon != null) Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                                        else androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                                        Column(Modifier.weight(1f)) {
                                            Text(app.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        Button(onClick = { onLaunch(app.packageName) }) { Text("Open") }
                                        TextButton(onClick = { onStop(app.packageName) }) { Text("Stop") }
                                        IconButton(onClick = { appPendingCustomization = app; customAppName = app.label; customAppIconUri = null }) {
                                            androidx.compose.material3.Icon(Icons.Rounded.Edit, contentDescription = "Customize ${app.label}")
                                        }
                                        IconButton(onClick = { appPendingRemoval = app }) {
                                            androidx.compose.material3.Icon(Icons.Rounded.Delete, contentDescription = "Remove ${app.label}", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Text("Installed apps", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Add an app or update its virtual copy from the version installed on your phone.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = appSearch, onValueChange = { appSearch = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search installed apps") }, singleLine = true)
                    Text("${filteredHostApps.size} apps found", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (filteredHostApps.isEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("No matching apps", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredHostApps, key = { it.packageName }) { app ->
                                val isAdded = guests.any { it.packageName == app.packageName }
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (app.icon != null) Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                                        else androidx.compose.material3.Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(40.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        Button(onClick = { onImportInstalledApp(app.packageName) }) { Text(if (isAdded) "Update" else "Add") }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> SecurityScreen(
                    pinLockRepository = pinLockRepository,
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    onSetBiometric = onSetBiometric,
                    onPinCreated = onPinCreated
                )
                else -> SettingsScreen(
                    googleServicesAvailable = googleServicesAvailable,
                    googleServicesInstalled = googleServicesInstalled,
                    googleServicesMissingOnHost = googleServicesMissingOnHost,
                    googleServicesMissingInGuest = googleServicesMissingInGuest,
                    onInstallGoogleServices = onInstallGoogleServices
                )
            }
        }
    }

    appPendingCustomization?.let { app ->
        AlertDialog(
            onDismissRequest = { appPendingCustomization = null },
            title = { Text("Customize ${app.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = customAppName,
                        onValueChange = { customAppName = it.take(40) },
                        label = { Text("Display name") },
                        supportingText = { Text("Changes the name shown inside Private Space only.") },
                        singleLine = true
                    )
                    OutlinedButton(onClick = { appIconPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (customAppIconUri == null) "Choose custom icon" else "Custom icon selected")
                    }
                    Text("The original app on your phone is not modified.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCustomizeApp(app.packageName, customAppName, customAppIconUri)
                    appPendingCustomization = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { appPendingCustomization = null }) { Text("Cancel") } }
        )
    }

    appPendingRemoval?.let { app ->
        AlertDialog(
            onDismissRequest = { appPendingRemoval = null },
            title = { Text("Remove ${app.label}?") },
            text = { Text("This removes the virtual copy and its data from Private Space. The original app on your phone is not affected.") },
            confirmButton = {
                TextButton(onClick = { appPendingRemoval = null; onRemoveApp(app.packageName) }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { appPendingRemoval = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SecurityScreen(
    pinLockRepository: PinLockRepository,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onSetBiometric: (String, Boolean) -> String?,
    onPinCreated: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var configured by remember { mutableStateOf(pinLockRepository.isConfigured()) }
    var error by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Security", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (configured) "PIN lock is enabled." else "Protect access to Private Space with a six-digit PIN."
        )
        if (configured) {
            OutlinedTextField(
                value = currentPin,
                onValueChange = { currentPin = it.filter { c -> c in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
                label = { Text("Current PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true
            )
        }
        OutlinedTextField(
            value = newPin,
            onValueChange = { newPin = it.filter { c -> c in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
            label = { Text(if (configured) "New six-digit PIN" else "Six-digit PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true
        )
        OutlinedTextField(
            value = confirmation,
            onValueChange = { confirmation = it.filter { c -> c in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
            label = { Text("Confirm PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true
        )
        Button(
            onClick = {
                val result = if (!configured) {
                    when {
                        newPin != confirmation -> PinCheckResult.Incorrect
                        pinLockRepository.setPin(newPin) -> PinCheckResult.Success
                        else -> PinCheckResult.KeyUnavailable
                    }
                } else if (newPin != confirmation) {
                    PinCheckResult.Incorrect
                } else {
                    pinLockRepository.changePin(currentPin, newPin)
                }
                error = result != PinCheckResult.Success
                message = when (result) {
                    PinCheckResult.Success -> {
                        val wasConfigured = configured
                        configured = true
                        if (!wasConfigured) onPinCreated()
                        if (wasConfigured) "PIN changed successfully." else "PIN lock enabled successfully."
                    }
                    PinCheckResult.Incorrect -> if (configured && newPin == confirmation) "Current PIN is incorrect." else "PINs do not match."
                    is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
                    PinCheckResult.NotConfigured -> "No PIN is configured."
                    PinCheckResult.KeyUnavailable -> "Android Keystore could not save or verify the PIN."
                    PinCheckResult.InvalidNewPin -> "Enter exactly six digits."
                }
                if (result == PinCheckResult.Success) {
                    currentPin = ""
                    newPin = ""
                    confirmation = ""
                }
            },
            enabled = newPin.length == PinLockPolicy.PIN_LENGTH &&
                confirmation.length == PinLockPolicy.PIN_LENGTH &&
                (!configured || currentPin.length == PinLockPolicy.PIN_LENGTH)
        ) { Text(if (configured) "Change PIN" else "Enable PIN lock") }

        if (configured) {
            Text(
                if (biometricAvailable) "Strong biometric authentication is available on this device."
                else "No enrolled strong biometric is available. PIN unlock remains available."
            )
            Text(
                if (biometricEnabled) "Biometric verification is enabled for the next unlock."
                else "Biometric verification is currently disabled.",
                color = if (biometricEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = {
                    message = onSetBiometric(currentPin, !biometricEnabled)
                    error = message != null
                    if (message == null) currentPin = ""
                },
                enabled = currentPin.length == PinLockPolicy.PIN_LENGTH && (biometricAvailable || biometricEnabled)
            ) {
                Text(if (biometricEnabled) "Disable biometric unlock" else "Enable biometric unlock")
            }
        }
        message?.let { Text(it, color = if (error) MaterialTheme.colorScheme.error else Color(0xFF16845B)) }
        Text(
            "PIN and biometric checks protect entry through this app. They do not create an Android-wide app lock.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PinUnlockScreen(
    onUnlock: (String) -> String?,
    onBiometricUnlock: (() -> Unit)?,
    biometricMessage: String?
) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Private Space locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Enter your six-digit PIN to continue.")
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { c -> c in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
            label = { Text("PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true
        )
        Button(
            onClick = {
                message = onUnlock(pin)
                if (message == null) pin = ""
            },
            enabled = pin.length == PinLockPolicy.PIN_LENGTH
        ) { Text("Unlock") }
        if (onBiometricUnlock != null) Button(onClick = onBiometricUnlock) { Text("Unlock with biometrics") }
        biometricMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun SettingsScreen(
    googleServicesAvailable: Boolean,
    googleServicesInstalled: Boolean,
    googleServicesMissingOnHost: List<String>,
    googleServicesMissingInGuest: List<String>,
    onInstallGoogleServices: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (!googleServicesInstalled) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google services", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (googleServicesAvailable) {
                        Text("Private Space copies the Google components that are already installed on this phone.")
                        if (googleServicesMissingOnHost.isNotEmpty()) {
                            Text(
                                "Missing on this phone: ${googleServicesMissingOnHost.joinToString()}. Install these components on Android first; Private Space cannot download proprietary Google APKs itself.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (googleServicesMissingInGuest.isNotEmpty()) {
                            Text(
                                "Missing in Private Space: ${googleServicesMissingInGuest.joinToString()}. Retry setup after installing the missing components on the phone.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(onClick = onInstallGoogleServices, modifier = Modifier.fillMaxWidth()) {
                            Text("Set up / repair Google services")
                        }
                    } else {
                        Text("Google Play services (com.google.android.gms) were not detected on this phone. Install or update Google Play services on Android first.")
                    }
                    Text(
                        "Google sign-in, Play Store downloads and Play Integrity remain device- and app-dependent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text("Runtime", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Private Space uses the embedded BlackBox runtime to manage virtual app instances.")
        Text(
            "APK import is user initiated through Android's document picker. VPN mode and broad file access are disabled. Some apps may not be compatible with the runtime.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Virtual app isolation is provided by the runtime, not by a separate Android user or a full device-level sandbox.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PrivateSpaceTheme(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val colors = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        if (dark) androidx.compose.material3.dynamicDarkColorScheme(context)
        else androidx.compose.material3.dynamicLightColorScheme(context)
    } else {
        if (dark) androidx.compose.material3.darkColorScheme()
        else androidx.compose.material3.lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}
