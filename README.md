# Private Space

Private Space is an Android application that runs selected APKs inside an embedded BlackBox virtual runtime.

## Architecture
- One Android host application: `:app`.
- BlackBox Bcore is fetched at a pinned upstream revision during CI.
- APKs are selected explicitly through Android's Storage Access Framework.
- The host can enumerate, launch, stop and remove virtual guest packages.
- PIN and optional strong-biometric access protection use Android Keystore and BiometricPrompt.
- Virtual app display names and icons can be customized locally without changing the original host-installed apps.

## Production build
CI produces one signed, non-debuggable production APK for the host application. The standalone guest-probe application has been removed from the project and is not built or distributed.

Create the keystore once on a trusted machine (do not run this in CI):

```bash
keytool -genkeypair -v \
  -keystore private-space-release.jks \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -alias private-space-release

base64 -w 0 private-space-release.jks > private-space-release.base64
```

Open the repository's **Settings → Secrets and variables → Actions** and add the four secrets below. Use the alias and passwords chosen when creating the keystore. Keep both the keystore and its backup secure and offline.

The release workflow requires these GitHub Actions repository secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded Android release keystore.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: release key alias.
- `ANDROID_KEY_PASSWORD`: release key password.

Never commit the keystore or passwords to the repository. Keep a secure offline backup of the release keystore; losing it prevents signing future updates with the same identity.

CI uses JDK 21, Android SDK 37, Build Tools 37.0.0 and NDK 29.0.13846066. The BlackBox source is pinned to `40282a7bf4500948cfd598fc67e6e63114b26dd9`.

## App appearance and security
- Per-app name/icon overrides apply only to the Private Space catalogue; they do not modify the app package, its launcher icon, or the host installation.
- Strong biometrics are optional and device-dependent. A six-digit PIN remains available as the fallback.

## Quality checks
Internal unit tests and Android lint remain developer/CI checks. They are not packaged into the production APK. Pull requests build a local debug validation APK but do not publish it as an artifact.

## Important limitations
BlackBox uses process, Binder, class-loading and filesystem compatibility hooks. It is not an Android OS profile, a full virtual machine, or a guaranteed security boundary. App compatibility varies. VPN and broad file access are disabled. A successful build does not prove guest data isolation; physical-device validation and native/security review remain necessary.

## Distribution
The signed production APK is uploaded as a GitHub Actions artifact for 30 days. This workflow does not publish to Google Play or create a public GitHub Release.
