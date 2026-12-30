package com.hamza.lumo.home;

import android.content.Context;
import android.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Folders shown at the top of the app drawer. Saved as one JSON string, so backup covers them. */
public final class DrawerFolders {
    public static final String KEY = "pref_drawer_folders";

    public static final class Folder {
        public String name;
        /** Flattened component names. */
        public final List<String> apps = new ArrayList<>();

        public Folder(String name) {
            this.name = name;
        }
    }

    private DrawerFolders() {}

    public static String raw(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext())
                .getString(KEY, "[]");
    }

    public static List<Folder> load(Context c) {
        List<Folder> out = new ArrayList<>();
        try {
            JSONArray all = new JSONArray(raw(c));
            for (int i = 0; i < all.length(); i++) {
                JSONObject o = all.getJSONObject(i);
                Folder f = new Folder(o.getString("name"));
                JSONArray apps = o.getJSONArray("apps");
                for (int j = 0; j < apps.length(); j++) f.apps.add(apps.getString(j));
                out.add(f);
            }
        } catch (JSONException ignored) {
            // A damaged value shows no folders; every app stays in the list.
            out.clear();
        }
        return out;
    }

    public static void save(Context c, List<Folder> folders) {
        JSONArray all = new JSONArray();
        try {
            for (Folder f : folders) {
                all.put(new JSONObject().put("name", f.name).put("apps", new JSONArray(f.apps)));
            }
        } catch (JSONException e) {
            return;
        }
        PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext()).edit()
                .putString(KEY, all.toString()).apply();
    }
}
