package de.zimmerei.holzliste;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Allgemeine Einstellungen der App (Menü ⋮ → ⚙️ Einstellungen). Alle Standardwerte entsprechen dem bisherigen
 * Verhalten – wer nichts einstellt, merkt keinen Unterschied.
 */
public final class Einstellungen {

    private Einstellungen() {}

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("einstellungen", Context.MODE_PRIVATE);
    }

    private static boolean b(Context c, String k, boolean std) { return prefs(c).getBoolean(k, std); }
    private static String s(Context c, String k, String std) { return prefs(c).getString(k, std); }
    private static double d(Context c, String k, double std) { return prefs(c).getFloat(k, (float) std); }

    static void setze(Context c, String k, boolean v) { prefs(c).edit().putBoolean(k, v).apply(); }
    static void setze(Context c, String k, String v) { prefs(c).edit().putString(k, v == null ? "" : v.trim()).apply(); }
    static void setze(Context c, String k, double v) { prefs(c).edit().putFloat(k, (float) v).apply(); }

    // ---------------------------------------------------------------- Allgemein
    public static final String BEARBEITER = "bearbeiter", FIRMA = "firma", TELEFON = "telefon";
    /** Eigene Telefonnummer (für Rückruf bei Freigaben). */
    public static String telefon(Context c) { return s(c, TELEFON, "").trim(); }

    /** An wen Freigaben zuletzt gingen (Vorschlag für die nächste). */
    public static Graph.Person freigabeAn(Context c) {
        String v = s(c, "freigabe_an", "");
        int i = v.indexOf('|');
        return i <= 0 ? null : new Graph.Person(v.substring(0, i), v.substring(i + 1));
    }

    static void setzeFreigabeAn(Context c, Graph.Person p) { setze(c, "freigabe_an", p == null ? "" : p.id + "|" + p.name); }

    public static String bearbeiter(Context c) { return s(c, BEARBEITER, ""); }
    /** Firmenname – einer für PDF-Briefkopf und Excel (früher getrennt; der Briefkopf hat Vorrang). */
    public static String firma(Context c) {
        String b = RapportDateien.firmaName(c).trim();
        return b.isEmpty() ? s(c, FIRMA, "") : b;
    }

    // ---------------------------------------------------------------- Startseite
    public static final String START_STUNDEN = "start_stunden", START_TEAMS = "start_teams", SORTIERUNG = "sortierung";
    public static final String SORT_GEAENDERT = "geaendert", SORT_NAME = "name", SORT_DATUM = "datum";

    public static boolean startStunden(Context c) { return b(c, START_STUNDEN, true); }
    public static boolean startTeams(Context c) { return b(c, START_TEAMS, true); }
    public static final String START_OUTLOOK = "start_outlook";
    public static boolean startOutlook(Context c) { return b(c, START_OUTLOOK, true); }
    /** Baustellen-Seite: nur genutzte Bereiche groß, leere klein unten (Standard). */
    /** Arbeitsanweisung: Vorschläge getrennt sammeln (💡 Vorschläge) statt Auswahl-Dialog beim Einlesen. */
    public static final String VORSCHLAEGE_GETRENNT = "vorschlaege_getrennt";
    public static boolean vorschlaegeGetrennt(Context c) { return b(c, VORSCHLAEGE_GETRENNT, true); }
    /** Stoppuhr (Kommen/Pause/Gehen live). Aus (Standard): Stunden nach Feierabend in einem Rutsch eintragen. */
    public static final String STOPPUHR = "zeit_stoppuhr";
    public static boolean stoppuhr(Context c) { return b(c, STOPPUHR, false); }
    public static final String KOMPAKT = "baustelle_kompakt";
    public static boolean kompakt(Context c) { return b(c, KOMPAKT, true); }
    public static final String START_CHAT = "start_chat";
    public static boolean startChat(Context c) { return b(c, START_CHAT, true); }
    public static String sortierung(Context c) { return s(c, SORTIERUNG, SORT_GEAENDERT); }

    // ---------------------------------------------------------------- Microsoft Teams
    public static final String TEAMS_AUTO = "teams_auto", TEAMS_BERICHTE_AUTO = "teams_berichte_auto";

    /** Änderungen automatisch im Hintergrund mit dem Team abgleichen (sonst nur über ⟳ in der Baustelle). */
    public static boolean teamsAutomatisch(Context c) { return b(c, TEAMS_AUTO, true); }
    /** Unterschriebene Berichte ohne Nachfrage ins Team legen. */
    public static boolean teamsBerichteAutomatisch(Context c) { return b(c, TEAMS_BERICHTE_AUTO, true); }

    // ---------------------------------------------------------------- 🔔 Glocke
    public static final String GLOCKE = "glocke", GLOCKE_AENDERUNGEN = "glocke_aenderungen",
            GLOCKE_ERWAEHNUNGEN = "glocke_erwaehnungen", GLOCKE_MAILS = "glocke_mails", GLOCKE_ALLE_TEAMS = "glocke_alle_teams",
            GLOCKE_CHATS = "glocke_chats", GLOCKE_MAIL_ERW = "glocke_mail_erw", GLOCKE_TERMINE = "glocke_termine";

    /** Glocke oben auf der Startseite zeigen. Was abgerufen wird (auch fürs Widget), steuern die Schalter darunter. */
    public static boolean glocke(Context c) { return b(c, GLOCKE, true); }
    public static boolean glockeAenderungen(Context c) { return b(c, GLOCKE_AENDERUNGEN, true); }
    public static boolean glockeErwaehnungen(Context c) { return b(c, GLOCKE_ERWAEHNUNGEN, true); }
    public static boolean glockeMails(Context c) { return b(c, GLOCKE_MAILS, true); }
    /** Erwähnungen in den Kanälen aller Teams (nicht nur der Baustellen-Teams). */
    public static boolean glockeAlleTeams(Context c) { return glockeErwaehnungen(c) && b(c, GLOCKE_ALLE_TEAMS, true); }
    /** Erwähnungen in Teams-Chats (Einzel- und Gruppenchats). */
    public static boolean glockeChats(Context c) { return b(c, GLOCKE_CHATS, true); }
    /** E-Mails, in denen man mit @Namen erwähnt wurde. */
    public static boolean glockeMailErwaehnungen(Context c) { return b(c, GLOCKE_MAIL_ERW, true); }
    /** Termine aus dem Outlook-Kalender (Glocke und Widget). */
    public static boolean glockeTermine(Context c) { return b(c, GLOCKE_TERMINE, true); }
    /** Braucht die Glocke zusätzliche Microsoft-Rechte? */
    public static boolean glockeMicrosoft(Context c) {
        return glockeErwaehnungen(c) || glockeMails(c) || glockeChats(c) || glockeMailErwaehnungen(c) || glockeTermine(c);
    }

    public static final String WIDGET_TAKT = "widget_takt";
    /** Widget alle 10 oder 15 Minuten aktualisieren (Android erlaubt regelmäßige Aufgaben ab 15 min; 10 min wird verkettet). */
    public static int widgetTakt(Context c) {
        int m = prefs(c).getInt(WIDGET_TAKT, 15);
        return m <= 10 ? 10 : 15;
    }

    static void setzeWidgetTakt(Context c, int min) { prefs(c).edit().putInt(WIDGET_TAKT, min).apply(); }

    /** 🔁 Erinnerungston, solange Meldungen weder „gesehen“ noch „erledigt“ sind. */
    public static final String ERINNERUNG = "erinnerung", ERINNERUNG_TAKT = "erinnerung_takt", ERINNERUNG_TON = "erinnerung_ton";
    public static boolean erinnerung(Context c) { return b(c, ERINNERUNG, true); }
    /** Alle 15 oder 20 Minuten. */
    public static int erinnerungTakt(Context c) { return prefs(c).getInt(ERINNERUNG_TAKT, 15) >= 20 ? 20 : 15; }
    static void setzeErinnerungTakt(Context c, int min) { prefs(c).edit().putInt(ERINNERUNG_TAKT, min).apply(); }
    /** Ton als content://-Adresse, leer = Standard-Benachrichtigungston. */
    public static String erinnerungTon(Context c) { return prefs(c).getString(ERINNERUNG_TON, ""); }

    // ---------------------------------------------------------------- Eingabe
    public static final String VS_PLATTE = "vs_platte", RESERVE_MATERIAL = "reserve_material",
            WEITER_MATERIAL = "weiter_material", WEITER_WERKZEUG = "weiter_werkzeug", WEITER_AUFGABEN = "weiter_aufgaben";

    public static double verschnittPlatte(Context c) { return d(c, VS_PLATTE, 10); }
    public static double reserveMaterial(Context c) { return d(c, RESERVE_MATERIAL, 0); }
    /** Nach „Speichern“ einer neuen Material-Position gleich die nächste öffnen. */
    public static boolean weiterMaterial(Context c) { return b(c, WEITER_MATERIAL, false); }
    public static boolean weiterWerkzeug(Context c) { return b(c, WEITER_WERKZEUG, true); }
    public static boolean weiterAufgaben(Context c) { return b(c, WEITER_AUFGABEN, true); }

    // ---------------------------------------------------------------- Stunden
    public static final String PAUSEN_HINWEIS = "pausen_hinweis";

    /** Ersetzt durch die Erinnerung „Stunden geschrieben?“ – der alte Pausen-Hinweis ist aus. */
    public static boolean pausenHinweis(Context c) { return false; }

    /** ⏱ „Stunden geschrieben?“ nach Feierabend (Mo–Fr). */
    public static final String STUNDEN_ERINNERUNG = "stunden_erinnerung", STUNDEN_ERINNERUNG_ZEIT = "stunden_erinnerung_zeit";
    public static boolean stundenErinnerung(Context c) { return b(c, STUNDEN_ERINNERUNG, true); }
    /** Uhrzeit in Minuten nach Mitternacht, Standard 17:30. */
    public static int stundenErinnerungZeit(Context c) { return prefs(c).getInt(STUNDEN_ERINNERUNG_ZEIT, 17 * 60 + 30); }
    static void setzeStundenErinnerungZeit(Context c, int min) { prefs(c).edit().putInt(STUNDEN_ERINNERUNG_ZEIT, min).apply(); }

    /** Vorauswahl beim Stunden-Eintragen: Beginn und Ende (Minuten ab Mitternacht). */
    public static final String ZEIT_VON = "zeit_vorauswahl_von", ZEIT_BIS = "zeit_vorauswahl_bis";
    public static int zeitVon(Context c) { return prefs(c).getInt(ZEIT_VON, 7 * 60); }
    public static int zeitBis(Context c) { return prefs(c).getInt(ZEIT_BIS, 16 * 60); }
    public static final String ZEIT_PAUSE = "zeit_vorauswahl_pause";
    public static int zeitPause(Context c) { return prefs(c).getInt(ZEIT_PAUSE, 30); }
    static void setzeZeit(Context c, String key, int min) { prefs(c).edit().putInt(key, min).apply(); }

    // ---------------------------------------------------------------- Excel
    public static final String EXCEL_PREISE = "excel_preise";

    public static boolean excelPreise(Context c) { return b(c, EXCEL_PREISE, true); }

    /** Liste für den Excel-Export: ohne Preise, wenn das so eingestellt ist. */
    public static Holzliste fuerExport(Context c, Holzliste h) {
        if (excelPreise(c)) return h;
        try {
            Holzliste k = Holzliste.fromJson(h.toJson());
            for (Position p : k.positionen) p.preis = null;
            return k;
        } catch (Exception e) {
            return h;
        }
    }

    /** Text oben rechts in der Excel-Liste. */
    public static String excelKopf(Context c) {
        String f = firma(c).trim();
        return f.isEmpty() ? "Erstellt mit Materialliste-App" : f;
    }
}
