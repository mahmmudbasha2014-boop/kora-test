package app.mahmoud.kora;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The whole fixture list of one competition: 365scores caps a single games call at
 * about a month, so the season is pulled in 28-day slices and stitched together.
 */
public class FixtureRepo {

    private static final Map<Integer, List<Models.MatchItem>> cache =
            new HashMap<Integer, List<Models.MatchItem>>();
    private static final Map<Integer, Long> at = new HashMap<Integer, Long>();

    public static List<Models.MatchItem> fixtures(int compId, String nameAr, boolean force)
            throws Exception {
        Long t = at.get(compId);
        if (!force && t != null && System.currentTimeMillis() - t.longValue() < 30 * 60 * 1000L) {
            return cache.get(compId);
        }
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        Set<Long> seen = new HashSet<Long>();
        Calendar c = Calendar.getInstance(Ui.CAIRO);
        c.add(Calendar.DAY_OF_MONTH, -45);
        long endMs = System.currentTimeMillis() + 150L * 24 * 3600 * 1000L;
        int ok = 0;
        int tried = 0;
        while (c.getTimeInMillis() < endMs) {
            long s = c.getTimeInMillis();
            c.add(Calendar.DAY_OF_MONTH, 28);
            long e = Math.min(c.getTimeInMillis(), endMs);
            tried++;
            try {
                List<Models.MatchItem> part = MatchRepo.range(String.valueOf(compId), nameAr, dmY(s), dmY(e));
                ok++;
                for (int i = 0; i < part.size(); i++) {
                    Models.MatchItem m = part.get(i);
                    if (seen.add(Long.valueOf(m.gameId))) out.add(m);
                }
            } catch (Exception ex) {
                android.util.Log.w("Kora", "fixtures " + compId + " slice fail: " + ex);
            }
        }
        if (ok == 0 && tried > 0) throw new RuntimeException("fixtures unavailable");
        Collections.sort(out, new Comparator<Models.MatchItem>() {
            public int compare(Models.MatchItem a, Models.MatchItem b) {
                return Long.compare(a.kickoff, b.kickoff);
            }
        });
        cache.put(Integer.valueOf(compId), out);
        at.put(Integer.valueOf(compId), Long.valueOf(System.currentTimeMillis()));
        return out;
    }

    static String dmY(long ms) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        f.setTimeZone(Ui.CAIRO);
        return f.format(new java.util.Date(ms));
    }
}
