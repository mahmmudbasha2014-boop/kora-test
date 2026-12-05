# v1.10 built and pushed (18:12 Dec 5) - needs emulator verification, then Drive upload

Local APK: build/kora-1.10-release.apk (versionCode 13, versionName 1.10), signed
with keys/kora-release.jks (cert 28d391bf...). Pushed as commit 3db16eb6; the
emulator run is 47540696830.

## What it adds (user complaint: African competitions missing)
- Teams.MATCH_COMPS now also has 627 الكونفدرالية الأفريقية, 5581 كأس السوبر
  الأفريقي, 5595 كأس السوبر المصري. Tomorrow 6 Dec: الأهلي × كارا 18:00 in 627,
  حوريا × بيراميدز 18:00 in 624 (verified from the feed).
- Competition crests in the league header rows (CompLogos fetches the competitions
  list once, Logos.competition builds .../v{ver}/Competitions/{id}).
- Crest fallback: a gold letter circle sits behind every team crest, so a failed
  image never leaves an empty box.
- Card chevron changed from "❮" to "‹" (Xiaomi fonts may render the old glyph as a
  big orange emoji; the user's screenshot showed a giant arrow near the countdown).

## Verify in run 47540696830
- shots/03i_tomorrow.png must show الأهلي × كارا (Confederation) with crests.
- shots/03_matches.png for the chevron and crest fallback.
- logcat_app.txt: no FATAL.

## Then
Upload build/kora-1.10-release.apk over Drive file 1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7
and report to main with 03i_tomorrow.png attached.

## Still open (low priority)
Mac Allister still renders the feed spelling in transfers; a debug build that logs
the raw name under the Kora tag was pushed earlier (78f41e60) but its logcat was
never read. Check logcat_app.txt for "raw=[" lines in any run's artifact.
