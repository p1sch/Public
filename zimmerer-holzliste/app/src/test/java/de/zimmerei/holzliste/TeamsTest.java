package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Microsoft Teams: Anmeldung, Verknüpfen, Abgleich zwischen zwei Handys, Konflikt und Postausgang –
 * gegen ein nachgebautes Microsoft 365 ({@link FakeM365}), das sich wie Microsoft Graph verhält (eTags, 409/412 …).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class TeamsTest {

    /** Nachgebautes Microsoft 365: Teams, Kanäle, Dateiordner (mit eTags) und Kanal-Beiträge. */
    static final class FakeM365 implements Graph.Transport {
        static final class Eintrag { String id, eTag; byte[] daten; int version; }

        final List<Graph.Team> teams = new ArrayList<>();
        final Map<String, Eintrag> dateien = new LinkedHashMap<>(); // "drive/pfad" → Datei
        final List<String> beitraege = new ArrayList<>();
        final List<JSONObject> beitragJson = new ArrayList<>();
        int naechste = 1;
        boolean offline;

        void team(String id, String name) {
            Graph.Team t = new Graph.Team();
            t.id = id; t.name = name; t.beschreibung = "";
            teams.add(t);
        }

        String text(String drive, String pfad) {
            Eintrag e = dateien.get(drive + "/" + pfad);
            return e == null ? null : new String(e.daten, StandardCharsets.UTF_8);
        }

        /** Ein anderes Handy speichert direkt im Team. */
        void fremdSpeichern(String drive, String pfad, String inhalt) {
            Eintrag e = dateien.get(drive + "/" + pfad);
            e.version++;
            e.eTag = "\"{" + e.id + "}," + e.version + "\"";
            e.daten = inhalt.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public Graph.Antwort senden(String m, String url, Map<String, String> h, byte[] body) throws IOException {
            if (offline) throw new IOException("Kein Netz");
            if (url.startsWith("https://login.microsoftonline.com/")) {
                return json(200, "{\"access_token\":\"zugang\",\"refresh_token\":\"erneuern\",\"expires_in\":3600}");
            }
            assertEquals("Bearer zugang", h.get("Authorization"));
            String pfad = url.substring(Graph.BASIS.length());
            String ohneQuery = pfad.split("\\?")[0];
            if (ohneQuery.equals("/me")) return json(200, "{\"displayName\":\"Max Muster\"}");
            if (ohneQuery.equals("/me/joinedTeams")) {
                JSONArray a = new JSONArray();
                for (Graph.Team t : teams) a.put(obj("id", t.id, "displayName", t.name, "description", t.beschreibung));
                return json(200, obj("value", a).toString());
            }
            if (ohneQuery.matches("/teams/[^/]+/members")) return json(200, "{\"value\":[{\"userId\":\"max-1\",\"displayName\":\"Max Muster\"},"
                    + "{\"userId\":\"azubi-2\",\"displayName\":\"Tim Azubi\"},{\"userId\":\"eva-3\",\"displayName\":\"Eva Büro\"}]}");
            if (ohneQuery.matches("/teams/[^/]+/channels") && m.equals("GET"))
                return json(200, "{\"value\":[" + obj("id", "kanal-" + ohneQuery.split("/")[2], "displayName", "General") + "]}");
            if (ohneQuery.matches("/teams/[^/]+/primaryChannel")) return json(200, obj("id", "kanal-" + ohneQuery.split("/")[2], "displayName", "Allgemein").toString());
            if (ohneQuery.matches("/teams/[^/]+/channels/[^/]+/filesFolder")) {
                String t = ohneQuery.split("/")[2];
                return json(200, obj("id", "ordner-" + t, "parentReference", obj("driveId", "drive-" + t)).toString());
            }
            if (ohneQuery.matches("/teams/[^/]+/channels/[^/]+/messages") && m.equals("POST")) {
                try {
                    beitraege.add(new JSONObject(new String(body, StandardCharsets.UTF_8)).getJSONObject("body").getString("content"));
                    beitragJson.add(new JSONObject(new String(body, StandardCharsets.UTF_8)));
                } catch (org.json.JSONException ex) {
                    throw new AssertionError(ex);
                }
                return json(201, "{\"id\":\"m1\"}");
            }
            if (ohneQuery.matches("/drives/[^/]+/items/[^/:]+/content")) {
                for (Eintrag e : dateien.values()) if (ohneQuery.contains("/items/" + e.id + "/")) return new Graph.Antwort(200, e.daten, null);
                return json(404, "{}");
            }
            if (ohneQuery.contains("/thumbnails/")) return json(404, "{}");
            if (m.equals("DELETE") && ohneQuery.matches("/drives/[^/]+/items/[^/:]+")) {
                String id = ohneQuery.substring(ohneQuery.lastIndexOf('/') + 1);
                if (!dateien.values().removeIf(e -> id.equals(e.id))) return json(404, "{}");
                return new Graph.Antwort(204, new byte[0], new HashMap<>());
            } // Vorschaubilder kann das Nachbau-M365 nicht
            if (ohneQuery.startsWith("/drives/") && ohneQuery.endsWith(":/children")) {
                String drive = ohneQuery.split("/")[2];
                String rest = ohneQuery.substring(ohneQuery.indexOf(":/") + 2, ohneQuery.length() - ":/children".length());
                String prefix = drive + "/" + URLDecoder.decode(rest.replace("+", "%2B"), "UTF-8") + "/";
                try {
                JSONArray v = new JSONArray();
                java.util.Set<String> ordner = new java.util.LinkedHashSet<>();
                for (Map.Entry<String, Eintrag> d : dateien.entrySet()) {
                    if (!d.getKey().startsWith(prefix)) continue;
                    String r = d.getKey().substring(prefix.length());
                    if (r.contains("/")) { if (ordner.add(r.substring(0, r.indexOf('/')))) v.put(new JSONObject().put("name", r.substring(0, r.indexOf('/'))).put("folder", new JSONObject())); }
                    else v.put(new JSONObject().put("id", d.getValue().id).put("name", r).put("file", new JSONObject()).put("size", d.getValue().daten.length));
                }
                if (v.length() == 0) return json(404, "{\"error\":{\"message\":\"itemNotFound\"}}");
                return json(200, new JSONObject().put("value", v).toString());
                } catch (org.json.JSONException ex) { throw new IOException(ex); }
            }
            if (ohneQuery.startsWith("/drives/") && ohneQuery.contains(":/")) {
                String drive = ohneQuery.split("/")[2];
                String rest = ohneQuery.substring(ohneQuery.indexOf(":/") + 2);
                boolean inhalt = rest.endsWith(":/content");
                if (inhalt) rest = rest.substring(0, rest.length() - ":/content".length());
                String dpfad = URLDecoder.decode(rest.replace("+", "%2B"), "UTF-8");
                String key = drive + "/" + dpfad;
                Eintrag e = dateien.get(key);
                if (m.equals("GET")) return e == null ? json(404, "{\"error\":{\"message\":\"itemNotFound\"}}") : json(200, meta(e, dpfad));
                if (m.equals("PUT") && inhalt) {
                    if (e != null && url.contains("conflictBehavior=fail")) return json(409, "{\"error\":{\"message\":\"nameAlreadyExists\"}}");
                    String ifMatch = h.get("If-Match");
                    if (ifMatch != null && (e == null || !ifMatch.equals(e.eTag))) return json(412, "{\"error\":{\"message\":\"resourceModified\"}}");
                    if (e == null) {
                        e = new Eintrag();
                        e.id = "id" + (naechste++);
                        dateien.put(key, e);
                    }
                    e.version++;
                    e.eTag = "\"{" + e.id + "}," + e.version + "\"";
                    e.daten = body;
                    return json(200, meta(e, dpfad));
                }
            }
            throw new AssertionError("Unerwartet: " + m + " " + url);
        }

        private static String meta(Eintrag e, String pfad) {
            return obj("id", e.id, "eTag", e.eTag, "name", pfad.substring(pfad.lastIndexOf('/') + 1),
                    "webUrl", "https://firma.sharepoint.com/" + pfad.replace(" ", "%20"), "size", e.daten.length).toString();
        }

        private static Graph.Antwort json(int code, String s) {
            return new Graph.Antwort(code, s.getBytes(StandardCharsets.UTF_8), new HashMap<>());
        }

        private static JSONObject obj(Object... kv) {
            JSONObject o = new JSONObject();
            try {
                for (int i = 0; i < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return o;
        }
    }

    private FakeM365 m365;
    private Context c;

    @Before
    public void vorbereiten() {
        c = RuntimeEnvironment.getApplication();
        m365 = new FakeM365();
        m365.team("t1", "EFH Huber – Dachstuhl");
        m365.team("t2", "Carport Maier");
        TeamSync.testGraph = new Graph(m365, () -> "zugang");
        TeamSync.synchron = true;
        TeamSync.pdfMacher = (ctx, h, r, out) -> out.write(("%PDF-1.4 " + r.titel).getBytes(StandardCharsets.UTF_8));
    }

    @After
    public void aufraeumen() {
        TeamSync.testGraph = null;
        TeamSync.synchron = false;
        TeamSync.pdfMacher = RapportPdf::pdf;
        TeamsActivity.testTeams = null;
        ZeitActivity.testJetzt = 0;
    }

    /** Neues Handy: alles Lokale weg (Baustellen, Fotos, Sync-Zustand, Postausgang). */
    private void anderesHandy() {
        for (Holzliste h : Storage.alle(c)) new File(new File(c.getFilesDir(), "holzlisten"), h.id + ".json").delete();
        File[] f = RapportDateien.ordner(c).listFiles();
        if (f != null) for (File x : f) x.delete();
        c.getSharedPreferences("teamsync", Context.MODE_PRIVATE).edit().clear().commit();
        c.getSharedPreferences("postausgang", Context.MODE_PRIVATE).edit().clear().commit();
    }

    private Holzliste baustelleMitRapport() throws Exception {
        Holzliste h = ScreenshotTest.beispiel();
        Storage.speichern(c, h);
        Rapport r = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(25, 11, 18, 0), h, new ArrayList<>(), "", 0);
        Bitmap b = Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.RED);
        String foto = "foto_team.jpg";
        try (FileOutputStream out = new FileOutputStream(RapportDateien.datei(c, foto))) {
            b.compress(Bitmap.CompressFormat.JPEG, 80, out);
        }
        r.fotos.add(foto);
        r.eintrag = "Sparren gestellt";
        h.rapporte.add(r);
        r.abschliessen(h);
        Storage.speichern(c, h);
        return h;
    }

    @Test
    public void anmeldungMitPkce() throws Exception {
        // Beispiel aus RFC 7636
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", TeamsKonto.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"));
        TeamsKonto.einrichten(c, "11111111-2222-3333-4444-555555555555", "");
        Uri u = TeamsKonto.anmeldeAdresse(c);
        assertEquals("login.microsoftonline.com", u.getHost());
        assertEquals("/organizations/oauth2/v2.0/authorize", u.getPath());
        assertEquals("S256", u.getQueryParameter("code_challenge_method"));
        assertEquals(TeamsKonto.REDIRECT, u.getQueryParameter("redirect_uri"));
        assertTrue(u.getQueryParameter("scope").contains("Files.ReadWrite.All"));
        String state = u.getQueryParameter("state");

        // falscher state → abgelehnt
        try {
            TeamsKonto.rueckkehr(c, Uri.parse(TeamsKonto.REDIRECT + "?code=abc&state=falsch"), m365);
            throw new AssertionError("hätte scheitern müssen");
        } catch (IOException erwartet) {
            assertFalse(TeamsKonto.angemeldet(c));
        }
        TeamsKonto.rueckkehr(c, Uri.parse(TeamsKonto.REDIRECT + "?code=abc&state=" + Uri.encode(state)), m365);
        assertTrue(TeamsKonto.angemeldet(c));
        assertEquals("Max Muster", TeamsKonto.name(c));
        assertEquals("zugang", TeamsKonto.token(c, m365));
        TeamsKonto.abmelden(c);
        assertFalse(TeamsKonto.angemeldet(c));
    }

    @Test
    public void zweiHandysAmSelbenTeam() throws Exception {
        // Handy A: Baustelle mit Team verknüpfen → alles landet im Team
        Holzliste a = baustelleMitRapport();
        Graph.Team t1 = m365.teams.get(0);
        assertEquals(TeamSync.Ergebnis.HOCHGELADEN, TeamSync.verknuepfen(c, a, t1));
        assertNotNull(m365.text("drive-t1", TeamSync.DATEI));
        assertNotNull(m365.text("drive-t1", TeamSync.DATEIEN + "foto_team.jpg"));
        assertFalse(TeamSync.offen(c, a.id));
        assertTrue(TeamSync.statusText(c, Storage.laden(c, a.id)).startsWith("✓ abgeglichen"));

        // Änderung auf A geht beim Speichern automatisch hoch
        Holzliste a1 = Storage.laden(c, a.id);
        a1.notiz = "Kran kommt am Freitag";
        Storage.speichern(c, a1);
        assertTrue(m365.text("drive-t1", TeamSync.DATEI).contains("Kran kommt am Freitag"));
        assertFalse(TeamSync.offen(c, a.id));

        // Handy B: Team antippen → Baustelle mit Foto aus dem Team
        anderesHandy();
        assertNull(TeamSync.lokal(c, "t1"));
        Holzliste b = TeamSync.ausTeamLaden(c, t1);
        assertNotNull(b);
        assertEquals("Kran kommt am Freitag", b.notiz);
        assertEquals(a.anzahlPositionen(), b.anzahlPositionen());
        assertEquals("t1", b.teamId);
        assertTrue(RapportDateien.datei(c, "foto_team.jpg").exists());
        assertEquals(b.id, TeamSync.lokal(c, "t1").id);

        // Team ohne Baustelle → null (App fragt dann: neu anlegen oder verknüpfen)
        assertNull(TeamSync.ausTeamLaden(c, m365.teams.get(1)));

        // Jemand anders ändert im Team → B holt es beim Öffnen
        String json = m365.text("drive-t1", TeamSync.DATEI).replace("Kran kommt am Freitag", "Kran kommt am Montag");
        m365.fremdSpeichern("drive-t1", TeamSync.DATEI, json);
        assertEquals(TeamSync.Ergebnis.AKTUELL, TeamSync.abgleichen(c, b.id, true)); // im Hintergrund nie herunterladen
        assertEquals(TeamSync.Ergebnis.GELADEN, TeamSync.abgleichen(c, b.id, false));
        assertEquals("Kran kommt am Montag", Storage.laden(c, b.id).notiz);
        assertEquals(TeamSync.Ergebnis.AKTUELL, TeamSync.abgleichen(c, b.id, false));

        // Konflikt: beide ändern → nichts wird überschrieben, Benutzer entscheidet
        m365.fremdSpeichern("drive-t1", TeamSync.DATEI, m365.text("drive-t1", TeamSync.DATEI).replace("Montag", "Dienstag"));
        Holzliste b1 = Storage.laden(c, b.id);
        b1.notiz = "Kran kommt am Mittwoch";
        Storage.speichern(c, b1); // Hintergrund-Upload erkennt den geänderten Team-Stand
        assertTrue(TeamSync.konflikt(c, b.id));
        assertTrue(m365.text("drive-t1", TeamSync.DATEI).contains("Dienstag"));
        TeamSync.loesen(c, b.id, false); // meinen Stand hochladen
        assertFalse(TeamSync.konflikt(c, b.id));
        assertTrue(m365.text("drive-t1", TeamSync.DATEI).contains("Mittwoch"));

        // andersherum: Team-Stand übernehmen
        m365.fremdSpeichern("drive-t1", TeamSync.DATEI, m365.text("drive-t1", TeamSync.DATEI).replace("Mittwoch", "Donnerstag"));
        Holzliste b2 = Storage.laden(c, b.id);
        b2.notiz = "lokal";
        Storage.speichern(c, b2);
        assertTrue(TeamSync.konflikt(c, b.id));
        TeamSync.loesen(c, b.id, true);
        assertEquals("Kran kommt am Donnerstag", Storage.laden(c, b.id).notiz);
        assertFalse(TeamSync.offen(c, b.id));

        // kein Netz: Änderung bleibt offen und geht beim nächsten Anstoß raus
        m365.offline = true;
        Holzliste b3 = Storage.laden(c, b.id);
        b3.notiz = "offline geschrieben";
        Storage.speichern(c, b3);
        assertTrue(TeamSync.offen(c, b.id));
        assertEquals("⟳ wartet aufs Netz", TeamSync.statusText(c, b3));
        m365.offline = false;
        TeamSync.anstossen(c);
        assertFalse(TeamSync.offen(c, b.id));
        assertTrue(m365.text("drive-t1", TeamSync.DATEI).contains("offline geschrieben"));
    }

    @Test
    public void verknuepfenMitBelegtemTeam() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        anderesHandy();
        Holzliste x = ScreenshotTest.beispiel();
        x.projekt = "Andere Liste";
        Storage.speichern(c, x);
        // im Team liegt schon eine Baustelle → nicht überschreiben
        assertEquals(TeamSync.Ergebnis.KONFLIKT, TeamSync.verknuepfen(c, x, m365.teams.get(0)));
        assertTrue(m365.text("drive-t1", TeamSync.DATEI).contains("EFH Huber"));
        TeamSync.loesen(c, x.id, true);
        assertEquals("EFH Huber – Dachstuhl", Storage.laden(c, x.id).projekt);
    }

    @Test
    public void berichtInsTeam() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        Holzliste h = Storage.laden(c, a.id);
        Rapport r = h.rapporte.get(0);

        m365.offline = true;
        TeamSync.ablegen(c, h, r);
        assertTrue(TeamSync.wartet(c, r.id));
        assertEquals(0, TeamSync.abgelegtAm(c, r.id));
        m365.offline = false;
        TeamSync.anstossen(c);
        assertFalse(TeamSync.wartet(c, r.id));
        assertTrue(TeamSync.abgelegtAm(c, r.id) > 0);
        String pdf = m365.text("drive-t1", "Rapporte/" + RapportPdf.dateiname(h, r));
        assertEquals("%PDF-1.4 01_Rapport_EFH Huber – Dachstuhl", pdf);
        assertTrue(TeamSync.abgelegtUrl(c, r.id).startsWith("https://firma.sharepoint.com/Rapporte/"));
        assertEquals(1, m365.beitraege.size());
        String b = m365.beitraege.get(0);
        assertTrue(b, b.contains("📋 01_Rapport_EFH Huber – Dachstuhl</b> – 25.11.2026"));
        assertTrue("ohne Unterschrift trotzdem gesendet – und so gekennzeichnet", b.contains("noch nicht unterschrieben"));
        assertTrue(b, b.contains("EFH Huber – Dachstuhl"));
        assertTrue(b, b.contains("1 Foto"));
        assertTrue(b, b.contains("https://firma.sharepoint.com/Rapporte/"));

        // Abnahme kommt in den Ordner „Abnahmen“
        Rapport ab = Rapport.neu(Rapport.ABNAHME, ZeiterfassungTest.um(26, 11, 9, 0), h, new ArrayList<>(), "", 0);
        ab.ergebnis = Rapport.MIT_MAENGELN;
        Rapport.Mangel m = new Rapport.Mangel(); m.text = "Fuge <offen> & undicht";
        ab.maengel.add(m);
        h.rapporte.add(ab);
        Storage.speichern(c, h);
        TeamSync.ablegen(c, h, ab);
        assertNotNull(m365.text("drive-t1", "Abnahmen/" + RapportPdf.dateiname(h, ab)));
        assertTrue(m365.beitraege.get(1).contains("1 offene Mängel"));
    }

    @Test
    public void fortlaufendeNummernJeBaustelle() throws Exception {
        Holzliste h = baustelleMitRapport();
        assertEquals("01_Rapport_EFH Huber – Dachstuhl", h.rapporte.get(0).titel);
        Rapport r2 = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(26, 11, 18, 0), h, new ArrayList<>(), "", 0);
        r2.abschliessen(h);
        assertEquals(2, r2.lfdNr);
        assertEquals("02_Rapport_EFH Huber – Dachstuhl", r2.titel);
        // Team gewählt: der Name kommt aus dem Team, die Tätigkeit trägt man selbst ein
        h.teamId = "t9"; h.teamName = "Huber Neubau"; h.teamKanal = "k"; h.teamDrive = "d"; h.teamOrdner = "o";
        r2.taetigkeit = "Sparren aufstellen";
        assertEquals("02_Rapport_Huber Neubau_Sparren aufstellen", Rapport.titelFuer(h, r2));
        h.teamId = h.teamName = h.teamKanal = h.teamDrive = h.teamOrdner = "";
        h.rapporte.add(r2);
        // Bautagebuch und Abnahme zählen getrennt
        assertEquals("01_Bautagebuch_EFH Huber – Dachstuhl", Rapport.neu(Rapport.DOKU, ZeiterfassungTest.um(26, 11, 9, 0), h, new ArrayList<>(), "", 0).titel);
        // gelöschter Bericht: Nummer wird nicht doppelt vergeben
        h.rapporte.remove(0);
        assertEquals(3, Rapport.naechsteNr(h, Rapport.RAPPORT));
        // alte Berichte ohne Nummer zählen mit; Nummer überlebt Speichern/Laden
        Rapport alt = new Rapport(); alt.art = Rapport.RAPPORT;
        h.rapporte.add(alt);
        assertEquals(3, Rapport.naechsteNr(h, Rapport.RAPPORT));
        Storage.speichern(c, h);
        assertEquals(2, Storage.laden(c, h.id).rapporte.get(0).lfdNr);
    }

    @Test
    public void nachtraeglicheBerichteBekommenUnternummern() throws Exception {
        Holzliste h = ScreenshotTest.beispiel();
        h.rapporte.clear();
        for (int tag : new int[]{25, 26, 28}) {
            Rapport x = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(tag, 11, 18, 0), h, new ArrayList<>(), "", 0);
            h.rapporte.add(x);
            x.abschliessen(h);
        }
        assertEquals("03_Rapport_EFH Huber – Dachstuhl", h.rapporte.get(2).titel);
        // Wochen später für den 27. nachgetragen → hängt hinter Nr. 2
        Rapport n1 = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(27, 11, 18, 0), h, new ArrayList<>(), "", 0);
        h.rapporte.add(n1);
        n1.abschliessen(h);
        assertEquals("02.1_Rapport_EFH Huber – Dachstuhl", n1.titel);
        Rapport n2 = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(26, 11, 18, 0), h, new ArrayList<>(), "", 0);
        h.rapporte.add(n2);
        n2.abschliessen(h);
        assertEquals("02.2", n2.nummerText());
        n2.taetigkeit = "Nacharbeit";
        n2.titel = Rapport.titelFuer(h, n2);
        assertEquals("02.2_Rapport_EFH_Huber_Dachstuhl_Nacharbeit.pdf", RapportPdf.dateiname(h, n2));
        // der nächste normale Bericht zählt weiter, als gäbe es die Unternummern nicht
        Rapport weiter = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(29, 11, 18, 0), h, new ArrayList<>(), "", 0);
        assertEquals("04", weiter.nummerText());
        // bleibt nach Speichern/Laden erhalten
        Rapport zurueck = Rapport.fromJson(n1.toJson());
        assertEquals(2, zurueck.lfdNr);
        assertEquals(1, zurueck.unterNr);
    }

    @Test
    public void entwuerfeBleibenTemporaerUndNummerErstBeimAbschliessen() throws Exception {
        Holzliste h = ScreenshotTest.beispiel();
        h.rapporte.clear();
        long jetzt = ZeiterfassungTest.um(28, 11, 18, 0), tag = 24L * 3600 * 1000;
        // Entwurf für heute angelegt, aber nie abgeschlossen
        Rapport heute = Rapport.neu(Rapport.RAPPORT, jetzt, h, new ArrayList<>(), "", jetzt);
        h.rapporte.add(heute);
        assertTrue(heute.entwurf);
        assertEquals(jetzt + 7 * tag, heute.loeschtAm());
        // Nachgetragen für den 25. – es gibt noch keinen abgeschlossenen → Nr. 1 (nicht 00.1)
        Rapport nach = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(25, 11, 18, 0), h, new ArrayList<>(), "", jetzt);
        h.rapporte.add(nach);
        nach.abschliessen(h);
        assertEquals("01", nach.nummerText());
        assertFalse(nach.entwurf);
        // der heutige Entwurf bekommt beim Abschließen die nächste freie Nummer
        heute.abschliessen(h);
        assertEquals("02", heute.nummerText());
        assertEquals("02_Rapport_EFH Huber – Dachstuhl", heute.titel);
        // vor allen anderen nachgetragen, Nr. 1 ist schon vergeben → 00.1 (sonst gäbe es zwei Nr. 1)
        Rapport ganzFrueh = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(20, 11, 18, 0), h, new ArrayList<>(), "", jetzt);
        h.rapporte.add(ganzFrueh);
        ganzFrueh.abschliessen(h);
        assertEquals("00.1", ganzFrueh.nummerText());
        // abgelaufene Entwürfe verschwinden, abgeschlossene bleiben
        Rapport alt = Rapport.neu(Rapport.RAPPORT, jetzt, h, new ArrayList<>(), "", jetzt);
        h.rapporte.add(alt);
        assertTrue(Rapport.abgelaufeneEntwuerfe(h, jetzt + 6 * tag).isEmpty());
        List<Rapport> weg = Rapport.abgelaufeneEntwuerfe(h, jetzt + 7 * tag + 1);
        assertEquals(1, weg.size());
        assertSame(alt, weg.get(0));
        assertEquals(3, h.rapporte.size());
        // Entwurf-Kennzeichen überlebt Speichern/Laden; alte Berichte (ohne Kennzeichen) gelten als abgeschlossen
        Rapport e = Rapport.neu(Rapport.RAPPORT, jetzt, h, new ArrayList<>(), "", jetzt);
        assertTrue(Rapport.fromJson(e.toJson()).entwurf);
        assertEquals(jetzt, Rapport.fromJson(e.toJson()).angelegt);
        org.json.JSONObject altJson = e.toJson(); altJson.remove("entwurf");
        assertFalse(Rapport.fromJson(altJson).entwurf);
    }

    @Test
    public void materialAusDemRapportLegtMateriallisteAn() throws Exception {
        Holzliste h = new Holzliste();
        h.projekt = "Garage Schmidt";
        Storage.speichern(c, h);
        Rapport r = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(25, 11, 18, 0), h, new ArrayList<>(), "", 0);
        h.rapporte.add(r);
        Storage.speichern(c, h);
        // Knopf heißt „Neue Liste“, solange die Materialliste leer ist
        android.content.Intent i = new android.content.Intent(c, RapportActivity.class);
        i.putExtra(RapportActivity.EXTRA_BAUSTELLE, h.id);
        i.putExtra(RapportActivity.EXTRA_RAPPORT, r.id);
        RapportActivity act = Robolectric.buildActivity(RapportActivity.class, i).setup().get();
        boolean neueListe = false;
        for (android.view.View v : alle(act.getWindow().getDecorView()))
            if (v instanceof android.widget.Button && ((android.widget.Button) v).getText().toString().contains("Neue Liste")) neueListe = true;
        assertTrue(neueListe);
        // Material aus dem Rapport → Position in der Materialliste, bleibt nach dem Abschließen
        Rapport.MatZeile m = new Rapport.MatZeile();
        m.bezeichnung = "OSB/3"; m.details = "22 mm"; m.menge = 12.0; m.einheit = "Platten";
        Position p = Rapport.alsPosition(m);
        assertTrue(p.isMaterial());
        h.positionen.add(p);
        r.material.add(m);
        r.abschliessen(h);
        Storage.speichern(c, h);
        Holzliste z = Storage.laden(c, h.id);
        assertEquals(1, z.positionen.size());
        assertEquals("OSB/3", z.positionen.get(0).bezeichnung);
        assertEquals("22 mm", z.positionen.get(0).holzart);
        Rapport.MatZeile zurueck = Rapport.ausPosition(z.positionen.get(0));
        assertEquals("OSB/3", zurueck.bezeichnung);
        assertEquals(12.0, zurueck.menge, 0.001);
    }

    @Test
    public void aufgabeZuweisenSchicktTeamsErwaehnung() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        Holzliste h = Storage.laden(c, a.id);
        TeamsKonto.setzeMeineId(c, "max-1");
        List<Graph.Person> mitglieder = TeamSync.graph(c).mitglieder(h.teamId);
        assertEquals("Eva Büro", mitglieder.get(0).name);
        assertEquals("Tim Azubi", mitglieder.get(2).name);
        int vorher = m365.beitraege.size();

        Aufgabe auf = new Aufgabe("Zimmererarbeiten", "Sparren an der Traufe kürzen", "Pos. 2.2");
        auf.prio = Werkzeug.ROT;
        auf.zugewiesen.add(mitglieder.get(2)); // Tim Azubi
        auf.zugewiesenVon = "max-1";
        h.aufgaben.add(auf);
        Storage.speichern(c, h); // stößt den Abgleich an → Teams-Erwähnung
        assertEquals(vorher + 1, m365.beitraege.size());
        String html = m365.beitraege.get(m365.beitraege.size() - 1);
        assertTrue(html, html.contains("<at id=\"0\">Tim Azubi</at>"));
        assertTrue(html, html.contains("neue Aufgabe für dich: Sparren an der Traufe kürzen"));
        assertTrue(html, html.contains("Dringend"));
        JSONObject men = m365.beitragJson.get(m365.beitragJson.size() - 1).getJSONArray("mentions").getJSONObject(0);
        assertEquals("azubi-2", men.getJSONObject("mentioned").getJSONObject("user").getString("id"));

        // gemeldet wird gespeichert → kein zweites Mal
        Holzliste z = Storage.laden(c, h.id);
        assertTrue(z.aufgaben.get(z.aufgaben.size() - 1).gemeldet.contains("azubi-2"));
        TeamSync.anstossen(c);
        assertEquals(vorher + 1, m365.beitraege.size());

        // ein anderes Handy (andere ID) schickt nichts für fremde Zuweisungen
        Aufgabe fremd = new Aufgabe("", "Aufräumen", "");
        fremd.zugewiesen.add(mitglieder.get(0));
        fremd.zugewiesenVon = "jemand-anders";
        z.aufgaben.add(fremd);
        Storage.speichern(c, z);
        assertEquals(vorher + 1, m365.beitraege.size());

        // Speichern/Laden der Zuweisung
        Aufgabe json = Aufgabe.fromJson(auf.toJson());
        assertEquals("Tim Azubi", json.namen());
        assertTrue(json.istZugewiesen("azubi-2"));
        assertEquals("max-1", json.zugewiesenVon);
    }

    @Test
    public void speichernSchicktUnterschriebenOderNichtInsTeam() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        Holzliste h = Storage.laden(c, a.id);
        Rapport r = h.rapporte.get(0);
        assertFalse(r.unterschrieben());
        android.content.Intent i = new android.content.Intent(c, RapportActivity.class);
        i.putExtra(RapportActivity.EXTRA_BAUSTELLE, h.id);
        i.putExtra(RapportActivity.EXTRA_RAPPORT, r.id);
        RapportActivity act = Robolectric.buildActivity(RapportActivity.class, i).setup().get();
        android.widget.Button knopf = null;
        for (android.view.View v : alle(act.getWindow().getDecorView()))
            if (v instanceof android.widget.Button && ((android.widget.Button) v).getText().toString().contains("Abschließen & ins Team")) knopf = (android.widget.Button) v;
        assertNotNull("Knopf „Abschließen & ins Team“", knopf);
        knopf.performClick();
        assertTrue(act.isFinishing());
        assertTrue(TeamSync.abgelegtAm(c, r.id) > 0);
        assertNotNull(m365.text("drive-t1", "Rapporte/" + RapportPdf.dateiname(h, r)));
        assertEquals(1, m365.beitraege.size());
        assertTrue(m365.beitraege.get(0).contains("01_Rapport_EFH Huber – Dachstuhl"));
    }

    @Test
    public void dokuZeigtAlleTeamMitgliederZurAuswahl() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        Holzliste h = Storage.laden(c, a.id);
        Rapport d = Rapport.neu(Rapport.DOKU, ZeiterfassungTest.um(26, 11, 18, 0), h, new ArrayList<>(), "", 0);
        h.rapporte.add(d);
        Storage.speichern(c, h);
        android.content.Intent i = new android.content.Intent(c, RapportActivity.class);
        i.putExtra(RapportActivity.EXTRA_BAUSTELLE, h.id);
        i.putExtra(RapportActivity.EXTRA_RAPPORT, d.id);
        RapportActivity act = Robolectric.buildActivity(RapportActivity.class, i).setup().get();
        for (int k = 0; k < 50 && RapportDateien.teamNamen(c, h.teamId).length == 0; k++) { Thread.sleep(40); ShadowLooper.idleMainLooper(); }
        assertEquals(Arrays.asList("Eva Büro", "Max Muster", "Tim Azubi"), Arrays.asList(RapportDateien.teamNamen(c, h.teamId)));
        android.widget.Button pfeil = null;
        for (android.view.View v : alle(act.getWindow().getDecorView()))
            if (v instanceof android.widget.Button && "▾".equals(((android.widget.Button) v).getText().toString())) pfeil = (android.widget.Button) v;
        assertNotNull("Auswahl „Anwesende Mitarbeiter“", pfeil);
        pfeil.performClick();
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog dlg = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        android.widget.ListView lv = dlg.getListView();
        List<String> namen = new ArrayList<>();
        for (int k = 0; k < lv.getAdapter().getCount(); k++) namen.add(String.valueOf(lv.getAdapter().getItem(k)));
        assertTrue(namen.toString(), namen.containsAll(Arrays.asList("Eva Büro", "Max Muster", "Tim Azubi")));
    }

    static List<android.view.View> alle(android.view.View v) {
        List<android.view.View> l = new ArrayList<>();
        l.add(v);
        if (v instanceof android.view.ViewGroup) for (int k = 0; k < ((android.view.ViewGroup) v).getChildCount(); k++) l.addAll(alle(((android.view.ViewGroup) v).getChildAt(k)));
        return l;
    }

    @Test
    public void bildschirme() throws Exception {
        Holzliste a = baustelleMitRapport();
        TeamSync.verknuepfen(c, a, m365.teams.get(0));
        TeamsKonto.einrichten(c, "11111111-2222-3333-4444-555555555555", "");
        m365.team("t3", "Garage Schmidt");
        TeamsActivity.testTeams = new Graph(m365, () -> "zugang").meineTeams();

        Activity teams = Robolectric.buildActivity(TeamsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        ScreenshotTest.png(teams.getWindow().getDecorView(), "teams_1_meine_teams");

        TeamsActivity.testTeams = null;
        TeamsKonto.einrichten(c, "", "");
        Activity einr = Robolectric.buildActivity(TeamsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        ScreenshotTest.png(einr.getWindow().getDecorView(), "teams_0_einrichten");

        Intent i = new Intent(c, BaustelleActivity.class);
        i.putExtra(BaustelleActivity.EXTRA_ID, a.id);
        Activity bau = Robolectric.buildActivity(BaustelleActivity.class, i).setup().get();
        ShadowLooper.idleMainLooper();
        org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss();
        ShadowLooper.idleMainLooper();
        android.widget.ScrollView sv = (android.widget.ScrollView) ((android.view.ViewGroup) bau.findViewById(android.R.id.content)).getChildAt(0);
        sv.scrollTo(0, 100000);
        ShadowLooper.idleMainLooper();
        ScreenshotTest.png(bau.getWindow().getDecorView(), "teams_2_baustelle");

        Activity start = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        ScreenshotTest.png(start.getWindow().getDecorView(), "teams_3_start");
    }
}
