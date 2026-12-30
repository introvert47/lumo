package com.hamza.lumo.floating;

import android.accessibilityservice.AccessibilityService;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Toast;

import com.android.launcher3.R;
import com.hamza.lumo.motion.LumoMotion;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

/**
 * The floating menu: a small three-dot pill that stays above every app. It runs as an accessibility
 * service, so Android needs no notification for it and Lumo does not need the "draw over other
 * apps" permission. Lumo does not read the screen. The service only draws the pill and presses
 * Back, Home, Recents and the notification shade for you.
 */
public class FloatingMenuService extends AccessibilityService {

    public static final String KEY_ENABLED = "pref_floating_menu";
    private static final String ACTION_SYNC = "com.hamza.lumo.floating.ACTION_SYNC";
    private static final String EXTRA_RESTYLE = "restyle";
    private static final String EXTRA_PREFS = "prefs";
    private static final String EXTRA_COLORS = "colors";
    private static final String KEY_RIGHT = "pref_floating_right";
    private static final String KEY_Y = "pref_floating_y";

    private static FloatingMenuService sInstance;
    private static final java.util.Map<String, Object> sPrefs = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile int[] sThemeColors; // [surfaceContainerHigh, primary, outlineVariant, secondaryContainer, onSecondaryContainer]

    private android.content.BroadcastReceiver mSyncReceiver;

    private WindowManager mWm;
    private WindowManager.LayoutParams mParams;
    private FrameLayout mRoot;
    private View mBubble;
    private boolean mExpanded;
    /** Volume and brightness are written here: each write is a slow call into the system. */
    private Handler mWorker;
    private ValueAnimator mSnap;
    private View mDim;
    private static final int MSG_VOLUME = 1;
    private static final int MSG_BRIGHTNESS = 2;
    private static final int STEP = 100;
    private int mTouchSlop;

    public static boolean isEnabled(Context context) {
        Object v = sPrefs.get(KEY_ENABLED);
        if (v instanceof Boolean) return (Boolean) v;
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                .getBoolean(KEY_ENABLED, false);
    }

    /** Works across processes (FloatingMenuService runs in :floating). */
    public static boolean isConnected(Context context) {
        if (sInstance != null) return true;
        String enabled = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        android.content.ComponentName menu =
                new android.content.ComponentName(context, FloatingMenuService.class);
        return enabled != null && (enabled.contains(menu.flattenToString())
                || enabled.contains(menu.flattenToShortString()));
    }

    /** Shows or hides the pill after the Lumo switch or look changes. */
    public static void restyle(Context context) {
        sendSync(context, true);
    }

    public static void refresh(Context context) {
        sendSync(context, false);
    }

    private static void sendSync(Context context, boolean restyle) {
        Context app = context.getApplicationContext();
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(app);
        android.os.Bundle bundle = new android.os.Bundle();
        for (java.util.Map.Entry<String, ?> e : p.getAll().entrySet()) {
            String k = e.getKey();
            if (!KEY_ENABLED.equals(k) && !k.startsWith("pref_float_")) continue;
            Object v = e.getValue();
            if (v instanceof Boolean) bundle.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) bundle.putInt(k, (Integer) v);
            else if (v instanceof String) bundle.putString(k, (String) v);
        }
        LumoColors c = LumoTheme.get(app);
        int[] cols = {c.surfaceContainerHigh, c.primary, c.outlineVariant,
                c.secondaryContainer, c.onSecondaryContainer};
        if (sInstance != null) {
            applySnapshot(bundle, cols);
            if (restyle) sInstance.removeWindow();
            sInstance.sync();
            return;
        }
        Intent intent = new Intent(ACTION_SYNC)
                .setPackage(app.getPackageName())
                .putExtra(EXTRA_RESTYLE, restyle)
                .putExtra(EXTRA_PREFS, bundle)
                .putExtra(EXTRA_COLORS, cols);
        app.sendBroadcast(intent);
    }

    private static void applySnapshot(android.os.Bundle bundle, int[] cols) {
        if (bundle != null) {
            sPrefs.clear();
            for (String k : bundle.keySet()) {
                Object v = bundle.get(k);
                if (v != null) sPrefs.put(k, v);
            }
        }
        if (cols != null && cols.length == 5) {
            sThemeColors = cols;
        }
    }

    private static String pref(Context ctx, String key, String def) {
        Object v = sPrefs.get(key);
        if (v instanceof String) return (String) v;
        return PreferenceManager.getDefaultSharedPreferences(ctx).getString(key, def);
    }

    /** The user's colour for one part of the menu, or the theme's. */
    private static int colour(Context ctx, String key, int themed) {
        Object v = sPrefs.get(key);
        int chosen = v instanceof Integer ? (Integer) v
                : PreferenceManager.getDefaultSharedPreferences(ctx).getInt(key, 0);
        return chosen != 0 ? chosen : themed;
    }

    private static int themeCol(LumoColors c, int idx) {
        int[] cols = sThemeColors;
        if (cols != null && cols.length == 5) return cols[idx];
        switch (idx) {
            case 0: return c.surfaceContainerHigh;
            case 1: return c.primary;
            case 2: return c.outlineVariant;
            case 3: return c.secondaryContainer;
            default: return c.onSecondaryContainer;
        }
    }

    private static int bubbleW(Context ctx) {
        String size = pref(ctx, "pref_float_size", "m");
        int base = "circle".equals(pref(ctx, "pref_float_style", "handle")) ? 48
                : "dots".equals(pref(ctx, "pref_float_style", "handle")) ? 32 : 22;
        return px(ctx, "s".equals(size) ? base * 4 / 5 : "l".equals(size) ? base * 5 / 4 : base);
    }

    private static int bubbleH(Context ctx) {
        String style = pref(ctx, "pref_float_style", "handle");
        if ("circle".equals(style)) return bubbleW(ctx);
        String size = pref(ctx, "pref_float_size", "m");
        return px(ctx, "s".equals(size) ? 56 : "l".equals(size) ? 88 : 72);
    }

    private static int subtleEdge(int color) {
        return (color & 0x00FFFFFF) | 0x59000000;
    }

    private static float idleAlpha(Context ctx) {
        try {
            return Math.max(0.1f, Math.min(1f,
                    Integer.parseInt(pref(ctx, "pref_float_alpha", "80")) / 100f));
        } catch (NumberFormatException e) {
            return 0.8f;
        }
    }

    /** Menu button edge in dp. */
    private static int buttonSize(Context ctx) {
        String s = pref(ctx, "pref_float_menu_size", "m");
        return "s".equals(s) ? 44 : "l".equals(s) ? 56 : 48;
    }

    private static int sliderHeight(Context ctx) {
        String s = pref(ctx, "pref_float_slider_size", "m");
        return "s".equals(s) ? 28 : "l".equals(s) ? 44 : 34;
    }

    /** As wide as the three-button row above it. */
    private static int sliderWidth(Context ctx) {
        return 3 * (buttonSize(ctx) + 8) - 8;
    }

    private static int px(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    /** The button and a sample of the menu, drawn the same way as the real ones, for Settings. */
    public static View preview(Context ctx, LumoColors c) {
        LinearLayout row = new LinearLayout(ctx);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, px(ctx, 12), 0, px(ctx, 16));
        PillView pill = new PillView(ctx, pref(ctx, "pref_float_style", "handle"),
                colour(ctx, "pref_float_color_pill", c.surfaceContainerHigh),
                colour(ctx, "pref_float_color_icon", c.primary), subtleEdge(c.outlineVariant));
        pill.setAlpha(idleAlpha(ctx));
        row.addView(pill, new LinearLayout.LayoutParams(bubbleW(ctx), bubbleH(ctx)));

        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(px(ctx, 12), px(ctx, 12), px(ctx, 12), px(ctx, 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colour(ctx, "pref_float_color_panel", c.surfaceContainerHigh));
        bg.setCornerRadius(px(ctx, 32));
        bg.setStroke(px(ctx, 1), subtleEdge(c.outlineVariant));
        panel.setBackground(bg);
        LinearLayout buttons = new LinearLayout(ctx);
        for (int icon : new int[]{R.drawable.fm_back, R.drawable.fm_home, R.drawable.fm_recents}) {
            ImageView b = new ImageView(ctx);
            b.setImageResource(icon);
            b.setColorFilter(colour(ctx, "pref_float_color_button_icon", c.onSecondaryContainer),
                    PorterDuff.Mode.SRC_IN);
            int pad = px(ctx, buttonSize(ctx) * 2 / 7);
            b.setPadding(pad, pad, pad, pad);
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(px(ctx, 20));
            shape.setColor(colour(ctx, "pref_float_color_button", c.secondaryContainer));
            b.setBackground(shape);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    px(ctx, buttonSize(ctx)), px(ctx, buttonSize(ctx)));
            lp.setMargins(px(ctx, 4), 0, px(ctx, 4), 0);
            buttons.addView(b, lp);
        }
        panel.addView(buttons);
        PixelSlider bar = new PixelSlider(ctx, ctx.getDrawable(R.drawable.fm_volume_up).mutate(),
                colour(ctx, "pref_float_color_button", c.secondaryContainer),
                colour(ctx, "pref_float_color_slider", c.primary),
                colour(ctx, "pref_float_color_button_icon", c.onSecondaryContainer));
        bar.setMax(10);
        bar.setProgress(6);
        bar.setEnabled(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                px(ctx, sliderWidth(ctx)), px(ctx, sliderHeight(ctx)));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = px(ctx, 8);
        panel.addView(bar, lp);
        LinearLayout.LayoutParams panelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelLp.setMarginStart(px(ctx, 16));
        row.addView(panel, panelLp);
        return row;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        sInstance = this;
        HandlerThread thread = new HandlerThread("lumo-slider");
        thread.start();
        mWorker = new Handler(thread.getLooper());
        // Listen for live setting/theme changes from the main launcher process.
        mSyncReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!ACTION_SYNC.equals(intent.getAction())) return;
                applySnapshot(intent.getBundleExtra(EXTRA_PREFS),
                        intent.getIntArrayExtra(EXTRA_COLORS));
                if (intent.getBooleanExtra(EXTRA_RESTYLE, false)) removeWindow();
                sync();
            }
        };
        android.content.IntentFilter filter = new android.content.IntentFilter(ACTION_SYNC);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(mSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mSyncReceiver, filter);
        }
        // Lumo does not need any screen events, so ask for none. Less work and more private.
        android.accessibilityservice.AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes = 0;
            setServiceInfo(info);
        }
        sync();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used. Lumo does not read the screen.
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // Rotation or a theme change: rebuild so the pill is on screen and in the right colours.
        removeWindow();
        sync();
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (mSyncReceiver != null) {
            try {
                unregisterReceiver(mSyncReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            mSyncReceiver = null;
        }
        sInstance = null;
        removeWindow();
        setDim(false);
        if (mWorker != null) mWorker.getLooper().quitSafely();
        return super.onUnbind(intent);
    }

    private void sync() {
        if (isEnabled(this)) {
            if (mRoot == null) createWindow();
        } else {
            removeWindow();
        }
    }

    /** Runs on the worker; a newer value replaces one that has not been written yet. */
    private void write(int what, Runnable r) {
        if (mWorker == null) return;
        mWorker.removeMessages(what);
        Message m = Message.obtain(mWorker, r);
        m.what = what;
        mWorker.sendMessage(m);
    }

    private void safeUpdateLayout() {
        if (mWm == null || mRoot == null || !mRoot.isAttachedToWindow()) return;
        try {
            mWm.updateViewLayout(mRoot, mParams);
        } catch (IllegalArgumentException ignored) {
            // Window was detached while updating (e.g. rotation or service stop).
        }
    }

    private void stopSnap() {
        if (mSnap != null) mSnap.cancel();
    }

    /** A see-through black layer that takes the screen below its lowest brightness. */
    private void setDim(boolean on) {
        if (on == (mDim != null)) return;
        if (!on) {
            if (mWm != null) {
                try {
                    mWm.removeView(mDim);
                } catch (Exception ignored) {
                }
            }
            mDim = null;
            return;
        }
        if (mWm == null) mWm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (mWm == null) return;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        View dim = new View(this);
        dim.setBackgroundColor(0x80000000);
        try {
            mWm.addView(dim, p);
            mDim = dim;
        } catch (Exception ignored) {
            // Overlay rejected (e.g. service unbinding).
        }
    }

    private void removeWindow() {
        stopSnap();
        if (mRoot != null) {
            try {
                mWm.removeView(mRoot);
            } catch (Exception ignored) {
            }
            mRoot = null;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private DisplayMetrics realMetrics() {
        DisplayMetrics dm = new DisplayMetrics();
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.graphics.Rect bounds = mWm.getCurrentWindowMetrics().getBounds();
            dm.widthPixels = bounds.width();
            dm.heightPixels = bounds.height();
        } else {
            mWm.getDefaultDisplay().getRealMetrics(dm);
        }
        return dm;
    }

    private void createWindow() {
        mWm = (WindowManager) getSystemService(WINDOW_SERVICE);
        mTouchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        mParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT);
        mParams.gravity = Gravity.TOP | Gravity.START;

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        DisplayMetrics dm = realMetrics();
        boolean right = prefs.getBoolean(KEY_RIGHT, true);
        mParams.x = right ? dm.widthPixels - bubbleW(this) - dp(2) : dp(2);
        mParams.y = Math.max(dp(24),
                Math.min(prefs.getInt(KEY_Y, dm.heightPixels / 3), dm.heightPixels - bubbleH(this) - dp(48)));

        mRoot = new FrameLayout(this);
        mRoot.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_OUTSIDE && mExpanded) collapse();
            return false;
        });
        showBubble();
        mWm.addView(mRoot, mParams);
    }

    // ----- collapsed pill -----

    private void showBubble() {
        LumoColors c = LumoTheme.get(this);
        mExpanded = false;
        mRoot.removeAllViews();
        String style = pref(this, "pref_float_style", "handle");
        View pill = new PillView(this, style,
                colour(this, "pref_float_color_pill", themeCol(c, 0)),
                colour(this, "pref_float_color_icon", themeCol(c, 1)), subtleEdge(themeCol(c, 2)));
        pill.setAlpha(0f);
        pill.setContentDescription("Floating menu");
        pill.setOnTouchListener(mDrag);
        mBubble = pill;
        mRoot.addView(pill, new FrameLayout.LayoutParams(bubbleW(this), bubbleH(this)));
        pill.animate().alpha(idleAlpha(this)).setDuration(LumoMotion.duration(this, 160)).withLayer().start();
        if (mRoot.isAttachedToWindow()) {
            mParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
            mParams.width = WindowManager.LayoutParams.WRAP_CONTENT;
            mParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
            safeUpdateLayout();
        }
    }

    /** The collapsed button: a slim edge handle, a pill with dots, or a round button. */
    private static final class PillView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final String style;
        private final int fill, mark, edge;

        PillView(Context ctx, String style, int fill, int mark, int edge) {
            super(ctx);
            this.style = style;
            this.fill = fill;
            this.mark = mark;
            this.edge = edge;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            float cx = w / 2;
            float cy = h / 2;
            // The handle is drawn narrower than its touch area so it stays easy to grab.
            float half = "handle".equals(style) ? w * 0.28f : w / 2 - d;
            rect.set(cx - half, d, cx + half, h - d);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            canvas.drawRoundRect(rect, half, half, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(d);
            paint.setColor(edge);
            canvas.drawRoundRect(rect, half, half, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(mark);
            if ("handle".equals(style)) {
                float bar = Math.max(2 * d, half * 0.35f);
                rect.set(cx - bar, h * 0.28f, cx + bar, h * 0.72f);
                canvas.drawRoundRect(rect, bar, bar, paint);
            } else if ("circle".equals(style)) {
                float gap = w * 0.13f, r = w * 0.075f;
                for (int x = -1; x <= 1; x += 2) {
                    for (int y = -1; y <= 1; y += 2) {
                        canvas.drawCircle(cx + x * gap, cy + y * gap, r, paint);
                    }
                }
            } else {
                for (int k = -1; k <= 1; k++) {
                    canvas.drawCircle(cx, cy + k * h * 0.18f, w * 0.09f, paint);
                }
            }
        }
    }

    private final View.OnTouchListener mDrag = new View.OnTouchListener() {
        private float mDownX;
        private float mDownY;
        private int mStartX;
        private int mStartY;
        private boolean mMoved;

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    stopSnap();
                    mDownX = e.getRawX();
                    mDownY = e.getRawY();
                    mStartX = mParams.x;
                    mStartY = mParams.y;
                    mMoved = false;
                    v.setAlpha(1f);
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - mDownX;
                    float dy = e.getRawY() - mDownY;
                    if (!mMoved && Math.hypot(dx, dy) > mTouchSlop) mMoved = true;
                    if (mMoved) {
                        mParams.x = (int) (mStartX + dx);
                        mParams.y = (int) (mStartY + dy);
                        safeUpdateLayout();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setAlpha(idleAlpha(FloatingMenuService.this));
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    if (e.getActionMasked() == MotionEvent.ACTION_UP && !mMoved) {
                        expand();
                    } else {
                        snapToEdge();
                    }
                    return true;
                default:
                    return false;
            }
        }
    };

    private void snapToEdge() {
        DisplayMetrics dm = realMetrics();
        final boolean right = mParams.x + bubbleW(this) / 2 > dm.widthPixels / 2;
        final int targetX = right ? dm.widthPixels - bubbleW(this) - dp(2) : dp(2);
        final int targetY = Math.max(dp(24), Math.min(dm.heightPixels - bubbleH(this) - dp(48), mParams.y));
        final int fromX = mParams.x;
        final int fromY = mParams.y;
        stopSnap();
        ValueAnimator a = mSnap = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(180);
        a.addUpdateListener(anim -> {
            if (mRoot == null) return;
            float t = (float) anim.getAnimatedValue();
            mParams.x = Math.round(fromX + (targetX - fromX) * t);
            mParams.y = Math.round(fromY + (targetY - fromY) * t);
            safeUpdateLayout();
        });
        a.start();
        PreferenceManager.getDefaultSharedPreferences(this).edit()
                .putBoolean(KEY_RIGHT, right).putInt(KEY_Y, targetY).apply();
    }

    // ----- expanded panel -----

    private boolean option(String key, boolean def) {
        Object v = sPrefs.get(key);
        if (v instanceof Boolean) return (Boolean) v;
        return PreferenceManager.getDefaultSharedPreferences(this).getBoolean(key, def);
    }

    private void expand() {
        final LumoColors c = LumoTheme.get(this);
        mExpanded = true;
        stopSnap();
        final int bubbleCenterY = mParams.y + bubbleH(this) / 2;
        mRoot.removeAllViews();

        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colour(this, "pref_float_color_panel", themeCol(c, 0)));
        bg.setCornerRadius(dp(32));
        bg.setStroke(dp(1), subtleEdge(themeCol(c, 2)));
        panel.setBackground(bg);

        // Only the buttons the user kept (Settings > Floating menu).
        java.util.List<View> buttons = new java.util.ArrayList<>();
        if (option("pref_float_back", true)) {
            buttons.add(button(c, R.drawable.fm_back, "Back", () -> global(GLOBAL_ACTION_BACK)));
        }
        if (option("pref_float_home", true)) {
            buttons.add(button(c, R.drawable.fm_home, "Home", () -> global(GLOBAL_ACTION_HOME)));
        }
        if (option("pref_float_recents", true)) {
            buttons.add(button(c, R.drawable.fm_recents, "Recents", () -> global(GLOBAL_ACTION_RECENTS)));
        }
        // Stays listed while dimming, so it can always be switched off.
        if (mDim != null || option("pref_float_dim", false)) {
            buttons.add(button(c, R.drawable.fm_dim, "Extra dim", () -> {
                setDim(mDim == null);
                collapse();
            }));
        }
        if (option("pref_float_torch", false)) {
            buttons.add(button(c, R.drawable.fm_flashlight, "Flashlight", this::toggleTorch));
        }
        if (option("pref_float_notifications", false)) {
            buttons.add(button(c, R.drawable.fm_notifications, "Notifications",
                    () -> global(GLOBAL_ACTION_NOTIFICATIONS)));
        }
        if (option("pref_float_quick", false)) {
            buttons.add(button(c, R.drawable.fm_tune, "Quick settings",
                    () -> global(GLOBAL_ACTION_QUICK_SETTINGS)));
        }
        LinearLayout row = null;
        for (int i = 0; i < buttons.size(); i++) {
            if (i % 3 == 0) {
                row = row();
                row.setGravity(Gravity.CENTER_HORIZONTAL);
                panel.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            row.addView(buttons.get(i));
        }

        boolean showVolume = option("pref_float_volume", true);
        boolean showBrightness = option("pref_float_brightness", true);
        if (showVolume) {
            // setStreamVolume with no flags changes the sound without the slow system volume panel.
            final AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            // The bar is finer than the volume steps, so the fill follows the finger.
            final int now = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            SeekBar volume = slider(c, panel, R.drawable.fm_volume_up, "Volume",
                    am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * STEP, now * STEP);
            volume.setKeyProgressIncrement(STEP);
            volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                private int mLevel = now;
                @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    final int level = Math.round(p / (float) STEP);
                    if (!fromUser || level == mLevel) return;
                    mLevel = level;
                    write(MSG_VOLUME, () -> am.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0));
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        if (showBrightness || (buttons.isEmpty() && !showVolume)) {
            SeekBar bright = slider(c, panel, R.drawable.fm_brightness, "Brightness", 245,
                    Math.max(0, currentBrightness() - 10));
            bright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    if (fromUser) setBrightness(p + 10);
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }

        mRoot.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        DisplayMetrics dm = realMetrics();
        panel.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int panelW = panel.getMeasuredWidth();
        int panelH = panel.getMeasuredHeight();
        boolean right = mParams.x + bubbleW(this) / 2 > dm.widthPixels / 2;
        mParams.x = right ? dm.widthPixels - panelW - dp(8) : dp(8);
        mParams.y = Math.max(dp(24), Math.min(mParams.y, dm.heightPixels - panelH - dp(48)));
        safeUpdateLayout();

        final boolean growRight = right;
        panel.setAlpha(0f);
        panel.setScaleX(0.8f);
        panel.setScaleY(0.8f);
        panel.post(() -> {
            if (!mExpanded || mRoot == null) return;
            panel.setPivotX(growRight ? panel.getWidth() : 0);
            panel.setPivotY(Math.max(0, Math.min(panel.getHeight(), bubbleCenterY - mParams.y)));
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(LumoMotion.duration(this, 160))
                    .setInterpolator(LumoMotion.emphasizedDecelerate())
                    .withLayer().start();
        });
    }

    private SeekBar slider(LumoColors c, LinearLayout panel, int iconRes, String label, int max, int value) {
        PixelSlider bar = new PixelSlider(this, getDrawable(iconRes).mutate(),
                colour(this, "pref_float_color_button", themeCol(c, 3)),
                colour(this, "pref_float_color_slider", themeCol(c, 1)),
                colour(this, "pref_float_color_button_icon", themeCol(c, 4)));
        bar.setContentDescription(label);
        bar.setMax(max);
        bar.setProgress(value);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                dp(sliderWidth(this)), dp(sliderHeight(this)));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(8);
        panel.addView(bar, lp);
        return bar;
    }

    /** A thick Pixel-style slider with its icon inside. Still a SeekBar, so TalkBack works. */
    private static final class PixelSlider extends SeekBar {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final android.graphics.drawable.Drawable icon;
        private final int track, fill;

        PixelSlider(Context ctx, android.graphics.drawable.Drawable icon, int track, int fill,
                int iconColour) {
            super(ctx);
            this.icon = icon;
            this.track = track;
            this.fill = fill;
                        // Black or white if the chosen icon colour would vanish on the fill.
            icon.setTint(LumoColors.contrastRatio(iconColour, fill) >= 2.5
                    ? iconColour : LumoColors.readableOn(fill));
            setPadding(0, 0, 0, 0);
            setThumb(null);
            setSplitTrack(false);
        }

        @Override
        protected synchronized void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = h / 2;
            paint.setColor(track);
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, paint);
            // The fill never gets narrower than a circle, so the icon always sits on it.
            float end = h + (w - h) * (getMax() > 0 ? getProgress() / (float) getMax() : 0);
            paint.setColor(fill);
            rect.set(0, 0, end, h);
            canvas.drawRoundRect(rect, r, r, paint);
            int size = Math.round(h * 0.5f);
            int left = Math.round((h - size) / 2);
            icon.setBounds(left, left, left + size, left + size);
            icon.draw(canvas);
        }
    }

    private void collapse() {
        if (!mExpanded || mRoot == null || mRoot.getChildCount() == 0) {
            collapseNow();
            return;
        }
        mExpanded = false;
        mRoot.getChildAt(0).animate().alpha(0f).scaleX(0.85f).scaleY(0.85f)
                .setDuration(LumoMotion.duration(this, 140))
                .withLayer()
                .withEndAction(this::collapseNow)
                .start();
    }

    private void collapseNow() {
        if (mRoot == null) return;
        showBubble();
        DisplayMetrics dm = realMetrics();
        boolean right = PreferenceManager.getDefaultSharedPreferences(this).getBoolean(KEY_RIGHT, true);
        mParams.x = right ? dm.widthPixels - bubbleW(this) - dp(2) : dp(2);
        int y = PreferenceManager.getDefaultSharedPreferences(this).getInt(KEY_Y, mParams.y);
        mParams.y = Math.max(dp(24), Math.min(y, dm.heightPixels - bubbleH(this) - dp(48)));
        safeUpdateLayout();
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private View button(LumoColors c, int iconRes, String description, final Runnable action) {
        ImageView b = new ImageView(this);
        b.setImageResource(iconRes);
        b.setContentDescription(description);
        b.setColorFilter(colour(this, "pref_float_color_button_icon", themeCol(c, 4)),
                PorterDuff.Mode.SRC_IN);
        int pad = dp(buttonSize(this) * 2 / 7);
        b.setPadding(pad, pad, pad, pad);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(20));
        shape.setColor(colour(this, "pref_float_color_button", themeCol(c, 3)));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x33808080), shape, null));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                dp(buttonSize(this)), dp(buttonSize(this)));
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    // ----- actions -----

    private void global(int action) {
        performGlobalAction(action);
        collapse();
    }

    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (flash != null && flash) {
                    boolean on = !option(com.hamza.lumo.widgets.LumoToggleReceiver.KEY_TORCH, false);
                    cm.setTorchMode(id, on);
                    PreferenceManager.getDefaultSharedPreferences(this).edit()
                            .putBoolean(com.hamza.lumo.widgets.LumoToggleReceiver.KEY_TORCH, on).apply();
                    return;
                }
            }
            Toast.makeText(this, "No flashlight found", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Flashlight is not available", Toast.LENGTH_SHORT).show();
        }
    }

    private int currentBrightness() {
        return Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
    }

    private void setBrightness(int value) {
        if (!Settings.System.canWrite(this)) {
            // collapse() clears mExpanded, so one drag asks only once.
            if (mExpanded) {
                Toast.makeText(this, "Allow Lumo to change system settings to use brightness",
                        Toast.LENGTH_LONG).show();
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:" + getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (android.content.ActivityNotFoundException ignored) {
                }
                collapse();
            }
            return;
        }
        final int level = Math.max(10, Math.min(255, value));
        // Our own window changes the screen at once; the saved setting follows.
        mParams.screenBrightness = level / 255f;
        safeUpdateLayout();
        write(MSG_BRIGHTNESS, () -> {
            try {
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, level);
            } catch (SecurityException ignored) {
                // Permission was revoked while dragging.
            }
        });
    }
}
