package com.hamza.lumo.settings;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.hamza.lumo.theme.LumoColors;

/**
 * Reusable Pixel-style Material You UI builders for LumoSettingsActivity.
 */
final class LumoSettingsViews {

    private LumoSettingsViews() {}

    /** Icon circles are shown on the main settings list only, like Pixel settings. */
    static boolean sIcons = false;

    private static RippleDrawable flatBackground(LumoColors c) {
        return new RippleDrawable(
                ColorStateList.valueOf((c.onSurface & 0x00FFFFFF) | 0x1F000000),
                null, new ColorDrawable(Color.WHITE));
    }

    static int dp(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable cardBackground(Context ctx, int color, boolean isFirst, boolean isLast) {
        float outer = dp(ctx, 28);
        float inner = dp(ctx, 6);
        float top = isFirst ? outer : inner;
        float bot = isLast ? outer : inner;
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadii(new float[]{top, top, top, top, bot, bot, bot, bot});
        return d;
    }

    private static final String ROW = "lumo_row";

    /** Draws each run of neighbouring rows as one rounded card, so related settings read as one. */
    static void groupRows(LinearLayout content, LumoColors c) {
        int n = content.getChildCount();
        for (int i = 0; i < n; i++) {
            View v = content.getChildAt(i);
            if (!ROW.equals(v.getTag())) continue;
            boolean first = i == 0 || !ROW.equals(content.getChildAt(i - 1).getTag());
            boolean last = i == n - 1 || !ROW.equals(content.getChildAt(i + 1).getTag());
            Context ctx = content.getContext();
            v.setBackground(new RippleDrawable(
                    ColorStateList.valueOf((c.onSurface & 0x00FFFFFF) | 0x1F000000),
                    cardBackground(ctx, c.surfaceContainer, first, last), null));
            ((LinearLayout.LayoutParams) v.getLayoutParams()).bottomMargin =
                    dp(ctx, last ? 4 : 2);
        }
    }

    static LinearLayout createRowBase(
            Context ctx, LumoColors c, int iconRes, int iconIndex,
            String title, String summary, boolean isFirst, boolean isLast) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ctx, 64));
        int hPad = dp(ctx, 24);
        int vPad = dp(ctx, 14);
        row.setPadding(hPad, vPad, hPad, vPad);
        row.setBackground(flatBackground(c));
        row.setTag(ROW);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        row.setLayoutParams(rowLp);

        if (iconRes != 0 && sIcons) {
            int bgCol;
            int fgCol;
            int mod = iconIndex % 3;
            if (mod == 0) {
                bgCol = c.primaryContainer;
                fgCol = c.onPrimaryContainer;
            } else if (mod == 1) {
                bgCol = c.secondaryContainer;
                fgCol = c.onSecondaryContainer;
            } else {
                bgCol = c.tertiaryContainer;
                fgCol = c.onTertiaryContainer;
            }
            FrameLayout iconBox = new FrameLayout(ctx);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(bgCol);
            iconBox.setBackground(circle);
            int size = dp(ctx, 40);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(size, size);
            iconLp.setMarginEnd(dp(ctx, 16));
            row.addView(iconBox, iconLp);

            ImageView iv = new ImageView(ctx);
            iv.setImageResource(iconRes);
            iv.setColorFilter(fgCol, PorterDuff.Mode.SRC_IN);
            int pad = dp(ctx, 9);
            iv.setPadding(pad, pad, pad, pad);
            iconBox.addView(iv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(textCol, textLp);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextColor(c.onSurface);
        titleTv.setTextSize(16);
        textCol.addView(titleTv);

        if (summary != null && !summary.isEmpty()) {
            TextView sumTv = new TextView(ctx);
            sumTv.setText(summary);
            sumTv.setTextColor(c.onSurfaceVariant);
            sumTv.setTextSize(14);
            sumTv.setPadding(0, dp(ctx, 2), 0, 0);
            textCol.addView(sumTv);
        }
        return row;
    }

    static View createSwitchRow(
            Context ctx, LumoColors c, int iconRes, int iconIndex,
            String title, String summary, boolean checked, boolean enabled,
            boolean isFirst, boolean isLast, final OnToggleListener listener) {
        LinearLayout row = createRowBase(ctx, c, iconRes, iconIndex, title, summary, isFirst, isLast);
        final M3Switch sw = new M3Switch(ctx, c);
        sw.setCheckedNow(checked);
        row.addView(sw);
        if (enabled) {
            row.setOnClickListener(v -> {
                boolean next = !sw.isChecked();
                sw.setChecked(next);
                if (listener != null) listener.onToggle(next);
            });
        } else {
            row.setAlpha(0.5f);
        }
        return row;
    }

    /** A row with an app icon on the left and a switch on the right. */
    static View createAppSwitchRow(
            Context ctx, LumoColors c, Drawable icon, CharSequence label, boolean checked,
            boolean isFirst, boolean isLast, final OnToggleListener listener) {
        LinearLayout row = createRowBase(ctx, c, 0, 0, String.valueOf(label), null, isFirst, isLast);
        ImageView iv = new ImageView(ctx);
        iv.setImageDrawable(icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 40));
        ilp.setMarginEnd(dp(ctx, 16));
        row.addView(iv, 0, ilp);

        final M3Switch sw = new M3Switch(ctx, c);
        sw.setCheckedNow(checked);
        row.addView(sw);
        row.setOnClickListener(v -> {
            boolean next = !sw.isChecked();
            sw.setChecked(next);
            if (listener != null) listener.onToggle(next);
        });
        return row;
    }

    /** A row with a title and a Material 3 segmented button underneath. */
    static View createSegmentedRow(
            Context ctx, LumoColors c, int iconRes, int iconIndex, String title,
            String[] labels, String[] values, String current,
            boolean isFirst, boolean isLast, final OnChoiceListener listener) {
        LinearLayout row = createRowBase(ctx, c, iconRes, iconIndex, title, null, isFirst, isLast);
        LinearLayout textCol = (LinearLayout) row.getChildAt(row.getChildCount() - 1);

        LinearLayout group = new LinearLayout(ctx);
        group.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(dp(ctx, 20));
        outline.setStroke(dp(ctx, 1), c.outline);
        group.setBackground(outline);
        for (int i = 0; i < labels.length; i++) {
            final String value = values[i];
            final String label = labels[i];
            boolean selected = value.equals(current);
            TextView seg = new TextView(ctx);
            seg.setText(selected ? "\u2713  " + label : label);
            seg.setTextSize(13);
            seg.setGravity(Gravity.CENTER);
            seg.setSingleLine(true);
            seg.setTextColor(selected ? c.onSecondaryContainer : c.onSurface);
            if (selected) {
                GradientDrawable on = new GradientDrawable();
                on.setColor(c.secondaryContainer);
                float r = dp(ctx, 20);
                float left = i == 0 ? r : 0;
                float right = i == labels.length - 1 ? r : 0;
                on.setCornerRadii(new float[]{left, left, right, right, right, right, left, left});
                seg.setBackground(on);
            }
            seg.setOnClickListener(v -> {
                if (listener != null) listener.onSelected(value, label);
            });
            group.addView(seg, new LinearLayout.LayoutParams(0, dp(ctx, 40), 1f));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 10);
        textCol.addView(group, lp);
        return row;
    }

    static View createSectionHeader(Context ctx, LumoColors c, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(c.primary);
        tv.setTextSize(14);
        tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        tv.setPadding(dp(ctx, 16), dp(ctx, 20), dp(ctx, 16), dp(ctx, 8));
        return tv;
    }

    static View createSliderRow(
            Context ctx, LumoColors c, int iconRes, int iconIndex,
            String title, String summary, int max, int progress,
            boolean isFirst, boolean isLast, final OnSliderListener listener) {
        LinearLayout row = createRowBase(ctx, c, iconRes, iconIndex, title, summary, isFirst, isLast);
        LinearLayout textCol = (LinearLayout) row.getChildAt(row.getChildCount() - 1);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max);
        sb.setProgress(progress);
        sb.setThumbTintList(ColorStateList.valueOf(c.primary));
        sb.setProgressTintList(ColorStateList.valueOf(c.primary));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(c.outlineVariant));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 8);
        textCol.addView(sb, lp);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                if (fromUser && listener != null) listener.onChanged(p);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        return row;
    }

    static void showBottomSheetChoices(
            Context ctx, LumoColors c, String title,
            String[] labels, String[] values, String currentValue,
            final OnChoiceListener listener) {
        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ctx, 20);
        root.setPadding(pad, pad, pad, dp(ctx, 28));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c.surfaceContainerHigh);
        float r = dp(ctx, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        root.setBackground(bg);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextColor(c.onSurface);
        titleTv.setTextSize(20);
        titleTv.setPadding(dp(ctx, 4), 0, dp(ctx, 4), dp(ctx, 12));
        root.addView(titleTv);

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setMinimumHeight(dp(ctx, 52));
            item.setPadding(dp(ctx, 4), dp(ctx, 8), dp(ctx, 4), dp(ctx, 8));
            item.setBackground(flatBackground(c));

            RadioButton rb = new RadioButton(ctx);
            boolean sel = values[i].equals(currentValue);
            rb.setChecked(sel);
            rb.setButtonTintList(ColorStateList.valueOf(sel ? c.primary : c.onSurfaceVariant));
            rb.setClickable(false);
            rb.setFocusable(false);
            item.addView(rb);

            TextView tv = new TextView(ctx);
            tv.setText(labels[i]);
            tv.setTextColor(c.onSurface);
            tv.setTextSize(16);
            tv.setPadding(dp(ctx, 12), 0, 0, 0);
            item.addView(tv);

            item.setOnClickListener(v -> {
                dialog.dismiss();
                if (listener != null) listener.onSelected(values[idx], labels[idx]);
            });
            list.addView(item);
        }

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.gravity = Gravity.BOTTOM;
            w.setAttributes(lp);
            // Slides up from the bottom edge, like the keyboard.
            w.setWindowAnimations(android.R.style.Animation_InputMethod);
        }
        dialog.show();
    }

    static View createThemePreviewCard(Context ctx, LumoColors c) {
        FrameLayout card = new FrameLayout(ctx);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c.surfaceContainerLow);
        bg.setCornerRadius(dp(ctx, 28));
        bg.setStroke(dp(ctx, 1), c.outlineVariant);
        card.setBackground(bg);
        int pad = dp(ctx, 18);
        card.setPadding(pad, dp(ctx, 20), pad, dp(ctx, 18));

        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Miniature date header
        TextView date = new TextView(ctx);
        date.setText(android.text.format.DateFormat.format("EEEE, d MMM", new java.util.Date()));
        date.setTextColor(c.onSurface);
        date.setTextSize(14);
        date.setGravity(Gravity.CENTER);
        inner.addView(date);

        // 5 miniature circle icons
        LinearLayout icons = new LinearLayout(ctx);
        icons.setOrientation(LinearLayout.HORIZONTAL);
        icons.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams iconsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iconsLp.topMargin = dp(ctx, 22);
        iconsLp.bottomMargin = dp(ctx, 14);
        inner.addView(icons, iconsLp);

        int[] iconCols = new int[]{
                c.primary, c.secondary, c.tertiary, c.primaryContainer, c.secondaryContainer
        };
        int iconSz = dp(ctx, 36);
        int gap = dp(ctx, 8);
        for (int col : iconCols) {
            View dot = new View(ctx);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(col);
            dot.setBackground(gd);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(iconSz, iconSz);
            dlp.leftMargin = gap;
            dlp.rightMargin = gap;
            icons.addView(dot, dlp);
        }

        // Miniature search pill
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(c.surfaceContainerHigh);
        pillBg.setCornerRadius(dp(ctx, 20));
        pill.setBackground(pillBg);
        pill.setPadding(dp(ctx, 14), 0, dp(ctx, 14), 0);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 38));
        inner.addView(pill, pillLp);

        TextView g = new TextView(ctx);
        g.setText("G");
        g.setTextColor(c.onSurfaceVariant);
        g.setTextSize(15);
        pill.addView(g);

        return card;
    }

    static View createShapePreview(Context ctx, int fillColor, int shapeType) {
        return new ShapePreviewView(ctx, fillColor, shapeType);
    }

    private static final class ShapePreviewView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();
        private final int mType;

        ShapePreviewView(Context ctx, int fillColor, int type) {
            super(ctx);
            mType = type;
            mPaint.setColor(fillColor);
            mPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h) * 0.85f;
            float l = (w - s) / 2f, t = (h - s) / 2f;
            mPath.reset();
            if (mType == 0) { // Circle
                canvas.drawCircle(w / 2f, h / 2f, s / 2f, mPaint);
                return;
            } else if (mType == 1) { // Squircle
                float r = s * 0.36f;
                mPath.addRoundRect(l, t, l + s, t + s, r, r, Path.Direction.CW);
            } else if (mType == 2) { // Rounded square
                float r = s * 0.22f;
                mPath.addRoundRect(l, t, l + s, t + s, r, r, Path.Direction.CW);
            } else { // Teardrop
                float r = s / 2f;
                float br = s * 0.15f;
                mPath.addRoundRect(l, t, l + s, t + s,
                        new float[]{r, r, r, r, br, br, r, r}, Path.Direction.CW);
            }
            canvas.drawPath(mPath, mPaint);
        }
    }

    interface OnToggleListener { void onToggle(boolean checked); }
    interface OnSliderListener { void onChanged(int progress); }
    interface OnChoiceListener { void onSelected(String value, String label); }
}
