# Embedded BlackBox Runtime

## Upstream pin
- Repository: https://github.com/Black00Z/Blacks-BlackBox
- Revision: `40282a7bf4500948cfd598fc67e6e63114b26dd9`
- Licence: Apache-2.0. Preserve upstream licence and notices; review bundled native/transitive dependency licences separately.

## Host integration
The production `:app` module links `:Bcore`. CI checks out the pinned upstream source and applies narrowly scoped compatibility rewrites:
- AGP 9 AIDL packaging collection syntax.
- Android SDK 37 fingerprint service constant replacement.

The upstream source pin is never advanced implicitly.

## Runtime behavior
- Application bootstrap follows the upstream attach/create lifecycle.
- APK import is initiated by the user through Android SAF.
- Installed host apps are copied with `installPackageAsUser(packageName, 0)`; selected APKs use `installPackageAsUser(Uri, 0)`.
- Virtual apps can be stopped and removed with `stopPackage(packageName, 0)` and `uninstallPackageAsUser(packageName, 0)`; removal affects only the virtual copy.
- The pinned fork exposes `GmsCore.installGApps(0)`. Private Space offers this as a best-effort setup path using Google components already installed on the host device; it does not bundle proprietary Google APKs.
- Guest packages are read with `getInstalledPackages(0, 0)`.
- Guest execution is requested with `launchApk(packageName, 0)`.
- Guest stop is requested with `stopPackage(packageName, 0)`.

## Deliberate restrictions
- VPN mode disabled.
- No MANAGE_EXTERNAL_STORAGE.
- No silent installation or automatic APK downloads.
- Broad upstream permission declarations are removed from the merged host manifest and replaced with an explicit allowlist.
- Guests requiring shared-storage access may fail; do not silently widen host permissions to work around compatibility.
- Google Play services, Play Store, Google sign-in and Play Integrity are not guaranteed. Setup depends on the host device having compatible Google components; apps may still reject virtualized environments or fail certification/integrity checks.

## Isolation test
Install `:guest-probe` normally and import the same APK into Private Space. The probe stores a UUID in its private `filesDir`. Verify that:
1. Normal and virtual markers differ.
2. Each marker persists independently after relaunch.
3. Stop/launch actions behave as expected.
4. Both copies retain their own marker after reboot.

## Limitations
BlackBox relies on JNI, filesystem redirection, Binder, DEX/class-loader and framework hooks. It is not an Android OS-level profile or a full virtual machine. Successful compilation and APK packaging do not establish a security guarantee. Physical-device tests and native/security review are mandatory.
