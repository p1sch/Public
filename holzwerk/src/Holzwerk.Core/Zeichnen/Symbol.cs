using System.Globalization;
using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

public enum SymbolArt
{
    Tuer, Fenster, Treppe,
    Schraube, Bolzen, Stabduebel, Nagel, Querschnitt, Winkelverbinder, Balkenschuh,
    Hoehenmarke, Nordpfeil, Schnittpfeil,
}

/// <summary>
/// Parametrisches Symbol aus der Bibliothek. Geometrie in Naturmaß (mm), Texte und Plansymbole in Papier-mm,
/// damit die Größe in jedem Maßstab stimmt. Lokales System: x entlang der Einfügerichtung, y quer dazu.
/// Türen und Fenster sitzen in einer Wand (<see cref="Wand"/>) und öffnen sie dort.
/// </summary>
public sealed class Symbol : Element
{
    public SymbolArt Art { get; set; }
    public Vec2 Position { get; set; }
    public double WinkelGrad { get; set; }

    /// <summary>Quer zur Einfügerichtung gespiegelt (Tür: Aufschlag zur anderen Wandseite).</summary>
    public bool Gespiegelt { get; set; }

    /// <summary>Tür: Anschlag rechts statt links.</summary>
    public bool AnschlagRechts { get; set; }

    /// <summary>Breite: Tür/Fenster lichte Breite, Treppe Laufbreite, Winkelverbinder Schenkel, Balkenschuh Balkenbreite.</summary>
    public double Breite { get; set; }

    /// <summary>Länge: Verbindungsmittel.</summary>
    public double Laenge { get; set; }

    /// <summary>Durchmesser: Verbindungsmittel.</summary>
    public double Durchmesser { get; set; }

    /// <summary>Tiefe: Tür/Fenster Wanddicke, Balkenschuh Balkenhöhe.</summary>
    public double Tiefe { get; set; }

    /// <summary>Wert: Höhenmarke in m, Treppe Geschosshöhe in mm.</summary>
    public double Wert { get; set; }

    /// <summary>Treppe: Anzahl Steigungen (0 = aus der Geschosshöhe berechnet).</summary>
    public int Anzahl { get; set; }

    /// <summary>Beschriftung, z. B. Buchstabe des Schnitts.</summary>
    public string? Kennung { get; set; }

    /// <summary>Wand, in der eine Tür oder ein Fenster sitzt.</summary>
    public Guid? Wand { get; set; }

    [JsonIgnore] public bool IstOeffnung => Art is SymbolArt.Tuer or SymbolArt.Fenster;

    public static Symbol Neu(SymbolArt art) => art switch
    {
        SymbolArt.Tuer => new() { Art = art, Breite = 885, Tiefe = 240, Ebene = "Symbole" },
        SymbolArt.Fenster => new() { Art = art, Breite = 1010, Tiefe = 240, Ebene = "Symbole" },
        SymbolArt.Treppe => new() { Art = art, Breite = 1000, Wert = 2750, Ebene = "Symbole" },
        SymbolArt.Schraube => new() { Art = art, Durchmesser = 8, Laenge = 200, Ebene = "Verbindungsmittel" },
        SymbolArt.Bolzen => new() { Art = art, Durchmesser = 16, Laenge = 240, Ebene = "Verbindungsmittel" },
        SymbolArt.Stabduebel => new() { Art = art, Durchmesser = 12, Laenge = 200, Ebene = "Verbindungsmittel" },
        SymbolArt.Nagel => new() { Art = art, Durchmesser = 4, Laenge = 100, Ebene = "Verbindungsmittel" },
        SymbolArt.Querschnitt => new() { Art = art, Durchmesser = 12, Ebene = "Verbindungsmittel" },
        SymbolArt.Winkelverbinder => new() { Art = art, Breite = 90, Durchmesser = 3, Ebene = "Verbindungsmittel" },
        SymbolArt.Balkenschuh => new() { Art = art, Breite = 100, Tiefe = 160, Durchmesser = 2, Ebene = "Verbindungsmittel" },
        SymbolArt.Hoehenmarke => new() { Art = art, Wert = 0, Ebene = "Text" },
        SymbolArt.Nordpfeil => new() { Art = art, WinkelGrad = 90, Ebene = "Text" },
        SymbolArt.Schnittpfeil => new() { Art = art, Kennung = "A", Ebene = "Text" },
        _ => new() { Art = art },
    };

    public static string Name(SymbolArt a) => a switch
    {
        SymbolArt.Tuer => "Tür",
        SymbolArt.Fenster => "Fenster",
        SymbolArt.Treppe => "Treppe",
        SymbolArt.Schraube => "Schraube",
        SymbolArt.Bolzen => "Bolzen mit Scheibe und Mutter",
        SymbolArt.Stabduebel => "Stabdübel",
        SymbolArt.Nagel => "Nagel",
        SymbolArt.Querschnitt => "Stift im Querschnitt",
        SymbolArt.Winkelverbinder => "Winkelverbinder",
        SymbolArt.Balkenschuh => "Balkenschuh",
        SymbolArt.Hoehenmarke => "Höhenmarke",
        SymbolArt.Nordpfeil => "Nordpfeil",
        SymbolArt.Schnittpfeil => "Schnittpfeil",
        _ => a.ToString(),
    };

    /// <summary>Von lokalen Symbolkoordinaten in die Zeichnung.</summary>
    public Abbildung Lage()
    {
        var m = Abbildung.Identitaet;
        if (AnschlagRechts) m = m.Dann(new Abbildung(-1, 0, 0, 0, 1, 0));
        if (Gespiegelt) m = m.Dann(new Abbildung(1, 0, 0, 0, -1, 0));
        return m.Dann(Abbildung.Drehung(Vec2.Null, WinkelGrad * Math.PI / 180)).Dann(Abbildung.Verschiebung(Position));
    }

    /// <summary>Die Einzelteile in der Zeichnung (mit Ebene und Darstellung des Symbols).</summary>
    public IEnumerable<Element> Teile(Zeichnung z)
    {
        var m = Lage();
        foreach (var t in SymbolGeometrie.Lokal(this, z))
        {
            var e = t.Abgebildet(m);
            e.Ebene = Ebene;
            e.Farbe ??= Farbe;
            e.Strichstaerke ??= Strichstaerke;
            e.Linientyp ??= Linientyp;
            yield return e;
        }
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => Teile(z).SelectMany(t => t.Kurven(z));

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() => [(Position, FangArt.Endpunkt)];

    public override Element Abgebildet(Abbildung m)
    {
        var r = m.Richtung(Vec2.AusWinkel(WinkelGrad * Math.PI / 180));
        var k = (Symbol)MemberwiseClone();
        k.Position = m.Auf(Position);
        k.WinkelGrad = Math.Round(r.Winkel * 180 / Math.PI, 9);
        if (m.Spiegelt) k.Gespiegelt = !Gespiegelt;
        return k; // MemberwiseClone behält Id, Ebene und Darstellung
    }

    // ---------- Treppe: Steigungsverhältnis ----------

    /// <summary>Steigungen, Steigung s und Auftritt a (mm) nach der Schrittmaßregel 2s + a = 630 mm.</summary>
    public (int n, double s, double a) Treppenmasse()
    {
        var h = Wert > 0 ? Wert : 2750;
        var n = Anzahl > 1 ? Anzahl : Math.Max(2, (int)Math.Round(h / 175));
        var s = h / n;
        var a = Math.Clamp(630 - 2 * s, 210, 330);
        return (n, s, a);
    }
}

/// <summary>Geometrie der Bibliothekssymbole im lokalen System.</summary>
public static class SymbolGeometrie
{
    private static readonly CultureInfo De = CultureInfo.GetCultureInfo("de-DE");

    private static Linie L(double x1, double y1, double x2, double y2, double? dicke = null, Linientyp? typ = null) =>
        new() { A = new(x1, y1), B = new(x2, y2), Strichstaerke = dicke, Linientyp = typ };

    private static Polylinie Zug(bool zu, params Vec2[] p) => new() { Punkte = [.. p], Geschlossen = zu };

    private static Schraffur Voll(params Vec2[] p) => new() { Umriss = [.. p], Muster = Muster.Voll };

    /// <summary>Achse (Strichpunkt, dünn) mit Überstand.</summary>
    private static Linie Achse(double x1, double x2, double ueber) => L(x1 - ueber, 0, x2 + ueber, 0, 0.13, Linientyp.Strichpunkt);

    public static IEnumerable<Element> Lokal(Symbol s, Zeichnung z)
    {
        var f = z.Massstab; // mm Papier → Naturmaß
        switch (s.Art)
        {
            case SymbolArt.Tuer:
            {
                // Öffnung von x = -b/2 bis b/2, Wandflächen bei y = ±t/2. Drehpunkt links, Aufschlag nach +y.
                var b = s.Breite;
                var t = s.Tiefe / 2;
                var scharnier = new Vec2(-b / 2, t);
                if (f <= 50) // Türblatt mit Dicke
                    yield return Zug(true, scharnier, scharnier + new Vec2(40, 0), scharnier + new Vec2(40, b), scharnier + new Vec2(0, b));
                else
                    yield return L(scharnier.X, scharnier.Y, scharnier.X, scharnier.Y + b, 0.35);
                yield return new Bogen { Mitte = scharnier, Radius = b, StartGrad = 0, EndGrad = 90, Strichstaerke = 0.13 };
                break;
            }
            case SymbolArt.Fenster:
            {
                var b = s.Breite / 2;
                var t = s.Tiefe / 2;
                // Brüstung unter der Schnittebene: dünne Linien in den Wandflächen, Rahmen und Glas in der Mitte
                yield return L(-b, t, b, t, 0.13);
                yield return L(-b, -t, b, -t, 0.13);
                var g = Math.Min(35, t * 0.4);
                yield return L(-b, g, b, g, 0.25);
                yield return L(-b, -g, b, -g, 0.25);
                if (f <= 50) yield return L(-b, 0, b, 0, 0.13);
                break;
            }
            case SymbolArt.Treppe:
            {
                var (n, st, a) = s.Treppenmasse();
                var w = s.Breite / 2;
                var lauf = (n - 1) * a;
                yield return Zug(true, new(0, -w), new(lauf, -w), new(lauf, w), new(0, w));
                for (var i = 1; i < n - 1; i++) yield return L(i * a, -w, i * a, w, 0.18);
                // Lauflinie mit Punkt am Antritt und Pfeil am Austritt
                var pfeil = 2.5 * f;
                yield return L(a / 2, 0, lauf, 0, 0.18);
                yield return new Kreis { Mitte = new(a / 2, 0), Radius = 0.8 * f, Strichstaerke = 0.18 };
                yield return Voll(new(lauf, 0), new(lauf - pfeil, pfeil / 3), new(lauf - pfeil, -pfeil / 3));
                var text = $"{n} Stg. {Zahl(st / 10, "0.0")}/{Zahl(a / 10, "0.0")}";
                yield return new Text { Position = new(lauf / 2, w + 1.5 * f), Inhalt = text, Hoehe = 2.5, Ausrichtung = TextAusrichtung.Mitte };
                break;
            }
            case SymbolArt.Schraube:
            {
                // Kopf bei x = 0, Spitze bei x = l; Gewinde auf den letzten 60 %
                var d = s.Durchmesser;
                var l = s.Laenge;
                var r = d / 2;
                yield return Zug(true, new(-0.6 * d, -d), new(0, -d), new(0, d), new(-0.6 * d, d));
                yield return Zug(false, new(0, r), new(l - d, r), new(l, 0), new(l - d, -r), new(0, -r));
                for (var x = l * 0.4; x < l - d; x += Math.Max(d * 0.7, 2))
                    yield return L(x, r, x + d * 0.35, -r, 0.13);
                yield return Achse(-0.6 * d, l, d);
                break;
            }
            case SymbolArt.Bolzen:
            {
                // Bolzen über die Klemmlänge l, an beiden Enden Scheibe und Mutter außen
                var d = s.Durchmesser;
                var l = s.Laenge;
                var r = d / 2;
                var sd = 0.2 * d; var sb = 1.5 * d;  // Scheibe
                var md = 0.8 * d; var mb = 0.9 * d;  // Mutter
                yield return Zug(true, new(-sd - md - 0.3 * d, -r), new(l + sd + md + 0.3 * d, -r), new(l + sd + md + 0.3 * d, r), new(-sd - md - 0.3 * d, r));
                foreach (var (x0, richtung) in new[] { (0.0, -1.0), (l, 1.0) })
                {
                    var x1 = x0 + richtung * sd;
                    var x2 = x1 + richtung * md;
                    yield return Zug(true, new(x0, -sb), new(x1, -sb), new(x1, sb), new(x0, sb));
                    yield return Zug(true, new(x1, -mb), new(x2, -mb), new(x2, mb), new(x1, mb));
                }
                yield return Achse(-sd - md - 0.3 * d, l + sd + md + 0.3 * d, d);
                break;
            }
            case SymbolArt.Stabduebel:
            {
                var r = s.Durchmesser / 2;
                yield return Zug(true, new(0, -r), new(s.Laenge, -r), new(s.Laenge, r), new(0, r));
                yield return Achse(0, s.Laenge, s.Durchmesser);
                break;
            }
            case SymbolArt.Nagel:
            {
                var r = s.Durchmesser / 2;
                yield return L(0, -1.25 * s.Durchmesser, 0, 1.25 * s.Durchmesser, 0.35);
                yield return Zug(false, new(0, r), new(s.Laenge - s.Durchmesser, r), new(s.Laenge, 0), new(s.Laenge - s.Durchmesser, -r), new(0, -r));
                break;
            }
            case SymbolArt.Querschnitt:
            {
                var r = s.Durchmesser / 2;
                yield return new Kreis { Mitte = Vec2.Null, Radius = r };
                yield return L(-r * 1.6, 0, r * 1.6, 0, 0.13, Linientyp.Strichpunkt);
                yield return L(0, -r * 1.6, 0, r * 1.6, 0.13, Linientyp.Strichpunkt);
                break;
            }
            case SymbolArt.Winkelverbinder:
            {
                // Winkel im Schnitt, Ecke bei (0,0), Schenkel entlang +x und +y
                var b = s.Breite;
                var t = Math.Max(s.Durchmesser, 1);
                Vec2[] p = [new(0, 0), new(b, 0), new(b, t), new(t, t), new(t, b), new(0, b)];
                yield return Voll(p);
                yield return Zug(true, p);
                break;
            }
            case SymbolArt.Balkenschuh:
            {
                // U um den Balken (Breite b) mit Lappen oben, Balkenunterkante bei y = t
                var b = s.Breite / 2;
                var t = Math.Max(s.Durchmesser, 1);
                var h = s.Tiefe * 0.75;
                var lap = Math.Max(40, s.Breite * 0.4);
                Vec2[] p =
                [
                    new(-b - t, 0), new(b + t, 0), new(b + t, h), new(b + t + lap, h), new(b + t + lap, h + t),
                    new(b, h + t), new(b, t), new(-b, t), new(-b, h + t), new(-b - t - lap, h + t), new(-b - t - lap, h), new(-b - t, h),
                ];
                yield return Voll(p);
                yield return Zug(true, p);
                break;
            }
            case SymbolArt.Hoehenmarke:
            {
                // Dreieck mit Spitze auf der Höhe, Text rechts daneben – alles in Papiergröße
                var g = 2.5 * f;
                yield return Voll(Vec2.Null, new(-g / 2, g * 0.85), new(g / 2, g * 0.85));
                yield return L(-g, 0, 4 * g, 0, 0.18);
                var wert = s.Wert;
                var txt = Math.Abs(wert) < 0.0005 ? "±0,00" : (wert > 0 ? "+" : "−") + Zahl(Math.Abs(wert), "0.00");
                yield return new Text { Position = new(g * 0.8, g * 0.35), Inhalt = txt, Hoehe = 2.5 };
                break;
            }
            case SymbolArt.Nordpfeil:
            {
                // Pfeil zeigt in Einfügerichtung (lokal +x)
                var r = 6 * f;
                yield return new Kreis { Mitte = Vec2.Null, Radius = r, Strichstaerke = 0.18 };
                yield return Voll(new(r, 0), new(-r * 0.6, r * 0.45), new(-r * 0.25, 0));
                yield return Zug(true, new(r, 0), new(-r * 0.25, 0), new(-r * 0.6, -r * 0.45));
                yield return new Text { Position = new(r + 1.5 * f, -1.75 * f), Inhalt = "N", Hoehe = 3.5, WinkelGrad = -90 };
                break;
            }
            case SymbolArt.Schnittpfeil:
            {
                // Kurzer kräftiger Strich (Schnittlinie) entlang x, Pfeil zeigt die Blickrichtung (+y)
                var g = 8 * f;
                yield return L(-g / 2, 0, g / 2, 0, 0.7);
                yield return L(0, 0, 0, 0.6 * g, 0.25);
                yield return Voll(new(0, g), new(-g / 6, 0.6 * g), new(g / 6, 0.6 * g));
                yield return new Text { Position = new(g / 4, 0.75 * g), Inhalt = s.Kennung ?? "A", Hoehe = 5 };
                break;
            }
        }
    }

    private static string Zahl(double v, string format) => v.ToString(format, De);
}
