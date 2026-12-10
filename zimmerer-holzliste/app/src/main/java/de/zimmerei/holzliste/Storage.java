package de.zimmerei.holzliste;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Speichert Holzlisten als JSON-Dateien im internen App-Speicher. */
public final class Storage {

    private Storage() {}

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "holzlisten");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static List<Holzliste> alle(Context c) {
        List<Holzliste> out = new ArrayList<>();
        File[] files = dir(c).listFiles();
        if (files != null) {
            for (File f : files) {
                if (!f.getName().endsWith(".json")) continue;
                Holzliste h = read(f);
                if (h != null) out.add(h);
            }
        }
        Collections.sort(out, (a, b) -> Long.compare(b.geaendert, a.geaendert));
        return out;
    }

    public static Holzliste laden(Context c, String id) {
        if (id == null) return null;
        Holzliste h = read(new File(dir(c), id + ".json"));
        if (h != null) {
            meinTagAnwenden(c, h);
            try { h.stempelBasis = Stempel.basis(h); } catch (RuntimeException ignored) {}
        }
        return h;
    }

    // ---------------------------------------------------------------- ☀️ Heute – nur auf diesem Handy

    private static android.content.SharedPreferences meinTag(Context c) {
        return c.getApplicationContext().getSharedPreferences("mein_tag", Context.MODE_PRIVATE);
    }

    /** Meine Heute-Auswahl auf die Aufgaben legen (was andere für heute gewählt haben, zählt hier nicht). */
    static void meinTagAnwenden(Context c, Holzliste h) {
        if (h.id == null) return;
        String s = meinTag(c).getString(h.id, null);
        if (s == null) return; // noch nie gemerkt: alter Stand aus der Datei bleibt (Umstieg)
        java.util.Set<String> ids = new java.util.HashSet<>(java.util.Arrays.asList(s.split("\n")));
        for (Aufgabe a : h.aufgaben) a.heute = ids.contains(a.id);
    }

    static void meinTagMerken(Context c, Holzliste h) {
        if (h.id == null) return;
        StringBuilder sb = new StringBuilder();
        for (Aufgabe a : h.aufgaben) if (a.heute) sb.append(sb.length() > 0 ? "\n" : "").append(a.id);
        meinTag(c).edit().putString(h.id, sb.toString()).apply();
    }

    /** Speichert und lädt die Änderung bei einer Team-Baustelle im Hintergrund ins Team hoch. */
    public static void speichern(Context c, Holzliste h) {
        speichern(c, h, true);
    }

    /** stempeln = false: Änderung durch die App selbst (z. B. „Erwähnung verschickt“) – kein „bearbeitet“. */
    static void speichern(Context c, Holzliste h, boolean stempeln) {
        if (stempeln) try { Stempel.stempeln(c, laden(c, h.id), h); } catch (RuntimeException ignored) {} // „bearbeitet … FP“
        schreiben(c, h, true);
        meinTagMerken(c, h);
        try { h.stempelBasis = Stempel.basis(h); } catch (RuntimeException ignored) {}
        TeamSync.geaendert(c, h);
    }

    /** Nur schreiben (für den Team-Abgleich selbst); zeitstempel = „geändert“ auf jetzt setzen. */
    static synchronized void schreiben(Context c, Holzliste h, boolean zeitstempel) {
        if (h.id == null) h.id = UUID.randomUUID().toString();
        if (zeitstempel || h.geaendert == 0) h.geaendert = Math.max(System.currentTimeMillis(), h.geaendert + 1);
        File target = new File(dir(c), h.id + ".json");
        File tmp = new File(dir(c), h.id + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(h.toJson().toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (Exception e) {
            throw new RuntimeException("Speichern fehlgeschlagen: " + e.getMessage(), e);
        }
        if (!tmp.renameTo(target)) {
            target.delete();
            tmp.renameTo(target);
        }
    }

    public static void loeschen(Context c, String id) {
        Holzliste h = laden(c, id);
        if (h != null) for (Rapport r : h.rapporte) RapportDateien.loeschen(c, r);
        new File(dir(c), id + ".json").delete();
        new File(new File(c.getFilesDir(), "aw"), id + ".pdf").delete();
        new File(new File(c.getFilesDir(), "aw"), id + ".item").delete();
    }

    public static Holzliste duplizieren(Context c, Holzliste h) {
        Holzliste copy = Holzliste.fromJson(safeJson(h));
        copy.id = null;
        copy.projekt = (h.projekt == null ? "" : h.projekt) + " (Kopie)";
        for (Werkzeug w : copy.werkzeug) w.eingepackt = false; // Vorlage: neu abhaken
        for (Aufgabe x : copy.aufgaben) { x.erledigt = false; x.heute = false; }
        copy.awDatei = ""; // die PDF gehört zur Original-Baustelle
        copy.awDatum = "";
        copy.awItem = "";
        copy.vorschlagMaterial.clear(); // Vorschläge gehören zur PDF der Original-Baustelle
        copy.vorschlagAufgaben.clear();
        copy.rapporte.clear(); // Rapporte (mit Fotos und Unterschrift) gehören zur Original-Baustelle
        copy.teamId = copy.teamName = copy.teamKanal = copy.teamDrive = copy.teamOrdner = ""; // die Kopie gehört keinem Team
        speichern(c, copy);
        return copy;
    }

    private static JSONObject safeJson(Holzliste h) {
        try {
            return h.toJson();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Holzliste read(File f) {
        if (!f.exists()) return null;
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            Holzliste h = Holzliste.fromJson(new JSONObject(bos.toString("UTF-8")));
            if (h.id == null) h.id = f.getName().replace(".json", "");
            return h;
        } catch (IOException | org.json.JSONException e) {
            return null;
        }
    }
}
