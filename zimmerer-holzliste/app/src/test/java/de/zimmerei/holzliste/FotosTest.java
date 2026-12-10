package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

/** 📷 Fotoknopf: Kamera auf, Foto in die Warteschlange, Hochladen ins Team nach „Materialliste/Fotos/Tag/“. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class FotosTest {
    private Context c;
    private TeamsTest.FakeM365 m365;

    @Before
    public void vorbereiten() {
        c = RuntimeEnvironment.getApplication();
        m365 = new TeamsTest.FakeM365();
        TeamSync.testGraph = new Graph(m365, () -> "zugang");
        TeamSync.synchron = true;
    }

    @After
    public void aufraeumen() {
        TeamSync.testGraph = null;
        TeamSync.synchron = false;
    }

    private Holzliste teamBaustelle() {
        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        h.teamId = "t1"; h.teamName = "EFH Huber"; h.teamKanal = "k"; h.teamDrive = "d"; h.teamOrdner = "o";
        Storage.speichern(c, h);
        return h;
    }

    private Uri bild(int b, int hoehe) throws Exception {
        File f = new File(c.getCacheDir(), "test_" + b + ".jpg");
        Bitmap bm = Bitmap.createBitmap(b, hoehe, Bitmap.Config.ARGB_8888);
        try (FileOutputStream out = new FileOutputStream(f)) { bm.compress(Bitmap.CompressFormat.JPEG, 90, out); }
        return Uri.fromFile(f);
    }

    @Test
    public void fotoWartetUndGehtInsTeamUnterMaterialliste() throws Exception {
        Holzliste h = teamBaustelle();
        File f = Fotos.ablegen(c, h.id, bild(3200, 2400), java.sql.Timestamp.valueOf("2026-12-08 14:32:05").getTime());
        assertEquals(1, Fotos.wartend(c, h.id));
        Bitmap klein = android.graphics.BitmapFactory.decodeFile(f.getPath());
        assertEquals(1600, Math.max(klein.getWidth(), klein.getHeight()));
        assertEquals("Materialliste/Fotos/2026-12-08/2026-12-08_14-32-05.jpg", Fotos.zielPfad(f.getName()));

        assertEquals(1, Fotos.hochladen(c));
        assertEquals(0, Fotos.wartend(c, h.id));
        String schluessel = null;
        for (String k : m365.dateien.keySet()) if (k.endsWith("Materialliste/Fotos/2026-12-08/2026-12-08_14-32-05.jpg")) schluessel = k;
        assertNotNull("Foto im Team-Ordner: " + m365.dateien.keySet(), schluessel);
        assertTrue(schluessel.startsWith("d/"));
    }

    @Test
    public void ohneNetzBleibtDasFotoLiegen() throws Exception {
        Holzliste h = teamBaustelle();
        Fotos.ablegen(c, h.id, bild(800, 600), System.currentTimeMillis());
        m365.offline = true;
        try { Fotos.hochladen(c); } catch (java.io.IOException erwartet) { /* ohne Netz */ }
        assertEquals(1, Fotos.wartend(c, h.id));
        m365.offline = false;
        assertEquals(1, Fotos.hochladen(c));
        assertEquals(0, Fotos.wartend(c, h.id));
    }

    @Test
    public void knopfOeffnetKameraNurBeiTeamBaustelle() throws Exception {
        Holzliste ohne = new Holzliste();
        ohne.projekt = "Ohne Team";
        Storage.speichern(c, ohne);
        BaustelleActivity b = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, ohne.id)).setup().get();
        ShadowLooper.idleMainLooper();
        View knopf = GlockeTest.textMit(b.getWindow().getDecorView(), "📷");
        assertNotNull(knopf);
        knopf.performClick();
        assertNull("ohne Team keine Kamera", shadowOf(b).getNextStartedActivity());

        Holzliste h = teamBaustelle();
        b = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup().get();
        ShadowLooper.idleMainLooper();
        GlockeTest.textMit(b.getWindow().getDecorView(), "📷").performClick();
        ShadowLooper.idleMainLooper();
        // erster Tipp: Foto-Verwaltung, zweiter Tipp (gleiche Stelle oben rechts): Kamera
        assertNull("noch keine Kamera", shadowOf(b).getNextStartedActivity());
        android.app.Dialog verw = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull(GlockeTest.textMit(verw.getWindow().getDecorView(), "📷 Fotos der Baustelle"));
        FotoAuswahlTest.mitBeschreibung(verw.getWindow().getDecorView(), "Kamera öffnen").performClick();
        Intent kamera = shadowOf(b).getNextStartedActivity();
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, kamera.getAction());
        assertNotNull(kamera.getParcelableExtra(MediaStore.EXTRA_OUTPUT));
        ScreenshotTest.png(b.getWindow().getDecorView(), "fotoknopf");

        // Abbrechen in der Kamera: keine neue Kamera, kein Foto
        shadowOf(b).receiveResult(kamera, Activity.RESULT_CANCELED, null);
        assertNull(shadowOf(b).getNextStartedActivity());
        assertEquals(0, Fotos.wartend(c, h.id));
    }
}
