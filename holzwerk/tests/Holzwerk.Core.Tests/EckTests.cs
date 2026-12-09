using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class EckTests
{
    // Zwei Linien, die sich bei (0,0) kreuzen: waagrecht von -200 bis 1000, senkrecht von -300 bis 800
    private static (Editor ed, Linie waag, Linie senk) Kreuz()
    {
        var ed = new Editor(new Projekt()) { FangAn = false };
        var w = new Linie { A = new(-200, 0), B = new(1000, 0) };
        var s = new Linie { A = new(0, -300), B = new(0, 800) };
        ed.Hinzufuegen(w);
        ed.Hinzufuegen(s);
        return (ed, w, s);
    }

    private static Vec2 R(Vec2 v) => new(Math.Round(v.X, 6), Math.Round(v.Y, 6));

    [Fact]
    public void Abrunden_rechter_Winkel()
    {
        var (_, w, s) = Kreuz();
        var e = Ecke.Verbinde(w, new(500, 0), s, new(0, 500), 100, 0, out var grund);
        Assert.Null(grund);
        Assert.NotNull(e);
        Assert.Equal(new Vec2(1000, 0), R(e.Erste.A));
        Assert.Equal(new Vec2(100, 0), R(e.Erste.B));
        Assert.Equal(new Vec2(0, 100), R(e.Zweite.A));
        Assert.Equal(new Vec2(0, 800), R(e.Zweite.B));
        var b = Assert.IsType<Bogen>(e.Verbindung);
        Assert.Equal(100, b.Radius, 6);
        Assert.Equal(new Vec2(100, 100), R(b.Mitte));
        Assert.Equal(w.Id, e.Erste.Id);
        Assert.Equal(s.Id, e.Zweite.Id);
    }

    [Fact]
    public void Klickseite_bestimmt_was_bleibt()
    {
        var (_, w, s) = Kreuz();
        // diesmal die kurzen Stücke links und unten behalten
        var e = Ecke.Verbinde(w, new(-100, 0), s, new(0, -100), 0, 0, out _)!;
        Assert.Equal(new Vec2(-200, 0), R(e.Erste.A));
        Assert.Equal(new Vec2(0, 0), R(e.Erste.B));
        Assert.Equal(new Vec2(0, -300), R(e.Zweite.B));
        Assert.Null(e.Verbindung);
    }

    [Fact]
    public void Radius_null_dehnt_bis_zur_Ecke()
    {
        var w = new Linie { A = new(200, 0), B = new(1000, 0) };
        var s = new Linie { A = new(0, 300), B = new(0, 800) };
        var e = Ecke.Verbinde(w, new(500, 0), s, new(0, 500), 0, 0, out _)!;
        Assert.Equal(new Vec2(0, 0), R(e.Erste.B));
        Assert.Equal(new Vec2(0, 0), R(e.Zweite.A));
    }

    [Fact]
    public void Fase_45_Grad()
    {
        var (_, w, s) = Kreuz();
        var e = Ecke.Verbinde(w, new(500, 0), s, new(0, 500), 0, 30, out _)!;
        var f = Assert.IsType<Linie>(e.Verbindung);
        Assert.Equal(new Vec2(30, 0), R(f.A));
        Assert.Equal(new Vec2(0, 30), R(f.B));
        Assert.Equal(30 * Math.Sqrt(2), f.Laenge, 6);
    }

    [Fact]
    public void Abrunden_schiefer_Winkel_Tangentenpunkte()
    {
        var w = new Linie { A = new(0, 0), B = new(1000, 0) };
        var d = new Linie { A = new(0, 0), B = Vec2.AusWinkel(Math.PI / 3, 1000) }; // 60°
        var e = Ecke.Verbinde(w, new(500, 0), d, Vec2.AusWinkel(Math.PI / 3, 500), 50, 0, out _)!;
        var b = Assert.IsType<Bogen>(e.Verbindung);
        var t = 50 / Math.Tan(Math.PI / 6);
        Assert.Equal(t, e.Erste.B.X, 6);
        Assert.Equal(t, Vec2.Abstand(Vec2.Null, e.Zweite.A), 6);
        // Bogen berührt beide Linien: Mittelpunkt hat Abstand r zu beiden
        Assert.Equal(50, b.Mitte.Y, 6);
    }

    [Fact]
    public void Parallele_und_zu_grosser_Radius_werden_abgelehnt()
    {
        var a = new Linie { A = new(0, 0), B = new(1000, 0) };
        var b = new Linie { A = new(0, 100), B = new(1000, 100) };
        Assert.Null(Ecke.Verbinde(a, new(500, 0), b, new(500, 100), 10, 0, out var g1));
        Assert.Contains("parallel", g1);

        var (_, w, s) = Kreuz();
        Assert.Null(Ecke.Verbinde(w, new(-100, 0), s, new(0, 500), 500, 0, out var g2));
        Assert.Contains("zu groß", g2);
    }

    [Fact]
    public void Werkzeug_mit_Radiuseingabe_ein_Rueckgaengig_Schritt()
    {
        var (ed, _, _) = Kreuz();
        ed.Starte(new EckWerkzeug(false));
        ed.Eingabe("80");
        ed.Klick(new(500, 0), 5);
        ed.Bewege(new(0, 500), 5);
        Assert.Equal(3, ed.Werkzeug!.Vorschau.Count());
        ed.Klick(new(0, 500), 5);
        Assert.Equal(3, ed.Zeichnung.Elemente.Count);
        Assert.Equal(80, ed.Zeichnung.Elemente.OfType<Bogen>().Single().Radius, 6);
        ed.Rueckgaengig();
        Assert.Equal(2, ed.Zeichnung.Elemente.Count);
        Assert.Equal(1000, ed.Zeichnung.Elemente.OfType<Linie>().First().B.X, 6);
    }
}
