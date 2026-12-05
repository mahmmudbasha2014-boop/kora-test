package app.mahmoud.kora;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Competition crest versions, fetched once from the 365scores competitions list. */
public class CompLogos {

    private static final Map<Integer, Integer> VERSIONS = new HashMap<Integer, Integer>();
    private static boolean asked = false;

    /** Fills the cache on first use; failures are silent and simply leave crests out. */
    public static synchronized void ensure() {
        if (asked) return;
        asked = true;
        try {
            String body = Net.get("https://webws.365scores.com/web/competitions/?appTypeId=5&langId=27&sports=1");
            JSONArray arr = new JSONObject(body).optJSONArray("competitions");
            if (arr == null) return;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.optJSONObject(i);
                if (c == null) continue;
                int id = c.optInt("id", 0);
                int v = c.optInt("imageVersion", 0);
                if (id > 0 && v > 0) VERSIONS.put(Integer.valueOf(id), Integer.valueOf(v));
            }
        } catch (Exception e) {
            android.util.Log.w("Kora", "comp logos: " + e);
        }
    }

    public static String url(int competitionId) {
        Integer v = VERSIONS.get(Integer.valueOf(competitionId));
        if (v == null) return "";
        return Logos.competition(competitionId, v.intValue());
    }
}
