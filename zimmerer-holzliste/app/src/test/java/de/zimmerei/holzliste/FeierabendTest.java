package de.zimmerei.holzliste;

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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Stunden nach Feierabend eintragen statt Stoppuhr; Stunden-Kachel bleibt unten. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class FeierabendTest {

    @Test
    public void stundenEintragenStattKommen() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        ZeitActivity a = Robolectric.buildActivity(ZeitActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View w = a.getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "✍  Stunden eintragen"));
        assertNull(GlockeTest.textMit(w, "▶  Kommen"));
        ScreenshotTest.png(w, "60_stunden_feierabend");

        // mit Stoppuhr wie bisher
        Einstellungen.setze(c, Einstellungen.STOPPUHR, true);
        a = Robolectric.buildActivity(ZeitActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        assertNotNull(GlockeTest.textMit(a.getWindow().getDecorView(), "▶  Kommen"));
    }

    @Test
    public void kachelOeffnetEintragenUndBleibtUnten() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Holzliste h = new Holzliste();
        h.projekt = "BV Huber";
        h.aufgaben.add(new Aufgabe("", "Sparren", ""));
        Storage.speichern(c, h);
        Zeiteintrag z = new Zeiteintrag();
        z.start = System.currentTimeMillis() - 8 * 3600_000L;
        z.ende = System.currentTimeMillis() - 3600_000L;
        z.baustelleId = h.id; z.baustelle = h.titel();
        List<Zeiteintrag> l = new ArrayList<>();
        l.add(z);
        Zeiten.speichern(c, l);
        BaustelleActivity b = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup().get();
        ShadowLooper.idleMainLooper();
        View w = b.getWindow().getDecorView();
        View chip = GlockeTest.textMit(w, "⏱\nStunden");
        assertNotNull(chip); // trotz Eintrag klein unter „Weitere Bereiche“
        chip.performClick();
        Intent i = org.robolectric.Shadows.shadowOf(b).getNextStartedActivity();
        assertTrue(i.getBooleanExtra(ZeitActivity.EXTRA_EINTRAGEN, false));

        ZeitActivity za = Robolectric.buildActivity(ZeitActivity.class, i).setup().get();
        ShadowLooper.idleMainLooper();
        assertTrue(ShadowDialog.getLatestDialog() != null && ShadowDialog.getLatestDialog().isShowing());
        ScreenshotTest.png(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "61_stunden_eintragen_dialog");
    }

    @Test
    public void vorauswahlAusDenEinstellungen() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Einstellungen.setzeZeit(c, Einstellungen.ZEIT_VON, 6 * 60 + 30);
        Einstellungen.setzeZeit(c, Einstellungen.ZEIT_BIS, 15 * 60 + 15);
        Einstellungen.setzeZeit(c, Einstellungen.ZEIT_PAUSE, 45);
        ZeitActivity a = Robolectric.buildActivity(ZeitActivity.class,
                new Intent(c, ZeitActivity.class).putExtra(ZeitActivity.EXTRA_EINTRAGEN, true)).setup().get();
        ShadowLooper.idleMainLooper();
        android.app.Dialog d = ShadowDialog.getLatestDialog();
        assertNotNull(d);
        View w = d.getWindow().getDecorView();
        assertNotNull("Beginn vorausgewählt", GlockeTest.textMit(w, "06:30"));
        assertNotNull("Ende vorausgewählt", GlockeTest.textMit(w, "15:15"));
        assertNotNull("Pause vorausgewählt", GlockeTest.textMit(w, "☕  Pause:  0:45 h"));
        ScreenshotTest.png(w, "53_stunden_vorauswahl");
    }
}
