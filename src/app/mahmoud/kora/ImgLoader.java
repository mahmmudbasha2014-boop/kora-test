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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small image loader with memory + disk cache. */
public class ImgLoader {

    private static LruCache<String, Bitmap> mem;
    private static ExecutorService pool = Executors.newFixedThreadPool(4);
    private static Handler main = new Handler(Looper.getMainLooper());
    private static File dir;

    public static void init(Context c) {
        if (mem != null) return;
        int kb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        mem = new LruCache<String, Bitmap>(kb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
        dir = new File(c.getCacheDir(), "img");
        if (!dir.exists()) dir.mkdirs();
    }

    public static void load(final ImageView view, final String url, final int tag) {
        if (url == null || url.length() == 0) {
            view.setImageDrawable(null);
            return;
        }
        view.setTag(tag);
        Bitmap cached = mem.get(url);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageDrawable(null);
        pool.execute(new Runnable() {
            public void run() {
                final Bitmap bmp = fetch(url);
                if (bmp == null) return;
                mem.put(url, bmp);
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
        try {
            String name = Integer.toHexString(url.hashCode());
            File f = new File(dir, name);
            if (f.exists() && f.length() > 0) {
                Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (b != null) return b;
            }
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", Net.UA);
            c.setRequestProperty("Referer", "https://www.youm7.com/");
            InputStream in = c.getInputStream();
            FileOutputStream out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            c.disconnect();
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (b == null) f.delete();
            return b;
        } catch (Exception e) {
            return null;
        }
    }
}
