namespace Holzwerk.Core.Zeichnen;

/// <summary>Breitenangaben einer Groteskschrift (Helvetica/Arial) in Bruchteilen der Schrifthöhe.</summary>
public static class Schrift
{
    public const double Zeilenabstand = 1.5;

    // Helvetica-Breiten (AFM, Einheiten 1/1000 der Schriftgröße), Zeichen 32..126
    private static readonly int[] Ascii =
    [
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584,
    ];

    /// <summary>Großbuchstabenhöhe relativ zur Schriftgröße (Helvetica 718/1000).</summary>
    public const double Versalhoehe = 0.718;

    public static double Zeichenbreite(char c) => c switch
    {
        >= ' ' and <= '~' => Ascii[c - ' '] / 1000.0,
        'ä' or 'ö' or 'ü' or 'ß' => 0.556,
        'Ä' => 0.667, 'Ö' => 0.778, 'Ü' => 0.722,
        'Ø' or 'ø' => 0.611,
        '°' => 0.400,
        '²' or '³' or Masszahl.Hoch5 => 0.333,
        _ => 0.556,
    };

    /// <summary>Breite einer Zeile in Vielfachen der Versalhöhe (Texthöhe in Zeichnungen = Versalhöhe).</summary>
    public static double Breite(string s) => s.Sum(Zeichenbreite) / Versalhoehe;
}
