package de.zimmerei.holzliste;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Absicherung der Befunde aus der Fehleranalyse für die Vorschau-Funktionen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class VorschauFixTest {

    private static Arbeitsanweisung.Ergebnis erg() {
        Arbeitsanweisung.Ergebnis e = new Arbeitsanweisung.Ergebnis();
        e.aufgaben.add(new Aufgabe("Arbeitsschritte", "Sparren stellen", ""));
        e.arbeitsschritte.add("Sparren stellen");
        e.arbeitsschritte.add("Baustelle sauber übergeben");
        return e;
    }

    @Test
    public void arbeitsschritteNichtVerloren() {
        Holzliste h = new Holzliste();
        Vorschlaege.sammeln(h, erg());
        assertEquals(2, h.vorschlagAufgaben.size());
        // dieselbe PDF nochmal: nichts doppelt
        Vorschlaege.sammeln(h, erg());
        assertEquals(2, h.vorschlagAufgaben.size());
    }

    @Test
    public void ohneUeberschriftVorDieErsteUeberschrift() {
        Holzliste h = new Holzliste();
        Position t = new Position(); t.typ = Position.TITEL; t.bezeichnung = "Dach";
        Position k = new Position(); k.bezeichnung = "KVH";
        h.positionen.add(t); h.positionen.add(k);
        Position s = new Position(); s.bezeichnung = "Schrauben";
        h.vorschlagMaterial.add(s);
        List<Object> g = new ArrayList<>(); g.add(s);
        Vorschlaege.uebernehmenMaterial(h, g);
        assertEquals("Schrauben", h.positionen.get(0).bezeichnung);
        assertEquals("Dach", h.positionen.get(1).bezeichnung);
    }

    @Test
    public void duplikatOhneVorschlaege() {
        Holzliste h = new Holzliste();
        h.projekt = "BV";
        h.vorschlagAufgaben.add(new Aufgabe("", "x", ""));
        Storage.speichern(RuntimeEnvironment.getApplication(), h);
        Holzliste k = Storage.duplizieren(RuntimeEnvironment.getApplication(), h);
        assertEquals(0, k.vorschlagAufgaben.size());
    }

    @Test
    public void geleerteVorschlaegeKommenNichtZurueck() throws Exception {
        Holzliste h = Holzliste.fromJson(new JSONObject("{\"id\":\"v1\",\"vorschlaege\":{\"aufgaben\":[{\"text\":\"x\"}]}}"));
        assertEquals(1, h.vorschlagAufgaben.size());
        h.vorschlagAufgaben.clear();
        assertTrue(!h.toJson().has("vorschlaege"));
    }

    @Test
    public void reaktionAlsEmoji() throws Exception {
        Chat.Nachricht n = new Chat.Nachricht();
        Chat.reaktionenLesen(new JSONObject("{\"reactions\":[{\"reactionType\":\"💯\",\"displayName\":\"Hundred points\","
                + "\"user\":{\"user\":{\"id\":\"u1\",\"displayName\":\"Leopold\"}}},{\"reactionType\":\"like\",\"displayName\":\"Like\"}]}"), n);
        assertEquals("💯", n.reaktionen.get(0)[0]);
        assertEquals("👍", n.reaktionen.get(1)[0]);
    }
}
