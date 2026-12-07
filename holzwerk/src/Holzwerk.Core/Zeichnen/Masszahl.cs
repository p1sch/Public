using System.Globalization;

namespace Holzwerk.Core.Zeichnen;

public static class Masszahl
{
    private static readonly CultureInfo De = CultureInfo.GetCultureInfo("de-DE");

    /// <summary>Hochgestellte Zeichen für die Baumaß-Schreibweise.</summary>
    public const char Hoch5 = '⁵';

    public static string Formatiere(double mm, MassEinheit e, int nachkomma = 0)
    {
        mm = Math.Abs(mm);
        string F(double v, int stellen) => v.ToString("0." + new string('0', stellen), De).TrimEnd(',');
        switch (e)
        {
            case MassEinheit.Mm:
                return nachkomma > 0 ? F(mm, nachkomma) : Auto(mm);
            case MassEinheit.Cm:
                return nachkomma > 0 ? F(mm / 10, nachkomma) : Auto(mm / 10);
            case MassEinheit.M:
                return F(mm / 1000, Math.Max(2, nachkomma));
            default:
                return Baumass(mm);
        }
    }

    /// <summary>Ganze Zahl, wenn ganzzahlig; sonst bis zu eine Nachkommastelle (12,5).</summary>
    private static string Auto(double v)
    {
        var r = Math.Round(v, 1, MidpointRounding.AwayFromZero);
        return Math.Abs(r - Math.Round(r)) < 1e-9 ? Math.Round(r).ToString("0", De) : r.ToString("0.0", De);
    }

    /// <summary>
    /// Baumaß nach Bauzeichnungs-Praxis (DIN 1356): ab 1 m in Metern mit zwei Stellen (1,25),
    /// unter 1 m in Zentimetern (24); ein halber Zentimeter wird als hochgestellte 5 angehängt (1,25⁵ bzw. 11⁵).
    /// Gerundet wird auf 5 mm.
    /// </summary>
    public static string Baumass(double mm)
    {
        var halbeCm = (long)Math.Round(mm / 5, MidpointRounding.AwayFromZero); // Anzahl 5-mm-Schritte
        var cm = halbeCm / 2;
        var fuenf = halbeCm % 2 == 1 ? Hoch5.ToString() : "";
        if (cm >= 100)
            return (cm / 100).ToString(De) + "," + (cm % 100).ToString("00", De) + fuenf;
        return cm.ToString(De) + fuenf;
    }
}
