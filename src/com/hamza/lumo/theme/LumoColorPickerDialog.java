package com.hamza.lumo.theme;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Lightweight HSV colour picker dialog (saturation/brightness square + hue bar).
 * Avoids per-frame allocations by caching shaders when view size or hue changes.
 */
public final class LumoColorPickerDialog {

    public interface OnColorSelectedListener {
        void onColorSelected(int argb);
    }

    private LumoColorPickerDialog() {}

    public static void show(Context context, int initialColor, final OnColorSelectedListener listener) {
        final float[] hsv = new float[3];
        Color.colorToHSV(initialColor | 0xFF000000, hsv);

        LumoColors c = LumoTheme.get(context);
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int pad = dp(20, dm);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(c.surfaceContainerHigh);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        final View preview = new View(context);
        final GradientDrawable previewBg = new GradientDrawable();
        previewBg.setShape(GradientDrawable.OVAL);
        previewBg.setColor(Color.HSVToColor(hsv));
        previewBg.setStroke(dp(2, dm), c.outline);
        preview.setBackground(previewBg);
        header.addView(preview, new LinearLayout.LayoutParams(dp(40, dm), dp(40, dm)));

        final TextView hexLabel = new TextView(context);
        hexLabel.setText(String.format("#%06X", Color.HSVToColor(hsv) & 0xFFFFFF));
        hexLabel.setTextColor(c.onSurface);
        hexLabel.setTextSize(16);
        hexLabel.setPadding(dp(14, dm), 0, 0, 0);
        header.addView(hexLabel);

        root.addView(header);

        final SvSquareView svSquare = new SvSquareView(context, hsv);
        LinearLayout.LayoutParams sqLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190, dm));
        sqLp.topMargin = dp(16, dm);
        root.addView(svSquare, sqLp);

        final HueBarView hueBar = new HueBarView(context, hsv);
        LinearLayout.LayoutParams hueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(32, dm));
        hueLp.topMargin = dp(14, dm);
        root.addView(hueBar, hueLp);

        Runnable updatePreview = new Runnable() {
            @Override
            public void run() {
                int argb = Color.HSVToColor(hsv);
                previewBg.setColor(argb);
                hexLabel.setText(String.format("#%06X", argb & 0xFFFFFF));
            }
        };
        svSquare.setOnChange(updatePreview);
        hueBar.setOnChange(new Runnable() {
            @Override
            public void run() {
                svSquare.invalidateHue();
                updatePreview.run();
            }
        });

        new AlertDialog.Builder(context)
                .setTitle("Custom colour")
                .setView(root)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Apply", (d, w) -> {
                    if (listener != null) {
                        listener.onColorSelected(Color.HSVToColor(hsv));
                    }
                })
                .show();
    }

    private static int dp(int dp, DisplayMetrics dm) {
        return Math.round(dp * dm.density);
    }

    private static final class SvSquareView extends View {
        private final float[] mHsv;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Shader mValShader;
        private Shader mSatShader;
        private float mLastHue = -1f;
        private Runnable mOnChange;

        SvSquareView(Context ctx, float[] hsv) {
            super(ctx);
            mHsv = hsv;
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            mRingPaint.setStyle(Paint.Style.STROKE);
            mRingPaint.setStrokeWidth(3f * getResources().getDisplayMetrics().density);
            mRingPaint.setColor(Color.WHITE);
        }

        void setOnChange(Runnable r) { mOnChange = r; }

        void invalidateHue() {
            mLastHue = -1f;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            mValShader = new LinearGradient(0, 0, 0, h, Color.WHITE, Color.BLACK, Shader.TileMode.CLAMP);
            mLastHue = -1f;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (mLastHue != mHsv[0] || mSatShader == null) {
                mLastHue = mHsv[0];
                int hueColor = Color.HSVToColor(new float[]{mHsv[0], 1f, 1f});
                mSatShader = new LinearGradient(0, 0, w, 0, Color.WHITE, hueColor, Shader.TileMode.CLAMP);
                mPaint.setShader(new ComposeShader(mValShader, mSatShader, PorterDuff.Mode.MULTIPLY));
            }
            canvas.drawRect(0, 0, w, h, mPaint);
            float cx = mHsv[1] * w;
            float cy = (1f - mHsv[2]) * h;
            canvas.drawCircle(cx, cy, 8f * getResources().getDisplayMetrics().density, mRingPaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_DOWN && getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (ev.getAction() == MotionEvent.ACTION_DOWN || ev.getAction() == MotionEvent.ACTION_MOVE) {
                float s = Math.max(0f, Math.min(1f, ev.getX() / Math.max(1, getWidth())));
                float v = 1f - Math.max(0f, Math.min(1f, ev.getY() / Math.max(1, getHeight())));
                mHsv[1] = s;
                mHsv[2] = v;
                invalidate();
                if (mOnChange != null) mOnChange.run();
                return true;
            }
            return super.onTouchEvent(ev);
        }
    }

    private static final class HueBarView extends View {
        private static final int[] HUE_COLORS = {
                Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        };
        private final float[] mHsv;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Runnable mOnChange;

        HueBarView(Context ctx, float[] hsv) {
            super(ctx);
            mHsv = hsv;
            mThumbPaint.setStyle(Paint.Style.STROKE);
            mThumbPaint.setStrokeWidth(3f * getResources().getDisplayMetrics().density);
            mThumbPaint.setColor(Color.WHITE);
        }

        void setOnChange(Runnable r) { mOnChange = r; }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            mPaint.setShader(new LinearGradient(0, 0, w, 0, HUE_COLORS, null, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            canvas.drawRect(0, 0, w, h, mPaint);
            float x = (mHsv[0] / 360f) * w;
            float half = 2f * getResources().getDisplayMetrics().density;
            canvas.drawRect(x - half, 0, x + half, h, mThumbPaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_DOWN && getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (ev.getAction() == MotionEvent.ACTION_DOWN || ev.getAction() == MotionEvent.ACTION_MOVE) {
                mHsv[0] = Math.max(0f, Math.min(360f, (ev.getX() / Math.max(1, getWidth())) * 360f));
                invalidate();
                if (mOnChange != null) mOnChange.run();
                return true;
            }
            return super.onTouchEvent(ev);
        }
    }
}
