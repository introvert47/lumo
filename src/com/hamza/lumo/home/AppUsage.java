package com.hamza.lumo.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

/** How often each app was opened from Lumo. Kept on the phone, used only to order search results. */
public final class AppUsage {
    private AppUsage() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("lumo_usage", Context.MODE_PRIVATE);
    }

    public static void record(Context c, ComponentName app) {
        if (app == null) return;
        String key = app.flattenToShortString();
        SharedPreferences p = prefs(c);
        p.edit().putInt(key, p.getInt(key, 0) + 1).apply();
    }

    public static int count(Context c, ComponentName app) {
        return app == null ? 0 : prefs(c).getInt(app.flattenToShortString(), 0);
    }
}
