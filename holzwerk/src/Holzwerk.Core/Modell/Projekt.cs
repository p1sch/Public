using Holzwerk.Core.Assistenten;

namespace Holzwerk.Core.Modell;

/// <summary>Ein Bauvorhaben mit allen Bauteilen. Wird als offenes JSON gespeichert.</summary>
public sealed class Projekt
{
    public string Name { get; set; } = "Neues Projekt";
    public string Bauherr { get; set; } = "";
    public string Adresse { get; set; } = "";
    public DateTime Erstellt { get; set; } = DateTime.Now;

    /// <summary>Frei gezeichnete Bauteile.</summary>
    public List<Stab> Staebe { get; set; } = [];

    /// <summary>Parametrische Dächer. Ihre Bauteile werden jederzeit neu aus den Parametern erzeugt.</summary>
    public List<Satteldach> Daecher { get; set; } = [];

    /// <summary>Alle Bauteile: frei gezeichnete plus die aus Dächern erzeugten.</summary>
    public IEnumerable<Stab> AlleStaebe() => Staebe.Concat(Daecher.SelectMany(d => d.Erzeuge()));
}
