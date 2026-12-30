package com.hamza.lumo.settings;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import com.hamza.lumo.theme.LumoColors;

/** Material 3 switch: 52x32dp track, a small thumb when off and a larger one with a check when on. */
final class M3Switch extends View {
    private final LumoColors c;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path check = new Path();
    private final float d;
    private boolean checked;
    private float t; // 0 = off, 1 = on

    M3Switch(Context ctx, LumoColors colors) {
        super(ctx);
        c = colors;
        d = ctx.getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
    }

    boolean isChecked() {
        return checked;
    }

    void setChecked(boolean value) {
        if (value == checked && (t == 0f || t == 1f)) return;
        checked = value;
        ValueAnimator a = ValueAnimator.ofFloat(t, value ? 1f : 0f);
        a.setDuration(160);
        a.addUpdateListener(anim -> {
            t = (float) anim.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    /** Sets the state without animating, for the first draw. */
    void setCheckedNow(boolean value) {
        checked = value;
        t = value ? 1f : 0f;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Math.round(52 * d), Math.round(32 * d));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        ArgbEvaluator ev = new ArgbEvaluator();
        float w = 52 * d;
        float h = 32 * d;
        // track
        int fill = (int) ev.evaluate(t, c.surfaceVariant, c.primary);
        rect.set(0, 0, w, h);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRoundRect(rect, h / 2, h / 2, paint);
        if (t < 1f) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2 * d);
            paint.setColor(withAlpha(c.outline, 1f - t));
            rect.set(d, d, w - d, h - d);
            canvas.drawRoundRect(rect, h / 2 - d, h / 2 - d, paint);
        }
        // thumb
        float radius = (8f + 4f * t) * d;
        float cx = (16f + 20f * t) * d;
        float cy = h / 2;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((int) ev.evaluate(t, c.outline, c.onPrimary));
        canvas.drawCircle(cx, cy, radius, paint);
        if (t > 0.5f) {
            check.reset();
            check.moveTo(cx - 4.5f * d, cy + 0.2f * d);
            check.lineTo(cx - 1.5f * d, cy + 3.2f * d);
            check.lineTo(cx + 4.5f * d, cy - 3.2f * d);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f * d);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(withAlpha(c.primary, (t - 0.5f) * 2f));
            canvas.drawPath(check, paint);
        }
    }

    private static int withAlpha(int color, float a) {
        int alpha = Math.round(255 * Math.max(0f, Math.min(1f, a)));
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
