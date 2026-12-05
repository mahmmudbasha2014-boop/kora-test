# v1.9 work note (approved by parent 5:11 PM Dec 5)

Parent approved the full plan. Deliver as ONE version on the same Drive file
(1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7), versionCode 12, name 1.9, including the
v1.8 player-name fix that is already in the source.

## Scope
1. Team logos everywhere: matches list + match detail + standings.
   URL: https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco/v{VERSION}/Competitors/{ID}
   VERSION = competitor.imageVersion, ID = competitor.id. Verified PNG 200.
   Standings rows carry competitor.id + imageVersion (verified, Pyramids 22143 v2).
   Cache logos on disk (files dir) so the same logo is fetched once.
2. Full schedule per competition: every one of the 9 comps shows its complete
   fixture list, not a snippet. games/ endpoint accepts ranges up to ~1 month
   (43 games for comp 7 over 06-31/12); chunk per month. Egyptian league has
   fixtures from 8 Dec (round 1). 7808 = Egyptian League Cup, 8 games in Dec.
   553 (Egypt Cup) returned 0 for December: confirm no fixtures are scheduled,
   do not ship an empty screen that looks broken.
3. TV channel per match from yallakora matches-center HTML scrape:
   https://www.yallakora.com/matches-center/  ->  <div class="channel icon-channel">beIN SPORTS 2</div>
   Key by team names + kickoff. If the scrape fails or the match is not found,
   HIDE the channel line; never block the match row.
4. Stadium from 365scores game detail `venue.name` (Arabic, verified:
   "استاد السويس الجديد", capacity 19676).
5. Referee from game detail `officials[0].name` when present, shown as-is in
   English (do not transliterate). Only some games have it (European yes,
   Egyptian league no) - hide the row when missing.
6. Countdown to the next kickoff on the matches tab (client-side from startTime).
7. Match cards redesigned: home logo + name, away logo + name, time/score.
No commentator line anywhere (no free structured source).

## State
- Source: /home/sandbox/kora-app. Build: ci_build.sh with explicit PATH
  (/home/sandbox/jdk-17.0.21.1+2/bin first; JAVA_HOME export alone did NOT put
  javac on PATH). Sign with keys/kora-release.jks, pass keys/pass.txt.
- Push: python3 /tmp/push_generic.py /home/sandbox/kora-app kora-test "<msg>"
  -> triggers the emulator workflow. GitHub API needs
  -H "User-Agent: kora-build" or single-repo reads return 404.
- v1.8 (name fix) built + pushed; CI run 47534563909 was in progress at 5:11 PM.
  Check its shots for the corrected "أليكسيس ماك أليستر" before shipping.
