package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.List;

/**
 * „Aus Arbeitsanweisung (PDF)“: PDF wählen → Text lesen → Struktur + Materialvorschläge anzeigen →
 * gewählte Zeilen in die Liste übernehmen. Läuft komplett ohne Internet.
 */
public final class AwImport {

    private AwImport() {}

    public static final int REQ_PDF = 78;
    private static int einfuegenBei = -1;

    public interface Fertig { void geaendert(); }

    public static void starten(Activity act, int index) {
        einfuegenBei = index;
        quelleItem = null; // vom Handy → wird nach dem Einlesen ins Team hochgeladen
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/pdf");
        try {
            act.startActivityForResult(i, REQ_PDF);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(act, "Kein Datei-Dialog verfügbar", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Bei einer Team-Baustelle: die PDF aus den Dateien des Teams wählen (nicht vom Handy).
     * Sonst wie bisher die Dateiauswahl des Handys.
     */
    public static void starten(Activity act, int index, Holzliste liste, Fertig fertig) {
        if (liste != null && TeamSync.verknuepft(liste) && liste.teamDrive != null && !liste.teamDrive.isEmpty()) {
            einfuegenBei = index;
            TeamsDateien.pdfWaehlen(act, liste, null, "Dateien · " + liste.teamName, (name, itemId, bytes) -> {
                try {
                    quelleItem = itemId; // liegt schon im Team – nicht nochmal hochladen
                    java.io.File f = new java.io.File(act.getCacheDir(), "aw_aus_team.pdf");
                    try (FileOutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                    einlesen(act, Uri.fromFile(f), name, liste, fertig);
                } catch (Exception e) {
                    Toast.makeText(act, "PDF konnte nicht gespeichert werden: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }, () -> starten(act, index));
            return;
        }
        starten(act, index);
    }

    /** Aus Activity.onActivityResult aufrufen. @return true wenn behandelt */
    public static boolean onActivityResult(Activity act, int req, int res, Intent data, Holzliste liste, Fertig fertig) {
        if (req != REQ_PDF) return false;
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) return true;
        Uri uri = data.getData();
        einlesen(act, uri, KatalogAuswahl.dateiname(act, uri), liste, fertig);
        return true;
    }

    /** PDF lesen und die Vorschau zeigen (vom Handy oder aus Teams). */
    static void einlesen(Activity act, Uri uri, String name, Holzliste liste, Fertig fertig) {

        LinearLayout l = new LinearLayout(act);
        int p = Ui.dp(act, 24);
        l.setPadding(p, p, p, p);
        l.addView(new ProgressBar(act));
        TextView t = Ui.text(act, "  Arbeitsanweisung wird gelesen …", 15, Ui.TEXT, false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        l.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        AlertDialog warte = new AlertDialog.Builder(act).setView(l).setCancelable(false).create();
        warte.show();

        Handler ui = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Arbeitsanweisung.Ergebnis erg = null;
            String fehler = null;
            try {
                String text = PdfText.lesen(act, uri);
                if (text.replaceAll("\\s", "").length() < 20) {
                    fehler = "In der PDF steht kein lesbarer Text – vermutlich ist sie eingescannt (nur ein Bild).\n\n"
                            + "Tipp: Die Arbeitsanweisung direkt aus dem Programm als PDF speichern oder drucken, nicht scannen.";
                } else {
                    erg = Arbeitsanweisung.auswerten(text, Katalog.alle(act), name);
                    kopieren(act, uri, tempDatei(act, liste));
                }
            } catch (Throwable ex) { // auch OutOfMemoryError: die App soll nie abstürzen
                fehler = "Die PDF konnte nicht gelesen werden: " + (ex.getMessage() == null ? ex.toString() : ex.getMessage());
            }
            Arbeitsanweisung.Ergebnis e = erg;
            String f = fehler;
            ui.post(() -> {
                warte.dismiss();
                if (act.isFinishing()) return;
                if (f != null) {
                    new AlertDialog.Builder(act).setTitle("Arbeitsanweisung").setMessage(f).setPositiveButton("OK", null).show();
                } else {
                    vorschau(act, e, liste, name, fertig);
                }
            });
        }).start();
    }

    /** Vorschau mit Häkchen: Überschriften, Material, Kopfdaten, Arbeitsschritte. */
    static void vorschau(Activity act, Arbeitsanweisung.Ergebnis erg, Holzliste liste, Fertig fertig) {
        vorschau(act, erg, liste, null, fertig);
    }

    static void vorschau(Activity act, Arbeitsanweisung.Ergebnis erg, Holzliste liste, String dateiname, Fertig fertig) {
        // „Aus PDF hier einfügen“ mitten im Material: bewusst an diese Stelle → wie bisher mit Auswahl
        boolean hierEinfuegen = einfuegenBei >= 0 && einfuegenBei < liste.positionen.size();
        if (Einstellungen.vorschlaegeGetrennt(act) && !hierEinfuegen) { getrenntSammeln(act, erg, liste, dateiname, fertig); return; }
        ScrollView sv = new ScrollView(act);
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(act, 18);
        box.setPadding(pad, Ui.dp(act, 6), pad, Ui.dp(act, 6));
        sv.addView(box);

        StringBuilder info = new StringBuilder();
        if (erg.anzahlVorschlaege() == 0 && !erg.aufgaben.isEmpty()) {
            info.append("Kein Material erkannt – aber ").append(erg.aufgaben.size()).append(" Aufgaben für die To-do-Liste.");
        } else if (erg.anzahlVorschlaege() == 0) {
            info.append("Es wurde kein Material erkannt. Du kannst trotzdem die Überschriften übernehmen und das Material selbst eintragen.");
        } else {
            info.append(erg.anzahlVorschlaege()).append(erg.anzahlVorschlaege() == 1 ? " Vorschlag" : " Vorschläge")
                    .append(" gefunden. Bitte prüfen – Mengen sind nur übernommen, wenn sie in der Arbeitsanweisung stehen.");
        }
        if (erg.uebersprungen > 0)
            info.append("\n").append(erg.uebersprungen).append(" Positionen ohne Material (Stunden, Pauschalen, Anfahrt …) wurden weggelassen.");
        if (!erg.inventarGenutzt)
            info.append("\n\nTipp: Lade deine Inventarliste (Menü ⋮ → Artikellisten), dann sucht die App passende Artikel dazu.");
        TextView ti = Ui.text(act, info.toString(), 14, Ui.GRAU, false);
        ti.setPadding(0, 0, 0, Ui.dp(act, 8));
        box.addView(ti);

        // Kopfdaten nur anbieten, wenn in der Liste noch leer
        CheckBox kopf = null;
        StringBuilder kt = new StringBuilder();
        if (leer(liste.projekt) && !erg.projekt.isEmpty()) kt.append("Projekt: ").append(erg.projekt);
        if (leer(liste.kunde) && !erg.kunde.isEmpty()) kt.append(kt.length() > 0 ? "\n" : "").append("Kunde: ").append(erg.kunde);
        if (leer(liste.bauteil) && !erg.bauteil.isEmpty()) kt.append(kt.length() > 0 ? "\n" : "").append("Bauteil: ").append(erg.bauteil);
        if (kt.length() > 0) {
            kopf = checkbox(act, "Kopfdaten übernehmen", kt.toString(), true, false);
            box.addView(kopf);
        }

        List<CheckBox> abschnittBoxen = new ArrayList<>();
        List<List<CheckBox>> vorschlagBoxen = new ArrayList<>();
        for (Arbeitsanweisung.Abschnitt a : erg.abschnitte) {
            CheckBox ca = checkbox(act, "▸ " + a.titel, a.vorschlaege.isEmpty() ? "nur Überschrift" : null, true, true);
            box.addView(ca);
            abschnittBoxen.add(ca);
            List<CheckBox> vs = new ArrayList<>();
            for (Arbeitsanweisung.Vorschlag v : a.vorschlaege) {
                String sym = Kategorien.symbol(v.kategorie);
                StringBuilder sub = new StringBuilder(v.mengeText());
                if (v.artikel != null) sub.append("\nArtikel: ").append(v.artikel.a.text)
                        .append(v.artikel.a.nr.isEmpty() ? "" : " (" + v.artikel.a.nr + ")");
                else if (erg.inventarGenutzt) sub.append("\nkein passender Artikel im Inventar");
                CheckBox cv = checkbox(act, sym + "  " + v.name, sub.toString(), true, false);
                ((LinearLayout.LayoutParams) cv.getLayoutParams()).leftMargin = Ui.dp(act, 22);
                box.addView(cv);
                vs.add(cv);
            }
            vorschlagBoxen.add(vs);
            ca.setOnCheckedChangeListener((b, an) -> { for (CheckBox c : vs) c.setChecked(an); });
        }

        CheckBox schritte = null;
        if (!erg.arbeitsschritte.isEmpty()) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < erg.arbeitsschritte.size() && i < 4; i++) s.append(i > 0 ? "\n" : "").append("• ").append(erg.arbeitsschritte.get(i));
            if (erg.arbeitsschritte.size() > 4) s.append("\n… und ").append(erg.arbeitsschritte.size() - 4).append(" weitere");
            schritte = checkbox(act, "Arbeitsschritte in die Notiz (" + erg.arbeitsschritte.size() + ")", s.toString(), erg.aufgaben.isEmpty(), false);
            box.addView(schritte);
        }

        CheckBox todo = null;
        if (!erg.aufgaben.isEmpty()) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < erg.aufgaben.size() && i < 3; i++) s.append(i > 0 ? "\n" : "").append("☐ ").append(erg.aufgaben.get(i).text);
            if (erg.aufgaben.size() > 3) s.append("\n… und ").append(erg.aufgaben.size() - 3).append(" weitere");
            todo = checkbox(act, "✅ To-do-Liste anlegen (" + erg.aufgaben.size() + " Aufgaben)", s.toString(), true, false);
            box.addView(todo);
        }

        // Werkzeug wird hier bewusst nicht vorgeschlagen – erst auf der Werkzeug-Seite mit „💡 Vorschlagen“ (Wunsch Flo).

        CheckBox kopfF = kopf, schritteF = schritte, todoF = todo;
        new AlertDialog.Builder(act).setTitle("📄 Aus der Arbeitsanweisung")
                .setView(sv)
                .setPositiveButton("Übernehmen", (d, w) -> {
                    for (int i = 0; i < erg.abschnitte.size(); i++) {
                        Arbeitsanweisung.Abschnitt a = erg.abschnitte.get(i);
                        boolean irgendwas = abschnittBoxen.get(i).isChecked();
                        List<CheckBox> vs = vorschlagBoxen.get(i);
                        for (int j = 0; j < a.vorschlaege.size(); j++) {
                            a.vorschlaege.get(j).gewaehlt = vs.get(j).isChecked();
                            irgendwas |= vs.get(j).isChecked();
                        }
                        a.gewaehlt = irgendwas;
                    }
                    List<Position> neu = Arbeitsanweisung.positionen(erg);
                    int at = einfuegenBei < 0 || einfuegenBei > liste.positionen.size() ? liste.positionen.size() : einfuegenBei;
                    liste.positionen.addAll(at, neu);
                    if (kopfF != null && kopfF.isChecked()) {
                        if (leer(liste.projekt)) liste.projekt = erg.projekt;
                        if (leer(liste.kunde)) liste.kunde = erg.kunde;
                        if (leer(liste.bauteil)) liste.bauteil = erg.bauteil;
                    }
                    if (schritteF != null && schritteF.isChecked()) {
                        StringBuilder n = new StringBuilder(leer(liste.notiz) ? "" : liste.notiz.trim() + "\n");
                        n.append("Arbeitsschritte:");
                        for (String s : erg.arbeitsschritte) n.append("\n• ").append(s);
                        liste.notiz = n.toString();
                    }
                    int aufAnz = 0;
                    if (todoF != null && todoF.isChecked()) {
                        for (Aufgabe a : erg.aufgaben) liste.aufgaben.add(a.copy());
                        aufAnz = erg.aufgaben.size();
                    }
                    pdfUebernehmen(act, liste, dateiname, fertig);
                    fertig.geaendert();
                    int anz = 0;
                    for (Position x : neu) if (!x.isTitel()) anz++;
                    Toast.makeText(act, anz + " Positionen"
                            + (aufAnz > 0 ? ", " + aufAnz + " Aufgaben" : "")
                            + " übernommen – bitte Mengen prüfen", Toast.LENGTH_LONG).show();
                })
                .setNegativeButton("Abbrechen", null).show();
    }

    /**
     * Neu: alles aus der Arbeitsanweisung kommt in „💡 Vorschläge“ – nichts direkt in die Listen, keine Häkchen-Liste.
     * Nur leere Kopfdaten werden ergänzt. Danach ein kurzer Hinweis, wo die Vorschläge liegen.
     */
    static void getrenntSammeln(Activity act, Arbeitsanweisung.Ergebnis erg, Holzliste liste, String dateiname, Fertig fertig) {
        int vorM = Vorschlaege.anzahlMaterial(liste), vorA = Vorschlaege.anzahlAufgaben(liste);
        Vorschlaege.sammeln(liste, erg);
        if (leer(liste.projekt)) liste.projekt = erg.projekt;
        if (leer(liste.kunde)) liste.kunde = erg.kunde;
        if (leer(liste.bauteil)) liste.bauteil = erg.bauteil;
        pdfUebernehmen(act, liste, dateiname, fertig);
        fertig.geaendert();
        int m = Vorschlaege.anzahlMaterial(liste) - vorM, a = Vorschlaege.anzahlAufgaben(liste) - vorA;
        Runnable neu = fertig::geaendert;
        AlertDialog.Builder b = new AlertDialog.Builder(act).setTitle("📄 Arbeitsanweisung eingelesen")
                .setMessage(m == 0 && a == 0 ? "Darin wurde weder Material noch eine Aufgabe erkannt."
                        : "💡 " + (m > 0 ? m + " Material-" : "") + (m > 0 && a > 0 ? " und " : "") + (a > 0 ? a + " Aufgaben-" : "")
                        + "Vorschläge liegen bereit.\n\nIn deinen Listen hat sich nichts geändert. Wer mag, sucht sich unter "
                        + "„💡 Vorschläge“ (oben im Material bzw. in den Aufgaben) aus, was er braucht – der Rest stört nicht.")
                .setNegativeButton("Später", null);
        if (m > 0) b.setPositiveButton("📦 Material ansehen", (d, w) -> Vorschlaege.zeigen(act, liste, true, neu));
        if (a > 0) b.setNeutralButton("✅ Aufgaben ansehen", (d, w) -> Vorschlaege.zeigen(act, liste, false, neu));
        b.show();
    }

    private static void pdfUebernehmen(Activity act, Holzliste liste, String dateiname, Fertig fertig) {
        File tmp = tempDatei(act, liste);
        if (dateiname != null && tmp.exists()) {
            File ziel = pdfDatei(act, liste);
            ziel.delete();
            if (tmp.renameTo(ziel)) {
                liste.awDatei = dateiname;
                liste.awDatum = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(new Date());
                liste.awItem = quelleItem != null && TeamSync.verknuepft(liste) ? quelleItem : "";
                merke(act, liste, liste.awItem);
                abgleichen(act, liste, fertig); // vom Handy: gleich fürs Team hochladen
            }
        }
        quelleItem = null;
    }

    // ------------------------------------------------------------ PDF im Team: einer liest ein, alle haben sie

    /** Team-Datei, aus der gerade eingelesen wird (null = vom Handy). */
    private static String quelleItem;
    static final String TEAM_ORDNER = "Materialliste/Arbeitsanweisung/";
    private static final java.util.Set<String> laufend = new java.util.HashSet<>();

    /** Welche Team-Datei die PDF auf diesem Handy ist (leer = unbekannt / nur hier eingelesen). */
    private static File merker(Context c, Holzliste liste) {
        return new File(pdfDatei(c, liste).getParentFile(), liste.id + ".item");
    }

    private static String gemerkt(Context c, Holzliste liste) {
        try {
            return new String(java.nio.file.Files.readAllBytes(merker(c, liste).toPath()), "UTF-8").trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static void merke(Context c, Holzliste liste, String itemId) {
        File m = merker(c, liste);
        if (leer(itemId)) { m.delete(); return; }
        try (FileOutputStream out = new FileOutputStream(m)) {
            out.write(itemId.getBytes("UTF-8"));
        } catch (Exception ignored) {}
    }

    private static boolean imTeam(Holzliste liste) {
        return liste != null && TeamSync.verknuepft(liste) && !leer(liste.teamDrive);
    }

    /** Liegt im Team eine (neuere) PDF, die hier noch fehlt? */
    static boolean imTeamZuHolen(Context c, Holzliste liste) {
        return imTeam(liste) && !leer(liste.awDatei) && !leer(liste.awItem)
                && !(pdfDatei(c, liste).exists() && liste.awItem.equals(gemerkt(c, liste)));
    }

    /** Hier eingelesen, aber noch nicht im Team? */
    static boolean insTeamZuLaden(Context c, Holzliste liste) {
        return imTeam(liste) && !leer(liste.awDatei) && leer(liste.awItem) && pdfDatei(c, liste).exists();
    }

    /** PDF hochladen (Ordner „Materialliste/Arbeitsanweisung“ im Team). @return Datei-ID im Team */
    static String hochladen(Context c, Holzliste liste) throws java.io.IOException {
        byte[] daten = java.nio.file.Files.readAllBytes(pdfDatei(c, liste).toPath());
        String name = liste.awDatei.replaceAll("[\\\\/:*?\"<>|#%]", "_").trim();
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) name += ".pdf";
        Graph.Datei d = TeamSync.graph(c).hochladen(liste.teamDrive, liste.teamOrdner, TEAM_ORDNER + name, daten, "application/pdf", null);
        merke(c, liste, d.id);
        return d.id;
    }

    /** PDF aus dem Team aufs Handy holen (für die Ansicht, auch ohne Netz auf der Baustelle). */
    static void herunterladen(Context c, Holzliste liste) throws java.io.IOException {
        byte[] daten = TeamSync.graph(c).laden(liste.teamDrive, liste.awItem);
        File ziel = pdfDatei(c, liste), neu = File.createTempFile(liste.id, ".laden", ziel.getParentFile());
        try (FileOutputStream out = new FileOutputStream(neu)) { out.write(daten); }
        ziel.delete();
        if (!neu.renameTo(ziel)) throw new java.io.IOException("PDF konnte nicht gespeichert werden");
        merke(c, liste, liste.awItem);
    }

    /**
     * Im Hintergrund: selbst eingelesene PDF ins Team hochladen bzw. die PDF eines Kollegen holen.
     * Beim Öffnen der Baustelle aufrufen – ohne Netz passiert nichts, beim nächsten Mal klappt es.
     */
    static void abgleichen(Activity act, Holzliste liste, Fertig fertig) {
        if (liste == null || !TeamsKonto.angemeldet(act) || Glocke.testModus) return;
        if (imTeamZuHolen(act, liste)) { holen(act, liste, false, null); return; }
        if (!insTeamZuLaden(act, liste)) return;
        String schluessel = liste.id + "+";
        synchronized (laufend) { if (!laufend.add(schluessel)) return; }
        Context app = act.getApplicationContext();
        String awDatei = liste.awDatei;
        TeamSync.imHintergrund(() -> hochladen(app, liste), (id, f) -> {
            synchronized (laufend) { laufend.remove(schluessel); }
            if (f != null || id == null || !awDatei.equals(liste.awDatei) || !leer(liste.awItem)) return;
            liste.awItem = id;
            if (!act.isFinishing()) fertig.geaendert();
            else try { Storage.speichern(app, liste); } catch (RuntimeException ignored) {}
        });
    }

    /** PDF aus dem Team holen; sichtbar = mit Warte-Hinweis und Meldung bei Fehler. */
    static void holen(Activity act, Holzliste liste, boolean sichtbar, Runnable danach) {
        String schluessel = liste.id + "-";
        synchronized (laufend) { if (!laufend.add(schluessel) && !sichtbar) return; }
        AlertDialog warte = null;
        if (sichtbar) {
            LinearLayout l = new LinearLayout(act);
            int p = Ui.dp(act, 24);
            l.setPadding(p, p, p, p);
            l.addView(new ProgressBar(act));
            TextView t = Ui.text(act, "  Arbeitsanweisung wird aus dem Team geladen …", 15, Ui.TEXT, false);
            t.setGravity(Gravity.CENTER_VERTICAL);
            l.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            warte = new AlertDialog.Builder(act).setView(l).setCancelable(false).create();
            warte.show();
        }
        AlertDialog w = warte;
        Context app = act.getApplicationContext();
        TeamSync.imHintergrund(() -> { herunterladen(app, liste); return true; }, (ok, f) -> {
            synchronized (laufend) { laufend.remove(schluessel); }
            if (w != null && w.isShowing()) w.dismiss();
            if (act.isFinishing() || !sichtbar) return;
            if (f != null) {
                new AlertDialog.Builder(act).setTitle("📄 " + liste.awDatei)
                        .setMessage("Die Arbeitsanweisung liegt im Team, konnte aber gerade nicht geladen werden:\n"
                                + f.getMessage() + "\n\nMit Netz nochmal antippen.")
                        .setPositiveButton("OK", null).show();
            } else if (danach != null) {
                danach.run();
            }
        });
    }

    // ------------------------------------------------------------ PDF der Baustelle (nur privat in der App)

    /** Hier liegt die zuletzt eingelesene Arbeitsanweisung der Baustelle. */
    static File pdfDatei(Context c, Holzliste liste) {
        File d = new File(c.getFilesDir(), "aw");
        if (!d.exists()) d.mkdirs();
        return new File(d, liste.id + ".pdf");
    }

    private static File tempDatei(Context c, Holzliste liste) {
        return new File(pdfDatei(c, liste).getParentFile(), liste.id + ".neu");
    }

    static boolean hatPdf(Context c, Holzliste liste) {
        return !leer(liste.awDatei) && pdfDatei(c, liste).exists() && !imTeamZuHolen(c, liste);
    }

    private static void kopieren(Context c, Uri von, File nach) {
        try (InputStream in = c.getContentResolver().openInputStream(von); OutputStream out = new FileOutputStream(nach)) {
            if (in == null) return;
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (Exception e) {
            nach.delete(); // ohne Kopie geht der Import trotzdem
        }
    }

    /** Öffnet die gespeicherte PDF in einer PDF-App. */
    static void pdfOeffnen(Activity act, Holzliste liste) {
        try {
            File dir = new File(act.getCacheDir(), "export");
            if (!dir.exists()) dir.mkdirs();
            String name = liste.awDatei.replaceAll("[^A-Za-z0-9ÄÖÜäöüß ._-]", "_");
            if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) name += ".pdf";
            File ziel = new File(dir, name);
            kopieren(act, Uri.fromFile(pdfDatei(act, liste)), ziel);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ExportProvider.uriFor(name), "application/pdf");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(act, "Keine App zum Anzeigen von PDFs gefunden", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(act, "PDF kann nicht geöffnet werden: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    static CheckBox checkbox(Activity act, String titel, String unter, boolean an, boolean fett) {
        CheckBox c = new CheckBox(act);
        CharSequence text = titel;
        if (unter != null && !unter.isEmpty()) {
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(titel + "\n" + unter);
            int s = titel.length() + 1;
            sb.setSpan(new android.text.style.ForegroundColorSpan(Ui.GRAU), s, sb.length(), 0);
            sb.setSpan(new android.text.style.RelativeSizeSpan(0.85f), s, sb.length(), 0);
            text = sb;
        }
        c.setText(text);
        c.setTextSize(fett ? 17 : 15);
        c.setTextColor(Ui.TEXT);
        if (fett) c.setTypeface(Typeface.DEFAULT_BOLD);
        c.setChecked(an);
        c.setPadding(Ui.dp(act, 4), Ui.dp(act, 6), 0, Ui.dp(act, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(act, fett ? 8 : 0);
        c.setLayoutParams(lp);
        return c;
    }

    private static boolean leer(String s) { return s == null || s.trim().isEmpty(); }
}
