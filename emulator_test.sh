#!/bin/bash
set -uo pipefail
PKG=app.mahmoud.kora
mkdir -p shots
adb shell settings put global window_animation_scale 0 || true
adb install -r build/kora-ci.apk || exit 1
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 2
adb exec-out screencap -p > shots/00_loading.png
sleep 14
SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
echo "SCREEN ${W}x${H}"
TABY=$((H-30))

# tap a view by its exact visible text (chip, tab, button)
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local XY
  XY=$(python3 - "$1" <<'PY'
import re, sys
want = sys.argv[1]
try:
    s = open('/tmp/ui.xml', encoding='utf-8', errors='replace').read()
except Exception:
    sys.exit(0)
for tag in re.findall(r'<node[^>]*>', s):
    mt = re.search(r'text="([^"]*)"', tag)
    md = re.search(r'content-desc="([^"]*)"', tag)
    mb = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if not mb:
        continue
    label = (mt.group(1) if mt else '').strip()
    desc = (md.group(1) if md else '').strip()
    if label == want or desc == want:
        x = (int(mb.group(1)) + int(mb.group(3))) // 2
        y = (int(mb.group(2)) + int(mb.group(4))) // 2
        print(x, y)
        break
PY
)
  if [ -n "$XY" ]; then
    adb shell input tap $XY
    echo "tapped '$1' at $XY"
    return 0
  fi
  echo "NOT FOUND: '$1'"
  return 1
}

adb exec-out screencap -p > shots/01_news.png

tap_text "عالمي"
sleep 9
adb exec-out screencap -p > shots/02_world.png

tap_text "انتقالات"
sleep 11
adb exec-out screencap -p > shots/02b_transfers.png
adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) 250
sleep 2
adb exec-out screencap -p > shots/02c_transfers2.png

# goal alerts: switch them on from the bell in the header
tap_text "تنبيهات الأهداف"
sleep 6
adb exec-out screencap -p > shots/02d_alerts_on.png
adb shell dumpsys notification --noredact > shots/notif.txt 2>/dev/null || true
grep -c "app.mahmoud.kora" shots/notif.txt > shots/notif_count.txt 2>/dev/null || echo 0 > shots/notif_count.txt
echo "NOTIFICATIONS $(cat shots/notif_count.txt)"
adb shell cmd statusbar expand-notifications >/dev/null 2>&1 || true
sleep 3
adb exec-out screencap -p > shots/02e_notification_shade.png
adb shell cmd statusbar collapse >/dev/null 2>&1 || true
sleep 2

tap_text "المباريات"
sleep 10
adb exec-out screencap -p > shots/03_matches.png

# open a match card: full match page with the live minute, event feed and league position
open_detail() {
  for y in 33 38 43 48 54; do
    adb shell input tap $((W/2)) $((H*y/100))
    sleep 5
    if adb shell dumpsys window 2>/dev/null | grep -q "MatchDetailActivity"; then return 0; fi
  done
  return 1
}
if open_detail; then
  sleep 3
  adb exec-out screencap -p > shots/03e_match_detail.png
  adb shell input swipe $((W/2)) $((H*78/100)) $((W/2)) $((H*25/100)) 250
  sleep 2
  adb exec-out screencap -p > shots/03f_match_detail2.png
  adb shell input keyevent KEYCODE_BACK
  sleep 4
fi

tap_text "أمس"
sleep 8
adb exec-out screencap -p > shots/03c_matches_yesterday.png
tap_text "النهاردة"
sleep 7
for i in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*82/100)) $((W/2)) $((H*18/100)) 200; sleep 1; done
sleep 2
adb exec-out screencap -p > shots/03b_matches_scrolled.png

tap_text "بكرة"
sleep 13
adb exec-out screencap -p > shots/03i_tomorrow.png
for i in 1 2; do adb shell input swipe $((W/2)) $((H*82/100)) $((W/2)) $((H*20/100)) 220; sleep 1; done
sleep 2
adb exec-out screencap -p > shots/03j_tomorrow2.png
for i in 1 2; do adb shell input swipe $((W/2)) $((H*82/100)) $((W/2)) $((H*20/100)) 220; sleep 1; done
sleep 2
adb exec-out screencap -p > shots/03k_tomorrow3.png
sleep 1

tap_text "جدول البطولات"
sleep 14
adb exec-out screencap -p > shots/03g_fixtures.png
adb shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) 250
sleep 2
adb exec-out screencap -p > shots/03h_fixtures2.png
adb shell input keyevent KEYCODE_BACK
sleep 3

tap_text "الترتيب"
sleep 9
adb exec-out screencap -p > shots/04_standings.png

tap_text "الأخبار"
sleep 6
adb shell input tap $((W/2)) $((H*35/100))
sleep 13
adb exec-out screencap -p > shots/05_article.png
adb shell input keyevent KEYCODE_BACK
sleep 4
adb exec-out screencap -p > shots/06_news_a.png

adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
adb logcat -d -s Kora:V > shots/logcat_app.txt 2>/dev/null || true
echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -30 shots/logcat.txt || true
