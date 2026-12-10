using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Grundtyp aller Zeichnungselemente. Koordinaten im Naturmaß (mm).</summary>
[JsonPolymorphic(TypeDiscriminatorPropertyName = "art")]
[JsonDerivedType(typeof(Linie), "linie")]
[JsonDerivedType(typeof(Polylinie), "polylinie")]
[JsonDerivedType(typeof(Kreis), "kreis")]
[JsonDerivedType(typeof(Bogen), "bogen")]
[JsonDerivedType(typeof(Text), "text")]
[JsonDerivedType(typeof(Bemassung), "bemassung")]
[JsonDerivedType(typeof(Schraffur), "schraffur")]
[JsonDerivedType(typeof(Raum), "raum")]
[JsonDerivedType(typeof(Wand), "wand")]
[JsonDerivedType(typeof(Symbol), "symbol")]
[JsonDerivedType(typeof(Aufbau), "aufbau")]
public abstract class Element
{
    public Guid Id { get; set; } = Guid.NewGuid();
    public string Ebene { get; set; } = "Konstruktion";

    /// <summary>Abweichende Farbe (#RRGGBB), sonst nach Ebene.</summary>
    public string? Farbe { get; set; }

    /// <summary>Abweichende Strichstärke (mm Papier), sonst nach Ebene.</summary>
    public double? Strichstaerke { get; set; }

    /// <summary>Abweichender Linientyp, sonst nach Ebene.</summary>
    public Linientyp? Linientyp { get; set; }

    /// <summary>Geometrie für Fang, Treffer und Schnittpunkte.</summary>
    public abstract IEnumerable<Kurve> Kurven(Zeichnung z);

    /// <summary>Punkte für Endpunkt-/Mittelpunkt-/Zentrumsfang.</summary>
    public abstract IEnumerable<(Vec2 Punkt, FangArt Art)> Fangpunkte();

    /// <summary>Neues Element, auf das die Abbildung angewendet ist (Id bleibt).</summary>
    public abstract Element Abgebildet(Abbildung m);

    public virtual Rahmen Rahmen(Zeichnung z) =>
        Kurven(z).Aggregate(Geometrie.Rahmen.Leer, (r, k) => r.Mit(k.Rahmen));

    public Element Kopie()
    {
        var k = Abgebildet(Abbildung.Identitaet);
        k.Id = Guid.NewGuid();
        return k;
    }

    protected T Basis<T>(T neu) where T : Element
    {
        neu.Id = Id;
        neu.Ebene = Ebene;
        neu.Farbe = Farbe;
        neu.Strichstaerke = Strichstaerke;
        neu.Linientyp = Linientyp;
        return neu;
    }
}

public sealed class Linie : Element
{
    public Vec2 A { get; set; }
    public Vec2 B { get; set; }

    [JsonIgnore] public double Laenge => Vec2.Abstand(A, B);

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => [new Strecke(A, B)];

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() =>
        [(A, FangArt.Endpunkt), (B, FangArt.Endpunkt), (Vec2.Mitte(A, B), FangArt.Mitte)];

    public override Element Abgebildet(Abbildung m) => Basis(new Linie { A = m.Auf(A), B = m.Auf(B) });
}

public sealed class Polylinie : Element
{
    public List<Vec2> Punkte { get; set; } = [];
    public bool Geschlossen { get; set; }

    public IEnumerable<Strecke> Strecken()
    {
        for (var i = 0; i + 1 < Punkte.Count; i++) yield return new Strecke(Punkte[i], Punkte[i + 1]);
        if (Geschlossen && Punkte.Count > 2) yield return new Strecke(Punkte[^1], Punkte[0]);
    }

    [JsonIgnore] public double Laenge => Strecken().Sum(s => s.Laenge);

    /// <summary>Fläche in mm² (nur geschlossen sinnvoll).</summary>
    [JsonIgnore] public double Flaeche => Math.Abs(Schnitt.Flaeche(Punkte));

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => Strecken();

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() =>
        Punkte.Select(p => (p, FangArt.Endpunkt))
              .Concat(Strecken().Select(s => (Vec2.Mitte(s.A, s.B), FangArt.Mitte)));

    public override Element Abgebildet(Abbildung m) =>
        Basis(new Polylinie { Punkte = Punkte.Select(m.Auf).ToList(), Geschlossen = Geschlossen });

    public static Polylinie Rechteck(Vec2 a, Vec2 b) => new()
    {
        Punkte = [a, new(b.X, a.Y), b, new(a.X, b.Y)],
        Geschlossen = true,
    };
}

public sealed class Kreis : Element
{
    public Vec2 Mitte { get; set; }
    public double Radius { get; set; }

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => [new Kreisbogen(Mitte, Radius, 0, 2 * Math.PI)];

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() =>
    [
        (Mitte, FangArt.Zentrum),
        (Mitte + new Vec2(Radius, 0), FangArt.Quadrant), (Mitte + new Vec2(0, Radius), FangArt.Quadrant),
        (Mitte + new Vec2(-Radius, 0), FangArt.Quadrant), (Mitte + new Vec2(0, -Radius), FangArt.Quadrant),
    ];

    public override Element Abgebildet(Abbildung m) =>
        Basis(new Kreis { Mitte = m.Auf(Mitte), Radius = Radius * Math.Sqrt(Math.Abs(m.Determinante)) });
}

/// <summary>Kreisbogen gegen den Uhrzeigersinn von StartGrad nach EndGrad.</summary>
public sealed class Bogen : Element
{
    public Vec2 Mitte { get; set; }
    public double Radius { get; set; }
    public double StartGrad { get; set; }
    public double EndGrad { get; set; }

    public Kreisbogen AlsKurve()
    {
        var s = StartGrad * Math.PI / 180;
        var e = EndGrad * Math.PI / 180;
        while (e <= s) e += 2 * Math.PI;
        return new Kreisbogen(Mitte, Radius, s, e);
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => [AlsKurve()];

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte()
    {
        var k = AlsKurve();
        return [(k.StartPunkt, FangArt.Endpunkt), (k.EndPunkt, FangArt.Endpunkt),
                (k.PunktBei((k.Start + k.Ende) / 2), FangArt.Mitte), (Mitte, FangArt.Zentrum)];
    }

    public override Element Abgebildet(Abbildung m)
    {
        var k = AlsKurve();
        var a = m.Auf(k.StartPunkt);
        var e = m.Auf(k.EndPunkt);
        var mm = m.Auf(Mitte);
        if (m.Spiegelt) (a, e) = (e, a); // Spiegeln kehrt den Umlaufsinn um
        return Basis(new Bogen
        {
            Mitte = mm, Radius = Radius * Math.Sqrt(Math.Abs(m.Determinante)),
            StartGrad = (a - mm).Winkel * 180 / Math.PI, EndGrad = (e - mm).Winkel * 180 / Math.PI,
        });
    }

    /// <summary>Bogen durch drei Punkte (Start, ein Punkt auf dem Bogen, Ende). Null, wenn kollinear.</summary>
    public static Bogen? DurchDreiPunkte(Vec2 p1, Vec2 p2, Vec2 p3)
    {
        var d = 2 * (p1.X * (p2.Y - p3.Y) + p2.X * (p3.Y - p1.Y) + p3.X * (p1.Y - p2.Y));
        if (Math.Abs(d) < 1e-9) return null;
        double Q(Vec2 p) => p.X * p.X + p.Y * p.Y;
        var m = new Vec2(
            (Q(p1) * (p2.Y - p3.Y) + Q(p2) * (p3.Y - p1.Y) + Q(p3) * (p1.Y - p2.Y)) / d,
            (Q(p1) * (p3.X - p2.X) + Q(p2) * (p1.X - p3.X) + Q(p3) * (p2.X - p1.X)) / d);
        var w1 = (p1 - m).Winkel * 180 / Math.PI;
        var w3 = (p3 - m).Winkel * 180 / Math.PI;
        // Läuft der Bogen gegen den Uhrzeigersinn von p1 über p2 nach p3?
        var ccw = Vec2.Kreuz(p2 - p1, p3 - p2) > 0;
        return ccw
            ? new Bogen { Mitte = m, Radius = Vec2.Abstand(m, p1), StartGrad = w1, EndGrad = w3 }
            : new Bogen { Mitte = m, Radius = Vec2.Abstand(m, p1), StartGrad = w3, EndGrad = w1 };
    }
}

public enum TextAusrichtung { Links, Mitte, Rechts }

public sealed class Text : Element
{
    public Vec2 Position { get; set; }
    public string Inhalt { get; set; } = "";

    /// <summary>Schrifthöhe auf dem Papier in mm (DIN: 2,5 / 3,5 / 5 / 7).</summary>
    public double Hoehe { get; set; } = 3.5;
    public double WinkelGrad { get; set; }
    public TextAusrichtung Ausrichtung { get; set; } = TextAusrichtung.Links;

    public Text() { Ebene = "Text"; }

    /// <summary>Umriss des Textes im Naturmaß (Näherung über mittlere Zeichenbreite).</summary>
    public Vec2[] Umriss(Zeichnung z)
    {
        var h = Hoehe * z.Massstab;
        var zeilen = Inhalt.Split('\n');
        var b = zeilen.Max(l => Schrift.Breite(l)) * h;
        var gesamtH = h * (1 + (zeilen.Length - 1) * Schrift.Zeilenabstand);
        var x0 = Ausrichtung switch { TextAusrichtung.Mitte => -b / 2, TextAusrichtung.Rechts => -b, _ => 0 };
        var y0 = h - gesamtH; // erste Zeile steht auf der Position, weitere darunter
        var w = WinkelGrad * Math.PI / 180;
        Vec2[] p = [new(x0, y0), new(x0 + b, y0), new(x0 + b, h), new(x0, h)];
        return p.Select(q => Position + q.Gedreht(w)).ToArray();
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z)
    {
        var u = Umriss(z);
        return [new Strecke(u[0], u[1]), new Strecke(u[1], u[2]), new Strecke(u[2], u[3]), new Strecke(u[3], u[0])];
    }

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() => [(Position, FangArt.Endpunkt)];

    public override Element Abgebildet(Abbildung m)
    {
        var richtung = m.Richtung(Vec2.AusWinkel(WinkelGrad * Math.PI / 180));
        var ausrichtung = Ausrichtung;
        if (m.Spiegelt)
        {
            // Text nie spiegelverkehrt: Leserichtung auf derselben Linie, aber von links bzw. von unten lesbar
            var lesbar = richtung.X > 1e-9 || (Math.Abs(richtung.X) <= 1e-9 && richtung.Y > 0);
            if (!lesbar)
            {
                richtung = -richtung;
                ausrichtung = ausrichtung switch
                {
                    TextAusrichtung.Links => TextAusrichtung.Rechts,
                    TextAusrichtung.Rechts => TextAusrichtung.Links,
                    _ => ausrichtung,
                };
            }
        }
        var w = Math.Round(richtung.Winkel * 180 / Math.PI, 9);
        return Basis(new Text { Position = m.Auf(Position), Inhalt = Inhalt, Hoehe = Hoehe, WinkelGrad = w, Ausrichtung = ausrichtung });
    }
}

public enum BemassungsRichtung { Horizontal, Vertikal, Ausgerichtet }

/// <summary>Lineares Maß zwischen P1 und P2. Die Maßlinie geht durch den Punkt Lage.</summary>
public sealed class Bemassung : Element
{
    public Vec2 P1 { get; set; }
    public Vec2 P2 { get; set; }
    public Vec2 Lage { get; set; }
    public BemassungsRichtung Richtung { get; set; } = BemassungsRichtung.Ausgerichtet;

    /// <summary>Fester Text statt des gemessenen Werts (leer = automatisch). "&lt;&gt;" steht für den Messwert.</summary>
    public string? TextUeberschreiben { get; set; }

    /// <summary>Von Hand verschobene Maßzahl: Position im Naturmaß (null = automatisch).</summary>
    public Vec2? TextPosition { get; set; }

    public Bemassung() { Ebene = "Bemaßung"; }

    /// <summary>Einheitsvektor entlang der Maßlinie.</summary>
    public Vec2 MassRichtung() => Richtung switch
    {
        BemassungsRichtung.Horizontal => new Vec2(1, 0),
        BemassungsRichtung.Vertikal => new Vec2(0, 1),
        _ => (P2 - P1).Laenge < 1e-9 ? new Vec2(1, 0) : (P2 - P1).Normiert(),
    };

    /// <summary>Gemessener Wert in mm.</summary>
    [JsonIgnore] public double Wert => Math.Abs(Vec2.Skalar(P2 - P1, MassRichtung()));

    /// <summary>Fußpunkte der Maßlinie (auf der Linie durch Lage).</summary>
    public (Vec2 A, Vec2 B) Masslinie()
    {
        var d = MassRichtung();
        var n = d.Senkrecht();
        var abstand = Vec2.Skalar(Lage - P1, n);
        var a = P1 + n * abstand;
        var b = a + d * Vec2.Skalar(P2 - P1, d);
        return (a, b);
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z)
    {
        var (a, b) = Masslinie();
        return [new Strecke(a, b), new Strecke(P1, a), new Strecke(P2, b)];
    }

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte()
    {
        var (a, b) = Masslinie();
        return [(a, FangArt.Endpunkt), (b, FangArt.Endpunkt)];
    }

    public override Element Abgebildet(Abbildung m)
    {
        var r = Richtung;
        // Nach Drehung um nicht-rechte Winkel passt Horizontal/Vertikal nicht mehr
        if (r != BemassungsRichtung.Ausgerichtet)
        {
            var d = m.Richtung(MassRichtung()).Normiert();
            if (Math.Abs(d.Y) < 1e-9) r = BemassungsRichtung.Horizontal;
            else if (Math.Abs(d.X) < 1e-9) r = BemassungsRichtung.Vertikal;
            else r = BemassungsRichtung.Ausgerichtet;
        }
        return Basis(new Bemassung
        {
            P1 = m.Auf(P1), P2 = m.Auf(P2), Lage = m.Auf(Lage), Richtung = r, TextUeberschreiben = TextUeberschreiben,
            TextPosition = TextPosition is Vec2 tp ? m.Auf(tp) : null,
        });
    }
}

public enum Muster
{
    /// <summary>Gefüllte Fläche.</summary>
    Voll,
    /// <summary>Parallele Linien, z. B. Mauerwerk, allgemeiner Schnitt.</summary>
    Diagonal,
    /// <summary>Kreuzschraffur.</summary>
    Kreuz,
    /// <summary>Holz im Querschnitt (Hirnholz): Diagonalkreuz im Rechteck.</summary>
    Hirnholz,
    /// <summary>Holz in Längsrichtung: Maserung als Linien in Faserrichtung.</summary>
    Laengsholz,
    /// <summary>Weiche Dämmung: Zickzack über die Dämmstärke.</summary>
    Daemmung,
    /// <summary>Beton: Diagonale mit Punkten.</summary>
    Beton,
    /// <summary>Erdreich: Diagonale Strichgruppen.</summary>
    Erdreich,
}

public sealed class Schraffur : Element
{
    public List<Vec2> Umriss { get; set; } = [];
    public Muster Muster { get; set; } = Muster.Diagonal;

    /// <summary>Linienabstand auf dem Papier in mm.</summary>
    public double Abstand { get; set; } = 2;

    /// <summary>Winkel der Linien in Grad; bei Dämmung und Längsholz null = entlang der längsten Kante.</summary>
    public double? WinkelGrad { get; set; }

    /// <summary>Umriss als Linie mitzeichnen.</summary>
    public bool MitRand { get; set; }

    public Schraffur() { Ebene = "Schraffur"; }

    [JsonIgnore] public double Flaeche => Math.Abs(Schnitt.Flaeche(Umriss));

    public IEnumerable<Strecke> Rand()
    {
        for (int i = 0, j = Umriss.Count - 1; i < Umriss.Count; j = i++) yield return new Strecke(Umriss[j], Umriss[i]);
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => Rand();

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() => Umriss.Select(p => (p, FangArt.Endpunkt));

    public override Element Abgebildet(Abbildung m)
    {
        double? w = WinkelGrad;
        if (w is double g)
        {
            w = m.Richtung(Vec2.AusWinkel(g * Math.PI / 180)).Winkel * 180 / Math.PI;
            w = Math.Round(w.Value, 9);
        }
        return Basis(new Schraffur { Umriss = Umriss.Select(m.Auf).ToList(), Muster = Muster, Abstand = Abstand, WinkelGrad = w, MitRand = MitRand });
    }
}
