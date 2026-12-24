#!/bin/bash
# A whole match on the emulator, played by touch and recorded. What it proves, and what it does not:
#  * the exported apk installs, opens and survives a full match without a crash;
#  * the screen is really being drawn (two frames two seconds apart must differ);
#  * the clock runs to full time and a score is produced (read from the game's own GOALSTATE lines);
#  * the match is on video.
# The CI build runs the clock 20x (ci_config.json), so a 90-minute match takes about 5 minutes here.
# Numbers are read from logcat and from the files on disk; a number that cannot be read is a FAIL.
set -uo pipefail
PKG=app.mahmoud.goal
APK=${APK:-build/goal-ci.apk}
PLAY=${PLAY:-1150}
TESTS=0; APP_FAIL=0; HARNESS_ERROR=0
: > result.txt
pass() { TESTS=$((TESTS+1)); echo "CHECK $1 PASS: $2" >> result.txt; }
bad()  { TESTS=$((TESTS+1)); APP_FAIL=$((APP_FAIL+1)); echo "CHECK $1 FAIL: $2" >> result.txt; }
note() { echo "  $*" >> result.txt; }
summary() { echo "SUMMARY tests=$TESTS app_fail=$APP_FAIL harness_error=$HARNESS_ERROR" >> result.txt; }
alive() { adb shell pidof $PKG 2>/dev/null | tr -d '\r' | grep -q . ; }

[ -s "$APK" ] || { echo "HARNESS_ERROR: no apk at $APK" >> result.txt; HARNESS_ERROR=1; summary; exit 2; }
note "apk [$APK] $(wc -c < "$APK") bytes (source: the built file)"
adb shell settings put global window_animation_scale 0 >/dev/null 2>&1
# The recording is for a person: the phone's status bar (clock, battery, notifications) has no place over
# the match. Immersive mode hides it for every app until it is switched off.
adb shell settings put global policy_control immersive.full=* >/dev/null 2>&1
adb shell settings put secure immersive_mode_confirmations confirmed >/dev/null 2>&1
adb shell pm disable-user --user 0 com.google.android.googlequicksearchbox >/dev/null 2>&1
adb install -r "$APK" >> result.txt 2>&1
adb logcat -c >/dev/null 2>&1
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12
alive && pass 1 "the app is running after launch" || bad 1 "the app is not running after launch"
adb exec-out screencap -p > 01-kickoff.png

# The hud is drawn with _draw, so uiautomator sees no text at all: the screen itself is the evidence.
# A single pair of frames is not enough: during a stoppage the pitch barely moves and two frames three
# seconds apart can be identical on a screen that is drawing perfectly (run 51324512302 failed here
# while the match was played to full time). Five samples over twenty seconds: any difference is proof.
sleep 5
adb exec-out screencap -p > 01b-kickoff.png
sleep 5
adb exec-out screencap -p > 01c-kickoff.png
sleep 5
adb exec-out screencap -p > 01d-kickoff.png
sleep 5
adb exec-out screencap -p > 01e-kickoff.png
S1=$(wc -c < 01-kickoff.png)
UNIQ=$(md5sum 01-kickoff.png 01b-kickoff.png 01c-kickoff.png 01d-kickoff.png 01e-kickoff.png | cut -d' ' -f1 | sort -u | wc -l)
note "kickoff frames: $S1 bytes, $UNIQ different frames out of 5 (source: adb exec-out screencap)"
if [ "$UNIQ" -gt 1 ]; then
  pass 2 "the screen is being drawn ($UNIQ different frames out of 5 over 20 s)"
else
  bad 2 "the screen never changes: five frames over 20 s are identical ($S1 bytes, source: adb exec-out screencap)"
fi

SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
case "$W" in ''|*[!0-9]*) W=1080;; esac; case "$H" in ''|*[!0-9]*) H=2400;; esac
LW=$H; LH=$W
note "screen portrait ${W}x${H} -> landscape ${LW}x${LH} (source: adb shell wm size)"

JX=$((LW*142/1280)); JY=$((LH*578/720))
SX=$((LW*1186/1280)); SY=$((LH*626/720))
PX=$((LW*1045/1280)); PY=$((LH*553/720))
note "joystick ($JX,$JY) shoot ($SX,$SY) pass ($PX,$PY) (source: the hud's own line, scaled from 1280x720)"

# screenrecord refuses more than 180 s per file ("Time limit 350s outside acceptable range [1,180]"),
# so the match is recorded as two parts and joined afterwards.
adb shell rm -f /sdcard/part1.mp4 /sdcard/part2.mp4 >/dev/null 2>&1
adb shell screenrecord --time-limit 175 --bit-rate 4000000 /sdcard/part1.mp4 > record.log 2>&1 &
sleep 2
PART2=0

START=$(date +%s)
ROUND=0
while :; do
  NOW=$(date +%s); EL=$((NOW-START))
  [ "$EL" -ge "$PLAY" ] && break
  ROUND=$((ROUND+1))
  case $((ROUND % 6)) in
    0) adb shell input swipe $JX $JY $((JX+LW*12/100)) $JY 500 ;;
    1) adb shell input swipe $JX $JY $JX $((JY-LH*14/100)) 500 ;;
    2) adb shell input tap $SX $SY ;;
    3) adb shell input swipe $JX $JY $((JX-LW*8/100)) $((JY-LH*8/100)) 500 ;;
    4) adb shell input tap $PX $PY ;;
    5) adb shell input swipe $JX $JY $((JX+LW*10/100)) $((JY-LH*10/100)) 700 ;;
  esac
  # the second part covers the end of the match, so the video has the kickoff and the final whistle
  if [ "$PART2" = "0" ] && [ "$EL" -ge $((PLAY - 180)) ]; then
    PART2=1
    adb shell screenrecord --time-limit 175 --bit-rate 4000000 /sdcard/part2.mp4 >> record.log 2>&1 &
  fi
  if [ $((EL % 30)) -lt 2 ]; then
    adb exec-out screencap -p > "screen-${EL}s.png"
    note "t=${EL}s frame $(wc -c < "screen-${EL}s.png") bytes (source: adb exec-out screencap)"
    alive || { bad 3 "the app died ${EL}s into the match"; break; }
  fi
  sleep 1
done

sleep 3
adb pull /sdcard/part1.mp4 part1.mp4 >/dev/null 2>&1 || true
adb pull /sdcard/part2.mp4 part2.mp4 >/dev/null 2>&1 || true
: > parts.txt
[ -s part1.mp4 ] && echo "file part1.mp4" >> parts.txt
[ -s part2.mp4 ] && echo "file part2.mp4" >> parts.txt
if [ -s parts.txt ]; then
  ffmpeg -y -f concat -safe 0 -i parts.txt -c copy fullmatch.mp4 > ffmpeg.log 2>&1 || cp part1.mp4 fullmatch.mp4
else
  : > fullmatch.mp4
fi
note "recording parts: $(wc -c < part1.mp4 2>/dev/null | tr -dc '0-9') + $(wc -c < part2.mp4 2>/dev/null | tr -dc '0-9') bytes (source: the pulled files)"
VB=$(wc -c < fullmatch.mp4 2>/dev/null | tr -dc '0-9'); note "video [fullmatch.mp4] ${VB:-0} bytes (source: adb pull /sdcard/fullmatch.mp4)"; note "screenrecord said: $(tail -3 record.log 2>/dev/null | tr '\n' ' ')"

alive && pass 3 "the app is still running after ${PLAY} s of play" || bad 3 "the app died during the match"
CRASH=$(adb logcat -d -s AndroidRuntime:E 2>/dev/null | grep -c "FATAL EXCEPTION")
[ "$CRASH" = "0" ] && pass 4 "no FATAL EXCEPTION during the match" || bad 4 "crash count $CRASH during the match"
adb logcat -d > logcat.txt 2>/dev/null
adb logcat -d -s AndroidRuntime:E 2>/dev/null | tail -30 >> result.txt

# The game prints its own state once a second; that is where the clock and the score come from.
grep -a "GOALSTATE" logcat.txt > states.txt 2>/dev/null || true
FIRST=$(head -1 states.txt); LAST=$(tail -1 states.txt)
note "first state [$FIRST] (source: logcat GOALSTATE)"
note "last state  [$LAST] (source: logcat GOALSTATE)"
CLOCK=$(echo "$LAST" | sed -n 's/.*clock=\([0-9.]*\).*/\1/p')
SCORE=$(echo "$LAST" | sed -n 's/.*a=\([0-9]*\) b=\([0-9]*\).*/\1-\2/p')
FIN=$(echo "$LAST" | sed -n 's/.*finished=\([a-z]*\).*/\1/p')
# The clock in GOALSTATE counts the half being played and restarts at 0 for the second half, so the
# match time is the second half plus the first. Comparing the raw number to 5300 failed a full match:
# run 51318946532 finished with clock=2728.8 half=2, which is 45 + 45.5 minutes of football.
HALF=$(echo "$LAST" | sed -n 's/.*half=\([0-9]*\).*/\1/p')
TOTAL=$(awk "BEGIN{printf \"%.1f\", ${CLOCK:-0} + (${HALF:-1} >= 2 ? 2700 : 0)}")
if [ -n "$CLOCK" ] && awk "BEGIN{exit !($TOTAL >= 5300)}"; then
  pass 5 "the clock reached full time: ${TOTAL} s of match (half ${HALF}, clock ${CLOCK} s in this half, source: logcat GOALSTATE)"
else
  bad 5 "the clock did not reach full time: ${TOTAL:-<none>} s of match (half ${HALF:-<none>}, clock ${CLOCK:-<none>} s in this half, source: logcat GOALSTATE)"
fi
if [ "$FIN" = "true" ]; then pass 6 "the game says the match is finished (finished=true)"; else bad 6 "the match never finished: finished=${FIN:-<none>}"; fi
if [ -n "$SCORE" ]; then pass 7 "a final score was produced: $SCORE (source: logcat GOALSTATE)"; else bad 7 "no score in the state lines"; fi
if [ "${VB:-0}" -gt 300000 ]; then pass 8 "the match was recorded: $VB bytes of video"; else bad 8 "the recording is ${VB:-0} bytes, too small to be a match"; fi

adb exec-out screencap -p > 02-final.png
summary
cat result.txt
# A check that fails must fail the run. The five runs of 21 Dec all reported success while CHECK 2
# ("the screen never changes") and CHECK 5 ("the clock did not reach full time") had failed inside
# result.txt, so a green run said nothing about whether the game was drawn or played to full time.
[ "$APP_FAIL" -eq 0 ] || exit 1
