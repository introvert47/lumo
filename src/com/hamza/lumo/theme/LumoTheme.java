package com.hamza.lumo.theme;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.preference.PreferenceManager;

/**
 * Lumo's theme controller. Holds the current Material You scheme and rebuilds it when the
 * wallpaper or the user's theme settings change.
 *
 * Settings keys (written by the Lumo settings screen, read here):
 *   pref_theme_source : "wallpaper" (default) or "custom"
 *   pref_theme_seed   : custom seed colour (ARGB int), used when source is "custom"
 *   pref_theme_mode   : "system" (default), "light" or "dark"
 */
public final class LumoTheme {
    public static final String KEY_SOURCE = "pref_theme_source";
    public static final String KEY_SEED = "pref_theme_seed";
    public static final String KEY_MODE = "pref_theme_mode";
    private static final String KEY_CACHED_WALLPAPER_SEED = "pref_theme_cached_wallpaper_seed";

    private static LumoColors sCurrent;

    private LumoTheme() {}

    /** Current scheme. Builds it on first use. Cheap after that. */
    public static synchronized LumoColors get(Context context) {
        if (sCurrent == null) refresh(context);
        return sCurrent;
    }

    /** Rebuild the scheme from settings and (if needed) the wallpaper. Call after a wallpaper change. */
    public static synchronized LumoColors refresh(Context context) {
        Context app = context.getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);

        int seed;
        if ("custom".equals(prefs.getString(KEY_SOURCE, "wallpaper"))) {
            seed = prefs.getInt(KEY_SEED, SeedPicker.FALLBACK_SEED);
        } else {
            seed = seedFromWallpaper(app, prefs);
        }
        sCurrent = new LumoColors(seed, isDark(app, prefs.getString(KEY_MODE, "system")));
        return sCurrent;
    }

    private static boolean isDark(Context app, String mode) {
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        int night = app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int seedFromWallpaper(Context app, SharedPreferences prefs) {
        int cached = prefs.getInt(KEY_CACHED_WALLPAPER_SEED, 0);
        try {
            Drawable d = WallpaperManager.getInstance(app).getDrawable();
            if (d == null) return cached != 0 ? cached : SeedPicker.FALLBACK_SEED;

            // Draw a tiny copy: colour extraction does not need more, and the P Smart is not fast.
            int w = 112, h = 112;
            Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, w, h);
            d.draw(new Canvas(small));
            int[] pixels = new int[w * h];
            small.getPixels(pixels, 0, w, 0, 0, w, h);
            small.recycle();

            int seed = SeedPicker.pick(pixels);
            prefs.edit().putInt(KEY_CACHED_WALLPAPER_SEED, seed).apply();
            return seed;
        } catch (Throwable t) {
            // Some phones block wallpaper access. Use the last good colour, or the fallback.
            return cached != 0 ? cached : SeedPicker.FALLBACK_SEED;
        }
    }
}
