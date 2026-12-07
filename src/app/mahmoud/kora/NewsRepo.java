package app.mahmoud.kora;

import android.content.Context;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.StringReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * News from free Arabic sources, fetched in parallel and cached on disk so the screen has
 * something to show the instant it opens:
 *   - Youm7 sport RSS (has photos)
 *   - 365scores news per competition (Arabic, has photos, tiny JSON)
 *   - Google News RSS for breadth (no photos)
 */
public class NewsRepo {

    private static final String YOUM7 = "https://www.youm7.com/rss/SectionRss?SectionID=298";
    private static final String GNEWS = "https://news.google.com/rss/search?q=";
    private static final String NEWS365 = "https://webws.365scores.com/web/news/?appTypeId=5&langId=27&competitions=";

    private static final String[] LOCAL_COMPS = {"552", "624", "5595"};
    private static final String[] WORLD_COMPS = {"7", "11", "17", "25", "35", "624", "649"};

    private static final String[] LOCAL_QUERIES = {
            "\"\u0627\u0644\u0623\u0647\u0644\u064a\" \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645",
            "\"\u0627\u0644\u0632\u0645\u0627\u0644\u0643\" \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645",
            "\u0627\u0644\u062f\u0648\u0631\u064a \u0627\u0644\u0645\u0635\u0631\u064a \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645",
            "\u0645\u0646\u062a\u062e\u0628 \u0645\u0635\u0631 \u0643\u0631\u0629 \u0627\u0644\u0642\u062f\u0645"
    };

    private static final ExecutorService pool = Executors.newFixedThreadPool(8);
    private static Context app;
    private static final List<Models.NewsItem>[] mem = new List[2];
    private static final long[] memAt = new long[2];

    public static void init(Context c) {
        if (app == null) app = c.getApplicationContext();
    }

    private static String key(int mode) {
        return mode == 1 ? "news_world_v1.json" : "news_local_v1.json";
    }

    /** Memory, then disk. Never touches the network, so it can run on the UI thread. */
    public static List<Models.NewsItem> cached(int mode) {
        int i = mode == 1 ? 1 : 0;
        if (mem[i] != null && !mem[i].isEmpty()) return mem[i];
        List<Models.NewsItem> disk = readDisk(mode);
        if (disk != null && !disk.isEmpty()) {
            mem[i] = disk;
            return disk;
        }
        return null;
    }

    public static boolean fresh(int mode) {
        int i = mode == 1 ? 1 : 0;
        return mem[i] != null && !mem[i].isEmpty() && System.currentTimeMillis() - memAt[i] < 3 * 60 * 1000L;
    }

    public static List<Models.NewsItem> local(boolean force) throws Exception {
        return load(0, force);
    }

    public static List<Models.NewsItem> world(boolean force) throws Exception {
        return load(1, force);
    }

    private static List<Models.NewsItem> load(final int mode, boolean force) throws Exception {
        int i = mode == 1 ? 1 : 0;
        if (!force && mem[i] != null && !mem[i].isEmpty()
                && System.currentTimeMillis() - memAt[i] < 3 * 60 * 1000L) {
            return mem[i];
        }
        long t0 = System.currentTimeMillis();
        List<Callable<List<Models.NewsItem>>> jobs = new ArrayList<Callable<List<Models.NewsItem>>>();
        jobs.add(new Callable<List<Models.NewsItem>>() {
            public List<Models.NewsItem> call() throws Exception {
                List<Models.NewsItem> y = parse(Net.get(YOUM7), true);
                android.util.Log.d("Kora", "youm7 items=" + y.size());
                return y;
            }
        });
        String[] comps = mode == 1 ? WORLD_COMPS : LOCAL_COMPS;
        for (int k = 0; k < comps.length; k++) {
            final String comp = comps[k];
            jobs.add(new Callable<List<Models.NewsItem>>() {
                public List<Models.NewsItem> call() throws Exception {
                    List<Models.NewsItem> out = parse365(Net.get(NEWS365 + comp), mode == 1);
                    return out;
                }
            });
        }
        String[] queries = mode == 1 ? new String[]{null} : LOCAL_QUERIES;
        for (int k = 0; k < queries.length; k++) {
            final String q = queries[k];
            jobs.add(new Callable<List<Models.NewsItem>>() {
                public List<Models.NewsItem> call() throws Exception {
                    String url = q == null ? worldQuery() : gnews(q);
                    List<Models.NewsItem> g = parse(Net.get(url), false);
                    if (g.size() > 40) g = new ArrayList<Models.NewsItem>(g.subList(0, 40));
                    if (q != null) for (Models.NewsItem it : g) it.local = true;
                    return g;
                }
            });
        }

        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        List<Future<List<Models.NewsItem>>> futures;
        try {
            futures = pool.invokeAll(jobs, 12, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            futures = new ArrayList<Future<List<Models.NewsItem>>>();
        }
        for (Future<List<Models.NewsItem>> f : futures) {
            try {
                if (f.isCancelled()) continue;
                List<Models.NewsItem> part = f.get();
                if (part != null) out.addAll(part);
            } catch (Exception ignored) {
            }
        }
        android.util.Log.i("Kora", "news mode " + mode + " fetched " + out.size()
                + " in " + (System.currentTimeMillis() - t0) + "ms");
        if (out.isEmpty()) {
            List<Models.NewsItem> fallback = cached(mode);
            if (fallback != null && !fallback.isEmpty()) return fallback;
            throw new Exception("no news");
        }
        out = clean(out);
        if (out.size() > 150) out = new ArrayList<Models.NewsItem>(out.subList(0, 150));
        out = boostImages(out, 14, 6);
        mem[i] = out;
        memAt[i] = System.currentTimeMillis();
        writeDisk(mode, out);
        return out;
    }

    private static String worldQuery() {
        return GNEWS + "(%D8%AF%D9%88%D8%B1%D9%8A%20%D8%A3%D8%A8%D8%B7%D8%A7%D9%84%20%D8%A3%D9%88%D8%B1%D9%88%D8%A8%D8%A7"
                + "%20OR%20%D8%A7%D9%84%D8%AF%D9%88%D8%B1%D9%8A%20%D8%A7%D9%84%D8%A5%D9%86%D8%AC%D9%84%D9%8A%D8%B2%D9%8A"
                + "%20OR%20%D8%B1%D9%8A%D8%A7%D9%84%20%D9%85%D8%AF%D8%B1%D9%8A%D8%AF%20OR%20%D8%A8%D8%B1%D8%B4%D9%84%D9%88%D9%86%D8%A9"
                + "%20OR%20%D9%83%D8%B1%D8%A9%20%D8%A7%D9%84%D9%82%D8%AF%D9%85)&hl=ar&gl=EG&ceid=EG:ar";
    }

    /** Pulls a few photo stories to the top of the list, so the first screen is never all placeholders. */
    private static List<Models.NewsItem> boostImages(List<Models.NewsItem> items, int window, int want) {
        int have = 0;
        for (int i = 0; i < items.size() && i < window; i++) {
            if (items.get(i).image != null && items.get(i).image.length() > 4) have++;
        }
        if (have >= want) return items;
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        List<Models.NewsItem> withImg = new ArrayList<Models.NewsItem>();
        List<Models.NewsItem> rest = new ArrayList<Models.NewsItem>();
        for (Models.NewsItem it : items) {
            if (it.image != null && it.image.length() > 4 && withImg.size() < want) withImg.add(it);
            else rest.add(it);
        }
        out.addAll(withImg);
        out.addAll(rest);
        return out;
    }

    /**
     * The publisher reuses archive photos: an image uploaded long before the story is not the
     * story's own photo, so the row shows the source letter tile instead of another player.
     */
    private static boolean imageBelongsToStory(String url, long storyTime) {
        if (url == null || url.length() < 5) return false;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("/uploads/(\\d{4})/(\\d{2})/").matcher(url);
        if (!m.find()) return true;
        try {
            java.util.Calendar c = java.util.Calendar.getInstance(Ui.CAIRO);
            c.clear();
            c.set(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) - 1, 1);
            long uploaded = c.getTimeInMillis();
            long story = storyTime > 0 ? storyTime : System.currentTimeMillis();
            return (story - uploaded) <= 60L * 24L * 3600L * 1000L;
        } catch (Exception e) {
            return true;
        }
    }

    private static List<Models.NewsItem> parse365(String json, boolean world) {
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("news");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title", "");
                String url = o.optString("url", "");
                if (title.length() < 8 || !url.startsWith("http")) continue;
                Models.NewsItem it = new Models.NewsItem();
                it.title = title;
                it.link = url;
                String img365 = o.optString("image", "");
                it.image = imageBelongsToStory(img365, it.time) ? img365 : "";
                it.source = "365Scores";
                it.local = !world;
                it.time = isoTime(o.optString("publishDate", ""));
                out.add(it);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static long isoTime(String s) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            String t = s.length() > 19 ? s.substring(0, 19) : s;
            return f.parse(t).getTime();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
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

    // ---------------------------------------------------------------- disk cache

    private static File file(int mode) {
        return new File(app.getCacheDir(), key(mode));
    }

    private static void writeDisk(int mode, List<Models.NewsItem> items) {
        try {
            JSONObject root = new JSONObject();
            root.put("at", System.currentTimeMillis());
            JSONArray arr = new JSONArray();
            for (Models.NewsItem it : items) {
                JSONObject o = new JSONObject();
                o.put("t", it.title);
                o.put("l", it.link);
                o.put("s", it.source);
                o.put("i", it.image);
                o.put("m", it.time);
                o.put("c", it.local);
                arr.put(o);
            }
            root.put("items", arr);
            File f = file(mode);
            File tmp = new File(f.getAbsolutePath() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(root.toString().getBytes("UTF-8"));
            out.close();
            if (!tmp.renameTo(f)) tmp.delete();
        } catch (Exception e) {
            android.util.Log.w("Kora", "news cache write fail " + e);
        }
    }

    private static List<Models.NewsItem> readDisk(int mode) {
        try {
            File f = file(mode);
            if (!f.exists() || f.length() == 0) return null;
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(buf);
            in.close();
            if (n <= 0) return null;
            JSONObject root = new JSONObject(new String(buf, 0, n, "UTF-8"));
            JSONArray arr = root.optJSONArray("items");
            if (arr == null) return null;
            List<Models.NewsItem> out = new ArrayList<Models.NewsItem>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Models.NewsItem it = new Models.NewsItem();
                it.title = o.optString("t", "");
                it.link = o.optString("l", "");
                it.source = o.optString("s", "");
                it.image = o.optString("i", "");
                it.time = o.optLong("m", 0);
                it.local = o.optBoolean("c", false);
                if (it.title.length() > 0) out.add(it);
            }
            android.util.Log.i("Kora", "news cache read mode " + mode + ": " + out.size());
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- rss parsing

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
