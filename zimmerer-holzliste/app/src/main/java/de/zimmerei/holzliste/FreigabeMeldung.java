package de.zimmerei.holzliste;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import java.util.List;

/**
 * Benachrichtigungen zu Freigaben:
 * - an den Entscheider: einmal mit Ton, wenn die Anfrage ankommt; ist sie nach 10 Minuten noch offen, eine Erinnerung
 *   (dann wieder alle 10 Minuten). Dazwischen bleibt es still, egal wie oft abgerufen wird. Wegwischen geht.
 *   Für die Erinnerung stellt die App einen Wecker: nach 10 Minuten wird im Kanal nachgesehen, ob schon entschieden ist –
 *   unabhängig vom 15-Minuten-Takt von Android.
 * - an den Anfragenden: sobald entschieden ist (einmal je Entscheidung).
 */
public class FreigabeMeldung extends BroadcastReceiver {

    static final String KANAL_ANFRAGE = "freigabe_anfrage2", KANAL_ALT = "freigabe_anfrage", KANAL_ANTWORT = "freigabe_antwort";
    static final long ERINNERN_MS = 10 * 60_000L;
    static final String PRUEFEN = "de.zimmerei.holzliste.FREIGABE_PRUEFEN";
    static final String AKTION = "de.zimmerei.holzliste.FREIGABE", EXTRA_ID = "id", EXTRA_STATUS = "status";

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("freigabe_meldung", Context.MODE_PRIVATE);
    }

    static int nr(Freigabe f) { return 9000 + Math.abs(f.id.hashCode() % 900); }

    private static boolean darf(Context c) {
        return Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private static NotificationManager nm(Context c) { return c.getSystemService(NotificationManager.class); }

    private static void kanaele(Context c) {
        NotificationManager nm = nm(c);
        if (nm.getNotificationChannel(KANAL_ALT) != null) nm.deleteNotificationChannel(KANAL_ALT); // alter Kanal mit Alarmton
        if (nm.getNotificationChannel(KANAL_ANFRAGE) == null) {
            NotificationChannel k = new NotificationChannel(KANAL_ANFRAGE, "Freigabe-Anfragen an mich", NotificationManager.IMPORTANCE_HIGH);
            k.setDescription("Jemand bittet dich um eine Freigabe – einmal beim Eingang, Erinnerung alle 30 Minuten, solange offen");
            Uri ton = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            k.setSound(ton, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
            k.enableVibration(true);
            k.setVibrationPattern(new long[]{0, 400, 200, 400});
            k.enableLights(true);
            k.setLightColor(0xFFE67E22);
            nm.createNotificationChannel(k);
        }
        if (nm.getNotificationChannel(KANAL_ANTWORT) == null) {
            NotificationChannel k = new NotificationChannel(KANAL_ANTWORT, "Antworten auf meine Freigaben", NotificationManager.IMPORTANCE_HIGH);
            k.setDescription("Der Chef hat über deine Freigabe-Anfrage entschieden");
            k.enableVibration(true);
            k.setVibrationPattern(new long[]{0, 300, 150, 300});
            nm.createNotificationChannel(k);
        }
    }

    /**
     * Nach jedem Abruf: offene Anfragen an mich – beim ersten Mal und dann höchstens alle 30 Minuten;
     * Entscheidungen zu meinen Anfragen – einmal.
     */
    static void melden(Context c, List<Freigabe> liste) {
        if (!darf(c)) return;
        String ich = TeamsKonto.meineId(c);
        if (ich.isEmpty()) return;
        kanaele(c);
        long jetzt = System.currentTimeMillis();
        for (Freigabe roh : liste) {
            Freigabe f = Freigabe.aktuell(c, roh); // gerade hier entschieden, Teams hinkt noch hinterher → nicht noch mal melden
            if (Freigabe.OFFEN.equals(f.status) && ich.equalsIgnoreCase(f.anId)) {
                long zuletzt = prefs(c).getLong("a:" + f.id, 0);
                if (jetzt - zuletzt >= ERINNERN_MS) {
                    prefs(c).edit().putLong("a:" + f.id, jetzt).apply();
                    anfrage(c, f, zuletzt > 0);
                    wecker(c, f);
                }
            } else if (!Freigabe.OFFEN.equals(f.status)) nm(c).cancel(nr(f)); // entschieden (auch auf einem anderen Gerät)
            if (!Freigabe.OFFEN.equals(f.status) && ich.equalsIgnoreCase(f.vonId)) {
                String key = f.id + ":" + f.status + ":" + f.entschiedenAm;
                if (!prefs(c).getBoolean(key, false)) {
                    prefs(c).edit().putBoolean(key, true).apply();
                    antwort(c, f);
                }
            }
        }
    }

    private static PendingIntent oeffnen(Context c, Freigabe f) {
        Intent i = new Intent(c, FreigabenActivity.class).putExtra(FreigabenActivity.EXTRA_ID, f.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, nr(f), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent knopf(Context c, Freigabe f, String status, int rc) {
        Intent i = new Intent(c, FreigabeMeldung.class).setAction(AKTION).putExtra(EXTRA_ID, f.id).putExtra(EXTRA_STATUS, status);
        return PendingIntent.getBroadcast(c, rc, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void anfrage(Context c, Freigabe f, boolean erinnerung) {
        Notification n = new Notification.Builder(c, KANAL_ANFRAGE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setColor(0xFFE67E22)
                .setContentTitle((erinnerung ? "🟠 Noch offen: Freigabe für " : "🟠 Freigabe: ") + f.vonName + (erinnerung ? "" : " fragt an"))
                .setContentText(f.text)
                .setStyle(new Notification.BigTextStyle().bigText(f.text + "\n\n" + f.id + (f.kanalName.isEmpty() ? "" : " · " + f.kanalName)))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setOnlyAlertOnce(true)
                .setContentIntent(oeffnen(c, f))
                .addAction(new Notification.Action.Builder(null, "✅ Ja", knopf(c, f, Freigabe.JA, nr(f) * 10 + 1)).build())
                .addAction(new Notification.Action.Builder(null, "❌ Nein", knopf(c, f, Freigabe.NEIN, nr(f) * 10 + 2)).build())
                .addAction(new Notification.Action.Builder(null, "Mehr …", oeffnen(c, f)).build())
                .build();
        nm(c).notify(nr(f), n);
    }

    static void antwort(Context c, Freigabe f) {
        String titel = Freigabe.statusText(f.status) + " – " + f.entschiedenVon;
        String text = f.text + (f.kommentar.isEmpty() ? "" : "\n💬 " + f.kommentar)
                + (f.telefonEntscheider.isEmpty() ? "" : "\n📞 " + f.telefonEntscheider);
        Notification n = new Notification.Builder(c, KANAL_ANTWORT)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setColor(Freigabe.NEIN.equals(f.status) ? 0xFFC62828 : 0xFF2E7D32)
                .setContentTitle(titel)
                .setContentText(f.text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(oeffnen(c, f))
                .build();
        nm(c).notify(nr(f) + 1000, n);
    }

    /** In 10 Minuten nachsehen, ob die Anfrage noch offen ist (ohne Netz: Stand auf dem Handy). */
    static void wecker(Context c, Freigabe f) {
        try {
            Intent i = new Intent(c, FreigabeMeldung.class).setAction(PRUEFEN).putExtra(EXTRA_ID, f.id);
            PendingIntent pi = PendingIntent.getBroadcast(c, nr(f) * 10 + 5, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            c.getSystemService(android.app.AlarmManager.class).setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP,
                    System.currentTimeMillis() + ERINNERN_MS + 5_000, pi);
        } catch (Exception ignored) {}
    }

    static void pruefen(Context app, String id) {
        Freigabe f = Freigabe.ausArchiv(app, id);
        if (f == null) return;
        List<Freigabe> l = new java.util.ArrayList<>();
        try {
            for (Freigabe x : Freigabe.aus(TeamSync.graph(app).kanalBeitraege(f.team, f.kanal, 50), f.team, f.kanal, f.kanalName)) {
                Freigabe.merken(app, x);
                if (x.id.equals(id)) l.add(x);
            }
        } catch (Exception ignored) {} // offline: Stand auf dem Handy
        if (l.isEmpty()) l.add(Freigabe.ausArchiv(app, id));
        melden(app, l);
    }

    static void entfernen(Context c, Freigabe f) {
        try { nm(c).cancel(nr(f)); } catch (Exception ignored) {}
    }

    /** „✅ Ja“ / „❌ Nein“ direkt aus der Benachrichtigung. */
    @Override
    public void onReceive(Context c, Intent i) {
        if (PRUEFEN.equals(i.getAction())) {
            PendingResult r = goAsync();
            Context app = c.getApplicationContext();
            String id = i.getStringExtra(EXTRA_ID);
            new Thread(() -> { try { if (id != null) pruefen(app, id); } catch (Throwable ignored) {} finally { r.finish(); } }).start();
            return;
        }
        if (!AKTION.equals(i.getAction())) return;
        Freigabe f = Freigabe.ausArchiv(c, i.getStringExtra(EXTRA_ID));
        String status = i.getStringExtra(EXTRA_STATUS);
        if (f == null || status == null) return;
        PendingResult r = goAsync();
        Context app = c.getApplicationContext();
        new Thread(() -> {
            String fehler = null;
            try {
                Freigabe.entscheiden(app, TeamSync.graph(app), f, status, "");
            } catch (Exception e) {
                fehler = e.getMessage();
            }
            String ff = fehler;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                    Toast.makeText(app, ff == null ? Freigabe.statusText(status) + " – " + f.vonName + " wird benachrichtigt" : "Nicht gesendet: " + ff,
                            Toast.LENGTH_LONG).show());
            r.finish();
        }).start();
    }
}
