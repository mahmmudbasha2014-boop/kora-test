package app.mahmoud.kora;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** League table rows with a fixed header row. */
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
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 10), Ui.dp(c, head ? 8 : 11), Ui.dp(c, 10), Ui.dp(c, head ? 8 : 11));
        if (head) {
            row.setBackgroundColor(c.getResources().getColor(R.color.surface2));
        } else if (Store.isFavourite(c, r.team)) {
            row.setBackgroundColor(c.getResources().getColor(R.color.surface2));
        }

        row.addView(cell(head ? "#" : String.valueOf(r.rank), 28, head, false));
        row.addView(cell(head ? "الفريق" : r.teamAr, 0, head, true));
        row.addView(cell(head ? "ل" : String.valueOf(r.played), 30, head, false));
        row.addView(cell(head ? "ف" : String.valueOf(r.win), 30, head, false));
        row.addView(cell(head ? "ت" : String.valueOf(r.draw), 30, head, false));
        row.addView(cell(head ? "خ" : String.valueOf(r.loss), 30, head, false));
        row.addView(cell(head ? "+/-" : (r.gd > 0 ? "+" + r.gd : String.valueOf(r.gd)), 42, head, false));
        row.addView(cell(head ? "نقاط" : String.valueOf(r.points), 44, head, false));
        return row;
    }

    private TextView cell(String text, int widthDp, boolean head, boolean wide) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(head ? 11 : 13);
        t.setGravity(wide ? Gravity.START : Gravity.CENTER);
        if (head) {
            t.setTextColor(c.getResources().getColor(R.color.textDim));
        } else {
            t.setTextColor(c.getResources().getColor("points".equals(text) ? R.color.text : R.color.text));
        }
        if (head || "نقاط".equals(text)) t.setTypeface(null, Typeface.BOLD);
        if (wide) {
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 4), 0);
        } else {
            t.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, widthDp), LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return t;
    }
}
