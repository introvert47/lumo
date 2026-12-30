# Lumo: context for Claude (updated 2026-12-30)

## Project
Lumo is Hamza Nasir's open-source Android launcher, a fork of Rootless Pixel Launcher (Amir Zaidi), based on
AOSP Launcher3 (Android 8.1). Goal: Pixel / Material You look and feel on Android 8 through Android 16.
Repo: github.com/introvert47/lumo. Test phone: Huawei P Smart, Android 8.0, weak GPU.
minSdk 26, targetSdk 36, compileSdk 36, AGP 8.9.1.

## Version
- Current: **0.8.3, versionCode 13** (built and verified as `build/outputs/apk/aosp/release/lumo.apk`).
- Next: bump versionName/versionCode in `build.gradle` and add a new section at the top of `RELEASE_NOTES.md`.

## How we work
- Hamza uploads the source zip or shares the local repo, edits are applied, APK is built and tested on device.
- Always update `README.md` and `RELEASE_NOTES.md` when the app changes.
- README is for users: what it is, features, install, permissions, credits, licence. No build section.
- Keep replies short and token use low.

## Build and signing
    gradle assembleAospRelease    -> build/outputs/apk/aosp/release/launcher-aosp-release.apk (copied to lumo.apk)
- `gradlew.bat` is not currently in the repo root; built locally with JDK 21 (`jbr-21.0.13.1`) and Gradle 9.6.0
  (AGP 8.9.1 requires Gradle >= 8.11.1; Gradle 8.9 fails the version check).
- Package `com.hamza.lumo` for debug AND release (no suffix), so either updates the installed app.
- Release is signed with the Android debug key unless `keystore.properties` exists. Do not change keys
  casually: users would have to uninstall. Hamza should back up `debug.keystore`.

## Rules
- Keep `LICENSE`, `NOTICE`, `assets/license.html` and Rootless / AOSP credits.
- Do not touch `src/amirz/aidlbridge`.
- Keep the compact 5-icon Pixel home look; new layout options default to it.
- No blur or RenderScript (slow phone). No Lumo feed.

## Code map (`src/com/hamza/lumo/`)
- `theme/`: `LumoTheme` (prefs -> scheme), `LumoColors` (9 styles, contrast, own accent/background/text), `LumoColorPickerDialog`, `mcu/`
- `settings/`: `LumoSettingsActivity`, `LumoSettingsViews` (rows; `groupRows` makes cards), `AboutPage`, `WeatherPage`, `FloatingPage`, `FolderDialogs`, `LumoBackup`, `M3Switch`
- `floating/`: `FloatingMenuService` (accessibility service; handle/dots/circle, sizes, colours, extra dim, `preview()`)
- `widgets/`: 12 widgets + search widget (`LumoWidgets`, `LumoWidgetsMore`, `LumoLiveUpdates`, `LumoMediaListener`, `LumoToggleReceiver`)
- `home/`: `HomeMenu` (long press), `SmartSearch`, `WebSuggestions`, `DrawerFolders*`, `AppMatch`, `AppUsage`, `AppShortcuts`, `SearchEngines`, `LumoGrid`
- `update/`: `LumoUpdater`, `UpdateReceiver`, `Version`
- `weather/`: `LumoWeather` (Open-Meteo), `motion/`: `LumoMotion`, `CrashLog`
- Launcher3 hooks: `allapps/AlphabeticalAppsList` + `AllAppsGridAdapter`, `nexuslauncher/qsb/FallbackAppsSearchView`, `Launcher.java`

## Fixed in v0.8.1 (2026-12-30 audit & build)
17 files modified in `src/com/hamza/lumo/`:
- **Theme & contrast**:
  - `LumoColors.java`: raised custom-accent contrast floor from `3.0` to `4.5:1` (20 steps) and ensured custom `onSurfaceVariant` maintains `>= 4.5:1` contrast (fixes dark-purple headings on AMOLED).
  - `LumoTheme.java`: guarded `Double.parseDouble(contrast)` (fallback `0.0`); removed `LumoWidgets.updateAll(app)` from inside `synchronized refresh(...)` to avoid holding the lock while dispatching redraws; moved `small.recycle()` into `finally`.
  - `LumoColorPickerDialog.java`: called `requestDisallowInterceptTouchEvent(true)` on `ACTION_DOWN` in `SvSquareView`/`HueBarView`; scaled hue thumb width in `dp`.
- **Floating menu**:
  - `FloatingMenuService.java`: added `safeUpdateLayout()` (`mWm != null`, `mRoot != null && mRoot.isAttachedToWindow()`, catches `IllegalArgumentException`) across all `updateViewLayout` calls; guarded `idleAlpha()` (`NumberFormatException`), `mWorker`, `mWm`, `setDim()`, `Settings.System.putInt()` (`SecurityException`), `ACTION_MANAGE_WRITE_SETTINGS` (`ActivityNotFoundException`), top-edge `y` clamping (`>= dp(24)`), and `panel.post()`; softened pill/panel hairline stroke via `subtleEdge(c.outlineVariant)` (~35% alpha).
- **Widgets**:
  - `LumoWidgets.java`: guarded `pref_widget_opacity` parsing; null-checked `AlarmManager` in `glanceLine()`; tightened cookie clock digit scale from `0.24f` to `0.21f`; added wallpaper-aware ink adaptation when `bgAlpha < 170` on clock, cookie, battery, weather, and date widgets.
  - `LumoWidgetsMore.java`: null-checked `np.pkg` before `getLaunchIntentForPackage()`; guarded `rounded(Bitmap, float)` against null/recycled/zero-size bitmaps.
  - `LumoLiveUpdates.java`: skipped redundant `KEY_TORCH` prefs writes and redraws when torch state is unchanged; passed `Context.RECEIVER_NOT_EXPORTED` on API 33+.
  - `LumoMediaListener.java`: null-checked `MediaSessionManager` and caught `SecurityException` in `onListenerDisconnected()`; guarded `Bitmap.createScaledBitmap()` against recycled/empty bitmaps.
- **Networking, backup & updater**:
  - `LumoWeather.java`: removed premature `sFetching = false` on city-changed early return (let `finally` own it); validated/URL-encoded `lat`/`lon`.
  - `WebSuggestions.java`: cleared `sPending` on execution start; checked `q.equals(sLatest)` before invoking `onReady.run()` on main thread.
  - `LumoBackup.java`: added 1 MB `MAX_BACKUP_BYTES` limit on restore; validated numeric string prefs (`pref_theme_contrast`, `pref_float_alpha`, `pref_widget_opacity`).
  - `LumoUpdater.java`: null-checked `worker[0]` on cancel; guarded `dialog.dismiss()` and error toasts against finishing/destroyed activities (`IllegalArgumentException` caught).
- **Home menu & settings UI**:
  - `HomeMenu.java`: guarded `PopupWindow.showAtLocation()` against finishing/destroyed activities, null window token, and `BadTokenException`.
  - `LumoSettingsActivity.java`: cached all 4 window insets and only re-rendered when insets changed; `refreshThemeAndRender()` explicitly calls `LumoWidgets.updateAll(...)`; `buildHiddenPage()` checks `!isDestroyed()` and calls `LumoSettingsViews.groupRows(content, c)` after async load.
  - `LumoSettingsViews.java`: replaced hardcoded `"Saturday, 19 Dec"` in theme preview card with `DateFormat.format("EEEE, d MMM", new Date())`; added ripple feedback to bottom-sheet choice items.
  - `AboutPage.java`: destroyed license `WebView` on dialog dismiss; null-checked `ClipboardManager`; caught `ActivityNotFoundException` on GitHub link.
  - `WeatherPage.java`: moved `LumoTheme.invalidate(app)` onto the weather fetch callback thread; guarded error toast with `!isFinishing() && !isDestroyed()` and app context.

## Verification status (2026-12-30)
- `VersionTest`: 7/7 passed
- `SmartSearchTest`: 36/36 passed
- `AppMatchTest`: 11/11 passed
- `ThemeTest`: 1944 theme combinations readable (with `androidx.annotation` stubs)
- Custom accent contrast check: all dark-on-AMOLED and light-on-light checks passed (`4.52:1` – `5.32:1`)
- Release APK built with `gradle assembleAospRelease` (R8 + lint vital): `BUILD SUCCESSFUL`
  - Verified with `aapt dump badging`: `package='com.hamza.lumo' versionCode='11' versionName='0.8.1' sdkVersion='26' targetSdkVersion='36'`
- **Not verified on device**: no ADB device was connected.

## Known issues / next ideas
- Older Launcher3/NexusLauncher files (`NexusLauncher.java`, `Launcher.java`, `HotseatQsbWidget.java`, `SmartspaceController.java`, etc.) still call `registerReceiver()` without `RECEIVER_EXPORTED` / `RECEIVER_NOT_EXPORTED`; audit these if any `SecurityException` appears on Android 14–16.
- First drawer swipe lag: needs `adb shell dumpsys gfxinfo com.hamza.lumo framestats`.
- Recents glitch: needs `adb logcat -d` right after it happens.
- Add `gradlew`/`gradlew.bat` and `gradle-wrapper.jar` if command-line wrapper builds are desired.
- On-device smoke check recommended (`tools/smoke_test.sh`) across Android 8 and Android 14–16.
