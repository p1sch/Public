using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class AufbauTests
{
    private static Aufbau Wand(double laenge = 2000) => new()
    {
        Name = "Test", A = new(0, 0), B = new(laenge, 0),
        Schichten =
        [
            new() { Name = "Platte", Dicke = 15 },
            new() { Name = "Folie", Dicke = 0 },
            new() { Name = "Ständer", Dicke = 160, Muster = Muster.Daemmung, HolzBreite = 60, HolzAbstand = 625 },
        ],
    };

    private static List<Schraffur> Fuellung(Aufbau a, Muster m) =>
        a.Teile(Zeichnung.Detail()).OfType<Schraffur>().Where(s => s.Muster == m).ToList();

    [Fact]
    public void Hoelzer_sind_mittig_verteilt_und_bleiben_im_Aufbau()
    {
        var a = Wand();
        Assert.Equal([375.0, 1000.0, 1625.0], a.Holzachsen(a.Schichten[2]));
        Assert.Empty(Wand(50).Holzachsen(a.Schichten[2]));
    }

    [Fact]
    public void Daemmung_liegt_nur_zwischen_den_Hoelzern()
    {
        var a = Wand();
        Assert.Equal((2000 - 3 * 60) * 160, Fuellung(a, Muster.Daemmung).Sum(s => s.Flaeche), 3);
        Assert.Equal(3, Fuellung(a, Muster.Hirnholz).Count);
    }

    [Fact]
    public void Schichten_liegen_links_oder_rechts()
    {
        var z = Zeichnung.Detail();
        var a = Wand();
        Assert.All(a.Kurven(z), k => Assert.InRange(k.Rahmen.MinY, 0, 175));
        a.Rechts = true;
        Assert.All(a.Kurven(z), k => Assert.InRange(k.Rahmen.MaxY, -175, 0));
    }

    [Fact]
    public void Spiegeln_wechselt_die_Seite()
    {
        var s = (Aufbau)Wand().Abgebildet(Abbildung.Spiegelung(new(0, 0), new(1, 0)));
        Assert.True(s.Rechts);
        Assert.All(s.Kurven(Zeichnung.Detail()), k => Assert.InRange(k.Rahmen.MaxY, -175, 1e-6));
    }

    [Fact]
    public void Beschriftung_nennt_liegend_die_oberste_Schicht_zuerst()
    {
        var a = Wand();
        string Text() => a.Teile(Zeichnung.Detail()).OfType<Text>().Single().Inhalt;
        Assert.Equal("Test\nStänder 160 mm\nFolie\nPlatte 15 mm", Text());
        a.Rechts = true;
        Assert.Equal("Test\nPlatte 15 mm\nFolie\nStänder 160 mm", Text());
    }

    [Theory]
    [InlineData(2000, 0, false)]
    [InlineData(2000, 0, true)]
    [InlineData(0, 2000, false)]
    [InlineData(0, 2000, true)]
    [InlineData(1500, 1100, false)]
    [InlineData(1500, 1100, true)]
    [InlineData(-1500, 1100, false)]
    [InlineData(-1500, 1100, true)]
    public void Beschriftung_ueberdeckt_die_Schichten_nicht(double x, double y, bool rechts)
    {
        var z = Zeichnung.Detail();
        var a = Wand();
        (a.B, a.Rechts) = (new(x, y), rechts);
        var text = a.Teile(z).OfType<Text>().Single();
        var rand = a.Teile(z).OfType<Polylinie>().SelectMany(p => p.Kurven(z)).ToList();
        Assert.DoesNotContain(text.Kurven(z), t => rand.Any(k => Schnitt.Von(t, k).Any()));
        Assert.True(a.Rahmen(z).Enthaelt(text.Rahmen(z)));
    }

    [Fact]
    public void Speichern_und_Laden()
    {
        var p = new Projekt();
        p.Zeichnungen.Add(Zeichnung.Detail());
        p.Zeichnungen[0].Elemente.Add(Wand());
        var a = Assert.IsType<Aufbau>(ProjektDatei.AusJson(ProjektDatei.AlsJson(p)).Zeichnungen[0].Elemente[0]);
        Assert.Equal(175, a.Gesamtdicke);
        Assert.Equal(Muster.Daemmung, a.Schichten[2].Muster);
        Assert.Equal(60, a.Schichten[2].HolzBreite);
    }

    [Fact]
    public void Werkzeug_zeichnet_wechselt_die_Seite_und_laesst_sich_rueckgaengig_machen()
    {
        var ed = new Editor(new Projekt()) { FangAn = false };
        ed.Starte(new AufbauWerkzeug(Wand()));
        ed.Eingabe("s");
        ed.Klick(new(0, 0), 1);
        ed.Bewege(new(500, 0), 1);
        ed.Eingabe("1250");
        var a = Assert.IsType<Aufbau>(Assert.Single(ed.Zeichnung.Elemente));
        Assert.Equal(1250, a.Laenge, 6);
        Assert.True(a.Rechts);
        ed.Rueckgaengig();
        Assert.Empty(ed.Zeichnung.Elemente);
    }

    [Fact]
    public void Griff_aendert_die_Laenge_und_Zerlegen_liefert_Einzelteile()
    {
        var ed = new Editor(new Projekt());
        var a = Wand();
        ed.Hinzufuegen(a);
        Assert.Equal(3000, ((Aufbau)Griffe.Gezogen(ed.Zeichnung, a, 1, new(3000, 0))!).Laenge, 6);
        ed.Auswahl.Add(a.Id);
        ed.Zerlegen();
        Assert.DoesNotContain(ed.Zeichnung.Elemente, e => e is Aufbau);
        // Die Schichten bleiben Polygone; erst ein zweites Zerlegen macht einzelne Linien daraus
        Assert.Contains(ed.Zeichnung.Elemente, e => e is Polylinie);
        Assert.Contains(ed.Zeichnung.Elemente, e => e is Schraffur);
    }

    [Fact]
    public void Dxf_trennt_die_Teile_nach_Ebenen()
    {
        var z = Zeichnung.Detail();
        z.Elemente.Add(Wand());
        var dxf = DxfExport.Erzeuge(z);
        Assert.Contains("LINE\n8\nHOLZ\n", dxf);
        Assert.Contains("LINE\n8\nDAEMMUNG\n", dxf);
    }

    [Fact]
    public void Alle_Vorlagen_lassen_sich_zeichnen()
    {
        var z = Zeichnung.Detail();
        foreach (var v in Aufbau.Vorlagen())
        {
            v.B = new(2000, 0);
            Assert.True(v.Gesamtdicke > 0);
            Assert.NotEmpty(Darstellung.Von(z, v));
            Assert.All(v.Teile(z), t => Assert.Contains(z.Ebenen, e => e.Name == t.Ebene));
        }
    }
}
