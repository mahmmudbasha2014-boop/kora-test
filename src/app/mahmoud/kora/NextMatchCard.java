package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The featured card above the matches list: the next important match with big crests,
 * its kickoff time in Cairo and a countdown that ticks every second.
 */
public class NextMatchCard {

    public final LinearLayout root;
    private final Context c;
    private final TextView league, homeName, awayName, kickoff, countdown;
    private final ImageView homeCrest, awayCrest;
    private final FrameLayout homeBox, awayBox;
    private final TextView homeLetter, awayLetter;
    private long shownGame = -1;
    private long pendingKickoff = 0;

    public NextMatchCard(Context ctx) {
        c = ctx;
        int pad = Ui.dp(c, 14);
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_next_card);
        root.setPadding(pad, Ui.dp(c, 11), pad, Ui.dp(c, 12));
        root.setVisibility(View.GONE);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(pad, Ui.dp(c, 4), pad, Ui.dp(c, 8));
        root.setLayoutParams(rlp);

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(c);
        label.setText("★ المباراة الجاية");
        label.setTextColor(c.getResources().getColor(R.color.gold));
        label.setTextSize(11.5f);
        label.setTypeface(null, Typeface.BOLD);
        top.addView(label);
        league = new TextView(c);
        league.setTextColor(0xB3FFFFFF);
        league.setTextSize(10.5f);
        league.setGravity(Gravity.END);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        llp.setMarginStart(Ui.dp(c, 8));
        league.setLayoutParams(llp);
        top.addView(league);
        root.addView(top);

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Ui.dp(c, 10);
        root.addView(row, rowLp);

        homeLetter = new TextView(c);
        homeLetter.setTextColor(c.getResources().getColor(R.color.gold));
        homeLetter.setTextSize(26);
        homeLetter.setTypeface(null, Typeface.BOLD);
        homeLetter.setGravity(Gravity.CENTER);
        homeCrest = new ImageView(c);
        homeCrest.setScaleType(ImageView.ScaleType.FIT_CENTER);
        homeBox = box(homeCrest, homeLetter);
        homeName = name();
        row.addView(teamCol(homeBox, homeName), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView vs = new TextView(c);
        vs.setText("VS");
        vs.setTextColor(c.getResources().getColor(R.color.gold));
        vs.setTextSize(15);
        vs.setTypeface(null, Typeface.BOLD);
        vs.setGravity(Gravity.CENTER);
        mid.addView(vs);
        kickoff = new TextView(c);
        kickoff.setTextColor(0xCCFFFFFF);
        kickoff.setTextSize(11);
        kickoff.setGravity(Gravity.CENTER);
        kickoff.setPadding(0, Ui.dp(c, 3), 0, 0);
        mid.addView(kickoff);
        row.addView(mid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        awayLetter = new TextView(c);
        awayLetter.setTextColor(c.getResources().getColor(R.color.gold));
        awayLetter.setTextSize(26);
        awayLetter.setTypeface(null, Typeface.BOLD);
        awayLetter.setGravity(Gravity.CENTER);
        awayCrest = new ImageView(c);
        awayCrest.setScaleType(ImageView.ScaleType.FIT_CENTER);
        awayBox = box(awayCrest, awayLetter);
        awayName = name();
        row.addView(teamCol(awayBox, awayName), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        countdown = new TextView(c);
        countdown.setTextColor(0xFF2A1340);
        countdown.setTextSize(15);
        countdown.setTypeface(null, Typeface.BOLD);
        countdown.setGravity(Gravity.CENTER);
        countdown.setBackgroundResource(R.drawable.bg_countdown);
        countdown.setPadding(Ui.dp(c, 18), Ui.dp(c, 5), Ui.dp(c, 18), Ui.dp(c, 5));
        countdown.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        clp.topMargin = Ui.dp(c, 11);
        root.addView(countdown, clp);
    }

    private TextView name() {
        TextView t = new TextView(c);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(13.5f);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    private FrameLayout box(ImageView iv, TextView letter) {
        int px = Ui.dp(c, 74);
        FrameLayout box = new FrameLayout(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        box.addView(letter, new FrameLayout.LayoutParams(px, px));
        box.addView(iv, new FrameLayout.LayoutParams(px, px));
        return box;
    }

    private LinearLayout teamCol(View crest, TextView name) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(crest);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(c, 6);
        col.addView(name, tlp);
        return col;
    }

    /** Fills the card, and only reloads the crests when the match itself changes. */
    public void bind(Models.MatchItem m) {
        bind(m, m == null ? null : m.leagueName);
    }

    public void bind(Models.MatchItem m, String why) {
        pendingKickoff = m == null ? 0 : m.kickoff;
        if (m == null) {
            root.setVisibility(View.GONE);
            return;
        }
        root.setVisibility(View.VISIBLE);
        if (m.gameId != shownGame) {
            shownGame = m.gameId;
            league.setText(why == null || why.length() == 0 ? m.leagueName : why);
            homeName.setText(m.homeAr);
            awayName.setText(m.awayAr);
            homeLetter.setText(m.homeAr.length() > 0 ? m.homeAr.substring(0, 1) : "");
            awayLetter.setText(m.awayAr.length() > 0 ? m.awayAr.substring(0, 1) : "");
            homeCrest.setImageDrawable(null);
            awayCrest.setImageDrawable(null);
            String hl = Logos.big(m.homeLogo);
            String al = Logos.big(m.awayLogo);
            if (hl.length() > 0) ImgLoader.load(homeCrest, hl, m.homeAr.hashCode(), Ui.dp(c, 74) * 2);
            if (al.length() > 0) ImgLoader.load(awayCrest, al, m.awayAr.hashCode(), Ui.dp(c, 74) * 2);
            kickoff.setText(Ui.timeAr(m.kickoff));
        }
        tick(System.currentTimeMillis());
    }

    /** The live countdown; safe to call every second. */
    public void tick(long now) {
        if (root.getVisibility() != View.VISIBLE) return;
        long left = Math.max(0, pendingKickoff - now);
        long h = left / 3600000L;
        long mn = (left / 60000L) % 60;
        long s = (left / 1000L) % 60;
        String txt;
        if (h > 0) {
            txt = "بعد " + h + ":" + two(mn) + ":" + two(s);
        } else {
            txt = "بعد " + two(mn) + ":" + two(s);
        }
        countdown.setText(txt);
    }

    private static String two(long v) {
        return (v < 10 ? "0" : "") + v;
    }
}
