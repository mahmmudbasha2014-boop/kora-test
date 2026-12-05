package app.mahmoud.kora;

import java.net.URLEncoder;

/**
 * Rewrites a full size picture url into the small variant the screen actually shows.
 * Both sources support server side resizing, so the phone downloads 3-20 KB instead of 120 KB.
 */
public class ImageUrl {

    public static String thumb(String url, int width) {
        if (url == null || url.length() < 10) return url;
        try {
            if (url.contains("365scores.com") && !url.contains("imagecache.365scores.com") && width > 0) {
                int w = width <= 220 ? 220 : width <= 420 ? 420 : 640;
                return "https://imagecache.365scores.com/image/fetch/w_" + w + ",f_jpg,q_auto/"
                        + URLEncoder.encode(url, "UTF-8").replace("+", "%20");
            }
            if (url.contains("img.youm7.com") && url.contains("/large/")) {
                if (width > 0 && width <= 280) return url.replace("/large/", "/Small/");
                if (width > 280) return url.replace("/large/", "/medium/");
            }
        } catch (Exception ignored) {
        }
        return url;
    }
}
