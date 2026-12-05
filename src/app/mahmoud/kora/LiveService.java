package app.mahmoud.kora;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * Keeps checking the score every 150 seconds while one of the favourite teams is playing,
 * so a goal alert lands within a couple of minutes instead of waiting for the 15-minute alarm.
 * It stops itself as soon as no favourite match is live.
 */
public class LiveService extends Service {

    public static final String CHANNEL = "live";
    private static final long EVERY = 150 * 1000L;
    private static final int ONGOING_ID = 9911;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            new Thread(new Runnable() {
                public void run() {
                    boolean stillLive = Alerts.pass(getApplicationContext());
                    if (!stillLive) {
                        handler.post(new Runnable() {
                            public void run() {
                                stopSelf();
                            }
                        });
                        return;
                    }
                    handler.postDelayed(this, EVERY);
                }
            }).start();
        }
    };

    public static void start(Context c) {
        try {
            Intent i = new Intent(c, LiveService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception e) {
            android.util.Log.w("Kora", "live service start: " + e);
        }
    }

    public static void stop(Context c) {
        try {
            c.stopService(new Intent(c, LiveService.class));
        } catch (Exception ignored) {
        }
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(ONGOING_ID, ongoing());
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    public IBinder onBind(Intent i) {
        return null;
    }

    private Notification ongoing() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "متابعة مباشرة",
                        NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("بتفضل شغالة وقت ماتش فريقك عشان الأهداف توصلك بسرعة");
                nm.createNotificationChannel(ch);
            }
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_bell)
                .setContentTitle("متابعة ماتش فريقك")
                .setContentText("بنحدّث النتيجة كل دقيقتين ونبعتلك مع كل هدف")
                .setOngoing(true)
                .setContentIntent(pi);
        return b.build();
    }
}
