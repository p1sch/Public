using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class RaumTests
{
    private static Editor NeuerEditor()
    {
        var e = new Editor(new Projekt());
        e.FangAn = false;
        return e;
    }

    [Fact]
    public void Klick_in_Rechteck_legt_Raum_an_und_fragt_nach_Namen()
    {
        var ed = NeuerEditor();
        ed.Hinzufuegen(Polylinie.Rechteck(new(0, 0), new(4000, 3000)));
        Vec2? gefragt = null;
        ed.TextGewuenscht += p => gefragt = p;

        var w = new RaumWerkzeug();
        ed.Starte(w);
        ed.Klick(new(1000, 1000), 1);
        Assert.NotNull(gefragt);
        w.Benenne("Wohnen");

        var r = ed.Zeichnung.Elemente.OfType<Raum>().Single();
        Assert.Equal("Wohnen", r.Name);
        Assert.Equal("Räume", r.Ebene);
        Assert.Equal(12e6, r.Flaeche, 3);
        Assert.Equal(14000, r.Umfang, 6);
        Assert.Equal(new Vec2(2000, 1500), r.StempelPosition);
        Assert.Equal(["Wohnen", "A = 12,00 m²", "U = 14,00 m"], r.Stempel().ToArray());
    }

    [Fact]
    public void Umriss_Punkt_fuer_Punkt_und_Anrechnung()
    {
        var ed = NeuerEditor();
        var w = new RaumWerkzeug();
        ed.Starte(w);
        ed.Eingabe("50%");
        ed.Eingabe("#0;0");
        ed.Eingabe("#2000;0");
        ed.Eingabe("#2000;1500");
        ed.Eingabe("#0;1500");
        ed.Enter();
        var r = ed.Zeichnung.Elemente.OfType<Raum>().Single();
        Assert.Equal(0.5, r.Faktor);
        Assert.Equal(1.5e6, r.Angerechnet, 3);
        Assert.Contains("Wfl. 50 % = 1,50 m²", r.Stempel());
    }

    [Fact]
    public void Stempel_im_L_foermigen_Raum_liegt_innen()
    {
        // L: Schwerpunkt läge in der Ecke außerhalb
        List<Vec2> l = [new(0, 0), new(4000, 0), new(4000, 500), new(500, 500), new(500, 4000), new(0, 4000)];
        var p = Raum.Innenpunkt(l);
        Assert.True(Schnitt.InPolygon(p, l));
    }

    [Fact]
    public void Wohnflaechen_Aufstellung_mit_Summe()
    {
        var z = Zeichnung.Eingabeplan();
        z.Elemente.Add(new Raum { Name = "Wohnen", Umriss = Polylinie.Rechteck(new(0, 0), new(5000, 4000)).Punkte });
        z.Elemente.Add(new Raum { Name = "Balkon", Faktor = 0.25, Umriss = Polylinie.Rechteck(new(0, 0), new(4000, 2000)).Punkte });
        var a = Flaechen.Aufstellung(z);
        Assert.Equal(["Balkon", "Wohnen"], a.Select(x => x.Name).ToArray());
        Assert.Equal(22e6, a.Sum(x => x.Angerechnet), 3);
        var text = Flaechen.AlsText(z);
        Assert.Contains("Summe\t28,00 m²\t\t22,00 m²", text);
    }

    [Fact]
    public void Raum_ueberlebt_Speichern_und_Rueckgaengig()
    {
        var p = new Projekt();
        var z = p.Zeichnungen.Count > 0 ? p.Zeichnungen[0] : Zeichnung.Eingabeplan();
        if (p.Zeichnungen.Count == 0) p.Zeichnungen.Add(z);
        z.Elemente.Add(new Raum { Name = "Bad", Faktor = 1, Umriss = Polylinie.Rechteck(new(0, 0), new(2000, 2500)).Punkte, StempelPosition = new(1000, 1200) });
        var wieder = ProjektDatei.AusJson(ProjektDatei.AlsJson(p));
        var r = wieder.Zeichnungen[0].Elemente.OfType<Raum>().Single();
        Assert.Equal("Bad", r.Name);
        Assert.Equal(5e6, r.Flaeche, 3);
        Assert.Equal(new Vec2(1000, 1200), r.StempelPosition);
    }

    [Fact]
    public void Raumgrenze_stoert_Stutzen_nicht()
    {
        var ed = NeuerEditor();
        ed.Zeichnung.Elemente.Add(new Raum { Umriss = Polylinie.Rechteck(new(0, 0), new(4000, 3000)).Punkte, StempelPosition = new(2000, 1500) });
        var l = new Linie { A = new(-1000, 1000), B = new(5000, 1000) };
        ed.Zeichnung.Elemente.Add(l);
        Assert.Null(StutzenWerkzeug.Stutze(ed.Zeichnung, l, new(100, 1000)));
    }

    [Fact]
    public void Stempelgriff_verschiebt_nur_den_Stempel()
    {
        var ed = NeuerEditor();
        var r = new Raum { Umriss = Polylinie.Rechteck(new(0, 0), new(4000, 3000)).Punkte, StempelPosition = new(2000, 1500) };
        ed.Hinzufuegen(r);
        ed.Auswahl.Add(r.Id);
        Assert.True(ed.GriffAnfassen(new(2000, 1500), 1));
        ed.Klick(new(1000, 800), 1);
        var neu = ed.Zeichnung.Elemente.OfType<Raum>().Single();
        Assert.Equal(new Vec2(1000, 800), neu.StempelPosition);
        Assert.Equal(12e6, neu.Flaeche, 3);
    }

    [Fact]
    public void Aeltere_Zeichnung_bekommt_Ebene_Raeume()
    {
        var ed = NeuerEditor();
        ed.Zeichnung.Ebenen.RemoveAll(e => e.Name == "Räume");
        ed.Hinzufuegen(new Raum { Umriss = Polylinie.Rechteck(new(0, 0), new(1000, 1000)).Punkte });
        Assert.Contains(ed.Zeichnung.Ebenen, e => e.Name == "Räume");
        Assert.Equal("Räume", ed.Zeichnung.Elemente.OfType<Raum>().Single().Ebene);
    }
}
