# Development Progress

Persistent hand-off point. Read this file before continuing and update it with every meaningful change.

## Snapshot
- Project: Private Space
- Repository: https://github.com/mhmdeve/private_space
- Branch: `main` (PR #1 merged); `experiment/virtual-container` is retained as a historical working branch.
- Current phase: Isolated BlackBox runtime prototype; production Work Profile app remains the fallback until physical-device isolation and lifecycle gates pass.
- Last updated: 2026-11-25
- Current delivery: Debug APKs are uploaded as GitHub Actions artifacts only (14-day retention); no GitHub Release publishing.
- Latest mainline merge: `3d4a9e21bf187961ddb7c724e9a38f30b585fe42` (PR #1 merged).
- Latest implementation: automatic opt-in biometric unlock; user-approved APK import in managed profile; personal-app APK export/share for single-APK packages; adaptive themed icon and Android 12+ dynamic UI colour.
- The managed-profile implementation remains the functioning baseline on main. BlackBox is now integrated only into a separate experimental prototype module; it is not yet part of the production app.

## Phase tracker
| Phase | Scope | Status |
|---|---|---|
| 0 | Product definition, feasibility, architecture, UX and roadmap | Complete |
| 1 | Android scaffold, dependencies, CI and app shell | Complete (CI green; wrapper remains) |
| 2 | Managed-profile provisioning and lifecycle | In progress (CI green; physical-device validation pending) |
| 3 | App discovery, add/import, launcher and Play Store routes | In progress (personal APK export/share and managed-profile APK installer implemented; split APKs still use Play Store) |
| 4 | PIN, pattern, biometric and secure storage | In progress (automatic biometric prompt added; CI green; physical-device validation pending) |
| 5 | Optional consent-based screen recording | Not started |
| 6 | Settings, accessibility and UI polish | Not started |
| 7 | Security, OEM compatibility and performance | Not started |
| 8 | Google Play release readiness | Not started |

## Completed
- [x] Product, architecture, UX and roadmap documentation.
- [x] Kotlin, Compose and Material 3 scaffold.
- [x] API 30 minimum SDK and app shell with Space/Add apps/Security/Settings.
- [x] GitHub Actions build/test workflow.
- [x] Publish the debug APK as a direct `.apk` asset on a rolling GitHub prerelease (`debug-latest`); no user-facing ZIP artifact.
- [x] Removed redundant Kotlin Android plugin for AGP built-in Kotlin.
- [x] Removed obsolete `kotlinOptions` DSL under AGP built-in Kotlin.
- [x] Green CI build, unit tests and lint (runs #15–#30; run #30 validated commit `3ecb34c`).
- [ ] Add Gradle wrapper and validate a clean checkout.
- [x] Adaptive launcher icon with Android 13+ monochrome themed icon; Android 12+ dynamic colour scheme.

## Toolchain decisions
- AGP 9.5.1, Gradle 9.6.0, Kotlin Compose plugin 2.4.20.
- Compose BOM 2026.09.00, compile/target SDK 37, min SDK 30.
- JDK 17.
- AGP 9 built-in Kotlin remains enabled; do not reapply `org.jetbrains.kotlin.android`.
- Android managed work profile is the only planned arbitrary-app data isolation model.

## Architecture and safety constraints
- Work-profile provisioning must be user-visible and system-approved. Ordinary apps cannot silently grant themselves profile-owner status.
- An app added to the managed profile is a fresh installation; personal app private data and credentials are not copied.
- Use supported PackageManager, LauncherApps, PackageInstaller and Managed Google Play flows only.
- Launcher PIN protects entry through the Private Space interface, not every OS launch route. PIN verifier uses Android Keystore HMAC; raw PIN is not persisted.
- Screen recording must be user-started, MediaProjection-consented, visibly active, foreground-notification-backed and stoppable. Respect secure surfaces.
- No root, hidden APIs, silent installs, Play Integrity bypass, accessibility abuse or covert recording.

## Known blockers
- Device/OEM/profile policy can prevent provisioning; validate on physical devices.
- Work-profile app and Play Store availability varies.
- DPC receiver, provisioning preflight, explicit system provisioning launch, profile lifecycle reader, launchable-app discovery, cross-profile app launch, managed Play Store launch and real app-icon loading/rendering are implemented and CI-validated. PIN setup/change, Keystore verifier, foreground relocking, exponential throttling and CryptoObject-bound biometric unlock are implemented. Lockout now uses elapsed realtime and restarts the active window after reboot; ASCII-only PIN validation is enforced. Pattern lock, secure key recovery and physical-device validation remain pending.
- CI run #9 failed before compilation because AGP 9.6.0 could not be resolved. The stable AGP/Gradle pins were corrected to 9.5.1/9.6.0.
- CI run #12 resolved AGP and dependencies but failed due to a missing `weight` import.
- CI run #13 (ID 45403168773) failed because `androidx.compose.foundation.layout.weight` was imported as a top-level extension. The import was removed.
- CI run #14 (ID 45407508534) then failed at `MainActivity.kt:157`: the `LazyVerticalGrid` `Modifier.weight(1f)` call is in `SpaceHome`, which was a regular composable function and therefore did not inherit the caller's `ColumnScope`. The `Spacer(Modifier.weight(1f))` call is valid because it is inside the `Row` content lambda.
- Correct structural fix: declare `SpaceHome` as `ColumnScope.SpaceHome`; it is called from the parent `Column` content lambda, so the grid's weight modifier now has the required scope. Do not add a top-level `weight` import.
- CI runner currently installs Gradle directly; wrapper still needs to be added.

## Session log

### 2026-11-24 — Phase 1: scaffold and CI diagnosis
- Initial project scaffold, Compose navigation shell, version catalog, app manifest/resources, unit test and CI workflow.
- Earlier CI found AGP 9 built-in Kotlin plugin conflict and legacy `kotlinOptions` DSL incompatibility; corrected in commits leading to `715ece25067177c710dad75a3cc59c258426db15`.
- CI run #9 (ID 45398467688) failed because AGP 9.6.0 could not be resolved. Stable AGP 9.5.1 and Gradle 9.6.0 were selected.
- CI run #12 (ID 45401893926) failed at `MainActivity.kt:157` because `Modifier.weight` was unresolved.
- CI run #13 (ID 45403168773) failed at `MainActivity.kt:19` and `:158`: the attempted top-level `weight` import is invalid.
- CI run #14 (ID 45407508534) confirmed the remaining call at `MainActivity.kt:157` was outside a `ColumnScope`.
- Fix in the current change: add the `ColumnScope` import and make `SpaceHome` a scope extension. This provides a valid scope for the grid weight modifier; the spacer remains in the Row scope.
- Not done: successful APK build, tests, lint, wrapper, profile implementation.
- Next action: verify the next CI run. If Kotlin compiles, address any subsequent test/lint errors before Phase 2.

### Full source audit — 2026-11-24
- Reviewed the complete repository tree and all Kotlin source, Gradle configuration, manifest/resources, test source and CI workflow.
- Confirmed the compile failure is a scope error, not a missing dependency or missing top-level import.
- `MainActivity.kt` contains two `weight(1f)` calls: one inside `Row` content (valid RowScope), and one on the grid inside `SpaceHome`. The latter is now given the enclosing `ColumnScope` by making `SpaceHome` a scope extension.
- Existing unit test is only a constant-to-itself assertion and provides no meaningful application coverage; replace it with real tests as implementation introduces testable logic.
- No workflow was triggered during the source audit. The scope correction is prepared for a reviewed commit; it must still pass CI before being considered validated.

### 2026-11-24 — Phase 1 passed; Phase 2 started
- CI run #15 (ID 45408393231) passed on commit `b7d363b01e33aa388468dcc8087827669cf791c1`. APK assembly, unit tests and Android lint all succeeded.
- Started Phase 2 with a DPC `DeviceAdminReceiver`, admin metadata, managed-user feature detection, `DevicePolicyManager.isProvisioningAllowed` preflight, and a user-triggered `ACTION_PROVISION_MANAGED_PROFILE` system flow.
- Added explicit UI explanations for unsupported devices, blocked provisioning and unavailable system UI. The app does not report profile creation merely because the provisioning activity returns `RESULT_OK`.
- Replaced the placeholder constant assertion with four unit tests covering provisioning-readiness decisions.
- Official Android DPC guidance identifies `ACTION_PROVISION_MANAGED_PROFILE` as the DPC-first work-profile route; the system creates the work profile, copies the DPC into it and assigns profile-owner status. Physical-device verification remains required.
- Remaining Phase 2 work: observe successful provisioning from the primary profile, detect profile presence/paused/removed states, add lifecycle handling and test on Android 11+ and multiple OEMs.

### 2026-11-24 — Phase 2: profile lifecycle detection
- CI run #16 (ID 45409389621) passed on commit `35325af68e9e6c3771efd974c04dc7b477e378c6`; APK assembly, unit tests and Android lint succeeded.
- Added a lifecycle repository using public `LauncherApps.getProfiles()`, `LauncherApps.getApplicationInfo()`, `Process.myUserHandle()` and `UserManager.isQuietModeEnabled()` APIs to inspect the app's own DPC copy in an associated profile.
- UI refreshes profile state on activity resume and distinguishes not provisioned, active, paused, profile unavailable and unknown states. No cross-profile private app data is accessed.
- Added five pure unit tests for profile-state mapping.
- API reference: LauncherApps profiles and per-user application info; UserManager quiet-mode state. Profile detection must still be tested on physical devices and across OEMs.

### 2026-11-24 — Phase 2: enable profile after provisioning
- Android API review found a required DPC lifecycle step: the newly provisioned managed profile remains hidden until the profile owner calls `DevicePolicyManager.setProfileEnabled`.
- Added the `ACTION_PROFILE_PROVISIONING_COMPLETE` receiver action and callback. The callback verifies this package is the profile owner before enabling the profile; failures are logged without exposing identifiers or data.
- Added a package-visibility query for the managed-profile provisioning action so the preflight resolver can discover its system handler on Android 11+.
- Hardened profile inspection for `PackageManager.NameNotFoundException`.
- Physical-device provisioning remains mandatory before claiming the workflow works end to end.

### 2026-11-24 — Phase 2 CI confirmation
- CI run #17 (ID 45410195486) passed APK assembly, unit tests and Android lint on `5564226553970e8c253beb9a5e98581e06cce697`.
- CI run #18 (ID 45410395406) passed APK assembly, unit tests and Android lint on `bc7e43d0555678cb857a69f9eec8571369a6f7b9`.

### 2026-11-24 — Phase 3: app discovery and launch implementation
- Added profile-scoped launcher activity discovery with `LauncherApps.getActivityList`, limited to the secondary profile where this DPC package is installed.
- Added launch through `LauncherApps.startMainActivity` for the discovered component and associated profile user.
- Replaced the hard-coded empty app tile with a real list/grid of launchable apps and explicit launch actions.
- The UI explains that personal-profile apps do not appear automatically and that app installation into the managed profile is not yet implemented.
- This code must pass CI and be exercised on a physical managed-profile device; package visibility and OEM launcher behavior can differ.

### 2026-11-24 — Phase 3 implementation review
- Removed the manager app itself from the list of launchable user apps.
- Profile-state inspection now verifies the DPC package in the associated profile instead of assuming the first secondary profile is the Private Space profile.
- UI no longer offers a duplicate provisioning action when a profile already exists; status label reflects the current profile state.
- These changes are source-reviewed; CI is the next validation gate.

### 2026-11-24 — Phase 3: managed Play Store entry point
- Verified CI run #20 (ID 45411369902) on commit `4ea719efba5d214d6c0e6643dc7ca5738a297432`: debug APK assembly, unit tests and Android lint all passed.
- Added `ManagedProfileRepository.openManagedPlayStore()`: locates the managed profile, refuses to launch while quiet mode is enabled, resolves the Play Store activity inside that profile, and launches it through `LauncherApps.startMainActivity`.
- Added the `com.android.vending` package visibility declaration and an Add apps screen button labelled “Browse work Play Store”.
- Added user-visible feedback when Play Store is missing, blocked or unavailable. Installation remains user initiated inside Play Store; there is no silent install and no personal-profile data migration.
- Returning to Private Space triggers the existing `onResume` refresh, so the app catalogue is re-read after the user installs an app and returns.
- The Play Store source changes are committed separately and must pass a new CI run. Availability and installation behavior still require physical-device testing; Managed Google Play may be absent or restricted by OEM/admin policy.

### 2026-11-25 — Phase 3: real app icons
- Verified CI run #25 (ID 45446765973) on commit `079f072c84597f5bad0c86bd60741bad787e75c2`: debug APK assembly, unit tests and Android lint passed.
- Extended `ManagedAppEntry` with a bitmap icon loaded from each `LauncherActivityInfo.getBadgedIcon(0)` in the managed profile. The conversion caps the largest dimension at 192 px and falls back safely if icon loading fails.
- Updated the home launcher grid and Add apps list to render the app's actual profile-badged icon, retaining the generic icon fallback.
- The icon changes are committed but still need a fresh CI run and physical-device rendering verification.

### 2026-11-25 — Phase 3: app icon CI validation
- CI run #26 (ID 45537066331) passed APK assembly and unit tests; its lint/cleanup was still running when checked.
- CI run #27 (ID 45537079819) passed APK assembly, unit tests and Android lint for the real-icon implementation.
- CI run #28 (ID 45537096116) passed APK assembly, unit tests and Android lint on the latest documentation-updated commit `e72ca5ef7771a73413942c8e5dc3315df9222d07`; workflow cleanup was still finishing at last check.
- Real app icons now load through `LauncherActivityInfo.getBadgedIcon(0)`, are bounded to 192 px during bitmap conversion, and render in the launcher grid and Add apps list. A generic icon remains as a fallback.
- Still required: physical-device validation of managed-profile icon retrieval and Play Store availability.
- Next implementation phase: secure launcher authentication (PIN verifier protected by Android Keystore, throttling, and AndroidX BiometricPrompt), with clear disclosure that the launcher gate is not an OS-wide lock.

### 2026-11-25 — Phase 4: PIN lock foundation
- Added a six-digit PIN policy and a pure exponential lockout schedule: five failures trigger 30 seconds, then the duration doubles up to 15 minutes.
- Added Android Keystore HMAC-SHA-256 verification with a random 256-bit salt. The raw PIN is never persisted; the verifier and salt are stored in app-private preferences, and verifier comparison uses `MessageDigest.isEqual`.
- Added PIN creation/confirmation and a dedicated unlock screen. The app relocks when the activity leaves the foreground (`onStop`).
- Added unit tests for PIN validation and lockout schedule.
- Security boundary: this gates the Private Space UI only; it is not an OS-wide app lock.

### 2026-11-25 — Phase 4: authenticated PIN change and biometric unlock
- Added PIN change requiring the current PIN to verify successfully before a new PIN is written. New PIN confirmation is required; new salt and HMAC verifier replace the old values; raw PIN is never persisted.
- Added strong-biometric convenience unlock using a separate non-exportable Android Keystore HMAC key and a per-operation `BIOMETRIC_STRONG` CryptoObject. The six-digit app PIN remains the fallback.
- Biometric unlock is opt-in and enabling/disabling it requires the current app PIN. Physical-device validation remains pending.

### 2026-11-25 — Phase 3/4: biometric access and APK import
- Added a managed-profile-only APK import screen using Android's Storage Access Framework. Installation is handed to Android's user-visible package installer; no silent installation.
- Added discovery of launchable non-system apps in the personal profile. Eligible single-file APKs can be exported and shared through Android's share sheet to the Private Space copy in the Work profile.
- Split-APK apps remain on the managed-profile Play Store path; complete split-APK import needs a future PackageInstaller session flow.
- Added adaptive launcher artwork and Android 13+ monochrome themed icon; Compose UI uses Android 12+ dynamic colour schemes.
- `REQUEST_INSTALL_PACKAGES` requires Google Play policy review before a Play release.

### 2026-11-25 — Virtual container experiment started
- Created `experiment/virtual-container`; main remains unchanged as rollback baseline.
- Added a runtime-independent `VirtualContainerEngine` contract, APK/split-APK models, guest identity and state transitions, plus a fail-closed unavailable engine.
- Added unit tests for guest identity and lifecycle transition validation.
- Candidate review rejected premature integration of engines requiring all-files access, target SDK 28, hidden API bypass or unresolved licensing.
- No guest APK had been launched and no physical isolation test had been performed at this stage.

### 2026-11-25 — Virtual container candidate CI and security audit
- Candidate build succeeded independently and produced ARM64, ARMv7 and universal evaluation APKs; compilation was not treated as runtime evidence.
- Audited candidate storage and native code. No all-files access, target-SDK downgrade, hidden API bypass or wholesale manifest/native integration is permitted in production.
- Expanded `VirtualContainerContractTest` with invalid package/label cases and lifecycle-transition rejection tests.
- Decision: keep the engine contract fail-closed and do not merge candidate source into the production app until physical isolation and native/security gates pass.

### 2026-11-25 — Mainline promotion and launcher identity refresh
- Merged PR #1 from `experiment/virtual-container` into `main` with merge commit `3d4a9e21bf187961ddb7c724e9a38f30b585fe42`.
- Promoted artifact-only Android CI, fail-closed virtual-container contracts, expanded tests and candidate security audit notes.
- Redesigned adaptive launcher foreground as a shield-and-vault mark with matching monochrome themed icon.
- BlackBox candidate source, manifest, native libraries and permissions remain excluded from main.

### 2026-11-25 — BlackBox runtime prototype branch started
- Created `experiment/blackbox-runtime` from green mainline. Main remains unchanged.
- Pinned `Black00Z/Blacks-BlackBox` at `40282a7bf4500948cfd598fc67e6e63114b26dd9`.
- Added isolated `:blackbox-prototype` linking upstream `:Bcore`, `:black-reflection` and `:compiler`; no BlackBox code/native hooks enter production `:app`.
- Implemented bootstrap sequence: `closeCodeInit`, `onBeforeMainApplicationAttach`, `doAttachBaseContext`, `onAfterMainApplicationAttach`, `doCreate`.
- Added SAF APK import, guest enumeration, launch and stop; added `:guest-probe` writing a UUID marker in private `filesDir`.
- Added APK permission allowlist and ARM64/ARMv7 native-library verification to CI.
- No guest runtime, data separation or lifecycle behavior has been physically validated. Work Profile remains fallback.
- Prototype instructions: `docs/BLACKBOX_RUNTIME_PROTOTYPE.md`.

### 2026-11-25 — BlackBox SDK 37 build failure and compatibility patch
- Android CI run #166 (ID `45632339938`) successfully set up JDK 21, Android 37 preview SDK/Build Tools, NDK 29 and the pinned BlackBox checkout.
- Production `:app:assembleDebug` completed successfully. The prototype build then failed compiling upstream `Bcore`: three references to `Context.FINGERPRINT_SERVICE` in `IFingerprintManagerProxy.java` are unavailable in Android SDK 37.
- Updated `scripts/checkout-blackbox-runtime.sh` in commit `d64c470cbbab8b89cdb58b2f120effcd14081340` to apply an exact three-occurrence replacement with the stable service name string `"fingerprint"`. The patch aborts if the upstream source no longer matches the expected three references.
- Existing AGP 9 AIDL packaging rewrite remains pinned and unchanged. Upstream revision remains immutable; the patch is applied only to the ignored CI checkout.
- Next gate: verify the new CI run. It must build all three APKs, pass permission/native ABI verification, upload artifacts, pass unit tests and lint. No physical guest launch or data isolation is claimed yet.
