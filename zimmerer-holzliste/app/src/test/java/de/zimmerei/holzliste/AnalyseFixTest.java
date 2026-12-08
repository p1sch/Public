package de.zimmerei.holzliste;

import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Absicherung der Befunde aus der Fehleranalyse (Datenverlust, Konflikt-Meldungen). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AnalyseFixTest {

    /** Aufgabe aus dem Team-Chat, während die Baustellen-Seite offen ist: darf beim nächsten Speichern nicht verschwinden. */
    @Test
    public void aufgabeAusChatBleibt() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Holzliste h = new Holzliste();
        h.projekt = "BV Test";
        Storage.speichern(c, h);
        ActivityController<BaustelleActivity> ac = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup();
        ac.pause();
        Thread.sleep(5);
        Holzliste d = Storage.laden(c, h.id);           // so legt NachrichtAufgabe die Aufgabe an
        d.aufgaben.add(new Aufgabe("", "Rückruf Chef", ""));
        Storage.speichern(c, d);
        ac.resume();
        ShadowLooper.idleMainLooper();
        // Notiz speichern über die Seite (nutzt deren Liste)
        java.lang.reflect.Field f = BaustelleActivity.class.getDeclaredField("liste");
        f.setAccessible(true);
        Holzliste seite = (Holzliste) f.get(ac.get());
        seite.notiz = "neu";
        java.lang.reflect.Method m = BaustelleActivity.class.getDeclaredMethod("speichern");
        m.setAccessible(true);
        m.invoke(ac.get());
        Holzliste end = Storage.laden(c, h.id);
        assertEquals(1, end.aufgaben.size());
        assertEquals("neu", end.notiz);
    }

    /** „⚠ zwei Stände“ lässt sich nicht dauerhaft wegwischen. */
    @Test
    public void konfliktBleibtSichtbar() {
        Context c = RuntimeEnvironment.getApplication();
        Glocke.Eintrag e = new Glocke.Eintrag();
        e.art = Glocke.AENDERUNG; e.baustelle = "x"; e.zeit = 1000;
        e.titel = "⚠ BV Test: zwei Stände";
        Glocke.setzeStatus(c, Glocke.schluessel(e), Glocke.ERLEDIGT);
        e.zeit = 999999;
        assertEquals("", Glocke.status(c, e));
    }

    /** Felder einer neueren Version (oder Web-App) überleben Laden und Speichern mit dieser Version. */
    @Test
    public void unbekannteFelderBleiben() throws Exception {
        JSONObject o = new JSONObject("{\"id\":\"a1\",\"projekt\":\"BV\",\"vorschlaege\":{\"material\":[{\"bez\":\"Latte\"}]},"
                + "\"zukunft\":42,\"aufgaben\":[{\"id\":\"t1\",\"text\":\"Sparren\",\"neuesFeld\":\"x\"}],"
                + "\"positionen\":[{\"typ\":\"holz\",\"bez\":\"KVH\",\"farbe\":\"rot\"}]}");
        Holzliste h = Holzliste.fromJson(o);
        h.notiz = "geändert";
        JSONObject r = h.toJson();
        assertEquals("Latte", r.getJSONObject("vorschlaege").getJSONArray("material").getJSONObject(0).getString("bez"));
        assertEquals(42, r.getInt("zukunft"));
        assertEquals("x", r.getJSONArray("aufgaben").getJSONObject(0).getString("neuesFeld"));
        assertEquals("rot", r.getJSONArray("positionen").getJSONObject(0).getString("farbe"));
        assertEquals("geändert", r.getString("notiz"));
        // bekannte, bewusst geleerte Felder kommen nicht zurück
        Holzliste h2 = Holzliste.fromJson(new JSONObject("{\"id\":\"a2\",\"adresse\":\"Ahornstr. 11\"}"));
        h2.adresse = "";
        assertTrue(!h2.toJson().has("adresse"));
    }
}
