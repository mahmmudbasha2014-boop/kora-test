package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * News rows: thumbnail, headline, source in gold and relative time.
 * Rows are recycled, and the letter tile is the picture slot's own background, so a row never
 * shows an empty box while its photo is still coming.
 */
public class NewsAdapter extends BaseAdapter {

    private final Context c;
    private final List<Models.NewsItem> items;
    private final View.OnClickListener click;

    private static class Holder {
        LinearLayout card;
        FrameLayout pic;
        TextView letter;
        ImageView img;
        TextView title;
        TextView meta;
    }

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
        Holder h;
        if (convert != null && convert.getTag() instanceof Holder) {
            h = (Holder) convert.getTag();
        } else {
            h = build();
            convert = h.card;
            convert.setTag(h);
        }
        h.title.setText(it.title);
        String src = it.source != null && it.source.length() > 0 ? it.source : "أخبار";
        h.meta.setText(src + " • " + Ui.ago(c, it.time));
        String letter = src.length() > 0 ? src.substring(0, 1) : "•";
        h.letter.setText(letter);
        boolean hasImage = it.image != null && it.image.length() > 4;
        if (hasImage) {
            // clear first: a recycled row must never show the previous story's photo
            h.img.setImageDrawable(null);
            h.img.setVisibility(View.VISIBLE);
            ImgLoader.load(h.img, it.image, pos, Ui.dp(c, 104) * 3);
        } else {
            h.img.setVisibility(View.GONE);
            h.img.setImageDrawable(null);
        }
        h.card.setTag(R.id.newsItemTag, it);
        h.card.setOnClickListener(click);
        return convert;
    }

    private Holder build() {
        Holder h = new Holder();
        h.card = new LinearLayout(c);
        h.card.setOrientation(LinearLayout.HORIZONTAL);
        h.card.setBackgroundResource(R.drawable.bg_card);
        h.card.setPadding(Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(c, 14), Ui.dp(c, 5), Ui.dp(c, 14), Ui.dp(c, 5));
        h.card.setLayoutParams(lp);
        h.card.setGravity(Gravity.CENTER_VERTICAL);

        h.pic = new FrameLayout(c);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(c, 104), Ui.dp(c, 78));
        ip.setMarginEnd(Ui.dp(c, 12));
        h.pic.setLayoutParams(ip);
        h.pic.setBackgroundResource(R.drawable.bg_hero_fallback);

        h.letter = new TextView(c);
        h.letter.setTextColor(c.getResources().getColor(R.color.gold));
        h.letter.setTextSize(22);
        h.letter.setTypeface(null, Typeface.BOLD);
        h.letter.setGravity(Gravity.CENTER);
        h.pic.addView(h.letter, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        h.img = new ImageView(c);
        h.img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        h.pic.addView(h.img, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        h.card.addView(h.pic);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        h.card.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        h.title = new TextView(c);
        h.title.setTextColor(c.getResources().getColor(R.color.text));
        h.title.setTextSize(13.5f);
        h.title.setTypeface(null, Typeface.BOLD);
        h.title.setMaxLines(3);
        h.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.title.setLineSpacing(Ui.dp(c, 1), 1f);
        col.addView(h.title);

        h.meta = new TextView(c);
        h.meta.setTextColor(c.getResources().getColor(R.color.gold));
        h.meta.setTextSize(10.5f);
        h.meta.setPadding(0, Ui.dp(c, 5), 0, 0);
        col.addView(h.meta);
        return h;
    }
}
