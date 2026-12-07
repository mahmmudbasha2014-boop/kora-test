# v1.15 shipped (6 Dec 20:18) - done and delivered

Drive file 1hjeaeGtAjfhNTT1nE7R2Lp5PXZ3u5nv7 holds kora-1.15-release.apk
(versionCode 18, versionName 1.15, cert 28d391bf...). Local: build/kora-1.15-release.apk.

## What v1.15 adds
- Halftime: a live match whose feed state is between the halves shows "استراحة"
  (gold chip) instead of "جارية الآن 45'". Source of truth, not a 45' guess:
  statusText == "شوط" / gameTimeAndStatusDisplayType == 1 (clock stopped) -> breakTime.
  Row chip (MatchAdapter), detail chip + state row (MatchDetailActivity).
- Build number under the title: "كورة مصر والعالم · v1.15" (MainActivity reads versionName).
- CI workflow now passes VERSION_CODE/VERSION_NAME, so emulator builds stop saying v1.1.

## Evidence
- Run 47681987974 (commit c2a41a26): FIND_BREAK=1, shots/03f_halftime.png shows
  يوفنتوس 0-1 أودينيزي with the استراحة chip. Sent to main.
- logcat: only يوفنتوس break=true; every other live match break=false. 0 FATAL.
- 03_matches.png in the same run shows the header version line.

## User feedback so far
- "تمام الصور بتظهر" (v1.13/v1.14 image work accepted).
- v1.14 featured next-match card: derby/big club/cup/favourite, importance first,
  featured match removed from the list below. Approved with the no-league-preference rule.

## Notes / next
- Emulator only; never tested on Mahmoud's Redmi Note 11.
- If a future change touches halftime again, keep reading statusId 7 /
  gameTimeAndStatusDisplayType 1; never infer from elapsed >= 45.
