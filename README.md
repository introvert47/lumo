# Lumo

A lightweight, Pixel-style Material You launcher for Android 8.0+ (Oreo and newer), based on **Rootless Pixel Launcher** by Amir Zaidi and **AOSP Launcher3**.

## Features
- **Material You Colour Engine:** Automatic wallpaper-derived themes, 8 curated presets, and a custom HSV colour picker.
- **7 Theme Styles:** Tonal Spot, Vibrant, Expressive, Neutral, Monochrome, Rainbow, and Fruit Salad.
- **Light, Dark & AMOLED Black:** Live theme switching across home, search pill, app drawer, folders, popups, and settings.
- **Adaptive Icon Shapes:** Unified Circle (default), Squircle, Rounded Square, and Teardrop shapes across all apps and folders.
- **Dedicated Lumo Settings:** Edge-to-edge Pixel-style settings screen with a live home preview card, icon pack support, dock & search toggles, and animation speed controls.
- **Motion & Performance:** Spring press feedback, emphasized decelerate transitions, and low-overdraw rendering tuned for Android 8 hardware.

## Screenshots

| Home | Drawer | Settings | Theme & style |
|---|---|---|---|
| <img src="docs/screenshots/home.png" width="180"> | <img src="docs/screenshots/drawer.png" width="180"> | <img src="docs/screenshots/settings_main.png" width="180"> | <img src="docs/screenshots/settings_theme.png" width="180"> |

## Install

Download the latest APK from the [Releases](https://github.com/introvert47/lumo/releases) page, open it on your phone, and allow installing from your browser if asked. Then press Home and choose Lumo as your home app. Requires Android 8.0 or newer.

## Status

Lumo is an early release (v0.1.0). The Google feed page is not available, and Lumo's own widgets are planned for the next version. Bug reports are welcome in [Issues](https://github.com/introvert47/lumo/issues).

## Building
See [BUILD.md](BUILD.md) for prerequisites and build instructions:
```bash
./gradlew assembleAospDebug
./gradlew assembleAospRelease
```
For signed release builds, create `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` (falls back to the debug key if absent).

## Licence & Credits
Licensed under the **Apache License, Version 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
- Based on **Rootless Pixel Launcher** by Amir Zaidi
- Based on **AOSP Launcher3**
- Colour generation powered by **Google Material Color Utilities**

Lumo is an independent project and is not affiliated with or endorsed by Google. Pixel and Google are trademarks of Google LLC.
