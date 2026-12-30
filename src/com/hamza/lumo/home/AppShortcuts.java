package com.hamza.lumo.home;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.android.launcher3.AbstractFloatingView;
import com.android.launcher3.ItemInfo;
import com.android.launcher3.Launcher;
import com.android.launcher3.LauncherSettings;
import com.android.launcher3.R;
import com.android.launcher3.popup.SystemShortcut;
import com.google.android.apps.nexuslauncher.CustomAppFilter;
import com.hamza.lumo.theme.LumoTheme;

/** Lumo's own entries in the long-press menu of an app. */
public final class AppShortcuts {
    private AppShortcuts() {}

    private static boolean isApp(ItemInfo item) {
        return item.itemType == LauncherSettings.Favorites.ITEM_TYPE_APPLICATION
                && item.getTargetComponent() != null;
    }

    public static final class Rename extends SystemShortcut {
        public Rename() {
            super(R.drawable.lumo_rename, R.string.lumo_rename);
        }

        @Override
        public View.OnClickListener getOnClickListener(Launcher launcher, ItemInfo item) {
            if (!isApp(item)) return null;
            return v -> {
                AbstractFloatingView.closeAllOpenViews(launcher);
                showRename(launcher, item);
            };
        }
    }

    public static final class Hide extends SystemShortcut {
        public Hide() {
            super(R.drawable.lumo_hide, R.string.lumo_hide);
        }

        @Override
        public View.OnClickListener getOnClickListener(Launcher launcher, ItemInfo item) {
            // Hiding is only stored for the main user, so work profile apps don't offer it.
            if (!isApp(item) || !item.user.equals(android.os.Process.myUserHandle())) return null;
            final ComponentName app = item.getTargetComponent();
            return v -> {
                AbstractFloatingView.closeAllOpenViews(launcher);
                CustomAppFilter.setHidden(launcher, app, true);
                Toast.makeText(launcher, "Hidden from the app list. Unhide it in Lumo settings",
                        Toast.LENGTH_LONG).show();
            };
        }
    }

    private static void showRename(Launcher launcher, ItemInfo item) {
        final ComponentName app = item.getTargetComponent();
        final EditText input = new EditText(launcher);
        input.setSingleLine(true);
        input.setText(item.title);
        input.selectAll();
        FrameLayout holder = new FrameLayout(launcher);
        int pad = Math.round(20 * launcher.getResources().getDisplayMetrics().density);
        holder.setPadding(pad, 0, pad, 0);
        holder.addView(input);
        int theme = LumoTheme.get(launcher).dark
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        new AlertDialog.Builder(launcher, theme)
                .setTitle(R.string.lumo_rename)
                .setView(holder)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton("Reset", (d, w) -> save(launcher, item, app, null))
                .setPositiveButton("Save",
                        (d, w) -> save(launcher, item, app, input.getText().toString()))
                .show();
    }

    private static void save(Launcher launcher, ItemInfo item, ComponentName app, String name) {
        AppNames.set(launcher, app, item.user, name);
        launcher.getModel().forceReload();
    }
}
