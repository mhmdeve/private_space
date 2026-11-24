# Development Progress

Persistent hand-off point. Read this file before continuing and update it with every meaningful change.

## Snapshot
- Project: Private Space
- Repository: https://github.com/mhmdeve/private_space
- Branch: main
- Current phase: 1 — Android project scaffold and CI stabilization
- Last updated: 2026-11-24
- Current build: CI run #11 failed during Kotlin compilation due to an invalid explicit import of Compose's scope-member `Modifier.weight`; Gradle daemon subsequently ran out of heap.
- Last validated commit: 715ece25067177c710dad75a3cc59c258426db15
- Latest change: remove invalid weight import and configure Gradle/Kotlin daemon memory; awaiting CI.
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
- AGP 9.5.1 (stable), Gradle 9.6.0, Kotlin Compose plugin 2.4.20.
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
- CI run #11 reached Kotlin compilation. The explicit `androidx.compose.foundation.layout.weight` import incorrectly resolves an internal implementation property; `weight` is available through the RowScope/ColumnScope receiver and must not be explicitly imported.
- The Gradle daemon also exhausted heap during the same run. Root `gradle.properties` now raises Gradle heap to 3 GiB, Kotlin daemon to 2 GiB, and limits workers to 2.
- CI runner currently installs Gradle directly; wrapper still needs to be added.

## Session log

### 2026-11-24 — Phase 1: scaffold and CI diagnosis
- Run #8 failed dependency metadata validation and Kotlin compilation.
- Run #9 failed because AGP 9.6.0 could not be resolved.
- Run #11 used AGP 9.5.1 and Gradle 9.6.0 successfully, then failed compilation on the explicit `weight` import. A subsequent daemon heap exhaustion obscured the final Gradle result.
- Latest fix removes that import and configures Gradle/Kotlin daemon memory.
- Not done: successful APK build, tests, lint, wrapper, profile implementation.
- Next action: inspect the next CI run and fix any remaining compiler, dependency, test or lint issues before Phase 2.
- Commit: pending
