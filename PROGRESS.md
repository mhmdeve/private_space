# Development Progress

Persistent hand-off point. Read this file before continuing and update it with every meaningful change.

## Snapshot
- Project: Private Space
- Repository: https://github.com/mhmdeve/private_space
- Branch: main
- Current phase: 1 — Android project scaffold and CI stabilization
- Last updated: 2026-11-24
- Current build: CI run #8 failed; next fix raises AGP to meet Compose AAR metadata requirements and corrects a missing Compose layout import.
- Last validated commit: 715ece25067177c710dad75a3cc59c258426db15
- Latest change: pending
- No successful APK build or unit-test run has been confirmed.

## Phase tracker
| Phase | Scope | Status |
|---|---|---|
| 0 | Product definition, feasibility, architecture, UX and roadmap | Complete |
| 1 | Android scaffold, dependencies, CI and app shell | In progress |
| 2 | Managed-profile provisioning and lifecycle | Not started |
| 3 | App discovery, add/import, launcher and Play Store routes | Not started |
| 4 | PIN, pattern, biometric and secure storage | Not started |
| 5 | Optional consent-based screen recording | Not started |
| 6 | Settings, accessibility and UI polish | Not started |
| 7 | Security, OEM compatibility and performance | Not started |
| 8 | Google Play release readiness | Not started |

## Completed
- [x] Product, architecture, UX and roadmap documentation.
- [x] Kotlin, Compose and Material 3 scaffold.
- [x] API 30 minimum SDK and app shell with Space/Add apps/Security/Settings.
- [x] GitHub Actions build/test workflow.
- [x] Removed redundant Kotlin Android plugin for AGP built-in Kotlin.
- [x] Removed obsolete `kotlinOptions` DSL under AGP built-in Kotlin.
- [ ] Green CI build, unit tests and lint.
- [ ] Add Gradle wrapper and validate a clean checkout.

## Toolchain decisions
- AGP 9.6.0, Kotlin Compose plugin 2.4.20, Gradle 9.8.2.
- Compose BOM 2026.09.00, compile/target SDK 37, min SDK 30.
- JDK 17.
- AGP 9 built-in Kotlin remains enabled; do not reapply `org.jetbrains.kotlin.android`.
- Android managed work profile is the only planned arbitrary-app data isolation model.

## Architecture and safety constraints
- Work-profile provisioning must be user-visible and system-approved. Ordinary apps cannot silently grant themselves profile-owner status.
- An app added to the managed profile is a fresh installation; personal app private data and credentials are not copied.
- Use supported PackageManager, LauncherApps, PackageInstaller and Managed Google Play flows only.
- Launcher PIN/pattern/biometric protects the Private Space launcher entry, not every OS launch route.
- Screen recording must be user-started, MediaProjection-consented, visibly active, foreground-notification-backed and stoppable. Respect secure surfaces.
- No root, hidden APIs, silent installs, Play Integrity bypass, accessibility abuse or covert recording.

## Known blockers
- Device/OEM/profile policy can prevent provisioning; validate on physical devices.
- Work-profile app and Play Store availability varies.
- No real profile provisioning, app catalog, lock or recording feature has been implemented yet.
- CI run #8 identified dependency metadata requiring AGP 9.1+ (resolved by moving to AGP 9.6.0) and missing `Modifier.weight` import (being fixed).
- CI runner currently installs Gradle directly; wrapper still needs to be added.

## Session log

### 2026-11-24 — Phase 1: scaffold and CI diagnosis
- Changed: initial project scaffold, Compose navigation shell, version catalog, app manifest/resources, unit test and CI workflow.
- Validation: initial CI found AGP 9 built-in Kotlin plugin conflict, then legacy `kotlinOptions` DSL incompatibility. Both were corrected in commits leading to `715ece25067177c710dad75a3cc59c258426db15`.
- Latest validation: CI run #8 (ID 45396545133) configured Gradle but failed `:app:checkDebugAarMetadata`: Compose UI 1.12.1 and Lifecycle 2.11.0 require AGP 9.1.0+, while project used AGP 9.0.0. Kotlin compilation also found missing `androidx.compose.foundation.layout.weight` import in MainActivity. Tests were skipped.
- Change planned in this commit: upgrade AGP/Kotlin/Gradle to 9.6.0/2.4.20/9.8.2 and add the missing import. CI will verify whether these pins resolve correctly.
- Not done: successful APK build, tests, lint, wrapper, profile implementation.
- Next action: inspect the next CI run and fix remaining errors before Phase 2.
- Commit: pending
