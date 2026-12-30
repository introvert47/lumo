package com.hamza.lumo.widgets;

import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;

/** Handles taps on the quick toggles widget: wifi, bluetooth, flashlight and sound. */
public class LumoToggleReceiver extends BroadcastReceiver {
    static final String EXTRA = "which";
    public static final String KEY_TORCH = "pref_torch_on";

    /** Turns the flashlight on or off, the same way the quick toggle widget does. */
    public static void flashlight(Context context) {
        context.sendBroadcast(
                new Intent(context, LumoToggleReceiver.class).putExtra(EXTRA, 2));
    }

    @Override
    public void onReceive(final Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        try {
            switch (intent.getIntExtra(EXTRA, -1)) {
                case 0: {
                    WifiManager wm = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
                    if (wm != null) wm.setWifiEnabled(!wm.isWifiEnabled());
                    break;
                }
                case 1: {
                    BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
                    if (bt != null) {
                        if (bt.isEnabled()) bt.disable(); else bt.enable();
                    }
                    break;
                }
                case 2:
                    toggleTorch(app);
                    break;
                case 3: {
                    AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
                    am.setRingerMode(am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL
                            ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
                    break;
                }
                case 10:
                    media(app, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                    break;
                case 11:
                    media(app, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                    break;
                case 12:
                    media(app, android.view.KeyEvent.KEYCODE_MEDIA_NEXT);
                    break;
                default:
                    break;
            }
        } catch (Exception ignored) {
            // The phone refused (for example no bluetooth). Just redraw.
        }
        final PendingResult result = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            LumoWidgets.updateAll(app);
            result.finish();
        }, 800);
    }

    private static void media(Context app, int code) {
        AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code));
    }

    private static void toggleTorch(Context app) throws Exception {
        CameraManager cm = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
        boolean on = !PreferenceManager.getDefaultSharedPreferences(app).getBoolean(KEY_TORCH, false);
        for (String id : cm.getCameraIdList()) {
            Boolean flash = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            if (flash != null && flash) {
                cm.setTorchMode(id, on);
                PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(KEY_TORCH, on).apply();
                return;
            }
        }
    }
}
