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

    Graph.Transport fake = (m, url, h, body) -> {
        aufrufe.add(url);
        String j;
        if (url.contains("/me?$select=id")) j = "{\"id\":\"ich-123\"}";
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
        assertEquals(4, s.eintraege.size()); // 1 Änderung, 1 Erwähnung (nicht die Antwort an Max), 2 Mails
        // neueste zuerst
        assertTrue(s.eintraege.get(0).titel.contains("Kunde Huber"));
        int aend = 0, erw = 0, mail = 0;
        for (Glocke.Eintrag e : s.eintraege) {
            if (Glocke.AENDERUNG.equals(e.art)) { aend++; assertTrue(e.text.startsWith("Max Polier")); }
            if (Glocke.ERWAEHNUNG.equals(e.art)) {
                erw++;
                assertTrue(e.titel.startsWith("💬 Max Polier hat dich erwähnt"));
                assertEquals("Florian bitte Sparren prüfen & melden", e.text);
                assertEquals("https://teams.microsoft.com/l/message/1", e.link);
            }
            if (Glocke.MAIL.equals(e.art)) mail++;
        }
        assertEquals(1, aend); assertEquals(1, erw); assertEquals(2, mail);
        assertEquals(4, Glocke.neu(c));
        // nach dem Öffnen der Glocke ist nichts mehr neu
        c.getSharedPreferences("glocke", 0).edit().putLong("gesehen", Graph.zeit("2026-11-30T08:00:00Z")).commit();
        assertEquals(0, Glocke.neu(c));
    }

    @Test
    public void ausgeschaltetWirdNichtAbgefragt() {
        Activity c = vorbereiten();
        Einstellungen.setze(c, Einstellungen.GLOCKE_MAILS, false);
        Einstellungen.setze(c, Einstellungen.GLOCKE_ERWAEHNUNGEN, false);
        Glocke.Stand s = Glocke.abrufen(c);
        assertEquals(1, s.eintraege.size());
        for (String u : aufrufe) {
            assertFalse(u, u.contains("mailFolders"));
            assertFalse(u, u.contains("/messages"));
        }
    }

    @Test
    public void ohneRechteKommtHinweis() {
        Activity c = vorbereiten();
        Glocke.testModus = false; // echte Prüfung: bei der Anmeldung wurde Mail.Read nicht bestätigt
        Glocke.Stand s = Glocke.abrufen(c);
        assertEquals(1, s.hinweise.size());
        assertTrue(s.hinweise.get(0).contains("neu bei Microsoft anmelden"));
        assertEquals(1, s.eintraege.size()); // die Änderung im Team kommt trotzdem
        assertEquals(TeamsKonto.SCOPES + " " + TeamsKonto.GLOCKE_SCOPES, TeamsKonto.anfrageScopes(c));
        assertEquals(TeamsKonto.SCOPES, TeamsKonto.bestaetigteScopes(c));
    }

    @Test
    public void bildschirm() throws Exception {
        Activity c = vorbereiten();
        Glocke.abrufen(c);
        GlockeActivity g = Robolectric.buildActivity(GlockeActivity.class).setup().get();
        g.zeigen(Glocke.gespeichert(c));
        ShadowLooper.idleMainLooper();
        png(g.getWindow().getDecorView(), "40_glocke");
        c.getSharedPreferences("glocke", 0).edit().putLong("gesehen", 0).commit(); // noch nicht angesehen → Zahl an der Glocke
        MainActivity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        png(main.getWindow().getDecorView(), "41_start_glocke");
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
