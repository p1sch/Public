package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ScrollView;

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

import static org.junit.Assert.*;

/** Neue Startseite (kleine Knöpfe, Team-Baustellen oben, ein „＋ Neue Baustelle“) und ⚙️ Einstellungen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-port-xxhdpi")
public class EinstellungenTest {

    private static void png(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static Holzliste liste(String projekt, String kunde, String team) {
        Holzliste h = new Holzliste();
        h.projekt = projekt; h.kunde = kunde; h.datum = "25.11.2026";
        if (team != null) { h.teamId = "t-" + projekt.hashCode(); h.teamName = team; h.teamKanal = "k"; }
        Position p = new Position();
        p.typ = Position.HOLZ; p.bezeichnung = "Sparren"; p.stueck = 10.0; p.breite = 8.0; p.hoehe = 20.0; p.laenge = 5.0;
        h.positionen.add(p);
        return h;
    }

    @Test
    public void startseiteMitTeamsObenUndNeuAuswahl() throws Exception {
        Activity ctx = Robolectric.buildActivity(Activity.class).setup().get();
        Storage.speichern(ctx, liste("Carport Maier", "Hr. Maier", null));
        Storage.speichern(ctx, liste("BV Mustermann Balkon", "Max Mustermann", "BV Mustermann"));
        Storage.speichern(ctx, liste("EFH Huber Dachstuhl", "Familie Huber", "EFH Huber"));

        MainActivity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        png(main.getWindow().getDecorView(), "30_startseite");

        ListView lv = finde(main.getWindow().getDecorView(), ListView.class);
        assertNotNull(lv);
        assertEquals("👥  AUS MEINEN TEAMS", lv.getAdapter().getItem(0));
        assertTrue(lv.getAdapter().getItem(1) instanceof Holzliste);
        assertTrue(TeamSync.verknuepft((Holzliste) lv.getAdapter().getItem(1)));
        assertEquals("📱  NUR AUF DEM HANDY", lv.getAdapter().getItem(3));

        // „＋ Baustelle“ (oben; unten ist jetzt der große Chat-Knopf) fragt nach der Art
        android.view.View neu = null;
        for (android.view.View x : TeamsTest.alle(main.getWindow().getDecorView()))
            if (x instanceof android.widget.TextView && "＋ Baustelle".contentEquals(((android.widget.TextView) x).getText())) neu = x;
        neu.performClick();
        ShadowLooper.idleMainLooper();
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals(3, d.getListView().getAdapter().getCount());
        png(d.getWindow().getDecorView(), "31_neue_baustelle");
        d.dismiss();

        // Outlook-Knopf: ohne installierte App → Angebot Play Store / Browser
        android.widget.TextView outlook = text(main.getWindow().getDecorView(), "📧 Outlook");
        assertNotNull(outlook);
        assertTrue(outlook.isShown());
        outlook.performClick();
        ShadowLooper.idleMainLooper();
        AlertDialog ol = (AlertDialog) ShadowDialog.getLatestDialog();
        assertTrue(ol.isShowing());
        png(ol.getWindow().getDecorView(), "36_outlook_fehlt");
        ol.dismiss();
        // mit installierter Outlook-App → App wird gestartet
        android.content.pm.PackageInfo pi = new android.content.pm.PackageInfo();
        pi.packageName = MainActivity.OUTLOOK_PAKET;
        android.content.Intent start = new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(MainActivity.OUTLOOK_PAKET);
        android.content.pm.ResolveInfo ri = new android.content.pm.ResolveInfo();
        ri.activityInfo = new android.content.pm.ActivityInfo();
        ri.activityInfo.packageName = MainActivity.OUTLOOK_PAKET;
        ri.activityInfo.name = "com.microsoft.office.outlook.MainActivity";
        org.robolectric.shadows.ShadowPackageManager spm = org.robolectric.Shadows.shadowOf(main.getPackageManager());
        spm.installPackage(pi);
        spm.addResolveInfoForIntent(start, ri);
        outlook.performClick();
        ShadowLooper.idleMainLooper();
        android.content.Intent gestartet = org.robolectric.Shadows.shadowOf(main).getNextStartedActivity();
        assertNotNull(gestartet);
        assertEquals(MainActivity.OUTLOOK_PAKET, gestartet.getComponent() != null ? gestartet.getComponent().getPackageName() : gestartet.getPackage());

        // Knöpfe ausblenden über die Einstellungen
        Einstellungen.setze(main, Einstellungen.START_STUNDEN, false);
        Einstellungen.setze(main, Einstellungen.START_TEAMS, false);
        Einstellungen.setze(main, Einstellungen.START_OUTLOOK, false);
        Einstellungen.setze(main, Einstellungen.SORTIERUNG, Einstellungen.SORT_NAME);
        main = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        lv = finde(main.getWindow().getDecorView(), ListView.class);
        assertEquals("BV Mustermann Balkon", ((Holzliste) lv.getAdapter().getItem(1)).titel()); // A–Z innerhalb der Teams
        png(main.getWindow().getDecorView(), "32_startseite_ohne_knoepfe");
    }

    @Test
    public void einstellungenBildschirm() throws Exception {
        EinstellungenActivity e = Robolectric.buildActivity(EinstellungenActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View root = e.getWindow().getDecorView();
        png(root, "33_einstellungen_oben");
        ScrollView sv = finde(root, ScrollView.class);
        sv.scrollTo(0, 100000);
        ShadowLooper.idleMainLooper();
        png(root, "34_einstellungen_unten");
        // in der Mitte
        sv.scrollTo(0, sv.getChildAt(0).getHeight() / 2 - sv.getHeight() / 3);
        ShadowLooper.idleMainLooper();
        png(root, "35_einstellungen_mitte");
    }

    @Test
    public void optionenWirken() throws Exception {
        Activity ctx = Robolectric.buildActivity(Activity.class).setup().get();
        // Excel ohne Preise
        Holzliste h = liste("Test", "", null);
        h.positionen.get(0).preis = 4.5;
        assertSame(h, Einstellungen.fuerExport(ctx, h));
        Einstellungen.setze(ctx, Einstellungen.EXCEL_PREISE, false);
        Holzliste ohne = Einstellungen.fuerExport(ctx, h);
        assertNull(ohne.positionen.get(0).preis);
        assertEquals(4.5, h.positionen.get(0).preis, 0); // Original unverändert
        // Firmenname
        assertEquals("Erstellt mit Materialliste-App", Einstellungen.excelKopf(ctx));
        Einstellungen.setze(ctx, Einstellungen.FIRMA, "Zimmerei Muster");
        assertEquals("Zimmerei Muster", Einstellungen.excelKopf(ctx));
        // Standardwerte = bisheriges Verhalten
        assertEquals(10.0, Einstellungen.verschnittPlatte(ctx), 0);
        assertFalse(Einstellungen.weiterMaterial(ctx));
        assertTrue(Einstellungen.weiterWerkzeug(ctx));
        assertTrue(Einstellungen.weiterAufgaben(ctx));
        assertTrue(Einstellungen.teamsAutomatisch(ctx));
        assertTrue("Berichte gehen standardmäßig automatisch ins Team", Einstellungen.teamsBerichteAutomatisch(ctx));
    }

    @Test
    public void werkzeugNacheinanderAbschaltbar() {
        Activity ctx = Robolectric.buildActivity(Activity.class).setup().get();
        Einstellungen.setze(ctx, Einstellungen.WEITER_WERKZEUG, false);
        Holzliste h = new Holzliste();
        WerkzeugAnsicht.bearbeiten(ctx, h, -1, () -> {});
        ShadowLooper.idleMainLooper();
        AlertDialog d1 = (AlertDialog) ShadowDialog.getLatestDialog();
        finde(d1.getWindow().getDecorView(), EditText.class).setText("Kettensäge");
        d1.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(1, h.werkzeug.size());
        assertSame(d1, ShadowDialog.getLatestDialog()); // kein neues Fenster
    }

    @Test
    public void sicherungHinUndZurueck() throws Exception {
        Activity ctx = Robolectric.buildActivity(Activity.class).setup().get();
        Storage.speichern(ctx, liste("A", "", null));
        Storage.speichern(ctx, liste("B", "", "Team B"));
        byte[] daten = EinstellungenActivity.sicherung(ctx);
        for (Holzliste h : Storage.alle(ctx)) Storage.loeschen(ctx, h.id);
        assertEquals(0, Storage.alle(ctx).size());
        int[] r = EinstellungenActivity.sicherungEinlesen(ctx, new String(daten, "UTF-8"));
        assertEquals(2, r[0]);
        assertEquals(2, Storage.alle(ctx).size());
        boolean teamDa = false;
        for (Holzliste h : Storage.alle(ctx)) if ("Team B".equals(h.teamName)) teamDa = true;
        assertTrue(teamDa);
    }

    @SuppressWarnings("unchecked")
    private static <T extends View> T finde(View v, Class<T> k) {
        if (k.isInstance(v)) return (T) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                T t = finde(((ViewGroup) v).getChildAt(i), k);
                if (t != null) return t;
            }
        return null;
    }

    private static android.widget.TextView text(View v, String t) {
        if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().startsWith(t)) return (android.widget.TextView) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                android.widget.TextView x = text(((ViewGroup) v).getChildAt(i), t);
                if (x != null) return x;
            }
        return null;
    }

    private static android.widget.Button knopf(View v, String text) {
        if (v instanceof android.widget.Button && text.equals(((android.widget.Button) v).getText().toString())) return (android.widget.Button) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                android.widget.Button b = knopf(((ViewGroup) v).getChildAt(i), text);
                if (b != null) return b;
            }
        return null;
    }
}
