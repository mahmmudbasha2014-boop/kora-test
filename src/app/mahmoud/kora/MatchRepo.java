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

    public static List<Models.MatchItem> matches(String date, boolean force) throws Exception {
        Long at = cacheAt.get(date);
        if (!force && at != null && System.currentTimeMillis() - at < 2 * 60 * 1000L) {
            return cache.get(date);
        }
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        String d = date.substring(8, 10) + "/" + date.substring(5, 7) + "/" + date.substring(0, 4);
        for (String[] comp : Teams.MATCH_COMPS) {
            try {
                out.addAll(from365(comp[0], comp[1], comp[2], d));
            } catch (Exception e) {
                android.util.Log.w("Kora", "365 " + comp[1] + " fail: " + e);
            }
        }
        if (out.isEmpty()) {
            android.util.Log.w("Kora", "365 empty, falling back to ESPN");
            for (String[] pair : Teams.ESPN) {
                try {
                    out.addAll(fromEspn(pair[0], pair[1], date));
                } catch (Exception ignored) {
                }
            }
        }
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
        JSONObject root = new JSONObject(Net.get(url));
        JSONArray games = root.optJSONArray("games");
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        if (games == null) return out;
        int lid = Integer.parseInt(id);
        for (int i = 0; i < games.length(); i++) {
            JSONObject g = games.optJSONObject(i);
            if (g == null) continue;
            JSONObject h = g.optJSONObject("homeCompetitor");
            JSONObject a = g.optJSONObject("awayCompetitor");
            if (h == null || a == null) continue;
            Models.MatchItem m = new Models.MatchItem();
            m.leagueId = lid;
            m.leagueName = nameAr;
            m.group = group;
            m.home = h.optString("name");
            m.away = a.optString("name");
            m.homeAr = m.home;
            m.awayAr = m.away;
            double hs = h.optDouble("score", -1);
            double as = a.optDouble("score", -1);
            if (hs >= 0) m.homeScore = (int) hs;
            if (as >= 0) m.awayScore = (int) as;
            m.kickoff = iso(g.optString("startTime"));
            m.timeUnconfirmed = unconfirmed(m.kickoff);
            int sg = g.optInt("statusGroup", 2);
            m.statusLong = g.optString("statusText");
            m.live = sg == 3;
            m.finished = sg == 4 || sg == 5;
            double gt = g.optDouble("gameTime", -1);
            m.elapsed = gt >= 0 ? (int) gt : -1;
            out.add(m);
        }
        return out;
    }

    private static List<Models.MatchItem> fromEspn(String leagueId, String slug, String date) throws Exception {
        String body = Net.get(ESPN + slug + "/scoreboard?dates=" + date.replace("-", ""));
        JSONObject root = new JSONObject(body);
        JSONArray events = root.optJSONArray("events");
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        if (events == null) return out;
        int lid = Integer.parseInt(leagueId);
        for (int i = 0; i < events.length(); i++) {
            JSONObject e = events.optJSONObject(i);
            if (e == null) continue;
            Models.MatchItem m = new Models.MatchItem();
            m.leagueId = lid;
            m.leagueName = Teams.leagueName(lid) != null ? Teams.leagueName(lid) : "";
            m.group = "أوروبي";
            m.kickoff = iso(e.optString("date"));
            m.timeUnconfirmed = unconfirmed(m.kickoff);
            JSONObject st = e.optJSONObject("status");
            JSONObject type = st != null ? st.optJSONObject("type") : null;
            if (type != null) {
                m.finished = type.optBoolean("completed");
                m.live = "in".equals(type.optString("state"));
            }
            JSONArray comps = e.optJSONArray("competitions");
            if (comps != null && comps.length() > 0) {
                JSONArray cs = comps.optJSONObject(0).optJSONArray("competitors");
                if (cs != null) {
                    for (int j = 0; j < cs.length(); j++) {
                        JSONObject c = cs.optJSONObject(j);
                        String side = c.optString("homeAway");
                        JSONObject team = c.optJSONObject("team");
                        String name = team != null ? team.optString("displayName") : "";
                        int sc = c.optInt("score", -1);
                        if ("home".equals(side)) {
                            m.home = name;
                            m.homeScore = sc;
                        } else {
                            m.away = name;
                            m.awayScore = sc;
                        }
                    }
                }
            }
            m.homeAr = Teams.ar(m.home);
            m.awayAr = Teams.ar(m.away);
            out.add(m);
        }
        return out;
    }

    /** A kickoff we cannot trust: missing, or a bare-midnight placeholder for the date. */
    private static boolean unconfirmed(long kickoff) {
        if (kickoff <= 0) return true;
        java.util.Calendar c = java.util.Calendar.getInstance(Ui.CAIRO);
        c.setTimeInMillis(kickoff);
        return c.get(java.util.Calendar.HOUR_OF_DAY) == 0 && c.get(java.util.Calendar.MINUTE) == 0;
    }

    /** Parses ESPN's "2026-12-05T12:30Z" and 365scores' "...T14:30:00+02:00". */
    private static long iso(String s) {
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
