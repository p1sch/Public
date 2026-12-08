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
}
