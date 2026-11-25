# Private Space Roadmap

## Phase 1 — Runtime integration
- [x] Pin upstream BlackBox source.
- [x] Bootstrap prototype and build ARM64/ARMv7 native libraries.
- [x] SAF APK import, guest enumeration, launch and stop in the prototype.
- [ ] Promote runtime into the production `:app` module.
- [ ] Verify production manifest and permission allowlist.

## Phase 2 — Guest isolation and lifecycle
- [ ] Physical-device guest-probe comparison.
- [ ] Persistence across guest relaunch and host restart.
- [ ] Stop, process death and reboot behavior.
- [ ] Multiple guest app installation and removal.
- [ ] Error recovery after runtime service failure.

## Phase 3 — Compatibility and security
- [ ] Native/JNI attack-surface review.
- [ ] Dependency provenance and licence inventory.
- [ ] Android version and OEM compatibility matrix.
- [ ] SAF edge cases and storage-boundary verification.
- [ ] Runtime resource, battery and memory profiling.

## Phase 4 — Product experience
- [ ] App labels and icons from guest package metadata.
- [ ] Search, sort and app management.
- [ ] Split APK support after single APK stability.
- [ ] Better diagnostics and actionable error states.
- [ ] Accessibility and UI polish.

## Phase 5 — Release readiness
- [ ] Release signing and reproducible release build.
- [ ] Privacy and security documentation.
- [ ] Store policy review for all requested permissions.
- [ ] Full physical-device acceptance suite.
