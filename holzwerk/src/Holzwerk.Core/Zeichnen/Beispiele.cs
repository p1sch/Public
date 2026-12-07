using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Beispielzeichnungen zum Ausprobieren und für Tests.</summary>
public static class Beispiele
{
    /// <summary>Wandaufbau Holzrahmenbau im Horizontalschnitt, 1:10.</summary>
    public static Zeichnung Wandaufbau()
    {
        var z = Zeichnung.Detail("Detail Außenwand Holzrahmenbau");
        z.Massstab = 10;
        var el = z.Elemente;
        const double hoehe = 700; // dargestellter Wandabschnitt (Länge im Schnitt)
        // Schichten von innen (x = 0) nach außen
        (string name, double dicke, Muster muster, string ebene)[] schichten =
        [
            ("Gipskarton 12,5 mm", 12.5, Muster.Voll, "Konstruktion"),
            ("OSB 15 mm", 15, Muster.Diagonal, "Holz"),
            ("Ständer 60/160 mm, dazwischen Mineralwolle 160 mm", 160, Muster.Daemmung, "Dämmung"),
            ("Holzfaserdämmplatte 60 mm", 60, Muster.Kreuz, "Dämmung"),
            ("Putz 10 mm", 10, Muster.Voll, "Konstruktion"),
        ];
        var x = 0.0;
        var xs = new List<double> { 0 };
        foreach (var (name, d, muster, ebene) in schichten)
        {
            var rahmen = Polylinie.Rechteck(new Vec2(x, 0), new Vec2(x + d, hoehe));
            rahmen.Ebene = "Konstruktion";
            el.Add(rahmen);
            var sch = new Schraffur { Umriss = [.. rahmen.Punkte], Muster = muster, Abstand = muster == Muster.Kreuz ? 1.5 : 2 };
            if (muster == Muster.Voll) sch.Farbe = name.StartsWith("Gips") ? "#D8D8D8" : "#E8DCC8";
            if (muster == Muster.Daemmung) sch.WinkelGrad = 90; // Zickzack über die Dämmstärke
            el.Add(sch);
            x += d;
            xs.Add(x);
        }
        // Ständer im Schnitt (Hirnholz) in der Dämmebene, Achsabstand 625 → hier einer
        var xSt = xs[2];
        var staender = Polylinie.Rechteck(new Vec2(xSt, 250), new Vec2(xSt + 160, 310));
        staender.Ebene = "Holz";
        el.Add(new Schraffur { Umriss = [.. staender.Punkte], Muster = Muster.Voll, Farbe = "#FFFFFF" });
        el.Add(staender);
        el.Add(new Schraffur { Umriss = [.. staender.Punkte], Muster = Muster.Hirnholz, Ebene = "Holz" });

        // Bemaßungskette über die Schichten
        for (var i = 0; i + 1 < xs.Count; i++)
            el.Add(new Bemassung { P1 = new(xs[i], hoehe), P2 = new(xs[i + 1], hoehe), Lage = new(0, hoehe + 80), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(xs[0], hoehe), P2 = new(xs[^1], hoehe), Lage = new(0, hoehe + 160), Richtung = BemassungsRichtung.Horizontal });

        // Beschriftung mit Hinweislinien
        var y = 600.0;
        for (var i = 0; i < schichten.Length; i++)
        {
            var mx = (xs[i] + xs[i + 1]) / 2;
            var ty = y - i * 70;
            el.Add(new Linie { A = new(mx, ty), B = new(xs[^1] + 80, ty), Ebene = "Text" });
            el.Add(new Text { Position = new(xs[^1] + 95, ty - 12), Inhalt = schichten[i].name, Hoehe = 2.5 });
        }
        el.Add(new Text { Position = new(0, -90), Inhalt = "Horizontalschnitt Außenwand  M 1:10", Hoehe = 3.5 });
        el.Add(new Linie { A = new(-60, 0), B = new(-60, hoehe), Ebene = "Achsen" });
        return z;
    }

    /// <summary>Kleiner Grundriss im Maßstab 1:100 mit Baumaßen.</summary>
    public static Zeichnung Grundriss()
    {
        var z = Zeichnung.Eingabeplan("Grundriss Erdgeschoss");
        var el = z.Elemente;
        const double a = 9990, b = 7490, d = 365, di = 115;
        var aussen = Polylinie.Rechteck(new Vec2(0, 0), new Vec2(a, b));
        var innen = Polylinie.Rechteck(new Vec2(d, d), new Vec2(a - d, b - d));
        el.Add(new Schraffur { Umriss = [new(0, 0), new(a, 0), new(a, b), new(0, b), new(0, d), new(d, d), new(d, b - d), new(a - d, b - d), new(a - d, d), new(0, d)], Muster = Muster.Diagonal, Abstand = 1.2 });
        el.Add(aussen);
        el.Add(innen);
        // Innenwand
        var xw = 4500.0;
        el.Add(Polylinie.Rechteck(new Vec2(xw, d), new Vec2(xw + di, b - d)));
        el.Add(new Schraffur { Umriss = [new(xw, d), new(xw + di, d), new(xw + di, b - d), new(xw, b - d)], Muster = Muster.Diagonal, Abstand = 0.8 });
        // Außenmaße und Kette
        el.Add(new Bemassung { P1 = new(0, 0), P2 = new(a, 0), Lage = new(0, -1500), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(0, 0), P2 = new(d, 0), Lage = new(0, -900), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(d, 0), P2 = new(xw, 0), Lage = new(0, -900), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(xw, 0), P2 = new(xw + di, 0), Lage = new(0, -900), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(xw + di, 0), P2 = new(a - d, 0), Lage = new(0, -900), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(a - d, 0), P2 = new(a, 0), Lage = new(0, -900), Richtung = BemassungsRichtung.Horizontal });
        el.Add(new Bemassung { P1 = new(a, 0), P2 = new(a, b), Lage = new(a + 1200, 0), Richtung = BemassungsRichtung.Vertikal });
        el.Add(new Text { Position = new(xw / 2, b / 2), Inhalt = "Wohnen\n32,4 m²", Hoehe = 3.5, Ausrichtung = TextAusrichtung.Mitte });
        el.Add(new Text { Position = new((xw + a) / 2, b / 2), Inhalt = "Küche\n21,6 m²", Hoehe = 3.5, Ausrichtung = TextAusrichtung.Mitte });
        el.Add(new Kreis { Mitte = new(xw / 2, b / 2 - 1500), Radius = 400, Ebene = "Hilfslinien" });
        el.Add(new Bogen { Mitte = new(xw + di, 2000), Radius = 885, StartGrad = 0, EndGrad = 90, Ebene = "Konstruktion" });
        return z;
    }
}
