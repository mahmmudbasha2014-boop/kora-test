package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Image loader: memory cache, disk cache, and decoding at the size the screen needs
 * (a 96px crest or a 900px slider card never gets decoded at full source size).
 */
public class ImgLoader {

    private static LruCache<String, Bitmap> mem;
    private static ExecutorService pool = Executors.newFixedThreadPool(4);
    private static Handler main = new Handler(Looper.getMainLooper());
    private static File dir;
    private static final long DISK_MAX = 40L * 1024 * 1024;

    public static void init(Context c) {
        if (mem != null) return;
        int kb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 6);
        mem = new LruCache<String, Bitmap>(kb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
        dir = new File(c.getCacheDir(), "img");
        if (!dir.exists()) dir.mkdirs();
        pool.execute(new Runnable() {
            public void run() {
                trim();
            }
        });
    }

    public static void load(final ImageView view, final String url, final int tag) {
        load(view, url, tag, 0);
    }

    /**
     * @param reqW the width the image will be shown at, in pixels; 0 means "no resize".
     *             Kept on screen until the bitmap arrives, so nothing flashes.
     */
    public static void load(final ImageView view, final String url, final int tag, final int reqW) {
        if (url == null || url.length() == 0) return;
        final String real = ImageUrl.thumb(url, reqW);
        final String key = reqW > 0 ? real + "#" + reqW : real;
        view.setTag(tag);
        Bitmap cached = mem.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        pool.execute(new Runnable() {
            public void run() {
                final Bitmap bmp = fetch(real, reqW);
                if (bmp == null) return;
                mem.put(key, bmp);
                main.post(new Runnable() {
                    public void run() {
                        Object t = view.getTag();
                        if (t instanceof Integer && ((Integer) t).intValue() == tag) {
                            view.setImageBitmap(bmp);
                        }
                    }
                });
            }
        });
    }

    private static Bitmap fetch(String url) {
        return fetch(url, 0);
    }

    private static Bitmap fetch(String url, int reqW) {
        try {
            String name = Integer.toHexString(url.hashCode());
            File f = new File(dir, name);
            if (f.exists() && f.length() > 0) {
                Bitmap b = decode(f, reqW);
                if (b != null) {
                    f.setLastModified(System.currentTimeMillis());
                    return b;
                }
                f.delete();
            }
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", Net.UA);
            c.setRequestProperty("Referer", "https://www.youm7.com/");
            InputStream in = c.getInputStream();
            File tmp = new File(dir, name + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            c.disconnect();
            if (!tmp.renameTo(f)) {
                tmp.delete();
                return null;
            }
            Bitmap b = decode(f, reqW);
            if (b == null) f.delete();
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap decode(File f, int reqW) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        if (reqW > 0 && o.outWidth > 0) {
            while (o.outWidth / (sample * 2) >= reqW) sample *= 2;
        }
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
    }

    /** Drops the oldest cached images once the disk cache grows past its budget. */
    private static void trim() {
        try {
            File[] all = dir.listFiles();
            if (all == null || all.length == 0) return;
            long total = 0;
            for (File f : all) total += f.length();
            if (total <= DISK_MAX) return;
            Arrays.sort(all, new Comparator<File>() {
                public int compare(File a, File b) {
                    return Long.compare(a.lastModified(), b.lastModified());
                }
            });
            for (File f : all) {
                if (total <= DISK_MAX * 3 / 4) break;
                total -= f.length();
                f.delete();
            }
        } catch (Exception ignored) {
        }
    }

    /** Warms the disk+memory cache for a list of urls without touching any view. */
    public static void prefetch(final List<String> urls) {
        prefetch(urls, 0);
    }

    public static void prefetch(final List<String> urls, final int reqW) {
        if (urls == null || urls.isEmpty()) return;
        pool.execute(new Runnable() {
            public void run() {
                for (int i = 0; i < urls.size(); i++) {
                    String u = urls.get(i);
                    if (u == null || u.length() == 0) continue;
                    String real = ImageUrl.thumb(u, reqW);
                    String key = reqW > 0 ? real + "#" + reqW : real;
                    if (mem.get(key) != null) continue;
                    Bitmap b = fetch(real, reqW);
                    if (b != null) mem.put(key, b);
                }
            }
        });
    }
}
