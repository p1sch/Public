package de.zimmerei.holzliste;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/**
 * Holt im Hintergrund Termine und Erwähnungen fürs Widget – alle 10 oder 15 Minuten (Einstellung).
 * Android erlaubt regelmäßige Aufgaben erst ab 15 Minuten; deshalb wird nach jedem Abruf der nächste
 * einzeln eingeplant (geht auch mit 10 Minuten). Der 15-Minuten-Takt läuft als Sicherheitsnetz mit,
 * falls eine Runde ausfällt.
 */
public class WidgetJob extends JobService {

    static final int REGELMAESSIG = 4711, SOFORT = 4712, NAECHSTER = 4713;
    static final long MINUTE = 60 * 1000L;

    @Override
    public boolean onStartJob(JobParameters p) {
        Context c = getApplicationContext();
        boolean weiter;
        try { weiter = MaterialWidget.ids(c).length > 0 || Erinnerung.aktiv(c); } catch (Throwable e) { weiter = false; }
        if (!weiter && p.getJobId() != SOFORT) { // kein Widget und keine Erinnerung
            abbrechen(c);
            return false;
        }
        new Thread(() -> {
            try {
                Glocke.abrufen(c); // aktualisiert danach das Widget
            } catch (Throwable e) { // Hintergrund darf die App nie abstürzen lassen
                android.util.Log.e("Materialliste", "WidgetJob", e);
            } finally {
                naechsten(c);
                jobFinished(p, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        return true;
    }

    /** Takt einrichten (beim Anlegen des Widgets, Neustart, Änderung der Einstellung). */
    static void planen(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        if (js.getPendingJob(REGELMAESSIG) == null)
            js.schedule(new JobInfo.Builder(REGELMAESSIG, new ComponentName(c, WidgetJob.class))
                    .setPeriodic(15 * MINUTE, 5 * MINUTE)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build());
        if (js.getPendingJob(NAECHSTER) == null) naechsten(c);
    }

    /** Nächsten Abruf in 10 bzw. 15 Minuten einplanen. */
    static void naechsten(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        long takt = takt(c) * MINUTE;
        js.schedule(new JobInfo.Builder(NAECHSTER, new ComponentName(c, WidgetJob.class))
                .setMinimumLatency(takt)
                .setOverrideDeadline(takt + 2 * MINUTE)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

    /** Minuten bis zum nächsten Abruf: Widget-Takt, bei Erinnerung „alle 20 min“ alle 10 min (damit 20 genau passt). */
    static int takt(Context c) {
        int t = Einstellungen.widgetTakt(c);
        if (Erinnerung.aktiv(c)) t = Math.min(t, Einstellungen.erinnerungTakt(c) == 20 ? 10 : 15);
        return t;
    }

    /** Sofort aktualisieren (⟳ im Widget). */
    static void jetzt(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        js.schedule(new JobInfo.Builder(SOFORT, new ComponentName(c, WidgetJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .build());
    }

    static void abbrechen(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return;
        js.cancel(REGELMAESSIG);
        js.cancel(SOFORT);
        js.cancel(NAECHSTER);
    }
}
