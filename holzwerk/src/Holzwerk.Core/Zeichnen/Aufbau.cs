using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Eine Schicht eines Wand-, Dach- oder Deckenaufbaus.</summary>
public sealed class Schicht
{
    public string Name { get; set; } = "";

    /// <summary>Dicke in mm. 0 = Bahn oder Folie, wird als gestrichelte Linie gezeichnet.</summary>
    public double Dicke { get; set; }

    /// <summary>Füllung (zwischen den Hölzern), null = leer.</summary>
    public Muster? Muster { get; set; }

    /// <summary>Breite der geschnittenen Hölzer (Ständer, Sparren, Lattung), 0 = keine.</summary>
    public double HolzBreite { get; set; }

    /// <summary>Achsabstand der Hölzer.</summary>
    public double HolzAbstand { get; set; } = 625;

    [JsonIgnore] public bool MitHolz => HolzBreite > 0 && HolzAbstand > 0 && Dicke > 0;

    public Schicht Kopie() => (Schicht)MemberwiseClone();
}

/// <summary>
/// Schichtaufbau im Schnitt, parametrisch: Grundlinie A–B ist die Innenseite (bzw. Unterseite),
/// die Schichten folgen von dort nach außen, links oder rechts der Grundlinie.
/// </summary>
public sealed class Aufbau : Element
{
    private const int MaxHoelzer = 500;

    public string Name { get; set; } = "";
    public Vec2 A { get; set; }
    public Vec2 B { get; set; }
    public List<Schicht> Schichten { get; set; } = [];

    /// <summary>Schichten rechts statt links der Richtung A→B.</summary>
    public bool Rechts { get; set; }

    public bool MitText { get; set; } = true;
    public bool MitMass { get; set; } = true;

    [JsonIgnore] public double Gesamtdicke => Schichten.Sum(s => s.Dicke);
    [JsonIgnore] public double Laenge => Vec2.Abstand(A, B);

    private Vec2 U => (B - A).Normiert();
    private Vec2 N => Rechts ? -U.Senkrecht() : U.Senkrecht();
    private Vec2 P(double laengs, double quer) => A + U * laengs + N * quer;

    /// <summary>Mitten der Hölzer einer Schicht, mittig auf die Länge verteilt.</summary>
    public IReadOnlyList<double> Holzachsen(Schicht s)
    {
        if (!s.MitHolz || Laenge < s.HolzBreite) return [];
        var k = (int)Math.Min(MaxHoelzer, Math.Floor((Laenge / 2 - s.HolzBreite / 2) / s.HolzAbstand + 1e-9));
        return Enumerable.Range(-k, 2 * k + 1).Select(i => Laenge / 2 + i * s.HolzAbstand).ToList();
    }

    private List<Vec2> Feld(double l0, double l1, double q0, double q1) => [P(l0, q0), P(l1, q0), P(l1, q1), P(l0, q1)];

    /// <summary>Der Aufbau als einfache Zeichnungselemente (Darstellung, Export, Zerlegen).</summary>
    public IEnumerable<Element> Teile(Zeichnung z)
    {
        if (Laenge < 1e-6 || Schichten.Count == 0) yield break;
        var richtung = U.Winkel * 180 / Math.PI;
        var q = 0.0;
        foreach (var s in Schichten)
        {
            if (s.Dicke <= 0)
            {
                yield return new Linie { A = P(0, q), B = P(Laenge, q), Ebene = Ebene, Strichstaerke = 0.5, Linientyp = Zeichnen.Linientyp.Gestrichelt };
                continue;
            }
            var q1 = q + s.Dicke;
            // Füllung nur zwischen den Hölzern
            var felder = new List<(double Von, double Bis)>();
            var von = 0.0;
            foreach (var m in Holzachsen(s))
            {
                var l0 = Math.Max(m - s.HolzBreite / 2, von);
                var l1 = Math.Min(m + s.HolzBreite / 2, Laenge);
                if (l0 - von > 1e-6) felder.Add((von, l0));
                if (l1 - l0 > 1e-6)
                {
                    var holz = Feld(l0, l1, q, q1);
                    yield return new Schraffur { Umriss = holz, Muster = Muster.Hirnholz, Ebene = "Holz", Strichstaerke = 0.18 };
                    yield return new Polylinie { Punkte = [.. holz], Geschlossen = true, Ebene = "Holz" };
                }
                von = Math.Max(von, l1);
            }
            if (Laenge - von > 1e-6) felder.Add((von, Laenge));
            if (s.Muster is Muster mu)
                foreach (var (l0, l1) in felder)
                    yield return new Schraffur
                    {
                        Umriss = Feld(l0, l1, q, q1), Muster = mu, Abstand = mu == Muster.Kreuz ? 1.5 : 2,
                        // Dämmung und Faserrichtung immer entlang der Schicht, auch in kurzen Feldern
                        WinkelGrad = mu is Muster.Daemmung or Muster.Laengsholz ? richtung : null,
                        Ebene = mu == Muster.Daemmung ? "Dämmung" : "Schraffur",
                    };
            yield return new Polylinie { Punkte = Feld(0, Laenge, q, q1), Geschlossen = true, Ebene = Ebene };
            q = q1;
        }
        if (MitMass && Gesamtdicke > 0)
            yield return new Bemassung { P1 = A, P2 = P(0, Gesamtdicke), Lage = A - U * (8 * z.Massstab) };
        if (MitText)
            foreach (var e in Beschriftung(z)) yield return e;
    }

    /// <summary>Hinweislinie quer durch alle Schichten mit einem Punkt je Schicht, am Ende die Liste der Schichten.</summary>
    private IEnumerable<Element> Beschriftung(Zeichnung z)
    {
        var f = z.Massstab;
        var l = Laenge * 0.8;
        var q = 0.0;
        double? erster = null;
        foreach (var s in Schichten)
        {
            var mitte = q + s.Dicke / 2;
            erster ??= mitte;
            yield return new Schraffur { Umriss = Darstellung.KreisPolygon(P(l, mitte), 0.5 * f, 10), Muster = Muster.Voll, Ebene = "Text" };
            q += s.Dicke;
        }
        var ende = P(l, q + 8 * f);
        yield return new Linie { A = P(l, erster ?? 0), B = ende, Ebene = "Text", Strichstaerke = 0.18 };

        var zeilen = Schichten.Select(s => s.Dicke > 0 ? $"{s.Name} {Zahl(s.Dicke)} mm" : s.Name).ToList();
        // Bei einem liegenden Aufbau steht oben in der Liste, was auch in der Zeichnung oben liegt
        var n = N;
        if (n.Y > 0.1) zeilen.Reverse();
        if (Name.Length > 0) zeilen.Insert(0, Name);
        const double hoehe = 2.5;
        var zeile = hoehe * Schrift.Zeilenabstand * f;
        var block = (zeilen.Count - 1) * zeile;
        // Position = Grundlinie der ersten Zeile
        var y = Math.Abs(n.Y) <= 0.1 ? block / 2 - hoehe * f / 2
            : n.Y > 0 ? block
            : -hoehe * f;
        var nachLinks = n.X < -0.1;
        yield return new Text
        {
            Position = ende + new Vec2((nachLinks ? -2 : 2) * f, y), Inhalt = string.Join("\n", zeilen), Hoehe = hoehe,
            Ausrichtung = nachLinks ? TextAusrichtung.Rechts : TextAusrichtung.Links,
        };
    }

    private static string Zahl(double v) => v.ToString("0.##", System.Globalization.CultureInfo.GetCultureInfo("de-DE"));

    public override IEnumerable<Kurve> Kurven(Zeichnung z) =>
        Teile(z).Where(t => t is Polylinie || t is Linie { Ebene: not "Text" }).SelectMany(t => t.Kurven(z));

    /// <summary>Einschließlich Beschriftung, damit sie im Plan nicht abgeschnitten wird.</summary>
    public override Rahmen Rahmen(Zeichnung z) =>
        Teile(z).Aggregate(Geometrie.Rahmen.Leer, (r, t) => r.Mit(t.Rahmen(z)));

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte()
    {
        foreach (var l in new[] { 0, Laenge })
        {
            var q = 0.0;
            yield return (P(l, 0), FangArt.Endpunkt);
            foreach (var s in Schichten.Where(s => s.Dicke > 0))
            {
                q += s.Dicke;
                yield return (P(l, q), FangArt.Endpunkt);
            }
        }
    }

    public override Element Abgebildet(Abbildung m) => Basis(new Aufbau
    {
        Name = Name, A = m.Auf(A), B = m.Auf(B), Rechts = m.Spiegelt ? !Rechts : Rechts,
        MitText = MitText, MitMass = MitMass, Schichten = Schichten.Select(s => s.Kopie()).ToList(),
    });

    // ---------- Vorlagen ----------

    private static Schicht S(string name, double dicke, Muster? muster = null, double holz = 0, double abstand = 625) =>
        new() { Name = name, Dicke = dicke, Muster = muster, HolzBreite = holz, HolzAbstand = abstand };

    /// <summary>Übliche Aufbauten als Ausgangspunkt, von innen nach außen bzw. von unten nach oben.</summary>
    public static IReadOnlyList<Aufbau> Vorlagen() =>
    [
        new()
        {
            Name = "Außenwand, verputzt",
            Schichten =
            [
                S("Gipskarton", 12.5), S("Installationsebene, Lattung 40/60", 40, Muster.Daemmung, 60),
                S("OSB/3, Stöße verklebt", 15, Muster.Diagonal), S("Ständer 60/160, Dämmung", 160, Muster.Daemmung, 60),
                S("Holzfaserplatte", 60, Muster.Kreuz), S("Putz", 8),
            ],
        },
        new()
        {
            Name = "Außenwand, Holzschalung",
            Schichten =
            [
                S("Gipskarton", 12.5), S("OSB/3, Stöße verklebt", 15, Muster.Diagonal),
                S("Ständer 60/200, Dämmung", 200, Muster.Daemmung, 60), S("Holzfaserplatte", 35, Muster.Kreuz),
                S("Lattung 30/50, Hinterlüftung", 30, null, 50), S("Holzschalung", 24, Muster.Laengsholz),
            ],
        },
        new()
        {
            Name = "Innenwand",
            Schichten = [S("Gipskarton", 12.5), S("Ständer 60/100, Dämmung", 100, Muster.Daemmung, 60), S("Gipskarton", 12.5)],
        },
        new()
        {
            Name = "Dach, Zwischensparrendämmung",
            Schichten =
            [
                S("Gipskarton", 12.5), S("Lattung 30/50", 30, Muster.Laengsholz), S("Dampfbremse", 0),
                S("Sparren 80/200, Dämmung", 200, Muster.Daemmung, 80, 800), S("Unterdeckplatte", 35, Muster.Kreuz),
                S("Konterlattung 40/60", 40, null, 60, 800), S("Lattung 30/50", 30, Muster.Laengsholz), S("Dachdeckung", 50),
            ],
        },
        new()
        {
            Name = "Dach, Aufsparrendämmung",
            Schichten =
            [
                S("Sparren 80/200, sichtbar", 200, null, 80, 800), S("Sichtschalung", 24, Muster.Laengsholz), S("Dampfbremse", 0),
                S("Aufsparrendämmung", 180, Muster.Kreuz), S("Unterdeckbahn", 0), S("Konterlattung 40/60", 40, null, 60, 800),
                S("Lattung 30/50", 30, Muster.Laengsholz), S("Dachdeckung", 50),
            ],
        },
        new()
        {
            Name = "Holzbalkendecke",
            Schichten =
            [
                S("Gipskarton", 12.5), S("Lattung 30/50", 30, Muster.Laengsholz), S("Balken 80/240", 240, null, 80),
                S("OSB/3", 22, Muster.Diagonal), S("Trittschalldämmung", 30, Muster.Kreuz),
                S("Estrich", 50, Muster.Beton), S("Bodenbelag", 15),
            ],
        },
    ];
}
