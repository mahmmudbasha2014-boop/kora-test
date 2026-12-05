package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * League tables from 365scores: Arabic club names and live numbers straight from the feed.
 * ESPN stays as a fallback for the big European leagues if that feed misses.
 */
public class StandingsRepo {

    private static final String S365 =
            "https://webws.365scores.com/web/standings/?appTypeId=5&langId=27&competitions=";
    private static final String ESPN = "https://site.api.espn.com/apis/v2/sports/soccer/";

    private static final Map<Integer, Models.LeagueTable> cache = new HashMap<Integer, Models.LeagueTable>();
    private static final Map<Integer, Long> cacheAt = new HashMap<Integer, Long>();

    public static Models.LeagueTable table(int leagueId, boolean force) throws Exception {
        Long at = cacheAt.get(leagueId);
        if (!force && at != null && System.currentTimeMillis() - at < 15 * 60 * 1000L) {
            return cache.get(leagueId);
        }
        Models.LeagueTable t = null;
        try {
            t = s365(leagueId);
        } catch (Exception e) {
            android.util.Log.w("Kora", "365 table " + leagueId + " fail: " + e);
        }
        if (t == null || t.rows.isEmpty()) {
            String slug = espnSlug(leagueId);
            if (slug == null) throw new RuntimeException("no table");
            t = espn(leagueId, slug);
        }
        cache.put(leagueId, t);
        cacheAt.put(leagueId, System.currentTimeMillis());
        return t;
    }

    private static Models.LeagueTable s365(int leagueId) throws Exception {
        JSONObject root = new JSONObject(Net.get(S365 + leagueId));
        JSONArray arr = root.optJSONArray("standings");
        if (arr == null || arr.length() == 0) throw new RuntimeException("no standings");
        JSONObject st = arr.optJSONObject(0);
        if (st == null) throw new RuntimeException("no stage");
        JSONArray rows = st.optJSONArray("rows");
        if (rows == null || rows.length() == 0) throw new RuntimeException("no rows");
        Models.LeagueTable t = new Models.LeagueTable();
        t.leagueId = leagueId;
        String ln = Teams.leagueName(leagueId);
        t.leagueName = ln != null ? ln : st.optString("displayName");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r == null) continue;
            JSONObject comp = r.optJSONObject("competitor");
            Models.StandingRow row = new Models.StandingRow();
            row.team = comp != null ? comp.optString("name") : "";
            row.teamAr = Teams.arabize(row.team);
            if (comp != null) row.logo = Logos.team(comp.optInt("id", 0), comp.optInt("imageVersion", 0));
            row.rank = r.optInt("position", i + 1);
            row.played = r.optInt("gamePlayed", 0);
            row.win = r.optInt("gamesWon", 0);
            row.draw = r.optInt("gamesEven", 0);
            row.loss = r.optInt("gamesLost", 0);
            row.gd = r.optInt("for", 0) - r.optInt("against", 0);
            row.points = (int) Math.round(r.optDouble("points", 0));
            t.rows.add(row);
        }
        return t;
    }

    /** ESPN slug for the European competitions, null when ESPN has no table for the id. */
    private static String espnSlug(int id) {
        if (id == 7) return "eng.1";
        if (id == 11) return "esp.1";
        if (id == 17) return "ita.1";
        if (id == 25) return "ger.1";
        if (id == 35) return "fra.1";
        if (id == 572) return "uefa.champions";
        return null;
    }

    private static Models.LeagueTable espn(int leagueId, String slug) throws Exception {
        String body = Net.get(ESPN + slug + "/standings");
        JSONObject root = new JSONObject(body);
        Models.LeagueTable t = new Models.LeagueTable();
        t.leagueId = leagueId;
        String ln = Teams.leagueName(leagueId);
        t.leagueName = ln != null ? ln : "";
        JSONArray children = root.optJSONArray("children");
        if (children == null || children.length() == 0) throw new RuntimeException("no table");
        JSONObject standings = children.optJSONObject(0).optJSONObject("standings");
        JSONArray entries = standings != null ? standings.optJSONArray("entries") : null;
        if (entries == null) throw new RuntimeException("no entries");
        for (int i = 0; i < entries.length(); i++) {
            JSONObject e = entries.optJSONObject(i);
            Models.StandingRow r = new Models.StandingRow();
            JSONObject team = e.optJSONObject("team");
            r.team = team != null ? team.optString("displayName") : "";
            r.teamAr = Teams.arabize(r.team);
            JSONArray stats = e.optJSONArray("stats");
            if (stats != null) {
                for (int j = 0; j < stats.length(); j++) {
                    JSONObject s = stats.optJSONObject(j);
                    String n = s.optString("name");
                    int v = (int) Math.round(s.optDouble("value", 0));
                    if ("rank".equals(n)) r.rank = v;
                    else if ("gamesPlayed".equals(n)) r.played = v;
                    else if ("wins".equals(n)) r.win = v;
                    else if ("ties".equals(n)) r.draw = v;
                    else if ("losses".equals(n)) r.loss = v;
                    else if ("pointsFor".equals(n)) r.gd += v;
                    else if ("pointsAgainst".equals(n)) r.gd -= v;
                    else if ("points".equals(n)) r.points = v;
                }
            }
            if (r.rank == 0) r.rank = i + 1;
            t.rows.add(r);
        }
        t.note = "الترتيب من ESPN (قد يتأخر تحديثه)";
        return t;
    }
}
