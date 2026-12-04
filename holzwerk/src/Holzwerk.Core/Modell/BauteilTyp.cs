namespace Holzwerk.Core.Modell;

public enum BauteilTyp
{
    Balken,
    Sparren,
    Pfette,
    Firstpfette,
    Fusspfette,
    Mittelpfette,
    Stuetze,
    Schwelle,
    Rähm,
    Kehlbalken,
    Zange,
    Wechsel,
    Strebe,
}

public static class BauteilTypText
{
    public static string Anzeige(this BauteilTyp typ) => typ switch
    {
        BauteilTyp.Fusspfette => "Fußpfette",
        BauteilTyp.Stuetze => "Stütze",
        _ => typ.ToString(),
    };
}
