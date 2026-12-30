package com.hamza.lumo.settings;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.preference.PreferenceManager;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.android.launcher3.R;
import com.android.launcher3.Utilities;
import com.android.launcher3.graphics.IconShapeOverride;
import com.hamza.lumo.theme.LumoColors;


/** The About and backup page. */
final class AboutPage {
    private AboutPage() {}

    static void buildAboutPage(LumoSettingsActivity a, LinearLayout content, LumoColors c) {
        View backup = LumoSettingsViews.createRowBase(
                a, c, 0, 0, "Back up settings",
                "Save your Lumo settings to a file. The home screen layout is not included", true, false);
        backup.setOnClickListener(v -> a.startActivityForResult(
                new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json").putExtra(Intent.EXTRA_TITLE, "lumo-settings.json"),
                LumoSettingsActivity.REQ_BACKUP));
        content.addView(backup);
        View reset = LumoSettingsViews.createRowBase(
                a, c, 0, 0, "Reset settings",
                "Put every Lumo setting back to its default. Lumo restarts", false, false);
        reset.setOnClickListener(v -> new android.app.AlertDialog.Builder(a)
                .setTitle("Reset settings?")
                .setMessage("Every Lumo setting goes back to its default. Your home screen layout stays.")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Reset", (d, w) -> IconShapeOverride.applyAndRestart(a, () -> {
                    PreferenceManager.getDefaultSharedPreferences(a.getApplicationContext())
                            .edit().clear().commit();
                    Utilities.getDevicePrefs(a.getApplicationContext()).edit()
                            .remove(IconShapeOverride.KEY_PREFERENCE).commit();
                }, LumoSettingsActivity.PAGE_MAIN))
                .show());
        content.addView(reset);

        View restore = LumoSettingsViews.createRowBase(
                a, c, 0, 0, "Restore settings",
                "Load a Lumo settings file. Lumo restarts", false, false);
        restore.setOnClickListener(v -> a.startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*"), LumoSettingsActivity.REQ_RESTORE));
        content.addView(restore);

        String version = com.android.launcher3.BuildConfig.VERSION_NAME;
        try {
            PackageInfo pi = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            version = pi.versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        content.addView(LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_info, 0,
                "Lumo", "Lumo " + version, true, false));

        View update = LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_info, 0,
                "Check for updates", "Open GitHub Releases when a newer version is available",
                false, false);
        update.setOnClickListener(v -> com.hamza.lumo.update.LumoUpdater.check(a));
        content.addView(update);

        final String crash = com.hamza.lumo.CrashLog.read(a);
        if (crash != null) {
            View report = LumoSettingsViews.createRowBase(
                    a, c, R.drawable.ic_ms_description, 2,
                    "Last crash report", "Kept on this phone. Tap to read or copy it", false, false);
            report.setOnClickListener(v -> new AlertDialog.Builder(a)
                    .setTitle("Last crash report")
                    .setMessage(crash)
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Copy", (d, w) -> {
                        android.content.ClipboardManager cm =
                                a.getSystemService(android.content.ClipboardManager.class);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Lumo crash", crash));
                            Toast.makeText(a, "Copied", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show());
            content.addView(report);
        }

        content.addView(LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_favorite, 1,
                "Credits",
                "Lumo is an updated version of Rootless Pixel Launcher by Amir Zaidi, which is based on the Android Open Source Project. Apache 2.0",
                false, false));

        View licenses = LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_description, 2,
                a.getString(R.string.pref_open_source_licenses_title),
                "View Apache 2.0 and third-party notices", false, false);
        licenses.setOnClickListener(v -> {
            WebView web = new WebView(a);
            web.setWebViewClient(new WebViewClient());
            web.getSettings().setBuiltInZoomControls(true);
            web.loadUrl("file:///android_asset/license.html");
            new AlertDialog.Builder(a)
                    .setTitle(R.string.pref_open_source_licenses_title)
                    .setView(web)
                    .setPositiveButton(android.R.string.ok, null)
                    .setOnDismissListener(d -> web.destroy())
                    .show();
        });
        content.addView(licenses);

        View gh = LumoSettingsViews.createRowBase(
                a, c, R.drawable.ic_ms_code, 0,
                "GitHub", "https://github.com/introvert47/lumo", false, true);
        gh.setOnClickListener(v -> {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/introvert47/lumo")));
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(a, "No browser found", Toast.LENGTH_SHORT).show();
            }
        });
        content.addView(gh);
    }
}
