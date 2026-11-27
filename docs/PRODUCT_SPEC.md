# Private Space — Product Specification

## Purpose
Provide a private launcher and app-management interface for APKs installed inside an embedded BlackBox virtual runtime.

## Core capabilities
- Import a user-selected APK through Android's Storage Access Framework.
- Maintain a virtual guest catalogue.
- Launch and stop installed guests.
- Protect host-app entry with a six-digit PIN and optional strong biometrics using BiometricPrompt and an authentication-bound Android Keystore key.
- Customize each virtual app's display name and image icon within the Private Space catalogue, persisting overrides in host-private storage without modifying the host-installed package.
- Provide clear runtime status and actionable errors.

## Runtime boundary
BlackBox is an application virtualization framework based on native and Android framework hooks. It is not an Android OS profile, full virtual machine, or independent kernel sandbox. Compatibility and isolation must be tested on physical devices.

## Non-goals
- No Android managed profile or device-policy-controller provisioning.
- No silent APK installation.
- No broad file access or VPN mode.
- No copying personal-app private data into virtual guests.
- No claim of guaranteed compatibility with every Android application.

## Acceptance criteria
- Runtime initialization is reported accurately.
- APK import is user initiated.
- Guest launch/stop results reflect the runtime response.
- App appearance overrides persist across host app restarts and do not alter the original host app.
- Biometric unlock uses strong biometrics where available and retains PIN fallback.
- The guest-probe app demonstrates separate persistent private markers.
- Final manifest permissions and native ABIs are verified in CI.
- Native dependency and licence review is complete before release.
