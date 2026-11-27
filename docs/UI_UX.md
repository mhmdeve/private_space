# Private Space UI/UX

## Primary navigation
- My apps
- Installed
- Security
- Settings

## My apps
Show runtime readiness, APK import, refresh, and a list of installed virtual guests. Each guest exposes Open, Stop, Customize and Remove actions. Failed runtime initialization must be visible and must disable guest actions.

## Installed apps
List launcher-visible host apps with search. Show Add for apps not yet present in Private Space and Update for existing virtual copies.

## App appearance customization
Allow a user to set a display name and select an image icon for each virtual guest. Persist these overrides in host-private storage and apply them only to the Private Space catalogue. Never alter the original host app package or imply that its launcher identity has changed.

## Import flow
Use Android's document picker for APK selection. Show import progress and the package name/result. Never imply that personal app data is copied from an ordinary installation.

## Security
Retain six-digit PIN, lockout throttling, Android Keystore HMAC verification and optional strong-biometric unlock through BiometricPrompt and an authentication-bound Keystore CryptoObject. Keep PIN as fallback. Explain that the lock protects entry through this host UI and is not an Android-wide app lock.

## Settings and disclosure
Explain the embedded runtime, SAF import boundary, disabled VPN/broad file access and selective app compatibility. Do not describe the runtime as an Android OS profile, full VM or guaranteed sandbox.
