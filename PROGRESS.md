# Private Space — Development Progress

## Project state
- Repository: https://github.com/mhmdeve/private_space
- Default and sole development branch: `main`.
- Product architecture: one Android host app embedding the pinned BlackBox virtual runtime.
- Current phase: production release packaging is configured; release signing secrets and physical-device acceptance remain outstanding.
- Upstream runtime: `Black00Z/Blacks-BlackBox`.
- Pinned revision: `40282a7bf4500948cfd598fc67e6e63114b26dd9`.
- Target SDK: 37; minimum SDK: 30.
- JDK: 21; Android NDK: 29.0.13846066.
- Distribution: one signed production APK artifact, 30-day retention; no automatic Play Store or GitHub Release publishing.

## Implemented
- BlackBox bootstrap is integrated into the production `:app` module.
- APK import uses Android Storage Access Framework (SAF).
- Users can add launcher-visible apps already installed on the host through a dedicated Installed tab, without requesting broad package visibility.
- The Installed tab offers Add for new guests and Update for apps already present in Private Space.
- Navigation is separated into My apps, Installed, Security and Settings tabs.
- Virtual app cards show app labels and icons, with Open, Stop, Customize and Remove actions.
- Users can assign a custom display name and image icon to each virtual app. Overrides are stored in host-private storage and affect only the Private Space catalogue.
- Virtual app removal stops and uninstalls only the guest copy after explicit confirmation.
- Best-effort Google services setup uses the pinned BlackBox helper and Google components already present on the host device; no proprietary Google APKs are bundled.
- PIN lock and Android Keystore HMAC verification are retained.
- Optional strong-biometric unlock uses BiometricPrompt with BIOMETRIC_STRONG and an authentication-bound Android Keystore HMAC CryptoObject; PIN remains the recovery path.
- BlackBox VPN mode is disabled; broad file access is not requested.
- Android 13+ notification permission is requested contextually because the embedded runtime posts notifications.
- CI checks the production APK's merged permission allowlist, application ID, non-debuggable status and ARM64/ARMv7 native libraries.
- CI builds only the Private Space release APK for push/manual production builds. Pull requests use a non-distributed debug build for validation.
- The standalone `:guest-probe` test application and its APK artifact have been removed from the project.
- Internal unit tests and Android lint remain CI-only checks; they are not included in the production APK.
- Work Profile / managed-profile implementation and UI have been removed.
- The remote repository has one development branch: `main`.

## Production release prerequisites
- [ ] Create a dedicated Android release keystore and keep an offline backup.
- [ ] Add `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD` as GitHub Actions repository secrets.
- [ ] Run the signed release workflow and confirm APK verification, unit tests and lint pass.
- [ ] Install the signed APK on physical devices and validate upgrade, biometric unlock, app import/update/remove and Google services behavior.
- [ ] Complete native dependency provenance, licence, privacy and store-policy review.
- [ ] Confirm Play Console target API requirements and listing assets before any store submission.

## Release and installation notes
- Release APKs use a dedicated signing key. They cannot update an existing debug-signed installation. The first production install therefore requires uninstalling the debug build first, which removes its app-private data; back up anything needed before doing this.
- Future production updates must use the exact same release keystore, alias and passwords. Losing or changing the signing key breaks in-place updates.
- Version codes are incremented from the GitHub Actions run number.
- Pull-request debug APKs are not uploaded as downloadable artifacts.

## Security and platform constraints
- Do not lower target SDK to accommodate upstream sample settings.
- Do not add MANAGE_EXTERNAL_STORAGE or broad package visibility.
- Do not enable BlackBox VPN mode.
- APK installation must follow an explicit user-selected SAF URI.
- Do not claim BlackBox is an OS-level user/profile or a full Linux sandbox.
- A successful Gradle build is not evidence of guest data isolation.
- Retain explicit runtime status and fail closed if initialization fails.

## Remaining engineering work
1. Configure and protect the production signing key.
2. Complete physical-device acceptance and app compatibility testing.
3. Complete native/security and licence review.
4. Review privacy disclosures and Google Play policy compliance.
5. Add split-APK import only after the single-APK flow is stable.
