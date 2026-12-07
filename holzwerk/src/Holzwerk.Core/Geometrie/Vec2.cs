using System.Text.Json.Serialization;

namespace Holzwerk.Core.Geometrie;

/// <summary>Punkt bzw. Vektor in der Ebene. Alle Maße in Millimetern (Naturmaß).</summary>
public readonly record struct Vec2(double X, double Y)
{
    public static readonly Vec2 Null = new(0, 0);

    public static Vec2 operator +(Vec2 a, Vec2 b) => new(a.X + b.X, a.Y + b.Y);
    public static Vec2 operator -(Vec2 a, Vec2 b) => new(a.X - b.X, a.Y - b.Y);
    public static Vec2 operator *(Vec2 a, double s) => new(a.X * s, a.Y * s);
    public static Vec2 operator *(double s, Vec2 a) => new(a.X * s, a.Y * s);
    public static Vec2 operator -(Vec2 a) => new(-a.X, -a.Y);

    [JsonIgnore] public double Laenge => Math.Sqrt(X * X + Y * Y);
    [JsonIgnore] public double Winkel => Math.Atan2(Y, X);

    public Vec2 Normiert()
    {
        var l = Laenge;
        return l < 1e-12 ? Null : new Vec2(X / l, Y / l);
    }

    /// <summary>Um 90° gegen den Uhrzeigersinn gedreht.</summary>
    public Vec2 Senkrecht() => new(-Y, X);

    public Vec2 Gedreht(double rad)
    {
        var c = Math.Cos(rad);
        var s = Math.Sin(rad);
        return new Vec2(X * c - Y * s, X * s + Y * c);
    }

    public static double Skalar(Vec2 a, Vec2 b) => a.X * b.X + a.Y * b.Y;
    public static double Kreuz(Vec2 a, Vec2 b) => a.X * b.Y - a.Y * b.X;
    public static double Abstand(Vec2 a, Vec2 b) => (a - b).Laenge;
    public static Vec2 Mitte(Vec2 a, Vec2 b) => new((a.X + b.X) / 2, (a.Y + b.Y) / 2);
    public static Vec2 AusWinkel(double rad, double laenge = 1) => new(Math.Cos(rad) * laenge, Math.Sin(rad) * laenge);

    public override string ToString() => $"({X:0.##}; {Y:0.##})";
}

/// <summary>Rechteck parallel zu den Achsen.</summary>
public readonly record struct Rahmen(double MinX, double MinY, double MaxX, double MaxY)
{
    public static readonly Rahmen Leer = new(double.MaxValue, double.MaxValue, double.MinValue, double.MinValue);
    public bool IstLeer => MinX > MaxX || MinY > MaxY;
    public double Breite => MaxX - MinX;
    public double Hoehe => MaxY - MinY;
    public Vec2 Mitte => new((MinX + MaxX) / 2, (MinY + MaxY) / 2);

    public Rahmen Mit(Vec2 p) => new(Math.Min(MinX, p.X), Math.Min(MinY, p.Y), Math.Max(MaxX, p.X), Math.Max(MaxY, p.Y));
    public Rahmen Mit(Rahmen r) => r.IstLeer ? this : IstLeer ? r : new(Math.Min(MinX, r.MinX), Math.Min(MinY, r.MinY), Math.Max(MaxX, r.MaxX), Math.Max(MaxY, r.MaxY));
    public Rahmen Erweitert(double d) => IstLeer ? this : new(MinX - d, MinY - d, MaxX + d, MaxY + d);
    public bool Enthaelt(Vec2 p) => p.X >= MinX && p.X <= MaxX && p.Y >= MinY && p.Y <= MaxY;
    public bool Enthaelt(Rahmen r) => !r.IstLeer && r.MinX >= MinX && r.MaxX <= MaxX && r.MinY >= MinY && r.MaxY <= MaxY;
    public bool Schneidet(Rahmen r) => !IstLeer && !r.IstLeer && r.MinX <= MaxX && r.MaxX >= MinX && r.MinY <= MaxY && r.MaxY >= MinY;

    public static Rahmen Aus(Vec2 a, Vec2 b) => new(Math.Min(a.X, b.X), Math.Min(a.Y, b.Y), Math.Max(a.X, b.X), Math.Max(a.Y, b.Y));
}

/// <summary>Affine Abbildung p' = (A·x + B·y + C, D·x + E·y + F) für Verschieben, Drehen, Spiegeln.</summary>
public readonly record struct Abbildung(double A, double B, double C, double D, double E, double F)
{
    public static readonly Abbildung Identitaet = new(1, 0, 0, 0, 1, 0);

    public Vec2 Auf(Vec2 p) => new(A * p.X + B * p.Y + C, D * p.X + E * p.Y + F);

    /// <summary>Nur die lineare Wirkung (für Richtungen).</summary>
    public Vec2 Richtung(Vec2 v) => new(A * v.X + B * v.Y, D * v.X + E * v.Y);

    public double Determinante => A * E - B * D;
    public bool Spiegelt => Determinante < 0;

    /// <summary>Zuerst this, dann n.</summary>
    public Abbildung Dann(Abbildung n) => new(
        n.A * A + n.B * D, n.A * B + n.B * E, n.A * C + n.B * F + n.C,
        n.D * A + n.E * D, n.D * B + n.E * E, n.D * C + n.E * F + n.F);

    public static Abbildung Verschiebung(Vec2 d) => new(1, 0, d.X, 0, 1, d.Y);

    public static Abbildung Drehung(Vec2 zentrum, double rad)
    {
        var c = Math.Cos(rad);
        var s = Math.Sin(rad);
        return Verschiebung(-zentrum).Dann(new(c, -s, 0, s, c, 0)).Dann(Verschiebung(zentrum));
    }

    /// <summary>Spiegelung an der Geraden durch a und b.</summary>
    public static Abbildung Spiegelung(Vec2 a, Vec2 b)
    {
        var w = 2 * (b - a).Winkel;
        var c = Math.Cos(w);
        var s = Math.Sin(w);
        return Verschiebung(-a).Dann(new(c, s, 0, s, -c, 0)).Dann(Verschiebung(a));
    }

    public static Abbildung Skalierung(Vec2 zentrum, double f) =>
        Verschiebung(-zentrum).Dann(new(f, 0, 0, 0, f, 0)).Dann(Verschiebung(zentrum));
}
