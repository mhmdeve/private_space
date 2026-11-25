# Private Space Architecture

## Product model
Private Space is a single Android host application embedding the pinned BlackBox runtime. User-selected APKs are installed and executed as virtual guests managed by Bcore.

## Runtime bootstrap
The Android Application subclass performs the BlackBox attach/create lifecycle:
1. closeCodeInit
2. onBeforeMainApplicationAttach
3. doAttachBaseContext
4. onAfterMainApplicationAttach
5. doCreate

Runtime readiness is exposed explicitly. UI actions fail closed when bootstrap fails.

## Guest lifecycle
- Import: user selects an APK with Android SAF; the app passes the URI to installPackageAsUser.
- Enumerate: getInstalledPackages reads the virtual guest catalogue.
- Launch: launchApk requests guest execution.
- Stop: stopPackage requests guest termination.
- Probe: the guest-probe APK stores a UUID under its private files directory to compare ordinary and virtual installations.

## Security boundaries
BlackBox is an app-virtualization framework using native and framework compatibility hooks. It is not a hardware-backed VM, Android OS profile, or independent kernel security boundary. Native hook correctness and isolation guarantees require source review and physical-device testing.

The host does not request All files access. SAF is the only supported APK import path in this integration. VPN mode is disabled. Upstream permissions are stripped and replaced with a narrow host allowlist.

## Build architecture
- `:app`: production host, Compose UI, authentication and BlackBox runtime.
- `:Bcore`, `:black-reflection`, `:compiler`: pinned upstream runtime components fetched during CI.
- `:guest-probe`: benign test APK used only for isolation/lifecycle verification.

## Validation gates
A successful build proves compilation only. Release readiness requires:
- Final merged-manifest permission audit.
- ARM64 and ARMv7 native library verification.
- Independent private markers for ordinary and virtual installs.
- Marker persistence across relaunch and reboot.
- Launch/stop/process-death checks.
- Native dependency provenance and licence review.
- Compatibility tests on multiple Android versions and OEMs.
