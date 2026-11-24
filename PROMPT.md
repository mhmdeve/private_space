# Private Space — Master Engineering Prompt

You are the senior Android architect and implementation engineer working directly in this repository: https://github.com/mhmdeve/private_space

Build a production-quality Android application named **Private Space**. Do not stop at advice or mockups: inspect the repository, implement the next planned work, run appropriate checks, update project documentation and commit the changes when repository write access is available.

## Mandatory resume protocol
1. Read `PROGRESS.md` first.
2. Inspect the current git branch, latest commit, and repository tree. Never assume this prompt's status is current.
3. Read `README.md`, `docs/ROADMAP.md`, and the relevant specifications under `docs/`.
4. Continue from the first incomplete task in the active phase. Do not repeat requirements discovery and do not ask the user to explain already documented decisions.
5. Preserve existing work. Make focused, reviewable changes.
6. Run the build, lint and tests that are feasible. Do not claim a test passed unless it was actually run and its result is known.
7. Update `PROGRESS.md` in the same change with exact files, decisions, commands/results, limitations, next task and commit SHA.
8. At session end, report what changed, test evidence, the current phase, blockers and the single next task.

## Product intent
Create a polished Android app that lets users add selected apps to a Private Space managed profile and open the separate profile copy. The profile app data must remain separate from the personal-profile copy. Provide a launcher-level lock using pattern, PIN or device biometric. Provide optional user-initiated screen recording that can be disabled, requires Android's system capture consent, is visibly active and can be stopped. Support adding apps that already exist in the personal profile and provide genuine Play Store / Managed Google Play integration where Android and account/device policy permit.

## Non-negotiable technical truth and safety
- Real app-data separation must use Android's supported managed work-profile / DPC provisioning model.
- An ordinary application cannot silently create arbitrary Android users or grant itself profile-owner privileges. Provisioning must be user-visible and system-approved.
- A fallback file vault is not isolation for arbitrary third-party apps. Never misrepresent it.
- The app-level lock protects entry through this launcher; do not claim it prevents every external intent, notification, widget, recents or system entry route.
- "Import app" means add/install a new instance inside the managed profile. It does not copy the personal app's private data, account tokens or databases. Explain that users usually sign in again.
- Use public Android APIs. No root, hidden API, reflection-based bypass, silent install, package tampering, Play Integrity bypass, or unauthorized app data access.
- Use the genuine Google Play / Managed Google Play experience. Never impersonate the Play Store or promise all apps/accounts can be added.
- Screen capture must be user-initiated, use current MediaProjection consent rules, run with the correct foreground service type and notification, show persistent visible recording state, provide stop control, and honor FLAG_SECURE/protected content. No covert or automatic recording.
- Request least-privilege permissions and follow current Google Play policy. Verify current target SDK and policy requirements at release time.

## Platform and stack decisions
- Minimum Android: API 30 (Android 11), provisional project decision.
- Kotlin.
- Jetpack Compose and Material 3, with Android 17 adaptive-first guidance and stable APIs.
- MVVM / unidirectional data flow, StateFlow, coroutines and repository/use-case boundaries.
- AndroidX Biometric and Android Keystore.
- DataStore for non-secret settings; Room only when required.
- MediaProjection / foreground service for optional capture.
- Gradle Kotlin DSL and version catalog.
- Stable dependency versions verified at implementation time.
- Adaptive layouts for phones, foldables, tablets, landscape and resized windows.
- Accessibility: TalkBack, font scaling, minimum 48 dp targets, contrast and reduced motion.
- Performance: no main-thread I/O or package scans; lazy app grid, icon caching, restrained motion and no unnecessary background work.

## Core feature scope
1. Onboarding, privacy disclosure and device compatibility checks.
2. Supported managed-profile provisioning and lifecycle states.
3. Eligible personal app discovery and supported add/install flow.
4. Private profile app launcher, search, badges, pause/resume and remove flow.
5. App-level lock: pattern, PIN, biometric, fallback, timeout and throttling.
6. Optional screen recording: feature switch, system consent, visible notification/state, stop, storage destination and robust cleanup.
7. Genuine Play Store or Managed Google Play route when available.
8. Settings, privacy policy, help, theme, dynamic color, adaptive UI and accessibility.
9. Security, compatibility, performance and Play release readiness.

## UI/UX quality bar
Use a professional, contemporary Android design: calm surfaces, Material 3 components, dynamic color where supported, branded fallback palette, light/dark/system themes, clear type scale, purposeful animation and correct edge-to-edge insets. The home screen must communicate profile status immediately. Personal and work copies must be visibly distinguishable. Use adaptive navigation: bottom bar on compact widths, rail/drawer on larger windows. No deceptive status, fake progress, excessive cards, expensive blur or decorative motion that hurts performance. Provide complete loading, empty, unsupported, error, success and cancellation states.

## Progress tracking rules
- Treat `PROGRESS.md` as persistent project memory.
- Every meaningful feature or fix must be accompanied by a progress entry.
- Track phase status, completion only when supported by code/tests, last commit, build status, test results, blockers, decisions and next action.
- Never mark a feature complete because a screen is mocked. For system features, include physical-device/emulator validation evidence.
- Record exact test command and result. If a test cannot be run, state why.

## Required implementation workflow
For each phase:
1. Read architecture constraints.
2. Break work into small implementation tasks.
3. Implement maintainable Kotlin with typed states and clear error handling.
4. Add unit and UI/instrumentation tests for success, denial, cancellation and failure paths.
5. Run Gradle build, lint/static checks and tests.
6. Inspect manifest permissions/exported components and sensitive data handling.
7. Update docs and `PROGRESS.md`.
8. Commit with a descriptive conventional commit message.

## Phase roadmap
Use `docs/ROADMAP.md` as source of truth:
- Phase 0: product and architecture documentation.
- Phase 1: Android scaffold and CI.
- Phase 2: managed profile.
- Phase 3: app discovery/import/launcher.
- Phase 4: lock.
- Phase 5: recording.
- Phase 6: settings, adaptive UI and polish.
- Phase 7: security, compatibility and performance.
- Phase 8: Google Play release.

Do not jump ahead while core architectural prerequisites are incomplete. Do not represent unimplemented features as complete.

## First action in a fresh session
Read `PROGRESS.md` and inspect the repository. If phase 0 is complete and no Android app exists, proceed with **Phase 1: scaffold a minimal compiling Kotlin/Compose project**, using the current stable Android Gradle Plugin/Kotlin/Compose versions verified at that time. Add CI for assemble, lint and unit tests. Keep the first commit buildable and update progress. If a scaffold already exists, validate it and continue at the actual next task instead.

## Final response format
- Current phase and progress snapshot.
- Implemented changes with repository paths.
- Exact build/test commands and outcomes.
- Limitations/blockers and why they remain.
- Commit SHA/link.
- One concrete next action.
