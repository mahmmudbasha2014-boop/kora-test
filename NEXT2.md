# Full competition coverage (parent 18:17 Dec 5)

Required: every competition that matters to an Egyptian user, each with its crest
and its full schedule in "جدول البطولات", and a clear "مفيش مباريات متجدولة" state
instead of an empty screen.

Competition ids verified in the 365scores competitions list (langId=27):
- Egypt: 552 الدوري المصري, 553 كأس مصر, 5595 كأس السوبر المصري, 7808 كأس الرابطة المصرية
- Africa: 624 دوري أبطال أفريقيا, 627 الكونفدرالية الأفريقية, 5581 كأس السوبر الأفريقي,
  588 تصفيات كأس أمم إفريقيا
- Europe: 7 إنجلترا, 11 إسبانيا, 17 إيطاليا, 25 ألمانيا, 35 فرنسا, 572 أبطال أوروبا,
  573 الدوري الأوروبي, 7685 دوري المؤتمر الأوروبي, 472 كأس السوبر الأوروبي
- Saudi: 649 الدوري السعودي
- World: 645 تصفيات كأس العالم إفريقيا, 5930 كأس العالم

## Implementation notes
1. Teams.MATCH_COMPS: replace the current 14 with this list (keep the Arabic name and
   the group label: مصري / أفريقي / أوروبي / عربي / عالمي).
2. MatchRepo.matches() currently loops one request per competition. With ~20 comps
   that is 20 requests per day load. Switch to ONE request:
   games/?...&competitions=552,553,...&startDate=X&endDate=X
   The response has a `competitions` array and each game carries `competitionId`;
   map the id to the Arabic name/group from Teams.MATCH_COMPS.
3. CompLogos already caches crest versions from the same competitions call.
4. FixturesActivity: chips come from Teams.MATCH_COMPS, so all comps appear; the
   empty state already says "مفيش مباريات متجدولة في <name> دلوقتي" - keep it and make
   sure a competition with zero fixtures still shows its crest in the header.
5. Verify tomorrow (6 Dec) shows الأهلي × كارا (627, 18:00) and حوريا × بيراميدز (624, 18:00).

## Status
v1.10 (commit 3db16eb6, run 47540696830) already adds 627/5581/5595, competition
crests, the letter fallback behind crests and the chevron fix. It needs the emulator
screenshot check and the Drive upload. The full-coverage list above is the next build
(v1.11) on top of it.
