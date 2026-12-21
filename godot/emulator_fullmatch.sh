#!/bin/bash
# A whole match, played by touch, recorded. The point is not a pretty video: it is whether the app
# survives 180 seconds of play, whether the clock reaches full time, and whether the final screen
# says the match is over. A number that cannot be read is a failure, never a pass.
set -uo pipefail
PKG=app.mahmoud.goal
APK=${APK:-build/goal-ci.apk}
TEST_TOTAL=0; APP_FAIL=0; HARNESS_ERROR=0
: > result.txt
pass() { TEST_TOTAL=$((TEST_TOTAL+1)); echo "CHECK $1 PASS: $2" >> result.txt; }
bad()  { TEST_TOTAL=$((TEST_TOTAL+1)); APP_FAIL=$((APP_FAIL+1)); echo "CHECK $1 FAIL: $2" >> result.txt; }
note() { echo "  $*" >> result.txt; }
summary() { echo "SUMMARY tests=$TEST_TOTAL app_fail=$APP_FAIL harness_error=$HARNESS_ERROR" >> result.txt; }
alive() { adb shell pidof $PKG 2>/dev/null | tr -d '\r' | grep -q . ; }
ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1; }
texts() { ui; python3 - /tmp/ui.xml <<'PYX'
import re,sys
xml=open(sys.argv[1],encoding='utf-8',errors='ignore').read()
out=[]
for m in re.finditer(r'<node[^>]*text="([^"]*)"',xml):
    t=m.group(1).strip()
    if t: out.append(t)
print(' || '.join(out))
PYX
}

[ -s "$APK" ] || { echo "HARNESS_ERROR: no apk at $APK" >> result.txt; HARNESS_ERROR=1; summary; exit 2; }
note "apk [$APK] $(wc -c < "$APK") bytes (source: the built file)"
adb shell settings put global window_animation_scale 0 >/dev/null 2>&1
adb shell pm disable-user --user 0 com.google.android.googlequicksearchbox >/dev/null 2>&1
adb install -r "$APK" >> result.txt 2>&1
adb logcat -c >/dev/null 2>&1
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 10
alive && pass 1 "the app is running after launch" || bad 1 "the app is not running after launch"
adb exec-out screencap -p > 01-kickoff.png
note "kickoff screen [$(texts)] (source: node texts on 01-kickoff.png)"

SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
case "$W" in ''|*[!0-9]*) W=1080;; esac; case "$H" in ''|*[!0-9]*) H=2400;; esac
LW=$H; LH=$W
note "screen portrait ${W}x${H} -> landscape ${LW}x${LH} (source: adb shell wm size)"

# the joystick sits bottom-start (150dp), shoot bottom-end, pass left of it: drive them as fractions
# the hud prints its own control positions in a 1280x720 viewport; scale them to the real screen
JX=$((LW*142/1280)); JY=$((LH*578/720))
SX=$((LW*1186/1280)); SY=$((LH*626/720))
PX=$((LW*1045/1280)); PY=$((LH*553/720))
note "joystick ($JX,$JY) shoot ($SX,$SY) pass ($PX,$PY) (source: the hud's own line, joy=(141.6,578.4) shoot=(1114,554)+144 pass=(981.5,489.2)+126.7, scaled from 1280x720)"

adb shell screenrecord --time-limit 205 --bit-rate 3000000 --size 720x1280 /sdcard/fullmatch.mp4 &
REC=$!
sleep 2

START=$(date +%s)
ROUND=0
LAST_READ=""
while :; do
  NOW=$(date +%s); EL=$((NOW-START))
  [ "$EL" -ge 190 ] && break
  ROUND=$((ROUND+1))
  case $((ROUND % 6)) in
    0) adb shell input swipe $JX $JY $((JX+LW*12/100)) $JY 500 ;;
    1) adb shell input swipe $JX $JY $JX $((JY-LH*14/100)) 500 ;;
    2) adb shell input tap $SX $SY ;;
    3) adb shell input swipe $JX $JY $((JX-LW*8/100)) $((JY-LH*8/100)) 500 ;;
    4) adb shell input tap $PX $PY ;;
    5) adb shell input swipe $JX $JY $((JX+LW*10/100)) $((JY-LH*10/100)) 700 ;;
  esac
  if [ $((EL % 30)) -lt 2 ]; then
    LAST_READ=$(texts)
    note "t=${EL}s [$(echo "$LAST_READ" | head -c 220)] (source: node texts at ${EL}s)"
    adb exec-out screencap -p > "screen-${EL}s.png"
    alive || { bad 2 "the app died ${EL}s into the match"; break; }
  fi
  sleep 1
done

wait $REC 2>/dev/null || true
adb pull /sdcard/fullmatch.mp4 fullmatch.mp4 >/dev/null 2>&1 || true
VB=$(wc -c < fullmatch.mp4 2>/dev/null | tr -dc '0-9'); note "video [fullmatch.mp4] ${VB:-0} bytes (source: adb pull /sdcard/fullmatch.mp4)"

alive && pass 3 "the app is still running after 190 s of play" || bad 3 "the app died during the match"
CRASH=$(adb logcat -d -s AndroidRuntime:E 2>/dev/null | grep -c "FATAL EXCEPTION")
note "FATAL EXCEPTION count = $CRASH (source: adb logcat -d -s AndroidRuntime:E)"
[ "$CRASH" = "0" ] && pass 4 "no FATAL EXCEPTION during the match" || bad 4 "crash count $CRASH during the match"
adb logcat -d -s AndroidRuntime:E 2>/dev/null | tail -30 >> result.txt

FINAL=$(texts)
note "final screen [$(echo "$FINAL" | head -c 300)] (source: node texts after 190 s)"
adb exec-out screencap -p > 02-final.png
if echo "$FINAL" | grep -q "خلص الماتش"; then
  pass 5 "the match reached full time and the app says so («خلص الماتش»)"
elif echo "$FINAL" | grep -q "ماتش جديد"; then
  pass 5 "the match reached full time (the «ماتش جديد» button is up)"
else
  bad 5 "the match did not reach full time in 190 s of play: $(echo "$FINAL" | head -c 200)"
fi
SCORE=$(echo "$FINAL" | grep -oE '[٠-٩]+ - [٠-٩]+' | head -1)
note "score line [$SCORE] (source: node texts on 02-final.png)"
if [ -n "$SCORE" ]; then pass 6 "a score is on screen at the end: $SCORE"; else bad 6 "no score on the final screen"; fi
if [ "${VB:-0}" -gt 300000 ]; then pass 7 "the match was recorded: $VB bytes of video"; else bad 7 "the recording is ${VB:-0} bytes, too small to be a match"; fi

summary
cat result.txt
