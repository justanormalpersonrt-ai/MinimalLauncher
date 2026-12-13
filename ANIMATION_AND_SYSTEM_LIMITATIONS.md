# Aether Launcher — Animation Engine & Android System Limitations

## 1. Independent Animation Rendering Engine
`TransitionCoordinator` and `TransitionOverlay` drive custom opening and closing transitions directly inside Aether Launcher:
- **Source-Anchored Geometry**: Captures `boundsInWindow()` from each tapped app/folder tile and interpolates width, height, translation, scale, rotation, and corner radius simultaneously.
- **Parallel Rendering**: Animates backdrop dimming/blur tint, radial depth glow, and the morphing target card concurrently rather than sequentially.
- **Custom Physics & Curves**: Supports Linear, Smooth Ease In/Out, Decelerate, Accelerate, Spring, Bounce, Overshoot, and Custom Cubic Bezier curves (`AnimationInterpolators.kt`), plus configurable duration, speed multiplier, and JSON import/export.

## 2. Android Version & System Transition Realities (API 29 – API 35+)
- **No App Drawer**: All launchable apps detected via `PackageManager` (`ACTION_MAIN` + `CATEGORY_LAUNCHER` with `<queries>` visibility on Android 11+) are placed directly across home screen pages and dock pages.
- **System Window Transitions vs. Launcher Overlay**: On Android 10+ (API 29+), system shell transitions (WM Shell / Launcher3 / OEM system UI) control cross-process window surfaces. A standard user-space launcher cannot completely replace every system-level window animation across all Android versions or OEM skins without system/privileged signatures.
- **ActivityOptions & Lifecycle Coordination**: `TransitionCoordinator` pairs launcher-drawn opening/closing transitions with `ActivityOptions.makeClipRevealAnimation` / `makeScaleUpAnimation` and Android 14+ `overrideActivityTransition()` (with fallback on older APIs), holding the overlay briefly as the target `Activity` comes forward to reduce visual snap.
- **Blur & Lock Screen**: Window/view blur (`View.setRenderEffect` / Compose `Modifier.blur`) is hardware-accelerated on Android 12+ (API 31+) and gracefully no-ops on older versions. Global screen lock on non-rooted devices uses `AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN` (Android 9+ / API 28+) when enabled by the user.
