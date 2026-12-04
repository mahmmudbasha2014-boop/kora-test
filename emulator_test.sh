#!/bin/bash
set -uo pipefail
PKG=app.mahmoud.kora
mkdir -p shots
adb shell settings put global window_animation_scale 0 || true
adb install -r build/kora-ci.apk || exit 1
adb shell pm grant $PKG android.permission.INTERNET 2>/dev/null || true
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 18
adb exec-out screencap -p > shots/01_news.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml shots/ui_news.xml >/dev/null 2>&1
adb shell input tap 540 2220
sleep 8
adb exec-out screencap -p > shots/02_matches.png
adb shell input tap 900 2220
sleep 8
adb exec-out screencap -p > shots/03_standings.png
adb shell input tap 540 2220
sleep 3
adb shell input tap 500 700
sleep 12
adb exec-out screencap -p > shots/04_article.png
adb shell input keyevent KEYCODE_BACK
sleep 2
adb logcat -d -s AndroidRuntime:E Kora:V > shots/logcat.txt 2>/dev/null || true
echo "RESULT"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -40 shots/logcat.txt || true
