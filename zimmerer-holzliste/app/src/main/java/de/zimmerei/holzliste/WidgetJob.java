package de.zimmerei.holzliste;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Holt im Hintergrund alle 30 Minuten (und auf ⟳) Termine und Erwähnungen fürs Widget. */
public class WidgetJob extends JobService {

    static final int REGELMAESSIG = 4711, SOFORT = 4712;
    static final long ABSTAND = 30 * 60 * 1000L;

    @Override
    public boolean onStartJob(JobParameters p) {
        new Thread(() -> {
            try {
                Glocke.abrufen(getApplicationContext()); // aktualisiert danach das Widget
            } finally {
                jobFinished(p, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        return true;
    }

    static void planen(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null || js.getPendingJob(REGELMAESSIG) != null) return;
        js.schedule(new JobInfo.Builder(REGELMAESSIG, new ComponentName(c, WidgetJob.class))
                .setPeriodic(ABSTAND)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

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
    }
}
