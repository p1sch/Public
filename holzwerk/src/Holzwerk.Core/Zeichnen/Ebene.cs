namespace Holzwerk.Core.Zeichnen;

public enum Linientyp { Durchgezogen, Gestrichelt, Strichpunkt, Punktiert }

/// <summary>Zeichenebene mit Standard-Darstellung. Strichstärke in mm auf dem Papier.</summary>
public sealed class Ebene
{
    public string Name { get; set; } = "Ebene";
    public string Farbe { get; set; } = "#000000";
    public double Strichstaerke { get; set; } = 0.25;
    public Linientyp Linientyp { get; set; } = Linientyp.Durchgezogen;
    public bool Sichtbar { get; set; } = true;
    public bool Gesperrt { get; set; }

    /// <summary>Strichstärken nach DIN 15 / ISO 128 (mm).</summary>
    public static readonly double[] Normstaerken = [0.13, 0.18, 0.25, 0.35, 0.5, 0.7, 1.0];

    public static List<Ebene> Standard() =>
    [
        new() { Name = "Konstruktion", Farbe = "#000000", Strichstaerke = 0.5 },
        new() { Name = "Wände", Farbe = "#000000", Strichstaerke = 0.5 },
        new() { Name = "Holz",Farbe = "#8B4513", Strichstaerke = 0.35 },
        new() { Name = "Dämmung", Farbe = "#B8860B", Strichstaerke = 0.18 },
        new() { Name = "Schraffur", Farbe = "#555555", Strichstaerke = 0.13 },
        new() { Name = "Verdeckt", Farbe = "#000000", Strichstaerke = 0.25, Linientyp = Linientyp.Gestrichelt },
        new() { Name = "Achsen", Farbe = "#C00000", Strichstaerke = 0.18, Linientyp = Linientyp.Strichpunkt },
        new() { Name = "Bemaßung", Farbe = "#0000A0", Strichstaerke = 0.18 },
        new() { Name = "Text", Farbe = "#000000", Strichstaerke = 0.25 },
        new() { Name = "Räume", Farbe = "#006666", Strichstaerke = 0.13, Linientyp = Linientyp.Punktiert },
        new() { Name = "Symbole", Farbe = "#000000", Strichstaerke = 0.25 },
        new() { Name = "Verbindungsmittel", Farbe = "#404040", Strichstaerke = 0.25 },
        new() { Name = "Hilfslinien", Farbe = "#00A0A0", Strichstaerke = 0.13, Linientyp = Linientyp.Punktiert },
    ];
}
