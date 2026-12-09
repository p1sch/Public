package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 🔨 Tätigkeit wählen: oben Suche, darunter die 4 zuletzt benutzten, dann alle (A–Z). Was es noch nicht gibt,
 * fügt man über die Suche mit „＋ hinzufügen“ dazu. Die Liste ist eine gemeinsame Firmenliste im Team „Mitarbeiter“
 * (lange drücken = für alle entfernen).
 */
final class TaetigkeitWahl {
    private TaetigkeitWahl() {}

    interface Gewaehlt { void gewaehlt(String taetigkeit); }

    static final int ZULETZT = 4;

    // ---------------------------------------------------------------- Daten: gemeinsame Firmenliste

    /**
     * Die Firmenliste liegt im Team „Mitarbeiter“ (Dateien → General → Materialliste/Taetigkeiten.json) und gilt für alle.
     * Auf dem Handy: zuletzt geladener Stand plus noch nicht hochgeladene Änderungen (ohne Netz wird später nachgeholt).
     */
    static final String PFAD = "Materialliste/Taetigkeiten.json";
    static final String FIRMA = "taetigkeiten_firma", NEU = "taetigkeiten_neu", WEG = "taetigkeiten_weg";
    /** Früher: nur auf diesem Handy – wird einmalig in die Firmenliste übernommen. */
    static final String EIGENE = "taetigkeiten_eigene";

    private static List<String> liste(Context c, String key) {
        List<String> l = new ArrayList<>();
        for (String s : Einstellungen.prefs(c).getString(key, "").split("\n")) if (!s.trim().isEmpty()) l.add(s.trim());
        return l;
    }

    private static void speichern(Context c, String key, List<String> l) {
        Einstellungen.prefs(c).edit().putString(key, android.text.TextUtils.join("\n", l)).apply();
    }

    private static boolean enthaelt(List<String> l, String t) {
        for (String x : l) if (x.equalsIgnoreCase(t)) return true;
        return false;
    }

    private static void weg(List<String> l, String t) {
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).equalsIgnoreCase(t)) l.remove(i);
    }

    private static synchronized void altesUebernehmen(Context c) {
        List<String> alt = liste(c, EIGENE);
        if (alt.isEmpty()) return;
        List<String> neu = liste(c, NEU);
        for (String t : alt) if (!enthaelt(neu, t)) neu.add(t);
        speichern(c, NEU, neu);
        Einstellungen.prefs(c).edit().remove(EIGENE).apply();
    }

    /** Die Firmenliste, wie sie dieses Handy gerade kennt (inkl. eigener, noch nicht hochgeladener Änderungen). */
    static synchronized List<String> firma(Context c) {
        altesUebernehmen(c);
        List<String> l = liste(c, FIRMA);
        for (String t : liste(c, NEU)) if (!enthaelt(l, t)) l.add(t);
        for (String t : liste(c, WEG)) weg(l, t);
        return l;
    }

    static synchronized void hinzufuegen(Context c, String t) {
        List<String> w = liste(c, WEG); weg(w, t); speichern(c, WEG, w);
        List<String> n = liste(c, NEU); if (!enthaelt(n, t)) n.add(t); speichern(c, NEU, n);
    }

    static synchronized void entfernen(Context c, String t) {
        List<String> n = liste(c, NEU); weg(n, t); speichern(c, NEU, n);
        List<String> w = liste(c, WEG); if (!enthaelt(w, t)) w.add(t); speichern(c, WEG, w);
    }

    /** Mit dem Team „Mitarbeiter“ abgleichen (im Hintergrund aufrufen). false = Team nicht da. */
    static boolean abgleichen(Context c, Graph g) throws java.io.IOException {
        altesUebernehmen(c);
        String[] o = Chat.firmenOrdner(c, g);
        if (o == null) return false;
        for (int versuch = 0; versuch < 3; versuch++) {
            List<String> neu, wegL;
            synchronized (TaetigkeitWahl.class) { neu = liste(c, NEU); wegL = liste(c, WEG); }
            Graph.Datei d = g.datei(o[0], o[1], PFAD);
            List<String> team = new ArrayList<>();
            if (d != null) {
                try {
                    org.json.JSONArray a = new org.json.JSONObject(new String(g.laden(o[0], d.id), java.nio.charset.StandardCharsets.UTF_8))
                            .optJSONArray("taetigkeiten");
                    if (a != null) for (int i = 0; i < a.length(); i++) if (!a.optString(i).trim().isEmpty()) team.add(a.optString(i).trim());
                } catch (org.json.JSONException e) { /* kaputt – wird neu geschrieben */ }
            }
            List<String> ziel = new ArrayList<>(team);
            for (String t : neu) if (!enthaelt(ziel, t)) ziel.add(t);
            for (String t : wegL) weg(ziel, t);
            if (!ziel.equals(team) || d == null) {
                try {
                    org.json.JSONObject j = new org.json.JSONObject();
                    j.put("taetigkeiten", new org.json.JSONArray(ziel));
                    j.put("hinweis", "Gemeinsame Tätigkeiten der Materialliste-App – bitte nur in der App ändern.");
                    g.hochladen(o[0], o[1], PFAD, j.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8), "application/json",
                            d == null ? "" : d.eTag);
                } catch (Graph.Fehler f) {
                    if (f.code == 412 || f.code == 409) continue; // gleichzeitig geändert – neu lesen und nochmal
                    throw f;
                } catch (org.json.JSONException e) {
                    throw new java.io.IOException(e);
                }
            }
            synchronized (TaetigkeitWahl.class) {
                speichern(c, FIRMA, ziel);
                List<String> n2 = liste(c, NEU); n2.removeAll(neu); speichern(c, NEU, n2);
                List<String> w2 = liste(c, WEG); w2.removeAll(wegL); speichern(c, WEG, w2);
            }
            return true;
        }
        return true;
    }

    private static volatile boolean laeuft;

    static void abgleichenImHintergrund(Context c, Runnable danach) {
        if (laeuft || (!TeamsKonto.angemeldet(c) && TeamSync.testGraph == null)) return;
        laeuft = true;
        Context app = c.getApplicationContext();
        TeamSync.imHintergrund(() -> abgleichen(app, TeamSync.graph(app)), (ok, f) -> {
            laeuft = false;
            if (danach != null) danach.run();
        });
    }

    /** Die zuletzt benutzten Tätigkeiten (neueste zuerst, ohne Doppelte). */
    static List<String> zuletzt(List<Zeiteintrag> alle, int n) {
        List<Zeiteintrag> l = new ArrayList<>(alle);
        Collections.sort(l, (a, b) -> Long.compare(b.start, a.start));
        Set<String> s = new LinkedHashSet<>();
        for (Zeiteintrag z : l) {
            if (s.size() >= n) break;
            if (z.taetigkeit != null && !z.taetigkeit.trim().isEmpty()) s.add(z.taetigkeit.trim());
        }
        return new ArrayList<>(s);
    }

    /** Alle: Standardliste, eigene und alle je benutzten – alphabetisch. */
    static List<String> alle(Context c, List<Zeiteintrag> eintraege) {
        Set<String> s = new LinkedHashSet<>();
        Collections.addAll(s, Zeiten.TAETIGKEITEN);
        s.addAll(firma(c));
        for (Zeiteintrag z : eintraege) if (z.taetigkeit != null && !z.taetigkeit.trim().isEmpty()) s.add(z.taetigkeit.trim());
        List<String> l = new ArrayList<>(s);
        Collator col = Collator.getInstance(Locale.GERMANY);
        Collections.sort(l, col);
        return l;
    }

    // ---------------------------------------------------------------- Dialog

    static AlertDialog zeigen(Activity a, String titel, List<Zeiteintrag> eintraege, Gewaehlt ok) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 20);
        box.setPadding(p, Ui.dp(a, 8), p, 0);
        EditText suche = new EditText(a);
        suche.setHint("🔍  Suchen oder neu eingeben");
        suche.setSingleLine(true);
        suche.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        box.addView(suche);
        LinearLayout liste = new LinearLayout(a);
        liste.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(a);
        sv.addView(liste);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 380)));

        AlertDialog d = new AlertDialog.Builder(a).setTitle(titel).setView(box)
                .setNeutralButton("— keine Angabe", (x, w) -> ok.gewaehlt(""))
                .setNegativeButton("Abbrechen", null).create();
        Runnable[] neu = {null};
        neu[0] = () -> {
            liste.removeAllViews();
            String q = suche.getText().toString().trim();
            String ql = q.toLowerCase(Locale.GERMANY);
            List<String> eigene = firma(a);
            if (q.isEmpty()) {
                List<String> z = zuletzt(eintraege, ZULETZT);
                if (!z.isEmpty()) {
                    liste.addView(kopf(a, "ZULETZT"));
                    for (String t : z) liste.addView(zeile(a, "🕘  " + t, true, () -> { d.dismiss(); ok.gewaehlt(t); }, null));
                }
                liste.addView(kopf(a, "ALLE"));
            }
            boolean genau = false;
            for (String t : alle(a, eintraege)) {
                if (!q.isEmpty() && !t.toLowerCase(Locale.GERMANY).contains(ql)) continue;
                if (t.equalsIgnoreCase(q)) genau = true;
                boolean eigen = eigene.contains(t);
                liste.addView(zeile(a, t, false, () -> { d.dismiss(); ok.gewaehlt(t); }, !eigen ? null : () ->
                        new AlertDialog.Builder(a).setTitle("„" + t + "“ aus der Firmenliste entfernen?")
                                .setMessage("Die Liste gilt für alle in der Firma. Bereits eingetragene Stunden behalten ihre Tätigkeit.")
                                .setPositiveButton("Entfernen", (x, w) -> { entfernen(a, t); neu[0].run(); abgleichenImHintergrund(a, null); })
                                .setNegativeButton("Abbrechen", null).show()));
            }
            if (!q.isEmpty() && !genau) {
                liste.addView(zeile(a, "＋  „" + q + "“ hinzufügen", true, () -> {
                    hinzufuegen(a, q);
                    abgleichenImHintergrund(a, null);
                    Toast.makeText(a, "„" + q + "“ zur Firmenliste hinzugefügt", Toast.LENGTH_SHORT).show();
                    d.dismiss();
                    ok.gewaehlt(q);
                }, null), 0);
            }
        };
        suche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { neu[0].run(); }
        });
        neu[0].run();
        d.show();
        // neuesten Stand der Firmenliste holen und Liste auffrischen
        abgleichenImHintergrund(a, () -> { if (d.isShowing()) neu[0].run(); });
        return d;
    }

    private static TextView kopf(Context c, String s) {
        TextView t = Ui.text(c, s, 12, Ui.GRAU, true);
        t.setPadding(Ui.dp(c, 4), Ui.dp(c, 12), 0, Ui.dp(c, 4));
        return t;
    }

    private static TextView zeile(Context c, String s, boolean betont, Runnable klick, Runnable lang) {
        TextView t = Ui.text(c, s, 17, betont ? Ui.PRIMAER : Ui.TEXT, betont);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(Ui.dp(c, 48));
        t.setPadding(Ui.dp(c, 8), 0, Ui.dp(c, 8), 0);
        t.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, 0, 0));
        t.setOnClickListener(v -> klick.run());
        if (lang != null) t.setOnLongClickListener(v -> { lang.run(); return true; });
        return t;
    }
}
