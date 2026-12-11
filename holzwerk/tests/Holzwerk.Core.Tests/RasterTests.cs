using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class RasterTests
{
    private static Editor Neu(params Element[] elemente)
    {
        var p = new Projekt();
        p.Zeichnungen.Add(Zeichnung.Detail());
        p.Zeichnungen[0].Elemente.AddRange(elemente);
        return new Editor(p);
    }

    private static void Gleich(Vec2 soll, Vec2 ist) => Assert.True(Vec2.Abstand(soll, ist) < 1e-6, $"{soll} erwartet, {ist} bekommen");

    [Fact]
    public void Raster_rastet_mit_Ursprung_und_Drehung_ein()
    {
        var r = new RasterEinstellung { X = 625, Ursprung = new(100, 50) };
        Gleich(new(725, 50), r.Einrasten(new(700, 80)));
        r = new() { X = 100, WinkelGrad = 30 };
        Gleich(Vec2.AusWinkel(Math.PI / 6, 300), r.Einrasten(Vec2.AusWinkel(Math.PI / 6, 310)));
        r = new() { X = 100, Y = 50 };
        Gleich(new(100, 50), r.Einrasten(new(120, 60)));
    }

    [Fact]
    public void Anzeige_und_Fang_sind_unabhaengig()
    {
        var ed = Neu();
        ed.Zeichnung.Raster.Anzeigen = true;
        Gleich(new(13, 17), ed.Fange(new(13, 17), 2));
        ed.Zeichnung.Raster.Anzeigen = false;
        ed.Zeichnung.Raster.Fangen = true;
        Gleich(new(10, 20), ed.Fange(new(13, 17), 2));
        ed.FangAn = false; // F3 schaltet nur die Punktarten
        Gleich(new(10, 20), ed.Fange(new(13, 17), 2));
        ed.FangPause = true; // Alt
        Gleich(new(13, 17), ed.Fange(new(13, 17), 2));
    }

    [Fact]
    public void Nur_in_der_Naehe_laesst_sonst_frei()
    {
        var ed = Neu();
        ed.Zeichnung.Raster.Fangen = ed.Zeichnung.Raster.NurInDerNaehe = true;
        Gleich(new(10, 10), ed.Fange(new(11, 10), 2));
        Gleich(new(14, 15), ed.Fange(new(14, 15), 2));
    }

    [Fact]
    public void Endpunkt_gewinnt_und_Linie_wird_an_Rasterlinien_gefangen()
    {
        var ed = Neu(new Linie { A = new(3, 3), B = new(203, 53) });
        ed.Zeichnung.Raster.Fangen = true;
        Gleich(new(3, 3), ed.Fange(new(4, 4), 3));
        // Linie y = 3 + (x-3)/4: bei x = 60 liegt y = 17,25
        Gleich(new(60, 17.25), ed.Fange(new(61, 17), 3));
        Assert.Equal(FangArt.AufLinie, ed.LetzterFang.Art);
    }

    [Fact]
    public void Runde_Laengen_ab_dem_letzten_Punkt()
    {
        var ed = Neu();
        ed.RundeLaenge = 50;
        ed.Starte(new LinienWerkzeug());
        ed.Klick(new(7, 3), 2);
        ed.Klick(new(1238, 3), 2);
        Assert.Equal(1250, Assert.IsType<Linie>(Assert.Single(ed.Zeichnung.Elemente)).Laenge, 6);
    }

    [Fact]
    public void Runde_Laengen_beim_Rechteck_je_Seite()
    {
        var ed = Neu();
        ed.RundeLaenge = 10;
        ed.Starte(new RechteckWerkzeug());
        ed.Klick(new(0, 0), 2);
        Gleich(new(120, 60), ed.Fange(new(118, 63), 2));
    }

    [Fact]
    public void Ortho_haelt_auch_neben_einer_Linie_und_folgt_der_Rasterdrehung()
    {
        // schräge Linie in der Nähe: Ortho bleibt waagrecht und trifft ihren Schnittpunkt
        var ed = Neu(new Linie { A = new(100, -50), B = new(120, 50) });
        ed.Ortho = true;
        ed.Starte(new LinienWerkzeug());
        ed.Klick(new(0, 0), 2);
        Gleich(new(110, 0), ed.Fange(new(112, 3), 5));

        ed = Neu();
        ed.Ortho = true;
        ed.Zeichnung.Raster.WinkelGrad = 30;
        ed.Starte(new LinienWerkzeug());
        ed.Klick(new(0, 0), 2);
        var p = ed.Fange(Vec2.AusWinkel(35 * Math.PI / 180, 100), 2);
        Assert.Equal(30, p.Winkel * 180 / Math.PI, 6);
    }

    [Fact]
    public void Rueckgaengig_dreht_das_Raster_nicht_zurueck()
    {
        var ed = Neu();
        ed.Hinzufuegen(new Linie { A = new(0, 0), B = new(100, 0) });
        ed.Zeichnung.Raster.X = 625;
        var v = ed.Version;
        ed.RasterGeaendert();
        Assert.True(ed.Version > v);
        ed.Rueckgaengig();
        Assert.Empty(ed.Zeichnung.Elemente);
        Assert.Equal(625, ed.Zeichnung.Raster.X);
    }

    [Fact]
    public void Raster_wird_gespeichert_und_fehlt_in_alten_Dateien_nicht()
    {
        var p = new Projekt();
        p.Zeichnungen.Add(Zeichnung.Detail());
        p.Zeichnungen[0].Raster = new() { X = 625, HauptJede = 2, Ursprung = new(5, 6), Bild = RasterBild.Punkte };
        var r = ProjektDatei.AusJson(ProjektDatei.AlsJson(p)).Zeichnungen[0].Raster;
        Assert.Equal((625, 2, new Vec2(5, 6), RasterBild.Punkte), (r.X, r.HauptJede, r.Ursprung, r.Bild));
        var alt = ProjektDatei.AusJson("""{"Format":"holzwerk-projekt","Version":1,"Projekt":{"Zeichnungen":[{"Name":"Alt"}]}}""");
        Assert.NotNull(alt.Zeichnungen[0].Raster);
    }

    [Theory]
    [InlineData(1, 1, 10)]      // 10 px je Schritt: alles sichtbar
    [InlineData(0.5, 0, 10)]    // 5 px: nur Hauptlinien
    [InlineData(0.05, 0, 20)]   // Hauptlinien 5 px: verdoppelt
    [InlineData(0.01, 0, 100)]
    public void Raster_wird_beim_Herauszoomen_groeber(double k, long neben, long haupt) =>
        Assert.Equal((neben, haupt), new RasterEinstellung().Stufen(k));

    [Fact]
    public void Ursprung_und_Drehung_lassen_sich_anklicken()
    {
        var ed = Neu(new Linie { A = new(0, 0), B = Vec2.AusWinkel(Math.PI / 6 + Math.PI / 2, 1000) });
        ed.Starte(new RasterWerkzeug(false));
        ed.Klick(new(300, 400), 2);
        Gleich(new(300, 400), ed.Zeichnung.Raster.Ursprung);
        Assert.Null(ed.Werkzeug);
        ed.Starte(new RasterWerkzeug(true));
        ed.Klick(Vec2.AusWinkel(Math.PI / 6 + Math.PI / 2, 500) + new Vec2(1, 0), 5);
        Assert.Equal(30, ed.Zeichnung.Raster.WinkelGrad, 5);
    }

    [Fact]
    public void Stutzen_nimmt_nur_das_angeklickte_Stueck_auch_nahe_am_Schnittpunkt()
    {
        var ed = Neu(new Linie { A = new(0, 0), B = new(1000, 0) },
            new Linie { A = new(300, -100), B = new(300, 100) }, new Linie { A = new(700, -100), B = new(700, 100) });
        ed.Starte(new StutzenWerkzeug());
        ed.Klick(new(290, 0), 20);
        var rest = Assert.Single(ed.Zeichnung.Elemente.OfType<Linie>(), l => l.A.Y == 0 && l.B.Y == 0);
        Assert.Equal(700, rest.Laenge, 6);
    }

    [Fact]
    public void Rueckgaengig_in_der_Polylinie_nimmt_nur_den_letzten_Punkt_weg()
    {
        var ed = Neu();
        ed.Hinzufuegen(new Linie { A = new(0, 500), B = new(100, 500) });
        ed.Starte(new PolylinienWerkzeug());
        ed.Klick(new(0, 0), 1);
        ed.Klick(new(100, 0), 1);
        ed.Klick(new(100, 80), 1);
        ed.Rueckgaengig();
        ed.Enter();
        Assert.Contains(ed.Zeichnung.Elemente, e => e is Linie);
        Assert.Equal(2, ed.Zeichnung.Elemente.OfType<Polylinie>().Single().Punkte.Count);
    }

    [Fact]
    public void Raum_per_Klick_geht_auch_mit_Rasterfang()
    {
        var ed = Neu(Polylinie.Rechteck(new(0, 0), new(104, 104)));
        ed.Zeichnung.Raster.X = 500;
        ed.Zeichnung.Raster.Fangen = true;
        ed.Starte(new RaumWerkzeug());
        ed.Klick(new(60, 40), 1);
        Assert.Single(ed.Zeichnung.Elemente.OfType<Raum>());
    }

    [Fact]
    public void Klick_und_Mausbewegung_melden_sich_sofort()
    {
        var ed = Neu();
        var n = 0;
        ed.HinweisGeaendert += () => n++;
        ed.Starte(new MessenWerkzeug());
        ed.Klick(new(0, 0), 1);
        ed.Bewege(new(50, 0), 1);
        ed.Klick(new(100, 0), 1);
        Assert.True(n >= 3);
        Assert.Contains("100 mm", ed.Meldung);
        ed.Klick(new(0, 0), 1);
        Assert.Null(ed.Meldung); // alte Meldung bleibt nicht stehen
    }

    [Fact]
    public void Fahne_zeigt_Laenge_und_Winkel_oder_Breite_und_Hoehe()
    {
        var ed = Neu();
        ed.Starte(new LinienWerkzeug());
        Assert.Null(ed.Werkzeug!.Fahne);
        ed.Klick(new(0, 0), 1);
        ed.Bewege(new(0, 250), 1);
        Assert.Equal("250 mm   90°", ed.Werkzeug!.Fahne);
        ed.Starte(new RechteckWerkzeug());
        ed.Klick(new(0, 0), 1);
        ed.Bewege(new(200, -80), 1);
        Assert.Equal("200 × 80 mm", ed.Werkzeug!.Fahne);
    }
}
