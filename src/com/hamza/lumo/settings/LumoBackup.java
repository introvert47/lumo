package com.hamza.lumo.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.android.launcher3.Utilities;
import com.android.launcher3.graphics.IconShapeOverride;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Saves and restores Lumo's settings as a small text file. It does not include the home screen layout. */
final class LumoBackup {
    private static final Set<String> LAUNCHER_KEYS = new HashSet<>(Arrays.asList(
            "pref_smartspace", "pref_add_icon_to_home", "pref_allowRotation",
            "pref_show_predictions", "pref_icon_pack", "pref_enable_minus_one"));
    /** Cached values that are rebuilt on their own. */
    private static final Set<String> SKIP = new HashSet<>(Arrays.asList(
            "pref_weather_temp", "pref_weather_code", "pref_weather_day", "pref_weather_time",
            "pref_weather_hi", "pref_weather_lo", "pref_weather_rise", "pref_weather_set",
            "pref_theme_cached_wallpaper_seed", "pref_dice_value", "pref_torch_on"));

    private LumoBackup() {}

    static void export(Context c, OutputStream out) throws Exception {
        JSONObject root = new JSONObject();
        root.put("lumo_backup", 1);
        root.put("settings", dump(PreferenceManager.getDefaultSharedPreferences(c), null));
        root.put("launcher", dump(Utilities.getPrefs(c), LAUNCHER_KEYS));
        root.put("device", dump(Utilities.getDevicePrefs(c), new HashSet<>(
                Arrays.asList(IconShapeOverride.KEY_PREFERENCE))));
        out.write(root.toString(2).getBytes("UTF-8"));
        out.flush();
    }

    private static final int MAX_BACKUP_BYTES = 1024 * 1024; // 1 MB safety limit

    static void restore(Context c, InputStream in) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int total = 0;
        int n;
        while ((n = in.read(chunk)) > 0) {
            total += n;
            if (total > MAX_BACKUP_BYTES) throw new IllegalArgumentException("Backup file too large");
            buf.write(chunk, 0, n);
        }
        JSONObject root = new JSONObject(buf.toString("UTF-8"));
        if (root.optInt("lumo_backup", 0) != 1) throw new IllegalArgumentException("Not a Lumo backup");
        // Read everything first, so a damaged file changes nothing.
        SharedPreferences.Editor[] editors = {
                read(PreferenceManager.getDefaultSharedPreferences(c), root.optJSONObject("settings"), null),
                read(Utilities.getPrefs(c), root.optJSONObject("launcher"), LAUNCHER_KEYS),
                read(Utilities.getDevicePrefs(c), root.optJSONObject("device"),
                        new HashSet<>(Arrays.asList(IconShapeOverride.KEY_PREFERENCE)))};
        for (SharedPreferences.Editor ed : editors) ed.commit();
    }

    private static JSONObject dump(SharedPreferences p, Set<String> only) throws Exception {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (SKIP.contains(k) || (only != null && !only.contains(k))) continue;
            if (v instanceof Boolean) o.put(k, new JSONObject().put("t", "b").put("v", v));
            else if (v instanceof Integer) o.put(k, new JSONObject().put("t", "i").put("v", v));
            else if (v instanceof Long) o.put(k, new JSONObject().put("t", "l").put("v", v));
            else if (v instanceof Float) o.put(k, new JSONObject().put("t", "f").put("v", (double) (Float) v));
            else if (v instanceof String) o.put(k, new JSONObject().put("t", "s").put("v", v));
        }
        return o;
    }

    private static String type(Object v) {
        if (v instanceof Boolean) return "b";
        if (v instanceof Integer) return "i";
        if (v instanceof Long) return "l";
        if (v instanceof Float) return "f";
        return v instanceof String ? "s" : "";
    }

    private static SharedPreferences.Editor read(SharedPreferences p, JSONObject o, Set<String> only)
            throws Exception {
        SharedPreferences.Editor ed = p.edit();
        if (o == null) return ed;
        java.util.Iterator<String> keys = o.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            if (only != null && !only.contains(k)) continue;
            JSONObject item = o.getJSONObject(k);
            // A changed type would crash Lumo each time it reads the setting.
            Object old = p.getAll().get(k);
            if (old != null && !item.getString("t").equals(type(old))) {
                throw new IllegalArgumentException("Damaged backup");
            }
            switch (item.getString("t")) {
                case "b": ed.putBoolean(k, item.getBoolean("v")); break;
                case "i": ed.putInt(k, item.getInt("v")); break;
                case "l": ed.putLong(k, item.getLong("v")); break;
                case "f": ed.putFloat(k, (float) item.getDouble("v")); break;
                case "s": {
                    String val = item.getString("v");
                    if ("pref_theme_contrast".equals(k)) {
                        Double.parseDouble(val);
                    } else if ("pref_float_alpha".equals(k) || "pref_widget_opacity".equals(k)) {
                        Integer.parseInt(val);
                    }
                    ed.putString(k, val);
                    break;
                }
                default: break;
            }
        }
        return ed;
    }
}
