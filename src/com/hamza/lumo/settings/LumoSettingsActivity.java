package com.hamza.lumo.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.content.Context;
import android.view.Window;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.android.launcher3.R;
import com.android.launcher3.Utilities;
import com.android.launcher3.graphics.IconShapeOverride;
import com.google.android.apps.nexuslauncher.CustomAppFilter;
import com.google.android.apps.nexuslauncher.CustomIconUtils;
import com.google.android.apps.nexuslauncher.PixelBridge;
import com.google.android.apps.nexuslauncher.SettingsActivity;
import com.hamza.lumo.floating.FloatingMenuService;
import com.hamza.lumo.motion.LumoMotion;
import com.hamza.lumo.theme.LumoColorPickerDialog;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pixel-style Material You settings screen for Lumo.
 */
public class LumoSettingsActivity extends Activity {

    public static final String KEY_ANIMATION_SCALE = "pref_animation_scale";

    private static final int REQ_READ_WALLPAPER = 4001;
    private static final int REQ_CALENDAR = 4210;
    static final int REQ_BACKUP = 4101;
    static final int REQ_RESTORE = 4102;
    static final String PAGE_MAIN = "main";
    private static final String PAGE_THEME = "theme";
    private static final String PAGE_HOME = "home";
    private static final String PAGE_DRAWER = "drawer";
    private static final String PAGE_DOCK = "dock";
    private static final String PAGE_HIDDEN = "hidden";
    private static final String PAGE_FLOAT = "floating";
    private static final String PAGE_WEATHER = "weather";
    private static final String PAGE_WIDGETS = "widgets";
    private static final String PAGE_ANIMATIONS = "animations";
    private static final String PAGE_ABOUT = "about";

    private static final String[] SHAPE_LABELS = {"Circle", "Squircle", "Rounded square", "Teardrop"};
    private static final String[] SHAPE_VALUES = {
            "M50 0A50 50,0,1,1,50 100A50 50,0,1,1,50 0",
            "M50,0 C10,0 0,10 0,50 0,90 10,100 50,100 90,100 100,90 100,50 100,10 90,0 50,0 Z",
            "M50,0L70,0 A30,30,0,0 1 100,30 L100,70 A30,30,0,0 1 70,100 L30,100 A30,30,0,0 1 0,70 L 0,30 A30,30,0,0 1 30,0z",
            "M50,0A50,50,0,0 1 100,50 L100,85 A15,15,0,0 1 85,100 L50,100 A50,50,0,0 1 50,0z"
    };

    private static final String[] ANIM_LABELS = {"Off", "Slow", "Normal", "Fast"};
    private static final String[] ANIM_VALUES = {"0", "1.5", "1.0", "0.5"};

    private String mCurrentPage = PAGE_MAIN;
    private int mTopInset = -1;
    private int mBottomInset = -1;
    private int mLeftInset = -1;
    private int mRightInset = -1;
    private FrameLayout mRoot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            mCurrentPage = savedInstanceState.getString("page", PAGE_MAIN);
        } else if (getIntent() != null && getIntent().getStringExtra("page") != null) {
            mCurrentPage = getIntent().getStringExtra("page");
        }
        // Opened from the long-press menu, it already grows out of the tapped row.
        if (getIntent() == null || !getIntent().getBooleanExtra("revealed", false)) {
            overridePendingTransition(R.anim.lumo_open_enter, R.anim.lumo_hold);
        }
        setupEdgeToEdge();
        getWindow().setBackgroundDrawable(
                new android.graphics.drawable.ColorDrawable(LumoTheme.get(this).surface));
        mRoot = new FrameLayout(this);
        mRoot.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bottom = insets.getSystemWindowInsetBottom();
            int left = insets.getSystemWindowInsetLeft();
            int right = insets.getSystemWindowInsetRight();
            boolean changed = top != mTopInset || bottom != mBottomInset
                    || left != mLeftInset || right != mRightInset;
            mTopInset = top;
            mBottomInset = bottom;
            mLeftInset = left;
            mRightInset = right;
            v.setPadding(left, 0, right, 0);
            if (changed) render();
            return insets.consumeSystemWindowInsets();
        });
        setContentView(mRoot);
        render();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        final Context app = getApplicationContext();
        if (requestCode == REQ_BACKUP) {
            try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                LumoBackup.export(app, out);
                Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Could not save the file", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_RESTORE) {
            IconShapeOverride.applyAndRestart(this, () -> {
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    LumoBackup.restore(app, in);
                } catch (Exception ignored) {
                    // Not a Lumo file. Nothing is changed and Lumo just restarts.
                }
            }, PAGE_MAIN);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mRoot != null && PAGE_FLOAT.equals(mCurrentPage)) {
            render();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("page", mCurrentPage);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CALENDAR) {
            com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
            render();
        }
        if (requestCode == REQ_READ_WALLPAPER) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            prefs.edit().putBoolean(LumoTheme.KEY_FULL_WALLPAPER, granted).apply();
            if (!granted) {
                Toast.makeText(this, "Permission denied; using WallpaperColorInfo", Toast.LENGTH_SHORT).show();
            }
            refreshThemeAndRender();
        }
    }

    @Override
    public void onBackPressed() {
        if (!PAGE_MAIN.equals(mCurrentPage)) {
            navigate(parentOf(mCurrentPage));
        } else {
            super.onBackPressed();
        }
    }

    private static String parentOf(String page) {
        if (PAGE_HIDDEN.equals(page)) return PAGE_DRAWER;
        if (PAGE_WEATHER.equals(page)) return PAGE_HOME;
        return PAGE_MAIN;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.lumo_hold, R.anim.lumo_close_exit);
    }

    private void setupEdgeToEdge() {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        updateSystemBars(LumoTheme.get(this));
    }

    private void updateSystemBars(LumoColors c) {
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (!c.dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    /** Scroll position of each page, so toggles and Back don't jump to the top. */
    private final Map<String, Integer> mScroll = new HashMap<>();
    private ScrollView mScrollView;
    private String mScrollPage;

    /** Shared-axis slide: deeper pages come from the end side, Back from the start side. */
    private void navigate(final String page) {
        if (page.equals(mCurrentPage)) return;
        boolean back = page.equals(parentOf(mCurrentPage));
        if (!back) mScroll.remove(page);
        final View old = mRoot.getChildAt(0);
        rememberScroll();
        mCurrentPage = page;
        long ms = LumoMotion.duration(this, 300);
        if (old == null || ms == 0) {
            render();
            return;
        }
        // Drop a page still sliding out from a quick second tap.
        while (mRoot.getChildCount() > 1) mRoot.removeViewAt(1);
        mRoot.removeView(old);
        render();
        final View next = mRoot.getChildAt(0);
        mRoot.addView(old, 0);
        float shift = dp(48) * (back ? -1 : 1);
        if (mRoot.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) shift = -shift;
        old.animate().alpha(0f).translationX(-shift).setDuration(ms / 3)
                .withEndAction(() -> mRoot.post(() -> mRoot.removeView(old))).start();
        next.setAlpha(0f);
        next.setTranslationX(shift);
        next.animate().alpha(1f).translationX(0f).setStartDelay(ms / 6).setDuration(ms)
                .setInterpolator(LumoMotion.emphasizedDecelerate()).start();
    }

    private void rememberScroll() {
        if (mScrollView != null) mScroll.put(mScrollPage, mScrollView.getScrollY());
    }

    private void refreshThemeAndRender() {
        LumoTheme.refresh(this);
        com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
        updateSystemBars(LumoTheme.get(this));
        render();
    }

    void render() {
        final LumoColors c = LumoTheme.get(this);
        updateSystemBars(c);
        rememberScroll();
        mRoot.removeAllViews();
        mRoot.setBackgroundColor(c.surface);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        mRoot.addView(container, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Compact top bar (shows back arrow on subpages and title when scrolled)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(c.surface);
        topBar.setPadding(dp(12), mTopInset + dp(8), dp(16), dp(8));
        container.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (!PAGE_MAIN.equals(mCurrentPage)) {
            ImageView back = new ImageView(this);
            back.setImageResource(R.drawable.ic_ms_arrow_back);
            back.setColorFilter(c.onSurface, PorterDuff.Mode.SRC_IN);
            int p = dp(10);
            back.setPadding(p, p, p, p);
            back.setOnClickListener(v -> navigate(parentOf(mCurrentPage)));
            topBar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        } else {
            View spacer = new View(this);
            topBar.addView(spacer, new LinearLayout.LayoutParams(dp(8), dp(44)));
        }

        final String pageTitle = titleForPage(mCurrentPage);
        final TextView smallTitle = new TextView(this);
        smallTitle.setText(pageTitle);
        smallTitle.setTextColor(c.onSurface);
        smallTitle.setTextSize(20);
        smallTitle.setAlpha(0f);
        smallTitle.setPadding(dp(4), 0, 0, 0);
        topBar.addView(smallTitle);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        container.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), mBottomInset + dp(24));
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView bigTitle = new TextView(this);
        bigTitle.setText(pageTitle);
        bigTitle.setTextColor(c.onSurface);
        bigTitle.setTextSize(34);
        bigTitle.setPadding(dp(8), dp(8), dp(8), dp(20));
        content.addView(bigTitle);

        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> {
            float t = Math.max(0f, Math.min(1f, sy / (float) dp(56)));
            smallTitle.setAlpha(t);
            bigTitle.setAlpha(1f - t);
        });

        populatePage(content, c);
        LumoSettingsViews.groupRows(content, c);

        mScrollView = scroll;
        mScrollPage = mCurrentPage;
        final Integer y = mScroll.get(mCurrentPage);
        if (y != null && y > 0) scroll.post(() -> scroll.scrollTo(0, y));
    }

    private String titleForPage(String page) {
        switch (page) {
            case PAGE_THEME: return "Colours and icons";
            case PAGE_HOME: return "Home screen";
            case PAGE_DRAWER: return "App list";
            case PAGE_DOCK: return "Search bar";
            case PAGE_HIDDEN: return "Hidden apps";
            case PAGE_FLOAT: return "Floating menu";
            case PAGE_WEATHER: return "Weather";
            case PAGE_WIDGETS: return "Widgets";
            case PAGE_ANIMATIONS: return "Animations";
            case PAGE_ABOUT: return "About and backup";
            default: return "Settings";
        }
    }

    private void populatePage(LinearLayout content, LumoColors c) {
        LumoSettingsViews.sIcons = PAGE_MAIN.equals(mCurrentPage);
        switch (mCurrentPage) {
            case PAGE_THEME:
                buildThemePage(content, c);
                break;
            case PAGE_HOME:
                buildHomePage(content, c);
                break;
            case PAGE_DRAWER:
                buildDrawerPage(content, c);
                break;
            case PAGE_DOCK:
                buildDockPage(content, c);
                break;
            case PAGE_HIDDEN:
                buildHiddenPage(content, c);
                break;
            case PAGE_FLOAT:
                FloatingPage.buildFloatingPage(this, content, c);
                break;
            case PAGE_WEATHER:
                WeatherPage.buildWeatherPage(this, content, c);
                break;
            case PAGE_WIDGETS:
                buildWidgetsPage(content, c);
                break;
            case PAGE_ANIMATIONS:
                buildAnimationsPage(content, c);
                break;
            case PAGE_ABOUT:
                AboutPage.buildAboutPage(this, content, c);
                break;
            default:
                buildMainPage(content, c);
                break;
        }
    }

    private void buildMainPage(LinearLayout content, LumoColors c) {
        content.addView(LumoSettingsViews.createSectionHeader(this, c, "How it looks"));
        addCategory(content, c, PAGE_THEME, R.drawable.ic_ms_palette, 0,
                "Colours and icons", "Dark mode, colours, icon shape");
        addCategory(content, c, PAGE_WIDGETS, R.drawable.hm_widgets, 1,
                "Widgets", "Colour, corners, see-through");
        addCategory(content, c, PAGE_ANIMATIONS, R.drawable.ic_ms_motion, 2,
                "Animations", "How fast things move");

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Your screens"));
        addCategory(content, c, PAGE_HOME, R.drawable.ic_ms_home, 0,
                "Home screen", "Grid, icon size, weather, gestures");
        addCategory(content, c, PAGE_DRAWER, R.drawable.ic_ms_apps, 1,
                "App list", "Folders, hidden apps, web search");
        addCategory(content, c, PAGE_DOCK, R.drawable.ic_ms_search, 2,
                "Search bar", "The bar under your dock apps");

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Extras"));
        addCategory(content, c, PAGE_FLOAT, R.drawable.fm_tune, 0,
                "Floating menu", "Volume and brightness from any app");
        addCategory(content, c, PAGE_ABOUT, R.drawable.ic_ms_info, 1,
                "About and backup", "Version, save or restore settings");
    }

    private void addCategory(LinearLayout content, LumoColors c, String target, int icon,
            int tone, String title, String summary) {
        View row = LumoSettingsViews.createRowBase(
                this, c, icon, tone, title, summary, false, false);
        row.setOnClickListener(v -> navigate(target));
        content.addView(row);
    }

    private void buildThemePage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

        View preview = LumoSettingsViews.createThemePreviewCard(this, c);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.bottomMargin = dp(16);
        content.addView(preview, prevLp);

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Colours"));

        // Style
        String curStyle = prefs.getString(LumoTheme.KEY_STYLE, "tonal_spot");
        String curStyleLabel = labelFor(LumoTheme.STYLE_VALUES, LumoTheme.STYLE_LABELS, curStyle, "Tonal Spot");
        View styleRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_brush, 0, "Theme style", curStyleLabel, true, false);
        styleRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Theme style", LumoTheme.STYLE_LABELS, LumoTheme.STYLE_VALUES, curStyle,
                (val, lbl) -> {
                    prefs.edit().putString(LumoTheme.KEY_STYLE, val).apply();
                    refreshThemeAndRender();
                }));
        content.addView(styleRow);

        // Colour source
        String curSource = prefs.getString(LumoTheme.KEY_SOURCE, "wallpaper");
        String[] srcValues = {"wallpaper", "preset", "custom"};
        String[] srcLabels = {"Wallpaper", "Preset colours", "Custom colour"};
        View srcRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_colorize, 1, "Colour source",
                labelFor(srcValues, srcLabels, curSource, "Wallpaper"), false, false);
        srcRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Colour source", srcLabels, srcValues, curSource,
                (val, lbl) -> {
                    if ("custom".equals(val)) {
                        LumoColorPickerDialog.show(this, c.seed, argb -> {
                            prefs.edit()
                                    .putString(LumoTheme.KEY_SOURCE, "custom")
                                    .putInt(LumoTheme.KEY_SEED, argb)
                                    .apply();
                            refreshThemeAndRender();
                        });
                    } else {
                        prefs.edit().putString(LumoTheme.KEY_SOURCE, val).apply();
                        if ("preset".equals(val) && !prefs.contains(LumoTheme.KEY_SEED)) {
                            prefs.edit().putInt(LumoTheme.KEY_SEED, LumoTheme.PRESET_SEEDS[0]).apply();
                        }
                        refreshThemeAndRender();
                    }
                }));
        content.addView(srcRow);

        // Preset swatches + Custom button row
        LinearLayout swatchCard = new LinearLayout(this);
        swatchCard.setOrientation(LinearLayout.VERTICAL);
        swatchCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        swatchCard.setBackground(LumoSettingsViews.cardBackground(this, c.surfaceContainer, false, false));
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.bottomMargin = dp(6);
        swatchCard.setLayoutParams(scLp);

        TextView swTitle = new TextView(this);
        swTitle.setText("Presets & custom");
        swTitle.setTextColor(c.onSurface);
        swTitle.setTextSize(15);
        swTitle.setPadding(0, 0, 0, dp(10));
        swatchCard.addView(swTitle);

        LinearLayout swatches = null;
        int swSize = dp(32);
        for (int i = 0; i < LumoTheme.PRESET_SEEDS.length; i++) {
            final int seed = LumoTheme.PRESET_SEEDS[i];
            if (i % 6 == 0) { // six per row so they fit a narrow phone
                swatches = new LinearLayout(this);
                swatches.setPadding(0, 0, 0, dp(10));
                swatchCard.addView(swatches);
            }
            View dot = new View(this);
            dot.setContentDescription(LumoTheme.PRESET_NAMES[i]);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(seed);
            if ("preset".equals(curSource) && c.seed == seed) {
                gd.setStroke(dp(3), c.onSurface);
            }
            dot.setBackground(gd);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(swSize, swSize);
            dlp.setMarginEnd(dp(10));
            dot.setOnClickListener(v -> {
                prefs.edit()
                        .putString(LumoTheme.KEY_SOURCE, "preset")
                        .putInt(LumoTheme.KEY_SEED, seed)
                        .apply();
                refreshThemeAndRender();
            });
            swatches.addView(dot, dlp);
        }

        TextView customBtn = new TextView(this);
        customBtn.setText("Pick");
        customBtn.setTextColor(c.onPrimaryContainer);
        customBtn.setTextSize(12);
        customBtn.setGravity(Gravity.CENTER);
        customBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable cbBg = new GradientDrawable();
        cbBg.setColor(c.primaryContainer);
        cbBg.setCornerRadius(dp(16));
        customBtn.setBackground(cbBg);
        customBtn.setOnClickListener(v -> LumoColorPickerDialog.show(this, c.seed, argb -> {
            prefs.edit()
                    .putString(LumoTheme.KEY_SOURCE, "custom")
                    .putInt(LumoTheme.KEY_SEED, argb)
                    .apply();
            refreshThemeAndRender();
        }));
        swatchCard.addView(customBtn);
        content.addView(swatchCard);

        // Use full wallpaper colours
        boolean fullWp = prefs.getBoolean(LumoTheme.KEY_FULL_WALLPAPER, false);
        View fullWpRow = LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_wallpaper, 2, "Use full wallpaper colours",
                "Extract seed directly from wallpaper bitmap",
                fullWp, true, false, false,
                checked -> {
                    if (!checked) {
                        prefs.edit().putBoolean(LumoTheme.KEY_FULL_WALLPAPER, false).apply();
                        refreshThemeAndRender();
                    } else if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                            == PackageManager.PERMISSION_GRANTED) {
                        prefs.edit().putBoolean(LumoTheme.KEY_FULL_WALLPAPER, true).apply();
                        refreshThemeAndRender();
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("Photo access needed")
                                .setMessage("Lumo needs photo access to read your wallpaper bitmap and extract full Material You colours.")
                                .setNegativeButton(android.R.string.cancel, (d, w) -> render())
                                .setPositiveButton("Allow", (d, w) -> requestPermissions(
                                        new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},
                                        REQ_READ_WALLPAPER))
                                .show();
                    }
                });
        if (android.os.Build.VERSION.SDK_INT < 33) {
            content.addView(fullWpRow);
        }

        // Mode
        final String curMode = prefs.getString(LumoTheme.KEY_MODE, "system");
        final String[] modeValues = {"system", "light", "dark"};
        final String[] modeLabels = {"System", "Light", "Dark"};
        content.addView(LumoSettingsViews.createSegmentedRow(
                this, c, R.drawable.ic_ms_brightness, 0, "Theme mode",
                modeLabels, modeValues, curMode, false, false,
                (val, lbl) -> {
                    if (val.equals(curMode)) return;
                    prefs.edit().putString(LumoTheme.KEY_MODE, val).apply();
                    refreshThemeAndRender();
                }));

        // AMOLED black
        boolean curAmoled = prefs.getBoolean(LumoTheme.KEY_AMOLED, false);
        View amoledRow = LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_contrast, 1, "AMOLED black",
                c.dark ? "Pure black surfaces in dark mode" : "Available in dark mode",
                curAmoled, c.dark, false, false,
                checked -> {
                    prefs.edit().putBoolean(LumoTheme.KEY_AMOLED, checked).apply();
                    refreshThemeAndRender();
                });
        content.addView(amoledRow);

        addCustomColours(content, c, prefs);

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Icons"));

        // Icon shape
        String curShape = Utilities.getDevicePrefs(this).getString(IconShapeOverride.KEY_PREFERENCE, SHAPE_VALUES[0]);
        if (TextUtils.isEmpty(curShape)) curShape = SHAPE_VALUES[0];
        String curShapeLabel = labelFor(SHAPE_VALUES, SHAPE_LABELS, curShape, "Circle");
        LinearLayout shapeRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_shapes, 2, "Icon shape", curShapeLabel,
                false, false);
        int shapeIdx = indexOf(SHAPE_VALUES, curShape);
        if (shapeIdx < 0) shapeIdx = 0;
        View shapePreview = LumoSettingsViews.createShapePreview(this, c.primary, shapeIdx);
        shapeRow.addView(shapePreview, new LinearLayout.LayoutParams(dp(28), dp(28)));
        final String finalShape = curShape;
        shapeRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Icon shape", SHAPE_LABELS, SHAPE_VALUES, finalShape,
                (val, lbl) -> {
                    if (val.equals(finalShape)) return;
                    // Clears the icon cache and restarts Lumo so every icon is redrawn.
                    IconShapeOverride.applyAndRestart(this, () ->
                            Utilities.getDevicePrefs(getApplicationContext()).edit()
                                    .putString(IconShapeOverride.KEY_PREFERENCE, val).commit(),
                            PAGE_THEME);
                }));
        content.addView(shapeRow);

        // Background colour for older (non-adaptive) icons
        final String curBg = prefs.getString("pref_legacy_icon_bg", "white");
        final String[] bgValues = {"white", "theme"};
        final String[] bgLabels = {"White", "Theme colour"};
        View bgRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_contrast, 0, "Icon background",
                labelFor(bgValues, bgLabels, curBg, "White") + " behind older icons", false, true);
        bgRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Icon background", bgLabels, bgValues, curBg,
                (val, lbl) -> {
                    if (val.equals(curBg)) return;
                    IconShapeOverride.applyAndRestart(this, () ->
                            prefs.edit().putString("pref_legacy_icon_bg", val).commit(),
                            PAGE_THEME);
                }));
        content.addView(bgRow);
    }

    private void buildHomePage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = Utilities.getPrefs(this);

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "General"));
        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_widget, 0,
                getString(R.string.smartspace_preferences_in_settings),
                getString(R.string.smartspace_preferences_in_settings_desc),
                prefs.getBoolean(SettingsActivity.SMARTSPACE_PREF, true), true, true, false,
                checked -> prefs.edit().putBoolean(SettingsActivity.SMARTSPACE_PREF, checked).apply()));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_smartspace_preferences, 1,
                getString(R.string.auto_add_shortcuts_label),
                getString(R.string.auto_add_shortcuts_description),
                prefs.getBoolean("pref_add_icon_to_home", true), true, false, false,
                checked -> prefs.edit().putBoolean("pref_add_icon_to_home", checked).apply()));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_setting, 2,
                getString(R.string.allow_rotation_title),
                getString(R.string.allow_rotation_desc),
                Utilities.isAllowRotationPrefEnabled(this), true, false, false,
                checked -> prefs.edit().putBoolean(Utilities.ALLOW_ROTATION_PREFERENCE_KEY, checked).apply()));

        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Size and layout"));
        final String[] gridValues = {"", "4x4", "4x5", "5x4", "5x5", "5x6", "6x5", "6x6"};
        final String[] gridLabels = {"Default", "4 \u00D7 4", "4 \u00D7 5", "5 \u00D7 4", "5 \u00D7 5",
                "5 \u00D7 6", "6 \u00D7 5", "6 \u00D7 6"};
        final SharedPreferences gridPrefs =
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        final String curGrid = gridPrefs.getString(com.hamza.lumo.home.LumoGrid.KEY, "");
        View gridRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.hm_widgets, 1, "Home grid",
                com.hamza.lumo.home.LumoGrid.label(this) + " (columns \u00D7 rows)", false, false);
        gridRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Home grid (columns \u00D7 rows)", gridLabels, gridValues, curGrid,
                (val, lbl) -> {
                    if (val.equals(curGrid)) return;
                    // Lumo restarts. Icons that no longer fit in a smaller grid are removed.
                    IconShapeOverride.applyAndRestart(this, () ->
                            gridPrefs.edit().putString(com.hamza.lumo.home.LumoGrid.KEY, val).commit(),
                            PAGE_HOME);
                }));
        content.addView(gridRow);

        View weatherRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.w_sunny, 2, "Weather",
                com.hamza.lumo.weather.LumoWeather.hasCity(this)
                        ? com.hamza.lumo.weather.LumoWeather.cityName(this) : "Choose a city",
                false, false);
        weatherRow.setOnClickListener(v -> navigate(PAGE_WEATHER));
        content.addView(weatherRow);

        addRestartChoice(content, c, "Icon size", "pref_icon_scale",
                new String[]{"Default", "80%", "90%", "110%", "120%"},
                new String[]{"100", "80", "90", "110", "120"}, PAGE_HOME);
        addRestartChoice(content, c, "Label size", "pref_label_scale",
                new String[]{"Default", "80%", "90%", "110%", "120%"},
                new String[]{"100", "80", "90", "110", "120"}, PAGE_HOME);
        addRestartChoice(content, c, "Dock icons", "pref_dock_icons",
                new String[]{"Default", "4", "5", "6"}, new String[]{"", "4", "5", "6"}, PAGE_HOME);

        final SharedPreferences themePrefs =
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Labels, gestures and lock"));
        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_description, 0,
                "Show icon labels",
                "Show app names under icons on the home screen",
                !themePrefs.getBoolean("pref_hide_home_labels", false), true, false, false,
                checked -> {
                    themePrefs.edit().putBoolean("pref_hide_home_labels", !checked).commit();
                    // Makes the launcher rebuild its home screen when you go back to it.
                    LumoTheme.invalidate(this);
                }));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.fm_notifications, 1,
                "Swipe down for notifications",
                "Pull down on an empty part of the home screen to open the notification shade",
                themePrefs.getBoolean("pref_swipe_down", false), true, false, false,
                checked -> themePrefs.edit().putBoolean("pref_swipe_down", checked).apply()));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.hm_apps, 1,
                "Lock home screen",
                "Icons and widgets can't be moved or removed. App shortcuts still work",
                themePrefs.getBoolean("pref_lock_home", false), true, false, false,
                checked -> themePrefs.edit().putBoolean("pref_lock_home", checked).apply()));

        final String[] tapLabels = {"Off", "Search apps", "Open app drawer", "Open notifications",
                "Flashlight", "Open camera"};
        final String[] tapValues = {"off", "search", "drawer", "notifications",
                "flashlight", "camera"};
        final String curTap = themePrefs.getString("pref_double_tap", "off");
        View tapRow = LumoSettingsViews.createRowBase(this, c, 0, 0, "Double tap",
                labelFor(tapValues, tapLabels, curTap, "Off"), false, false);
        tapRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Double tap the home screen", tapLabels, tapValues, curTap,
                (val, lbl) -> {
                    themePrefs.edit().putString("pref_double_tap", val).apply();
                    render();
                }));
        content.addView(tapRow);

        View badging = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_info_no_shadow, 0,
                getString(R.string.icon_badging_title),
                "Manage notification dots in system settings", false, true);
        badging.setOnClickListener(v -> {
            try {
                startActivity(new Intent("android.settings.NOTIFICATION_SETTINGS"));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        content.addView(badging);
    }

    private void buildDrawerPage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = Utilities.getPrefs(this);

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_smartspace_preferences, 0,
                getString(R.string.title_app_suggestions),
                getString(R.string.summary_app_suggestions),
                prefs.getBoolean(SettingsActivity.SHOW_PREDICTIONS_PREF, true), true, true, false,
                checked -> prefs.edit().putBoolean(SettingsActivity.SHOW_PREDICTIONS_PREF, checked).apply()));

        HashMap<String, CharSequence> packs = CustomIconUtils.getPackProviders(this);
        List<String> packVals = new ArrayList<>();
        List<String> packLabels = new ArrayList<>();
        packVals.add("");
        packLabels.add("System default");
        for (Map.Entry<String, CharSequence> e : packs.entrySet()) {
            packVals.add(e.getKey());
            packLabels.add(String.valueOf(e.getValue()));
        }
        String curPack = CustomIconUtils.getCurrentPack(this);
        String[] pv = packVals.toArray(new String[0]);
        String[] pl = packLabels.toArray(new String[0]);

        View packRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_wallpaper, 1,
                getString(R.string.pref_icon_pack),
                labelFor(pv, pl, curPack, "System default"), false, true);
        View hiddenRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_apps, 2, "Hidden apps",
                "Choose apps to hide from the drawer and search", false, false);
        View foldersRow = LumoSettingsViews.createRowBase(this, c, 0, 0, "Folders",
                "Group apps at the top of the app list", false, false);
        foldersRow.setOnClickListener(v -> FolderDialogs.manageFolders(this));
        content.addView(foldersRow);
        hiddenRow.setOnClickListener(v -> navigate(PAGE_HIDDEN));
        content.addView(hiddenRow);

        final SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        final String curEngine = sp.getString(com.hamza.lumo.home.SearchEngines.KEY, "google");
        View engineRow = LumoSettingsViews.createRowBase(this, c, 0, 0, "Web search engine",
                labelFor(com.hamza.lumo.home.SearchEngines.VALUES, com.hamza.lumo.home.SearchEngines.NAMES,
                        curEngine, "Google"), false, false);
        engineRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Web search engine", com.hamza.lumo.home.SearchEngines.NAMES,
                com.hamza.lumo.home.SearchEngines.VALUES, curEngine,
                (val, lbl) -> {
                    sp.edit().putString(com.hamza.lumo.home.SearchEngines.KEY, val).apply();
                    render();
                }));
        content.addView(engineRow);

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, 0, 0, "Web search in app list",
                "Shows web suggestions above apps. Your text goes to Google, or to DuckDuckGo with other engines",
                sp.getBoolean(com.hamza.lumo.home.WebSuggestions.KEY, false), true, false, false,
                checked -> sp.edit().putBoolean(com.hamza.lumo.home.WebSuggestions.KEY, checked).apply()));

        final String curOpacity = sp.getString("pref_drawer_opacity", "95");
        final String[] opLabels = {"Default", "100%", "85%", "70%"};
        final String[] opValues = {"95", "100", "85", "70"};
        View opacityRow = LumoSettingsViews.createRowBase(this, c, 0, 0, "Drawer background",
                labelFor(opValues, opLabels, curOpacity, "Default"), false, false);
        opacityRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Drawer background opacity", opLabels, opValues, curOpacity,
                (val, lbl) -> {
                    sp.edit().putString("pref_drawer_opacity", val).commit();
                    LumoTheme.invalidate(this);
                    render();
                }));
        content.addView(opacityRow);

        addRestartChoice(content, c, "Drawer columns", "pref_drawer_cols",
                new String[]{"Default", "4", "5", "6"}, new String[]{"", "4", "5", "6"}, PAGE_DRAWER);
        final SharedPreferences drawerPrefs =
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, 0, 0, "Show app names",
                "Show the name under each icon in the drawer",
                !drawerPrefs.getBoolean("pref_hide_drawer_labels", false), true, false, false,
                checked -> {
                    drawerPrefs.edit().putBoolean("pref_hide_drawer_labels", !checked).commit();
                    LumoTheme.invalidate(this);
                }));

        packRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, getString(R.string.pref_icon_pack), pl, pv, curPack,
                (val, lbl) -> {
                    if (!CustomIconUtils.getCurrentPack(this).equals(val)) {
                        CustomIconUtils.setCurrentPack(this, val);
                        CustomIconUtils.applyIconPackAsync(this);
                        render();
                    }
                }));
        content.addView(packRow);
    }

    private void buildDockPage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_search, 2,
                "Show search pill",
                "Display search bar at the bottom of the home screen",
                prefs.getBoolean("pref_show_hotseat_qsb", true), true, false, false,
                checked -> {
                    prefs.edit().putBoolean("pref_show_hotseat_qsb", checked).commit();
                    LumoTheme.invalidate(this);
                }));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_palette, 2,
                "Show G icon",
                "Show Google emblem inside the home search pill",
                prefs.getBoolean("pref_show_qsb_g_icon", true), true, false, true,
                checked -> {
                    prefs.edit().putBoolean("pref_show_qsb_g_icon", checked).commit();
                    LumoTheme.invalidate(this);
                }));
    }

    private static class AppEntry {
        final ComponentName component;
        final CharSequence label;
        final Drawable icon;
        AppEntry(ComponentName component, CharSequence label, Drawable icon) {
            this.component = component;
            this.label = label;
            this.icon = icon;
        }
    }

    private void addCustomColours(LinearLayout content, LumoColors c, SharedPreferences prefs) {
        content.addView(LumoSettingsViews.createSectionHeader(this, c, "Your own colours"));
        String[] labels = {"Standard", "Medium", "High"};
        String[] values = {"0", "0.5", "1"};
        String contrast = prefs.getString(LumoTheme.KEY_CONTRAST, "0");
        View row = LumoSettingsViews.createRowBase(this, c, 0, 0, "Contrast",
                labelFor(values, labels, contrast, "Standard"), true, false);
        row.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Contrast", labels, values, contrast, (val, lbl) -> {
                    prefs.edit().putString(LumoTheme.KEY_CONTRAST, val).apply();
                    refreshThemeAndRender();
                }));
        content.addView(row);
        addColourRow(content, c, prefs, "Accent", LumoTheme.KEY_ACCENT, c.primary,
                this::refreshThemeAndRender);
        addColourRow(content, c, prefs, "Background", LumoTheme.KEY_BACKGROUND, c.surface,
                this::refreshThemeAndRender);
        addColourRow(content, c, prefs, "Text", LumoTheme.KEY_TEXT, c.onSurface,
                this::refreshThemeAndRender);
    }

    /** A colour the user can leave to the theme or pick. Stored as 0 / absent for the theme. */
    void addColourRow(LinearLayout content, LumoColors c, SharedPreferences prefs,
            String title, String key, int themeColour, Runnable changed) {
        int chosen = prefs.getInt(key, 0);
        View row = LumoSettingsViews.createRowBase(this, c, 0, 0, title,
                chosen == 0 ? "From theme" : String.format("#%06X", chosen & 0xFFFFFF), false, false);
        String[] labels = {"From theme", "Pick a colour"};
        String[] values = {"theme", "pick"};
        row.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, title, labels, values, chosen == 0 ? "theme" : "pick", (val, lbl) -> {
                    if ("theme".equals(val)) {
                        prefs.edit().remove(key).apply();
                        changed.run();
                    } else {
                        LumoColorPickerDialog.show(this, chosen != 0 ? chosen : themeColour, argb -> {
                            prefs.edit().putInt(key, argb | 0xFF000000).apply();
                            changed.run();
                        });
                    }
                }));
        content.addView(row);
    }

    /** A row whose choice changes the grid or icon cache, so Lumo restarts to apply it. */
    private void addRestartChoice(LinearLayout content, LumoColors c, String title, String key,
            String[] labels, String[] values, String page) {
        final SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        final String cur = p.getString(key, values[0]);
        View row = LumoSettingsViews.createRowBase(this, c, 0, 0, title,
                labelFor(values, labels, cur, labels[0]), false, false);
        row.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, title, labels, values, cur,
                (val, lbl) -> {
                    if (val.equals(cur)) return;
                    IconShapeOverride.applyAndRestart(this, () ->
                            p.edit().putString(key, val).commit(), page);
                }));
        content.addView(row);
    }

    private void buildWidgetsPage(LinearLayout content, LumoColors c) {
        final SharedPreferences p =
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        final String mode = p.getString("pref_widget_color_mode", "theme");
        content.addView(LumoSettingsViews.createSegmentedRow(
                this, c, 0, 0, "Widget colours",
                new String[]{"Match theme", "Default", "Custom"},
                new String[]{"theme", "default", "custom"}, mode, true, false,
                (val, lbl) -> {
                    if (val.equals(mode)) return;
                    p.edit().putString("pref_widget_color_mode", val).apply();
                    com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
                    render();
                }));

        if ("custom".equals(mode)) {
            final String[] names = LumoTheme.PRESET_NAMES;
            final String[] seeds = new String[LumoTheme.PRESET_SEEDS.length];
            for (int i = 0; i < seeds.length; i++) {
                seeds[i] = String.valueOf(LumoTheme.PRESET_SEEDS[i]);
            }
            final String cur = String.valueOf(p.getInt("pref_widget_seed", 0xFF1B6EF3));
            View colour = LumoSettingsViews.createRowBase(
                    this, c, 0, 0, "Widget colour", labelFor(seeds, names, cur, "Custom"), false, false);
            colour.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                    this, c, "Widget colour", names, seeds, cur,
                    (val, lbl) -> {
                        p.edit().putInt("pref_widget_seed", Integer.parseInt(val)).apply();
                        com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
                        render();
                    }));
            content.addView(colour);
        }

        final String[] cornerLabels = {"Round", "Soft", "Square"};
        final String[] cornerValues = {"round", "soft", "square"};
        final String corners = p.getString("pref_widget_corners", "round");
        View cornerRow = LumoSettingsViews.createRowBase(this, c, 0, 0, "Widget corners",
                labelFor(cornerValues, cornerLabels, corners, "Round"), false, false);
        cornerRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Widget corners", cornerLabels, cornerValues, corners, (val, lbl) -> {
                    p.edit().putString("pref_widget_corners", val).apply();
                    com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
                    render();
                }));
        content.addView(cornerRow);

        final String opacity = p.getString("pref_widget_opacity", "100");
        final String[] oLabels = {"100%", "80%", "60%", "40%"};
        final String[] oValues = {"100", "80", "60", "40"};
        View op = LumoSettingsViews.createRowBase(
                this, c, 0, 0, "Background opacity", labelFor(oValues, oLabels, opacity, "100%"),
                false, true);
        op.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Background opacity", oLabels, oValues, opacity,
                (val, lbl) -> {
                    p.edit().putString("pref_widget_opacity", val).apply();
                    com.hamza.lumo.widgets.LumoWidgets.updateAll(getApplicationContext());
                    render();
                }));
        content.addView(op);

        View music = LumoSettingsViews.createRowBase(
                this, c, 0, 0, "Music widget",
                com.hamza.lumo.widgets.LumoMediaListener.isGranted(this)
                        ? "Notification access is on"
                        : "Show the song title. Tap to allow notification access",
                false, true);
        music.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (android.content.ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, "Could not open notification access settings",
                        Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(music);

        boolean calendarOn = checkSelfPermission(android.Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
        View calendar = LumoSettingsViews.createRowBase(
                this, c, 0, 0, "Calendar in At a Glance",
                calendarOn ? "Your next event shows in the widget"
                        : "Tap to allow calendar access", false, true);
        calendar.setOnClickListener(v -> requestPermissions(
                new String[]{android.Manifest.permission.READ_CALENDAR}, REQ_CALENDAR));
        content.addView(calendar);

        TextView note = new TextView(this);
        note.setText("Match theme uses your launcher colours. Default uses the blue Pixel phones start with. "
                + "Custom picks a colour for widgets only. Add widgets from the home screen: "
                + "long-press an empty spot, then Widgets, then Lumo.");
        note.setTextColor(c.onSurfaceVariant);
        note.setTextSize(14);
        note.setPadding(dp(24), dp(20), dp(24), 0);
        content.addView(note);
    }

    private void buildHiddenPage(final LinearLayout content, final LumoColors c) {
        final TextView note = new TextView(this);
        note.setText("Turn an app on to hide it from the app drawer and from search.");
        note.setTextColor(c.onSurfaceVariant);
        note.setTextSize(14);
        note.setPadding(dp(8), 0, dp(8), dp(16));
        content.addView(note);

        final TextView loading = new TextView(this);
        loading.setText("Loading apps...");
        loading.setTextColor(c.onSurfaceVariant);
        loading.setTextSize(14);
        loading.setPadding(dp(8), dp(8), dp(8), dp(8));
        content.addView(loading);

        final PackageManager pm = getPackageManager();
        final String ownPackage = getPackageName();
        new Thread(() -> {
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
            Collections.sort(infos, new ResolveInfo.DisplayNameComparator(pm));
            final List<AppEntry> entries = new ArrayList<>();
            for (ResolveInfo ri : infos) {
                if (ri.activityInfo == null || ownPackage.equals(ri.activityInfo.packageName)) {
                    continue;
                }
                entries.add(new AppEntry(
                        new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name),
                        ri.loadLabel(pm), ri.loadIcon(pm)));
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || !PAGE_HIDDEN.equals(mCurrentPage)) return;
                content.removeView(loading);
                for (int i = 0; i < entries.size(); i++) {
                    final AppEntry e = entries.get(i);
                    content.addView(LumoSettingsViews.createAppSwitchRow(
                            LumoSettingsActivity.this, c, e.icon, e.label,
                            CustomAppFilter.isHidden(getApplicationContext(), e.component),
                            i == 0, i == entries.size() - 1,
                            checked -> CustomAppFilter.setHidden(
                                    getApplicationContext(), e.component, checked)));
                }
                LumoSettingsViews.groupRows(content, c);
            });
        }).start();
    }

    private void buildAnimationsPage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        float cur = prefs.getFloat(KEY_ANIMATION_SCALE, 1.0f);
        String curVal = "1.0";
        if (cur == 0f) curVal = "0";
        else if (cur >= 1.4f) curVal = "1.5";
        else if (cur <= 0.6f) curVal = "0.5";

        final String selectedVal = curVal;
        View row = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_speed, 0,
                "Animation speed",
                labelFor(ANIM_VALUES, ANIM_LABELS, selectedVal, "Normal"), true, true);
        row.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Animation speed", ANIM_LABELS, ANIM_VALUES, selectedVal,
                (val, lbl) -> {
                    prefs.edit().putFloat(KEY_ANIMATION_SCALE, Float.parseFloat(val)).apply();
                    render();
                }));
        content.addView(row);
    }

    private int dp(int dp) {
        return LumoSettingsViews.dp(this, dp);
    }

    private static int indexOf(String[] arr, String val) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equals(val)) return i;
        }
        return -1;
    }

    static String labelFor(String[] values, String[] labels, String val, String fallback) {
        int idx = indexOf(values, val);
        return idx >= 0 ? labels[idx] : fallback;
    }
}
