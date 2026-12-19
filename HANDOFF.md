# Lumo Launcher — Engineering Handoff

## Project Overview
- **App:** Lumo (`com.hamza.lumo`, debug: `com.hamza.lumo.debug`), v0.1.0 (`versionCode 1`)
- **Base:** Fork of Rootless Pixel Launcher (Amir Zaidi) / AOSP Launcher3 (Android 8.1)
- **License:** Apache 2.0 (`LICENSE`, `assets/license.html` preserved; `src/amirz/aidlbridge` untouched)
- **Build:** `compileSdk 34`, `minSdk 26`, `targetSdk 27`, AGP `8.7.2`, Gradle `8.9`, JDK 21 (`sourceCompatibility`/`targetCompatibility` 17 for `mcu/`).
- **Target Device:** Huawei P Smart (FIG-LX1, Android 8.0 / EMUI 8).

## Key Architecture & Implemented Features
1. **Material You Theme Engine (`src/com/hamza/lumo/mcu/`, `src/com/hamza/lumo/theme/`)**
   - `LumoColors`: Generates Material You tokens from a seed using 7 styles (`tonal_spot`, `vibrant`, `expressive`, `neutral`, `monochrome`, `rainbow`, `fruit_salad`), light/dark modes, and optional AMOLED pure black (`#000000` surfaces).
   - `LumoTheme`: Caches current scheme, picks higher-chroma seed from `WallpaperColorInfo` by default, or runs `SeedPicker` on a 112px wallpaper bitmap when `pref_theme_full_wallpaper` is enabled (`READ_EXTERNAL_STORAGE`).
   - `LumoColorPickerDialog`: HSV SV-square + hue-bar custom colour picker.
   - Debug broadcast (`BuildConfig.DEBUG` only): `adb shell am broadcast -a com.hamza.lumo.DEBUG_THEME --es source <wallpaper|preset|custom> --es seed <0xAARRGGBB> --es style <style> --es mode <system|light|dark> --ez amoled <true|false>`.

2. **Themed Surfaces & Adaptive Icons**
   - Search pill, app drawer, drawer search bar, fast scroller, folders, folder previews, and deep-shortcut popups use `LumoTheme.get(ctx)` tokens.
   - Home screen At a Glance date (`SmartspaceView`) and workspace/hotseat labels (`BubbleTextView`) adapt contrast automatically from wallpaper relative luminance (`LumoTheme.isWallpaperDark`).
   - Unified adaptive circle default (`IconShapeOverride`) with 10% legacy icon scale-up (`LauncherIcons`).
   - Custom adaptive icons for **Lumo** (`@mipmap/ic_launcher`) and **Lumo Settings** (`@mipmap/ic_settings`).

3. **Pixel-Style Settings (`src/com/hamza/lumo/settings/`)**
   - `LumoSettingsActivity` + `LumoSettingsViews`: Edge-to-edge Material You settings with collapsing header, rounded card groups (`28dp` outer / `6dp` gap), Material Symbols vector icons, bottom-sheet radio pickers, live preview card, and `About` (`0.1.0`, credits, `assets/license.html`, GitHub link).

4. **Motion & Performance (`src/com/hamza/lumo/motion/LumoMotion.java`)**
   - Scale-on-press spring (`0.92` -> `1.0`), emphasized decelerate interpolator across drawer/folder/popup/overview transitions, and `pref_animation_scale` multiplier.
   - `AllAppsTransitionController` uses `LAYER_TYPE_HARDWARE` during drawer pull/settle; `GradientView` uses fast `drawColor` without per-frame `ALPHA_8` mask blending.
   - `proguard.flags` keeps all `Utilities.getOverrideObject` base & override classes for R8 release builds.

## Build Commands
- Debug APK: `gradlew assembleAospDebug` → `build/outputs/apk/aosp/debug/launcher-aosp-debug.apk`
- Release APK: `gradlew assembleAospRelease` → `build/outputs/apk/aosp/release/launcher-aosp-release.apk` (also copied to `releases/lumo-0.1.0.apk`, gitignored)
- Release signing: configured via `keystore.properties` (gitignored) pointing to `C:\Users\Samra\lumo-keystore\lumo-release.jks` (falls back to debug key if absent).

