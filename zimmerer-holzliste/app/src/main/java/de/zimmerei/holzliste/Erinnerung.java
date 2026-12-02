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

import java.util.List;

/**
 * 🔁 Erinnerungston: Solange Meldungen der Glocke weder „gesehen“ noch „erledigt“ sind, klingelt das Handy
 * alle 15 bzw. 20 Minuten mit einer Benachrichtigung. Geprüft wird nach jedem Abruf der Glocke (Hintergrund-Takt).
 */
public class Erinnerung extends BroadcastReceiver {

    static final int ID = 815;
    static final String ALLE_GESEHEN = "de.zimmerei.holzliste.ALLE_GESEHEN";
    static final long MINUTE = 60_000L;

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("erinnerung", Context.MODE_PRIVATE);
    }

    /** Erinnerung eingeschaltet (dann läuft der Hintergrund-Takt auch ohne Widget). */
    static boolean aktiv(Context c) { return Einstellungen.erinnerung(c) && Einstellungen.glocke(c); }

    /** Klingeln? Erst wenn seit dem letzten Ton der Takt um ist (2 Minuten Spielraum, weil Android Hintergrundaufgaben verschiebt). */
    static boolean faellig(long jetzt, long zuletzt, int taktMin) {
        return zuletzt == 0 || jetzt - zuletzt >= taktMin * MINUTE - 2 * MINUTE;
    }

    /** Nach einem Abruf: offene Meldungen → (ggf. mit Ton) benachrichtigen, sonst Benachrichtigung weg. */
    static void pruefen(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (!aktiv(c)) { nm.cancel(ID); return; }
        Glocke.erinnerungAb(c);
        List<Glocke.Eintrag> offen = Glocke.offene(c);
        if (offen.isEmpty()) { nm.cancel(ID); prefs(c).edit().putLong("zuletzt", 0).apply(); return; }
        long jetzt = System.currentTimeMillis();
        if (!faellig(jetzt, prefs(c).getLong("zuletzt", 0), Einstellungen.erinnerungTakt(c))) return;
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        nm.notify(ID, bauen(c, offen, true));
        prefs(c).edit().putLong("zuletzt", jetzt).apply();
    }

    /** Nach „gesehen“ / „erledigt“: Benachrichtigung leise anpassen oder entfernen. */
    static void aktualisieren(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        List<Glocke.Eintrag> offen = Glocke.offene(c);
        if (offen.isEmpty() || !aktiv(c)) { nm.cancel(ID); return; }
        boolean da = false;
        for (android.service.notification.StatusBarNotification s : nm.getActiveNotifications()) if (s.getId() == ID) da = true;
        if (da) nm.notify(ID, bauen(c, offen, false));
    }

    static Notification bauen(Context c, List<Glocke.Eintrag> offen, boolean mitTon) {
        String kanal = kanal(c, mitTon);
        Intent oeffnen = new Intent(c, GlockeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 20, oeffnen, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent gesehen = PendingIntent.getBroadcast(c, 21, new Intent(c, Erinnerung.class).setAction(ALLE_GESEHEN),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.InboxStyle box = new Notification.InboxStyle();
        for (int i = 0; i < Math.min(5, offen.size()); i++) box.addLine(offen.get(i).titel);
        if (offen.size() > 5) box.setSummaryText("+ " + (offen.size() - 5) + " weitere");
        String titel = offen.size() == 1 ? "🔔 1 offene Meldung" : "🔔 " + offen.size() + " offene Meldungen";
        return new Notification.Builder(c, kanal)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(titel)
                .setContentText(offen.get(0).titel)
                .setStyle(box)
                .setNumber(offen.size())
                .setContentIntent(pi)
                .setAutoCancel(false)
                .setOnlyAlertOnce(!mitTon)
                .addAction(new Notification.Action.Builder(null, "👁 Alle gesehen", gesehen).build())
                .build();
    }

    /**
     * Benachrichtigungskanal mit dem gewählten Ton. Android erlaubt keine Tonänderung an einem bestehenden Kanal –
     * deshalb ein Kanal je Ton (alte werden gelöscht).
     */
    static String kanal(Context c, boolean mitTon) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        String ton = Einstellungen.erinnerungTon(c);
        String id = mitTon ? "erinnerung_" + Integer.toHexString(ton.hashCode()) : "erinnerung_leise";
        if (nm.getNotificationChannel(id) == null) {
            NotificationChannel k = new NotificationChannel(id, mitTon ? "Erinnerung an offene Meldungen" : "Erinnerung (leise Aktualisierung)",
                    mitTon ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_LOW);
            k.setDescription("Klingelt alle 15/20 Minuten, solange Meldungen weder gesehen noch erledigt sind");
            if (mitTon) {
                Uri u = ton.isEmpty() ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) : Uri.parse(ton);
                k.setSound(u, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
                k.enableVibration(true);
            } else {
                k.setSound(null, null);
            }
            nm.createNotificationChannel(k);
        }
        if (mitTon) for (NotificationChannel x : nm.getNotificationChannels())
            if (x.getId().startsWith("erinnerung_") && !x.getId().equals(id) && !x.getId().equals("erinnerung_leise")) nm.deleteNotificationChannel(x.getId());
        return id;
    }

    /** „👁 Alle gesehen“ in der Benachrichtigung. */
    @Override
    public void onReceive(Context c, Intent i) {
        if (!ALLE_GESEHEN.equals(i.getAction())) return;
        for (Glocke.Eintrag e : Glocke.offene(c)) Glocke.setzeStatus(c, Glocke.schluessel(e), Glocke.GESEHEN);
        Glocke.statusSpaeterAbgleichen(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(ID);
        try { MaterialWidget.datenGeaendert(c); } catch (Throwable ignored) {}
    }
}
