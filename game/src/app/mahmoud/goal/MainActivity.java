package app.mahmoud.goal;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

/** One screen: the 3D pitch, a joystick, two action buttons and the score. */
public class MainActivity extends Activity {

    private final Match match = new Match();
    private TextView score, timer, banner, hint;
    private Button restart;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        FrameLayout root = new FrameLayout(this);
        GameView view = new GameView(this, match);
        root.addView(view, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        score = text("٠ - ٠", 26, 0xFFFFFFFF, true);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        slp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        slp.topMargin = dp(10);
        root.addView(score, slp);

        timer = text("١ / ٠٠:٠٠", 14, 0xFFC4B5FD, false);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP | Gravity.END;
        tlp.topMargin = dp(14);
        tlp.rightMargin = dp(14);
        root.addView(timer, tlp);

        hint = text("حرّك اللاعب بالعصا، وباص وشوت بالأزرار", 12, 0xFFB4A3D2, false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        hlp.gravity = Gravity.TOP | Gravity.START;
        hlp.topMargin = dp(14);
        hlp.leftMargin = dp(14);
        root.addView(hint, hlp);

        banner = text("", 30, 0xFFF6C64A, true);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.CENTER;
        root.addView(banner, blp);

        Joystick stick = new Joystick();
        FrameLayout.LayoutParams jlp = new FrameLayout.LayoutParams(dp(150), dp(150));
        jlp.gravity = Gravity.BOTTOM | Gravity.START;
        jlp.leftMargin = dp(18);
        jlp.bottomMargin = dp(18);
        root.addView(stick, jlp);

        Button shoot = action("شوت", 0xFFF6C64A, 0xFF2A1A05);
        FrameLayout.LayoutParams shlp = new FrameLayout.LayoutParams(dp(96), dp(64));
        shlp.gravity = Gravity.BOTTOM | Gravity.END;
        shlp.rightMargin = dp(18);
        shlp.bottomMargin = dp(26);
        shoot.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                match.shootPressed = true;
            }
        });
        root.addView(shoot, shlp);

        Button pass = action("باص", 0xFF8B5CF6, 0xFFFFFFFF);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(84), dp(56));
        plp.gravity = Gravity.BOTTOM | Gravity.END;
        plp.rightMargin = dp(122);
        plp.bottomMargin = dp(30);
        pass.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                match.passPressed = true;
            }
        });
        root.addView(pass, plp);

        restart = action("ماتش جديد", 0xFF4ADE80, 0xFF08210F);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(dp(140), dp(52));
        rlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        rlp.bottomMargin = dp(30);
        restart.setVisibility(View.GONE);
        restart.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                match.newMatch();
                restart.setVisibility(View.GONE);
            }
        });
        root.addView(restart, rlp);

        setContentView(root);
        ui.post(tick);
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            score.setText(ar(match.scoreA) + " - " + ar(match.scoreB));
            int total = (int) match.clock;
            String t = pad(total / 60) + ":" + pad(total % 60);
            timer.setText("الشوط " + (match.half == 1 ? "الأول" : "التاني") + " · " + t);
            banner.setText(match.banner);
            hint.setText(match.finished ? "خلص الماتش" : "حرّك اللاعب بالعصا، وباص وشوت بالأزرار");
            restart.setVisibility(match.finished ? View.VISIBLE : View.GONE);
            ui.postDelayed(this, 150);
        }
    };

    private static String pad(int v) {
        return ar(v < 10 ? "0" + v : "" + v);
    }

    /** Latin digits to Arabic-Indic, so the score matches the rest of the app. */
    static String ar(Object in) {
        String s = String.valueOf(in);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append((char) ('٠' + (c - '0')));
            else sb.append(c);
        }
        return sb.toString();
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setShadowLayer(4f, 0f, 2f, 0xCC000000);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }

    private Button action(String label, int bg, int fg) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(17);
        b.setTextColor(fg);
        b.setTypeface(null, android.graphics.Typeface.BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(18));
        b.setBackground(d);
        b.setAlpha(0.92f);
        return b;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Drag-to-move stick; the knob position drives the controlled player. */
    private final class Joystick extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float kx, ky;
        private boolean active;

        Joystick() {
            super(MainActivity.this);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - dp(2);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x332A1A4A);
            c.drawCircle(cx, cy, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setColor(0x66C4B5FD);
            c.drawCircle(cx, cy, r, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(active ? 0xFFF6C64A : 0xAA8B5CF6);
            c.drawCircle(cx + kx * r, cy + ky * r, r * 0.36f, paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - dp(2);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                    active = true;
                    float dx = (e.getX() - cx) / r, dy = (e.getY() - cy) / r;
                    float len = (float) Math.sqrt(dx * dx + dy * dy);
                    if (len > 1f) {
                        dx /= len;
                        dy /= len;
                        len = 1f;
                    }
                    kx = dx;
                    ky = dy;
                    match.inX = dx;
                    match.inZ = -dy;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    active = false;
                    kx = ky = 0;
                    match.inX = 0;
                    match.inZ = 0;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(e);
        }
    }
}
