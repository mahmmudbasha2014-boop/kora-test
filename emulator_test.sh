#!/bin/bash
set -uo pipefail
PKG=app.mahmoud.kora
mkdir -p shots

tap_ui() {
  adb shell uiautomator dump /sdcard/ui_t.xml >/dev/null 2>&1
  adb pull /sdcard/ui_t.xml /tmp/ui_t.xml >/dev/null 2>&1
  XY=$(python3 - "$1" <<'PYEOF'
import sys,re
want=sys.argv[1]
x=open('/tmp/ui_t.xml',encoding='utf-8',errors='replace').read()
best=''
for m in re.finditer(r'<node[^>]*>',x):
    n=m.group(0)
    t=re.search(r'text="([^"]*)"',n)
    rid=re.search(r'resource-id="([^"]*)"',n)
    tt=t.group(1) if t else ''
    rr=rid.group(1) if rid else ''
    hit=(tt==want) or (want.startswith('@') and want[1:] in rr)
    if hit:
        b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
        if b:
            a,bb,c,d=map(int,b.groups())
            best="%d %d"%((a+c)//2,(bb+d)//2)
            if tt==want: break
print(best)
PYEOF
)
  if [ -n "$XY" ]; then adb shell input tap $XY; echo "TAP $1 -> $XY"; return 0; fi
  echo "MISS $1"; return 1
}
adb shell settings put global window_animation_scale 0 || true
echo "INSTALLING ${APK:-build/kora-ci.apk}"; sha256sum "${APK:-build/kora-ci.apk}"; adb install -r "${APK:-build/kora-ci.apk}" || exit 1
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 2
adb exec-out screencap -p > shots/00_loading.png
sleep 14
SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
echo "SCREEN ${W}x${H}"
TABY=$((H-30))
CHIPY=$((H*18/100))
# ---- halftime: scroll the list until a row shows the استراحة chip, then shoot it ----
# ---- halftime: open the matches tab and scroll until a row shows the استراحة chip ----
tap_ui @tab1 || adb shell input tap $((W/2)) $TABY
sleep 12
FIND_BREAK=0
for i in $(seq 1 16); do
  adb shell uiautomator dump /sdcard/ui_b.xml >/dev/null 2>&1
  adb pull /sdcard/ui_b.xml /tmp/ui_b.xml >/dev/null 2>&1
  if grep -q "استراحة" /tmp/ui_b.xml 2>/dev/null; then
    adb exec-out screencap -p > shots/03f_halftime.png
    cp /tmp/ui_b.xml shots/ui_halftime.xml 2>/dev/null || true
    echo "FIND_BREAK=1 at swipe $i"
    FIND_BREAK=1
    break
  fi
  adb shell input swipe $((W/2)) $((H*80/100)) $((W/2)) $((H*30/100)) 220
  sleep 1
done
if [ "$FIND_BREAK" = "0" ]; then
  adb exec-out screencap -p > shots/03g_no_halftime.png
  echo "FIND_BREAK=0 (no match in halftime during this run)"
fi
adb logcat -d -s Kora:V | grep -E "break=" | tail -14 || true
# back to the top and to the news tab for the rest of the run
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true

# ---- speed proof on a throttled connection: cold start, reopen from cache, tab switch ----
adb shell pm clear $PKG >/dev/null 2>&1 || true
adb shell rm -f /sdcard/speed.mp4
( adb shell screenrecord --size 360x640 --bit-rate 900000 --time-limit 40 /sdcard/speed.mp4 ) &
RECPID=$!
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 13
adb exec-out screencap -p > shots/s1_first_open.png
adb shell am force-stop $PKG
sleep 1
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 3
adb exec-out screencap -p > shots/s2_reopen.png
tap_ui "عالمي" || adb shell input tap $((W*64/100)) $CHIPY
sleep 4
adb exec-out screencap -p > shots/s3_world_tab.png
sleep 14
wait $RECPID 2>/dev/null || true
adb pull /sdcard/speed.mp4 shots/speed.mp4 >/dev/null 2>&1 || true
adb logcat -d -s Kora:V > shots/logcat_speed.txt 2>/dev/null || true
echo "SPEED_TIMINGS"
grep -E "news cache read|news mode|news shown|youm7 items|gnews" shots/logcat_speed.txt | tail -25 || true

adb exec-out screencap -p > shots/01_news.png
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml shots/ui_news.xml >/dev/null 2>&1
# world news chip sits in the middle of the chip row
adb shell input tap $((W*68/100)) $CHIPY
sleep 9
adb exec-out screencap -p > shots/02_world.png
adb shell input tap $((W*88/100)) $CHIPY
sleep 3
# layout is RTL: matches tab in the middle, standings on the left, news on the right
adb shell input tap $((W/2)) $TABY
sleep 10
adb exec-out screencap -p > shots/03_matches.png
sleep 3
adb exec-out screencap -p > shots/03e_next_card_tick.png
# one small scroll: the late Premier League kickoffs
adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*45/100)) 250
sleep 3
adb exec-out screencap -p > shots/03d_matches_epl.png
adb shell input swipe $((W/2)) $((H*45/100)) $((W/2)) $((H*80/100)) 250
sleep 2
# yesterday: finished matches show the final score
adb shell input tap $((W*86/100)) $CHIPY
sleep 8
adb exec-out screencap -p > shots/03c_matches_yesterday.png
adb shell input tap $((W*62/100)) $CHIPY
sleep 6
# scroll to the bottom of today's list for the Arab/African sections and live rows
for i in 1 2 3 4 5 6 7; do adb shell input swipe $((W/2)) $((H*82/100)) $((W/2)) $((H*18/100)) 200; sleep 1; done
sleep 2
adb exec-out screencap -p > shots/03b_matches_scrolled.png
tap_ui @tab2 || adb shell input tap $((W/6)) $TABY
sleep 9
adb exec-out screencap -p > shots/04_standings.png
tap_ui @tab0 || adb shell input tap $((W*5/6)) $TABY
sleep 5
adb shell input tap $((W/2)) $((H*35/100))
sleep 14
adb exec-out screencap -p > shots/05_article.png
adb shell input keyevent KEYCODE_BACK
sleep 3
adb exec-out screencap -p > shots/06_news_a.png
sleep 9
adb exec-out screencap -p > shots/07_news_b.png
# ---- notifications: favourite team + alerts on, then a real alert with the app in the background ----
tap_ui @tab1 || adb shell input tap $((W/2)) $TABY
sleep 3
tap_ui @favChip || true
sleep 2
adb exec-out screencap -p > shots/08_fav_dialog.png
tap_ui "الأهلي" || true
sleep 1
tap_ui "تم" || true
sleep 2
tap_ui @bellChip || true
sleep 2
adb shell uiautomator dump /sdcard/ui_nd.xml >/dev/null 2>&1
adb pull /sdcard/ui_nd.xml shots/ui_notif_dialog.xml >/dev/null 2>&1
adb exec-out screencap -p > shots/09_notif_dialog.png
tap_ui "تشغيل الإشعارات" || true
sleep 7
tap_ui @bellChip || true
sleep 2
adb exec-out screencap -p > shots/09b_notif_dialog_on.png
tap_ui "اختبار إشعار دلوقتي" || true
sleep 2
adb shell input keyevent KEYCODE_HOME
sleep 18
adb shell cmd statusbar expand-notifications >/dev/null 2>&1 || true
sleep 3
adb exec-out screencap -p > shots/10_notification_shade.png
adb shell dumpsys notification --noredact > shots/notif.txt 2>/dev/null || true
adb shell dumpsys activity services app.mahmoud.kora > shots/service.txt 2>/dev/null || true
echo "NOTIF_LINES=$(grep -c 'pkg=app.mahmoud.kora' shots/notif.txt || true)"
grep -E 'pkg=app.mahmoud.kora|android.title=|android.text=' shots/notif.txt | head -12 || true
adb shell input keyevent KEYCODE_BACK

adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
adb logcat -d -s Kora:V > shots/logcat_app.txt 2>/dev/null || true

echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -30 shots/logcat.txt || true
