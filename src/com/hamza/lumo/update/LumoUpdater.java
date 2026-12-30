package com.hamza.lumo.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.android.launcher3.BuildConfig;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Checks GitHub for a newer Lumo release only when the user asks, and opens the Releases page
 * in the browser so Lumo does not need the REQUEST_INSTALL_PACKAGES permission.
 */
public final class LumoUpdater {
    private static final String RELEASES = "https://github.com/introvert47/lumo/releases";

    private static boolean sBusy; // main thread only

    private LumoUpdater() {}

    public static void check(final Activity activity) {
        if (sBusy) return;
        sBusy = true;
        toast(activity, "Checking for updates");
        new Thread(() -> {
            try {
                String version = latestTag();
                final boolean newer = Version.isNewer(version, BuildConfig.VERSION_NAME);
                activity.runOnUiThread(() -> {
                    sBusy = false;
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (!newer) {
                        toast(activity, "Lumo is up to date");
                        return;
                    }
                    new AlertDialog.Builder(activity)
                            .setTitle("Lumo " + version.replaceFirst("^[vV]", ""))
                            .setMessage("A new version is available on GitHub.")
                            .setNegativeButton("Later", null)
                            .setPositiveButton("Open GitHub", (d, w) -> {
                                try {
                                    activity.startActivity(new Intent(Intent.ACTION_VIEW,
                                            Uri.parse(RELEASES + "/latest")));
                                } catch (ActivityNotFoundException e) {
                                    toast(activity, "No browser found");
                                }
                            })
                            .show();
                });
            } catch (Exception e) {
                activity.runOnUiThread(() -> {
                    sBusy = false;
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        toast(activity, "Could not check for updates");
                    }
                });
            }
        }).start();
    }

    /** GitHub redirects releases/latest to releases/tag/VERSION, so no API is needed. */
    private static String latestTag() throws IOException {
        HttpURLConnection http = (HttpURLConnection) new URL(RELEASES + "/latest").openConnection();
        http.setInstanceFollowRedirects(false);
        http.setConnectTimeout(10000);
        http.setReadTimeout(15000);
        try {
            String location = http.getHeaderField("Location");
            int at = location == null ? -1 : location.indexOf("/releases/tag/");
            if (at < 0) throw new IOException("No release found");
            return location.substring(at + "/releases/tag/".length());
        } finally {
            http.disconnect();
        }
    }

    private static void toast(Activity activity, String text) {
        Toast.makeText(activity.getApplicationContext(), text, Toast.LENGTH_SHORT).show();
    }
}
