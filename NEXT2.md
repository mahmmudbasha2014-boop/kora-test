# v1.11 built + pushed 18:26 Dec 5 (commit a8160948, run 47542058568)

Local APK: build/kora-1.11-release.apk (versionCode 14, versionName 1.11), signed
with keys/kora-release.jks. Verified locally: the combined games call for 6 Dec
returns 23 games across 7 competitions in ONE request.

Changes:
- Teams.MATCH_COMPS now has 20 competitions (Egypt: 552,553,5595,7808; Africa:
  624,627,5581,588; Europe: 572,573,7685,472,7,11,17,25,35; Saudi 649; World: 645,5930)
  plus Teams.allCompIds(), compName(id), compGroup(id).
- MatchRepo.matches() now does ONE games request for all competitions instead of 20,
  and maps each game by its competitionId.
- CompLogos gives every competition its crest; FixturesActivity lists all 20 chips
  and shows "مفيش مباريات متجددة في <name> دلوقتي" when a competition has none.

To verify in run 47542058568: 03j_tomorrow2.png still shows الأهلي × كارا in the
Confederation, 03g_fixtures.png shows the longer chip strip, logcat_app.txt has no
FATAL and no "365 all-comps fail" line. Then upload build/kora-1.11-release.apk over
Drive file 1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7 and report.

## v1.11 DELIVERED 18:40 Dec 5
Uploaded over the Drive file. 20 competitions, single games request, competition
crests, per-competition empty state. Emulator run 47542058568: 0 FATAL, no
"all-comps fail", tomorrow = 23 matches with the African competitions first.
Last test-script push 317d16d4 adds a small scroll so 03j_tomorrow2.png captures the
Confederation rows (الأهلي × كارا) in v1.11 itself - grab that screenshot if it lands.
