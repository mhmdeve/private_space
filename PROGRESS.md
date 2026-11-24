# Development Progress

Persistent hand-off point. Read this file before continuing and update it with every meaningful change.

## Snapshot
- Project: Private Space
- Repository: https://github.com/mhmdeve/private_space
- Branch: main
- Current phase: 1 — Android project scaffold and CI stabilization
- Last updated: 2026-11-24
- Current build: CI run #13 failed at Kotlin compilation because `weight` was imported as a top-level extension; Compose exposes it through RowScope/ColumnScope.
- Last validated commit: none; no green build yet.
- Latest change: remove the invalid weight import; keep calls inside their Row/Column scopes.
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
- AGP 9.5.1, Gradle 9.6.0, Kotlin Compose plugin 2.4.20.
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
- CI run #9 failed before compilation because AGP 9.6.0 could not be resolved. The stable AGP/Gradle pins were corrected to 9.5.1/9.6.0.
- CI run #12 resolved AGP and dependencies but failed due to a missing `weight` import.
- CI run #13 (ID 45403168773) failed after that import was added: Kotlin reports that `RowColumnParentData.weight` is internal and that the imported `weight` resolves to a Float property. Compose `weight` is a RowScope/ColumnScope member extension, so it must not be imported as a top-level extension. The two usages in SpaceHome are already inside Row and Column scopes; remove the import.
- CI runner currently installs Gradle directly; wrapper still needs to be added.

## Session log

### 2026-11-24 — Phase 1: scaffold and CI diagnosis
- Initial project scaffold, Compose navigation shell, version catalog, app manifest/resources, unit test and CI workflow.
- Earlier CI found AGP 9 built-in Kotlin plugin conflict and legacy `kotlinOptions` DSL incompatibility; corrected in commits leading to `715ece25067177c710dad75a3cc59c258426db15`.
- CI run #9 (ID 45398467688) failed because AGP 9.6.0 could not be resolved. Stable AGP 9.5.1 and Gradle 9.6.0 were selected.
- CI run #12 (ID 45401893926) failed at `MainActivity.kt:157` because `Modifier.weight` was unresolved.
- CI run #13 (ID 45403168773) failed at `MainActivity.kt:19` and `:158`: the attempted top-level `weight` import is invalid; the modifier is available through RowScope/ColumnScope.
- Fix: remove `import androidx.compose.foundation.layout.weight`; retain `Modifier.weight(1f)` within the existing Row and Column content scopes.
- Not done: successful APK build, tests, lint, wrapper, profile implementation.
- Next action: verify the next CI run. If Kotlin compiles, address any subsequent test/lint errors before Phase 2.
