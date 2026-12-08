#!/bin/bash
set -uo pipefail
PKG=app.mahmoud.kora
mkdir -p shots
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
# the emulator image pops the Google Assistant promo over the app; disable it so screenshots stay clean
adb shell pm disable-user --user 0 com.google.android.googlequicksearchbox >/dev/null 2>&1 || true
adb shell pm disable-user --user 0 com.google.android.apps.googleassistant >/dev/null 2>&1 || true
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
echo "INSTALLING ${APK:-build/kora-ci.apk}"
sha256sum "${APK:-build/kora-ci.apk}" || true
adb install -r "${APK:-build/kora-ci.apk}" || exit 1
adb logcat -c || true
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 3
adb exec-out screencap -p > shots/00_loading.png
sleep 13
SIZE=$(adb shell wm size | tr -d '\r' | sed -n 's/.*: //p' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}
echo "SCREEN ${W}x${H}"
adb exec-out screencap -p > shots/01_news.png

dump_texts() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  python3 - "$1" <<'PY'
import re,sys
try:
    s=open('/tmp/ui.xml',encoding='utf-8',errors='replace').read()
except Exception:
    print('NO_DUMP'); sys.exit(0)
texts=[t for t in re.findall(r'text="([^"]+)"',s) if t.strip()]
keys=['مبار','خبر','انتقال','بكرة','أمس','النهاردة','جدول']
hits=[t for t in texts if any(k in t for k in keys)]
print(sys.argv[1], '|', ' ~ '.join(hits[:10]) if hits else 'none')
PY
}

# bottom nav is RTL: الأخبار on the right, المباريات in the middle, الترتيب on the left
adb shell input tap $((W/2)) $((H-28))
sleep 13
adb exec-out screencap -p > shots/02_matches.png
dump_texts MATCHES
# scroll the matches list so live/halftime cards further down the leagues are visible
adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*35/100)) 300
sleep 3
adb exec-out screencap -p > shots/09_matches_scrolled.png
dump_texts MATCHES_SCROLLED
adb shell input swipe $((W/2)) $((H*70/100)) $((W/2)) $((H*35/100)) 300
sleep 3
adb exec-out screencap -p > shots/10_matches_scrolled2.png
dump_texts MATCHES_SCROLLED2
# chips row: swipe right to bring the first chip (جدول البطولات) into view
adb shell input swipe $((W*35/100)) $((H*17/100)) $((W*95/100)) $((H*17/100)) 350
sleep 2
adb exec-out screencap -p > shots/03_matches_chips_right.png
dump_texts CHIPS
adb shell input swipe $((W*95/100)) $((H*17/100)) $((W*35/100)) $((H*17/100)) 350
sleep 2
adb exec-out screencap -p > shots/04_matches_chips_left.png
# yesterday tab
adb shell input tap $((W*30/100)) $((H*17/100))
sleep 10
adb exec-out screencap -p > shots/05_matches_yesterday.png
dump_texts YESTERDAY
adb shell input keyevent KEYCODE_BACK >/dev/null 2>&1 || true
sleep 1
# news again (relaunch, so a system overlay cannot steal the screen), then transfers for the counter
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1 || true
sleep 9
adb exec-out screencap -p > shots/06_news_back.png
dump_texts NEWS
adb shell input tap $((W*42/100)) $((H*11/100))
sleep 10
adb exec-out screencap -p > shots/07_transfers.png
dump_texts TRANSFERS
# world news tab: 365scores stories, where a stale source photo shows the letter tile
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1 || true
sleep 8
adb shell input tap $((W*64/100)) $((H*19/100))
sleep 10
adb exec-out screencap -p > shots/08_news_world.png
dump_texts NEWS_WORLD
adb shell input tap $((W*85/100)) $((H*19/100))
sleep 4
adb logcat -d -s AndroidRuntime:E > shots/logcat.txt 2>/dev/null || true
echo "RESULT"
echo "fatal_count=$(grep -c 'FATAL EXCEPTION' shots/logcat.txt || true)"
adb shell dumpsys window | grep -m1 mCurrentFocus || true
tail -20 shots/logcat.txt || true
