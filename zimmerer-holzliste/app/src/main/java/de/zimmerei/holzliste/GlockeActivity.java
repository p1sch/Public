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

    static final int BEARBEITUNG = 0xFFFFF3D6, BEARBEITUNG_RAND = 0xFFF0A020;
    private Glocke.Stand zuletzt;
    /** Liste der gesehenen (ausgeblendeten, noch offenen) Meldungen aufgeklappt? */
    private boolean gesehenAuf;

    private void aktualisieren() {
        lade.setVisibility(View.VISIBLE);
        new Thread(() -> {
            Glocke.Stand s0;
            try { s0 = Glocke.abrufen(this); } catch (Throwable e) { s0 = Glocke.gespeichert(this); s0.hinweise.add("Abruf fehlgeschlagen: " + e); }
            Glocke.Stand s = s0;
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
        menu.add(0, 3, 2, "↺ Erledigte wieder anzeigen");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        if (item.getItemId() == 1) { aktualisieren(); return true; }
        if (item.getItemId() == 2) { startActivity(new Intent(this, EinstellungenActivity.class)); return true; }
        if (item.getItemId() == 3) {
            int n = Glocke.erledigteZurueck(this);
            Glocke.statusSpaeterAbgleichen(this);
            Toast.makeText(this, n == 0 ? "Nichts abgehakt" : n + " wieder da", Toast.LENGTH_SHORT).show();
            MaterialWidget.datenGeaendert(this);
            zeigen(zuletzt != null ? zuletzt : Glocke.gespeichert(this));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ================================================================ Anzeige

    void zeigen(Glocke.Stand s) {
        zuletzt = s;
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
        java.util.List<Glocke.Eintrag> gesehene = new java.util.ArrayList<>();
        boolean wischbar = false;
        for (Glocke.Eintrag e : s.eintraege) {
            String st = Glocke.status(this, e);
            if (Glocke.FREIGABE.equals(e.art) || Glocke.konflikt(e)) continue;
            if (Glocke.GESEHEN.equals(st)) gesehene.add(e);
            else if (st.isEmpty()) wischbar = true;
        }
        if (!gesehene.isEmpty()) zaehler(gesehene);
        if (wischbar || gesehenAuf && !gesehene.isEmpty()) {
            TextView w = Ui.text(this, "Wischen:  ← 👁 gesehen   ·   ✓ erledigt →", 12, Ui.GRAU, false);
            w.setGravity(Gravity.CENTER);
            w.setPadding(0, Ui.dp(this, 8), 0, 0);
            inhalt.addView(w);
        }
        abschnitt(s, Glocke.FREIGABE, "🟠  FREIGABEN");
        abschnitt(s, Glocke.AENDERUNG, "📋  TEAM-BAUSTELLEN");
        abschnitt(s, Glocke.ERWAEHNUNG, "💬  ERWÄHNUNGEN IN TEAMS");
        abschnitt(s, Glocke.MAIL, "📧  E-MAILS (UNGELESEN)");
        abschnitt(s, Glocke.TERMIN, "📅  TERMINE (NÄCHSTE 7 TAGE)");
        boolean leer = true;
        for (Glocke.Eintrag e : s.eintraege) if (Glocke.status(this, e).isEmpty()) leer = false;
        if (leer) {
            TextView t = Ui.text(this, s.abgerufen == 0 ? "Wird geladen …"
                    : gesehene.isEmpty() ? "Keine Neuigkeiten 🎉" : "Nichts Neues – nur Gesehenes (oben)", 17, Ui.GRAU, false);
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
            if (!Glocke.status(this, e).isEmpty()) continue; // erledigt oder gesehen (dann nur im Zähler)
            if (erster) {
                TextView k = Ui.text(this, titel, 13, Ui.PRIMAER, true);
                k.setPadding(Ui.dp(this, 6), Ui.dp(this, 16), 0, Ui.dp(this, 4));
                inhalt.addView(k);
                erster = false;
            }
            inhalt.addView(karte(e));
        }
    }

    /** „👁 3 gesehen – noch offen“: Zähler für weggewischte Meldungen, antippen klappt sie auf. */
    private void zaehler(java.util.List<Glocke.Eintrag> gesehene) {
        int n = gesehene.size();
        TextView z = Ui.text(this, "👁  " + n + " gesehen – noch offen   " + (gesehenAuf ? "▾" : "▸"), 15, 0xFFB26A00, true);
        int p = Ui.dp(this, 12);
        z.setPadding(p, p, p, p);
        z.setBackground(Ui.rounded(BEARBEITUNG, BEARBEITUNG_RAND, Ui.dp(this, 10), Ui.dp(this, 2)));
        z.setOnClickListener(v -> { gesehenAuf = !gesehenAuf; zeigen(zuletzt); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        inhalt.addView(z, lp);
        if (!gesehenAuf) return;
        for (Glocke.Eintrag e : gesehene) inhalt.addView(karte(e));
    }

    private View karte(Glocke.Eintrag e) {
        boolean termin = Glocke.TERMIN.equals(e.art);
        String status = Glocke.status(this, e);
        boolean inArbeit = Glocke.GESEHEN.equals(status);
        boolean neu = !termin && !inArbeit && (e.zeit > vorherGesehen || e.zeit == 0);
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        k.setPadding(p, p, p, p);
        k.setBackground(inArbeit ? Ui.rounded(BEARBEITUNG, BEARBEITUNG_RAND, Ui.dp(this, 10), Ui.dp(this, 2))
                : Ui.rounded(Ui.WEISS, neu ? Ui.AKZENT : Ui.LINIE, Ui.dp(this, 10), Ui.dp(this, neu ? 2 : 1)));
        TextView t = Ui.text(this, e.titel, 16, Ui.DUNKEL, true);
        k.addView(t);
        if (!e.text.isEmpty()) k.addView(Ui.text(this, e.text, 14, Ui.GRAU, false));
        if (termin) k.addView(Ui.text(this, Glocke.terminZeit(e), 13, Ui.PRIMAER, true));
        else if (e.zeit > 0) k.addView(Ui.text(this, (inArbeit ? "👁 gesehen · " : neu ? "● neu · " : "") + zeit(e.zeit), 12,
                inArbeit ? 0xFFB26A00 : neu ? Ui.AKZENT : Ui.GRAU, neu || inArbeit));
        if (alsAufgabe(e)) {
            TextView auf = Ui.text(this, "📋 Als Aufgabe", 14, Ui.BLAU, true);
            auf.setGravity(Gravity.CENTER);
            auf.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            auf.setBackground(Ui.rounded(Ui.WEISS, Ui.BLAU, Ui.dp(this, 18), Ui.dp(this, 2)));
            auf.setOnClickListener(v -> aufgabeAus(e));
            LinearLayout.LayoutParams la = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 36));
            la.topMargin = Ui.dp(this, 8);
            k.addView(auf, la);
            k.setOnLongClickListener(v -> { aufgabeAus(e); return true; });
        }
        k.setOnClickListener(v -> oeffnen(e));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        k.setLayoutParams(lp);
        if (Glocke.FREIGABE.equals(e.art)) return k; // Freigaben verschwinden von selbst, wenn sie entschieden sind
        if (Glocke.konflikt(e)) return k; // „zwei Stände“ verschwindet erst, wenn der Konflikt geklärt ist
        return new WischKarte(this, k, "✓  Erledigt", inArbeit ? "↺  Wieder neu" : "👁  Gesehen",
                rechts -> statusSetzen(e, rechts ? Glocke.ERLEDIGT : inArbeit ? "" : Glocke.GESEHEN));
    }

    /** „📋 Als Aufgabe“ nur bei Erwähnungen und E-Mails (nicht Freigaben, Termine, Team-Änderungen). */
    static boolean alsAufgabe(Glocke.Eintrag e) { return Glocke.ERWAEHNUNG.equals(e.art) || Glocke.MAIL.equals(e.art); }

    void aufgabeAus(Glocke.Eintrag e) {
        NachrichtAufgabe.dialog(this, NachrichtAufgabe.aus(e), () -> statusSetzen(e, Glocke.ERLEDIGT));
    }

    void statusSetzen(Glocke.Eintrag e, String s) {
        Glocke.setzeStatus(this, Glocke.schluessel(e), s);
        Glocke.statusSpaeterAbgleichen(this);
        if (Glocke.ERLEDIGT.equals(s)) Toast.makeText(this, "✓ Erledigt – zurückholen über ⋮", Toast.LENGTH_SHORT).show();
        else if (Glocke.GESEHEN.equals(s)) Toast.makeText(this, "👁 Gesehen – bleibt oben im Zähler", Toast.LENGTH_SHORT).show();
        MaterialWidget.datenGeaendert(this);
        Erinnerung.aktualisieren(this);
        zeigen(zuletzt != null ? zuletzt : Glocke.gespeichert(this));
    }

    static String zeit(long t) {
        SimpleDateFormat tag = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        String heute = tag.format(new Date());
        String d = tag.format(new Date(t));
        return (d.equals(heute) ? "heute" : d) + " " + new SimpleDateFormat("HH:mm", Locale.GERMANY).format(new Date(t)) + " Uhr";
    }

    private void oeffnen(Glocke.Eintrag e) {
        if (e.link.startsWith(Glocke.FREIGABE_LINK)) {
            String id = e.link.substring(Glocke.FREIGABE_LINK.length());
            if (e.id.startsWith("fa:")) { // Antwort auf meine Anfrage angesehen → Ablauf abgeschlossen, raus aus der Glocke
                Glocke.freigabeFertig(this, e);
                Glocke.statusSpaeterAbgleichen(this);
                MaterialWidget.datenGeaendert(this);
                zeigen(zuletzt != null ? zuletzt : Glocke.gespeichert(this));
            }
            Freigabe f = Freigabe.ausArchiv(this, id);
            if (f != null && Freigabe.OFFEN.equals(f.status) && TeamsKonto.meineId(this).equalsIgnoreCase(f.anId))
                FreigabeUi.entscheiden(this, f, this::aktualisieren);
            else startActivity(new Intent(this, FreigabenActivity.class).putExtra(FreigabenActivity.EXTRA_ID, id));
            return;
        }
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
