using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

public enum RasterBild { Linien, Punkte, Kreuze }

/// <summary>Hilfsraster einer Zeichnung. Anzeige und Fang sind unabhängig; das Raster wird nie gedruckt oder exportiert.</summary>
public sealed class RasterEinstellung
{
    public bool Anzeigen { get; set; } = true;
    public bool Fangen { get; set; }

    /// <summary>Nur nahe an einem Rasterpunkt fangen, sonst bleibt der Punkt frei.</summary>
    public bool NurInDerNaehe { get; set; }

    /// <summary>Abstand in mm.</summary>
    public double X { get; set; } = 10;

    /// <summary>Abstand in y-Richtung, 0 = wie x.</summary>
    public double Y { get; set; }

    /// <summary>Jede wievielte Linie eine kräftigere Hauptlinie ist (1 = keine).</summary>
    public int HauptJede { get; set; } = 10;

    public Vec2 Ursprung { get; set; }
    public double WinkelGrad { get; set; }
    public RasterBild Bild { get; set; } = RasterBild.Linien;

    /// <summary>0 schwach, 1 mittel, 2 kräftig.</summary>
    public int Kraft { get; set; } = 1;

    [JsonIgnore] public double SchrittX => X > 0 ? X : 10;
    [JsonIgnore] public double SchrittY => Y > 0 ? Y : SchrittX;
    private double Rad => WinkelGrad * Math.PI / 180;

    public Vec2 ZuLokal(Vec2 p) => (p - Ursprung).Gedreht(-Rad);
    public Vec2 ZuWelt(Vec2 l) => Ursprung + l.Gedreht(Rad);

    /// <summary>Nächster Rasterpunkt.</summary>
    public Vec2 Einrasten(Vec2 p)
    {
        var l = ZuLokal(p);
        return ZuWelt(new Vec2(Math.Round(l.X / SchrittX) * SchrittX, Math.Round(l.Y / SchrittY) * SchrittY));
    }

    /// <summary>Punkte der Strecke auf den beiden Rasterlinien, die p am nächsten liegen.</summary>
    public IEnumerable<Vec2> SchnittMit(Strecke s, Vec2 p)
    {
        var (a, b, m) = (ZuLokal(s.A), ZuLokal(s.B), ZuLokal(p));
        var d = b - a;
        foreach (var t in new[]
                 {
                     (Math.Round(m.X / SchrittX) * SchrittX - a.X) / d.X,
                     (Math.Round(m.Y / SchrittY) * SchrittY - a.Y) / d.Y,
                 })
            if (double.IsFinite(t) && t is >= 0 and <= 1) yield return s.A + (s.B - s.A) * t;
    }

    public const double MindestPixel = 8;

    /// <summary>
    /// Was beim Zoom k (Pixel je mm) gezeigt wird: Faktoren auf den Rasterabstand für Neben- und Hauptlinien.
    /// Neben = 0, wenn Nebenlinien zu eng lägen; Haupt wird vergröbert, bis die Linien weit genug auseinander sind.
    /// </summary>
    public (long Neben, long Haupt) Stufen(double k)
    {
        var px = Math.Min(SchrittX, SchrittY) * k;
        long haupt = Math.Max(1, HauptJede);
        if (px <= 0) return (0, haupt);
        long[] folge = [2, 5, 10];
        var basis = haupt;
        long zehner = 1;
        while (haupt * px < MindestPixel && zehner < 1_000_000_000)
        {
            foreach (var f in folge)
            {
                haupt = basis * f * zehner;
                if (haupt * px >= MindestPixel) break;
            }
            zehner *= 10;
        }
        return (px >= MindestPixel ? 1 : 0, haupt);
    }
}
