package com.hamza.lumo.home;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.android.launcher3.Launcher;
import com.android.launcher3.R;
import com.hamza.lumo.motion.LumoMotion;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

/** The Pixel-style menu that opens where you long-press an empty spot on the home screen. */
public final class HomeMenu {
    private static PopupWindow sCurrent;

    private HomeMenu() {}

    /** Closes the long-press menu if it is open (called when Lumo goes to the background). */
    public static void dismissCurrent() {
        if (sCurrent != null) {
            try {
                sCurrent.dismiss();
            } catch (Exception ignored) {
            }
            sCurrent = null;
        }
    }

    /** Pulls down the notification shade. Works on Android 8 with the EXPAND_STATUS_BAR permission. */
    public static void expandNotifications(Context context) {
        try {
            Object statusBar = context.getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager")
                    .getMethod("expandNotificationsPanel").invoke(statusBar);
        } catch (Exception ignored) {
            // Not available on this phone.
        }
    }

    private static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    private static void openSettings(Launcher launcher, View row) {
        View decor = launcher.getWindow().getDecorView();
        int[] from = new int[2];
        int[] base = new int[2];
        row.getLocationOnScreen(from); // the row is in the popup's own window
        decor.getLocationOnScreen(base);
        android.content.Intent intent = new android.content.Intent(launcher,
                com.hamza.lumo.settings.LumoSettingsActivity.class)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("revealed", true);
        android.os.Bundle reveal = LumoMotion.getScale(launcher) <= 0f ? null
                : android.app.ActivityOptions.makeClipRevealAnimation(decor,
                        from[0] - base[0], from[1] - base[1], row.getWidth(), row.getHeight())
                        .toBundle();
        launcher.startActivity(intent, reveal);
    }

    public static void show(final Launcher launcher, float rawX, float rawY) {
        final LumoColors c = LumoTheme.get(launcher);
        final View anchor = launcher.getWorkspace();
        final String[] labels = {"Wallpaper & style", "Widgets", "Apps list", "Home settings"};
        final int[] icons = {R.drawable.hm_palette, R.drawable.hm_widgets, R.drawable.hm_apps,
                R.drawable.hm_settings};
        final Runnable[] actions = {
                () -> launcher.onClickWallpaperPicker(anchor),
                () -> launcher.onClickAddWidgetButton(anchor),
                () -> launcher.showAppsView(true, true, false),
                () -> launcher.onClickSettingsButton(anchor)
        };

        final PopupWindow[] holder = new PopupWindow[1];
        LinearLayout column = new LinearLayout(launcher);
        column.setOrientation(LinearLayout.VERTICAL);
        float big = dp(launcher, 24);
        float small = dp(launcher, 4);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView row = new TextView(launcher);
            row.setText(labels[i]);
            row.setTextSize(15);
            row.setTextColor(c.onSurface);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(launcher, 20), 0, dp(launcher, 28), 0);
            row.setCompoundDrawablePadding(dp(launcher, 16));
            Drawable icon = launcher.getDrawable(icons[i]).mutate();
            icon.setTint(c.onSurfaceVariant);
            icon.setBounds(0, 0, dp(launcher, 22), dp(launcher, 22));
            row.setCompoundDrawablesRelative(icon, null, null, null);

            float top = i == 0 ? big : small;
            float bottom = i == labels.length - 1 ? big : small;
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(c.surfaceContainerHigh);
            bg.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
            row.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(
                            (c.onSurface & 0x00FFFFFF) | 0x1F000000), bg, null));
            row.setOnClickListener(v -> {
                if (index == 3) {
                    openSettings(launcher, v); // needs the row's position, so before dismissing
                    holder[0].dismiss();
                    return;
                }
                holder[0].dismiss();
                anchor.post(actions[index]);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    dp(launcher, 232), dp(launcher, 52));
            if (i > 0) lp.topMargin = dp(launcher, 2);
            column.addView(row, lp);
        }

        PopupWindow pw = new PopupWindow(column, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pw.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pw.setOutsideTouchable(true);
        holder[0] = pw;
        dismissCurrent();
        sCurrent = pw;
        pw.setOnDismissListener(() -> {
            if (sCurrent == pw) sCurrent = null;
        });

        column.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int w = column.getMeasuredWidth();
        int h = column.getMeasuredHeight();
        DisplayMetrics dm = launcher.getResources().getDisplayMetrics();
        int margin = dp(launcher, 12);
        int x = Math.max(margin, Math.min(Math.round(rawX) - w / 2, dm.widthPixels - w - margin));
        int y = Math.round(rawY) - h - dp(launcher, 16);
        if (y < dp(launcher, 56)) {
            y = Math.round(rawY) + dp(launcher, 16);
        }
        y = Math.max(dp(launcher, 40), Math.min(y, dm.heightPixels - h - dp(launcher, 40)));

        View decor = launcher.getWindow().getDecorView();
        if (launcher.isFinishing() || launcher.isDestroyed() || decor.getWindowToken() == null) {
            sCurrent = null;
            return;
        }
        try {
            pw.showAtLocation(decor, Gravity.NO_GRAVITY, x, y);
        } catch (android.view.WindowManager.BadTokenException e) {
            sCurrent = null;
            return;
        }

        column.setAlpha(0f);
        column.setScaleX(0.8f);
        column.setScaleY(0.8f);
        column.setPivotX(Math.max(0, Math.min(w, rawX - x)));
        column.setPivotY(Math.max(0, Math.min(h, rawY - y)));
        column.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(LumoMotion.duration(launcher, 220))
                .setInterpolator(LumoMotion.emphasizedDecelerate())
                .withLayer()
                .start();
    }
}
