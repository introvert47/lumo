package com.hamza.lumo.settings;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.android.launcher3.R;
import com.hamza.lumo.floating.FloatingMenuService;
import com.hamza.lumo.theme.LumoColors;


/** The floating menu settings page. */
final class FloatingPage {
    private FloatingPage() {}

    private static void addFloatingChoice(LumoSettingsActivity a, LinearLayout content, LumoColors c, SharedPreferences prefs,
            String title, String key, String[] labels, String[] values, String def) {
        String cur = prefs.getString(key, def);
        View row = LumoSettingsViews.createRowBase(a, c, 0, 0, title,
                LumoSettingsActivity.labelFor(values, labels, cur, labels[0]), false, false);
        row.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                a, c, title, labels, values, cur, (val, lbl) -> {
                    prefs.edit().putString(key, val).apply();
                    FloatingMenuService.restyle(a);
                    a.render();
                }));
        content.addView(row);
    }

    private static void openSettings(LumoSettingsActivity a, Intent intent) {
        try {
            a.startActivity(intent);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            Toast.makeText(a, "Could not open this settings screen", Toast.LENGTH_SHORT).show();
        }
    }

    static void buildFloatingPage(LumoSettingsActivity a, LinearLayout content, LumoColors c) {
        final SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(a.getApplicationContext());
        final boolean connected = FloatingMenuService.isConnected(a);
        boolean on = FloatingMenuService.isEnabled(a) && connected;

        content.addView(LumoSettingsViews.createSwitchRow(
                a, c, R.drawable.fm_dots, 0,
                "Floating menu", "A small button that stays on top of every app",
                on, true, true, false,
                checked -> {
                    prefs.edit().putBoolean(FloatingMenuService.KEY_ENABLED, checked).apply();
                    if (checked && !FloatingMenuService.isConnected(a)) {
                        Toast.makeText(a, "Turn on Lumo floating menu in Accessibility",
                                Toast.LENGTH_LONG).show();
                        openSettings(a, new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    }
                    FloatingMenuService.refresh(a);
                }));

        View access = LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_info, 1, "Accessibility service",
                connected ? "On" : "Off. Tap to open Accessibility settings and turn on Lumo floating menu",
                false, false);
        access.setOnClickListener(v -> openSettings(a, new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        content.addView(access);

        View appInfo = LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_info, 1, "App info & restricted settings",
                "Allow restricted settings (Android 13+), Autostart, and Battery \u2192 No restrictions",
                false, false);
        appInfo.setOnClickListener(v -> openSettings(a,
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.getPackageName()))));
        content.addView(appInfo);

        boolean canWrite = Settings.System.canWrite(a);
        View write = LumoSettingsViews.createRowBase(
                a, c, R.drawable.fm_brightness, 2, "Change system settings",
                canWrite ? "Allowed, needed for the brightness slider"
                        : "Not allowed. The brightness slider needs this. Tap to allow",
                false, true);
        write.setOnClickListener(v -> openSettings(a,
                new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + a.getPackageName()))));
        content.addView(write);

        content.addView(LumoSettingsViews.createSectionHeader(a, c, "Look"));
        content.addView(FloatingMenuService.preview(a, c));
        addFloatingChoice(a, content, c, prefs, "Button style", "pref_float_style",
                new String[]{"Edge handle", "Dots pill", "Round button"},
                new String[]{"handle", "dots", "circle"}, "handle");
        addFloatingChoice(a, content, c, prefs, "Button size", "pref_float_size",
                new String[]{"Small", "Medium", "Large"}, new String[]{"s", "m", "l"}, "m");
        addFloatingChoice(a, content, c, prefs, "Menu size", "pref_float_menu_size",
                new String[]{"Compact", "Medium", "Large"}, new String[]{"s", "m", "l"}, "m");
        addFloatingChoice(a, content, c, prefs, "Volume and brightness sliders", "pref_float_slider_size",
                new String[]{"Thin", "Medium", "Thick"}, new String[]{"s", "m", "l"}, "m");
        addFloatingChoice(a, content, c, prefs, "Visibility when idle", "pref_float_alpha",
                new String[]{"Faint", "Normal", "Solid"}, new String[]{"45", "80", "100"}, "80");
        String[][] colours = {
                {"Button colour", "pref_float_color_pill"},
                {"Button mark colour", "pref_float_color_icon"},
                {"Menu background", "pref_float_color_panel"},
                {"Menu button colour", "pref_float_color_button"},
                {"Menu icon colour", "pref_float_color_button_icon"},
                {"Slider colour", "pref_float_color_slider"}};
        int[] themed = {c.surfaceContainerHigh, c.primary, c.surfaceContainerHigh,
                c.secondaryContainer, c.onSecondaryContainer, c.primary};
        for (int i = 0; i < colours.length; i++) {
            a.addColourRow(content, c, prefs, colours[i][0], colours[i][1], themed[i], () -> {
                FloatingMenuService.restyle(a);
                a.render();
            });
        }

        content.addView(LumoSettingsViews.createSectionHeader(a, c, "Buttons in the menu"));
        addFloatingToggle(a, content, c, prefs, "pref_float_back", "Back", true, R.drawable.fm_back);
        addFloatingToggle(a, content, c, prefs, "pref_float_home", "Home", true, R.drawable.fm_home);
        addFloatingToggle(a, content, c, prefs, "pref_float_recents", "Recents", true, R.drawable.fm_recents);
        addFloatingToggle(a, content, c, prefs, "pref_float_volume", "Volume slider", true, R.drawable.fm_volume_up);
        addFloatingToggle(a, content, c, prefs, "pref_float_brightness", "Brightness slider", true, R.drawable.fm_brightness);
        addFloatingToggle(a, content, c, prefs, "pref_float_dim", "Extra dim", false, R.drawable.fm_dim);
        addFloatingToggle(a, content, c, prefs, "pref_float_torch", "Flashlight", false, R.drawable.fm_flashlight);
        addFloatingToggle(a, content, c, prefs, "pref_float_notifications", "Notifications", false, R.drawable.fm_notifications);
        addFloatingToggle(a, content, c, prefs, "pref_float_quick", "Quick settings", false, R.drawable.fm_tune);

        TextView note = new TextView(a);
        note.setText("The floating menu runs as an accessibility service, so Android shows no "
                + "notification for it. Android will show a warning when you turn it on. Lumo does "
                + "not read your screen. It only draws the button and presses Back, Home, Recents "
                + "and the notification shade when you tap them.");
        note.setTextColor(c.onSurfaceVariant);
        note.setTextSize(14);
        note.setPadding(LumoSettingsViews.dp(a, 16), LumoSettingsViews.dp(a, 20), LumoSettingsViews.dp(a, 16), 0);
        content.addView(note);
    }

    private static void addFloatingToggle(LumoSettingsActivity a, LinearLayout content, LumoColors c, SharedPreferences prefs,
            String key, String title, boolean def, int icon) {
        boolean icons = LumoSettingsViews.sIcons;
        LumoSettingsViews.sIcons = true;
        content.addView(LumoSettingsViews.createSwitchRow(
                a, c, icon, 0, title, null, prefs.getBoolean(key, def), true, false, false,
                checked -> {
                    prefs.edit().putBoolean(key, checked).apply();
                    FloatingMenuService.restyle(a);
                }));
        LumoSettingsViews.sIcons = icons;
    }
}
