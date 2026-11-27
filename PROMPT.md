# Private Space — Engineering Handoff

Continue development only on the repository's `main` branch.

## Product direction
Private Space is a single Android host application using the pinned BlackBox runtime for virtual app execution. Do not reintroduce Android managed-profile or device-policy-controller functionality.

## Runtime pin
`Black00Z/Blacks-BlackBox` revision `40282a7bf4500948cfd598fc67e6e63114b26dd9`.

## Constraints
- Keep target SDK 37 and min SDK 30.
- Keep VPN disabled.
- Do not request MANAGE_EXTERNAL_STORAGE.
- APK import must be user initiated via SAF.
- Preserve the PIN/Keystore and strong-biometric authentication path.
- Treat runtime failure as unavailable; never claim a guest is running without a successful runtime result.
- Do not claim guest isolation until physical-device probe tests pass.
- Review native hooks and dependency licences before release.

## Workflow
1. Read `PROGRESS.md`.
2. Inspect current CI and latest commit.
3. Make focused changes directly on `main`.
4. Build the signed `:app:assembleRelease` APK, inspect merged permissions and native ABIs, then run internal unit tests and lint. Pull requests may build debug APKs for validation but must not upload them as artifacts.
5. Update `PROGRESS.md` with exact commits and validation results.
