using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

public static class Auswahl
{
    /// <summary>Element unter dem Mauszeiger (nächstes innerhalb der Toleranz), nur bearbeitbare Ebenen.</summary>
    public static Element? Treffer(Zeichnung z, Vec2 p, double toleranz)
    {
        Element? best = null;
        var bestD = toleranz;
        foreach (var e in z.Elemente.Where(z.Bearbeitbar))
        {
            if (!e.Rahmen(z).Erweitert(toleranz).Enthaelt(p)) continue;
            double d;
            if (e is Text t && Schnitt.InPolygon(p, t.Umriss(z))) d = 0;
            else if (e is Raum r && Schnitt.InPolygon(p, r.StempelUmriss(z))) d = 0;
            else if (e is Schraffur s && Schnitt.InPolygon(p, s.Umriss)) d = toleranz * 0.9; // Linien haben Vorrang
            else d = e.Kurven(z).Select(k => k.Abstand(p)).DefaultIfEmpty(double.MaxValue).Min();
            if (d <= bestD) { bestD = d; best = e; }
        }
        return best;
    }

    /// <summary>
    /// Rahmenauswahl. Fenster (von links nach rechts gezogen): nur ganz eingeschlossene Elemente.
    /// Kreuzen (von rechts nach links): alles, was den Rahmen berührt.
    /// </summary>
    public static List<Element> ImRahmen(Zeichnung z, Vec2 start, Vec2 ende)
    {
        var r = Rahmen.Aus(start, ende);
        var kreuzen = ende.X < start.X;
        var ecken = new[] { new Vec2(r.MinX, r.MinY), new Vec2(r.MaxX, r.MinY), new Vec2(r.MaxX, r.MaxY), new Vec2(r.MinX, r.MaxY) };
        var kanten = Enumerable.Range(0, 4).Select(i => new Strecke(ecken[i], ecken[(i + 1) % 4])).ToArray();

        return z.Elemente.Where(z.Bearbeitbar).Where(e =>
        {
            var er = e.Rahmen(z);
            if (r.Enthaelt(er)) return true;
            if (!kreuzen || !r.Schneidet(er)) return false;
            foreach (var k in e.Kurven(z))
            {
                if (k is Strecke s && (r.Enthaelt(s.A) || r.Enthaelt(s.B))) return true;
                if (k is Kreisbogen b && (r.Enthaelt(b.StartPunkt) || r.Enthaelt(b.EndPunkt))) return true;
                if (kanten.Any(kante => Schnitt.Von(k, kante).Any())) return true;
            }
            return e is Schraffur sch && Schnitt.InPolygon(r.Mitte, sch.Umriss);
        }).ToList();
    }
}
