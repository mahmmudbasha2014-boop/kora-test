package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/** Every match of one day: Arabic names and Cairo times from 365scores, ESPN as fallback. */
public class MatchRepo {

    private static final String G365 =
            "https://webws.365scores.com/web/games/?appTypeId=5&langId=27&timezoneName=Africa/Cairo&competitions=";
    private static final String ESPN = "https://site.api.espn.com/apis/site/v2/sports/soccer/";

    private static final Map<String, List<Models.MatchItem>> cache = new HashMap<String, List<Models.MatchItem>>();
    private static final Map<String, Long> cacheAt = new HashMap<String, Long>();

    public static String day(int offset) {
        Calendar c = Calendar.getInstance(Ui.CAIRO);
        c.add(Calendar.DAY_OF_MONTH, offset);
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(Ui.CAIRO);
        return f.format(c.getTime());
    }

    public static long dayMillis(int offset) {
        Calendar c = Calendar.getInstance(Ui.CAIRO);
        c.add(Calendar.DAY_OF_MONTH, offset);
        return c.getTimeInMillis();
    }

    public static List<Models.MatchItem> matches(String date, boolean force) throws Exception {
        Long at = cacheAt.get(date);
        if (!force && at != null && System.currentTimeMillis() - at < 2 * 60 * 1000L) {
            return cache.get(date);
        }
        CompLogos.ensure();
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        String d = date.substring(8, 10) + "/" + date.substring(5, 7) + "/" + date.substring(0, 4);
        String url = G365 + Teams.allCompIds() + "&startDate=" + d + "&endDate=" + d;
        try {
            JSONObject root = new JSONObject(Net.get(url));
            JSONArray games = root.optJSONArray("games");
            if (games != null) {
                for (int i = 0; i < games.length(); i++) {
                    JSONObject g = games.optJSONObject(i);
                    if (g == null) continue;
                    int lid = g.optInt("competitionId", 0);
                    String nm = Teams.compName(lid);
                    if (nm == null) continue;
                    Models.MatchItem m = parse(g, lid, nm);
                    if (m == null) continue;
                    m.group = Teams.compGroup(lid);
                    out.add(m);
                }
            }
        } catch (Exception e) {
            android.util.Log.w("Kora", "365 all-comps fail: " + e);
        }
        if (out.isEmpty()) {
            android.util.Log.w("Kora", "source returned no matches for " + date);
        }
        if (day(0).equals(date)) Channels.fill(out);
        int latin = 0;
        for (Models.MatchItem m : out) {
            if (hasLatin(m.homeAr) || hasLatin(m.awayAr)) latin++;
        }
        if (latin > 0) android.util.Log.w("Kora", "latin names left: " + latin);
        Collections.sort(out, new Comparator<Models.MatchItem>() {
            public int compare(Models.MatchItem a, Models.MatchItem b) {
                int la = compOrder(a.leagueId), lb = compOrder(b.leagueId);
                if (la != lb) return la - lb;
                return Long.compare(a.kickoff, b.kickoff);
            }
        });
        cache.put(date, out);
        cacheAt.put(date, System.currentTimeMillis());
        android.util.Log.i("Kora", "matches " + date + ": " + out.size());
        return out;
    }

    private static int compOrder(int id) {
        for (int i = 0; i < Teams.MATCH_COMPS.length; i++) {
            if (Integer.parseInt(Teams.MATCH_COMPS[i][0]) == id) return i;
        }
        return 99;
    }

    private static List<Models.MatchItem> from365(String id, String nameAr, String group, String date)
            throws Exception {
        String url = G365 + id + "&startDate=" + date + "&endDate=" + date;
        return fetch(url, Integer.parseInt(id), nameAr, group);
    }

    /** One competition over a date range, grouped by round: the full fixture list. */
    public static List<Models.MatchItem> range(String id, String nameAr, String from, String to)
            throws Exception {
        String url = G365 + id + "&startDate=" + from + "&endDate=" + to;
        return fetch(url, Integer.parseInt(id), nameAr, "");
    }

    private static List<Models.MatchItem> fetch(String url, int lid, String nameAr, String group)
            throws Exception {
        JSONObject root = new JSONObject(Net.get(url));
        JSONArray games = root.optJSONArray("games");
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        if (games == null) return out;
        for (int i = 0; i < games.length(); i++) {
            JSONObject g = games.optJSONObject(i);
            if (g == null) continue;
            Models.MatchItem m = parse(g, lid, nameAr);
            if (m == null) continue;
            String rn = g.optString("roundName");
            m.group = group.length() > 0 ? group : (rn != null && rn.length() > 0 ? rn : nameAr);
            out.add(m);
        }
        return out;
    }

    /** The source's halftime wording, in the languages the feed speaks. */
    public static boolean isBreakText(String s) {
        if (s == null) return false;
        String t = s.trim();
        return t.equals("\u0634\u0648\u0637") || t.equals("\u0627\u0633\u062a\u0631\u0627\u062d\u0629")
                || t.equalsIgnoreCase("Half Time") || t.equalsIgnoreCase("Half-Time")
                || t.equalsIgnoreCase("HT") || t.equalsIgnoreCase("Break");
    }

    private static Models.MatchItem parse(JSONObject g, int lid, String nameAr) {
        JSONObject h = g.optJSONObject("homeCompetitor");
        JSONObject a = g.optJSONObject("awayCompetitor");
        if (h == null || a == null) return null;
        Models.MatchItem m = new Models.MatchItem();
        m.leagueId = lid;
        m.leagueName = nameAr;
        m.leagueLogo = CompLogos.url(lid);
        m.home = h.optString("name");
        m.away = a.optString("name");
        m.homeAr = Teams.arabize(m.home);
        m.awayAr = Teams.arabize(m.away);
        double hs = h.optDouble("score", -1);
        double as = a.optDouble("score", -1);
        if (hs >= 0) m.homeScore = (int) hs;
        if (as >= 0) m.awayScore = (int) as;
        m.kickoff = iso(g.optString("startTime"));
        m.gameId = g.optLong("id", 0);
        m.homeId = h.optInt("id", 0);
        m.awayId = a.optInt("id", 0);
        m.homeLogo = Logos.team(m.homeId, h.optInt("imageVersion", 0));
        m.awayLogo = Logos.team(m.awayId, a.optInt("imageVersion", 0));
        m.timeUnconfirmed = unconfirmed(m.kickoff);
        int sg = g.optInt("statusGroup", 2);
        m.statusLong = g.optString("statusText");
        m.status = m.statusLong;
        m.live = sg == 3;
        m.finished = sg == 4 || sg == 5;
        // Halftime comes from the feed, not from a 45' guess: the feed stops the clock
        // (gameTimeAndStatusDisplayType 1) and calls the state «شوط» (statusId 7).
        m.breakTime = m.live && (g.optInt("gameTimeAndStatusDisplayType", 0) == 1 || isBreakText(m.statusLong));
        if (m.live) {
            android.util.Log.i("Kora", "live " + m.home + " x " + m.away
                    + " status=[" + m.statusLong + "] displayType=" + g.optInt("gameTimeAndStatusDisplayType", 0)
                    + " break=" + m.breakTime);
        }
        double gt = g.optDouble("gameTime", -1);
        m.elapsed = gt >= 0 ? (int) gt : -1;
        return m;
    }

    private static boolean hasLatin(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return true;
        }
        return false;
    }

    /** A kickoff we cannot trust: missing, or a bare-midnight placeholder for the date. */
    private static boolean unconfirmed(long kickoff) {
        if (kickoff <= 0) return true;
        java.util.Calendar c = java.util.Calendar.getInstance(Ui.CAIRO);
        c.setTimeInMillis(kickoff);
        return c.get(java.util.Calendar.HOUR_OF_DAY) == 0 && c.get(java.util.Calendar.MINUTE) == 0;
    }

    /** Parses ESPN's "2026-12-05T12:30Z" and 365scores' "...T14:30:00+02:00". */
    public static long iso(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.length() < 16) return 0;
        try {
            if (t.length() > 19 && (t.charAt(19) == '+' || t.charAt(19) == '-')) {
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
                f.setTimeZone(TimeZoneUTC());
                return f.parse(t).getTime();
            }
            if (t.endsWith("Z")) t = t.substring(0, t.length() - 1);
            if (t.length() > 19) t = t.substring(0, 19);
            SimpleDateFormat f = new SimpleDateFormat(
                    t.length() >= 19 ? "yyyy-MM-dd'T'HH:mm:ss" : "yyyy-MM-dd'T'HH:mm", Locale.US);
            f.setTimeZone(TimeZoneUTC());
            return f.parse(t).getTime();
        } catch (Exception ignored) {
            return 0;
        }
    }

    private static java.util.TimeZone TimeZoneUTC() {
        return java.util.TimeZone.getTimeZone("UTC");
    }
}
