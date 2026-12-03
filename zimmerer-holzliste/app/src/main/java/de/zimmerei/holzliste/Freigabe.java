package de.zimmerei.holzliste;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ✅ Freigabe-Anfrage im Chat: „Darf ich …?“ an eine Person (z. B. den Chef), Entscheidung Ja / Nein / Angepasst / Anrufen.
 * Läuft als normale Teams-Nachricht mit echter @Erwähnung (Anfrage) und Antwort darauf (Entscheidung) – so sieht man es auch
 * in Teams. Jede Freigabe wird archiviert: auf dem Handy und als JSON in den Team-Dateien (Ordner „Freigaben“, mit Versionsverlauf).
 */
public final class Freigabe {

    public static final String OFFEN = "offen", JA = "ja", NEIN = "nein", ANGEPASST = "angepasst", ANRUFEN = "anrufen";

    public String id = "", team = "", kanal = "", kanalName = "", nachricht = "";
    public String vonId = "", vonName = "", vonTelefon = "", anId = "", anName = "", text = "";
    public long zeit;
    public String status = OFFEN, entschiedenVon = "", entschiedenVonId = "", kommentar = "", telefonEntscheider = "";
    public long entschiedenAm;

    // ================================================================ Text der Teams-Nachrichten

    static final String KOPF = "FREIGABE-ANFRAGE";
    private static final Pattern ANFRAGE = Pattern.compile("FREIGABE-ANFRAGE (F-[0-9A-Za-z-]+)");
    private static final Pattern ENTSCHEIDUNG = Pattern.compile("FREIGABE (F-[0-9A-Za-z-]+): (FREIGEGEBEN|ABGELEHNT|ANGEPASST FREIGEGEBEN|BITTE ANRUFEN)");

    static String neueId(long jetzt) {
        return "F-" + new SimpleDateFormat("yyMMdd-HHmmss", Locale.GERMANY).format(new Date(jetzt));
    }

    static String wort(String status) {
        switch (status) {
            case JA: return "FREIGEGEBEN";
            case NEIN: return "ABGELEHNT";
            case ANGEPASST: return "ANGEPASST FREIGEGEBEN";
            case ANRUFEN: return "BITTE ANRUFEN";
            default: return "OFFEN";
        }
    }

    static String status(String wort) {
        switch (wort) {
            case "FREIGEGEBEN": return JA;
            case "ABGELEHNT": return NEIN;
            case "ANGEPASST FREIGEGEBEN": return ANGEPASST;
            case "BITTE ANRUFEN": return ANRUFEN;
            default: return OFFEN;
        }
    }

    public static String symbol(String status) {
        switch (status) {
            case JA: return "✅";
            case NEIN: return "❌";
            case ANGEPASST: return "✏️";
            case ANRUFEN: return "📞";
            default: return "🟠";
        }
    }

    /** Lesbarer Status, z. B. „✅ Freigegeben“. */
    public static String statusText(String status) {
        switch (status) {
            case JA: return "✅ Freigegeben";
            case NEIN: return "❌ Abgelehnt";
            case ANGEPASST: return "✏️ Angepasst freigegeben";
            case ANRUFEN: return "📞 Bitte anrufen";
            default: return "🟠 Offen – wartet auf Entscheidung";
        }
    }

    /** Text der Anfrage (wird mit echter @Erwähnung gesendet). */
    String anfrageText() {
        return "🟠 " + KOPF + " " + id + "\n@" + anName + " – bitte um Freigabe:\n" + text.trim()
                + (vonTelefon.isEmpty() ? "" : "\n📞 " + vonTelefon)
                + "\n(Entscheiden in der Materialliste-App: Ja · Nein · Angepasst · Anrufen)";
    }

    /** Text der Entscheidung (Antwort auf die Anfrage, mit @Erwähnung der anfragenden Person). */
    static String entscheidungText(Freigabe f, String status, String kommentar, String meinTelefon) {
        return symbol(status) + " FREIGABE " + f.id + ": " + wort(status) + " – @" + f.vonName
                + (kommentar == null || kommentar.trim().isEmpty() ? "" : "\n" + kommentar.trim())
                + (ANRUFEN.equals(status) && meinTelefon != null && !meinTelefon.isEmpty() ? "\n📞 " + meinTelefon : "");
    }

    // ================================================================ Aus dem Kanal lesen

    /** Alle Freigaben eines Kanals aus den Nachrichten (mit Antworten) – inkl. letzter Entscheidung. */
    static List<Freigabe> aus(List<JSONObject> roh, String team, String kanal, String kanalName) {
        Map<String, Freigabe> f = new LinkedHashMap<>();
        for (JSONObject m : roh) {
            String t = Chat.text(m.optJSONObject("body") == null ? "" : m.optJSONObject("body").optString("content"),
                    m.optJSONObject("body") != null && "html".equalsIgnoreCase(m.optJSONObject("body").optString("contentType")));
            Matcher a = ANFRAGE.matcher(t);
            if (!a.find()) continue;
            Freigabe x = new Freigabe();
            x.id = a.group(1);
            x.team = team; x.kanal = kanal; x.kanalName = kanalName;
            x.nachricht = m.optString("id");
            x.zeit = Graph.zeit(m.optString("createdDateTime"));
            JSONObject von = m.optJSONObject("from") == null ? null : m.optJSONObject("from").optJSONObject("user");
            if (von != null) { x.vonId = von.optString("id"); x.vonName = von.optString("displayName"); }
            org.json.JSONArray men = m.optJSONArray("mentions");
            if (men != null && men.length() > 0) {
                JSONObject u = men.optJSONObject(0).optJSONObject("mentioned") == null ? null : men.optJSONObject(0).optJSONObject("mentioned").optJSONObject("user");
                if (u != null) { x.anId = u.optString("id"); x.anName = u.optString("displayName"); }
            }
            StringBuilder inhalt = new StringBuilder();
            String[] zeilen = t.split("\n");
            for (int i = 1; i < zeilen.length; i++) {
                String z = zeilen[i].trim();
                if (i == 1 && z.contains("bitte um Freigabe")) {
                    if (x.anName.isEmpty()) x.anName = z.replaceFirst("^@", "").replaceFirst(" – bitte um Freigabe:?$", "").trim();
                    continue;
                }
                if (z.startsWith("📞 ")) { x.vonTelefon = z.substring(2).trim(); continue; }
                if (z.startsWith("(Entscheiden in der Materialliste-App")) continue;
                inhalt.append(inhalt.length() > 0 ? "\n" : "").append(z);
            }
            x.text = inhalt.toString();
            f.put(x.id, x);
        }
        // Entscheidungen (Antworten) – die jüngste gilt
        for (JSONObject m : roh) {
            String t = Chat.text(m.optJSONObject("body") == null ? "" : m.optJSONObject("body").optString("content"),
                    m.optJSONObject("body") != null && "html".equalsIgnoreCase(m.optJSONObject("body").optString("contentType")));
            Matcher e = ENTSCHEIDUNG.matcher(t);
            if (!e.find()) continue;
            Freigabe x = f.get(e.group(1));
            if (x == null) continue;
            long am = Graph.zeit(m.optString("createdDateTime"));
            if (am < x.entschiedenAm) continue;
            x.status = status(e.group(2));
            x.entschiedenAm = am;
            JSONObject von = m.optJSONObject("from") == null ? null : m.optJSONObject("from").optJSONObject("user");
            if (von != null) { x.entschiedenVonId = von.optString("id"); x.entschiedenVon = von.optString("displayName"); }
            StringBuilder k = new StringBuilder();
            String[] zeilen = t.split("\n");
            for (int i = 1; i < zeilen.length; i++) {
                String z = zeilen[i].trim();
                if (z.startsWith("📞 ")) { x.telefonEntscheider = z.substring(2).trim(); continue; }
                k.append(k.length() > 0 ? "\n" : "").append(z);
            }
            x.kommentar = k.toString();
        }
        return new ArrayList<>(f.values());
    }

    /** Ist diese Nachricht eine Freigabe-Anfrage oder -Entscheidung? (dann keine normale Erwähnung) */
    static boolean istFreigabeText(String t) {
        return t != null && (ANFRAGE.matcher(t).find() || ENTSCHEIDUNG.matcher(t).find());
    }

    /** ID der Anfrage in einem Text (Anfrage oder Entscheidung), sonst "". */
    static String idIn(String t) {
        Matcher a = ANFRAGE.matcher(t == null ? "" : t);
        if (a.find()) return a.group(1);
        Matcher e = ENTSCHEIDUNG.matcher(t == null ? "" : t);
        return e.find() ? e.group(1) : "";
    }

    // ================================================================ Archiv (Handy + Team-Dateien)

    JSONObject json() {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id); o.put("team", team); o.put("kanal", kanal); o.put("kanalName", kanalName); o.put("nachricht", nachricht);
            o.put("vonId", vonId); o.put("vonName", vonName); o.put("vonTelefon", vonTelefon);
            o.put("anId", anId); o.put("anName", anName); o.put("text", text); o.put("zeit", zeit);
            o.put("status", status); o.put("entschiedenVon", entschiedenVon); o.put("entschiedenVonId", entschiedenVonId);
            o.put("entschiedenAm", entschiedenAm); o.put("kommentar", kommentar); o.put("telefonEntscheider", telefonEntscheider);
            return o;
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    static Freigabe von(JSONObject o) {
        Freigabe f = new Freigabe();
        f.id = o.optString("id"); f.team = o.optString("team"); f.kanal = o.optString("kanal"); f.kanalName = o.optString("kanalName");
        f.nachricht = o.optString("nachricht"); f.vonId = o.optString("vonId"); f.vonName = o.optString("vonName");
        f.vonTelefon = o.optString("vonTelefon"); f.anId = o.optString("anId"); f.anName = o.optString("anName");
        f.text = o.optString("text"); f.zeit = o.optLong("zeit"); f.status = o.optString("status", OFFEN);
        f.entschiedenVon = o.optString("entschiedenVon"); f.entschiedenVonId = o.optString("entschiedenVonId");
        f.entschiedenAm = o.optLong("entschiedenAm"); f.kommentar = o.optString("kommentar");
        f.telefonEntscheider = o.optString("telefonEntscheider");
        return f;
    }

    private static SharedPreferences archiv(Context c) {
        return c.getApplicationContext().getSharedPreferences("freigaben", Context.MODE_PRIVATE);
    }

    /**
     * Ins Archiv auf dem Handy übernehmen. Eine einmal gesehene Freigabe bleibt im Archiv – auch wenn die Nachricht in Teams
     * später gelöscht wird. Der Verlauf (jede Entscheidung mit Zeit) wird mitgeschrieben.
     */
    static synchronized void merken(Context c, Freigabe f) {
        try {
            String alt = archiv(c).getString(f.id, "");
            JSONObject o = f.json();
            org.json.JSONArray verlauf = new org.json.JSONArray();
            if (!alt.isEmpty()) {
                JSONObject a = new JSONObject(alt);
                verlauf = a.optJSONArray("verlauf") == null ? new org.json.JSONArray() : a.optJSONArray("verlauf");
                if (a.optLong("entschiedenAm") > f.entschiedenAm) return; // Archiv kennt schon Neueres
                if (f.text.isEmpty()) o.put("text", a.optString("text"));
            }
            if (verlauf.length() == 0) verlauf.put(new JSONObject().put("zeit", f.zeit).put("was", "angefragt von " + f.vonName + " bei " + f.anName));
            if (!OFFEN.equals(f.status)) {
                String eintrag = statusText(f.status) + " von " + f.entschiedenVon + (f.kommentar.isEmpty() ? "" : ": " + f.kommentar);
                JSONObject letzte = verlauf.optJSONObject(verlauf.length() - 1);
                if (letzte == null || (letzte.optLong("zeit") != f.entschiedenAm && !eintrag.equals(letzte.optString("was"))))
                    verlauf.put(new JSONObject().put("zeit", f.entschiedenAm).put("was", eintrag));
            }
            o.put("verlauf", verlauf);
            archiv(c).edit().putString(f.id, o.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    /** Ganzes Archiv, neueste zuerst. */
    static List<Freigabe> archiv(Context c, List<List<String>> verlaeufe) {
        List<Freigabe> l = new ArrayList<>();
        List<JSONObject> roh = new ArrayList<>();
        for (Object v : archiv(c).getAll().values()) {
            try { roh.add(new JSONObject(String.valueOf(v))); } catch (JSONException ignored) {}
        }
        roh.sort((a, b) -> Long.compare(b.optLong("zeit"), a.optLong("zeit")));
        for (JSONObject o : roh) {
            l.add(von(o));
            if (verlaeufe != null) {
                List<String> v = new ArrayList<>();
                org.json.JSONArray a = o.optJSONArray("verlauf");
                SimpleDateFormat df = new SimpleDateFormat("dd.MM.yy HH:mm", Locale.GERMANY);
                if (a != null) for (int i = 0; i < a.length(); i++)
                    v.add(df.format(new Date(a.optJSONObject(i).optLong("zeit"))) + "  " + a.optJSONObject(i).optString("was"));
                verlaeufe.add(v);
            }
        }
        return l;
    }

    /**
     * Teams liefert eine gerade gesendete Antwort oft erst Sekunden später. Steht im Archiv auf dem Handy schon eine
     * Entscheidung, gilt die – sonst würde eine eben entschiedene Anfrage noch einmal als „offen“ gemeldet.
     */
    static Freigabe aktuell(Context c, Freigabe f) {
        if (!OFFEN.equals(f.status)) return f;
        Freigabe a = ausArchiv(c, f.id);
        return a != null && !OFFEN.equals(a.status) ? a : f;
    }

    static Freigabe ausArchiv(Context c, String id) {
        String s = archiv(c).getString(id, "");
        try { return s.isEmpty() ? null : von(new JSONObject(s)); } catch (JSONException e) { return null; }
    }

    /** Protokoll in die Team-Dateien schreiben: Freigaben/F-….json (SharePoint hebt jede Version auf). */
    static void insTeamArchiv(Context c, Graph g, Freigabe f) throws java.io.IOException {
        String[] ordner = g.dateiOrdner(f.team, f.kanal);
        String s = archiv(c).getString(f.id, f.json().toString());
        g.hochladen(ordner[0], ordner[1], "Freigaben/" + f.id + ".json", s.getBytes(java.nio.charset.StandardCharsets.UTF_8), "application/json", null);
    }

    // ================================================================ Senden

    /** Anfrage senden (Hintergrund-Thread!). */
    static Freigabe anfragen(Context c, Graph g, String team, String kanal, String kanalName, String text, Graph.Person an) throws java.io.IOException {
        Freigabe f = new Freigabe();
        f.zeit = System.currentTimeMillis();
        f.id = neueId(f.zeit);
        f.team = team; f.kanal = kanal; f.kanalName = kanalName;
        f.vonId = TeamsKonto.meineId(c); f.vonName = TeamsKonto.name(c); f.vonTelefon = Einstellungen.telefon(c);
        f.anId = an.id; f.anName = an.name; f.text = text;
        List<Graph.Person> wer = new ArrayList<>();
        wer.add(an);
        JSONObject antwort = g.nachrichtSenden(team, kanal, null, f.anfrageText(), wer);
        f.nachricht = antwort.optString("id", "");
        merken(c, f);
        try { insTeamArchiv(c, g, f); } catch (java.io.IOException ignored) {} // Nachricht ist raus; Protokoll beim nächsten Mal
        return f;
    }

    /** Entscheidung senden (Hintergrund-Thread!): Antwort auf die Anfrage mit @Erwähnung der anfragenden Person. */
    static void entscheiden(Context c, Graph g, Freigabe f, String status, String kommentar) throws java.io.IOException {
        List<Graph.Person> wer = new ArrayList<>();
        if (!f.vonId.isEmpty()) wer.add(new Graph.Person(f.vonId, f.vonName));
        String tel = Einstellungen.telefon(c);
        g.nachrichtSenden(f.team, f.kanal, f.nachricht.isEmpty() ? null : f.nachricht, entscheidungText(f, status, kommentar, tel), wer);
        f.status = status;
        f.kommentar = kommentar == null ? "" : kommentar.trim();
        f.entschiedenAm = System.currentTimeMillis();
        f.entschiedenVon = TeamsKonto.name(c);
        f.entschiedenVonId = TeamsKonto.meineId(c);
        if (ANRUFEN.equals(status)) f.telefonEntscheider = tel;
        merken(c, f);
        try { insTeamArchiv(c, g, f); } catch (java.io.IOException ignored) {}
        FreigabeMeldung.entfernen(c, f);
    }
}
