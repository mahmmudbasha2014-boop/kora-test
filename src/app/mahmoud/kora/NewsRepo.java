package app.mahmoud.kora;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.StringReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** News from free Arabic RSS feeds: Youm7 (Egyptian sport) and Google News (world football). */
public class NewsRepo {

    private static final String YOUM7 = "https://www.youm7.com/rss/SectionRss?SectionID=298";
    private static final String GNEWS = "https://news.google.com/rss/search?q=";

    private static List<Models.NewsItem> localCache;
    private static long localAt;
    private static List<Models.NewsItem> worldCache;
    private static long worldAt;

    private static final String[] LOCAL_QUERIES = {
            "\"\u0627\u0644\u0623\u0647\u0644\u064a\" \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645",
            "\"\u0627\u0644\u0632\u0645\u0627\u0644\u0643\" \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645",
            "\"\u0627\u0644\u062f\u0648\u0631\u064a \u0627\u0644\u0645\u0635\u0631\u064a\"",
            "\"\u0645\u0646\u062a\u062e\u0628 \u0645\u0635\u0631\" \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645"
    };

    public static List<Models.NewsItem> local(boolean force) throws Exception {
        if (!force && localCache != null && System.currentTimeMillis() - localAt < 5 * 60 * 1000L) {
            return localCache;
        }
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        try {
            String xml = Net.get(YOUM7);
            List<Models.NewsItem> y = parse(xml, true);
            android.util.Log.d("Kora", "youm7 xml=" + xml.length() + " items=" + y.size());
            out.addAll(y);
        } catch (Exception e) {
            android.util.Log.e("Kora", "youm7 fail " + e);
        }
        for (String q : LOCAL_QUERIES) {
            try {
                String xml = Net.get(gnews(q));
                List<Models.NewsItem> g = parse(xml, false);
                for (Models.NewsItem it : g) it.local = true;
                android.util.Log.d("Kora", "gnews-local items=" + g.size() + " q=" + q);
                out.addAll(g);
            } catch (Exception e) {
                android.util.Log.e("Kora", "gnews-local fail " + e);
            }
        }
        out = clean(out);
        if (out.size() > 150) out = new ArrayList<Models.NewsItem>(out.subList(0, 150));
        if (out.isEmpty()) throw new Exception("no local news");
        localCache = out;
        localAt = System.currentTimeMillis();
        return out;
    }

    private static List<Models.NewsItem> clean(List<Models.NewsItem> items) {
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (Models.NewsItem it : items) {
            String k = it.title.length() > 45 ? it.title.substring(0, 45) : it.title;
            k = k.replaceAll("\\s+", " ").trim();
            if (seen.add(k)) out.add(it);
        }
        java.util.Collections.sort(out, new java.util.Comparator<Models.NewsItem>() {
            public int compare(Models.NewsItem a, Models.NewsItem b) {
                return Long.compare(b.time, a.time);
            }
        });
        return out;
    }

    private static String gnews(String q) throws Exception {
        return GNEWS + java.net.URLEncoder.encode(q, "UTF-8") + "&hl=ar&gl=EG&ceid=EG:ar";
    }

    public static List<Models.NewsItem> world(boolean force) throws Exception {
        if (!force && worldCache != null && System.currentTimeMillis() - worldAt < 5 * 60 * 1000L) {
            return worldCache;
        }
        String q = "(%D8%AF%D9%88%D8%B1%D9%8A%20%D8%A3%D8%A8%D8%B7%D8%A7%D9%84%20%D8%A3%D9%88%D8%B1%D9%88%D8%A8%D8%A7%20OR%20%D8%A7%D9%84%D8%AF%D9%88%D8%B1%D9%8A%20%D8%A7%D9%84%D8%A5%D9%86%D8%AC%D9%84%D9%8A%D8%B2%D9%8A%20OR%20%D8%B1%D9%8A%D8%A7%D9%84%20%D9%85%D8%AF%D8%B1%D9%8A%D8%AF%20OR%20%D8%A8%D8%B1%D8%B4%D9%84%D9%88%D9%86%D8%A9%20OR%20%D9%83%D8%B1%D8%A9%20%D8%A7%D9%84%D9%82%D8%AF%D9%85)";
        String url = GNEWS + q + "&hl=ar&gl=EG&ceid=EG:ar";
        String xml = Net.get(url);
        List<Models.NewsItem> out = parse(xml, false);
        android.util.Log.d("Kora", "gnews xml=" + xml.length() + " items=" + out.size());
        worldCache = out;
        worldAt = System.currentTimeMillis();
        return out;
    }

    private static List<Models.NewsItem> parse(String xml, boolean local) throws Exception {
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        XmlPullParser p = Xml.newPullParser();
        p.setInput(new StringReader(xml));
        int ev = p.getEventType();
        Models.NewsItem cur = null;
        String tag = null;
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                tag = p.getName();
                if ("item".equals(tag)) cur = new Models.NewsItem();
                if (cur != null && "enclosure".equals(tag)) {
                    String u = p.getAttributeValue(null, "url");
                    if (u != null) cur.image = u;
                }
                if (cur != null && "source".equals(tag)) {
                    String s = p.nextText();
                    if (s != null) cur.source = s.trim();
                }
            } else if ((ev == XmlPullParser.TEXT || ev == XmlPullParser.CDSECT) && cur != null && tag != null) {
                String txt = p.getText();
                if ("title".equals(tag)) cur.title = (cur.title + " " + txt).trim();
                else if ("link".equals(tag)) cur.link = (cur.link + txt).trim();
                else if ("pubDate".equals(tag)) cur.time = parseDate(txt.trim(), local);
            } else if (ev == XmlPullParser.END_TAG) {
                if ("item".equals(p.getName()) && cur != null) {
                    cur.local = local;
                    if (cur.title.length() > 0 && cur.link.startsWith("http")) {
                        if (!local && cur.source.length() == 0) cur.source = sourceFromTitle(cur.title);
                        if (!local) cur.title = stripSource(cur.title);
                        out.add(cur);
                    }
                    cur = null;
                }
                tag = null;
            }
            ev = p.next();
        }
        return out;
    }

    private static String sourceFromTitle(String t) {
        int i = t.lastIndexOf(" - ");
        return i > 0 ? t.substring(i + 3).trim() : "أخبار Google";
    }

    private static String stripSource(String t) {
        int i = t.lastIndexOf(" - ");
        if (i > 8) {
            String tail = t.substring(i + 3).trim();
            if (tail.length() < 40) return t.substring(0, i).trim();
        }
        return t;
    }

    private static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    private static long parseDate(String raw, boolean local) {
        try {
            if (!local) {
                SimpleDateFormat f = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.ENGLISH);
                return f.parse(raw).getTime();
            }
            String s = digits(raw);
            int day = 0, month = -1, year = 0, hour = 0, minute = 0;
            String[] parts = s.replace(",", " ").replace("،", " ").trim().split("\\s+");
            for (int i = 0; i < parts.length; i++) {
                String w = parts[i];
                if (w.matches("\\d+")) {
                    int v = Integer.parseInt(w);
                    if (v > 1900) year = v;
                    else if (day == 0) day = v;
                    else if (w.length() == 2 && minute == 0 && v < 60 && hour > 0) minute = v;
                    else if (hour == 0) hour = v;
                } else {
                    for (int m = 0; m < MONTHS.length; m++) {
                        if (w.contains(MONTHS[m])) month = m;
                    }
                    if (w.equals("م") || w.equals("مساء") || w.equals("PM")) {
                        if (hour > 0 && hour < 12) hour += 12;
                    }
                    if (w.equals("ص") || w.equals("صباحا")) {
                        if (hour == 12) hour = 0;
                    }
                }
            }
            Calendar c = Calendar.getInstance(Ui.CAIRO, Locale.US);
            if (year > 0) c.set(Calendar.YEAR, year);
            if (month >= 0) c.set(Calendar.MONTH, month);
            if (day > 0) c.set(Calendar.DAY_OF_MONTH, day);
            c.set(Calendar.HOUR_OF_DAY, hour);
            c.set(Calendar.MINUTE, minute);
            c.set(Calendar.SECOND, 0);
            return c.getTimeInMillis();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }

    private static String digits(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x0660 && ch <= 0x0669) sb.append((char) ('0' + (ch - 0x0660)));
            else if (ch >= 0x06F0 && ch <= 0x06F9) sb.append((char) ('0' + (ch - 0x06F0)));
            else sb.append(ch);
        }
        return sb.toString();
    }
}
