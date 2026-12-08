package de.zimmerei.holzliste;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/** Liefert die Zeilen der Widget-Liste: Termine (nächste zuerst), dann Erwähnungen und neue Team-Stände. */
public class WidgetService extends RemoteViewsService {

    static final int MAX_TERMINE = 6, MAX_ERWAEHNUNGEN = 20;

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Fabrik(getApplicationContext());
    }

    /** Eine Zeile: Überschrift (eintrag == null) oder Eintrag. */
    static final class Zeile {
        final String ueberschrift;
        final Glocke.Eintrag eintrag;

        Zeile(String u, Glocke.Eintrag e) { ueberschrift = u; eintrag = e; }
    }

    /** Was im Widget steht – aus dem zuletzt gespeicherten Stand der Glocke. */
    static List<Zeile> zeilen(Context c) {
        Glocke.Stand s = Glocke.gespeichert(c);
        List<Zeile> out = new ArrayList<>();
        List<Glocke.Eintrag> termine = new ArrayList<>(), erw = new ArrayList<>(), aend = new ArrayList<>(), frei = new ArrayList<>();
        long jetzt = System.currentTimeMillis();
        for (Glocke.Eintrag e : s.eintraege) {
            if (Glocke.ERLEDIGT.equals(Glocke.status(c, e))) continue; // abgehakt
            if (Glocke.TERMIN.equals(e.art) && (e.ende == 0 || e.ende > jetzt)) termine.add(e);
            else if (Glocke.ERWAEHNUNG.equals(e.art)) erw.add(e);
            else if (Glocke.AENDERUNG.equals(e.art)) aend.add(e);
            else if (Glocke.FREIGABE.equals(e.art)) frei.add(e);
        }
        if (!frei.isEmpty()) {
            out.add(new Zeile("🟠  FREIGABEN", null));
            for (Glocke.Eintrag e : frei) out.add(new Zeile(null, e));
        }
        termine.sort((a, b) -> Long.compare(a.zeit, b.zeit));
        if (!termine.isEmpty()) {
            out.add(new Zeile("📅  TERMINE", null));
            for (int i = 0; i < Math.min(MAX_TERMINE, termine.size()); i++) out.add(new Zeile(null, termine.get(i)));
        }
        if (!erw.isEmpty()) {
            out.add(new Zeile("💬  ERWÄHNUNGEN", null));
            for (int i = 0; i < Math.min(MAX_ERWAEHNUNGEN, erw.size()); i++) out.add(new Zeile(null, erw.get(i)));
        }
        if (!aend.isEmpty()) {
            out.add(new Zeile("📋  TEAM-BAUSTELLEN", null));
            for (Glocke.Eintrag e : aend) out.add(new Zeile(null, e));
        }
        return out;
    }

    static final class Fabrik implements RemoteViewsFactory {
        private final Context c;
        private List<Zeile> zeilen = new ArrayList<>();

        Fabrik(Context c) { this.c = c; }

        @Override public void onCreate() { zeilen = zeilen(c); }
        @Override public void onDataSetChanged() { zeilen = zeilen(c); }
        @Override public void onDestroy() {}
        @Override public int getCount() { return zeilen.size(); }
        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public long getItemId(int i) { return i; }
        @Override public boolean hasStableIds() { return false; }

        @Override
        public RemoteViews getViewAt(int i) {
            if (i >= zeilen.size()) return null;
            Zeile z = zeilen.get(i);
            if (z.eintrag == null) {
                RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_abschnitt);
                v.setTextViewText(R.id.abschnitt, z.ueberschrift);
                return v;
            }
            Glocke.Eintrag e = z.eintrag;
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_eintrag);
            v.setTextViewText(R.id.eintrag_titel, e.titel);
            v.setTextViewText(R.id.eintrag_text, e.text);
            v.setViewVisibility(R.id.eintrag_text, e.text.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
            String zeit = Glocke.TERMIN.equals(e.art) ? Glocke.terminZeit(e) : e.zeit > 0 ? GlockeActivity.zeit(e.zeit) : "";
            v.setTextViewText(R.id.eintrag_zeit, zeit);
            v.setViewVisibility(R.id.eintrag_zeit, zeit.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
            Intent fill = new Intent();
            fill.putExtra(WidgetOeffnenActivity.EXTRA_LINK, e.link);
            fill.putExtra(WidgetOeffnenActivity.EXTRA_BAUSTELLE, e.baustelle);
            fill.putExtra(WidgetOeffnenActivity.EXTRA_ART, e.art);
            if (Glocke.FREIGABE.equals(e.art) && e.id != null && e.id.startsWith("fa:"))
                fill.putExtra(WidgetOeffnenActivity.EXTRA_FERTIG, e.id); // Antwort angesehen → Ablauf fertig
            v.setOnClickFillInIntent(R.id.eintrag, fill);
            // 👁 gesehen (= in Bearbeitung, orange) und ✓ erledigt (verschwindet)
            boolean knoepfe = Glocke.abhakbar(e);
            boolean inArbeit = Glocke.GESEHEN.equals(Glocke.status(c, e)); // wie in der Glocke: auch weggewischte Team-Änderungen/Termine
            v.setViewVisibility(R.id.eintrag_gesehen, knoepfe ? android.view.View.VISIBLE : android.view.View.GONE);
            v.setViewVisibility(R.id.eintrag_erledigt, knoepfe ? android.view.View.VISIBLE : android.view.View.GONE);
            v.setInt(R.id.eintrag, "setBackgroundResource", inArbeit ? R.drawable.widget_eintrag_gesehen : R.drawable.widget_eintrag);
            v.setTextViewText(R.id.eintrag_gesehen, inArbeit ? "↺" : "👁");
            if (inArbeit) v.setTextViewText(R.id.eintrag_zeit, "👁 gesehen" + (zeit.isEmpty() ? "" : " · " + zeit));
            if (inArbeit) v.setViewVisibility(R.id.eintrag_zeit, android.view.View.VISIBLE);
            if (knoepfe) {
                String k = Glocke.schluessel(e);
                v.setOnClickFillInIntent(R.id.eintrag_gesehen, new Intent()
                        .putExtra(WidgetOeffnenActivity.EXTRA_AKTION, inArbeit ? "" : Glocke.GESEHEN).putExtra(WidgetOeffnenActivity.EXTRA_SCHLUESSEL, k));
                v.setOnClickFillInIntent(R.id.eintrag_erledigt, new Intent()
                        .putExtra(WidgetOeffnenActivity.EXTRA_AKTION, Glocke.ERLEDIGT).putExtra(WidgetOeffnenActivity.EXTRA_SCHLUESSEL, k));
            }
            return v;
        }
    }
}
