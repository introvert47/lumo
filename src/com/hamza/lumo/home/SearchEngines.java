package com.hamza.lumo.home;

import android.content.Context;
import android.net.Uri;
import android.preference.PreferenceManager;

/** The web search engines the drawer can use. */
public final class SearchEngines {
    public static final String KEY = "pref_search_engine";
    public static final String[] NAMES = {"Google", "DuckDuckGo", "Bing", "Brave", "Ecosia", "Startpage"};
    public static final String[] VALUES = {"google", "ddg", "bing", "brave", "ecosia", "startpage"};
    private static final String[] URLS = {
            "https://www.google.com/search?q=", "https://duckduckgo.com/?q=",
            "https://www.bing.com/search?q=", "https://search.brave.com/search?q=",
            "https://www.ecosia.org/search?q=", "https://www.startpage.com/do/search?q="};

    private SearchEngines() {}

    public static Uri searchUri(Context context, String query) {
        String chosen = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                .getString(KEY, "google");
        String base = URLS[0];
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].equals(chosen)) base = URLS[i];
        }
        return Uri.parse(base + Uri.encode(query == null ? "" : query));
    }
}
