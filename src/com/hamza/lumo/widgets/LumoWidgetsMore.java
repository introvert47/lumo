package com.hamza.lumo.widgets;

import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.preference.PreferenceManager;
import android.provider.AlarmClock;
import android.view.View;
import android.widget.RemoteViews;

import com.android.launcher3.R;
import com.hamza.lumo.theme.LumoColors;

import java.text.DateFormatSymbols;
import java.util.Calendar;

/** The second batch of Lumo widgets. The index matches the order in LumoWidgets.MORE. */
final class LumoWidgetsMore {
    private LumoWidgetsMore() {}

    static RemoteViews build(Context ctx, LumoColors c, int index) {
        String pkg = ctx.getPackageName();
        switch (index) {
            case 2: { // analog clock
                RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_analog);
                rv.setInt(R.id.bg, "setColorFilter", c.primaryContainer);
                rv.setOnClickPendingIntent(R.id.root, clock(ctx));
                return rv;
            }
            case 4:
                return calendar(ctx, c, pkg);
            case 10:
                return toggles(ctx, c, pkg);
            case 12:
                return music(ctx, c, pkg);
            default:
                return note(ctx, c, pkg);
        }
    }

    // ----- pieces -----

    private static PendingIntent clock(Context ctx) {
        return LumoWidgets.activity(ctx, 31, new Intent(AlarmClock.ACTION_SHOW_ALARMS));
    }

    private static int withAlpha(int color, float a) {
        return (color & 0x00FFFFFF) | (Math.round(255 * a) << 24);
    }

    private static RemoteViews calendar(Context ctx, LumoColors c, String pkg) {
        RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_calendar);
        rv.setInt(R.id.bg, "setColorFilter", c.surfaceContainerHigh);
        rv.setTextColor(R.id.title, c.onSurface);
        Calendar cal = Calendar.getInstance();
        int today = cal.get(Calendar.DAY_OF_MONTH);
        int days = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar first = (Calendar) cal.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int firstDay = first.getFirstDayOfWeek();
        int offset = (first.get(Calendar.DAY_OF_WEEK) - firstDay + 7) % 7;
        String[] names = DateFormatSymbols.getInstance().getShortWeekdays();
        int[] heads = {R.id.h0, R.id.h1, R.id.h2, R.id.h3, R.id.h4, R.id.h5, R.id.h6};
        for (int i = 0; i < 7; i++) {
            int dow = ((firstDay - 1 + i) % 7) + 1;
            String n = names[dow];
            rv.setTextViewText(heads[i], n.isEmpty() ? "" : n.substring(0, 1).toUpperCase());
            rv.setTextColor(heads[i], c.onSurfaceVariant);
        }
        int[] dayIds = {R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6};
        int[] circleIds = {R.id.b0, R.id.b1, R.id.b2, R.id.b3, R.id.b4, R.id.b5, R.id.b6};
        rv.removeAllViews(R.id.weeks);
        int weeks = (offset + days + 6) / 7;
        for (int w = 0; w < weeks; w++) {
            RemoteViews row = new RemoteViews(pkg, R.layout.lumo_widget_calendar_row);
            for (int d = 0; d < 7; d++) {
                int n = w * 7 + d - offset + 1;
                boolean valid = n >= 1 && n <= days;
                boolean isToday = valid && n == today;
                row.setTextViewText(dayIds[d], valid ? String.valueOf(n) : "");
                row.setTextColor(dayIds[d], isToday ? c.onPrimary : c.onSurface);
                row.setViewVisibility(circleIds[d], isToday ? View.VISIBLE : View.INVISIBLE);
                row.setInt(circleIds[d], "setColorFilter", c.primary);
            }
            rv.addView(R.id.weeks, row);
        }
        Intent cal2 = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR);
        rv.setOnClickPendingIntent(R.id.root, LumoWidgets.activity(ctx, 32, cal2));
        return rv;
    }

    private static boolean bluetoothOn(BluetoothAdapter bt) {
        try {
            return bt.isEnabled();
        } catch (SecurityException e) {
            return false;
        }
    }

    private static RemoteViews toggles(Context ctx, LumoColors c, String pkg) {
        RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_toggles);
        rv.setInt(R.id.bg, "setColorFilter", c.surfaceContainerHigh);
        WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        boolean[] on = {
                wm != null && wm.isWifiEnabled(),
                bt != null && bluetoothOn(bt),
                PreferenceManager.getDefaultSharedPreferences(ctx)
                        .getBoolean(LumoToggleReceiver.KEY_TORCH, false),
                am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL};
        int[] icons = {R.drawable.t_wifi, R.drawable.t_bluetooth, R.drawable.fm_flashlight, R.drawable.fm_volume_up};
        int[] frames = {R.id.t0, R.id.t1, R.id.t2, R.id.t3};
        int[] circles = {R.id.tb0, R.id.tb1, R.id.tb2, R.id.tb3};
        int[] glyphs = {R.id.ti0, R.id.ti1, R.id.ti2, R.id.ti3};
        for (int i = 0; i < 4; i++) {
            rv.setInt(circles[i], "setColorFilter", on[i] ? c.primary : c.secondaryContainer);
            rv.setImageViewResource(glyphs[i], icons[i]);
            rv.setInt(glyphs[i], "setColorFilter", on[i] ? c.onPrimary : c.onSecondaryContainer);
            String screen = i == 0 && android.os.Build.VERSION.SDK_INT >= 29
                    ? android.provider.Settings.Panel.ACTION_WIFI
                    : i == 1 && android.os.Build.VERSION.SDK_INT >= 31
                    ? android.provider.Settings.ACTION_BLUETOOTH_SETTINGS : null;
            if (screen != null) {
                rv.setOnClickPendingIntent(frames[i], LumoWidgets.activity(ctx, 50 + i, new Intent(screen)));
                continue;
            }
            Intent tap = new Intent(ctx, LumoToggleReceiver.class).putExtra(LumoToggleReceiver.EXTRA, i);
            rv.setOnClickPendingIntent(frames[i],
                    PendingIntent.getBroadcast(ctx, 50 + i, tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        return rv;
    }

    private static RemoteViews music(Context ctx, LumoColors c, String pkg) {
        RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_music);
        rv.setInt(R.id.bg, "setColorFilter", c.primaryContainer);
        LumoMediaListener.NowPlaying np = LumoMediaListener.nowPlaying();
        boolean has = np != null && np.title != null;
        rv.setTextViewText(R.id.title, has ? np.title : "Nothing playing");
        rv.setTextViewText(R.id.artist, has ? (np.artist == null ? "" : np.artist)
                : (LumoMediaListener.isGranted(ctx) ? "Play something" : "Allow notification access in Lumo settings"));
        rv.setTextColor(R.id.title, c.onPrimaryContainer);
        rv.setTextColor(R.id.artist, c.onPrimaryContainer);
        if (has && np.art != null && !np.art.isRecycled()) {
            Bitmap r = rounded(np.art, 28);
            if (r != null) {
                rv.setImageViewBitmap(R.id.art, r);
                rv.setInt(R.id.art, "setColorFilter", 0);
            } else {
                rv.setImageViewResource(R.id.art, R.drawable.fm_music);
                rv.setInt(R.id.art, "setColorFilter", c.onPrimaryContainer);
            }
        } else {
            rv.setImageViewResource(R.id.art, R.drawable.fm_music);
            rv.setInt(R.id.art, "setColorFilter", c.onPrimaryContainer);
        }
        Intent player = (has && np.pkg != null)
                ? ctx.getPackageManager().getLaunchIntentForPackage(np.pkg) : null;
        if (player == null) {
            player = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC);
        }
        rv.setOnClickPendingIntent(R.id.root, LumoWidgets.activity(ctx, 36, player));
        int[] ids = {R.id.prev, R.id.play, R.id.next};
        int[] icons = {R.drawable.m_prev, has && np.playing ? R.drawable.m_pause : R.drawable.m_play, R.drawable.m_next};
        for (int i = 0; i < 3; i++) {
            rv.setImageViewResource(ids[i], icons[i]);
            rv.setInt(ids[i], "setColorFilter", c.onPrimaryContainer);
            Intent tap = new Intent(ctx, LumoToggleReceiver.class).putExtra(LumoToggleReceiver.EXTRA, 10 + i);
            rv.setOnClickPendingIntent(ids[i],
                    PendingIntent.getBroadcast(ctx, 70 + i, tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        return rv;
    }

    private static Bitmap rounded(Bitmap src, float radius) {
        if (src == null || src.isRecycled() || src.getWidth() <= 0 || src.getHeight() <= 0) {
            return null;
        }
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.drawRoundRect(new RectF(0, 0, out.getWidth(), out.getHeight()), radius, radius, p);
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(src, 0, 0, p);
        return out;
    }

    private static RemoteViews note(Context ctx, LumoColors c, String pkg) {
        RemoteViews rv = new RemoteViews(pkg, R.layout.lumo_widget_note);
        rv.setInt(R.id.bg, "setColorFilter", c.tertiaryContainer);
        String text = PreferenceManager.getDefaultSharedPreferences(ctx)
                .getString(LumoNoteActivity.KEY_NOTE, "");
        rv.setTextViewText(R.id.text, text.isEmpty() ? "Tap to write a note" : text);
        rv.setTextColor(R.id.text, text.isEmpty() ? withAlpha(c.onTertiaryContainer, 0.6f) : c.onTertiaryContainer);
        rv.setOnClickPendingIntent(R.id.root, LumoWidgets.activity(ctx, 35, new Intent(ctx, LumoNoteActivity.class)));
        return rv;
    }
}
