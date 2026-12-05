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

/** League table: gold header row, alternating rows, favourite team highlighted. */
public class StandingsAdapter extends BaseAdapter {

    private final Context c;
    private final Models.LeagueTable table;

    public StandingsAdapter(Context c, Models.LeagueTable table) {
        this.c = c;
        this.table = table;
    }

    public int getCount() {
        return table.rows.size() + 1;
    }

    public Object getItem(int i) {
        return i == 0 ? null : table.rows.get(i - 1);
    }

    public long getItemId(int i) {
        return i;
    }

    @Override
    public boolean isEnabled(int position) {
        return false;
    }

    public View getView(int pos, View convert, ViewGroup parent) {
        boolean head = pos == 0;
        Models.StandingRow r = head ? null : table.rows.get(pos - 1);
        boolean fav = !head && Store.isFavourite(c, r.team);

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 12), Ui.dp(c, head ? 10 : 12), Ui.dp(c, 12), Ui.dp(c, head ? 10 : 12));
        if (head) {
            row.setBackgroundColor(c.getResources().getColor(R.color.surface2));
        } else if (fav) {
            row.setBackgroundColor(0xFF26183D);
        } else if (pos % 2 == 0) {
            row.setBackgroundColor(0xFF170F28);
        }

        TextView rank = cell(head ? "#" : String.valueOf(r.rank), 24, head, false);
        if (!head) {
            rank.setTextColor(c.getResources().getColor(fav ? R.color.gold : R.color.textDim));
            rank.setTypeface(null, Typeface.BOLD);
        }
        row.addView(rank);
        if (!head) {
            ImageView crest = new ImageView(c);
            int px = Ui.dp(c, 16);
            crest.setLayoutParams(new LinearLayout.LayoutParams(px, px));
            crest.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (r.logo != null && r.logo.length() > 0) ImgLoader.load(crest, r.logo, r.logo.hashCode());
            row.addView(crest);
        }
        TextView name = cell(head ? "الفريق" : r.teamAr, 0, head, true);
        if (!head) {
            name.setTextSize(12);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        if (fav) {
            name.setTextColor(c.getResources().getColor(R.color.gold));
            name.setTypeface(null, Typeface.BOLD);
        }
        row.addView(name);
        row.addView(cell(head ? "ل" : String.valueOf(r.played), 22, head, false));
        row.addView(cell(head ? "ف" : String.valueOf(r.win), 22, head, false));
        row.addView(cell(head ? "ت" : String.valueOf(r.draw), 22, head, false));
        row.addView(cell(head ? "خ" : String.valueOf(r.loss), 22, head, false));
        row.addView(cell(head ? "+/-" : (r.gd > 0 ? "+" + r.gd : String.valueOf(r.gd)), 34, head, false));
        TextView pts = cell(head ? "نقاط" : String.valueOf(r.points), 40, head, false);
        if (!head) {
            pts.setTextColor(c.getResources().getColor(R.color.gold));
            pts.setTypeface(null, Typeface.BOLD);
            pts.setTextSize(14);
        }
        row.addView(pts);
        return row;
    }

    private TextView cell(String text, int widthDp, boolean head, boolean wide) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(head ? 11 : 13);
        t.setGravity(wide ? Gravity.START : Gravity.CENTER);
        t.setTextColor(c.getResources().getColor(head ? R.color.gold : R.color.text));
        if (head) t.setTypeface(null, Typeface.BOLD);
        if (wide) {
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 4), 0);
        } else {
            t.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, widthDp), LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return t;
    }
}
