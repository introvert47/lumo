package com.hamza.lumo.widgets;

import android.hardware.camera2.CameraManager;
import android.preference.PreferenceManager;
import android.app.AlarmManager;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;

/**
 * Redraws widgets as soon as something they show changes. Android does not let an app listen for
 * these in the manifest, so this receiver lives as long as the launcher process does.
 */
public final class LumoLiveUpdates {
    private static boolean sStarted;
    private static int sLastLevel = -1;
    private static int sLastPlugged = -1;

    private LumoLiveUpdates() {}

    public static synchronized void start(final Context context) {
        if (sStarted) return;
        sStarted = true;
        final Context app = context.getApplicationContext();
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable redraw = () -> LumoWidgets.updateAll(app);
        final Runnable redrawBattery = () -> LumoWidgets.updateBattery(app);

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
        filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);

        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                    // This fires for voltage and temperature too. Redraw only for a real change.
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1);
                    if (level == sLastLevel && plugged == sLastPlugged) return;
                    sLastLevel = level;
                    sLastPlugged = plugged;
                    handler.removeCallbacks(redrawBattery);
                    handler.postDelayed(redrawBattery, 400);
                    return;
                }
                handler.removeCallbacks(redraw);
                handler.postDelayed(redraw, 400);
            }
        };
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            app.registerReceiver(receiver, filter);
        }

        // The flashlight can be switched by the widget, the floating menu or Android itself.
        CameraManager camera = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
        if (camera != null) {
            camera.registerTorchCallback(new CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String id, boolean on) {
                    android.content.SharedPreferences p =
                            PreferenceManager.getDefaultSharedPreferences(app);
                    if (p.getBoolean(LumoToggleReceiver.KEY_TORCH, false) == on) return;
                    p.edit().putBoolean(LumoToggleReceiver.KEY_TORCH, on).apply();
                    handler.removeCallbacks(redraw);
                    handler.postDelayed(redraw, 400);
                }
            }, handler);
        }
    }
}
