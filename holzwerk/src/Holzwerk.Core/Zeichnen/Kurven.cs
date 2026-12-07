using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Grundkurve für Fang, Treffer und Schnittpunkte: Strecke oder Kreisbogen.</summary>
public abstract record Kurve
{
    public abstract Rahmen Rahmen { get; }
    public abstract Vec2 NaechsterPunkt(Vec2 p);
    public double Abstand(Vec2 p) => Vec2.Abstand(p, NaechsterPunkt(p));
}

public sealed record Strecke(Vec2 A, Vec2 B) : Kurve
{
    public override Rahmen Rahmen => Rahmen.Aus(A, B);
    public double Laenge => Vec2.Abstand(A, B);

    public override Vec2 NaechsterPunkt(Vec2 p)
    {
        var d = B - A;
        var l2 = Vec2.Skalar(d, d);
        if (l2 < 1e-18) return A;
        var t = Math.Clamp(Vec2.Skalar(p - A, d) / l2, 0, 1);
        return A + d * t;
    }

    /// <summary>Lotfußpunkt auf der unendlichen Geraden.</summary>
    public Vec2 Lotfuss(Vec2 p)
    {
        var d = B - A;
        var l2 = Vec2.Skalar(d, d);
        return l2 < 1e-18 ? A : A + d * (Vec2.Skalar(p - A, d) / l2);
    }
}

/// <summary>Kreisbogen gegen den Uhrzeigersinn von Start nach Ende (Bogenmaß). Vollkreis: Ende = Start + 2π.</summary>
public sealed record Kreisbogen(Vec2 M, double R, double Start, double Ende) : Kurve
{
    public bool IstVollkreis => Ende - Start >= 2 * Math.PI - 1e-9;
    public double Spanne => Ende - Start;
    public Vec2 PunktBei(double w) => M + Vec2.AusWinkel(w, R);
    public Vec2 StartPunkt => PunktBei(Start);
    public Vec2 EndPunkt => PunktBei(Ende);

    public bool EnthaeltWinkel(double w)
    {
        if (IstVollkreis) return true;
        var d = Norm(w - Start);
        return d <= Spanne + 1e-9;
    }

    public static double Norm(double w)
    {
        var r = w % (2 * Math.PI);
        return r < 0 ? r + 2 * Math.PI : r;
    }

    public override Rahmen Rahmen
    {
        get
        {
            var r = Rahmen.Leer.Mit(StartPunkt).Mit(EndPunkt);
            for (var k = 0; k < 4; k++)
            {
                var w = k * Math.PI / 2;
                if (EnthaeltWinkel(w)) r = r.Mit(PunktBei(w));
            }
            return r;
        }
    }

    public override Vec2 NaechsterPunkt(Vec2 p)
    {
        var v = p - M;
        var w = v.Laenge < 1e-12 ? Start : v.Winkel;
        if (EnthaeltWinkel(w)) return PunktBei(w);
        return Vec2.Abstand(p, StartPunkt) <= Vec2.Abstand(p, EndPunkt) ? StartPunkt : EndPunkt;
    }
}

public static class Schnitt
{
    public static IEnumerable<Vec2> Von(Kurve a, Kurve b) => (a, b) switch
    {
        (Strecke s, Strecke t) => StreckeStrecke(s, t),
        (Strecke s, Kreisbogen k) => StreckeBogen(s, k),
        (Kreisbogen k, Strecke s) => StreckeBogen(s, k),
        (Kreisbogen k, Kreisbogen l) => BogenBogen(k, l),
        _ => [],
    };

    public static IEnumerable<Vec2> StreckeStrecke(Strecke s, Strecke t)
    {
        var r = s.B - s.A;
        var q = t.B - t.A;
        var n = Vec2.Kreuz(r, q);
        if (Math.Abs(n) < 1e-12) yield break;
        var u = Vec2.Kreuz(t.A - s.A, q) / n;
        var v = Vec2.Kreuz(t.A - s.A, r) / n;
        const double e = 1e-9;
        if (u >= -e && u <= 1 + e && v >= -e && v <= 1 + e) yield return s.A + r * u;
    }

    /// <summary>Schnittpunkte der unendlichen Geraden s mit dem Kreis (ohne Bogenprüfung), als Parameter t auf s.</summary>
    public static IEnumerable<double> GeradeKreis(Vec2 a, Vec2 b, Vec2 m, double r)
    {
        var d = b - a;
        var f = a - m;
        var aa = Vec2.Skalar(d, d);
        if (aa < 1e-18) yield break;
        var bb = 2 * Vec2.Skalar(f, d);
        var cc = Vec2.Skalar(f, f) - r * r;
        var disk = bb * bb - 4 * aa * cc;
        if (disk < 0) yield break;
        var w = Math.Sqrt(disk);
        yield return (-bb - w) / (2 * aa);
        if (w > 1e-12) yield return (-bb + w) / (2 * aa);
    }

    public static IEnumerable<Vec2> StreckeBogen(Strecke s, Kreisbogen k)
    {
        foreach (var t in GeradeKreis(s.A, s.B, k.M, k.R))
        {
            if (t < -1e-9 || t > 1 + 1e-9) continue;
            var p = s.A + (s.B - s.A) * t;
            if (k.EnthaeltWinkel((p - k.M).Winkel)) yield return p;
        }
    }

    public static IEnumerable<Vec2> BogenBogen(Kreisbogen k, Kreisbogen l)
    {
        var d = Vec2.Abstand(k.M, l.M);
        if (d < 1e-9 || d > k.R + l.R + 1e-9 || d < Math.Abs(k.R - l.R) - 1e-9) yield break;
        var a = (k.R * k.R - l.R * l.R + d * d) / (2 * d);
        var h = Math.Sqrt(Math.Max(0, k.R * k.R - a * a));
        var e = (l.M - k.M) * (1 / d);
        var p = k.M + e * a;
        foreach (var q in h < 1e-9 ? new[] { p } : new[] { p + e.Senkrecht() * h, p - e.Senkrecht() * h })
            if (k.EnthaeltWinkel((q - k.M).Winkel) && l.EnthaeltWinkel((q - l.M).Winkel)) yield return q;
    }

    /// <summary>Liegt p im Polygon (gerade-ungerade-Regel)?</summary>
    public static bool InPolygon(Vec2 p, IReadOnlyList<Vec2> poly)
    {
        var innen = false;
        for (int i = 0, j = poly.Count - 1; i < poly.Count; j = i++)
        {
            var a = poly[i];
            var b = poly[j];
            if ((a.Y > p.Y) != (b.Y > p.Y) && p.X < (b.X - a.X) * (p.Y - a.Y) / (b.Y - a.Y) + a.X)
                innen = !innen;
        }
        return innen;
    }

    /// <summary>Schneidet die Strecke a–b mit dem Polygon und liefert die Stücke im Inneren.</summary>
    public static IEnumerable<(Vec2, Vec2)> StreckeImPolygon(Vec2 a, Vec2 b, IReadOnlyList<Vec2> poly)
    {
        var ts = new List<double> { 0, 1 };
        var r = b - a;
        for (int i = 0, j = poly.Count - 1; i < poly.Count; j = i++)
        {
            var q = poly[i] - poly[j];
            var n = Vec2.Kreuz(r, q);
            if (Math.Abs(n) < 1e-12) continue;
            var u = Vec2.Kreuz(poly[j] - a, q) / n;
            var v = Vec2.Kreuz(poly[j] - a, r) / n;
            if (u > 0 && u < 1 && v >= 0 && v <= 1) ts.Add(u);
        }
        ts.Sort();
        for (var i = 0; i < ts.Count - 1; i++)
        {
            if (ts[i + 1] - ts[i] < 1e-9) continue;
            var mitte = a + r * ((ts[i] + ts[i + 1]) / 2);
            if (InPolygon(mitte, poly)) yield return (a + r * ts[i], a + r * ts[i + 1]);
        }
    }

    public static double Flaeche(IReadOnlyList<Vec2> poly)
    {
        double s = 0;
        for (int i = 0, j = poly.Count - 1; i < poly.Count; j = i++) s += Vec2.Kreuz(poly[j], poly[i]);
        return s / 2;
    }
}
