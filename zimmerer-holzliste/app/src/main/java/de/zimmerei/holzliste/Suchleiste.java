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
import android.widget.TextView;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** 🔍 Suchfeld + ⇅ Sortieren für Baustellen- und Team-Listen, dazu ⭐ Favoriten (je Handy gespeichert). */
public final class Suchleiste {

    private Suchleiste() {}

    public interface Text { void geaendert(String suche); }

    /** Zeile mit Suchfeld und Sortierknopf. */
    static LinearLayout bauen(Activity a, String hinweis, String[] sortNamen, int[] sortAktuell, Text suche, Runnable sortiert) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        EditText e = new EditText(a);
        e.setId(android.view.View.generateViewId());
        e.setHint("🔍  " + hinweis);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setTextSize(16);
        e.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
        e.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(a, 22), Ui.dp(a, 1)));
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable s) { suche.geaendert(s.toString()); }
        });
        r.addView(e, new LinearLayout.LayoutParams(0, Ui.dp(a, 44), 1));
        TextView sort = Ui.text(a, "⇅", 22, Ui.PRIMAER, true);
        sort.setGravity(Gravity.CENTER);
        sort.setContentDescription("Sortieren");
        sort.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(a, 22), Ui.dp(a, 1)));
        sort.setOnClickListener(v -> new AlertDialog.Builder(a).setTitle("Sortieren")
                .setSingleChoiceItems(sortNamen, sortAktuell[0], (d, w) -> { sortAktuell[0] = w; d.dismiss(); sortiert.run(); })
                .setNegativeButton("Abbrechen", null).show());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44));
        lp.setMarginStart(Ui.dp(a, 8));
        r.addView(sort, lp);
        return r;
    }

    /** Passt der Text (ohne Groß/Klein)? Mehrere Wörter: alle müssen vorkommen. */
    static boolean passt(String suche, String... felder) {
        if (suche == null || suche.trim().isEmpty()) return true;
        StringBuilder alles = new StringBuilder();
        for (String f : felder) if (f != null) alles.append(f).append(' ');
        String h = alles.toString().toLowerCase(Locale.GERMANY);
        for (String w : suche.toLowerCase(Locale.GERMANY).trim().split("\\s+")) if (!h.contains(w)) return false;
        return true;
    }

    // ================================================================ Favoriten

    public static final String BAUSTELLEN = "fav_baustellen", TEAMS = "fav_teams";

    static Set<String> favoriten(Context c, String art) {
        return new HashSet<>(Einstellungen.prefs(c).getStringSet(art, new HashSet<>()));
    }

    static boolean istFavorit(Context c, String art, String id) { return favoriten(c, art).contains(id); }

    static void umschalten(Context c, String art, String id) {
        Set<String> f = favoriten(c, art);
        if (!f.remove(id)) f.add(id);
        Einstellungen.prefs(c).edit().putStringSet(art, f).apply();
    }

    /** ⭐ / ☆ zum Antippen. */
    static TextView stern(Activity a, boolean an, Runnable klick) {
        TextView s = Ui.text(a, an ? "★" : "☆", 26, an ? 0xFFF2A900 : Ui.GRAU, false);
        s.setGravity(Gravity.CENTER);
        s.setContentDescription(an ? "Favorit entfernen" : "Als Favorit merken");
        s.setOnClickListener(v -> klick.run());
        s.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 44), ViewGroup.LayoutParams.MATCH_PARENT));
        return s;
    }
}
