using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>
/// Ein Zeichen- oder Bearbeitungswerkzeug. Bekommt gefangene Punkte (Klick), Mausbewegungen
/// und Eingaben aus der Eingabezeile; zeigt eine Vorschau.
/// </summary>
public abstract class Werkzeug
{
    public Editor Editor { get; internal set; } = null!;
    protected Zeichnung Z => Editor.Zeichnung;
    protected Vec2 Aktuell { get; set; }

    public abstract string Name { get; }

    /// <summary>Aufforderung für den aktuellen Schritt (Statuszeile).</summary>
    public abstract string Hinweis { get; }

    /// <summary>Letzter gesetzter Punkt: Bezug für relative Eingaben, Ortho und Lot.</summary>
    public virtual Vec2? Bezugspunkt => null;

    public virtual IEnumerable<Element> Vorschau => [];

    /// <summary>Zusätzliche Elemente, auf die gefangen werden darf (z. B. die halb fertige Polylinie).</summary>
    public virtual IEnumerable<Element>? FangZusatz => null;

    /// <summary>Das Werkzeug will ein Element angeklickt haben: Klicks nicht auf Fangpunkte ziehen.</summary>
    public virtual bool WaehltElement => false;

    /// <summary>„Runde Längen“ gelten ab dem Bezugspunkt …</summary>
    public virtual bool RundetLaengen => true;

    /// <summary>… und zwar je Seite (Rechteck) statt entlang der Richtung.</summary>
    public virtual bool MasseJeSeite => false;

    /// <summary>Rechte Maustaste schließt den laufenden Zug ab (sonst zeigt sie das Menü).</summary>
    public virtual bool RechtsklickFertig => false;

    /// <summary>Maße am Mauszeiger.</summary>
    public virtual string? Fahne
    {
        get
        {
            if (Bezugspunkt is not Vec2 b || !RundetLaengen) return null;
            var d = Aktuell - b;
            if (d.Laenge < 1e-6) return null;
            if (MasseJeSeite) return $"{Editor.Zahl(Math.Abs(d.X))} × {Mm(Math.Abs(d.Y))}";
            var grad = (Math.Round(d.Winkel * 180 / Math.PI, 1) + 360) % 360;
            return $"{Mm(d.Laenge)}   {Editor.Zahl(grad)}°";
        }
    }

    public virtual void Gestartet() { }
    public abstract void Klick(Vec2 p);
    public virtual void Bewegung(Vec2 p) => Aktuell = p;

    /// <summary>Eingabe aus der Eingabezeile. Standard: als Punkt deuten.</summary>
    public virtual bool Eingabe(string text)
    {
        var p = Editor.PunktAus(text, Bezugspunkt);
        if (p is null) return false;
        Aktuell = p.Value;
        Klick(p.Value);
        return true;
    }

    public virtual void Enter() { }

    /// <summary>Esc. Rückgabe true = Werkzeug beendet; false = nur der laufende Schritt wurde abgebrochen.</summary>
    public virtual bool Abbrechen() => true;

    /// <summary>Angefangenes wegwerfen, ohne am Projekt etwas zu ändern (vor Rückgängig/Wiederholen).</summary>
    public virtual void Verwerfen() => Abbrechen();

    /// <summary>Strg+Z im laufenden Zug: letzten Punkt zurücknehmen. false = es gab keinen.</summary>
    public virtual bool SchrittZurueck() => false;

    protected static bool OhneLetzten(List<Vec2> punkte)
    {
        if (punkte.Count == 0) return false;
        punkte.RemoveAt(punkte.Count - 1);
        return true;
    }

    protected void Beenden() => Editor.WerkzeugBeendet();

    protected static string Mm(double v) => Editor.Zahl(v) + " mm";
}

// ===================================================================== Zeichnen

public sealed class LinienWerkzeug : Werkzeug
{
    private Vec2? _start;
    private bool _gezeichnet;
    public override bool RechtsklickFertig => _start is not null;

    public override bool SchrittZurueck()
    {
        if (_start is null || _gezeichnet) return false;
        _start = null;
        return true;
    }

    public override string Name => "Linie";
    public override string Hinweis => _start is null
        ? "Linie: Anfangspunkt klicken oder #x;y eingeben"
        : $"Linie: Endpunkt klicken oder Länge / dx;dy / Länge<Winkel eingeben (aktuell {Mm(Vec2.Abstand(_start.Value, Aktuell))}) – Esc: neu ansetzen";
    public override Vec2? Bezugspunkt => _start;
    public override IEnumerable<Element> Vorschau => _start is Vec2 s ? [new Linie { A = s, B = Aktuell }] : [];

    public override void Klick(Vec2 p)
    {
        if (_start is Vec2 s && Vec2.Abstand(s, p) > 1e-6)
        {
            Editor.Hinzufuegen(new Linie { A = s, B = p });
            _gezeichnet = true;
        }
        else if (_start is null) _gezeichnet = false;
        _start = p; // Linienzug: weiter vom Endpunkt
    }

    public override void Enter() => _start = null;
    public override bool Abbrechen()
    {
        if (_start is null) return true;
        _start = null;
        return false;
    }
}

public sealed class PolylinienWerkzeug : Werkzeug
{
    private readonly List<Vec2> _punkte = [];
    public override string Name => "Polylinie";
    public override bool RechtsklickFertig => _punkte.Count > 0;
    public override bool SchrittZurueck() => OhneLetzten(_punkte);
    public override void Verwerfen() => _punkte.Clear();
    public override string Hinweis => _punkte.Count == 0
        ? "Polylinie: ersten Punkt klicken"
        : "Polylinie: nächster Punkt / Länge / dx;dy – Enter: fertig, „s“: schließen, Klick auf Startpunkt schließt";
    public override Vec2? Bezugspunkt => _punkte.Count > 0 ? _punkte[^1] : null;

    public override IEnumerable<Element> Vorschau =>
        _punkte.Count == 0 ? [] : [new Polylinie { Punkte = [.. _punkte, Aktuell] }];

    public override IEnumerable<Element>? FangZusatz =>
        _punkte.Count > 1 ? [new Polylinie { Punkte = [.. _punkte] }] : null;

    public override void Klick(Vec2 p)
    {
        if (_punkte.Count >= 3 && Vec2.Abstand(p, _punkte[0]) < 1e-6) { Abschliessen(true); return; }
        if (_punkte.Count > 0 && Vec2.Abstand(p, _punkte[^1]) < 1e-6) return;
        _punkte.Add(p);
    }

    public override bool Eingabe(string text)
    {
        if (text.Equals("s", StringComparison.OrdinalIgnoreCase) || text.Equals("c", StringComparison.OrdinalIgnoreCase))
        {
            Abschliessen(true);
            return true;
        }
        return base.Eingabe(text);
    }

    private void Abschliessen(bool geschlossen)
    {
        if (_punkte.Count >= 2)
            Editor.Hinzufuegen(new Polylinie { Punkte = [.. _punkte], Geschlossen = geschlossen && _punkte.Count >= 3 });
        _punkte.Clear();
    }

    public override void Enter() => Abschliessen(false);
    public override bool Abbrechen()
    {
        if (_punkte.Count == 0) return true;
        Abschliessen(false);
        return false;
    }
}

public sealed class RechteckWerkzeug : Werkzeug
{
    private Vec2? _a;
    public override string Name => "Rechteck";
    public override bool MasseJeSeite => true;
    public override string Hinweis => _a is null
        ? "Rechteck: erste Ecke klicken"
        : $"Rechteck: gegenüberliegende Ecke klicken oder Breite;Höhe eingeben ({Mm(Math.Abs(Aktuell.X - _a.Value.X))} × {Mm(Math.Abs(Aktuell.Y - _a.Value.Y))})";
    public override Vec2? Bezugspunkt => _a;
    public override IEnumerable<Element> Vorschau => _a is Vec2 a ? [Polylinie.Rechteck(a, Aktuell)] : [];

    public override void Klick(Vec2 p)
    {
        if (_a is not Vec2 a) { _a = p; return; }
        if (Math.Abs(p.X - a.X) < 1e-6 || Math.Abs(p.Y - a.Y) < 1e-6) { Editor.Meldung = "Rechteck hat keine Fläche."; return; }
        Editor.Hinzufuegen(Polylinie.Rechteck(a, p));
        _a = null;
    }

    public override bool Abbrechen()
    {
        if (_a is null) return true;
        _a = null;
        return false;
    }
}

public sealed class KreisWerkzeug : Werkzeug
{
    private Vec2? _m;
    public override string Name => "Kreis";
    public override string Hinweis => _m is null ? "Kreis: Mittelpunkt klicken" : $"Kreis: Radius eingeben oder Punkt klicken (r = {Mm(Vec2.Abstand(_m.Value, Aktuell))})";
    public override Vec2? Bezugspunkt => _m;
    public override IEnumerable<Element> Vorschau => _m is Vec2 m ? [new Kreis { Mitte = m, Radius = Vec2.Abstand(m, Aktuell) }] : [];

    public override void Klick(Vec2 p)
    {
        if (_m is not Vec2 m) { _m = p; return; }
        Setze(m, Vec2.Abstand(m, p));
    }

    public override bool Eingabe(string text)
    {
        if (_m is Vec2 m && Ausdruck.Versuche(text, out var r)) { Setze(m, r); return true; }
        return base.Eingabe(text);
    }

    private void Setze(Vec2 m, double r)
    {
        if (r < 1e-6) { Editor.Meldung = "Radius muss größer 0 sein."; return; }
        Editor.Hinzufuegen(new Kreis { Mitte = m, Radius = r });
        _m = null;
    }

    public override bool Abbrechen()
    {
        if (_m is null) return true;
        _m = null;
        return false;
    }
}

public sealed class BogenWerkzeug : Werkzeug
{
    private readonly List<Vec2> _p = [];
    public override string Name => "Bogen";
    public override string Hinweis => _p.Count switch
    {
        0 => "Bogen: Startpunkt klicken",
        1 => "Bogen: Punkt auf dem Bogen klicken",
        _ => "Bogen: Endpunkt klicken",
    };
    public override Vec2? Bezugspunkt => _p.Count > 0 ? _p[^1] : null;

    public override IEnumerable<Element> Vorschau => _p.Count switch
    {
        1 => [new Linie { A = _p[0], B = Aktuell }],
        2 when Bogen.DurchDreiPunkte(_p[0], _p[1], Aktuell) is { } b => [b],
        _ => [],
    };

    public override void Klick(Vec2 p)
    {
        _p.Add(p);
        if (_p.Count < 3) return;
        if (Bogen.DurchDreiPunkte(_p[0], _p[1], _p[2]) is { } b) Editor.Hinzufuegen(b);
        else Editor.Meldung = "Die drei Punkte liegen auf einer Geraden.";
        _p.Clear();
    }

    public override bool Abbrechen()
    {
        if (_p.Count == 0) return true;
        _p.Clear();
        return false;
    }
}

public sealed class TextWerkzeug : Werkzeug
{
    public double Hoehe { get; set; } = 3.5;
    public double WinkelGrad { get; set; }
    public TextAusrichtung Ausrichtung { get; set; } = TextAusrichtung.Links;
    public override string Name => "Text";
    public override string Hinweis => $"Text: Position klicken (Höhe {Editor.Zahl(Hoehe)} mm auf dem Papier)";

    public override IEnumerable<Element> Vorschau =>
        [new Text { Position = Aktuell, Inhalt = "Text", Hoehe = Hoehe, WinkelGrad = WinkelGrad, Ausrichtung = Ausrichtung }];

    public override void Klick(Vec2 p) => Editor.FrageText(p);

    /// <summary>Von der Oberfläche aufgerufen, wenn der Text eingegeben wurde.</summary>
    public void Setze(Vec2 p, string inhalt)
    {
        if (string.IsNullOrWhiteSpace(inhalt)) return;
        Editor.Hinzufuegen(new Text { Position = p, Inhalt = inhalt.Replace("\r", ""), Hoehe = Hoehe, WinkelGrad = WinkelGrad, Ausrichtung = Ausrichtung });
    }
}

public enum MassArt { Automatisch, Horizontal, Vertikal, Ausgerichtet }

/// <summary>Bemaßung mit anschließender Maßkette: nach dem ersten Maß setzt jeder Klick das nächste Kettenmaß.</summary>
public sealed class MassWerkzeug : Werkzeug
{
    private Vec2? _p1, _p2;
    private Bemassung? _letztes;
    public MassArt Art { get; set; } = MassArt.Automatisch;
    public override string Name => "Bemaßung";
    public override bool RundetLaengen => false;

    public override string Hinweis =>
        _letztes is not null ? "Maßkette: nächsten Punkt klicken – Esc: Kette beenden"
        : _p1 is null ? $"Bemaßung ({Art}): ersten Punkt klicken"
        : _p2 is null ? "Bemaßung: zweiten Punkt klicken"
        : "Bemaßung: Lage der Maßlinie klicken oder Abstand eingeben";

    public override Vec2? Bezugspunkt => _letztes?.P2 ?? _p2 ?? _p1;

    private Bemassung Erzeuge(Vec2 a, Vec2 b, Vec2 lage)
    {
        var r = Art switch
        {
            MassArt.Horizontal => BemassungsRichtung.Horizontal,
            MassArt.Vertikal => BemassungsRichtung.Vertikal,
            MassArt.Ausgerichtet => BemassungsRichtung.Ausgerichtet,
            _ => AutoRichtung(a, b, lage),
        };
        return new Bemassung { P1 = a, P2 = b, Lage = lage, Richtung = r };
    }

    /// <summary>Liegt die Maßlinie ober- oder unterhalb der Punkte: waagrechtes Maß; links/rechts daneben: senkrechtes.</summary>
    public static BemassungsRichtung AutoRichtung(Vec2 a, Vec2 b, Vec2 lage)
    {
        var r = Rahmen.Aus(a, b);
        if (Math.Abs(a.Y - b.Y) < 1e-9) return BemassungsRichtung.Horizontal;
        if (Math.Abs(a.X - b.X) < 1e-9) return BemassungsRichtung.Vertikal;
        var aussenY = lage.Y > r.MaxY || lage.Y < r.MinY;
        var aussenX = lage.X > r.MaxX || lage.X < r.MinX;
        if (aussenX && !aussenY) return BemassungsRichtung.Vertikal;
        return BemassungsRichtung.Horizontal;
    }

    public override IEnumerable<Element> Vorschau
    {
        get
        {
            if (_letztes is { } l)
                return [new Bemassung { P1 = l.P2, P2 = Aktuell, Lage = l.Lage, Richtung = l.Richtung }];
            if (_p1 is Vec2 a && _p2 is Vec2 b) return [Erzeuge(a, b, Aktuell)];
            if (_p1 is Vec2 c) return [new Linie { A = c, B = Aktuell, Ebene = "Hilfslinien" }];
            return [];
        }
    }

    public override void Klick(Vec2 p)
    {
        if (_letztes is { } l)
        {
            if (Vec2.Abstand(l.P2, p) < 1e-6) return;
            var k = new Bemassung { P1 = l.P2, P2 = p, Lage = l.Lage, Richtung = l.Richtung };
            Editor.Hinzufuegen(k);
            _letztes = k;
            return;
        }
        if (_p1 is null) { _p1 = p; return; }
        if (_p2 is null)
        {
            if (Vec2.Abstand(_p1.Value, p) < 1e-6) return;
            _p2 = p;
            return;
        }
        var m = Erzeuge(_p1.Value, _p2.Value, p);
        Editor.Hinzufuegen(m);
        _letztes = m;
        _p1 = _p2 = null;
    }

    public override bool Eingabe(string text)
    {
        // Abstand der Maßlinie, Seite nach Mausposition
        if (_p1 is Vec2 a && _p2 is Vec2 b && _letztes is null && Ausdruck.Versuche(text, out var abstand))
        {
            var vorschau = Erzeuge(a, b, Aktuell);
            var n = vorschau.MassRichtung().Senkrecht();
            var seite = Math.Sign(Vec2.Skalar(Aktuell - a, n));
            if (seite == 0) seite = 1;
            Klick(a + n * (abstand * seite));
            return true;
        }
        return base.Eingabe(text);
    }

    public override bool Abbrechen()
    {
        if (_letztes is null && _p1 is null) return true;
        _letztes = null;
        _p1 = _p2 = null;
        return false;
    }
}

public sealed class SchraffurWerkzeug : Werkzeug
{
    private readonly List<Vec2> _punkte = [];
    public Muster Muster { get; set; } = Muster.Diagonal;
    public double Abstand { get; set; } = 2;
    public double? WinkelGrad { get; set; }
    public string? Farbe { get; set; }
    public override string Name => "Schraffur";
    public override bool RechtsklickFertig => _punkte.Count > 0;
    public override bool SchrittZurueck() => OhneLetzten(_punkte);
    public override string Hinweis => _punkte.Count == 0
        ? $"Schraffur ({Muster}): in eine geschlossene Fläche klicken oder Umriss Punkt für Punkt klicken"
        : "Schraffur: weitere Umrisspunkte – Enter: fertig";
    public override Vec2? Bezugspunkt => _punkte.Count > 0 ? _punkte[^1] : null;

    public override IEnumerable<Element> Vorschau =>
        _punkte.Count == 0 ? [] : [new Polylinie { Punkte = [.. _punkte, Aktuell], Geschlossen = _punkte.Count > 1, Ebene = "Hilfslinien" }];

    public override void Klick(Vec2 p)
    {
        if (_punkte.Count == 0 && Editor.FreierPunkt(p) is Vec2 frei && UmrissBei(frei) is { } umriss)
        {
            Setze(umriss);
            return;
        }
        if (_punkte.Count >= 3 && Vec2.Abstand(p, _punkte[0]) < 1e-6) { Enter(); return; }
        _punkte.Add(p);
    }

    /// <summary>Kleinste geschlossene Kontur (Polylinie, Kreis, Schraffurumriss), die p enthält.</summary>
    public List<Vec2>? UmrissBei(Vec2 p) => Konturen.Bei(Z, p);

    private void Setze(List<Vec2> umriss)
    {
        Editor.Hinzufuegen(new Schraffur { Umriss = umriss, Muster = Muster, Abstand = Abstand, WinkelGrad = WinkelGrad, Farbe = Farbe });
        _punkte.Clear();
    }

    public override void Enter()
    {
        if (_punkte.Count >= 3) Setze([.. _punkte]);
        else _punkte.Clear();
    }

    public override bool Abbrechen()
    {
        if (_punkte.Count == 0) return true;
        _punkte.Clear();
        return false;
    }
}

/// <summary>Kantholz im Querschnitt: Rechteck b/h mit Hirnholzkreuz, Einfügepunkt unten links.</summary>
public sealed class KantholzWerkzeug : Werkzeug
{
    public double Breite { get; set; } = 80;
    public double Hoehe { get; set; } = 200;
    public override string Name => "Kantholz";
    public override string Hinweis => $"Kantholz {Editor.Zahl(Breite)}/{Editor.Zahl(Hoehe)}: Einfügepunkt (unten links) klicken – Maß ändern mit b;h, z. B. 60;160";

    private (Polylinie, Schraffur) Teile(Vec2 p)
    {
        var r = Polylinie.Rechteck(p, p + new Vec2(Breite, Hoehe));
        return (r, new Schraffur { Umriss = [.. r.Punkte], Muster = Muster.Hirnholz });
    }

    public override IEnumerable<Element> Vorschau { get { var (r, s) = Teile(Aktuell); return [r, s]; } }

    public override void Klick(Vec2 p)
    {
        var (r, s) = Teile(p);
        Editor.HinzufuegenMehrere([(r, "Holz"), (s, "Holz")], $"Kantholz {Editor.Zahl(Breite)}/{Editor.Zahl(Hoehe)}");
    }

    public override bool Eingabe(string text)
    {
        var t = text.Replace('/', ';').Replace('x', ';');
        var teile = t.Split(';');
        if (teile.Length == 2 && Ausdruck.Versuche(teile[0], out var b) && Ausdruck.Versuche(teile[1], out var h) && b > 0 && h > 0)
        {
            Breite = b;
            Hoehe = h;
            return true;
        }
        if (text.StartsWith('#')) return base.Eingabe(text);
        Editor.Meldung = "Kantholz: Maß als Breite;Höhe eingeben, z. B. 80;200 (oder #x;y für den Einfügepunkt).";
        return false;
    }
}

// ===================================================================== Bearbeiten

public abstract class AuswahlWerkzeug : Werkzeug
{
    public override void Gestartet()
    {
        if (Editor.Auswahl.Count == 0)
        {
            Editor.Meldung = $"{Name}: zuerst Elemente auswählen (anklicken oder mit Rahmen aufziehen).";
            Beenden();
        }
    }

    protected IEnumerable<Element> Abgebildet(Abbildung m) => Editor.Ausgewaehlt().Select(e => e.Abgebildet(m));
}

public sealed class VerschiebenWerkzeug(bool kopieren) : AuswahlWerkzeug
{
    private Vec2? _basis;
    public bool Kopieren { get; } = kopieren;
    public override string Name => Kopieren ? "Kopieren" : "Verschieben";
    public override string Hinweis => _basis is null
        ? $"{Name}: Basispunkt klicken"
        : $"{Name}: Zielpunkt klicken oder dx;dy / Länge eingeben" + (Kopieren ? " – mehrfach möglich, Esc beendet" : "");
    public override Vec2? Bezugspunkt => _basis;
    public override IEnumerable<Element> Vorschau => _basis is Vec2 b ? Abgebildet(Abbildung.Verschiebung(Aktuell - b)) : [];

    public override void Klick(Vec2 p)
    {
        if (_basis is not Vec2 b) { _basis = p; return; }
        var m = Abbildung.Verschiebung(p - b);
        if (Kopieren)
        {
            var neu = Editor.Ausgewaehlt().Select(e => { var k = e.Abgebildet(m); k.Id = Guid.NewGuid(); return k; }).ToList();
            Z.Elemente.AddRange(neu);
            Editor.Fertig($"{neu.Count} Element(e) kopiert");
        }
        else
        {
            Editor.Abbilden(m, false, "Verschoben");
            Beenden();
        }
    }
}

public sealed class DrehenWerkzeug(bool kopieren) : AuswahlWerkzeug
{
    private Vec2? _zentrum;
    public bool Kopieren { get; } = kopieren;
    public override string Name => Kopieren ? "Drehen (Kopie)" : "Drehen";
    public override string Hinweis => _zentrum is null
        ? $"{Name}: Drehpunkt klicken"
        : $"{Name}: Winkel in Grad eingeben (gegen den Uhrzeigersinn) oder Richtung klicken ({Editor.Zahl(Winkel(Aktuell))}°)";
    public override Vec2? Bezugspunkt => _zentrum;
    public override IEnumerable<Element> Vorschau =>
        _zentrum is Vec2 z ? Abgebildet(Abbildung.Drehung(z, Winkel(Aktuell) * Math.PI / 180)) : [];

    private double Winkel(Vec2 p) => _zentrum is Vec2 z && Vec2.Abstand(z, p) > 1e-9 ? (p - z).Winkel * 180 / Math.PI : 0;

    public override void Klick(Vec2 p)
    {
        if (_zentrum is null) { _zentrum = p; return; }
        Drehe(Winkel(p));
    }

    public override bool Eingabe(string text)
    {
        if (_zentrum is not null && Ausdruck.Versuche(text, out var w)) { Drehe(w); return true; }
        return base.Eingabe(text);
    }

    private void Drehe(double grad)
    {
        Editor.Abbilden(Abbildung.Drehung(_zentrum!.Value, grad * Math.PI / 180), Kopieren, $"Um {Editor.Zahl(grad)}° gedreht");
        Beenden();
    }
}

public sealed class SpiegelnWerkzeug(bool kopieren) : AuswahlWerkzeug
{
    private Vec2? _a;
    public bool Kopieren { get; } = kopieren;
    public override string Name => Kopieren ? "Spiegeln (Kopie)" : "Spiegeln";
    public override string Hinweis => _a is null ? $"{Name}: ersten Punkt der Spiegelachse klicken" : $"{Name}: zweiten Punkt der Spiegelachse klicken";
    public override Vec2? Bezugspunkt => _a;
    public override IEnumerable<Element> Vorschau =>
        _a is Vec2 a && Vec2.Abstand(a, Aktuell) > 1e-9
            ? [.. Abgebildet(Abbildung.Spiegelung(a, Aktuell)), new Linie { A = a, B = Aktuell, Ebene = "Achsen" }]
            : [];

    public override void Klick(Vec2 p)
    {
        if (_a is not Vec2 a) { _a = p; return; }
        if (Vec2.Abstand(a, p) < 1e-9) return;
        Editor.Abbilden(Abbildung.Spiegelung(a, p), Kopieren, "Gespiegelt");
        Beenden();
    }
}

/// <summary>Parallele (Versatz) zu Linie, Polylinie, Kreis oder Bogen.</summary>
public sealed class ParalleleWerkzeug : Werkzeug
{
    private Element? _vorlage;
    public double Abstand { get; set; } = 100;
    public override string Name => "Parallele";
    public override bool WaehltElement => true;
    public override string Hinweis => _vorlage is null
        ? $"Parallele im Abstand {Mm(Abstand)}: Linie, Polylinie, Kreis oder Bogen anklicken – anderen Abstand einfach eintippen"
        : "Parallele: Seite klicken";

    public override IEnumerable<Element> Vorschau => _vorlage is { } v && Versatz(v, Aktuell) is { } e ? [e] : [];

    public override void Klick(Vec2 p)
    {
        if (_vorlage is null)
        {
            var t = Auswahl.Treffer(Z, p, Toleranz());
            if (t is Linie or Polylinie or Kreis or Bogen) _vorlage = t;
            else Editor.Meldung = "Bitte eine Linie, Polylinie, einen Kreis oder Bogen anklicken.";
            return;
        }
        if (Versatz(_vorlage, p) is { } neu)
        {
            neu.Ebene = _vorlage.Ebene;
            Z.Elemente.Add(neu);
            Editor.Fertig($"Parallele im Abstand {Mm(Abstand)}");
        }
        _vorlage = null;
    }

    private double Toleranz() => Math.Max(Math.Max(1, Z.Massstab * 1.5), Editor.Toleranz);

    public override bool Eingabe(string text)
    {
        if (Ausdruck.Versuche(text, out var a) && a > 0) { Abstand = a; return true; }
        Editor.Meldung = "Abstand als Zahl eingeben, z. B. 160.";
        return false;
    }

    public Element? Versatz(Element e, Vec2 seite)
    {
        switch (e)
        {
            case Linie l:
            {
                var n = (l.B - l.A).Normiert().Senkrecht();
                var s = Math.Sign(Vec2.Skalar(seite - l.A, n));
                if (s == 0) return null;
                var d = n * (Abstand * s);
                return new Linie { A = l.A + d, B = l.B + d };
            }
            case Kreis k:
            {
                var r = Vec2.Abstand(seite, k.Mitte) > k.Radius ? k.Radius + Abstand : k.Radius - Abstand;
                return r > 1e-6 ? new Kreis { Mitte = k.Mitte, Radius = r } : null;
            }
            case Bogen b:
            {
                var r = Vec2.Abstand(seite, b.Mitte) > b.Radius ? b.Radius + Abstand : b.Radius - Abstand;
                return r > 1e-6 ? new Bogen { Mitte = b.Mitte, Radius = r, StartGrad = b.StartGrad, EndGrad = b.EndGrad } : null;
            }
            case Polylinie p when p.Punkte.Count >= 2:
            {
                // Seite über das nächstgelegene Segment bestimmen
                var segs = p.Strecken().ToList();
                var naechstes = segs.OrderBy(sg => sg.Abstand(seite)).First();
                var n0 = (naechstes.B - naechstes.A).Normiert().Senkrecht();
                var s = Math.Sign(Vec2.Skalar(seite - naechstes.A, n0));
                if (s == 0) return null;
                return new Polylinie { Punkte = PolylinieVersetzt(p.Punkte, p.Geschlossen, Abstand * s), Geschlossen = p.Geschlossen };
            }
        }
        return null;
    }

    /// <summary>Versetzt eine Polylinie um d (links positiv) mit Gehrungsecken.</summary>
    public static List<Vec2> PolylinieVersetzt(IReadOnlyList<Vec2> pkt, bool geschlossen, double d)
    {
        var n = pkt.Count;
        var linien = new List<(Vec2 a, Vec2 b)>();
        var anzahl = geschlossen ? n : n - 1;
        for (var i = 0; i < anzahl; i++)
        {
            var a = pkt[i];
            var b = pkt[(i + 1) % n];
            var o = (b - a).Normiert().Senkrecht() * d;
            linien.Add((a + o, b + o));
        }
        var erg = new List<Vec2>();
        for (var i = 0; i < n; i++)
        {
            if (!geschlossen && i == 0) { erg.Add(linien[0].a); continue; }
            if (!geschlossen && i == n - 1) { erg.Add(linien[^1].b); continue; }
            var vor = linien[(i - 1 + linien.Count) % linien.Count];
            var nach = linien[i % linien.Count];
            erg.Add(Geradenschnitt(vor.a, vor.b, nach.a, nach.b) ?? nach.a);
        }
        return erg;
    }

    private static Vec2? Geradenschnitt(Vec2 a, Vec2 b, Vec2 c, Vec2 d)
    {
        var r = b - a;
        var q = d - c;
        var n = Vec2.Kreuz(r, q);
        if (Math.Abs(n) < 1e-12) return null;
        return a + r * (Vec2.Kreuz(c - a, q) / n);
    }

    public override bool Abbrechen()
    {
        if (_vorlage is null) return true;
        _vorlage = null;
        return false;
    }
}

/// <summary>Stutzen: Teilstück einer Linie bis zu den nächsten Schnittpunkten entfernen.</summary>
public sealed class StutzenWerkzeug : Werkzeug
{
    public override string Name => "Stutzen";
    public override bool WaehltElement => true;
    public override string Hinweis => "Stutzen: das Stück der Linie anklicken, das weg soll (bis zu den nächsten Schnittpunkten)";

    public override void Klick(Vec2 p)
    {
        var tol = Math.Max(Math.Max(1, Z.Massstab * 1.5), Editor.Toleranz);
        if (Auswahl.Treffer(Z, p, tol) is not Linie l)
        {
            Editor.Meldung = "Stutzen geht mit Linien. Polylinien vorher zerlegen (Bearbeiten → Zerlegen).";
            return;
        }
        var teile = Stutze(Z, l, p);
        if (teile is null) { Editor.Meldung = "Diese Linie schneidet nichts – nichts zu stutzen."; return; }
        Editor.Ersetze(l, teile, "Gestutzt");
    }

    public override bool Eingabe(string text) => false;

    /// <summary>Teile, die übrig bleiben; null, wenn die Linie keine anderen Elemente schneidet.</summary>
    public static List<Element>? Stutze(Zeichnung z, Linie l, Vec2 klick)
    {
        var s = new Strecke(l.A, l.B);
        var len = s.Laenge;
        if (len < 1e-9) return null;
        var d = (l.B - l.A) * (1 / len);
        var ts = z.Elemente.Where(e => !ReferenceEquals(e, l) && z.Sichtbar(e) && e is not Text and not Bemassung)
            .SelectMany(e => e.Kurven(z))
            .SelectMany(k => Schnitt.Von(s, k))
            .Select(q => Vec2.Skalar(q - l.A, d))
            .Where(t => t > 1e-6 && t < len - 1e-6)
            .Distinct().OrderBy(t => t).ToList();
        if (ts.Count == 0) return null;
        var tk = Math.Clamp(Vec2.Skalar(klick - l.A, d), 0, len);
        var vor = ts.Where(t => t < tk).DefaultIfEmpty(0).Max();
        var nach = ts.Where(t => t > tk).DefaultIfEmpty(len).Min();
        var teile = new List<Element>();
        Linie Teil(double a, double b) => new()
        {
            A = l.A + d * a, B = l.A + d * b, Ebene = l.Ebene, Farbe = l.Farbe, Strichstaerke = l.Strichstaerke, Linientyp = l.Linientyp,
        };
        if (vor > 1e-6) teile.Add(Teil(0, vor));
        if (nach < len - 1e-6) teile.Add(Teil(nach, len));
        return teile;
    }
}

/// <summary>Dehnen: Linienende bis zum nächsten Element verlängern.</summary>
public sealed class DehnenWerkzeug : Werkzeug
{
    public override string Name => "Dehnen";
    public override bool WaehltElement => true;
    public override string Hinweis => "Dehnen: Linie nahe dem Ende anklicken, das verlängert werden soll";

    public override void Klick(Vec2 p)
    {
        var tol = Math.Max(Math.Max(1, Z.Massstab * 1.5), Editor.Toleranz);
        if (Auswahl.Treffer(Z, p, tol) is not Linie l)
        {
            Editor.Meldung = "Dehnen geht mit Linien.";
            return;
        }
        var neu = Dehne(Z, l, p);
        if (neu is null) { Editor.Meldung = "In dieser Richtung liegt nichts, bis wohin gedehnt werden könnte."; return; }
        Editor.Ersetze(l, [neu], "Gedehnt");
    }

    public override bool Eingabe(string text) => false;

    public static Linie? Dehne(Zeichnung z, Linie l, Vec2 klick)
    {
        var amB = Vec2.Abstand(klick, l.B) <= Vec2.Abstand(klick, l.A);
        var ende = amB ? l.B : l.A;
        var anderes = amB ? l.A : l.B;
        var d = (ende - anderes).Normiert();
        if (d.Laenge < 1e-9) return null;
        var ausd = z.Ausdehnung();
        var weit = Math.Max(ausd.Breite, ausd.Hoehe) * 4 + 1e6;
        var strahl = new Strecke(ende + d * 1e-6, ende + d * weit);
        var treffer = z.Elemente.Where(e => !ReferenceEquals(e, l) && z.Sichtbar(e) && e is not Text and not Bemassung)
            .SelectMany(e => e.Kurven(z))
            .SelectMany(k => Schnitt.Von(strahl, k))
            .Select(q => Vec2.Abstand(q, ende))
            .Where(t => t > 1e-6)
            .DefaultIfEmpty(double.NaN).Min();
        if (double.IsNaN(treffer)) return null;
        var neuesEnde = ende + d * treffer;
        return new Linie
        {
            Id = l.Id, A = amB ? l.A : neuesEnde, B = amB ? neuesEnde : l.B,
            Ebene = l.Ebene, Farbe = l.Farbe, Strichstaerke = l.Strichstaerke, Linientyp = l.Linientyp,
        };
    }
}

public sealed class MessenWerkzeug : Werkzeug
{
    private Vec2? _a;
    public override string Name => "Messen";
    public override bool RundetLaengen => false;
    public override string? Fahne => _a is Vec2 a && Vec2.Abstand(a, Aktuell) > 1e-6 ? Mm(Vec2.Abstand(a, Aktuell)) : null;
    public override string Hinweis => _a is null ? "Messen: ersten Punkt klicken" : $"Messen: zweiten Punkt klicken ({Mm(Vec2.Abstand(_a.Value, Aktuell))})";
    public override Vec2? Bezugspunkt => _a;
    public override IEnumerable<Element> Vorschau => _a is Vec2 a ? [new Linie { A = a, B = Aktuell, Ebene = "Hilfslinien" }] : [];

    public override void Klick(Vec2 p)
    {
        if (_a is not Vec2 a) { _a = p; return; }
        var d = p - a;
        Editor.Meldung = $"Abstand {Mm(d.Laenge)} · dx {Mm(d.X)} · dy {Mm(d.Y)} · Winkel {Editor.Zahl(d.Winkel * 180 / Math.PI)}°";
        _a = null;
    }

    public override bool Abbrechen()
    {
        if (_a is null) return true;
        _a = null;
        return false;
    }
}
