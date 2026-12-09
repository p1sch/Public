using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class SymbolTests
{
    private static Editor NeuerEditor() => new(new Projekt()) { FangAn = false };

    [Theory]
    [MemberData(nameof(AlleArten))]
    public void Jedes_Symbol_wird_gezeichnet_und_gespeichert(SymbolArt art)
    {
        var z = Zeichnung.Eingabeplan();
        var s = Symbol.Neu(art);
        s.Position = new(1000, 2000);
        s.WinkelGrad = 30;
        z.Elemente.Add(s);
        var prim = Darstellung.Von(z, s).ToList();
        Assert.NotEmpty(prim);
        Assert.All(prim, p => Assert.Same(s, p.Quelle));
        Assert.False(s.Rahmen(z).IstLeer);

        var p = new Projekt();
        p.Zeichnungen.Add(z);
        var x = (Symbol)ProjektDatei.AusJson(ProjektDatei.AlsJson(p)).Zeichnungen[0].Elemente.Single();
        Assert.Equal(art, x.Art);
        Assert.Equal(30, x.WinkelGrad, 9);
    }

    public static TheoryData<SymbolArt> AlleArten()
    {
        var d = new TheoryData<SymbolArt>();
        foreach (var a in Enum.GetValues<SymbolArt>()) d.Add(a);
        return d;
    }

    [Fact]
    public void Treppe_rechnet_Schrittmass()
    {
        var t = Symbol.Neu(SymbolArt.Treppe);
        t.Wert = 2800;
        var (n, s, a) = t.Treppenmasse();
        Assert.Equal(16, n);
        Assert.Equal(175, s, 6);
        Assert.Equal(280, a, 6);
        Assert.InRange(2 * s + a, 590, 650);
    }

    [Fact]
    public void Tuer_sitzt_in_der_Wand_und_oeffnet_sie()
    {
        var ed = NeuerEditor();
        var wand = new Wand { A = new(0, 0), B = new(5000, 0), Dicke = 240, Seite = WandSeite.Links };
        ed.Hinzufuegen(wand);
        var wz = new SymbolWerkzeug(SymbolArt.Tuer);
        ed.Starte(wz);
        ed.Eingabe("b1000");
        ed.Bewege(new(2000, 50), 1);
        ed.Klick(new(2000, 50), 1);

        var tuer = ed.Zeichnung.Elemente.OfType<Symbol>().Single();
        Assert.Equal(wand.Id, tuer.Wand);
        Assert.Equal(new Vec2(2000, 120), tuer.Position); // mittig in der Wanddicke
        Assert.Equal(240, tuer.Tiefe);
        Assert.Equal("Symbole", tuer.Ebene);

        // Wandflächen haben eine Lücke von 1500 bis 2500, Laibungen quer durch die Wand
        var f = WandForm.Von(ed.Zeichnung, wand);
        Assert.DoesNotContain(f.Kanten, k => Math.Abs(k.A.Y - k.B.Y) < 1e-9 && Math.Min(k.A.X, k.B.X) < 2000 && Math.Max(k.A.X, k.B.X) > 2000);
        Assert.Contains(f.Kanten, k => Math.Abs(k.A.X - 1500) < 1e-6 && Math.Abs(k.B.X - 1500) < 1e-6);
        Assert.Contains(f.Kanten, k => Math.Abs(k.A.X - 2500) < 1e-6 && Math.Abs(k.B.X - 2500) < 1e-6);
    }

    [Fact]
    public void Oeffnung_ausserhalb_der_Wand_wird_abgelehnt()
    {
        var ed = NeuerEditor();
        ed.Hinzufuegen(new Wand { A = new(0, 0), B = new(5000, 0) });
        ed.Starte(new SymbolWerkzeug(SymbolArt.Fenster));
        ed.Klick(new(2000, 3000), 1);
        Assert.Empty(ed.Zeichnung.Elemente.OfType<Symbol>());
        Assert.NotNull(ed.Meldung);
    }

    [Fact]
    public void Raum_endet_an_der_Tuer()
    {
        // Zwei Räume nebeneinander, Innenwand mit Tür: Klick links findet nur den linken Raum
        var ed = NeuerEditor();
        Vec2[] e = [new(0, 0), new(10000, 0), new(10000, 8000), new(0, 8000)];
        for (var i = 0; i < 4; i++) ed.Hinzufuegen(new Wand { A = e[i], B = e[(i + 1) % 4], Dicke = 300, Seite = WandSeite.Links });
        var innen = new Wand { A = new(4000, 300), B = new(4000, 7700), Dicke = 115 };
        ed.Hinzufuegen(innen);
        ed.Starte(new SymbolWerkzeug(SymbolArt.Tuer));
        ed.Klick(new(4000, 2000), 1);
        Assert.Single(ed.Zeichnung.Elemente.OfType<Symbol>());

        var links = Konturen.Bei(ed.Zeichnung, new(2000, 4000));
        Assert.NotNull(links);
        Assert.Equal((3942.5 - 300) * 7400, Math.Abs(Schnitt.Flaeche(links!)), 3);
    }

    [Fact]
    public void Tuer_gleitet_am_Griff_entlang_der_Wand()
    {
        var ed = NeuerEditor();
        var wand = new Wand { A = new(0, 0), B = new(5000, 0), Dicke = 240 };
        ed.Hinzufuegen(wand);
        ed.Starte(new SymbolWerkzeug(SymbolArt.Fenster));
        ed.Klick(new(2000, 0), 1);
        ed.Abbrechen();
        var fenster = ed.Zeichnung.Elemente.OfType<Symbol>().Single();
        var verschoben = (Symbol)Griffe.Gezogen(ed.Zeichnung, fenster, 0, new(3000, 900))!;
        Assert.Equal(new Vec2(3000, 0), verschoben.Position); // bleibt auf der Wandachse
        var amEnde = (Symbol)Griffe.Gezogen(ed.Zeichnung, fenster, 0, new(4900, 0))!;
        Assert.Equal(5000 - 505, amEnde.Position.X, 6); // nicht über das Wandende hinaus
    }

    [Fact]
    public void Kopie_ausserhalb_oeffnet_die_Wand_nicht()
    {
        var z = Zeichnung.Eingabeplan();
        var wand = new Wand { A = new(0, 0), B = new(5000, 0), Dicke = 240 };
        z.Elemente.Add(wand);
        var t = SymbolWerkzeug.InWand(Symbol.Neu(SymbolArt.Tuer), wand, new(2000, 0));
        z.Elemente.Add(t.Abgebildet(Abbildung.Verschiebung(new(0, 3000))));
        Assert.Equal(4, WandForm.Von(z, wand).Kanten.Count);
    }

    [Fact]
    public void Verbindungsmittel_mit_Punkt_und_Richtung()
    {
        var ed = NeuerEditor();
        ed.Starte(new SymbolWerkzeug(SymbolArt.Schraube));
        ed.Eingabe("d10");
        ed.Eingabe("l300");
        ed.Klick(new(0, 0), 1);
        ed.Klick(new(0, 500), 1); // Richtung nach oben
        ed.Klick(new(1000, 0), 1);
        ed.Eingabe("45");     // Winkel getippt
        var s = ed.Zeichnung.Elemente.OfType<Symbol>().ToList();
        Assert.Equal(2, s.Count);
        Assert.Equal(90, s[0].WinkelGrad, 6);
        Assert.Equal(45, s[1].WinkelGrad, 6);
        Assert.All(s, x => Assert.Equal(300, x.Laenge));
        Assert.All(s, x => Assert.Equal("Verbindungsmittel", x.Ebene));
        // Spitze der ersten Schraube liegt 300 mm über dem Einfügepunkt
        var r = s[0].Rahmen(ed.Zeichnung);
        Assert.True(r.MaxY >= 299 && r.MaxY < 320);
    }

    [Fact]
    public void Spiegeln_wechselt_Aufschlag()
    {
        var t = Symbol.Neu(SymbolArt.Tuer);
        var m = (Symbol)t.Abgebildet(Abbildung.Spiegelung(new(0, 0), new(1, 0)));
        Assert.True(m.Gespiegelt);
        Assert.Equal(t.Id, m.Id);
    }
}
