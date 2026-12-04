package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** News list rows: image, headline, source and time. */
public class NewsAdapter extends BaseAdapter {

    private final Context c;
    private final List<Models.NewsItem> items;
    private final View.OnClickListener click;

    public NewsAdapter(Context c, List<Models.NewsItem> items, View.OnClickListener click) {
        this.c = c;
        this.items = items;
        this.click = click;
    }

    public int getCount() {
        return items.size();
    }

    public Object getItem(int i) {
        return items.get(i);
    }

    public long getItemId(int i) {
        return i;
    }

    public View getView(int pos, View convert, ViewGroup parent) {
        Models.NewsItem it = items.get(pos);
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(c, 12), Ui.dp(c, 5), Ui.dp(c, 12), Ui.dp(c, 5));
        card.setLayoutParams(lp);
        card.setGravity(Gravity.CENTER_VERTICAL);

        if (it.image != null && it.image.length() > 4) {
            ImageView iv = new ImageView(c);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(c, 96), Ui.dp(c, 72));
            ip.setMarginEnd(Ui.dp(c, 10));
            iv.setLayoutParams(ip);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(c.getResources().getColor(R.color.surface2));
            ImgLoader.load(iv, it.image, pos);
            card.addView(iv);
        } else {
            TextView tile = new TextView(c);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Ui.dp(c, 96), Ui.dp(c, 72));
            tp.setMarginEnd(Ui.dp(c, 10));
            tile.setLayoutParams(tp);
            tile.setBackgroundColor(c.getResources().getColor(R.color.primaryDim));
            tile.setGravity(Gravity.CENTER);
            tile.setTextColor(Color.WHITE);
            tile.setTextSize(20);
            tile.setTypeface(null, Typeface.BOLD);
            String s = it.source != null && it.source.length() > 0 ? it.source.substring(0, 1) : "ك";
            tile.setText(s);
            card.addView(tile);
        }

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(c);
        title.setText(it.title);
        title.setTextColor(c.getResources().getColor(R.color.text));
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);
        title.setMaxLines(3);
        col.addView(title);

        TextView meta = new TextView(c);
        String src = it.source != null && it.source.length() > 0 ? it.source : (it.local ? "اليوم السابع" : "أخبار");
        meta.setText(src + " • " + Ui.ago(c, it.time));
        meta.setTextColor(c.getResources().getColor(R.color.textDim));
        meta.setTextSize(11);
        meta.setPadding(0, Ui.dp(c, 6), 0, 0);
        col.addView(meta);

        card.addView(col);
        card.setTag(it);
        card.setOnClickListener(click);
        return card;
    }
}
