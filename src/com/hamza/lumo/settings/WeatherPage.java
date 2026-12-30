package com.hamza.lumo.settings;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.View;
import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.android.launcher3.R;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

import java.util.List;


/** The weather settings page and city search. */
final class WeatherPage {
    private WeatherPage() {}

    static void buildWeatherPage(LumoSettingsActivity a, LinearLayout content, LumoColors c) {
        final SharedPreferences prefs =
                PreferenceManager.getDefaultSharedPreferences(a.getApplicationContext());
        boolean hasCity = com.hamza.lumo.weather.LumoWeather.hasCity(a);
        View cityRow = LumoSettingsViews.createRowBase(
                a, c, R.drawable.w_cloud, 0, "City",
                hasCity ? com.hamza.lumo.weather.LumoWeather.cityName(a) : "Not set. Tap to search",
                true, false);
        cityRow.setOnClickListener(v -> showCitySearch(a));
        content.addView(cityRow);

        final String unit = prefs.getString(com.hamza.lumo.weather.LumoWeather.KEY_UNIT, "c");
        View unitRow = LumoSettingsViews.createRowBase(
                a, c, R.drawable.w_sunny, 1, "Temperature unit",
                "f".equals(unit) ? "Fahrenheit" : "Celsius", false, true);
        unitRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                a, c, "Temperature unit", new String[]{"Celsius", "Fahrenheit"},
                new String[]{"c", "f"}, unit,
                (val, lbl) -> {
                    prefs.edit().putString(com.hamza.lumo.weather.LumoWeather.KEY_UNIT, val).apply();
                    com.hamza.lumo.widgets.LumoWidgets.updateAll(a.getApplicationContext());
                    LumoTheme.invalidate(a);
                    a.render();
                }));
        content.addView(unitRow);

        TextView note = new TextView(a);
        note.setText("Weather comes from Open-Meteo. You do not need an account or location access. "
                + "It shows on the home screen and in the Lumo weather and at a glance widgets.");
        note.setTextColor(c.onSurfaceVariant);
        note.setTextSize(14);
        note.setPadding(LumoSettingsViews.dp(a, 16), LumoSettingsViews.dp(a, 20), LumoSettingsViews.dp(a, 16), 0);
        content.addView(note);
    }

    private static void showCitySearch(LumoSettingsActivity a) {
        final android.widget.EditText input = new android.widget.EditText(a);
        input.setHint("City name");
        input.setSingleLine(true);
        new android.app.AlertDialog.Builder(a)
                .setTitle("Search for a city")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Search", (d, w) -> {
                    final String q = input.getText().toString().trim();
                    if (q.isEmpty()) return;
                    new Thread(() -> {
                        try {
                            final java.util.List<com.hamza.lumo.weather.LumoWeather.City> found =
                                    com.hamza.lumo.weather.LumoWeather.search(q);
                            a.runOnUiThread(() -> showCityResults(a, found));
                        } catch (Exception e) {
                            a.runOnUiThread(() -> {
                                if (!a.isFinishing() && !a.isDestroyed()) {
                                    Toast.makeText(a.getApplicationContext(),
                                            "Could not search. Check your connection.",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    }).start();
                })
                .show();
    }

    private static void showCityResults(LumoSettingsActivity a, final java.util.List<com.hamza.lumo.weather.LumoWeather.City> found) {
        // The search can finish after the user has left; a dialog then would crash Lumo.
        if (a.isFinishing() || a.isDestroyed()) return;
        if (found.isEmpty()) {
            Toast.makeText(a, "No city found", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[found.size()];
        for (int i = 0; i < names.length; i++) names[i] = found.get(i).toString();
        new android.app.AlertDialog.Builder(a)
                .setTitle("Choose your city")
                .setItems(names, (d, which) -> {
                    com.hamza.lumo.weather.LumoWeather.setCity(a, found.get(which));
                    final Context app = a.getApplicationContext();
                    com.hamza.lumo.weather.LumoWeather.refreshIfStale(app, () -> {
                        LumoTheme.invalidate(app);
                        com.hamza.lumo.widgets.LumoWidgets.updateAll(app);
                    });
                    a.render();
                })
                .show();
    }
}
