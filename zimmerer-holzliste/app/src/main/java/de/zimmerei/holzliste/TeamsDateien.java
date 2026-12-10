package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 📁 Dateien eines Teams durchblättern und eine PDF wählen (z. B. die Arbeitsanweisung). */
public final class TeamsDateien {

    private TeamsDateien() {}

    public interface Gewaehlt { void datei(String name, String id, byte[] inhalt); }

    /** Für Tests: statt Graph aus TeamSync. */
    static Graph testGraph;

    private static Graph graph(Activity a) { return testGraph != null ? testGraph : TeamSync.graph(a); }

    /** Nur PDFs zeigen? (Ordner immer) */
    static boolean zeigen(JSONObject x) {
        return x.has("folder") || x.optString("name").toLowerCase(Locale.GERMANY).endsWith(".pdf");
    }

    /**
     * Ordner (null = oben) anzeigen. Ordner antippen = hinein, PDF antippen = laden.
     * @param vomHandy Knopf „📱 Vom Handy“ (null = keiner)
     */
    static void pdfWaehlen(Activity act, Holzliste liste, String ordner, String pfad, Gewaehlt gewaehlt, Runnable vomHandy) {
        pdfWaehlen(act, liste, ordner, pfad, new ArrayList<>(), gewaehlt, vomHandy);
    }

    private static void pdfWaehlen(Activity act, Holzliste liste, String ordner, String pfad, List<String[]> zurueck,
                                   Gewaehlt gewaehlt, Runnable vomHandy) {
        Toast.makeText(act, "Teams-Dateien werden geladen …", Toast.LENGTH_SHORT).show();
        TeamSync.imHintergrund(() -> graph(act).ordnerInhalt(liste.teamDrive, ordner), (inhalt, f) -> {
            if (act.isFinishing()) return;
            if (f != null || inhalt == null) {
                new AlertDialog.Builder(act).setTitle("Teams-Dateien nicht erreichbar")
                        .setMessage((f == null ? "" : f.getMessage() + "\n\n") + "Ohne Netz geht nur die PDF vom Handy.")
                        .setPositiveButton("OK", null)
                        .setNeutralButton(vomHandy == null ? null : "📱 Vom Handy", vomHandy == null ? null : (d, w) -> vomHandy.run()).show();
                return;
            }
            List<JSONObject> l = new ArrayList<>();
            for (JSONObject x : inhalt) if (zeigen(x)) l.add(x);
            List<String> namen = new ArrayList<>();
            if (!zurueck.isEmpty()) namen.add("⬆  Zurück");
            for (JSONObject x : l) namen.add((x.has("folder") ? "📁  " : "📄  ") + x.optString("name"));
            if (l.isEmpty()) namen.add("(keine Ordner oder PDFs hier)");
            int versatz = zurueck.isEmpty() ? 0 : 1;
            AlertDialog.Builder b = new AlertDialog.Builder(act).setTitle(pfad)
                    .setItems(namen.toArray(new String[0]), (d, w) -> {
                        if (versatz == 1 && w == 0) {
                            String[] vorher = zurueck.remove(zurueck.size() - 1);
                            pdfWaehlen(act, liste, vorher[0], vorher[1], zurueck, gewaehlt, vomHandy);
                            return;
                        }
                        int i = w - versatz;
                        if (i < 0 || i >= l.size()) return;
                        JSONObject x = l.get(i);
                        if (x.has("folder")) {
                            zurueck.add(new String[]{ordner, pfad});
                            pdfWaehlen(act, liste, x.optString("id"), pfad + " › " + x.optString("name"), zurueck, gewaehlt, vomHandy);
                        } else {
                            Toast.makeText(act, "„" + x.optString("name") + "“ wird geladen …", Toast.LENGTH_SHORT).show();
                            TeamSync.imHintergrund(() -> graph(act).laden(liste.teamDrive, x.optString("id")), (bytes, f2) -> {
                                if (f2 != null || bytes == null) {
                                    Toast.makeText(act, "PDF konnte nicht geladen werden: " + (f2 == null ? "" : f2.getMessage()), Toast.LENGTH_LONG).show();
                                    return;
                                }
                                gewaehlt.datei(x.optString("name"), x.optString("id"), bytes);
                            });
                        }
                    })
                    .setNegativeButton("Abbrechen", null);
            if (vomHandy != null) b.setNeutralButton("📱 Vom Handy", (d, w) -> vomHandy.run());
            b.show();
        });
    }
}
