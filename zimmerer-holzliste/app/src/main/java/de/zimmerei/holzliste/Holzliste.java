package de.zimmerei.holzliste;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Eine komplette Materialliste (Kopfdaten + Positionen). Klassenname aus der Holzliste-Version beibehalten. */
public class Holzliste {

    public String id;
    public String projekt = "";
    public String kunde = "";
    /** Objektadresse (von Hand); leer = aus dem Teamnamen, siehe {@link Objektadresse}. */
    public String adresse = "";
    public String bauteil = "";
    public String datum = "";
    public String bearbeiter = "";
    public String notiz = "";
    /** Eingelesene Arbeitsanweisung: Dateiname und Datum (die PDF selbst liegt privat in der App, siehe AwImport.pdfDatei). */
    public String awDatei = "";
    public String awDatum = "";
    /** Team-Baustelle: die Arbeitsanweisungs-PDF liegt im Team (Datei-ID im Team-Laufwerk) – so hat jeder Zugriff. */
    public String awItem = "";
    public long geaendert;
    /** Stempel-Stand beim Laden (nicht gespeichert) – siehe Stempel.basis. */
    java.util.Map<String, java.util.List<String[]>> stempelBasis;
    /** Microsoft-Teams-Team dieser Baustelle (leer = nicht verknüpft), Standardkanal und dessen Dateiordner. */
    /** 💡 Vorschläge aus der Arbeitsanweisung – noch NICHT in Material/Aufgaben (siehe {@link Vorschlaege}). */
    public final java.util.List<Position> vorschlagMaterial = new java.util.ArrayList<>();
    public final java.util.List<Aufgabe> vorschlagAufgaben = new java.util.ArrayList<>();
    public String teamId = "", teamName = "", teamKanal = "", teamDrive = "", teamOrdner = "";
    public final List<Position> positionen = new ArrayList<>();
    /** Reiter „Werkzeug“: was auf die Baustelle mit muss (zum Abhaken beim Laden). */
    public final List<Werkzeug> werkzeug = new ArrayList<>();

    /** Reiter „Aufgaben“: To-do-Liste (z. B. aus den Positionen der Arbeitsanweisung). */
    public final List<Aufgabe> aufgaben = new ArrayList<>();

    /** Rapporte (Tagesberichte mit Unterschrift), siehe RapportActivity. */
    public final List<Rapport> rapporte = new ArrayList<>();

    public int anzahlErledigt() {
        int n = 0;
        for (Aufgabe a : aufgaben) if (a.erledigt) n++;
        return n;
    }

    public int anzahlEingepackt() {
        int n = 0;
        for (Werkzeug w : werkzeug) if (w.eingepackt) n++;
        return n;
    }

    public double summeVolumen(String typ) {
        double s = 0;
        for (Position p : positionen) if (typ == null || typ.equals(p.typ)) s += p.getVolumen();
        return s;
    }

    public double summeLaufmeter(String typ) {
        double s = 0;
        for (Position p : positionen) if (typ == null || typ.equals(p.typ)) s += p.getLaufmeterGesamt();
        return s;
    }

    public double summeStueck() { return summeStueck(Position.HOLZ); }

    public double summeStueck(String typ) {
        double s = 0;
        for (Position p : positionen) {
            if (!(typ == null ? (p.isHolz() || p.isPlatte()) : typ.equals(p.typ))) continue;
            Double n = p.isPlatte() ? p.getPlattenAnzahl() : (p.isHolz() ? p.stueck : null);
            if (n != null) s += n;
        }
        return s;
    }

    public double summeFlaeche() {
        double s = 0;
        for (Position p : positionen) s += p.getFlaeche();
        return s;
    }

    public double summePlattenFlaecheGesamt() {
        double s = 0;
        for (Position p : positionen) s += p.getPlattenFlaecheGesamt();
        return s;
    }

    /** Summe aller Beträge in € (nur Positionen mit Preis). */
    public double summeBetrag() {
        double s = 0;
        for (Position p : positionen) {
            Double b = p.getBetrag();
            if (b != null) s += b;
        }
        return s;
    }

    public boolean hatPreise() {
        for (Position p : positionen) if (p.getBetrag() != null) return true;
        return false;
    }

    public boolean hatTyp(String typ) {
        for (Position p : positionen) if (typ.equals(p.typ)) return true;
        return false;
    }

    public boolean hatPlatten() {
        for (Position p : positionen) if (p.isPlatte()) return true;
        return false;
    }

    public int anzahlPositionen() {
        int n = 0;
        for (Position p : positionen) if (!p.isTitel()) n++;
        return n;
    }

    /** Laufende Positionsnummer (Abschnitte zählen nicht mit). 0 für Abschnitte. */
    public int posNummer(int index) {
        if (positionen.get(index).isTitel()) return 0;
        int n = 0;
        for (int i = 0; i <= index; i++) if (!positionen.get(i).isTitel()) n++;
        return n;
    }

    /** Zusammenfassung je Holzart + Querschnitt. */
    public Map<String, double[]> zusammenfassung() {
        Map<String, double[]> m = new LinkedHashMap<>();
        for (Position p : positionen) {
            if (p.isTitel()) continue;
            String key = (p.holzart == null || p.holzart.trim().isEmpty()) ? "(ohne Holzart)" : p.holzart.trim();
            double[] v = m.get(key);
            if (v == null) { v = new double[3]; m.put(key, v); }
            v[0] += p.isHolz() && p.stueck != null ? p.stueck : 0;
            v[1] += p.getLaufmeterGesamt();
            v[2] += p.getVolumen();
        }
        return m;
    }

    public String titel() {
        if (projekt != null && !projekt.trim().isEmpty()) return projekt.trim();
        return "Liste ohne Namen";
    }

    /** Felder, die diese Version nicht kennt – werden beim Speichern zurückgeschrieben. */
    JSONObject unbekannt;
    static final java.util.Set<String> BEKANNT = Unbekannt.keys("version", "id", "projekt", "kunde", "adresse", "bauteil",
            "datum", "bearbeiter", "notiz", "awDatei", "awDatum", "awItem", "geaendert", "team", "positionen", "werkzeug", "aufgaben", "rapporte", "vorschlaege");

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("version", 1);
        o.put("id", id);
        o.put("projekt", projekt);
        o.put("kunde", kunde);
        if (adresse != null && !adresse.isEmpty()) o.put("adresse", adresse);
        o.put("bauteil", bauteil);
        o.put("datum", datum);
        o.put("bearbeiter", bearbeiter);
        o.put("notiz", notiz);
        o.put("awDatei", awDatei);
        o.put("awDatum", awDatum);
        if (awItem != null && !awItem.isEmpty()) o.put("awItem", awItem);
        o.put("geaendert", geaendert);
        if (teamId != null && !teamId.isEmpty()) {
            JSONObject t = new JSONObject();
            t.put("id", teamId);
            t.put("name", teamName);
            t.put("kanal", teamKanal);
            t.put("drive", teamDrive);
            t.put("ordner", teamOrdner);
            o.put("team", t);
        }
        JSONArray a = new JSONArray();
        for (Position p : positionen) { JSONObject j = p.toJson(); Stempel.schreiben(j, p.von, p.am); Unbekannt.zurueck(j, p.unbekannt); a.put(j); }
        o.put("positionen", a);
        JSONArray w = new JSONArray();
        for (Werkzeug x : werkzeug) { JSONObject j = x.toJson(); Stempel.schreiben(j, x.von, x.am); Unbekannt.zurueck(j, x.unbekannt); w.put(j); }
        o.put("werkzeug", w);
        JSONArray au = new JSONArray();
        for (Aufgabe x : aufgaben) { JSONObject j = x.toJson(); Stempel.schreiben(j, x.von, x.am); Unbekannt.zurueck(j, x.unbekannt); au.put(j); }
        o.put("aufgaben", au);
        JSONArray ra = new JSONArray();
        for (Rapport x : rapporte) { JSONObject j = x.toJson(); Stempel.schreiben(j, x.von, x.am); Unbekannt.zurueck(j, x.unbekannt); ra.put(j); }
        o.put("rapporte", ra);
        if (!vorschlagMaterial.isEmpty() || !vorschlagAufgaben.isEmpty()) {
            JSONObject v = new JSONObject();
            JSONArray vm = new JSONArray();
            for (Position x : vorschlagMaterial) vm.put(x.toJson());
            JSONArray va = new JSONArray();
            for (Aufgabe x : vorschlagAufgaben) va.put(x.toJson());
            v.put("material", vm);
            v.put("aufgaben", va);
            o.put("vorschlaege", v);
        }
        Unbekannt.zurueck(o, unbekannt);
        return o;
    }

    public static Holzliste fromJson(JSONObject o) {
        Holzliste h = new Holzliste();
        h.unbekannt = Unbekannt.merken(o, BEKANNT);
        h.id = o.optString("id", null);
        h.projekt = o.optString("projekt", "");
        h.kunde = o.optString("kunde", "");
        h.adresse = o.optString("adresse", "");
        h.bauteil = o.optString("bauteil", "");
        h.datum = o.optString("datum", "");
        h.bearbeiter = o.optString("bearbeiter", "");
        h.notiz = o.optString("notiz", "");
        h.awDatei = o.optString("awDatei", "");
        h.awDatum = o.optString("awDatum", "");
        h.awItem = o.optString("awItem", "");
        h.geaendert = o.optLong("geaendert", 0);
        JSONObject t = o.optJSONObject("team");
        if (t != null) {
            h.teamId = t.optString("id", "");
            h.teamName = t.optString("name", "");
            h.teamKanal = t.optString("kanal", "");
            h.teamDrive = t.optString("drive", "");
            h.teamOrdner = t.optString("ordner", "");
        }
        JSONArray a = o.optJSONArray("positionen");
        if (a != null) {
            for (int i = 0; i < a.length(); i++) {
                JSONObject p = a.optJSONObject(i);
                if (p != null) { Position x = Position.fromJson(p); x.unbekannt = Unbekannt.merken(p, Position.BEKANNT); x.von = p.optString("von", ""); x.am = p.optLong("am", 0); h.positionen.add(x); }
            }
        }
        JSONArray w = o.optJSONArray("werkzeug");
        if (w != null) {
            for (int i = 0; i < w.length(); i++) {
                JSONObject x = w.optJSONObject(i);
                if (x != null) { Werkzeug y = Werkzeug.fromJson(x); y.unbekannt = Unbekannt.merken(x, Werkzeug.BEKANNT); y.von = x.optString("von", ""); y.am = x.optLong("am", 0); h.werkzeug.add(y); }
            }
        }
        JSONArray au = o.optJSONArray("aufgaben");
        if (au != null) {
            for (int i = 0; i < au.length(); i++) {
                JSONObject x = au.optJSONObject(i);
                if (x != null) { Aufgabe y = Aufgabe.fromJson(x); y.unbekannt = Unbekannt.merken(x, Aufgabe.BEKANNT); y.von = x.optString("von", ""); y.am = x.optLong("am", 0); h.aufgaben.add(y); }
            }
        }
        JSONArray ra = o.optJSONArray("rapporte");
        if (ra != null) {
            for (int i = 0; i < ra.length(); i++) {
                JSONObject x = ra.optJSONObject(i);
                if (x != null) { Rapport y = Rapport.fromJson(x); y.unbekannt = Unbekannt.merken(x, Rapport.BEKANNT); y.von = x.optString("von", ""); y.am = x.optLong("am", 0); h.rapporte.add(y); }
            }
        }
        JSONObject vo = o.optJSONObject("vorschlaege");
        if (vo != null) {
            JSONArray vm = vo.optJSONArray("material");
            if (vm != null) for (int i = 0; i < vm.length(); i++) { JSONObject x = vm.optJSONObject(i); if (x != null) h.vorschlagMaterial.add(Position.fromJson(x)); }
            JSONArray va = vo.optJSONArray("aufgaben");
            if (va != null) for (int i = 0; i < va.length(); i++) { JSONObject x = va.optJSONObject(i); if (x != null) h.vorschlagAufgaben.add(Aufgabe.fromJson(x)); }
        }
        return h;
    }
}
