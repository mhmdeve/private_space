# Virtual Container Experiment — Architecture Decision Record

**Status:** Experimental evaluation; no production runtime selected  
**Branch:** `experiment/virtual-container`  
**Baseline:** existing managed-profile implementation on `main` remains intact

## Decision under evaluation

Evaluate an in-app Android virtual container (guest APKs execute through a host runtime) as the primary Private Space experience. This is intended to keep guest-app icons inside Private Space rather than registering each guest as a normal launcher app.

This is an experiment, not a claim that a virtual container provides the same security boundary as Android's managed profile or a separate Android user.

## Candidate assessment

### Black00Z/Blacks-BlackBox

Initial candidate because its public repository includes an Apache-2.0 LICENSE and describes work on Android 14+/16 compatibility, ARM64 testing, APK and split-APK import, and install/launch smoke tooling. The checked `main` HEAD is `40282a7bf4500948cfd598fc67e6e63114b26dd9` (2026-05-12), so it is not a continuously current upstream and needs a fresh activity check before adoption.

Repository: https://github.com/Black00Z/Blacks-BlackBox

Important caveats from its own README:
- The fork is focused on the maintainer's tested applications and explicitly says not everything works.
- Its documented validation path includes Work Profile; that is not evidence that all guest apps work in the ordinary personal user on all OEMs.
- The repository is an application with multiple Gradle modules, not a small, stable drop-in SDK.
- Its root build currently declares compile SDK 35, target SDK 28 and min SDK 21. Private Space currently uses compile SDK 37, target SDK 37 and min SDK 30. Integration therefore requires deliberate Gradle, manifest, target-SDK and API compatibility work.
- Audit all bundled modules, native libraries, transitive dependencies, notices, and provenance before redistribution. An Apache-2.0 LICENSE at the root does not automatically relicense separately bundled third-party components.

### BlackBoxReborn (fdavids77)

Repository: https://github.com/fdavids77/BlackBoxReborn

The README claims Android 14–17 compatibility and documents a Samsung A25 test, but its checked branch HEAD is `7b86a9d62a974650e0659825758931cd91140827` (2026-08-14). More importantly, the README advertises GPL-3.0 while the fetched LICENSE file contains Apache License 2.0 text. This is a material licence inconsistency. Do not copy, link, redistribute or integrate this code until the repository owner clarifies the authoritative licence and all upstream/native dependency obligations. Its documented UID-spoofing and research work is not a reason to adopt identity-evasion functionality; Private Space must not implement bypasses of app security or platform attestation.

### Other candidates

- `asLody/VirtualApp`: do not integrate its public source without legal review and explicit authorisation. Its README says the public code stopped feature updates in December 2017 and directs users to obtain commercial authorisation for the maintained code.
- `FBlackBox/BlackBox`: original repository README says the project is being dissolved; do not select it as the maintained base.

## Proposed architecture

Keep the existing Compose UI, authentication, settings, and user-facing app catalogue as the host application. Introduce an engine boundary so the UI does not depend directly on a specific virtualization implementation.

Suggested contracts (names illustrative):
- `VirtualContainerEngine`: initialise runtime, report capability, install/import guest package, enumerate guests, launch guest, stop guest, remove guest.
- `GuestAppRepository`: guest metadata, icon, version, install state and per-guest status.
- `GuestInstallSource`: user-selected APK or supported split-APK set via Storage Access Framework.
- `GuestRuntimeState`: NotInitialised, Initialising, Ready, Installing, Installed, Launching, Running, Stopped, Failed, Unsupported.

Do not mix guest package identifiers or runtime user IDs with Android's real `UserHandle` values. Use typed IDs and explicit mapping.

## First proof-of-concept milestone

1. Select a candidate only after source provenance, exact commit, licence and dependency audit. Black00Z/Blacks-BlackBox is the first build candidate; BlackBoxReborn is blocked pending licence clarification.
2. Build the selected candidate independently on the current CI toolchain before copying or modifying its source.
3. Identify its exact commit, source licence, NOTICE files, bundled native binaries, dependency licences and required build tools.
4. Run its provided smoke test on a physical ARM64 device.
5. Integrate only the minimum engine modules behind `VirtualContainerEngine`; do not replace the current app shell.
6. Import one user-selected, benign test APK through SAF.
7. Install it as a guest and launch it from the Private Space UI.
8. Install the same test app as a second guest identity and verify its app-private files/preferences/databases are not shared between guest identities.
9. Verify host launcher does not receive guest launcher activities/icons.
10. Test uninstall, force-stop, host process death, device reboot and guest data retention.
11. Record device model, Android version, ABI, engine commit, logs and pass/fail evidence.

## Security and compatibility requirements

- Guest code is untrusted. Treat the virtual runtime as a complex parser and execution boundary.
- Never claim guest apps have an independent Linux UID, SELinux domain, kernel sandbox or hardware-backed profile boundary unless that is demonstrated on the device.
- Never silently install APKs. Require explicit user selection and show source, package name, signing certificate, requested permissions and install confirmation where available.
- Do not bypass signature checks, licensing, Play Integrity, anti-tamper, secure-window/DRM protections, or app restrictions.
- Do not spoof device identity, evade detection, or intercept authentication tokens.
- Do not promise Google Play Services, push notifications, banking apps, DRM, camera, telephony, VPN, accessibility, widgets, background services or every app will work. Test each capability independently.
- Respect app declarations such as `REQUIRE_SECURE_ENV` and other platform/security requirements; do not run apps in a container when their declared requirements prohibit it.
- Keep host PIN/biometric authentication separate from guest app authentication. Do not collect guest credentials.
- Guest app data must be encrypted at rest where technically supported, and data deletion must be explicit and verifiable. Do not market app-private directory separation alone as OS-grade isolation.
- Keep recording out of the first milestone.

## Release gates

No production migration or Play Store release until:
- Physical-device tests pass on at least two Android versions and two OEM families.
- Multi-guest data separation has repeatable evidence.
- Guest lifecycle and crash recovery are tested.
- Security review covers process, filesystem, IPC, permissions, package manager and native code boundaries.
- All source and dependency licences are cleared for redistribution.
- Current Google Play policies and target SDK requirements are reviewed.
- A clear user-facing threat model explains what the container does and does not isolate.

## Rollback

The `main` branch remains the supported managed-profile implementation. The experimental branch can be discarded without losing the current product. Do not merge the engine into `main` until the release gates above are met.
