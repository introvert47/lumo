package com.hamza.lumo.home;

import android.content.Context;
import android.preference.PreferenceManager;

/** User-chosen home screen grid, saved as "columnsxrows" (for example "5x5"). */
public final class LumoGrid {
    public static final String KEY = "pref_home_grid";

    private LumoGrid() {}

    /** Returns {columns, rows}, or null to keep the grid that fits the screen. */
    public static int[] read(Context context) {
        try {
            String v = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                    .getString(KEY, "");
            if (v.isEmpty()) return null;
            String[] parts = v.split("x");
            int cols = Integer.parseInt(parts[0]);
            int rows = Integer.parseInt(parts[1]);
            if (cols < 3 || cols > 8 || rows < 3 || rows > 8) return null;
            return new int[]{cols, rows};
        } catch (Exception e) {
            return null;
        }
    }

    /** A percentage option such as "110" turned into 1.1. Missing or odd values mean 1.0 (no change). */
    public static float scale(Context context, String key) {
        try {
            String v = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                    .getString(key, "100");
            return Math.max(0.7f, Math.min(1.3f, Integer.parseInt(v) / 100f));
        } catch (Exception e) {
            return 1f;
        }
    }

    /** A whole-number option, or {@code fallback} when the user left it on Default. */
    public static int intPref(Context context, String key, int fallback) {
        try {
            String v = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                    .getString(key, "");
            if (v.isEmpty()) return fallback;
            int n = Integer.parseInt(v);
            return n >= 3 && n <= 8 ? n : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String label(Context context) {
        int[] g = read(context);
        return g == null ? "Default" : g[0] + " \u00D7 " + g[1];
    }
}
