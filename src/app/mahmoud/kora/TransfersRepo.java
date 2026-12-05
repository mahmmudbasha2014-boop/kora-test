package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Transfer moves straight from the 365scores feed: player, from, to, status. */
public class TransfersRepo {

    private static final String T =
            "https://webws.365scores.com/web/transfers/?appTypeId=5&langId=27&competitions=";

    public static class Item {
        public String player = "";
        public String from = "";
        public String to = "";
        public String status = "";
        public String price = "";
        public long time = 0;
    }

    private static final List<Item> cache = new ArrayList<Item>();
    private static long cacheAt = 0;

    public static List<Item> list(boolean force) throws Exception {
        if (!force && !cache.isEmpty() && System.currentTimeMillis() - cacheAt < 20 * 60 * 1000L) {
            return cache;
        }
        List<Item> out = new ArrayList<Item>();
        try {
            out.addAll(one(Teams.TRANSFER_COMPS));
        } catch (Exception e) {
            android.util.Log.w("Kora", "transfers fail: " + e);
        }
        Set<String> seen = new HashSet<String>();
        List<Item> uniq = new ArrayList<Item>();
        for (Item it : out) {
            String k = it.player + "|" + it.from + "|" + it.to + "|" + it.time;
            if (seen.add(k)) uniq.add(it);
        }
        Collections.sort(uniq, new Comparator<Item>() {
            public int compare(Item a, Item b) {
                return Long.compare(b.time, a.time);
            }
        });
        if (uniq.size() > 120) uniq = new ArrayList<Item>(uniq.subList(0, 120));
        if (uniq.isEmpty()) throw new Exception("no transfers");
        cache.clear();
        cache.addAll(uniq);
        cacheAt = System.currentTimeMillis();
        return cache;
    }

    private static List<Item> one(String comps) throws Exception {
        JSONObject root = new JSONObject(Net.get(T + comps));
        JSONArray arr = root.optJSONArray("transfers");
        List<Item> out = new ArrayList<Item>();
        if (arr == null) return out;

        Map<Integer, String> clubs = new HashMap<Integer, String>();
        JSONArray cs = root.optJSONArray("competitors");
        if (cs != null) {
            for (int i = 0; i < cs.length(); i++) {
                JSONObject o = cs.optJSONObject(i);
                if (o != null) clubs.put(o.optInt("id", 0), o.optString("name"));
            }
        }
        Map<Integer, String> countries = new HashMap<Integer, String>();
        JSONArray ct = root.optJSONArray("countries");
        if (ct != null) {
            for (int i = 0; i < ct.length(); i++) {
                JSONObject o = ct.optJSONObject(i);
                if (o != null) countries.put(o.optInt("id", 0), o.optString("name"));
            }
        }
        Map<Integer, String> players = new HashMap<Integer, String>();
        JSONArray as = root.optJSONArray("athletes");
        if (as != null) {
            for (int i = 0; i < as.length(); i++) {
                JSONObject o = as.optJSONObject(i);
                if (o != null) players.put(o.optInt("id", 0), o.optString("name"));
            }
        }

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Item it = new Item();
            String pl = players.get(o.optInt("athleteId", 0));
            StringBuilder dbg = new StringBuilder();
            if (pl != null) {
                for (int ci = 0; ci < pl.length(); ci++) dbg.append(Integer.toHexString(pl.charAt(ci))).append(' ');
            }
            android.util.Log.i("KoraDbg", "raw=[" + pl + "] fixed=[" + PlayersAr.fix(pl) + "] cp=" + dbg);
            it.player = PlayersAr.fix(pl);
            it.from = name(clubs, countries, o.optInt("origin", 0));
            it.to = name(clubs, countries, o.optInt("target", 0));
            it.status = o.optString("statusName");
            it.price = money(o.optString("price"));
            it.time = MatchRepo.iso(o.optString("time"));
            if (it.player.length() > 0 && (it.from.length() > 0 || it.to.length() > 0)) out.add(it);
        }
        return out;
    }

    /** Money and move reasons as Arabic text: €45M -> 45 مليون يورو, عُين -> تعيين مدرب. */
    public static String money(String p) {
        if (p == null) return "";
        String s = p.trim();
        if (s.length() == 0 || s.equals("-")) return "";
        if (s.equals("عُين") || s.equals("عين") || s.equals("تم التعيين")) return "تعيين مدرب";
        if (s.equals("أقيل") || s.equals("اقيل")) return "إقالة مدرب";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("€\\s*([0-9]+(?:[.,][0-9]+)?)\\s*([MK])?").matcher(s);
        if (m.find()) {
            String num = m.group(1).replace(',', '.');
            String unit = m.group(2);
            if ("M".equals(unit)) return num + " مليون يورو";
            if ("K".equals(unit)) return num + " ألف يورو";
            return num + " يورو";
        }
        if (s.contains("غين")) return s.replace("غين", "مليون جنيه");
        if (s.contains("جنيه")) return s;
        return s;
    }

    private static String name(Map<Integer, String> clubs, Map<Integer, String> countries, int id) {        String n = clubs.get(id);
        if (n != null) return Teams.arabize(n);
        n = countries.get(id);
        if (n != null) return Teams.arabize(n);
        return "";
    }
}
