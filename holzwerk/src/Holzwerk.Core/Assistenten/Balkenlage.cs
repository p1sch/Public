using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using System.Text.Json.Serialization;

namespace Holzwerk.Core.Assistenten;

/// <summary>
/// Parametrische Balkenlage: gleichmäßig verteilte Balken über einem Rechteck.
/// Ursprung = Ecke unten links, Unterkante Balken. Die Balken spannen in X-Richtung
/// (bzw. Y-Richtung, wenn <see cref="SpanntInY"/>), verteilt über die andere Richtung.
/// </summary>
public sealed class Balkenlage
{
    public Guid Id { get; init; } = Guid.NewGuid();
    public string Name { get; set; } = "Balkenlage";
    public Vec3 Ursprung { get; set; } = Vec3.Null;

    /// <summary>Balkenlänge (Spannrichtung), mm.</summary>
    public double Spannweite { get; set; } = 5000;

    /// <summary>Breite des Feldes, über das die Balken verteilt werden, mm.</summary>
    public double Feldbreite { get; set; } = 8000;

    public bool SpanntInY { get; set; }
    public double AbstandMax { get; set; } = 625;
    public Querschnitt Balken { get; set; } = new(100, 220);
    public Material Material { get; set; } = Material.KvhC24;
    public BauteilTyp Typ { get; set; } = BauteilTyp.Balken;

    [JsonIgnore]
    public int Anzahl => Math.Max(2, (int)Math.Ceiling((Feldbreite - Balken.Breite) / AbstandMax - 1e-9) + 1);

    [JsonIgnore]
    public double Abstand => (Feldbreite - Balken.Breite) / (Anzahl - 1);

    public void Pruefe()
    {
        if (Spannweite <= 0 || Feldbreite <= 0) throw new ArgumentException($"{Name}: Spannweite und Feldbreite müssen größer 0 sein.");
        if (AbstandMax < Balken.Breite) throw new ArgumentException($"{Name}: Abstand ist kleiner als die Balkenbreite.");
        if (Feldbreite < Balken.Breite) throw new ArgumentException($"{Name}: Feld ist schmaler als ein Balken.");
    }

    public IReadOnlyList<Stab> Erzeuge()
    {
        Pruefe();
        var liste = new List<Stab>();
        for (var i = 0; i < Anzahl; i++)
        {
            var q = Balken.Breite / 2 + i * Abstand;
            var (a, e) = SpanntInY
                ? (new Vec3(q, 0, 0), new Vec3(q, Spannweite, 0))
                : (new Vec3(0, q, 0), new Vec3(Spannweite, q, 0));
            liste.Add(new Stab
            {
                Typ = Typ, Bezeichnung = $"{Name} Balken {i + 1}", Start = Ursprung + a, Ende = Ursprung + e,
                Querschnitt = Balken, Material = Material, ErzeugtVon = Id,
            });
        }
        return liste;
    }
}
