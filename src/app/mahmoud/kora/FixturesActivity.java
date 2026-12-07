package app.mahmoud.kora;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The full fixture list of one competition, every round, not a one-day snippet. */
public class FixturesActivity extends Activity {

    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<TextView> chips = new ArrayList<TextView>();

    private ListView list;
    private StatePanel panel;
    private TextView summary;
    private int chosen = 0;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ImgLoader.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.bg));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundResource(R.drawable.bg_header);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));

        TextView back = new TextView(this);
        back.setText("❮");
        back.setTextSize(17);
        back.setTextColor(getResources().getColor(R.color.text));
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);

        TextView title = new TextView(this);
        title.setText("جدول البطولات");
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.gold));
        bar.addView(title);
        root.addView(bar);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 6));
        for (int i = 0; i < Teams.MATCH_COMPS.length; i++) {
            final int idx = i;
            TextView ch = Ui.chip(this, Teams.MATCH_COMPS[i][1]);
            ch.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    chosen = idx;
                    paintChips();
                    load(true);
                }
            });
            chips.add(ch);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            ch.setLayoutParams(lp);
            strip.addView(ch);
        }
        hs.addView(strip);
        root.addView(hs);

        summary = new TextView(this);
        summary.setTextColor(getResources().getColor(R.color.textDim));
        summary.setTextSize(11);
        summary.setPadding(Ui.dp(this, 18), Ui.dp(this, 2), Ui.dp(this, 18), Ui.dp(this, 4));
        root.addView(summary);

        panel = new StatePanel(this, "تحديث", new View.OnClickListener() {
            public void onClick(View v) {
                load(true);
            }
        });
        root.addView(panel.root);

        list = new ListView(this);
        list.setDivider(null);
        list.setPadding(0, 0, 0, Ui.dp(this, 10));
        list.setClipToPadding(false);
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            public void onItemClick(android.widget.AdapterView<?> parent, View v, int pos, long id) {
                Object o = list.getAdapter() == null ? null : list.getAdapter().getItem(pos);
                if (o instanceof Models.MatchItem) open((Models.MatchItem) o);
            }
        });

        setContentView(root);
        paintChips();
        load(false);
    }

    private void paintChips() {
        for (int i = 0; i < chips.size(); i++) Ui.chipState(chips.get(i), i == chosen);
    }

    private void open(Models.MatchItem m) {
        if (m == null || m.gameId <= 0) return;
        Intent i = new Intent(this, MatchDetailActivity.class);
        i.putExtra("gameId", m.gameId);
        i.putExtra("leagueId", m.leagueId);
        i.putExtra("leagueName", m.leagueName);
        i.putExtra("home", m.homeAr);
        i.putExtra("away", m.awayAr);
        i.putExtra("status", m.statusLong);
        i.putExtra("hs", m.homeScore);
        i.putExtra("as", m.awayScore);
        i.putExtra("group", m.live ? 3 : (m.finished ? 4 : 2));
        i.putExtra("kickoff", m.kickoff);
        startActivity(i);
    }

    private void load(final boolean force) {
        final String[] comp = Teams.MATCH_COMPS[chosen];
        final int compId = Integer.parseInt(comp[0]);
        final String nameAr = comp[1];
        panel.loading("جارٍ تحميل جدول " + nameAr + "...");
        summary.setText("");
        list.setAdapter(null);
        pool.execute(new Runnable() {
            public void run() {
                try {
                    final List<Models.MatchItem> items = FixtureRepo.fixtures(compId, nameAr, force);
                    ui.post(new Runnable() {
                        public void run() {
                            if (items.isEmpty()) {
                                list.setAdapter(null);
                                panel.message("مفيش مباريات متجدولة في " + nameAr + " دلوقتي.", true);
                            } else {
                                panel.hide();
                                summary.setText(Ui.count(items.size(), "مباراة واحدة", "مباراتين", "مباريات", "مباراة") + " في " + nameAr
                                        + " · بالجولات وبتوقيت القاهرة");
                                list.setAdapter(new MatchAdapter(FixturesActivity.this, items, false));
                            }
                        }
                    });
                } catch (final Exception e) {
                    android.util.Log.e("Kora", "fixtures fail: " + e);
                    ui.post(new Runnable() {
                        public void run() {
                            panel.message("مشكلة في تحميل جدول " + nameAr + ". جرّب تحديث.", true);
                        }
                    });
                }
            }
        });
    }
}
