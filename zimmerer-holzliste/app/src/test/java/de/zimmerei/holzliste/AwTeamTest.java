package de.zimmerei.holzliste;

import android.content.Context;
import android.content.Intent;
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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Arbeitsanweisung im Team: einer liest sie ein, die PDF liegt im Team, alle anderen bekommen sie automatisch. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class AwTeamTest {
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
        h.awDatei = "26-00001-AW BV Huber Balkon.pdf";
        h.awDatum = "09.12.2026";
        Storage.speichern(c, h);
        return h;
    }

    private void pdfSchreiben(Holzliste h, String inhalt) throws Exception {
        try (FileOutputStream out = new FileOutputStream(AwImport.pdfDatei(c, h))) { out.write(inhalt.getBytes(StandardCharsets.UTF_8)); }
    }

    private String lesen(File f) throws Exception {
        return new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void einerLiestEinAlleHabenSie() throws Exception {
        // Handy A: PDF vom Handy eingelesen → muss ins Team
        Holzliste a = teamBaustelle();
        pdfSchreiben(a, "%PDF Version 1");
        assertTrue(AwImport.insTeamZuLaden(c, a));
        assertTrue(AwImport.hatPdf(c, a));
        a.awItem = AwImport.hochladen(c, a);
        assertFalse(a.awItem.isEmpty());
        assertFalse(AwImport.insTeamZuLaden(c, a));
        String schluessel = null;
        for (String k : m365.dateien.keySet()) if (k.endsWith("Materialliste/Arbeitsanweisung/26-00001-AW BV Huber Balkon.pdf")) schluessel = k;
        assertNotNull("PDF liegt im Team unter Materialliste/Arbeitsanweisung", schluessel);

        // die Datei-ID reist mit der Baustelle durchs Team
        Holzliste b = Holzliste.fromJson(new org.json.JSONObject(a.toJson().toString()));
        assertEquals(a.awItem, b.awItem);

        // Handy B: hat nur die Baustellen-Daten, nicht die PDF
        AwImport.pdfDatei(c, a).delete();
        assertFalse(AwImport.hatPdf(c, b));
        assertTrue(AwImport.imTeamZuHolen(c, b));
        AwImport.herunterladen(c, b);
        assertTrue(AwImport.hatPdf(c, b));
        assertFalse(AwImport.imTeamZuHolen(c, b));
        assertEquals("%PDF Version 1", lesen(AwImport.pdfDatei(c, b)));

        // jemand liest eine neue AW ein → die alte auf dem Handy gilt nicht mehr, die neue wird geholt
        b.awItem = "andere-datei";
        assertTrue(AwImport.imTeamZuHolen(c, b));
        assertFalse(AwImport.hatPdf(c, b));

        // Kopie und getrennte Baustelle verweisen nicht mehr auf die Team-Datei
        assertEquals("", Storage.duplizieren(c, b).awItem);
        TeamSync.trennen(c, b);
        assertEquals("", b.awItem);
        assertFalse(AwImport.imTeamZuHolen(c, b));
    }

    @Test
    public void kollegeTipptArbeitsanweisungUndSiehtSie() throws Exception {
        Holzliste h = teamBaustelle();
        pdfSchreiben(h, "%PDF vom Kollegen");
        h.awItem = AwImport.hochladen(c, h);
        Storage.speichern(c, h);
        AwImport.pdfDatei(c, h).delete(); // dieses Handy hat sie noch nie gesehen
        new File(AwImport.pdfDatei(c, h).getParentFile(), h.id + ".item").delete();

        BaustelleActivity b = Robolectric.buildActivity(BaustelleActivity.class,
                new Intent(c, BaustelleActivity.class).putExtra(BaustelleActivity.EXTRA_ID, h.id)).setup().get();
        ShadowLooper.idleMainLooper();
        View kachel = GlockeTest.textMit(b.getWindow().getDecorView(), "anweisung");
        while (kachel != null && !kachel.isClickable()) kachel = (View) kachel.getParent();
        assertNotNull(kachel);
        kachel.performClick();
        ShadowLooper.idleMainLooper();
        assertTrue(AwImport.hatPdf(c, h));
        assertEquals("%PDF vom Kollegen", lesen(AwImport.pdfDatei(c, h)));
        android.app.Dialog d = ShadowDialog.getLatestDialog();
        assertTrue(d.isShowing());
        View w = d.getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "👥 im Team"));
        ScreenshotTest.png(w, "aw_im_team");
    }
}
