package com.hamza.lumo.home;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.util.LruCache;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Live web suggestions for drawer search. What is typed goes to Google (when Google is the chosen
 * engine) or DuckDuckGo (for every other engine), and only while the setting is on.
 */
public final class WebSuggestions {
    public static final String KEY = "pref_drawer_web"; // off unless switched on
    private static final int MAX = 3; // few enough that apps stay visible above the keyboard

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, List<String>> CACHE = new LruCache<>(40);
    private static Runnable sPending;
    private static volatile String sLatest = "";

    private WebSuggestions() {}

    public static boolean enabled(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                .getBoolean(KEY, false);
    }

    /**
     * Returns what is already known for the query. If nothing is yet, returns null, fetches after
     * a short pause in typing and runs onReady on the main thread. Must be called on the main thread.
     */
    public static List<String> get(Context context, String query, Runnable onReady) {
        if (sPending != null) {
            MAIN.removeCallbacks(sPending);
            sPending = null;
        }
        final String q = query == null ? "" : query.trim();
        sLatest = q;
        android.content.SharedPreferences prefs = PreferenceManager
                .getDefaultSharedPreferences(context.getApplicationContext());
        // Links, numbers, emails and sums are never sent.
        if (q.length() < 2 || q.length() > 80 || SmartSearch.resolve(q) != null
                || !enabled(context)) {
            return Collections.emptyList();
        }
        boolean google = "google".equals(prefs.getString(SearchEngines.KEY, "google"));
        final String key = (google ? "g:" : "d:") + q;
        List<String> known = CACHE.get(key);
        if (known != null) return known;
        sPending = () -> {
            sPending = null;
            IO.execute(() -> {
                // On a slow network older requests queue up: skip what is no longer typed.
                if (!q.equals(sLatest)) return;
                List<String> found = fetch(google, q);
                // A failure is not cached, so the next keystroke tries again.
                if (found == null) return;
                MAIN.post(() -> {
                    CACHE.put(key, found);
                    if (q.equals(sLatest)) onReady.run();
                });
            });
        };
        MAIN.postDelayed(sPending, 180);
        return null;
    }

    private static List<String> fetch(boolean google, String query) {
        HttpURLConnection http = null;
        try {
            String base = google
                    ? "https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&q="
                    : "https://duckduckgo.com/ac/?type=list&q=";
            http = (HttpURLConnection) new URL(base + URLEncoder.encode(query, "UTF-8")).openConnection();
            http.setConnectTimeout(2500);
            http.setReadTimeout(2500);
            if (http.getResponseCode() != 200) return null;
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            try (InputStream in = http.getInputStream()) {
                byte[] buf = new byte[2048];
                int n;
                while ((n = in.read(buf)) > 0 && body.size() < 64 * 1024) body.write(buf, 0, n);
            }
            // Both services answer ["query", ["suggestion", ...]].
            JSONArray list = new JSONArray(body.toString("UTF-8")).getJSONArray(1);
            List<String> out = new ArrayList<>();
            for (int i = 0; i < list.length() && out.size() < MAX; i++) {
                String s = list.getString(i);
                if (!s.equalsIgnoreCase(query)) out.add(s);
            }
            return out;
        } catch (Exception e) {
            return null;
        } finally {
            if (http != null) http.disconnect();
        }
    }
}
