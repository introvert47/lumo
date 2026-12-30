# Lumo v0.8.3

## New
- Redesigned widget list.

## Fixes
- The floating menu now runs in its own lightweight process (`:floating`) and is less likely to close when you clear Recents or don't use Lumo as your home screen.
- Removed `REQUEST_INSTALL_PACKAGES` (Check for updates now opens GitHub Releases in your browser) to reduce Play Protect warnings; removed the duplicate `READ_EXTERNAL_STORAGE` declaration.
- Added an **App info & restricted settings** shortcut in Settings > Floating menu for Android 13–16.
- Updated floating menu screen bounds to use `WindowMetrics` on Android 11+ (fixes multi-window/foldable positioning), guarded system settings intents against missing screens, and null-checked `WifiManager` in quick toggles.
- Fixed "App not installed" (error -127) on Xiaomi HyperOS (Android 16) by removing the conflicting `INSTALL_SHORTCUT` permission declaration and `permissionGroup` attributes from `READ_SETTINGS` and `WRITE_SETTINGS`.
- Widgets now automatically update their colours again after a wallpaper change or system dark mode switch (dispatched in the background outside the theme lock).


# Lumo v0.8.1

## New
- Long-press an app to rename it or hide it from the app list.
- Double tap the home screen to turn on the flashlight or open the camera.
- Update Lumo from Settings > About and backup > Check for updates.
- If Lumo crashes, Settings > About and backup shows the last crash report. It stays on your phone.

## Fixes
- A damaged backup file can no longer change a setting into a kind that crashes Lumo, and oversized or invalid numeric values are rejected.
- Built for Android 8 through Android 16: the back button and gesture keep working, settings stay clear of screen edges in landscape, and live widget broadcasts use safe registration on Android 13+.
- Changing icon or grid settings no longer crashes Lumo on Android 12 and newer.
- Long-pressing a widget or folder on Android 9 and newer no longer crashes Lumo.
- Resizing a widget: a failed resize or widget redraw is now logged and no longer closes Lumo.
- Resizing a widget after changing the grid can no longer push it off the screen.
- Widgets get the right size after a grid change without restarting Lumo.
- A widget removed while its resize frame is open is no longer saved to the wrong place.
- Leaving settings while a city search or update check is running no longer crashes Lumo.
- Widgets now redraw in the background, off the home screen's thread, and redundant flashlight updates are skipped.
- Translucent widgets now switch text and icon colour to stay readable over light or dark wallpapers.
- Cookie clock digits are slightly smaller so they sit comfortably inside the shape.
- Custom dark accents on AMOLED (and light accents on light themes) now stay readable for headings and controls.
- Floating menu: safer layout updates during drags, animations, rotation and brightness permission changes, plus a softer panel border.
- Fixed a weather fetch race condition when switching cities quickly and prevented stale web suggestions from flashing in search.
- Hidden apps in Settings now sit in a rounded card, the theme preview shows today's date, bottom-sheet items ripple on tap, and Settings avoids unnecessary full redraws.
- Fixed potential crashes and leaks in the long-press menu, music widget album art, color picker dragging, and the open-source licenses dialog.


# Lumo v0.6.1

## New
- Extra dim: a floating menu button that darkens the screen below minimum brightness (Settings > Floating menu).

## Changes
- Now targets Android 14. On Android 10 and newer the Wi-Fi widget button opens the Wi-Fi panel, and on 12 and newer Bluetooth opens its settings.
- App search shows apps as you type, with no web rows. Web search is now optional and off by default (Settings > App list).

## Fixes
- Floating menu: volume and brightness sliders no longer stall while you drag.
- Floating menu: the button returns to its own spot after the menu closes, and no longer fights a drag while snapping to the edge.
- Floating menu: brightness asks for permission again if you declined it earlier.
- Less work in the background: a battery change now redraws only the two widgets that show it.
- Web suggestions skip outdated requests, so they keep up on a slow connection.
- Cookie clock digits now scale with the widget and stay inside the shape.
- A dark accent of your own on a dark background (or a light one on light) is adjusted so headings and the floating handle stay visible.


# Lumo v0.5.1

## Floating menu, redesigned
- Three button styles: edge handle (new default), dots pill and round button, in three sizes.
- Choose how visible it is when idle.
- Your own colours for the button, its mark, the menu, its buttons, icons and sliders.
- New menu with large rounded buttons, thick sliders with the icon inside, and new outline icons.

## Web search in the app list
- Searching shows a Web section with suggestions, then matching apps under it. Turn suggestions off in Settings > App list.
- The search row now shows what it will search for.
- Links, emails, numbers and calculations are never sent for suggestions.
- A song change redraws only the music widget, not every widget.

## Settings, reorganised
- Main page grouped into How it looks, Your screens and Extras, with plainer names.
- Related settings sit together in rounded cards.
- Pages slide sideways, and keep your scroll position after a change.
- Home settings grows out of the long-press menu when you tap it.
- Floating menu: choose the menu size and how thick the sliders are (smaller by default).
- Debug builds now update the installed app instead of installing a second copy.

## Theme control
- Pick your own accent, background and text colour. A text colour that can't be read is ignored.
- Contrast: standard, medium or high.
- Two more styles (Fidelity, Content) and four more presets (Cherry, Indigo, Olive, Coral).
- Widget corners: round, soft or square.

## New
- Drawer folders: group apps at the top of the drawer (Settings > App drawer). Foldered apps leave the A-Z list but search still finds them.
- Live preview of the floating menu in its settings.
- Type "timer 5 min" in search to start a timer.
- At a Glance widget can show your next calendar event (Settings > Widgets).
- Lock home screen switch (Settings > Home screen). App shortcuts still work while locked.
- Tapping the music widget opens the player.
- The search widget opens Lumo's own search with the keyboard.
- Long-press menu rows ripple and slide in one after another.

## Fixed
- Widgets hid their small text even when tall enough (they measured the landscape height).
- "Custom" widget colour showed a different default in Settings than the widget used.

## New permissions
- Set alarm, for timers from search.
- Read calendar, only if you turn on calendar events.

# Lumo v0.4.1

Lumo is an updated version of Rootless Pixel Launcher by Amir Zaidi.

## New
- Smart search in the drawer: calculator (tap to copy), web links, email and phone numbers, and web search with your choice of engine.
- Twelve widgets: clock, cookie clock, analog clock, at a glance, weather, date, calendar, battery, music, quick toggles, note and search. They resize down to one cell and hide small text when there is no room.
- Floating menu with a volume slider and a brightness slider. You choose the buttons. No notification.
- Pixel-style long-press menu, date and weather on the home screen, home grid and size options.
- Settings: flat Pixel style, backup, restore and reset.

- Drawer search finds apps by initials ("yt"), middle of the name ("tube") and with one typo ("watsapp"). Best match comes first.
- The keyboard's search key opens the top app (or the calculator, link, email or phone action), else searches the web.
- Double tap the home screen to search, open the drawer or open notifications (Settings > Home screen). Off by default.
- Apps you open most rank first among equal matches.
- Unit conversion in search: "5 km to mi", "100 c to f", "2 gb to mb".
- Type "wifi", "bluetooth", "battery" and similar to open that settings page.
- The calculator accepts thousands commas.

## Changed
- Tapping the drawer search bar always opens Lumo's own search.
- There is no feed page. Swiping right on the first home screen does nothing.
- Fewer widgets than the earlier test builds: the ones that did not work well are gone. Remove any of them from your home screen.
- The default colour is the blue Pixel phones start with.

## Fixed
- Changing the weather city could keep showing no weather for two minutes, or show the old city's.
- The flashlight button in the widget and floating menu could disagree about whether it was on.
- The floating pill could end up off screen after rotating.
- The music widget kept a listener after notification access was turned off.
- A damaged backup file could be half restored.
- Swiping down opened notifications even with the setting off.
- Volume buttons in the floating menu no longer open the slow system volume panel.
- Slow first swipe up, widgets updating late, and weather retrying again and again without a network.
- A menu left open when going to recents.

# Lumo v0.3.1

## Fixed
- Slow first swipe up. Each time the drawer opened, the app suggestions asked Android about up to 30 placeholder apps on the main thread. Lumo now looks them up once in the background and reuses the answers.
- Leaving for recents with the long-press menu open could leave the menu on screen when you came back. It now closes, and the drawer layer is reset when Lumo goes to the background.

## New
- Google feed switch in Settings > Dock & search. It needs the Google app and Rootless Pixel Bridge (by Amir Zaidi) installed, and Lumo says so if the bridge is missing.
- Swipe down for notifications (Settings > Home screen). Off by default.

# Lumo v0.3.0

## Home screen
- Long-pressing an empty spot opens a small menu next to your finger: Wallpaper & style, Widgets, Apps list, Home settings. The home screen no longer zooms out.
- The date is bigger and left-aligned. If you choose a city in Settings > Home screen > Weather, the temperature and conditions appear under it.
- New home grid setting (4 x 4 up to 6 x 6). Lumo restarts when you change it, and icons that no longer fit are removed.

## Widgets
- Lumo widgets now show up in the widget picker. The launcher was hiding its own package before.
- New: cookie clock, weather and date widgets. At a glance now shows the weather too.

## Drawer
- The "search more" button under the search box now searches the web instead of the Play Store.

## Floating menu
- New pill with drawn dots, and it grows open and closes with a short animation.
- The notification is plainer. Android needs one for a service that stays on, and Settings > Floating menu has a shortcut to hide it.

# Lumo v0.2.0

## Fixed
- The home screen no longer rebuilds itself when nothing changed. Every theme refresh used to create a fresh colour object, and the launcher took that as a reason to restart its home screen the next time you opened it. On a slow phone that showed up as long waits when opening the drawer.
- The new icon: flat dark background, an off-white L and one warm dot. It also has a layer for themed icons on Android 13 and newer.

## Changed
- Settings opens from the home screen long-press menu only. The separate "Lumo Settings" icon is gone.
- Settings uses Material 3 controls: switches, a segmented button for theme mode, section titles and tonal icon circles.

## New
- Four widgets that follow your theme colours: clock, at a glance (date plus next alarm or battery), battery and search.
- Floating menu (Settings > Floating menu): a three-dot button that stays above every app. Tap it for volume, brightness, flashlight, notifications, quick settings and home. It needs "Display over other apps", and the brightness slider needs "Change system settings".

# Lumo v0.1.1

Fixes and small features on top of v0.1.0.

## Fixed
- **Icon shape now really changes.** Picking a shape in Settings clears the icon cache, restarts Lumo and brings you back to Settings. Before, nothing visible happened.
- **Dock & search switches work.** "Show search pill" and "Show G icon" now apply as soon as you go back to the home screen.
- **"Hide app" works without an icon pack.** The hide option in an app's Edit menu used to do nothing unless an icon pack was selected.
- The Gestures page only showed text and did nothing, so it was removed until there are real gestures to set.
- A proper back arrow in Settings and the correct version number in About.

## New
- **Hidden apps** (Settings > App drawer): turn apps off from the drawer and from search.
- **Show icon labels** (Settings > Home screen): hide the app names under home screen icons.
- **Icon background** (Settings > Theme & style): choose white or your theme colour behind older, non-adaptive icons. The theme colour is applied when you change this setting or restart Lumo.

# Lumo v0.1.0

First public release of **Lumo**, a lightweight, Pixel-style Material You launcher for Android 8.0+ (Oreo and newer).

## What's New in v0.1.0
- **Material You Dynamic Colour Engine:** Powered by Google Material Color Utilities, supporting Wallpaper colours (with optional full-bitmap extraction), 8 built-in presets, and a custom HSV colour picker.
- **7 Theme Styles & Modes:** Tonal Spot, Vibrant, Expressive, Neutral, Monochrome, Rainbow, and Fruit Salad — in System, Light, Dark, and pure-black **AMOLED** dark mode.
- **Unified Adaptive Icon Shapes:** Circle (default), Squircle, Rounded Square, and Teardrop applied consistently across the home screen, dock, folders, and app drawer, with custom **Lumo** and **Lumo Settings** adaptive icons.
- **Pixel-Style Lumo Settings:** Built-in Material You settings app with live theme preview card, rounded card groups, bottom-sheet pickers, and zero-bloat controls.
- **Smooth Motion & Low-End Performance:** Spring icon press feedback, emphasized decelerate transitions, configurable animation speed (`Off` / `Slow` / `Normal` / `Fast`), and hardware-layered drawer transitions tuned for older devices.
