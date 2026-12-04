namespace Holzwerk.Core.Modell;

/// <summary>Holzwerkstoff, z. B. "KVH" mit Festigkeitsklasse "C24".</summary>
public sealed record Material(string Name, string Festigkeitsklasse, double DichteKgM3 = 450)
{
    public static readonly Material KvhC24 = new("KVH", "C24", 450);
    public static readonly Material BshGl24h = new("BSH", "GL24h", 450);
    public static readonly Material BauholzC24 = new("Bauholz", "C24", 450);

    public override string ToString() => $"{Name} {Festigkeitsklasse}";
}
