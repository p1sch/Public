using System.Text;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class BlattTests
{
    private static Zeichnung Rechteck(string name, double b, double h, double massstab)
    {
        var z = new Zeichnung { Name = name, Massstab = massstab };
        z.Elemente.Add(Polylinie.Rechteck(new(0, 0), new(b, h)));
        return z;
    }

    private static (Projekt p, Blatt b) Neu(params Zeichnung[] zeichnungen)
    {
        var p = new Projekt();
        p.Zeichnungen.AddRange(zeichnungen);
        var b = new Blatt();
        p.Blaetter.Add(b);
        return (p, b);
    }

    [Fact]
    public void Zeichnung_steht_im_Massstab_des_Fensters_auf_dem_Blatt()
    {
        var (p, b) = Neu(Rechteck("Detail", 1000, 500, 10));
        b.Fenster.Add(new() { Zeichnung = p.Zeichnungen[0].Id, Massstab = 20, Mitte = new(100, 100), MitTitel = false });
        Assert.Equal(new Rahmen(75, 87.5, 125, 112.5), BlattPlan.Bereich(p, b.Fenster[0]));
    }

    [Fact]
    public void Texte_behalten_ihre_Papiergroesse_bei_anderem_Massstab()
    {
        var z = Rechteck("Detail", 1000, 500, 10);
        z.Elemente.Add(new Text { Inhalt = "Test", Hoehe = 3.5 });
        var (p, _) = Neu(z);
        var kopie = BlattPlan.ZeichnungVon(p, new() { Zeichnung = z.Id, Massstab = 50 })!;
        Assert.Equal(3.5 * 50, Darstellung.Alle(kopie).OfType<TextP>().Single().Hoehe);
        Assert.Equal(10, z.Massstab); // Original bleibt unverändert
    }

    [Fact]
    public void Eingefuegte_Zeichnungen_ueberlappen_sich_nicht_und_meiden_den_Plankopf()
    {
        var (p, b) = Neu(Rechteck("Grundriss", 15000, 10000, 100), Rechteck("Detail A", 800, 600, 10), Rechteck("Detail B", 600, 900, 10));
        foreach (var z in p.Zeichnungen) BlattPlan.Einfuegen(p, b, z);
        var r = b.Fenster.Select(f => BlattPlan.Bereich(p, f)!.Value).ToList();
        for (var i = 0; i < r.Count; i++)
            for (var j = i + 1; j < r.Count; j++)
                Assert.False(r[i].Schneidet(r[j]));
        Assert.Empty(BlattPlan.Pruefe(p, b));
    }

    [Fact]
    public void Zu_grosse_Zeichnung_wird_gemeldet()
    {
        var (p, b) = Neu(Rechteck("Riese", 90000, 90000, 100));
        BlattPlan.Einfuegen(p, b, p.Zeichnungen[0]);
        Assert.Contains("Blattrand", Assert.Single(BlattPlan.Pruefe(p, b)));
    }

    [Fact]
    public void Zeichnung_auf_dem_Plankopf_wird_gemeldet()
    {
        var (p, b) = Neu(Rechteck("Detail", 500, 300, 10));
        b.Fenster.Add(new() { Zeichnung = p.Zeichnungen[0].Id, Massstab = 10, Mitte = new(330, 35) });
        Assert.Contains("Plankopf", Assert.Single(BlattPlan.Pruefe(p, b)));
    }

    [Fact]
    public void Plankopf_nennt_alle_Massstaebe()
    {
        var (p, b) = Neu(Rechteck("A", 1000, 1000, 10), Rechteck("B", 10000, 5000, 100), Rechteck("C", 500, 500, 10));
        foreach (var z in p.Zeichnungen) BlattPlan.Einfuegen(p, b, z);
        Assert.Equal("1:100, 1:10", BlattPlan.Massstaebe(p, b));
    }

    [Fact]
    public void Geloeschte_und_leere_Zeichnungen_stoeren_nicht()
    {
        var (p, b) = Neu(new Zeichnung { Name = "leer" });
        BlattPlan.Einfuegen(p, b, p.Zeichnungen[0]);
        b.Fenster.Add(new() { Zeichnung = Guid.NewGuid() });
        Assert.NotEmpty(BlattPlan.AlsPdf(p, [b]));
        Assert.Empty(BlattPlan.Pruefe(p, b));
        Assert.Null(BlattPlan.Bereich(p, b.Fenster[1]));
    }

    [Fact]
    public void Treffer_findet_das_oberste_Fenster()
    {
        var (p, b) = Neu(Rechteck("A", 1000, 1000, 10));
        for (var i = 0; i < 2; i++) b.Fenster.Add(new() { Zeichnung = p.Zeichnungen[0].Id, Massstab = 10, Mitte = new(100 + i * 10, 100) });
        Assert.Same(b.Fenster[1], BlattPlan.Treffer(p, b, new(100, 100)));
        Assert.Same(b.Fenster[0], BlattPlan.Treffer(p, b, new(52, 100)));
        Assert.Null(BlattPlan.Treffer(p, b, new(300, 250)));
    }

    [Fact]
    public void Pdf_hat_eine_Seite_je_Blatt_in_der_richtigen_Groesse()
    {
        var (p, b) = Neu(Rechteck("A", 1000, 1000, 10));
        BlattPlan.Einfuegen(p, b, p.Zeichnungen[0]);
        p.Blaetter.Add(new Blatt { Format = Blattformat.A4, Hochformat = true });
        var pdf = Encoding.Latin1.GetString(BlattPlan.AlsPdf(p, p.Blaetter));
        Assert.Contains("/Count 2", pdf);
        Assert.Contains("[0 0 1190.5512 841.8898]", pdf); // A3 quer
        Assert.Contains("[0 0 595.2756 841.8898]", pdf);  // A4 hoch
        Assert.Contains("A   M 1:10", pdf);
    }

    [Fact]
    public void Speichern_und_Laden_auch_alter_Projekte()
    {
        var (p, b) = Neu(Rechteck("A", 1000, 1000, 10));
        BlattPlan.Einfuegen(p, b, p.Zeichnungen[0]);
        b.Format = Blattformat.A1;
        var neu = ProjektDatei.AusJson(ProjektDatei.AlsJson(p)).Blaetter.Single();
        Assert.Equal(Blattformat.A1, neu.Format);
        Assert.Equal(b.Fenster[0].Mitte, neu.Fenster[0].Mitte);

        var alt = ProjektDatei.AusJson("""{"Format":"holzwerk-projekt","Version":1,"Projekt":{"Name":"Alt"}}""");
        Assert.Empty(alt.Blaetter);
    }
}
