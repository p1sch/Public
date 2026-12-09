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
 * fügt man über die Suche mit „＋ hinzufügen“ dazu – eigene bleiben in der Liste (lange drücken = entfernen).
 */
final class TaetigkeitWahl {
    private TaetigkeitWahl() {}

    interface Gewaehlt { void gewaehlt(String taetigkeit); }

    static final String EIGENE = "taetigkeiten_eigene";
    static final int ZULETZT = 4;

    // ---------------------------------------------------------------- Daten

    static List<String> eigene(Context c) {
        List<String> l = new ArrayList<>();
        for (String s : Einstellungen.prefs(c).getString(EIGENE, "").split("\n")) if (!s.trim().isEmpty()) l.add(s.trim());
        return l;
    }

    static void hinzufuegen(Context c, String t) {
        List<String> l = eigene(c);
        for (String x : l) if (x.equalsIgnoreCase(t)) return;
        l.add(t);
        Einstellungen.prefs(c).edit().putString(EIGENE, android.text.TextUtils.join("\n", l)).apply();
    }

    static void entfernen(Context c, String t) {
        List<String> l = eigene(c);
        l.remove(t);
        Einstellungen.prefs(c).edit().putString(EIGENE, android.text.TextUtils.join("\n", l)).apply();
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
        s.addAll(eigene(c));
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
            List<String> eigene = eigene(a);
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
                        new AlertDialog.Builder(a).setTitle("„" + t + "“ aus der Liste entfernen?")
                                .setMessage("Bereits eingetragene Stunden behalten ihre Tätigkeit.")
                                .setPositiveButton("Entfernen", (x, w) -> { entfernen(a, t); neu[0].run(); })
                                .setNegativeButton("Abbrechen", null).show()));
            }
            if (!q.isEmpty() && !genau) {
                liste.addView(zeile(a, "＋  „" + q + "“ hinzufügen", true, () -> {
                    hinzufuegen(a, q);
                    Toast.makeText(a, "„" + q + "“ zur Liste hinzugefügt", Toast.LENGTH_SHORT).show();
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
