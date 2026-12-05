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

/**
 * Matches for a given day: api-football date feed (covers Egyptian league when it plays)
 * plus ESPN scoreboards for the six international leagues.
 */
public class MatchRepo {

    public static final String API_KEY = "";
    private static final String API = "https://v3.football.api-sports.io/fixtures";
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
        if (!force && at != null && System.currentTimeMillis() - at < 3 * 60 * 1000L) {
            return cache.get(date);
        }
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        try {
            out.addAll(fromApi(date));
        } catch (Exception ignored) {
        }
        for (String[] pair : Teams.ESPN) {
            try {
                out.addAll(fromEspn(pair[0], pair[1], date));
            } catch (Exception ignored) {
            }
        }
        Collections.sort(out, new Comparator<Models.MatchItem>() {
            public int compare(Models.MatchItem a, Models.MatchItem b) {
                int la = indexOf(a.leagueId), lb = indexOf(b.leagueId);
                if (la != lb) return la - lb;
                return Long.compare(a.kickoff, b.kickoff);
            }
        });
        cache.put(date, out);
        cacheAt.put(date, System.currentTimeMillis());
        return out;
    }

    private static int indexOf(int leagueId) {
        for (int i = 0; i < Teams.LEAGUE_IDS.length; i++) if (Teams.LEAGUE_IDS[i] == leagueId) return i;
        return 99;
    }

    private static List<Models.MatchItem> fromApi(String date) throws Exception {
        Map<String, String> h = new HashMap<String, String>();
        h.put("x-apisports-key", API_KEY);
        String body = Net.get(API + "?date=" + date, h);
        JSONArray arr = new JSONObject(body).optJSONArray("response");
        List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject f = arr.optJSONObject(i);
            if (f == null) continue;
            JSONObject lg = f.optJSONObject("league");
            int lid = lg != null ? lg.optInt("id") : 0;
            if (Teams.leagueName(lid) == null) continue;
            Models.MatchItem m = new Models.MatchItem();
            m.leagueId = lid;
            m.leagueName = Teams.leagueName(lid);
            JSONObject teams = f.optJSONObject("teams");
            JSONObject home = teams != null ? teams.optJSONObject("home") : null;
            JSONObject away = teams != null ? teams.optJSONObject("away") : null;
            m.home = home != null ? home.optString("name") : "";
            m.away = away != null ? away.optString("name") : "";
            m.homeAr = Teams.ar(m.home);
            m.awayAr = Teams.ar(m.away);
            JSONObject goals = f.optJSONObject("goals");
            if (goals != null && !goals.isNull("home")) m.homeScore = goals.optInt("home", -1);
            if (goals != null && !goals.isNull("away")) m.awayScore = goals.optInt("away", -1);
            JSONObject fx = f.optJSONObject("fixture");
            if (fx != null) {
                String ds = fx.optString("date");
                m.kickoff = iso(ds);
                JSONObject st = fx.optJSONObject("status");
                if (st != null) {
                    m.status = st.optString("short");
                    m.statusLong = st.optString("long");
                    m.elapsed = st.isNull("elapsed") ? -1 : st.optInt("elapsed", -1);
                }
            }
            m.live = isLive(m.status);
            m.finished = isFinished(m.status);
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
            m.leagueName = Teams.leagueName(lid);
            m.kickoff = iso(e.optString("date"));
            JSONObject st = e.optJSONObject("status");
            JSONObject type = st != null ? st.optJSONObject("type") : null;
            if (type != null) {
                m.status = type.optString("state");
                m.statusLong = type.optString("shortDetail");
                m.finished = type.optBoolean("completed");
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
            m.live = "in".equals(m.status);
            if (m.live && m.statusLong != null) m.elapsed = minutes(m.statusLong);
            out.add(m);
        }
        return out;
    }

    private static int minutes(String s) {
        try {
            StringBuilder d = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') d.append(c);
                else if (d.length() > 0) break;
            }
            return d.length() > 0 ? Integer.parseInt(d.toString()) : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private static boolean isLive(String s) {
        if (s == null) return false;
        return s.equals("1H") || s.equals("2H") || s.equals("HT") || s.equals("ET") || s.equals("P")
                || s.equals("LIVE") || s.equals("BT") || s.equals("PEN");
    }

    private static boolean isFinished(String s) {
        if (s == null) return false;
        return s.equals("FT") || s.equals("AET") || s.equals("PEN") || s.equals("AWD") || s.equals("WO");
    }

    /** Parses ESPN's "2026-12-05T12:30Z" and api-football's "...:00+02:00" shapes. */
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
