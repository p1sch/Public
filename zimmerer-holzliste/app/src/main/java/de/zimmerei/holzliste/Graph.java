package de.zimmerei.holzliste;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kleiner Client für Microsoft Graph (Teams, Kanäle, Dateien, Beiträge) – ohne fremde Bibliotheken.
 * Alle Aufrufe blockieren: nur im Hintergrund-Thread verwenden. Der {@link Transport} ist austauschbar (Tests).
 */
public class Graph {

    public static final String BASIS = "https://graph.microsoft.com/v1.0";
    /** Bis zu dieser Größe ein einfacher Upload, darüber eine Upload-Sitzung in Stücken. */
    static final int KLEIN = 4 * 1024 * 1024;
    static final int STUECK = 5 * 320 * 1024; // Vielfaches von 320 KiB (Vorgabe von Microsoft)

    /** HTTP-Schicht. In der App {@link HttpTransport}, in Tests ein nachgebautes Microsoft 365. */
    public interface Transport {
        Antwort senden(String methode, String url, Map<String, String> header, byte[] body) throws IOException;
    }

    /** Liefert ein gültiges Zugriffstoken (erneuert es bei Bedarf). */
    public interface Token {
        String token() throws IOException;
    }

    public static final class Antwort {
        public final int code;
        public final byte[] body;
        public final Map<String, String> header;

        public Antwort(int code, byte[] body, Map<String, String> header) {
            this.code = code;
            this.body = body == null ? new byte[0] : body;
            this.header = header == null ? new HashMap<>() : header;
        }

        public String text() { return new String(body, StandardCharsets.UTF_8); }

        public JSONObject json() throws IOException {
            try {
                return body.length == 0 ? new JSONObject() : new JSONObject(text());
            } catch (JSONException e) {
                throw new IOException("Unerwartete Antwort von Microsoft", e);
            }
        }
    }

    /** Fehler mit HTTP-Code (401 = Anmeldung abgelaufen, 404 = nicht gefunden, 412 = inzwischen geändert …). */
    public static class Fehler extends IOException {
        public final int code;

        public Fehler(int code, String text) {
            super(text);
            this.code = code;
        }
    }

    public static Transport standard = new HttpTransport();

    private final Transport t;
    private final Token token;

    public Graph(Transport t, Token token) {
        this.t = t;
        this.token = token;
    }

    // ================================================================ Teams und Kanäle

    public static final class Team {
        public String id, name, beschreibung;
    }

    /** Alle Teams, in denen der angemeldete Benutzer Mitglied ist (alphabetisch). */
    public List<Team> meineTeams() throws IOException {
        List<Team> out = new ArrayList<>();
        String url = BASIS + "/me/joinedTeams?$select=id,displayName,description";
        while (url != null) {
            JSONObject o = anfrage("GET", url, null, null, null).json();
            JSONArray a = o.optJSONArray("value");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.optJSONObject(i);
                if (x == null) continue;
                Team tm = new Team();
                tm.id = x.optString("id");
                tm.name = x.optString("displayName");
                tm.beschreibung = x.optString("description", "");
                if (tm.beschreibung.equals("null")) tm.beschreibung = "";
                out.add(tm);
            }
            url = o.optString("@odata.nextLink", null);
        }
        out.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        return out;
    }

    /** Eigene Benutzer-ID (für „Wer wurde erwähnt?“). */
    public String meineId() throws IOException {
        return anfrage("GET", BASIS + "/me?$select=id", null, null, null).json().optString("id", "");
    }

    /**
     * Letzte Beiträge eines Kanals mit Antworten (braucht ChannelMessage.Read.All). Liefert Beiträge und Antworten
     * flach als Liste – jedes Objekt wie von Microsoft (from, body, mentions, createdDateTime, webUrl).
     */
    public List<JSONObject> kanalBeitraege(String teamId, String kanalId, int anzahl) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o;
        try {
            o = anfrage("GET", BASIS + "/teams/" + teamId + "/channels/" + kanalId + "/messages?$top=" + anzahl + "&$expand=replies",
                    null, null, null).json();
        } catch (Fehler f) {
            if (f.code != 504 && f.code != 502 && f.code != 503) throw f;
            // Antworten mitladen ist für Microsoft teuer – notfalls nur die Beiträge, dafür weniger
            o = anfrage("GET", BASIS + "/teams/" + teamId + "/channels/" + kanalId + "/messages?$top=" + Math.min(anzahl, 20),
                    null, null, null).json();
        }
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i);
            if (m == null) continue;
            out.add(m);
            JSONArray r = m.optJSONArray("replies");
            if (r != null) for (int k = 0; k < r.length(); k++) if (r.optJSONObject(k) != null) out.add(r.optJSONObject(k));
        }
        return out;
    }

    /** Ungelesene E-Mails im Posteingang (braucht Mail.Read), neueste zuerst. */
    public List<JSONObject> ungeleseneMails(int anzahl) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/me/mailFolders/inbox/messages?$filter=isRead%20eq%20false&$top=" + anzahl
                + "&$select=id,internetMessageId,subject,from,receivedDateTime,bodyPreview,webLink", null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        out.sort((x, y) -> Long.compare(zeit(y.optString("receivedDateTime")), zeit(x.optString("receivedDateTime"))));
        return out;
    }

    /** Kanäle eines Teams: {id, displayName}. */
    public List<JSONObject> kanaele(String teamId) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/teams/" + teamId + "/channels?$select=id,displayName", null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        return out;
    }

    /** Zuletzt aktive Chats (braucht Chat.Read), mit Vorschau der letzten Nachricht. */
    public List<JSONObject> chats(int anzahl) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/me/chats?$top=" + anzahl
                + "&$orderby=lastMessagePreview/createdDateTime%20desc&$expand=lastMessagePreview", null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        return out;
    }

    /** Letzte Nachrichten eines Chats (braucht Chat.Read). */
    public List<JSONObject> chatNachrichten(String chatId, int anzahl) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/chats/" + chatId + "/messages?$top=" + anzahl, null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        return out;
    }

    /** E-Mails, in denen man mit @Namen erwähnt wurde (Microsoft-Graph-Beta, braucht Mail.Read). */
    public List<JSONObject> mailErwaehnungen(int anzahl) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", "https://graph.microsoft.com/beta/me/messages?$filter=mentionsPreview/isMentioned%20eq%20true&$top="
                + anzahl + "&$select=id,internetMessageId,subject,from,receivedDateTime,bodyPreview,webLink", null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        out.sort((x, y) -> Long.compare(zeit(y.optString("receivedDateTime")), zeit(x.optString("receivedDateTime"))));
        return out;
    }

    /** Termine im Kalender zwischen von und bis (ms), früheste zuerst (braucht Calendars.Read). Zeiten kommen in UTC. */
    public List<JSONObject> termine(long von, long bis, int anzahl) throws IOException {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        List<JSONObject> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/me/calendarView?startDateTime=" + f.format(new java.util.Date(von))
                + "&endDateTime=" + f.format(new java.util.Date(bis)) + "&$top=" + anzahl
                + "&$orderby=start/dateTime&$select=subject,start,end,location,isAllDay,isCancelled,webLink,onlineMeeting",
                null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
        return out;
    }

    /** Zeit eines Kalender-Eintrags {dateTime, timeZone} – Microsoft liefert ohne Angabe UTC. */
    public static long kalenderZeit(JSONObject z) {
        if (z == null) return 0;
        String dt = z.optString("dateTime", "");
        if (dt.isEmpty()) return 0;
        String tz = z.optString("timeZone", "UTC");
        String s = dt.replaceAll("\\.\\d+$", "");
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone(tz.isEmpty() ? "UTC" : tz));
            java.util.Date d = f.parse(s);
            return d == null ? 0 : d.getTime();
        } catch (java.text.ParseException e) {
            return 0;
        }
    }

    /** ISO-Zeit von Microsoft („2026-11-30T07:16:24.123Z“) → Millisekunden, 0 wenn unlesbar. */
    public static long zeit(String iso) {
        if (iso == null || iso.isEmpty()) return 0;
        String s = iso.replaceAll("\\.\\d+", "");
        if (s.endsWith("Z")) s = s.substring(0, s.length() - 1) + "+0000";
        s = s.replaceAll("([+-]\\d\\d):(\\d\\d)$", "$1$2");
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US);
            java.util.Date d = f.parse(s);
            return d == null ? 0 : d.getTime();
        } catch (java.text.ParseException e) {
            return 0;
        }
    }

    public String meinName() throws IOException {
        return anfrage("GET", BASIS + "/me?$select=displayName", null, null, null).json().optString("displayName", "");
    }

    /** Standardkanal („Allgemein“) des Teams: {id, displayName}. */
    public JSONObject standardKanal(String teamId) throws IOException {
        return anfrage("GET", BASIS + "/teams/" + teamId + "/primaryChannel?$select=id,displayName", null, null, null).json();
    }

    /** Ordner „Dateien“ des Kanals: liefert {driveId, folderId}. */
    public String[] dateiOrdner(String teamId, String kanalId) throws IOException {
        JSONObject o = anfrage("GET", BASIS + "/teams/" + teamId + "/channels/" + kanalId + "/filesFolder", null, null, null).json();
        JSONObject p = o.optJSONObject("parentReference");
        String drive = p == null ? "" : p.optString("driveId", "");
        if (drive.isEmpty() || o.optString("id", "").isEmpty()) throw new IOException("Dateiordner des Teams nicht gefunden");
        return new String[]{drive, o.optString("id")};
    }

    /** Beitrag im Kanal (HTML). */
    public void beitrag(String teamId, String kanalId, String html) throws IOException {
        try {
            JSONObject b = new JSONObject();
            JSONObject body = new JSONObject();
            body.put("contentType", "html");
            body.put("content", html);
            b.put("body", body);
            anfrage("POST", BASIS + "/teams/" + teamId + "/channels/" + kanalId + "/messages",
                    b.toString().getBytes(StandardCharsets.UTF_8), "application/json", null);
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    /** Eine Person zum Erwähnen (Microsoft-Konto-ID + Anzeigename). */
    public static final class Person {
        public final String id, name;

        public Person(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    /**
     * Chat-Nachricht in einen Kanal senden – als neuer Beitrag oder (antwortAuf != null) als Antwort. Jedes „@Name“ einer
     * erwähnten Person wird eine echte Teams-Erwähnung (die Person bekommt eine Benachrichtigung).
     */
    /** Mitglieder eines Teams (braucht TeamMember.Read.All), alphabetisch. */
    public List<Person> mitglieder(String teamId) throws IOException {
        List<Person> out = new ArrayList<>();
        JSONObject o = anfrage("GET", BASIS + "/teams/" + teamId + "/members", null, null, null).json();
        JSONArray a = o.optJSONArray("value");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i);
            if (m == null) continue;
            String id = m.optString("userId", ""), name = m.optString("displayName", "");
            if (!id.isEmpty() && !name.isEmpty() && !"null".equals(name)) out.add(new Person(id, name));
        }
        out.sort((x, y) -> x.name.compareToIgnoreCase(y.name));
        return out;
    }

    public JSONObject nachrichtSenden(String teamId, String kanalId, String antwortAuf, String text, List<Person> erwaehnt) throws IOException {
        return nachrichtSenden(teamId, kanalId, antwortAuf, text, erwaehnt, null);
    }

    /** GUID einer Datei für Teams-Anhänge: aus dem eTag „"{GUID},3"“. */
    static String guid(Datei d) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\{?([0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12})").matcher(d.eTag == null ? "" : d.eTag);
        return m.find() ? m.group(1).toLowerCase(java.util.Locale.ROOT) : java.util.UUID.randomUUID().toString();
    }

    /** Nachricht mit Dateien (vorher in die Team-Dateien hochgeladen) als Teams-Anhänge. */
    public JSONObject nachrichtSenden(String teamId, String kanalId, String antwortAuf, String text, List<Person> erwaehnt,
                                      List<Datei> anhaenge) throws IOException {
        try {
            JSONObject b = new JSONObject();
            JSONObject body = new JSONObject();
            body.put("contentType", "html");
            StringBuilder html = new StringBuilder(text.trim().isEmpty() ? "" : chatHtml(text, erwaehnt));
            JSONArray an = new JSONArray();
            if (anhaenge != null) for (Datei d : anhaenge) {
                String g = guid(d);
                html.append("<attachment id=\"").append(g).append("\"></attachment>");
                an.put(new JSONObject().put("id", g).put("contentType", "reference").put("contentUrl", d.webUrl).put("name", d.name));
            }
            body.put("content", html.toString());
            b.put("body", body);
            if (an.length() > 0) b.put("attachments", an);
            JSONArray m = new JSONArray();
            int n = 0;
            for (Person p : erwaehnt) {
                if (!text.contains("@" + p.name)) continue;
                JSONObject u = new JSONObject();
                u.put("id", p.id);
                u.put("displayName", p.name);
                u.put("userIdentityType", "aadUser");
                JSONObject x = new JSONObject();
                x.put("id", n++);
                x.put("mentionText", p.name);
                x.put("mentioned", new JSONObject().put("user", u));
                m.put(x);
            }
            if (m.length() > 0) b.put("mentions", m);
            String url = BASIS + "/teams/" + teamId + "/channels/" + kanalId + "/messages"
                    + (antwortAuf == null || antwortAuf.isEmpty() ? "" : "/" + antwortAuf + "/replies");
            return anfrage("POST", url, b.toString().getBytes(StandardCharsets.UTF_8), "application/json", null).json();
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    /** Text → HTML für Teams: Zeilenumbrüche, Sonderzeichen, „@Name“ → &lt;at id="n"&gt;Name&lt;/at&gt;. */
    static String chatHtml(String text, List<Person> erwaehnt) {
        String h = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
        int n = 0;
        for (Person p : erwaehnt) {
            String name = p.name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
            String such = "@" + name;
            int i = h.indexOf(such);
            if (i < 0) continue;
            h = h.substring(0, i) + "<at id=\"" + (n++) + "\">" + name + "</at>" + h.substring(i + such.length());
        }
        return "<p>" + h.replace("\n", "<br>") + "</p>";
    }

    // ================================================================ Dateien

    public static final class Datei {
        public String id, eTag, webUrl, name;
        public long groesse;
        /** Wer die Datei zuletzt geändert hat und wann (für die 🔔 Glocke). */
        public String geaendertVon = "";
        public long geaendertAm;

        static Datei von(JSONObject o) {
            Datei d = new Datei();
            d.id = o.optString("id");
            d.eTag = o.optString("eTag");
            d.webUrl = o.optString("webUrl");
            d.name = o.optString("name");
            d.groesse = o.optLong("size", 0);
            JSONObject von = o.optJSONObject("lastModifiedBy");
            JSONObject u = von == null ? null : von.optJSONObject("user");
            if (u != null) d.geaendertVon = u.optString("displayName", "");
            d.geaendertAm = zeit(o.optString("lastModifiedDateTime", ""));
            return d;
        }
    }

    /** Datei unter einem Pfad im Ordner, null wenn es sie nicht gibt. */
    public Datei datei(String drive, String ordner, String pfad) throws IOException {
        try {
            return Datei.von(anfrage("GET", item(drive, ordner, pfad) + "?$select=id,eTag,webUrl,name,size,lastModifiedBy,lastModifiedDateTime", null, null, null).json());
        } catch (Fehler f) {
            if (f.code == 404) return null;
            throw f;
        }
    }

    /** Inhalt eines Ordners im Team-Speicher (ordner null = oberste Ebene): Ordner zuerst, dann Dateien, je alphabetisch. */
    public List<JSONObject> ordnerInhalt(String drive, String ordner) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        String url = BASIS + "/drives/" + drive + (ordner == null || ordner.isEmpty() ? "/root" : "/items/" + ordner)
                + "/children?$select=id,name,size,folder,file,lastModifiedDateTime&$top=200";
        while (url != null) {
            JSONObject o = anfrage("GET", url, null, null, null).json();
            JSONArray a = o.optJSONArray("value");
            if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
            url = o.optString("@odata.nextLink", null);
            if ("".equals(url)) url = null;
        }
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.GERMANY);
        out.sort((x, y) -> {
            int fx = x.has("folder") ? 0 : 1, fy = y.has("folder") ? 0 : 1;
            return fx != fy ? fx - fy : col.compare(x.optString("name"), y.optString("name"));
        });
        return out;
    }

    /** JSON-Datei im eigenen OneDrive unter Apps/Materialliste (null, wenn es sie noch nicht gibt). */
    public JSONObject meineDatei(String name) throws IOException {
        try {
            byte[] b = anfrage("GET", BASIS + "/me/drive/root:/Apps/Materialliste/" + name + ":/content", null, null, null).body;
            return new JSONObject(new String(b, StandardCharsets.UTF_8));
        } catch (Fehler f) {
            if (f.code == 404) return null;
            throw f;
        } catch (JSONException e) {
            return null;
        }
    }

    public void meineDateiSpeichern(String name, byte[] inhalt) throws IOException {
        anfrage("PUT", BASIS + "/me/drive/root:/Apps/Materialliste/" + name + ":/content", inhalt, "application/json", null);
    }

    /** Inhalt eines Unterordners per Pfad (z. B. „Materialliste/Fotos“); leer, wenn es ihn nicht gibt. */
    public List<JSONObject> kinder(String drive, String ordner, String pfad) throws IOException {
        List<JSONObject> out = new ArrayList<>();
        String url = item(drive, ordner, pfad) + ":/children?$select=id,name,size,folder,file,lastModifiedDateTime&$top=200";
        try {
            while (url != null) {
                JSONObject o = anfrage("GET", url, null, null, null).json();
                JSONArray a = o.optJSONArray("value");
                if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.optJSONObject(i));
                url = o.optString("@odata.nextLink", null);
                if ("".equals(url)) url = null;
            }
        } catch (Fehler f) {
            if (f.code == 404) return out;
            throw f;
        }
        return out;
    }

    /** Datei im Team löschen (landet im Papierkorb von SharePoint). */
    public void loeschen(String drive, String itemId) throws IOException {
        try {
            anfrage("DELETE", BASIS + "/drives/" + drive + "/items/" + itemId, null, null, null);
        } catch (Fehler f) {
            if (f.code != 404) throw f; // schon weg
        }
    }

    /** Kleines Vorschaubild einer Datei (Microsoft rechnet es aus); null, wenn es keins gibt. */
    public byte[] vorschau(String drive, String itemId) throws IOException {
        try {
            return anfrage("GET", BASIS + "/drives/" + drive + "/items/" + itemId + "/thumbnails/0/medium/content", null, null, null).body;
        } catch (Fehler f) {
            return null;
        }
    }

    public byte[] laden(String drive, String itemId) throws IOException {
        return anfrage("GET", BASIS + "/drives/" + drive + "/items/" + itemId + "/content", null, null, null).body;
    }

    /**
     * Lädt hoch (legt fehlende Ordner an). wennETag: nur überschreiben, wenn die Datei noch diesen Stand hat
     * (sonst {@link Fehler} 412); "" = nur anlegen, wenn es sie noch nicht gibt; null = immer überschreiben.
     */
    public Datei hochladen(String drive, String ordner, String pfad, byte[] daten, String typ, String wennETag) throws IOException {
        if (daten.length <= KLEIN) {
            String url = item(drive, ordner, pfad) + ":/content" + ("".equals(wennETag) ? "?@microsoft.graph.conflictBehavior=fail" : "");
            return Datei.von(anfrage("PUT", url, daten, typ, wennETag == null || wennETag.isEmpty() ? null : wennETag).json());
        }
        // große Datei (PDF mit vielen Fotos): Upload-Sitzung
        try {
            JSONObject b = new JSONObject();
            JSONObject it = new JSONObject();
            it.put("@microsoft.graph.conflictBehavior", "".equals(wennETag) ? "fail" : "replace");
            b.put("item", it);
            JSONObject s = anfrage("POST", item(drive, ordner, pfad) + ":/createUploadSession",
                    b.toString().getBytes(StandardCharsets.UTF_8), "application/json", wennETag == null || wennETag.isEmpty() ? null : wennETag).json();
            String upload = s.optString("uploadUrl");
            Antwort letzte = null;
            for (int von = 0; von < daten.length; von += STUECK) {
                int bis = Math.min(daten.length, von + STUECK);
                byte[] teil = java.util.Arrays.copyOfRange(daten, von, bis);
                Map<String, String> h = new HashMap<>();
                h.put("Content-Range", "bytes " + von + "-" + (bis - 1) + "/" + daten.length);
                letzte = t.senden("PUT", upload, h, teil); // Upload-URL ist vorab berechtigt: ohne Token
                if (letzte.code >= 300) throw new Fehler(letzte.code, fehlertext(letzte));
            }
            return Datei.von(letzte.json());
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    /** URL eines Elements über seinen Pfad relativ zum Ordner, z. B. „Materialliste/baustelle.json“. */
    static String item(String drive, String ordner, String pfad) {
        StringBuilder p = new StringBuilder();
        for (String teil : pfad.split("/")) {
            if (teil.isEmpty()) continue;
            if (p.length() > 0) p.append('/');
            try {
                p.append(URLEncoder.encode(teil, "UTF-8").replace("+", "%20"));
            } catch (java.io.UnsupportedEncodingException e) {
                throw new RuntimeException(e);
            }
        }
        return BASIS + "/drives/" + drive + "/items/" + ordner + ":/" + p;
    }

    // ================================================================ HTTP

    /** Wartezeit vor dem Wiederholen bei 502/504 (Tests: 0). */
    static long wartenMs = 1500;

    private Antwort anfrage(String methode, String url, byte[] body, String typ, String ifMatch) throws IOException {
        Map<String, String> h = new HashMap<>();
        h.put("Authorization", "Bearer " + token.token());
        h.put("Accept", "application/json");
        if (typ != null) h.put("Content-Type", typ);
        if (ifMatch != null) h.put("If-Match", ifMatch);
        Antwort a = t.senden(methode, url, h, body);
        if ((a.code == 502 || a.code == 504) && "GET".equals(methode)) {
            // Microsoft hat nicht rechtzeitig geantwortet: kurz warten, einmal wiederholen
            try { Thread.sleep(wartenMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            a = t.senden(methode, url, h, body);
        }
        if (a.code == 429 || a.code == 503) {
            // Microsoft bremst: kurz warten (Retry-After), dann einmal wiederholen
            long s = 2;
            try { s = Math.min(30, Long.parseLong(a.header.getOrDefault("Retry-After", "2"))); } catch (NumberFormatException ignored) {}
            try { Thread.sleep(s * 1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            a = t.senden(methode, url, h, body);
        }
        if (a.code >= 300) throw new Fehler(a.code, fehlertext(a));
        return a;
    }

    static String fehlertext(Antwort a) {
        try {
            JSONObject e = new JSONObject(a.text()).optJSONObject("error");
            if (e != null && !e.optString("message").isEmpty()) return "Microsoft: " + e.optString("message") + " (" + a.code + ")";
        } catch (JSONException ignored) {
            // kein JSON
        }
        switch (a.code) {
            case 401: return "Anmeldung abgelaufen – bitte neu anmelden";
            case 403: return "Keine Berechtigung (fehlt die Freigabe durch den Admin?)";
            case 404: return "Nicht gefunden";
            default: return "Fehler " + a.code + " von Microsoft";
        }
    }

    /** Echte Verbindung über HttpURLConnection. */
    public static final class HttpTransport implements Transport {
        @Override
        public Antwort senden(String methode, String url, Map<String, String> header, byte[] body) throws IOException {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setRequestMethod(methode);
            c.setInstanceFollowRedirects(true);
            for (Map.Entry<String, String> e : header.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
            if (body != null) {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                try (OutputStream out = c.getOutputStream()) {
                    out.write(body);
                }
            } else if (methode.equals("POST") || methode.equals("PUT")) {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(0);
                c.getOutputStream().close();
            }
            int code = c.getResponseCode();
            Map<String, String> h = new HashMap<>();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
                if (e.getKey() != null && !e.getValue().isEmpty()) h.put(e.getKey(), e.getValue().get(0));
            }
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            byte[] daten = new byte[0];
            if (in != null) {
                try (InputStream i = in) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = i.read(buf)) > 0) bos.write(buf, 0, n);
                    daten = bos.toByteArray();
                }
            }
            c.disconnect();
            return new Antwort(code, daten, h);
        }
    }
}
