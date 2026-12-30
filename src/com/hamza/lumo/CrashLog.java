package com.hamza.lumo;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import com.android.launcher3.BuildConfig;

import java.io.File;
import java.io.FileInputStream;
import java.io.PrintWriter;

/** Keeps the last crash on the phone, so it can be read without a computer. Nothing is sent. */
public final class CrashLog {
    private static final String FILE = "last_crash.txt";

    private CrashLog() {}

    public static void install(Context context) {
        final Context app = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            record(app, error);
            if (next != null) next.uncaughtException(thread, error);
        });
    }

    public static void record(Context context, Throwable error) {
        Log.e("Lumo", "crash", error);
        try (PrintWriter out = new PrintWriter(new File(context.getFilesDir(), FILE), "UTF-8")) {
            out.println("Lumo " + BuildConfig.VERSION_NAME + ", Android " + Build.VERSION.RELEASE
                    + ", " + Build.MANUFACTURER + " " + Build.MODEL);
            out.println(new java.util.Date());
            error.printStackTrace(out);
        } catch (Throwable ignored) {
            // Never let the logger cause a second crash.
        }
    }

    /** The saved report, or null if there is none. */
    public static String read(Context context) {
        File file = new File(context.getFilesDir(), FILE);
        if (!file.isFile()) return null;
        try (FileInputStream in = new FileInputStream(file)) {
            // The start holds the exception and its cause, so a long trace can be cut.
            byte[] bytes = new byte[(int) Math.min(file.length(), 32 * 1024)];
            int length = 0;
            int n;
            while (length < bytes.length && (n = in.read(bytes, length, bytes.length - length)) > 0) {
                length += n;
            }
            return new String(bytes, 0, length, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }
}
