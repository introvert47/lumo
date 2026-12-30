package com.hamza.lumo.theme;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.preference.PreferenceManager;
import android.util.Log;

import com.android.launcher3.dynamicui.WallpaperColorInfo;
import com.hamza.lumo.mcu.hct.Hct;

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
    public static final String KEY_STYLE = "pref_theme_style";
    public static final String KEY_AMOLED = "pref_theme_amoled";
    public static final String KEY_FULL_WALLPAPER = "pref_theme_full_wallpaper";
    public static final String KEY_CONTRAST = "pref_theme_contrast";
    public static final String KEY_ACCENT = "pref_color_accent";
    public static final String KEY_BACKGROUND = "pref_color_background";
    public static final String KEY_TEXT = "pref_color_text";
    private static final String KEY_CACHED_WALLPAPER_SEED = "pref_theme_cached_wallpaper_seed";

    public static final String[] STYLE_VALUES = {
            "tonal_spot", "vibrant", "expressive", "neutral", "monochrome", "rainbow", "fruit_salad", "fidelity", "content"
    };
    public static final String[] STYLE_LABELS = {
            "Tonal Spot", "Vibrant", "Expressive", "Neutral", "Monochrome", "Rainbow", "Fruit Salad", "Fidelity", "Content"
    };
    public static final String[] PRESET_NAMES = {
            "Lavender", "Ocean", "Teal", "Forest", "Sunset", "Rose", "Slate", "Sand",
            "Cherry", "Indigo", "Olive", "Coral"
    };
    public static final int[] PRESET_SEEDS = {
            0xFF7C5CFF, 0xFF1E88E5, 0xFF1B8A7A, 0xFF2E7D32,
            0xFFF57C00, 0xFFD81B60, 0xFF546E7A, 0xFFB08D57,
            0xFFB3261E, 0xFF3F51B5, 0xFF7A8B1F, 0xFFFF6F61
    };

    private static final String TAG = "LumoTheme";
    private static volatile LumoColors sCurrent;
    private static String sLastWallpaperMethod = "none";

    private LumoTheme() {}

    private static String sKey;

    /**
     * Forces the launcher to rebuild its home screen the next time it comes to the front.
     * Used after settings that are read when views are created (labels, search pill).
     */
    public static synchronized void invalidate(Context context) {
        sCurrent = null;
        sKey = null;
        refresh(context);
    }

    /** Current scheme. Builds it on first use. Cheap after that. */
    public static LumoColors get(Context context) {
        LumoColors current = sCurrent;
        if (current != null) return current;
        return refresh(context);
    }

    /** Rebuild the scheme from settings and (if needed) the wallpaper. Call after a wallpaper change. */
    public static LumoColors refresh(Context context) {
        Context app = context.getApplicationContext();
        LumoColors built;
        boolean changed = false;
        synchronized (LumoTheme.class) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);

            String source = prefs.getString(KEY_SOURCE, "wallpaper");
            String mode = prefs.getString(KEY_MODE, "system");
            String style = prefs.getString(KEY_STYLE, "tonal_spot");
            boolean amoled = prefs.getBoolean(KEY_AMOLED, false);
            int seed;
            String method;
            if ("custom".equals(source) || "preset".equals(source)) {
                seed = prefs.getInt(KEY_SEED, SeedPicker.FALLBACK_SEED);
                method = source;
            } else {
                seed = seedFromWallpaper(app, prefs);
                method = sLastWallpaperMethod;
            }
            boolean dark = isDark(app, mode);
            String contrast = prefs.getString(KEY_CONTRAST, "0");
            double contrastVal = 0.0;
            try {
                contrastVal = Double.parseDouble(contrast);
            } catch (NumberFormatException ignored) {
                contrast = "0";
            }
            int accent = prefs.getInt(KEY_ACCENT, 0);
            int bg = prefs.getInt(KEY_BACKGROUND, 0);
            int text = prefs.getInt(KEY_TEXT, 0);
            String key = seed + "|" + dark + "|" + style + "|" + amoled
                    + "|" + contrast + "|" + accent + "|" + bg + "|" + text;
            if (sCurrent != null && key.equals(sKey)) {
                // Nothing changed. Keep the same object so the launcher does not rebuild itself.
                return sCurrent;
            }
            sKey = key;
            sCurrent = new LumoColors(seed, dark, style, amoled,
                    contrastVal, accent, bg, text);
            built = sCurrent;
            changed = true;
            Log.d(TAG, String.format("source=%s seed=0x%08X style=%s mode=%s dark=%b amoled=%b wallpaper=%s",
                    source, seed, style, mode, dark, built.amoled, method));
        }
        if (changed) {
            try {
                com.hamza.lumo.widgets.LumoWidgets.updateAll(app);
            } catch (Throwable ignored) {
            }
        }
        return built;
    }

    private static boolean isDark(Context app, String mode) {
        if ("dark".equals(mode)) return true;
        if ("light".equals(mode)) return false;
        int night = app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int seedFromWallpaper(Context app, SharedPreferences prefs) {
        int cached = prefs.getInt(KEY_CACHED_WALLPAPER_SEED, 0);
        WallpaperManager wm = WallpaperManager.getInstance(app);

        if (prefs.getBoolean(KEY_FULL_WALLPAPER, false)) {
            Integer extracted = tryExtractFromDrawable(wm, "getDrawable", prefs);
            if (extracted != null) return extracted;

            extracted = tryExtractFromDrawable(wm, "peekDrawable", prefs);
            if (extracted != null) return extracted;
        }

        try {
            WallpaperColorInfo wci = WallpaperColorInfo.getInstance(app);
            int mainColor = wci.getMainColor();
            int secondaryColor = wci.getSecondaryColor();
            double mainChroma = isUsableSeed(mainColor) ? Hct.fromInt(mainColor).getChroma() : -1;
            double secChroma = isUsableSeed(secondaryColor) ? Hct.fromInt(secondaryColor).getChroma() : -1;
            int picked = pickHigherChroma(mainColor, secondaryColor);
            if (isUsableSeed(picked)) {
                sLastWallpaperMethod = String.format(
                        "WallpaperColorInfo(main=0x%08X[c=%.1f],sec=0x%08X[c=%.1f],chosen=0x%08X)",
                        mainColor, mainChroma, secondaryColor, secChroma, picked);
                prefs.edit().putInt(KEY_CACHED_WALLPAPER_SEED, picked).apply();
                return picked;
            }
        } catch (Throwable ignored) {
        }

        Integer extracted = tryExtractFromDrawable(wm, "getBuiltInDrawable", prefs);
        if (extracted != null) return extracted;

        if (cached != 0) {
            sLastWallpaperMethod = "cache";
            return cached;
        }
        sLastWallpaperMethod = "fallback";
        return SeedPicker.FALLBACK_SEED;
    }

    public static boolean isWallpaperDark(Context context) {
        int mainColor = WallpaperColorInfo.getInstance(context.getApplicationContext()).getMainColor();
        if (mainColor == 0) return true;
        return androidx.core.graphics.ColorUtils.calculateLuminance(mainColor) < 0.5;
    }

    private static boolean isUsableSeed(int color) {
        return color != 0 && color != Color.WHITE && color != Color.BLACK;
    }

    private static int pickHigherChroma(int mainColor, int secondaryColor) {
        if (!isUsableSeed(mainColor)) return secondaryColor;
        if (!isUsableSeed(secondaryColor)) return mainColor;
        double mainChroma = Hct.fromInt(mainColor).getChroma();
        double secChroma = Hct.fromInt(secondaryColor).getChroma();
        return secChroma > mainChroma ? secondaryColor : mainColor;
    }

    private static Integer tryExtractFromDrawable(
            WallpaperManager wm, String methodName, SharedPreferences prefs) {
        try {
            Drawable d;
            if ("getDrawable".equals(methodName)) {
                d = wm.getDrawable();
            } else if ("peekDrawable".equals(methodName)) {
                d = wm.peekDrawable();
            } else {
                d = wm.getBuiltInDrawable();
            }
            if (d == null) return null;

            // Draw a tiny copy: colour extraction does not need more, and the P Smart is not fast.
            int w = 112, h = 112;
            Bitmap small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[w * h];
            try {
                d.setBounds(0, 0, w, h);
                d.draw(new Canvas(small));
                small.getPixels(pixels, 0, w, 0, 0, w, h);
            } finally {
                small.recycle();
            }

            int seed = SeedPicker.pick(pixels);
            sLastWallpaperMethod = methodName;
            prefs.edit().putInt(KEY_CACHED_WALLPAPER_SEED, seed).apply();
            return seed;
        } catch (Throwable t) {
            Log.d(TAG, methodName + " failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }
}
