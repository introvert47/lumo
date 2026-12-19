package com.hamza.lumo.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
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
import com.google.android.apps.nexuslauncher.CustomIconUtils;
import com.google.android.apps.nexuslauncher.PixelBridge;
import com.google.android.apps.nexuslauncher.SettingsActivity;
import com.hamza.lumo.theme.LumoColorPickerDialog;
import com.hamza.lumo.theme.LumoColors;
import com.hamza.lumo.theme.LumoTheme;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pixel-style Material You settings screen for Lumo.
 */
public class LumoSettingsActivity extends Activity {

    public static final String KEY_ANIMATION_SCALE = "pref_animation_scale";

    private static final int REQ_READ_WALLPAPER = 4001;
    private static final String PAGE_MAIN = "main";
    private static final String PAGE_THEME = "theme";
    private static final String PAGE_HOME = "home";
    private static final String PAGE_DRAWER = "drawer";
    private static final String PAGE_DOCK = "dock";
    private static final String PAGE_GESTURES = "gestures";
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
    private int mTopInset = 0;
    private int mBottomInset = 0;
    private FrameLayout mRoot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            mCurrentPage = savedInstanceState.getString("page", PAGE_MAIN);
        }
        setupEdgeToEdge();
        mRoot = new FrameLayout(this);
        mRoot.setOnApplyWindowInsetsListener((v, insets) -> {
            mTopInset = insets.getSystemWindowInsetTop();
            mBottomInset = insets.getSystemWindowInsetBottom();
            render();
            return insets.consumeSystemWindowInsets();
        });
        setContentView(mRoot);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("page", mCurrentPage);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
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
            navigate(PAGE_MAIN);
        } else {
            super.onBackPressed();
        }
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

    private void navigate(String page) {
        mCurrentPage = page;
        render();
    }

    private void refreshThemeAndRender() {
        LumoTheme.refresh(this);
        updateSystemBars(LumoTheme.get(this));
        render();
    }

    private void render() {
        final LumoColors c = LumoTheme.get(this);
        updateSystemBars(c);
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
            back.setImageResource(android.R.drawable.ic_menu_revert);
            back.setColorFilter(c.onSurface, PorterDuff.Mode.SRC_IN);
            int p = dp(10);
            back.setPadding(p, p, p, p);
            back.setOnClickListener(v -> navigate(PAGE_MAIN));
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
    }

    private String titleForPage(String page) {
        switch (page) {
            case PAGE_THEME: return "Theme & style";
            case PAGE_HOME: return "Home screen";
            case PAGE_DRAWER: return "App drawer";
            case PAGE_DOCK: return "Dock & search";
            case PAGE_GESTURES: return "Gestures";
            case PAGE_ANIMATIONS: return "Animations";
            case PAGE_ABOUT: return "About";
            default: return "Settings";
        }
    }

    private void populatePage(LinearLayout content, LumoColors c) {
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
            case PAGE_GESTURES:
                buildGesturesPage(content, c);
                break;
            case PAGE_ANIMATIONS:
                buildAnimationsPage(content, c);
                break;
            case PAGE_ABOUT:
                buildAboutPage(content, c);
                break;
            default:
                buildMainPage(content, c);
                break;
        }
    }

    private void buildMainPage(LinearLayout content, LumoColors c) {
        String[][] cats = {
                {PAGE_THEME, "Theme & style", "Colours, presets, dark mode, icon shape"},
                {PAGE_HOME, "Home screen", "At a Glance, new app icons, rotation, dots"},
                {PAGE_DRAWER, "App drawer", "Suggestions, icon packs"},
                {PAGE_DOCK, "Dock & search", "Google feed integration"},
                {PAGE_GESTURES, "Gestures", "Swipe up for drawer"},
                {PAGE_ANIMATIONS, "Animations", "Motion speed"},
                {PAGE_ABOUT, "About", "Version, credits, licenses, GitHub"}
        };
        int[] icons = {
                R.drawable.ic_ms_palette,
                R.drawable.ic_ms_home,
                R.drawable.ic_ms_apps,
                R.drawable.ic_ms_search,
                R.drawable.ic_ms_gesture,
                R.drawable.ic_ms_motion,
                R.drawable.ic_ms_info
        };
        for (int i = 0; i < cats.length; i++) {
            final String target = cats[i][0];
            View row = LumoSettingsViews.createRowBase(
                    this, c, icons[i], i, cats[i][1], cats[i][2],
                    i == 0, i == cats.length - 1);
            row.setOnClickListener(v -> navigate(target));
            content.addView(row);
        }
    }

    private void buildThemePage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

        View preview = LumoSettingsViews.createThemePreviewCard(this, c);
        LinearLayout.LayoutParams prevLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prevLp.bottomMargin = dp(16);
        content.addView(preview, prevLp);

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

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setGravity(Gravity.CENTER_VERTICAL);
        swatchCard.addView(swatches);

        int swSize = dp(26);
        int swMargin = dp(5);
        for (int i = 0; i < LumoTheme.PRESET_SEEDS.length; i++) {
            final int seed = LumoTheme.PRESET_SEEDS[i];
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(seed);
            if ("preset".equals(curSource) && c.seed == seed) {
                gd.setStroke(dp(3), c.onSurface);
            }
            dot.setBackground(gd);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(swSize, swSize);
            dlp.setMarginEnd(swMargin);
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
        swatches.addView(customBtn);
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
        content.addView(fullWpRow);

        // Mode
        String curMode = prefs.getString(LumoTheme.KEY_MODE, "system");
        String[] modeValues = {"system", "light", "dark"};
        String[] modeLabels = {"System", "Light", "Dark"};
        View modeRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_brightness, 0, "Theme mode",
                labelFor(modeValues, modeLabels, curMode, "System"), false, false);
        modeRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Theme mode", modeLabels, modeValues, curMode,
                (val, lbl) -> {
                    prefs.edit().putString(LumoTheme.KEY_MODE, val).apply();
                    refreshThemeAndRender();
                }));
        content.addView(modeRow);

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

        // Icon shape
        String curShape = Utilities.getDevicePrefs(this).getString(IconShapeOverride.KEY_PREFERENCE, SHAPE_VALUES[0]);
        if (TextUtils.isEmpty(curShape)) curShape = SHAPE_VALUES[0];
        String curShapeLabel = labelFor(SHAPE_VALUES, SHAPE_LABELS, curShape, "Circle");
        LinearLayout shapeRow = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_shapes, 2, "Icon shape", curShapeLabel + " (restarts launcher)",
                false, true);
        int shapeIdx = indexOf(SHAPE_VALUES, curShape);
        if (shapeIdx < 0) shapeIdx = 0;
        View shapePreview = LumoSettingsViews.createShapePreview(this, c.primary, shapeIdx);
        shapeRow.addView(shapePreview, new LinearLayout.LayoutParams(dp(28), dp(28)));
        final String finalShape = curShape;
        shapeRow.setOnClickListener(v -> LumoSettingsViews.showBottomSheetChoices(
                this, c, "Icon shape", SHAPE_LABELS, SHAPE_VALUES, finalShape,
                (val, lbl) -> {
                    Utilities.getDevicePrefs(this).edit()
                            .putString(IconShapeOverride.KEY_PREFERENCE, val).apply();
                    Toast.makeText(this, "Restarting launcher for " + lbl + " icons", Toast.LENGTH_SHORT).show();
                    refreshThemeAndRender();
                }));
        content.addView(shapeRow);
    }

    private void buildHomePage(LinearLayout content, LumoColors c) {
        SharedPreferences prefs = Utilities.getPrefs(this);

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
                this, c, R.drawable.ic_ms_search, 0,
                "Show search pill",
                "Display search bar at the bottom of the home screen",
                prefs.getBoolean("pref_show_hotseat_qsb", true), true, true, false,
                checked -> prefs.edit().putBoolean("pref_show_hotseat_qsb", checked).apply()));

        content.addView(LumoSettingsViews.createSwitchRow(
                this, c, R.drawable.ic_ms_palette, 1,
                "Show G icon",
                "Show Google emblem inside the home search pill",
                prefs.getBoolean("pref_show_qsb_g_icon", true), true, false, true,
                checked -> prefs.edit().putBoolean("pref_show_qsb_g_icon", checked).apply()));
    }

    private void buildGesturesPage(LinearLayout content, LumoColors c) {
        content.addView(LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_edit_no_shadow, 0,
                "Swipe up for app drawer",
                "Swipe up from anywhere on the dock or home screen", true, false));
        content.addView(LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_widget, 1,
                "Long press home screen",
                "Open wallpapers, widgets, and home settings", false, true));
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

    private void buildAboutPage(LinearLayout content, LumoColors c) {
        String version = "3.9.1";
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = pi.versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        content.addView(LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_info, 0,
                "Lumo", "Lumo " + version, true, false));

        content.addView(LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_favorite, 1,
                "Credits",
                "Based on Rootless Pixel Launcher by Amir Zaidi and the Android Open Source Project, Apache 2.0",
                false, false));

        View licenses = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_description, 2,
                getString(R.string.pref_open_source_licenses_title),
                "View Apache 2.0 and third-party notices", false, false);
        licenses.setOnClickListener(v -> {
            WebView web = new WebView(this);
            web.setWebViewClient(new WebViewClient());
            web.getSettings().setBuiltInZoomControls(true);
            web.loadUrl("file:///android_asset/license.html");
            new AlertDialog.Builder(this)
                    .setTitle(R.string.pref_open_source_licenses_title)
                    .setView(web)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });
        content.addView(licenses);

        View gh = LumoSettingsViews.createRowBase(
                this, c, R.drawable.ic_ms_code, 0,
                "GitHub", "https://github.com/introvert47/lumo", false, true);
        gh.setOnClickListener(v -> startActivity(
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/introvert47/lumo"))));
        content.addView(gh);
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

    private static String labelFor(String[] values, String[] labels, String val, String fallback) {
        int idx = indexOf(values, val);
        return idx >= 0 ? labels[idx] : fallback;
    }
}
