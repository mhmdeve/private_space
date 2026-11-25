# Implementation Roadmap

Follow phases in order. Update PROGRESS.md in the same change as each meaningful milestone.

## Phase 0 — Product definition and architecture
Status: In progress.
- [x] Confirm repository is empty and writeable.
- [x] Select Kotlin, Compose and Material 3.
- [x] Select API 30 minimum provisionally.
- [x] Choose managed work profile for real app-data separation.
- [x] Document platform, UX and Play constraints.
- [ ] Finalize namespace/application ID and branding.
- [ ] Add threat model and release compliance checklist.

## Phase 1 — Project scaffold
- Create Gradle Kotlin DSL project, wrapper and version catalog.
- Set minSdk 30 and current stable target/compile SDK verified at build time.
- Configure Compose BOM, Material 3, Navigation, Lifecycle, Biometric and DataStore.
- Add lint/static analysis and unit/UI tests.
- Add GitHub Actions for lint, unit tests and assembleDebug.
- Add app icon, splash, theme, edge-to-edge activity and adaptive nav shell.
Exit: CI green; debug build launches on API 30 and latest Android emulator.

## Phase 2 — Managed-profile provisioning
- Implement DPC receiver and policy metadata using public APIs.
- Feature-detect managed user support and provisioning eligibility.
- Launch Android system provisioning flow.
- Model profile states and persist/recover across process death.
- Handle unsupported, already-managed, blocked, cancelled and failed states.
- Validate profile owner lifecycle on physical devices.
Exit: user can provision on supported test devices; unsupported devices never see a simulated profile.

## Phase 3 — App discovery, add/import and launcher
- Evaluate supported PackageManager / LauncherApps / package visibility APIs.
- [x] Show eligible personal apps from the personal profile.
- [x] Export eligible single-file APKs and route user-approved sharing to the managed-profile helper.
- [x] Import APKs from storage in the managed profile through Android's user-confirmed package installer.
- [ ] Support split APK bundles through a PackageInstaller session.
- Add via Managed Google Play or supported PackageInstaller/profile flows.
- Handle APK splits only through explicit, compliant system install UX.
- Explain that app data is not copied.
- [x] Show work-profile app grid, labels and profile-badged app icons.
- [x] Launch work-profile package through `LauncherApps`; physical-device cross-profile validation remains pending.
- [x] Offer the Play Store activity inside the managed profile when available; installation is user initiated.
- [ ] Add pause/resume, remove and unavailable states.
- [ ] Physically validate cross-profile APK sharing and package installation on supported OEMs.
- [ ] Complete Play policy review for REQUEST_INSTALL_PACKAGES before any Play Store submission.
Exit: independent work-profile app copy is installed and launches.

## Phase 4 — App lock
- [x] Six-digit PIN setup and confirmation.
- [x] Android Keystore HMAC-SHA-256 verifier with random salt; never persist raw PIN.
- [x] Constant-time verifier comparison.
- [x] Failed-attempt throttling: five failures trigger 30 seconds, exponential backoff capped at 15 minutes.
- [x] Use monotonic elapsed time for lockout expiry; restart an active lockout after reboot rather than trusting mutable wall-clock time.
- [x] Restrict PIN characters to six ASCII digits.
- [x] Dedicated PIN unlock screen and relock on activity stop.
- [x] Unit tests for PIN validation and lockout schedule.
- [x] PIN change authenticated by the current PIN; replacement verifier uses a fresh random salt.
- [ ] Secure recovery UX when Keystore key is invalidated.
- [ ] Pattern setup/change.
- [x] AndroidX BiometricPrompt strong-biometric unlock with PIN-authenticated opt-in and app-PIN fallback.
- [x] Prompt automatically for biometrics when reopening a locked app if the user enabled biometric unlock; preserve manual retry and PIN fallback.
- [x] Bind biometric unlock to a per-use authenticated Android Keystore HMAC operation via CryptoObject.
- [x] Disable biometric convenience unlock safely if the biometric key is invalidated or unavailable; preserve app-PIN recovery.
- [x] Cryptographically bind biometric authentication to a Keystore operation via `BiometricPrompt.CryptoObject`.
- [ ] Test missing biometrics, lockout, process recreation and reboot on physical devices (pure lockout-policy tests are in place).
- [ ] Validate lock/relock lifecycle on physical devices.
Exit: documented, tested launcher gate with accurate boundary claims.

## Phase 5 — Screen recording
- Verify current MediaProjection rules.
- Build consent explainer and system permission flow.
- Foreground service, notification and visible stop action.
- Implement capture/encoder only after format and quality decision.
- Save with MediaStore/SAF.
- Handle revocation, secure windows, rotation, process death and storage errors.
Exit: capture is always user-initiated, consented, visible and stoppable.

## Phase 6 — Settings, accessibility and polish
- [x] Android 12+ dynamic colour scheme and Android 13+ monochrome themed launcher icon.
- Theme, settings and help.
- Adaptive phone/tablet/foldable layouts.
- TalkBack, keyboard navigation and font scaling.
- Localization readiness.
- Motion/performance refinement and complete states.
Exit: accessibility, responsive UX and performance checks pass.

## Phase 7 — Security, compatibility and performance
- Threat model and attack-surface review.
- Test API 30, Android 12/13/14/15+ and Android 17 as available.
- Test at least two OEM families and actual managed-profile provisioning.
- Validate account, Play Store, app compatibility and profile policy scenarios.
- Profile battery, startup, frame time, memory and crashes.
- Dependency/license/security scan.
- Review Play policy, Data Safety, permissions and privacy policy.
Exit: blockers closed and limitations documented.

## Phase 8 — Google Play release
- Configure versioning and signing; keep keys out of repository.
- Store listing, screenshots, feature graphic and privacy policy.
- Truthful Data Safety and app declarations.
- Verify target SDK deadline and current policies.
- Internal/closed testing and pre-launch report.
- Staged rollout, crash monitoring, rollback and support plan.
Exit: production release and support process documented.

## Definition of done
1. Code compiles.
2. Relevant tests pass.
3. Manual checks for system APIs recorded.
4. Error/cancellation states implemented.
5. Accessibility and performance considered.
6. No sensitive data leaked to logs or analytics.
7. Documentation and PROGRESS.md updated.
8. Commit SHA, tests and known limitations recorded.

## Resume protocol
1. Read PROGRESS.md.
2. Inspect latest commit and repository tree.
3. Read current phase documents and source.
4. Continue the first unchecked task, without repeating discovery.
5. Implement, test and make focused commits.
6. Update progress with test evidence, blockers and next task.
7. Report exact commit SHA and remaining work.
### 2026-11-25 update — import and themed icon milestone
- Single-file APK import/export is implemented through SAF, MediaStore, a narrowly scoped cross-profile ACTION_SEND filter and Android's package installer confirmation UI.
- Apps using split APKs remain routed to the managed-profile Play Store until a PackageInstaller multi-APK session flow is implemented.
- Biometric access can be opt-in and prompts automatically when returning to a locked app; PIN remains the fallback.
- Adaptive icon includes a monochrome layer for themed icons on Android 13+; dynamic Material 3 colour schemes activate on Android 12+.
- CI run #69 passed APK assembly, unit tests, lint and direct APK publishing. Physical-device tests remain the exit gate for the import and biometric lifecycle work.
