#!/bin/bash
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
sleep 9
SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
# the game runs in landscape, so the usable display is swapped
LW=$H; LH=$W
echo "SCREEN portrait ${W}x${H} -> landscape ${LW}x${LH}"
adb exec-out screencap -p > shots/01_kickoff.png

adb shell screenrecord --time-limit 26 --bit-rate 3000000 --size 640x360 /sdcard/game.mp4 &
REC=$!
sleep 2
# drive the stick: drag up-right, then left, then up
adb shell input swipe $((LW*14/100)) $((LH*80/100)) $((LW*24/100)) $((LH*38/100)) 700
sleep 1
adb shell input swipe $((LW*24/100)) $((LH*38/100)) $((LW*10/100)) $((LH*70/100)) 500
sleep 1
adb shell input swipe $((LW*14/100)) $((LH*75/100)) $((LW*20/100)) $((LH*45/100)) 900
sleep 1
adb exec-out screencap -p > shots/02_dribble.png
adb shell input tap $((LW*90/100)) $((LH*84/100))
sleep 3
adb exec-out screencap -p > shots/03_after_shot.png
adb shell input swipe $((LW*14/100)) $((LH*75/100)) $((LW*18/100)) $((LH*50/100)) 600
sleep 1
adb shell input tap $((LW*77/100)) $((LH*84/100))
sleep 3
adb exec-out screencap -p > shots/04_after_pass.png
sleep 9
adb exec-out screencap -p > shots/05_later.png
wait $REC || true
adb pull /sdcard/game.mp4 shots/game.mp4 >/dev/null 2>&1 || true
adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -20 shots/logcat.txt || true
ls -la shots
