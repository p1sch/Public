package de.zimmerei.holzliste;

import android.net.Uri;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Objektadresse der Baustelle für den 📍-Knopf (Google Maps). Von Hand in den Kopfdaten eingetragen –
 * sonst aus dem Teamnamen gelesen, z. B. „25-00661 - BV Ahornstr. 11 Eichenau Koder Gerhard“ → „Ahornstr. 11 Eichenau“.
 */
final class Objektadresse {
    private Objektadresse() {}

    private static final Pattern NUMMER = Pattern.compile("^\\s*\\d[\\d/ .]*-?\\d*\\s*[-–:]\\s*");
    private static final Pattern MARKE = Pattern.compile("(?i)(?:^|[\\s\\-–:,(])(?:BV|Bauvorhaben|Baustelle|Objekt)\\b\\.?:?\\s*");
    private static final Pattern ADRESSE = Pattern.compile(
            "(\\p{L}[\\p{L}.\\- ]*?\\s*\\d{1,4}\\s*[a-zA-Z]?\\b(?:\\s*[-/]\\s*\\d{1,4}[a-zA-Z]?\\b)?)"
            + "\\s*,?\\s*(\\d{5}\\s+)?(\\p{Lu}[\\p{L}\\-]+(?:\\s+(?:a\\.|am|an der|bei|i\\.|im)\\s*\\p{Lu}[\\p{L}.\\-]+)?)?");

    /** Typische Straßen-Endungen – ohne „BV“ im Namen muss eins davon dastehen (sonst wäre „Haus 3“ eine Adresse). */
    private static final Pattern STRASSE = Pattern.compile(
            "(?i)(?:str\\.?|straße|strasse|weg|platz|ring|gasse|allee|damm|ufer|steig|anger|leite|graben|markt|chaussee|siedlung)\\s*\\d");

    /** Die Adresse, die der Knopf öffnet – leer, wenn keine bekannt ist. */
    static String von(Holzliste h) {
        if (h.adresse != null && !h.adresse.trim().isEmpty()) return h.adresse.trim();
        String a = aus(h.teamName);
        return a.isEmpty() ? aus(h.projekt) : a;
    }

    /** Adresse aus einem Namen wie „25-00661 - BV Ahornstr. 11 Eichenau Koder Ge…“, leer wenn keine erkennbar. */
    static String aus(String name) {
        if (name == null) return "";
        String s = name.trim();
        Matcher m = MARKE.matcher(s);
        boolean marke = m.find();
        if (marke) s = s.substring(m.end());
        else s = NUMMER.matcher(s).replaceFirst("");
        Matcher a = ADRESSE.matcher(s);
        if (a.find()) {
            // ohne „BV“: nur mit Straßenwort oder Postleitzahl, und keine Zahl aus einem Maß („3x5“) oder „2. BA“
            if (!marke && a.group(2) == null && !STRASSE.matcher(a.group(1)).find()) return "";
            StringBuilder b = new StringBuilder(a.group(1).trim().replaceAll("\\s+", " "));
            if (a.group(2) != null) b.append(", ").append(a.group(2).trim());
            if (a.group(3) != null) b.append(" ").append(a.group(3));
            return b.toString();
        }
        return marke ? s.trim() : "";
    }

    /** Google-Maps-Link (öffnet die Maps-App, sonst den Browser). */
    static Uri karte(String adresse) {
        return Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(adresse));
    }
}
