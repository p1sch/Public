package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 📷 Fotoknopf der Baustelle: öffnet direkt die Kamera, jedes Foto geht ins Team der Baustelle nach
 * „Materialliste/Fotos/JJJJ-MM-TT/“ (bewusst unter „Materialliste“, damit die Ordner des Betriebs unberührt bleiben).
 * Nach jedem Foto geht die Kamera wieder auf – „Zurück“ in der Kamera beendet. Ohne Netz warten die Fotos auf dem
 * Handy und gehen beim nächsten Öffnen der App/Baustelle hoch.
 */
final class Fotos {
    private Fotos() {}

    static final int REQ_FOTO = 79;
    static final String ORDNER = "Materialliste/Fotos/";
    static final String TRENN = "__";
    /** Gerade aufgenommene Datei (Kamera schreibt hierhin) und Zähler dieser Runde. */
    private static String kameraDatei;
    private static int dieseRunde;
    /** Kamera wurde aus der Foto-Verwaltung geöffnet → danach dorthin zurück. */
    static boolean ausVerwaltung;
    private static boolean zurueck;

    /** Nach der Kamera-Runde wieder die Verwaltung zeigen? (einmalig) */
    static boolean zurVerwaltung() { boolean z = zurueck; zurueck = false; return z; }

    /** Wartende Fotos: Dateien „<baustelleId>__<Name>.jpg“. */
    static File warteOrdner(Context c) {
        File d = new File(c.getFilesDir(), "fotos_warten");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static int wartend(Context c, String baustelleId) {
        File[] l = warteOrdner(c).listFiles();
        int n = 0;
        if (l != null) for (File f : l) if (f.getName().startsWith(baustelleId + TRENN)) n++;
        return n;
    }

    /** Knopf gedrückt: Kamera öffnen (nur bei Team-Baustellen – die Fotos gehen ins Team). */
    static void aufnehmen(Activity act, Holzliste h) { aufnehmen(act, h, false); }

    static void aufnehmen(Activity act, Holzliste h, boolean ausVerw) {
        if (!TeamSync.verknuepft(h)) {
            new android.app.AlertDialog.Builder(act).setTitle("📷 Fotos ins Team")
                    .setMessage("Die Fotos landen im Team der Baustelle unter „Materialliste/Fotos“. Diese Baustelle ist noch mit "
                            + "keinem Team verknüpft – unten auf der Seite über „👥 Teams“ verknüpfen.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        dieseRunde = 0;
        ausVerwaltung = ausVerw;
        kamera(act);
    }

    private static void kamera(Activity act) {
        File dir = new File(act.getCacheDir(), "export");
        if (!dir.exists()) dir.mkdirs();
        kameraDatei = "kamera_" + System.currentTimeMillis() + ".jpg";
        Uri uri = ExportProvider.uriFor(kameraDatei);
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
        i.setClipData(ClipData.newRawUri("", uri));
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            act.startActivityForResult(i, REQ_FOTO);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(act, "Keine Kamera-App gefunden", Toast.LENGTH_LONG).show();
        }
    }

    /** Ergebnis der Kamera. Gibt true zurück, wenn es unseres war. */
    static boolean onActivityResult(Activity act, int req, int res, Holzliste h, Runnable geaendert) {
        if (req != REQ_FOTO) return false;
        File roh = kameraDatei == null ? neuesteKameraDatei(act) : new File(new File(act.getCacheDir(), "export"), kameraDatei);
        kameraDatei = null;
        if (res == Activity.RESULT_OK && roh != null && roh.exists() && roh.length() > 0) {
            try {
                ablegen(act, h.id, Uri.fromFile(roh), System.currentTimeMillis());
                dieseRunde++;
                hochladenImHintergrund(act, geaendert);
                kamera(act); // gleich das nächste Foto
                return true;
            } catch (IOException e) {
                Toast.makeText(act, "Foto konnte nicht gespeichert werden: " + e.getMessage(), Toast.LENGTH_LONG).show();
            } finally {
                roh.delete();
            }
        }
        if (roh != null) roh.delete();
        if (dieseRunde > 0) Toast.makeText(act, "📷 " + dieseRunde + (dieseRunde == 1 ? " Foto" : " Fotos")
                + " fürs Team gespeichert", Toast.LENGTH_SHORT).show();
        dieseRunde = 0;
        zurueck = ausVerwaltung;
        ausVerwaltung = false;
        geaendert.run();
        return true;
    }

    /** Falls Android die App während der Aufnahme beendet hat, ist der Dateiname weg – dann die neueste nehmen. */
    private static File neuesteKameraDatei(Context c) {
        File[] l = new File(c.getCacheDir(), "export").listFiles((d, n) -> n.startsWith("kamera_"));
        File neu = null;
        if (l != null) for (File f : l) if (neu == null || f.lastModified() > neu.lastModified()) neu = f;
        return neu;
    }

    /** Foto verkleinern und in die Warteschlange legen. */
    static File ablegen(Context c, String baustelleId, Uri quelle, long zeit) throws IOException {
        Bitmap b = RapportDateien.laden(c, quelle, RapportDateien.FOTO_MAX);
        if (b == null) throw new IOException("Bild kann nicht gelesen werden");
        String name = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.GERMANY).format(new Date(zeit));
        File f = new File(warteOrdner(c), baustelleId + TRENN + name + ".jpg");
        for (int n = 2; f.exists(); n++) f = new File(warteOrdner(c), baustelleId + TRENN + name + "_" + n + ".jpg");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.JPEG, 85, out);
        }
        b.recycle();
        return f;
    }

    /** Ziel im Team: „Materialliste/Fotos/2026-12-08/2026-12-08_14-32-05.jpg“. */
    static String zielPfad(String dateiname) {
        String name = dateiname.substring(dateiname.indexOf(TRENN) + TRENN.length());
        return ORDNER + name.substring(0, Math.min(10, name.length())) + "/" + name;
    }

    private static volatile boolean laeuft;

    /** Alle wartenden Fotos hochladen (im Hintergrund, ohne Netz einfach später nochmal). */
    static void hochladenImHintergrund(Context c, Runnable danach) {
        if (laeuft || !TeamsKonto.angemeldet(c) || Glocke.testModus) return;
        File[] l = warteOrdner(c).listFiles();
        if (l == null || l.length == 0) return;
        laeuft = true;
        Context app = c.getApplicationContext();
        TeamSync.imHintergrund(() -> { hochladen(app); return null; }, (x, f) -> {
            laeuft = false;
            if (danach != null) danach.run();
        });
    }

    static int hochladen(Context c) throws IOException {
        File[] l = warteOrdner(c).listFiles();
        if (l == null) return 0;
        Graph g = TeamSync.graph(c);
        int n = 0;
        for (File f : l) {
            int i = f.getName().indexOf(TRENN);
            if (i <= 0) { f.delete(); continue; }
            Holzliste h = Storage.laden(c, f.getName().substring(0, i));
            if (h == null) { f.delete(); continue; } // Baustelle gelöscht
            if (!TeamSync.verknuepft(h)) continue;
            g.hochladen(h.teamDrive, h.teamOrdner, zielPfad(f.getName()), Files.readAllBytes(f.toPath()), "image/jpeg", null);
            f.delete();
            n++;
        }
        return n;
    }
}
