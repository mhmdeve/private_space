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
- Remove: uninstallPackageAsUser removes the selected virtual copy.

## Security boundaries
BlackBox is an app-virtualization framework using native and framework compatibility hooks. It is not a hardware-backed VM, Android OS profile, or independent kernel security boundary. Native hook correctness and isolation guarantees require source review and physical-device validation.

The host does not request All files access. SAF is the supported APK import path. VPN mode is disabled. Upstream permissions are stripped and replaced with a narrow host allowlist.

## Build architecture
- `:app`: sole distributable Android host, Compose UI, authentication and BlackBox runtime.
- `:Bcore`, `:black-reflection`, `:compiler`: pinned upstream runtime components fetched during CI.
- No standalone probe or test application is packaged or distributed.

## Validation gates
A successful build proves compilation only. Release readiness also requires:
- Final merged-manifest permission audit.
- ARM64 and ARMv7 native library verification.
- Physical-device validation of guest lifecycle, data boundaries and persistence.
- Launch/stop/process-death and reboot behavior checks.
- Native dependency provenance and licence review.
- Compatibility testing on supported Android versions and OEM devices.
