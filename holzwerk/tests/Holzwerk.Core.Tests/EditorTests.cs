using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class EditorTests
{
    private static Editor NeuerEditor()
    {
        var e = new Editor(new Projekt());
        e.FangAn = false;
        return e;
    }

    [Fact]
    public void Linienzug_mit_Zahleneingabe()
    {
        var e = NeuerEditor();
        e.Starte(new LinienWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Bewege(new(500, 0), 1);          // Richtung nach rechts
        e.Eingabe("1000");                  // Länge in Mausrichtung
        e.Eingabe("0;600");                 // relativ dx;dy
        e.Eingabe("500<180");               // polar
        e.Abbrechen();                      // Kette beenden
        var linien = e.Zeichnung.Elemente.OfType<Linie>().ToList();
        Assert.Equal(3, linien.Count);
        Assert.Equal(1000, linien[0].Laenge, 0);
        Assert.Equal(new Vec2(1000.0, 600), new Vec2(Math.Round(linien[1].B.X, 6), Math.Round(linien[1].B.Y, 6)));
        Assert.Equal(500, linien[2].B.X, 6);
        Assert.NotNull(e.Werkzeug);         // nach einmal Esc noch aktiv
        e.Abbrechen();
        Assert.Null(e.Werkzeug);
    }

    [Fact]
    public void Ortho_rastet_Laenge_waagrecht()
    {
        var e = NeuerEditor();
        e.Ortho = true;
        e.Starte(new LinienWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Bewege(new(800, 90), 1);
        e.Eingabe("1250");
        var l = e.Zeichnung.Elemente.OfType<Linie>().Single();
        Assert.Equal(1250, l.B.X, 6);
        Assert.Equal(0, l.B.Y, 6);
    }

    [Fact]
    public void Rechteck_mit_Breite_und_Hoehe_und_Rueckgaengig()
    {
        var e = NeuerEditor();
        e.Starte(new RechteckWerkzeug());
        e.Klick(new(100, 100), 1);
        e.Eingabe("80;200");
        var r = e.Zeichnung.Elemente.OfType<Polylinie>().Single();
        Assert.True(r.Geschlossen);
        Assert.Equal(16000, r.Flaeche, 6);

        e.Rueckgaengig();
        Assert.Empty(e.Zeichnung.Elemente);
        e.Wiederholen();
        Assert.Single(e.Zeichnung.Elemente);
    }

    [Fact]
    public void Polylinie_schliessen_mit_s()
    {
        var e = NeuerEditor();
        e.Starte(new PolylinienWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Eingabe("1000;0");
        e.Eingabe("0;500");
        e.Eingabe("s");
        var p = e.Zeichnung.Elemente.OfType<Polylinie>().Single();
        Assert.True(p.Geschlossen);
        Assert.Equal(3, p.Punkte.Count);
    }

    [Fact]
    public void Kreis_mit_Radius()
    {
        var e = NeuerEditor();
        e.Starte(new KreisWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Eingabe("2*50");
        Assert.Equal(100, e.Zeichnung.Elemente.OfType<Kreis>().Single().Radius);
    }

    [Fact]
    public void Masskette_automatisch_waagrecht()
    {
        var e = NeuerEditor();
        e.Starte(new MassWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Klick(new(1000, 0), 1);
        e.Klick(new(500, -300), 1);   // Lage unterhalb → waagrecht
        e.Klick(new(2500, 0), 1);     // Kettenmaß
        var m = e.Zeichnung.Elemente.OfType<Bemassung>().ToList();
        Assert.Equal(2, m.Count);
        Assert.All(m, x => Assert.Equal(BemassungsRichtung.Horizontal, x.Richtung));
        Assert.Equal(1500, m[1].Wert, 6);
        Assert.Equal(m[0].Lage, m[1].Lage);
        Assert.Equal("Bemaßung", m[0].Ebene);   // automatische Ebene
    }

    [Fact]
    public void Mass_senkrecht_wenn_seitlich()
    {
        Assert.Equal(BemassungsRichtung.Vertikal, MassWerkzeug.AutoRichtung(new(0, 0), new(100, 1000), new(-400, 500)));
        Assert.Equal(BemassungsRichtung.Horizontal, MassWerkzeug.AutoRichtung(new(0, 0), new(100, 1000), new(50, 1400)));
    }

    [Fact]
    public void Schraffur_per_Klick_in_Flaeche()
    {
        var e = NeuerEditor();
        e.Zeichnung.Elemente.Add(Polylinie.Rechteck(new(0, 0), new(1000, 500)));
        e.Zeichnung.Elemente.Add(Polylinie.Rechteck(new(100, 100), new(300, 300)));
        e.Starte(new SchraffurWerkzeug { Muster = Muster.Daemmung });
        e.Klick(new(200, 200), 1); // kleinste umgebende Fläche
        var s = e.Zeichnung.Elemente.OfType<Schraffur>().Single();
        Assert.Equal(40000, s.Flaeche, 6);
        Assert.Equal(Muster.Daemmung, s.Muster);
    }

    [Fact]
    public void Kantholz_mit_Mass()
    {
        var e = NeuerEditor();
        e.Starte(new KantholzWerkzeug());
        e.Eingabe("60;160");
        e.Klick(new(0, 0), 1);
        var r = e.Zeichnung.Elemente.OfType<Polylinie>().Single();
        Assert.Equal(60 * 160, r.Flaeche, 6);
        Assert.Equal("Holz", r.Ebene);
        Assert.Single(e.Zeichnung.Elemente.OfType<Schraffur>(), s => s.Muster == Muster.Hirnholz);
        e.Rueckgaengig();
        Assert.Empty(e.Zeichnung.Elemente); // ein Schritt für beide Teile
    }

    [Fact]
    public void Verschieben_Kopieren_Drehen_Spiegeln()
    {
        var e = NeuerEditor();
        var l = new Linie { A = new(0, 0), B = new(100, 0) };
        e.Zeichnung.Elemente.Add(l);
        e.Auswahl.Add(l.Id);

        e.Starte(new VerschiebenWerkzeug(false));
        e.Klick(new(0, 0), 1);
        e.Eingabe("50;50");
        var v = e.Zeichnung.Elemente.OfType<Linie>().Single();
        Assert.Equal(new Vec2(50, 50), v.A);
        Assert.Null(e.Werkzeug);

        e.Starte(new VerschiebenWerkzeug(true));
        e.Klick(new(0, 0), 1);
        e.Eingabe("0;100");
        e.Eingabe("0;200");
        Assert.Equal(3, e.Zeichnung.Elemente.Count);

        e.Auswahl.Clear();
        e.Auswahl.Add(v.Id);
        e.Starte(new DrehenWerkzeug(false));
        e.Klick(new(50, 50), 1);
        e.Eingabe("90");
        var d = e.Zeichnung.Elemente.OfType<Linie>().First(x => x.Id == v.Id);
        Assert.Equal(50, d.B.X, 6);
        Assert.Equal(150, d.B.Y, 6);

        e.Starte(new SpiegelnWerkzeug(true));
        e.Klick(new(0, 0), 1);
        e.Klick(new(0, 10), 1);
        Assert.Equal(4, e.Zeichnung.Elemente.Count);
        Assert.Contains(e.Zeichnung.Elemente.OfType<Linie>(), x => Math.Abs(x.A.X + 50) < 1e-6);
    }

    [Fact]
    public void Ohne_Auswahl_meldet_Werkzeug_und_endet()
    {
        var e = NeuerEditor();
        e.Starte(new VerschiebenWerkzeug(false));
        Assert.Null(e.Werkzeug);
        Assert.Contains("auswählen", e.Meldung);
    }

    [Fact]
    public void Parallele_zu_Linie_und_Polylinie()
    {
        var e = NeuerEditor();
        var l = new Linie { A = new(0, 0), B = new(1000, 0) };
        e.Zeichnung.Elemente.Add(l);
        e.Starte(new ParalleleWerkzeug());
        e.Eingabe("160");
        e.Klick(new(500, 0), 1);
        e.Klick(new(500, 50), 1);
        var p = e.Zeichnung.Elemente.OfType<Linie>().Last();
        Assert.Equal(160, p.A.Y, 6);

        var pts = ParalleleWerkzeug.PolylinieVersetzt([new(0, 0), new(100, 0), new(100, 100), new(0, 100)], true, -10);
        // nach außen (rechts der Laufrichtung bei Gegenuhrzeigersinn)
        Assert.Equal(new Vec2(-10, -10), new Vec2(Math.Round(pts[0].X, 6), Math.Round(pts[0].Y, 6)));
        Assert.Equal(new Vec2(110, 110), new Vec2(Math.Round(pts[2].X, 6), Math.Round(pts[2].Y, 6)));
    }

    [Fact]
    public void Stutzen_und_Dehnen()
    {
        var z = new Zeichnung();
        var h = new Linie { A = new(0, 0), B = new(1000, 0) };
        var v1 = new Linie { A = new(300, -100), B = new(300, 100) };
        var v2 = new Linie { A = new(700, -100), B = new(700, 100) };
        z.Elemente.AddRange([h, v1, v2]);

        var teile = StutzenWerkzeug.Stutze(z, h, new(500, 0))!;
        Assert.Equal(2, teile.Count);
        Assert.Equal(300, ((Linie)teile[0]).B.X, 6);
        Assert.Equal(700, ((Linie)teile[1]).A.X, 6);

        var kurz = new Linie { A = new(0, 50), B = new(100, 50) };
        z.Elemente.Add(kurz);
        var lang = DehnenWerkzeug.Dehne(z, kurz, new(90, 50))!;
        Assert.Equal(300, lang.B.X, 6);
        Assert.Null(DehnenWerkzeug.Dehne(z, new Linie { A = new(0, 500), B = new(10, 500) }, new(10, 500)));
    }

    [Fact]
    public void Zeichenwechsel_und_Rueckgaengig_behalten_aktive_Zeichnung()
    {
        var e = NeuerEditor();
        var plan = e.NeueZeichnung(Zeichnung.Eingabeplan());
        e.Starte(new LinienWerkzeug());
        e.Klick(new(0, 0), 1);
        e.Klick(new(10, 0), 1);
        e.Rueckgaengig();
        Assert.Equal(plan.Id, e.Zeichnung.Id);
        Assert.Empty(e.Zeichnung.Elemente);
        Assert.Equal(2, e.Projekt.Zeichnungen.Count);
    }

    [Fact]
    public void Fang_auf_Endpunkt_beim_Zeichnen()
    {
        var e = new Editor(new Projekt());
        e.Zeichnung.Elemente.Add(new Linie { A = new(0, 0), B = new(1000, 0) });
        e.Starte(new LinienWerkzeug());
        e.Klick(new(997, 3), 10);
        e.Klick(new(1000, 500), 10);
        var neu = e.Zeichnung.Elemente.OfType<Linie>().Last();
        Assert.Equal(new Vec2(1000, 0), neu.A);
    }

    [Fact]
    public void Rahmenauswahl_und_Loeschen()
    {
        var e = NeuerEditor();
        e.Zeichnung.Elemente.Add(new Linie { A = new(0, 0), B = new(100, 0) });
        e.Zeichnung.Elemente.Add(new Linie { A = new(500, 0), B = new(600, 0) });
        e.AuswahlRahmen(new(-10, -10), new(200, 10), false);
        Assert.Single(e.Auswahl);
        e.Loeschen();
        Assert.Single(e.Zeichnung.Elemente);
    }

    [Fact]
    public void Zerlegen_macht_Linien()
    {
        var e = NeuerEditor();
        var r = Polylinie.Rechteck(new(0, 0), new(10, 10));
        e.Zeichnung.Elemente.Add(r);
        e.Auswahl.Add(r.Id);
        e.Zerlegen();
        Assert.Equal(4, e.Zeichnung.Elemente.OfType<Linie>().Count());
    }
}
