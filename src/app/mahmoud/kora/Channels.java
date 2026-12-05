package app.mahmoud.kora;

import java.util.ArrayList;
import java.util.List;

/**
 * TV channel per match, scraped from yallakora's "matches today" page.
 * Best effort only: any failure leaves the channel empty and the match untouched.
 */
public class Channels {

    private static final String URL = "https://www.yallakora.com/matches-center/";
    private static String html = "";
    private static long htmlAt = 0;

    /** Fills m.channel for matches on today's page. Never throws. */
    public static void fill(List<Models.MatchItem> items) {
        try {
            if (items == null || items.isEmpty()) return;
            String page = page();
            if (page.length() == 0) return;
            for (Models.MatchItem m : items) {
                if (m.channel.length() > 0) continue;
                String ch = find(page, m.homeAr, m.awayAr);
                if (ch.length() > 0) m.channel = ch;
            }
        } catch (Exception e) {
            android.util.Log.w("Kora", "channels: " + e);
        }
    }

    /** The channel for one pair of clubs on today's page, or "". */
    public static String one(String homeAr, String awayAr) {
        try {
            return find(page(), homeAr, awayAr);
        } catch (Exception e) {
            return "";
        }
    }

    private static synchronized String page() throws Exception {
        if (html.length() > 0 && System.currentTimeMillis() - htmlAt < 10 * 60 * 1000L) return html;
        String s = Net.get(URL);
        if (s == null) return "";
        html = s;
        htmlAt = System.currentTimeMillis();
        return html;
    }

    private static String find(String page, String homeAr, String awayAr) {
        String h = norm(homeAr);
        String a = norm(awayAr);
        if (h.length() == 0 || a.length() == 0) return "";
        String[] blocks = page.split("liveScoreMatchId=\"");
        String found = "";
        int hits = 0;
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            String text = norm(strip(block));
            if (!text.contains(h) || !text.contains(a)) continue;
            String ch = channelOf(block);
            if (ch.length() == 0) continue;
            hits++;
            if (found.length() == 0) found = ch;
        }
        return hits == 1 ? found : "";
    }

    private static String channelOf(String block) {
        int i = block.indexOf("icon-channel");
        if (i < 0) return "";
        int gt = block.indexOf('>', i);
        if (gt < 0) return "";
        int lt = block.indexOf('<', gt);
        if (lt < 0) return "";
        String s = block.substring(gt + 1, lt).trim();
        if (s.length() < 2 || s.length() > 40) return "";
        return s;
    }

    private static String strip(String s) {
        StringBuilder b = new StringBuilder(s.length());
        boolean tag = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '<') { tag = true; continue; }
            if (c == '>') { tag = false; b.append(' '); continue; }
            if (!tag) b.append(c);
        }
        return b.toString();
    }

    /** Same normalisation the name dictionaries use, so spelling variants still match. */
    static String norm(String s) {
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
}
