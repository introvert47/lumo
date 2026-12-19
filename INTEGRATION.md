# Lumo theme engine (drop-in, new files only)

Copy `src/com` into the project's `src/` folder. Nothing existing is overwritten.

## What is in it
- `com/hamza/lumo/mcu/**`: Google's Material Color Utilities (Apache 2.0), moved into our package.
  Pure Java. Compiles on its own with JDK 21 (tested).
- `LumoColors`: one seed colour in, a full Material You scheme out (primary, containers, surfaces,
  outline, error...), light or dark. Tested: seed #6750A4 gives light primary #65558F and dark
  primary #CFBDFE, matching Android 12.
- `SeedPicker`: picks the best seed colour from wallpaper pixels. Tested on synthetic images.
- `LumoTheme`: Android glue (reads wallpaper, reads settings, caches). NOT compiled yet, because
  it needs the Android SDK. Expect small fixes.

## Wiring it up (next step, after the build works)
1. Call `LumoTheme.refresh(context)` in the Launcher's onCreate and whenever the wallpaper changes
   (the existing WallpaperColorInfo listener is the right hook).
2. Replace the hard-coded colours in these places with `LumoTheme.get(ctx)` values:
   - search pill / QSB: surfaceContainerHigh, text onSurfaceVariant
   - app drawer background: surface (with alpha), fast-scroll: primary
   - folders and popups: surfaceContainer, icons onSurfaceVariant
   - dock: surfaceContainer with alpha
   - widget picker, dialogs: surface, primaryContainer for selected items
3. Settings keys the settings screen will write: pref_theme_source, pref_theme_seed, pref_theme_mode.
