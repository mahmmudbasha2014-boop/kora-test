#!/bin/bash
set -uo pipefail
PKG=app.mahmoud.kora
mkdir -p shots
adb shell settings put global window_animation_scale 0 || true
adb install -r build/kora-ci.apk || exit 1
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 16
SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
echo "SCREEN ${W}x${H}"
TABY=$((H-30))
adb exec-out screencap -p > shots/01_news.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml shots/ui_news.xml >/dev/null 2>&1
# layout is RTL: news tab is on the right, matches in the middle, standings on the left
adb shell input tap $((W/2)) $TABY
sleep 9
adb exec-out screencap -p > shots/02_matches.png
adb shell input tap $((W/6)) $TABY
sleep 9
adb exec-out screencap -p > shots/03_standings.png
adb shell input tap $((W*5/6)) $TABY
sleep 5
adb shell input tap $((W/2)) $((H*35/100))
sleep 14
adb exec-out screencap -p > shots/04_article.png
adb shell input keyevent KEYCODE_BACK
sleep 2
adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
adb logcat -d -s Kora:V > shots/logcat_app.txt 2>/dev/null || true
echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -30 shots/logcat.txt || true
