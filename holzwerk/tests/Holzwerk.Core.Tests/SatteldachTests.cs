using Holzwerk.Core.Assistenten;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Listen;
using Holzwerk.Core.Modell;

namespace Holzwerk.Core.Tests;

public class SatteldachTests
{
    private static Satteldach Beispiel() => new()
    {
        Laenge = 10000, Breite = 8000, NeigungGrad = 35,
        UeberstandTraufe = 600, UeberstandOrtgang = 400, SparrenabstandMax = 800,
        Sparren = new(80, 200),
    };

    [Fact]
    public void Sparrenanzahl_und_Abstand_halten_Maximum_ein()
    {
        var d = Beispiel();
        // nutzbare Länge 10000 + 800 - 80 = 10720 → 10720/800 = 13,4 → 14 Felder → 15 Sparren
        Assert.Equal(15, d.SparrenAnzahl);
        Assert.True(d.Sparrenabstand <= 800);
        Assert.Equal(10720.0 / 14, d.Sparrenabstand, 6);
    }

    [Fact]
    public void Sparrenlaenge_stimmt_mit_Handrechnung()
    {
        var d = Beispiel();
        var sparren = d.Erzeuge().Where(s => s.Typ == BauteilTyp.Sparren).ToList();
        Assert.Equal(30, sparren.Count); // 15 je Seite

        // Achslänge = (Lauf + Überstand) / cos α = 4600 / cos 35°
        var cos = Math.Cos(35 * Math.PI / 180);
        Assert.Equal(4600 / cos, sparren[0].Achslaenge, 3);
        // Zugabe Lotschnitt First = h · tan α
        Assert.Equal(200 * Math.Tan(35 * Math.PI / 180), sparren[0].Zuschnittzugabe, 6);
    }

    [Fact]
    public void Neigung_aendern_passt_alle_Sparren_an()
    {
        var d = Beispiel();
        var vorher = d.Erzeuge().First(s => s.Typ == BauteilTyp.Sparren).Achslaenge;
        d.NeigungGrad = 42;
        var nachher = d.Erzeuge().First(s => s.Typ == BauteilTyp.Sparren).Achslaenge;
        Assert.Equal(4600 / Math.Cos(42 * Math.PI / 180), nachher, 3);
        Assert.NotEqual(vorher, nachher);
    }

    [Fact]
    public void Sparren_liegt_auf_Firstpfette_auf()
    {
        var d = Beispiel();
        var teile = d.Erzeuge();
        var first = teile.Single(s => s.Typ == BauteilTyp.Firstpfette);
        var sparren = teile.First(s => s.Typ == BauteilTyp.Sparren);
        // Oberkante Firstpfette = Sparrenunterkante am First
        Assert.Equal(sparren.Ende.Z, first.Start.Z + first.Querschnitt.Hoehe, 6);
    }

    [Fact]
    public void Pultdach_hat_eine_Sparrenreihe()
    {
        var d = Beispiel();
        d.Pultdach = true;
        d.NeigungGrad = 10;
        var sparren = d.Erzeuge().Where(s => s.Typ == BauteilTyp.Sparren).ToList();
        Assert.Equal(d.SparrenAnzahl, sparren.Count);
        Assert.Equal((8000 + 1200) / Math.Cos(10 * Math.PI / 180), sparren[0].Achslaenge, 3);
    }

    [Fact]
    public void Holzliste_fasst_gleiche_Teile_zusammen()
    {
        var p = new Projekt();
        p.Daecher.Add(Beispiel());
        var liste = Holzliste.Erstelle(p.AlleStaebe());
        var sparren = liste.Single(z => z.Typ == BauteilTyp.Sparren);
        Assert.Equal(30, sparren.Anzahl);
        Assert.Equal(0, sparren.LaengeMm % 10);
        Assert.Equal(2, liste.Single(z => z.Typ == BauteilTyp.Fusspfette).Anzahl);
        Assert.Contains("Summe", Holzliste.AlsCsv(liste));
    }

    [Fact]
    public void Projekt_JSON_hin_und_zurueck()
    {
        var p = new Projekt { Name = "Test", Bauherr = "Muster" };
        p.Daecher.Add(Beispiel());
        p.Staebe.Add(new Stab { Typ = BauteilTyp.Stuetze, Start = new(0, 0, 0), Ende = new(0, 0, 2500), Querschnitt = new(140, 140) });

        var json = ProjektDatei.AlsJson(p);
        var q = ProjektDatei.AusJson(json);

        Assert.Equal("Test", q.Name);
        Assert.Equal(35, q.Daecher[0].NeigungGrad);
        Assert.Equal(2500, q.Staebe[0].Achslaenge, 6);
        Assert.Equal(p.AlleStaebe().Count(), q.AlleStaebe().Count());
        Assert.DoesNotContain("Achslaenge", json);
    }

    [Fact]
    public void Querschnitt_lesen()
    {
        Assert.Equal(new Querschnitt(80, 200), Querschnitt.Parse("80/200"));
        Assert.Equal(new Querschnitt(60, 140.5), Querschnitt.Parse("60 x 140,5"));
    }

    [Fact]
    public void Stuetze_hat_gueltige_Eckpunkte()
    {
        var s = new Stab { Start = new(0, 0, 0), Ende = new(0, 0, 3000), Querschnitt = new(100, 100) };
        var e = s.Eckpunkte();
        Assert.Equal(8, e.Length);
        Assert.All(e, p => Assert.False(double.IsNaN(p.X)));
    }
}
