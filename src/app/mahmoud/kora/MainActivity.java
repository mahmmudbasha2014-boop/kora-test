package app.mahmoud.kora;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Three tabs: news, matches, league tables. */
public class MainActivity extends Activity {

    static final long T0 = System.currentTimeMillis();

    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Handler ui = new Handler(Looper.getMainLooper());

    private FrameLayout content;
    private TextView favChip;
    private TextView bellChip;
    private View[] tabs = new View[3];
    private TextView[] tabTexts = new TextView[3];
    private View[] tabDots = new View[3];

    private NewsPage newsPage;
    private MatchesPage matchesPage;
    private StandingsPage standingsPage;
    private int current = 0;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        java.net.CookieManager cm = new java.net.CookieManager();
        java.net.CookieHandler.setDefault(cm);
        setContentView(R.layout.activity_main);
        ImgLoader.init(this);
        NewsRepo.init(this);
        // The build number on screen, so nobody has to guess which APK is installed.
        TextView subtitle = (TextView) findViewById(R.id.subtitle);
        if (subtitle != null) {
            try {
                String vn = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                subtitle.setText(subtitle.getText() + " \u00b7 v" + vn);
            } catch (Exception ignored) {
            }
        }
        content = (FrameLayout) findViewById(R.id.content);
        favChip = (TextView) findViewById(R.id.favChip);
        android.widget.TextView appTitle = (android.widget.TextView) findViewById(R.id.title);
        if (appTitle != null) {
            android.text.SpannableString brand = new android.text.SpannableString("IN GOAL");
            brand.setSpan(new android.text.style.ForegroundColorSpan(getResources().getColor(R.color.text)), 0, 2, 0);
            brand.setSpan(new android.text.style.ForegroundColorSpan(getResources().getColor(R.color.gold)), 2, 7, 0);
            appTitle.setText(brand);
            appTitle.setLetterSpacing(0.06f);
        }
        favChip.setText(Store.favouriteLabel(this));
        favChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickFavourites();
            }
        });

        bellChip = (TextView) findViewById(R.id.bellChip);
        if (bellChip != null) {
            bellChip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    toggleAlerts();
                }
            });
        }
        paintBell();

        tabs[0] = findViewById(R.id.tab0);
        tabs[1] = findViewById(R.id.tab1);
        tabs[2] = findViewById(R.id.tab2);
        tabTexts[0] = (TextView) findViewById(R.id.tab0t);
        tabTexts[1] = (TextView) findViewById(R.id.tab1t);
        tabTexts[2] = (TextView) findViewById(R.id.tab2t);
        tabDots[0] = findViewById(R.id.tab0d);
        tabDots[1] = findViewById(R.id.tab1d);
        tabDots[2] = findViewById(R.id.tab2d);

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            tabs[i].setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    show(idx);
                }
            });
        }

        newsPage = new NewsPage();
        matchesPage = new MatchesPage();
        standingsPage = new StandingsPage();
        show(0);
    }

    private void show(int idx) {
        current = idx;
        content.removeAllViews();
        View page = idx == 0 ? newsPage.root : idx == 1 ? matchesPage.root : standingsPage.root;
        content.addView(page, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        for (int i = 0; i < 3; i++) {
            boolean on = i == idx;
            tabTexts[i].setTextColor(getResources().getColor(on ? R.color.accent : R.color.textDim));
            tabTexts[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            tabDots[i].setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        }
        if (idx == 0) newsPage.loadIfNeeded();
        if (idx == 1) matchesPage.loadIfNeeded();
        if (idx == 2) standingsPage.loadIfNeeded();
    }

    protected void onResume() {
        super.onResume();
        paintBell();
        matchesPage.startTicker();
    }

    protected void onPause() {
        super.onPause();
        matchesPage.stopTicker();
    }

    private void pickFavourites() {
        final String[] labels = new String[Teams.FAVOURITES.length];
        final boolean[] checked = new boolean[Teams.FAVOURITES.length];
        Set<String> favs = Store.favourites(this);
        for (int i = 0; i < Teams.FAVOURITES.length; i++) {
            labels[i] = Teams.FAVOURITES[i][1];
            checked[i] = favs.contains(Teams.FAVOURITES[i][0]);
        }
        new AlertDialog.Builder(this)
                .setTitle("اختار فريقك المفضل")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    public void onClick(DialogInterface d, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("تم", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        Set<String> out = new LinkedHashSet<String>();
                        for (int i = 0; i < checked.length; i++) {
                            if (checked[i]) out.add(Teams.FAVOURITES[i][0]);
                        }
                        Store.setFavourites(MainActivity.this, out);
                        favChip.setText(Store.favouriteLabel(MainActivity.this));
                        newsPage.reload();
                        matchesPage.reload();
                        standingsPage.reload();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void paintBell() {
        if (bellChip == null) return;
        boolean on = Store.alerts(this);
        bellChip.setText(on ? "🔔" : "🔕");
        bellChip.setTextColor(getResources().getColor(on ? R.color.gold : R.color.textDim));
    }

    private void toggleAlerts() {
        final boolean on = Store.alerts(this);
        boolean allowed = Alerts.allowed(this);
        boolean battery = Alerts.batteryUnrestricted(this);
        String[] items = new String[]{
                on ? "إيقاف الإشعارات" : "تشغيل الإشعارات",
                (allowed ? "✓ الإشعارات مسموحة من النظام" : "✕ الإشعارات ممنوعة من النظام"),
                (battery ? "✓ البطارية غير مقيدة" : "✕ البطارية مقيدة — ممكن تأخر الإشعارات"),
                "اختبار إشعار دلوقتي",
                "إعدادات إشعارات التطبيق في النظام",
                "خطوات شاومي (MIUI) عشان الإشعارات توصل"
        };
        new AlertDialog.Builder(this)
                .setTitle(on ? "إشعارات فريقك: شغالة" : "إشعارات فريقك: مقفولة")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            if (on) {
                                Alerts.disable(MainActivity.this);
                                Toast.makeText(MainActivity.this, "الإشعارات اتقفلت", Toast.LENGTH_SHORT).show();
                            } else {
                                if (android.os.Build.VERSION.SDK_INT >= 33
                                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
                                }
                                Alerts.enable(MainActivity.this);
                                Toast.makeText(MainActivity.this, "الإشعارات اتفعلت", Toast.LENGTH_SHORT).show();
                            }
                            paintBell();
                        } else if (which == 3) {
                            Alerts.testLater(MainActivity.this, 8);
                            Toast.makeText(MainActivity.this, "الإشعار هيوصلك بعد ٨ ثواني — اطلع من التطبيق", Toast.LENGTH_LONG).show();
                        } else if (which == 4) {
                            openNotifSettings();
                        } else if (which == 5) {
                            miuiHelp();
                        }
                    }
                })
                .show();
    }

    private void openNotifSettings() {
        try {
            Intent i = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
            i.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
            startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception ignored) {
            }
        }
    }

    private void miuiHelp() {
        String text = "على شاومي (MIUI) الإشعارات بتتأخر أو تتقفل من إعدادات النظام، مش من التطبيق:\n\n"
                + "١) الإعدادات ← التطبيقات ← إن جول ← الصلاحيات ← Autostart: خلّيها مفتوحة.\n"
                + "٢) الإعدادات ← التطبيقات ← إن جول ← توفير البطارية: اختار «بدون قيود» (No restrictions).\n"
                + "٣) من قائمة التطبيقات في الشاشة الأخيرة: اقفل التطبيق (اسحبه لتحت) ← اضغط عليه مطولًا ← القفل (🔒) عشان النظام ما يقفلوش.\n"
                + "٤) الإعدادات ← الإشعارات ← إن جول ← «أهداف فريقك»: خلّيها أولوية عالية وبصوت.\n\n"
                + "بعد ما تعمل ده، جرّب «اختبار إشعار» من نفس القايمة.";
        new AlertDialog.Builder(this)
                .setTitle("تشغيل الإشعارات على شاومي")
                .setMessage(text)
                .setPositiveButton("تمام", null)
                .setNeutralButton("إعدادات النظام", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        openNotifSettings();
                    }
                })
                .show();
    }

    private TextView status(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(getResources().getColor(R.color.textDim));
        t.setTextSize(12);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        return t;
    }

    private LinearLayout chipRow() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 4));
        bar.setGravity(Gravity.CENTER_VERTICAL);
        return bar;
    }

    /** Scrolls the row only as far as needed so the chip is fully visible, RTL included. */

    /** Hides any chip that is only partly visible at a row edge, so no cut-off button shows at rest. */
    private void hideClippedChips(final HorizontalScrollView hs, final LinearLayout bar) {
        final Runnable apply = new Runnable() {
            public void run() {
                android.graphics.Rect hb = new android.graphics.Rect();
                if (!hs.getGlobalVisibleRect(hb) || hb.width() == 0) return;
                for (int i = 0; i < bar.getChildCount(); i++) {
                    View c = bar.getChildAt(i);
                    android.graphics.Rect cb = new android.graphics.Rect();
                    boolean seen = c.getGlobalVisibleRect(cb);
                    boolean whole = seen && cb.width() >= c.getWidth() - 2;
                    c.setAlpha(whole ? 1f : 0f);
                }
            }
        };
        hs.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                hs.removeCallbacks(apply);
                hs.postDelayed(apply, 140);
            }
        });
        hs.post(apply);
        hs.postDelayed(apply, 300);
        hs.postDelayed(apply, 900);
    }

    private void ensureChipVisible(final HorizontalScrollView hs, final View chip) {
        if (hs == null || chip == null) return;
        hs.post(new Runnable() {
            public void run() {
                View content = hs.getChildAt(0);
                if (content == null) return;
                int margin = Ui.dp(MainActivity.this, 10);
                int scroll = hs.getScrollX();
                int width = hs.getWidth();
                int left = chip.getLeft();
                int right = chip.getRight();
                int target = scroll;
                if (left - margin < scroll) target = left - margin;
                else if (right + margin > scroll + width) target = right + margin - width;
                int max = Math.max(0, content.getWidth() - width);
                if (target < 0) target = 0;
                if (target > max) target = max;
                if (target != scroll) hs.smoothScrollTo(target, 0);
            }
        });
    }

    private TextView makeChip(String label) {
        TextView t = Ui.chip(this, label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 8));
        t.setLayoutParams(lp);
        return t;
    }

    private void openArticle(Models.NewsItem it) {
        Intent i = new Intent(this, ArticleActivity.class);
        i.putExtra("url", it.link);
        i.putExtra("source", it.source);
        startActivity(i);
    }

    private void openMatch(Models.MatchItem m) {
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

    // ---------------------------------------------------------------- news

    private class NewsPage {
        final LinearLayout root = new LinearLayout(MainActivity.this);
        final StatePanel panel;
        final ListView list;
        final TextView chipLocal, chipWorld, chipFav, chipTransfers;
        final HeroSlider slider;
        final LinearLayout sectionRow;
        final TextView feedCount;
        final TextView sectionLabel;
        final View.OnClickListener articleClick = new View.OnClickListener() {
            public void onClick(View v) {
                openArticle((Models.NewsItem) v.getTag());
            }
        };
        int mode = 0;
        long lastLoad = 0;
        boolean loaded = false;
        String lastSig = "";

        NewsPage() {
            root.setOrientation(LinearLayout.VERTICAL);

            final HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setHorizontalFadingEdgeEnabled(true);
            hs.setFadingEdgeLength(Ui.dp(MainActivity.this, 26));
            hs.setClipToPadding(false);
            hs.setPadding(Ui.dp(MainActivity.this, 6), 0, Ui.dp(MainActivity.this, 6), 0);
            LinearLayout bar = chipRow();
            chipLocal = makeChip("محلي");
            chipWorld = makeChip("عالمي");
            chipTransfers = makeChip("انتقالات");
            chipFav = makeChip("فريقي ★");
            bar.addView(chipLocal);
            bar.addView(chipWorld);
            bar.addView(chipTransfers);
            bar.addView(chipFav);
            hs.addView(bar);
            root.addView(hs);
            hideClippedChips(hs, bar);

            slider = new HeroSlider(MainActivity.this);
            root.addView(slider.root);

            sectionRow = new LinearLayout(MainActivity.this);
            sectionRow.setOrientation(LinearLayout.HORIZONTAL);
            sectionRow.setGravity(Gravity.CENTER_VERTICAL);
            sectionRow.setPadding(Ui.dp(MainActivity.this, 16), Ui.dp(MainActivity.this, 10),
                    Ui.dp(MainActivity.this, 16), Ui.dp(MainActivity.this, 2));
            sectionRow.setVisibility(View.GONE);
            sectionLabel = new TextView(MainActivity.this);
            sectionLabel.setText("آخر الأخبار");
            sectionLabel.setTextColor(getResources().getColor(R.color.gold));
            sectionLabel.setTextSize(12);
            sectionLabel.setTypeface(null, Typeface.BOLD);
            sectionRow.addView(sectionLabel);
            View line = new View(MainActivity.this);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, Ui.dp(MainActivity.this, 1), 1f);
            llp.setMarginStart(Ui.dp(MainActivity.this, 10));
            line.setLayoutParams(llp);
            line.setBackgroundColor(getResources().getColor(R.color.divider));
            sectionRow.addView(line);
            feedCount = new TextView(MainActivity.this);
            feedCount.setTextColor(getResources().getColor(R.color.textDim));
            feedCount.setTextSize(10.5f);
            feedCount.setPadding(Ui.dp(MainActivity.this, 10), 0, 0, 0);
            sectionRow.addView(feedCount);
            root.addView(sectionRow);

            panel = new StatePanel(MainActivity.this, "تحديث", new View.OnClickListener() {
                public void onClick(View v) {
                    reload();
                }
            });
            root.addView(panel.root);

            list = new ListView(MainActivity.this);
            list.setDivider(null);
            list.setVisibility(View.GONE);
            list.setPadding(0, Ui.dp(MainActivity.this, 2), 0, Ui.dp(MainActivity.this, 12));
            list.setClipToPadding(false);
            root.addView(list, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

            View.OnClickListener chipClick = new View.OnClickListener() {
                public void onClick(View v) {
                    if (v == chipLocal) mode = 0;
                    else if (v == chipWorld) mode = 1;
                    else if (v == chipTransfers) mode = 3;
                    else mode = 2;
                    paint();
                    lastSig = "";
                    loadIfNeeded();
                    ensureChipVisible(hs, v);
                }
            };
            chipLocal.setOnClickListener(chipClick);
            chipWorld.setOnClickListener(chipClick);
            chipTransfers.setOnClickListener(chipClick);
            chipFav.setOnClickListener(chipClick);
            paint();
        }

        void paint() {
            Ui.chipState(chipLocal, mode == 0);
            Ui.chipState(chipWorld, mode == 1);
            Ui.chipState(chipTransfers, mode == 3);
            Ui.chipState(chipFav, mode == 2);
        }


        void loadIfNeeded() {
            int key = mode == 1 ? 1 : 0;
            List<Models.NewsItem> quick = mode == 3 ? null : NewsRepo.cached(key);
            if (quick != null && !quick.isEmpty()) {
                show(quick);
            } else if (mode != 3) {
                slider.stopAuto();
                slider.root.setVisibility(View.GONE);
                sectionRow.setVisibility(View.GONE);
                list.setVisibility(View.GONE);
                list.setAdapter(null);
                lastSig = "";
                panel.loading(mode == 3 ? "جارٍ تحميل الانتقالات..." : "جارٍ تحميل الأخبار...");
            }
            if (quick == null || !NewsRepo.fresh(key) || mode == 3) reload();
        }

        /** Puts a list on screen: slider, rows and the first photos warming up behind them. */
        void show(List<Models.NewsItem> items) {
            final List<Models.NewsItem> filtered = new ArrayList<Models.NewsItem>();
            if (mode == 2) {
                Set<String> favs = Store.favourites(MainActivity.this);
                List<String> keys = new ArrayList<String>();
                for (String f : favs) keys.addAll(Teams.newsKeywords(f));
                for (Models.NewsItem it : items) {
                    for (String k : keys) {
                        if (it.title.contains(k)) {
                            filtered.add(it);
                            break;
                        }
                    }
                }
            } else {
                filtered.addAll(items);
            }
            if (filtered.isEmpty()) {
                panel.message(mode == 2
                        ? "مفيش أخبار عن فريقك دلوقتي. جرّب تحديث أو غيّر الفريق."
                        : "مفيش أخبار حالياً. جرّب تحديث.", true);
                return;
            }
            panel.hide();
            android.util.Log.i("Kora", "news shown mode=" + mode + " n=" + filtered.size()
                    + " at " + (System.currentTimeMillis() - T0) + "ms");
            slider.setItems(filtered, articleClick, 6);
            sectionLabel.setText("آخر الأخبار");
            feedCount.setText(Ui.count(filtered.size(), "خبر واحد", "خبرين", "أخبار", "خبر"));
            sectionRow.setVisibility(View.VISIBLE);
            String sig = signature(filtered);
            if (!sig.equals(lastSig) || list.getAdapter() == null) {
                lastSig = sig;
                list.setAdapter(new NewsAdapter(MainActivity.this, filtered, articleClick));
            }
            list.setVisibility(View.VISIBLE);
            prefetchPhotos(filtered);
        }

        String signature(List<Models.NewsItem> items) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < items.size() && i < 40; i++) {
                b.append(items.get(i).title).append('|');
            }
            return b.toString();
        }

        /** The visible rows' photos start downloading the moment the rows exist. */
        void prefetchPhotos(List<Models.NewsItem> items) {
            List<String> urls = new ArrayList<String>();
            for (int i = 0; i < items.size() && i < 14; i++) {
                String u = items.get(i).image;
                if (u != null && u.length() > 4) urls.add(u);
            }
            ImgLoader.prefetch(urls, Ui.dp(MainActivity.this, 104) * 3);
        }

        void reload() {
            loaded = true;
            lastLoad = System.currentTimeMillis();
            final int m = mode;
            final boolean keep = list.getAdapter() != null && list.getVisibility() == View.VISIBLE;
            if (keep) {
                feedCount.setText("جارٍ التحديث...");
            } else {
                slider.stopAuto();
                slider.root.setVisibility(View.GONE);
                sectionRow.setVisibility(View.GONE);
                list.setVisibility(View.GONE);
                list.setAdapter(null);
                lastSig = "";
                panel.loading(m == 3 ? "جارٍ تحميل الانتقالات..." : "جارٍ تحميل الأخبار...");
            }
            pool.execute(new Runnable() {
                public void run() {
                    if (m == 3) {
                        try {
                            final List<TransfersRepo.Item> tr = TransfersRepo.list(true);
                            ui.post(new Runnable() {
                                public void run() {
                                    if (tr.isEmpty()) {
                                        panel.message("مفيش انتقالات دلوقتي. جرّب تحديث.", true);
                                        return;
                                    }
                                    panel.hide();
                                    sectionLabel.setText("أحدث الانتقالات");
                                    feedCount.setText(Ui.count(tr.size(), "انتقال واحد", "انتقالين", "انتقالات", "انتقال"));
                                    sectionRow.setVisibility(View.VISIBLE);
                                    list.setAdapter(new TransfersAdapter(MainActivity.this, tr));
                                    list.setVisibility(View.VISIBLE);
                                }
                            });
                        } catch (final Exception e) {
                            android.util.Log.e("Kora", "transfers fail: " + e);
                            ui.post(new Runnable() {
                                public void run() {
                                    if (keep) {
                                        feedCount.setText("تعذر التحديث");
                                    } else {
                                        panel.message("مشكلة في تحميل الانتقالات. جرّب تحديث.", true);
                                    }
                                }
                            });
                        }
                        return;
                    }
                    try {
                        final List<Models.NewsItem> items = m == 1 ? NewsRepo.world(true) : NewsRepo.local(true);
                        ui.post(new Runnable() {
                            public void run() {
                                if (m != mode) return;
                                show(items);
                            }
                        });
                    } catch (final Exception e) {
                        android.util.Log.e("Kora", "news fail: " + e);
                        ui.post(new Runnable() {
                            public void run() {
                                if (keep) {
                                    feedCount.setText("تعذر التحديث");
                                } else {
                                    panel.message("مشكلة في تحميل الأخبار. اتأكد من الإنترنت وجرّب تحديث.", true);
                                }
                            }
                        });
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------- matches

    private class MatchesPage {
        final LinearLayout root = new LinearLayout(MainActivity.this);
        final StatePanel panel;
        final TextView summary;
        final ListView list;
        final NextMatchCard nextCard;
        final List<Models.MatchItem> current = new ArrayList<Models.MatchItem>();
        String lastSignature = "";
        long featuredId = -1;
        final Runnable second = new Runnable() {
            public void run() {
                paintNextUp();
                ui.postDelayed(this, 1000);
            }
        };
        final TextView[] dayChips = new TextView[7];
        final int[] DAYS = {-1, 0, 1, 2, 3, 4, 5};
        int day = 0;
        long lastLoad = 0;
        boolean loaded = false;
        final Runnable tick = new Runnable() {
            public void run() {
                if (day == 0) reload();
                ui.postDelayed(this, 60000);
            }
        };

        MatchesPage() {
            root.setOrientation(LinearLayout.VERTICAL);
            final HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setHorizontalFadingEdgeEnabled(true);
            hs.setFadingEdgeLength(Ui.dp(MainActivity.this, 26));
            hs.setClipToPadding(false);
            hs.setPadding(Ui.dp(MainActivity.this, 6), 0, Ui.dp(MainActivity.this, 6), 0);
            LinearLayout bar = chipRow();
            bar.setPadding(Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 8),
                    Ui.dp(MainActivity.this, 14), Ui.dp(MainActivity.this, 4));
            TextView allComps = makeChip("جدول البطولات");
            allComps.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, FixturesActivity.class));
                }
            });
            LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            acLp.setMarginEnd(Ui.dp(MainActivity.this, 6));
            allComps.setLayoutParams(acLp);
            bar.addView(allComps);
            for (int i = 0; i < DAYS.length; i++) {
                final int off = DAYS[i];
                TextView ch = makeChip(dayLabel(off));
                ch.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        day = off;
                        paint();
                        reload();
                        ensureChipVisible(hs, v);
                    }
                });
                dayChips[i] = ch;
                bar.addView(ch);
            }
            hs.addView(bar);
            root.addView(hs);
            hideClippedChips(hs, bar);
            hs.post(new Runnable() {
                public void run() {
                    for (int i = 0; i < DAYS.length; i++) {
                        if (DAYS[i] == day && dayChips[i] != null) {
                            ensureChipVisible(hs, dayChips[i]);
                            break;
                        }
                    }
                }
            });

            summary = new TextView(MainActivity.this);
            summary.setTextColor(getResources().getColor(R.color.textDim));
            summary.setTextSize(11);
            summary.setPadding(Ui.dp(MainActivity.this, 18), Ui.dp(MainActivity.this, 6),
                    Ui.dp(MainActivity.this, 18), Ui.dp(MainActivity.this, 2));
            summary.setVisibility(View.GONE);
            root.addView(summary);

            nextCard = new NextMatchCard(MainActivity.this);
            root.addView(nextCard.root);

            panel = new StatePanel(MainActivity.this, "تحديث", new View.OnClickListener() {
                public void onClick(View v) {
                    reload();
                }
            });
            root.addView(panel.root);

            list = new ListView(MainActivity.this);
            list.setDivider(null);
            list.setPadding(0, Ui.dp(MainActivity.this, 2), 0, Ui.dp(MainActivity.this, 10));
            list.setClipToPadding(false);
            root.addView(list, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

            list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                public void onItemClick(android.widget.AdapterView<?> parent, View v, int pos, long id) {
                    Object o = list.getAdapter() == null ? null : list.getAdapter().getItem(pos);
                    if (o instanceof Models.MatchItem) openMatch((Models.MatchItem) o);
                }
            });
            paint();
        }

        String dayLabel(int off) {
            if (off == -1) return "أمس";
            if (off == 0) return "النهاردة";
            if (off == 1) return "بكرة";
            long ms = MatchRepo.dayMillis(off);
            return Ui.weekdayAr(ms) + " " + Ui.dayOfMonth(ms);
        }

        void paint() {
            for (int i = 0; i < DAYS.length; i++) {
                Ui.chipState(dayChips[i], DAYS[i] == day);
            }
        }

        
        /** Cheap fingerprint of what is on screen, so a no-change refresh keeps the list as is. */
        String signature(List<Models.MatchItem> items) {
            StringBuilder b = new StringBuilder();
            for (Models.MatchItem m : items) {
                b.append(m.gameId).append(':').append(m.homeScore).append('-').append(m.awayScore)
                        .append(m.live ? 'L' : m.finished ? 'F' : 'S').append(m.elapsed).append(';');
            }
            return b.toString();
        }

        /** Pulls every crest on screen into the disk cache right after the data arrives. */
        void prefetchLogos(List<Models.MatchItem> items) {
            List<String> urls = new ArrayList<String>();
            for (Models.MatchItem m : items) {
                if (m.homeLogo.length() > 0) urls.add(m.homeLogo);
                if (m.awayLogo.length() > 0) urls.add(m.awayLogo);
                if (m.leagueLogo != null && m.leagueLogo.length() > 0) urls.add(m.leagueLogo);
            }
            ImgLoader.prefetch(urls);
        }

void loadIfNeeded() {
            if (!loaded || System.currentTimeMillis() - lastLoad > 3 * 60 * 1000L) reload();
        }

        void startTicker() {
            ui.removeCallbacks(tick);
            ui.postDelayed(tick, 60000);
            ui.removeCallbacks(second);
            ui.post(second);
        }

        void stopTicker() {
            ui.removeCallbacks(tick);
            ui.removeCallbacks(second);
        }

        /** Counts down to the next kickoff in the list that is on screen. */
        /** Re-binds the featured card every second; if the pick changes, the list follows. */
        void paintNextUp() {
            String[] why = new String[1];
            Models.MatchItem pick = featuredOf(current, why);
            long id = pick == null ? -1 : pick.gameId;
            if (id != featuredId) {
                featuredId = id;
                rebuildList();
            }
            nextCard.bind(pick, why[0]);
        }

        /** Importance first (derby, two big clubs, big club, cup tie, your team), then the soonest kickoff. */
        Models.MatchItem featuredOf(List<Models.MatchItem> src, String[] whyOut) {
            Models.MatchItem pick = null;
            String pickWhy = null;
            int bestScore = -1;
            long now = System.currentTimeMillis();
            for (Models.MatchItem m : src) {
                if (m.kickoff <= now || m.live || m.finished) continue;
                int score = 0;
                String why = m.leagueName;
                String derby = derbyName(m.home, m.away);
                int big = bigCount(m);
                boolean favourite = Store.isFavourite(MainActivity.this, m.home)
                        || Store.isFavourite(MainActivity.this, m.away);
                boolean cup = m.leagueName.contains("كأس") || m.leagueName.contains("كوبا");
                score += big * 300;
                if (derby != null) {
                    score += 800;
                    why = derby + " · " + m.leagueName;
                } else if (homeTeam(m) != null) {
                    why = homeTeam(m) + " · " + m.leagueName;
                } else if (cup) {
                    score += 400;
                    why = "دور إقصائي · " + m.leagueName;
                } else if (big == 2) {
                    why = "قمة · " + m.leagueName;
                }
                if (favourite) score += 600;
                if (score > bestScore || (score == bestScore && pick != null && m.kickoff < pick.kickoff)) {
                    bestScore = score;
                    pick = m;
                    pickWhy = why;
                }
            }
            if (whyOut != null && whyOut.length > 0) whyOut[0] = pickWhy;
            return pick;
        }

        /** Ahly, Zamalek or the national team: the sides this app's readers actually follow. */
        String homeTeam(Models.MatchItem m) {
            String h = m.home == null ? "" : m.home.toLowerCase(Locale.US);
            String a = m.away == null ? "" : m.away.toLowerCase(Locale.US);
            if (h.contains("al ahly") || a.contains("al ahly")) return "مباراة الأهلي";
            if (h.contains("zamalek") || a.contains("zamalek")) return "مباراة الزمالك";
            if (h.equals("egypt") || a.equals("egypt")) return "مباراة المنتخب";
            return null;
        }

        int bigCount(Models.MatchItem m) {
            int n = 0;
            if (isBigTeam(m.home)) n++;
            if (isBigTeam(m.away)) n++;
            return n;
        }

        boolean isBigTeam(String name) {
            String n = name == null ? "" : name.toLowerCase(Locale.US);
            if (n.length() == 0) return false;
            String[] big = {"al ahly", "zamalek", "egypt", "real madrid", "barcelona", "atletico",
                    "liverpool", "manchester city", "manchester united", "arsenal", "chelsea",
                    "tottenham", "bayern", "dortmund", "paris saint", "marseille", "juventus",
                    "inter", "milan", "napoli", "roma", "lazio", "benfica", "porto", "ajax",
                    "al hilal", "al nassr", "pyramids", "esperance", "wydad", "raja"};
            for (int i = 0; i < big.length; i++) {
                if (n.contains(big[i])) return true;
            }
            return false;
        }

        /** The list under the card never repeats the featured match. */
        List<Models.MatchItem> withoutFeatured(List<Models.MatchItem> src) {
            List<Models.MatchItem> out = new ArrayList<Models.MatchItem>();
            for (Models.MatchItem m : src) {
                if (m.gameId != featuredId) out.add(m);
            }
            return out;
        }

        void rebuildList() {
            List<Models.MatchItem> rows = withoutFeatured(current);
            String sig = signature(rows);
            if (list.getAdapter() == null || !sig.equals(lastSignature)) {
                lastSignature = sig;
                list.setAdapter(new MatchAdapter(MainActivity.this, rows, true));
            }
            prefetchLogos(rows);
        }


        String derbyName(String home, String away) {
            String x = home == null ? "" : home.toLowerCase(Locale.US);
            String y = away == null ? "" : away.toLowerCase(Locale.US);
            if (both(x, y, "al ahly", "zamalek")) return "ديربي القاهرة";
            if (both(x, y, "real madrid", "barcelona")) return "الكلاسيكو";
            if (both(x, y, "manchester united", "manchester city")) return "ديربي مانشستر";
            if (both(x, y, "liverpool", "manchester united")) return "قمة إنجلترا";
            if (both(x, y, "inter", "milan")) return "ديربي ميلانو";
            if (both(x, y, "roma", "lazio")) return "ديربي روما";
            if (both(x, y, "juventus", "inter")) return "ديربي إيطاليا";
            if (both(x, y, "arsenal", "tottenham")) return "ديربي شمال لندن";
            if (both(x, y, "bayern", "dortmund")) return "الكلاسيكو الألماني";
            if (both(x, y, "paris saint", "marseille")) return "الكلاسيكو الفرنسي";
            if (both(x, y, "al hilal", "al nassr")) return "ديربي الرياض";
            if (both(x, y, "fenerbah", "galatasaray")) return "ديربي إسطنبول";
            return null;
        }

        boolean both(String a, String b, String one, String two) {
            return (a.contains(one) && b.contains(two)) || (a.contains(two) && b.contains(one));
        }


        void reload() {
            loaded = true;
            lastLoad = System.currentTimeMillis();
            final int d = day;
            panel.loading("جارٍ تحميل المباريات...");
            pool.execute(new Runnable() {
                public void run() {
                    try {
                        final List<Models.MatchItem> items = MatchRepo.matches(MatchRepo.day(d), true);
                        ui.post(new Runnable() {
                            public void run() {
                                String label = dayLabel(d);
                                if (items.isEmpty()) {
                                    summary.setVisibility(View.GONE);
                                    list.setAdapter(null);
                                    panel.message("مفيش مباريات " + label + " في الدوريات اللي بنغطيها.", true);
                                } else {
                                    panel.hide();
                                    summary.setText(Ui.count(items.size(), "مباراة واحدة", "مباراتين", "مباريات", "مباراة") + " " + label + " · بتوقيت القاهرة");
                                    summary.setVisibility(View.VISIBLE);
                                    current.clear();
                                    current.addAll(items);
                                    String[] why = new String[1];
                                    Models.MatchItem pick = featuredOf(items, why);
                                    featuredId = pick == null ? -1 : pick.gameId;
                                    nextCard.bind(pick, why[0]);
                                    // only rebuild the list when the data really changed:
                                    // a timer refresh must not make the crests flash again
                                    rebuildList();
                                }
                            }
                        });
                    } catch (final Exception e) {
                        android.util.Log.e("Kora", "matches fail: " + e);
                        ui.post(new Runnable() {
                            public void run() {
                                panel.message("مشكلة في تحميل المباريات. جرّب تحديث.", true);
                            }
                        });
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------ standings

    private class StandingsPage {
        final LinearLayout root = new LinearLayout(MainActivity.this);
        final StatePanel panel;
        final ListView list;
        final List<TextView> chips = new ArrayList<TextView>();
        int league = Teams.LEAGUE_IDS[0];
        long lastLoad = 0;
        boolean loaded = false;

        StandingsPage() {
            root.setOrientation(LinearLayout.VERTICAL);
            HorizontalScrollView hs = new HorizontalScrollView(MainActivity.this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setHorizontalFadingEdgeEnabled(true);
            hs.setFadingEdgeLength(Ui.dp(MainActivity.this, 26));
            LinearLayout bar = chipRow();
            for (int i = 0; i < Teams.LEAGUE_IDS.length; i++) {
                final int id = Teams.LEAGUE_IDS[i];
                TextView chip = makeChip(Teams.LEAGUE_AR[i]);
                chip.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        league = id;
                        paint();
                        reload();
                    }
                });
                chips.add(chip);
                bar.addView(chip);
            }
            hs.addView(bar);
            root.addView(hs);
            hideClippedChips(hs, bar);

            panel = new StatePanel(MainActivity.this, "تحديث", new View.OnClickListener() {
                public void onClick(View v) {
                    reload();
                }
            });
            root.addView(panel.root);

            list = new ListView(MainActivity.this);
            list.setDivider(null);
            root.addView(list, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            paint();
        }

        void paint() {
            for (int i = 0; i < chips.size(); i++) {
                Ui.chipState(chips.get(i), Teams.LEAGUE_IDS[i] == league);
            }
        }

        void loadIfNeeded() {
            if (!loaded || System.currentTimeMillis() - lastLoad > 30 * 60 * 1000L) reload();
        }

        void reload() {
            loaded = true;
            lastLoad = System.currentTimeMillis();
            final int id = league;
            panel.loading("جارٍ تحميل الترتيب...");
            pool.execute(new Runnable() {
                public void run() {
                    try {
                        final Models.LeagueTable t = StandingsRepo.table(id, true);
                        ui.post(new Runnable() {
                            public void run() {
                                if (t.rows.isEmpty()) {
                                    list.setAdapter(null);
                                    panel.message(t.note.length() > 0 ? t.note : "الترتيب مش متاح دلوقتي. جرّب تاني بعد شوية.", true);
                                } else {
                                    panel.hide();
                                    list.setAdapter(new StandingsAdapter(MainActivity.this, t));
                                }
                            }
                        });
                    } catch (final Exception e) {
                        android.util.Log.e("Kora", "table fail: " + e);
                        ui.post(new Runnable() {
                            public void run() {
                                panel.message("الترتيب مش متاح دلوقتي. جرّب تاني بعد شوية.", true);
                            }
                        });
                    }
                }
            });
        }
    }
}
