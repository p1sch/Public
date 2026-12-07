using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Erzeugt die Linien eines Schraffurmusters, auf den Umriss zugeschnitten.</summary>
public static class SchraffurMuster
{
    public static IEnumerable<Primitiv> Erzeuge(Zeichnung z, Schraffur s, Stil st)
    {
        if (s.Umriss.Count < 3) yield break;
        var dur = st with { Typ = Linientyp.Durchgezogen };
        var poly = s.Umriss;
        var abstand = Math.Max(0.3, s.Abstand) * z.Massstab;

        if (s.MitRand)
            foreach (var r in s.Rand()) yield return new StrichP(r.A, r.B, st, s);

        switch (s.Muster)
        {
            case Muster.Voll:
                yield return new FlaecheP(poly, dur, s);
                break;

            case Muster.Diagonal:
                foreach (var p in Parallelen(poly, s.WinkelGrad ?? 45, abstand)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                break;

            case Muster.Kreuz:
                foreach (var w in new[] { s.WinkelGrad ?? 45, (s.WinkelGrad ?? 45) + 90 })
                foreach (var p in Parallelen(poly, w, abstand)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                break;

            case Muster.Hirnholz:
                // Rechteck im Schnitt: beide Diagonalen (gängige Darstellung von Kantholz im Querschnitt)
                if (poly.Count == 4)
                {
                    foreach (var (a, b) in new[] { (poly[0], poly[2]), (poly[1], poly[3]) })
                    foreach (var p in Schnitt.StreckeImPolygon(a, b, poly)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                }
                else
                {
                    foreach (var w in new[] { 45.0, 135.0 })
                    foreach (var p in Parallelen(poly, w, abstand * 3)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                }
                break;

            case Muster.Laengsholz:
                foreach (var p in Maserung(poly, s.WinkelGrad ?? LaengsteKante(poly), abstand))
                    yield return new StrichP(p.Item1, p.Item2, dur, s);
                break;

            case Muster.Daemmung:
                foreach (var p in Zickzack(poly, s.WinkelGrad ?? LaengsteKante(poly)))
                    yield return new StrichP(p.Item1, p.Item2, dur, s);
                break;

            case Muster.Beton:
                foreach (var p in Parallelen(poly, s.WinkelGrad ?? 45, abstand * 2)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                foreach (var pkt in Punkte(poly, abstand))
                    yield return new FlaecheP(Darstellung.KreisPolygon(pkt, abstand * 0.08, 6), dur, s);
                break;

            case Muster.Erdreich:
                foreach (var p in Strichgruppen(poly, s.WinkelGrad ?? 45, abstand)) yield return new StrichP(p.Item1, p.Item2, dur, s);
                break;
        }
    }

    /// <summary>Richtung der längsten Umrisskante in Grad.</summary>
    public static double LaengsteKante(IReadOnlyList<Vec2> poly)
    {
        var best = 0.0;
        var w = 0.0;
        for (int i = 0, j = poly.Count - 1; i < poly.Count; j = i++)
        {
            var d = poly[i] - poly[j];
            if (d.Laenge > best) { best = d.Laenge; w = d.Winkel; }
        }
        return w * 180 / Math.PI;
    }

    /// <summary>Lokales Koordinatensystem: u entlang winkel, v quer dazu. Liefert Ausdehnung des Umrisses darin.</summary>
    private static (Vec2 u, Vec2 v, double u0, double u1, double v0, double v1) Rahmen(IReadOnlyList<Vec2> poly, double winkelGrad)
    {
        var u = Vec2.AusWinkel(winkelGrad * Math.PI / 180);
        var v = u.Senkrecht();
        double u0 = double.MaxValue, u1 = double.MinValue, v0 = double.MaxValue, v1 = double.MinValue;
        foreach (var p in poly)
        {
            var a = Vec2.Skalar(p, u);
            var b = Vec2.Skalar(p, v);
            u0 = Math.Min(u0, a); u1 = Math.Max(u1, a);
            v0 = Math.Min(v0, b); v1 = Math.Max(v1, b);
        }
        return (u, v, u0, u1, v0, v1);
    }

    private const int MaxLinien = 5000;

    public static IEnumerable<(Vec2, Vec2)> Parallelen(IReadOnlyList<Vec2> poly, double winkelGrad, double abstand)
    {
        var (u, v, u0, u1, v0, v1) = Rahmen(poly, winkelGrad);
        // Linien an einem festen Raster ausrichten, damit benachbarte Flächen zusammenpassen
        var k0 = Math.Ceiling(v0 / abstand);
        var k1 = Math.Floor(v1 / abstand);
        if (k1 - k0 > MaxLinien) yield break;
        for (var k = k0; k <= k1; k++)
        {
            var a = u * (u0 - 1) + v * (k * abstand);
            var b = u * (u1 + 1) + v * (k * abstand);
            foreach (var p in Schnitt.StreckeImPolygon(a, b, poly)) yield return p;
        }
    }

    /// <summary>Holzmaserung: leicht gewellte Linien in Faserrichtung.</summary>
    private static IEnumerable<(Vec2, Vec2)> Maserung(IReadOnlyList<Vec2> poly, double winkelGrad, double abstand)
    {
        var (u, v, u0, u1, v0, v1) = Rahmen(poly, winkelGrad);
        var schritt = abstand * 1.5;
        var welle = abstand * 0.25;
        var welleL = abstand * 8;
        var zeilen = (int)Math.Ceiling((v1 - v0) / schritt);
        if (zeilen > MaxLinien / 10) yield break;
        for (var k = 0; k <= zeilen; k++)
        {
            var vk = v0 + (k + 0.5) * schritt;
            var phase = k * 1.7;
            Vec2? vorher = null;
            var n = Math.Max(2, (int)Math.Ceiling((u1 - u0) / (welleL / 8)));
            if (n > 2000) yield break;
            for (var i = 0; i <= n; i++)
            {
                var uk = u0 + (u1 - u0) * i / n;
                var p = u * uk + v * (vk + welle * Math.Sin(uk / welleL * 2 * Math.PI + phase));
                if (vorher is Vec2 q)
                    foreach (var s in Schnitt.StreckeImPolygon(q, p, poly)) yield return s;
                vorher = p;
            }
        }
    }

    /// <summary>Weiche Dämmung: Zickzack über die ganze Dämmstärke (quer zur Richtung winkel).</summary>
    private static IEnumerable<(Vec2, Vec2)> Zickzack(IReadOnlyList<Vec2> poly, double winkelGrad)
    {
        var (u, v, u0, u1, v0, v1) = Rahmen(poly, winkelGrad);
        var dicke = v1 - v0;
        if (dicke < 1e-6) yield break;
        var schritt = dicke / 2; // halbe Dämmstärke je Strich
        var n = (int)Math.Ceiling((u1 - u0) / schritt);
        if (n > MaxLinien) yield break;
        for (var i = 0; i < n; i++)
        {
            var ua = u0 + i * schritt;
            var ub = ua + schritt;
            var (va, vb) = i % 2 == 0 ? (v0, v1) : (v1, v0);
            foreach (var s in Schnitt.StreckeImPolygon(u * ua + v * va, u * ub + v * vb, poly)) yield return s;
        }
    }

    private static IEnumerable<Vec2> Punkte(IReadOnlyList<Vec2> poly, double abstand)
    {
        var (u, v, u0, u1, v0, v1) = Rahmen(poly, 0);
        var s = abstand * 1.3;
        var anzahl = (u1 - u0) / s * ((v1 - v0) / s);
        if (anzahl > MaxLinien) yield break;
        var zufall = new Random(7);
        for (var a = u0 + s / 2; a < u1; a += s)
        for (var b = v0 + s / 2; b < v1; b += s)
        {
            var p = u * (a + (zufall.NextDouble() - 0.5) * s * 0.6) + v * (b + (zufall.NextDouble() - 0.5) * s * 0.6);
            if (Schnitt.InPolygon(p, poly)) yield return p;
        }
    }

    private static IEnumerable<(Vec2, Vec2)> Strichgruppen(IReadOnlyList<Vec2> poly, double winkelGrad, double abstand)
    {
        var i = 0;
        foreach (var p in Parallelen(poly, winkelGrad, abstand))
        {
            // Gruppen aus 3 Linien, dann Lücke
            if (i++ % 4 != 3) yield return p;
        }
    }
}
