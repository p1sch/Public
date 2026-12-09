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
 * Antippen = auswählen, lange drücken = groß ansehen.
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

    // ---------------------------------------------------------------- Oberfläche

    static Dialog zeigen(Activity a, Holzliste h, Uebernehmen ok) {
        Dialog d = new Dialog(a, android.R.style.Theme_Material_Light_NoActionBar);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.HINTERGRUND);

        LinearLayout kopf = new LinearLayout(a);
        kopf.setGravity(Gravity.CENTER_VERTICAL);
        kopf.setBackgroundColor(Ui.PRIMAER);
        int p = Ui.dp(a, 16);
        kopf.setPadding(p, Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12));
        LinearLayout titel = new LinearLayout(a);
        titel.setOrientation(LinearLayout.VERTICAL);
        titel.addView(Ui.text(a, "👥 Baustellen-Fotos", 20, Ui.WEISS, true));
        titel.addView(Ui.text(a, "Antippen = auswählen · lange drücken = groß", 13, Ui.HELL, false));
        kopf.addView(titel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView zu = Ui.text(a, "✕", 22, Ui.WEISS, true);
        zu.setGravity(Gravity.CENTER);
        zu.setOnClickListener(v -> d.dismiss());
        kopf.addView(zu, new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));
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

        Button nehmen = new Button(a);
        nehmen.setAllCaps(false);
        nehmen.setTextSize(17);
        nehmen.setTextColor(Ui.WEISS);
        nehmen.setBackground(Ui.rounded(Ui.GRUEN, Ui.GRUEN, Ui.dp(a, 12), 0));
        nehmen.setEnabled(false);
        nehmen.setText("Fotos antippen zum Auswählen");
        LinearLayout.LayoutParams ln = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 56));
        ln.setMargins(p, Ui.dp(a, 8), p, p);
        root.addView(nehmen, ln);
        d.setContentView(root);
        d.show(); // vor dem Laden – das Ergebnis prüft isShowing()

        Set<Foto> gewaehlt = new LinkedHashSet<>();
        ExecutorService bilder = Executors.newSingleThreadExecutor();
        Handler ui = new Handler(Looper.getMainLooper());
        d.setOnDismissListener(x -> bilder.shutdownNow());
        Runnable zaehlen = () -> {
            int n = gewaehlt.size();
            nehmen.setEnabled(n > 0);
            nehmen.setAlpha(n > 0 ? 1f : 0.5f);
            nehmen.setText(n == 0 ? "Fotos antippen zum Auswählen" : "✓  " + n + (n == 1 ? " Foto" : " Fotos") + " übernehmen");
        };
        zaehlen.run();

        TeamSync.imHintergrund(() -> liste(a, h), (fotos, f) -> {
            if (!d.isShowing()) return;
            if (f != null && (fotos == null || fotos.isEmpty())) { status.setText("Fotos nicht erreichbar: " + f.getMessage()); return; }
            if (fotos == null || fotos.isEmpty()) {
                status.setText(TeamSync.verknuepft(h) ? "Noch keine Fotos auf dieser Baustelle.\nOben auf der Baustellen-Seite mit 📷 aufnehmen."
                        : "Diese Baustelle ist mit keinem Team verknüpft – Fotos aus dem 📷-Knopf landen im Team.");
                return;
            }
            status.setText(fotos.size() + (fotos.size() == 1 ? " Foto" : " Fotos") + (f != null ? " (Team gerade nicht erreichbar)" : ""));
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
                Runnable laden = () -> {
                    try {
                        Bitmap b = vorschau(a, x, 360);
                        if (b != null) ui.post(() -> { if (d.isShowing()) iv.setImageBitmap(b); });
                    } catch (IOException | RuntimeException e) { /* bleibt grau */ }
                };
                if (TeamSync.synchron) laden.run(); else bilder.execute(laden);
            }
        });

        nehmen.setOnClickListener(v -> {
            nehmen.setEnabled(false);
            nehmen.setText("Wird übernommen …");
            List<Foto> wahl = new ArrayList<>(gewaehlt);
            TeamSync.imHintergrund(() -> {
                List<File> out = new ArrayList<>();
                File dir = new File(a.getCacheDir(), "export");
                if (!dir.exists()) dir.mkdirs();
                for (Foto x : wahl) {
                    File f = new File(dir, "auswahl_" + System.nanoTime() + ".jpg");
                    try (FileOutputStream o = new FileOutputStream(f)) { o.write(daten(a, x)); }
                    out.add(f);
                }
                return out;
            }, (dateien, f) -> {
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
        return d;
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
