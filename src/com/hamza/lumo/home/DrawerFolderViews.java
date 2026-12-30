package com.hamza.lumo.home;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.android.launcher3.AppInfo;
import com.android.launcher3.Launcher;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

import java.util.List;

/** The row of folder chips in the drawer and the sheet that opens from a chip. */
public final class DrawerFolderViews {
    private static Dialog sOpen;

    private DrawerFolderViews() {}

    /** Closes an open folder, e.g. when Home is pressed. */
    public static void dismissOpen() {
        if (sOpen != null) {
            sOpen.dismiss();
        }
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static View row(Context ctx) {
        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(ctx);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.setMinimumHeight(dp(ctx, 60));
        chips.setPadding(dp(ctx, 8), 0, dp(ctx, 8), 0);
        scroll.addView(chips);
        scroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    public static void bind(View row, final Launcher launcher,
            List<DrawerFolders.Folder> folders, final List<List<AppInfo>> contents) {
        LinearLayout chips = (LinearLayout) ((ViewGroup) row).getChildAt(0);
        chips.removeAllViews();
        LumoColors c = LumoTheme.get(launcher);
        for (int i = 0; i < folders.size(); i++) {
            final String name = folders.get(i).name;
            final List<AppInfo> apps = contents.get(i);
            TextView chip = new TextView(launcher);
            chip.setText(name + "  " + apps.size());
            chip.setTextSize(14);
            chip.setTextColor(c.onSecondaryContainer);
            chip.setPadding(dp(launcher, 18), dp(launcher, 10), dp(launcher, 18), dp(launcher, 10));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(c.secondaryContainer);
            bg.setCornerRadius(dp(launcher, 20));
            chip.setBackground(bg);
            chip.setOnClickListener(v -> open(launcher, name, apps));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(launcher, 4), 0, dp(launcher, 4), 0);
            chips.addView(chip, lp);
        }
    }

    private static void open(final Launcher launcher, String name, List<AppInfo> apps) {
        LumoColors c = LumoTheme.get(launcher);
        final Dialog dialog = new Dialog(launcher);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout card = new LinearLayout(launcher);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(launcher, 12), dp(launcher, 20), dp(launcher, 12), dp(launcher, 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c.surfaceContainerHigh);
        bg.setCornerRadius(dp(launcher, 28));
        card.setBackground(bg);

        TextView title = new TextView(launcher);
        title.setText(name);
        title.setTextSize(20);
        title.setTextColor(c.onSurface);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        GridLayout grid = new GridLayout(launcher);
        grid.setColumnCount(3);
        for (final AppInfo app : apps) {
            TextView item = new TextView(launcher);
            item.setText(app.title);
            item.setTextSize(12);
            item.setTextColor(c.onSurface);
            item.setMaxLines(1);
            item.setEllipsize(TextUtils.TruncateAt.END);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(launcher, 4), dp(launcher, 14), dp(launcher, 4), dp(launcher, 6));
            Drawable icon = new android.graphics.drawable.BitmapDrawable(
                    launcher.getResources(), app.iconBitmap);
            icon.setBounds(0, 0, dp(launcher, 52), dp(launcher, 52));
            item.setCompoundDrawables(null, icon, null, null);
            item.setCompoundDrawablePadding(dp(launcher, 6));
            item.setOnClickListener(v -> {
                dialog.dismiss();
                launcher.startActivitySafely(null, app.getIntent(), app);
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(launcher, 88);
            grid.addView(item, lp);
        }
        ScrollView scroll = new ScrollView(launcher);
        scroll.addView(grid);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(scroll, glp);
        dialog.setContentView(card);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        dialog.setOnDismissListener(d -> sOpen = null);
        sOpen = dialog;
        dialog.show();
        long ms = com.hamza.lumo.motion.LumoMotion.duration(launcher, 250);
        card.setScaleX(0.85f);
        card.setScaleY(0.85f);
        card.animate().scaleX(1f).scaleY(1f).setDuration(ms)
                .setInterpolator(com.hamza.lumo.motion.LumoMotion.emphasizedDecelerate()).start();
    }
}
