package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 🔔 Neuigkeiten: neuer Stand in Team-Baustellen, Erwähnungen in Teams, ungelesene E-Mails. */
public class GlockeActivity extends Activity {

    private LinearLayout inhalt;
    private ProgressBar lade;
    private long vorherGesehen;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle("🔔 Neuigkeiten");
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.HINTERGRUND);
        lade = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        lade.setIndeterminate(true);
        root.addView(lade, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 6)));
        ScrollView sv = new ScrollView(this);
        inhalt = new LinearLayout(this);
        inhalt.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        inhalt.setPadding(p, p / 2, p, Ui.dp(this, 24));
        sv.addView(inhalt);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        vorherGesehen = Glocke.gesehenAm(this);
        Glocke.gesehen(this);
        zeigen(Glocke.gespeichert(this));
        aktualisieren();
    }

    private void aktualisieren() {
        lade.setVisibility(View.VISIBLE);
        new Thread(() -> {
            Glocke.Stand s = Glocke.abrufen(this);
            ui.post(() -> {
                if (isFinishing()) return;
                lade.setVisibility(View.INVISIBLE);
                zeigen(s);
            });
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "⟳").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        menu.add(0, 2, 1, "⚙️ Glocke einstellen");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        if (item.getItemId() == 1) { aktualisieren(); return true; }
        if (item.getItemId() == 2) { startActivity(new Intent(this, EinstellungenActivity.class)); return true; }
        return super.onOptionsItemSelected(item);
    }

    // ================================================================ Anzeige

    void zeigen(Glocke.Stand s) {
        inhalt.removeAllViews();
        for (String h : s.hinweise) {
            TextView t = Ui.text(this, "ℹ️  " + h, 14, Ui.DUNKEL, false);
            int p = Ui.dp(this, 12);
            t.setPadding(p, p, p, p);
            t.setBackground(Ui.rounded(Ui.SUMME, Ui.AKZENT, Ui.dp(this, 10), Ui.dp(this, 1)));
            t.setOnClickListener(v -> startActivity(new Intent(this, EinstellungenActivity.class)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 8);
            inhalt.addView(t, lp);
        }
        abschnitt(s, Glocke.AENDERUNG, "📋  TEAM-BAUSTELLEN");
        abschnitt(s, Glocke.ERWAEHNUNG, "💬  ERWÄHNUNGEN IN TEAMS");
        abschnitt(s, Glocke.MAIL, "📧  E-MAILS (UNGELESEN)");
        abschnitt(s, Glocke.TERMIN, "📅  TERMINE (NÄCHSTE 7 TAGE)");
        if (s.eintraege.isEmpty()) {
            TextView t = Ui.text(this, s.abgerufen == 0 ? "Wird geladen …" : "Keine Neuigkeiten 🎉", 17, Ui.GRAU, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 48), 0, 0);
            inhalt.addView(t);
        }
        if (s.abgerufen > 0) {
            TextView t = Ui.text(this, "Stand: " + zeit(s.abgerufen), 12, Ui.GRAU, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 16), 0, 0);
            inhalt.addView(t);
        }
    }

    private void abschnitt(Glocke.Stand s, String art, String titel) {
        boolean erster = true;
        java.util.List<Glocke.Eintrag> l = new java.util.ArrayList<>(s.eintraege);
        if (Glocke.TERMIN.equals(art)) l.sort((a, b) -> Long.compare(a.zeit, b.zeit)); // nächster Termin zuerst
        for (Glocke.Eintrag e : l) {
            if (!art.equals(e.art)) continue;
            if (erster) {
                TextView k = Ui.text(this, titel, 13, Ui.PRIMAER, true);
                k.setPadding(Ui.dp(this, 6), Ui.dp(this, 16), 0, Ui.dp(this, 4));
                inhalt.addView(k);
                erster = false;
            }
            inhalt.addView(karte(e));
        }
    }

    private View karte(Glocke.Eintrag e) {
        boolean termin = Glocke.TERMIN.equals(e.art);
        boolean neu = !termin && (e.zeit > vorherGesehen || e.zeit == 0);
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        k.setPadding(p, p, p, p);
        k.setBackground(Ui.rounded(Ui.WEISS, neu ? Ui.AKZENT : Ui.LINIE, Ui.dp(this, 10), Ui.dp(this, neu ? 2 : 1)));
        TextView t = Ui.text(this, e.titel, 16, Ui.DUNKEL, true);
        k.addView(t);
        if (!e.text.isEmpty()) k.addView(Ui.text(this, e.text, 14, Ui.GRAU, false));
        if (termin) k.addView(Ui.text(this, Glocke.terminZeit(e), 13, Ui.PRIMAER, true));
        else if (e.zeit > 0) k.addView(Ui.text(this, (neu ? "● neu · " : "") + zeit(e.zeit), 12, neu ? Ui.AKZENT : Ui.GRAU, neu));
        k.setOnClickListener(v -> oeffnen(e));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        k.setLayoutParams(lp);
        return k;
    }

    static String zeit(long t) {
        SimpleDateFormat tag = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        String heute = tag.format(new Date());
        String d = tag.format(new Date(t));
        return (d.equals(heute) ? "heute" : d) + " " + new SimpleDateFormat("HH:mm", Locale.GERMANY).format(new Date(t)) + " Uhr";
    }

    private void oeffnen(Glocke.Eintrag e) {
        if (Glocke.AENDERUNG.equals(e.art)) {
            Intent i = new Intent(this, BaustelleActivity.class);
            i.putExtra(BaustelleActivity.EXTRA_ID, e.baustelle);
            startActivity(i);
            return;
        }
        if (Chat.LINK.equals(e.link)) {
            startActivity(new Intent(this, ChatActivity.class));
            return;
        }
        if (!e.link.isEmpty()) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(e.link)));
                return;
            } catch (Exception ignored) {
            }
        }
        if (Glocke.MAIL.equals(e.art)) {
            Intent app = getPackageManager().getLaunchIntentForPackage(MainActivity.OUTLOOK_PAKET);
            if (app != null) { startActivity(app); return; }
        }
        Toast.makeText(this, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show();
    }
}
