using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Export;

/// <summary>Eine Zeichnung auf einem Blatt, in eigenem Maßstab. Zeigt immer den aktuellen Stand der Zeichnung.</summary>
public sealed class Ansichtsfenster
{
    public Guid Id { get; set; } = Guid.NewGuid();

    /// <summary>Id der gezeigten Zeichnung.</summary>
    public Guid Zeichnung { get; set; }

    /// <summary>Mitte der Zeichnung auf dem Blatt (mm, Ursprung unten links).</summary>
    public Vec2 Mitte { get; set; }

    /// <summary>Maßstab 1:Massstab, unabhängig vom Maßstab der Zeichnung.</summary>
    public double Massstab { get; set; } = 10;

    public bool MitTitel { get; set; } = true;

    /// <summary>Eigener Titel, sonst Name der Zeichnung.</summary>
    public string? Titel { get; set; }
}

/// <summary>Ein Planblatt mit beliebig vielen Zeichnungen.</summary>
public sealed class Blatt
{
    public Guid Id { get; set; } = Guid.NewGuid();
    public string Name { get; set; } = "Plan 1";
    public Blattformat Format { get; set; } = Blattformat.A3;
    public bool Hochformat { get; set; }
    public bool MitPlankopf { get; set; } = true;
    public string PlanNummer { get; set; } = "";
    public string Index { get; set; } = "";
    public List<Ansichtsfenster> Fenster { get; set; } = [];

    public PlanEinstellungen Einstellungen() => new() { Format = Format, Hochformat = Hochformat, MitPlankopf = MitPlankopf, Planinhalt = Name };
    public (double b, double h) Groesse() => Plan.Groesse(Format, Hochformat);
}

/// <summary>Setzt Zeichnungen auf ein Blatt. Bildschirm, Druck und PDF benutzen dieselbe Ausgabe.</summary>
public static class BlattPlan
{
    private const double TitelHoehe = 3.5;
    private const double TitelPlatz = 10;

    /// <summary>Die Zeichnung im Maßstab des Fensters: Texte und Maße behalten ihre Papiergröße. Null, wenn sie gelöscht wurde.</summary>
    public static Zeichnung? ZeichnungVon(Projekt p, Ansichtsfenster f) =>
        p.Zeichnungen.FirstOrDefault(z => z.Id == f.Zeichnung) is not { } z ? null : new Zeichnung
        {
            Id = z.Id, Name = z.Name, Massstab = f.Massstab, Ebenen = z.Ebenen, Elemente = z.Elemente, Bemassung = z.Bemassung,
        };

    private static string Titel(Ansichtsfenster f, Zeichnung z) =>
        $"{(string.IsNullOrWhiteSpace(f.Titel) ? z.Name : f.Titel)}   M 1:{Zahl(f.Massstab)}";

    private static string Zahl(double v) => v.ToString("0.##", System.Globalization.CultureInfo.GetCultureInfo("de-DE"));

    private static double TitelBreite(string s) => s.Sum(Schrift.Zeichenbreite) * TitelHoehe / Schrift.Versalhoehe;

    /// <summary>Bereich der Zeichnung auf dem Blatt (mm), ohne Titel. Leere Zeichnungen bekommen einen Platzhalter.</summary>
    private static Rahmen Inhalt(Zeichnung z, Ansichtsfenster f)
    {
        var a = z.Ausdehnung();
        var (b, h) = a.IstLeer ? (40.0, 20.0) : (a.Breite / f.Massstab, a.Hoehe / f.Massstab);
        return new Rahmen(f.Mitte.X - b / 2, f.Mitte.Y - h / 2, f.Mitte.X + b / 2, f.Mitte.Y + h / 2);
    }

    /// <summary>Bereich des Fensters auf dem Blatt (mm) einschließlich Titel; null, wenn es die Zeichnung nicht mehr gibt.</summary>
    public static Rahmen? Bereich(Projekt p, Ansichtsfenster f)
    {
        if (ZeichnungVon(p, f) is not { } z) return null;
        var r = Inhalt(z, f);
        return f.MitTitel ? r.Mit(new Vec2(r.MinX + TitelBreite(Titel(f, z)), r.MinY - TitelPlatz)) : r;
    }

    private static Rahmen Kopf(Rahmen blatt) => new(blatt.MaxX - Plan.KopfBreite, blatt.MinY, blatt.MaxX, blatt.MinY + Plan.KopfHoehe);

    /// <summary>Fenster unter dem Punkt (mm auf dem Blatt), das oberste zuerst.</summary>
    public static Ansichtsfenster? Treffer(Projekt p, Blatt b, Vec2 punkt) =>
        b.Fenster.LastOrDefault(f => Bereich(p, f) is { } r && r.Enthaelt(punkt));

    /// <summary>Neues Fenster für eine Zeichnung an die erste freie Stelle setzen (von oben links).</summary>
    public static Ansichtsfenster Einfuegen(Projekt p, Blatt b, Zeichnung z)
    {
        var f = new Ansichtsfenster { Zeichnung = z.Id, Massstab = z.Massstab };
        f.Mitte = FreierPlatz(p, b, f);
        b.Fenster.Add(f);
        return f;
    }

    private static Vec2 FreierPlatz(Projekt p, Blatt b, Ansichtsfenster f)
    {
        var bereich = Plan.Zeichenbereich(b.Einstellungen());
        if (Bereich(p, f) is not { } r) return bereich.Mitte;
        const double abstand = 8;
        var belegt = b.Fenster.Select(x => Bereich(p, x)).OfType<Rahmen>().Select(x => x.Erweitert(abstand)).ToList();
        if (b.MitPlankopf) belegt.Add(Kopf(bereich).Erweitert(abstand));
        var nutz = bereich.Erweitert(-abstand);
        for (var oben = nutz.MaxY; oben - r.Hoehe >= nutz.MinY - 1e-9; oben -= 5)
        for (var links = nutz.MinX; links + r.Breite <= nutz.MaxX + 1e-9; links += 5)
        {
            var platz = new Rahmen(links, oben - r.Hoehe, links + r.Breite, oben);
            if (belegt.Any(x => x.Schneidet(platz))) continue;
            return f.Mitte + new Vec2(platz.MinX - r.MinX, platz.MinY - r.MinY);
        }
        return bereich.Mitte;
    }

    /// <summary>Warnungen: Zeichnungen, die über den Rahmen oder in den Plankopf ragen.</summary>
    public static IReadOnlyList<string> Pruefe(Projekt p, Blatt b)
    {
        var liste = new List<string>();
        var bereich = Plan.Zeichenbereich(b.Einstellungen());
        foreach (var f in b.Fenster)
        {
            if (ZeichnungVon(p, f) is not { } z || Bereich(p, f) is not { } r) continue;
            if (!bereich.Enthaelt(r)) liste.Add($"„{z.Name}“ ragt über den Blattrand. Anderen Maßstab oder größeres Blatt wählen.");
            else if (b.MitPlankopf && Kopf(bereich).Schneidet(r)) liste.Add($"„{z.Name}“ liegt auf dem Plankopf.");
        }
        return liste;
    }

    /// <summary>Alle Maßstäbe des Blatts für den Plankopf, der größte Maßstab (kleinste Zahl) zuletzt.</summary>
    public static string Massstaebe(Projekt p, Blatt b) => string.Join(", ", b.Fenster.Where(f => ZeichnungVon(p, f) is not null)
        .Select(f => f.Massstab).Distinct().OrderDescending().Select(m => $"1:{Zahl(m)}"));

    public static byte[] AlsPdf(Projekt p, IEnumerable<Blatt> blaetter)
    {
        var pdf = new PdfSchreiber();
        var titel = "Plan";
        foreach (var b in blaetter)
        {
            var (bb, hh) = b.Groesse();
            pdf.NeueSeite(bb, hh);
            Zeichne(pdf, p, b);
            titel = b.Name;
        }
        return pdf.Fertig(titel);
    }

    public static void Zeichne(IPlanZeichner ziel, Projekt p, Blatt b)
    {
        var e = b.Einstellungen();
        var bereich = Plan.Zeichenbereich(e);
        Plan.ZeichneRahmen(ziel, b.Groesse().h, bereich);
        foreach (var f in b.Fenster)
        {
            if (ZeichnungVon(p, f) is not { } z) continue;
            var r = Inhalt(z, f);
            var a = z.Ausdehnung();
            if (!a.IstLeer)
            {
                Vec2 T(Vec2 w) => new Vec2(r.MinX, r.MinY) + (w - new Vec2(a.MinX, a.MinY)) * (1 / f.Massstab);
                Plan.ZeichnePrimitive(ziel, Darstellung.Alle(z), T, f.Massstab);
            }
            if (f.MitTitel)
            {
                var titel = Titel(f, z);
                var y = r.MinY - TitelPlatz + 2;
                ziel.Farbe("#000000").Farbe("#000000", true).Strich(0.25).Muster();
                ziel.Text(r.MinX, y, titel, TitelHoehe / Schrift.Versalhoehe);
                ziel.Linie(r.MinX, y - 1.5, r.MinX + TitelBreite(titel), y - 1.5);
            }
        }
        if (b.MitPlankopf)
            Plan.ZeichneKopf(ziel, p, b.Name, Massstaebe(p, b),
                string.IsNullOrWhiteSpace(b.PlanNummer) ? p.Plankopf.PlanNummer : b.PlanNummer,
                string.IsNullOrWhiteSpace(b.Index) ? p.Plankopf.Index : b.Index, e.Datum, bereich);
    }
}
