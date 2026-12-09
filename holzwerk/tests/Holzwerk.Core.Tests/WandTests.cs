using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class WandTests
{
    private static Vec2 R(Vec2 v) => new(Math.Round(v.X, 6), Math.Round(v.Y, 6));

    private static bool HatKante(WandForm f, Vec2 a, Vec2 b) =>
        f.Kanten.Any(k => (Vec2.Abstand(R(k.A), a) < 1e-6 && Vec2.Abstand(R(k.B), b) < 1e-6) ||
                          (Vec2.Abstand(R(k.A), b) < 1e-6 && Vec2.Abstand(R(k.B), a) < 1e-6));

    /// <summary>Rechteckiges Haus 10 × 8 m, Außenwände 300 mm, Linie = Außenkante, Wand innen (links bei Umlauf gegen den Uhrzeigersinn).</summary>
    private static Zeichnung Haus(bool mitInnenwand = false)
    {
        var z = Zeichnung.Eingabeplan();
        Vec2[] e = [new(0, 0), new(10000, 0), new(10000, 8000), new(0, 8000)];
        for (var i = 0; i < 4; i++)
            z.Elemente.Add(new Wand { A = e[i], B = e[(i + 1) % 4], Dicke = 300, Seite = WandSeite.Links });
        if (mitInnenwand)
            z.Elemente.Add(new Wand { A = new(4000, 300), B = new(4000, 7700), Dicke = 115, Seite = WandSeite.Mitte });
        return z;
    }

    [Fact]
    public void Freie_Wand_ist_Rechteck_mit_Abschluessen()
    {
        var z = Zeichnung.Eingabeplan();
        var w = new Wand { A = new(0, 0), B = new(3000, 0), Dicke = 240 };
        z.Elemente.Add(w);
        var f = WandForm.Von(z, w);
        Assert.Equal(4, f.Kanten.Count);
        Assert.True(HatKante(f, new(0, 120), new(3000, 120)));
        Assert.True(HatKante(f, new(0, -120), new(3000, -120)));
        Assert.True(HatKante(f, new(0, 120), new(0, -120)));
    }

    [Fact]
    public void Seite_links_und_rechts()
    {
        var l = new Wand { A = new(0, 0), B = new(1000, 0), Dicke = 200, Seite = WandSeite.Links };
        var r = new Wand { A = new(0, 0), B = new(1000, 0), Dicke = 200, Seite = WandSeite.Rechts };
        Assert.Equal((200.0, 0.0), l.Versatz());
        Assert.Equal((0.0, -200.0), r.Versatz());
    }

    [Fact]
    public void Ecken_werden_verschnitten()
    {
        var z = Haus();
        var unten = z.Elemente.OfType<Wand>().First();
        var f = WandForm.Von(z, unten);
        // Außenkante bis in die Ecke, Innenkante von Innenecke zu Innenecke, keine Abschlusslinien
        Assert.True(HatKante(f, new(0, 0), new(10000, 0)));
        Assert.True(HatKante(f, new(300, 300), new(9700, 300)));
        Assert.Equal(2, f.Kanten.Count);
    }

    [Fact]
    public void T_Stoss_ohne_Linie_in_der_Wand()
    {
        var z = Haus(mitInnenwand: true);
        var innen = z.Elemente.OfType<Wand>().Last();
        var fi = WandForm.Von(z, innen);
        // Innenwand endet an den Innenflächen der Außenwände, ohne Abschluss
        Assert.True(HatKante(fi, new(4057.5, 300), new(4057.5, 7700)));
        Assert.Equal(2, fi.Kanten.Count);
        // Unten: Innenfläche der Außenwand hat dort eine Lücke
        var unten = WandForm.Von(z, z.Elemente.OfType<Wand>().First());
        Assert.True(HatKante(unten, new(300, 300), new(3942.5, 300)));
        Assert.True(HatKante(unten, new(4057.5, 300), new(9700, 300)));
        Assert.True(HatKante(unten, new(0, 0), new(10000, 0))); // Außenseite durchgehend
    }

    [Fact]
    public void Raum_in_Waenden_per_Klick()
    {
        var z = Haus(mitInnenwand: true);
        var links = Konturen.Bei(z, new(2000, 4000));
        Assert.NotNull(links);
        Assert.Equal((3942.5 - 300) * 7400, Math.Abs(Schnitt.Flaeche(links!)), 3);
        Assert.Equal(4, links!.Count); // Zwischenpunkte entfernt

        var rechts = Konturen.Bei(z, new(7000, 4000));
        Assert.Equal((9700 - 4057.5) * 7400, Math.Abs(Schnitt.Flaeche(rechts!)), 3);

        Assert.Null(Konturen.Bei(z, new(-1000, 4000))); // außen: nichts
    }

    [Fact]
    public void Raum_in_Wand_ist_nicht_der_Raum()
    {
        var z = Haus();
        // Klick in die Ringwand selbst: kein Raum (die Fläche hätte ein Loch), schon gar nicht das ganze Haus
        Assert.Null(Konturen.Bei(z, new(5000, 150)));
        // Raum mit freistehender Stütze darin wird ebenfalls nicht falsch berechnet
        z.Elemente.Add(Polylinie.Rechteck(new(5000, 4000), new(5200, 4200)));
        var mitStuetze = Konturen.Bei(z, new(2000, 2000));
        Assert.True(mitStuetze is null || Math.Abs(Schnitt.Flaeche(mitStuetze)) < 9400 * 7400);
    }

    [Fact]
    public void Werkzeug_zeichnet_Zug_mit_Einstellungen()
    {
        var ed = new Editor(new Projekt()) { FangAn = false };
        ed.Starte(new WandWerkzeug());
        ed.Eingabe("d175");
        ed.Eingabe("l");
        ed.Eingabe("s");
        ed.Eingabe("#0;0");
        ed.Bewege(new(100, 0), 1);
        ed.Eingabe("5000");
        ed.Eingabe("0;3000");
        var w = ed.Zeichnung.Elemente.OfType<Wand>().ToList();
        Assert.Equal(2, w.Count);
        Assert.All(w, x => Assert.Equal(175, x.Dicke));
        Assert.All(w, x => Assert.Equal(WandSeite.Links, x.Seite));
        Assert.All(w, x => Assert.Equal(Muster.Diagonal, x.Muster));
        Assert.Equal("Wände", w[0].Ebene);
        Assert.Equal(new Vec2(5000, 0), w[1].A);
        // gefüllt: Darstellung enthält mehr als die Kanten
        Assert.True(Darstellung.Von(ed.Zeichnung, w[0]).Count() > WandForm.Von(ed.Zeichnung, w[0]).Kanten.Count);
    }

    [Fact]
    public void Spiegeln_tauscht_Seite_und_Speichern_geht()
    {
        var w = new Wand { A = new(0, 0), B = new(1000, 0), Dicke = 300, Seite = WandSeite.Links };
        var s = (Wand)w.Abgebildet(Abbildung.Spiegelung(new(0, 0), new(0, 1)));
        Assert.Equal(WandSeite.Rechts, s.Seite);

        var p = new Projekt();
        p.Zeichnungen.Add(Zeichnung.Eingabeplan());
        p.Zeichnungen[0].Elemente.Add(w);
        var x = (Wand)ProjektDatei.AusJson(ProjektDatei.AlsJson(p)).Zeichnungen[0].Elemente.Single();
        Assert.Equal(300, x.Dicke);
        Assert.Equal(WandSeite.Links, x.Seite);
    }

    [Fact]
    public void Wandende_per_Griff_verlaengern()
    {
        var ed = new Editor(new Projekt()) { FangAn = false };
        var w = new Wand { A = new(0, 0), B = new(3000, 0) };
        ed.Hinzufuegen(w);
        ed.Auswahl.Add(w.Id);
        Assert.True(ed.GriffAnfassen(new(3000, 0), 1));
        ed.Eingabe("500;0");
        Assert.Equal(3500, ed.Zeichnung.Elemente.OfType<Wand>().Single().Laenge, 6);
    }
}
