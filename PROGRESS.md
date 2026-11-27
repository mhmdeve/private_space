# Private Space — Development Progress

## Project state
- Repository: https://github.com/mhmdeve/private_space
- Default and sole development branch: `main`.
- Product architecture: one Android host app embedding the pinned BlackBox virtual runtime.
- Current phase: validate the production runtime integration, then prove guest lifecycle and data separation on hardware.
- Upstream runtime: `Black00Z/Blacks-BlackBox`.
- Pinned revision: `40282a7bf4500948cfd598fc67e6e63114b26dd9`.
- Target SDK: 37; minimum SDK: 30.
- JDK: 21; Android NDK: 29.0.13846066.
- APK delivery: GitHub Actions artifacts only, 14-day retention; no GitHub Release publishing.

## Implemented
- BlackBox bootstrap is integrated into the production `:app` module.
- APK import uses Android Storage Access Framework (SAF).
- Users can add launcher-visible apps already installed on the host through a dedicated Installed tab, without requesting broad package visibility.
- The Installed tab offers Add for new guests and Update for apps already present in Private Space, reinstalling the latest host-installed package version.
- Navigation is separated into My apps, Installed, Security and Settings tabs; security and settings content scroll on smaller screens.
- Virtual app cards show app labels and icons, with Open, Stop, Customize and Remove actions.
- Users can assign a custom display name and image icon to each virtual app. Overrides are stored privately by the host app and affect only the Private Space catalogue; the original installed app and launcher identity are not modified.
- Virtual app removal stops and uninstalls only the guest copy after explicit confirmation; the host-installed original remains untouched.
- Installed-app selection uses a custom, near-full-screen searchable picker with consistent app-icon sizing and clearer empty states.
- Best-effort Google services setup uses the pinned BlackBox `GmsCore.installGApps(0)` helper and Google components already present on the host device; no proprietary Google APKs are bundled. The setup section is hidden after guest Google Play services are detected.
- CI assigns a monotonically increasing Android `versionCode` from the GitHub Actions run number and a run-specific `versionName`.
- CI caches a stable Android debug keystore so APKs from subsequent CI runs retain the same signing identity and can update in place.
- Guest package enumeration, launch and stop are wired to Bcore.
- Guest probe persists a UUID marker in its private files directory for isolation testing.
- PIN lock and Android Keystore HMAC verification are retained.
- Optional strong-biometric unlock uses BiometricPrompt with BIOMETRIC_STRONG and a per-operation Android Keystore HMAC CryptoObject; the key requires biometric authentication for each operation and is invalidated when biometric enrollment changes.
- Security UI reports whether strong biometrics are available and whether biometric unlock is enabled; PIN remains the recovery path.
- BlackBox VPN mode is disabled; broad file access is not requested.
- Android 13+ notification permission is declared and requested once because the embedded BlackBox runtime posts notifications; declining it does not block the app UI.
- CI builds ARM64 and ARMv7 native libraries.
- Work Profile / managed-profile implementation and UI have been removed from the current source tree.
- The remote repository has one development branch: `main`.

## Latest CI result
- Run `45637488834` on commit `add7d8d01f2ec5cc835c35c0ef38f1dc1f9de835`.
- Gradle build of both `:app` and `:guest-probe` succeeded.
- APK verification failed because the merged host manifest still contained `android.permission.READ_EXTERNAL_STORAGE`.
- A targeted manifest removal rule was committed on `main` as `2c473843332455e25ac58483f677bab2e733492e`.
- The next push-triggered CI run must confirm that the merged permission is gone. Do not treat the previous run as passing.

## Validation checklist
- [x] Pinned BlackBox source checkout is reproducible.
- [x] SDK 37 fingerprint compatibility patch is applied during checkout.
- [x] Production app and guest-probe modules compile in CI.
- [x] Targeted manifest removal rule for legacy external storage permission committed.
- [x] CI verifier expanded to inspect both host and guest APKs, assert the guest probe declares no permissions, validate both application IDs, and retain ARM64/ARMv7 runtime checks.
- [ ] New CI run passes final merged-manifest permission allowlist, including the narrowly scoped notification permission.
- [ ] ARM64 and ARMv7 native library checks pass in the same CI run.
- [ ] Unit tests and Android lint pass on main after the latest biometric and app-appearance changes.
- [ ] Verify strong-biometric enable, successful unlock, failed scan, cancellation/PIN fallback and biometric-enrollment invalidation on a physical device.
- [ ] Verify custom app name/icon persistence after app restart and guest refresh; confirm original host app identity is unchanged.
- [ ] Confirm first stable-signing APK install and subsequent in-place APK upgrade on a physical device.
- [ ] Install host and guest probe on a physical Android device.
- [ ] Compare normal-install and virtual-install UUID markers.
- [ ] Verify marker persistence after guest relaunch, stop and device reboot.
- [ ] Review native hooks, transitive dependencies and redistribution notices.
- [ ] Validate guest compatibility across Android versions and OEM devices.

## Security and platform constraints
- Do not lower target SDK to accommodate upstream sample settings.
- Do not add MANAGE_EXTERNAL_STORAGE or broad package visibility.
- Keep POST_NOTIFICATIONS as the only additional permission for BlackBox runtime notifications; request it contextually and allow the app to continue if declined.
- Do not enable BlackBox VPN mode.
- APK installation must follow an explicit user-selected SAF URI.
- Do not claim BlackBox is an OS-level user/profile or a full Linux sandbox.
- A successful Gradle build is not evidence of guest data isolation.
- Do not test with personal, financial, messaging or other sensitive apps before the benign guest probe passes.
- Retain explicit runtime status and fail closed if initialization fails.

## Recent UX and build improvements
- The main navigation now separates virtual apps, host-installed apps, Security and Settings. Installed apps show Add or Update depending on whether a virtual copy already exists.
- Google services setup is located in Settings and its setup card disappears after the runtime reports Google Play services installed.
- CI APK version codes increase with each workflow run. The CI debug signing key is cached between runs to preserve APK update compatibility.
- APK artifacts are uploaded immediately after successful APK assembly, before verification, unit tests and lint. A later CI failure will no longer hide APKs that were already built.
- The installed-app picker shows launcher-visible apps with search, labels and icons.
- Virtual app cards show readable names and icons, with explicit Open, Stop, Customize and Remove actions. Custom names and image icons persist locally and are scoped to the Private Space UI.
- Security shows biometric availability and enabled state; biometric unlock uses a strong-authenticated Keystore HMAC operation with PIN fallback.

## Next steps
1. Verify installed-app import and app-card rendering on a physical device.
2. Confirm artifacts are retained when a later CI verification, test or lint step fails.
3. Complete the guest-probe private-data and reboot-persistence tests.
4. Complete native/security and licence review.
5. Add split-APK import only after single-APK lifecycle and isolation are reliable.
