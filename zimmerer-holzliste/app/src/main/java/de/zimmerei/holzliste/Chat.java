package de.zimmerei.holzliste;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 💬 Firmen-Chat: ein Kanal in Microsoft Teams (z. B. „Firma › Mitarbeiter-Chat“), in der App dargestellt wie ein
 * Gruppenchat. Lesen = Kanal-Beiträge mit Antworten, Senden = Beitrag/Antwort mit echten @Erwähnungen –
 * dadurch landen Erwähnungen automatisch in 🔔 Glocke und Widget.
 */
public final class Chat {

    private Chat() {}

    /** Eine Nachricht im Chat. */
    public static final class Nachricht {
        public String id = "", antwortAuf = "", vonId = "", vonName = "", text = "";
        public long zeit;
        public boolean meine, erwaehntMich;
        /** Bei Antworten: Anfang der Nachricht, auf die geantwortet wurde. */
        public String zitat = "";
        /** Dateien und Fotos: {Name, Link, "bild"/"datei"}. */
        public final List<String[]> anhaenge = new ArrayList<>();
        /** Reaktionen aus Teams: {Emoji, Benutzer-ID, Name (oft leer)}. */
        public final List<String[]> reaktionen = new ArrayList<>();
    }

    // ================================================================ Reaktionen (👍 ❤️ …)

    /** Teams-Reaktionstyp → Emoji („like“ → 👍); neuere Teams liefern das Emoji direkt. */
    static String emoji(String typ) {
        if (typ == null) return "👍";
        switch (typ.toLowerCase(java.util.Locale.ROOT)) {
            case "like": return "👍";
            case "heart": return "❤️";
            case "laugh": return "😆";
            case "surprised": return "😮";
            case "sad": return "😢";
            case "angry": return "😡";
            default: return typ.isEmpty() ? "👍" : typ;
        }
    }

    static void reaktionenLesen(JSONObject m, Nachricht n) {
        JSONArray a = m.optJSONArray("reactions");
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r == null) continue;
            // reactionType ist das Emoji (oder like/heart …); displayName nur bei eigenen Reaktionen („custom“),
            // sonst stünde z. B. „Hundred points“ statt 💯 unter der Blase
            String typ = r.optString("reactionType", "");
            if (typ.isEmpty() || "null".equals(typ) || "custom".equalsIgnoreCase(typ)) typ = r.optString("displayName", "");
            if (typ.isEmpty() || "null".equals(typ)) typ = "like";
            JSONObject u = r.optJSONObject("user");
            JSONObject uu = u == null ? null : u.optJSONObject("user");
            String id = uu == null ? "" : uu.optString("id", "");
            String name = uu == null ? "" : uu.optString("displayName", "");
            if ("null".equals(name)) name = "";
            n.reaktionen.add(new String[]{emoji(typ), id, name});
        }
    }

    /** Bekannte Namen (ID → Name): Absender, Erwähnte und Reagierende mit Namen. */
    static Map<String, String> namenAus(List<JSONObject> roh) {
        Map<String, String> m = new java.util.HashMap<>();
        for (Graph.Person p : personen(roh, null)) m.put(p.id.toLowerCase(java.util.Locale.ROOT), p.name);
        for (JSONObject x : roh) {
            JSONArray a = x.optJSONArray("reactions");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject r = a.optJSONObject(i);
                JSONObject u = r == null ? null : r.optJSONObject("user");
                JSONObject uu = u == null ? null : u.optJSONObject("user");
                if (uu == null) continue;
                String id = uu.optString("id", ""), name = uu.optString("displayName", "");
                if (!id.isEmpty() && !name.isEmpty() && !"null".equals(name)) m.put(id.toLowerCase(java.util.Locale.ROOT), name);
            }
        }
        return m;
    }

    /** Gemerkte Namen (u. a. alle Team-Mitglieder) – damit Reaktionen auch ohne Beitrag der Person einen Namen haben. */
    static Map<String, String> gemerkteNamen(Context c) {
        Map<String, String> m = new java.util.HashMap<>();
        try {
            JSONObject o = new JSONObject(speicher(c).getString("namen", "{}"));
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); m.put(k, o.optString(k)); }
        } catch (Exception ignored) {}
        return m;
    }

    static void namenMerken(Context c, Map<String, String> neu) {
        Map<String, String> m = gemerkteNamen(c);
        if (m.entrySet().containsAll(neu.entrySet())) return;
        m.putAll(neu);
        speicher(c).edit().putString("namen", new JSONObject(m).toString()).apply();
    }

    /** Reaktionen gruppiert: Emoji → Namen (ich = „Du“, zuerst; unbekannt = „Jemand“). */
    static Map<String, List<String>> reaktionsGruppen(Nachricht n, Map<String, String> namen, String ich) {
        Map<String, List<String>> g = new LinkedHashMap<>();
        for (String[] r : n.reaktionen) {
            List<String> l = g.computeIfAbsent(r[0], k -> new ArrayList<>());
            String name;
            if (ich != null && !ich.isEmpty() && ich.equalsIgnoreCase(r[1])) name = "Du";
            else if (!r[2].isEmpty()) name = r[2];
            else {
                String b = namen == null ? null : namen.get(r[1].toLowerCase(java.util.Locale.ROOT));
                name = b == null || b.isEmpty() ? "Jemand" : b;
            }
            if ("Du".equals(name)) l.add(0, name); else l.add(name);
        }
        return g;
    }

    /** „👍 Leopold Göring, Max Polier · ❤️ Chef“; ab 3 Namen je Emoji „👍 Leopold Göring +2“. */
    static String reaktionsZeile(Map<String, List<String>> g) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, List<String>> e : g.entrySet()) {
            if (b.length() > 0) b.append("  ·  ");
            List<String> l = e.getValue();
            b.append(e.getKey()).append(' ');
            if (l.size() <= 2) b.append(String.join(", ", l));
            else b.append(l.get(0)).append(" +").append(l.size() - 1);
        }
        return b.toString();
    }

    /** Fingerabdruck des Verlaufs inkl. Reaktionen – Microsoft ändert bei Reaktionen das Änderungsdatum nicht zuverlässig. */
    static String signatur(List<Nachricht> l) {
        StringBuilder b = new StringBuilder();
        for (Nachricht n : l) {
            b.append(n.id).append('|').append(n.text.hashCode());
            for (String[] r : n.reaktionen) b.append(';').append(r[0]).append(r[1]);
            b.append('\n');
        }
        return b.toString();
    }

    static boolean istBild(String name) {
        String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".heic") || n.endsWith(".webp") || n.endsWith(".gif");
    }

    /** Anhänge einer Teams-Nachricht: Dateien (reference) und eingebettete Bilder. */
    static void anhaengeLesen(JSONObject m, Nachricht n) {
        JSONArray a = m.optJSONArray("attachments");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (x == null || !"reference".equals(x.optString("contentType"))) continue;
            String name = x.optString("name", "Datei");
            n.anhaenge.add(new String[]{name, x.optString("contentUrl", ""), istBild(name) ? "bild" : "datei"});
        }
        JSONObject b = m.optJSONObject("body");
        String html = b == null ? "" : b.optString("content", "");
        java.util.regex.Matcher im = java.util.regex.Pattern.compile("(?i)<img[^>]*>").matcher(html);
        while (im.find()) n.anhaenge.add(new String[]{"Bild (in Teams ansehen)", m.optString("webUrl", ""), "bild"});
    }

    // ================================================================ Einstellung: welcher Kanal

    /** Link für Glocke/Widget: öffnet den Chat in der App. */
    public static final String LINK = "materialliste:chat";

    public static final String TEAM = "chat_team", KANAL = "chat_kanal", NAME = "chat_name";

    private static SharedPreferences prefs(Context c) { return Einstellungen.prefs(c); }

    public static boolean eingerichtet(Context c) { return !teamId(c).isEmpty() && !kanalId(c).isEmpty(); }
    public static String teamId(Context c) { return prefs(c).getString(TEAM, ""); }
    public static String kanalId(Context c) { return prefs(c).getString(KANAL, ""); }
    public static String name(Context c) { return prefs(c).getString(NAME, "Firmen-Chat"); }

    /** Der Firmen-Chat läuft fest im Team „Mitarbeiter“, Kanal „General“ (Allgemein) – keine Auswahl mehr. */
    public static final String FEST_TEAM = "Mitarbeiter";
    static final String FEST = "chat_fest";

    public static boolean festEingerichtet(Context c) { return eingerichtet(c) && prefs(c).getBoolean(FEST, false); }

    /**
     * Team „Mitarbeiter“ und dessen Kanal „General“ suchen und als Firmen-Chat eintragen (im Hintergrund aufrufen).
     * false, wenn es das Team für den Angemeldeten nicht gibt (kein Mitglied).
     */
    public static boolean festEinrichten(Context c, Graph g) throws java.io.IOException {
        if (festEingerichtet(c)) return true;
        Graph.Team t = null;
        for (Graph.Team x : g.meineTeams()) if (x.name != null && x.name.trim().equalsIgnoreCase(FEST_TEAM)) { t = x; break; }
        if (t == null) return false;
        JSONObject k = null;
        try {
            for (JSONObject x : g.kanaele(t.id)) {
                String n = x.optString("displayName").trim();
                if (n.equalsIgnoreCase("General") || n.equalsIgnoreCase("Allgemein")) { k = x; break; }
            }
        } catch (Graph.Fehler f) { /* Kanalliste nicht lesbar – dann den Standardkanal nehmen */ }
        if (k == null) k = g.standardKanal(t.id); // Standardkanal heißt je nach Sprache anders
        String kanal = k.optString("id");
        if (kanal.isEmpty()) return false;
        if (t.id.equals(teamId(c)) && kanal.equals(kanalId(c))) prefs(c).edit().putString(NAME, t.name + " › " + k.optString("displayName", "General")).apply();
        else einrichten(c, t.id, kanal, t.name + " › " + k.optString("displayName", "General"));
        prefs(c).edit().putBoolean(FEST, true).apply();
        return true;
    }

    /** Dateiordner des Teams „Mitarbeiter“ (Kanal General) – dort liegen gemeinsame Firmen-Daten wie die Tätigkeiten. */
    static String[] firmenOrdner(Context c, Graph g) throws java.io.IOException {
        if (!festEinrichten(c, g)) return null;
        String schluessel = teamId(c) + "/" + kanalId(c);
        SharedPreferences p = prefs(c);
        if (schluessel.equals(p.getString("chat_ordner_fuer", "")) && !p.getString("chat_drive", "").isEmpty())
            return new String[]{p.getString("chat_drive", ""), p.getString("chat_ordner", "")};
        String[] o = g.dateiOrdner(teamId(c), kanalId(c));
        p.edit().putString("chat_ordner_fuer", schluessel).putString("chat_drive", o[0]).putString("chat_ordner", o[1]).apply();
        return o;
    }

    public static void einrichten(Context c, String teamId, String kanalId, String name) {
        prefs(c).edit().putString(TEAM, teamId).putString(KANAL, kanalId).putString(NAME, name).apply();
        speicher(c).edit().clear().apply();
    }

    // ================================================================ Gelesen / ungelesen

    private static SharedPreferences speicher(Context c) {
        return c.getApplicationContext().getSharedPreferences("chat", Context.MODE_PRIVATE);
    }

    public static long gelesenBis(Context c) { return speicher(c).getLong("gelesen", 0); }

    public static void gelesen(Context c, long bis) {
        speicher(c).edit().putLong("gelesen", Math.max(bis, gelesenBis(c))).putInt("ungelesen", 0).apply();
    }

    /** Anzahl ungelesener Nachrichten anderer (beim letzten Abruf gezählt). */
    public static int ungelesen(Context c) { return speicher(c).getInt("ungelesen", 0); }

    /** Nach einem Abruf (Chat-Bildschirm oder Glocke): ungelesene Nachrichten zählen und merken. */
    static void zaehlen(Context c, List<Nachricht> l) {
        long g = gelesenBis(c);
        int n = 0;
        for (Nachricht x : l) if (!x.meine && x.zeit > g) n++;
        speicher(c).edit().putInt("ungelesen", n).apply();
    }

    // ================================================================ Nachrichten aus Teams

    /** Beiträge + Antworten eines Kanals → Chatverlauf (älteste zuerst). */
    public static List<Nachricht> aus(List<JSONObject> roh, String ich) {
        Map<String, Nachricht> alle = new LinkedHashMap<>();
        for (JSONObject m : roh) {
            if (!"message".equals(m.optString("messageType", "message"))) continue; // Systemmeldungen
            String geloescht = m.optString("deletedDateTime", "");
            if (!geloescht.isEmpty() && !"null".equals(geloescht)) continue;
            Nachricht n = new Nachricht();
            n.id = m.optString("id");
            n.antwortAuf = m.optString("replyToId", "");
            if ("null".equals(n.antwortAuf)) n.antwortAuf = "";
            JSONObject f = m.optJSONObject("from");
            JSONObject u = f == null ? null : f.optJSONObject("user");
            n.vonId = u == null ? "" : u.optString("id", "");
            n.vonName = u == null ? "" : u.optString("displayName", "");
            JSONObject b = m.optJSONObject("body");
            n.text = text(b == null ? "" : b.optString("content", ""), "html".equalsIgnoreCase(b == null ? "" : b.optString("contentType")));
            n.zeit = Graph.zeit(m.optString("createdDateTime"));
            n.meine = ich != null && !ich.isEmpty() && ich.equalsIgnoreCase(n.vonId);
            n.erwaehntMich = Glocke.erwaehnt(m, ich);
            anhaengeLesen(m, n);
            reaktionenLesen(m, n);
            if (n.text.isEmpty() && n.anhaenge.isEmpty()) continue;
            alle.put(n.id, n);
        }
        List<Nachricht> l = new ArrayList<>(alle.values());
        for (Nachricht n : l) {
            if (n.antwortAuf.isEmpty()) continue;
            Nachricht o = alle.get(n.antwortAuf);
            if (o != null) n.zitat = (o.vonName.isEmpty() ? "" : o.vonName + ": ") + kurz(o.text, 60);
        }
        l.sort((a, b2) -> Long.compare(a.zeit, b2.zeit));
        return l;
    }

    /** HTML aus Teams → lesbarer Text: &lt;at&gt;Name&lt;/at&gt; wird „@Name“, Absätze werden Zeilen. */
    static String text(String inhalt, boolean html) {
        if (inhalt == null) return "";
        if (!html) return inhalt.trim();
        String s = inhalt.replaceAll("(?is)<at[^>]*>(.*?)</at>", "@$1")
                .replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("(?i)</p>\\s*<p[^>]*>", "\n")
                .replaceAll("(?i)<attachment[^>]*>.*?</attachment>", "")
                .replaceAll("(?s)<[^>]*>", "");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'");
        return s.replaceAll("[ \\t]+", " ").replaceAll(" *\n *", "\n").trim();
    }

    /** Personen, die man mit @ erwähnen kann: alle, die im Chat geschrieben haben oder erwähnt wurden (ohne mich). */
    public static List<Graph.Person> personen(List<JSONObject> roh, String ich) {
        Map<String, Graph.Person> p = new LinkedHashMap<>();
        for (JSONObject m : roh) {
            JSONObject f = m.optJSONObject("from");
            JSONObject u = f == null ? null : f.optJSONObject("user");
            if (u != null) dazu(p, u.optString("id"), u.optString("displayName"), ich);
            JSONArray a = m.optJSONArray("mentions");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.optJSONObject(i);
                JSONObject w = x == null ? null : x.optJSONObject("mentioned");
                JSONObject wu = w == null ? null : w.optJSONObject("user");
                if (wu != null) dazu(p, wu.optString("id"), wu.optString("displayName"), ich);
            }
        }
        List<Graph.Person> l = new ArrayList<>(p.values());
        l.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        return l;
    }

    private static void dazu(Map<String, Graph.Person> p, String id, String name, String ich) {
        if (id == null || id.isEmpty() || name == null || name.isEmpty() || "null".equals(name)) return;
        if (ich != null && ich.equalsIgnoreCase(id)) return;
        p.put(id, new Graph.Person(id, name));
    }

    private static String kurz(String s, int n) {
        s = s.replace('\n', ' ');
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }
}
