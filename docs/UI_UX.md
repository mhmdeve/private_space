# Private Space UI/UX

## Primary navigation
- Virtual apps
- Security
- Settings

## Virtual apps
Show runtime readiness, import APK, refresh, and a list of installed virtual guests. Each guest exposes Launch and Stop actions. Failed runtime initialization must be visible and must disable guest actions.

## Import flow
Use Android's document picker for APK selection. Show import progress and the package name/result. Never imply that personal app data is copied from an ordinary installation.

## Security
Retain six-digit PIN, lockout throttling, Android Keystore HMAC verification and optional strong-biometric unlock. Explain that the lock protects entry through this host UI and is not an Android-wide app lock.

## Settings and disclosure
Explain the embedded runtime, SAF import boundary, disabled VPN/broad file access and selective app compatibility. Do not describe the runtime as an Android OS profile, full VM or guaranteed sandbox.
