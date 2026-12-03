package de.zimmerei.holzliste;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** „☀️ Heute“ in den Aufgaben ist persönlich: wird nicht ins Team geteilt, jedes Handy hat seine eigene Auswahl. */
@RunWith(RobolectricTestRunner.class)
public class MeinTagTest {

    @Test
    public void heuteBleibtAufDemEigenenHandy() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        h.aufgaben.add(new Aufgabe("Zimmerer", "Sparren kürzen", ""));
        h.aufgaben.add(new Aufgabe("Zimmerer", "Pfetten setzen", ""));
        h.aufgaben.add(new Aufgabe("Dach", "Lattung", ""));
        Storage.speichern(c, h);

        // Ich wähle zwei Aufgaben für heute
        Holzliste ich = Storage.laden(c, h.id);
        ich.aufgaben.get(0).heute = true;
        ich.aufgaben.get(2).heute = true;
        Storage.speichern(c, ich);

        // Was ins Team geht, kennt kein „heute“
        JSONObject json = ich.toJson();
        String text = json.toString();
        assertFalse(text, text.contains("\"heute\""));
        assertTrue(json.getJSONArray("aufgaben").getJSONObject(0).has("id"));

        // Bei mir bleibt es
        Holzliste wieder = Storage.laden(c, h.id);
        assertTrue(wieder.aufgaben.get(0).heute);
        assertFalse(wieder.aufgaben.get(1).heute);
        assertTrue(wieder.aufgaben.get(2).heute);
        assertEquals(2, AufgabenAnsicht.anzahlHeute(wieder, false));

        // Ein Kollege hat inzwischen etwas geändert (sein Stand kommt aus dem Team) – meine Auswahl bleibt
        Holzliste kollege = Holzliste.fromJson(json);
        kollege.aufgaben.get(1).heute = true; // seine Auswahl
        kollege.aufgaben.get(1).text = "Pfetten setzen + verschrauben";
        Storage.schreiben(c, Holzliste.fromJson(kollege.toJson()), false);
        Holzliste danach = Storage.laden(c, h.id);
        assertEquals("Pfetten setzen + verschrauben", danach.aufgaben.get(1).text);
        assertFalse("seine Auswahl taucht bei mir nicht auf", danach.aufgaben.get(1).heute);
        assertTrue(danach.aufgaben.get(0).heute);
        assertTrue(danach.aufgaben.get(2).heute);

        // Auf einem anderen Handy (ohne eigene Auswahl) ist nichts für heute gewählt
        c.getSharedPreferences("mein_tag", 0).edit().putString(h.id, "").commit();
        assertEquals(0, AufgabenAnsicht.anzahlHeute(Storage.laden(c, h.id), false));
    }

    @Test
    public void alteAufgabenOhneKennungBekommenAufAllenHandysDieselbe() throws Exception {
        JSONObject alt = new JSONObject().put("abschnitt", "Dach").put("text", "Lattung").put("info", "").put("heute", true);
        Aufgabe a = Aufgabe.fromJson(alt), b = Aufgabe.fromJson(alt);
        assertEquals(a.id, b.id);
        assertTrue("alter Stand bleibt beim Umstieg", a.heute);
        assertNotEquals(a.id, new Aufgabe("Dach", "Lattung", "").id);
    }
}
