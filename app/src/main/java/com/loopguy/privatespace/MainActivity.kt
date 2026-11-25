package com.loopguy.privatespace

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp

class MainActivity : FragmentActivity() {
    private val profileRepository by lazy { ManagedProfileRepository(this) }
    private val personalAppRepository by lazy { PersonalAppRepository(this) }
    private val pinLockRepository by lazy { PinLockRepository(this) }
    private var personalApps by mutableStateOf<List<PersonalAppEntry>>(emptyList())
    private var personalAppMessage by mutableStateOf<String?>(null)
    private var workImportMessage by mutableStateOf<String?>(null)
    private var pendingApkUri: Uri? = null
    private var biometricPromptRequested = false
    private var biometricAttemptedForCurrentLock = false
    private var isUnlocked by mutableStateOf(true)
    private var biometricEnabled by mutableStateOf(false)
    private var biometricAvailable by mutableStateOf(false)
    private var biometricMessage by mutableStateOf<String?>(null)
    private var profileStatus by androidx.compose.runtime.mutableStateOf(
        ManagedProfileState.NOT_PROVISIONED
    )
    private var provisioningMessage by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var managedApps by androidx.compose.runtime.mutableStateOf<List<ManagedAppEntry>>(emptyList())
    private var appLaunchMessage by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var playStoreMessage by androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onStop() {
        super.onStop()
        if (pinLockRepository.isConfigured()) {
            isUnlocked = false
            biometricAttemptedForCurrentLock = false
        }
    }

    override fun onResume() {
        super.onResume()
        val isManagedProfile = getSystemService(UserManager::class.java).isManagedProfile
        if (isManagedProfile) {
            val pending = pendingApkUri
            if (pending != null && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls())) {
                pendingApkUri = null
                launchApkInstaller(pending)
            }
        } else {
            profileStatus = profileRepository.getState()
            managedApps = profileRepository.getLaunchableApps()
            personalApps = personalAppRepository.getLaunchablePersonalApps()
        }
        biometricEnabled = pinLockRepository.isBiometricEnabled()
        biometricAvailable = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
        if (!isManagedProfile && !isUnlocked && biometricEnabled && biometricAvailable && !biometricAttemptedForCurrentLock) {
            biometricAttemptedForCurrentLock = true
            window.decorView.post { requestBiometricUnlock() }
        }
    }

    private fun ensureManagedProfileApkShareFilter() {
        val dpm = getSystemService(android.app.admin.DevicePolicyManager::class.java)
        val admin = android.content.ComponentName(this, PrivateSpaceDeviceAdminReceiver::class.java)
        if (!dpm.isProfileOwnerApp(packageName)) return
        runCatching {
            val filter = android.content.IntentFilter(Intent.ACTION_SEND).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataType("application/vnd.android.package-archive")
            }
            dpm.addCrossProfileIntentFilter(
                admin,
                filter,
                android.app.admin.DevicePolicyManager.FLAG_PARENT_CAN_ACCESS_MANAGED
            )
        }.onFailure {
            workImportMessage = "Android did not enable cross-profile APK sharing. You can still choose an APK from storage here."
        }
    }

    private fun installApkFromUri(uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            pendingApkUri = uri
            workImportMessage = "Allow Private Space to install APKs on the next Android screen, then return here."
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        launchApkInstaller(uri)
    }

    private fun shareApkToWorkProfile(uri: Uri) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(contentResolver, "Private Space APK", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(sendIntent, "Send APK to your work profile"))
    }

    private fun launchApkInstaller(uri: Uri) {
        try {
            val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = uri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
            }
            startActivity(installIntent)
            workImportMessage = "Android's installer has opened. Review the package details and confirm installation."
        } catch (_: ActivityNotFoundException) {
            workImportMessage = "No package installer is available in this managed profile."
        } catch (_: SecurityException) {
            workImportMessage = "Android blocked APK installation. Check the unknown-app installation permission for this profile."
        }
    }

    private fun requestBiometricUnlock() {
        if (!pinLockRepository.isBiometricEnabled()) return
        val capability = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
        if (capability != BiometricManager.BIOMETRIC_SUCCESS) {
            biometricMessage = "Strong biometrics are unavailable. Unlock with your app PIN."
            return
        }
        biometricMessage = null
        biometricPromptRequested = true
        val biometricMac = pinLockRepository.createBiometricMac()
        if (biometricMac == null) {
            pinLockRepository.disableBiometricAfterKeyFailure()
            biometricEnabled = false
            biometricMessage = "Biometric key is unavailable or was invalidated. Unlock with your PIN, then enable biometrics again."
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    val authenticatedMac = result.cryptoObject?.mac
                    if (authenticatedMac != null &&
                        pinLockRepository.completeBiometricAuthentication(authenticatedMac)
                    ) {
                        biometricMessage = null
                        biometricPromptRequested = false
                        isUnlocked = true
                    } else {
                        pinLockRepository.disableBiometricAfterKeyFailure()
                        biometricEnabled = false
                        biometricMessage = "Biometric key verification failed. Use your app PIN and enable biometrics again."
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    biometricMessage = "Biometric not recognized. Try again or use your PIN."
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    biometricPromptRequested = false
                    biometricMessage = "Biometric authentication ended. Use your app PIN if needed."
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Space")
            .setSubtitle("Authenticate with a strong enrolled biometric")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(biometricMac))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isUnlocked = !pinLockRepository.isConfigured()
        val provisioner = ManagedProfileProvisioner(this)
        val isManagedProfile = getSystemService(UserManager::class.java).isManagedProfile
        if (isManagedProfile) ensureManagedProfileApkShareFilter()
        val incomingApk = if (isManagedProfile && intent.action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        } else null
        setContent {
            PrivateSpaceTheme {
                if (isManagedProfile) {
                    WorkProfileImportScreen(
                        message = workImportMessage,
                        onChooseApk = { uri -> installApkFromUri(uri) }
                    )
                } else {
                val launcher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    profileStatus = profileRepository.getState()
                    managedApps = profileRepository.getLaunchableApps()
                    provisioningMessage = if (result.resultCode == Activity.RESULT_OK) {
                        "Android accepted the initial request. Profile creation is not confirmed until the private profile appears below."
                    } else {
                        "Android cancelled profile setup (result code " + result.resultCode + "). Check whether a work profile already exists, whether this device is managed by an organisation, and whether the manufacturer allows user-created managed profiles. If Android still shows an IT-admin message, this may be an OEM or device-policy restriction."
                    }
                }
                PrivateSpaceApp(
                    provisioningState = provisioner.checkReadiness(),
                    isUnlocked = isUnlocked,
                    onBiometricUnlock = { requestBiometricUnlock() },
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    biometricMessage = biometricMessage,
                    onSetBiometric = { pin, enabled ->
                        when (val result = pinLockRepository.setBiometricEnabled(pin, enabled)) {
                            PinCheckResult.Success -> {
                                biometricEnabled = enabled
                                null
                            }
                            PinCheckResult.Incorrect -> "Current PIN is incorrect."
                            is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
                            PinCheckResult.NotConfigured -> "Set up the app PIN before enabling biometrics."
                            PinCheckResult.KeyUnavailable -> "Could not save the biometric preference securely."
                            PinCheckResult.InvalidNewPin -> "Invalid PIN."
                        }
                    },
                    onUnlock = { pin ->
                        when (val result = pinLockRepository.verify(pin)) {
                            PinCheckResult.Success -> { isUnlocked = true; null }
                            PinCheckResult.Incorrect -> "Incorrect PIN."
                            is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
                            PinCheckResult.NotConfigured -> { isUnlocked = true; null }
                            PinCheckResult.KeyUnavailable -> "Secure PIN key is unavailable. Reconfigure the app lock from Security after resolving the device keystore issue."
                            PinCheckResult.InvalidNewPin -> "The new PIN must contain exactly six digits."
                        }
                    },
                    pinLockRepository = pinLockRepository,
                    onPinCreated = { isUnlocked = true },
                    profileStatus = profileStatus,
                    managedApps = managedApps,
                    appLaunchMessage = appLaunchMessage,
                    playStoreMessage = playStoreMessage,
                    onOpenManagedPlayStore = {
                        playStoreMessage = try {
                            if (profileRepository.openManagedPlayStore()) {
                                null
                            } else {
                                "Managed Play Store is not available in this profile. Your device or administrator may not provide it."
                            }
                        } catch (_: SecurityException) {
                            "Android blocked access to the managed Play Store."
                        } catch (_: RuntimeException) {
                            "Unable to open the managed Play Store right now."
                        }
                    },
                    onLaunchApp = { app ->
                        appLaunchMessage = try {
                            profileRepository.launchApp(app)
                            null
                        } catch (error: Exception) {
                            error.message ?: "Unable to open this app in the private profile."
                        }
                    },
                    provisioningMessage = provisioningMessage,
                    personalApps = personalApps,
                    personalAppMessage = personalAppMessage,
                    onExportPersonalApp = { app ->
                        personalAppMessage = try {
                            val apkUri = personalAppRepository.exportApk(app)
                            shareApkToWorkProfile(apkUri)
                            "Choose Private Space in the Work section of Android's share sheet to install this APK in your managed profile."
                        } catch (error: Exception) {
                            error.message ?: "Could not export this app's APK."
                        }
                    },
                    onOpenWorkProfileImporter = {
                        personalAppMessage = try {
                            if (profileRepository.openPrivateSpaceManager()) null
                            else "The managed-profile helper is unavailable or the profile is paused."
                        } catch (error: Exception) {
                            error.message ?: "Could not open the importer in the managed profile."
                        }
                    },
                    onStartProvisioning = {
                        if (provisioner.checkReadiness() == ProvisioningState.READY) {
                            try {
                                launcher.launch(provisioner.createProvisioningIntent())
                            } catch (_: ActivityNotFoundException) {
                                provisioningMessage = "Android's managed-profile setup screen is unavailable."
                            } catch (_: SecurityException) {
                                provisioningMessage = "Android blocked the managed-profile setup request. Check device-management settings or contact the administrator if this phone is organisation-managed."
                            } catch (error: RuntimeException) {
                                provisioningMessage = "Could not start Android profile setup: " + error.javaClass.simpleName + ". Check device compatibility and existing work-profile settings."
                            }
                        }
                    }
                )
                }
            }
        }
        if (incomingApk != null) installApkFromUri(incomingApk)
    }
}

private val Ink = Color(0xFF24233A)
private val Violet = Color(0xFF6257C8)
private val Canvas = Color(0xFFF7F6FB)
private val Mint = Color(0xFF167D68)

@Composable
private fun PrivateSpaceTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(
            primary = Color(0xFFBDB4FF),
            secondary = Color(0xFF80D6C1),
            background = Color(0xFF171622),
            surface = Color(0xFF242333),
            onSurface = Color(0xFFF0EFF8)
        )
        else -> lightColorScheme(
            primary = Violet,
            onPrimary = Color.White,
            secondary = Mint,
            background = Canvas,
            surface = Color.White,
            onSurface = Ink
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivateSpaceApp(
    provisioningState: ProvisioningState,
    isUnlocked: Boolean,
    onUnlock: (String) -> String?,
    onBiometricUnlock: () -> Unit,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    biometricMessage: String?,
    onSetBiometric: (String, Boolean) -> String?,
    pinLockRepository: PinLockRepository,
    onPinCreated: () -> Unit,
    profileStatus: ManagedProfileState,
    managedApps: List<ManagedAppEntry>,
    appLaunchMessage: String?,
    playStoreMessage: String?,
    onOpenManagedPlayStore: () -> Unit,
    onLaunchApp: (ManagedAppEntry) -> Unit,
    provisioningMessage: String?,
    onStartProvisioning: () -> Unit,
    personalApps: List<PersonalAppEntry>,
    personalAppMessage: String?,
    onExportPersonalApp: (PersonalAppEntry) -> Unit,
    onOpenWorkProfileImporter: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    if (!isUnlocked) {
        PinUnlockScreen(
            onUnlock = onUnlock,
            onBiometricUnlock = if (biometricEnabled && biometricAvailable) onBiometricUnlock else null,
            biometricMessage = biometricMessage
        )
        return
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().background(Canvas).windowInsetsPadding(WindowInsets.safeDrawing),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Private Space", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Your apps, kept separate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    FilledTonalIconButton(onClick = { selectedTab = 3 }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Rounded.Apps, contentDescription = null) }, label = { Text("Space") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Rounded.Add, contentDescription = null) }, label = { Text("Add apps") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Rounded.Lock, contentDescription = null) }, label = { Text("Security") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Rounded.Settings, contentDescription = null) }, label = { Text("Settings") })
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            when (selectedTab) {
                0 -> SpaceHome(
                    apps = managedApps,
                    profileStatus = profileStatus,
                    appLaunchMessage = appLaunchMessage,
                    onLaunchApp = onLaunchApp,
                    onAdd = { selectedTab = 1 }
                )
                1 -> AddAppsScreen(
                    provisioningState = provisioningState,
                    profileStatus = profileStatus,
                    managedApps = managedApps,
                    appLaunchMessage = appLaunchMessage,
                    playStoreMessage = playStoreMessage,
                    onOpenManagedPlayStore = onOpenManagedPlayStore,
                    onLaunchApp = onLaunchApp,
                    provisioningMessage = provisioningMessage,
                    onStartProvisioning = onStartProvisioning,
                    personalApps = personalApps,
                    personalAppMessage = personalAppMessage,
                    onExportPersonalApp = onExportPersonalApp,
                    onOpenWorkProfileImporter = onOpenWorkProfileImporter
                )
                2 -> SecurityScreen(
                    pinLockRepository = pinLockRepository,
                    onPinCreated = onPinCreated,
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    onSetBiometric = onSetBiometric
                )
                else -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun ColumnScope.SpaceHome(
    apps: List<ManagedAppEntry>,
    profileStatus: ManagedProfileState,
    appLaunchMessage: String?,
    onLaunchApp: (ManagedAppEntry) -> Unit,
    onAdd: () -> Unit
) {
    Spacer(Modifier.height(4.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECEAFF)),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Mint))
                Text(
                    if (profileStatus == ManagedProfileState.ACTIVE) "PROFILE ACTIVE" else "PROFILE STATUS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Mint,
                    fontWeight = FontWeight.Bold
                )
            }
            val profileTitle = when (profileStatus) {
                ManagedProfileState.NOT_PROVISIONED -> "A separate space for your apps."
                ManagedProfileState.ACTIVE -> "Your private profile is ready."
                ManagedProfileState.PAUSED -> "Your private profile is paused."
                ManagedProfileState.PROFILE_UNAVAILABLE -> "Your private profile is unavailable."
                ManagedProfileState.STATUS_UNKNOWN -> "Profile status needs attention."
            }
            val profileDescription = when (profileStatus) {
                ManagedProfileState.NOT_PROVISIONED -> "Set up an Android managed profile to keep supported app data separate from your personal space."
                ManagedProfileState.ACTIVE -> "Android reports that the managed profile is available. Use Manage apps to browse its Play Store and install separate app copies."
                ManagedProfileState.PAUSED -> "The managed profile is in Android quiet mode. Apps in it cannot run or send notifications until it is resumed in system settings."
                ManagedProfileState.PROFILE_UNAVAILABLE -> "A related profile was found, but the Private Space manager app could not be confirmed inside it."
                ManagedProfileState.STATUS_UNKNOWN -> "Android did not allow the profile state to be checked. Open system settings to verify it."
            }
            Text(profileTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
            Text(profileDescription, style = MaterialTheme.typography.bodyMedium, color = Ink.copy(alpha = 0.78f))
            Button(onClick = onAdd) {
                Text(if (profileStatus == ManagedProfileState.NOT_PROVISIONED) "Get started" else "Manage apps")
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Your apps", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("${apps.size} apps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (appLaunchMessage != null) {
        Text(appLaunchMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    if (apps.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = Violet)
                Text("No launchable apps found", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Install apps into the managed profile using its approved Play Store or administrator installation route. Apps installed only in your personal profile do not appear here.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(apps) { app ->
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFEAE7FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon.asImageBitmap(),
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = Violet)
                            }
                        }
                        Text(app.label, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                        Button(onClick = { onLaunchApp(app) }) { Text("Open") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAppsScreen(
    provisioningState: ProvisioningState,
    profileStatus: ManagedProfileState,
    managedApps: List<ManagedAppEntry>,
    appLaunchMessage: String?,
    playStoreMessage: String?,
    onOpenManagedPlayStore: () -> Unit,
    onLaunchApp: (ManagedAppEntry) -> Unit,
    provisioningMessage: String?,
    onStartProvisioning: () -> Unit,
    personalApps: List<PersonalAppEntry>,
    personalAppMessage: String?,
    onExportPersonalApp: (PersonalAppEntry) -> Unit,
    onOpenWorkProfileImporter: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Add apps", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Bring a separate app copy into your managed profile. Your personal app data will not be copied.")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Violet)
                val setupTitle = when (profileStatus) {
                    ManagedProfileState.ACTIVE -> "Managed profile detected"
                    ManagedProfileState.PAUSED -> "Managed profile is paused"
                    ManagedProfileState.PROFILE_UNAVAILABLE -> "Profile manager unavailable"
                    ManagedProfileState.STATUS_UNKNOWN -> "Profile status unknown"
                    ManagedProfileState.NOT_PROVISIONED -> "Profile setup comes first"
                }
                Text(setupTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    when (profileStatus) {
                        ManagedProfileState.ACTIVE -> "The separate profile is available. Browse its Play Store to install apps as fresh copies, then return here to refresh the launcher."
                        ManagedProfileState.PAUSED -> "Resume the work profile from Android system settings before using apps inside it."
                        ManagedProfileState.PROFILE_UNAVAILABLE -> "Android exposed another profile, but this app could not verify its own manager installation there."
                        ManagedProfileState.STATUS_UNKNOWN -> "The app could not reliably inspect profile state. Check Android system settings."
                        ManagedProfileState.NOT_PROVISIONED -> "Once Android finishes setting up your Private Space profile, supported apps can be added using the system's approved installation flow."
                    }
                )
                Text("No apps will be installed silently.", color = Mint, style = MaterialTheme.typography.labelLarge)
                if (profileStatus == ManagedProfileState.ACTIVE) {
                    Button(onClick = onOpenManagedPlayStore) {
                        Text("Browse work Play Store")
                    }
                    Text(
                        "Choose and install apps inside the managed profile. Play Store availability depends on your device and any administrator policy.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (playStoreMessage != null) {
                        Text(playStoreMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Installed apps in this profile", style = MaterialTheme.typography.titleSmall)
                    if (appLaunchMessage != null) {
                        Text(appLaunchMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (managedApps.isEmpty()) {
                        Text("No launchable apps are installed in the private profile yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(managedApps) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon.asImageBitmap(),
                                            contentDescription = app.label,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Apps,
                                            contentDescription = app.label,
                                            tint = Violet,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(app.packageName, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(onClick = { onLaunchApp(app) }) { Text("Open") }
                                }
                            }
                        }
                    }
                }
                val readinessText = when (provisioningState) {
                    ProvisioningState.READY -> "This device reports that managed-profile setup can be started."
                    ProvisioningState.UNSUPPORTED_DEVICE -> "This device does not advertise Android managed-user support. A separate app-data profile cannot be created here."
                    ProvisioningState.PROVISIONING_BLOCKED -> "Android currently blocks managed-profile provisioning. An existing profile, device policy or OEM restriction may be responsible."
                    ProvisioningState.SYSTEM_FLOW_UNAVAILABLE -> "Android's system provisioning activity could not be found."
                }
                Text(readinessText, style = MaterialTheme.typography.bodySmall)
                if (provisioningMessage != null) {
                    Text(provisioningMessage, color = Mint, style = MaterialTheme.typography.bodySmall)
                }
                if (profileStatus == ManagedProfileState.NOT_PROVISIONED) {
                    Button(
                        onClick = onStartProvisioning,
                        enabled = provisioningState == ProvisioningState.READY
                    ) {
                        Text("Set up managed profile")
                    }
                } else {
                    Text(
                        "A profile is already present or needs attention. Check the status above before attempting setup again.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (profileStatus == ManagedProfileState.ACTIVE) {
            Text("Import from your personal profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Export an APK from your personal app list, then install it from the managed-profile helper. App data and accounts are not copied.")
            Button(onClick = onOpenWorkProfileImporter, modifier = Modifier.fillMaxWidth()) {
                Text("Open importer in work profile")
            }
            if (personalAppMessage != null) {
                Text(personalAppMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            if (personalApps.isEmpty()) {
                Text("No launchable personal apps were found.", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(personalApps) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (app.icon != null) {
                                Image(bitmap = app.icon.asImageBitmap(), contentDescription = app.label, modifier = Modifier.size(36.dp))
                            } else {
                                Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = Violet)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (app.hasSplitApks) "Split APK — use work Play Store" else app.packageName,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Button(onClick = { onExportPersonalApp(app) }, enabled = !app.hasSplitApks) {
                                Text("Export APK")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityScreen(
    pinLockRepository: PinLockRepository,
    onPinCreated: () -> Unit,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onSetBiometric: (String, Boolean) -> String?
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }
    val configured = pinLockRepository.isConfigured()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Security", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Violet, modifier = Modifier.size(30.dp))
                Text(if (configured) "PIN lock is enabled" else "Set up app lock", fontWeight = FontWeight.SemiBold)
                Text(
                    if (configured)
                        "Your six-digit PIN is protected by a non-exportable Android Keystore HMAC key. The app relocks when it leaves the foreground."
                    else
                        "Create a six-digit PIN. It is never saved as plain text. Five incorrect attempts trigger a timed lockout."
                )
                if (configured) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { currentPin = it.filter { digit -> digit in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
                        label = { Text("Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { digit -> digit in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
                    label = { Text(if (configured) "New six-digit PIN" else "Six-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it.filter { digit -> digit in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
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
                        messageIsError = result != PinCheckResult.Success
                        message = when (result) {
                            PinCheckResult.Success -> {
                                if (!configured) onPinCreated()
                                "PIN " + (if (configured) "changed" else "lock enabled") + " successfully."
                            }
                            PinCheckResult.Incorrect -> if (configured && newPin == confirmation) {
                                "Current PIN is incorrect."
                            } else "PINs do not match."
                            is PinCheckResult.Locked -> "Too many attempts. Try again in ${(result.remainingMs / 1000L).coerceAtLeast(1L)} seconds."
                            PinCheckResult.NotConfigured -> "No PIN is currently configured."
                            PinCheckResult.KeyUnavailable -> "Android Keystore could not verify or save the PIN. The existing lock has not been intentionally bypassed."
                            PinCheckResult.InvalidNewPin -> "Enter exactly six digits for the new PIN."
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
                        if (biometricAvailable) "Strong biometric authentication is available. When enabled, Private Space prompts automatically when you reopen the locked app; you can also use the biometric button."
                        else "No enrolled strong biometric is currently available. You can continue using your PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            message = onSetBiometric(currentPin, !biometricEnabled)
                            messageIsError = message != null
                            if (message == null) currentPin = ""
                        },
                        enabled = currentPin.length == PinLockPolicy.PIN_LENGTH &&
                            (biometricAvailable || biometricEnabled)
                    ) {
                        Text(if (biometricEnabled) "Disable biometric unlock" else "Enable biometric unlock")
                    }
                }
                message?.let {
                    Text(
                        it,
                        color = if (messageIsError) MaterialTheme.colorScheme.error else Mint,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    "If the Keystore key becomes unavailable, the app will not silently reset the PIN. Do not uninstall the app or clear its data while relying on this lock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Scope: this protects entry through the Private Space interface. It is not an Android-wide app lock and does not block every external intent, notification or system launch route.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Violet, modifier = Modifier.size(44.dp))
        Text("Private Space locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Enter your six-digit PIN to continue.")
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { digit -> digit in '0'..'9' }.take(PinLockPolicy.PIN_LENGTH); message = null },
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
        if (onBiometricUnlock != null) {
            Button(onClick = onBiometricUnlock) { Text("Unlock with biometrics") }
        }
        biometricMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun SettingsScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Profile management, recording controls, appearance and privacy settings will be added in upcoming phases.")
        Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
            Text(
                "Screen recording is off and unavailable in this scaffold. When implemented, each session will require Android system consent.",
                modifier = Modifier.padding(18.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
