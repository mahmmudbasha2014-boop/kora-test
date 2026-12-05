# v1.9 DELIVERED (18:04 Dec 5) - one open bug

Drive file updated (same id 1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7) with
build/kora-1.9-release.apk (versionCode 12, versionName 1.9), cert 28d391bf...
Verified on emulator (run 578621c9, 0 FATAL): crests on match cards + standings
(names now one line), TV channel from yallakora, countdown, fixtures screen
(123 matches for the Egyptian league, grouped by round).

## OPEN BUG: Mac Allister name still shows the feed spelling
The transfers row still reads "اليكسيس ماك اليستر" although:
- the feed string is byte-identical to the FIX key (verified: 18 chars,
  U+0627 U+0644 U+064A ... from transfers/?competitions=552,7 -> athletes[].name)
- PlayersAr.fix is called at TransfersRepo.java:98 and the adapter prints it.player
- the pushed repo source contains FIX/FIXN/FIXK/byTokens/byFragment (verified)
- a standalone JVM test returns the corrected name for the exact key

So the value reaching the TextView is not the one being fixed. Next step: build a
debug APK that logs the raw string (Log.i("Kora","raw=[" + pl + "] cp=" + dump))
inside TransfersRepo before the fix, push, then read the CI logcat artifact
(logcat_app.txt) to see the actual runtime bytes. Do NOT claim it fixed until the
screenshot shows "أليكسيس ماك أليستر".

## Build/push reminders
- Build: export PATH=/home/sandbox/jdk-17.0.21.1+2/bin:/home/sandbox/sdk/build-tools/34.0.0:$PATH
  ANDROID_HOME=/home/sandbox/sdk VERSION_CODE=12 VERSION_NAME=1.9 ./ci_build.sh
- Sign: apksigner --ks keys/kora-release.jks (pass in keys/pass.txt)
- Push: python3 /tmp/push_generic.py /home/sandbox/kora-app kora-test "<msg>"
- GitHub API: -H "User-Agent: kora-build"; /actions endpoints 404 intermittently,
  retry. Artifact zip: capture the 302 without -L, then curl -L the blob URL.
