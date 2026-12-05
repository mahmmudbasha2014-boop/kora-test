package app.mahmoud.kora;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Loading / empty / error panel with a gold retry button. */
public class StatePanel {

    public final LinearLayout root;
    private final ProgressBar spinner;
    private final TextView text;
    private final TextView button;

    public StatePanel(Context c, String buttonLabel, View.OnClickListener onButton) {
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(c, 26), Ui.dp(c, 44), Ui.dp(c, 26), Ui.dp(c, 26));

        spinner = new ProgressBar(c);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(c.getResources().getColor(R.color.gold)));
        root.addView(spinner, new LinearLayout.LayoutParams(Ui.dp(c, 34), Ui.dp(c, 34)));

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
        spinner.setVisibility(View.VISIBLE);
        text.setText(msg);
        button.setVisibility(View.GONE);
        root.setVisibility(View.VISIBLE);
    }

    public void message(String msg, boolean withRetry) {
        spinner.setVisibility(View.GONE);
        text.setText(msg);
        button.setVisibility(withRetry ? View.VISIBLE : View.GONE);
        root.setVisibility(View.VISIBLE);
    }

    public void hide() {
        root.setVisibility(View.GONE);
    }
}
