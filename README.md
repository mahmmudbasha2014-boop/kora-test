# أخبار الكورة (kora-app)

Personal Arabic football app for Mahmoud: Egyptian and world football news, matches by day
(yesterday / today / tomorrow, Cairo time), and league tables.

## Data sources (all free)
- News (Egypt): Youm7 sport RSS `https://www.youm7.com/rss/SectionRss?SectionID=298`
- News (world): Google News RSS Arabic queries
- Matches: api-football (API-Sports) free plan `fixtures?date=` + ESPN public scoreboard JSON
  for eng.1 / esp.1 / ita.1 / ger.1 / fra.1 / uefa.champions
- Tables: ESPN standings for the six international leagues; Wikipedia season page for the
  Egyptian Premier League (no free feed covers it)

## Build
No Gradle. `ci_build.sh` uses aapt2 + javac + d8 + zipalign + apksigner from the Android SDK
(the same pipeline as his other apps). `.github/workflows/emulator.yml` builds, runs the app
on an emulator and uploads screenshots.

## Known limits
- api-football free plan: 100 requests/day, no current-season standings, date feed only
  returns the immediate window, so Egyptian league fixtures appear only when they fall inside it.
- Egyptian table comes from Wikipedia and can lag a day behind.
- Club logos are not used; teams show Arabic initials/names.
