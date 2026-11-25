# Architecture and Platform Constraints

## 1. Platform model
Private Space is a Device Policy Controller (DPC) / launcher companion designed around Android managed work profiles. The OS profile boundary provides separate per-profile app data and profile-scoped installations. Profile-owner status is established during supported Android provisioning; ordinary app code cannot silently elevate itself.

Feature-detect managed user support and check provisioning eligibility. Provisioning is visible and system-controlled; it may be restricted by device policy, existing accounts, device state or OEM implementation.

### Critical distinction
- Managed work profile: OS-level profile and app-data separation; primary architecture.
- App-private vault: protects only data owned by Private Space; cannot isolate arbitrary third-party apps.
- Virtualized app runner: experimental alternative on `experiment/virtual-container`; not approved for production. Compatibility, security and distribution risks are substantial. Never represent it as equivalent to Android's profile sandbox.

## 2. Suggested source layout
```text
app/src/main/java/<namespace>/
  PrivateSpaceApp.kt
  MainActivity.kt
  core/{design,navigation,platform,security,common}/
  data/{profile,apps,settings,recording}/
  domain/{model,repository,usecase}/
  feature/{onboarding,dashboard,appcatalog,launcher,lock,recording,settings}/
  admin/PrivateSpaceDeviceAdminReceiver.kt
app/src/main/res/{drawable,mipmap,values,xml}/
docs/
gradle/libs.versions.toml
```
Start as one app module with clear package boundaries; add Gradle modules only when justified.

## 3. Technology
- Kotlin, coroutines and Flow.
- Jetpack Compose, Material 3 and adaptive libraries.
- Navigation Compose, Lifecycle/ViewModel.
- AndroidX Biometric and Android Keystore.
- DataStore for non-secret preferences; Room only if structured persistence warrants it.
- WorkManager only for deferrable work, never to bypass background restrictions.
- MediaProjection + MediaCodec/MediaRecorder after capture requirements are evaluated.
- Gradle Kotlin DSL and version catalog.
- JUnit, coroutine tests, Compose UI and device instrumentation tests.
- ktlint or Detekt and dependency/security checks in CI.

Pin stable versions verified at implementation time, not preview versions by assumption.

## 4. Core components

### ProfileProvisioningManager
- Detect FEATURE_MANAGED_USERS.
- Check DevicePolicyManager.isProvisioningAllowed.
- Build supported provisioning intent with DPC component/package and required extras.
- Launch through Activity Result APIs.
- Explain profile-owner setup constraints.
- Handle cancellation and lifecycle recovery.
- No hidden API/reflection.

### ProfileStateRepository
Expose typed states: Unsupported, NotProvisioned, Provisioning, Active, Paused, Unavailable, RemovalPending and Error(reason). Observe using public APIs and lifecycle/broadcast events; avoid polling.

### ProfileAppRepository
- Query permitted package metadata.
- Resolve profile launch intents using supported APIs.
- Use supported cross-profile, PackageInstaller and Managed Google Play flows.
- Preserve personal/work copy distinction.
- Handle split APKs; installed apps may comprise multiple splits.
- Handle app incompatibility and policy restrictions.

### AuthenticationRepository
- Store a salted, memory-hard PIN/pattern verifier or protect a key with Android Keystore; use a reviewed crypto design.
- Use BiometricPrompt with device credential fallback as supported.
- Keep secrets in memory only briefly.
- Never persist raw PIN or pattern coordinates.
- Rate-limit attempts and define explicit reset/recovery.

### RecordingController
- Request MediaProjection through system consent.
- Start foreground service with correct type and required permissions.
- Detect projection revocation.
- Show persistent notification and in-app recording state.
- Save only through MediaStore/SAF.
- Release projection, encoder, display and file resources on every terminal path.
- Respect FLAG_SECURE and protected content.

### SettingsRepository
DataStore for non-secret preferences. Do not store credentials in plaintext. Keep analytics off by default and never report package lists or sensitive usage.

## 5. App installation/import constraints
"Import from main space" means add/install an app into the managed profile, not copy its private data.
Evaluate:
1. Managed Google Play and managed-profile app catalog.
2. Public, supported profile-owner installation APIs.
3. User-selected APK flow with PackageInstaller system confirmation when allowed.

Do not promise arbitrary app cloning. Package visibility rules apply; Play account state and OEM policy differ; users may need to sign in again. Some apps restrict managed profiles or rely on integrity/licensing checks.

## 6. Launcher-lock limitations
The PIN/pattern/biometric gate protects access through Private Space UI. It is not automatically an OS-enforced app lock. Notifications, external intents, widgets, recents or system UI may expose launch routes depending on profile policy and OEM behaviour. Evaluate supported profile-owner controls without interfering with personal profile. State the actual guarantee in the UI.

Biometric unlock is backed by a separate non-exportable Android Keystore HMAC key configured for per-operation `BIOMETRIC_STRONG` authentication. The app passes an initialized `BiometricPrompt.CryptoObject` to the system prompt and accepts authentication only after the returned MAC operation completes over a fresh random challenge. The key is invalidated when biometric enrollment changes. If it becomes unavailable, the app disables biometric convenience unlock and retains the app PIN as the recovery route. Whether the Keystore implementation is hardware-backed depends on the device; this must be verified on target devices.

## 7. Screen capture constraints
MediaProjection is user-consented capture, not covert recording. Verify current platform/target SDK requirements:
- Correct foreground-service type and permission.
- User-initiated start and system consent for each session as required.
- Do not reuse tokens/sessions contrary to platform rules.
- Persistent notification and clear stop affordance.
- Stop on projection callback and release resources.
- Respect secure surfaces; no bypass.

## 8. Permissions and manifest review
Potential permissions/components depend on implementation and target SDK:
- FOREGROUND_SERVICE.
- FOREGROUND_SERVICE_MEDIA_PROJECTION for modern target SDKs.
- POST_NOTIFICATIONS on Android 13+ as applicable.
- DPC receiver and metadata for provisioning.
- No broad storage permission; use MediaStore/SAF.
- No Accessibility Service; not required for this product.
- Avoid QUERY_ALL_PACKAGES unless the feature qualifies and Play approval/policy allows it; prefer package visibility declarations and managed-profile APIs.

Every component must have explicit exported settings, protected exported receivers/services and validated incoming intents.

## 9. Data flow
```text
Compose UI
  -> ViewModel (StateFlow + user intents)
  -> Use cases
  -> Repositories
      -> ProfileProvisioningManager -> DevicePolicyManager / system provisioning UI
      -> ProfileAppRepository -> PackageManager / LauncherApps / PackageInstaller / Play
      -> AuthenticationRepository -> BiometricPrompt / Keystore
      -> RecordingController -> MediaProjection / foreground service / MediaStore
      -> SettingsRepository -> DataStore
```

## 10. Domain errors
UnsupportedDevice, ProvisioningNotAllowed, AlreadyManaged, UserCancelled, ProfilePaused, AppNotInstalledInProfile, AppNotLaunchable, InstallRequiresUserAction, AppNotCompatible, CapturePermissionDenied, CaptureRevoked, StorageAccessDenied, BiometricUnavailable and AuthenticationLockedOut.

Log only coarse redacted diagnostics. Avoid package names and identifiers unless a user explicitly exports a disclosed diagnostic report.

## 11. Security checklist
- [ ] Profile-owner lifecycle verified on Android 11, latest release and at least two OEM families.
- [ ] No hidden APIs, reflection or root dependency.
- [ ] No remote executable download/dynamic loading.
- [ ] Package visibility justified.
- [ ] Exported components reviewed.
- [ ] PIN/pattern verifier protected, salted and KDF-derived.
- [ ] Keystore lifecycle and recovery documented.
- [ ] Biometric fallback and lockout tested.
- [ ] Recording requires consent, foreground notification and visible state.
- [ ] FLAG_SECURE surfaces respected.
- [ ] Scoped storage used.
- [ ] Logs/crash reports redact sensitive values.
- [ ] Profile removal/data-loss warning validated.
- [ ] Threat model covers lock bypass surfaces.
- [ ] Google Play policy checked before submission.

## 12. Experimental virtual-container architecture

The `experiment/virtual-container` branch evaluates a guest-app runtime such as a maintained BlackBox-family engine. This is an alternative execution model, not an extension of the Android managed-profile security boundary.

The Compose app and authentication layer must depend only on the `VirtualContainerEngine` contract. Engine-specific APIs, package-manager hooks, process stubs and native libraries must remain behind an adapter. The contract uses engine-owned guest IDs and must not expose virtual identities as Android `UserHandle` or kernel UIDs.

Current implementation status:
- Contract and explicit SAF APK/split-APK source types are present.
- Guest metadata validation and a pure runtime transition policy are present.
- The default unavailable adapter fails closed.
- No real engine implementation is integrated.

The engine must not be approved until it passes source/licence review, independent build validation, repeatable multi-instance data-separation tests, lifecycle/crash tests and physical-device compatibility tests. A userspace virtual container may share the host process identity, UID, permissions and filesystem authority; these properties must be measured and disclosed. App-private directory separation alone is not equivalent to an OS-enforced sandbox.

Distribution is a gating architecture decision. Some BlackBox-derived runtimes rely on hidden APIs and a legacy target SDK. If a selected engine cannot operate under current Play requirements, the product must be treated as a sideload-only build unless a compliant alternative is engineered. Do not silently lower target SDK or broaden storage permissions to make a candidate work.
