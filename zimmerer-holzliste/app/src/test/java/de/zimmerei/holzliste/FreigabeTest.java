package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Intent;
import android.view.View;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/** 🟠 Freigaben (Anfrage → Entscheidung → Benachrichtigung → Archiv) und 📎 Anhänge im Chat. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class FreigabeTest {

    /** Ein kleiner Teams-Kanal im Speicher: gesendete Nachrichten erscheinen beim nächsten Abruf. */
    final List<JSONObject> kanal = new ArrayList<>();
    final List<String> aufrufe = new ArrayList<>();
    final List<String> hochgeladen = new ArrayList<>();
    String absenderId = "max-9", absenderName = "Max Polier";
    int nr = 0;

    Graph.Transport fake = (m, url, h, body) -> {
        aufrufe.add(m + " " + url);
        String j;
        try {
            if (url.contains("/me?$select=id")) j = "{\"id\":\"" + absenderId + "\"}";
            else if (url.contains("/filesFolder")) j = "{\"id\":\"o1\",\"parentReference\":{\"driveId\":\"d1\"}}";
            else if ("PUT".equals(m) && url.contains("/drives/d1/")) {
                hochgeladen.add(url);
                String name = url.replaceAll(".*/([^/:]+):/content.*", "$1");
                j = "{\"id\":\"x" + (++nr) + "\",\"eTag\":\"\\\"{6F1E2D3C-AAAA-4BBB-8CCC-1234567890AB},1\\\"\",\"webUrl\":\"https://firma.sharepoint.com/" + name + "\",\"name\":\"" + name + "\"}";
            } else if ("POST".equals(m) && url.contains("/channels/k1/messages")) {
                JSONObject b = new JSONObject(new String(body, StandardCharsets.UTF_8));
                JSONObject n = new JSONObject();
                n.put("id", "m" + (++nr));
                n.put("messageType", "message");
                n.put("createdDateTime", GlockeTest.iso(System.currentTimeMillis() + nr * 1000L));
                n.put("from", new JSONObject().put("user", new JSONObject().put("id", absenderId).put("displayName", absenderName)));
                n.put("body", b.getJSONObject("body"));
                if (b.has("mentions")) n.put("mentions", b.getJSONArray("mentions"));
                if (b.has("attachments")) n.put("attachments", b.getJSONArray("attachments"));
                if (url.endsWith("/replies")) {
                    String auf = url.replaceAll(".*/messages/([^/]+)/replies$", "$1");
                    n.put("replyToId", auf);
                    for (JSONObject x : kanal) if (x.optString("id").equals(auf)) {
                        JSONArray r = x.optJSONArray("replies") == null ? new JSONArray() : x.optJSONArray("replies");
                        r.put(n);
                        x.put("replies", r);
                    }
                } else kanal.add(n);
                j = n.toString();
            } else if (url.contains("/channels/k1/messages")) {
                JSONArray a = new JSONArray();
                for (int i = kanal.size() - 1; i >= 0; i--) a.put(kanal.get(i));
                j = new JSONObject().put("value", a).toString();
            } else if (url.contains("/teams/t1/members")) j = "{\"value\":[{\"userId\":\"chef-1\",\"displayName\":\"Leo Chef\"},{\"userId\":\"max-9\",\"displayName\":\"Max Polier\"}]}";
            else j = "{\"value\":[]}";
        } catch (org.json.JSONException e) {
            throw new RuntimeException(e);
        }
        return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), null);
    };

    @After
    public void aufraeumen() {
        TeamSync.testGraph = null;
        ChatActivity.testGraph = null;
        FreigabeUi.testGraph = null;
        Glocke.testModus = false;
    }

    private Activity als(String id, String name) {
        Activity c = Robolectric.buildActivity(Activity.class).setup().get();
        c.getSharedPreferences("teams", 0).edit().putString("clientId", "x").putString("refresh", "r").putString("access", "a")
                .putLong("ablauf", System.currentTimeMillis() + 3_600_000).putString("name", name).putString("meineId", id)
                .putString("scopes", TeamsKonto.anfrageScopes(c)).commit();
        absenderId = id; absenderName = name;
        Graph g = new Graph(fake, () -> "a");
        TeamSync.testGraph = g; ChatActivity.testGraph = g; FreigabeUi.testGraph = g;
        Glocke.testModus = true;
        Shadows.shadowOf(c.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        return c;
    }

    @Test
    public void anfrageEntscheidungBenachrichtigungArchiv() throws Exception {
        // Max fragt den Chef
        Activity c = als("max-9", "Max Polier");
        Einstellungen.setze(c, Einstellungen.TELEFON, "0171 1234567");
        Freigabe f = Freigabe.anfragen(c, TeamSync.graph(c), "t1", "k1", "Firma › Mitarbeiter-Chat", "4 Platten OSB extra bestellen (ca. 180 €)",
                new Graph.Person("chef-1", "Leo Chef"));
        assertTrue(f.id.startsWith("F-"));
        JSONObject gesendet = kanal.get(0);
        String html = gesendet.getJSONObject("body").getString("content");
        assertTrue(html, html.contains("FREIGABE-ANFRAGE " + f.id));
        assertTrue(html, html.contains("<at id=\"0\">Leo Chef</at>"));
        assertEquals("chef-1", gesendet.getJSONArray("mentions").getJSONObject(0).getJSONObject("mentioned").getJSONObject("user").getString("id"));
        assertTrue("Protokoll in den Team-Dateien", hochgeladen.stream().anyMatch(u -> u.contains("Freigaben/" + f.id + ".json")));

        // Lesen: alles wieder da
        List<Freigabe> l = Freigabe.aus(TeamSync.graph(c).kanalBeitraege("t1", "k1", 50), "t1", "k1", "Firma");
        assertEquals(1, l.size());
        Freigabe g = l.get(0);
        assertEquals(f.id, g.id);
        assertEquals("4 Platten OSB extra bestellen (ca. 180 €)", g.text);
        assertEquals("chef-1", g.anId);
        assertEquals("Max Polier", g.vonName);
        assertEquals("0171 1234567", g.vonTelefon);
        assertEquals(Freigabe.OFFEN, g.status);

        // Der Chef: Glocke zeigt die Anfrage, auffällige Benachrichtigung (bleibt stehen)
        Activity chef = als("chef-1", "Leo Chef");
        Chat.einrichten(chef, "t1", "k1", "Firma");
        Einstellungen.prefs(chef).edit().putBoolean(Chat.FEST, true).apply();
        Glocke.Stand s = Glocke.abrufen(chef);
        Glocke.Eintrag e = null;
        for (Glocke.Eintrag x : s.eintraege) if (Glocke.FREIGABE.equals(x.art)) e = x;
        assertNotNull(e);
        assertEquals("🟠 Freigabe-Anfrage von Max Polier", e.titel);
        for (Glocke.Eintrag x : s.eintraege) assertNotEquals("keine doppelte Erwähnung", Glocke.ERWAEHNUNG, x.art);
        NotificationManager nm = chef.getSystemService(NotificationManager.class);
        Notification n = Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g));
        assertNotNull("Benachrichtigung an den Chef", n);
        assertEquals("wegwischbar, nicht aufdringlich", 0, n.flags & Notification.FLAG_ONGOING_EVENT);
        assertEquals(3, n.actions.length);
        assertEquals(FreigabeMeldung.KANAL_ANFRAGE, n.getChannelId());
        assertNull("alter Alarm-Kanal weg", nm.getNotificationChannel(FreigabeMeldung.KANAL_ALT));
        // weggewischt + weitere Abrufe innerhalb von 10 Minuten: kein neues Klingeln
        nm.cancel(FreigabeMeldung.nr(g));
        FreigabeMeldung.melden(chef, l);
        FreigabeMeldung.melden(chef, l);
        assertNull("nicht bei jedem Abruf neu", Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g)));
        // nach 10 Minuten noch offen: eine Erinnerung (Wecker gestellt)
        chef.getSharedPreferences("freigabe_meldung", 0).edit().putLong("a:" + g.id, System.currentTimeMillis() - FreigabeMeldung.ERINNERN_MS - 1000).apply();
        FreigabeMeldung.melden(chef, l);
        Notification erinnerung = Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g));
        assertNotNull("Erinnerung nach 10 Minuten", erinnerung);
        assertTrue(String.valueOf(erinnerung.extras.getCharSequence(Notification.EXTRA_TITLE)).contains("Noch offen"));
        // Wecker für die nächste Erinnerung steht (~10 Minuten) – unabhängig vom 15-Minuten-Takt von Android
        org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm w = Shadows.shadowOf(chef.getSystemService(android.app.AlarmManager.class)).peekNextScheduledAlarm();
        assertNotNull("Wecker gestellt", w);
        long bis = w.getTriggerAtMs() - System.currentTimeMillis();
        assertTrue("in etwa 10 Minuten: " + bis, bis > 9 * 60_000 && bis < 11 * 60_000);
        // Wecker klingelt: App sieht im Kanal nach, noch offen → Erinnerung
        nm.cancel(FreigabeMeldung.nr(g));
        chef.getSharedPreferences("freigabe_meldung", 0).edit().putLong("a:" + g.id, System.currentTimeMillis() - FreigabeMeldung.ERINNERN_MS - 1000).apply();
        FreigabeMeldung.pruefen(chef.getApplicationContext(), g.id);
        assertNotNull("Erinnerung durch den Wecker", Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g)));

        List<JSONObject> veraltet = TeamSync.graph(chef).kanalBeitraege("t1", "k1", 50); // Stand vor der Antwort
        // Chef entscheidet: angepasst
        Einstellungen.setze(chef, Einstellungen.TELEFON, "0170 999");
        Freigabe ausArchiv = Freigabe.ausArchiv(chef, f.id);
        Freigabe.entscheiden(chef, TeamSync.graph(chef), ausArchiv, Freigabe.ANGEPASST, "Ja, aber nur 2 Platten");
        assertTrue(aufrufe.stream().anyMatch(u -> u.startsWith("POST") && u.endsWith("/messages/" + f.nachricht + "/replies")));
        assertNull("Benachrichtigung beim Chef weg", Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g)));
        // Teams liefert noch ein paar Sekunden den alten Stand „offen“ – trotzdem kein neues Klingeln, Glocke zeigt sie nicht mehr offen
        chef.getSharedPreferences("freigabe_meldung", 0).edit().remove("a:" + g.id).apply();
        FreigabeMeldung.melden(chef, l);
        assertNull("kein Nachklingeln nach dem Beantworten", Shadows.shadowOf(nm).getNotification(FreigabeMeldung.nr(g)));
        Glocke.Stand s2 = new Glocke.Stand();
        Glocke.freigabenAus(chef, s2, Freigabe.aus(veraltet, "t1", "k1", "Firma"), "chef-1");
        assertEquals(Freigabe.ANGEPASST, s2.freigaben.get(0).status);
        for (Glocke.Eintrag x : s2.eintraege) assertFalse("keine offene Anfrage mehr in der Glocke", x.titel.startsWith("🟠 Freigabe-Anfrage"));

        // Max bekommt die Entscheidung
        Activity max = als("max-9", "Max Polier");
        List<Freigabe> danach = Freigabe.aus(TeamSync.graph(max).kanalBeitraege("t1", "k1", 50), "t1", "k1", "Firma");
        Freigabe d = danach.get(0);
        assertEquals(Freigabe.ANGEPASST, d.status);
        assertEquals("Leo Chef", d.entschiedenVon);
        assertEquals("Ja, aber nur 2 Platten", d.kommentar);
        FreigabeMeldung.melden(max, danach);
        Notification antwort = Shadows.shadowOf(max.getSystemService(NotificationManager.class)).getNotification(FreigabeMeldung.nr(d) + 1000);
        assertNotNull("Max wird benachrichtigt", antwort);
        assertTrue(String.valueOf(antwort.extras.getCharSequence(Notification.EXTRA_TITLE)).contains("Angepasst freigegeben"));

        // Archiv mit Verlauf
        Freigabe.merken(max, d);
        List<List<String>> v = new ArrayList<>();
        List<Freigabe> archiv = Freigabe.archiv(max, v);
        assertEquals(1, archiv.size());
        assertEquals(2, v.get(0).size());
        assertTrue(v.get(0).get(1), v.get(0).get(1).contains("Angepasst freigegeben von Leo Chef: Ja, aber nur 2 Platten"));

        // Archiv-Bildschirm
        FreigabenActivity a = Robolectric.buildActivity(FreigabenActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        ErstesUpdateTest.png(a.getWindow().getDecorView(), "53_freigaben_archiv");
    }

    @Test
    public void chatZeigtFreigabeKarteMitKnoepfenFuerDenChef() throws Exception {
        Activity c = als("max-9", "Max Polier");
        Freigabe.anfragen(c, TeamSync.graph(c), "t1", "k1", "Firma", "Kran für Donnerstag mieten?", new Graph.Person("chef-1", "Leo Chef"));
        Activity chef = als("chef-1", "Leo Chef");
        Chat.einrichten(chef, "t1", "k1", "Firma › Mitarbeiter-Chat");
        Einstellungen.prefs(chef).edit().putBoolean(Chat.FEST, true).apply();
        ChatActivity a = Robolectric.buildActivity(ChatActivity.class).setup().get();
        ErstesUpdateTest.warten(() -> {
            for (View x : TeamsTest.alle(a.getWindow().getDecorView()))
                if (x instanceof android.widget.TextView && ((android.widget.TextView) x).getText().toString().equals("✅  Ja")) return true;
            return false;
        });
        boolean ja = false, klammer = false;
        for (View x : TeamsTest.alle(a.getWindow().getDecorView())) {
            if (!(x instanceof android.widget.TextView)) continue;
            String t = ((android.widget.TextView) x).getText().toString();
            if (t.equals("✅  Ja")) ja = true;
            if (t.equals("📎")) klammer = true;
        }
        assertTrue("Chef sieht die Entscheidungs-Knöpfe in der Karte", ja);
        assertTrue("📎 links neben der Eingabe", klammer);
        ErstesUpdateTest.png(a.getWindow().getDecorView(), "54_chat_freigabe");
    }

    @Test
    public void anhaengeSendenUndLesen() throws Exception {
        Activity c = als("max-9", "Max Polier");
        Graph g = TeamSync.graph(c);
        Graph.Datei d = g.hochladen("d1", "o1", "Chat-Anhänge/2026-12-02_Foto.jpg", new byte[]{1, 2, 3}, "image/jpeg", null);
        assertEquals("6f1e2d3c-aaaa-4bbb-8ccc-1234567890ab", Graph.guid(d));
        g.nachrichtSenden("t1", "k1", null, "Gerüst steht", new ArrayList<>(), Arrays.asList(d));
        JSONObject m = kanal.get(0);
        assertTrue(m.getJSONObject("body").getString("content").contains("<attachment id=\"6f1e2d3c-aaaa-4bbb-8ccc-1234567890ab\"></attachment>"));
        JSONObject an = m.getJSONArray("attachments").getJSONObject(0);
        assertEquals("reference", an.getString("contentType"));
        assertEquals("2026-12-02_Foto.jpg", an.getString("name"));
        // Lesen: Text + Anhang als Bild
        List<Chat.Nachricht> l = Chat.aus(g.kanalBeitraege("t1", "k1", 50), "chef-1");
        assertEquals("Gerüst steht", l.get(0).text);
        assertEquals(1, l.get(0).anhaenge.size());
        assertEquals("bild", l.get(0).anhaenge.get(0)[2]);
        assertTrue(l.get(0).anhaenge.get(0)[1].startsWith("https://firma.sharepoint.com/"));
        // nur ein Anhang ohne Text wird auch gezeigt
        g.nachrichtSenden("t1", "k1", null, "", new ArrayList<>(), Arrays.asList(d));
        assertEquals(2, Chat.aus(g.kanalBeitraege("t1", "k1", 50), "chef-1").size());
    }

    @Test
    public void startseiteChatGrossUndGruen() throws Exception {
        Activity c = als("max-9", "Max Polier");
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        boolean chat = false, neu = false;
        for (View x : TeamsTest.alle(m.getWindow().getDecorView())) {
            if (!(x instanceof android.widget.TextView)) continue;
            String t = ((android.widget.TextView) x).getText().toString();
            if (t.startsWith("💬  Chat") && x instanceof android.widget.Button) chat = true;
            if (t.equals("＋ Baustelle")) neu = true;
        }
        assertTrue("unten groß: 💬 Chat", chat);
        assertTrue("oben klein: ＋ Baustelle", neu);
        ErstesUpdateTest.png(m.getWindow().getDecorView(), "55_start_chat_unten");
    }
}
