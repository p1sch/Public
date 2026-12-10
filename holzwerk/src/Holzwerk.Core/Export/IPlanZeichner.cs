namespace Holzwerk.Core.Export;

/// <summary>
/// Ausgabe eines Plans: PDF, Bildschirm oder Drucker. Koordinaten in mm auf dem Blatt, Ursprung unten links,
/// Winkel gegen den Uhrzeigersinn. Alle Ausgaben zeigen dadurch dasselbe Bild.
/// </summary>
public interface IPlanZeichner
{
    IPlanZeichner Farbe(string hex, bool fuellung = false);
    IPlanZeichner Strich(double breiteMm);

    /// <summary>Strichmuster in mm; leer = durchgezogen.</summary>
    IPlanZeichner Muster(params double[] mm);

    IPlanZeichner Linie(double x1, double y1, double x2, double y2);
    IPlanZeichner Rechteck(double x, double y, double b, double h, bool fuellen = false);
    IPlanZeichner Pfad(IReadOnlyList<(double x, double y)> p, bool schliessen, bool fuellen);
    IPlanZeichner Bogen(double mx, double my, double r, double start, double ende);
    IPlanZeichner Text(double x, double y, string text, double groesseMm, double winkelRad = 0, double ausrichtung = 0, bool fett = false);
}
