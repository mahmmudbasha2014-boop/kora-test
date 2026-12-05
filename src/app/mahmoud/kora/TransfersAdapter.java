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

/** Transfer rows: player, from club to club, status and how long ago. */
public class TransfersAdapter extends BaseAdapter {

    private final Context c;
    private final List<TransfersRepo.Item> items;

    public TransfersAdapter(Context c, List<TransfersRepo.Item> items) {
        this.c = c;
        this.items = items;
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
        TransfersRepo.Item it = items.get(pos);
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(Ui.dp(c, 12), Ui.dp(c, 11), Ui.dp(c, 12), Ui.dp(c, 11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(c, 12), Ui.dp(c, 4), Ui.dp(c, 12), Ui.dp(c, 4));
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = new TextView(c);
        name.setText(it.player);
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        name.setTextColor(c.getResources().getColor(R.color.text));
        name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(name);

        if (it.status.length() > 0) {
            TextView tag = new TextView(c);
            tag.setText(it.status);
            tag.setTextSize(9.5f);
            tag.setTextColor(c.getResources().getColor(R.color.gold));
            tag.setBackgroundResource(R.drawable.bg_chip);
            tag.setPadding(Ui.dp(c, 7), Ui.dp(c, 2), Ui.dp(c, 7), Ui.dp(c, 3));
            head.addView(tag);
        }
        card.addView(head);

        TextView route = new TextView(c);
        String s;
        if (it.from.length() > 0 && it.to.length() > 0) {
            s = it.from.equals(it.to) ? "في " + it.from : "من " + it.from + " إلى " + it.to;
        }
        else if (it.to.length() > 0) s = "إلى " + it.to;
        else s = "من " + it.from;
        route.setText(s);
        route.setTextSize(12.5f);
        route.setTextColor(c.getResources().getColor(R.color.textDim));
        route.setPadding(0, Ui.dp(c, 4), 0, 0);
        card.addView(route);

        String m = it.price;
        if (it.time > 0) {
            String ago = Ui.ago(c, it.time);
            m = m.length() > 0 ? m + " · " + ago : ago;
        }
        if (m.length() > 0) {
            TextView meta = new TextView(c);
            meta.setText(m);
            meta.setTextSize(10);
            meta.setTextColor(c.getResources().getColor(R.color.textDim));
            meta.setPadding(0, Ui.dp(c, 3), 0, 0);
            card.addView(meta);
        }
        return card;
    }
}
