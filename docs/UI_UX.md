# UI / UX Direction

## Design goal
A calm, premium, privacy-focused Android experience. Use current Android adaptive-first guidance and stable Material 3 components. Prioritize clarity and trust over ornamental effects. Do not imitate system settings or overuse cards, gradients and blur.

## Visual system
- Material 3 / Material 3 Expressive components where stable and appropriate.
- Dynamic color when available; branded fallback palette.
- Light, dark and system theme.
- Tonal surfaces, restrained elevation and platform typography.
- Motion explains state changes and remains interruptible.
- Material Symbols.
- Edge-to-edge with correct insets.
- Suggested brand: deep indigo/midnight base, teal/mint active state, amber warnings, red only for destructive/recording stop. Respect dynamic system color where enabled.

## Navigation
Phone bottom navigation:
- Space — app grid and profile status.
- Add apps — eligible app discovery.
- Activity — Private Space-owned events only; no third-party usage surveillance.
- Settings — security, recording, appearance and help.

Use navigation rail/drawer on expanded layouts. Preserve navigation state across window changes.

## Main screens

### Onboarding
Title: "Your apps. A separate space."
Explain that Android managed profile keeps supported app data separate from personal profile. Show benefits: separate app data, choice of launcher lock, recording only when user starts it. Disclose that profile appears in system settings and uses Android-managed controls. CTA: Set up Private Space. Secondary: How it works.

### Compatibility
Show supported, unsupported, provisioning blocked, already managed or error states. Explain the actual reason and offer a system/help route. Never show a fake setup success.

### Home / Space
- Header: Your Private Space.
- State chip: Active / Paused / Needs setup.
- Contextual primary action: Open apps / Resume space / Set up.
- Search and adaptive app grid with obvious work badge.
- Empty state: "Your space is ready for its first app."
- Avoid presenting usage tracking as a feature.

### Add apps
Search and category filter. Each row shows app icon/name/publisher and already-added state. Confirmation copy:
"This adds a separate copy. Your personal app and its data stay where they are. You'll sign in again in the private copy."
Explain when Android opens Play Store/system UI. Do not show blocked apps as installable.

### App detail
App identity and "Private profile" label. Open and Remove from Private Space actions. Warn that removal deletes the private-profile copy and its profile data, not the personal-profile app.

### Unlock
Focused PIN keypad or pattern area. Offer biometrics only when available/enrolled. Keep device credential fallback. Hide app names and sensitive previews before unlock. Avoid feedback that leaks PIN/pattern correctness.

### Recording
Consent explainer: "Screen recording captures what is visible on your screen. Android will ask you to approve each session. Some apps protect their content from capture."
Actions: Not now / Continue. Active recording shows persistent notification, timer and prominent stop action. Never silently active.

### Settings
Groups:
- Security: lock type, biometric, relock behaviour.
- Screen recording: feature availability, destination and quality only when supported; state no automatic recording.
- Private profile: status, pause/resume, system settings, remove profile.
- Appearance: theme and dynamic color.
- Privacy: diagnostics preference and policy.
- About: version, licences and support.

## Interaction
- Real progress for actual async tasks; indeterminate state if OS offers no percentage.
- Every asynchronous action has success, cancellation and error states.
- Confirm profile removal and explain exact consequences.
- Preserve search and scroll position.
- Haptics only for meaningful feedback; respect system settings.
- Avoid fake skeletons for instant local data.

## Accessibility and adaptive design
- Minimum 48 dp targets.
- Semantic labels and logical TalkBack order.
- Font scaling; avoid fixed-height text clipping.
- Contrast, dark-mode and reduced-motion checks.
- Phones, foldables, tablets, split-screen, landscape and resizable windows.
- Use window size classes and adaptive navigation.
- Grid columns based on available width.
- Keyboard navigation and external keyboard support.

## Performance and motion
- Short, interruptible transitions.
- Lazy icon loading/cache by profile/package identity.
- No synchronous PackageManager scan on main thread.
- Stable Compose keys and immutable UI models.
- Avoid expensive blur and excessive animation.

## UX acceptance
- Home communicates profile status at a glance.
- Personal/private app copies are distinguishable.
- Data-separation model is clear before provisioning.
- Recording never appears silently active.
- No UI promises unsupported capabilities.
- Phone/tablet/foldable previews, TalkBack, font scaling, dark theme and dynamic color reviewed.