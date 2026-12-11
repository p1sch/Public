using System.Text;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class ZeichnenTests
{
    [Theory]
    [InlineData("1250", 1250)]
    [InlineData("2,5*400", 1000)]
    [InlineData("(80+60)/2", 70)]
    [InlineData("12.5+2*20", 52.5)]
    [InlineData("-50+100", 50)]
    [InlineData("3x200", 600)]
    public void Ausdruck_rechnet(string eingabe, double erwartet) =>
        Assert.Equal(erwartet, Ausdruck.Rechne(eingabe), 9);

    [Theory]
    [InlineData("12+")]
    [InlineData("(3")]
    [InlineData("abc")]
    [InlineData("5/0")]
    public void Ausdruck_fehler(string eingabe) => Assert.False(Ausdruck.Versuche(eingabe, out _));

    [Theory]
    [InlineData(1250, "1,25")]
    [InlineData(1255, "1,25⁵")]
    [InlineData(240, "24")]
    [InlineData(115, "11⁵")]
    [InlineData(9990, "9,99")]
    [InlineData(365, "36⁵")]
    [InlineData(1000, "1,00")]
    [InlineData(10010, "10,01")]
    public void Baumass(double mm, string erwartet) => Assert.Equal(erwartet, Masszahl.Baumass(mm));

    [Fact]
    public void Masstext_Einheiten()
    {
        Assert.Equal("1250", Masszahl.Formatiere(1250, MassEinheit.Mm));
        Assert.Equal("12,5", Masszahl.Formatiere(12.5, MassEinheit.Mm));
        Assert.Equal("13", Masszahl.Formatiere(13.02, MassEinheit.Mm));
        Assert.Equal("125", Masszahl.Formatiere(1250, MassEinheit.Cm));
        Assert.Equal("12,5", Masszahl.Formatiere(125, MassEinheit.Cm, 1));
        Assert.Equal("1,25", Masszahl.Formatiere(1250, MassEinheit.M));
    }

    [Fact]
    public void Schnittpunkt_zweier_Linien()
    {
        var p = Schnitt.StreckeStrecke(new(new(0, 0), new(10, 10)), new(new(0, 10), new(10, 0))).Single();
        Assert.Equal(5, p.X, 9);
        Assert.Equal(5, p.Y, 9);
    }

    [Fact]
    public void Schnittpunkt_Linie_Kreis()
    {
        var k = new Kreisbogen(new(0, 0), 5, 0, 2 * Math.PI);
        var ps = Schnitt.StreckeBogen(new(new(-10, 0), new(10, 0)), k).OrderBy(p => p.X).ToList();
        Assert.Equal(2, ps.Count);
        Assert.Equal(-5, ps[0].X, 9);
        Assert.Equal(5, ps[1].X, 9);
    }

    [Fact]
    public void Fang_bevorzugt_Endpunkt_und_findet_Schnittpunkt()
    {
        var z = new Zeichnung();
        z.Elemente.Add(new Linie { A = new(0, 0), B = new(100, 0) });
        z.Elemente.Add(new Linie { A = new(30, -20), B = new(30, 80) });

        var e = Fang.Suche(z, new(98, 1), 5, FangModi.Standard);
        Assert.Equal(FangArt.Endpunkt, e.Art);
        Assert.Equal(new Vec2(100, 0), e.Punkt);

        var s = Fang.Suche(z, new(32, 2), 5, FangModi.Standard);
        Assert.Equal(FangArt.Schnittpunkt, s.Art);
        Assert.Equal(30, s.Punkt.X, 9);

        var r = Fang.Suche(z, new(200.4, 303.7), 5, FangModi.Keine, raster: new() { X = 10, Fangen = true });
        Assert.Equal(new Vec2(200, 300), r.Punkt);
    }

    [Fact]
    public void Winkelfang_rastet_ein()
    {
        var p = Fang.Winkelfang(new(0, 0), new(100, 3), 90);
        Assert.Equal(0, p.Y, 9);
        Assert.Equal(100, p.X, 9);
    }

    [Fact]
    public void Bemassung_misst_horizontal_vertikal_und_schraeg()
    {
        var m = new Bemassung { P1 = new(0, 0), P2 = new(300, 400), Lage = new(0, -100) };
        Assert.Equal(500, m.Wert, 9);
        m.Richtung = BemassungsRichtung.Horizontal;
        Assert.Equal(300, m.Wert, 9);
        m.Richtung = BemassungsRichtung.Vertikal;
        Assert.Equal(400, m.Wert, 9);
    }

    [Fact]
    public void Bogen_durch_drei_Punkte()
    {
        var b = Bogen.DurchDreiPunkte(new(10, 0), new(0, 10), new(-10, 0))!;
        Assert.Equal(0, b.Mitte.X, 9);
        Assert.Equal(0, b.Mitte.Y, 9);
        Assert.Equal(10, b.Radius, 9);
        Assert.Equal(0, b.StartGrad, 6);
        Assert.Equal(180, b.EndGrad, 6);
        // Umgekehrte Reihenfolge: Bogen geht trotzdem über den oberen Punkt
        var c = Bogen.DurchDreiPunkte(new(-10, 0), new(0, 10), new(10, 0))!;
        var k = c.AlsKurve();
        Assert.True(k.EnthaeltWinkel(Math.PI / 2));
        Assert.Null(Bogen.DurchDreiPunkte(new(0, 0), new(1, 1), new(2, 2)));
    }

    [Fact]
    public void Drehen_und_Spiegeln()
    {
        var l = new Linie { A = new(0, 0), B = new(100, 0) };
        var d = (Linie)l.Abgebildet(Abbildung.Drehung(Vec2.Null, Math.PI / 2));
        Assert.Equal(100, d.B.Y, 9);
        Assert.Equal(0, d.B.X, 9);

        var s = (Linie)l.Abgebildet(Abbildung.Spiegelung(new(0, 50), new(10, 50)));
        Assert.Equal(100, s.A.Y, 9);

        var b = new Bogen { Mitte = Vec2.Null, Radius = 10, StartGrad = 0, EndGrad = 90 };
        var bs = (Bogen)b.Abgebildet(Abbildung.Spiegelung(Vec2.Null, new(1, 0))); // an X-Achse
        var k = bs.AlsKurve();
        Assert.True(k.EnthaeltWinkel(-Math.PI / 4));   // jetzt unten
        Assert.False(k.EnthaeltWinkel(Math.PI / 4));

        var t = new Text { Position = Vec2.Null, Inhalt = "A" };
        var ts = (Text)t.Abgebildet(Abbildung.Spiegelung(Vec2.Null, new(0, 1)));
        Assert.Equal(0, ts.WinkelGrad, 6); // lesbar, nicht spiegelverkehrt
        Assert.Equal(TextAusrichtung.Rechts, ts.Ausrichtung); // belegt dieselbe (gespiegelte) Fläche
        var th = (Text)t.Abgebildet(Abbildung.Spiegelung(Vec2.Null, new(1, 0)));
        Assert.Equal(0, th.WinkelGrad, 6); // an waagrechter Achse: nicht auf dem Kopf
    }

    [Fact]
    public void Schraffur_bleibt_im_Umriss()
    {
        var z = new Zeichnung { Massstab = 10 };
        var s = new Schraffur { Umriss = [new(0, 0), new(200, 0), new(200, 100), new(0, 100)], Muster = Muster.Diagonal, Abstand = 2 };
        var striche = Darstellung.Von(z, s).OfType<StrichP>().ToList();
        Assert.True(striche.Count > 5);
        Assert.All(striche, p =>
        {
            Assert.InRange(p.A.X, -1e-6, 200 + 1e-6);
            Assert.InRange(p.B.Y, -1e-6, 100 + 1e-6);
        });
        foreach (var m in Enum.GetValues<Muster>())
        {
            s.Muster = m;
            Assert.NotEmpty(Darstellung.Von(z, s));
        }
    }

    [Fact]
    public void Auswahl_Treffer_und_Rahmen()
    {
        var z = new Zeichnung();
        var a = new Linie { A = new(0, 0), B = new(100, 0) };
        var b = new Kreis { Mitte = new(300, 0), Radius = 50 };
        z.Elemente.AddRange([a, b]);
        Assert.Same(a, Auswahl.Treffer(z, new(50, 2), 5));
        Assert.Same(b, Auswahl.Treffer(z, new(350, 1), 5));
        Assert.Null(Auswahl.Treffer(z, new(300, 0), 5)); // Kreismitte ist nicht der Kreis

        // Fenster (links → rechts): nur vollständig enthaltene
        Assert.Equal([a], Auswahl.ImRahmen(z, new(-10, -10), new(200, 10)));
        // Kreuzen (rechts → links): auch angeschnittene
        Assert.Equal(2, Auswahl.ImRahmen(z, new(320, 60), new(50, -60)).Count);

        z.Ebenen.First(e => e.Name == "Konstruktion").Gesperrt = true;
        Assert.Null(Auswahl.Treffer(z, new(50, 2), 5));
    }

    [Fact]
    public void Zeichnung_im_Projekt_JSON_hin_und_zurueck()
    {
        var p = new Projekt { Name = "Detailtest" };
        p.Zeichnungen.Add(Beispiele.Wandaufbau());
        p.Zeichnungen.Add(Beispiele.Grundriss());
        var q = ProjektDatei.AusJson(ProjektDatei.AlsJson(p));
        Assert.Equal(2, q.Zeichnungen.Count);
        Assert.Equal(p.Zeichnungen[0].Elemente.Count, q.Zeichnungen[0].Elemente.Count);
        Assert.Equal(p.Zeichnungen[0].Elemente.Select(e => e.GetType()), q.Zeichnungen[0].Elemente.Select(e => e.GetType()));
        Assert.Equal(MassEinheit.Bau, q.Zeichnungen[1].Bemassung.Einheit);
        Assert.Contains("\"art\": \"schraffur\"", ProjektDatei.AlsJson(p));
    }

    [Fact]
    public void Alte_Projektdatei_ohne_Zeichnungen_laedt()
    {
        const string alt = """{"Format":"holzwerk-projekt","Version":1,"Projekt":{"Name":"Alt","Staebe":[],"Daecher":[]}}""";
        var p = ProjektDatei.AusJson(alt);
        Assert.Equal("Alt", p.Name);
        Assert.Empty(p.Zeichnungen);
    }

    [Fact]
    public void Pdf_und_Dxf_werden_erzeugt()
    {
        var p = new Projekt { Name = "EFH Muster", Bauherr = "Familie Muster" };
        p.Plankopf.Firma = "Zimmerei Beispiel";
        foreach (var z in new[] { Beispiele.Wandaufbau(), Beispiele.Grundriss() })
        {
            var e = new PlanEinstellungen { Format = Blattformat.A3 };
            Assert.Null(Plan.Pruefe(z, e));
            var pdf = Plan.AlsPdf(p, z, e);
            var kopf = Encoding.Latin1.GetString(pdf, 0, 8);
            Assert.StartsWith("%PDF-1.4", kopf);
            Assert.EndsWith("%%EOF\n", Encoding.Latin1.GetString(pdf));

            var dxf = DxfExport.Erzeuge(z);
            Assert.StartsWith("0\nSECTION", dxf);
            Assert.EndsWith("0\nEOF\n", dxf);
            Assert.Contains("BEMASSUNG", dxf);

            var ziel = Environment.GetEnvironmentVariable("HOLZWERK_BEISPIELE");
            if (!string.IsNullOrEmpty(ziel))
            {
                Directory.CreateDirectory(ziel);
                File.WriteAllBytes(Path.Combine(ziel, z.Name + ".pdf"), pdf);
                File.WriteAllText(Path.Combine(ziel, z.Name + ".dxf"), dxf);
            }
        }
    }

    [Fact]
    public void Plan_warnt_wenn_zu_gross()
    {
        var z = Beispiele.Grundriss();
        z.Massstab = 20;
        Assert.NotNull(Plan.Pruefe(z, new PlanEinstellungen { Format = Blattformat.A4 }));
    }
}
