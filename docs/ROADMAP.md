# Private Space Roadmap

## Phase 1 — Runtime integration
- [x] Pin upstream BlackBox source.
- [x] Integrate BlackBox runtime into the production `:app` module.
- [x] SAF APK import, guest enumeration, launch and stop.
- [x] Remove the standalone guest-probe application from the project and distributable artifacts.
- [x] Configure production release signing and APK verification workflow.
- [ ] Verify signed production build and merged permission allowlist in CI.

## Phase 2 — Guest lifecycle and compatibility
- [ ] Validate guest install, update, launch, stop and removal on physical devices.
- [ ] Validate guest persistence and data boundaries with benign applications.
- [ ] Validate process-death, host restart and reboot behavior.
- [ ] Validate multiple guest installations and error recovery.

## Phase 3 — Compatibility and security
- [ ] Native/JNI attack-surface review.
- [ ] Dependency provenance and licence inventory.
- [ ] Android version and OEM compatibility matrix.
- [ ] SAF edge cases and storage-boundary verification.
- [ ] Runtime resource, battery and memory profiling.

## Phase 4 — Product experience
- [x] App labels and icons from guest package metadata.
- [x] Search and app management.
- [ ] Split APK support after single APK stability.
- [ ] Accessibility and UI polish.

## Phase 5 — Store release
- [ ] Configure and back up release signing key.
- [ ] Privacy and security documentation.
- [ ] Google Play policy and target API review.
- [ ] Store listing assets and release notes.
- [ ] Full physical-device acceptance suite.
- [ ] Publish only after signing, compatibility and policy gates pass.
