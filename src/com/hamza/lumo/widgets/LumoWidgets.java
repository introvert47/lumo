package com.hamza.lumo.widgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.RemoteViews;

import com.android.launcher3.R;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;
import com.hamza.lumo.weather.LumoWeather;

/** Builds the RemoteViews for the four Lumo widgets in the current Material You colours. */
public final class LumoWidgets {
    public static final int CLOCK = 0;
    public static final int GLANCE = 1;
    public static final int BATTERY = 2;
    public static final int SEARCH = 3;
    public static final int COOKIE = 4;
    public static final int WEATHER = 5;
    public static final int DATE = 6;
    public static final int MORE_BASE = 7;
    /** Positions match the cases in LumoWidgetsMore. Empty slots are widgets that were removed. */
    private static final Class<?>[] MORE = {
            null, null, LumoAnalogWidget.class, null, LumoCalendarWidget.class, null, null, null,
            null, null, LumoTogglesWidget.class, null, LumoMusicWidget.class, LumoNoteWidget.class};

    private static final long REFRESH_MS = 15 * 60 * 1000L;

    private LumoWidgets() {}

    /** One thread, so redraws stay in order and off the thread that draws the home screen. */
    private static final java.util.concurrent.ExecutorService DRAW =
            java.util.concurrent.Executors.newSingleThreadExecutor();

    private static void redraw(Context app, Runnable work) {
        DRAW.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                com.hamza.lumo.CrashLog.record(app, e);
            }
        });
    }

    public static void updateAll(Context context) {
        Context app = context.getApplicationContext();
        redraw(app, () -> drawAll(app));
    }

    private static void drawAll(Context app) {
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        updateType(app, manager, LumoClockWidget.class, CLOCK);
        updateType(app, manager, LumoGlanceWidget.class, GLANCE);
        updateType(app, manager, LumoBatteryWidget.class, BATTERY);
        updateType(app, manager, LumoSearchWidget.class, SEARCH);
        updateType(app, manager, LumoCookieWidget.class, COOKIE);
        updateType(app, manager, LumoWeatherWidget.class, WEATHER);
        updateType(app, manager, LumoDateWidget.class, DATE);
        for (int i = 0; i < MORE.length; i++) {
            if (MORE[i] != null) {
                updateType(app, manager, MORE[i], MORE_BASE + i);
            }
        }
    }

    /** Only these two show the battery, which changes far more often than anything else. */
    static void updateBattery(Context context) {
        Context app = context.getApplicationContext();
        redraw(app, () -> {
            AppWidgetManager manager = AppWidgetManager.getInstance(app);
            updateType(app, manager, LumoBatteryWidget.class, BATTERY);
            updateType(app, manager, LumoGlanceWidget.class, GLANCE);
        });
    }

    static void updateMusic(Context context) {
        Context app = context.getApplicationContext();
        redraw(app, () -> updateType(app, AppWidgetManager.getInstance(app), MORE[12],
                MORE_BASE + 12));
    }

    /** Colours for widgets: the launcher theme, Material baseline, or a colour picked for widgets only. */
    static LumoColors colors(Context ctx) {
        android.content.SharedPreferences p =
                android.preference.PreferenceManager.getDefaultSharedPreferences(ctx);
        String mode = p.getString("pref_widget_color_mode", "theme");
        LumoColors theme = LumoTheme.get(ctx);
        if ("theme".equals(mode)) return theme;
        int seed = "custom".equals(mode) ? p.getInt("pref_widget_seed", 0xFF1B6EF3) : 0xFF1B6EF3;
        synchronized (LumoWidgets.class) {
            if (sAlt == null || sAltSeed != seed || sAltDark != theme.dark) {
                sAlt = new LumoColors(seed, theme.dark, "tonal_spot", false);
                sAltSeed = seed;
                sAltDark = theme.dark;
            }
            return sAlt;
        }
    }

    private static LumoColors sAlt;
    private static int sAltSeed;
    private static boolean sAltDark;

    private static void updateType(Context app, AppWidgetManager manager, Class<?> cls, int type) {
        int[] ids = manager.getAppWidgetIds(new ComponentName(app, cls));
        if (ids != null && ids.length > 0) {
            update(app, manager, ids, type);
        }
    }

    /** Hides the small print when a widget is resized down, so nothing gets clipped. */
    private static void compact(RemoteViews rv, int type, int wDp, int hDp) {
        boolean shortH = hDp < 95;
        boolean narrow = wDp < 95;
        switch (type) {
            case COOKIE: {
                // Two lines of digits stay comfortably inside the scalloped shape at any size.
                float size = Math.min(wDp, hDp) * 0.21f;
                rv.setTextViewTextSize(R.id.hour, android.util.TypedValue.COMPLEX_UNIT_DIP, size);
                rv.setTextViewTextSize(R.id.minute, android.util.TypedValue.COMPLEX_UNIT_DIP, size);
                break;
            }
            case CLOCK: if (shortH) rv.setViewVisibility(R.id.date, View.GONE); break;
            case GLANCE:
                if (hDp < 62) {
                    rv.setViewVisibility(R.id.info, View.GONE);
                    rv.setViewVisibility(R.id.wicon, View.GONE);
                }
                break;
            case WEATHER: if (shortH || narrow) rv.setViewVisibility(R.id.cond, View.GONE); break;
            case BATTERY: if (shortH || narrow) rv.setViewVisibility(R.id.state, View.GONE); break;
            case DATE: if (shortH) rv.setViewVisibility(R.id.month, View.GONE); break;
            case MORE_BASE + 12:
                if (hDp < 100) {
                    rv.setViewVisibility(R.id.artist, View.GONE);
                    rv.setViewVisibility(R.id.prev, View.GONE);
                    rv.setViewVisibility(R.id.play, View.GONE);
                    rv.setViewVisibility(R.id.next, View.GONE);
                }
                break;
            default: break;
        }
    }

    static void update(Context context, AppWidgetManager manager, int[] ids, int type) {
        Context app = context.getApplicationContext();
        if (type == GLANCE || type == WEATHER) {
            // Fetches in the background if the saved weather is old, then redraws once.
            LumoWeather.refreshIfStale(app, () -> updateAll(app));
        }
        int opacityPct = 100;
        try {
            opacityPct = Integer.parseInt(
                    android.preference.PreferenceManager.getDefaultSharedPreferences(app)
                            .getString("pref_widget_opacity", "100"));
        } catch (NumberFormatException ignored) {
        }
        int alpha = Math.max(40, Math.min(255, Math.round(2.55f * opacityPct)));
        for (int id : ids) {
            // Widgets share the launcher's process: one bad redraw must not close the launcher.
            try {
                RemoteViews views = build(app, type, alpha);
                String corners = android.preference.PreferenceManager.getDefaultSharedPreferences(app)
                        .getString("pref_widget_corners", "round");
                if (!"round".equals(corners) && hasPlainBackground(type)) {
                    views.setImageViewResource(R.id.bg, "soft".equals(corners)
                            ? R.drawable.lumo_widget_bg_soft : R.drawable.lumo_widget_bg_square);
                }
                views.setInt(R.id.bg, "setImageAlpha", alpha);
                android.os.Bundle o = manager.getAppWidgetOptions(id);
                // Portrait size is MIN_WIDTH x MAX_HEIGHT; landscape is MAX_WIDTH x MIN_HEIGHT.
                boolean land = app.getResources().getConfiguration().orientation
                        == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
                compact(views, type, o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                                : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250),
                        o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                                : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110));
                manager.updateAppWidget(id, views);
            } catch (RuntimeException e) {
                com.hamza.lumo.CrashLog.record(app, e);
            }
        }
    }

    /** Widgets drawn on the rounded rectangle; the others have their own shape. */
    private static boolean hasPlainBackground(int type) {
        return type == CLOCK || type == BATTERY || type == WEATHER || type == DATE
                || type == MORE_BASE + 4 || type == MORE_BASE + 12 || type == MORE_BASE + 13;
    }

    static void scheduleRefresh(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(context, 77,
                new Intent(context, LumoWidgetRefreshReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + REFRESH_MS, REFRESH_MS, pi);
    }

    private static RemoteViews build(Context ctx, int type, int bgAlpha) {
        LumoColors c = colors(ctx);
        String pkg = ctx.getPackageName();
        if (type >= MORE_BASE) {
            return LumoWidgetsMore.build(ctx, c, type - MORE_BASE);
        }
        // When the background is translucent, keep text legible against the wallpaper behind it.
        boolean translucent = bgAlpha < 170;
        int wallInk = LumoTheme.isWallpaperDark(ctx) ? 0xFFFFFFFF : 0xFF1C1B1F;
        switch (type) {
            case CLOCK: {
                int ink = translucent ? wallInk : c.onPrimaryContainer;
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_clock);
                rv.setInt(R.id.bg, "setColorFilter", c.primaryContainer);
                rv.setTextColor(R.id.time, ink);
                rv.setTextColor(R.id.date, ink);
                rv.setOnClickPendingIntent(R.id.root,
                        activity(ctx, 1, new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
                return rv;
            }
            case GLANCE: {
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_glance);
                boolean dark = LumoTheme.isWallpaperDark(ctx);
                int main = dark ? 0xFFFFFFFF : 0xFF1C1B1F;
                int sub = dark ? 0xCCFFFFFF : 0xCC1C1B1F;
                rv.setTextColor(R.id.date, main);
                rv.setTextColor(R.id.info, sub);
                LumoWeather.Data w = LumoWeather.cached(ctx);
                String event = nextEvent(ctx);
                if (event != null) {
                    rv.setViewVisibility(R.id.wicon, View.GONE);
                    rv.setTextViewText(R.id.info, event);
                } else if (w != null) {
                    rv.setViewVisibility(R.id.wicon, View.VISIBLE);
                    rv.setImageViewResource(R.id.wicon, LumoWeather.iconRes(w.code, w.day));
                    rv.setInt(R.id.wicon, "setColorFilter", sub);
                    rv.setTextViewText(R.id.info,
                            LumoWeather.tempText(ctx, w) + "  " + LumoWeather.label(w.code));
                } else {
                    rv.setViewVisibility(R.id.wicon, View.GONE);
                    rv.setTextViewText(R.id.info, glanceLine(ctx));
                }
                Intent calendar = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_APP_CALENDAR);
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, 2, calendar));
                return rv;
            }
            case BATTERY: {
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_battery);
                Intent b = ctx.registerReceiver(null,
                        new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                int level = 0;
                boolean charging = false;
                if (b != null) {
                    int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                    int s = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    level = s > 0 ? Math.round(100f * l / s) : l;
                    int status = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                            || status == BatteryManager.BATTERY_STATUS_FULL;
                }
                boolean low = level <= 15 && !charging;
                int ink = translucent ? wallInk : c.onSecondaryContainer;
                rv.setInt(R.id.bg, "setColorFilter", c.secondaryContainer);
                rv.setTextViewText(R.id.percent, level + "%");
                rv.setTextColor(R.id.percent, low ? c.error : ink);
                rv.setTextViewText(R.id.state, charging ? "Charging" : (low ? "Low" : "On battery"));
                rv.setTextColor(R.id.state, ink);
                rv.setImageViewBitmap(R.id.bar, bar(level,
                        (ink & 0x00FFFFFF) | 0x33000000, low ? c.error : c.primary));
                rv.setOnClickPendingIntent(R.id.root,
                        activity(ctx, 3, new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)));
                return rv;
            }
            case COOKIE: {
                int ink = translucent ? wallInk : c.onPrimaryContainer;
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_cookie);
                rv.setInt(R.id.bg, "setColorFilter", c.primaryContainer);
                rv.setTextColor(R.id.hour, ink);
                rv.setTextColor(R.id.minute, ink);
                rv.setOnClickPendingIntent(R.id.root,
                        activity(ctx, 5, new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
                return rv;
            }
            case WEATHER: {
                int ink = translucent ? wallInk : c.onTertiaryContainer;
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_weather);
                rv.setInt(R.id.bg, "setColorFilter", c.tertiaryContainer);
                LumoWeather.Data w = LumoWeather.cached(ctx);
                if (w != null) {
                    rv.setImageViewResource(R.id.icon, LumoWeather.iconRes(w.code, w.day));
                    rv.setTextViewText(R.id.temp, LumoWeather.tempText(ctx, w));
                    rv.setTextViewText(R.id.cond,
                            LumoWeather.cityName(ctx) + ", " + LumoWeather.label(w.code));
                } else {
                    rv.setImageViewResource(R.id.icon, R.drawable.w_cloud);
                    rv.setTextViewText(R.id.temp, "--");
                    rv.setTextViewText(R.id.cond, LumoWeather.hasCity(ctx)
                            ? "Updating" : "Choose a city in Lumo settings");
                }
                rv.setInt(R.id.icon, "setColorFilter", translucent ? wallInk : c.tertiary);
                rv.setTextColor(R.id.temp, ink);
                rv.setTextColor(R.id.cond, ink);
                Intent settings = new Intent(Intent.ACTION_APPLICATION_PREFERENCES)
                        .setPackage(ctx.getPackageName());
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, 6, settings));
                return rv;
            }
            case DATE: {
                int ink = translucent ? wallInk : c.onTertiaryContainer;
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_date);
                rv.setInt(R.id.bg, "setColorFilter", c.tertiaryContainer);
                rv.setTextColor(R.id.month, ink);
                rv.setTextColor(R.id.day, ink);
                Intent calendar = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_APP_CALENDAR);
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, 7, calendar));
                return rv;
            }
            default: {
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_search);
                rv.setInt(R.id.bg, "setColorFilter", c.surfaceContainerHigh);
                rv.setInt(R.id.icon, "setColorFilter", c.onSurfaceVariant);
                rv.setTextColor(R.id.hint, c.onSurfaceVariant);
                // Same search as the drawer bar, not the Google app.
                Intent search = new Intent(com.android.launcher3.Launcher.ACTION_LUMO_SEARCH)
                        .setClassName(pkg, "com.google.android.apps.nexuslauncher.NexusLauncherActivity");
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, 4, search));
                return rv;
            }
        }
    }

    private static final java.util.concurrent.ExecutorService CALENDAR =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private static volatile String sEvent;
    private static volatile long sEventRead;

    /**
     * The last known next event, or null. A stale value is re-read in the background, and the
     * widgets are redrawn only if it changed.
     */
    private static String nextEvent(Context context) {
        final Context app = context.getApplicationContext();
        if (app.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            sEvent = null;
            return null;
        }
        long now = SystemClock.elapsedRealtime();
        if (sEventRead == 0 || now - sEventRead > 60 * 1000L) {
            sEventRead = now;
            CALENDAR.execute(() -> {
                String event = readNextEvent(app);
                if (!java.util.Objects.equals(event, sEvent)) {
                    sEvent = event;
                    updateAll(app);
                }
            });
        }
        return sEvent;
    }

    /** The next timed event in the coming 12 hours. */
    private static String readNextEvent(Context ctx) {
        long now = System.currentTimeMillis();
        android.net.Uri.Builder uri = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon();
        android.content.ContentUris.appendId(uri, now);
        android.content.ContentUris.appendId(uri, now + 12 * 60 * 60 * 1000L);
        try (android.database.Cursor cur = ctx.getContentResolver().query(uri.build(),
                new String[]{"title", "begin"}, "allDay=0 AND visible=1 AND begin>=?",
                new String[]{String.valueOf(now)}, "begin ASC")) {
            if (cur == null || !cur.moveToFirst() || cur.getString(0) == null) return null;
            return DateFormat.getTimeFormat(ctx).format(new java.util.Date(cur.getLong(1)))
                    + "  " + cur.getString(0);
        } catch (Exception e) {
            return null;
        }
    }

    private static String glanceLine(Context ctx) {
        AlarmManager alarms = ctx.getSystemService(AlarmManager.class);
        AlarmManager.AlarmClockInfo next = alarms != null ? alarms.getNextAlarmClock() : null;
        if (next != null) {
            String pattern = DateFormat.is24HourFormat(ctx) ? "EEE HH:mm" : "EEE h:mm a";
            return "Alarm " + DateFormat.format(pattern, next.getTriggerTime());
        }
        Intent b = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
            int s = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            return "Battery " + (s > 0 ? Math.round(100f * l / s) : l) + "%";
        }
        return "";
    }

    /** A small rounded progress bar, drawn once per update. */
    private static Bitmap bar(int level, int trackColor, int fillColor) {
        int w = 480;
        int h = 24;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(trackColor);
        canvas.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, p);
        float fill = Math.max(h, w * Math.max(0, Math.min(100, level)) / 100f);
        p.setColor(fillColor);
        canvas.drawRoundRect(new RectF(0, 0, fill, h), h / 2f, h / 2f, p);
        return bmp;
    }

    static PendingIntent activity(Context ctx, int code, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, code, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
