# BlackBox runtime integration prototype

## Scope

This is a separate, non-production Android application module. It does not replace or modify the existing :app Work Profile implementation. The goal is to prove whether the pinned BlackBox runtime can be embedded behind a narrow host adapter while preserving the production app's target SDK 37 and SAF-first storage design.

Upstream source is fetched at the immutable revision:

- Repository: https://github.com/Black00Z/Blacks-BlackBox
- Revision: 40282a7bf4500948cfd598fc67e6e63114b26dd9
- Licence: Apache-2.0; retain upstream licence and notices when redistributing any source or binary.

## Build setup

Run:

    bash scripts/checkout-blackbox-runtime.sh
    gradle --no-daemon :app:assembleDebug :blackbox-prototype:assembleDebug :guest-probe:assembleDebug

The checkout is pinned and ignored by Git. The setup script applies a minimal AGP 9-compatible rewrite to the two upstream AIDL packaging declarations (preserving the same AAR AIDL list), then copies the upstream Apache-2.0 LICENSE and README attribution into the prototype APK assets. CI fetches the same revision before configuring Gradle. It builds three separate APKs and uploads them as a GitHub Actions artifact only; no GitHub Release is published.

## Prototype behavior

- Bcore, black-reflection and compiler are included from the pinned upstream checkout.
- blackbox-prototype owns the BlackBox Application bootstrap and the runtime UI.
- The runtime bootstrap follows the upstream attach/create lifecycle: closeCodeInit, onBeforeMainApplicationAttach, doAttachBaseContext, onAfterMainApplicationAttach, then doCreate.
- APK import uses Android's document picker and the upstream installPackageAsUser(Uri, 0) API.
- Guest enumeration uses getInstalledPackages(0, 0); launch and stop use launchApk(packageName, 0) and stopPackage(packageName, 0).
- The prototype intentionally does not request All files access. The upstream launch callback returns false so BlackBox attempts launch without that permission; guest apps that require shared-storage paths may fail.
- guest-probe writes a random marker to its private filesDir. Install it normally and import the same APK into BlackBox, then compare markers and paths. Each copy should retain its own marker across relaunches if data separation works.

## Security boundary and known limitations

- The upstream Bcore manifest contains a very broad permission and component catalogue. The prototype manifest attempts to remove upstream uses-permission entries and adds back only the small set required for this bootstrap. Inspect the merged manifest and APK permissions before installing the prototype.
- Bcore includes native JNI hooks, filesystem redirection, Binder/DEX/class-loader hooks and hidden-API compatibility code. The native build succeeding is not a security assessment. Bundled native and transitive dependency licences still require individual review before public redistribution.
- This module is isolated from the production app, but its upstream proxy components and native runtime still require attack-surface review before any public distribution.
- Target SDK 37 is retained in both host applications; no downgrade to the upstream sample app's target SDK 28 is made.
- The guest probe is a benign test application. Do not use personal, financial, messaging or other sensitive apps as initial test payloads.
- Guest data separation, app lifecycle, stop behavior, reboot recovery, process death, permissions, SAF edge cases and OEM compatibility require physical-device tests. CI can establish compilation and lint only.

## Acceptance sequence

1. Build the isolated prototype and confirm the merged manifest has no broad storage/package permissions.
2. Install the prototype and guest probe on a physical Android 11+ device.
3. Open the guest probe normally and record its marker.
4. Import the same guest probe APK through the prototype's document picker.
5. Launch the virtual copy; record its marker and filesDir.
6. Confirm markers differ, each persists across relaunch, and stopping the guest terminates its activity/process.
7. Reboot and repeat the launch/stop check.
8. Only after these checks and native/security review consider an adapter in the production app. Do not remove the Work Profile fallback before then.
