package app.mahmoud.kora;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.PowerManager;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Alerts for the favourite teams: kickoff, every goal, and the final whistle.
 * A 15-minute alarm is the watchdog that notices a match has started; once a favourite
 * match is live the LiveService takes over and checks every 150 seconds, then stops itself
 * when nothing of ours is playing.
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
        LiveService.stop(c);
    }

    private static PendingIntent pi(Context c) {
        Intent i = new Intent(c, AlertReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, REQ, i, flags);
    }

    /** High importance channel with sound and vibration, so MIUI does not bury the alert. */
    public static void channel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel old = nm.getNotificationChannel(CHANNEL);
        if (old != null && old.getImportance() >= NotificationManager.IMPORTANCE_HIGH) return;
        if (old != null) nm.deleteNotificationChannel(CHANNEL);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "أهداف فريقك", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("إشعار مع بداية الماتش وكل هدف والنهاية لفرقك المفضلة");
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 400, 200, 400});
        ch.enableLights(true);
        ch.setLightColor(0xFFF6C64A);
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
        ch.setBypassDnd(false);
        nm.createNotificationChannel(ch);
    }

    /** True when the user allowed notifications and the channel is not blocked. */
    public static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = nm.getNotificationChannel(CHANNEL);
            if (ch != null && ch.getImportance() == NotificationManager.IMPORTANCE_NONE) return false;
        }
        return true;
    }

    public static boolean batteryUnrestricted(Context c) {
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    /** One pass that also drives the live service. Returns true while a favourite match is live. */
    public static boolean pass(Context c) {
        return run(c, false);
    }

    /** One background pass. Never call on the UI thread. */
    public static void check(Context c, boolean confirm) {
        run(c, confirm);
    }

    private static boolean run(Context c, boolean confirm) {
        if (!Store.alerts(c)) {
            LiveService.stop(c);
            return false;
        }
        if (confirm) {
            notify(c, "إشعارات فريقك اتفعلت",
                    "هنبعتلك مع بداية الماتش وكل هدف والنهاية. لو مش بتوصل على شاومي، افتح إعدادات الإشعارات من زرار الجرس.");
        }
        Set<String> favs = Store.favourites(c);
        if (favs.isEmpty()) {
            android.util.Log.i("Kora", "alerts: no favourite teams yet");
            return false;
        }
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        boolean saver = pm != null && pm.isPowerSaveMode();
        boolean anyLive = false;
        try {
            List<Models.MatchItem> all = MatchRepo.matches(MatchRepo.day(0), true);
            SharedPreferences p = c.getSharedPreferences("kora", Context.MODE_PRIVATE);
            Set<String> liveKeys = new HashSet<String>();
            int live = 0;
            int sent = 0;
            for (Models.MatchItem m : all) {
                if (!Store.isFavourite(c, m.home) && !Store.isFavourite(c, m.away)) continue;
                String key = "sc" + m.gameId;
                String now = m.homeScore + "-" + m.awayScore + (m.finished ? "F" : m.live ? "L" : "S");
                String before = p.getString(key, null);
                if (m.live) {
                    live++;
                    anyLive = true;
                    liveKeys.add(key);
                }
                if (before == null) {
                    // first sight of this match: only announce a kickoff we can still catch
                    if (m.live && !saver) {
                        sent++;
                        notify(c, "بداية الماتش", m.homeAr + " × " + m.awayAr + " · " + m.leagueName);
                    }
                } else if (!before.equals(now)) {
                    String wasState = before.substring(before.length() - 1);
                    if (m.live && !saver) {
                        boolean goal = !before.startsWith(m.homeScore + "-" + m.awayScore);
                        sent++;
                        if (goal) {
                            String minute = m.elapsed > 0 ? m.elapsed + "'" : "مباشر";
                            notify(c, m.homeAr + " " + m.homeScore + "، " + m.awayAr + " " + m.awayScore,
                                    "هدف · " + m.leagueName + " · " + minute);
                        }
                    } else if (m.finished && !"F".equals(wasState) && !saver) {
                        sent++;
                        notify(c, "نهاية الماتش", m.homeAr + " " + m.homeScore + "، " + m.awayAr
                                + " " + m.awayScore + " · " + m.leagueName);
                    }
                }
                p.edit().putString(key, now).apply();
            }
            Map<String, ?> stored = p.getAll();
            SharedPreferences.Editor ed = p.edit();
            for (String k : stored.keySet()) {
                if (k.startsWith("sc") && !liveKeys.contains(k)) ed.remove(k);
            }
            ed.apply();
            android.util.Log.i("Kora", "alerts: live=" + live + " sent=" + sent + " saver=" + saver);
        } catch (Exception e) {
            android.util.Log.w("Kora", "alerts fail: " + e);
        }
        if (anyLive && !saver) LiveService.start(c);
        else LiveService.stop(c);
        return anyLive;
    }

    /** Schedules the test notification a few seconds out, so it lands with the app in the background. */
    public static void testLater(Context c, int seconds) {
        Intent i = new Intent(c, AlertReceiver.class);
        i.putExtra("test", true);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, 999, i, flags);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + seconds * 1000L, pi);
        android.util.Log.i("Kora", "alerts: test scheduled in " + seconds + "s");
    }

    /** A real notification through the same channel, used by the in-app test button. */
    public static void test(Context c) {
        notify(c, "إشعار تجريبي", "لو وصلتك دي، يبقى الإشعارات شغالة على الجهاز.");
    }

    public static void notify(Context c, String title, String text) {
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
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE)
                .setPriority(Notification.PRIORITY_HIGH)
                .setWhen(System.currentTimeMillis());
        try {
            nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
        } catch (Exception e) {
            android.util.Log.w("Kora", "notify fail: " + e);
        }
    }
}
