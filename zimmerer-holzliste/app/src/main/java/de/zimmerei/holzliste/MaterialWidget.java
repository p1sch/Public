package de.zimmerei.holzliste;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Widget für den Startbildschirm: nächste Termine aus Outlook und Erwähnungen mit dem eigenen Namen aus
 * Teams (Kanäle, Chats) und E-Mails. Daten kommen aus der 🔔 Glocke; aktualisiert wird alle 30 Minuten
 * im Hintergrund ({@link WidgetJob}) und mit ⟳ im Widget.
 */
public class MaterialWidget extends AppWidgetProvider {

    static final String NEU_LADEN = "de.zimmerei.holzliste.WIDGET_NEU_LADEN";

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) mgr.updateAppWidget(id, ansicht(c, id, false));
        WidgetJob.planen(c);
        if (System.currentTimeMillis() - Glocke.gespeichert(c).abgerufen > Einstellungen.widgetTakt(c) * WidgetJob.MINUTE) WidgetJob.jetzt(c);
    }

    @Override
    public void onEnabled(Context c) {
        WidgetJob.planen(c);
        WidgetJob.jetzt(c);
    }

    @Override
    public void onDisabled(Context c) {
        WidgetJob.abbrechen(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if (NEU_LADEN.equals(i.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(c);
            for (int id : ids(c)) mgr.updateAppWidget(id, ansicht(c, id, true));
            WidgetJob.jetzt(c);
        }
    }

    static int[] ids(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, MaterialWidget.class));
    }

    /** Neue Daten da (nach dem Abruf der Glocke): Liste und Kopfzeile neu zeichnen. */
    static void datenGeaendert(Context c) {
        int[] ids = ids(c);
        if (ids.length == 0) return;
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        for (int id : ids) mgr.updateAppWidget(id, ansicht(c, id, false));
        mgr.notifyAppWidgetViewDataChanged(ids, R.id.widget_liste);
    }

    static RemoteViews ansicht(Context c, int id, boolean laedt) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Intent dienst = new Intent(c, WidgetService.class);
        dienst.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        dienst.setData(Uri.parse(dienst.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.widget_liste, dienst);
        v.setEmptyView(R.id.widget_liste, R.id.widget_leer);

        // Antippen eines Eintrags → Termin / Chat / Mail / Baustelle öffnen
        Intent oeffnen = new Intent(c, WidgetOeffnenActivity.class);
        v.setPendingIntentTemplate(R.id.widget_liste, PendingIntent.getActivity(c, 1, oeffnen,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));
        // Kopfzeile → Neuigkeiten in der App
        Intent glocke = new Intent(c, GlockeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.widget_titel, PendingIntent.getActivity(c, 2, glocke,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        // ⟳
        Intent neu = new Intent(c, MaterialWidget.class).setAction(NEU_LADEN);
        v.setOnClickPendingIntent(R.id.widget_neu_laden, PendingIntent.getBroadcast(c, 3, neu,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        int n = Glocke.neu(c);
        v.setTextViewText(R.id.widget_anzahl, n > 0 ? n + " neu" : "");
        Glocke.Stand s = Glocke.gespeichert(c);
        String stand;
        if (laedt) stand = "⟳ wird aktualisiert …";
        else if (!TeamsKonto.angemeldet(c)) stand = "Nicht mit Microsoft verbunden – in der App über „Teams“ anmelden";
        else if (!s.hinweise.isEmpty()) stand = "ℹ " + s.hinweise.get(0);
        else if (s.abgerufen > 0) stand = "Stand " + new SimpleDateFormat("HH:mm", Locale.GERMANY).format(new Date(s.abgerufen)) + " Uhr";
        else stand = "";
        v.setTextViewText(R.id.widget_stand, stand);
        v.setViewVisibility(R.id.widget_stand, stand.isEmpty() ? View.GONE : View.VISIBLE);
        return v;
    }
}
