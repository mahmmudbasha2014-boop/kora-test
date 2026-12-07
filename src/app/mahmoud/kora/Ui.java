package app.mahmoud.kora;

import android.content.Context;
import android.util.TypedValue;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Small UI helpers: dimensions, Cairo time, Arabic relative time, chips. */
public class Ui {

    public static final TimeZone CAIRO = TimeZone.getTimeZone("Africa/Cairo");

    /** Arabic counted noun: 1 -> one, 2 -> dual, 3-10 -> plural, 11+ -> singular. */
    public static String count(int n, String one, String two, String few, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        int mod = n % 100;
        if (mod >= 3 && mod <= 10) return n + " " + few;
        return n + " " + many;
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static String time(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
        f.setTimeZone(CAIRO);
        return f.format(new Date(millis));
    }

    private static final String[] MONTHS_AR = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};

    /** Egyptian-style clock: 3:00 العصر, 10:00 مساءً. */
    public static String timeAr(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance(CAIRO);
        c.setTimeInMillis(millis);
        int h = c.get(java.util.Calendar.HOUR_OF_DAY);
        int m = c.get(java.util.Calendar.MINUTE);
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        String mm = m < 10 ? "0" + m : String.valueOf(m);
        String part;
        if (h < 5) part = "الفجر";
        else if (h < 12) part = "الصبح";
        else if (h < 14) part = "الظهر";
        else if (h < 17) part = "العصر";
        else part = "مساءً";
        return h12 + ":" + mm + " " + part;
    }

    public static String dayMonth(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance(CAIRO);
        c.setTimeInMillis(millis);
        return c.get(java.util.Calendar.DAY_OF_MONTH) + " " + MONTHS_AR[c.get(java.util.Calendar.MONTH)];
    }

    private static final String[] WEEKDAYS_AR = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};

    public static String weekdayAr(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance(CAIRO);
        c.setTimeInMillis(millis);
        return WEEKDAYS_AR[c.get(java.util.Calendar.DAY_OF_WEEK) - 1];
    }

    public static int dayOfMonth(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance(CAIRO);
        c.setTimeInMillis(millis);
        return c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    public static String dayKey(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(CAIRO);
        return f.format(new Date(millis));
    }

    public static String dayTime(long millis) {
        return dayMonth(millis) + " " + time(millis);
    }

    public static String ago(Context c, long millis) {
        long diff = System.currentTimeMillis() - millis;
        if (diff < 0) diff = 0;
        long min = diff / 60000L;
        if (min < 2) return "الآن";
        if (min < 60) return "منذ " + min + " دقيقة";
        long hr = min / 60;
        if (hr == 1) return "منذ ساعة";
        if (hr == 2) return "منذ ساعتين";
        if (hr < 24) return "منذ " + hr + " ساعات";
        long day = hr / 24;
        if (day == 1) return "أمس";
        if (day == 2) return "منذ يومين";
        if (day < 7) return "منذ " + day + " أيام";
        return dayTime(millis);
    }

    public static TextView chip(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        int p = dp(c, 8);
        t.setPadding(dp(c, 14), p, dp(c, 14), p);
        return t;
    }

    public static void chipState(TextView t, boolean on) {
        Context c = t.getContext();
        t.setBackgroundResource(on ? R.drawable.bg_chip_on : R.drawable.bg_chip);
        t.setTextColor(on ? 0xFF1A0D30 : c.getResources().getColor(R.color.textDim));
        t.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }
}
