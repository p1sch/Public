package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/**
 * Arbeitsanweisung direkt in der App: die PDF Seite für Seite auf Bildschirmbreite, zum Scrollen.
 * Oben die Aktionen (Vorschläge, weitere PDF, in PDF-App öffnen), „🔍“ schaltet auf doppelte Größe.
 * Seiten werden erst beim Hinscrollen gezeichnet, damit auch lange PDFs nicht den Speicher sprengen.
 */
final class AwAnsicht {

    private AwAnsicht() {}

    /** Eine Aktion oben in der Leiste. */
    static final class Aktion {
        final String text; final Runnable tun;
        Aktion(String text, Runnable tun) { this.text = text; this.tun = tun; }
    }

    static Dialog zeigen(Activity act, Holzliste liste, List<Aktion> aktionen) {
        Dialog d = new Dialog(act, android.R.style.Theme_Material_Light_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.HINTERGRUND);

        // ---- Kopf: Dateiname, Datum, Schließen
        LinearLayout kopf = new LinearLayout(act);
        kopf.setGravity(Gravity.CENTER_VERTICAL);
        kopf.setBackgroundColor(Ui.PRIMAER);
        kopf.setPadding(Ui.dp(act, 16), Ui.dp(act, 10), Ui.dp(act, 4), Ui.dp(act, 10));
        LinearLayout titel = new LinearLayout(act);
        titel.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(act, "📄  " + liste.awDatei, 17, Ui.WEISS, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        titel.addView(name);
        TextView unter = Ui.text(act, "Arbeitsanweisung" + (liste.awDatum.isEmpty() ? "" : " · eingelesen am " + liste.awDatum)
                + (liste.awItem == null || liste.awItem.isEmpty() ? "" : " · 👥 im Team"),
                13, Ui.HELL, false);
        titel.addView(unter);
        kopf.addView(titel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView zu = Ui.text(act, "✕", 22, Ui.WEISS, true);
        zu.setGravity(Gravity.CENTER);
        zu.setContentDescription("Schließen");
        zu.setOnClickListener(v -> d.dismiss());
        kopf.addView(zu, new LinearLayout.LayoutParams(Ui.dp(act, 52), Ui.dp(act, 48)));
        root.addView(kopf);

        // ---- Aktionen als Knöpfe (waagrecht scrollbar, falls es viele werden)
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout leiste = new LinearLayout(act);
        leiste.setPadding(Ui.dp(act, 10), Ui.dp(act, 8), Ui.dp(act, 10), Ui.dp(act, 8));
        hs.addView(leiste);
        root.addView(hs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(Ui.divider(act, false));

        // ---- Seiten
        File pdf = AwImport.pdfDatei(act, liste);
        Seiten seiten = Seiten.oeffnen(pdf);
        LinearLayout.LayoutParams lpInhalt = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        if (seiten == null) {
            TextView t = Ui.text(act, "Die PDF lässt sich hier nicht anzeigen.\n\nOben auf „↗ In PDF-App“ tippen, um sie in einer PDF-App zu öffnen.",
                    16, Ui.GRAU, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(act, 24), 0, Ui.dp(act, 24), 0);
            root.addView(t, lpInhalt);
        } else {
            HorizontalScrollView breit = new HorizontalScrollView(act);
            SeitenAdapter ad = new SeitenAdapter(act, seiten);
            // Breite selbst festlegen: normal = Bildschirm, „größer“ = doppelt (dann waagrecht schieben)
            ListView lv = new ListView(act) {
                @Override protected void onMeasure(int w, int h) {
                    int pw = breit.getWidth() > 0 ? breit.getWidth() : act.getResources().getDisplayMetrics().widthPixels;
                    super.onMeasure(MeasureSpec.makeMeasureSpec(ad.gross ? pw * 2 : pw, MeasureSpec.EXACTLY), h);
                }
            };
            lv.setDivider(null);
            lv.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            lv.setClipToPadding(false);
            lv.setPadding(0, Ui.dp(act, 6), 0, Ui.dp(act, 24));
            lv.setAdapter(ad);
            breit.addView(lv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(breit, lpInhalt);
            leiste.addView(knopf(act, "🔍 Größer", null));
            TextView zoom = (TextView) leiste.getChildAt(leiste.getChildCount() - 1);
            zoom.setOnClickListener(v -> {
                ad.gross = !ad.gross;
                zoom.setText(ad.gross ? "🔍 Kleiner" : "🔍 Größer");
                lv.requestLayout(); // alte Bilder bleiben gestreckt stehen, bis die neue Größe gezeichnet ist
                ad.notifyDataSetChanged();
                if (!ad.gross) breit.scrollTo(0, 0);
            });
            d.setOnDismissListener(x -> seiten.schliessen(ad));
        }
        for (Aktion a : aktionen) {
            leiste.addView(knopf(act, a.text, v -> { d.dismiss(); a.tun.run(); }));
        }
        leiste.addView(knopf(act, "↗ In PDF-App", v -> AwImport.pdfOeffnen(act, liste)));

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        d.show();
        return d;
    }

    private static TextView knopf(Activity act, String text, View.OnClickListener klick) {
        TextView t = Ui.text(act, text, 15, Ui.PRIMAER, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(Ui.dp(act, 14), 0, Ui.dp(act, 14), 0);
        t.setMinHeight(Ui.dp(act, 44));
        t.setBackground(Ui.rounded(Ui.WEISS, Ui.HELL, Ui.dp(act, 22), Ui.dp(act, 1)));
        if (klick != null) t.setOnClickListener(klick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(act, 44));
        lp.setMarginEnd(Ui.dp(act, 8));
        t.setLayoutParams(lp);
        return t;
    }

    /** Geöffnete PDF – null, wenn sie fehlt oder das Gerät sie nicht zeichnen kann. */
    private static final class Seiten {
        final ParcelFileDescriptor fd; final PdfRenderer r; final int anzahl;
        /** Höhe/Breite je Seite – damit der Platz schon vor dem Zeichnen stimmt (kein Springen beim Scrollen). */
        final float[] verhaeltnis;
        /** Gezeichnet wird nacheinander in einem eigenen Faden – PdfRenderer kann immer nur eine Seite. */
        final java.util.concurrent.ExecutorService faden = java.util.concurrent.Executors.newSingleThreadExecutor();
        volatile boolean zu;

        private Seiten(ParcelFileDescriptor fd, PdfRenderer r) {
            this.fd = fd; this.r = r; this.anzahl = r.getPageCount();
            verhaeltnis = new float[anzahl];
            for (int i = 0; i < anzahl; i++) {
                try (PdfRenderer.Page p = r.openPage(i)) { verhaeltnis[i] = (float) p.getHeight() / Math.max(1, p.getWidth()); }
                catch (Throwable e) { verhaeltnis[i] = 1.414f; }
            }
        }

        static Seiten oeffnen(File f) {
            if (f == null || !f.exists()) return null;
            ParcelFileDescriptor fd = null;
            try {
                fd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
                PdfRenderer r = new PdfRenderer(fd);
                if (r.getPageCount() == 0) { r.close(); fd.close(); return null; }
                return new Seiten(fd, r);
            } catch (Throwable e) {
                try { if (fd != null) fd.close(); } catch (Exception ignored) {}
                return null;
            }
        }

        /** Seite in der gewünschten Breite zeichnen (weißer Grund – PDF-Seiten sind sonst durchsichtig). */
        synchronized Bitmap zeichnen(int i, int breite) {
            if (zu) return null;
            try (PdfRenderer.Page p = r.openPage(i)) {
                int hoehe = Math.max(1, Math.round(breite * verhaeltnis[i]));
                Bitmap b = Bitmap.createBitmap(breite, hoehe, Bitmap.Config.ARGB_8888);
                b.eraseColor(Color.WHITE);
                p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return b;
            } catch (Throwable e) { // auch zu wenig Speicher: Seite bleibt dann weiß
                return null;
            }
        }

        void schliessen(SeitenAdapter ad) {
            faden.shutdownNow();
            synchronized (this) {
                zu = true;
                ad.cache.evictAll();
                try { r.close(); } catch (Throwable ignored) {}
                try { fd.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static final class SeitenAdapter extends BaseAdapter {
        final Activity act; final Seiten s;
        boolean gross;
        /** Nur ein paar gezeichnete Seiten im Speicher halten. */
        final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>(
                (int) Math.min(64L * 1024, Runtime.getRuntime().maxMemory() / 1024 / 4)) {
            @Override protected int sizeOf(Integer k, Bitmap b) { return b.getByteCount() / 1024; }
        };
        /** Seiten, die gerade gezeichnet werden (Nummer → Breite). */
        final java.util.Map<Integer, Integer> inArbeit = new java.util.HashMap<>();

        SeitenAdapter(Activity act, Seiten s) { this.act = act; this.s = s; }

        @Override public int getCount() { return s.anzahl; }
        @Override public Object getItem(int i) { return i; }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View alt, ViewGroup parent) {
            LinearLayout box;
            TextView nr;
            ImageView bild;
            if (alt instanceof LinearLayout) {
                box = (LinearLayout) alt;
                nr = (TextView) box.getChildAt(0);
                bild = (ImageView) box.getChildAt(1);
            } else {
                box = new LinearLayout(act);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(Ui.dp(act, 10), Ui.dp(act, 6), Ui.dp(act, 10), Ui.dp(act, 6));
                nr = Ui.text(act, "", 12, Ui.GRAU, true);
                nr.setPadding(Ui.dp(act, 4), 0, 0, Ui.dp(act, 4));
                box.addView(nr);
                bild = new ImageView(act);
                bild.setScaleType(ImageView.ScaleType.FIT_XY);
                int rand = Ui.dp(act, 1);
                bild.setPadding(rand, rand, rand, rand);
                bild.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(act, 4), rand));
                bild.setElevation(Ui.dp(act, 2));
                box.addView(bild, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            }
            nr.setText("SEITE " + (i + 1) + " VON " + s.anzahl);
            int platz = parent.getWidth() - Ui.dp(act, 20);
            if (platz <= 0) platz = act.getResources().getDisplayMetrics().widthPixels * (gross ? 2 : 1) - Ui.dp(act, 20);
            // Platz für die Seite gleich richtig reservieren
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bild.getLayoutParams();
            lp.height = Math.round(platz * s.verhaeltnis[i]);
            bild.setLayoutParams(lp);
            int breite = Math.min(platz, 1800); // scharf genug, ohne riesige Bilder (wird auf den Platz gestreckt)
            bild.setTag(i);
            bild.setContentDescription("Seite " + (i + 1) + " von " + s.anzahl);
            Bitmap b = cache.get(i);
            if (b != null && b.getWidth() == breite) { bild.setImageBitmap(b); return box; }
            bild.setImageBitmap(b); // alte Größe vorübergehend, sonst weiß
            Integer laeuft = inArbeit.get(i);
            if (laeuft == null || laeuft != breite) {
                inArbeit.put(i, breite);
                final int seite = i, w = breite;
                try {
                    s.faden.execute(() -> {
                        Bitmap neu = s.zeichnen(seite, w);
                        act.runOnUiThread(() -> {
                            inArbeit.remove(seite);
                            if (neu == null || s.zu) return;
                            cache.put(seite, neu);
                            notifyDataSetChanged();
                        });
                    });
                } catch (java.util.concurrent.RejectedExecutionException ignored) {}
            }
            return box;
        }
    }
}
