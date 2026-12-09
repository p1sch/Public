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
        var kandidaten = Kandidaten().Where(u => Schnitt.InPolygon(p, u)).ToList();
        if (UmschlosseneFlaeche(z, p) is { } frei) kandidaten.Add(frei);
        return kandidaten.OrderBy(u => Math.Abs(Schnitt.Flaeche(u))).FirstOrDefault()?.ToList();
    }

    /// <summary>
    /// Fläche um p, die von Wänden und Linien umschlossen ist (wie ein Farbeimer): Alle Kanten werden an ihren
    /// Schnittpunkten geteilt, dann wird vom nächsten Kantenstück rechts von p aus die Begrenzung abgelaufen,
    /// immer mit der Fläche zur Linken. Null, wenn p nicht umschlossen ist.
    /// </summary>
    public static List<Vec2>? UmschlosseneFlaeche(Zeichnung z, Vec2 p)
    {
        var strecken = new List<Strecke>();
        foreach (var e in z.Elemente.Where(z.Sichtbar))
        {
            switch (e)
            {
                case Wand w:
                {
                    var form = WandForm.Von(z, w);
                    strecken.AddRange(form.Kanten);
                    strecken.AddRange(form.Verschluss ?? []); // Türen und Fenster schließen den Raum
                    break;
                }
                case Linie l: strecken.Add(new Strecke(l.A, l.B)); break;
                case Polylinie pl: strecken.AddRange(pl.Strecken()); break;
            }
        }
        strecken.RemoveAll(s => s.Laenge < 1e-6);
        if (strecken.Count < 3) return null;

        // An allen Schnittpunkten teilen
        const double tol = 0.01;
        var teile = new List<(Vec2 a, Vec2 b)>();
        for (var i = 0; i < strecken.Count; i++)
        {
            var s = strecken[i];
            var d = s.B - s.A;
            var len = d.Laenge;
            var ts = new List<double> { 0, len };
            for (var j = 0; j < strecken.Count; j++)
            {
                if (i == j) continue;
                foreach (var q in Schnitt.StreckeStrecke(s, strecken[j])) ts.Add(Vec2.Skalar(q - s.A, d) / len);
                // Endpunkte der anderen Strecke, die auf dieser liegen (T-Stöße ohne echten Schnitt)
                foreach (var q in new[] { strecken[j].A, strecken[j].B })
                    if (s.Abstand(q) < tol) ts.Add(Vec2.Skalar(q - s.A, d) / len);
            }
            ts = ts.Select(t => Math.Clamp(t, 0, len)).OrderBy(t => t).ToList();
            for (var k = 0; k + 1 < ts.Count; k++)
                if (ts[k + 1] - ts[k] > tol) teile.Add((s.A + d * (ts[k] / len), s.A + d * (ts[k + 1] / len)));
        }

        // Knoten zusammenfassen
        var knoten = new List<Vec2>();
        int Knoten(Vec2 v)
        {
            for (var i = 0; i < knoten.Count; i++) if (Vec2.Abstand(knoten[i], v) < tol * 5) return i;
            knoten.Add(v);
            return knoten.Count - 1;
        }
        var nachbarn = new Dictionary<int, HashSet<int>>();
        foreach (var (a, b) in teile)
        {
            int ia = Knoten(a), ib = Knoten(b);
            if (ia == ib) continue;
            (nachbarn.TryGetValue(ia, out var na) ? na : nachbarn[ia] = []).Add(ib);
            (nachbarn.TryGetValue(ib, out var nb) ? nb : nachbarn[ib] = []).Add(ia);
        }

        // Startkante: die erste, die ein Strahl von p nach rechts trifft
        (int u, int v)? start = null;
        var bestX = double.MaxValue;
        foreach (var (u, ns) in nachbarn)
        foreach (var v in ns)
        {
            if (u > v) continue;
            var (a, b) = (knoten[u], knoten[v]);
            if ((a.Y > p.Y) == (b.Y > p.Y)) continue;
            var x = a.X + (p.Y - a.Y) / (b.Y - a.Y) * (b.X - a.X);
            if (x > p.X && x < bestX) { bestX = x; start = (u, v); }
        }
        if (start is not (int su, int sv)) return null;
        // so ausrichten, dass p links der Kante liegt
        if (Vec2.Kreuz(knoten[sv] - knoten[su], p - knoten[su]) < 0) (su, sv) = (sv, su);

        // Ablaufen: am Knoten die Kante nehmen, die von der Rückrichtung aus im Uhrzeigersinn als erste kommt
        var weg = new List<int> { su };
        var (von, nach) = (su, sv);
        for (var schritt = 0; ; schritt++)
        {
            if (schritt > 10000) return null;
            weg.Add(nach);
            var zurueck = (knoten[von] - knoten[nach]).Winkel;
            int? naechster = null;
            var besterWinkel = double.MaxValue;
            foreach (var c in nachbarn[nach])
            {
                if (c == von && nachbarn[nach].Count > 1) continue;
                var w = zurueck - (knoten[c] - knoten[nach]).Winkel; // im Uhrzeigersinn gemessen
                while (w <= 1e-9) w += 2 * Math.PI;
                if (w < besterWinkel) { besterWinkel = w; naechster = c; }
            }
            if (naechster is not int n) return null;
            (von, nach) = (nach, n);
            if (von == su && nach == sv) break;
        }
        weg.RemoveAt(weg.Count - 1); // Start doppelt
        var umlauf = weg.Select(i => knoten[i]).ToList();
        if (umlauf.Count < 3 || Schnitt.Flaeche(umlauf) <= 0 || !Schnitt.InPolygon(p, umlauf)) return null; // Außenseite

        // Liegen Kanten im Inneren, die nicht zur Begrenzung gehören (Insel, z. B. Klick in eine Ringwand),
        // ist die Fläche nicht einfach zusammenhängend: lieber nichts als eine falsche Fläche
        var begangen = new HashSet<(int, int)>();
        for (var i = 0; i < weg.Count; i++)
        {
            var (a, b) = (weg[i], weg[(i + 1) % weg.Count]);
            begangen.Add((Math.Min(a, b), Math.Max(a, b)));
        }
        foreach (var (u, ns) in nachbarn)
        foreach (var v in ns)
        {
            if (u > v || begangen.Contains((u, v))) continue;
            if (Schnitt.InPolygon(Vec2.Mitte(knoten[u], knoten[v]), umlauf)) return null;
        }
        return Vereinfacht(umlauf);
    }

    /// <summary>Punkte entfernen, die auf einer Geraden zwischen ihren Nachbarn liegen.</summary>
    private static List<Vec2> Vereinfacht(List<Vec2> p)
    {
        var erg = new List<Vec2>(p);
        for (var i = 0; i < erg.Count && erg.Count > 3;)
        {
            var a = erg[(i - 1 + erg.Count) % erg.Count];
            var b = erg[i];
            var c = erg[(i + 1) % erg.Count];
            if (Math.Abs(Vec2.Kreuz(b - a, c - b)) < 1e-6 * Math.Max(1, (b - a).Laenge * (c - b).Laenge)) erg.RemoveAt(i);
            else i++;
        }
        return erg;
    }
}
