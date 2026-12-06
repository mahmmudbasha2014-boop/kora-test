package app.mahmoud.kora;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Full match page: live minute, event feed, venue, both teams' league position. */
public class MatchDetailActivity extends Activity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView scroll;
    private LinearLayout body;
    private LinearLayout standingsBox;
    private boolean standingsAsked = false;

    private long gameId;
    private int leagueId;
    private String leagueName = "";
    private String seedHome = "";
    private String seedAway = "";
    private String seedStatus = "";
    private int seedHs = -1;
    private int seedAs = -1;
    private int seedGroup = 2;
    private long seedKickoff = 0;

    private GameRepo.Detail detail;
    private boolean loading = false;

    private final Runnable tick = new Runnable() {
        public void run() {
            load(true);
        }
    };

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        gameId = getIntent().getLongExtra("gameId", 0);
        leagueId = getIntent().getIntExtra("leagueId", 0);
        String ln = getIntent().getStringExtra("leagueName");
        String h = getIntent().getStringExtra("home");
        String a = getIntent().getStringExtra("away");
        String st = getIntent().getStringExtra("status");
        leagueName = ln == null ? "" : ln;
        seedHome = h == null ? "" : h;
        seedAway = a == null ? "" : a;
        seedStatus = st == null ? "" : st;
        seedHs = getIntent().getIntExtra("hs", -1);
        seedAs = getIntent().getIntExtra("as", -1);
        seedGroup = getIntent().getIntExtra("group", 2);
        seedKickoff = getIntent().getLongExtra("kickoff", 0);

        build();
        render();
        if (gameId > 0) load(false);
    }

    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(tick);
    }

    protected void onResume() {
        super.onResume();
        if (detail != null && detail.live()) {
            ui.removeCallbacks(tick);
            ui.postDelayed(tick, 30000);
        }
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private void build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.bg));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundResource(R.drawable.bg_header);
        bar.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView back = new TextView(this);
        back.setText("❯");
        back.setTextSize(22);
        back.setTextColor(getResources().getColor(R.color.gold));
        back.setPadding(dp(4), 0, dp(14), dp(2));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText(leagueName.length() > 0 ? leagueName : "تفاصيل المباراة");
        title.setTextColor(getResources().getColor(R.color.text));
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);
        bar.addView(title);
        root.addView(bar);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        body.setPadding(dp(12), dp(10), dp(12), dp(26));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    // ------------------------------------------------------------- loading

    private void load(final boolean force) {
        if (loading || gameId <= 0) return;
        loading = true;
        ui.removeCallbacks(tick);
        pool.execute(new Runnable() {
            public void run() {
                try {
                    final GameRepo.Detail d = GameRepo.load(gameId, leagueId, force);
                    ui.post(new Runnable() {
                        public void run() {
                            loading = false;
                            detail = d;
                            render();
                        }
                    });
                } catch (final Exception e) {
                    android.util.Log.w("Kora", "game " + gameId + " fail: " + e);
                    ui.post(new Runnable() {
                        public void run() {
                            loading = false;
                            if (detail == null) render();
                            note("مش قادر أجيب تفاصيل المباراة دلوقتي. اقفل وارجع تاني بعد شوية.");
                        }
                    });
                }
            }
        });
    }

    // --------------------------------------------------------------- render

    private void render() {
        int y = scroll.getScrollY();
        body.removeAllViews();
        standingsBox = null;
        standingsAsked = false;

        GameRepo.Detail d = detail;
        String home = d != null && d.home.length() > 0 ? d.home : seedHome;
        String away = d != null && d.away.length() > 0 ? d.away : seedAway;
        int hs = d != null ? d.hs : seedHs;
        int as = d != null ? d.as : seedAs;
        int group = d != null ? d.group : seedGroup;
        long kickoff = d != null && d.kickoff > 0 ? d.kickoff : seedKickoff;
        String status = d != null && d.status.length() > 0 ? d.status : seedStatus;
        String minute = d != null ? d.minute : "";
        boolean live = group == 3;
        boolean fin = group == 4 || group == 5;

        LinearLayout card = card();

        String head = leagueName;
        if (d != null && d.round.length() > 0) head = head.length() > 0 ? head + " · " + d.round : d.round;
        if (head.length() > 0) card.addView(sectionTitle(head));

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, dp(10), 0, dp(6));

        TextView homeT = teamName(home);
        line.addView(homeT);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        mid.setLayoutParams(new LinearLayout.LayoutParams(dp(104), LinearLayout.LayoutParams.WRAP_CONTENT));

        if (live || fin) {
            // Home team sits on the right, so its score is the first child: no bidi reordering.
            LinearLayout sc = new LinearLayout(this);
            sc.setOrientation(LinearLayout.HORIZONTAL);
            sc.setGravity(Gravity.CENTER);
            sc.addView(bigNum(hs));
            TextView dash = new TextView(this);
            dash.setText("-");
            dash.setTextSize(22);
            dash.setPadding(dp(7), 0, dp(7), 0);
            dash.setTextColor(getResources().getColor(R.color.textDim));
            sc.addView(dash);
            sc.addView(bigNum(as));
            mid.addView(sc);
        } else {
            TextView big = new TextView(this);
            big.setGravity(Gravity.CENTER);
            big.setTypeface(null, Typeface.BOLD);
            if (kickoff > 0) {
                big.setText(Ui.timeAr(kickoff));
                big.setTextSize(15);
                big.setTextColor(getResources().getColor(R.color.text));
            } else {
                big.setText("—");
                big.setTextSize(20);
                big.setTextColor(getResources().getColor(R.color.textDim));
            }
            mid.addView(big);
        }

        TextView chip = new TextView(this);
        chip.setTextSize(10.5f);
        chip.setGravity(Gravity.CENTER);
        boolean brk = live && d != null && d.breakTime;
        if (brk) {
            chip.setText("استراحة");
            chip.setTextColor(0xFF2A1340);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setBackgroundResource(R.drawable.bg_break);
            chip.setPadding(dp(8), dp(2), dp(8), dp(3));
        } else if (live) {
            String m = minute.length() > 0 ? minute : (d != null && d.events.size() > 0 ? "" : "");
            chip.setText(m.length() > 0 ? "مباشر " + m : "مباشر");
            chip.setTextColor(0xFFFFFFFF);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setBackgroundResource(R.drawable.bg_live);
            chip.setPadding(dp(8), dp(2), dp(8), dp(3));
        } else if (fin) {
            chip.setText("انتهت");
            chip.setTextColor(getResources().getColor(R.color.textDim));
        } else {
            chip.setText(status.length() > 0 ? status : "لم تبدأ");
            chip.setTextColor(getResources().getColor(R.color.textDim));
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(6);
        chip.setLayoutParams(clp);
        mid.addView(chip);
        line.addView(mid);

        TextView awayT = teamName(away);
        line.addView(awayT);
        card.addView(line);

        if (kickoff > 0) {
            TextView when = new TextView(this);
            when.setText(Ui.weekdayAr(kickoff) + " " + Ui.dayMonth(kickoff) + " · " + Ui.timeAr(kickoff)
                    + (brk ? " · استراحة بين الشوطين" : (live && status.length() > 0 ? " · " + status : "")));
            when.setTextSize(11);
            when.setGravity(Gravity.CENTER);
            when.setTextColor(getResources().getColor(R.color.textDim));
            when.setPadding(0, dp(4), 0, dp(2));
            card.addView(when);
        }
        body.addView(card);

        if (d != null && !d.events.isEmpty()) body.addView(eventsCard(d, home, away));
        body.addView(infoCard(d, kickoff, status, minute, group));
        body.addView(standingsCard(home, away));

        scroll.post(new Runnable() {
            public void run() {
                scroll.scrollTo(0, 0);
            }
        });

        if (live) {
            ui.removeCallbacks(tick);
            ui.postDelayed(tick, 30000);
        }
    }

    private TextView bigNum(int v) {
        TextView t = new TextView(this);
        t.setText(v >= 0 ? String.valueOf(v) : "-");
        t.setTextSize(28);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(getResources().getColor(R.color.text));
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(26));
        return t;
    }

    private TextView teamName(String name) {
        TextView t = new TextView(this);
        t.setText(name);
        t.setTextSize(15);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setTextColor(getResources().getColor(R.color.text));
        t.setTypeface(null, Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return t;
    }

    private View eventsCard(GameRepo.Detail d, String home, String away) {
        LinearLayout card = card();
        card.addView(sectionTitle("أحداث المباراة"));
        List<GameRepo.Ev> evs = d.events;
        for (int i = evs.size() - 1; i >= 0; i--) {
            GameRepo.Ev e = evs.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));

            TextView min = new TextView(this);
            min.setText(e.minute);
            min.setTextSize(11.5f);
            min.setGravity(Gravity.CENTER);
            min.setTypeface(null, Typeface.BOLD);
            min.setTextColor(getResources().getColor(R.color.gold));
            min.setLayoutParams(new LinearLayout.LayoutParams(dp(46), LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(min);

            TextView g = new TextView(this);
            g.setText(GameRepo.glyph(e.type));
            g.setTextSize(14);
            g.setGravity(Gravity.CENTER);
            g.setLayoutParams(new LinearLayout.LayoutParams(dp(26), LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(g);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView what = new TextView(this);
            String who = e.player.length() > 0 ? e.player + " — " : "";
            what.setText(who + GameRepo.label(e.type));
            what.setTextSize(13);
            what.setTextColor(getResources().getColor(e.major ? R.color.text : R.color.textDim));
            if (e.major) what.setTypeface(null, Typeface.BOLD);
            col.addView(what);

            TextView team = new TextView(this);
            team.setText(e.home ? home : away);
            team.setTextSize(10);
            team.setTextColor(getResources().getColor(R.color.textDim));
            col.addView(team);
            row.addView(col);
            card.addView(row);
        }
        return card;
    }

    private View infoCard(GameRepo.Detail d, long kickoff, String status, String minute, int group) {
        LinearLayout card = card();
        card.addView(sectionTitle("معلومات المباراة"));
        String league = leagueName;
        if (d != null && d.round.length() > 0) league = league.length() > 0 ? league + " · " + d.round : d.round;
        if (league.length() > 0) card.addView(infoRow("البطولة", league));
        if (d != null && d.channel.length() > 0) card.addView(infoRow("القناة الناقلة", d.channel));
        if (d != null && d.venue.length() > 0) card.addView(infoRow("الملعب", d.venue));
        if (d != null && d.referee.length() > 0) card.addView(infoRow("الحكم", d.referee));
        if (kickoff > 0) {
            card.addView(infoRow("التوقيت", Ui.weekdayAr(kickoff) + " " + Ui.dayMonth(kickoff)
                    + " · " + Ui.timeAr(kickoff)));
        }
        String state = status.length() > 0 ? status : "";
        if (d != null && d.breakTime) {
            state = "استراحة بين الشوطين";
        } else if (group == 3 && minute.length() > 0) {
            state = state + " · " + minute;
        }
        if (state.length() > 0) card.addView(infoRow("الحالة", state));
        return card;
    }

    private View standingsCard(final String home, final String away) {
        final LinearLayout card = card();
        card.addView(sectionTitle("ترتيب الفريقين"));
        standingsBox = new LinearLayout(this);
        standingsBox.setOrientation(LinearLayout.VERTICAL);
        card.addView(standingsBox);
        if (leagueId <= 0 || standingsAsked) return card;
        standingsAsked = true;
        final TextView wait = new TextView(this);
        wait.setText("بيتحمّل...");
        wait.setTextSize(11.5f);
        wait.setTextColor(getResources().getColor(R.color.textDim));
        wait.setPadding(0, dp(6), 0, dp(4));
        standingsBox.addView(wait);
        final int lid = leagueId;
        pool.execute(new Runnable() {
            public void run() {
                Models.LeagueTable t = null;
                try {
                    t = StandingsRepo.table(lid, false);
                } catch (Exception e) {
                    android.util.Log.w("Kora", "detail table fail: " + e);
                }
                final Models.LeagueTable table = t;
                ui.post(new Runnable() {
                    public void run() {
                        if (standingsBox == null) return;
                        standingsBox.removeAllViews();
                        Models.StandingRow rh = find(table, home);
                        Models.StandingRow ra = find(table, away);
                        if (rh == null && ra == null) {
                            TextView none = new TextView(MatchDetailActivity.this);
                            none.setText("ترتيب البطولة دي مش متاح دلوقتي.");
                            none.setTextSize(11.5f);
                            none.setTextColor(getResources().getColor(R.color.textDim));
                            none.setPadding(0, dp(6), 0, dp(4));
                            standingsBox.addView(none);
                            return;
                        }
                        if (rh != null) standingsBox.addView(tableRow(rh, home));
                        if (ra != null) standingsBox.addView(tableRow(ra, away));
                    }
                });
            }
        });
        return card;
    }

    private Models.StandingRow find(Models.LeagueTable t, String name) {
        if (t == null || name == null || name.length() == 0) return null;
        String want = name.trim();
        for (Models.StandingRow r : t.rows) {
            if (r.teamAr != null && r.teamAr.trim().equals(want)) return r;
        }
        for (Models.StandingRow r : t.rows) {
            if (r.teamAr == null) continue;
            String got = r.teamAr.trim();
            if (got.contains(want) || want.contains(got)) return r;
        }
        return null;
    }

    private View tableRow(Models.StandingRow r, String name) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));

        TextView rank = new TextView(this);
        rank.setText(String.valueOf(r.rank));
        rank.setTextSize(13);
        rank.setTypeface(null, Typeface.BOLD);
        rank.setTextColor(getResources().getColor(R.color.gold));
        rank.setGravity(Gravity.CENTER);
        rank.setLayoutParams(new LinearLayout.LayoutParams(dp(28), LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(rank);

        TextView t = new TextView(this);
        t.setText(name);
        t.setTextSize(13);
        t.setTextColor(getResources().getColor(R.color.text));
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);

        TextView played = new TextView(this);
        played.setText("لعب " + r.played);
        played.setTextSize(11);
        played.setTextColor(getResources().getColor(R.color.textDim));
        played.setLayoutParams(new LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT));
        played.setGravity(Gravity.CENTER);
        row.addView(played);

        TextView pts = new TextView(this);
        pts.setText(r.points + " نقطة");
        pts.setTextSize(11.5f);
        pts.setTypeface(null, Typeface.BOLD);
        pts.setTextColor(getResources().getColor(R.color.gold));
        pts.setGravity(Gravity.END);
        pts.setLayoutParams(new LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(pts);
        return row;
    }

    // --------------------------------------------------------------- pieces

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_card);
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        c.setLayoutParams(lp);
        return c;
    }

    private View sectionTitle(String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(2));
        View bar = new View(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(3), dp(13));
        blp.setMarginEnd(dp(7));
        bar.setLayoutParams(blp);
        bar.setBackgroundColor(getResources().getColor(R.color.gold));
        row.addView(bar);
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(getResources().getColor(R.color.gold));
        row.addView(t);
        return row;
    }

    private View infoRow(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(getResources().getColor(R.color.textDim));
        l.setLayoutParams(new LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(l);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(12.5f);
        v.setTextColor(getResources().getColor(R.color.text));
        v.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(v);
        return row;
    }

    private void note(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(11.5f);
        t.setTextColor(getResources().getColor(R.color.textDim));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(14), dp(10), dp(10));
        body.addView(t);
    }
}
