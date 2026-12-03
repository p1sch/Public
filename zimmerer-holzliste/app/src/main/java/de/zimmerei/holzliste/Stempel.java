package de.zimmerei.holzliste;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * „bearbeitet 12.12.26 FP“: wer einen Eintrag (Position, Werkzeug, Aufgabe, Bericht) zuletzt geändert hat.
 * Gestempelt wird beim Speichern durch Vergleich mit dem vorigen Stand – nur geänderte oder neue Einträge.
 * Dazu: Änderungen anderer seit dem letzten Ansehen eines Bereichs als „neu“ markieren.
 */
public final class Stempel {

    private Stempel() {}

    public static final String MATERIAL = "material", WERKZEUG = "werkzeug", AUFGABEN = "aufgaben";

    public static String rapport(String art) { return "bericht_" + art; }

    /** Name des Bearbeiters: Microsoft-Konto, sonst „Dein Name“ aus den Einstellungen. */
    public static String ich(Context c) {
        String n = TeamsKonto.name(c).trim();
        if (n.isEmpty()) n = Zeiten.mitarbeiter(c).trim();
        return n;
    }

    /** „Florian Pischetsrieder“ → „FP“. */
    public static String kuerzel(String name) {
        if (name == null) return "";
        String[] w = name.trim().split("[\\s.,]+");
        if (w.length == 0 || w[0].isEmpty()) return "";
        if (w.length == 1) return w[0].substring(0, Math.min(2, w[0].length())).toUpperCase(Locale.GERMANY);
        return (w[0].substring(0, 1) + w[w.length - 1].substring(0, 1)).toUpperCase(Locale.GERMANY);
    }

    /** „bearbeitet 12.12.26 FP“ (leer, wenn nie gestempelt). */
    public static String text(String von, long am) {
        if (am <= 0) return "";
        String k = kuerzel(von);
        return "bearbeitet " + new SimpleDateFormat("dd.MM.yy", Locale.GERMANY).format(new Date(am)) + (k.isEmpty() ? "" : " " + k);
    }

    // ================================================================ Stempeln beim Speichern

    interface Eintrag { String von(); long am(); void stempel(String von, long am); JSONObject inhalt() throws Exception; }

    /**
     * Inhalt eines Eintrags zum Vergleichen – ohne das, was die App selbst nachträgt (z. B. „Teams-Erwähnung verschickt“,
     * automatisch neu gebildeter Berichtstitel). Nur echte Änderungen durch einen Menschen zählen als „bearbeitet“.
     */
    static String sig(Object o) {
        try {
            if (o instanceof Position) return ((Position) o).toJson().toString();
            if (o instanceof Werkzeug) return ((Werkzeug) o).toJson().toString();
            if (o instanceof Aufgabe) {
                JSONObject j = ((Aufgabe) o).toJson();
                j.remove("gemeldet");
                return j.toString();
            }
            if (o instanceof Rapport) {
                JSONObject j = ((Rapport) o).toJson();
                j.remove("titel");
                j.remove("nummer");
                return j.toString();
            }
        } catch (Exception ignored) {
        }
        return String.valueOf(o);
    }

    /** Stand beim Laden merken: was danach unverändert gespeichert wird, behält seinen Stempel – auch wenn inzwischen ein Kollege etwas geändert hat. */
    static Map<String, List<String[]>> basis(Holzliste h) {
        Map<String, List<String[]>> m = new HashMap<>();
        List<Object> alle = new ArrayList<>();
        alle.addAll(h.positionen); alle.addAll(h.werkzeug); alle.addAll(h.aufgaben); alle.addAll(h.rapporte);
        for (Object x : alle) m.computeIfAbsent(x.getClass().getSimpleName() + sig(x), k -> new ArrayList<>()).add(lies(x));
        return m;
    }

    private static String[] lies(Object o) {
        if (o instanceof Position) return new String[]{((Position) o).von, String.valueOf(((Position) o).am)};
        if (o instanceof Werkzeug) return new String[]{((Werkzeug) o).von, String.valueOf(((Werkzeug) o).am)};
        if (o instanceof Aufgabe) return new String[]{((Aufgabe) o).von, String.valueOf(((Aufgabe) o).am)};
        if (o instanceof Rapport) return new String[]{((Rapport) o).von, String.valueOf(((Rapport) o).am)};
        return new String[]{"", "0"};
    }

    private static void setze(Object o, String von, long am) {
        if (o instanceof Position) { ((Position) o).von = von; ((Position) o).am = am; }
        else if (o instanceof Werkzeug) { ((Werkzeug) o).von = von; ((Werkzeug) o).am = am; }
        else if (o instanceof Aufgabe) { ((Aufgabe) o).von = von; ((Aufgabe) o).am = am; }
        else if (o instanceof Rapport) { ((Rapport) o).von = von; ((Rapport) o).am = am; }
    }

    /** Unveränderte Einträge behalten ihren Stempel, geänderte und neue bekommen „ich, jetzt“. */
    static <T> void liste(List<T> alt, List<T> neu, String ich, long jetzt) { liste(alt, neu, ich, jetzt, null); }

    static <T> void liste(List<T> alt, List<T> neu, String ich, long jetzt, Map<String, List<String[]>> basis) {
        Map<String, List<String[]>> vorher = new HashMap<>();
        if (alt != null) for (T x : alt) vorher.computeIfAbsent(sig(x), k -> new ArrayList<>()).add(lies(x));
        for (T x : neu) {
            String s0 = sig(x);
            List<String[]> l = vorher.get(s0);
            List<String[]> b = basis == null ? null : basis.get(x.getClass().getSimpleName() + s0);
            if (l != null && !l.isEmpty()) {
                String[] s = l.remove(0);
                setze(x, s[0], Long.parseLong(s[1]));
            } else if (b != null && !b.isEmpty()) {
                // seit dem Laden nicht angefasst (die Datei hat inzwischen ein Kollege geändert): alten Stempel behalten
                String[] s = b.remove(0);
                setze(x, s[0], Long.parseLong(s[1]));
            } else {
                setze(x, ich, jetzt);
            }
        }
    }

    static void stempeln(Context c, Holzliste alt, Holzliste neu) {
        String ich = ich(c);
        long jetzt = System.currentTimeMillis();
        Map<String, List<String[]>> b = neu.stempelBasis == null ? null : new HashMap<>();
        if (b != null) for (Map.Entry<String, List<String[]>> e : neu.stempelBasis.entrySet()) b.put(e.getKey(), new ArrayList<>(e.getValue()));
        liste(alt == null ? null : alt.positionen, neu.positionen, ich, jetzt, b);
        liste(alt == null ? null : alt.werkzeug, neu.werkzeug, ich, jetzt, b);
        liste(alt == null ? null : alt.aufgaben, neu.aufgaben, ich, jetzt, b);
        liste(alt == null ? null : alt.rapporte, neu.rapporte, ich, jetzt, b);
    }

    // ================================================================ „neu“: Änderungen anderer seit dem letzten Ansehen

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("gesehen", Context.MODE_PRIVATE);
    }

    /** Stand beim Öffnen eines Bereichs (für die Markierung während des Ansehens). */
    private static final Map<String, Long> BEIM_OEFFNEN = new HashMap<>();

    private static long gesehen(Context c, String key) {
        long g = prefs(c).getLong(key, 0);
        if (g == 0) { g = System.currentTimeMillis(); prefs(c).edit().putLong(key, g).apply(); } // erstes Mal: nichts Altes als neu zeigen
        return g;
    }

    /** Bereich wird geöffnet: was vorher kam, bleibt für diese Ansicht „neu“; ab jetzt gilt es als gesehen. */
    public static void oeffnen(Context c, String baustelle, String bereich) {
        String key = baustelle + ":" + bereich;
        BEIM_OEFFNEN.put(key, gesehen(c, key));
        prefs(c).edit().putLong(key, System.currentTimeMillis()).apply();
    }

    /** Hat jemand anders den Eintrag geändert, seit ich den Bereich zuletzt angesehen habe? */
    public static boolean neu(Context c, String baustelle, String bereich, String von, long am) {
        if (am <= 0 || von == null || von.isEmpty() || von.equalsIgnoreCase(ich(c))) return false;
        String key = baustelle + ":" + bereich;
        Long b = BEIM_OEFFNEN.get(key);
        return am > (b != null ? b : gesehen(c, key));
    }

    /** Für die Kacheln der Baustelle: wie viele Einträge andere seit dem letzten Ansehen geändert haben (und wer). */
    public static String neuText(Context c, Holzliste h, String bereich) {
        String key = h.id + ":" + bereich, ich = ich(c);
        long g = gesehen(c, key);
        int n = 0;
        java.util.Set<String> wer = new java.util.LinkedHashSet<>();
        List<Object> l = new ArrayList<>();
        if (MATERIAL.equals(bereich)) l.addAll(h.positionen);
        else if (WERKZEUG.equals(bereich)) l.addAll(h.werkzeug);
        else if (AUFGABEN.equals(bereich)) l.addAll(h.aufgaben);
        else for (Rapport r : h.rapporte) if (rapport(r.art).equals(bereich)) l.add(r);
        for (Object o : l) {
            String[] s = lies(o);
            long am = Long.parseLong(s[1]);
            if (am > g && !s[0].isEmpty() && !s[0].equalsIgnoreCase(ich)) { n++; wer.add(kuerzel(s[0])); }
        }
        return n == 0 ? "" : "● " + n + " neu von " + android.text.TextUtils.join(", ", wer);
    }

    /** Kleine Zeile „bearbeitet 12.12.26 FP“ – orange und mit „● neu“, wenn jemand anders es seit dem letzten Ansehen geändert hat. */
    public static android.widget.TextView zeile(android.app.Activity a, String baustelle, String bereich, String von, long am) {
        String t = text(von, am);
        if (t.isEmpty()) return null;
        boolean neu = neu(a, baustelle, bereich, von, am);
        android.widget.TextView v = Ui.text(a, (neu ? "● neu · " : "") + t, 12, neu ? Ui.AKZENT : Ui.GRAU, neu);
        v.setPadding(0, Ui.dp(a, 2), 0, 0);
        return v;
    }

    /** Alle Änderungen anderer in einer Baustelle seit dem letzten Ansehen (für die Startseite). */
    public static int anzahlNeu(Context c, Holzliste h) {
        int n = 0;
        String[] bereiche = {MATERIAL, WERKZEUG, AUFGABEN, rapport(Rapport.RAPPORT), rapport(Rapport.DOKU), rapport(Rapport.ABNAHME)};
        for (String b : bereiche) {
            String t = neuText(c, h, b);
            if (t.startsWith("● ")) try { n += Integer.parseInt(t.substring(2, t.indexOf(' ', 2))); } catch (Exception ignored) {}
        }
        return n;
    }

    /** JSON-Felder (in Holzliste.toJson/fromJson). */
    static void schreiben(JSONObject o, String von, long am) throws org.json.JSONException {
        if (am > 0) { o.put("von", von == null ? "" : von); o.put("am", am); }
    }
}
