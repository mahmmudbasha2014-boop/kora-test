package app.mahmoud.kora;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Tiny HTTP client (no external libraries). Rate limits and server hiccups get two retries. */
public class Net {

    public static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36";

    public static String get(String url) throws Exception {
        return get(url, null);
    }

    public static String get(String url, Map<String, String> headers) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return once(url, headers);
            } catch (Retry r) {
                last = r;
                try {
                    Thread.sleep(1200L + attempt * 900L);
                } catch (InterruptedException ignored) {
                }
            }
        }
        throw last != null ? last : new RuntimeException("HTTP fail");
    }

    private static class Retry extends Exception {
        Retry(String m) {
            super(m);
        }
    }

    private static String once(String url, Map<String, String> headers) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Encoding", "gzip");
        c.setRequestProperty("Accept-Language", "ar,en;q=0.8");
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
        }
        try {
            int code = c.getResponseCode();
            if (code == 429 || code == 500 || code == 502 || code == 503 || code == 504) {
                throw new Retry("HTTP " + code);
            }
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (in == null) throw new RuntimeException("HTTP " + code);
            String enc = c.getContentEncoding();
            if (enc != null && enc.toLowerCase().contains("gzip")) {
                in = new GZIPInputStream(in);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            if (code >= 400) throw new RuntimeException("HTTP " + code);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            c.disconnect();
        }
    }
}
