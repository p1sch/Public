package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;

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
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 👥 Baustellen-Fotos im Rapport/Doku auswählen: Team-Fotos und wartende, nach Tagen, mit Vorschau. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class FotoAuswahlTest {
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

    private Uri bild(int farbe) throws Exception {
        File f = new File(c.getCacheDir(), "t_" + farbe + ".jpg");
        Bitmap b = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
        b.eraseColor(farbe);
        try (FileOutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.JPEG, 90, o); }
        return Uri.fromFile(f);
    }

    private static List<View> fotoKacheln(View v, List<View> out) {
        if (v.getContentDescription() != null && v.getContentDescription().toString().startsWith("Foto ")) out.add(v);
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) fotoKacheln(((ViewGroup) v).getChildAt(i), out);
        return out;
    }

    static void drucke(View v) {
        if (v instanceof android.widget.TextView) System.out.println("TXT: " + ((android.widget.TextView) v).getText());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) drucke(((ViewGroup) v).getChildAt(i));
    }

    static View mitBeschreibung(View v, String b) {
        if (v.getContentDescription() != null && b.contentEquals(v.getContentDescription())) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View x = mitBeschreibung(((ViewGroup) v).getChildAt(i), b);
            if (x != null) return x;
        }
        return null;
    }

    @Test
    public void auswaehlenUndUebernehmen() throws Exception {
        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        h.teamId = "t1"; h.teamName = "EFH Huber"; h.teamKanal = "k"; h.teamDrive = "d"; h.teamOrdner = "o";
        Storage.speichern(c, h);
        // zwei Tage im Team, eins wartet noch auf dem Handy
        Fotos.ablegen(c, h.id, bild(0xFF8D5A2B), java.sql.Timestamp.valueOf("2026-12-08 09:15:00").getTime());
        Fotos.ablegen(c, h.id, bild(0xFF2E7D32), java.sql.Timestamp.valueOf("2026-12-09 07:40:00").getTime());
        assertEquals(2, Fotos.hochladen(c));
        Fotos.ablegen(c, h.id, bild(0xFF1565C0), java.sql.Timestamp.valueOf("2026-12-09 11:05:00").getTime());

        List<FotoAuswahl.Foto> l = FotoAuswahl.liste(c, h);
        assertEquals(3, l.size());
        assertEquals("2026-12-09_11-05-00.jpg", l.get(0).name);
        assertTrue("neuestes wartet noch", l.get(0).wartet());
        assertEquals("2026-12-08_09-15-00.jpg", l.get(2).name);

        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        List<File> bekommen = new ArrayList<>();
        Dialog d = FotoAuswahl.zeigen(a, h, dateien -> { for (File f : dateien) bekommen.add(new File(f.getPath() + ".kopie")); });
        ShadowLooper.idleMainLooper();
        View w = d.getWindow().getDecorView();
        assertNotNull(GlockeTest.textMit(w, "Mittwoch, 09.12.2026"));
        assertNotNull(GlockeTest.textMit(w, "Dienstag, 08.12.2026"));
        List<View> k = fotoKacheln(w, new ArrayList<>());
        assertEquals(3, k.size());
        k.get(0).performClick();
        k.get(2).performClick();
        ShadowLooper.idleMainLooper();
        assertNotNull(GlockeTest.textMit(w, "✓  2 Fotos übernehmen"));
        ScreenshotTest.png(w, "55_baustellen_fotos_auswahl");
        GlockeTest.textMit(w, "✓  2 Fotos übernehmen").performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(2, bekommen.size());
    }

    @Test
    public void verwaltenSendenSpeichernLoeschen() throws Exception {
        Holzliste h = new Holzliste();
        h.projekt = "EFH Huber";
        h.teamId = "t1"; h.teamName = "EFH Huber"; h.teamKanal = "k"; h.teamDrive = "d"; h.teamOrdner = "o";
        Storage.speichern(c, h);
        Fotos.ablegen(c, h.id, bild(0xFF8D5A2B), java.sql.Timestamp.valueOf("2026-12-08 09:15:00").getTime());
        Fotos.ablegen(c, h.id, bild(0xFF2E7D32), java.sql.Timestamp.valueOf("2026-12-10 07:40:00").getTime());
        assertEquals(2, Fotos.hochladen(c));

        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        boolean[] kamera = {false};
        Dialog d = FotoAuswahl.verwalten(a, h, () -> kamera[0] = true);
        ShadowLooper.idleMainLooper();
        View w = d.getWindow().getDecorView();
        assertNotNull("ohne Auswahl: Foto aufnehmen", GlockeTest.textMit(w, "📷  Foto aufnehmen"));
        List<View> k = fotoKacheln(w, new ArrayList<>());
        assertEquals(2, k.size());
        k.get(0).performClick();
        ShadowLooper.idleMainLooper();
        assertNotNull(GlockeTest.textMit(w, "1 Foto ausgewählt"));
        ScreenshotTest.png(w, "56_foto_verwaltung");

        // 💬 Senden: Team-Chat der Baustelle mit dem Foto als Anhang und „@“
        GlockeTest.textMit(w, "💬  Senden").performClick();
        ShadowLooper.idleMainLooper();
        android.content.Intent chat = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(ChatActivity.class.getName(), chat.getComponent().getClassName());
        assertEquals("t1", chat.getStringExtra(ChatActivity.EXTRA_TEAM));
        assertEquals("Foto_2026-12-10_07-40-00.jpg", chat.getStringExtra(ChatActivity.EXTRA_ANHANG_NAME));
        assertTrue(new File(chat.getStringExtra(ChatActivity.EXTRA_ANHANG)).length() > 0);
        ChatActivity ca = Robolectric.buildActivity(ChatActivity.class, chat).setup().get();
        ShadowLooper.idleMainLooper();
        assertNotNull(GlockeTest.textMit(ca.getWindow().getDecorView(), "🖼  Foto_2026-12-10_07-40-00.jpg"));

        // 🗑 Löschen: weg aus dem Team
        d = FotoAuswahl.verwalten(a, h, () -> kamera[0] = true);
        ShadowLooper.idleMainLooper();
        w = d.getWindow().getDecorView();
        fotoKacheln(w, new ArrayList<>()).get(1).performClick();
        GlockeTest.textMit(w, "🗑  Löschen").performClick();
        ShadowLooper.idleMainLooper();
        android.app.AlertDialog frage = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        frage.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(1, FotoAuswahl.liste(c, h).size());
        assertEquals(1, fotoKacheln(w, new ArrayList<>()).size());

        // 📷 Foto aufnehmen unten → Kamera
        GlockeTest.textMit(w, "📷  Foto aufnehmen").performClick();
        assertTrue(kamera[0]);
    }
}
