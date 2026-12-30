#!/usr/bin/env bash
# Installs Lumo on a running emulator or phone, uses it, and fails if it crashed.
set -euo pipefail
APK=${1:?usage: smoke_test.sh path/to/app.apk}
PKG=com.hamza.lumo
HOME_ACTIVITY=$PKG/com.google.android.apps.nexuslauncher.NexusLauncherActivity

adb install -r -g "$APK"
adb shell cmd package set-home-activity "$HOME_ACTIVITY"
adb logcat -b crash -c
adb shell am start -W -n "$HOME_ACTIVITY"
sleep 8

read -r W H < <(adb shell wm size | tail -1 | tr -d '\r' | sed 's/.*: //; s/x/ /')
tap_back() { adb shell input keyevent KEYCODE_BACK; sleep 1; }
swipe() { adb shell input swipe "$@"; sleep 2; }

swipe $((W/2)) $((H*85/100)) $((W/2)) $((H*20/100)) 300   # open the app drawer
tap_back
swipe $((W/2)) $((H/2)) $((W/2)) $((H/2)) 900             # long press empty space
tap_back
swipe $((W/8)) $((H*90/100)) $((W/2)) $((H/2)) 1500       # long press a dock icon and drag
tap_back
adb shell am start -W -a android.intent.action.APPLICATION_PREFERENCES -p $PKG
sleep 3
tap_back

adb shell monkey -p $PKG --throttle 150 --pct-syskeys 0 -s 7 1500 || true
sleep 3

adb logcat -b crash -d > crash.txt
if grep -q "$PKG" crash.txt; then
    cat crash.txt
    echo "Lumo crashed"
    exit 1
fi
echo "No crash"
