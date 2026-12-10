package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Baustellen-Übersicht: die Mitte der App. Oben die Kopfdaten, darunter große Kacheln –
 * jeder Ast (Material, Werkzeug, Aufgaben, Arbeitsanweisung …) hat seine eigene Seite.
 */
public class BaustelleActivity extends Activity {

    public static final String EXTRA_ID = EditorActivity.EXTRA_ID;
    public static final String EXTRA_NEU = EditorActivity.EXTRA_NEU;
    public static final String EXTRA_AW = EditorActivity.EXTRA_AW;

    private Holzliste liste;
    private LinearLayout inhalt;
    /** Nur nach der Rückkehr aus einem Ast neu laden (nicht nach der PDF-Auswahl – deren Dialog hält die Liste). */
    private boolean astOffen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        liste = Storage.laden(this, getIntent().getStringExtra(EXTRA_ID));
        if (liste == null) {
            Toast.makeText(this, "Baustelle nicht gefunden", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.HINTERGRUND);
        inhalt = new LinearLayout(this);
        inhalt.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        inhalt.setPadding(p, p, p, p);
        sv.addView(inhalt);
        setContentView(sv);
        render();
        if (TeamSync.verknuepft(liste) && Einstellungen.teamsAutomatisch(this)) teamAbgleich(true);
        if (state == null && getIntent().getBooleanExtra(EXTRA_AW, false)) AwImport.starten(this, 0, liste, this::speichern);
        else if (state == null && getIntent().getBooleanExtra(EXTRA_NEU, false)) EditorActivity.kopfdatenDialog(this, liste, this::speichern);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Nach der Rückkehr aus einem Ast neu laden – dort wurde ggf. geändert. Sonst nur, wenn die Baustelle
        // inzwischen woanders gespeichert wurde (z. B. Aufgabe aus dem Team-Chat), damit der alte Stand hier
        // beim nächsten Speichern nichts überschreibt.
        Fotos.hochladenImHintergrund(this, () -> { if (!isFinishing()) render(); });
        Holzliste neu = liste == null ? null : Storage.laden(this, liste.id);
        boolean anders = neu != null && neu.geaendert != liste.geaendert;
        if (astOffen || anders) {
            astOffen = false;
            if (neu != null) liste = neu;
            render();
        }
        AwImport.abgleichen(this, liste, this::speichern); // Arbeitsanweisung: fürs Team hochladen bzw. vom Team holen
    }

    private void speichern() {
        try {
            Storage.speichern(this, liste);
        } catch (RuntimeException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
        render();
    }

    // ================================================================ Darstellung

    void render() {
        setTitle("Baustelle");
        inhalt.removeAllViews();
        inhalt.addView(kopf());
        if (TeamSync.verknuepft(liste) && liste.teamKanal != null && !liste.teamKanal.isEmpty()) {
            // 💬 Team-Chat der Baustelle – ganz oben
            TextView chat = Ui.text(this, "💬  Team-Chat · " + liste.teamName, 17, Ui.WEISS, true);
            chat.setGravity(Gravity.CENTER);
            chat.setSingleLine(true);
            chat.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chat.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            chat.setBackground(Ui.rounded(MainActivity.CHAT_GRUEN, 0, Ui.dp(this, 12), 0));
            chat.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)
                    .putExtra(ChatActivity.EXTRA_TEAM, liste.teamId).putExtra(ChatActivity.EXTRA_KANAL, liste.teamKanal)
                    .putExtra(ChatActivity.EXTRA_NAME, liste.teamName)));
            LinearLayout.LayoutParams lc = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 50));
            lc.bottomMargin = Ui.dp(this, 12);
            inhalt.addView(chat, lc);
        }

        // Bereiche: genutzte groß, ungenutzte (leer) klein unten in „Weitere Bereiche“ – siehe Einstellungen.kompakt
        java.util.List<Bereich> b = new java.util.ArrayList<>();
        boolean hatAw = liste.awDatei != null && !liste.awDatei.isEmpty();
        b.add(new Bereich("📄", "Arbeitsanweisung",
                hatAw ? liste.awDatei + (liste.awDatum.isEmpty() ? "" : "\neingelesen am " + liste.awDatum)
                        + (Vorschlaege.anzahl(liste) == 0 ? "" : "\n💡 " + Vorschlaege.anzahl(liste) + " Vorschläge bereit")
                        : Einstellungen.vorschlaegeGetrennt(this) ? "PDF einlesen – Vorschläge für Material und Aufgaben"
                        : "PDF einlesen – füllt Material, Werkzeug und Aufgaben",
                hatAw ? Ui.PRIMAER : Ui.AKZENT, !hatAw, true, hatAw, v -> arbeitsanweisung()));

        // Notiz oben über die ganze Breite – der Anfang soll ohne Antippen lesbar sein
        boolean notiz = liste.notiz != null && !liste.notiz.trim().isEmpty();
        b.add(new Bereich("📝", "Notiz", notiz ? kurz(liste.notiz) : "leer", Ui.LILA, false, true, notiz, v -> notiz()).lesbar());

        int nPos = liste.anzahlPositionen();
        int nW = liste.werkzeug.size(), eW = liste.anzahlEingepackt();
        int nA = liste.aufgaben.size(), eA = liste.anzahlErledigt();
        String neuM = Stempel.neuText(this, liste, Stempel.MATERIAL), neuW = Stempel.neuText(this, liste, Stempel.WERKZEUG),
                neuA = Stempel.neuText(this, liste, Stempel.AUFGABEN);
        b.add(new Bereich("🔧", "Werkzeug",
                mitNeu(neuW, nW == 0 ? "noch leer" : eW == nW ? "✓ alles dabei (" + nW + ")" : eW + " von " + nW + " dabei"),
                Ui.BLAU, !neuW.isEmpty(), false, nW > 0 || !neuW.isEmpty(), v -> ast(EditorActivity.R_WERKZEUG)));
        // Alles erledigt: Aufgaben wandern wieder klein nach unten, mit ☑️ und „alle erledigt“
        boolean aFertig = nA > 0 && eA == nA && neuA.isEmpty();
        b.add(new Bereich(aFertig ? "☑️" : "✅", "Aufgaben", mitNeu(neuA,
                (nA == 0 ? "noch leer" : eA == nA ? "✓ alles erledigt (" + nA + ")" : eA + " von " + nA + " erledigt")
                        + (AufgabenAnsicht.anzahlHeute(liste, false) == 0 ? "" : "\n☀️ heute " + AufgabenAnsicht.anzahlHeute(liste, true)
                        + "/" + AufgabenAnsicht.anzahlHeute(liste, false))),
                Ui.GRUEN, !neuA.isEmpty(), false, (nA > 0 && !aFertig) || !neuA.isEmpty(), v -> ast(EditorActivity.R_AUFGABEN))
                .zusatz(aFertig ? "alle erledigt" : null));
        b.add(new Bereich("📦", "Material",
                mitNeu(neuM, nPos == 0 ? "noch leer" : nPos + (nPos == 1 ? " Position" : " Positionen")),
                Ui.HOLZ, !neuM.isEmpty(), false, nPos > 0 || !neuM.isEmpty(), v -> ast(EditorActivity.R_MATERIAL)));

        // Stunden: Zeiterfassung für diese Baustelle
        java.util.List<Zeiteintrag> zeiten = Zeiten.alle(this);
        long jetzt = ZeitActivity.jetzt();
        int min = Zeiten.summeMin(Zeiten.zeitraum(zeiten, Long.MIN_VALUE, Long.MAX_VALUE, liste.id), jetzt);
        Zeiteintrag lauf = Zeiten.laufend(zeiten);
        boolean hier = lauf != null && liste.id.equals(lauf.baustelleId);
        b.add(new Bereich("⏱", "Stunden",
                (min == 0 ? "noch keine Zeiten" : Zeiten.hMin(min) + " auf dieser Baustelle")
                        + (hier ? "\n● läuft gerade" + (lauf.taetigkeit.isEmpty() ? "" : " – " + lauf.taetigkeit)
                        : Einstellungen.stoppuhr(this) ? "\nAntippen: Kommen / Gehen stempeln" : "\nAntippen: Stunden eintragen"),
                // Stunden rücken nicht nach oben, wenn Zeiten eingetragen sind – nur solange die Stoppuhr hier läuft
                Ui.PRIMAER, hier, true, hier, v -> stunden()));

        // Rapport: Tagesbericht mit Stunden, Material, Fotos und Unterschrift des Kunden
        int nR = 0, uR = 0, nD = 0, nAb = 0, offeneMaengel = 0;
        Rapport letzter = null, letzteDoku = null;
        for (Rapport r : liste.rapporte) {
            if (r.istDoku()) { nD++; if (letzteDoku == null || r.tag > letzteDoku.tag) letzteDoku = r; continue; }
            if (r.istAbnahme()) {
                nAb++;
                if (r.mitMaengeln()) for (Rapport.Mangel m : r.maengel) if (!m.erledigt) offeneMaengel++;
                continue;
            }
            nR++;
            if (r.unterschrieben()) uR++;
            if (letzter == null || r.tag > letzter.tag) letzter = r;
        }
        String neuR = Stempel.neuText(this, liste, Stempel.rapport(Rapport.RAPPORT)), neuD = Stempel.neuText(this, liste, Stempel.rapport(Rapport.DOKU)),
                neuAb = Stempel.neuText(this, liste, Stempel.rapport(Rapport.ABNAHME));
        b.add(new Bereich("📋", "Rapport", mitNeu(neuR,
                nR == 0 ? "Tagesbericht mit Stunden, Material, Fotos –\nKunde unterschreibt am Handy"
                        : nR + (nR == 1 ? " Rapport" : " Rapporte") + (uR == nR ? ", alle unterschrieben" : ", " + (nR - uR) + " offen")
                        + "\nzuletzt " + Zeiten.datum(letzter.tag)),
                Ui.AKZENT, !neuR.isEmpty(), true, nR > 0 || !neuR.isEmpty(), v -> dokumente(Rapport.RAPPORT)));
        b.add(new Bereich("📷", "Doku", mitNeu(neuD,
                nD == 0 ? "Bautagebuch mit Fotos" : nD + (nD == 1 ? " Eintrag" : " Einträge") + "\nzuletzt " + Zeiten.datum(letzteDoku.tag)),
                Ui.LILA, !neuD.isEmpty(), false, nD > 0 || !neuD.isEmpty(), v -> dokumente(Rapport.DOKU)));
        b.add(new Bereich("🤝", "Abnahme", mitNeu(neuAb,
                nAb == 0 ? "Protokoll mit Mängeln" : offeneMaengel > 0 ? "⚠ " + offeneMaengel + " offene Mängel"
                        : nAb + (nAb == 1 ? " Abnahme" : " Abnahmen")),
                Ui.GRUEN, offeneMaengel > 0 || !neuAb.isEmpty(), false, nAb > 0 || !neuAb.isEmpty(), v -> dokumente(Rapport.ABNAHME)));
        bereicheZeigen(b, Einstellungen.kompakt(this));

        // Microsoft Teams: ein Team pro Baustelle
        boolean imTeam = TeamSync.verknuepft(liste);
        boolean konflikt = imTeam && TeamSync.konflikt(this, liste.id);
        inhalt.addView(kachel("👥", imTeam ? "Team: " + liste.teamName : "Teams",
                imTeam ? TeamSync.statusText(this, liste) : "Mit einem Microsoft-Teams-Team verknüpfen –\ndann arbeiten alle am selben Stand",
                Ui.BLAU, konflikt, v -> team()), zeile(Ui.dp(this, 18)));

        // Was noch kommt – ehrlich als „später“ gekennzeichnet.
        TextView spaeter = Ui.text(this, "KOMMT SPÄTER", 13, Ui.GRAU, true);
        spaeter.setLetterSpacing(0.05f);
        spaeter.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 6));
        inhalt.addView(spaeter);
        LinearLayout r3 = reihe();
        String[][] bald = {{"📖", "Lexikon"}};
        for (int i = 0; i < bald.length; i++) {
            TextView t = Ui.text(this, bald[i][0] + "\n" + bald[i][1], 14, Ui.GRAU, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            t.setAlpha(0.6f);
            t.setBackground(Ui.rounded(Ui.ZEBRA, Ui.LINIE, Ui.dp(this, 12), Ui.dp(this, 1)));
            String name = bald[i][1];
            t.setOnClickListener(v -> Toast.makeText(this, name + " kommt in einer späteren Version", Toast.LENGTH_SHORT).show());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i < bald.length - 1) lp.setMarginEnd(Ui.dp(this, 8));
            r3.addView(t, lp);
        }
        inhalt.addView(r3, zeile(0));
    }

    /** Ein Bereich der Baustelle (Kachel). „voll“ = ganze Breite, „genutzt“ = schon etwas drin. */
    private static final class Bereich {
        final String symbol, titel, stand; final int farbe; final boolean betont, voll, genutzt; final View.OnClickListener klick;
        /** Stand in dunkler, größerer Schrift und mehr Zeilen (Notiz). */
        boolean lesbar;
        Bereich lesbar() { lesbar = true; return this; }
        /** Zweite Zeile auf dem kleinen Knopf unter „Weitere Bereiche“ (z. B. „alle erledigt“). */
        String zusatz;
        Bereich zusatz(String z) { zusatz = z; return this; }
        Bereich(String symbol, String titel, String stand, int farbe, boolean betont, boolean voll, boolean genutzt, View.OnClickListener klick) {
            this.symbol = symbol; this.titel = titel; this.stand = stand; this.farbe = farbe;
            this.betont = betont; this.voll = voll; this.genutzt = genutzt; this.klick = klick;
        }
    }

    /**
     * Kompakt: nur genutzte Bereiche als große Kacheln (halbe paarweise nebeneinander), alle leeren klein
     * unter „Weitere Bereiche“ – damit auf einer frischen Baustelle nicht alles auf einmal auf einen einprasselt.
     * Nicht kompakt: alle groß wie bisher.
     */
    private void bereicheZeigen(java.util.List<Bereich> alle, boolean kompakt) {
        java.util.List<Bereich> gross = new java.util.ArrayList<>(), klein = new java.util.ArrayList<>();
        // leere Notiz bleibt oben – als schmales Feld statt kleinem Knopf unten
        for (Bereich x : alle) (kompakt && !x.genutzt && !x.lesbar ? klein : gross).add(x);
        LinearLayout offen = null;
        for (Bereich x : gross) {
            if (kompakt && x.lesbar && !x.genutzt) {
                allein(offen); offen = null;
                inhalt.addView(feld(x), zeile(Ui.dp(this, 10)));
                continue;
            }
            View k = kachel(x.symbol, x.titel, x.stand, x.farbe, x.betont, x.klick);
            if (x.lesbar) {
                TextView st = (TextView) ((LinearLayout) ((LinearLayout) k).getChildAt(1)).getChildAt(1);
                st.setTextColor(Ui.TEXT);
                st.setTextSize(16);
                st.setMaxLines(4);
                st.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
            if (x.voll) { allein(offen); offen = null; inhalt.addView(k, zeile(Ui.dp(this, 10))); continue; }
            if (offen == null) {
                offen = reihe();
                offen.addView(k, spalte(true));
                inhalt.addView(offen, zeile(Ui.dp(this, 10)));
            } else {
                offen.addView(k, spalte(false));
                offen = null;
            }
        }
        allein(offen);
        if (klein.isEmpty()) { inhalt.addView(abstand(8)); return; }
        boolean nichtsGenutzt = true;
        for (Bereich x : gross) if (x.genutzt) nichtsGenutzt = false;
        TextView t = Ui.text(this, nichtsGenutzt ? "LOSLEGEN – WAS BRAUCHST DU?" : "WEITERE BEREICHE", 13, Ui.GRAU, true);
        t.setLetterSpacing(0.05f);
        t.setPadding(Ui.dp(this, 4), Ui.dp(this, nichtsGenutzt ? 4 : 8), 0, Ui.dp(this, 6));
        inhalt.addView(t);
        LinearLayout r = null;
        for (int i = 0; i < klein.size(); i++) {
            if (i % 3 == 0) { r = reihe(); r.setBaselineAligned(false); inhalt.addView(r, zeile(Ui.dp(this, 8))); }
            Bereich x = klein.get(i);
            TextView c = Ui.text(this, x.symbol + "\n" + x.titel.replace("Arbeitsanweisung", "Arbeits-\nanweisung")
                    + (x.zusatz == null ? "" : "\n" + x.zusatz), 14, Ui.DUNKEL, true);
            c.setGravity(Gravity.CENTER);
            c.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
            c.setBackground(Ui.rounded(Ui.WEISS, x.farbe, Ui.dp(this, 12), Ui.dp(this, 1)));
            c.setOnClickListener(x.klick);
            c.setMinHeight(Ui.dp(this, 76)); // gleich hoch, auch wenn eine Reihe nur einen Knopf hat
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i % 3 < 2) lp.setMarginEnd(Ui.dp(this, 8));
            r.addView(c, lp);
        }
        for (int i = klein.size() % 3; i > 0 && i < 3; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            if (i < 2) lp.setMarginEnd(Ui.dp(this, 8));
            r.addView(new View(this), lp);
        }
        inhalt.addView(abstand(10));
    }

    /** Schmales Feld für einen leeren Bereich, der trotzdem oben stehen soll (Notiz). */
    private View feld(Bereich x) {
        TextView t = Ui.text(this, x.symbol + "  " + x.titel + " – antippen zum Schreiben", 15, Ui.GRAU, false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setSingleLine(true);
        t.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        t.setMinHeight(Ui.dp(this, 48));
        t.setBackground(Ui.rounded(Ui.WEISS, x.farbe, Ui.dp(this, 12), Ui.dp(this, 1)));
        t.setOnClickListener(x.klick);
        return t;
    }

    /** Halbe Kachel ohne Partner: rechten Abstand weg, damit sie bündig über die ganze Breite geht. */
    private static void allein(LinearLayout reihe) {
        if (reihe == null || reihe.getChildCount() != 1) return;
        View k = reihe.getChildAt(0);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) k.getLayoutParams();
        lp.setMarginEnd(0);
        k.setLayoutParams(lp);
    }

    /** Fester Abstand (eine leere View mit WRAP_CONTENT wäre je nach Messung riesig). */
    private View abstand(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, dp)));
        return v;
    }

    private View kopf() {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        k.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 14));
        k.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(this, 14), Ui.dp(this, 1)));
        String adresse = Objektadresse.von(liste);
        LinearLayout zeile = new LinearLayout(this);
        zeile.setGravity(Gravity.CENTER_VERTICAL);
        int g = Ui.dp(this, 48);
        if (!adresse.isEmpty()) {
            // 📍 oben links: Objektadresse direkt in Google Maps öffnen
            TextView karte = Ui.text(this, "📍", 24, Ui.TEXT, false);
            karte.setGravity(Gravity.CENTER);
            karte.setBackground(Ui.rounded(Ui.SUMME, Ui.LINIE, Ui.dp(this, 12), Ui.dp(this, 1)));
            karte.setContentDescription("Objektadresse in Google Maps öffnen: " + adresse);
            karte.setOnClickListener(v -> {
                android.widget.Toast.makeText(this, "📍 " + adresse, android.widget.Toast.LENGTH_SHORT).show();
                try { startActivity(new Intent(Intent.ACTION_VIEW, Objektadresse.karte(adresse))); }
                catch (android.content.ActivityNotFoundException e) {
                    android.widget.Toast.makeText(this, "Keine Karten-App gefunden", android.widget.Toast.LENGTH_LONG).show();
                }
            });
            LinearLayout.LayoutParams lk = new LinearLayout.LayoutParams(g, g);
            lk.setMarginEnd(Ui.dp(this, 12));
            zeile.addView(karte, lk);
        }
        zeile.addView(Ui.text(this, liste.titel(), 22, Ui.DUNKEL, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        // 📷 oben rechts: Kamera auf, Fotos gehen ins Team nach „Materialliste/Fotos“
        TextView foto = Ui.text(this, "📷", 24, Ui.TEXT, false);
        foto.setGravity(Gravity.CENTER);
        foto.setBackground(Ui.rounded(Ui.SUMME, Ui.LINIE, Ui.dp(this, 12), Ui.dp(this, 1)));
        foto.setContentDescription("Fotos der Baustelle – nochmal 📷 tippen für die Kamera");
        foto.setOnClickListener(v -> fotoVerwaltung());
        LinearLayout.LayoutParams lf = new LinearLayout.LayoutParams(g, g);
        lf.setMarginStart(Ui.dp(this, 12));
        zeile.addView(foto, lf);
        k.addView(zeile);
        StringBuilder info = new StringBuilder();
        anhang(info, liste.kunde);
        anhang(info, liste.bauteil);
        anhang(info, liste.datum);
        TextView t = Ui.text(this, info.length() == 0 ? "✎ Antippen: Projekt, Kunde, Datum eintragen" : info + "   ✎", 15, Ui.GRAU, false);
        t.setPadding(0, Ui.dp(this, 4), 0, 0);
        k.addView(t);
        int warten = Fotos.wartend(this, liste.id);
        if (warten > 0) {
            TextView w = Ui.text(this, "📷 " + warten + (warten == 1 ? " Foto wartet" : " Fotos warten")
                    + " aufs Hochladen (sobald Netz da ist)", 14, Ui.GRAU, false);
            w.setPadding(0, Ui.dp(this, 4), 0, 0);
            k.addView(w);
        }
        k.setOnClickListener(v -> EditorActivity.kopfdatenDialog(this, liste, this::speichern));
        LinearLayout.LayoutParams lp = zeile(Ui.dp(this, 12));
        k.setLayoutParams(lp);
        return k;
    }

    /** „● 2 neu von MM“ vor den Stand setzen (Änderungen anderer seit dem letzten Ansehen). */
    private static String mitNeu(String neu, String stand) { return neu.isEmpty() ? stand : neu + "\n" + stand; }

    /** Große Kachel: Symbol, Name, Stand. Farbiger Rand links zeigt den Ast. */
    private View kachel(String symbol, String titel, String stand, int farbe, boolean betont, View.OnClickListener klick) {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.HORIZONTAL);
        k.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 14);
        k.setPadding(p, p, p, p);
        k.setMinimumHeight(Ui.dp(this, 96));
        k.setBackground(Ui.rounded(betont ? Ui.SUMME : Ui.WEISS, farbe, Ui.dp(this, 14), Ui.dp(this, betont ? 3 : 2)));
        TextView s = Ui.text(this, symbol, 30, Ui.TEXT, false);
        s.setPadding(0, 0, Ui.dp(this, 10), 0);
        k.addView(s);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        TextView n = Ui.text(this, titel, 18, farbe, true);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        txt.addView(n);
        TextView st = Ui.text(this, stand, 14, Ui.GRAU, false);
        st.setMaxLines(3);
        txt.addView(st);
        k.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        k.setOnClickListener(klick);
        return k;
    }

    private LinearLayout reihe() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private LinearLayout.LayoutParams spalte(boolean links) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (links) lp.setMarginEnd(Ui.dp(this, 10));
        return lp;
    }

    private LinearLayout.LayoutParams zeile(int abstandUnten) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = abstandUnten;
        return lp;
    }

    private static void anhang(StringBuilder sb, String s) {
        if (s == null || s.trim().isEmpty()) return;
        if (sb.length() > 0) sb.append(" · ");
        sb.append(s.trim());
    }

    /** Anfang der Notiz – Zeilenumbrüche bleiben, abgeschnitten wird erst nach 4 Zeilen (TextView). */
    private static String kurz(String s) {
        String t = s.trim().replaceAll("\n{2,}", "\n");
        return t.length() > 300 ? t.substring(0, 297) + " …" : t;
    }

    // ================================================================ Aktionen

    private void ast(int reiter) {
        Intent i = new Intent(this, EditorActivity.class);
        i.putExtra(EditorActivity.EXTRA_ID, liste.id);
        i.putExtra(EditorActivity.EXTRA_REITER, reiter);
        astOffen = true;
        startActivity(i);
    }

    private void stunden() {
        Intent i = new Intent(this, ZeitActivity.class);
        i.putExtra(ZeitActivity.EXTRA_BAUSTELLE, liste.id);
        if (!Einstellungen.stoppuhr(this)) i.putExtra(ZeitActivity.EXTRA_EINTRAGEN, true); // gleich eintragen
        astOffen = true;
        startActivity(i);
    }

    private void dokumente(String art) {
        Intent i = new Intent(this, RapportActivity.class);
        i.putExtra(RapportActivity.EXTRA_BAUSTELLE, liste.id);
        i.putExtra(RapportActivity.EXTRA_ART, art);
        astOffen = true;
        startActivity(i);
    }

    // ================================================================ Microsoft Teams

    private void team() {
        if (!TeamSync.verknuepft(liste)) {
            Intent i = new Intent(this, TeamsActivity.class);
            i.putExtra(TeamsActivity.EXTRA_VERKNUEPFEN, liste.id);
            astOffen = true;
            startActivity(i);
            return;
        }
        if (TeamSync.konflikt(this, liste.id)) {
            konfliktFragen(this, liste.id, "Im Team und auf diesem Handy wurde gleichzeitig geändert.", this::neuLaden);
            return;
        }
        new AlertDialog.Builder(this).setTitle("👥 " + liste.teamName)
                .setMessage(TeamSync.statusText(this, liste) + (TeamSync.fehler(this, liste.id).isEmpty() ? "" : "\n" + TeamSync.fehler(this, liste.id)))
                .setPositiveButton("⟳ Jetzt abgleichen", (d, w) -> teamAbgleich(false))
                .setNeutralButton("Verknüpfung lösen", (d, w) -> new AlertDialog.Builder(this)
                        .setMessage("Die Baustelle bleibt auf dem Handy und im Team, wird aber nicht mehr abgeglichen.")
                        .setPositiveButton("Lösen", (x, y) -> { TeamSync.trennen(this, liste); neuLaden(); })
                        .setNegativeButton("Abbrechen", null).show())
                .setNegativeButton("Schließen", null).show();
    }

    /** Stand aus dem Team holen bzw. eigene Änderungen hochladen. still: Fehler (z. B. kein Netz) nur kurz melden. */
    @SuppressWarnings("deprecation")
    private void teamAbgleich(boolean still) {
        android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setMessage("⟳ Abgleich mit „" + liste.teamName + "“ …");
        pd.setCancelable(false);
        pd.show();
        String id = liste.id;
        TeamSync.imHintergrund(() -> TeamSync.abgleichen(this, id, false), (e, f) -> {
            if (isFinishing()) return;
            pd.dismiss();
            if (f != null) {
                Toast.makeText(this, (still ? "Team gerade nicht erreichbar – du arbeitest auf dem Handy weiter.\n" : "")
                        + f.getMessage(), Toast.LENGTH_LONG).show();
                render();
                return;
            }
            if (e == TeamSync.Ergebnis.GELADEN) Toast.makeText(this, "✓ Neuer Stand aus dem Team geladen", Toast.LENGTH_SHORT).show();
            if (e == TeamSync.Ergebnis.KONFLIKT) {
                konfliktFragen(this, id, "Im Team und auf diesem Handy wurde gleichzeitig geändert.", this::neuLaden);
                return;
            }
            if (!still && e == TeamSync.Ergebnis.AKTUELL) Toast.makeText(this, "✓ Alles aktuell", Toast.LENGTH_SHORT).show();
            neuLaden();
        });
    }

    private void neuLaden() {
        Holzliste neu = Storage.laden(this, liste.id);
        if (neu != null) liste = neu;
        render();
    }

    /** Beide Seiten haben geändert: Benutzer entscheidet, welcher Stand gilt. */
    @SuppressWarnings("deprecation")
    static void konfliktFragen(Activity act, String id, String grund, Runnable danach) {
        new AlertDialog.Builder(act).setTitle("⚠ Welcher Stand soll gelten?")
                .setMessage(grund + "\n\n• Team-Stand übernehmen: deine Änderungen auf diesem Handy seit dem letzten Abgleich gehen verloren."
                        + "\n• Meinen Stand hochladen: der Stand im Team wird überschrieben.")
                .setPositiveButton("Team-Stand", (d, w) -> loesen(act, id, true, danach))
                .setNeutralButton("Meinen Stand", (d, w) -> loesen(act, id, false, danach))
                .setNegativeButton("Später", (d, w) -> danach.run())
                .setCancelable(false).show();
    }

    @SuppressWarnings("deprecation")
    private static void loesen(Activity act, String id, boolean teamStand, Runnable danach) {
        android.app.ProgressDialog pd = new android.app.ProgressDialog(act);
        pd.setMessage("⟳ Einen Moment …");
        pd.setCancelable(false);
        pd.show();
        TeamSync.imHintergrund(() -> { TeamSync.loesen(act, id, teamStand); return true; }, (ok, f) -> {
            pd.dismiss();
            if (f != null) Toast.makeText(act, f.getMessage(), Toast.LENGTH_LONG).show();
            danach.run();
        });
    }

    private void arbeitsanweisung() {
        if (liste.awDatei == null || liste.awDatei.isEmpty()) {
            AwImport.starten(this, liste.positionen.size(), liste, this::speichern);
            return;
        }
        boolean pdf = AwImport.hatPdf(this, liste);
        if (pdf) { awAnsicht(); return; }
        if (AwImport.imTeamZuHolen(this, liste)) { // ein Kollege hat sie eingelesen – liegt im Team
            AwImport.holen(this, liste, true, () -> { if (!isFinishing()) awAnsicht(); });
            return;
        }
        java.util.List<String> punkte = new java.util.ArrayList<>();
        java.util.List<Runnable> tun = new java.util.ArrayList<>();
        if (pdf) { punkte.add("📄 PDF ansehen"); tun.add(() -> AwImport.pdfOeffnen(this, liste)); }
        int vm = Vorschlaege.anzahlMaterial(liste), va = Vorschlaege.anzahlAufgaben(liste);
        if (vm > 0) { punkte.add("💡 Material-Vorschläge (" + vm + ")"); tun.add(() -> Vorschlaege.zeigen(this, liste, true, this::speichern)); }
        if (va > 0) { punkte.add("💡 Aufgaben-Vorschläge (" + va + ")"); tun.add(() -> Vorschlaege.zeigen(this, liste, false, this::speichern)); }
        punkte.add("➕ Weitere / neue PDF einlesen");
        tun.add(() -> AwImport.starten(this, liste.positionen.size(), liste, this::speichern));
        new AlertDialog.Builder(this).setTitle(liste.awDatei)
                .setItems(punkte.toArray(new String[0]), (d, w) -> tun.get(w).run())
                .setNegativeButton("Schließen", null).show();
    }

    /** PDF direkt in der App zeigen, oben die Aktionen. */
    /** Offene PDF-Ansicht – wird beim Beenden (auch Drehen) geschlossen, damit die PDF nicht offen bleibt. */
    private android.app.Dialog awDialog;

    @Override
    protected void onDestroy() {
        if (awDialog != null && awDialog.isShowing()) awDialog.dismiss();
        awDialog = null;
        if (fotoDialog != null && fotoDialog.isShowing()) fotoDialog.dismiss();
        super.onDestroy();
    }

    android.app.Dialog awAnsicht() {
        java.util.List<AwAnsicht.Aktion> a = new java.util.ArrayList<>();
        int vm = Vorschlaege.anzahlMaterial(liste), va = Vorschlaege.anzahlAufgaben(liste);
        if (vm > 0) a.add(new AwAnsicht.Aktion("💡 Material (" + vm + ")", () -> Vorschlaege.zeigen(this, liste, true, this::speichern)));
        if (va > 0) a.add(new AwAnsicht.Aktion("💡 Aufgaben (" + va + ")", () -> Vorschlaege.zeigen(this, liste, false, this::speichern)));
        a.add(new AwAnsicht.Aktion("➕ Weitere PDF", () -> AwImport.starten(this, liste.positionen.size(), liste, this::speichern)));
        awDialog = AwAnsicht.zeigen(this, liste, a);
        return awDialog;
    }

    private void notiz() {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setText(liste.notiz);
        e.setMinLines(4);
        e.setGravity(Gravity.TOP);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout box = new LinearLayout(this);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 8), p, 0);
        box.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this).setTitle("Notiz zur Baustelle").setView(box)
                .setPositiveButton("Übernehmen", (d, w) -> { liste.notiz = e.getText().toString().trim(); speichern(); })
                .setNegativeButton("Abbrechen", null).show();
    }

    // ================================================================ Menü

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Projekt / Kunde / Datum ändern");
        menu.add(0, 2, 1, "📄 Arbeitsanweisung (PDF) einlesen …");
        menu.add(0, 3, 2, "📤 Baustelle als Datei senden (für den PC) …");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home: finish(); return true;
            case 1: EditorActivity.kopfdatenDialog(this, liste, this::speichern); return true;
            case 2: AwImport.starten(this, liste.positionen.size(), liste, this::speichern); return true;
            case 3: DateiAustausch.senden(this, liste); return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (Fotos.onActivityResult(this, req, res, liste, () -> {
            if (isFinishing()) return;
            render();
            if (Fotos.zurVerwaltung()) fotoVerwaltung(); // nach der Kamera zurück zu den Fotos
        })) return;
        AwImport.onActivityResult(this, req, res, data, liste, this::speichern);
    }

    /** 📷: erst die Fotos der Baustelle (ansehen, speichern, senden, löschen), dort oben rechts 📷 = Kamera. */
    private android.app.Dialog fotoDialog;

    void fotoVerwaltung() {
        if (!TeamSync.verknuepft(liste)) { Fotos.aufnehmen(this, liste); return; } // zeigt den Hinweis zum Verknüpfen
        if (fotoDialog != null && fotoDialog.isShowing()) fotoDialog.dismiss();
        fotoDialog = FotoAuswahl.verwalten(this, liste, () -> Fotos.aufnehmen(this, liste, true));
    }
}
