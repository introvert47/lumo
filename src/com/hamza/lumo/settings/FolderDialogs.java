package com.hamza.lumo.settings;

import android.app.AlertDialog;
import android.content.Context;

import com.android.launcher3.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


/** The dialogs for making and editing app drawer folders. */
final class FolderDialogs {
    private FolderDialogs() {}

    static void manageFolders(LumoSettingsActivity a) {
        final java.util.List<com.hamza.lumo.home.DrawerFolders.Folder> folders =
                com.hamza.lumo.home.DrawerFolders.load(a);
        String[] names = new String[folders.size() + 1];
        names[0] = "+ New folder";
        for (int i = 0; i < folders.size(); i++) names[i + 1] = folders.get(i).name;
        new android.app.AlertDialog.Builder(a).setTitle("Drawer folders")
                .setItems(names, (d, which) -> {
                    if (which == 0) {
                        nameFolder(a, folders, null);
                        return;
                    }
                    com.hamza.lumo.home.DrawerFolders.Folder f = folders.get(which - 1);
                    new android.app.AlertDialog.Builder(a).setTitle(f.name)
                            .setItems(new String[]{"Choose apps", "Rename", "Delete"}, (d2, action) -> {
                                if (action == 0) {
                                    pickFolderApps(a, folders, f);
                                } else if (action == 1) {
                                    nameFolder(a, folders, f);
                                } else {
                                    folders.remove(f);
                                    com.hamza.lumo.home.DrawerFolders.save(a, folders);
                                }
                            }).show();
                }).show();
    }

    private static void nameFolder(LumoSettingsActivity a, java.util.List<com.hamza.lumo.home.DrawerFolders.Folder> folders,
            com.hamza.lumo.home.DrawerFolders.Folder existing) {
        final android.widget.EditText input = new android.widget.EditText(a);
        input.setSingleLine(true);
        input.setHint("Folder name");
        if (existing != null) input.setText(existing.name);
        new android.app.AlertDialog.Builder(a).setTitle("Folder name").setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    if (existing == null) {
                        // Saved once it has apps.
                        com.hamza.lumo.home.DrawerFolders.Folder f =
                                new com.hamza.lumo.home.DrawerFolders.Folder(name);
                        folders.add(f);
                        pickFolderApps(a, folders, f);
                    } else {
                        existing.name = name;
                        com.hamza.lumo.home.DrawerFolders.save(a, folders);
                    }
                }).show();
    }

    private static void pickFolderApps(LumoSettingsActivity a, java.util.List<com.hamza.lumo.home.DrawerFolders.Folder> folders,
            com.hamza.lumo.home.DrawerFolders.Folder folder) {
        android.content.pm.LauncherApps service =
                (android.content.pm.LauncherApps) a.getSystemService(android.content.Context.LAUNCHER_APPS_SERVICE);
        java.util.List<android.content.pm.LauncherActivityInfo> apps = new java.util.ArrayList<>(
                service.getActivityList(null, android.os.Process.myUserHandle()));
        java.util.Collections.sort(apps, (x, y) -> x.getLabel().toString()
                .compareToIgnoreCase(y.getLabel().toString()));
        String[] labels = new String[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).getLabel().toString();
            checked[i] = folder.apps.contains(apps.get(i).getComponentName().flattenToString());
        }
        new android.app.AlertDialog.Builder(a).setTitle(folder.name)
                .setMultiChoiceItems(labels, checked, (d, i, on) -> checked[i] = on)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", (d, w) -> {
                    folder.apps.clear();
                    for (int i = 0; i < apps.size(); i++) {
                        if (checked[i]) folder.apps.add(apps.get(i).getComponentName().flattenToString());
                    }
                    com.hamza.lumo.home.DrawerFolders.save(a, folders);
                }).show();
    }
}
