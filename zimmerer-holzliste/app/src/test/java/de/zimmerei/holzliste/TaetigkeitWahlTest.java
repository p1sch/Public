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
        assertTrue(TaetigkeitWahl.eigene(c).contains("Gerüst stellen"));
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
}
