package com.hamza.lumo.home;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.launcher3.R;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

/** The widget list: one rounded card per app, with each widget on its own tile. */
public final class WidgetPickerStyle {
    private WidgetPickerStyle() {}

    /** Applied on every bind, so a theme change reaches recycled rows. */
    public static void apply(ViewGroup row) {
        LumoColors c = LumoTheme.get(row.getContext());
        float dp = row.getResources().getDisplayMetrics().density;

        // Inset background, not margins: the fast scroller only measures view heights.
        row.setBackground(new InsetDrawable(rounded(c.surfaceContainer, 28 * dp),
                (int) (12 * dp), (int) (6 * dp), (int) (12 * dp), (int) (6 * dp)));
        row.setClipToOutline(true);

        TextView title = row.findViewById(R.id.section);
        title.setBackgroundColor(Color.TRANSPARENT);
        title.setTextColor(c.onSurface);
        row.findViewById(R.id.widgets_scroll_container).setBackgroundColor(Color.TRANSPARENT);

        ViewGroup cells = row.findViewById(R.id.widgets_cell_list);
        for (int i = 0; i < cells.getChildCount(); i++) {
            View child = cells.getChildAt(i);
            if ((i & 1) == 1) { // the odd children are dividers
                child.setBackgroundColor(Color.TRANSPARENT);
                continue;
            }
            child.setBackground(new RippleDrawable(
                    ColorStateList.valueOf((c.onSurface & 0x00FFFFFF) | 0x1F000000),
                    rounded(c.surfaceContainerHighest, 20 * dp), null));
            child.setClipToOutline(true);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
            lp.topMargin = (int) (4 * dp);
            lp.bottomMargin = (int) (12 * dp);
            ((TextView) child.findViewById(R.id.widget_name)).setTextColor(c.onSurface);
            TextView size = child.findViewById(R.id.widget_dims);
            size.setTextColor(c.onSecondaryContainer);
            size.setAlpha(1f);
            size.setBackground(rounded(c.secondaryContainer, 8 * dp));
            size.setPadding((int) (6 * dp), 0, (int) (6 * dp), 0);
        }
    }

    public static GradientDrawable rounded(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }
}
