package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.*;

/** ⏱ „Stunden geschrieben?“ nach Feierabend. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StundenErinnerungTest {

    static long am(int jahr, int monat, int tag, int h, int m) {
        Calendar k = Calendar.getInstance();
        k.clear();
        k.set(jahr, monat - 1, tag, h, m);
        return k.getTimeInMillis();
    }

    @Test
    public void naechsterTerminWerktags1730() {
        // Mi 02.12.2026 10:00 → heute 17:30
        assertEquals(am(2026, 12, 2, 17, 30), StundenErinnerung.naechster(am(2026, 12, 2, 10, 0), 17 * 60 + 30));
        // Mi 18:00 → Do 17:30
        assertEquals(am(2026, 12, 3, 17, 30), StundenErinnerung.naechster(am(2026, 12, 2, 18, 0), 17 * 60 + 30));
        // Fr 04.12. 18:00 → Mo 07.12. 17:30 (kein Wochenende)
        assertEquals(am(2026, 12, 7, 17, 30), StundenErinnerung.naechster(am(2026, 12, 4, 18, 0), 17 * 60 + 30));
        // andere Uhrzeit: 17:00
        assertEquals(am(2026, 12, 2, 17, 0), StundenErinnerung.naechster(am(2026, 12, 2, 10, 0), 17 * 60));
    }

    @Test
    public void meldetNurWennEtwasFehlt() {
        long jetzt = am(2026, 12, 2, 17, 30);
        List<Zeiteintrag> l = new ArrayList<>();
        assertTrue(StundenErinnerung.text(l, jetzt).contains("noch keine Stunden"));
        Zeiteintrag z = Zeiten.kommen(l, am(2026, 12, 2, 6, 45), "", "EFH Huber", "Montage", "Max");
        assertTrue(StundenErinnerung.text(l, jetzt).contains("Noch eingestempelt seit 06:45"));
        Zeiten.gehen(l, am(2026, 12, 2, 16, 30));
        assertNull("alles eingetragen → keine Meldung", StundenErinnerung.text(l, jetzt));
        assertNotNull(z);
    }

    @Test
    public void weckerUndBenachrichtigung() {
        Activity c = Robolectric.buildActivity(Activity.class).setup().get();
        Shadows.shadowOf(c.getApplication()).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        StundenErinnerung.planen(c);
        android.app.AlarmManager am = c.getSystemService(android.app.AlarmManager.class);
        assertNotNull("Wecker gestellt", Shadows.shadowOf(am).getNextScheduledAlarm());
        // Alarm kommt, heute noch nichts eingetragen → Benachrichtigung (wenn Werktag) und Wecker für den nächsten Tag
        new StundenErinnerung().onReceive(c, new Intent(StundenErinnerung.ALARM));
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        assertEquals(1, Shadows.shadowOf(nm).getAllNotifications().size());
        assertNotNull(Shadows.shadowOf(am).getNextScheduledAlarm());
        // ausgeschaltet → kein Wecker
        Einstellungen.setze(c, Einstellungen.STUNDEN_ERINNERUNG, false);
        StundenErinnerung.planen(c);
        assertNull(Shadows.shadowOf(am).getNextScheduledAlarm());
        assertFalse("alter Pausen-Hinweis ist ersetzt", Einstellungen.pausenHinweis(c));
    }
}
