package de.zimmerei.holzliste;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/**
 * ⏱ „Stunden geschrieben?“ – nach Feierabend (Standard 17:30, Mo–Fr) eine Benachrichtigung, aber nur wenn etwas fehlt:
 * noch eingestempelt, oder heute noch gar nichts eingetragen.
 */
public class StundenErinnerung extends BroadcastReceiver {

    static final String ALARM = "de.zimmerei.holzliste.STUNDEN_ERINNERUNG";
    static final int ID = 816;
    static final String KANAL = "stunden";

    /** Nächster Termin: heute zur eingestellten Uhrzeit, sonst der nächste Werktag (Mo–Fr). */
    static long naechster(long jetzt, int minuten) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(jetzt);
        k.set(Calendar.HOUR_OF_DAY, minuten / 60);
        k.set(Calendar.MINUTE, minuten % 60);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= jetzt) k.add(Calendar.DAY_OF_MONTH, 1);
        while (k.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || k.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
            k.add(Calendar.DAY_OF_MONTH, 1);
        return k.getTimeInMillis();
    }

    private static PendingIntent pi(Context c) {
        return PendingIntent.getBroadcast(c, 30, new Intent(c, StundenErinnerung.class).setAction(ALARM),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Wecker stellen (beim Öffnen der App, nach Neustart, nach Änderung der Einstellung). */
    static void planen(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        am.cancel(pi(c));
        if (!Einstellungen.stundenErinnerung(c)) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, naechster(System.currentTimeMillis(), Einstellungen.stundenErinnerungZeit(c)), pi(c));
    }

    /** Text der Benachrichtigung, oder null wenn alles passt. */
    static String text(List<Zeiteintrag> alle, long jetzt) {
        Zeiteintrag lauf = Zeiten.laufend(alle);
        if (lauf != null) return "Noch eingestempelt seit " + Zeiten.uhr(lauf.start) + " – Feierabend? Antippen zum Ausstempeln.";
        long t0 = Zeiten.tagesStart(jetzt);
        if (Zeiten.zeitraum(alle, t0, Zeiten.plusTage(t0, 1), null).isEmpty())
            return "Heute sind noch keine Stunden eingetragen – antippen und nachtragen.";
        return null;
    }

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) { planen(c); return; }
        if (!ALARM.equals(a)) return;
        try {
            if (Einstellungen.stundenErinnerung(c)) melden(c, text(Zeiten.alle(c), System.currentTimeMillis()));
        } finally {
            planen(c); // nächster Werktag
        }
    }

    static void melden(Context c, String text) {
        if (text == null) return;
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (nm.getNotificationChannel(KANAL) == null) {
            NotificationChannel k = new NotificationChannel(KANAL, "Stunden geschrieben?", NotificationManager.IMPORTANCE_DEFAULT);
            k.setDescription("Erinnerung nach Feierabend, wenn noch eingestempelt oder nichts eingetragen ist");
            nm.createNotificationChannel(k);
        }
        PendingIntent oeffnen = PendingIntent.getActivity(c, 31,
                new Intent(c, ZeitActivity.class).putExtra(ZeitActivity.EXTRA_EINTRAGEN, Zeiten.laufend(Zeiten.alle(c)) == null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, KANAL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("⏱ Stunden geschrieben?")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(oeffnen)
                .setAutoCancel(true)
                .build();
        nm.notify(ID, n);
    }
}
