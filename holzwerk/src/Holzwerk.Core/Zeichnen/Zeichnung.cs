using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

public enum MassEinheit
{
    /// <summary>Millimeter: 1250</summary>
    Mm,
    /// <summary>Zentimeter: 125</summary>
    Cm,
    /// <summary>Meter: 1,25</summary>
    M,
    /// <summary>Baumaß wie in Eingabeplänen: Meter bis 1 m (1,25), darunter cm (24); halbe cm als hochgestellte 5 (1,25⁵).</summary>
    Bau,
}

public enum Endzeichen { Schraegstrich, Pfeil, Punkt }

public sealed class BemassungsStil
{
    public MassEinheit Einheit { get; set; } = MassEinheit.Mm;
    public int Nachkommastellen { get; set; }
    public double Texthoehe { get; set; } = 2.5;      // mm Papier
    public Endzeichen Endzeichen { get; set; } = Endzeichen.Schraegstrich;
    public double Endzeichengroesse { get; set; } = 2.5; // mm Papier
    public double Ueberstand { get; set; } = 2;       // Maßhilfslinie über die Maßlinie hinaus
    public double Abstand { get; set; } = 1;          // Lücke zwischen Bauteil und Maßhilfslinie
    public double TextAbstand { get; set; } = 1;      // Text über der Maßlinie
}

/// <summary>Eine 2D-Zeichnung (Detail, Grundriss, Schnitt …). Alle Koordinaten im Naturmaß (mm).</summary>
public sealed class Zeichnung
{
    public Guid Id { get; set; } = Guid.NewGuid();
    public string Name { get; set; } = "Zeichnung";

    /// <summary>Maßstab 1:Massstab. Bestimmt Text-, Pfeil- und Schraffurgrößen im Naturmaß.</summary>
    public double Massstab { get; set; } = 10;

    public List<Ebene> Ebenen { get; set; } = Ebene.Standard();
    public List<Element> Elemente { get; set; } = [];
    public BemassungsStil Bemassung { get; set; } = new();

    private RasterEinstellung? _raster;

    /// <summary>Hilfsraster; Vorgabe 10 mm im Detail, 100 mm im Plan (gilt auch für ältere Dateien).</summary>
    public RasterEinstellung Raster
    {
        get => _raster ??= new RasterEinstellung { X = Massstab > 20 ? 100 : 10 };
        set => _raster = value;
    }

    public Ebene EbeneVon(Element e) =>
        Ebenen.FirstOrDefault(x => x.Name == e.Ebene) ?? Ebenen.FirstOrDefault() ?? new Ebene();

    public bool Sichtbar(Element e) => EbeneVon(e).Sichtbar;
    public bool Bearbeitbar(Element e) => EbeneVon(e).Sichtbar && !EbeneVon(e).Gesperrt;

    public Rahmen Ausdehnung() =>
        Elemente.Where(Sichtbar).Aggregate(Rahmen.Leer, (r, e) => r.Mit(e.Rahmen(this)));

    /// <summary>Formatiert einen Maßwert nach dem Bemaßungsstil.</summary>
    public string MassText(double mm) => Masszahl.Formatiere(mm, Bemassung.Einheit, Bemassung.Nachkommastellen);

    public static Zeichnung Detail(string name = "Detail") => new() { Name = name, Massstab = 10 };

    public static Zeichnung Eingabeplan(string name = "Grundriss EG") => new()
    {
        Name = name, Massstab = 100, Bemassung = new BemassungsStil { Einheit = MassEinheit.Bau, Texthoehe = 2.5 },
    };
}
