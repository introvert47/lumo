package com.hamza.lumo.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserHandle;
import android.preference.PreferenceManager;

import com.android.launcher3.util.ComponentKey;

/** Names the user gave to apps. Kept with the other settings, so backups include them. */
public final class AppNames {
    private AppNames() {}

    /** The chosen name, or null to use the app's own. */
    public static String get(Context context, ComponentName app, UserHandle user) {
        return prefs(context).getString(key(app, user), null);
    }

    /** A null or blank name goes back to the app's own. */
    public static void set(Context context, ComponentName app, UserHandle user, String name) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (name == null || name.trim().isEmpty()) {
            editor.remove(key(app, user));
        } else {
            editor.putString(key(app, user), name.trim());
        }
        editor.apply();
    }

    private static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    private static String key(ComponentName app, UserHandle user) {
        return "pref_name_" + new ComponentKey(app, user);
    }
}
