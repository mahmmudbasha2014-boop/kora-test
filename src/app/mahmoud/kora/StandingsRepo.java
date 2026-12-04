package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * League tables. ESPN for the six international leagues, Wikipedia's season page for the
 * Egyptian Premier League (no free key-based feed covers it).
 */
public class StandingsRepo {

    private static final String ESPN = "https://site.api.espn.com/apis/v2/sports/soccer/";
    private static final String WIKI = "https://en.wikipedia.org/w/api.php?action=parse&format=json&formatversion=2&prop=text&page=";

    private static final Map<Integer, Models.LeagueTable> cache = new HashMap<Integer, Models.LeagueTable>();
    private static final Map<Integer, Long> cacheAt = new HashMap<Integer, Long>();

    public static Models.LeagueTable table(int leagueId, boolean force) throws Exception {
        Long at = cacheAt.get(leagueId);
        if (!force && at != null && System.currentTimeMillis() - at < 30 * 60 * 1000L) {
            return cache.get(leagueId);
        }
        Models.LeagueTable t;
        if (leagueId == 233) {
            t = egypt();
        } else {
            String slug = null;
            for (String[] p : Teams.ESPN) if (Integer.parseInt(p[0]) == leagueId) slug = p[1];
            if (slug == null) throw new RuntimeException("no league");
            t = espn(leagueId, slug);
        }
        cache.put(leagueId, t);
        cacheAt.put(leagueId, System.currentTimeMillis());
        return t;
    }

    private static Models.LeagueTable espn(int leagueId, String slug) throws Exception {
        String body = Net.get(ESPN + slug + "/standings");
        JSONObject root = new JSONObject(body);
        Models.LeagueTable t = new Models.LeagueTable();
        t.leagueId = leagueId;
        t.leagueName = Teams.leagueName(leagueId);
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
            r.teamAr = Teams.ar(r.team);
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
        return t;
    }

    private static Models.LeagueTable egypt() throws Exception {
        Models.LeagueTable t = new Models.LeagueTable();
        t.leagueId = 233;
        t.leagueName = Teams.leagueName(233);
        String page = wikiPage();
        Map<String, String> h = new HashMap<String, String>();
        h.put("User-Agent", "KoraApp/1.0 (personal Android football reader; mahmmudbasha2014@gmail.com)");
        String body = Net.get(WIKI + URLEncoder.encode(page, "UTF-8"), h);
        JSONObject root = new JSONObject(body);
        JSONObject parse = root.optJSONObject("parse");
        if (parse == null) throw new RuntimeException("no page");
        String html = parse.optString("text");
        Pattern tp = Pattern.compile("<table[^>]*wikitable[^>]*>(.*?)</table>", Pattern.DOTALL);
        Matcher tm = tp.matcher(html);
        while (tm.find()) {
            String table = tm.group(1);
            List<Models.StandingRow> rows = tableRows(table);
            if (!rows.isEmpty()) {
                t.rows = rows;
                t.note = "الترتيب من ويكيبيديا (قد يتأخر تحديثه عن المباريات الجارية)";
                return t;
            }
        }
        throw new RuntimeException("no table");
    }

    private static String wikiPage() {
        Calendar c = Calendar.getInstance(Ui.CAIRO);
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH) + 1;
        int start = month >= 7 ? year : year - 1;
        String end = String.valueOf(start + 1).substring(2);
        return start + "\u2013" + end + " Egyptian Premier League";
    }

    private static List<Models.StandingRow> tableRows(String table) {
        List<Models.StandingRow> out = new ArrayList<Models.StandingRow>();
        Pattern rp = Pattern.compile("<tr[^>]*>(.*?)</tr>", Pattern.DOTALL);
        Matcher rm = rp.matcher(table);
        boolean headerSeen = false;
        Pattern cp = Pattern.compile("<t[hd][^>]*>(.*?)</t[hd]>", Pattern.DOTALL);
        while (rm.find()) {
            String row = rm.group(1);
            List<String> cells = new ArrayList<String>();
            Matcher cm = cp.matcher(row);
            while (cm.find()) cells.add(clean(cm.group(1)));
            if (!headerSeen) {
                boolean hasPld = false, hasPts = false;
                for (String c : cells) {
                    if (c.equals("Pld")) hasPld = true;
                    if (c.equals("Pts")) hasPts = true;
                }
                if (hasPld && hasPts) headerSeen = true;
                continue;
            }
            if (cells.size() < 10) continue;
            try {
                Models.StandingRow r = new Models.StandingRow();
                r.rank = Integer.parseInt(num(cells.get(0)));
                r.team = cells.get(1);
                r.teamAr = Teams.ar(r.team);
                r.played = Integer.parseInt(num(cells.get(2)));
                r.win = Integer.parseInt(num(cells.get(3)));
                r.draw = Integer.parseInt(num(cells.get(4)));
                r.loss = Integer.parseInt(num(cells.get(5)));
                int gf = Integer.parseInt(num(cells.get(6)));
                int ga = Integer.parseInt(num(cells.get(7)));
                r.gd = gf - ga;
                r.points = Integer.parseInt(num(cells.get(9)));
                out.add(r);
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static String num(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.length() == 0 ? "0" : sb.toString();
    }

    private static String clean(String html) {
        String s = html.replaceAll("<sup.*?</sup>", "");
        s = s.replaceAll("<[^>]+>", " ");
        s = s.replace("&amp;", "&").replace("&nbsp;", " ").replace("&#160;", " ");
        s = s.replace("&quot;", "\"").replace("&#39;", "'");
        s = s.replaceAll("\\[[^\\]]*\\]", "");
        return s.replaceAll("\\s+", " ").trim();
    }
}
