# Lumo

Lumo is an updated version of **Rootless Pixel Launcher** by Amir Zaidi, which is itself built on the Android Open Source Project's Launcher3. It keeps the compact Pixel layout that made Rootless good: five icons in the dock, no wasted space. On top of that it adds Material You colours, 22 widgets, its own settings screen and a feed page.

It runs on Android 8.0 and newer. It is made and tested on a Huawei P Smart (Android 8.0).

| Home | Drawer | Settings | Theme & style |
|---|---|---|---|
| <img src="docs/screenshots/home.png" width="180"> | <img src="docs/screenshots/drawer.png" width="180"> | <img src="docs/screenshots/settings_main.png" width="180"> | <img src="docs/screenshots/settings_theme.png" width="180"> |

## What is new compared with Rootless Pixel Launcher

- **Material You colours on Android 8.** The colours come from your wallpaper, from a preset, or from a colour you pick. There are seven styles, light, dark and AMOLED black.
- **22 widgets**, all in your theme colours, all resizable down to one cell. See the list below.
- **Lumo feed.** Swipe right from the first home screen for the date, weather and a stack of widgets. It needs no Google app.
- **Settings built in.** One flat, Pixel-style settings screen, no second app.
- **Pixel-style long-press menu** on the home screen: Wallpaper & style, Widgets, Apps list, Home settings.
- **Weather without an account.** Pick a city and the weather shows under the date, from Open-Meteo.
- **Floating menu.** A small three-dot button over every app with volume, brightness, flashlight, Back, Home, Recents, notifications and quick settings. It runs as an accessibility service, so there is no notification.
- **More control.** Home grid up to 6 x 6, icon size, label size, dock icons, drawer columns, hidden apps, icon shapes, icon packs, web search engine choice, backup and restore.
- **Faster first drawer swipe** and fixes for several crashes and glitches in the original.

## Widgets

Clock, cookie clock, stack clock, pill clock, analog clock, world clock, at a glance, weather, sunrise and sunset, date, calendar, year progress, battery, battery ring, storage, memory, quick toggles (Wi-Fi, Bluetooth, flashlight, sound), music, note, quick apps, dice and search.

Widget colours can follow your theme, use the blue Pixel phones start with, or use a colour you pick for widgets only.

## Install

Download the latest APK from the [Releases](https://github.com/introvert47/lumo/releases) page, open it, and allow installs from your browser if asked. Press Home and choose Lumo.

## Notes

- **Google feed.** Google only serves its feed to launchers it knows. If you install the Google app and the Pixel Bridge helper app that Rootless Pixel Launcher uses, Lumo can show it. Without them Lumo shows its own feed instead.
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
