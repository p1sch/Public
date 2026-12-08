package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 💡 Vorschläge aus der Arbeitsanweisung – getrennt von den echten Listen.
 * Beim Einlesen landet alles hier (nichts in Material/Aufgaben). Wer will, öffnet „💡 Vorschläge“, hakt an und übernimmt;
 * wer nicht will, muss nichts aufräumen: Vorschläge zählen nicht, werden nicht exportiert und stören die Listen nicht.
 */
final class Vorschlaege {
    private Vorschlaege() {}

    static int anzahlMaterial(Holzliste h) {
        int n = 0;
        for (Position p : h.vorschlagMaterial) if (!p.isTitel()) n++;
        return n;
    }

    static int anzahlAufgaben(Holzliste h) { return h.vorschlagAufgaben.size(); }

    static int anzahl(Holzliste h) { return anzahlMaterial(h) + anzahlAufgaben(h); }

    /** Alles aus der Arbeitsanweisung in den Vorschlags-Bereich legen (an schon vorhandene Vorschläge anhängen). */
    static void sammeln(Holzliste liste, Arbeitsanweisung.Ergebnis erg) {
        for (Arbeitsanweisung.Abschnitt a : erg.abschnitte) {
            a.gewaehlt = !a.vorschlaege.isEmpty();
            for (Arbeitsanweisung.Vorschlag v : a.vorschlaege) v.gewaehlt = true;
        }
        // Material: nichts doppelt (gleiche PDF zweimal eingelesen oder schon übernommen)
        java.util.Set<String> da = new java.util.HashSet<>();
        for (Position p : liste.vorschlagMaterial) if (!p.isTitel()) da.add(schluessel(p));
        for (Position p : liste.positionen) if (!p.isTitel()) da.add(schluessel(p));
        for (Position p : Arbeitsanweisung.positionen(erg)) {
            if (p.isTitel() || da.add(schluessel(p))) liste.vorschlagMaterial.add(p);
        }
        ohneLeereUeberschriften(liste);
        // Aufgaben, dazu alle Arbeitsschritte, die keine eigene Aufgabe geworden sind – auch nichts doppelt
        java.util.Set<String> auf = new java.util.HashSet<>();
        for (Aufgabe a : liste.vorschlagAufgaben) auf.add(text(a.text));
        for (Aufgabe a : liste.aufgaben) auf.add(text(a.text));
        for (Aufgabe a : erg.aufgaben) if (auf.add(text(a.text))) liste.vorschlagAufgaben.add(a.copy());
        for (String s : erg.arbeitsschritte) if (auf.add(text(s))) liste.vorschlagAufgaben.add(new Aufgabe("Arbeitsschritte", s, ""));
    }

    private static String schluessel(Position p) {
        return (p.typ + "|" + p.bezeichnung + "|" + p.bestellText()).toLowerCase(java.util.Locale.GERMANY).trim();
    }

    private static String text(String s) {
        return s == null ? "" : s.replaceAll("[\\s.;:]+", " ").trim().toLowerCase(java.util.Locale.GERMANY);
    }

    /** Überschriften ohne Vorschläge darunter fallen weg. */
    private static void ohneLeereUeberschriften(Holzliste liste) {
        List<Position> rest = new ArrayList<>(liste.vorschlagMaterial);
        liste.vorschlagMaterial.clear();
        for (int i = 0; i < rest.size(); i++) {
            Position p = rest.get(i);
            if (p.isTitel() && (i + 1 >= rest.size() || rest.get(i + 1).isTitel())) continue;
            liste.vorschlagMaterial.add(p);
        }
    }

    /** Schmale Leiste über der Liste: „💡 12 Vorschläge aus der Arbeitsanweisung ›“ – nur wenn es welche gibt. */
    static TextView leiste(Activity act, Holzliste liste, boolean material, Runnable fertig) {
        int n = material ? anzahlMaterial(liste) : anzahlAufgaben(liste);
        if (n == 0) return null;
        TextView t = Ui.text(act, "💡  " + n + (n == 1 ? " Vorschlag" : " Vorschläge") + " aus der Arbeitsanweisung   ›", 14, Ui.PRIMAER, true);
        int p = Ui.dp(act, 12);
        t.setPadding(p, Ui.dp(act, 10), p, Ui.dp(act, 10));
        t.setBackground(Ui.rounded(0xFFEAF2FB, 0xFFB7CDE6, Ui.dp(act, 10), Ui.dp(act, 1)));
        t.setOnClickListener(v -> zeigen(act, liste, material, fertig));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(act, 4);
        lp.bottomMargin = Ui.dp(act, 8);
        t.setLayoutParams(lp);
        return t;
    }

    /** Auswahl: nichts vorangehakt. Abschnitt-Häkchen = alle darunter. */
    static AlertDialog zeigen(Activity act, Holzliste liste, boolean material, Runnable fertig) {
        ScrollView sv = new ScrollView(act);
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(act, 18);
        box.setPadding(pad, Ui.dp(act, 4), pad, Ui.dp(act, 6));
        sv.addView(box);
        TextView hinweis = Ui.text(act, "Was du anhakst, kommt in " + (material ? "dein Material" : "deine Aufgaben")
                + ". Der Rest bleibt hier liegen und stört nicht.", 14, Ui.GRAU, false);
        hinweis.setPadding(0, 0, 0, Ui.dp(act, 6));
        box.addView(hinweis);

        Map<Object, CheckBox> boxen = new IdentityHashMap<>();
        List<CheckBox> gruppe = null;
        String letzterAbschnitt = null;
        if (material) {
            for (Position p : liste.vorschlagMaterial) {
                if (p.isTitel()) {
                    CheckBox ca = AwImport.checkbox(act, "▸ " + p.bezeichnung, null, false, true);
                    box.addView(ca);
                    List<CheckBox> g = new ArrayList<>();
                    gruppe = g;
                    ca.setOnCheckedChangeListener((b, an) -> { for (CheckBox c : g) c.setChecked(an); });
                    continue;
                }
                CheckBox cv = AwImport.checkbox(act, "📦  " + p.bezeichnung, menge(p), false, false);
                ((LinearLayout.LayoutParams) cv.getLayoutParams()).leftMargin = Ui.dp(act, gruppe == null ? 0 : 22);
                box.addView(cv);
                boxen.put(p, cv);
                if (gruppe != null) gruppe.add(cv);
            }
        } else {
            for (Aufgabe a : liste.vorschlagAufgaben) {
                String abs = a.abschnitt == null ? "" : a.abschnitt;
                if (!abs.isEmpty() && !abs.equals(letzterAbschnitt)) {
                    CheckBox ca = AwImport.checkbox(act, "▸ " + abs, null, false, true);
                    box.addView(ca);
                    List<CheckBox> g = new ArrayList<>();
                    gruppe = g;
                    ca.setOnCheckedChangeListener((b, an) -> { for (CheckBox c : g) c.setChecked(an); });
                    letzterAbschnitt = abs;
                }
                CheckBox cv = AwImport.checkbox(act, "☐  " + a.text, a.info, false, false);
                ((LinearLayout.LayoutParams) cv.getLayoutParams()).leftMargin = Ui.dp(act, abs.isEmpty() ? 0 : 22);
                box.addView(cv);
                boxen.put(a, cv);
                if (!abs.isEmpty() && gruppe != null) gruppe.add(cv);
            }
        }

        AlertDialog d = new AlertDialog.Builder(act).setTitle("💡 Vorschläge – " + (material ? "Material" : "Aufgaben"))
                .setView(sv)
                .setPositiveButton("Übernehmen", (x, w) -> {
                    List<Object> gew = new ArrayList<>();
                    for (Map.Entry<Object, CheckBox> e : boxen.entrySet()) if (e.getValue().isChecked()) gew.add(e.getKey());
                    if (gew.isEmpty()) return;
                    int n = material ? uebernehmenMaterial(liste, gew) : uebernehmenAufgaben(liste, gew);
                    fertig.run();
                    Toast.makeText(act, n + (material ? " Positionen" : " Aufgaben") + " übernommen"
                            + (material ? " – bitte Mengen prüfen" : ""), Toast.LENGTH_LONG).show();
                })
                .setNeutralButton("Alle verwerfen", (x, w) -> new AlertDialog.Builder(act)
                        .setMessage("Alle " + (material ? "Material" : "Aufgaben") + "-Vorschläge löschen? Deine Liste bleibt, wie sie ist.")
                        .setPositiveButton("Verwerfen", (y, z) -> {
                            if (material) liste.vorschlagMaterial.clear(); else liste.vorschlagAufgaben.clear();
                            fertig.run();
                        })
                        .setNegativeButton("Abbrechen", null).show())
                .setNegativeButton("Schließen", null).create();
        d.show();
        // Knopf zeigt, wie viele angehakt sind
        Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
        Runnable zaehlen = () -> {
            int n = 0;
            for (CheckBox c : boxen.values()) if (c.isChecked()) n++;
            ok.setText(n == 0 ? "Übernehmen" : "Übernehmen (" + n + ")");
            ok.setEnabled(n > 0);
        };
        for (CheckBox c : boxen.values()) c.setOnCheckedChangeListener((b, an) -> zaehlen.run());
        // Gruppen-Häkchen setzen die einzelnen → die zählen mit
        zaehlen.run();
        return d;
    }

    private static String menge(Position p) {
        String q = p.isHolz() || p.isLfm() ? Fmt.querschnitt(p.breite, p.hoehe) : "";
        String b = p.bestellText();
        return (q == null ? "" : q) + (q != null && !q.isEmpty() && !b.isEmpty() ? " · " : "") + b;
    }

    /** Gewählte Positionen mit ihrer Überschrift ans Material anhängen (Überschrift nur einmal), aus den Vorschlägen nehmen. */
    static int uebernehmenMaterial(Holzliste liste, List<Object> gewaehlt) {
        java.util.Set<Object> set = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(gewaehlt);
        int n = 0;
        Position titel = null;
        List<Position> rest = new ArrayList<>();
        for (Position p : liste.vorschlagMaterial) {
            if (p.isTitel()) { titel = p; rest.add(p); continue; }
            if (!set.contains(p)) { rest.add(p); continue; }
            int bei = liste.positionen.size();
            if (titel == null) { // ohne Überschrift: vor die erste Überschrift, nicht unter die letzte
                for (int i = 0; i < liste.positionen.size(); i++) if (liste.positionen.get(i).isTitel()) { bei = i; break; }
            } else {
                int t = titelIndex(liste.positionen, titel.bezeichnung);
                if (t < 0) { Position neu = new Position(); neu.typ = Position.TITEL; neu.bezeichnung = titel.bezeichnung; liste.positionen.add(neu); bei = liste.positionen.size(); }
                else { bei = t + 1; while (bei < liste.positionen.size() && !liste.positionen.get(bei).isTitel()) bei++; }
            }
            liste.positionen.add(bei, p);
            n++;
        }
        liste.vorschlagMaterial.clear();
        liste.vorschlagMaterial.addAll(rest);
        ohneLeereUeberschriften(liste);
        return n;
    }

    private static int titelIndex(List<Position> l, String name) {
        for (int i = 0; i < l.size(); i++) if (l.get(i).isTitel() && name.equalsIgnoreCase(l.get(i).bezeichnung)) return i;
        return -1;
    }

    static int uebernehmenAufgaben(Holzliste liste, List<Object> gewaehlt) {
        java.util.Set<Object> set = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(gewaehlt);
        int n = 0;
        java.util.Iterator<Aufgabe> it = liste.vorschlagAufgaben.iterator();
        while (it.hasNext()) {
            Aufgabe a = it.next();
            if (!set.contains(a)) continue;
            liste.aufgaben.add(a);
            it.remove();
            n++;
        }
        return n;
    }
}
