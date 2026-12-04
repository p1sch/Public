package de.zimmerei.holzliste;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** 🔔 Glocke gegen ein nachgebautes Microsoft Graph: neuer Team-Stand, Erwähnungen, ungelesene E-Mails. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class GlockeTest {

    final List<String> aufrufe = new ArrayList<>();

    static String iso(long t) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new java.util.Date(t));
    }

    static String kal(long t) { // Kalender: ohne Z, Zeitzone extra
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.0000000", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return "{\"dateTime\":\"" + f.format(new java.util.Date(t)) + "\",\"timeZone\":\"UTC\"}";
    }

    static final long JETZT = System.currentTimeMillis(), H = 3600_000L;

    Graph.Transport fake = (m, url, h, body) -> {
        aufrufe.add(url);
        String j;
        if (url.contains("/me?$select=id")) j = "{\"id\":\"ich-123\"}";
        else if (url.contains("/me/joinedTeams")) j = "{\"value\":[{\"id\":\"team-1\",\"displayName\":\"BV Huber\"},{\"id\":\"team-2\",\"displayName\":\"Firma\"}]}";
        else if (url.contains("/teams/team-1/channels?")) j = "{\"value\":[{\"id\":\"kanal-1\",\"displayName\":\"Allgemein\"}]}";
        else if (url.contains("/teams/team-2/channels?")) j = "{\"value\":[{\"id\":\"kanal-9\",\"displayName\":\"Büro\"}]}";
        else if (url.contains("/channels/kanal-9/messages")) j = "{\"value\":[{\"createdDateTime\":\"" + iso(JETZT - 3 * H) + "\","
                + "\"from\":{\"user\":{\"displayName\":\"Chef\"}},\"body\":{\"content\":\"Florian, Termin Freitag?\"},"
                + "\"mentions\":[{\"mentioned\":{\"user\":{\"id\":\"ich-123\"}}}]}]}";
        else if (url.contains("/me/chats?")) j = "{\"value\":["
                + "{\"id\":\"chat-1\",\"topic\":null,\"webUrl\":\"https://teams.microsoft.com/l/chat/1\",\"lastMessagePreview\":{\"createdDateTime\":\"" + iso(JETZT - H) + "\"}},"
                + "{\"id\":\"chat-alt\",\"topic\":\"Altes Projekt\",\"lastMessagePreview\":{\"createdDateTime\":\"" + iso(JETZT - 30 * 24 * H) + "\"}}]}";
        else if (url.contains("/chats/chat-1/messages")) j = "{\"value\":[{\"createdDateTime\":\"" + iso(JETZT - H) + "\","
                + "\"from\":{\"user\":{\"displayName\":\"Max Polier\"}},\"body\":{\"content\":\"@Florian Lieferung kommt 7 Uhr\"},"
                + "\"mentions\":[{\"mentioned\":{\"user\":{\"id\":\"ich-123\"}}}]}]}";
        else if (url.contains("/chats/chat-alt/messages")) j = "{\"value\":[]}";
        else if (url.contains("graph.microsoft.com/beta/me/messages")) j = "{\"value\":[{\"subject\":\"Abnahme Balkon\","
                + "\"from\":{\"emailAddress\":{\"name\":\"Architekt Weber\"}},\"receivedDateTime\":\"" + iso(JETZT - 2 * H) + "\","
                + "\"bodyPreview\":\"@Florian kannst du am Donnerstag?\",\"webLink\":\"https://outlook.office365.com/owa/?ItemID=9\"}]}";
        else if (url.contains("/me/calendarView")) j = "{\"value\":["
                + "{\"subject\":\"Baubesprechung Huber\",\"start\":" + kal(JETZT + 2 * H) + ",\"end\":" + kal(JETZT + 3 * H) + ","
                + "\"location\":{\"displayName\":\"Baustelle\"},\"onlineMeeting\":{\"joinUrl\":\"https://teams.microsoft.com/l/meetup-join/1\"},\"webLink\":\"https://outlook/1\"},"
                + "{\"subject\":\"Urlaub\",\"isAllDay\":true,\"start\":" + kal(JETZT + 24 * H) + ",\"end\":" + kal(JETZT + 48 * H) + "},"
                + "{\"subject\":\"Abgesagt\",\"isCancelled\":true,\"start\":" + kal(JETZT + 5 * H) + ",\"end\":" + kal(JETZT + 6 * H) + "},"
                + "{\"subject\":\"Schon vorbei\",\"start\":" + kal(JETZT - 3 * H) + ",\"end\":" + kal(JETZT - H) + "}]}";
        else if (url.contains("/channels/kanal-1/messages")) j = "{\"value\":["
                + "{\"createdDateTime\":\"2026-11-30T07:10:00Z\",\"webUrl\":\"https://teams.microsoft.com/l/message/1\","
                + "\"from\":{\"user\":{\"displayName\":\"Max Polier\"}},\"body\":{\"content\":\"<p><at id=\\\"0\\\">Florian</at> bitte Sparren prüfen &amp; melden</p>\"},"
                + "\"mentions\":[{\"mentioned\":{\"user\":{\"id\":\"ich-123\"}}}],"
                + "\"replies\":[{\"createdDateTime\":\"2026-11-30T07:12:00Z\",\"from\":{\"user\":{\"displayName\":\"Eva\"}},"
                + "\"body\":{\"content\":\"@Max erledigt\"},\"mentions\":[{\"mentioned\":{\"user\":{\"id\":\"max-9\"}}}]}]},"
                + "{\"createdDateTime\":\"2026-11-30T06:00:00Z\",\"from\":{\"user\":{\"displayName\":\"Eva\"}},\"body\":{\"content\":\"Guten Morgen\"},\"mentions\":[]}"
                + "]}";
        else if (url.contains("/mailFolders/inbox/messages")) j = "{\"value\":["
                + "{\"subject\":\"Lieferung OSB\",\"from\":{\"emailAddress\":{\"name\":\"Holzhandel Müller\",\"address\":\"info@hh.de\"}},"
                + "\"receivedDateTime\":\"2026-11-30T06:30:00Z\",\"bodyPreview\":\"Ihre Lieferung kommt morgen\",\"webLink\":\"https://outlook.office365.com/owa/?ItemID=1\"},"
                + "{\"subject\":\"Angebot\",\"from\":{\"emailAddress\":{\"name\":\"Kunde Huber\"}},\"receivedDateTime\":\"2026-11-30T07:20:00Z\",\"bodyPreview\":\"Hallo\"}"
                + "]}";
        else if (url.contains("/drives/drive-1/")) j = "{\"id\":\"f1\",\"eTag\":\"\\\"{f1},7\\\"\",\"name\":\"baustelle.json\","
                + "\"lastModifiedDateTime\":\"2026-11-30T07:05:00Z\",\"lastModifiedBy\":{\"user\":{\"displayName\":\"Max Polier\"}}}";
        else return new Graph.Antwort(404, "{}".getBytes(StandardCharsets.UTF_8), null);
        return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
    };

    @After
    public void aufraeumen() {
        TeamSync.testGraph = null;
        Glocke.testModus = false;
    }

    private Activity vorbereiten() {
        Activity c = Robolectric.buildActivity(Activity.class).setup().get();
        c.getSharedPreferences("teams", 0).edit().putString("clientId", "x").putString("refresh", "r")
                .putString("access", "a").putLong("ablauf", System.currentTimeMillis() + 3_600_000).commit();
        TeamSync.testGraph = new Graph(fake, () -> "a");
        Glocke.testModus = true;
        Einstellungen.setze(c, Einstellungen.TEAMS_AUTO, false); // kein Hintergrund-Hochladen während des Tests
        Holzliste h = new Holzliste();
        h.projekt = "BV Huber";
        h.teamId = "team-1"; h.teamName = "BV Huber"; h.teamKanal = "kanal-1"; h.teamDrive = "drive-1"; h.teamOrdner = "ordner-1";
        Storage.speichern(c, h);
        // Handy kennt Stand 6 – im Team liegt schon Stand 7 von Max
        c.getSharedPreferences("teamsync", 0).edit().putString(h.id, "{\"eTag\":\"\\\"{f1},6\\\"\"}").commit();
        return c;
    }

    @Test
    public void allesWirdGefunden() {
        Activity c = vorbereiten();
        Glocke.Stand s = Glocke.abrufen(c);
        assertTrue(s.hinweise.toString(), s.hinweise.isEmpty());
        // 1 Änderung, 4 Erwähnungen (Baustellen-Kanal, anderer Team-Kanal, Chat, E-Mail), 2 ungelesene Mails, 2 Termine
        assertEquals(9, s.eintraege.size());
        for (String u : aufrufe) assertFalse("alter Chat wird nicht durchsucht", u.contains("chat-alt/messages"));
        int aend = 0, erw = 0, mail = 0, termin = 0;
        for (Glocke.Eintrag e : s.eintraege) {
            if (Glocke.AENDERUNG.equals(e.art)) { aend++; assertTrue(e.text.startsWith("Max Polier")); }
            if (Glocke.ERWAEHNUNG.equals(e.art)) {
                erw++;
                if (e.link.equals("https://teams.microsoft.com/l/message/1")) {
                    assertTrue(e.titel.startsWith("💬 Max Polier hat dich erwähnt · BV Huber"));
                    assertEquals("Florian bitte Sparren prüfen & melden", e.text);
                }
            }
            if (Glocke.MAIL.equals(e.art)) mail++;
            if (Glocke.TERMIN.equals(e.art)) termin++;
        }
        assertEquals(1, aend); assertEquals(4, erw); assertEquals(2, mail); assertEquals(2, termin);
        boolean chat = false, chef = false, mailErw = false;
        for (Glocke.Eintrag e : s.eintraege) {
            if (e.titel.equals("💬 Max Polier hat dich erwähnt · Chat")) { chat = true; assertEquals("https://teams.microsoft.com/l/chat/1", e.link); }
            if (e.titel.startsWith("💬 Chef hat dich erwähnt · Firma › Büro")) chef = true;
            if (e.titel.equals("📧 Architekt Weber hat dich in einer E-Mail erwähnt")) mailErw = true;
            if (e.titel.equals("📅 Baubesprechung Huber")) {
                assertEquals("Baustelle · Teams-Besprechung", e.text);
                assertEquals("https://teams.microsoft.com/l/meetup-join/1", e.link);
                assertTrue(Glocke.terminZeit(e).startsWith("heute") || Glocke.terminZeit(e).startsWith("morgen"));
            }
            if (e.titel.equals("📅 Urlaub")) assertTrue(Glocke.terminZeit(e).endsWith("ganztägig"));
            assertFalse(e.titel.contains("Abgesagt"));
            assertFalse(e.titel.contains("Schon vorbei"));
        }
        assertTrue(chat); assertTrue(chef); assertTrue(mailErw);
        assertEquals(7, Glocke.neu(c)); // Termine zählen nicht als „neu“
        // nach dem Öffnen der Glocke ist nichts mehr neu
        c.getSharedPreferences("glocke", 0).edit().putLong("gesehen", JETZT + H).commit();
        assertEquals(0, Glocke.neu(c));
    }

    @Test
    public void ausgeschaltetWirdNichtAbgefragt() {
        Activity c = vorbereiten();
        Einstellungen.setze(c, Einstellungen.GLOCKE_MAILS, false);
        Einstellungen.setze(c, Einstellungen.GLOCKE_ERWAEHNUNGEN, false);
        Einstellungen.setze(c, Einstellungen.GLOCKE_CHATS, false);
        Einstellungen.setze(c, Einstellungen.GLOCKE_MAIL_ERW, false);
        Einstellungen.setze(c, Einstellungen.GLOCKE_TERMINE, false);
        Glocke.Stand s = Glocke.abrufen(c);
        assertEquals(1, s.eintraege.size());
        for (String u : aufrufe) {
            assertFalse(u, u.contains("mailFolders"));
            assertFalse(u, u.contains("/messages"));
            assertFalse(u, u.contains("/chats"));
            assertFalse(u, u.contains("calendarView"));
        }
        // Glocke aus → keine Glocken-Rechte, nur noch das für „Aufgaben zuweisen“
        assertEquals(TeamsKonto.SCOPES + " " + TeamsKonto.MITGLIEDER, TeamsKonto.anfrageScopes(c));
    }

    @Test
    public void ohneRechteKommtHinweis() {
        Activity c = vorbereiten();
        Glocke.testModus = false; // echte Prüfung: bei der Anmeldung wurde Mail.Read nicht bestätigt
        Glocke.Stand s = Glocke.abrufen(c);
        assertEquals(1, s.hinweise.size());
        assertTrue(s.hinweise.get(0).contains("neu bei Microsoft anmelden"));
        assertEquals(1, s.eintraege.size()); // die Änderung im Team kommt trotzdem
        for (String x : new String[]{"Mail.Read", "ChannelMessage.Read.All", "Chat.Read", "Calendars.Read"})
            assertTrue(x, TeamsKonto.anfrageScopes(c).contains(x));
        assertEquals(TeamsKonto.SCOPES, TeamsKonto.bestaetigteScopes(c));
        assertEquals(5, TeamsKonto.fehlendeScopes(c).size()); // + TeamMember.Read.All (Aufgaben zuweisen)
        // nach einer Anmeldung mit nur Kalender-Recht fehlen noch drei
        c.getSharedPreferences("teams", 0).edit().putString("scopes", TeamsKonto.SCOPES + " Calendars.Read").commit();
        assertTrue(TeamsKonto.hat(c, "Calendars.Read"));
        assertFalse(TeamsKonto.hat(c, "Chat.Read"));
        assertEquals(4, TeamsKonto.fehlendeScopes(c).size());
    }

    @Test
    public void bildschirm() throws Exception {
        Activity c = vorbereiten();
        Glocke.abrufen(c);
        // eine Erwähnung ist schon „in Bearbeitung“
        for (Glocke.Eintrag e : Glocke.gespeichert(c).eintraege)
            if (e.titel.startsWith("💬 Chef")) Glocke.setzeStatus(c, Glocke.schluessel(e), Glocke.GESEHEN);
        GlockeActivity g = Robolectric.buildActivity(GlockeActivity.class).setup().get();
        g.zeigen(Glocke.gespeichert(c));
        ShadowLooper.idleMainLooper();
        png(g.getWindow().getDecorView(), "40_glocke");
        c.getSharedPreferences("glocke", 0).edit().putLong("gesehen", 0).commit(); // noch nicht angesehen → Zahl an der Glocke
        MainActivity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        png(main.getWindow().getDecorView(), "41_start_glocke");
    }

    @Test
    public void wischenGesehenUndErledigt() throws Exception {
        Activity c = vorbereiten();
        Glocke.abrufen(c);
        GlockeActivity g = Robolectric.buildActivity(GlockeActivity.class).setup().get();
        g.zeigen(Glocke.gespeichert(c));
        ShadowLooper.idleMainLooper();
        java.util.List<WischKarte> karten = new java.util.ArrayList<>();
        sammeln(g.getWindow().getDecorView(), WischKarte.class, karten);
        int vorher = karten.size();
        assertTrue(vorher >= 3);
        assertNotNull(textMit(g.getWindow().getDecorView(), "Wischen:"));

        // ← nach links wischen (echte Fingerbewegung): gesehen → ausgeblendet, Zähler bleibt
        WischKarte erste = karten.get(0);
        erste.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        erste.layout(0, 0, 1000, erste.getMeasuredHeight());
        long t0 = android.os.SystemClock.uptimeMillis();
        erste.dispatchTouchEvent(android.view.MotionEvent.obtain(t0, t0, android.view.MotionEvent.ACTION_DOWN, 900, 50, 0));
        for (int x = 850; x >= 300; x -= 50)
            erste.dispatchTouchEvent(android.view.MotionEvent.obtain(t0, t0 + (900 - x), android.view.MotionEvent.ACTION_MOVE, x, 52, 0));
        erste.dispatchTouchEvent(android.view.MotionEvent.obtain(t0, t0 + 700, android.view.MotionEvent.ACTION_UP, 300, 52, 0));
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        int gesehen = 0;
        for (Glocke.Eintrag e : Glocke.gespeichert(c).eintraege) if (Glocke.GESEHEN.equals(Glocke.status(c, e))) gesehen++;
        assertEquals(1, gesehen);
        assertNotNull(textMit(g.getWindow().getDecorView(), "1 gesehen – noch offen"));
        karten.clear(); sammeln(g.getWindow().getDecorView(), WischKarte.class, karten);
        assertEquals(vorher - 1, karten.size());

        // → nach rechts: erledigt
        karten.get(0).ausfuehren(true);
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
        int erledigt = 0;
        for (Glocke.Eintrag e : Glocke.gespeichert(c).eintraege) if (Glocke.ERLEDIGT.equals(Glocke.status(c, e))) erledigt++;
        assertEquals(1, erledigt);
        karten.clear(); sammeln(g.getWindow().getDecorView(), WischKarte.class, karten);
        assertEquals(vorher - 2, karten.size());

        // Zähler antippen → gesehene aufklappen
        textMit(g.getWindow().getDecorView(), "1 gesehen – noch offen").performClick();
        ShadowLooper.idleMainLooper();
        karten.clear(); sammeln(g.getWindow().getDecorView(), WischKarte.class, karten);
        assertEquals(vorher - 1, karten.size());
        png(g.getWindow().getDecorView(), "43_glocke_wischen");

        // Freigaben: nicht wischbar; die Antwort auf meine Anfrage verschwindet, sobald sie angesehen wurde
        Glocke.Stand s = new Glocke.Stand();
        s.abgerufen = System.currentTimeMillis();
        Glocke.Eintrag a = new Glocke.Eintrag();
        a.art = Glocke.FREIGABE; a.id = "fa:f1:freigegeben"; a.zeit = s.abgerufen;
        a.titel = "✅ Freigegeben – Chef"; a.text = "Mehr Schrauben"; a.link = Glocke.FREIGABE_LINK + "f1";
        s.eintraege.add(a);
        g.zeigen(s);
        karten.clear(); sammeln(g.getWindow().getDecorView(), WischKarte.class, karten);
        assertTrue(karten.isEmpty());
        View titel = textMit(g.getWindow().getDecorView(), "✅ Freigegeben – Chef");
        ((View) titel.getParent()).performClick();
        assertEquals(Glocke.ERLEDIGT, Glocke.status(c, a));
        assertNull(textMit(g.getWindow().getDecorView(), "✅ Freigegeben – Chef"));
    }

    static <T> void sammeln(View v, Class<T> k, java.util.List<T> l) {
        if (k.isInstance(v)) l.add(k.cast(v));
        if (v instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) sammeln(((android.view.ViewGroup) v).getChildAt(i), k, l);
    }

    static View textMit(View v, String teil) {
        if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().contains(teil)) return v;
        if (v instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) {
                View f = textMit(((android.view.ViewGroup) v).getChildAt(i), teil);
                if (f != null) return f;
            }
        return null;
    }

    @Test
    public void nachrichtAlsAufgabe() throws Exception {
        Activity c = vorbereiten();
        Holzliste andere = new Holzliste();
        andere.projekt = "EFH Maier";
        Storage.speichern(c, andere); // jünger → stünde sonst oben
        c.getSharedPreferences("teams", 0).edit().putString("meineId", "ich-123").putString("name", "Florian").commit();
        Glocke.abrufen(c);
        Glocke.Eintrag max = null;
        for (Glocke.Eintrag e : Glocke.gespeichert(c).eintraege) if (e.text.contains("Sparren prüfen")) max = e;
        assertNotNull(max);
        GlockeActivity g = Robolectric.buildActivity(GlockeActivity.class).setup().get();
        g.zeigen(Glocke.gespeichert(c));
        ShadowLooper.idleMainLooper();
        // Knopf nur bei Erwähnungen/Mails, nicht bei Team-Änderungen oder Terminen
        java.util.List<android.widget.TextView> knoepfe = new java.util.ArrayList<>();
        sammeln(g.getWindow().getDecorView(), android.widget.TextView.class, knoepfe);
        int n = 0, erwMail = 0;
        for (android.widget.TextView t : knoepfe) if ("📋 Als Aufgabe".contentEquals(t.getText())) n++;
        for (Glocke.Eintrag e : Glocke.gespeichert(c).eintraege) if (GlockeActivity.alsAufgabe(e)) erwMail++;
        assertEquals(erwMail, n);
        assertTrue(n > 0);
        png(g.getWindow().getDecorView(), "45_glocke_als_aufgabe");

        View titel = textMit(g.getWindow().getDecorView(), "Sparren prüfen");
        View karte = (View) titel.getParent();
        View knopf = null;
        for (int i = 0; i < ((android.view.ViewGroup) karte).getChildCount(); i++) {
            View x = ((android.view.ViewGroup) karte).getChildAt(i);
            if (x instanceof android.widget.TextView && "📋 Als Aufgabe".contentEquals(((android.widget.TextView) x).getText())) knopf = x;
        }
        assertNotNull(knopf);
        assertTrue("lange drücken geht auch", karte.isLongClickable());
        knopf.performClick();
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog d = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals("Florian bitte Sparren prüfen & melden", finde(d.getWindow().getDecorView(), android.widget.EditText.class, 0).getText().toString());
        android.widget.Spinner sp = finde(d.getWindow().getDecorView(), android.widget.Spinner.class, 0);
        assertTrue("passende Baustelle vorausgewählt", sp.getSelectedItem().toString().startsWith("BV Huber"));
        String info = finde(d.getWindow().getDecorView(), android.widget.EditText.class, 1).getText().toString();
        assertTrue(info, info.startsWith("von Max Polier · ") && info.endsWith(" · aus Teams-Chat"));
        assertNotNull(textMit(d.getWindow().getDecorView(), "👤  Für: mich"));
        assertNotNull(textMit(d.getWindow().getDecorView(), "Meldung danach als erledigt abhaken"));
        png(d.getWindow().getDecorView(), "46_aufgabe_aus_nachricht");
        d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();

        Holzliste h = null;
        for (Holzliste x : Storage.alle(c)) if ("team-1".equals(x.teamId)) h = Storage.laden(c, x.id);
        Aufgabe a = h.aufgaben.get(h.aufgaben.size() - 1);
        assertEquals("Florian bitte Sparren prüfen & melden", a.text);
        assertEquals(NachrichtAufgabe.ABSCHNITT, a.abschnitt);
        assertEquals(max.link, a.quelle);
        assertTrue(a.istZugewiesen("ich-123"));
        assertTrue("sich selbst keine Teams-Nachricht", a.offeneMeldungen().isEmpty());
        assertEquals(Glocke.ERLEDIGT, Glocke.status(c, max));
        assertTrue(Storage.laden(c, andere.id).aufgaben.isEmpty());
        // JSON: Link bleibt, alte Aufgaben ohne Feld
        assertEquals(max.link, Aufgabe.fromJson(a.toJson()).quelle);
        assertFalse(new Aufgabe("", "x", "").toJson().has("quelle"));

        // „Öffnen“ → Aufgaben der Baustelle, dort „💬 Nachricht öffnen“
        android.app.AlertDialog ok = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertTrue(((android.widget.TextView) ok.findViewById(android.R.id.message)).getText().toString().contains(NachrichtAufgabe.ABSCHNITT));
        ok.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        android.content.Intent auf = org.robolectric.Shadows.shadowOf(g).getNextStartedActivity();
        assertEquals(h.id, auf.getStringExtra(EditorActivity.EXTRA_ID));
        EditorActivity ed = Robolectric.buildActivity(EditorActivity.class, auf).setup().get();
        ShadowLooper.idleMainLooper();
        View oeffnen = textMit(ed.getWindow().getDecorView(), "💬 Nachricht öffnen");
        assertNotNull(oeffnen);
        png(ed.getWindow().getDecorView(), "47_aufgabe_mit_nachricht");
        oeffnen.performClick();
        android.content.Intent link = org.robolectric.Shadows.shadowOf(ed).getNextStartedActivity();
        assertEquals(max.link, link.getData().toString());
    }

    static <T extends View> T finde(View v, Class<T> k, int nr) {
        java.util.List<T> l = new java.util.ArrayList<>();
        sammeln(v, k, l);
        return l.get(nr);
    }

    @Test
    public void widget() throws Exception {
        Activity c = vorbereiten();
        Glocke.abrufen(c);
        java.util.List<WidgetService.Zeile> z = WidgetService.zeilen(c);
        assertEquals("📅  TERMINE", z.get(0).ueberschrift);
        assertEquals("📅 Baubesprechung Huber", z.get(1).eintrag.titel); // nächster Termin zuerst
        assertEquals("📅 Urlaub", z.get(2).eintrag.titel);
        assertEquals("💬  ERWÄHNUNGEN", z.get(3).ueberschrift);
        assertEquals(10, z.size());
        Glocke.setzeStatus(c, Glocke.schluessel(z.get(5).eintrag), Glocke.GESEHEN); // zweite Erwähnung: in Bearbeitung
        // Liste + Kopf wie auf dem Startbildschirm zeichnen
        WidgetService.Fabrik f = new WidgetService.Fabrik(c);
        f.onCreate();
        assertEquals(10, f.getCount());
        android.widget.LinearLayout box = new android.widget.LinearLayout(c);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFF6E8CA8); // Hintergrundbild des Startbildschirms
        int p = Ui.dp(c, 12);
        box.setPadding(p, p, p, p);
        android.widget.RemoteViews kopf = MaterialWidget.ansicht(c, 1, false);
        View w = kopf.apply(c, box);
        android.widget.ListView lv = w.findViewById(R.id.widget_liste);
        android.widget.FrameLayout rahmen = (android.widget.FrameLayout) lv.getParent();
        rahmen.removeAllViews();
        android.widget.LinearLayout liste = new android.widget.LinearLayout(c);
        liste.setOrientation(android.widget.LinearLayout.VERTICAL);
        liste.setPadding(Ui.dp(c, 8), Ui.dp(c, 4), Ui.dp(c, 8), 0);
        for (int i = 0; i < Math.min(8, f.getCount()); i++) liste.addView(f.getViewAt(i).apply(c, liste));
        rahmen.addView(liste);
        box.addView(w, new android.widget.LinearLayout.LayoutParams(Ui.dp(c, 340), Ui.dp(c, 540)));
        int bw = View.MeasureSpec.makeMeasureSpec(Ui.dp(c, 364), View.MeasureSpec.EXACTLY);
        int bh = View.MeasureSpec.makeMeasureSpec(Ui.dp(c, 564), View.MeasureSpec.EXACTLY);
        box.measure(bw, bh);
        box.layout(0, 0, box.getMeasuredWidth(), box.getMeasuredHeight());
        png(box, "42_widget");
        // Antippen: Fill-in trägt den Link
        android.widget.RemoteViews zeile = f.getViewAt(1);
        assertNotNull(zeile);
    }

    @Test
    public void gesehenErledigtUndErinnerungston() throws Exception {
        Activity c = vorbereiten();
        org.robolectric.Shadows.shadowOf(c.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        android.app.NotificationManager nm = c.getSystemService(android.app.NotificationManager.class);
        Glocke.abrufen(c); // ruft am Ende die Erinnerung auf
        int offen = Glocke.offene(c).size();
        assertTrue("es gibt offene Meldungen: " + offen, offen >= 3);
        assertEquals("Benachrichtigung mit Ton", 1, org.robolectric.Shadows.shadowOf(nm).getAllNotifications().size());
        for (Glocke.Eintrag e : Glocke.offene(c)) assertFalse("Termine klingeln nicht", Glocke.TERMIN.equals(e.art));

        // 👁 gesehen → in Bearbeitung, zählt nicht mehr als neu/offen, bleibt aber sichtbar
        Glocke.Eintrag erw = null;
        for (Glocke.Eintrag e : Glocke.offene(c)) if (Glocke.ERWAEHNUNG.equals(e.art)) { erw = e; break; }
        int neuVorher = Glocke.neu(c);
        Glocke.setzeStatus(c, Glocke.schluessel(erw), Glocke.GESEHEN);
        assertEquals(Glocke.GESEHEN, Glocke.status(c, erw));
        assertEquals(neuVorher - 1, Glocke.neu(c));
        assertEquals(offen - 1, Glocke.offene(c).size());
        boolean imWidget = false;
        for (WidgetService.Zeile z : WidgetService.zeilen(c)) if (z.eintrag != null && z.eintrag.titel.equals(erw.titel)) imWidget = true;
        assertTrue(imWidget);
        // Status überlebt einen neuen Abruf (gleicher Schlüssel)
        Glocke.abrufen(c);
        assertEquals(Glocke.GESEHEN, Glocke.status(c, erw));

        // ✓ erledigt → verschwindet aus Widget und Glocke
        Glocke.setzeStatus(c, Glocke.schluessel(erw), Glocke.ERLEDIGT);
        for (WidgetService.Zeile z : WidgetService.zeilen(c)) assertFalse(z.eintrag != null && z.eintrag.titel.equals(erw.titel));
        assertEquals(1, Glocke.erledigteZurueck(c));
        assertEquals("", Glocke.status(c, erw));

        // Takt: 15 bzw. 20 Minuten (2 min Spielraum für Android)
        long t = System.currentTimeMillis(), m = 60_000L;
        assertFalse(Erinnerung.faellig(t, t - 10 * m, 15));
        assertTrue(Erinnerung.faellig(t, t - 14 * m, 15));
        assertFalse(Erinnerung.faellig(t, t - 15 * m, 20));
        assertTrue(Erinnerung.faellig(t, t - 19 * m, 20));
        assertTrue(Erinnerung.faellig(t, 0, 20));
        Einstellungen.setzeErinnerungTakt(c, 20);
        assertEquals("alle 20 min → Abruf alle 10 min", 10, WidgetJob.takt(c));
        Einstellungen.setzeErinnerungTakt(c, 15);
        assertEquals(15, WidgetJob.takt(c));

        // „👁 Alle gesehen“ in der Benachrichtigung → Ruhe
        new Erinnerung().onReceive(c, new android.content.Intent(Erinnerung.ALLE_GESEHEN));
        assertTrue(Glocke.offene(c).isEmpty());
        assertEquals(0, org.robolectric.Shadows.shadowOf(nm).getAllNotifications().size());

        // Erinnerung aus → keine Benachrichtigung
        Glocke.erledigteZurueck(c);
        c.getSharedPreferences("glocke_status", 0).edit().clear().commit();
        Einstellungen.setze(c, Einstellungen.ERINNERUNG, false);
        Erinnerung.pruefen(c);
        assertEquals(0, org.robolectric.Shadows.shadowOf(nm).getAllNotifications().size());
    }

    /** Android 14+: Jobs mit Netzbedingung stürzen ohne ACCESS_NETWORK_STATE ab (Robolectric prüft das nicht selbst). */
    @Test
    public void manifestHatNetzwerkErlaubnisFuerHintergrundJobs() throws Exception {
        String m = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/AndroidManifest.xml")), StandardCharsets.UTF_8);
        assertTrue(m.contains("android.permission.ACCESS_NETWORK_STATE"));
        assertTrue(m.contains("android.permission.RECEIVE_BOOT_COMPLETED"));
    }

    @Test
    public void verschobeneMailBleibtErledigtUndStatusUeberlebtNeuinstallation() throws Exception {
        Activity c = vorbereiten();
        // Mail-Erwähnung: Link ändert sich beim Verschieben, internetMessageId nicht
        Glocke.Eintrag m1 = new Glocke.Eintrag();
        m1.art = Glocke.ERWAEHNUNG; m1.titel = "📧 Weber hat dich in einer E-Mail erwähnt"; m1.zeit = 1000;
        m1.link = "https://outlook/?ItemID=AAA"; m1.id = Glocke.mitId("m:", "<abc@firma.de>");
        Glocke.setzeStatus(c, Glocke.schluessel(m1), Glocke.ERLEDIGT);
        Glocke.Eintrag verschoben = Glocke.Eintrag.von(m1.json());
        verschoben.link = "https://outlook/?ItemID=BBB";
        assertEquals("verschoben = gleiche Meldung", Glocke.ERLEDIGT, Glocke.status(c, verschoben));
        // alter Schlüssel (bis 2.0.49) wird übernommen
        Glocke.Eintrag alt = new Glocke.Eintrag();
        alt.art = Glocke.ERWAEHNUNG; alt.titel = "💬 Max hat dich erwähnt · BV"; alt.zeit = 2000; alt.link = "https://teams/1";
        Glocke.setzeStatus(c, Glocke.alterSchluessel(alt), Glocke.GESEHEN);
        alt.id = Glocke.mitId("t:", "1700000000");
        assertEquals(Glocke.GESEHEN, Glocke.status(c, alt));
        assertEquals("", Glocke.mitId("m:", ""));

        // Abgleich über OneDrive: Datei wird gespeichert und nach „Neuinstallation“ zurückgeholt
        java.util.Map<String, byte[]> onedrive = new java.util.HashMap<>();
        Graph.Transport mitDrive = (m, url, h, body) -> {
            if (url.contains("/me/drive/root:/Apps/Materialliste/glocke-status.json:/content")) {
                if ("PUT".equals(m)) { onedrive.put("datei", body); return new Graph.Antwort(201, "{}".getBytes(StandardCharsets.UTF_8), null); }
                byte[] d = onedrive.get("datei");
                return d == null ? new Graph.Antwort(404, "{}".getBytes(StandardCharsets.UTF_8), null) : new Graph.Antwort(200, d, null);
            }
            return fake.senden(m, url, h, body);
        };
        Graph g = new Graph(mitDrive, () -> "a");
        TeamSync.testGraph = g;
        Glocke.statusAbgleichen(c, g);
        assertNotNull("hochgeladen", onedrive.get("datei"));
        assertTrue(new String(onedrive.get("datei"), StandardCharsets.UTF_8).contains("erledigt:"));
        c.getSharedPreferences("glocke_status", 0).edit().clear().commit(); // Neuinstallation
        assertEquals("", Glocke.status(c, verschoben));
        Glocke.abrufen(c); // holt den Stand aus dem OneDrive
        assertEquals(Glocke.ERLEDIGT, Glocke.status(c, verschoben));
        // wieder offen machen gewinnt, weil jünger
        Thread.sleep(3);
        Glocke.setzeStatus(c, Glocke.schluessel(verschoben), "");
        Glocke.statusAbgleichen(c, g);
        c.getSharedPreferences("glocke_status", 0).edit().clear().commit();
        Glocke.statusAbgleichen(c, g);
        assertEquals("", Glocke.status(c, verschoben));
    }

    @Test
    public void ohneInternetBleibtDerLetzteStand() {
        Activity c = vorbereiten();
        Glocke.Stand vorher = Glocke.abrufen(c);
        assertTrue(vorher.eintraege.size() > 3);
        TeamSync.testGraph = new Graph((m, url, h, body) -> { throw new java.net.UnknownHostException("Unable to resolve host \"graph.microsoft.com\""); }, () -> "a");
        Glocke.Stand s = Glocke.abrufen(c);
        assertEquals("nichts verloren", vorher.eintraege.size(), s.eintraege.size());
        assertEquals(1, s.hinweise.size());
        assertTrue(s.hinweise.get(0), s.hinweise.get(0).startsWith("📶 Gerade keine Internetverbindung"));
        assertEquals("gespeicherter Stand bleibt", vorher.eintraege.size(), Glocke.gespeichert(c).eintraege.size());
    }

    @Test
    public void kanalMitFehler504LegtNichtAllesLahm() {
        Activity c = vorbereiten();
        Graph.wartenMs = 0;
        try {
            Glocke.abrufen(c); // erster Abruf: alles da (u. a. „Chef … · Firma › Büro“)
            Graph.Transport hakt = (m, url, h, body) -> {
                if (url.contains("/channels/kanal-9/messages")) return new Graph.Antwort(504, "{}".getBytes(StandardCharsets.UTF_8), null);
                if (url.contains("/channels/kanal-1/messages") && url.contains("expand")) return new Graph.Antwort(504, "{}".getBytes(StandardCharsets.UTF_8), null);
                return fake.senden(m, url, h, body);
            };
            TeamSync.testGraph = new Graph(hakt, () -> "a");
            Glocke.Stand s = Glocke.abrufen(c);
            boolean chef = false, baustelle = false;
            for (Glocke.Eintrag e : s.eintraege) {
                if (e.titel.startsWith("💬 Chef hat dich erwähnt · Firma › Büro")) chef = true;
                if (e.titel.contains("· BV Huber")) baustelle = true;
            }
            assertTrue("Kanal mit 504: letzte bekannte Erwähnung bleibt", chef);
            assertTrue("Kanal ohne Antworten nachgeladen", baustelle);
            assertEquals(1, s.hinweise.size());
            assertTrue(s.hinweise.get(0), s.hinweise.get(0).contains("1 Kanal gerade nicht erreichbar"));
        } finally {
            Graph.wartenMs = 1500;
        }
    }

    @Test
    public void widgetTakt10oder15Minuten() {
        Activity c = vorbereiten();
        android.app.job.JobScheduler js = c.getSystemService(android.app.job.JobScheduler.class);
        WidgetJob.planen(c);
        android.app.job.JobInfo regel = js.getPendingJob(WidgetJob.REGELMAESSIG);
        android.app.job.JobInfo naechster = js.getPendingJob(WidgetJob.NAECHSTER);
        assertNotNull(regel);
        assertEquals(15 * WidgetJob.MINUTE, regel.getIntervalMillis());
        assertNotNull(naechster);
        assertEquals(15 * WidgetJob.MINUTE, naechster.getMinLatencyMillis()); // Standard: 15 Minuten
        Einstellungen.setzeWidgetTakt(c, 10);
        WidgetJob.naechsten(c);
        naechster = js.getPendingJob(WidgetJob.NAECHSTER);
        assertEquals(10 * WidgetJob.MINUTE, naechster.getMinLatencyMillis());
        assertTrue(naechster.getMaxExecutionDelayMillis() <= 12 * WidgetJob.MINUTE);
        WidgetJob.abbrechen(c);
        assertNull(js.getPendingJob(WidgetJob.NAECHSTER));
    }

    @Test
    public void neueAnmeldungBestimmtKontoNeu() throws Exception {
        Activity c = vorbereiten();
        TeamsKonto.setzeMeineId(c, "altes-konto");
        c.getSharedPreferences("teams", 0).edit().putString("state", "s1").putString("verifier", "v1").commit();
        Graph.Transport login = (m, url, h, body) -> {
            String j = url.contains("/oauth2/v2.0/token")
                    ? "{\"access_token\":\"neu\",\"refresh_token\":\"r2\",\"expires_in\":3600}"
                    : "{\"displayName\":\"Florian\"}";
            return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
        };
        TeamsKonto.rueckkehr(c, android.net.Uri.parse("de.zimmerei.holzliste://auth?code=abc&state=s1"), login);
        assertEquals("", TeamsKonto.meineId(c)); // wird beim nächsten Abruf vom neuen Konto geholt (/me)
        Glocke.abrufen(c);
        assertEquals("ich-123", TeamsKonto.meineId(c));
    }

    private static void png(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
