using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Modell;

/// <summary>
/// Stabförmiges Holzbauteil (Balken, Sparren, Pfette, Stütze …).
/// Die Achse läuft von <see cref="Start"/> nach <see cref="Ende"/> entlang der
/// Mitte der Unterkante; der Querschnitt hängt symmetrisch darüber.
/// <see cref="Hochrichtung"/> gibt an, wohin die Querschnittshöhe zeigt.
/// </summary>
public sealed class Stab
{
    public Guid Id { get; init; } = Guid.NewGuid();
    public BauteilTyp Typ { get; set; } = BauteilTyp.Balken;
    public string Bezeichnung { get; set; } = "";
    public Vec3 Start { get; set; }
    public Vec3 Ende { get; set; }
    public Vec3 Hochrichtung { get; set; } = Vec3.EinsZ;
    public Querschnitt Querschnitt { get; set; } = new(100, 200);
    public Material Material { get; set; } = Material.KvhC24;

    /// <summary>Zugabe für die Zuschnittlänge, z. B. für Lotschnitte am First (mm).</summary>
    public double Zuschnittzugabe { get; set; }

    /// <summary>Gruppe, aus der das Bauteil erzeugt wurde (z. B. ein Dach). Null = frei gezeichnet.</summary>
    public Guid? ErzeugtVon { get; set; }

    /// <summary>Wird automatisch bei der Listen-Erstellung vergeben.</summary>
    public string? Positionsnummer { get; set; }


    [JsonIgnore]
    public double Achslaenge => (Ende - Start).Laenge;
    [JsonIgnore]
    public double Zuschnittlaenge => Achslaenge + Zuschnittzugabe;
    [JsonIgnore]
    public double VolumenM3 => Querschnitt.FlaecheMm2 * Zuschnittlaenge / 1e9;

    /// <summary>Lokales Achsensystem: X entlang der Achse, Z = Höhe, Y = Breite.</summary>
    public (Vec3 x, Vec3 y, Vec3 z) Achsen()
    {
        var x = (Ende - Start).Normiert();
        var hoch = Hochrichtung.Normiert();
        // Hochrichtung senkrecht zur Achse machen
        var z = (hoch - x * Vec3.Skalar(hoch, x)).Normiert();
        if (z.Laenge < 1e-9) // Achse parallel zur Hochrichtung (z. B. Stütze)
            z = Math.Abs(x.X) < 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        var y = Vec3.Kreuz(z, x).Normiert();
        return (x, y, z);
    }

    /// <summary>Die 8 Eckpunkte des Quaders (für 3D-Ansicht und Export).</summary>
    public Vec3[] Eckpunkte()
    {
        var (_, y, z) = Achsen();
        var hb = Querschnitt.Breite / 2;
        var h = Querschnitt.Hoehe;
        Vec3[] q = [y * -hb, y * hb, y * hb + z * h, y * -hb + z * h];
        return [.. q.Select(p => Start + p), .. q.Select(p => Ende + p)];
    }

    public Stab Kopie() => new()
    {
        Typ = Typ, Bezeichnung = Bezeichnung, Start = Start, Ende = Ende, Hochrichtung = Hochrichtung,
        Querschnitt = Querschnitt, Material = Material, Zuschnittzugabe = Zuschnittzugabe,
    };
}
