# Private Space

Private Space is an Android application that runs selected APKs inside an embedded BlackBox virtual runtime.

## Architecture
- One Android host application: `:app`.
- BlackBox Bcore is fetched at a pinned upstream revision during CI.
- APKs are selected explicitly through Android's Storage Access Framework.
- The host can enumerate, launch and stop guest packages.
- A separate guest-probe APK validates private-data separation.
- PIN and optional strong-biometric access protection use Android Keystore and BiometricPrompt.
- Virtual app display names and icons can be customized locally without changing the original host-installed apps.

## Build
CI uses JDK 21, Android SDK 37 preview, Build Tools 37.0.0 and NDK 29.0.13846066.

```bash
bash scripts/checkout-blackbox-runtime.sh
gradle --no-daemon :app:assembleDebug :guest-probe:assembleDebug
```

The BlackBox source is pinned to `40282a7bf4500948cfd598fc67e6e63114b26dd9`. The setup script applies narrow SDK/AGP compatibility rewrites without changing the upstream pin.

## App appearance and security
- Per-app name/icon overrides apply only to the Private Space catalogue; they do not modify the app package, its launcher icon, or the host installation.
- Strong biometrics are optional and device-dependent. A six-digit PIN remains available as the fallback.

## Important limitations
BlackBox uses process, Binder, class-loading and filesystem compatibility hooks. It is not an Android OS profile, a full virtual machine, or a guaranteed security boundary. App compatibility varies. VPN and broad file access are disabled. CI build success does not prove guest data isolation; physical-device testing is mandatory.

## Distribution
Debug APKs are provided as GitHub Actions artifacts only. They are test builds, not production-signed releases.
