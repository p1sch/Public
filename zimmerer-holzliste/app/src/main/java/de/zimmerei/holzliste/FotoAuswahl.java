package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 👥 Baustellen-Fotos auswählen (für Rapport und Doku): alle Fotos aus „Materialliste/Fotos“ im Team der Baustelle
 * plus die, die auf diesem Handy noch aufs Hochladen warten – als Vorschaubilder nach Tagen, neueste zuerst.
 * Antippen = auswählen, lange drücken = groß ansehen. Als Verwaltung (📷 auf der Baustelle) zusätzlich: speichern
 * in die Galerie, als Nachricht in den Team-Chat senden (mit @), löschen – und oben rechts wieder 📷 für die Kamera.
 */
final class FotoAuswahl {
    private FotoAuswahl() {}

    interface Uebernehmen { void fotos(List<File> dateien); }

    static final class Foto {
        String name = "", tag = "", drive = "", id = "";
        File lokal;
        boolean wartet() { return lokal != null; }
    }

    // ---------------------------------------------------------------- Daten

    static List<Foto> liste(android.content.Context c, Holzliste h) throws IOException {
        Map<String, Foto> m = new HashMap<>();
        File[] l = Fotos.warteOrdner(c).listFiles();
        if (l != null) for (File f : l) if (f.getName().startsWith(h.id + Fotos.TRENN)) {
            Foto x = new Foto();
            x.name = f.getName().substring(h.id.length() + Fotos.TRENN.length());
            x.tag = x.name.substring(0, Math.min(10, x.name.length()));
            x.lokal = f;
            m.put(x.name, x);
        }
        if (TeamSync.verknuepft(h) && (TeamsKonto.angemeldet(c) || TeamSync.testGraph != null)) {
            Graph g = TeamSync.graph(c);
            String basis = Fotos.ORDNER.substring(0, Fotos.ORDNER.length() - 1); // „Materialliste/Fotos“
            for (JSONObject tag : g.kinder(h.teamDrive, h.teamOrdner, basis)) {
                if (!tag.has("folder")) continue;
                for (JSONObject d : g.kinder(h.teamDrive, h.teamOrdner, basis + "/" + tag.optString("name"))) {
                    String n = d.optString("name");
                    if (d.has("folder") || !n.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(jpe?g|png|webp|heic)")) continue;
                    if (m.containsKey(n)) continue; // lokal noch da (gerade hochgeladen)
                    Foto x = new Foto();
                    x.name = n; x.tag = tag.optString("name"); x.drive = h.teamDrive; x.id = d.optString("id");
                    m.put(n, x);
                }
            }
        }
        List<Foto> out = new ArrayList<>(m.values());
        out.sort((a, b) -> b.name.compareTo(a.name)); // „2026-12-09_14-32-05.jpg“ – neueste zuerst
        return out;
    }

    static byte[] daten(android.content.Context c, Foto f) throws IOException {
        if (f.wartet()) return Files.readAllBytes(f.lokal.toPath());
        return TeamSync.graph(c).laden(f.drive, f.id);
    }

    private static Bitmap vorschau(android.content.Context c, Foto f, int max) throws IOException {
        byte[] b = f.wartet() ? null : TeamSync.graph(c).vorschau(f.drive, f.id);
        if (b == null || b.length == 0) b = daten(c, f);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(b, 0, b.length, o);
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= max) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        return BitmapFactory.decodeByteArray(b, 0, b.length, o2);
    }

    // ---------------------------------------------------------------- Aktionen der Verwaltung

    static void loeschen(android.content.Context c, Foto f) throws IOException {
        if (f.wartet()) { f.lokal.delete(); return; }
        TeamSync.graph(c).loeschen(f.drive, f.id);
    }

    /** In die Galerie des Handys (Bilder/Materialliste). */
    static void inGalerie(android.content.Context c, Foto f, byte[] daten) throws IOException {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, f.name);
        v.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (android.os.Build.VERSION.SDK_INT >= 29)
            v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/Materialliste");
        android.net.Uri u = c.getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (u == null) throw new IOException("Galerie nicht erreichbar");
        try (java.io.OutputStream o = c.getContentResolver().openOutputStream(u)) {
            if (o == null) throw new IOException("Galerie nicht erreichbar");
            o.write(daten);
        }
    }

    // ---------------------------------------------------------------- Oberfläche

    /** Rapport/Doku: Fotos auswählen und übernehmen. */
    static Dialog zeigen(Activity a, Holzliste h, Uebernehmen ok) { return oeffnen(a, h, ok, null); }

    /** 📷 auf der Baustelle: Fotos ansehen, speichern, senden, löschen – oben rechts wieder 📷 für die Kamera. */
    static Dialog verwalten(Activity a, Holzliste h, Runnable kamera) { return oeffnen(a, h, null, kamera); }

    private static Dialog oeffnen(Activity a, Holzliste h, Uebernehmen ok, Runnable kamera) {
        boolean verwaltung = ok == null;
        Dialog d = new Dialog(a, android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.HINTERGRUND);

        LinearLayout kopf = new LinearLayout(a);
        kopf.setGravity(Gravity.CENTER_VERTICAL);
        kopf.setBackgroundColor(Ui.PRIMAER);
        int p = Ui.dp(a, 16);
        kopf.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), p, Ui.dp(a, 12));
        TextView zu = Ui.text(a, verwaltung ? "←" : "✕", 22, Ui.WEISS, true);
        zu.setGravity(Gravity.CENTER);
        zu.setContentDescription("Schließen");
        zu.setOnClickListener(v -> d.dismiss());
        kopf.addView(zu, new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));
        LinearLayout titel = new LinearLayout(a);
        titel.setOrientation(LinearLayout.VERTICAL);
        titel.addView(Ui.text(a, verwaltung ? "📷 Fotos der Baustelle" : "👥 Baustellen-Fotos", 20, Ui.WEISS, true));
        titel.addView(Ui.text(a, "Antippen = auswählen · lange drücken = groß", 13, Ui.HELL, false));
        kopf.addView(titel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (verwaltung) {
            // gleiche Stelle wie der 📷-Knopf der Baustelle: zweimal tippen = Kamera
            TextView kam = Ui.text(a, "📷", 24, Ui.TEXT, false);
            kam.setGravity(Gravity.CENTER);
            kam.setBackground(Ui.rounded(Ui.SUMME, Ui.LINIE, Ui.dp(a, 12), Ui.dp(a, 1)));
            kam.setContentDescription("Kamera öffnen");
            kam.setOnClickListener(v -> { d.dismiss(); kamera.run(); });
            kopf.addView(kam, new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));
        }
        root.addView(kopf);

        TextView status = Ui.text(a, "Fotos werden geladen …", 15, Ui.GRAU, false);
        status.setPadding(p, p, p, 0);
        root.addView(status);
        LinearLayout inhalt = new LinearLayout(a);
        inhalt.setOrientation(LinearLayout.VERTICAL);
        inhalt.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 4), Ui.dp(a, 10));
        ScrollView sv = new ScrollView(a);
        sv.addView(inhalt);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // unten: Übernehmen (Rapport) bzw. 📷 Foto aufnehmen / Aktionen für die Auswahl (Verwaltung)
        Button nehmen = breit(a, Ui.GRUEN);
        LinearLayout aktionen = new LinearLayout(a);
        Button speichern = klein(a, "⬇  Speichern", Ui.BLAU), senden = klein(a, "💬  Senden", Ui.GRUEN), weg = klein(a, "🗑  Löschen", 0xFFC62828);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, Ui.dp(a, 56), 1);
        lp1.setMarginEnd(Ui.dp(a, 8));
        aktionen.addView(speichern, lp1);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, Ui.dp(a, 56), 1);
        lp2.setMarginEnd(Ui.dp(a, 8));
        aktionen.addView(senden, lp2);
        aktionen.addView(weg, new LinearLayout.LayoutParams(0, Ui.dp(a, 56), 1));
        LinearLayout.LayoutParams ln = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 56));
        ln.setMargins(p, Ui.dp(a, 8), p, p);
        root.addView(nehmen, ln);
        LinearLayout.LayoutParams la = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 56));
        la.setMargins(p, Ui.dp(a, 8), p, p);
        root.addView(aktionen, la);
        d.setContentView(root);
        d.show(); // vor dem Laden – das Ergebnis prüft isShowing()

        Set<Foto> gewaehlt = new LinkedHashSet<>();
        ExecutorService bilder = Executors.newSingleThreadExecutor();
        Handler ui = new Handler(Looper.getMainLooper());
        d.setOnDismissListener(x -> bilder.shutdownNow());
        Runnable zaehlen = () -> {
            int n = gewaehlt.size();
            if (verwaltung) {
                aktionen.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
                nehmen.setVisibility(n > 0 ? View.GONE : View.VISIBLE);
                nehmen.setEnabled(true);
                nehmen.setAlpha(1f);
                nehmen.setText("📷  Foto aufnehmen");
                senden.setAlpha(n == 1 ? 1f : 0.5f);
                status.setText(n == 0 ? status.getTag() == null ? status.getText() : status.getTag().toString()
                        : n + (n == 1 ? " Foto ausgewählt" : " Fotos ausgewählt") + (n > 1 ? " · Senden geht mit einem Foto" : ""));
            } else {
                aktionen.setVisibility(View.GONE);
                nehmen.setEnabled(n > 0);
                nehmen.setAlpha(n > 0 ? 1f : 0.5f);
                nehmen.setText(n == 0 ? "Fotos antippen zum Auswählen" : "✓  " + n + (n == 1 ? " Foto" : " Fotos") + " übernehmen");
            }
        };
        zaehlen.run();

        Runnable[] laden = {null};
        laden[0] = () -> TeamSync.imHintergrund(() -> liste(a, h), (fotos, f) -> {
            if (!d.isShowing()) return;
            inhalt.removeAllViews();
            gewaehlt.clear();
            String text;
            if (f != null && (fotos == null || fotos.isEmpty())) text = "Fotos nicht erreichbar: " + f.getMessage();
            else if (fotos == null || fotos.isEmpty()) text = !TeamSync.verknuepft(h)
                    ? "Diese Baustelle ist mit keinem Team verknüpft – Fotos aus dem 📷-Knopf landen im Team."
                    : verwaltung ? "Noch keine Fotos auf dieser Baustelle.\nUnten oder oben rechts 📷 – los geht's."
                    : "Noch keine Fotos auf dieser Baustelle.\nOben auf der Baustellen-Seite mit 📷 aufnehmen.";
            else text = fotos.size() + (fotos.size() == 1 ? " Foto" : " Fotos") + " im Team unter „Materialliste/Fotos“"
                        + (f != null ? " (Team gerade nicht erreichbar)" : "");
            status.setText(text);
            status.setTag(text);
            zaehlen.run();
            if (fotos == null || fotos.isEmpty()) return;
            int breite = a.getResources().getDisplayMetrics().widthPixels - Ui.dp(a, 14);
            int kachel = breite / 3 - Ui.dp(a, 6);
            String tagAlt = null;
            LinearLayout reihe = null;
            int inReihe = 0;
            for (Foto x : fotos) {
                if (!x.tag.equals(tagAlt)) {
                    tagAlt = x.tag;
                    TextView t = Ui.text(a, tagText(x.tag), 14, Ui.DUNKEL, true);
                    t.setPadding(Ui.dp(a, 4), Ui.dp(a, 14), 0, Ui.dp(a, 6));
                    inhalt.addView(t);
                    reihe = null;
                }
                if (reihe == null || inReihe == 3) {
                    reihe = new LinearLayout(a);
                    inhalt.addView(reihe);
                    inReihe = 0;
                }
                FrameLayout fl = new FrameLayout(a);
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackgroundColor(Ui.LINIE);
                fl.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                TextView haken = Ui.text(a, "✓", 18, Ui.WEISS, true);
                haken.setGravity(Gravity.CENTER);
                haken.setBackground(Ui.rounded(Ui.GRUEN, Ui.WEISS, Ui.dp(a, 15), Ui.dp(a, 2)));
                haken.setVisibility(View.GONE);
                FrameLayout.LayoutParams lh = new FrameLayout.LayoutParams(Ui.dp(a, 30), Ui.dp(a, 30), Gravity.TOP | Gravity.END);
                lh.setMargins(0, Ui.dp(a, 6), Ui.dp(a, 6), 0);
                fl.addView(haken, lh);
                if (x.wartet()) {
                    TextView w = Ui.text(a, "⏳", 14, Ui.TEXT, false);
                    w.setBackground(Ui.rounded(Ui.SUMME, Ui.LINIE, Ui.dp(a, 8), Ui.dp(a, 1)));
                    w.setPadding(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
                    FrameLayout.LayoutParams lw = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
                    lw.setMargins(Ui.dp(a, 6), 0, 0, Ui.dp(a, 6));
                    fl.addView(w, lw);
                }
                fl.setContentDescription("Foto " + x.name);
                fl.setOnClickListener(v -> {
                    boolean an = !gewaehlt.remove(x);
                    if (an) gewaehlt.add(x);
                    haken.setVisibility(an ? View.VISIBLE : View.GONE);
                    iv.setAlpha(an ? 0.75f : 1f);
                    fl.setForeground(an ? Ui.rounded(0, Ui.GRUEN, 0, Ui.dp(a, 4)) : null);
                    zaehlen.run();
                });
                fl.setOnLongClickListener(v -> { gross(a, iv, x); return true; });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(kachel, kachel);
                lp.setMargins(0, 0, Ui.dp(a, 6), Ui.dp(a, 6));
                reihe.addView(fl, lp);
                inReihe++;
                Runnable vorschauLaden = () -> {
                    try {
                        Bitmap b = vorschau(a, x, 360);
                        if (b != null) ui.post(() -> { if (d.isShowing()) iv.setImageBitmap(b); });
                    } catch (IOException | RuntimeException e) { /* bleibt grau */ }
                };
                if (TeamSync.synchron) vorschauLaden.run(); else if (!bilder.isShutdown()) bilder.execute(vorschauLaden);
            }
        });
        laden[0].run();

        nehmen.setOnClickListener(v -> {
            if (verwaltung) { d.dismiss(); kamera.run(); return; }
            nehmen.setEnabled(false);
            nehmen.setText("Wird übernommen …");
            List<Foto> wahl = new ArrayList<>(gewaehlt);
            TeamSync.imHintergrund(() -> herunterladen(a, wahl), (dateien, f) -> {
                if (f != null) {
                    Toast.makeText(a, "Fotos konnten nicht geladen werden: " + f.getMessage(), Toast.LENGTH_LONG).show();
                    zaehlen.run();
                    return;
                }
                d.dismiss();
                ok.fotos(dateien);
                for (File x : dateien) x.delete();
            });
        });

        speichern.setOnClickListener(v -> {
            List<Foto> wahl = new ArrayList<>(gewaehlt);
            if (android.os.Build.VERSION.SDK_INT < 29 && a.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                a.requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 80);
                Toast.makeText(a, "Bitte Zugriff erlauben und nochmal „Speichern“ tippen", Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(a, "⬇ Wird gespeichert …", Toast.LENGTH_SHORT).show();
            TeamSync.imHintergrund(() -> {
                for (Foto x : wahl) inGalerie(a, x, daten(a, x));
                return wahl.size();
            }, (n, f) -> Toast.makeText(a, f != null ? "Speichern fehlgeschlagen: " + f.getMessage()
                    : "⬇ " + n + (n == 1 ? " Foto" : " Fotos") + " in der Galerie gespeichert (Ordner „Materialliste“)", Toast.LENGTH_LONG).show());
        });

        senden.setOnClickListener(v -> {
            if (gewaehlt.size() != 1) {
                Toast.makeText(a, "Zum Senden genau ein Foto auswählen", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!TeamSync.verknuepft(h)) { Toast.makeText(a, "Die Baustelle hat keinen Team-Chat", Toast.LENGTH_SHORT).show(); return; }
            Foto x = gewaehlt.iterator().next();
            TeamSync.imHintergrund(() -> herunterladen(a, java.util.Collections.singletonList(x)), (dateien, f) -> {
                if (f != null) { Toast.makeText(a, "Foto nicht erreichbar: " + f.getMessage(), Toast.LENGTH_LONG).show(); return; }
                d.dismiss();
                // Team-Chat der Baustelle mit dem Foto als Anhang und „@“ in der Eingabe – für Fragen an jemanden
                a.startActivity(new android.content.Intent(a, ChatActivity.class)
                        .putExtra(ChatActivity.EXTRA_TEAM, h.teamId).putExtra(ChatActivity.EXTRA_KANAL, h.teamKanal)
                        .putExtra(ChatActivity.EXTRA_NAME, h.teamName)
                        .putExtra(ChatActivity.EXTRA_ANHANG, dateien.get(0).getPath())
                        .putExtra(ChatActivity.EXTRA_ANHANG_NAME, "Foto_" + x.name));
            });
        });

        weg.setOnClickListener(v -> {
            List<Foto> wahl = new ArrayList<>(gewaehlt);
            int n = wahl.size();
            new android.app.AlertDialog.Builder(a)
                    .setTitle(n == 1 ? "Foto löschen?" : n + " Fotos löschen?")
                    .setMessage("Die Fotos werden auch im Team gelöscht – für alle. (In Teams/SharePoint bleibt der Papierkorb.)")
                    .setPositiveButton("🗑  Löschen", (x, w) -> TeamSync.imHintergrund(() -> {
                        for (Foto f : wahl) loeschen(a, f);
                        return n;
                    }, (r, f) -> {
                        Toast.makeText(a, f != null ? "Löschen fehlgeschlagen: " + f.getMessage()
                                : "🗑 " + n + (n == 1 ? " Foto" : " Fotos") + " gelöscht", Toast.LENGTH_SHORT).show();
                        laden[0].run();
                    }))
                    .setNegativeButton("Abbrechen", null).show();
        });
        return d;
    }

    private static List<File> herunterladen(android.content.Context a, List<Foto> wahl) throws IOException {
        List<File> out = new ArrayList<>();
        File dir = new File(a.getCacheDir(), "export");
        if (!dir.exists()) dir.mkdirs();
        for (Foto x : wahl) {
            File f = new File(dir, "auswahl_" + System.nanoTime() + ".jpg");
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(daten(a, x)); }
            out.add(f);
        }
        return out;
    }

    private static Button breit(Activity a, int farbe) {
        Button b = new Button(a);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(Ui.WEISS);
        b.setBackground(Ui.rounded(farbe, farbe, Ui.dp(a, 12), 0));
        return b;
    }

    private static Button klein(Activity a, String text, int farbe) {
        Button b = new Button(a);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setText(text);
        b.setTextColor(farbe);
        b.setBackground(Ui.rounded(Ui.WEISS, farbe, Ui.dp(a, 12), Ui.dp(a, 2)));
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    /** „2026-12-09“ → „Mittwoch, 09.12.2026“. */
    static String tagText(String tag) {
        try {
            java.util.Date t = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.GERMANY).parse(tag);
            return new java.text.SimpleDateFormat("EEEE, dd.MM.yyyy", java.util.Locale.GERMANY).format(t);
        } catch (java.text.ParseException e) {
            return tag;
        }
    }

    /** Lange drücken: Foto groß ansehen. */
    private static void gross(Activity a, ImageView klein, Foto x) {
        Dialog g = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(0xFF000000);
        iv.setImageDrawable(klein.getDrawable());
        iv.setOnClickListener(v -> g.dismiss());
        g.setContentView(iv);
        g.show();
        TeamSync.imHintergrund(() -> vorschau(a, x, 1600), (b, f) -> { if (b != null && g.isShowing()) iv.setImageBitmap(b); });
    }
}
