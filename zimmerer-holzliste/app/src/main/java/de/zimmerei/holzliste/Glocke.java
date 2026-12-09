package de.zimmerei.holzliste;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 🔔 Glocke auf der Startseite: neuer Stand in Team-Baustellen (jemand anders hat gespeichert), Erwähnungen
 * mit deinem Namen in den Kanälen deiner Baustellen-Teams und ungelesene Outlook-E-Mails.
 * Abgerufen wird im Hintergrund beim Öffnen der Startseite; das Ergebnis liegt zwischengespeichert vor.
 */
public final class Glocke {

    private Glocke() {}

    public static final String AENDERUNG = "aenderung", ERWAEHNUNG = "erwaehnung", MAIL = "mail", TERMIN = "termin", FREIGABE = "freigabe";
    /** Link für Glocke/Widget: öffnet die Freigabe in der App. */
    public static final String FREIGABE_LINK = "materialliste:freigabe:";
    static final int MAX_MAILS = 25, MAX_BEITRAEGE = 25, MAX_CHATS = 20, MAX_KANAELE = 25, MAX_TERMINE = 30;
    static final long TAG = 24L * 3600 * 1000;

    /** Ein Eintrag in der Glocke. */
    public static final class Eintrag {
        public String art = "", titel = "", text = "", link = "", baustelle = "";
        /** Feste ID der Nachricht bei Microsoft (Teams-Nachricht, Mail) – ändert sich nicht, wenn die Mail verschoben wird. */
        public String id = "";
        public long zeit;
        /** Nur Termine: Ende und ganztägig. */
        public long ende;
        public boolean ganztag;

        JSONObject json() throws org.json.JSONException {
            JSONObject o = new JSONObject();
            o.put("art", art); o.put("titel", titel); o.put("text", text); o.put("link", link);
            o.put("baustelle", baustelle); o.put("zeit", zeit);
            if (!id.isEmpty()) o.put("id", id);
            if (ende > 0) o.put("ende", ende);
            if (ganztag) o.put("ganztag", true);
            return o;
        }

        static Eintrag von(JSONObject o) {
            Eintrag e = new Eintrag();
            e.art = o.optString("art"); e.titel = o.optString("titel"); e.text = o.optString("text");
            e.link = o.optString("link"); e.baustelle = o.optString("baustelle"); e.zeit = o.optLong("zeit");
            e.ende = o.optLong("ende"); e.ganztag = o.optBoolean("ganztag");
            e.id = o.optString("id", "");
            return e;
        }
    }

    /** Ergebnis eines Abrufs: Einträge (neueste zuerst) und Hinweise, was nicht ging. */
    public static final class Stand {
        public final List<Eintrag> eintraege = new ArrayList<>();
        public final List<String> hinweise = new ArrayList<>();
        public long abgerufen;
        /** Beim Abruf war kein Internet (dann gilt der letzte Stand weiter). */
        transient boolean offline;
        /** Beim Abruf gefundene Freigaben (für die Benachrichtigungen). */
        transient final List<Freigabe> freigaben = new ArrayList<>();
    }

    /** Kein Netz (Funkloch, WLAN-Wechsel, Datensparen) – kein Fehler von Microsoft. */
    static boolean netzFehler(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause())
            if (t instanceof java.net.UnknownHostException || t instanceof java.net.ConnectException
                    || t instanceof java.net.SocketTimeoutException || t instanceof java.net.NoRouteToHostException
                    || t instanceof javax.net.ssl.SSLException && String.valueOf(t.getMessage()).contains("reset")) return true;
        return false;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("glocke", Context.MODE_PRIVATE);
    }

    // ================================================================ Status je Meldung: gesehen (in Bearbeitung) / erledigt

    public static final String GESEHEN = "gesehen", ERLEDIGT = "erledigt";

    private static SharedPreferences status(Context c) {
        return c.getApplicationContext().getSharedPreferences("glocke_status", Context.MODE_PRIVATE);
    }

    /**
     * Fester Schlüssel einer Meldung. Mit Microsoft-ID (Teams-Nachricht, Mail): nur Art + ID – der Link einer Mail ändert
     * sich nämlich, wenn sie verschoben oder archiviert wird, und dann klingelte die Meldung früher erneut.
     */
    public static String schluessel(Eintrag e) {
        if (e.id != null && !e.id.isEmpty()) return uuid(e.art + "|id|" + e.id);
        return alterSchluessel(e);
    }

    /** Schlüssel bis Version 2.0.49 (ohne ID) – damit schon abgehakte Meldungen abgehakt bleiben. */
    static String alterSchluessel(Eintrag e) {
        return uuid(e.art + "|" + e.baustelle + "|" + e.link + "|" + e.titel + "|" + (e.titel.startsWith("⚠") ? 0 : e.zeit));
    }

    private static String uuid(String s) {
        return java.util.UUID.nameUUIDFromBytes(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }

    /** "", {@link #GESEHEN} oder {@link #ERLEDIGT}. */
    /** „⚠ zwei Stände“: bleibt stehen, bis der Konflikt geklärt ist – nicht wegwischbar, kein gemerkter Status. */
    static boolean konflikt(Eintrag e) { return AENDERUNG.equals(e.art) && e.titel != null && e.titel.startsWith("⚠"); }

    public static String status(Context c, Eintrag e) {
        if (konflikt(e)) return "";
        String k = schluessel(e);
        String v = status(c).getString(k, "");
        if (v.isEmpty() && e.id != null && !e.id.isEmpty()) { // alter Schlüssel? übernehmen
            String alt = status(c).getString(alterSchluessel(e), "");
            if (!alt.isEmpty()) { status(c).edit().putString(k, alt).apply(); v = alt; }
        }
        return wert(v);
    }

    static String statusVon(Context c, String schluessel) { return wert(status(c).getString(schluessel, "")); }

    /** „erledigt:1733…“ → „erledigt“; „offen:…“ → „“. */
    private static String wert(String v) {
        int i = v.indexOf(':');
        String s = i < 0 ? v : v.substring(0, i);
        return OFFEN.equals(s) ? "" : s;
    }

    /** Zurück auf offen (wird gespeichert, damit es auch auf anderen Geräten ankommt). */
    static final String OFFEN = "offen";

    /** Status setzen (null/"" = zurück auf offen). Alte Einträge (> 60 Tage) werden dabei aufgeräumt. */
    public static void setzeStatus(Context c, String schluessel, String s) {
        SharedPreferences p = status(c);
        SharedPreferences.Editor ed = p.edit();
        long jetzt = System.currentTimeMillis();
        for (Map.Entry<String, ?> x : p.getAll().entrySet()) {
            String v = String.valueOf(x.getValue());
            int i = v.indexOf(':');
            try { if (i > 0 && jetzt - Long.parseLong(v.substring(i + 1)) > 60 * TAG) ed.remove(x.getKey()); } catch (NumberFormatException ignored) {}
        }
        ed.putString(schluessel, (s == null || s.isEmpty() ? OFFEN : s) + ":" + jetzt);
        ed.commit();
    }

    // ---------------------------------------------------------------- Abgleich über OneDrive (Neuinstallation, mehrere Geräte)

    static final String STATUS_DATEI = "glocke-status.json";

    /**
     * Status mit der Datei im eigenen OneDrive (Apps/Materialliste) abgleichen: je Meldung gilt die jüngste Änderung.
     * So bleibt „erledigt“ auch nach einer Neuinstallation und auf allen Geräten erledigt.
     */
    static synchronized void statusAbgleichen(Context c, Graph g) throws IOException {
        JSONObject fern = g.meineDatei(STATUS_DATEI);
        SharedPreferences p = status(c);
        SharedPreferences.Editor ed = p.edit();
        JSONObject zusammen = new JSONObject();
        boolean hoch = false;
        long grenze = System.currentTimeMillis() - 60 * TAG;
        java.util.Set<String> keys = new java.util.HashSet<>(p.getAll().keySet());
        if (fern != null) { java.util.Iterator<String> it = fern.keys(); while (it.hasNext()) keys.add(it.next()); }
        try {
            for (String k : keys) {
                String l = String.valueOf(p.getAll().containsKey(k) ? p.getAll().get(k) : "");
                String r = fern == null ? "" : fern.optString(k, "");
                long tl = zeitVon(l), tr = zeitVon(r);
                String neu = tl >= tr ? l : r;
                if (zeitVon(neu) < grenze) { ed.remove(k); if (!r.isEmpty()) hoch = true; continue; } // aufräumen
                if (!neu.equals(l)) ed.putString(k, neu);
                if (!neu.equals(r)) hoch = true;
                zusammen.put(k, neu);
            }
        } catch (org.json.JSONException ex) {
            throw new IOException(ex);
        }
        ed.commit();
        if (hoch || fern == null) g.meineDateiSpeichern(STATUS_DATEI, zusammen.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static long zeitVon(String v) {
        int i = v == null ? -1 : v.indexOf(':');
        try { return i < 0 ? 0 : Long.parseLong(v.substring(i + 1)); } catch (NumberFormatException e) { return 0; }
    }

    /** Nach Gesehen/Erledigt: im Hintergrund hochladen (ohne Netz beim nächsten Abruf). */
    public static void statusSpaeterAbgleichen(Context c) {
        if (!TeamsKonto.angemeldet(c) || testModus) return;
        Context app = c.getApplicationContext();
        new Thread(() -> { try { statusAbgleichen(app, TeamSync.graph(app)); } catch (Throwable ignored) {} }).start();
    }

    /**
     * Antwort auf meine Freigabe-Anfrage angesehen: Ablauf abgeschlossen → erledigt, und zwar endgültig
     * („Erledigte wieder anzeigen“ holt sie nicht zurück).
     */
    static void freigabeFertig(Context c, Eintrag e) {
        String k = schluessel(e);
        setzeStatus(c, k, ERLEDIGT);
        java.util.Set<String> s = new java.util.HashSet<>(fertigeFreigaben(c));
        s.add(k);
        c.getSharedPreferences("glocke_fertig", Context.MODE_PRIVATE).edit().putStringSet("keys", s).apply();
    }

    private static java.util.Set<String> fertigeFreigaben(Context c) {
        return c.getSharedPreferences("glocke_fertig", Context.MODE_PRIVATE).getStringSet("keys", java.util.Collections.emptySet());
    }

    /** Alle erledigten wieder anzeigen (außer abgeschlossene Freigaben). Gibt die Anzahl zurück. */
    public static int erledigteZurueck(Context c) {
        SharedPreferences p = status(c);
        SharedPreferences.Editor ed = p.edit();
        int n = 0;
        long jetzt = System.currentTimeMillis();
        java.util.Set<String> fertig = fertigeFreigaben(c);
        for (Map.Entry<String, ?> x : p.getAll().entrySet())
            if (String.valueOf(x.getValue()).startsWith(ERLEDIGT) && !fertig.contains(x.getKey())) { ed.putString(x.getKey(), OFFEN + ":" + jetzt); n++; }
        ed.commit();
        return n;
    }

    /** Gesehen-/Erledigt-Knöpfe und Erinnerungston nur bei Erwähnungen – Änderungen, Mails und Termine werden nur angezeigt. */
    public static boolean abhakbar(Eintrag e) { return ERWAEHNUNG.equals(e.art); }

    /** Meldungen, die noch niemand angefasst hat (weder gesehen noch erledigt) – für den Erinnerungston. */
    public static List<Eintrag> offene(Context c) {
        long ab = Math.max(System.currentTimeMillis() - 3 * TAG, prefs(c).getLong("erinnerungSeit", 0));
        List<Eintrag> l = new ArrayList<>();
        for (Eintrag e : gespeichert(c).eintraege)
            if (abhakbar(e) && (e.zeit == 0 || e.zeit >= ab) && status(c, e).isEmpty()) l.add(e);
        return l;
    }

    /** Ab wann Meldungen für die Erinnerung zählen (beim ersten Einschalten: ab jetzt, nicht alles Alte). */
    static void erinnerungAb(Context c) {
        if (prefs(c).getLong("erinnerungSeit", 0) == 0) prefs(c).edit().putLong("erinnerungSeit", System.currentTimeMillis() - TAG).apply();
    }

    // ================================================================ Gelesen / Anzahl

    /** Wann die Glocke zuletzt geöffnet wurde – was danach kam, gilt als neu. */
    public static long gesehenAm(Context c) { return prefs(c).getLong("gesehen", 0); }

    public static void gesehen(Context c) { prefs(c).edit().putLong("gesehen", System.currentTimeMillis()).apply(); }

    /** Anzahl neuer Einträge seit dem letzten Öffnen (für die Zahl an der Glocke). */
    public static int neu(Context c) {
        long g = gesehenAm(c);
        int n = 0;
        for (Eintrag e : gespeichert(c).eintraege) {
            if (TERMIN.equals(e.art)) continue; // Termine sind keine „Neuigkeit“
            if (!status(c, e).isEmpty()) continue; // schon gesehen oder erledigt
            if (e.zeit > g || (AENDERUNG.equals(e.art) && e.zeit == 0)) n++;
        }
        return n;
    }

    public static Stand gespeichert(Context c) {
        Stand s = new Stand();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("stand", "{}"));
            JSONArray a = o.optJSONArray("eintraege");
            if (a != null) for (int i = 0; i < a.length(); i++) s.eintraege.add(Eintrag.von(a.getJSONObject(i)));
            JSONArray h = o.optJSONArray("hinweise");
            if (h != null) for (int i = 0; i < h.length(); i++) s.hinweise.add(h.getString(i));
            s.abgerufen = o.optLong("abgerufen");
        } catch (Exception ignored) {
        }
        return s;
    }

    private static void speichern(Context c, Stand s) {
        try {
            JSONArray a = new JSONArray();
            for (Eintrag e : s.eintraege) a.put(e.json());
            JSONObject o = new JSONObject();
            o.put("eintraege", a);
            o.put("hinweise", new JSONArray(s.hinweise));
            o.put("abgerufen", s.abgerufen);
            prefs(c).edit().putString("stand", o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // ================================================================ Abrufen (Hintergrund-Thread)

    /** Holt alles neu (im Hintergrund aufrufen). Fehler einer Quelle landen als Hinweis, die anderen laufen weiter. */
    public static Stand abrufen(Context c) {
        Stand s = new Stand();
        s.abgerufen = System.currentTimeMillis();
        boolean angemeldet = TeamsKonto.angemeldet(c);
        Graph g = angemeldet ? TeamSync.graph(c) : null;

        if (Einstellungen.glockeAenderungen(c)) sicher(s, "Team-Baustellen", () -> aenderungen(c, g, s));
        if (angemeldet) {
            try { statusAbgleichen(c, g); } catch (Exception ignored) {} // erledigt/gesehen von anderen Geräten
            java.util.List<String> fehlt = testModus ? new ArrayList<>() : TeamsKonto.fehlendeScopes(c);
            if (!fehlt.isEmpty())
                s.hinweise.add("Für " + rechteText(fehlt) + " einmal neu bei Microsoft anmelden (⚙️ Einstellungen → 🔔 Glocke).");
            if (Einstellungen.glockeErwaehnungen(c) && darf(c, TeamsKonto.KANAL_LESEN)) sicher(s, "Teams-Erwähnungen", () -> erwaehnungen(c, g, s));
            if (Einstellungen.glockeChats(c) && darf(c, TeamsKonto.CHAT)) sicher(s, "Chat-Erwähnungen", () -> chatErwaehnungen(c, g, s));
            if (Einstellungen.glockeMailErwaehnungen(c) && darf(c, TeamsKonto.MAIL)) sicher(s, "E-Mail-Erwähnungen", () -> mailErwaehnungen(g, s));
            if (Einstellungen.glockeMails(c) && darf(c, TeamsKonto.MAIL)) sicher(s, "E-Mails", () -> mails(g, s));
            if (Einstellungen.glockeTermine(c) && darf(c, TeamsKonto.KALENDER)) sicher(s, "Termine", () -> termine(g, s));
        } else if (Einstellungen.glockeMicrosoft(c)) {
            s.hinweise.add("Mit Microsoft verbinden, dann erscheinen hier Erwähnungen, E-Mails und Termine.");
        }
        s.eintraege.sort((a, b) -> Long.compare(b.zeit, a.zeit));
        if (s.offline) {
            // Ohne Netz: den letzten Stand behalten (nicht überschreiben) und das freundlich sagen
            Stand alt = gespeichert(c);
            alt.hinweise.clear();
            alt.hinweise.add("📶 Gerade keine Internetverbindung – angezeigt wird der letzte Stand"
                    + (alt.abgerufen > 0 ? " von " + new java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY).format(new java.util.Date(alt.abgerufen)) + " Uhr" : "")
                    + ". Sobald wieder Netz da ist, aktualisiert sich alles von selbst.");
            alt.offline = true;
            try { MaterialWidget.datenGeaendert(c); } catch (Throwable ignored) {}
            return alt;
        }
        speichern(c, s);
        try { FreigabeMeldung.melden(c, s.freigaben); } catch (Throwable ignored) {}
        try { MaterialWidget.datenGeaendert(c); } catch (Throwable ignored) {}
        try { Erinnerung.pruefen(c); } catch (Throwable ignored) {}
        return s;
    }

    /** Eine Quelle abrufen; unerwartete Fehler werden zum Hinweis statt die App abstürzen zu lassen. */
    private static void sicher(Stand s, String was, Runnable r) {
        try { r.run(); } catch (RuntimeException e) { s.hinweise.add(was + ": " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " – " + e.getMessage())); }
    }

    /** Nur für Tests: Rechte-Prüfung überspringen. */
    static boolean testModus;

    private static boolean darf(Context c, String scope) {
        return testModus || TeamsKonto.hat(c, scope);
    }

    private static String rechteText(java.util.List<String> fehlt) {
        java.util.List<String> t = new ArrayList<>();
        if (fehlt.contains(TeamsKonto.KANAL_LESEN)) t.add("Erwähnungen in Kanälen");
        if (fehlt.contains(TeamsKonto.CHAT)) t.add("Chats");
        if (fehlt.contains(TeamsKonto.MAIL)) t.add("E-Mails");
        if (fehlt.contains(TeamsKonto.KALENDER)) t.add("Termine");
        if (fehlt.contains(TeamsKonto.MITGLIEDER)) t.add("Aufgaben zuweisen");
        return android.text.TextUtils.join(", ", t);
    }

    /** Team-Baustellen, bei denen jemand anders inzwischen gespeichert hat. */
    static void aenderungen(Context c, Graph g, Stand s) {
        for (Holzliste h : Storage.alle(c)) {
            if (!TeamSync.verknuepft(h)) continue;
            if (TeamSync.konflikt(c, h.id)) {
                Eintrag e = new Eintrag();
                e.art = AENDERUNG; e.baustelle = h.id; e.zeit = System.currentTimeMillis();
                e.titel = "⚠ " + h.titel() + ": zwei Stände";
                e.text = "Im Team und auf dem Handy wurde gleichzeitig geändert – antippen und klären";
                s.eintraege.add(e);
                continue;
            }
            if (g == null) continue;
            try {
                Graph.Datei d = g.datei(h.teamDrive, h.teamOrdner, TeamSync.DATEI);
                String bekannt = TeamSync.bekannterETag(c, h.id);
                if (d == null || bekannt.isEmpty() || d.eTag.equals(bekannt)) continue;
                Eintrag e = new Eintrag();
                e.art = AENDERUNG; e.baustelle = h.id; e.zeit = d.geaendertAm;
                e.titel = "📋 " + h.titel() + ": neuer Stand im Team";
                e.text = (d.geaendertVon.isEmpty() ? "Jemand im Team" : d.geaendertVon) + " hat geändert – antippen zum Laden";
                s.eintraege.add(e);
            } catch (IOException ex) {
                hinweis(s, "Teams", ex);
                return;
            }
        }
    }

    /** Erwähnungen mit deinem Namen in den Kanälen deiner Baustellen-Teams. */
    static void erwaehnungen(Context c, Graph g, Stand s) {
        String ich;
        try {
            ich = meineId(c, g);
        } catch (IOException ex) {
            hinweis(s, "Teams-Erwähnungen", ex);
            altesBehalten(c, s, null);
            return;
        }
        Map<String, String[]> kanaele = new LinkedHashMap<>(); // teamId/kanal → {teamId, kanalId, teamName}
        try { Chat.festEinrichten(c, g); } catch (IOException ignoriert) { /* nächstes Mal */ }
        String chatSchluessel = Chat.festEingerichtet(c) ? Chat.teamId(c) + "/" + Chat.kanalId(c) : "";
        if (!chatSchluessel.isEmpty()) kanaele.put(chatSchluessel, new String[]{Chat.teamId(c), Chat.kanalId(c), "💬 " + Chat.name(c)});
        for (Holzliste h : Storage.alle(c))
            if (TeamSync.verknuepft(h)) kanaele.put(h.teamId + "/" + h.teamKanal, new String[]{h.teamId, h.teamKanal, h.teamName});
        if (Einstellungen.glockeAlleTeams(c)) {
            try {
                for (Graph.Team t : g.meineTeams()) {
                    if (kanaele.size() >= MAX_KANAELE) break;
                    try {
                        for (JSONObject k : g.kanaele(t.id)) {
                            if (kanaele.size() >= MAX_KANAELE) break;
                            String kid = k.optString("id");
                            if (!kid.isEmpty() && !kanaele.containsKey(t.id + "/" + kid))
                                kanaele.put(t.id + "/" + kid, new String[]{t.id, kid, t.name + " › " + k.optString("displayName", "")});
                        }
                    } catch (IOException einTeam) { /* dieses Team diesmal auslassen */ }
                }
            } catch (IOException ex) { /* dann nur die Baustellen-Kanäle */ }
        }
        // Jeden Kanal einzeln: hängt einer bei Microsoft (z. B. Fehler 504), laufen die anderen trotzdem
        int fehler = 0;
        IOException letzter = null;
        for (Map.Entry<String, String[]> ke : kanaele.entrySet()) {
            String[] k = ke.getValue();
            boolean chat = ke.getKey().equals(chatSchluessel);
            List<JSONObject> beitraege;
            try {
                beitraege = g.kanalBeitraege(k[0], k[1], chat ? 50 : MAX_BEITRAEGE);
            } catch (IOException einzeln) {
                fehler++;
                letzter = einzeln;
                altesBehalten(c, s, k[2]); // bisherige Erwähnungen aus diesem Kanal nicht verlieren
                continue;
            }
            if (chat) Chat.zaehlen(c, Chat.aus(beitraege, ich));
            freigabenAus(c, s, Freigabe.aus(beitraege, k[0], k[1], k[2]), ich);
            for (JSONObject m : beitraege) {
                if (!erwaehnt(m, ich)) continue;
                JSONObject body = m.optJSONObject("body");
                if (body != null && Freigabe.istFreigabeText(Chat.text(body.optString("content"), "html".equalsIgnoreCase(body.optString("contentType")))))
                    continue; // Freigaben haben einen eigenen Eintrag
                Eintrag e = new Eintrag();
                e.art = ERWAEHNUNG;
                e.zeit = Graph.zeit(m.optString("createdDateTime"));
                String von = absender(m);
                e.titel = "💬 " + (von.isEmpty() ? "Jemand" : von) + " hat dich erwähnt · " + k[2];
                e.text = kurz(ohneHtml(m.optJSONObject("body") == null ? "" : m.optJSONObject("body").optString("content")), 160);
                e.link = chat ? Chat.LINK : m.optString("webUrl", "");
                e.id = mitId("t:", m.optString("id", ""));
                s.eintraege.add(e);
            }
        }
        if (fehler > 0 && fehler == kanaele.size()) hinweis(s, "Teams-Erwähnungen", letzter);
        else if (fehler > 0)
            s.hinweise.add("Teams-Erwähnungen: " + fehler + (fehler == 1 ? " Kanal" : " Kanäle") + " gerade nicht erreichbar (Microsoft) – "
                    + "die letzten bekannten Erwähnungen bleiben stehen, nächster Versuch automatisch.");
    }

    /** Freigaben eines Kanals: archivieren, offene Anfragen an mich und Entscheidungen zu meinen Anfragen in die Glocke. */
    static void freigabenAus(Context c, Stand s, List<Freigabe> l, String ich) {
        long grenze = System.currentTimeMillis() - 7 * TAG;
        for (Freigabe roh : l) {
            Freigabe.merken(c, roh);
            Freigabe f = Freigabe.aktuell(c, roh);
            s.freigaben.add(f);
            boolean offen = Freigabe.OFFEN.equals(f.status);
            if (offen && f.anId.equalsIgnoreCase(ich)) {
                Eintrag e = new Eintrag();
                e.art = FREIGABE; e.id = "f:" + f.id; e.zeit = f.zeit;
                e.titel = "🟠 Freigabe-Anfrage von " + f.vonName;
                e.text = kurz(f.text, 160);
                e.link = FREIGABE_LINK + f.id;
                s.eintraege.add(e);
            } else if (!offen && f.vonId.equalsIgnoreCase(ich) && f.entschiedenAm > grenze) {
                Eintrag e = new Eintrag();
                e.art = FREIGABE; e.id = "fa:" + f.id + ":" + f.status; e.zeit = f.entschiedenAm;
                e.titel = Freigabe.statusText(f.status) + " – " + f.entschiedenVon;
                e.text = kurz(f.text + (f.kommentar.isEmpty() ? "" : " · " + f.kommentar), 160);
                e.link = FREIGABE_LINK + f.id;
                s.eintraege.add(e);
            }
        }
    }

    /** Bei einem Fehler: die zuletzt bekannten Erwähnungen (eines Kanals oder alle) aus dem gespeicherten Stand übernehmen. */
    private static void altesBehalten(Context c, Stand s, String kanalName) {
        for (Eintrag e : gespeichert(c).eintraege) {
            if (FREIGABE.equals(e.art) && kanalName == null) { s.eintraege.add(e); continue; }
            if (!ERWAEHNUNG.equals(e.art) || !e.titel.contains(" hat dich erwähnt · ")) continue;
            if (kanalName != null && !e.titel.endsWith(" · " + kanalName)) continue;
            s.eintraege.add(e);
        }
    }

    /** Erwähnungen in Teams-Chats (Einzel- und Gruppenchats) der letzten 14 Tage. */
    static void chatErwaehnungen(Context c, Graph g, Stand s) {
        try {
            String ich = meineId(c, g);
            long grenze = System.currentTimeMillis() - 14 * TAG;
            for (JSONObject chat : g.chats(MAX_CHATS)) {
                JSONObject letzte = chat.optJSONObject("lastMessagePreview");
                if (letzte != null && Graph.zeit(letzte.optString("createdDateTime")) < grenze) continue;
                String thema = chat.optString("topic", "");
                if (thema.isEmpty() || "null".equals(thema)) thema = "Chat";
                for (JSONObject m : g.chatNachrichten(chat.optString("id"), MAX_BEITRAEGE)) {
                    if (!erwaehnt(m, ich)) continue;
                    Eintrag e = new Eintrag();
                    e.art = ERWAEHNUNG;
                    e.zeit = Graph.zeit(m.optString("createdDateTime"));
                    String von = absender(m);
                    e.titel = "💬 " + (von.isEmpty() ? "Jemand" : von) + " hat dich erwähnt · " + thema;
                    e.text = kurz(ohneHtml(m.optJSONObject("body") == null ? "" : m.optJSONObject("body").optString("content")), 160);
                    e.link = chat.optString("webUrl", "");
                    e.id = mitId("c:", m.optString("id", ""));
                    s.eintraege.add(e);
                }
            }
        } catch (IOException ex) {
            hinweis(s, "Teams-Chats", ex);
        }
    }

    /** Mail-ID, die beim Verschieben gleich bleibt (internetMessageId), sonst die Graph-ID. */
    static String mailId(JSONObject m) {
        String i = m.optString("internetMessageId", "");
        return mitId("m:", i.isEmpty() || "null".equals(i) ? m.optString("id", "") : i);
    }

    /** „t:“ + ID, leer wenn Microsoft keine ID geliefert hat (dann gilt der alte Schlüssel). */
    static String mitId(String art, String id) { return id == null || id.isEmpty() || "null".equals(id) ? "" : art + id; }

    /** E-Mails, in denen man mit @Namen erwähnt wurde. */
    static void mailErwaehnungen(Graph g, Stand s) {
        try {
            for (JSONObject m : g.mailErwaehnungen(MAX_MAILS)) {
                Eintrag e = new Eintrag();
                e.art = ERWAEHNUNG;
                e.zeit = Graph.zeit(m.optString("receivedDateTime"));
                JSONObject f = m.optJSONObject("from");
                JSONObject a = f == null ? null : f.optJSONObject("emailAddress");
                String von = a == null ? "" : a.optString("name", a.optString("address", ""));
                e.titel = "📧 " + (von.isEmpty() ? "Jemand" : von) + " hat dich in einer E-Mail erwähnt";
                String betreff = m.optString("subject", "");
                e.text = kurz((betreff.isEmpty() || "null".equals(betreff) ? "" : betreff + " – ") + m.optString("bodyPreview", ""), 160);
                e.link = m.optString("webLink", "");
                e.id = mailId(m);
                s.eintraege.add(e);
            }
        } catch (IOException ex) {
            hinweis(s, "E-Mail-Erwähnungen", ex);
        }
    }

    /** Termine aus dem Outlook-Kalender: ab jetzt (laufende mit) bis in 7 Tagen. */
    static void termine(Graph g, Stand s) {
        try {
            long jetzt = System.currentTimeMillis();
            for (JSONObject t : g.termine(jetzt - 12 * 3600 * 1000L, jetzt + 7 * TAG, MAX_TERMINE)) {
                if (t.optBoolean("isCancelled", false)) continue;
                Eintrag e = new Eintrag();
                e.art = TERMIN;
                e.zeit = Graph.kalenderZeit(t.optJSONObject("start"));
                e.ende = Graph.kalenderZeit(t.optJSONObject("end"));
                e.ganztag = t.optBoolean("isAllDay", false);
                if (e.ende > 0 && e.ende < jetzt) continue; // schon vorbei
                String betreff = t.optString("subject", "");
                e.titel = "📅 " + (betreff.isEmpty() || "null".equals(betreff) ? "(ohne Titel)" : betreff);
                JSONObject ort = t.optJSONObject("location");
                String o = ort == null ? "" : ort.optString("displayName", "");
                JSONObject online = t.optJSONObject("onlineMeeting");
                e.text = "null".equals(o) ? "" : o;
                if (online != null && !online.optString("joinUrl", "").isEmpty()) {
                    e.text = e.text.isEmpty() ? "Teams-Besprechung" : e.text + " · Teams-Besprechung";
                    e.link = online.optString("joinUrl");
                } else {
                    e.link = t.optString("webLink", "");
                }
                s.eintraege.add(e);
            }
        } catch (IOException ex) {
            hinweis(s, "Kalender", ex);
        }
    }

    private static String meineId(Context c, Graph g) throws IOException {
        String ich = TeamsKonto.meineId(c);
        if (ich.isEmpty()) {
            ich = g.meineId();
            TeamsKonto.setzeMeineId(c, ich);
        }
        return ich;
    }

    /** Termin-Zeit für die Anzeige: „heute 08:00–09:00“, „Di 02.12. 14:00–15:30“, „Mi 03.12. ganztägig“. */
    public static String terminZeit(Eintrag e) {
        java.text.SimpleDateFormat tag = new java.text.SimpleDateFormat("EE dd.MM.", java.util.Locale.GERMANY);
        java.text.SimpleDateFormat uhr = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.GERMANY);
        java.text.SimpleDateFormat iso = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.GERMANY);
        long jetzt = System.currentTimeMillis();
        String d = iso.format(new java.util.Date(e.zeit));
        String t = d.equals(iso.format(new java.util.Date(jetzt))) ? "heute"
                : d.equals(iso.format(new java.util.Date(jetzt + TAG))) ? "morgen" : tag.format(new java.util.Date(e.zeit));
        if (e.ganztag) return t + " ganztägig";
        return t + " " + uhr.format(new java.util.Date(e.zeit)) + (e.ende > 0 ? "–" + uhr.format(new java.util.Date(e.ende)) : "");
    }

    /** Ungelesene E-Mails im Posteingang. */
    static void mails(Graph g, Stand s) {
        try {
            for (JSONObject m : g.ungeleseneMails(MAX_MAILS)) {
                Eintrag e = new Eintrag();
                e.art = MAIL;
                e.zeit = Graph.zeit(m.optString("receivedDateTime"));
                JSONObject f = m.optJSONObject("from");
                JSONObject a = f == null ? null : f.optJSONObject("emailAddress");
                String von = a == null ? "" : a.optString("name", a.optString("address", ""));
                String betreff = m.optString("subject", "");
                e.titel = "📧 " + (von.isEmpty() ? "E-Mail" : von) + ": " + (betreff.isEmpty() || "null".equals(betreff) ? "(kein Betreff)" : betreff);
                e.text = kurz(m.optString("bodyPreview", ""), 140);
                e.link = m.optString("webLink", "");
                e.id = mailId(m);
                s.eintraege.add(e);
            }
        } catch (IOException ex) {
            hinweis(s, "E-Mails", ex);
        }
    }

    static boolean erwaehnt(JSONObject m, String ich) {
        JSONArray a = m.optJSONArray("mentions");
        if (a == null || ich == null || ich.isEmpty()) return false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            JSONObject wer = x == null ? null : x.optJSONObject("mentioned");
            JSONObject u = wer == null ? null : wer.optJSONObject("user");
            if (u != null && ich.equalsIgnoreCase(u.optString("id"))) return true;
        }
        return false;
    }

    private static String absender(JSONObject m) {
        JSONObject f = m.optJSONObject("from");
        JSONObject u = f == null ? null : f.optJSONObject("user");
        return u == null ? "" : u.optString("displayName", "");
    }

    static String ohneHtml(String html) {
        if (html == null) return "";
        return html.replaceAll("(?s)<[^>]*>", " ").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replaceAll("\\s+", " ").trim();
    }

    private static String kurz(String s, int n) {
        s = s == null ? "" : s.trim();
        return s.length() <= n ? s : s.substring(0, n - 1) + "…";
    }

    private static void hinweis(Stand s, String quelle, IOException ex) {
        if (netzFehler(ex)) { s.offline = true; return; }
        int code = ex instanceof Graph.Fehler ? ((Graph.Fehler) ex).code : 0;
        if (code == 401 || code == 403)
            s.hinweise.add(quelle + ": keine Berechtigung – in ⚙️ Einstellungen → 🔔 Glocke neu anmelden (ggf. Freigabe durch den Admin nötig).");
        else
            s.hinweise.add(quelle + ": " + (ex.getMessage() == null ? "nicht erreichbar" : ex.getMessage()));
    }
}
