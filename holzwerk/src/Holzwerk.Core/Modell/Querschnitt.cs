using System.Text.Json.Serialization;
namespace Holzwerk.Core.Modell;

/// <summary>Rechteckquerschnitt b/h in Millimetern (b = Breite quer, h = Höhe).</summary>
public sealed record Querschnitt(double Breite, double Hoehe)
{
    [JsonIgnore]
    public double FlaecheMm2 => Breite * Hoehe;
    public override string ToString() => $"{Breite:0.#}/{Hoehe:0.#}";

    /// <summary>Liest "80/200", "80x200" oder "80 × 200".</summary>
    public static Querschnitt Parse(string text)
    {
        var teile = text.Replace('x', '/').Replace('X', '/').Replace('×', '/')
            .Split('/', StringSplitOptions.TrimEntries | StringSplitOptions.RemoveEmptyEntries);
        if (teile.Length != 2)
            throw new FormatException($"Querschnitt \"{text}\" nicht lesbar, erwartet z. B. 80/200.");
        var ci = System.Globalization.CultureInfo.InvariantCulture;
        return new Querschnitt(double.Parse(teile[0].Replace(',', '.'), ci), double.Parse(teile[1].Replace(',', '.'), ci));
    }
}
