package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One match in full: live minute, event feed, venue, referee. 365scores, keyless. */
public class GameRepo {

    private static final String G =
            "https://webws.365scores.com/web/game/?appTypeId=5&langId=27&timezoneName=Africa/Cairo&gameId=";

    public static class Ev {
        public String minute = "";
        public String type = "";
        public String player = "";
        public boolean home = false;
        public boolean major = false;
    }

    public static class Detail {
        public long id = 0;
        public int leagueId = 0;
        public String league = "";
        public String round = "";
        public String home = "";
        public String away = "";
        public int homeId = 0;
        public int awayId = 0;
        public int hs = -1;
        public int as = -1;
        public String status = "";
        public int group = 2;
        public String minute = "";
        public boolean breakTime = false;
        public long kickoff = 0;
        public String venue = "";
        public String referee = "";
        public String channel = "";
        public final List<Ev> events = new ArrayList<Ev>();

        public boolean live() {
            return group == 3;
        }

        public boolean finished() {
            return group == 4 || group == 5;
        }
    }

    private static final Map<Long, Detail> cache = new HashMap<Long, Detail>();
    private static final Map<Long, Long> cacheAt = new HashMap<Long, Long>();

    public static Detail load(long gameId, int leagueId, boolean force) throws Exception {
        Detail old = cache.get(gameId);
        Long at = cacheAt.get(gameId);
        long ttl = old != null && old.live() ? 20000L : 5 * 60 * 1000L;
        if (!force && old != null && at != null && System.currentTimeMillis() - at < ttl) return old;
        Detail d = parse(gameId, leagueId);
        cache.put(gameId, d);
        cacheAt.put(gameId, System.currentTimeMillis());
        return d;
    }

    private static Detail parse(long gameId, int leagueId) throws Exception {
        JSONObject root = new JSONObject(Net.get(G + gameId + "&withEvents=true"));
        JSONObject g = root.optJSONObject("game");
        if (g == null) throw new RuntimeException("no game");
        Detail d = new Detail();
        d.id = gameId;
        d.leagueId = leagueId > 0 ? leagueId : g.optInt("competitionId", 0);
        String ln = Teams.leagueName(d.leagueId);
        d.league = ln != null ? ln : g.optString("competitionDisplayName");
        String rn = g.optString("roundName");
        int rnum = g.optInt("roundNum", 0);
        d.round = (rn.length() > 0 && rnum > 0) ? rn + " " + rnum : rn;

        JSONObject h = g.optJSONObject("homeCompetitor");
        JSONObject a = g.optJSONObject("awayCompetitor");
        if (h != null) {
            d.home = Teams.arabize(h.optString("name"));
            d.homeId = h.optInt("id", 0);
            double s = h.optDouble("score", -1);
            if (s >= 0) d.hs = (int) s;
        }
        if (a != null) {
            d.away = Teams.arabize(a.optString("name"));
            d.awayId = a.optInt("id", 0);
            double s = a.optDouble("score", -1);
            if (s >= 0) d.as = (int) s;
        }
        d.group = g.optInt("statusGroup", 2);
        d.status = g.optString("statusText");
        d.minute = g.optString("gameTimeDisplay");
        d.breakTime = d.group == 3 && (g.optInt("statusId", 0) == 7
                || g.optInt("gameTimeAndStatusDisplayType", 0) == 1
                || MatchRepo.isBreakText(d.status));
        d.kickoff = MatchRepo.iso(g.optString("startTime"));
        d.channel = Channels.one(d.home, d.away);

        JSONObject v = g.optJSONObject("venue");
        if (v != null) d.venue = v.optString("name");

        // Referees arrive in English; only show a name the app can render in Arabic.
        JSONArray off = g.optJSONArray("officials");
        if (off != null) {
            for (int i = 0; i < off.length(); i++) {
                JSONObject o = off.optJSONObject(i);
                if (o == null) continue;
                String n = o.optString("name");
                if (hasArabic(n)) {
                    d.referee = n;
                    break;
                }
            }
        }

        // Event rows carry the squad member id, not the athlete id.
        Map<Integer, String> players = new HashMap<Integer, String>();
        JSONArray mem = g.optJSONArray("members");
        if (mem != null) {
            for (int i = 0; i < mem.length(); i++) {
                JSONObject m = mem.optJSONObject(i);
                if (m == null) continue;
                players.put(m.optInt("id", 0), m.optString("name"));
            }
        }
        JSONArray evs = g.optJSONArray("events");
        if (evs != null) {
            for (int i = 0; i < evs.length(); i++) {
                JSONObject e = evs.optJSONObject(i);
                if (e == null) continue;
                Ev ev = new Ev();
                ev.minute = e.optString("gameTimeDisplay");
                JSONObject et = e.optJSONObject("eventType");
                ev.type = et != null ? et.optString("name") : "";
                String pn = players.get(e.optInt("playerId", 0));
                ev.player = PlayersAr.fix(pn);
                ev.home = e.optInt("competitorId", 0) == d.homeId;
                ev.major = e.optBoolean("isMajor", false);
                if (ev.minute.length() > 0 && ev.type.length() > 0) d.events.add(ev);
            }
        }
        return d;
    }

    /** Arabic label for an event type, whatever language the feed used for it. */
    public static String label(String type) {
        String t = type == null ? "" : type;
        if (t.equals("Substitution")) return "تبديل";
        if (t.equals("Woodwork")) return "في العارضة";
        if (t.equals("Goal")) return "هدف";
        if (t.equals("Yellow card")) return "بطاقة صفراء";
        if (t.equals("Red card")) return "بطاقة حمراء";
        return t;
    }

    public static String glyph(String type) {
        String t = type == null ? "" : type;
        if (t.startsWith("هدف") || t.equals("Goal")) return "⚽";
        if (t.contains("صفراء") || t.equals("Yellow card")) return "🟨";
        if (t.contains("حمراء") || t.equals("Red card")) return "🟥";
        if (t.equals("Substitution")) return "🔄";
        if (t.equals("Woodwork")) return "⚪";
        return "•";
    }

    private static boolean hasArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }
}
