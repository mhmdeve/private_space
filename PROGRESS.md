# Private Space — Development Progress

## Project state
- Repository: https://github.com/mhmdeve/private_space
- Default and sole development branch: `main`
- Product architecture: single Android host app embedding the pinned BlackBox virtual runtime.
- Current phase: promote BlackBox from the separate integration prototype into the production `:app` module.
- Upstream runtime: `Black00Z/Blacks-BlackBox`
- Pinned revision: `40282a7bf4500948cfd598fc67e6e63114b26dd9`
- Target SDK: 37; minimum SDK: 30.
- JDK: 21; Android NDK: 29.0.13846066.
- APK delivery: GitHub Actions artifacts only, 14-day retention; no GitHub Release publishing.

## Current implementation
- BlackBox bootstrap sequence is implemented in the production application.
- APK import uses Android's Storage Access Framework.
- Guest package enumeration, launch and stop are connected to Bcore.
- The guest probe APK persists a UUID marker in its private files directory for isolation testing.
- PIN lock and Android Keystore HMAC verification are retained.
- Optional strong-biometric unlock remains bound to a per-operation Android Keystore HMAC CryptoObject.
- BlackBox VPN mode is disabled. Broad file access is not requested.
- Native libraries are built for ARM64 and ARMv7.

## Validation status
- [x] Pinned BlackBox source checkout is reproducible.
- [x] SDK 37 fingerprint service compatibility patch is applied during checkout.
- [x] Production app and guest-probe source modules are configured for the runtime.
- [ ] Production app CI build, manifest permission allowlist and native ABI verification.
- [ ] Unit tests and Android lint on main.
- [ ] Install host and guest probe on a physical Android device.
- [ ] Compare normal-install and virtual-install UUID markers.
- [ ] Verify marker persistence after guest relaunch, stop and device reboot.
- [ ] Review native hooks, transitive dependencies and redistribution notices.
- [ ] Validate guest compatibility across Android versions and OEM devices.

## Security and platform constraints
- Do not lower target SDK to accommodate upstream sample settings.
- Do not add MANAGE_EXTERNAL_STORAGE or broad package visibility.
- Do not enable BlackBox VPN mode.
- APK installation must follow an explicit user-selected SAF URI.
- Do not claim that BlackBox is an OS-level user/profile or a full Linux sandbox.
- A successful Gradle build is not evidence of guest data isolation.
- Do not test with personal, financial, messaging or other sensitive apps before the benign guest probe passes.
- Retain explicit runtime status and fail closed if initialization fails.

## Next steps
1. Pass CI for the production app with Bcore linked directly into `:app`.
2. Inspect the final merged manifest and packaged permissions.
3. Install the production APK and guest-probe APK on hardware.
4. Verify independent private markers and guest lifecycle.
5. Complete native/security and licence review.
6. Add split-APK import only after single-APK lifecycle and isolation are reliable.
7. Improve launcher icons, labels, app metadata and runtime diagnostics.
