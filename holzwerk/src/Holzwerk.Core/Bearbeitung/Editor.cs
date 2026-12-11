using System.Globalization;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>
/// Zustand des Zeichenprogramms ohne Oberfläche: Projekt, aktive Zeichnung, Auswahl, Werkzeug,
/// Fang und Rückgängig. Die Oberfläche leitet Maus und Tastatur hierher weiter.
/// </summary>
public sealed class Editor
{
    public Projekt Projekt { get; private set; }
    public Zeichnung Zeichnung { get; private set; }
    public Verlauf Verlauf { get; } = new();
    public HashSet<Guid> Auswahl { get; } = [];
    public Werkzeug? Werkzeug { get; private set; }

    public string AktiveEbene { get; set; } = "Konstruktion";

    /// <summary>Bemaßung, Text und Schraffur landen automatisch auf ihren Ebenen.</summary>
    public bool EbeneAutomatisch { get; set; } = true;

    public FangModi Fangmodi { get; set; } = FangModi.Standard;
    public bool FangAn { get; set; } = true;
    public bool Ortho { get; set; }

    /// <summary>Solange Alt gedrückt ist: nichts fangen (Ortho bleibt).</summary>
    public bool FangPause { get; set; }

    /// <summary>Längen ab dem letzten Punkt auf Vielfache runden (mm), 0 = aus. Gefangene Punkte gehen vor.</summary>
    public double RundeLaenge { get; set; }

    /// <summary>Fangradius der letzten Mausbewegung (mm Naturmaß).</summary>
    public double Toleranz { get; private set; }

    /// <summary>Letzte Mausposition ohne Fang und Ortho.</summary>
    public Vec2 MausRoh { get; private set; }

    /// <summary>Zuletzt gefangener Punkt (für die Anzeige).</summary>
    public FangErgebnis LetzterFang { get; private set; }

    /// <summary>Letzte Mausposition (Naturmaß, nach Fang und Ortho).</summary>
    public Vec2 Maus { get; private set; }

    /// <summary>Zählt jede Modelländerung (auch Rückgängig) – zum Erkennen ungespeicherter Arbeit.</summary>
    public int Version { get; private set; }

    /// <summary>Meldung für die Statuszeile (Fehler, Messergebnis …).</summary>
    public string? Meldung { get; set; }

    /// <summary>Wird nach jeder Änderung am Modell ausgelöst.</summary>
    public event Action? Geaendert;

    /// <summary>Leichtes Ereignis nach Klick und Mausbewegung: Hinweis und Meldung neu anzeigen.</summary>
    public event Action? HinweisGeaendert;

    /// <summary>Wird ausgelöst, wenn das Werkzeug einen Text braucht (Text-Werkzeug): Position → Oberfläche fragt.</summary>
    public event Action<Vec2>? TextGewuenscht;

    public Editor(Projekt p)
    {
        Projekt = p;
        if (p.Zeichnungen.Count == 0) p.Zeichnungen.Add(Zeichnung.Detail("Detail 1"));
        Zeichnung = p.Zeichnungen[0];
        Verlauf.Start(p);
    }

    // ---------- Zeichnungen ----------

    public void Waehle(Zeichnung z)
    {
        if (!Projekt.Zeichnungen.Contains(z)) throw new ArgumentException("Zeichnung gehört nicht zum Projekt.");
        Abbrechen();
        Auswahl.Clear();
        Zeichnung = z;
        if (z.Ebenen.All(e => e.Name != AktiveEbene)) AktiveEbene = z.Ebenen.FirstOrDefault()?.Name ?? "Konstruktion";
        Geaendert?.Invoke();
    }

    public Zeichnung NeueZeichnung(Zeichnung z)
    {
        Projekt.Zeichnungen.Add(z);
        Waehle(z);
        Fertig($"Zeichnung „{z.Name}“ angelegt");
        return z;
    }

    // ---------- Änderungen ----------

    /// <summary>Nach jeder abgeschlossenen Änderung aufrufen: merkt den Zustand für Rückgängig.</summary>
    public void Fertig(string beschreibung)
    {
        Verlauf.Merke(Projekt, beschreibung);
        Version++;
        Geaendert?.Invoke();
    }

    public void Hinzufuegen(Element e, bool merken = true)
    {
        if (EbeneAutomatisch)
        {
            var auto = e switch
            {
                Bemassung => "Bemaßung",
                Text => "Text",
                Schraffur => "Schraffur",
                Raum => "Räume",
                Wand => "Wände",
                Symbol s => s.Ebene,
                Aufbau => "Konstruktion",
                _ => null,
            };
            // Ältere Zeichnungen kennen manche Standardebene noch nicht: dann anlegen
            if (auto is not null && Zeichnung.Ebenen.All(x => x.Name != auto) && Ebene.Standard().FirstOrDefault(x => x.Name == auto) is { } neueEbene)
                Zeichnung.Ebenen.Add(neueEbene);
            e.Ebene =auto is not null && Zeichnung.Ebenen.Any(x => x.Name == auto) ? auto : AktiveEbene;
        }
        else e.Ebene = AktiveEbene;
        Zeichnung.Elemente.Add(e);
        if (merken) Fertig(Beschreibung(e) + " gezeichnet");
    }

    /// <summary>Fremde Elemente (z. B. aus DXF) mit ihren eigenen Ebenen übernehmen, ein Rückgängig-Schritt.</summary>
    public void Importieren(IEnumerable<Ebene> ebenen, IEnumerable<Element> elemente, string beschreibung)
    {
        foreach (var eb in ebenen)
            if (Zeichnung.Ebenen.All(x => x.Name != eb.Name)) Zeichnung.Ebenen.Add(eb);
        Zeichnung.Elemente.AddRange(elemente);
        Fertig(beschreibung);
    }

    /// <summary>Alle importierten DXF-Ebenen samt Inhalt entfernen.</summary>
    public int UnterlageEntfernen()
    {
        static bool Dxf(string name) => name.StartsWith("DXF: ", StringComparison.Ordinal);
        var n = Zeichnung.Elemente.RemoveAll(e => Dxf(e.Ebene));
        var ebenen = Zeichnung.Ebenen.RemoveAll(e => Dxf(e.Name));
        if (Zeichnung.Ebenen.All(e => e.Name != AktiveEbene)) AktiveEbene = Zeichnung.Ebenen.FirstOrDefault()?.Name ?? "Konstruktion";
        Auswahl.Clear();
        if (n > 0 || ebenen > 0) Fertig($"Unterlage entfernt ({n} Elemente)");
        return n;
    }

    /// <summary>Mehrere Elemente als ein Rückgängig-Schritt, mit fester Ebene (oder automatisch, wenn null).</summary>
    public void HinzufuegenMehrere(IEnumerable<(Element e, string? ebene)> elemente, string beschreibung)
    {
        foreach (var (e, ebene) in elemente)
        {
            if (ebene is not null && Zeichnung.Ebenen.Any(x => x.Name == ebene)) { e.Ebene = ebene; Zeichnung.Elemente.Add(e); }
            else Hinzufuegen(e, false);
        }
        Fertig(beschreibung);
    }

    // ---------- Auswahl ohne Werkzeug ----------

    public void AuswahlKlick(Vec2 p, double toleranz, bool umschalten)
    {
        Meldung = null;
        var e = Holzwerk.Core.Zeichnen.Auswahl.Treffer(Zeichnung, p, toleranz);
        if (!umschalten) Auswahl.Clear();
        if (e is not null && !Auswahl.Add(e.Id) && umschalten) Auswahl.Remove(e.Id);
        Geaendert?.Invoke();
    }

    public void AuswahlRahmen(Vec2 a, Vec2 b, bool hinzufuegen)
    {
        if (!hinzufuegen) Auswahl.Clear();
        foreach (var e in Holzwerk.Core.Zeichnen.Auswahl.ImRahmen(Zeichnung, a, b)) Auswahl.Add(e.Id);
        Geaendert?.Invoke();
    }

    public void AllesAuswaehlen()
    {
        foreach (var e in Zeichnung.Elemente.Where(Zeichnung.Bearbeitbar)) Auswahl.Add(e.Id);
        Geaendert?.Invoke();
    }

    /// <summary>
    /// Ohne Werkzeug: liegt p auf einem Griff eines ausgewählten Elements, wird dieser angefasst
    /// (Griff-Werkzeug startet). Rückgabe true = Griff gefunden.
    /// </summary>
    public bool GriffAnfassen(Vec2 p, double toleranz)
    {
        if (Werkzeug is not null || Auswahl.Count == 0) return false;
        if (Griffe.Bei(Zeichnung, Ausgewaehlt(), p, toleranz) is not { } treffer) return false;
        Starte(new GriffWerkzeug(treffer.Element, treffer.Griff));
        return true;
    }

    /// <summary>Von Hand verschobene Maßzahlen der Auswahl wieder automatisch setzen.</summary>
    public void MasstextZuruecksetzen()
    {
        var n = 0;
        foreach (var m in Ausgewaehlt().OfType<Bemassung>().Where(m => m.TextPosition is not null))
        {
            m.TextPosition = null;
            n++;
        }
        if (n > 0) Fertig($"{n} Maßzahl(en) zurückgesetzt");
        else Meldung = "Keine verschobene Maßzahl ausgewählt.";
    }

    /// <summary>Polylinien der Auswahl in Linien und Schichtaufbauten in ihre Einzelteile zerlegen.</summary>
    public void Zerlegen()
    {
        var aufbauten = Ausgewaehlt().OfType<Aufbau>().ToList();
        var polys = Ausgewaehlt().OfType<Polylinie>().ToList();
        foreach (var a in aufbauten)
        {
            var teile = a.Teile(Zeichnung).ToList();
            var i = Zeichnung.Elemente.IndexOf(a);
            Zeichnung.Elemente.RemoveAt(i);
            Zeichnung.Elemente.InsertRange(i, teile);
            Auswahl.Remove(a.Id);
            foreach (var t in teile) Auswahl.Add(t.Id);
        }
        foreach (var p in polys)
        {
            var linien = p.Strecken().Select(s => (Element)new Linie
            {
                A = s.A, B = s.B, Ebene = p.Ebene, Farbe = p.Farbe, Strichstaerke = p.Strichstaerke, Linientyp = p.Linientyp,
            }).ToList();
            var i = Zeichnung.Elemente.IndexOf(p);
            Zeichnung.Elemente.RemoveAt(i);
            Zeichnung.Elemente.InsertRange(i, linien);
            Auswahl.Remove(p.Id);
            foreach (var l in linien) Auswahl.Add(l.Id);
        }
        if (polys.Count + aufbauten.Count > 0) Fertig($"{polys.Count + aufbauten.Count} Element(e) zerlegt");
        else Meldung = "Keine Polylinie und kein Schichtaufbau ausgewählt.";
    }

    public static string Beschreibung(Element e) => e switch
    {
        Linie => "Linie",
        Polylinie p => p.Geschlossen ? "Polygon" : "Polylinie",
        Kreis => "Kreis",
        Bogen => "Bogen",
        Text => "Text",
        Bemassung => "Maß",
        Schraffur => "Schraffur",
        Raum r => $"Raum „{r.Name}“",
        Wand => "Wand",
        Symbol s => Symbol.Name(s.Art),
        Aufbau => "Schichtaufbau",
        _ => "Element",
    };

    public IEnumerable<Element> Ausgewaehlt() => Zeichnung.Elemente.Where(e => Auswahl.Contains(e.Id));

    public void Loeschen()
    {
        var n = Zeichnung.Elemente.RemoveAll(e => Auswahl.Contains(e.Id));
        Auswahl.Clear();
        if (n > 0) Fertig($"{n} Element(e) gelöscht");
    }

    /// <summary>Wendet eine Abbildung auf die Auswahl an (verschieben, drehen, spiegeln) oder kopiert sie.</summary>
    public void Abbilden(Abbildung m, bool kopieren, string beschreibung)
    {
        var alt = Ausgewaehlt().ToList();
        if (alt.Count == 0) return;
        if (kopieren)
        {
            var neu = alt.Select(e => { var k = e.Abgebildet(m); k.Id = Guid.NewGuid(); return k; }).ToList();
            Zeichnung.Elemente.AddRange(neu);
            Auswahl.Clear();
            foreach (var e in neu) Auswahl.Add(e.Id);
        }
        else
        {
            for (var i = 0; i < Zeichnung.Elemente.Count; i++)
                if (Auswahl.Contains(Zeichnung.Elemente[i].Id))
                    Zeichnung.Elemente[i] = Zeichnung.Elemente[i].Abgebildet(m);
        }
        Fertig(beschreibung);
    }

    public void Ersetze(Element alt, IEnumerable<Element> neu, string beschreibung)
    {
        var i = Zeichnung.Elemente.IndexOf(alt);
        if (i < 0) return;
        Zeichnung.Elemente.RemoveAt(i);
        Zeichnung.Elemente.InsertRange(i, neu);
        Auswahl.Remove(alt.Id);
        Fertig(beschreibung);
    }

    /// <summary>Während eines Linienzugs erst den letzten Punkt zurücknehmen, sonst die letzte Änderung.</summary>
    public void Rueckgaengig()
    {
        if (Werkzeug?.SchrittZurueck() == true) { Geaendert?.Invoke(); return; }
        Setze(Verlauf.Rueckgaengig());
    }

    /// <summary>Nach einer Änderung am Raster: kein Rückgängig-Schritt, aber ungespeichert.</summary>
    public void RasterGeaendert()
    {
        Version++;
        Geaendert?.Invoke();
    }

    public void Wiederholen() => Setze(Verlauf.Wiederholen());

    private void Setze(Projekt? p)
    {
        if (p is null) return;
        var id = Zeichnung.Id;
        Werkzeug?.Verwerfen();
        // Das Raster ist eine Einstellung und wird nicht mit zurückgedreht
        foreach (var alt in Projekt.Zeichnungen)
            if (p.Zeichnungen.FirstOrDefault(z => z.Id == alt.Id) is { } neu) neu.Raster = alt.Raster;
        Projekt = p;
        Zeichnung = p.Zeichnungen.FirstOrDefault(z => z.Id == id) ?? p.Zeichnungen.FirstOrDefault() ?? Zeichnung.Detail();
        Auswahl.RemoveWhere(g => Zeichnung.Elemente.All(e => e.Id != g));
        Version++;
        Geaendert?.Invoke();
    }

    /// <summary>Lädt ein anderes Projekt (Öffnen, Neu).</summary>
    public void Lade(Projekt p)
    {
        Abbrechen();
        Projekt = p;
        if (p.Zeichnungen.Count == 0) p.Zeichnungen.Add(Zeichnung.Detail("Detail 1"));
        Zeichnung = p.Zeichnungen[0];
        Auswahl.Clear();
        Verlauf.Start(p);
        Version++;
        Geaendert?.Invoke();
    }

    // ---------- Werkzeuge und Eingabe ----------

    public void Starte(Werkzeug w)
    {
        Werkzeug?.Abbrechen();
        Werkzeug = w;
        w.Editor = this;
        Meldung = null;
        w.Gestartet();
        Geaendert?.Invoke();
    }

    /// <summary>Esc: bricht den laufenden Schritt ab; zweimal Esc beendet das Werkzeug und hebt die Auswahl auf.</summary>
    public void Abbrechen()
    {
        if (Werkzeug is { } w)
        {
            if (!w.Abbrechen()) return; // Werkzeug bleibt aktiv (z. B. nächste Linie)
            Werkzeug = null;
        }
        else Auswahl.Clear();
        Geaendert?.Invoke();
    }

    internal void WerkzeugBeendet()
    {
        Werkzeug = null;
        Geaendert?.Invoke();
    }

    internal void FrageText(Vec2 p) => TextGewuenscht?.Invoke(p);

    /// <summary>Mausbewegung: Fang und Ortho anwenden, Vorschau aktualisieren.</summary>
    public Vec2 Bewege(Vec2 maus, double toleranz)
    {
        Maus = Fange(maus, toleranz);
        Werkzeug?.Bewegung(Maus);
        HinweisGeaendert?.Invoke();
        return Maus;
    }

    public Vec2 Fange(Vec2 maus, double toleranz)
    {
        MausRoh = maus;
        Toleranz = toleranz;
        var w = Werkzeug;
        if (w?.WaehltElement == true)
        {
            // Hier zählt, worauf geklickt wird – Fangen würde auf ein anderes Stück springen
            LetzterFang = new(maus, FangArt.Keiner);
            return maus;
        }
        var bezug = w?.Bezugspunkt;
        var raster = Zeichnung.Raster;
        LetzterFang = FangPause
            ? new(maus, FangArt.Keiner)
            : Fang.Suche(Zeichnung, maus, toleranz, FangAn ? Fangmodi : FangModi.Keine, bezug, raster, w?.FangZusatz);
        var p = LetzterFang.Punkt;
        if (bezug is not Vec2 b) return p;

        if (Ortho)
        {
            var achse = Fang.Winkelfang(b, maus, 90, raster.WinkelGrad);
            var r = (achse - b).Normiert();
            if (LetzterFang.Art == FangArt.AufLinie)
            {
                // Schnittpunkt der Ortho-Richtung mit der Linie, sonst frei auf der Ortho-Richtung
                var strahl = new Strecke(achse - r * (2 * toleranz), achse + r * (2 * toleranz));
                var treffer = Zeichnung.Elemente.Where(Zeichnung.Sichtbar).Concat(w?.FangZusatz ?? [])
                    .Where(e => e.Rahmen(Zeichnung).Erweitert(2 * toleranz).Enthaelt(achse))
                    .SelectMany(e => e.Kurven(Zeichnung)).SelectMany(k => Schnitt.Von(strahl, k))
                    .OrderBy(q => Vec2.Abstand(q, maus)).Select(q => (Vec2?)q).FirstOrDefault();
                LetzterFang = treffer is Vec2 t ? new(t, FangArt.AufLinie) : new(achse, FangArt.Keiner);
                p = LetzterFang.Punkt;
            }
            // Auch ein gefangener Punkt gibt nur sein Maß in der Ortho-Richtung vor
            else p = b + r * Vec2.Skalar(p - b, r);
        }
        if (RundeLaenge > 0 && LetzterFang.Art == FangArt.Keiner && !FangPause && w!.RundetLaengen) p = Gerundet(b, p, w.MasseJeSeite);
        return p;
    }

    private Vec2 Gerundet(Vec2 b, Vec2 p, bool jeSeite)
    {
        double Runde(double v) => Math.Sign(v) * Math.Max(1, Math.Round(Math.Abs(v) / RundeLaenge)) * RundeLaenge;
        var d = p - b;
        if (d.Laenge < 1e-9) return p;
        return jeSeite ? b + new Vec2(Runde(d.X), Runde(d.Y)) : b + d.Normiert() * Runde(d.Laenge);
    }

    /// <summary>
    /// Für „in die Fläche klicken“: der wirkliche Klickpunkt, wenn nur das Raster ihn verschoben hat;
    /// null, wenn ein Punkt oder eine Linie gefangen wurde (dann ist ein Umrisspunkt gemeint).
    /// </summary>
    internal Vec2? FreierPunkt(Vec2 p) => LetzterFang.Art switch
    {
        FangArt.Keiner => p,
        FangArt.Raster => p == Maus ? MausRoh : p,
        _ => null,
    };

    public void Klick(Vec2 maus, double toleranz)
    {
        var p = Fange(maus, toleranz);
        Maus = p;
        Meldung = null;
        Werkzeug?.Klick(p);
        HinweisGeaendert?.Invoke();
    }

    /// <summary>Zahleneingabe aus der Eingabezeile, z. B. "1250", "600;-300", "1200&lt;30" oder "#0;0".</summary>
    public void Eingabe(string text)
    {
        if (Werkzeug is null || string.IsNullOrWhiteSpace(text)) return;
        Meldung = null;
        if (!Werkzeug.Eingabe(text.Trim()))
            Meldung ??= $"Eingabe „{text}“ nicht verstanden. {Werkzeug.Hinweis}";
        Geaendert?.Invoke();
    }

    public void Enter()
    {
        Werkzeug?.Enter();
        Geaendert?.Invoke();
    }

    /// <summary>
    /// Wandelt eine Eingabe in einen Punkt um:
    /// "#x;y" absolut, "dx;dy" relativ zum Bezugspunkt, "länge&lt;winkel" polar,
    /// "länge" in Richtung des Mauszeigers. Rechenausdrücke sind erlaubt.
    /// </summary>
    public Vec2? PunktAus(string text, Vec2? bezug)
    {
        text = text.Replace(" ", "");
        if (text.StartsWith('#') || bezug is null)
        {
            var t = text.TrimStart('#');
            var teile = t.Split(';');
            if (teile.Length == 2 && Ausdruck.Versuche(teile[0], out var x) && Ausdruck.Versuche(teile[1], out var y))
                return new Vec2(x, y);
            return null;
        }
        var b = bezug.Value;
        if (text.Contains(';'))
        {
            var teile = text.TrimStart('@').Split(';');
            if (teile.Length == 2 && Ausdruck.Versuche(teile[0], out var dx) && Ausdruck.Versuche(teile[1], out var dy))
                return b + new Vec2(dx, dy);
            return null;
        }
        if (text.Contains('<'))
        {
            var teile = text.Split('<');
            if (teile.Length == 2 && Ausdruck.Versuche(teile[0], out var l) && Ausdruck.Versuche(teile[1], out var w))
                return b + Vec2.AusWinkel(w * Math.PI / 180, l);
            return null;
        }
        if (Ausdruck.Versuche(text, out var laenge))
        {
            var richtung = Maus - b;
            if (richtung.Laenge < 1e-9) richtung = new Vec2(1, 0);
            if (Ortho) richtung = Fang.Winkelfang(Vec2.Null, richtung, 90, Zeichnung.Raster.WinkelGrad);
            return b + richtung.Normiert() * laenge;
        }
        return null;
    }

    public static string Zahl(double v) => v.ToString("0.##", CultureInfo.GetCultureInfo("de-DE"));
}
