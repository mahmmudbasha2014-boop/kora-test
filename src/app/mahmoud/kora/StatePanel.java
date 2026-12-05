package app.mahmoud.kora;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Loading / empty / error panel with a gold retry button. */
public class StatePanel {

    public final LinearLayout root;
    private final TextView wordmark;
    private ObjectAnimator pulse;
    private final TextView text;
    private final TextView button;

    public StatePanel(Context c, String buttonLabel, View.OnClickListener onButton) {
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(c, 26), Ui.dp(c, 44), Ui.dp(c, 26), Ui.dp(c, 26));

        wordmark = new TextView(c);
        wordmark.setText("IN GOAL");
        wordmark.setTextSize(15);
        wordmark.setTypeface(null, Typeface.BOLD);
        wordmark.setLetterSpacing(0.18f);
        wordmark.setTextColor(c.getResources().getColor(R.color.gold));
        wordmark.setGravity(Gravity.CENTER);
        root.addView(wordmark);

        text = new TextView(c);
        text.setTextColor(c.getResources().getColor(R.color.textDim));
        text.setTextSize(13);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 16));
        root.addView(text);

        button = new TextView(c);
        button.setText(buttonLabel);
        button.setTextColor(0xFF1A0D30);
        button.setTextSize(13);
        button.setTypeface(null, Typeface.BOLD);
        button.setBackgroundResource(R.drawable.bg_btn);
        button.setPadding(Ui.dp(c, 28), Ui.dp(c, 9), Ui.dp(c, 28), Ui.dp(c, 9));
        button.setOnClickListener(onButton);
        button.setVisibility(View.GONE);
        root.addView(button);
        root.setVisibility(View.GONE);
    }

    public void loading(String msg) {
        wordmark.setVisibility(View.VISIBLE);
        startPulse();
        text.setText(msg);
        button.setVisibility(View.GONE);
        root.setVisibility(View.VISIBLE);
    }

    public void message(String msg, boolean withRetry) {
        stopPulse();
        wordmark.setVisibility(View.GONE);
        text.setText(msg);
        button.setVisibility(withRetry ? View.VISIBLE : View.GONE);
        root.setVisibility(View.VISIBLE);
    }

    public void hide() {
        stopPulse();
        root.setVisibility(View.GONE);
    }

    private void startPulse() {
        if (pulse != null) return;
        pulse = ObjectAnimator.ofFloat(wordmark, "alpha", 1f, 0.3f);
        pulse.setDuration(900);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.setInterpolator(new LinearInterpolator());
        pulse.start();
    }

    private void stopPulse() {
        if (pulse != null) {
            pulse.cancel();
            pulse = null;
        }
        wordmark.setAlpha(1f);
    }
}
