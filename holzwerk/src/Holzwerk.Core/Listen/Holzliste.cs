using System.Globalization;
using System.Text;
using Holzwerk.Core.Modell;

namespace Holzwerk.Core.Listen;

/// <summary>Eine Zeile der Holzliste: gleiche Teile sind zusammengefasst.</summary>
public sealed record HolzlistenZeile(
    string Position, BauteilTyp Typ, Querschnitt Querschnitt, Material Material,
    double LaengeMm, int Anzahl)
{
    public double LaufmeterGesamt => LaengeMm * Anzahl / 1000;
    public double VolumenM3 => Querschnitt.FlaecheMm2 * LaengeMm * Anzahl / 1e9;
}

public static class Holzliste
{
    /// <summary>Rundung der Zuschnittlänge in der Liste (mm), standardmäßig auf volle cm aufrunden.</summary>
    public const double Rundung = 10;

    /// <summary>
    /// Fasst gleiche Teile (Typ, Querschnitt, Material, Länge) zusammen und vergibt
    /// fortlaufende Positionsnummern. Die Nummern werden auch an die Stäbe geschrieben.
    /// </summary>
    public static IReadOnlyList<HolzlistenZeile> Erstelle(IEnumerable<Stab> staebe)
    {
        var gruppen = staebe
            .GroupBy(s => (s.Typ, s.Querschnitt, s.Material, Laenge: AufRunden(s.Zuschnittlaenge)))
            .OrderBy(g => g.Key.Typ).ThenByDescending(g => g.Key.Querschnitt.FlaecheMm2).ThenByDescending(g => g.Key.Laenge)
            .ToList();

        var zeilen = new List<HolzlistenZeile>();
        var pos = 1;
        foreach (var g in gruppen)
        {
            var nr = pos++.ToString(CultureInfo.InvariantCulture);
            foreach (var s in g) s.Positionsnummer = nr;
            zeilen.Add(new HolzlistenZeile(nr, g.Key.Typ, g.Key.Querschnitt, g.Key.Material, g.Key.Laenge, g.Count()));
        }
        return zeilen;
    }

    public static double AufRunden(double mm) => Math.Ceiling(mm / Rundung - 1e-9) * Rundung;

    /// <summary>CSV für Excel (deutsch: Semikolon, Komma als Dezimaltrennzeichen).</summary>
    public static string AlsCsv(IEnumerable<HolzlistenZeile> zeilen)
    {
        var de = CultureInfo.GetCultureInfo("de-DE");
        var sb = new StringBuilder();
        sb.AppendLine("Pos;Bauteil;Anzahl;b [mm];h [mm];Länge [m];Material;Gesamt [lfm];Volumen [m³]");
        foreach (var z in zeilen)
        {
            sb.AppendLine(string.Join(';',
                z.Position, z.Typ.Anzeige(), z.Anzahl,
                z.Querschnitt.Breite.ToString("0.#", de), z.Querschnitt.Hoehe.ToString("0.#", de),
                (z.LaengeMm / 1000).ToString("0.00", de), z.Material.ToString(),
                z.LaufmeterGesamt.ToString("0.00", de), z.VolumenM3.ToString("0.000", de)));
        }
        var summe = zeilen.Sum(z => z.VolumenM3);
        sb.AppendLine($";Summe;;;;;;;{summe.ToString("0.000", de)}");
        return sb.ToString();
    }
}
