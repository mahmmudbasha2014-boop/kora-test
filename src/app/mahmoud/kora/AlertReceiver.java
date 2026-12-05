package app.mahmoud.kora;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires every 15 minutes while alerts are on and runs one goal check off the main thread. */
public class AlertReceiver extends BroadcastReceiver {

    public void onReceive(Context c, Intent i) {
        if (i != null && i.getBooleanExtra("test", false)) {
            Alerts.notify(c, "إشعار تجريبي", "لو وصلتك دي، يبقى الإشعارات شغالة والتطبيق في الخلفية.");
            return;
        }
        if (!Store.alerts(c)) return;
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                Alerts.check(app, false);
            }
        }).start();
    }
}
