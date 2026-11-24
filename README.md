# Private Space

A privacy-first Android app launcher and managed-profile companion for keeping selected app data separate from the personal profile.

> **Security model:** Private Space uses Android's managed work-profile APIs for genuine OS-level app-data separation. It must never claim to create a secure isolated profile through an ordinary in-app sandbox. On devices that cannot provision a managed profile, the app must explain the limitation and offer only supported alternatives.

## Project status

**Current phase:** 2 — Managed-profile provisioning and lifecycle  
**Overall status:** Compose app shell and CI workflow are present; CI run #15 passed APK assembly, unit tests and lint. Managed-profile provisioning is now being implemented.  
**Progress source of truth:** [PROGRESS.md](PROGRESS.md)  
**Requirements and acceptance criteria:** [docs/PRODUCT_SPEC.md](docs/PRODUCT_SPEC.md)  
**Architecture and platform constraints:** [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)  
**UI direction:** [docs/UI_UX.md](docs/UI_UX.md)  
**Build roadmap:** [docs/ROADMAP.md](docs/ROADMAP.md)

## Product goals

- Provision and manage a user-consented Android managed work profile.
- Let users add apps from the personal profile into the private/work profile where Android and the app distribution source permit.
- Launch work-profile copies and display clear separation/badging.
- Offer an app-level lock screen in the Private Space launcher using pattern, PIN, or device biometric authentication.
- Offer optional, user-started screen recording with a visible recording state and Android system consent.
- Support Play Store / Managed Google Play availability where the device, account, and provisioning mode support it.
- Deliver a polished, adaptive, Material 3 Expressive experience inspired by current Android platform guidance.
- Persist implementation progress, decisions, blockers, and test evidence so work can resume without repeating discovery.

## Platform baseline

- **Minimum Android:** API 30 (Android 11).
- **Target SDK:** latest stable SDK required by Google Play at release time; verify policy and SDK requirements before each release.
- **Language:** Kotlin.
- **UI:** Jetpack Compose + Material 3.
- **Architecture:** MVVM/UDF, repository pattern, coroutines and Flow.
- **Build:** Gradle Kotlin DSL, version catalog, convention plugins only when justified.
- **Testing:** unit, Compose UI, instrumentation, managed-profile device/emulator matrix.

Android 11 / API 30 is selected as the initial minimum because the app's target users need managed-profile, biometric, and screen-capture APIs available in the baseline. The implementation must still feature-detect managed-profile support and handle OEM restrictions.

## Core principles

1. Platform security over simulation: use Android's profile boundary.
2. Explicit consent: provisioning, package installation, and every screen-capture session must be user initiated.
3. Honest capability labels: explain when OEM or account restrictions prevent a feature.
4. No hidden surveillance: recording is off by default, visibly active, stoppable, and documented.
5. Least privilege: request permissions only at the point of need.
6. No silent APK extraction, hidden installation, or bypass of Android/Play protections.
7. Fast launch, measured performance, accessibility, responsive layouts, and low background work.

## Getting started

See [PROGRESS.md](PROGRESS.md) first, then follow the current phase in [docs/ROADMAP.md](docs/ROADMAP.md). Update the progress log in the same change as each meaningful implementation milestone.