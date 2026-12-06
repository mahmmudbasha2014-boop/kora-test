package app.mahmoud.kora;

/** Team crest URLs from the 365scores image CDN (keyless). */
public class Logos {

    private static final String BASE =
            "https://imagecache.365scores.com/image/upload/f_png,w_96,h_96,c_limit,q_auto:eco/v";

    public static String competition(int id, int version) {
        if (id <= 0 || version <= 0) return "";
        return BASE + version + "/Competitions/" + id;
    }

    /** The same crest at 240px, for the big featured match card. */
    public static String big(String url) {
        if (url == null) return "";
        return url.replace("w_96,h_96", "w_240,h_240");
    }

    public static String team(int id, int version) {
        if (id <= 0) return "";
        return BASE + (version > 0 ? version : 1) + "/Competitors/" + id;
    }
}
