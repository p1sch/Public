using System.Text.Json.Serialization;
namespace Holzwerk.Core.Geometrie;

/// <summary>Punkt bzw. Vektor im Raum. Alle Maße in Millimetern.</summary>
public readonly record struct Vec3(double X, double Y, double Z)
{
    public static readonly Vec3 Null = new(0, 0, 0);
    public static readonly Vec3 EinsZ = new(0, 0, 1);

    public static Vec3 operator +(Vec3 a, Vec3 b) => new(a.X + b.X, a.Y + b.Y, a.Z + b.Z);
    public static Vec3 operator -(Vec3 a, Vec3 b) => new(a.X - b.X, a.Y - b.Y, a.Z - b.Z);
    public static Vec3 operator *(Vec3 a, double s) => new(a.X * s, a.Y * s, a.Z * s);
    public static Vec3 operator -(Vec3 a) => new(-a.X, -a.Y, -a.Z);

    [JsonIgnore]
    public double Laenge => Math.Sqrt(X * X + Y * Y + Z * Z);

    public Vec3 Normiert()
    {
        var l = Laenge;
        return l < 1e-12 ? Null : this * (1.0 / l);
    }

    public static double Skalar(Vec3 a, Vec3 b) => a.X * b.X + a.Y * b.Y + a.Z * b.Z;

    public static Vec3 Kreuz(Vec3 a, Vec3 b) =>
        new(a.Y * b.Z - a.Z * b.Y, a.Z * b.X - a.X * b.Z, a.X * b.Y - a.Y * b.X);

    public override string ToString() => $"({X:0.#}; {Y:0.#}; {Z:0.#})";
}
