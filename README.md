# Lumo

Lumo is a home screen launcher for Android that brings the Pixel look to phones that never had it. It keeps a clean, compact layout with five icons in the dock, and adds Material You colours, widgets and search, even on Android 8.

It is free, open source, and runs on Android 8.0 and newer. It is made and tested on a Huawei P Smart.

| App list | Floating menu | Widgets | Settings |
|---|---|---|---|
| <img src="docs/screenshots/drawer.jpg" width="200"> | <img src="docs/screenshots/floating_menu.jpg" width="200"> | <img src="docs/screenshots/widgets.jpg" width="200"> | <img src="docs/screenshots/settings.png" width="200"> |

## What you get

### Search
Swipe up and type, and matching apps appear as you go. Web search in the app list is optional and off by default. The search box also does sums (`12*8`, `15% of 200`), converts units (`5 km to mi`), starts timers (`timer 5 min`) and opens web addresses, emails and phone numbers.

### Your colours
Take colours from your wallpaper, pick a preset, or set your own accent, background and text. Light, dark and pure black are all there, with nine colour styles and three contrast levels.

### Floating menu
A small handle that stays on screen over any app, with volume, brightness, torch, extra dim and shortcuts. Choose its shape, size, colours and which buttons it shows.

On Xiaomi phones, enable **Autostart** and set **Battery saver** to **No restrictions** for Lumo so the floating menu stays running.

### Widgets
Clock, cookie clock, analog clock, at a glance, weather, date, calendar, battery, music, quick toggles, note and search. They follow your theme or use their own colour, with round, soft or square corners.

### Home screen and app list
- Drawer folders, and renaming or hiding apps from the long-press menu
- Home screen lock
- Double tap for search, apps, notifications, flashlight or camera
- Grid, icon size, label size, icon shape and icon packs
- Pixel-style long-press menu
- Weather with no account needed
- Backup and restore for your settings
- Updates from inside the app

## Install

1. Download the latest APK from [Releases](https://github.com/introvert47/lumo/releases).
2. Open it, and allow installs from your browser if Android asks.
3. Press Home and choose Lumo.

## Privacy and permissions

- **Web suggestions** send what you type to Google, or to DuckDuckGo if you use another search engine. They are off unless you switch on Web search in app list in Settings > App list.
- **Updates** are checked only when you tap Check for updates. If a newer version is out, Lumo opens the GitHub Releases page in your browser.
- **Calendar access** is only for showing your next event in At a Glance.
- **Notification access** lets the music widget show the song title. Its buttons work without it.
- **Accessibility service** is needed for the floating menu. Lumo does not read your screen.
- **All installed apps** (`QUERY_ALL_PACKAGES`) is needed so the launcher can list your apps.

Lumo is early software. Please report bugs in [Issues](https://github.com/introvert47/lumo/issues).

## Credits and licence

Licensed under the **Apache License 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

- **Rootless Pixel Launcher** by Amir Zaidi. Lumo is an updated version of it.
- **Android Open Source Project** (Launcher3).
- **Material Color Utilities** by Google, for the colour engine.
- Weather data from [Open-Meteo](https://open-meteo.com).

Lumo is an independent project. It is not affiliated with or endorsed by Google. Pixel and Google are trademarks of Google LLC.
