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
- Users can add launcher-visible apps already installed on the host through a searchable in-app picker, without requesting broad package visibility.
- Virtual app cards show app labels and icons, with Open and Stop actions.
- Virtual app removal stops and uninstalls only the guest copy after explicit confirmation; the host-installed original remains untouched.
- Installed-app selection uses a custom, near-full-screen searchable picker with consistent app-icon sizing and clearer empty states.
- Best-effort Google services setup uses the pinned BlackBox `GmsCore.installGApps(0)` helper and Google components already present on the host device; no proprietary Google APKs are bundled.
- Guest package enumeration, launch and stop are wired to Bcore.
- Guest probe persists a UUID marker in its private files directory for isolation testing.
- PIN lock and Android Keystore HMAC verification are retained.
- Optional strong-biometric unlock uses a per-operation Android Keystore HMAC CryptoObject.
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
- [ ] Unit tests and Android lint pass on main after the latest app-removal, picker and Google-services changes.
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
- APK artifacts are uploaded immediately after successful APK assembly, before verification, unit tests and lint. A later CI failure will no longer hide APKs that were already built.
- The installed-app picker shows launcher-visible apps with search, labels and icons.
- Virtual app cards show readable names and icons, with explicit Open and Stop actions.

## Next steps
1. Verify installed-app import and app-card rendering on a physical device.
2. Confirm artifacts are retained when a later CI verification, test or lint step fails.
3. Complete the guest-probe private-data and reboot-persistence tests.
4. Complete native/security and licence review.
5. Add split-APK import only after single-APK lifecycle and isolation are reliable.
