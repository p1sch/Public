using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

public enum FangArt { Keiner, Endpunkt, Mitte, Zentrum, Quadrant, Schnittpunkt, Lot, AufLinie, Raster }

[Flags]
public enum FangModi
{
    Keine = 0,
    Endpunkt = 1, Mitte = 2, Zentrum = 4, Quadrant = 8, Schnittpunkt = 16, Lot = 32, AufLinie = 64,
    Standard = Endpunkt | Mitte | Zentrum | Schnittpunkt | Lot | AufLinie,
}

public readonly record struct FangErgebnis(Vec2 Punkt, FangArt Art);

/// <summary>Sucht den passenden Fangpunkt in der Nähe des Mauszeigers.</summary>
public static class Fang
{
    public static FangErgebnis Suche(Zeichnung z, Vec2 maus, double toleranz, FangModi modi,
        Vec2? bezugspunkt = null, RasterEinstellung? raster = null, IEnumerable<Element>? zusatz = null)
    {
        var nahe = z.Elemente.Where(z.Sichtbar).Concat(zusatz ?? [])
            .Where(e => e.Rahmen(z).Erweitert(toleranz).Enthaelt(maus))
            .ToList();

        FangErgebnis? best = null;
        var bestD = double.MaxValue;
        void Pruefe(Vec2 p, FangArt art)
        {
            var d = Vec2.Abstand(p, maus);
            if (d <= toleranz && d < bestD) { best = new(p, art); bestD = d; }
        }

        // 1. Punktfang: Endpunkt, Mitte, Zentrum, Quadrant
        foreach (var e in nahe)
        foreach (var (p, art) in e.Fangpunkte())
        {
            var an = art switch
            {
                FangArt.Endpunkt => modi.HasFlag(FangModi.Endpunkt),
                FangArt.Mitte => modi.HasFlag(FangModi.Mitte),
                FangArt.Zentrum => modi.HasFlag(FangModi.Zentrum),
                FangArt.Quadrant => modi.HasFlag(FangModi.Quadrant),
                _ => false,
            };
            if (an) Pruefe(p, art);
        }

        // 2. Schnittpunkte
        if (modi.HasFlag(FangModi.Schnittpunkt))
        {
            var kurven = nahe.SelectMany(e => e.Kurven(z).Select(k => (e, k)))
                             .Where(x => x.k.Rahmen.Erweitert(toleranz).Enthaelt(maus)).ToList();
            for (var i = 0; i < kurven.Count; i++)
            for (var j = i + 1; j < kurven.Count; j++)
            foreach (var p in Schnitt.Von(kurven[i].k, kurven[j].k))
                Pruefe(p, FangArt.Schnittpunkt);
        }
        if (best is not null) return best.Value;

        // 3. Lot vom Bezugspunkt auf eine Linie
        if (modi.HasFlag(FangModi.Lot) && bezugspunkt is Vec2 bp)
        {
            foreach (var s in nahe.SelectMany(e => e.Kurven(z)).OfType<Strecke>())
            {
                var f = s.Lotfuss(bp);
                if (Vec2.Abstand(s.NaechsterPunkt(f), f) < 1e-6) Pruefe(f, FangArt.Lot);
            }
            if (best is not null) return best.Value;
        }

        // 4. Auf der Linie
        if (modi.HasFlag(FangModi.AufLinie))
        {
            var kurven = nahe.SelectMany(e => e.Kurven(z)).ToList();
            // Mit Rasterfang zuerst dort, wo eine Rasterlinie die Linie kreuzt: ergibt runde Maße
            if (raster is { Fangen: true })
            {
                foreach (var p in kurven.OfType<Strecke>().SelectMany(s => raster.SchnittMit(s, maus))) Pruefe(p, FangArt.AufLinie);
                if (best is not null) return best.Value;
            }
            foreach (var k in kurven) Pruefe(k.NaechsterPunkt(maus), FangArt.AufLinie);
            if (best is not null) return best.Value;
        }

        // 5. Raster
        if (raster is { Fangen: true })
        {
            var p = raster.Einrasten(maus);
            if (!raster.NurInDerNaehe || Vec2.Abstand(p, maus) <= toleranz) return new(p, FangArt.Raster);
        }
        return new(maus, FangArt.Keiner);
    }

    /// <summary>Richtung auf Vielfache von schrittGrad (z. B. 90° für Ortho, 15° Winkelfang) einrasten; abGrad dreht das Ganze.</summary>
    public static Vec2 Winkelfang(Vec2 von, Vec2 nach, double schrittGrad, double abGrad = 0)
    {
        var d = nach - von;
        if (d.Laenge < 1e-9) return nach;
        var s = schrittGrad * Math.PI / 180;
        var ab = abGrad * Math.PI / 180;
        var w = Math.Round((d.Winkel - ab) / s) * s + ab;
        // Länge = Projektion auf die eingerastete Richtung
        var r = Vec2.AusWinkel(w);
        return von + r * Vec2.Skalar(d, r);
    }

    public static string Name(FangArt a) => a switch
    {
        FangArt.Endpunkt => "Endpunkt",
        FangArt.Mitte => "Mitte",
        FangArt.Zentrum => "Zentrum",
        FangArt.Quadrant => "Quadrant",
        FangArt.Schnittpunkt => "Schnittpunkt",
        FangArt.Lot => "Lot",
        FangArt.AufLinie => "Auf Linie",
        FangArt.Raster => "Raster",
        _ => "",
    };
}
