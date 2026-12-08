package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class ObjektadresseTest {

    @Test
    public void adresseAusTeamname() {
        assertEquals("Ahornstr. 11 Eichenau", Objektadresse.aus("25-00661 - BV Ahornstr. 11 Eichenau Koder Gerhard"));
        assertEquals("Hauptstraße 5a Dachau", Objektadresse.aus("BV Hauptstraße 5a Dachau"));
        assertEquals("Am Mühlbach 3, 82256 Fürstenfeldbruck", Objektadresse.aus("25-00702 - BV Am Mühlbach 3, 82256 Fürstenfeldbruck Huber"));
        assertEquals("Bahnhofweg 2-4 Puchheim", Objektadresse.aus("Bauvorhaben: Bahnhofweg 2-4 Puchheim"));
        assertEquals("EFH Huber", Objektadresse.aus("BV EFH Huber"));
        assertEquals("", Objektadresse.aus("Werkstatt"));
        assertEquals("", Objektadresse.aus(null));
        // ohne „BV“ nur echte Straßen – keine Projektnamen mit Zahl
        for (String n : new String[]{"Dachstuhl 2", "Haus 3", "Halle 12 Umbau", "KW 49 Montage", "Dachsanierung Huber 2. BA", "Carport 3x5"})
            assertEquals(n, "", Objektadresse.aus(n));
        assertEquals("Hauptstraße 5 Dachau", Objektadresse.aus("Hauptstraße 5 Dachau"));
    }

    @Test
    public void knopfOeffnetGoogleMaps() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Holzliste h = new Holzliste();
        h.projekt = "Koder";
        h.teamId = "t1"; h.teamName = "25-00661 - BV Ahornstr. 11 Eichenau Koder Gerhard";
        Storage.speichern(c, h);
        assertEquals("Ahornstr. 11 Eichenau", Objektadresse.von(h));

        Activity bau = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup().get();
        ShadowLooper.idleMainLooper();
        View knopf = finde(bau.getWindow().getDecorView(), "📍");
        assertNotNull(knopf);
        ScreenshotTest.png(bau.getWindow().getDecorView(), "objektadresse_knopf");
        knopf.performClick();
        Intent maps = shadowOf(bau).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW, maps.getAction());
        assertEquals("https://www.google.com/maps/search/?api=1&query=Ahornstr.%2011%20Eichenau", maps.getData().toString());

        // Von Hand eingetragen geht vor; JSON hält sie
        h.adresse = "Lindenweg 7, 82223 Eichenau";
        assertEquals("Lindenweg 7, 82223 Eichenau", Objektadresse.von(Holzliste.fromJson(h.toJson())));

        // Ohne Adresse kein Knopf
        Holzliste o = new Holzliste();
        o.projekt = "Werkstatt";
        Storage.speichern(c, o);
        Activity b2 = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, o.id)).setup().get();
        assertNull(finde(b2.getWindow().getDecorView(), "📍"));
    }

    private static View finde(View v, String text) {
        if (v instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView) v).getText())) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View f = finde(((ViewGroup) v).getChildAt(i), text);
            if (f != null) return f;
        }
        return null;
    }
}
