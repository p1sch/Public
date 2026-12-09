package de.zimmerei.holzliste;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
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

/** 💬 Firmen-Chat über einen Teams-Kanal: lesen, senden mit @Erwähnung, Erwähnungen in Glocke und Widget. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class ChatTest {

    static final long JETZT = System.currentTimeMillis(), MIN = 60_000L;
    final List<String> aufrufe = new ArrayList<>();
    final List<String> gesendet = new ArrayList<>();

    static String nachricht(String id, String antwortAuf, String vonId, String von, long zeit, String html, String erwaehntId, String erwaehntName) {
        return "{\"id\":\"" + id + "\",\"messageType\":\"message\",\"replyToId\":" + (antwortAuf == null ? "null" : "\"" + antwortAuf + "\"")
                + ",\"createdDateTime\":\"" + GlockeTest.iso(zeit) + "\",\"from\":{\"user\":{\"id\":\"" + vonId + "\",\"displayName\":\"" + von + "\"}},"
                + "\"body\":{\"contentType\":\"html\",\"content\":\"" + html.replace("\"", "\\\"") + "\"},\"webUrl\":\"https://teams/" + id + "\","
                + "\"mentions\":[" + (erwaehntId == null ? "" : "{\"id\":0,\"mentionText\":\"" + erwaehntName + "\",\"mentioned\":{\"user\":{\"id\":\""
                + erwaehntId + "\",\"displayName\":\"" + erwaehntName + "\"}}}") + "]}";
    }

    final String verlauf = "{\"value\":["
            + nachricht("m1", null, "max-9", "Max Polier", JETZT - 50 * MIN, "<p>Moin zusammen, wer hat den Schlüssel vom Hänger?</p>", null, null)
            + "," + nachricht("m3", null, "eva-7", "Eva Büro", JETZT - 20 * MIN,
            "<p><at id=\"0\">Florian</at> kannst du morgen die OSB-Lieferung annehmen?</p>", "ich-123", "Florian")
            + ",{\"id\":\"sys\",\"messageType\":\"systemEventMessage\",\"createdDateTime\":\"" + GlockeTest.iso(JETZT - 40 * MIN) + "\",\"body\":{\"content\":\"\"}}"
            + "],\"replies\":[]}";

    // kanalBeitraege holt Antworten per $expand=replies – die Antwort von mir hängt an m1
    String verlaufMitAntworten() {
        try {
            JSONObject o = new JSONObject(verlauf);
            JSONObject m1 = o.getJSONArray("value").getJSONObject(0);
            m1.put("replies", new JSONArray().put(new JSONObject(nachricht("m2", "m1", "ich-123", "Florian", JETZT - 45 * MIN, "<p>Hängt bei mir im Bus</p>", null, null))));
            if (reaktionen != null) {
                JSONObject m3 = o.getJSONArray("value").getJSONObject(1);
                m3.put("reactions", new JSONArray(reaktionen));
                m1.getJSONArray("replies").getJSONObject(0).put("reactions", new JSONArray("[" + reaktion("like", "leo-1", null) + "]"));
            }
            return o.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** Reaktionen auf m3 (JSON-Array) – null = keine. */
    String reaktionen;

    static String reaktion(String typ, String userId, String name) {
        return "{\"reactionType\":\"" + typ + "\",\"createdDateTime\":\"" + GlockeTest.iso(JETZT - 5 * MIN) + "\",\"user\":{\"user\":{\"id\":\""
                + userId + "\",\"displayName\":" + (name == null ? "null" : "\"" + name + "\"") + "}}}";
    }

    Graph.Transport fake = (m, url, h, body) -> {
        aufrufe.add(m + " " + url);
        String j;
        if ("POST".equals(m)) { gesendet.add(url + "\n" + new String(body, StandardCharsets.UTF_8)); j = "{\"id\":\"neu\"}"; }
        else if (url.contains("/me?$select=id")) j = "{\"id\":\"ich-123\"}";
        else if (url.contains("/teams/firma/channels/chat-kanal/messages")) j = verlaufMitAntworten();
        else if (url.contains("/teams/firma/members")) j = "{\"value\":[{\"userId\":\"leo-1\",\"displayName\":\"Leopold Göring\"},"
                + "{\"userId\":\"chef-2\",\"displayName\":\"Chef\"},{\"userId\":\"max-9\",\"displayName\":\"Max Polier\"}]}";
        else if (url.contains("/me/joinedTeams")) j = "{\"value\":[{\"id\":\"firma\",\"displayName\":\"Firma\"}]}";
        else if (url.contains("/teams/firma/channels?")) j = "{\"value\":[{\"id\":\"chat-kanal\",\"displayName\":\"Mitarbeiter-Chat\"}]}";
        else if (url.contains("/me/chats?") || url.contains("/messages") || url.contains("calendarView")) j = "{\"value\":[]}";
        else return new Graph.Antwort(404, "{}".getBytes(StandardCharsets.UTF_8), null);
        return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
    };

    @After
    public void aufraeumen() {
        TeamSync.testGraph = null;
        ChatActivity.testGraph = null;
        Glocke.testModus = false;
    }

    private Activity vorbereiten() {
        Activity c = Robolectric.buildActivity(Activity.class).setup().get();
        c.getSharedPreferences("teams", 0).edit().putString("clientId", "x").putString("refresh", "r")
                .putString("access", "a").putLong("ablauf", JETZT + 3_600_000)
                .putString("scopes", TeamsKonto.anfrageScopes(c)).commit();
        Graph g = new Graph(fake, () -> "a");
        TeamSync.testGraph = g;
        ChatActivity.testGraph = g;
        Glocke.testModus = true;
        Chat.einrichten(c, "firma", "chat-kanal", "Firma › Mitarbeiter-Chat");
        Einstellungen.prefs(c).edit().putBoolean(Chat.FEST, true).apply();
        return c;
    }

    private List<JSONObject> roh(Graph g) throws Exception { return g.kanalBeitraege("firma", "chat-kanal", 50); }

    @Test
    public void verlaufWirdWieWhatsAppGelesen() throws Exception {
        vorbereiten();
        List<Chat.Nachricht> l = Chat.aus(roh(TeamSync.testGraph), "ich-123");
        assertEquals("Systemmeldung fällt weg", 3, l.size());
        assertEquals("m1", l.get(0).id);
        assertEquals("Moin zusammen, wer hat den Schlüssel vom Hänger?", l.get(0).text);
        assertEquals("m2", l.get(1).id);
        assertTrue("eigene Nachricht", l.get(1).meine);
        assertEquals("Max Polier: Moin zusammen, wer hat den Schlüssel vom Hänger?", l.get(1).zitat);
        assertEquals("@Florian kannst du morgen die OSB-Lieferung annehmen?", l.get(2).text);
        assertTrue(l.get(2).erwaehntMich);
        List<Graph.Person> p = Chat.personen(roh(TeamSync.testGraph), "ich-123");
        assertEquals(2, p.size());
        assertEquals("Eva Büro", p.get(0).name);
        assertEquals("Max Polier", p.get(1).name);
    }

    @Test
    public void sendenMitEchterTeamsErwaehnung() throws Exception {
        vorbereiten();
        Graph.Person max = new Graph.Person("max-9", "Max Polier");
        TeamSync.testGraph.nachrichtSenden("firma", "chat-kanal", null, "@Max Polier bring bitte 2 Kisten <Schrauben> mit", Arrays.asList(max));
        TeamSync.testGraph.nachrichtSenden("firma", "chat-kanal", "m1", "Danke!", new ArrayList<>());
        assertEquals(2, gesendet.size());
        assertTrue(gesendet.get(0).startsWith("https://graph.microsoft.com/v1.0/teams/firma/channels/chat-kanal/messages\n"));
        JSONObject b = new JSONObject(gesendet.get(0).split("\n", 2)[1]);
        assertEquals("<p><at id=\"0\">Max Polier</at> bring bitte 2 Kisten &lt;Schrauben&gt; mit</p>", b.getJSONObject("body").getString("content"));
        JSONObject men = b.getJSONArray("mentions").getJSONObject(0);
        assertEquals(0, men.getInt("id"));
        assertEquals("Max Polier", men.getString("mentionText"));
        assertEquals("max-9", men.getJSONObject("mentioned").getJSONObject("user").getString("id"));
        assertTrue("Antwort geht an /replies", gesendet.get(1).startsWith("https://graph.microsoft.com/v1.0/teams/firma/channels/chat-kanal/messages/m1/replies\n"));
        assertFalse(new JSONObject(gesendet.get(1).split("\n", 2)[1]).has("mentions"));
    }

    @Test
    public void erwaehnungImChatLandetInGlockeUndWidget() {
        Activity c = vorbereiten();
        Einstellungen.setze(c, Einstellungen.GLOCKE_ALLE_TEAMS, true);
        Glocke.Stand s = Glocke.abrufen(c);
        assertTrue(s.hinweise.toString(), s.hinweise.isEmpty());
        Glocke.Eintrag chat = null;
        int n = 0;
        for (Glocke.Eintrag e : s.eintraege) if (Glocke.ERWAEHNUNG.equals(e.art)) { n++; chat = e; }
        assertEquals("Kanal nur einmal durchsucht, obwohl auch in „alle Teams“", 1, n);
        assertEquals("💬 Eva Büro hat dich erwähnt · 💬 Firma › Mitarbeiter-Chat", chat.titel);
        assertEquals(Chat.LINK, chat.link);
        assertEquals("ungelesen: Max und Eva", 2, Chat.ungelesen(c));
        // Widget zeigt die Erwähnung
        boolean imWidget = false;
        for (WidgetService.Zeile z : WidgetService.zeilen(c)) if (z.eintrag != null && z.eintrag.titel.contains("Eva Büro")) imWidget = true;
        assertTrue(imWidget);
    }

    @Test
    public void chatBildschirm() throws Exception {
        Activity c = vorbereiten();
        Chat.gelesen(c, JETZT - 60 * MIN);
        ActivityController<ChatActivity> ac = Robolectric.buildActivity(ChatActivity.class).setup();
        ChatActivity a = ac.get();
        for (int i = 0; i < 50 && a.findViewById(android.R.id.content) != null; i++) {
            Thread.sleep(40);
            ShadowLooper.idleMainLooper();
            if (Chat.gelesenBis(c) > JETZT - 30 * MIN) break;
        }
        assertTrue("beim Öffnen als gelesen markiert", Chat.gelesenBis(c) >= JETZT - 20 * MIN - 1000);
        // @-Vorschlag
        EditText ein = finde(a.getWindow().getDecorView(), EditText.class);
        ein.setText("Mach ich, @Ma");
        ein.setSelection(ein.getText().length());
        a.vorschlaegeZeigen();
        ShadowLooper.idleMainLooper();
        bild(a, "43_chat");
        ac.pause();
    }

    @Test
    public void reaktionenAusTeamsUnterDerBlase() throws Exception {
        reaktionen = "[" + reaktion("like", "leo-1", null) + "," + reaktion("like", "max-9", null) + "," + reaktion("heart", "chef-2", null) + "]";
        Activity c = vorbereiten();
        List<Chat.Nachricht> l = Chat.aus(roh(TeamSync.testGraph), "ich-123");
        Chat.Nachricht m3 = l.get(l.size() - 1);
        assertEquals(3, m3.reaktionen.size());
        java.util.Map<String, String> namen = Chat.namenAus(roh(TeamSync.testGraph));
        namen.put("leo-1", "Leopold Göring");
        namen.put("chef-2", "Chef");
        assertEquals("👍 Leopold Göring, Max Polier  ·  ❤️ Chef", Chat.reaktionsZeile(Chat.reaktionsGruppen(m3, namen, "ich-123")));
        // eigene Reaktion = „Du“ (zuerst), ab 3 Namen gekürzt, unbekannt = „Jemand“, neue Teams-Emojis direkt
        m3.reaktionen.add(new String[]{"👍", "ich-123", ""});
        m3.reaktionen.add(new String[]{Chat.emoji("🔥"), "fremd-0", ""});
        assertEquals("👍 Du +2  ·  ❤️ Chef  ·  🔥 Jemand", Chat.reaktionsZeile(Chat.reaktionsGruppen(m3, namen, "ich-123")));
        assertEquals("😆", Chat.emoji("laugh"));
        // Signatur erkennt neue Reaktionen (gleiche Nachrichten, gleiche IDs)
        List<Chat.Nachricht> ohne = Chat.aus(roh(TeamSync.testGraph), "ich-123");
        String vorher = Chat.signatur(ohne);
        reaktionen = "[" + reaktion("like", "leo-1", null) + "]";
        assertNotEquals(vorher, Chat.signatur(Chat.aus(roh(TeamSync.testGraph), "ich-123")));

        // Bildschirm: Namen der Team-Mitglieder kommen aus /members
        reaktionen = "[" + reaktion("like", "leo-1", null) + "," + reaktion("like", "max-9", null) + "," + reaktion("heart", "chef-2", null) + "]";
        ActivityController<ChatActivity> ac = Robolectric.buildActivity(ChatActivity.class).setup();
        ChatActivity a = ac.get();
        android.widget.TextView zeile = null;
        for (int i = 0; i < 60 && zeile == null; i++) {
            Thread.sleep(40);
            ShadowLooper.idleMainLooper();
            zeile = textMit(a.getWindow().getDecorView(), "❤️ Chef");
        }
        assertNotNull("Reaktionszeile unter der Blase", zeile);
        assertEquals("👍 Leopold Göring, Max Polier  ·  ❤️ Chef", zeile.getText().toString());
        assertNotNull("Antwort mit Reaktion", textMit(a.getWindow().getDecorView(), "👍 Leopold Göring"));
        bild(a, "44_chat_reaktionen");
        zeile.performClick();
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog d = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull(d);
        String inhalt = ((android.widget.TextView) d.findViewById(android.R.id.message)).getText().toString();
        assertTrue(inhalt, inhalt.contains("👍  Leopold Göring, Max Polier") && inhalt.contains("❤️  Chef"));
        d.dismiss();

        // neue Reaktion beim nächsten Abruf → Blase aktualisiert
        reaktionen = "[" + reaktion("like", "leo-1", null) + "]";
        a.abrufen();
        android.widget.TextView neu = null;
        for (int i = 0; i < 60; i++) {
            Thread.sleep(40);
            ShadowLooper.idleMainLooper();
            if (textMit(a.getWindow().getDecorView(), "❤️ Chef") == null) { neu = textMit(a.getWindow().getDecorView(), "👍 Leopold Göring"); break; }
        }
        assertNotNull("Reaktionen nach Abruf aktualisiert", neu);
        ac.pause();
    }

    @Test
    public void blaseAlsAufgabeUebernehmen() throws Exception {
        Activity c = vorbereiten();
        Holzliste bv = new Holzliste();
        bv.projekt = "BV Huber";
        Storage.speichern(c, bv);
        Holzliste firma = new Holzliste();
        firma.projekt = "Werkstatt";
        firma.teamId = "firma"; firma.teamName = "Firma";
        Storage.speichern(c, firma);
        Storage.speichern(c, Storage.laden(c, bv.id)); // BV Huber zuletzt geändert – trotzdem passt „Werkstatt“ zum Team
        ActivityController<ChatActivity> ac = Robolectric.buildActivity(ChatActivity.class).setup();
        ChatActivity a = ac.get();
        android.widget.ListView lv = null;
        for (int i = 0; i < 60; i++) {
            Thread.sleep(40);
            ShadowLooper.idleMainLooper();
            lv = finde(a.getWindow().getDecorView(), android.widget.ListView.class);
            if (lv != null && lv.getAdapter() != null && lv.getAdapter().getCount() >= 3) break;
        }
        int pos = -1;
        for (int i = 0; i < lv.getAdapter().getCount(); i++) {
            Object o = lv.getAdapter().getItem(i);
            if (o instanceof Chat.Nachricht && ((Chat.Nachricht) o).text.contains("OSB-Lieferung")) pos = i;
        }
        assertTrue(pos >= 0);
        lv.getOnItemLongClickListener().onItemLongClick(lv, null, pos, 0);
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog menue = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertEquals("Antworten/Kopieren bleiben", 3, menue.getListView().getAdapter().getCount());
        assertEquals("📋  Als Aufgabe übernehmen", menue.getListView().getAdapter().getItem(2).toString());
        menue.getListView().performItemClick(null, 2, 2);
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog d = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        android.widget.Spinner sp = finde(d.getWindow().getDecorView(), android.widget.Spinner.class);
        assertTrue(sp.getSelectedItem().toString(), sp.getSelectedItem().toString().startsWith("Werkstatt"));
        assertNull("keine Glocke → kein Abhaken", textMit(d.getWindow().getDecorView(), "Meldung danach"));
        EditText text = finde(d.getWindow().getDecorView(), EditText.class);
        assertEquals("@Florian kannst du morgen die OSB-Lieferung annehmen?", text.getText().toString());
        text.setText("OSB-Lieferung morgen annehmen");
        ScreenshotTest.png(d.getWindow().getDecorView(), "48_chat_als_aufgabe");
        d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        Aufgabe auf = Storage.laden(c, firma.id).aufgaben.get(0);
        assertEquals("OSB-Lieferung morgen annehmen", auf.text);
        assertTrue(auf.info, auf.info.startsWith("von Eva Büro · "));
        assertTrue(auf.quelle, auf.quelle.startsWith("https://teams.microsoft.com/l/message/chat-kanal/m3?groupId=firma"));
        assertTrue(Storage.laden(c, bv.id).aufgaben.isEmpty());
        ac.pause();
    }

    static android.widget.TextView textMit(View v, String teil) {
        if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().contains(teil)) return (android.widget.TextView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { android.widget.TextView t = textMit(g.getChildAt(i), teil); if (t != null) return t; }
        }
        return null;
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

    static void bild(Activity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File d = new File("build/screenshots");
        d.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(d, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
