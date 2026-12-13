# Aether Launcher (Android Studio Project)

Native Kotlin + Jetpack Compose Android launcher (`minSdk = 29`, `targetSdk = 35`, `compileSdk = 35`) with:
- No app drawer (all installed apps placed directly on home screen pages and dock).
- Custom opening & closing animation engine (`TransitionCoordinator`, `TransitionOverlay`, `AnimationInterpolators`).
- 8 mixable style presets (`Pixel Launcher`, `One UI Home`, `HyperOS Launcher`, `OriginOS Style`, `ColorOS Style`, `iOS-Inspired`, `Minimal AOSP`, `Custom Hybrid`).
- Customizable folders (floating/full-screen, corner radius, transparency, columns, nested folders).
- Grid/layout editor, gestures, persistent JSON storage (`LauncherStateStorage`), backup/restore, and low-end device performance tuning.

## Building in Android Studio
1. Open the `AetherLauncher` folder in Android Studio.
2. Sync Gradle (`Gradle 8.9`, `AGP 8.7.3`, `Kotlin 2.0.21`).
3. Build & install the debug/release APK onto a device or emulator running Android 10–16, then select **Aether Launcher** as the default Home app.
