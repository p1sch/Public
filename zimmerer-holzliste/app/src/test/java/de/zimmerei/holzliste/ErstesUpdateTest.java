package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.json.JSONObject;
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
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/** Erstes Update der Testphase: Team-Chat, Suche/Favoriten, „bearbeitet … FP“, Glocke nur Erwähnungen, AW aus Teams. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class ErstesUpdateTest {

    final List<String> aufrufe = new ArrayList<>();

    @After
    public void aufraeumen() {
        ChatActivity.testGraph = null;
        TeamsDateien.testGraph = null;
        TeamSync.testGraph = null;
    }

    private Activity ctx() { return Robolectric.buildActivity(Activity.class).setup().get(); }

    private static void ich(Activity c, String name) {
        c.getSharedPreferences("teams", 0).edit().putString("name", name).commit();
    }

    // ---------------------------------------------------------------- bearbeitet … FP

    @Test
    public void stempelNurFuerGeaenderteUndNeueEintraege() {
        Activity c = ctx();
        ich(c, "Florian Pischetsrieder");
        assertEquals("FP", Stempel.kuerzel("Florian Pischetsrieder"));
        assertEquals("MM", Stempel.kuerzel("Max Muster"));
        assertEquals("EV", Stempel.kuerzel("Eva"));
        long t = ZeiterfassungTest.um(12, 12, 10, 0);
        assertEquals("bearbeitet 12.12.26 FP", Stempel.text("Florian Pischetsrieder", t));
        assertEquals("", Stempel.text("", 0));

        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        h.aufgaben.add(new Aufgabe("", "Sparren stellen", ""));
        h.aufgaben.add(new Aufgabe("", "Lattung", ""));
        h.aufgaben.get(0).von = "Max Muster"; h.aufgaben.get(0).am = 1000;
        h.aufgaben.get(1).von = "Max Muster"; h.aufgaben.get(1).am = 1000;
        Storage.schreiben(c, h, true); // Stand von Max (z. B. aus dem Team)

        Holzliste neu = Storage.laden(c, h.id);
        neu.aufgaben.get(1).erledigt = true;                 // geändert
        neu.aufgaben.add(new Aufgabe("", "Aufräumen", ""));  // neu
        Storage.speichern(c, neu);
        Holzliste z = Storage.laden(c, h.id);
        assertEquals("unverändert: Stempel bleibt", "Max Muster", z.aufgaben.get(0).von);
        assertEquals(1000, z.aufgaben.get(0).am);
        assertEquals("abgehakt: wer und wann", "Florian Pischetsrieder", z.aufgaben.get(1).von);
        assertTrue(z.aufgaben.get(1).am > 1000);
        assertEquals("Florian Pischetsrieder", z.aufgaben.get(2).von);
        // verschoben = nicht geändert
        Holzliste v = Storage.laden(c, h.id);
        v.aufgaben.add(0, v.aufgaben.remove(2));
        Storage.speichern(c, v);
        assertEquals("Max Muster", Storage.laden(c, h.id).aufgaben.get(1).von);
    }

    @Test
    public void bearbeitetNurBeiEchterAenderung() throws Exception {
        Activity c = ctx();
        ich(c, "Florian Pischetsrieder");
        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        for (String t : new String[]{"Sparren stellen", "Lattung", "Aufräumen"}) {
            Aufgabe a = new Aufgabe("", t, "");
            a.von = "Max Muster"; a.am = 1000;
            h.aufgaben.add(a);
        }
        Rapport r = Rapport.neu(Rapport.RAPPORT, ZeiterfassungTest.um(25, 11, 18, 0), h, new ArrayList<>(), "", 0);
        r.von = "Max Muster"; r.am = 1000;
        h.rapporte.add(r);
        Storage.schreiben(c, h, true);

        // nur öffnen und wieder speichern (passiert beim Verlassen jedes Bildschirms): nichts ist „bearbeitet“
        Storage.speichern(c, Storage.laden(c, h.id));
        Holzliste z = Storage.laden(c, h.id);
        for (Aufgabe a : z.aufgaben) assertEquals("Max Muster", a.von);
        assertEquals("Max Muster", z.rapporte.get(0).von);

        // die App trägt selbst etwas nach (Erwähnung verschickt, Titel neu gebildet): kein „bearbeitet“
        z.aufgaben.get(0).gemeldet.add("azubi-2");
        z.rapporte.get(0).titel = "01_Rapport_EFH Huber_Dachstuhl";
        Storage.speichern(c, z);
        z = Storage.laden(c, h.id);
        assertEquals("Max Muster", z.aufgaben.get(0).von);
        assertEquals(1000, z.aufgaben.get(0).am);
        assertEquals("Max Muster", z.rapporte.get(0).von);

        // ich habe die Liste offen, ein Kollege ändert inzwischen „Lattung“ (kommt übers Team)
        Holzliste offen = Storage.laden(c, h.id);
        Holzliste kollege = Storage.laden(c, h.id);
        kollege.aufgaben.get(1).text = "Lattung 30/50";
        kollege.aufgaben.get(1).von = "Eva Büro"; kollege.aufgaben.get(1).am = 5000;
        Storage.schreiben(c, kollege, true);
        // ich ändere nur „Aufräumen“ → nur das ist von mir; „Sparren“ und „Lattung“ werden nicht mir zugeschrieben
        offen.aufgaben.get(2).erledigt = true;
        Storage.speichern(c, offen);
        z = Storage.laden(c, h.id);
        assertEquals("Max Muster", z.aufgaben.get(0).von);
        assertNotEquals("nicht angefasst = nicht von mir", "Florian Pischetsrieder", z.aufgaben.get(1).von);
        assertEquals("Florian Pischetsrieder", z.aufgaben.get(2).von);
    }

    @Test
    public void aenderungenAndererWerdenAlsNeuMarkiert() throws Exception {
        Activity c = ctx();
        ich(c, "Florian Pischetsrieder");
        Holzliste h = new Holzliste();
        h.id = "bv1";
        Stempel.oeffnen(c, h.id, Stempel.WERKZEUG); // ich schaue mir das Werkzeug an
        Thread.sleep(5);
        Werkzeug w = new Werkzeug();
        w.name = "Kappsäge"; w.von = "Max Muster"; w.am = System.currentTimeMillis();
        h.werkzeug.add(w);
        Werkzeug meins = new Werkzeug();
        meins.name = "Akkuschrauber"; meins.von = "Florian Pischetsrieder"; meins.am = System.currentTimeMillis();
        h.werkzeug.add(meins);
        assertEquals("● 1 neu von MM", Stempel.neuText(c, h, Stempel.WERKZEUG));
        Stempel.oeffnen(c, h.id, Stempel.WERKZEUG); // beim Öffnen: in dieser Ansicht noch markiert …
        assertTrue(Stempel.neu(c, h.id, Stempel.WERKZEUG, w.von, w.am));
        assertFalse("eigene Änderung ist nie neu", Stempel.neu(c, h.id, Stempel.WERKZEUG, meins.von, meins.am));
        assertEquals("… danach gilt es als gesehen", "", Stempel.neuText(c, h, Stempel.WERKZEUG));
        // JSON hin und zurück
        Holzliste j = Holzliste.fromJson(h.toJson());
        assertEquals("Max Muster", j.werkzeug.get(0).von);
        assertEquals(w.am, j.werkzeug.get(0).am);
    }

    // ---------------------------------------------------------------- Suche / Favoriten

    @Test
    public void sucheUndFavoriten() throws Exception {
        assertTrue(Suchleiste.passt("huber dach", "EFH Huber – Dachstuhl", "Familie Huber"));
        assertFalse(Suchleiste.passt("maier", "EFH Huber – Dachstuhl"));
        assertTrue(Suchleiste.passt("  ", "egal"));
        Activity c = ctx();
        for (String n : new String[]{"EFH Huber – Dachstuhl", "Carport Maier", "Garage Schmidt"}) {
            Holzliste h = new Holzliste(); h.projekt = n; Storage.speichern(c, h);
        }
        String schmidt = null;
        for (Holzliste h : Storage.alle(c)) if (h.projekt.startsWith("Garage")) schmidt = h.id;
        Suchleiste.umschalten(c, Suchleiste.BAUSTELLEN, schmidt);
        assertTrue(Suchleiste.istFavorit(c, Suchleiste.BAUSTELLEN, schmidt));
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        android.widget.ListView lv = finde(m.getWindow().getDecorView(), android.widget.ListView.class);
        assertEquals("⭐  FAVORITEN", lv.getAdapter().getItem(0));
        assertEquals("Garage Schmidt", ((Holzliste) lv.getAdapter().getItem(1)).projekt);
        png(m.getWindow().getDecorView(), "50_start_suche_favoriten");
        android.widget.EditText such = finde(m.getWindow().getDecorView(), android.widget.EditText.class);
        such.setText("carport");
        ShadowLooper.idleMainLooper();
        assertEquals(1, lv.getAdapter().getCount());
        assertEquals("Carport Maier", ((Holzliste) lv.getAdapter().getItem(0)).projekt);
        Suchleiste.umschalten(c, Suchleiste.BAUSTELLEN, schmidt);
        assertFalse(Suchleiste.istFavorit(c, Suchleiste.BAUSTELLEN, schmidt));
    }

    // ---------------------------------------------------------------- Team-Chat

    Graph.Transport chatFake = (m, url, h, body) -> {
        aufrufe.add(m + " " + url);
        String j;
        if (url.contains("/me?$select=id")) j = "{\"id\":\"ich-1\"}";
        else if (url.contains("/teams/bv-team/channels/bv-kanal/messages")) j = "{\"value\":[" + ChatTest.nachricht("t1", null, "max-9", "Max Polier",
                System.currentTimeMillis() - 60000, "<p>Gerüst steht</p>", null, null) + "]}";
        else if (url.contains("/teams/firma/channels/chat-kanal/messages")) j = "{\"value\":[" + ChatTest.nachricht("f1", null, "eva-7", "Eva Büro",
                System.currentTimeMillis() - 60000, "<p>Morgen Betriebsversammlung</p>", null, null) + "]}";
        else j = "{\"value\":[]}";
        return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
    };

    @Test
    public void teamChatAusDerBaustelleMitUmschalter() throws Exception {
        Activity c = ctx();
        Chat.einrichten(c, "firma", "chat-kanal", "Firma › Mitarbeiter-Chat");
        Einstellungen.prefs(c).edit().putBoolean(Chat.FEST, true).apply();
        ChatActivity.testGraph = new Graph(chatFake, () -> "a");
        Intent i = new Intent(c, ChatActivity.class).putExtra(ChatActivity.EXTRA_TEAM, "bv-team")
                .putExtra(ChatActivity.EXTRA_KANAL, "bv-kanal").putExtra(ChatActivity.EXTRA_NAME, "EFH Huber – Dachstuhl");
        org.robolectric.android.controller.ActivityController<ChatActivity> ac = Robolectric.buildActivity(ChatActivity.class, i).setup();
        ChatActivity a = ac.get();
        warten(() -> aufrufe.stream().anyMatch(u -> u.contains("bv-kanal/messages")));
        assertTrue("zuerst der Team-Chat der Baustelle", aufrufe.stream().anyMatch(u -> u.contains("/teams/bv-team/channels/bv-kanal/messages")));
        assertFalse(aufrufe.stream().anyMatch(u -> u.contains("chat-kanal/messages")));
        assertEquals("💬 EFH Huber – Dachstuhl", a.getTitle().toString());
        png(a.getWindow().getDecorView(), "51_team_chat");
        a.umschalten(false);
        warten(() -> aufrufe.stream().anyMatch(u -> u.contains("chat-kanal/messages")));
        assertEquals("💬 Firma › Mitarbeiter-Chat", a.getTitle().toString());
        ac.pause();
    }

    // ---------------------------------------------------------------- Glocke: nur Erwähnungen abhaken

    @Test
    public void nurErwaehnungenHabenKnoepfe() {
        Glocke.Eintrag e = new Glocke.Eintrag();
        for (String art : new String[]{Glocke.AENDERUNG, Glocke.MAIL, Glocke.TERMIN}) { e.art = art; assertFalse(art, Glocke.abhakbar(e)); }
        e.art = Glocke.ERWAEHNUNG;
        assertTrue(Glocke.abhakbar(e));
    }

    // ---------------------------------------------------------------- Arbeitsanweisung aus Teams-Dateien

    @Test
    public void teamsDateienOrdnerZuerstNurPdfs() throws Exception {
        Graph g = new Graph((m, url, h, body) -> {
            aufrufe.add(url);
            String j = url.contains("/root/children") ? "{\"value\":["
                    + "{\"id\":\"d2\",\"name\":\"Zeichnung.dwg\",\"file\":{}},"
                    + "{\"id\":\"d1\",\"name\":\"Arbeitsanweisung 26-001.pdf\",\"file\":{}},"
                    + "{\"id\":\"o2\",\"name\":\"Rapporte\",\"folder\":{\"childCount\":3}},"
                    + "{\"id\":\"o1\",\"name\":\"Allgemein\",\"folder\":{\"childCount\":5}}]}" : "{\"value\":[]}";
            return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
        }, () -> "a");
        List<JSONObject> l = g.ordnerInhalt("drive-1", null);
        assertEquals(Arrays.asList("Allgemein", "Rapporte", "Arbeitsanweisung 26-001.pdf", "Zeichnung.dwg"),
                Arrays.asList(l.get(0).optString("name"), l.get(1).optString("name"), l.get(2).optString("name"), l.get(3).optString("name")));
        assertTrue(TeamsDateien.zeigen(l.get(0)));
        assertTrue(TeamsDateien.zeigen(l.get(2)));
        assertFalse("nur PDFs", TeamsDateien.zeigen(l.get(3)));
        g.ordnerInhalt("drive-1", "o1");
        assertTrue(aufrufe.get(aufrufe.size() - 1).contains("/drives/drive-1/items/o1/children"));
    }

    // ---------------------------------------------------------------- Baustelle: Chat-Knopf oben + „neu“ auf den Kacheln

    @Test
    public void baustelleMitTeamChatUndNeuMarkierung() throws Exception {
        Activity c = ctx();
        ich(c, "Florian Pischetsrieder");
        Holzliste h = ScreenshotTest.beispiel();
        h.teamId = "t1"; h.teamName = "EFH Huber – Dachstuhl"; h.teamKanal = "k1"; h.teamDrive = "d1"; h.teamOrdner = "o1";
        Storage.schreiben(c, h, true);
        Stempel.oeffnen(c, h.id, Stempel.AUFGABEN);
        Thread.sleep(5);
        Holzliste v = Storage.laden(c, h.id);
        Aufgabe a = new Aufgabe("Zimmererarbeiten", "Gerüst prüfen", "");
        a.von = "Max Muster"; a.am = System.currentTimeMillis();
        v.aufgaben.add(a);
        Storage.schreiben(c, v, false); // kam von Max über das Team
        Intent i = new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id);
        BaustelleActivity b = Robolectric.buildActivity(BaustelleActivity.class, i).setup().get();
        ShadowLooper.idleMainLooper();
        boolean chat = false, neu = false;
        for (View x : TeamsTest.alle(b.getWindow().getDecorView())) {
            if (x instanceof android.widget.TextView) {
                String t = ((android.widget.TextView) x).getText().toString();
                if (t.startsWith("💬  Team-Chat")) chat = true;
                if (t.contains("● 1 neu von MM")) neu = true;
            }
        }
        assertTrue("Team-Chat-Knopf oben", chat);
        assertTrue("Kachel Aufgaben zeigt die Änderung von Max", neu);
        png(b.getWindow().getDecorView(), "52_baustelle_chat_neu");
    }

    // ---------------------------------------------------------------- Hilfen

    interface Bedingung { boolean ok(); }

    static void warten(Bedingung b) throws InterruptedException {
        for (int i = 0; i < 100 && !b.ok(); i++) { Thread.sleep(30); ShadowLooper.idleMainLooper(); }
        ShadowLooper.idleMainLooper();
    }

    @SuppressWarnings("unchecked")
    static <T extends View> T finde(View v, Class<T> k) {
        if (k.isInstance(v)) return (T) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { T t = finde(g.getChildAt(i), k); if (t != null) return t; }
        }
        return null;
    }

    static void png(View v, String name) throws Exception {
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File d = new File("build/screenshots");
        d.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(d, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
