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
- Fix in the current change: add the `ColumnScope` import and make `SpaceHome` a `ColumnScope` extension. This provides a valid scope for the grid weight modifier; the spacer remains in the Row scope.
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
- Next: test provisioning and lifecycle on hardware; then implement app discovery/installation through supported profile APIs. Do not add broad package visibility permissions or attempt to copy app data.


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
- Added unit tests for PIN validation and lockout schedule. CI run #33 is pending for commit `09d5658f20e52038dcc9f6f0d9bb752a7f5649cd` and will be re-run by the test/documentation follow-up.
- Security boundary: this gates the Private Space UI only; it is not an OS-wide app lock. Keystore invalidation recovery, PIN change, pattern, biometrics, UI lifecycle edge cases and physical-device verification remain outstanding.


### 2026-11-25 — Phase 4: authenticated PIN change
- CI run #37 passed APK assembly, unit tests and lint on `12ef424b0b3e6685c36f27b596488f85ac828348`.
- Added PIN change requiring the current PIN to verify successfully before a new PIN is written. New PIN confirmation is required; failed current-PIN checks continue through the existing lockout policy.
- The update writes a fresh random salt and replaces the HMAC verifier; it does not export or persist the raw PIN. If Keystore access fails, the app reports the failure rather than silently resetting the lock.
- The new PIN-change UI and result-state handling are committed; CI is pending on the latest commit.
- Remaining: BiometricPrompt, pattern lock, recovery UX for a genuinely invalidated Keystore key, and physical-device/lifecycle validation.


### 2026-11-25 — Phase 4: biometric unlock implementation
- CI run #42 passed APK assembly, unit tests and Android lint on commit `485caf7e1afa10152fe832981136a8e1b75c998a` before the biometric changes.
- Added AndroidX Biometric and Fragment dependencies plus the `USE_BIOMETRIC` permission. MainActivity now uses FragmentActivity for the BiometricPrompt API.
- Added a strong-biometric unlock action when the device has an enrolled strong biometric. The user can always choose the six-digit Private Space PIN instead; device credential is not substituted for the app PIN.
- Enabling or disabling biometric unlock requires the current app PIN. The preference stores only an enabled flag; no biometric templates or biometric data are accessed or stored by the app.
- Follow-up: biometric unlock now uses a separate non-exportable Android Keystore HMAC key configured for per-operation BIOMETRIC_STRONG authentication. BiometricPrompt.CryptoObject carries the initialized MAC; the app only unlocks after the authenticated MAC operation completes. The biometric key is invalidated when biometric enrollment changes. If the key is missing, invalidated or unusable, biometric convenience unlock is disabled and the app PIN remains the recovery path. Keystore hardware backing varies by device; this is not yet physically validated. Pattern lock, stronger key-recovery UX, lifecycle/reboot tests and physical-device validation remain pending.
- The new source changes have been committed and CI is the next validation gate.


### 2026-11-25 — Phase 4: cryptographically bound biometric unlock
- Confirmed CI run #43 (ID 45543003060) passed APK assembly, unit tests and Android lint on commit `a14d72b351d1dfc56816d91108b76c1f1d217ba2` for the initial BiometricPrompt integration.
- Replaced callback-only biometric acceptance with a separate Android Keystore HMAC key configured for per-operation `BIOMETRIC_STRONG` authentication. The key is non-exportable and invalidated on biometric enrollment changes.
- The unlock flow passes an initialized HMAC `CryptoObject` to BiometricPrompt and accepts success only after the returned authenticated MAC completes over a fresh random challenge.
- Enabling/disabling remains gated by the current app PIN. If the biometric key is missing, invalidated or unusable, the convenience unlock is disabled and the app PIN remains available; no automatic PIN reset occurs.
- This implementation still requires CI and physical-device validation, including biometric enrollment changes, key invalidation, cancellation, lockout and fallback.


### 2026-11-25 — Downloadable APK and lockout hardening
- CI run `45544022679` passed APK assembly, unit tests and lint on `d402d58dd2651490247cfc81072824a2972c54d7`, confirming the biometric CryptoObject implementation.
- Updated `.github/workflows/android.yml` to upload `app/build/outputs/apk/debug/*.apk` as `private-space-debug-apk-<commit-sha>` after the build/test/lint steps. Artifacts are retained for 14 days and are uploaded even if tests or lint fail, provided the APK was built.
- Replaced wall-clock PIN lockout deadlines with `SystemClock.elapsedRealtime()` plus Android's boot count. Clock changes during a boot no longer shorten a lockout; if the device reboots during an active lockout, the full remaining lockout duration is restarted conservatively.
- Added pure policy tests for same-boot expiry, reboot restart and ASCII-only PIN digits; updated PIN input fields to accept ASCII digits only.
- Current code, tests and workflow changes are committed; the new CI run must pass before treating this work as validated. Physical-device tests remain required.


### 2026-11-25 — Direct APK distribution
- CI run #65 (ID `45546087007`) completed successfully on `e0a6a915e882c317e752368ddf9659239c28c71f`: debug APK assembly, unit tests and Android lint all passed.
- Replaced the Actions ZIP artifact upload with a GitHub prerelease asset published directly as `app-debug.apk` under the rolling `debug-latest` prerelease. The release action overwrites the prior APK so the same direct download URL always points to the newest successful main-branch build.
- Release publishing runs after build, tests and lint, on main pushes and manual workflow dispatch; pull requests do not publish public release assets.
- The workflow change is committed separately and must pass CI before the direct download is considered available. The debug APK remains a test build, not a production-signed release.

### 2026-11-25 — Phase 3/4: biometric access and APK import
- CI run #69 (ID 45558891728) passed APK assembly, unit tests, Android lint and direct APK release publishing on commit b76a5e7b6dd22e736ea560ad68b98b3fefe04bb4.
- Biometric unlock remains an explicit opt-in authenticated by the current app PIN and a per-use Android Keystore HMAC CryptoObject. When enabled, the app now requests a biometric check automatically on reopening a locked session; the PIN remains available if the user cancels or biometric authentication is unavailable.
- Added a managed-profile-only import screen using Android's Storage Access Framework. APK installation is handed to Android's package installer; the app requests the per-profile unknown-app permission only when needed and never silently installs.
- Added discovery of launchable non-system apps in the personal profile. Eligible single-file APKs can be exported to Downloads and sent through Android's share sheet to the Private Space copy in the Work profile. A narrowly scoped DPC cross-profile ACTION_SEND filter permits APK MIME shares. The managed-profile helper can also register the filter when opened on an existing work profile.
- Split-APK apps are explicitly excluded from single-file export and should be installed through the managed-profile Play Store. A future PackageInstaller session flow is needed for complete split-APK import support.
- Added adaptive launcher artwork and Android 13+ monochrome icon for themed icons; Compose UI uses Android 12+ dynamic colour schemes.
- Security and distribution note: REQUEST_INSTALL_PACKAGES is a restricted Google Play permission and requires policy eligibility/review before a Play Store release. APK imports always require Android's user-visible installer confirmation and unknown-source approval where applicable.
- Not yet validated on physical hardware: biometric auto-prompt lifecycle, APK share-sheet cross-profile routing, unknown-source approval in the work profile, package installer confirmation, app refresh after installation and themed icon rendering.
- Next: user test the latest APK on the provisioned device and report any failing screen/result. Then add split-APK PackageInstaller sessions and update the release compliance checklist.


### 2026-11-25 — Virtual container experiment started
- Created branch `experiment/virtual-container`; `main` remains unchanged and remains the rollback baseline.
- Added `docs/VIRTUAL_CONTAINER_EXPERIMENT.md` documenting engine selection, candidate caveats, a physical-device proof-of-concept, security boundaries, release gates and rollback.
- Added a runtime-independent `VirtualContainerEngine` contract, explicit APK/split-APK source models, guest metadata identity, runtime state transitions and an unavailable-engine implementation that fails closed. No UI path claims that virtual guest execution is available before a real engine is integrated.
- Added six unit tests for guest identity validation and runtime transition rules.
- Updated the experimental GitHub Actions trigger to run on this branch while restricting direct APK publishing to pushes on `main`. Experimental builds must never overwrite the public `debug-latest` asset.
- Candidate review: `Black00Z/Blacks-BlackBox` advertises Android 14+/16 hardening, ARM64 validation and .apks import, but its public scope says app compatibility is selective and its repository has a small history. `MaxCloner` has an Apache-2.0 LICENSE and NOTICE describing split-APK changes, but its README explicitly states targetSdk 28 is required for hidden APIs and that it is sideload-only; it also requires broad all-files access and warns the host can observe guest activity. These are significant architecture and privacy constraints, not implementation details to gloss over.
- `BlackBoxReborn` is not selected: its README and LICENSE currently conflict on GPL-3.0 versus Apache-2.0. Do not integrate it until the licensing inconsistency is clarified.
- No candidate engine source has been copied into Private Space, no guest APK has been launched, and no physical-device test has been performed. The new engine interface is scaffolding only.
- Next gate: run CI on this experimental branch, then build the selected candidate independently with its documented JDK/SDK/NDK requirements and record exact build output before integration.


### 2026-11-25 — Virtual container candidate CI passed
- Android CI run #94 (ID `45564727493`) completed successfully on `1f607b97185b8bef46d831760146c10cae461c72`: debug APK build, unit tests and Android lint all passed. The public direct-APK release step was skipped because this is the experimental branch.
- Candidate build run #2 (ID `45564727791`) completed successfully at the same commit. The first attempt had failed only because setup-android@v3 tried to install the deprecated SDK `tools` package; moving to setup-android@v4 and installing the exact SDK/NDK packages explicitly fixed the workflow.
- Candidate artifact `blackbox-candidate-debug-apk` (artifact ID `14999178469`) contains ARM64, ARMv7 and universal debug APKs. It expires 2026-12-02. This is compile/build evidence only; no candidate APK has been installed on a device.
- Inspected the pinned candidate's `BlackBoxCore` API: `doAttachBaseContext`, `launchApk`, `installPackageAsUser` (File/Uri), `getInstalledPackages`, `isInstalled`, `uninstallPackageAsUser`, and guest user management methods are present. This is enough to design an adapter prototype, but initialization/process wiring and lifecycle are non-trivial.
- Important integration concern: candidate launch code checks/requests MANAGE_EXTERNAL_STORAGE on Android 11+ and its README describes this fork as selective app compatibility. The host app's current target SDK 37 and restricted-storage design must not be silently downgraded or expanded to all-files access just to accommodate the engine.
- Artifact inspection confirms native `libblackbox.so` binaries for ARM64 and ARMv7; native code, JNI/reflection hooks, process model and third-party provenance need a security/licence review before adoption.
- Current decision: candidate is buildable, not approved for integration. Do not install it as a user-facing release or copy the whole app project into Private Space. Next work is a focused audit of engine bootstrap/process requirements, all-files-access dependencies, guest identity/data boundaries, native dependencies and third-party notices; then decide whether a constrained adapter is feasible without broad storage access or target-SDK downgrade.
- Links: [Android CI #94](https://github.com/mhmdeve/private_space/actions/runs/45564727493), [candidate build #2](https://github.com/mhmdeve/private_space/actions/runs/45564727791), [experiment branch](https://github.com/mhmdeve/private_space/tree/experiment/virtual-container).


### 2026-11-25 — Virtual engine security and delivery audit
- Rechecked the candidate gate before integration. The pinned Black00Z/Blacks-BlackBox build is reproducible in GitHub Actions, but compilation alone is not evidence of safe guest execution or acceptable Android platform behaviour.
- Source-level decision remains **not approved for integration**: the candidate requests/checks `MANAGE_EXTERNAL_STORAGE` on Android 11+, while the host app deliberately uses SAF/scoped storage and targets SDK 37. No permission expansion or target-SDK downgrade will be introduced to accommodate the runtime.
- Candidate includes native `libblackbox.so` for ARM64 and ARMv7. The runtime's JNI/native hooks and process wiring require a separate attack-surface and provenance review; the current API list is insufficient to prove data separation, identity isolation, or lifecycle safety.
- Existing engine contract remains fail-closed. No candidate code/native library was copied into the app, no guest APK was launched, and no physical-device test is claimed.
- Delivery workflow corrected on this experiment branch: build APK, upload the raw APK(s) through `actions/upload-artifact@v4`, then run unit tests and lint. Removed GitHub Release publishing and write permission. Artifact name includes commit SHA; retention is 14 days. This applies to subsequent runs; it does not retroactively create an artifact for run #114.
- Candidate build artifact from run #3 remains separate and evaluation-only. Current Android app artifact is expected from the new CI run.
- Next gate: verify the workflow run has a successful APK artifact and passing tests/lint. In parallel, inspect candidate native/JNI and storage call sites at the pinned commit; only then consider a narrowly scoped adapter prototype.

### 2026-11-25 — Artifact-only CI verified
- Android CI run #118 (ID `45620223888`) passed all steps on commit `1ecb58a1d8b119cfc721b87b84ff2820aa8a77a5`: debug APK assembly, artifact upload, unit tests and Android lint.
- Actions artifact `private-space-debug-apk-1ecb58a1d8b119cfc721b87b84ff2820aa8a77a5` (ID `15024595895`) uploaded successfully (17,244,212 bytes compressed), expiry 2026-12-09 13:07 UTC. Extracted `app-debug.apk` is 64,196,593 bytes; local SHA-256 `996156eb671194265fe4e56fabbf85e91422fe35c96145bd1715fde136e2ef39`.
- GitHub artifact ZIP SHA-256: `c2b1b34e18c220fdf485055f1237794dd7bb6c33e39423b26e612b9ebb86e586`. APK file identification confirms Android package format.
- Workflow now has read-only repository permission and artifact-only APK delivery; no Release action is configured. CI success does not establish runtime support for virtual guest apps.
- Candidate engine build #6 is still running as of the last check. It is independent evaluation evidence and must not be conflated with the Private Space APK artifact.

### 2026-11-25 — Candidate build confirmed; integration blockers verified
- Candidate workflow run #7 (ID `45620735268`) completed successfully at pinned upstream commit `40282a7bf4500948cfd598fc67e6e63114b26dd9`. All build steps passed and the evaluation-only artifact `blackbox-candidate-debug-apk` (artifact ID `15026686020`, 40,002,095 bytes) was uploaded. This proves reproducible compilation only; it is not an integration or runtime-isolation test.
- Audited upstream build configuration: candidate sets `targetSdkVersion = 28`, `minSdk = 21`, and compile SDK 35. This is incompatible with the host app's target SDK 37 distribution posture unless a substantial compatibility redesign is completed. Do not downgrade the host target SDK.
- Audited `StoragePermissionHelper`: it checks `Environment.isExternalStorageManager()` on Android 11+ and exposes a flow that opens the All files access settings page. Its full-file-access predicate requires that capability plus media/storage permissions. The candidate is therefore not SAF-only and does not meet the current host storage boundary.
- Audited native `BoxCore.cpp`: the engine installs JNI hooks for filesystem/path redirection, VM class loading, Binder, and DEX loading, and includes hidden-API/resource-loading bypass hooks. This is a high-risk compatibility and security boundary; a successful NDK build does not establish correctness or safe isolation.
- Candidate manifest contains broad package visibility and extensive legacy/platform/vendor permissions. The engine's manifest cannot be merged wholesale into Private Space. A permission-by-permission, component-by-component reduction would be required, and hidden-API bypass remains a separate blocker.
- Candidate repository declares Apache License 2.0. Preserve the license and upstream notices if any code is ever reused; audit bundled native dependencies and their individual licences separately before redistribution.
- Expanded `VirtualContainerContractTest` with invalid package/label cases and additional lifecycle-transition rejection tests. Commit: `9b01de3787b94c4e8e1650dac9c55b37fe1d50cc`. CI is triggered by this commit; wait for build, unit tests and lint before marking it validated.
- Decision: do not merge candidate sources, manifest, native libraries or runtime permissions into the app. Continue improving the engine boundary and build an isolated proof-of-concept only after the candidate can operate without broad storage access, legacy target SDK, and unreviewed hidden-API bypasses.


### 2026-11-25 — Mainline promotion and launcher identity refresh
- Merged PR #1 from `experiment/virtual-container` into `main` with merge commit `3d4a9e21bf187961ddb7c724e9a38f30b585fe42`. This promotes the artifact-only Android CI workflow, fail-closed virtual-container contracts, expanded contract tests and candidate security audit notes.
- Redesigned the adaptive launcher foreground as a clean shield-and-vault mark: deep navy background, soft white shield, teal lock body and a dark keyhole. Updated the Android 13+ monochrome themed icon to match the new silhouette.
- The BlackBox candidate source, manifest, native libraries and permissions remain excluded. The candidate workflow failure on the branding branch is separate from the Android app build and does not alter the integration decision.
- Android CI was queued on the merge commit; do not claim the new launcher artwork is build-validated until that run completes.
- APK delivery remains GitHub Actions artifacts only; do not publish APKs in GitHub Releases.


### 2026-11-25 — BlackBox runtime prototype branch started
- Created `experiment/blackbox-runtime` from the green mainline. Main remains unchanged as the working fallback.
- Added a reproducible checkout script pinned to `Black00Z/Blacks-BlackBox` revision `40282a7bf4500948cfd598fc67e6e63114b26dd9`. The upstream checkout is ignored by Git and fetched by CI.
- Added an isolated `:blackbox-prototype` application module that links upstream `:Bcore`, `:black-reflection` and `:compiler`; it does not add BlackBox to the production `:app` module.
- Implemented the upstream Application bootstrap sequence: `closeCodeInit`, `onBeforeMainApplicationAttach`, `doAttachBaseContext`, `onAfterMainApplicationAttach`, and `doCreate`. The runtime adapter disables VPN and remote log destination, and declines All files access requests.
- Added SAF document-picker APK import through `installPackageAsUser(Uri, 0)`, guest package enumeration, launch via `launchApk`, and stop via `stopPackage`.
- Added a separate `:guest-probe` APK. It writes a UUID marker under `filesDir` so the normal installation and virtual installation can be compared for private-data separation and persistence.
- Corrected an earlier overstatement in the candidate audit: upstream `launchApk` checks All files access but, when the lifecycle callback returns false, continues the launch attempt; the SAF Uri installation overload is also present. This permits a limited restricted-storage proof of concept. Apps requiring shared-storage paths may still fail, and broad compatibility is not implied.
- The prototype and guest probe retain target SDK 37. The upstream sample app's target SDK 28 is not copied into either host application; Bcore is consumed as a library module.
- The upstream README describes a selective compatibility scope and its own primary smoke validation includes Work Profile use. Plain-host integration therefore remains a key unproven scenario.
- The prototype manifest uses a manifest-merger remove-all marker for upstream uses-permission declarations and adds a narrow allowlist. This must be verified from the merged manifest and built APK before device installation.
- Android CI now checks out the pinned runtime, uses JDK 21 and NDK 29, builds all three APKs, and uploads them as Actions artifacts only. No Release publishing is configured.
- Status: source prototype authored; CI build, merged-manifest inspection, and physical-device tests are pending. Do not claim guest launch or data separation until verified on hardware.
- Test protocol and constraints: `docs/BLACKBOX_RUNTIME_PROTOTYPE.md`.


### 2026-11-25 — BlackBox prototype CI toolchain correction
- The first prototype CI attempt (#141, run `45630509418`) stopped before source checkout because Android 17 preview is published as SDK package `platforms;android-37.0`, not `platforms;android-37`.
- Updated SDK installation to use channel 3 and the exact Android 17 preview package identifier. The host target/compile SDK remains 37.
- Added the required Android 14+ special-use foreground-service subtype properties to the prototype manifest for the BlackBox daemon services; VPN remains disabled in the prototype.
- The next Actions run must still prove the SDK install, upstream checkout, Bcore native build, APK builds, tests, lint, and the manifest merge.


### 2026-11-25 — First BlackBox integration build failure diagnosed
- Android SDK 37.0 preview installation, NDK 29 installation, and the pinned upstream source checkout all passed in Actions run #154.
- The build then stopped during Gradle configuration because upstream Bcore uses the legacy Groovy call form `aidlPackagedList "…"`; AGP 9 exposes this as a mutable collection property on LibraryExtension.
- Updated the pinned-checkout setup script to rewrite only those two declarations to `aidlPackagedList.add("…")`, preserving the same AIDL packaging entries without changing AGP or target SDK.
- The next CI run must validate this compatibility patch and reveal any subsequent source/API/runtime build issues.


### 2026-11-25 — Isolated BlackBox prototype and APK verification gate
- Continued on experiment/blackbox-runtime; main remains untouched and PR #2 remains open for review.
- The isolated :blackbox-prototype module now builds against pinned upstream BlackBox revision 40282a7bf4500948cfd598fc67e6e63114b26dd9; it does not add Bcore or native hooks to production :app.
- Prototype bootstrap executes the upstream Application attach/create sequence and reports service readiness. SAF import calls installPackageAsUser(Uri, 0); the prototype lists guest packages and exposes launch/stop actions.
- Added a benign :guest-probe APK that writes a UUID marker under its private filesDir. The acceptance test compares the ordinary install's marker with the virtual guest's marker, then checks each marker persists after relaunch and reboot.
- The latest build attempt successfully installed Android 17 preview SDK/Build Tools and NDK 29, fetched the pinned upstream source, and passed the AGP 9 AIDL DSL patch step. Full three-APK build and tests are still running; no guest runtime has been device-validated.
- Added a CI gate that inspects the final prototype APK permission table against a strict allowlist (network state, internet, wake lock and foreground-service permissions only) and verifies that both ARM64 and ARMv7 libblackbox.so binaries are packaged. This catches manifest-merger permission leakage and missing native ABIs rather than trusting source manifests.
- CI runs #161 / #162 are the in-flight prototype build; follow-up verification-gate commits are queued and will supersede them. Do not mark the prototype green until the newest run passes APK build, APK verification, unit tests and lint.
- Known risk remains: upstream BlackBox contains native filesystem/Binder/DEX hooks and selective compatibility behavior. The prototype deliberately avoids All files access, VPN and production integration. Physical-device tests are required before any adapter is considered.
- Next: confirm the verification-gated CI run, inspect APK permissions/native entries from the artifact, install the separate prototype and probe APKs on a physical device, and record marker/lifecycle results. Only after these gates should a runtime adapter be considered; retain Work Profile fallback until then.
