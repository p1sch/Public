using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class GriffTests
{
    private static Editor NeuerEditor()
    {
        var e = new Editor(new Projekt());
        e.FangAn = false;
        return e;
    }

    private static T Waehle<T>(Editor ed, T el) where T : Element
    {
        ed.Hinzufuegen(el);
        ed.Auswahl.Clear();
        ed.Auswahl.Add(el.Id);
        return el;
    }

    [Fact]
    public void Linienende_ziehen_mit_Klick_und_Zahleneingabe()
    {
        var ed = NeuerEditor();
        var l = Waehle(ed, new Linie { A = new(0, 0), B = new(1000, 0) });

        Assert.True(ed.GriffAnfassen(new(1002, 1), 5));
        Assert.IsType<GriffWerkzeug>(ed.Werkzeug);
        ed.Eingabe("250;0"); // relativ zur alten Griffstelle

        var neu = Assert.IsType<Linie>(Assert.Single(ed.Zeichnung.Elemente));
        Assert.Equal(l.Id, neu.Id);
        Assert.Equal(1250, neu.B.X, 6);
        Assert.Equal(new Vec2(0, 0), neu.A);
        Assert.Null(ed.Werkzeug);
        Assert.Contains(l.Id, ed.Auswahl); // bleibt ausgewählt

        ed.Rueckgaengig();
        Assert.Equal(1000, ed.Zeichnung.Elemente.OfType<Linie>().Single().B.X, 6);
    }

    [Fact]
    public void Linienmitte_verschiebt_ganze_Linie()
    {
        var ed = NeuerEditor();
        Waehle(ed, new Linie { A = new(0, 0), B = new(1000, 0) });
        Assert.True(ed.GriffAnfassen(new(500, 0), 5));
        ed.Klick(new(500, 300), 5);
        var l = ed.Zeichnung.Elemente.OfType<Linie>().Single();
        Assert.Equal(new Vec2(0, 300), l.A);
        Assert.Equal(new Vec2(1000, 300), l.B);
    }

    [Fact]
    public void Ohne_Auswahl_kein_Griff()
    {
        var ed = NeuerEditor();
        ed.Hinzufuegen(new Linie { A = new(0, 0), B = new(1000, 0) });
        ed.Auswahl.Clear();
        Assert.False(ed.GriffAnfassen(new(0, 0), 5));
        Assert.Null(ed.Werkzeug);
    }

    [Fact]
    public void Polygonecke_ziehen()
    {
        var ed = NeuerEditor();
        Waehle(ed, Polylinie.Rechteck(new(0, 0), new(1000, 500)));
        Assert.True(ed.GriffAnfassen(new(1000, 500), 5));
        ed.Klick(new(1200, 800), 5);
        var p = ed.Zeichnung.Elemente.OfType<Polylinie>().Single();
        Assert.True(p.Geschlossen);
        Assert.Equal(new Vec2(1200, 800), p.Punkte[2]);
        Assert.Equal(new Vec2(1000, 0), p.Punkte[1]);
    }

    [Fact]
    public void Kreisradius_am_Quadrantengriff()
    {
        var ed = NeuerEditor();
        Waehle(ed, new Kreis { Mitte = new(0, 0), Radius = 100 });
        Assert.True(ed.GriffAnfassen(new(0, 100), 5));
        ed.Eingabe("#0;250");
        Assert.Equal(250, ed.Zeichnung.Elemente.OfType<Kreis>().Single().Radius, 6);
    }

    [Fact]
    public void Bogen_bleibt_durch_Start_und_Ende_wenn_Mitte_gezogen()
    {
        var ed = NeuerEditor();
        Waehle(ed, Bogen.DurchDreiPunkte(new(-100, 0), new(0, 100), new(100, 0))!);
        Assert.True(ed.GriffAnfassen(new(0, 100), 5));
        ed.Klick(new(0, 50), 5);
        var b = ed.Zeichnung.Elemente.OfType<Bogen>().Single().AlsKurve();
        Assert.Equal(-100, Math.Min(b.StartPunkt.X, b.EndPunkt.X), 6);
        Assert.Equal(100, Math.Max(b.StartPunkt.X, b.EndPunkt.X), 6);
        Assert.Equal(50, b.PunktBei((b.Start + b.Ende) / 2).Y, 6);
    }

    [Fact]
    public void Nullange_Linie_wird_abgelehnt()
    {
        var ed = NeuerEditor();
        Waehle(ed, new Linie { A = new(0, 0), B = new(1000, 0) });
        Assert.True(ed.GriffAnfassen(new(1000, 0), 5));
        ed.Eingabe("#0;0");
        Assert.NotNull(ed.Meldung);
        Assert.Equal(1000, ed.Zeichnung.Elemente.OfType<Linie>().Single().Laenge, 6);
    }

    [Fact]
    public void Masszahl_verschieben_und_zuruecksetzen()
    {
        var ed = NeuerEditor();
        var m = Waehle(ed, new Bemassung { P1 = new(0, 0), P2 = new(1000, 0), Lage = new(0, 300), Richtung = BemassungsRichtung.Horizontal });
        var z = ed.Zeichnung;

        var textGriff = Griffe.Von(z, m).Single(g => g.Art == GriffArt.Masstext);
        Assert.Equal(500, textGriff.Punkt.X, 6); // automatisch mittig über der Maßlinie
        Assert.True(textGriff.Punkt.Y > 300);

        Assert.True(ed.GriffAnfassen(textGriff.Punkt, 1));
        ed.Klick(new(1500, 600), 1);
        var neu = z.Elemente.OfType<Bemassung>().Single();
        Assert.Equal(new Vec2(1500, 600), neu.TextPosition);
        Assert.Equal(1000, neu.Wert, 6); // Maß selbst unverändert

        // weit weg: Hinweislinie zur Maßlinie
        var striche = Darstellung.Von(z, neu).OfType<StrichP>().Count();
        var stricheOhne = Darstellung.Von(z, new Bemassung { P1 = neu.P1, P2 = neu.P2, Lage = neu.Lage, Richtung = neu.Richtung }).OfType<StrichP>().Count();
        Assert.Equal(stricheOhne + 1, striche);

        ed.MasstextZuruecksetzen();
        Assert.Null(z.Elemente.OfType<Bemassung>().Single().TextPosition);
    }

    [Fact]
    public void Masslinie_ziehen_nimmt_verschobene_Zahl_mit()
    {
        var ed = NeuerEditor();
        var m = Waehle(ed, new Bemassung
        {
            P1 = new(0, 0), P2 = new(1000, 0), Lage = new(0, 300), Richtung = BemassungsRichtung.Horizontal,
            TextPosition = new(1400, 330),
        });
        var linienGriff = Griffe.Von(ed.Zeichnung, m).First(g => g.Art == GriffArt.Masslinie);
        Assert.True(ed.GriffAnfassen(linienGriff.Punkt, 1));
        ed.Eingabe("0;200");
        var neu = ed.Zeichnung.Elemente.OfType<Bemassung>().Single();
        Assert.Equal(500, neu.Masslinie().A.Y, 6);
        Assert.Equal(new Vec2(1400, 530), neu.TextPosition);
    }

    [Fact]
    public void Esc_bricht_Ziehen_ab()
    {
        var ed = NeuerEditor();
        Waehle(ed, new Linie { A = new(0, 0), B = new(1000, 0) });
        Assert.True(ed.GriffAnfassen(new(1000, 0), 5));
        ed.Bewege(new(2000, 0), 5);
        Assert.Single(ed.Werkzeug!.Vorschau);
        ed.Abbrechen();
        Assert.Null(ed.Werkzeug);
        Assert.Equal(1000, ed.Zeichnung.Elemente.OfType<Linie>().Single().B.X, 6);
    }
}
