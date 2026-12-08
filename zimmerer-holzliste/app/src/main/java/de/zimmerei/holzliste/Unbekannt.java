package de.zimmerei.holzliste;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * Felder, die diese App-Version nicht kennt (z. B. von einer neueren Version oder der Web-App), beim Laden
 * merken und beim Speichern unverändert zurückschreiben – damit ein Handy mit älterer App im Team nichts löscht.
 */
final class Unbekannt {
    private Unbekannt() {}

    static Set<String> keys(String... k) { return new HashSet<>(Arrays.asList(k)); }

    /** Alle Felder aus {@code o}, die nicht in {@code bekannt} stehen – null, wenn es keine gibt. */
    static JSONObject merken(JSONObject o, Set<String> bekannt) {
        if (o == null) return null;
        JSONObject r = null;
        Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (bekannt.contains(k)) continue;
            try {
                if (r == null) r = new JSONObject();
                r.put(k, o.opt(k));
            } catch (JSONException ignored) {}
        }
        return r;
    }

    /** Gemerkte Felder zurückschreiben (nur, was die App nicht selbst geschrieben hat). */
    static void zurueck(JSONObject out, JSONObject extra) throws JSONException {
        if (extra == null) return;
        Iterator<String> it = extra.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (!out.has(k)) out.put(k, extra.opt(k));
        }
    }
}
