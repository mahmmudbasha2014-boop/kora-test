package app.mahmoud.kora;

import java.util.LinkedHashMap;

/** Arabic cleanup for player names that arrive from the feed already transliterated. */
public class PlayersAr {

    private static final LinkedHashMap<String, String> FIX = new LinkedHashMap<String, String>();
    private static final LinkedHashMap<String, String> FIXN = new LinkedHashMap<String, String>();
    private static final LinkedHashMap<String, String> FIXK = new LinkedHashMap<String, String>();


    static {
        FIX.put("اليكسيس ماك اليستر", "أليكسيس ماك أليستر");
        FIX.put("اولي غونر سولشاير", "أولي غونار سولشاير");
        FIX.put("ايمليانو بوينديا", "إميليانو بوينديا");
        FIX.put("ادريان رابيو", "أدريان رابيو");
        FIX.put("انتونيو روديغر", "أنطونيو روديغر");
        FIX.put("اليكسندر ستانكو فيتش", "أليكسندر ستانكوفيتش");
        FIX.put("اليسون بيكر", "أليسون بيكر");
        FIX.put("انطوان غريزمان", "أنطوان غريزمان");
        FIX.put("ايميريك لابورت", "إيميريك لابورت");
        FIX.put("ادينسون كافاني", "إدينسون كافاني");
        FIX.put("ارلينغ هالاند", "إيرلينغ هالاند");
        FIX.put("استيفاو", "إستيفاو");
        for (String k : FIX.keySet()) {
            FIXN.put(norm(k), FIX.get(k));
            FIXK.put(norm(k).replace(" ", ""), FIX.get(k));
        }
    }

    /** Lookup key: drops invisible marks, tatweel and harakat, unifies alef/ya/ta-marbuta forms. */
    private static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\u200E' || c == '\u200F') continue;
            if (c == '\u0640') continue;
            if (c >= '\u064B' && c <= '\u0652') continue;
            if (c == '\u00A0') c = ' ';
            if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') c = '\u0627';
            if (c == '\u0649') c = '\u064A';
            if (c == '\u0629') c = '\u0647';
            b.append(c);
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    public static String fix(String name) {
        if (name == null) return "";
        String n = name.trim().replaceAll("\\s+", " ");
        if (n.length() == 0) return "";
        String v = FIX.get(n);
        String nn = norm(n);
        if (v == null) v = FIXN.get(nn);
        if (v == null) v = FIXK.get(nn.replace(" ", ""));
        if (v == null) v = byTokens(nn);
        if (v != null) return v;
        String sub = byFragment(n);
        if (sub != null) return sub;
        // the feed sometimes splits a Slavic surname: "ستانكو فيتش" -> "ستانكوفيتش"
        n = n.replaceAll("(\\S) (فيتش|يتش|فتش)\\b", "$1$2");
        if (hasLatin(n)) {
            String ar = Teams.arabize(n);
            if (ar.length() > 0) n = ar;
        }
        return n;
    }

    private static boolean hasLatin(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return true;
        }
        return false;
    }

    /** Last resort: every word of a known name appears in this one, whatever the order. */
    private static String byTokens(String name) {
        String[] have = name.split(" ");
        for (String k : FIX.keySet()) {
            String[] want = norm(k).split(" ");
            if (want.length < 2) continue;
            boolean all = true;
            for (int i = 0; i < want.length && all; i++) {
                boolean found = false;
                for (int j = 0; j < have.length; j++) {
                    if (have[j].equals(want[i])) { found = true; break; }
                }
                all = found;
            }
            if (all) return FIX.get(k);
        }
        return null;
    }

    /** Wrong fragments the feed keeps repeating, fixed inside any name. */
    private static final String[][] SUB = {
            {"ماك اليستر", "ماك أليستر"},
            {"ستانكو فيتش", "ستانكوفيتش"},
            {"جو غوميز", "جو جوميز"},
            {"فان دايك", "فان دايك"}
    };

    private static String byFragment(String name) {
        String clean = name.replace('\u200C', ' ').replace('\u200B', ' ').replace('\u200F', ' ')
                .replace('\u200E', ' ').replace('\u00A0', ' ').replace("\u0640", "");
        clean = clean.replaceAll("\\s+", " ").trim();
        boolean changed = !clean.equals(name);
        for (int i = 0; i < SUB.length; i++) {
            if (clean.contains(SUB[i][0])) {
                clean = clean.replace(SUB[i][0], SUB[i][1]);
                changed = true;
            }
        }
        return changed ? clean : null;
    }
}
