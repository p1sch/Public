package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.EditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** 🔨 Tätigkeit: Suche, die 4 zuletzt benutzten oben, Neues hinzufügen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class TaetigkeitWahlTest {

    private static Zeiteintrag z(long start, String t) {
        Zeiteintrag x = new Zeiteintrag();
        x.start = start; x.ende = start + 3_600_000L; x.taetigkeit = t;
        return x;
    }

    private static List<Zeiteintrag> eintraege() {
        // absichtlich nicht nach Zeit sortiert
        return new ArrayList<>(Arrays.asList(z(5000, "Dach"), z(1000, "Abbund"), z(9000, "Montage"), z(7000, "Dämmung"),
                z(8000, "Montage"), z(6000, "Schalung"), z(2000, "Fahrt")));
    }

    @Test
    public void zuletztDieVierNeuesten() {
        assertEquals(Arrays.asList("Montage", "Dämmung", "Schalung", "Dach"), TaetigkeitWahl.zuletzt(eintraege(), 4));
    }

    @Test
    public void suchenUndHinzufuegen() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        String[] gewaehlt = {null};
        AlertDialog d = TaetigkeitWahl.zeigen(a, "Tätigkeit", eintraege(), t -> gewaehlt[0] = t);
        ShadowLooper.idleMainLooper();
        View w = d.getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "ZULETZT"));
        assertNotNull(GlockeTest.textMit(w, "🕘  Montage"));
        assertNotNull(GlockeTest.textMit(w, "🕘  Dach"));
        assertNull("nur 4 Vorschläge", GlockeTest.textMit(w, "🕘  Fahrt"));
        ScreenshotTest.png(w, "54_taetigkeit_wahl");

        EditText suche = findeSuche(w);
        suche.setText("dä");
        ShadowLooper.idleMainLooper();
        assertNull("Suche filtert", GlockeTest.textMit(w, "Abbund"));
        assertNotNull(GlockeTest.textMit(w, "Dämmung"));

        suche.setText("Gerüst stellen");
        ShadowLooper.idleMainLooper();
        GlockeTest.textMit(w, "＋  „Gerüst stellen“ hinzufügen").performClick();
        assertEquals("Gerüst stellen", gewaehlt[0]);
        assertTrue(TaetigkeitWahl.firma(c).contains("Gerüst stellen"));
        assertTrue(TaetigkeitWahl.alle(c, new ArrayList<>()).contains("Gerüst stellen"));
    }

    private static EditText findeSuche(View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { EditText e = findeSuche(g.getChildAt(i)); if (e != null) return e; }
        }
        return null;
    }

    @Test
    public void firmenlisteUeberTeamMitarbeiter() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        TeamsTest.FakeM365 m365 = new TeamsTest.FakeM365();
        m365.team("ma", "Mitarbeiter");
        m365.team("t1", "EFH Huber");
        TeamSync.testGraph = new Graph(m365, () -> "zugang");
        try {
            Graph g = TeamSync.testGraph;
            // Handy A: altes eigenes wird übernommen, Neues hinzugefügt
            Einstellungen.prefs(c).edit().putString(TaetigkeitWahl.EIGENE, "Gaube").apply();
            TaetigkeitWahl.hinzufuegen(c, "Gerüst stellen");
            assertTrue(TaetigkeitWahl.abgleichen(c, g));
            String datei = null;
            for (String k : m365.dateien.keySet()) if (k.endsWith("Materialliste/Taetigkeiten.json")) datei = k;
            assertNotNull("Datei im Team Mitarbeiter: " + m365.dateien.keySet(), datei);
            String inhalt = new String(m365.dateien.get(datei).daten, java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(inhalt, inhalt.contains("Gerüst stellen") && inhalt.contains("Gaube"));

            // Handy B (frisch): bekommt die Liste, entfernt „Gaube“
            Einstellungen.prefs(c).edit().remove(TaetigkeitWahl.FIRMA).remove(TaetigkeitWahl.NEU).remove(TaetigkeitWahl.WEG).apply();
            assertTrue(TaetigkeitWahl.abgleichen(c, g));
            assertTrue(TaetigkeitWahl.firma(c).contains("Gerüst stellen"));
            TaetigkeitWahl.entfernen(c, "Gaube");
            assertTrue(TaetigkeitWahl.abgleichen(c, g));
            inhalt = new String(m365.dateien.get(datei).daten, java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(inhalt, !inhalt.contains("Gaube") && inhalt.contains("Gerüst stellen"));

            // ohne Netz: bleibt vorgemerkt und geht beim nächsten Mal hoch
            TaetigkeitWahl.hinzufuegen(c, "Kranarbeit");
            m365.offline = true;
            try { TaetigkeitWahl.abgleichen(c, g); } catch (java.io.IOException erwartet) { /* kein Netz */ }
            assertTrue(TaetigkeitWahl.firma(c).contains("Kranarbeit"));
            m365.offline = false;
            assertTrue(TaetigkeitWahl.abgleichen(c, g));
            inhalt = new String(m365.dateien.get(datei).daten, java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(inhalt, inhalt.contains("Kranarbeit"));
        } finally {
            TeamSync.testGraph = null;
        }
    }
}
