# Lumo

Lumo is an updated version of **Rootless Pixel Launcher** by Amir Zaidi, which is itself built on the Android Open Source Project's Launcher3. It keeps the compact Pixel layout that made Rootless good: five icons in the dock, no wasted space. On top of that it adds Material You colours, twelve widgets, its own settings screen and smart search.

It runs on Android 8.0 and newer. It is made and tested on a Huawei P Smart (Android 8.0).

| Home | Drawer | Settings | Theme & style |
|---|---|---|---|
| <img src="docs/screenshots/home.png" width="180"> | <img src="docs/screenshots/drawer.png" width="180"> | <img src="docs/screenshots/settings_main.png" width="180"> | <img src="docs/screenshots/settings_theme.png" width="180"> |

## What is new compared with Rootless Pixel Launcher

- **Smart search in the drawer.** Type `12*8` or `15% of 200` and tap the result to copy it. Type a web address, email or phone number and the row below the search box opens, emails or dials it. Anything else searches the web with the engine you choose.
- **Material You colours on Android 8**, from your wallpaper, a preset or your own colour, with light, dark and AMOLED black.
- **Twelve widgets** in your theme colours, resizable down to one cell.
- **Floating menu** you can shape: choose its buttons and sliders. It runs as an accessibility service, so it shows no notification.
- **Pixel-style long-press menu** and settings built into the launcher.
- **Weather without an account**, from Open-Meteo.
- **More control:** home grid, icon and label size, dock icons, drawer columns, hidden apps, icon shapes, icon packs, backup and restore.

## Widgets

Clock, cookie clock, analog clock, at a glance, weather, date, calendar, battery, music, quick toggles, note and search.

Widget colours can follow your theme, use the blue Pixel phones start with, or use a colour you pick for widgets only.

## Install

Download the latest APK from the [Releases](https://github.com/introvert47/lumo/releases) page, open it, and allow installs from your browser if asked. Press Home and choose Lumo.

## Notes

- **Music widget** needs notification access to read the song title. Buttons work without it.
- **Floating menu** needs you to turn on "Lumo floating menu" once in Android's Accessibility settings. Lumo does not read your screen.
- Lumo is early software. Please report bugs in [Issues](https://github.com/introvert47/lumo/issues).

## Build

See [BUILD.md](BUILD.md).

```bash
./gradlew assembleAospDebug
./gradlew assembleAospRelease
```

For a signed release build, create `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Without it the build uses the debug key.

## Credits and licence

Licensed under the **Apache License 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

- **Rootless Pixel Launcher** by Amir Zaidi. Lumo is an updated version of it.
- **Android Open Source Project** (Launcher3).
- **Material Color Utilities** by Google, for the colour engine.
- Weather data from [Open-Meteo](https://open-meteo.com).

Lumo is an independent project. It is not affiliated with or endorsed by Google. Pixel and Google are trademarks of Google LLC.
