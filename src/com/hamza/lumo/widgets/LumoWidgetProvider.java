package com.hamza.lumo.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** Shared behaviour of the Lumo widgets. Each subclass only says which widget it is. */
public abstract class LumoWidgetProvider extends AppWidgetProvider {

    abstract int type();

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        LumoWidgets.update(context, manager, ids, type());
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id,
            android.os.Bundle options) {
        LumoWidgets.update(context, manager, new int[]{id}, type());
    }

    @Override
    public void onEnabled(Context context) {
        LumoWidgets.scheduleRefresh(context);
    }
}
