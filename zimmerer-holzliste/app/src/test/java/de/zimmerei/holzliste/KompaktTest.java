package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Baustellen-Seite: nur genutzte Bereiche groß, leere klein unter „Weitere Bereiche“. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class KompaktTest {

    private Activity oeffnen(Context c, Holzliste h) {
        Activity a = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup().get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    @Test
    public void nurGenutztesGross() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        // frische Baustelle: nichts groß, alles klein zum Loslegen
        Holzliste neu = new Holzliste();
        neu.projekt = "BV Neubau Maier";
        Storage.speichern(c, neu);
        Activity a = oeffnen(c, neu);
        View w = a.getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "LOSLEGEN"));
        assertNull(GlockeTest.textMit(w, "noch leer"));
        assertNotNull(GlockeTest.textMit(w, "Material"));
        assertNotNull(GlockeTest.textMit(w, "📝  Notiz – antippen zum Schreiben")); // leere Notiz: schmales Feld oben
        assertNull(GlockeTest.textMit(w, "📝\nNotiz"));
        ScreenshotTest.png(w, "50_baustelle_kompakt_neu");
        GlockeTest.textMit(w, "✅\nAufgaben").performClick(); // Chip öffnet den Bereich
        assertNotNull(org.robolectric.Shadows.shadowOf(a).getNextStartedActivity());

        // genutzt: Aufgaben + Notiz groß, Rest klein
        Holzliste h = new Holzliste();
        h.projekt = "BV Huber";
        h.aufgaben.add(new Aufgabe("", "Sparren stellen", ""));
        h.aufgaben.add(new Aufgabe("", "Lattung", ""));
        h.notiz = "Schlüssel beim Nachbarn";
        Storage.speichern(c, h);
        w = oeffnen(c, h).getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "0 von 2 erledigt"));
        assertNotNull(GlockeTest.textMit(w, "WEITERE BEREICHE"));
        assertNotNull(GlockeTest.textMit(w, "🔧\nWerkzeug"));
        assertNull(GlockeTest.textMit(w, "✅\nAufgaben"));
        View abn = GlockeTest.textMit(w, "✅\nAbnahme"); // 7. Knopf allein in der letzten Reihe – muss sichtbar sein
        assertNotNull(abn);
        org.junit.Assert.assertTrue(abn.getHeight() > 100);
        ScreenshotTest.png(w, "51_baustelle_kompakt_genutzt");

        // ausgeschaltet: alles groß wie bisher
        Einstellungen.setze(c, Einstellungen.KOMPAKT, false);
        w = oeffnen(c, neu).getWindow().getDecorView();
        assertNull(GlockeTest.textMit(w, "WEITERE BEREICHE"));
        assertNotNull(GlockeTest.textMit(w, "noch leer"));
    }

    @Test
    public void erledigteAufgabenWiederKlein() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Holzliste h = new Holzliste();
        h.projekt = "BV Carport Maier";
        Aufgabe a1 = new Aufgabe("", "Pfosten setzen", ""), a2 = new Aufgabe("", "Dach decken", "");
        h.aufgaben.add(a1); h.aufgaben.add(a2);
        a1.erledigt = true;
        Storage.speichern(c, h);
        View w = oeffnen(c, h).getWindow().getDecorView();
        assertNotNull("offene Aufgaben: groß", GlockeTest.textMit(w, "1 von 2 erledigt"));

        a2.erledigt = true;
        Storage.speichern(c, h);
        w = oeffnen(c, h).getWindow().getDecorView();
        assertNull("alles erledigt: keine große Kachel", GlockeTest.textMit(w, "erledigt (2)"));
        assertNotNull("klein unten mit Haken", GlockeTest.textMit(w, "☑️\nAufgaben\nalle erledigt"));
        ScreenshotTest.png(w, "52_aufgaben_alle_erledigt");
    }
}
