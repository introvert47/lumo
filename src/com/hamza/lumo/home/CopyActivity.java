package com.hamza.lumo.home;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.widget.Toast;

/** Copies a calculator result and closes at once. It has no screen of its own. */
public class CopyActivity extends Activity {
    static final String EXTRA_TEXT = "text";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String text = getIntent().getStringExtra(EXTRA_TEXT);
        if (text != null) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("Result", text));
            Toast.makeText(this, "Copied " + text, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
