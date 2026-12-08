#!/bin/bash
# Installs the exported APK on the emulator, plays a bit, captures screenshots and a short video.
set -uo pipefail
PKG=app.mahmoud.goal
mkdir -p shots
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell pm disable-user --user 0 com.google.android.googlequicksearchbox >/dev/null 2>&1 || true
adb shell pm disable-user --user 0 com.google.android.apps.googleassistant >/dev/null 2>&1 || true
echo "INSTALLING build/goal-ci.apk"
adb install -r build/goal-ci.apk || exit 1
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 15

SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}
H=${SIZE#*x}
LW=$H
LH=$W
echo "SCREEN portrait ${W}x${H} -> landscape ${LW}x${LH}"

JOY_X=$((LW * 14 / 100)); JOY_Y=$((LH * 75 / 100))
PASS_X=$((LW * 71 / 100)); PASS_Y=$((LH * 76 / 100))
SHOOT_X=$((LW * 88 / 100)); SHOOT_Y=$((LH * 88 / 100))

adb exec-out screencap -p > shots/01_kickoff.png

adb shell screenrecord --time-limit 28 --bit-rate 3000000 --size 640x360 /sdcard/game.mp4 &
REC=$!
sleep 2
adb shell input swipe $JOY_X $JOY_Y $((JOY_X + LW * 8 / 100)) $((JOY_Y - LH * 45 / 100)) 900
sleep 1
adb shell input swipe $JOY_X $JOY_Y $((JOY_X - LW * 5 / 100)) $((JOY_Y - LH * 40 / 100)) 700
sleep 1
adb exec-out screencap -p > shots/02_dribble.png
adb shell input tap $SHOOT_X $SHOOT_Y
sleep 2
adb exec-out screencap -p > shots/03_after_shot.png
adb shell input swipe $JOY_X $JOY_Y $JOY_X $((JOY_Y - LH * 40 / 100)) 800
sleep 1
adb shell input tap $PASS_X $PASS_Y
sleep 3
adb exec-out screencap -p > shots/04_after_pass.png
adb shell input swipe $JOY_X $JOY_Y $((JOY_X + LW * 6 / 100)) $((JOY_Y - LH * 42 / 100)) 900
sleep 1
adb shell input tap $SHOOT_X $SHOOT_Y
sleep 8
adb exec-out screencap -p > shots/05_later.png
wait $REC || true
adb pull /sdcard/game.mp4 shots/game.mp4 >/dev/null 2>&1 || true

adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
adb logcat -d | grep -iE 'godot|godotapp' | tail -40 > shots/godot_log.txt 2>/dev/null || true
echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -20 shots/godot_log.txt || true
ls -la shots
