package app.mahmoud.kora;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashSet;
import java.util.Set;

/** Local preferences: favourite teams. */
public class Store {

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("kora", Context.MODE_PRIVATE);
    }

    public static Set<String> favourites(Context c) {
        String raw = p(c).getString("favs", "");
        Set<String> out = new LinkedHashSet<String>();
        if (raw != null && raw.length() > 0) {
            for (String s : raw.split("\\|")) {
                if (s.trim().length() > 0) out.add(s.trim());
            }
        }
        return out;
    }

    public static void setFavourites(Context c, Set<String> favs) {
        StringBuilder sb = new StringBuilder();
        for (String s : favs) {
            if (sb.length() > 0) sb.append('|');
            sb.append(s);
        }
        p(c).edit().putString("favs", sb.toString()).apply();
    }

    public static boolean alerts(Context c) {
        return p(c).getBoolean("alerts", false);
    }

    public static void setAlerts(Context c, boolean on) {
        p(c).edit().putBoolean("alerts", on).apply();
    }

    public static boolean isFavourite(Context c, String team) {
        if (team == null) return false;
        for (String f : favourites(c)) {
            if (team.equalsIgnoreCase(f) || team.toLowerCase().contains(f.toLowerCase())) return true;
        }
        return false;
    }

    public static String favouriteLabel(Context c) {
        Set<String> f = favourites(c);
        if (f.isEmpty()) return "فريقي ★";
        String first = f.iterator().next();
        String ar = Teams.ar(first);
        if (f.size() > 1) return ar + " +" + (f.size() - 1);
        return ar;
    }
}
