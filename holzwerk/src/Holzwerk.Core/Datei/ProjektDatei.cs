using System.Text.Json;
using System.Text.Json.Serialization;
using Holzwerk.Core.Modell;

namespace Holzwerk.Core.Datei;

/// <summary>
/// Speichert Projekte als lesbares, offenes JSON (Endung .holzwerk).
/// Bewusst offen: Die Daten gehören dem Betrieb, auch ohne dieses Programm.
/// </summary>
public static class ProjektDatei
{
    public const string Endung = ".holzwerk";
    public const int FormatVersion = 1;

    private static readonly JsonSerializerOptions Optionen = new()
    {
        WriteIndented = true,
        Converters = { new JsonStringEnumConverter() },
    };

    private sealed record Huelle(string Format, int Version, Projekt Projekt);

    public static string AlsJson(Projekt p) =>
        JsonSerializer.Serialize(new Huelle("holzwerk-projekt", FormatVersion, p), Optionen);

    public static Projekt AusJson(string json)
    {
        var h = JsonSerializer.Deserialize<Huelle>(json, Optionen)
                ?? throw new InvalidDataException("Leere Projektdatei.");
        if (h.Format != "holzwerk-projekt") throw new InvalidDataException("Keine Holzwerk-Projektdatei.");
        if (h.Version > FormatVersion)
            throw new InvalidDataException($"Die Datei stammt aus einer neueren Programmversion (Format {h.Version}).");
        return h.Projekt;
    }

    /// <summary>
    /// Speichert sicher: erst in eine temporäre Datei, dann umbenennen (kein Datenverlust bei Absturz).
    /// Der vorige Stand bleibt als .bak erhalten.
    /// </summary>
    public static void Speichern(Projekt p, string pfad)
    {
        var tmp = pfad + ".tmp";
        File.WriteAllText(tmp, AlsJson(p));
        if (File.Exists(pfad)) File.Copy(pfad, pfad + ".bak", overwrite: true);
        File.Move(tmp, pfad, overwrite: true);
    }

    public static Projekt Laden(string pfad) => AusJson(File.ReadAllText(pfad));
}
