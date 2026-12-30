package com.hamza.lumo.widgets;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.WindowManager;
import android.widget.EditText;

/** A small dialog for writing the note shown by the Lumo note widget. */
public class LumoNoteActivity extends Activity {
    static final String KEY_NOTE = "pref_note_text";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final EditText input = new EditText(this);
        input.setText(PreferenceManager.getDefaultSharedPreferences(this).getString(KEY_NOTE, ""));
        input.setHint("Write a note");
        input.setMinLines(3);
        input.setGravity(android.view.Gravity.TOP);
        input.setSelection(input.getText().length());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Note")
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", (d, w) -> {
                    PreferenceManager.getDefaultSharedPreferences(this).edit()
                            .putString(KEY_NOTE, input.getText().toString().trim()).apply();
                    LumoWidgets.updateAll(this);
                })
                .create();
        dialog.setOnDismissListener(d -> finish());
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dialog.show();
    }
}
