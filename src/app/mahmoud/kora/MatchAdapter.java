package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Matches grouped by league: header rows + match rows. */
public class MatchAdapter extends BaseAdapter {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_MATCH = 1;

    private final Context c;
    private final List<Object> rows = new ArrayList<Object>();
    private final String todayKey = Ui.dayKey(System.currentTimeMillis());

    public MatchAdapter(Context c, List<Models.MatchItem> items, boolean favouriteFirst) {
        this.c = c;
        String last = null;
        for (Models.MatchItem m : items) {
            String key = m.leagueName + "|" + m.group + "|" + m.leagueLogo;
            if (!key.equals(last)) {
                rows.add(key);
                last = key;
            }
            rows.add(m);
        }
    }

    public int getCount() {
        return rows.size();
    }

    public Object getItem(int i) {
        return rows.get(i);
    }

    public long getItemId(int i) {
        return i;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position) instanceof String ? TYPE_HEADER : TYPE_MATCH;
    }

    @Override
    public boolean isEnabled(int position) {
        return getItemViewType(position) == TYPE_MATCH;
    }

    private TextView scoreNum(int v) {
        TextView t = new TextView(c);
        t.setText(v >= 0 ? String.valueOf(v) : "-");
        t.setTextSize(17);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(c.getResources().getColor(R.color.text));
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(Ui.dp(c, 16));
        return t;
    }

    public View getView(int pos, View convert, ViewGroup parent) {
        Object o = rows.get(pos);
        if (o instanceof String) {
            LinearLayout head = new LinearLayout(c);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(Ui.dp(c, 18), Ui.dp(c, 16), Ui.dp(c, 18), Ui.dp(c, 4));
            View bar = new View(c);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(c, 3), Ui.dp(c, 14));
            blp.setMarginEnd(Ui.dp(c, 8));
            bar.setLayoutParams(blp);
            bar.setBackgroundColor(c.getResources().getColor(R.color.gold));
            head.addView(bar);
            String raw = (String) o;
            String[] parts = raw.split("\\|", -1);
            String league = parts.length > 0 ? parts[0] : raw;
            String group = parts.length > 1 ? parts[1] : "";
            String leagueLogo = parts.length > 2 ? parts[2] : "";
            if (leagueLogo.length() > 0) {
                ImageView crest = new ImageView(c);
                int px = Ui.dp(c, 16);
                crest.setLayoutParams(new LinearLayout.LayoutParams(px, px));
                crest.setScaleType(ImageView.ScaleType.FIT_CENTER);
                ImgLoader.load(crest, leagueLogo, leagueLogo.hashCode());
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(px, px);
                clp.setMarginEnd(Ui.dp(c, 6));
                crest.setLayoutParams(clp);
                head.addView(crest);
            }
            TextView h = new TextView(c);
            h.setText(league);
            h.setTextColor(c.getResources().getColor(R.color.gold));
            h.setTextSize(13);
            h.setTypeface(null, Typeface.BOLD);
            head.addView(h);
            if (group.length() > 0) {
                TextView tag = new TextView(c);
                tag.setText(group);
                tag.setTextSize(9.5f);
                tag.setTextColor(c.getResources().getColor(R.color.textDim));
                tag.setBackgroundResource(R.drawable.bg_chip);
                tag.setPadding(Ui.dp(c, 7), Ui.dp(c, 2), Ui.dp(c, 7), Ui.dp(c, 3));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tlp.setMarginStart(Ui.dp(c, 8));
                tag.setLayoutParams(tlp);
                head.addView(tag);
            }
            View line = new View(c);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, Ui.dp(c, 1), 1f);
            llp.setMarginStart(Ui.dp(c, 10));
            line.setLayoutParams(llp);
            line.setBackgroundColor(c.getResources().getColor(R.color.divider));
            head.addView(line);
            return head;
        }
        Models.MatchItem m = (Models.MatchItem) o;
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14));
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(c, 12), Ui.dp(c, 4), Ui.dp(c, 12), Ui.dp(c, 4));
        card.setLayoutParams(lp);

        boolean favHome = Store.isFavourite(c, m.home);
        boolean favAway = Store.isFavourite(c, m.away);

        card.addView(teamCell(m.homeAr, m.homeLogo, favHome));

        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        mid.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 104), LinearLayout.LayoutParams.WRAP_CONTENT));

        if (m.finished || m.live) {
            // Home team sits on the right, so its score is the first child: no bidi reordering.
            LinearLayout sc = new LinearLayout(c);
            sc.setOrientation(LinearLayout.HORIZONTAL);
            sc.setGravity(Gravity.CENTER);
            sc.addView(scoreNum(m.homeScore));
            TextView dash = new TextView(c);
            dash.setText("-");
            dash.setTextSize(15);
            dash.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 6), 0);
            dash.setTextColor(c.getResources().getColor(R.color.textDim));
            sc.addView(dash);
            sc.addView(scoreNum(m.awayScore));
            mid.addView(sc);
        } else if (m.timeUnconfirmed) {
            TextView score = new TextView(c);
            score.setText("—");
            score.setTextSize(16);
            score.setTypeface(null, Typeface.BOLD);
            score.setTextColor(c.getResources().getColor(R.color.textDim));
            score.setGravity(Gravity.CENTER);
            mid.addView(score);
        } else {
            TextView score = new TextView(c);
            score.setText(Ui.timeAr(m.kickoff));
            score.setTextSize(13.5f);
            score.setTypeface(null, Typeface.BOLD);
            score.setTextColor(c.getResources().getColor(R.color.text));
            score.setGravity(Gravity.CENTER);
            mid.addView(score);
        }

        TextView st = new TextView(c);
        st.setTextSize(10);
        st.setGravity(Gravity.CENTER);
        if (m.live && m.breakTime) {
            st.setText("استراحة");
            st.setTextColor(0xFF2A1340);
            st.setTypeface(null, Typeface.BOLD);
            st.setBackgroundResource(R.drawable.bg_break);
            st.setPadding(Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 3));
        } else if (m.live) {
            String min = m.elapsed > 0 ? " " + m.elapsed + "'" : "";
            st.setText("جارية الآن" + min);
            st.setTextColor(0xFFFFFFFF);
            st.setTypeface(null, Typeface.BOLD);
            st.setBackgroundResource(R.drawable.bg_live);
            st.setPadding(Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 3));
        } else if (m.finished) {
            st.setText("انتهت");
            st.setTextColor(c.getResources().getColor(R.color.textDim));
        } else {
            if (m.timeUnconfirmed) {
                st.setText("التوقيت مش مؤكد");
            } else {
                boolean today = todayKey.equals(Ui.dayKey(m.kickoff));
                st.setText(today ? "" : Ui.dayMonth(m.kickoff));
            }
            st.setTextColor(c.getResources().getColor(R.color.textDim));
        }
        mid.addView(st);
        if (m.channel != null && m.channel.length() > 0 && !m.live && !m.finished) {
            TextView tv = new TextView(c);
            tv.setText(m.channel);
            tv.setTextSize(8.5f);
            tv.setGravity(Gravity.CENTER);
            tv.setTextColor(c.getResources().getColor(R.color.textDim));
            tv.setMaxLines(1);
            mid.addView(tv);
        }
        card.addView(mid);

        card.addView(teamCell(m.awayAr, m.awayLogo, favAway));

        TextView arrow = new TextView(c);
        arrow.setText("\u2039");
        arrow.setTextSize(11);
        arrow.setTextColor(c.getResources().getColor(R.color.dotOff));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.setMarginStart(Ui.dp(c, 4));
        arrow.setLayoutParams(alp);
        card.addView(arrow);

        return card;
    }

    /** Crest above the club name, so every match row carries both teams' badges. */
    private LinearLayout teamCell(String name, String logo, boolean fav) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        int px = Ui.dp(c, 30);
        android.widget.FrameLayout box = new android.widget.FrameLayout(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        TextView initial = new TextView(c);
        initial.setText(name != null && name.length() > 0 ? name.substring(0, 1) : "");
        initial.setTextSize(12);
        initial.setGravity(Gravity.CENTER);
        initial.setTextColor(c.getResources().getColor(R.color.gold));
        initial.setBackgroundResource(R.drawable.bg_chip);
        box.addView(initial, new android.widget.FrameLayout.LayoutParams(px, px));
        if (logo != null && logo.length() > 0) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            box.addView(iv, new android.widget.FrameLayout.LayoutParams(px, px));
            ImgLoader.load(iv, logo, logo.hashCode());
        }
        col.addView(box);
        TextView t = new TextView(c);
        t.setText(name);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setTextColor(c.getResources().getColor(fav ? R.color.gold : R.color.text));
        t.setTypeface(null, fav ? Typeface.BOLD : Typeface.NORMAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(c, 4);
        t.setLayoutParams(tlp);
        col.addView(t);
        return col;
    }
}
