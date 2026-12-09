package de.zimmerei.holzliste;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** 💬 Firmen-Chat läuft fest im Team „Mitarbeiter“ › General – keine Auswahl mehr. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ChatFestTest {

    private static Graph graph(String teams) {
        return new Graph((m, url, h, body) -> {
            String j;
            if (url.contains("/me/joinedTeams")) j = teams;
            else if (url.contains("/teams/ma/channels?")) j = "{\"value\":[{\"id\":\"k-plauder\",\"displayName\":\"Plauderecke\"},"
                    + "{\"id\":\"k-general\",\"displayName\":\"General\"}]}";
            else j = "{}";
            return new Graph.Antwort(200, j.getBytes(StandardCharsets.UTF_8), new HashMap<>());
        }, () -> "zugang");
    }

    @Test
    public void festAufMitarbeiterGeneral() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        // früher von Hand gewählter Kanal wird ersetzt
        Chat.einrichten(c, "firma", "alt", "Firma › Mitarbeiter-Chat");
        assertFalse(Chat.festEingerichtet(c));
        Graph g = graph("{\"value\":[{\"id\":\"firma\",\"displayName\":\"Firma\"},{\"id\":\"ma\",\"displayName\":\"Mitarbeiter\"}]}");
        assertTrue(Chat.festEinrichten(c, g));
        assertTrue(Chat.festEingerichtet(c));
        assertEquals("ma", Chat.teamId(c));
        assertEquals("k-general", Chat.kanalId(c));
        assertEquals("Mitarbeiter › General", Chat.name(c));
    }

    @Test
    public void ohneTeamMitarbeiterKeinChat() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Graph g = graph("{\"value\":[{\"id\":\"firma\",\"displayName\":\"Firma\"}]}");
        assertFalse(Chat.festEinrichten(c, g));
        assertFalse(Chat.festEingerichtet(c));
    }
}
