package app.mahmoud.kora;

import java.util.LinkedHashMap;

/** Arabic cleanup for player names that arrive from the feed already transliterated. */
public class PlayersAr {

    private static final LinkedHashMap<String, String> FIX = new LinkedHashMap<String, String>();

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
    }

    public static String fix(String name) {
        if (name == null) return "";
        String n = name.trim().replaceAll("\\s+", " ");
        if (n.length() == 0) return "";
        String v = FIX.get(n);
        if (v != null) return v;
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
}
