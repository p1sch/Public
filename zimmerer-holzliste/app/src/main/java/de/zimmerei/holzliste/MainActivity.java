package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Startbildschirm: Übersicht aller gespeicherten Materiallisten. */
public class MainActivity extends Activity {

    private final List<Holzliste> listen = new ArrayList<>();
    /** Einträge der Liste: Holzliste oder String (Zwischenüberschrift). */
    private final List<Object> eintraege = new ArrayList<>();
    private BaseAdapter adapter;
    private TextView leer;
    private TextView stempel;
    private TextView teamsKnopf, outlookKnopf, chatKnopf;
    /** Großer Knopf unten: 💬 Chat (oder „＋ Neue Baustelle“, wenn der Chat-Knopf ausgeschaltet ist). */
    private Button gross;
    private LinearLayout knopfZeile;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (App.datei(this).exists()) { // beim letzten Mal abgestürzt → erst den Fehlerbericht zeigen
            startActivity(new Intent(this, AbsturzActivity.class));
            finish();
            return;
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.HINTERGRUND);

        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setClipToPadding(false);
        int p = Ui.dp(this, 10);
        lv.setPadding(p, p, p, p);
        adapter = new Adapter();
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((parent, v, pos, id) -> {
            if (eintraege.get(pos) instanceof Holzliste) oeffnen((Holzliste) eintraege.get(pos), false);
        });
        lv.setOnItemLongClickListener((parent, v, pos, id) -> {
            if (eintraege.get(pos) instanceof Holzliste) aktionen((Holzliste) eintraege.get(pos));
            return true;
        });

        leer = Ui.text(this, LEER_TEXT, 16, Ui.GRAU, false);
        leer.setGravity(Gravity.CENTER);
        leer.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), 0);

        // Kleine Knöpfe in einer Zeile: Stunden und Teams (in den Einstellungen ein-/ausblendbar)
        knopfZeile = new LinearLayout(this);
        knopfZeile.setOrientation(LinearLayout.HORIZONTAL);
        stempel = Ui.text(this, "", 15, Ui.PRIMAER, true);
        stempel.setGravity(Gravity.CENTER);
        stempel.setSingleLine(true);
        stempel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        stempel.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        stempel.setOnClickListener(v -> startActivity(new Intent(this, ZeitActivity.class)));
        teamsKnopf = Ui.text(this, "", 15, Ui.BLAU, true);
        teamsKnopf.setGravity(Gravity.CENTER);
        teamsKnopf.setSingleLine(true);
        teamsKnopf.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        teamsKnopf.setBackground(Ui.rounded(Ui.WEISS, Ui.BLAU, Ui.dp(this, 10), Ui.dp(this, 2)));
        teamsKnopf.setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
        outlookKnopf = Ui.text(this, "📧 Outlook", 15, OUTLOOK_BLAU, true);
        outlookKnopf.setGravity(Gravity.CENTER);
        outlookKnopf.setSingleLine(true);
        outlookKnopf.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        outlookKnopf.setBackground(Ui.rounded(Ui.WEISS, OUTLOOK_BLAU, Ui.dp(this, 10), Ui.dp(this, 2)));
        outlookKnopf.setOnClickListener(v -> outlookOeffnen());
        // Kleiner Knopf oben: ＋ Neue Baustelle (der Chat ist unten groß)
        chatKnopf = Ui.text(this, "＋ Baustelle", 15, Ui.AKZENT, true);
        chatKnopf.setGravity(Gravity.CENTER);
        chatKnopf.setSingleLine(true);
        chatKnopf.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        chatKnopf.setBackground(Ui.rounded(Ui.WEISS, Ui.AKZENT, Ui.dp(this, 10), Ui.dp(this, 2)));
        chatKnopf.setOnClickListener(v -> neueBaustelleWaehlen());
        LinearLayout.LayoutParams lpK1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1);
        LinearLayout.LayoutParams lpK2 = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1);
        LinearLayout.LayoutParams lpK3 = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1);
        knopfZeile.addView(stempel, lpK1);
        knopfZeile.addView(teamsKnopf, lpK2);
        knopfZeile.addView(outlookKnopf, lpK3);
        knopfZeile.addView(chatKnopf, new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1));
        LinearLayout.LayoutParams lpZ = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpZ.setMargins(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), 0);
        root.addView(knopfZeile, lpZ);

        // 🔍 Suche + ⇅ Sortieren
        String[] sortWerte = {Einstellungen.SORT_GEAENDERT, Einstellungen.SORT_NAME, Einstellungen.SORT_DATUM};
        int[] sortIdx = {0};
        for (int i = 0; i < sortWerte.length; i++) if (sortWerte[i].equals(Einstellungen.sortierung(this))) sortIdx[0] = i;
        LinearLayout such = Suchleiste.bauen(this, "Baustelle suchen …",
                new String[]{"Zuletzt geändert zuerst", "Nach Name (A–Z)", "Nach Datum (neueste zuerst)"}, sortIdx,
                s -> { suche = s; listeNeu(); },
                () -> { Einstellungen.setze(this, Einstellungen.SORTIERUNG, sortWerte[sortIdx[0]]); sortieren(); listeNeu(); });
        LinearLayout.LayoutParams lpS = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpS.setMargins(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), 0);
        root.addView(such, lpS);

        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        frame.addView(lv);
        frame.addView(leer, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(frame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Großer Knopf unten: 💬 Chat (wird oft gebraucht) – grün gefüllt, mit Zahl neuer Nachrichten
        gross = new Button(this);
        gross.setAllCaps(false);
        gross.setTextSize(19);
        gross.setTypeface(Typeface.DEFAULT_BOLD);
        gross.setTextColor(Ui.WEISS);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 58));
        lp.setMargins(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 14));
        root.addView(gross, lp);

        setContentView(root);
        setTitle("Meine Baustellen");
    }

    @Override
    protected void onResume() {
        super.onResume();
        listen.clear();
        listen.addAll(Storage.alle(this));
        sortieren();
        listeNeu();
        knoepfeAnzeigen();
        glockeAbrufen();
        erinnerungEinrichten();
        if (Einstellungen.teamsAutomatisch(this)) TeamSync.anstossen(this); // offene Änderungen und Postausgang ins Team
    }

    private void knoepfeAnzeigen() {
        boolean st = Einstellungen.startStunden(this), tm = Einstellungen.startTeams(this), ol = Einstellungen.startOutlook(this),
                ch = Einstellungen.startChat(this);
        stempel.setVisibility(st ? View.VISIBLE : View.GONE);
        teamsKnopf.setVisibility(tm ? View.VISIBLE : View.GONE);
        outlookKnopf.setVisibility(ol ? View.VISIBLE : View.GONE);
        ((LinearLayout.LayoutParams) teamsKnopf.getLayoutParams()).setMarginStart(st ? Ui.dp(this, anzahlKnoepfe() >= 4 ? 6 : 8) : 0);
        ((LinearLayout.LayoutParams) outlookKnopf.getLayoutParams()).setMarginStart(st || tm ? Ui.dp(this, anzahlKnoepfe() >= 4 ? 6 : 8) : 0);
        chatKnopf.setVisibility(ch ? View.VISIBLE : View.GONE);
        ((LinearLayout.LayoutParams) chatKnopf.getLayoutParams()).setMarginStart(st || tm || ol ? Ui.dp(this, 6) : 0);
        chatKnopfAnzeigen();
        // Bei vier Knöpfen etwas kleiner, damit alles in eine Zeile passt
        int anzahl = (st ? 1 : 0) + (tm ? 1 : 0) + (ol ? 1 : 0) + (ch ? 1 : 0);
        for (TextView t : new TextView[]{stempel, teamsKnopf, outlookKnopf, chatKnopf}) {
            t.setTextSize(anzahl >= 4 ? 13 : 15);
            int pad = Ui.dp(this, anzahl >= 4 ? 2 : (t == chatKnopf ? 6 : 10));
            t.setPadding(pad, 0, pad, 0);
        }
        knopfZeile.setVisibility(st || tm || ol || ch ? View.VISIBLE : View.GONE);
        if (st) stempelAnzeigen();
        if (tm) teamsKnopf.setText(TeamsKonto.angemeldet(this) ? "👥 Teams ✓" : "👥 Teams");
    }

    static final int OUTLOOK_BLAU = 0xFF0F6CBD;
    static final String OUTLOOK_PAKET = "com.microsoft.office.outlook";

    /** Öffnet die Outlook-App; ist sie nicht installiert: Play Store oder Outlook im Browser. */
    private void outlookOeffnen() {
        Intent app = getPackageManager().getLaunchIntentForPackage(OUTLOOK_PAKET);
        if (app != null) {
            try { startActivity(app); return; } catch (Exception ignored) {}
        }
        new AlertDialog.Builder(this).setTitle("📧 Outlook ist nicht installiert")
                .setMessage("Die Outlook-App wurde auf diesem Handy nicht gefunden.")
                .setPositiveButton("Im Play Store installieren", (d, w) -> link("market://details?id=" + OUTLOOK_PAKET,
                        "https://play.google.com/store/apps/details?id=" + OUTLOOK_PAKET))
                .setNeutralButton("Im Browser öffnen", (d, w) -> link("https://outlook.office.com/mail/", null))
                .setNegativeButton("Abbrechen", null).show();
    }

    private void link(String url, String ersatz) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Exception e) {
            if (ersatz != null) link(ersatz, null);
            else android.widget.Toast.makeText(this, url, android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void stempelAnzeigen() {
        java.util.List<Zeiteintrag> z = Zeiten.alle(this);
        Zeiteintrag lauf = Zeiten.laufend(z);
        long jetzt = ZeitActivity.jetzt();
        long t0 = ZeitActivity.tagesStart(jetzt);
        int heute = Zeiten.summeMin(Zeiten.zeitraum(z, t0, Zeiten.plusTage(t0, 1), null), jetzt);
        int farbe = lauf == null ? Ui.PRIMAER : lauf.inPause() ? Ui.AKZENT : Ui.GRUEN;
        stempel.setText(lauf == null ? "⏱ " + Zeiten.hMin(heute)
                : lauf.inPause() ? "☕ Pause" : "● seit " + Zeiten.uhr(lauf.start));
        stempel.setTextColor(farbe);
        stempel.setBackground(Ui.rounded(Ui.WEISS, farbe, Ui.dp(this, 10), Ui.dp(this, 2)));
    }

    /** Sortierung laut Einstellungen. */
    private void sortieren() {
        String art = Einstellungen.sortierung(this);
        if (Einstellungen.SORT_NAME.equals(art)) {
            java.text.Collator c = java.text.Collator.getInstance(Locale.GERMANY);
            listen.sort((a, b) -> c.compare(a.titel(), b.titel()));
        } else if (Einstellungen.SORT_DATUM.equals(art)) {
            listen.sort((a, b) -> Long.compare(datumWert(b), datumWert(a)));
        } else {
            listen.sort((a, b) -> Long.compare(b.geaendert, a.geaendert));
        }
    }

    private static long datumWert(Holzliste h) {
        try {
            Date d = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).parse(h.datum == null ? "" : h.datum.trim());
            return d == null ? 0 : d.getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Team-Baustellen zuerst (im Vordergrund), danach die Baustellen nur auf dem Handy. */
    private String suche = "";
    private static final String LEER_TEXT = "Noch keine Baustelle angelegt.\n\nTippe unten auf  „＋ Neue Baustelle“ –\nleer, aus einer Arbeitsanweisung (PDF) oder aus einem Microsoft Team.\n\nJede Baustelle hat Material, Werkzeug und Aufgaben.";

    /** Nach Suche/Sortierung/Favorit neu zeichnen. */
    private void listeNeu() {
        eintraegeAufbauen();
        adapter.notifyDataSetChanged();
        leer.setText(listen.isEmpty() ? (Einstellungen.startChat(this) ? LEER_TEXT.replace("unten auf  „＋ Neue Baustelle“", "oben auf  „＋ Baustelle“") : LEER_TEXT) : "Keine Baustelle passt zu „" + suche.trim() + "“");
        leer.setVisibility(eintraege.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void eintraegeAufbauen() {
        eintraege.clear();
        java.util.Set<String> fav = Suchleiste.favoriten(this, Suchleiste.BAUSTELLEN);
        List<Holzliste> stern = new ArrayList<>(), team = new ArrayList<>(), handy = new ArrayList<>();
        for (Holzliste h : listen) {
            if (!Suchleiste.passt(suche, h.titel(), h.kunde, h.bauteil, h.teamName, h.datum)) continue;
            (fav.contains(h.id) ? stern : TeamSync.verknuepft(h) ? team : handy).add(h);
        }
        if (!stern.isEmpty()) { eintraege.add("⭐  FAVORITEN"); eintraege.addAll(stern); }
        if (!team.isEmpty()) {
            eintraege.add("👥  AUS MEINEN TEAMS");
            eintraege.addAll(team);
        }
        if (!handy.isEmpty() && (!team.isEmpty() || !stern.isEmpty())) eintraege.add("📱  NUR AUF DEM HANDY");
        eintraege.addAll(handy);
    }

    /** „＋ Neue Baustelle“: leer, aus PDF oder aus einem Microsoft Team. */
    private void neueBaustelleWaehlen() {
        String[][] items = {
                {"📄", "Aus Arbeitsanweisung (PDF)", "Überschriften, Material und Werkzeug aus der PDF vorschlagen lassen"},
                {"👥", "Aus einem Microsoft Team", "Baustelle aus dem Team laden oder für ein Team anlegen"},
                {"✏️", "Leer anlegen", "Projekt, Kunde und Datum selbst eintragen"}};
        BaseAdapter ad = new BaseAdapter() {
            @Override public int getCount() { return items.length; }
            @Override public Object getItem(int i) { return items[i]; }
            @Override public long getItemId(int i) { return i; }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                LinearLayout l = new LinearLayout(MainActivity.this);
                l.setOrientation(LinearLayout.HORIZONTAL);
                l.setGravity(Gravity.CENTER_VERTICAL);
                int pd = Ui.dp(MainActivity.this, 12);
                l.setPadding(Ui.dp(MainActivity.this, 20), pd, pd, pd);
                TextView sym = Ui.text(MainActivity.this, items[i][0], 28, Ui.PRIMAER, false);
                sym.setGravity(Gravity.CENTER);
                l.addView(sym, new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 48), ViewGroup.LayoutParams.WRAP_CONTENT));
                LinearLayout t = new LinearLayout(MainActivity.this);
                t.setOrientation(LinearLayout.VERTICAL);
                t.setPadding(Ui.dp(MainActivity.this, 12), 0, 0, 0);
                t.addView(Ui.text(MainActivity.this, items[i][1], 18, Ui.TEXT, true));
                t.addView(Ui.text(MainActivity.this, items[i][2], 14, Ui.GRAU, false));
                l.addView(t);
                return l;
            }
        };
        new AlertDialog.Builder(this).setTitle("Neue Baustelle")
                .setAdapter(ad, (d, w) -> {
                    if (w == 0) neueListe(true);
                    else if (w == 1) startActivity(new Intent(this, TeamsActivity.class));
                    else neueListe(false);
                })
                .setNegativeButton("Abbrechen", null).show();
    }

    private void neueListe(boolean ausAw) {
        Holzliste h = new Holzliste();
        h.datum = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(new Date());
        h.bearbeiter = getSharedPreferences("einstellungen", MODE_PRIVATE).getString("bearbeiter", "");
        Storage.speichern(this, h);
        Intent i = new Intent(this, BaustelleActivity.class);
        i.putExtra(BaustelleActivity.EXTRA_ID, h.id);
        i.putExtra(BaustelleActivity.EXTRA_NEU, true);
        i.putExtra(BaustelleActivity.EXTRA_AW, ausAw);
        startActivity(i);
    }

    private void oeffnen(Holzliste h, boolean neu) {
        Intent i = new Intent(this, BaustelleActivity.class);
        i.putExtra(BaustelleActivity.EXTRA_ID, h.id);
        i.putExtra(BaustelleActivity.EXTRA_NEU, neu);
        startActivity(i);
    }

    private void aktionen(Holzliste h) {
        new AlertDialog.Builder(this).setTitle(h.titel())
                .setItems(new String[]{"Öffnen", Suchleiste.istFavorit(this, Suchleiste.BAUSTELLEN, h.id) ? "☆ Favorit entfernen" : "⭐ Als Favorit oben anpinnen",
                        "Kopieren (als Vorlage)", "Löschen"}, (d, w) -> {
                    if (w == 1) { Suchleiste.umschalten(this, Suchleiste.BAUSTELLEN, h.id); listeNeu(); return; }
                    if (w > 1) w--;
                    if (w == 0) oeffnen(h, false);
                    else if (w == 1) { Storage.duplizieren(this, h); onResume(); }
                    else new AlertDialog.Builder(this).setMessage("Baustelle „" + h.titel() + "“ wirklich löschen?")
                                .setPositiveButton("Löschen", (x, y) -> { Storage.loeschen(this, h.id); onResume(); })
                                .setNegativeButton("Abbrechen", null).show();
                }).show();
    }

    private long glockeZuletzt;

    /** Glocke im Hintergrund aktualisieren (höchstens alle 2 Minuten), danach die Zahl oben neu zeichnen. */
    private int anzahlKnoepfe() {
        return (Einstellungen.startStunden(this) ? 1 : 0) + (Einstellungen.startTeams(this) ? 1 : 0)
                + (Einstellungen.startOutlook(this) ? 1 : 0) + (Einstellungen.startChat(this) ? 1 : 0);
    }

    static final int CHAT_GRUEN = 0xFF128C7E, CHAT_GRUEN_DUNKEL = 0xFF075E54;

    /** „💬 Chat“ – mit Zahl der ungelesenen Nachrichten grün gefüllt. */
    void chatKnopfAnzeigen() {
        if (!Einstellungen.startChat(this)) { // Chat-Knopf aus: unten wieder „＋ Neue Baustelle“
            gross.setText("＋  Neue Baustelle");
            gross.setBackground(Ui.rounded(Ui.AKZENT, 0, Ui.dp(this, 12), 0));
            gross.setOnClickListener(v -> neueBaustelleWaehlen());
            return;
        }
        int n = Chat.eingerichtet(this) ? Chat.ungelesen(this) : 0;
        gross.setText(n > 0 ? "💬  Chat   ·   " + (n > 99 ? "99+" : n) + " neu" : "💬  Chat");
        gross.setBackground(Ui.rounded(n > 0 ? CHAT_GRUEN_DUNKEL : CHAT_GRUEN, 0, Ui.dp(this, 12), 0));
        gross.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
    }

    /** 🔁 Erinnerungston: Hintergrund-Takt planen und (Android 13+) einmal um Erlaubnis für Benachrichtigungen fragen. */
    private void erinnerungEinrichten() {
        try {
            erinnerungEinrichtenSicher();
        } catch (Throwable e) { // darf die Startseite nie lahmlegen
            android.util.Log.e("Materialliste", "Erinnerung", e);
        }
    }

    private void erinnerungEinrichtenSicher() {
        StundenErinnerung.planen(this);
        if (!Erinnerung.aktiv(this) && !Einstellungen.stundenErinnerung(this)) return;
        if (Erinnerung.aktiv(this)) WidgetJob.planen(this);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                && !Einstellungen.prefs(this).getBoolean("benachrichtigung_gefragt", false)) {
            Einstellungen.prefs(this).edit().putBoolean("benachrichtigung_gefragt", true).apply();
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 77);
        }
    }

    private void glockeAbrufen() {
        invalidateOptionsMenu();
        if (!Einstellungen.glocke(this) || System.currentTimeMillis() - glockeZuletzt < 120_000) return;
        if (!TeamsKonto.angemeldet(this) && !Einstellungen.glockeAenderungen(this)) return;
        glockeZuletzt = System.currentTimeMillis();
        new Thread(() -> {
            try { Glocke.abrufen(this); } catch (Throwable e) { android.util.Log.e("Materialliste", "Glocke", e); }
            runOnUiThread(() -> { if (!isFinishing()) { invalidateOptionsMenu(); chatKnopfAnzeigen(); } });
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        if (Einstellungen.glocke(this)) {
            int n = Glocke.neu(this);
            menu.add(0, 9, 0, n > 0 ? "🔔 " + n : "🔔").setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
        }
        menu.add(0, 4, 0, "⚙️ Einstellungen");
        menu.add(0, 1, 1, "Artikellisten (Inventar / DATANORM) …");
        menu.add(0, 2, 2, "⏱ Stunden / Zeiterfassung");
        menu.add(0, 3, 3, "📥 Baustelle aus Datei laden (vom PC) …");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == 4) { startActivity(new Intent(this, EinstellungenActivity.class)); return true; }
        if (item.getItemId() == 9) { startActivity(new Intent(this, GlockeActivity.class)); return true; }
        if (item.getItemId() == 1) { KatalogAuswahl.verwalten(this); return true; }
        if (item.getItemId() == 2) { startActivity(new Intent(this, ZeitActivity.class)); return true; }
        if (item.getItemId() == 3) { DateiAustausch.dateiWaehlen(this); return true; }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (DateiAustausch.onActivityResult(this, req, res, data, h -> oeffnen(h, false))) return;
        KatalogAuswahl.onActivityResult(this, req, res, data);
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return eintraege.size(); }
        @Override public Object getItem(int i) { return eintraege.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int i) { return eintraege.get(i) instanceof String ? 1 : 0; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int i) { return !(eintraege.get(i) instanceof String); }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            if (eintraege.get(i) instanceof String) {
                TextView t = Ui.text(MainActivity.this, (String) eintraege.get(i), 13, Ui.PRIMAER, true);
                t.setPadding(Ui.dp(MainActivity.this, 6), Ui.dp(MainActivity.this, i == 0 ? 4 : 14), 0, Ui.dp(MainActivity.this, 2));
                return t;
            }
            Holzliste h = (Holzliste) eintraege.get(i);
            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int p = Ui.dp(MainActivity.this, 14);
            card.setPadding(p, p, p, p);
            card.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(MainActivity.this, 10), 1));

            LinearLayout left = new LinearLayout(MainActivity.this);
            left.setOrientation(LinearLayout.VERTICAL);
            TextView t = Ui.text(MainActivity.this, h.titel(), 18, Ui.DUNKEL, true);
            StringBuilder sub = new StringBuilder();
            if (h.kunde != null && !h.kunde.isEmpty()) sub.append(h.kunde);
            if (h.bauteil != null && !h.bauteil.isEmpty()) sub.append(sub.length() > 0 ? " · " : "").append(h.bauteil);
            if (h.datum != null && !h.datum.isEmpty()) sub.append(sub.length() > 0 ? " · " : "").append(h.datum);
            TextView s = Ui.text(MainActivity.this, sub.toString(), 13, Ui.GRAU, false);
            TextView g = Ui.text(MainActivity.this, "geändert " + DateFormat.format("dd.MM.yyyy HH:mm", h.geaendert), 11, Ui.GRAU, false);
            left.addView(t);
            if (sub.length() > 0) left.addView(s);
            if (TeamSync.verknuepft(h)) {
                TextView tm = Ui.text(MainActivity.this, "👥 " + h.teamName + "  ·  " + TeamSync.statusText(MainActivity.this, h), 13,
                        TeamSync.konflikt(MainActivity.this, h.id) ? Ui.AKZENT : Ui.BLAU, true);
                tm.setPadding(0, Ui.dp(MainActivity.this, 3), 0, 0);
                left.addView(tm);
            }
            StringBuilder stand = new StringBuilder();
            if (!h.werkzeug.isEmpty()) stand.append("🔧 ").append(h.anzahlEingepackt()).append("/").append(h.werkzeug.size()).append(" dabei");
            if (!h.aufgaben.isEmpty()) stand.append(stand.length() > 0 ? "   " : "").append("✅ ").append(h.anzahlErledigt()).append("/")
                    .append(h.aufgaben.size()).append(" erledigt");
            if (stand.length() > 0) {
                TextView st = Ui.text(MainActivity.this, stand.toString(), 13, Ui.PRIMAER, true);
                st.setPadding(0, Ui.dp(MainActivity.this, 3), 0, Ui.dp(MainActivity.this, 1));
                left.addView(st);
            }
            left.addView(g);
            card.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout right = new LinearLayout(MainActivity.this);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);
            // Rechts nur das Wichtige: ● neu (Änderungen anderer) und offene Aufgaben – keine m³/€ mehr
            int neu = Stempel.anzahlNeu(MainActivity.this, h);
            if (neu > 0) {
                TextView a = Ui.text(MainActivity.this, "● " + neu + " neu", 13, Ui.WEISS, true);
                a.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 3), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 3));
                a.setBackground(Ui.rounded(Ui.AKZENT, 0, Ui.dp(MainActivity.this, 10), 0));
                right.addView(a);
            }
            int offen = h.aufgaben.size() - h.anzahlErledigt();
            if (!h.aufgaben.isEmpty()) {
                TextView t2 = Ui.text(MainActivity.this, offen == 0 ? "✓ alles erledigt" : "✅ " + offen + " offen", 13, offen == 0 ? Ui.GRUEN : Ui.PRIMAER, true);
                t2.setGravity(Gravity.END);
                t2.setPadding(0, Ui.dp(MainActivity.this, neu > 0 ? 4 : 0), 0, 0);
                right.addView(t2);
            }
            card.addView(right);
            boolean fav = Suchleiste.istFavorit(MainActivity.this, Suchleiste.BAUSTELLEN, h.id);
            card.addView(Suchleiste.stern(MainActivity.this, fav, () -> { Suchleiste.umschalten(MainActivity.this, Suchleiste.BAUSTELLEN, h.id); listeNeu(); }));

            LinearLayout wrap = new LinearLayout(MainActivity.this);
            wrap.setPadding(0, Ui.dp(MainActivity.this, 4), 0, Ui.dp(MainActivity.this, 4));
            wrap.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return wrap;
        }
    }
}
