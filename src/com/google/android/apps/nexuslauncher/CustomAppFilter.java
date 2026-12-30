package com.google.android.apps.nexuslauncher;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserHandle;

import com.android.launcher3.BuildConfig;
import com.android.launcher3.Launcher;
import com.android.launcher3.LauncherAppState;
import com.android.launcher3.LauncherModel;
import com.android.launcher3.Utilities;
import com.android.launcher3.compat.UserManagerCompat;
import com.android.launcher3.util.ComponentKey;

import java.util.HashSet;
import java.util.Set;

public class CustomAppFilter extends NexusAppFilter {
    public final static String HIDE_APPS_PREF = "all_apps_hide";
    private final Context mContext;

    public CustomAppFilter(Context context) {
        super(context);
        mContext = context;
    }

    @Override
    public boolean shouldShowApp(ComponentName componentName, UserHandle user) {
        if (componentName.getPackageName().equals(BuildConfig.APPLICATION_ID)) {
            // Hide Lumo's own screens from the drawer, but let its widgets into the widget picker.
            return componentName.getClassName().startsWith("com.hamza.lumo.widgets.");
        }
        if (CustomIconUtils.usingValidPack(mContext)) {
            return !isHiddenApp(mContext, new ComponentKey(componentName, user));
        }
        // No icon pack: still honour apps the user hid on purpose.
        if (getHiddenApps(mContext).contains(new ComponentKey(componentName, user).toString())) {
            return false;
        }
        return super.shouldShowApp(componentName, user);
    }

    /** True if the user hid this app (used by Lumo Settings). */
    public static boolean isHidden(Context context, ComponentName componentName) {
        return isHiddenApp(context,
                new ComponentKey(componentName, android.os.Process.myUserHandle()));
    }

    /** Hide or show an app in the drawer without needing a Launcher context. */
    public static void setHidden(Context context, ComponentName componentName, boolean hidden) {
        ComponentKey key = new ComponentKey(componentName, android.os.Process.myUserHandle());
        String comp = key.toString();
        Set<String> hiddenApps = getHiddenApps(context);
        while (hiddenApps.contains(comp)) {
            hiddenApps.remove(comp);
        }
        if (hidden != CustomIconUtils.isPackProvider(context, componentName.getPackageName())) {
            hiddenApps.add(comp);
        }
        setHiddenApps(context, hiddenApps);

        LauncherModel model = LauncherAppState.getInstance(context).getModel();
        for (UserHandle user : UserManagerCompat.getInstance(context).getUserProfiles()) {
            model.onPackagesReload(user);
        }
    }

    static void resetAppFilter(Context context) {
        SharedPreferences.Editor editor = Utilities.getPrefs(context).edit();
        editor.putStringSet(HIDE_APPS_PREF, new HashSet<String>());
        editor.apply();
    }

    static void setComponentNameState(Context context, ComponentKey key, boolean hidden) {
        String comp = key.toString();
        Set<String> hiddenApps = getHiddenApps(context);
        while (hiddenApps.contains(comp)) {
            hiddenApps.remove(comp);
        }
        if (hidden != CustomIconUtils.isPackProvider(context, key.componentName.getPackageName())) {
            hiddenApps.add(comp);
        }
        setHiddenApps(context, hiddenApps);

        LauncherModel model = Launcher.getLauncher(context).getModel();
        for (UserHandle user : UserManagerCompat.getInstance(context).getUserProfiles()) {
            model.onPackagesReload(user);
        }
    }

    static boolean isHiddenApp(Context context, ComponentKey key) {
        return getHiddenApps(context).contains(key.toString()) != CustomIconUtils.isPackProvider(context, key.componentName.getPackageName());
    }

    private static Set<String> getHiddenApps(Context context) {
        return new HashSet<>(Utilities.getPrefs(context).getStringSet(HIDE_APPS_PREF, new HashSet<String>()));
    }

    private static void setHiddenApps(Context context, Set<String> hiddenApps) {
        SharedPreferences.Editor editor = Utilities.getPrefs(context).edit();
        editor.putStringSet(HIDE_APPS_PREF, hiddenApps);
        editor.apply();
    }
}
