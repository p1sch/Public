package de.zimmerei.holzliste;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 📋 Freigaben-Archiv: alle Anfragen mit Entscheidung und Verlauf – damit später niemand sagen kann, das war gar nicht so. */
public class FreigabenActivity extends Activity {

    static final String EXTRA_ID = "id";
    private LinearLayout inhalt;
    private int filter; // 0 alle, 1 offen, 2 an mich, 3 von mir

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle("📋 Freigaben");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.HINTERGRUND);
        inhalt = new LinearLayout(this);
        inhalt.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        inhalt.setPadding(p, p, p, Ui.dp(this, 24));
        sv.addView(inhalt);
        setContentView(sv);
        String id = getIntent().getStringExtra(EXTRA_ID);
        if (id != null) {
            Freigabe f = Freigabe.ausArchiv(this, id);
            if (f != null && Freigabe.OFFEN.equals(f.status) && TeamsKonto.meineId(this).equalsIgnoreCase(f.anId))
                FreigabeUi.entscheiden(this, f, this::zeigen);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        zeigen();
    }

    void zeigen() {
        inhalt.removeAllViews();
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        String[] namen = {"Alle", "🟠 Offen", "An mich", "Von mir"};
        for (int i = 0; i < namen.length; i++) {
            int f = i;
            TextView c = Ui.text(this, namen[i], 15, filter == i ? Ui.WEISS : Ui.PRIMAER, true);
            c.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            c.setBackground(Ui.rounded(filter == i ? Ui.PRIMAER : Ui.WEISS, Ui.PRIMAER, Ui.dp(this, 18), Ui.dp(this, 2)));
            c.setOnClickListener(v -> { filter = f; zeigen(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            chips.addView(c, lp);
        }
        hs.addView(chips);
        LinearLayout.LayoutParams lh = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lh.bottomMargin = Ui.dp(this, 12);
        inhalt.addView(hs, lh);

        List<List<String>> verlaeufe = new ArrayList<>();
        List<Freigabe> alle = Freigabe.archiv(this, verlaeufe);
        String ich = TeamsKonto.meineId(this);
        int n = 0;
        for (int i = 0; i < alle.size(); i++) {
            Freigabe f = alle.get(i);
            if (filter == 1 && !Freigabe.OFFEN.equals(f.status)) continue;
            if (filter == 2 && !ich.equalsIgnoreCase(f.anId)) continue;
            if (filter == 3 && !ich.equalsIgnoreCase(f.vonId)) continue;
            inhalt.addView(FreigabeUi.karte(this, f, verlaeufe.get(i), this::zeigen));
            n++;
        }
        if (n == 0) {
            TextView t = Ui.text(this, alle.isEmpty() ? "Noch keine Freigaben.\n\nAnfragen gehen im Chat über 📎 → „Freigabe anfragen“."
                    : "Nichts in dieser Auswahl.", 16, Ui.GRAU, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), 0);
            inhalt.addView(t);
        }
        TextView fuss = Ui.text(this, "Jede Freigabe liegt zusätzlich im Team unter Dateien → Freigaben (mit Versionsverlauf).", 12, Ui.GRAU, false);
        fuss.setGravity(Gravity.CENTER);
        fuss.setPadding(0, Ui.dp(this, 16), 0, 0);
        inhalt.addView(fuss);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
