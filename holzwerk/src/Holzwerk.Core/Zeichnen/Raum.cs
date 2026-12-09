using System.Globalization;
using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>
/// Raum mit Umriss und Raumstempel (Name, Fläche, Umfang). Der Faktor gibt an, mit welchem Anteil die
/// Grundfläche zur Wohnfläche zählt (WoFlV: 1 = voll, 0,5 = Höhe 1–2 m oder unbeheizter Wintergarten,
/// 0,25 = Balkon/Terrasse, 0 = unter 1 m Höhe).
/// </summary>
public sealed class Raum : Element
{
    public List<Vec2> Umriss { get; set; } = [];
    public string Name { get; set; } = "Raum";
    public double Faktor { get; set; } = 1;

    /// <summary>Mitte der ersten Stempelzeile (Grundlinie), im Naturmaß.</summary>
    public Vec2 StempelPosition { get; set; }

    /// <summary>Schrifthöhe des Stempels auf dem Papier in mm.</summary>
    public double Texthoehe { get; set; } = 2.5;

    public Raum() { Ebene = "Räume"; }

    /// <summary>Grundfläche in mm².</summary>
    [JsonIgnore] public double Flaeche => Math.Abs(Schnitt.Flaeche(Umriss));

    /// <summary>Angerechnete Fläche (Grundfläche × Faktor) in mm².</summary>
    [JsonIgnore] public double Angerechnet => Flaeche * Faktor;

    [JsonIgnore] public double Umfang => Rand().Sum(s => s.Laenge);

    public IEnumerable<Strecke> Rand()
    {
        for (int i = 0, j = Umriss.Count - 1; i < Umriss.Count; j = i++) yield return new Strecke(Umriss[j], Umriss[i]);
    }

    private static readonly CultureInfo De = CultureInfo.GetCultureInfo("de-DE");
    public static string Qm(double mm2) => (mm2 / 1e6).ToString("0.00", De) + " m²";
    public static string M(double mm) => (mm / 1000).ToString("0.00", De) + " m";
    public static string Prozent(double f) => (f * 100).ToString("0.#", De) + " %";

    /// <summary>Zeilen des Raumstempels.</summary>
    public IEnumerable<string> Stempel()
    {
        yield return Name;
        yield return "A = " + Qm(Flaeche);
        if (Math.Abs(Faktor - 1) > 1e-9) yield return $"Wfl. {Prozent(Faktor)} = {Qm(Angerechnet)}";
        yield return "U = " + M(Umfang);
    }

    /// <summary>Umriss des Stempels (für Auswahl und Fang).</summary>
    public Vec2[] StempelUmriss(Zeichnung z)
    {
        var h = Texthoehe * z.Massstab;
        var zeilen = Stempel().ToList();
        var b = zeilen.Max(Schrift.Breite) * h;
        var unten = StempelPosition.Y - (zeilen.Count - 1) * h * Schrift.Zeilenabstand - h * 0.3;
        var oben = StempelPosition.Y + h * 1.1;
        return [new(StempelPosition.X - b / 2, unten), new(StempelPosition.X + b / 2, unten),
                new(StempelPosition.X + b / 2, oben), new(StempelPosition.X - b / 2, oben)];
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z)
    {
        // Nur der Stempel zählt als Geometrie: die Raumgrenze soll Stutzen, Dehnen und Fang nicht stören
        var u = StempelUmriss(z);
        return [new Strecke(u[0], u[1]), new Strecke(u[1], u[2]), new Strecke(u[2], u[3]), new Strecke(u[3], u[0])];
    }

    public override Rahmen Rahmen(Zeichnung z) =>
        Umriss.Aggregate(base.Rahmen(z), (r, p) => r.Mit(p));

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte() => [(StempelPosition, FangArt.Endpunkt)];

    public override Element Abgebildet(Abbildung m) => Basis(new Raum
    {
        Umriss = Umriss.Select(m.Auf).ToList(), Name = Name, Faktor = Faktor,
        StempelPosition = m.Auf(StempelPosition), Texthoehe = Texthoehe,
    });

    /// <summary>Guter Platz für den Stempel: Schwerpunkt, falls er im Raum liegt, sonst ein Punkt im Inneren.</summary>
    public static Vec2 Innenpunkt(IReadOnlyList<Vec2> u)
    {
        double a = 0, cx = 0, cy = 0;
        for (int i = 0, j = u.Count - 1; i < u.Count; j = i++)
        {
            var k = u[j].X * u[i].Y - u[i].X * u[j].Y;
            a += k;
            cx += (u[j].X + u[i].X) * k;
            cy += (u[j].Y + u[i].Y) * k;
        }
        if (Math.Abs(a) > 1e-9)
        {
            var s = new Vec2(cx / (3 * a), cy / (3 * a));
            if (Schnitt.InPolygon(s, u)) return s;
        }
        // L-förmige Räume u. Ä.: waagrechte Linie durch die Mitte, längstes Stück im Inneren
        var ys = u.Select(p => p.Y).ToList();
        var y = (ys.Min() + ys.Max()) / 2 + 1e-6;
        var xs = new List<double>();
        for (int i = 0, j = u.Count - 1; i < u.Count; j = i++)
        {
            var (p, q) = (u[j], u[i]);
            if ((p.Y > y) != (q.Y > y)) xs.Add(p.X + (y - p.Y) / (q.Y - p.Y) * (q.X - p.X));
        }
        xs.Sort();
        var best = (len: -1.0, x: u[0].X);
        for (var i = 0; i + 1 < xs.Count; i += 2)
            if (xs[i + 1] - xs[i] > best.len) best = (xs[i + 1] - xs[i], (xs[i] + xs[i + 1]) / 2);
        return new Vec2(best.x, y);
    }
}

/// <summary>Wohnflächen-Aufstellung einer Zeichnung.</summary>
public static class Flaechen
{
    public sealed record Zeile(string Name, double Grundflaeche, double Faktor, double Angerechnet);

    public static List<Zeile> Aufstellung(Zeichnung z) =>
        z.Elemente.OfType<Raum>().Where(z.Sichtbar)
            .OrderBy(r => r.Name, StringComparer.CurrentCultureIgnoreCase)
            .Select(r => new Zeile(r.Name, r.Flaeche, r.Faktor, r.Angerechnet)).ToList();

    /// <summary>Aufstellung als Text (für Anzeige und Zwischenablage, Tabulator-getrennt für Excel).</summary>
    public static string AlsText(Zeichnung z)
    {
        var zeilen = Aufstellung(z);
        var sb = new System.Text.StringBuilder();
        sb.AppendLine("Raum\tGrundfläche\tFaktor\tWohnfläche");
        foreach (var r in zeilen)
            sb.AppendLine($"{r.Name}\t{Raum.Qm(r.Grundflaeche)}\t{Raum.Prozent(r.Faktor)}\t{Raum.Qm(r.Angerechnet)}");
        sb.AppendLine($"Summe\t{Raum.Qm(zeilen.Sum(r => r.Grundflaeche))}\t\t{Raum.Qm(zeilen.Sum(r => r.Angerechnet))}");
        return sb.ToString();
    }
}

/// <summary>Geschlossene Konturen in einer Zeichnung finden (für Schraffur und Räume).</summary>
public static class Konturen
{
    /// <summary>Kleinste geschlossene Kontur (geschlossene Polylinie, Kreis, Schraffurumriss), die p enthält.</summary>
    public static List<Vec2>? Bei(Zeichnung z, Vec2 p)
    {
        IEnumerable<List<Vec2>> Kandidaten()
        {
            foreach (var e in z.Elemente.Where(z.Sichtbar))
            {
                switch (e)
                {
                    case Polylinie { Geschlossen: true } pl when pl.Punkte.Count >= 3: yield return pl.Punkte; break;
                    case Kreis k: yield return Darstellung.KreisPolygon(k.Mitte, k.Radius, 72); break;
                }
            }
        }
        return Kandidaten().Where(u => Schnitt.InPolygon(p, u))
            .OrderBy(u => Math.Abs(Schnitt.Flaeche(u))).FirstOrDefault()?.ToList();
    }
}
