package app.mahmoud.kora;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Goal alerts for the favourite teams.
 * One background pass every 15 minutes, and only while alerts are switched on; it does nothing
 * in battery saver, and it does no work at all when none of the favourite teams is playing.
 */
public class Alerts {

    public static final String CHANNEL = "goals";
    public static final long EVERY = 15 * 60 * 1000L;
    private static final int REQ = 4242;

    public static void enable(Context c) {
        Store.setAlerts(c, true);
        channel(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pi(c);
        am.cancel(pi);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 60 * 1000L, EVERY, pi);
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                check(app, true);
            }
        }).start();
    }

    public static void disable(Context c) {
        Store.setAlerts(c, false);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c));
    }

    private static PendingIntent pi(Context c) {
        Intent i = new Intent(c, AlertReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, REQ, i, flags);
    }

    public static void channel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "أهداف فريقك", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("إشعار مع كل هدف في مباريات فرقك المفضلة");
        nm.createNotificationChannel(ch);
    }

    /** One background pass. Never call on the UI thread. */
    public static void check(Context c, boolean confirm) {
        if (!Store.alerts(c)) return;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        if (pm != null && pm.isPowerSaveMode()) {
            android.util.Log.i("Kora", "alerts: skipped, battery saver");
            return;
        }
        if (confirm) {
            notify(c, "إشعارات الأهداف اتفعلت", "هتنبهك مع كل هدف في مباريات فرقك المفضلة. تقدر تقفلها من نفس زرار الجرس.");
        }
        Set<String> favs = Store.favourites(c);
        if (favs.isEmpty()) {
            android.util.Log.i("Kora", "alerts: no favourite teams yet");
            return;
        }
        try {
            List<Models.MatchItem> all = MatchRepo.matches(MatchRepo.day(0), true);
            SharedPreferences p = c.getSharedPreferences("kora", Context.MODE_PRIVATE);
            Set<String> liveKeys = new HashSet<String>();
            int live = 0;
            int goals = 0;
            for (Models.MatchItem m : all) {
                if (!m.live) continue;
                if (!Store.isFavourite(c, m.home) && !Store.isFavourite(c, m.away)) continue;
                live++;
                String key = "sc" + m.gameId;
                liveKeys.add(key);
                String now = m.homeScore + "-" + m.awayScore;
                String before = p.getString(key, null);
                if (before != null && !before.equals(now)) {
                    goals++;
                    String minute = m.elapsed > 0 ? m.elapsed + "'" : "مباشر";
                    notify(c, m.homeAr + " " + m.homeScore + "، " + m.awayAr + " " + m.awayScore,
                            m.leagueName + " · " + minute + " · هدف جديد");
                }
                p.edit().putString(key, now).apply();
            }
            // forget matches that are no longer live today, so the stored scores do not pile up
            Map<String, ?> stored = p.getAll();
            SharedPreferences.Editor ed = p.edit();
            for (String k : stored.keySet()) {
                if (k.startsWith("sc") && !liveKeys.contains(k)) ed.remove(k);
            }
            ed.apply();
            android.util.Log.i("Kora", "alerts: live=" + live + " goals=" + goals);
        } catch (Exception e) {
            android.util.Log.w("Kora", "alerts fail: " + e);
        }
    }

    private static void notify(Context c, String title, String text) {
        channel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Intent open = new Intent(c, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setWhen(System.currentTimeMillis());
        try {
            nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
        } catch (Exception e) {
            android.util.Log.w("Kora", "notify fail: " + e);
        }
    }
}
