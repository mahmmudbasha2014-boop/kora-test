package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Swipeable featured-news carousel with page dots. Framework views only. */
public class HeroSlider {

    private static final int HERO_H = 186;

    public final LinearLayout root;
    private final Context c;
    private final HorizontalScrollView scroller;
    private final LinearLayout track;
    private final LinearLayout dots;
    private final List<View> dotViews = new ArrayList<View>();
    private int cardW = 0, gap = 0, count = 0;
    private String lastSig = "";
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable auto = new Runnable() {
        public void run() {
            if (count <= 1) return;
            int step = cardW + gap;
            if (step <= 0) return;
            int maxX = step * (count - 1);
            int nextX = scroller.getScrollX() + step;
            if (nextX > maxX - 4) nextX = 0;
            scroller.smoothScrollTo(nextX, 0);
            h.postDelayed(this, 6000);
        }
    };

    public HeroSlider(Context ctx) {
        c = ctx;
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setVisibility(View.GONE);

        scroller = new HorizontalScrollView(c);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setClipToPadding(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);

        track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setPadding(Ui.dp(c, 14), Ui.dp(c, 6), Ui.dp(c, 14), Ui.dp(c, 4));
        scroller.addView(track, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));

        dots = new LinearLayout(c);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 2));

        root.addView(scroller, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, HERO_H + 10)));
        root.addView(dots, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    public void setItems(final List<Models.NewsItem> items, final View.OnClickListener click, int limit) {
        List<Models.NewsItem> pickedNow = pick(items, limit);
        StringBuilder sb = new StringBuilder();
        for (Models.NewsItem it : pickedNow) sb.append(it.title).append('|');
        String sig = sb.toString();
        if (sig.equals(lastSig) && track.getChildCount() > 0) {
            // same cards: keep them, do not reload the photos on a refresh
            root.setVisibility(View.VISIBLE);
            return;
        }
        lastSig = sig;
        track.removeAllViews();
        dots.removeAllViews();
        dotViews.clear();
        int screenW = c.getResources().getDisplayMetrics().widthPixels;
        gap = Ui.dp(c, 10);
        cardW = screenW - Ui.dp(c, 14) * 2 - Ui.dp(c, 30);
        if (cardW < Ui.dp(c, 220)) cardW = Ui.dp(c, 220);
        List<Models.NewsItem> picked = pickedNow;
        count = picked.size();
        // warm the first three photos right away so the cards come up filled
        List<String> warm = new ArrayList<String>();
        for (int i = 0; i < picked.size() && i < 3; i++) {
            String u = picked.get(i).image;
            if (u != null && u.length() > 4) warm.add(u);
        }
        ImgLoader.prefetch(warm, cardW);
        for (int i = 0; i < count; i++) {
            View card = heroCard(picked.get(i), click);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, Ui.dp(c, HERO_H));
            lp.setMarginEnd(gap);
            card.setLayoutParams(lp);
            track.addView(card);

            View d = new View(c);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(Ui.dp(c, 6), Ui.dp(c, 6));
            dl.setMargins(Ui.dp(c, 3), 0, Ui.dp(c, 3), 0);
            d.setLayoutParams(dl);
            d.setBackgroundResource(i == 0 ? R.drawable.bg_dot_on : R.drawable.bg_dot);
            dots.addView(d);
            dotViews.add(d);
        }
        dots.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
        root.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        scroller.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                updateDots(x);
            }
        });
        scroller.scrollTo(0, 0);
        updateDots(0);
        h.removeCallbacks(auto);
        if (count > 1) h.postDelayed(auto, 6000);
    }

    /** Featured pick: items with a photo first, filled up with the newest ones, kept in time order. */
    private List<Models.NewsItem> pick(List<Models.NewsItem> items, int limit) {
        List<Models.NewsItem> withImg = new ArrayList<Models.NewsItem>();
        List<Models.NewsItem> noImg = new ArrayList<Models.NewsItem>();
        for (Models.NewsItem it : items) {
            if (it.image != null && it.image.length() > 4) {
                if (withImg.size() < 5) withImg.add(it);
            } else if (noImg.size() < limit) {
                noImg.add(it);
            }
        }
        List<Models.NewsItem> out = new ArrayList<Models.NewsItem>(withImg);
        int fill = Math.min(limit, Math.max(4, withImg.size()));
        for (int i = 0; i < noImg.size() && out.size() < fill; i++) out.add(noImg.get(i));
        java.util.Collections.sort(out, new java.util.Comparator<Models.NewsItem>() {
            public int compare(Models.NewsItem a, Models.NewsItem b) {
                return Long.compare(b.time, a.time);
            }
        });
        return out;
    }

    public void stopAuto() {
        h.removeCallbacks(auto);
    }

    private void updateDots(int scrollX) {
        if (count <= 1) return;
        int step = cardW + gap;
        if (step <= 0) return;
        int idx = Math.round(Math.abs((float) scrollX) / step);
        if (idx < 0) idx = 0;
        if (idx >= count) idx = count - 1;
        for (int i = 0; i < dotViews.size(); i++) {
            dotViews.get(i).setBackgroundResource(i == idx ? R.drawable.bg_dot_on : R.drawable.bg_dot);
        }
    }

    private View heroCard(Models.NewsItem it, View.OnClickListener click) {
        FrameLayout card = new FrameLayout(c);
        card.setBackgroundResource(R.drawable.bg_hero_card);
        card.setClipToOutline(true);

        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setBackgroundResource(R.drawable.bg_hero_fallback);
        card.addView(img, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (it.image != null && it.image.length() > 4) {
            ImgLoader.load(img, it.image, it.title.hashCode(), cardW);
        }

        TextView mark = new TextView(c);
        mark.setText("IN GOAL");
        mark.setTextSize(17);
        mark.setTypeface(null, Typeface.BOLD);
        mark.setLetterSpacing(0.14f);
        mark.setTextColor(0x66F6C64A);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        llp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        llp.topMargin = Ui.dp(c, 26);
        card.addView(mark, llp);

        View scrim = new View(c);
        scrim.setBackgroundResource(R.drawable.bg_hero_scrim);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 130));
        slp.gravity = Gravity.BOTTOM;
        card.addView(scrim, slp);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 12));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.BOTTOM;
        card.addView(col, clp);

        TextView title = new TextView(c);
        title.setText(it.title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(title);

        TextView meta = new TextView(c);
        String src = it.source != null && it.source.length() > 0 ? it.source : "أخبار";
        meta.setText(src + " • " + Ui.ago(c, it.time));
        meta.setTextColor(c.getResources().getColor(R.color.gold));
        meta.setTextSize(10.5f);
        meta.setPadding(0, Ui.dp(c, 4), 0, 0);
        col.addView(meta);

        card.setTag(it);
        card.setOnClickListener(click);
        return card;
    }
}
