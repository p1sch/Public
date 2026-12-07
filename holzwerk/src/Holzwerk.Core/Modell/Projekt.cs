using Holzwerk.Core.Assistenten;

namespace Holzwerk.Core.Modell;

/// <summary>Ein Bauvorhaben mit allen Bauteilen. Wird als offenes JSON gespeichert.</summary>
public sealed class Projekt
{
    public string Name { get; set; } = "Neues Projekt";
    public string Bauherr { get; set; } = "";
    public string Adresse { get; set; } = "";
    public DateTime Erstellt { get; set; } = DateTime.Now;

    /// <summary>Frei gesetzte Einzelbauteile.</summary>
    public List<Stab> Staebe { get; set; } = [];

    /// <summary>Parametrische Dächer. Ihre Bauteile werden jederzeit neu aus den Parametern erzeugt.</summary>
    public List<Satteldach> Daecher { get; set; } = [];

    /// <summary>Parametrische Balkenlagen (Decken, Böden).</summary>
    public List<Balkenlage> Balkenlagen { get; set; } = [];

    public ListenEinstellungen Liste { get; set; } = new();

    public const string GruppeEinzelteile = "Einzelbauteile";

    /// <summary>Alle Bauteile mit dem Namen ihrer Gruppe (Dach, Balkenlage oder Einzelbauteile).</summary>
    public IEnumerable<(string Gruppe, Stab Stab)> AlleMitGruppe()
    {
        foreach (var d in Daecher)
            foreach (var s in d.Erzeuge()) yield return (d.Name, s);
        foreach (var b in Balkenlagen)
            foreach (var s in b.Erzeuge()) yield return (b.Name, s);
        foreach (var s in Staebe) yield return (GruppeEinzelteile, s);
    }

    /// <summary>Alle Bauteile: frei gesetzte plus die aus Dächern und Balkenlagen erzeugten.</summary>
    public IEnumerable<Stab> AlleStaebe() => AlleMitGruppe().Select(x => x.Stab);
}

/// <summary>Regeln für die Holzliste.</summary>
public sealed class ListenEinstellungen
{
    /// <summary>Zugabe je Teil auf die Zuschnittlänge (mm), z. B. 50 für Kappschnitte.</summary>
    public double ZugabeMm { get; set; }

    /// <summary>Längenraster: auf dieses Maß aufrunden (mm). 10 = volle cm, 250 = Viertelmeter.</summary>
    public double RasterMm { get; set; } = 10;

    /// <summary>Getrennte Positionen je Bauteilgruppe (Dach, Balkenlage …).</summary>
    public bool NachGruppen { get; set; } = true;
}
