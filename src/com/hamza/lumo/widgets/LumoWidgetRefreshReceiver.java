package com.hamza.lumo.widgets;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires every 15 minutes while a Lumo widget is on the home screen. */
public class LumoWidgetRefreshReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        LumoWidgets.updateAll(context);
    }
}
