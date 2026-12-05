# v1.9 state (17:41 Dec 5)

Built: build/kora-1.9-release.apk (versionCode 12, versionName 1.9), signed with
keys/kora-release.jks (cert 28d391bf...). Source pushed to kora-test.

## Already verified on the emulator (run 47536541145, screenshots /tmp/s21)
- Team crests on every match card (matches list) - confirmed visually.
- TV channel line from the yallakora scrape: "beIN SPORTS 1", "beIN SPORTS 2" under
  the kickoff time - confirmed. Note: yallakora blocks this sandbox's IP (403) but
  the GitHub runner can reach it.
- Countdown line: "المباراة الجاية: X × Y — بعد 34:30", ticks every second - confirmed.
- No FATAL in logcat.

## Still to verify
1. FixturesActivity ("جدول البطولات", full fixture list per competition).
   Latest run launched it directly with:
   adb shell am start -n app.mahmoud.kora/.FixturesActivity
   (pushed as e4792e3d). Check shots/03g_fixtures.png and 03h_fixtures2.png.
   The chip in the day strip is partly off-screen, so tapping by text failed.
2. Standings crests (shots/04_standings.png) - the earlier run's shot showed the
   launcher because the app had been closed; re-check in the new run.
3. Match detail page: channel row + stadium + referee (03e/03f).

## Then
- Upload build/kora-1.9-release.apk over Drive file 1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7
  with `tools google-drive update --file-id ... --file-path ... --mime-type application/vnd.android.package-archive`.
- Report to main: what changed, emulator-tested, Drive link, screenshots.

## API note
GitHub API on this sandbox is flaky (intermittent 404 on /actions endpoints).
Always send -H "User-Agent: kora-build". Artifact zip: first GET the
/repos/.../actions/artifacts/<id>/zip without -L to capture the 302 location,
then curl -L that blob URL without the auth header. List artifacts with
/repos/.../actions/artifacts?per_page=6 to find the newest shots id.
