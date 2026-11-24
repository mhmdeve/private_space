# Product Specification

## Product summary
Private Space is a privacy-focused Android launcher and management companion for a second app environment with separate app data. The primary implementation uses Android's managed work-profile architecture. Apps installed in that profile have their own profile-scoped data and app state, subject to Android's profile model.

The product must explain that a managed work profile is visible to Android system settings and may show work badges. Never market it as invisible, undetectable, or a security bypass.

## User problem
Users want selected apps to operate with separate accounts and local data, without mixing them with the personal-profile copy. They also want a convenient launcher gate and optional screen capture for legitimate personal documentation.

## Goals
- Create a genuine OS-level app-data boundary through a managed profile when supported.
- Make adding and launching profile apps understandable and reversible.
- Clearly distinguish personal and private copies.
- Protect entry to the Private Space launcher with PIN, pattern or device biometric.
- Make recording explicit, visible and session-based.
- Deliver an adaptive, modern Android experience.
- Preserve performance, accessibility, battery life and compatibility.
- Persist development progress and decisions.

## Non-goals
- Rooting, exploiting or modifying Android security boundaries.
- Silently cloning arbitrary APKs or bypassing licensing, anti-tamper, Play Integrity or app restrictions.
- Guaranteeing every app works inside a work profile.
- Hiding a managed profile from the device owner or Android settings.
- Capturing DRM/protected/FLAG_SECURE content.
- Recording covertly or automatically in the background.
- Claiming a launcher lock prevents every external launch route.
- Creating a custom Android profile without supported provisioning.

## Primary journeys

### First-time setup
1. Explain managed-profile data separation and system visibility.
2. Check device support and provisioning eligibility.
3. Start Android's supported system provisioning flow.
4. User reviews disclosures and completes setup.
5. User configures PIN or pattern, with optional biometric unlock.
6. User adds the first app.

### Add/import an app
1. Tap Add apps.
2. Browse eligible apps available to the user.
3. Select an app and choose Add to Private Space.
4. Explain that this creates a separate profile instance; personal app data is not copied.
5. Continue through supported system, PackageInstaller or Managed Google Play flow.
6. User approves installation and signs in again in the private copy.
7. Show the app in the private launcher with a work-profile badge.

Import means add/install into the managed profile, not copy private app databases or credentials. Never claim data migration unless a specific app provides a supported, explicit migration mechanism.

### Launch
1. Unlock Private Space when required.
2. Select the profile app.
3. Resolve and launch the work-profile instance using supported Android APIs.
4. Handle paused profile, missing app, suspended app and blocked launch states.

### Screen recording
1. User explicitly taps Start recording.
2. Explain what is captured and that some apps prevent capture.
3. Request Android MediaProjection consent.
4. Start a correctly typed foreground service after approval.
5. Show persistent recording state, elapsed time and stop control.
6. Stop on user action, system revocation or failure.
7. Save using MediaStore or Storage Access Framework.
8. Never auto-start a later session or upload/share without a separate user action.

### Lock setup
- Offer PIN, pattern and biometric.
- Keep a secure fallback when biometrics are absent/unavailable.
- Never store plaintext PIN/pattern.
- Use AndroidX BiometricPrompt and Android Keystore.
- Rate-limit failures and define safe recovery/reset semantics.
- Explain that this protects access through the Private Space launcher, not necessarily every system entry point.

## Functional requirements

### FR-01 Managed profile
- Detect PackageManager.FEATURE_MANAGED_USERS.
- Check DevicePolicyManager provisioning eligibility.
- Use supported provisioning actions and DPC/profile-owner setup.
- Explain system-owned controls and profile removal.
- Handle unsupported, blocked, already-configured, cancelled and failed states.
- Never silently create or delete a profile.

### FR-02 App catalog and import
- Query app metadata only through permitted package-visibility mechanisms.
- Add apps through supported profile installation mechanisms.
- Prefer Managed Google Play and supported profile install APIs.
- APK installation, if supported, must use explicit user selection and system confirmation; account for split APK sets.
- No silent APK extraction/installation, untrusted remote executable downloads or Play protection bypass.
- Explain that app data and accounts are separate and not copied.
- Offer the genuine Play Store inside the profile when available.
- Handle unsupported apps and installation cancellation honestly.

### FR-03 Private launcher
- Show app icon, name, profile badge and status.
- Search, sort and optionally favourite.
- Launch only the profile instance and verify resolution.
- Offer supported removal/details actions.
- Show paused-profile state with Resume action.
- Never read app-private data or credentials.

### FR-04 Launcher lock
- PIN, pattern and biometric methods.
- Optional relock timing.
- Device credential or biometric fallback where supported.
- Accessibility and shoulder-surfing resistance.
- Secrets never logged, tracked or transmitted.
- Explain app-level lock boundary accurately.

### FR-05 Recording
- Disabled by default and never covert.
- User action and system consent required.
- Correct foreground-service declaration, permission and notification.
- Visible recording indicator and stop control.
- Respect secure-window flags and protected content.
- Save with scoped storage/SAF.
- Handle revocation and resource cleanup.
- No auto-upload, streaming or microphone capture unless separately designed, disclosed and approved.

### FR-06 Google Play
- Distribute Private Space itself through Google Play.
- Use the real Play Store / Managed Google Play model inside the profile when supported.
- Do not imply every app/account can be duplicated.
- Never impersonate Google Play.
- Verify Play target SDK, data safety, foreground-service, privacy and device-abuse requirements before release.

### FR-07 Settings
- Profile status, pause/resume, help and removal instructions.
- Lock method and timeout.
- Recording availability and save destination.
- Theme and dynamic color.
- Privacy policy, diagnostics opt-in, licences, version and support.
- Confirm destructive actions and explain data-loss consequences.

## Non-functional requirements
- Performance: target cold start under 800 ms on a representative mid-range device, measured rather than promised.
- No main-thread disk/network work; lazy app grid and icon caching.
- No persistent polling or unnecessary background services.
- TalkBack labels, font scaling, contrast, reduced motion and 48 dp touch targets.
- Adaptive phone, foldable, tablet, landscape and windowed layouts.
- Local-first settings, no telemetry by default, redacted logs.
- Android Keystore for cryptographic material, least privilege and exported-component review.
- Maintainable architecture and repeatable tests.

## Acceptance criteria
- On supported Android 11+ hardware, user can complete the system managed-profile flow.
- Unsupported devices get an honest explanation, not a simulated private profile.
- A profile app launches as the work-profile instance and demonstrably has data distinct from the personal instance.
- UI never claims personal app data is cloned.
- PIN/pattern/biometric flows work with appropriate fallbacks.
- No secrets are stored plaintext or logged.
- Recording always requires user action and system consent; it is visible and stoppable.
- Recording ends when permission is revoked.
- Protected content is not bypassed.
- App handles profile paused, removed and restricted states.
- Accessibility and adaptive tests pass.
- Play policy checklist is completed against current policy at release time.

## Success metrics
Use local or explicitly opt-in privacy-preserving diagnostics only: provisioning outcomes by coarse error, add-app completion, launch success, crash-free sessions, startup/frame timing and recording errors. Never collect app usage history, package names, screen contents, PIN/patterns, biometric data or recorded media.