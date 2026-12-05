package app.mahmoud.kora;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** League ids, Arabic names for leagues and clubs, favourite-team presets. */
public class Teams {

    /** Standings competitions (365scores ids), in display order. */
    public static final int[] LEAGUE_IDS = {552, 7, 11, 17, 25, 35, 572, 649, 624};

    public static final String[] LEAGUE_AR = {
            "الدوري المصري",
            "الدوري الإنجليزي",
            "الدوري الإسباني",
            "الدوري الإيطالي",
            "الدوري الألماني",
            "الدوري الفرنسي",
            "دوري أبطال أوروبا",
            "الدوري السعودي",
            "دوري أبطال أفريقيا"
    };

    /** Match-day competitions (365scores ids): id, Arabic name, section. */
    public static final String[][] MATCH_COMPS = {
            {"552", "الدوري المصري", "مصري"},
            {"553", "كأس مصر", "مصري"},
            {"5595", "كأس السوبر المصري", "مصري"},
            {"7808", "كأس الرابطة المصرية", "مصري"},
            {"624", "دوري أبطال أفريقيا", "أفريقي"},
            {"627", "الكونفدرالية الأفريقية", "أفريقي"},
            {"5581", "كأس السوبر الأفريقي", "أفريقي"},
            {"588", "تصفيات أمم أفريقيا", "أفريقي"},
            {"572", "دوري أبطال أوروبا", "أوروبي"},
            {"573", "الدوري الأوروبي", "أوروبي"},
            {"7685", "دوري المؤتمر الأوروبي", "أوروبي"},
            {"472", "كأس السوبر الأوروبي", "أوروبي"},
            {"7", "الدوري الإنجليزي", "أوروبي"},
            {"11", "الدوري الإسباني", "أوروبي"},
            {"17", "الدوري الإيطالي", "أوروبي"},
            {"25", "الدوري الألماني", "أوروبي"},
            {"35", "الدوري الفرنسي", "أوروبي"},
            {"649", "الدوري السعودي", "عربي"},
            {"645", "تصفيات كأس العالم - أفريقيا", "عالمي"},
            {"5930", "كأس العالم", "عالمي"}
    };

    /** Comma-separated ids for one games call covering every competition we follow. */
    public static String allCompIds() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < MATCH_COMPS.length; i++) {
            if (i > 0) b.append(',');
            b.append(MATCH_COMPS[i][0]);
        }
        return b.toString();
    }

    /** Arabic name for a competition id, or null when we do not follow it. */
    public static String compName(int id) {
        for (int i = 0; i < MATCH_COMPS.length; i++) {
            if (Integer.parseInt(MATCH_COMPS[i][0]) == id) return MATCH_COMPS[i][1];
        }
        return null;
    }

    public static String compGroup(int id) {
        for (int i = 0; i < MATCH_COMPS.length; i++) {
            if (Integer.parseInt(MATCH_COMPS[i][0]) == id) return MATCH_COMPS[i][2];
        }
        return "";
    }


    /** Competitions we pull transfer moves from (365scores ids, comma separated). */
    public static final String TRANSFER_COMPS = "552,7";

    /** ESPN slugs for the six international leagues (Egypt has no ESPN feed). */
    public static final String[][] ESPN = {
            {"39", "eng.1"},
            {"140", "esp.1"},
            {"135", "ita.1"},
            {"78", "ger.1"},
            {"61", "fra.1"},
            {"2", "uefa.champions"}
    };

    public static String leagueName(int id) {
        for (int i = 0; i < LEAGUE_IDS.length; i++) {
            if (LEAGUE_IDS[i] == id) return LEAGUE_AR[i];
        }
        return null;
    }

    private static final LinkedHashMap<String, String> AR = new LinkedHashMap<String, String>();

    static {
        // Egyptian clubs
        AR.put("Al Ahly", "الأهلي");
        AR.put("Al Ahly SC", "الأهلي");
        AR.put("Zamalek", "الزمالك");
        AR.put("Zamalek SC", "الزمالك");
        AR.put("Pyramids", "بيراميدز");
        AR.put("Pyramids FC", "بيراميدز");
        AR.put("Ismaily", "الإسماعيلي");
        AR.put("Ismaily SC", "الإسماعيلي");
        AR.put("Al Masry", "المصري");
        AR.put("Al Masry SC", "المصري");
        AR.put("Ceramica Cleopatra", "سيراميكا كليوباترا");
        AR.put("Ceramica Cleopatra FC", "سيراميكا كليوباترا");
        AR.put("Modern Future", "مودرن فيوتشر");
        AR.put("Future FC", "فيوتشر");
        AR.put("ENPPI", "إنبي");
        AR.put("Smouha", "سموحة");
        AR.put("Smouha SC", "سموحة");
        AR.put("Al Ittihad", "الاتحاد السكندري");
        AR.put("Al Ittihad Alexandria", "الاتحاد السكندري");
        AR.put("El Gouna", "الجونة");
        AR.put("El Gouna FC", "الجونة");
        AR.put("National Bank of Egypt", "البنك الأهلي");
        AR.put("National Bank", "البنك الأهلي");
        AR.put("Zed FC", "زد");
        AR.put("ZED FC", "زد");
        AR.put("Tala'ea El Gaish", "طلائع الجيش");
        AR.put("Tala'ea El Gaish SC", "طلائع الجيش");
        AR.put("Al Mokawloon", "المقاولون العرب");
        AR.put("Al Mokawloon Al Arab", "المقاولون العرب");
        AR.put("Ghazl El Mahalla", "غزل المحلة");
        AR.put("Baladeyet El Mahalla", "بلدية المحلة");
        AR.put("Petrojet", "بتروجت");
        AR.put("Wadi Degla", "وادي دجلة");
        AR.put("Pharco", "فاركو");
        AR.put("Pharco FC", "فاركو");
        AR.put("Abou Qir", "أبو قير للأسمدة");
        AR.put("El Sekka El Hadid", "السكة الحديد");
        AR.put("Haras El Hodoud", "حرس الحدود");
        AR.put("Aswan", "أسوان");
        AR.put("Al Nasr", "النصر");
        AR.put("Olympic", "الأوليمبي");
        // Europe
        AR.put("Arsenal", "آرسنال");
        AR.put("Chelsea", "تشيلسي");
        AR.put("Liverpool", "ليفربول");
        AR.put("Manchester City", "مانشستر سيتي");
        AR.put("Manchester United", "مانشستر يونايتد");
        AR.put("Tottenham", "توتنهام");
        AR.put("Tottenham Hotspur", "توتنهام");
        AR.put("Newcastle", "نيوكاسل");
        AR.put("Aston Villa", "أستون فيلا");
        AR.put("Brighton", "برايتون");
        AR.put("Everton", "إيفرتون");
        AR.put("West Ham", "وست هام");
        AR.put("Crystal Palace", "كريستال بالاس");
        AR.put("Nottingham Forest", "نوتنجهام فورست");
        AR.put("Real Madrid", "ريال مدريد");
        AR.put("Barcelona", "برشلونة");
        AR.put("Atletico Madrid", "أتلتيكو مدريد");
        AR.put("Athletic Club", "أتلتيك بلباو");
        AR.put("Sevilla", "إشبيلية");
        AR.put("Real Betis", "ريال بيتيس");
        AR.put("Valencia", "فالنسيا");
        AR.put("Villarreal", "فياريال");
        AR.put("Real Sociedad", "ريال سوسيداد");
        AR.put("Inter", "إنتر ميلان");
        AR.put("Internazionale", "إنتر ميلان");
        AR.put("AC Milan", "ميلان");
        AR.put("Juventus", "يوفنتوس");
        AR.put("Napoli", "نابولي");
        AR.put("Roma", "روما");
        AR.put("Lazio", "لاتسيو");
        AR.put("Atalanta", "أتالانتا");
        AR.put("Fiorentina", "فيورنتينا");
        AR.put("Bayern Munich", "بايرن ميونخ");
        AR.put("Borussia Dortmund", "بوروسيا دورتموند");
        AR.put("Bayer Leverkusen", "باير ليفركوزن");
        AR.put("RB Leipzig", "لايبزيج");
        AR.put("Eintracht Frankfurt", "آينتراخت فرانكفورت");
        AR.put("Stuttgart", "شتوتجارت");
        AR.put("Paris Saint Germain", "باريس سان جيرمان");
        AR.put("PSG", "باريس سان جيرمان");
        AR.put("Marseille", "مارسيليا");
        AR.put("Lyon", "ليون");
        AR.put("Monaco", "موناكو");
        AR.put("Lille", "ليل");
        AR.put("Benfica", "بنفيكا");
        AR.put("Porto", "بورتو");
        AR.put("Sporting CP", "سبورتينج لشبونة");
        AR.put("Ajax", "أياكس");
        AR.put("Galatasaray", "غلطة سراي");
        AR.put("Fenerbahce", "فنربخشة");
        AR.put("Al Hilal", "الهلال");
        AR.put("Al Nassr", "النصر السعودي");
        AR.put("Espanyol", "إسبانيول");
        AR.put("Alaves", "ألافيس");
        AR.put("Celta Vigo", "سيلتا فيجو");
        AR.put("Girona", "جيرونا");
        AR.put("Getafe", "خيتافي");
        AR.put("Osasuna", "أوساسونا");
        AR.put("Mallorca", "مايوركا");
        AR.put("Rayo Vallecano", "رايو فاييكانو");
        AR.put("Las Palmas", "لاس بالماس");
        AR.put("Almeria", "ألميريا");
        AR.put("Cadiz", "قادش");
        AR.put("Granada", "غرناطة");
        AR.put("Bologna", "بولونيا");
        AR.put("Torino", "تورينو");
        AR.put("Udinese", "أودينيزي");
        AR.put("Sassuolo", "ساسولو");
        AR.put("Genoa", "جنوى");
        AR.put("Cagliari", "كالياري");
        AR.put("Lecce", "ليتشي");
        AR.put("Empoli", "إمبولي");
        AR.put("Verona", "هيلاس فيرونا");
        AR.put("Monza", "مونزا");
        AR.put("Salernitana", "ساليرنيتانا");
        AR.put("Frosinone", "فروزينوني");
        AR.put("Parma", "بارما");
        AR.put("Como", "كومو");
        AR.put("Hellas Verona", "هيلاس فيرونا");
        AR.put("Pisa", "بيزا");
        AR.put("Cremonese", "كريمونيزي");
        AR.put("Coventry City", "كوفنتري سيتي");
        AR.put("Coventry", "كوفنتري سيتي");
        AR.put("Hull", "هال سيتي");
        // city names the source sometimes uses for the club
        AR.put("Rome", "روما");
        AR.put("Turin", "تورينو");
        AR.put("Naples", "نابولي");
        AR.put("Florence", "فيورنتينا");
        AR.put("Munich", "ميونخ");
        AR.put("Milano", "ميلان");
        AR.put("Milan", "ميلان");
        AR.put("Venezia", "فينيسيا");
        AR.put("Freiburg", "فرايبورج");
        AR.put("Wolfsburg", "فولفسبورج");
        AR.put("Union Berlin", "يونيون برلين");
        AR.put("Mainz", "ماينز");
        AR.put("Augsburg", "أوجسبورج");
        AR.put("Werder Bremen", "فيردر بريمن");
        AR.put("Hoffenheim", "هوفنهايم");
        AR.put("Borussia Monchengladbach", "بوروسيا مونشنغلادباخ");
        AR.put("Bochum", "بوخوم");
        AR.put("Heidenheim", "هايدنهايم");
        AR.put("Darmstadt", "دارمشتات");
        AR.put("Koln", "كولن");
        AR.put("Hamburger SV", "هامبورج");
        AR.put("Schalke 04", "شالكه");
        AR.put("Paderborn", "بادربورن");
        AR.put("Nice", "نيس");
        AR.put("Rennes", "رين");
        AR.put("Lens", "لانس");
        AR.put("Nantes", "نانت");
        AR.put("Montpellier", "مونبلييه");
        AR.put("Strasbourg", "ستراسبورج");
        AR.put("Brest", "بريست");
        AR.put("Reims", "رينس");
        AR.put("Toulouse", "تولوز");
        AR.put("Le Havre", "لوهافر");
        AR.put("Metz", "ميتز");
        AR.put("Lorient", "لوريان");
        AR.put("Saint-Etienne", "سانت إتيان");
        AR.put("Tottenham Hotspur", "توتنهام");
        AR.put("Newcastle United", "نيوكاسل يونايتد");
        AR.put("Aston Villa", "أستون فيلا");
        AR.put("Brighton & Hove Albion", "برايتون");
        AR.put("West Ham United", "وست هام");
        AR.put("Wolverhampton Wanderers", "وولفرهامبتون");
        AR.put("Nottingham Forest", "نوتنجهام فورست");
        AR.put("Crystal Palace", "كريستال بالاس");
        AR.put("AFC Bournemouth", "بورنموث");
        AR.put("Brentford", "برينتفورد");
        AR.put("Everton", "إيفرتون");
        AR.put("Fulham", "فولهام");
        AR.put("Burnley", "بيرنلي");
        AR.put("Sheffield United", "شيفيلد يونايتد");
        AR.put("Luton Town", "لوتون تاون");
        AR.put("Leicester City", "ليستر سيتي");
        AR.put("Leeds United", "ليدز يونايتد");
        AR.put("Southampton", "ساوثهامبتون");
        AR.put("Ipswich Town", "إبسويتش تاون");
        AR.put("Manchester City", "مانشستر سيتي");
        AR.put("Manchester United", "مانشستر يونايتد");
        AR.put("Liverpool", "ليفربول");
        AR.put("Arsenal", "آرسنال");
        AR.put("Chelsea", "تشيلسي");
        AR.put("Modern Sport", "مودرن سبورت");
        AR.put("Modern Future", "مودرن فيوتشر");
        AR.put("Pyramids FC", "بيراميدز");
        AR.put("Al Ahly SC", "الأهلي");
        AR.put("Zamalek SC", "الزمالك");
        AR.put("National Bank of Egypt", "البنك الأهلي");
        AR.put("Bank Al Ahly", "البنك الأهلي");
        AR.put("El Dakhleya", "الداخلية");
        AR.put("Aswan", "أسوان");
        AR.put("Haras El Hodood", "حرس الحدود");
        AR.put("Pharco", "فاركو");
        AR.put("ZED", "زد");
        AR.put("Petrojet", "بتروجت");
        AR.put("Baladeyet El Mahalla", "بلدية المحلة");
        AR.put("AS Roma", "روما");
        AR.put("SC Paderborn 07", "بادربورن");
        AR.put("Borussia Mönchengladbach", "بوروسيا مونشنغلادباخ");
        AR.put("1. FC Koln", "كولن");
    }

    private static final String[][] DIG = {
            {"tch", "تش"}, {"sch", "ش"}, {"ch", "تش"}, {"sh", "ش"}, {"th", "ث"}, {"kh", "خ"},
            {"gh", "غ"}, {"ph", "ف"}, {"ck", "ك"}, {"qu", "كو"}, {"oo", "و"}, {"ou", "و"},
            {"ee", "ي"}, {"ea", "ي"}, {"ai", "اي"}, {"ay", "اي"}, {"ei", "ي"}, {"ey", "ي"},
            {"au", "او"}, {"oa", "و"}, {"ue", "و"}, {"ie", "ي"}
    };

    private static final String[][] ONE = {
            {"a", "ا"}, {"b", "ب"}, {"c", "ك"}, {"d", "د"}, {"e", "ي"}, {"f", "ف"}, {"g", "ج"},
            {"h", "ه"}, {"i", "ي"}, {"j", "ج"}, {"k", "ك"}, {"l", "ل"}, {"m", "م"}, {"n", "ن"},
            {"o", "و"}, {"p", "ب"}, {"q", "ق"}, {"r", "ر"}, {"s", "س"}, {"t", "ت"}, {"u", "و"},
            {"v", "ف"}, {"w", "و"}, {"x", "كس"}, {"y", "ي"}, {"z", "ز"}
    };

    /** City-style or source-specific names normalised to the club's Arabic name. */
    private static final LinkedHashMap<String, String> FIX = new LinkedHashMap<String, String>();

    static {
        FIX.put("ميلانو", "ميلان");
        FIX.put("إنتر ميلانو", "إنتر ميلان");
        FIX.put("انتر ميلانو", "إنتر ميلان");
        FIX.put("إنترناسيونالي", "إنتر ميلان");
        FIX.put("انترناسيونالي", "إنتر ميلان");
        FIX.put("انترنازيونالي", "إنتر ميلان");
        FIX.put("يوفنتوس تورينو", "يوفنتوس");
        FIX.put("جنوة", "جنوى");
        FIX.put("نابولي كالتشيو", "نابولي");
        FIX.put("روما كالتشيو", "روما");
        FIX.put("لاتسيو روما", "لاتسيو");
        FIX.put("فيورنتينا فيولا", "فيورنتينا");
        FIX.put("ميلان كالتشيو", "ميلان");
        FIX.put("البنك الاهلي", "البنك الأهلي");
        FIX.put("بترول اسيوط", "بترول أسيوط");
        FIX.put("ابو قير للاسمدة", "أبو قير للأسمدة");
    }

    private static String fix(String ar) {
        if (ar == null) return "";
        String v = FIX.get(ar);
        return v != null ? v : ar;
    }

    private static String lookup(String name) {
        if (name == null) return null;
        String v = NamesAr.get(name);
        if (v != null) return v;
        return AR.get(name);
    }

    /** Any club name that reaches the UI comes back in Arabic: dictionary first, then sound-alike. */
    public static String arabize(String name) {
        if (name == null) return "";
        String t = name.trim();
        if (t.length() == 0) return "";
        String v = AR.get(t);
        if (v != null) return v;
        v = NamesAr.get(t);
        if (v != null) return fix(v);
        String norm = t.replace('-', ' ').replaceAll("\\s+", " ").trim();
        v = lookup(norm);
        if (v != null) return v;
        String plain = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('-', ' ').replaceAll("\\s+", " ").trim();
        v = lookup(plain);
        if (v != null) return v;
        String shortName = plain
                .replaceAll("^(AS|SC|AC|AFC|FC|CF|SV|VfB|VfL|RC|CD|UD|RCD|SSC|SS|US|1\\.)\\s+", "")
                .replaceAll("\\s+(FC|SC|CF|AC|07|04|05|09|1899|1900)$", "")
                .trim();
        v = AR.get(shortName);
        if (v != null) return v;
        v = NamesAr.get(shortName);
        if (v != null) return fix(v);
        String bare = plain
                .replaceAll("(?i)\\s+(city|united|town|rovers|wanderers|athletic|club|calcio)$", "")
                .replaceAll("(?i)^(fc|ac|as|sc|cf|afc|ss|ssc|us|rc|cd|ud|sv)\\s+", "")
                .trim();
        if (bare.length() > 0 && !bare.equals(plain)) {
            v = AR.get(bare);
            if (v != null) return v;
            v = NamesAr.get(bare);
            if (v != null) return fix(v);
            return fix(hasLatin(bare) ? translit(bare) : bare);
        }
        return fix(hasLatin(t) ? translit(t) : t);
    }

    public static String ar(String en) {
        return arabize(en);
    }

    private static boolean hasLatin(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return true;
        }
        return false;
    }

    private static String translit(String s) {
        String l = s.toLowerCase(java.util.Locale.US);
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < l.length()) {
            char c = l.charAt(i);
            boolean matched = false;
            for (String[] d : DIG) {
                if (l.startsWith(d[0], i)) {
                    out.append(d[1]);
                    i += d[0].length();
                    matched = true;
                    break;
                }
            }
            if (matched) continue;
            if (c == ' ') {
                out.append(' ');
                i++;
                continue;
            }
            if (c < 'a' || c > 'z') {
                i++;
                continue;
            }
            for (String[] o : ONE) {
                if (o[0].charAt(0) == c) {
                    out.append(o[1]);
                    break;
                }
            }
            i++;
        }
        String r = out.toString().trim();
        return r.length() == 0 ? s : r;
    }

    /** Favourite choices: {key used for filtering, Arabic label}. */
    public static final String[][] FAVOURITES = {
            {"Al Ahly", "الأهلي"},
            {"Zamalek", "الزمالك"},
            {"Pyramids", "بيراميدز"},
            {"Ismaily", "الإسماعيلي"},
            {"Al Masry", "المصري"},
            {"Ceramica Cleopatra", "سيراميكا كليوباترا"},
            {"Al Ittihad", "الاتحاد السكندري"},
            {"Smouha", "سموحة"},
            {"El Gouna", "الجونة"},
            {"ENPPI", "إنبي"},
            {"Tala'ea El Gaish", "طلائع الجيش"},
            {"Al Mokawloon", "المقاولون العرب"},
            {"Ghazl El Mahalla", "غزل المحلة"},
            {"Modern Future", "مودرن فيوتشر"},
            {"Real Madrid", "ريال مدريد"},
            {"Barcelona", "برشلونة"},
            {"Liverpool", "ليفربول"},
            {"Manchester City", "مانشستر سيتي"},
            {"Manchester United", "مانشستر يونايتد"},
            {"Arsenal", "آرسنال"},
            {"Chelsea", "تشيلسي"},
            {"Bayern Munich", "بايرن ميونخ"},
            {"Borussia Dortmund", "بوروس دورتموند"},
            {"Paris Saint Germain", "باريس سان جيرمان"},
            {"Inter", "إنتر ميلان"},
            {"AC Milan", "ميلان"},
            {"Juventus", "يوفنتوس"}
    };

    /** Arabic keywords used to match news items to a favourite team. */
    public static List<String> newsKeywords(String team) {
        List<String> k = new ArrayList<String>();
        String ar = ar(team);
        if (!ar.isEmpty()) k.add(ar);
        String base = team;
        if (base.contains("Al Ahly")) { k.add("الأهلي"); k.add("الاهلي"); }
        if (base.contains("Zamalek")) { k.add("الزمالك"); k.add("زمالك"); }
        if (base.contains("Pyramids")) { k.add("بيراميدز"); }
        if (base.contains("Ismaily")) { k.add("الإسماعيلي"); k.add("الاسماعيلي"); }
        if (base.contains("Al Masry")) { k.add("المصري"); }
        if (base.contains("Real Madrid")) { k.add("ريال مدريد"); k.add("الريال"); }
        if (base.contains("Barcelona")) { k.add("برشلونة"); k.add("برشلونه"); }
        if (base.contains("Liverpool")) { k.add("ليفربول"); }
        if (base.contains("Manchester City")) { k.add("مانشستر سيتي"); }
        if (base.contains("Manchester United")) { k.add("مانشستر يونايتد"); }
        if (base.contains("Arsenal")) { k.add("آرسنال"); k.add("ارسنال"); }
        if (base.contains("Chelsea")) { k.add("تشيلسي"); k.add("تشلسي"); }
        if (base.contains("Bayern")) { k.add("بايرن"); }
        if (base.contains("Dortmund")) { k.add("دورتموند"); }
        if (base.contains("Paris")) { k.add("سان جيرمان"); k.add("باريس"); }
        if (base.contains("Inter")) { k.add("إنتر"); k.add("انتر"); }
        if (base.contains("Milan")) { k.add("ميلان"); }
        if (base.contains("Juventus")) { k.add("يوفنتوس"); k.add("يوفي"); }
        return k;
    }
}
