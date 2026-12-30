package com.hamza.lumo.floating;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;

/**
 * Keeps Lumo out of the recent apps list while the floating menu is on. Swiping Lumo away there
 * makes some phones kill the whole app, and the menu with it.
 */
public final class KeepAlive implements Application.ActivityLifecycleCallbacks {
    public static void install(Context context) {
        ((Application) context.getApplicationContext())
                .registerActivityLifecycleCallbacks(new KeepAlive());
    }

    private static void apply(Activity activity) {
        String enabled = Settings.Secure.getString(activity.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName menu = new ComponentName(activity, FloatingMenuService.class);
        boolean on = enabled != null && (enabled.contains(menu.flattenToString())
                || enabled.contains(menu.flattenToShortString()));
        ActivityManager am = activity.getSystemService(ActivityManager.class);
        if (am == null) return;
        try {
            for (ActivityManager.AppTask task : am.getAppTasks()) {
                task.setExcludeFromRecents(on);
            }
        } catch (RuntimeException ignored) {
            // The task closed or access was denied while we were looking at it.
        }
    }

    @Override public void onActivityResumed(Activity activity) { apply(activity); }
    @Override public void onActivityPaused(Activity activity) { apply(activity); }
    @Override public void onActivityCreated(Activity activity, Bundle state) {}
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivityStopped(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
