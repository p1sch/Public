package de.zimmerei.holzliste;

import org.json.JSONException;
import org.json.JSONObject;

/** Ein Punkt der To-do-Liste (Reiter „Aufgaben“), z. B. aus einer Position der Arbeitsanweisung. */
public class Aufgabe {

    /** Feste Kennung (für „☀️ Heute“, das nur auf diesem Handy gemerkt wird). */
    public String id = java.util.UUID.randomUUID().toString();
    public String text = "";
    /** Zuletzt bearbeitet von / am (siehe Stempel). */
    public String von = "";
    public long am;
    public String abschnitt = "";   // Überschrift, unter der die Aufgabe steht (z. B. „Zimmererarbeiten“)
    public String info = "";        // z. B. „Pos. 2.5 · 20 m“
    public boolean erledigt;
    /** Dringlichkeit: Werkzeug.ROT = dringend, GELB = normal, GRUEN = hat Zeit. */
    public int prio = Werkzeug.GELB;
    /**
     * Für heute ausgewählt (Tages-To-do) – persönlich: wird nicht ins Team geteilt, sondern pro Handy gemerkt
     * (siehe Storage.meinTag). Jeder hat seinen eigenen „Heute“-Plan.
     */
    public boolean heute;
    /** Per @ zugewiesene Team-Mitglieder (Microsoft-ID + Name). */
    public final java.util.List<Graph.Person> zugewiesen = new java.util.ArrayList<>();
    /** Wer schon per Teams-Erwähnung benachrichtigt wurde (IDs). */
    public final java.util.Set<String> gemeldet = new java.util.LinkedHashSet<>();
    /** Microsoft-ID dessen, der zugewiesen hat – nur dessen Handy schickt die Benachrichtigung (keine doppelten). */
    public String zugewiesenVon = "";
    /** Aus einer Nachricht übernommen: Link zur Original-Nachricht (Teams, Mail; leer = keine). */
    public String quelle = "";

    /** Noch nicht benachrichtigte Zugewiesene. */
    public java.util.List<Graph.Person> offeneMeldungen() {
        java.util.List<Graph.Person> l = new java.util.ArrayList<>();
        for (Graph.Person p : zugewiesen) if (!gemeldet.contains(p.id)) l.add(p);
        return l;
    }

    public boolean istZugewiesen(String id) {
        if (id == null || id.isEmpty()) return false;
        for (Graph.Person p : zugewiesen) if (id.equalsIgnoreCase(p.id)) return true;
        return false;
    }

    public String namen() {
        StringBuilder s = new StringBuilder();
        for (Graph.Person p : zugewiesen) s.append(s.length() > 0 ? ", " : "").append(p.name);
        return s.toString();
    }

    public static String prioName(int p) { return p == Werkzeug.ROT ? "Dringend" : p == Werkzeug.GRUEN ? "Hat Zeit" : "Normal"; }

    public Aufgabe() {}

    public Aufgabe(String abschnitt, String text, String info) {
        this.abschnitt = abschnitt == null ? "" : abschnitt;
        this.text = text == null ? "" : text;
        this.info = info == null ? "" : info;
    }

    public Aufgabe copy() {
        Aufgabe a = new Aufgabe(abschnitt, text, info);
        a.id = id;
        a.erledigt = erledigt;
        a.prio = prio;
        a.heute = heute;
        a.zugewiesen.addAll(zugewiesen);
        a.gemeldet.addAll(gemeldet);
        a.zugewiesenVon = zugewiesenVon;
        a.quelle = quelle;
        return a;
    }

    /** Felder, die diese Version nicht kennt (siehe {@link Unbekannt}). */
    JSONObject unbekannt;
    static final java.util.Set<String> BEKANNT = Unbekannt.keys("abschnitt", "erledigt", "gemeldet", "id", "info", "name", "prio", "quelle", "text", "zugewiesen", "zugewiesenVon", "von", "am");

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("text", text);
        o.put("abschnitt", abschnitt);
        o.put("info", info);
        o.put("erledigt", erledigt);
        o.put("prio", prio);
        if (quelle != null && !quelle.isEmpty()) o.put("quelle", quelle);
        if (!zugewiesen.isEmpty()) {
            org.json.JSONArray z = new org.json.JSONArray();
            for (Graph.Person p : zugewiesen) z.put(new JSONObject().put("id", p.id).put("name", p.name));
            o.put("zugewiesen", z);
            o.put("gemeldet", new org.json.JSONArray(gemeldet));
            o.put("zugewiesenVon", zugewiesenVon);
        }
        return o;
    }

    public static Aufgabe fromJson(JSONObject o) {
        Aufgabe a = new Aufgabe(o.optString("abschnitt", ""), o.optString("text", ""), o.optString("info", ""));
        a.erledigt = o.optBoolean("erledigt", false);
        a.prio = o.optInt("prio", Werkzeug.GELB);
        a.heute = o.optBoolean("heute", false); // alte Dateien; ab jetzt kommt „Heute“ vom Handy
        String id = o.optString("id", "");
        // alte Aufgaben ohne Kennung: aus dem Inhalt ableiten, damit alle Handys dieselbe bekommen
        a.id = !id.isEmpty() ? id : "a" + Integer.toHexString((a.abschnitt + "\u0001" + a.text + "\u0001" + a.info).hashCode());
        org.json.JSONArray z = o.optJSONArray("zugewiesen");
        if (z != null) for (int i = 0; i < z.length(); i++) {
            JSONObject p = z.optJSONObject(i);
            if (p != null && !p.optString("id").isEmpty()) a.zugewiesen.add(new Graph.Person(p.optString("id"), p.optString("name")));
        }
        org.json.JSONArray g = o.optJSONArray("gemeldet");
        if (g != null) for (int i = 0; i < g.length(); i++) a.gemeldet.add(g.optString(i));
        a.zugewiesenVon = o.optString("zugewiesenVon", "");
        a.quelle = o.optString("quelle", "");
        return a;
    }
}
