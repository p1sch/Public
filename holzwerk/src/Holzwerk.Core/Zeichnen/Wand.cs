using System.Runtime.CompilerServices;
using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Auf welcher Seite der gezeichneten Linie (Blick von A nach B) die Wand liegt.</summary>
public enum WandSeite { Links, Mitte, Rechts }

/// <summary>
/// Wand im Grundriss: gezeichnet wird die Bezugslinie A→B, die Wand hat eine Dicke und liegt links, mittig
/// oder rechts davon. Ecken (zwei Wände mit gemeinsamem Endpunkt) und T-Stöße (Wandende auf einer anderen
/// Wand) werden in der Darstellung sauber verschnitten.
/// </summary>
public sealed class Wand : Element
{
    public Vec2 A { get; set; }
    public Vec2 B { get; set; }
    public double Dicke { get; set; } = 240;
    public WandSeite Seite { get; set; } = WandSeite.Mitte;

    /// <summary>Füllung im Schnitt (null = leer).</summary>
    public Muster? Muster { get; set; }

    public Wand() { Ebene = "Wände"; }

    [JsonIgnore] public double Laenge => Vec2.Abstand(A, B);

    /// <summary>Einheitsrichtung A→B.</summary>
    public Vec2 Richtung() => Laenge < 1e-9 ? new Vec2(1, 0) : (B - A).Normiert();

    /// <summary>Abstände der beiden Wandflächen von der Bezugslinie, links positiv.</summary>
    public (double links, double rechts) Versatz() => Seite switch
    {
        WandSeite.Links => (Dicke, 0),
        WandSeite.Rechts => (0, -Dicke),
        _ => (Dicke / 2, -Dicke / 2),
    };

    /// <summary>Wandachse (Mitte der Dicke) – für Anschlüsse.</summary>
    public (Vec2 a, Vec2 b) Achse()
    {
        var (l, r) = Versatz();
        var o = Richtung().Senkrecht() * ((l + r) / 2);
        return (A + o, B + o);
    }

    public override IEnumerable<Kurve> Kurven(Zeichnung z) => WandForm.Von(z, this).Kanten;

    public override IEnumerable<(Vec2, FangArt)> Fangpunkte()
    {
        var n = Richtung().Senkrecht();
        var (l, r) = Versatz();
        return
        [
            (A, FangArt.Endpunkt), (B, FangArt.Endpunkt), (Vec2.Mitte(A, B), FangArt.Mitte),
            (A + n * l, FangArt.Endpunkt), (B + n * l, FangArt.Endpunkt),
            (A + n * r, FangArt.Endpunkt), (B + n * r, FangArt.Endpunkt),
        ];
    }

    public override Element Abgebildet(Abbildung m)
    {
        // Spiegeln dreht den Umlaufsinn: was links lag, liegt dann rechts
        var seite = m.Spiegelt ? Seite switch { WandSeite.Links => WandSeite.Rechts, WandSeite.Rechts => WandSeite.Links, _ => Seite } : Seite;
        return Basis(new Wand
        {
            A = m.Auf(A), B = m.Auf(B), Dicke = Dicke * Math.Sqrt(Math.Abs(m.Determinante)), Seite = seite, Muster = Muster,
        });
    }
}

/// <summary>Berechnete Form einer Wand mit verschnittenen Anschlüssen.</summary>
/// <param name="Verschluss">Unsichtbare Strecken quer über Tür- und Fensteröffnungen (in den Wandflächen),
/// damit Räume an der Öffnung enden statt in den Nachbarraum zu laufen.</param>
public sealed record WandForm(List<Vec2> Umriss, List<Strecke> Kanten, List<Strecke>? Verschluss = null)
{
    private const double Tol = 0.5; // mm: so nah müssen Endpunkte beieinander liegen, um als verbunden zu gelten

    private static readonly ConditionalWeakTable<Zeichnung, Zwischenspeicher> Speicher = new();

    private sealed class Zwischenspeicher
    {
        public string Schluessel = "";
        public Dictionary<Guid, WandForm> Formen = [];
    }

    /// <summary>Form einer Wand im Zusammenhang aller sichtbaren Wände der Zeichnung.</summary>
    public static WandForm Von(Zeichnung z, Wand w)
    {
        var waende = z.Elemente.OfType<Wand>().Where(z.Sichtbar).ToList();
        if (!waende.Contains(w)) return Berechne(w, [w]); // Vorschau oder ausgeblendet: allein betrachten
        var oeffnungen = z.Elemente.OfType<Symbol>().Where(s => s.IstOeffnung && s.Wand is not null && z.Sichtbar(s)).ToList();
        var schluessel = string.Join("|", waende.Select(x => $"{x.Id}:{x.A}:{x.B}:{x.Dicke}:{x.Seite}"))
            + "#" + string.Join("|", oeffnungen.Select(s => $"{s.Wand}:{s.Position}:{s.Breite}"));
        var sp = Speicher.GetOrCreateValue(z);
        lock (sp)
        {
            if (sp.Schluessel != schluessel)
            {
                sp.Formen = waende.ToDictionary(x => x.Id, x => Berechne(x, waende, oeffnungen));
                sp.Schluessel = schluessel;
            }
            return sp.Formen.TryGetValue(w.Id, out var f) ? f : Berechne(w, waende, oeffnungen);
        }
    }

    /// <summary>Linie durch p mit Richtung d.</summary>
    private readonly record struct Gerade(Vec2 P, Vec2 D)
    {
        public Vec2? Schnitt(Gerade o)
        {
            var n = Vec2.Kreuz(D, o.D);
            if (Math.Abs(n) < 1e-12) return null;
            return P + D * (Vec2.Kreuz(o.P - P, o.D) / n);
        }
    }

    private static (Gerade links, Gerade rechts) Flaechen(Wand w)
    {
        var d = w.Richtung();
        var n = d.Senkrecht();
        var (l, r) = w.Versatz();
        return (new Gerade(w.A + n * l, d), new Gerade(w.A + n * r, d));
    }

    public static WandForm Berechne(Wand w, IReadOnlyList<Wand> alle, IReadOnlyList<Symbol>? oeffnungen = null)
    {
        var d = w.Richtung();
        var n = d.Senkrecht();
        var (l, r) = w.Versatz();
        var (fl, fr) = Flaechen(w);

        // Enden: Standard rechtwinklig; bei Ecke oder T-Stoß an die Nachbarwand angepasst
        var (sl, sr, kappeA) = Ende(w, w.A, -d, fl, fr, alle) ?? (w.A + n * l, w.A + n * r, true);
        var (el, er, kappeB) = Ende(w, w.B, d, fl, fr, alle) ?? (w.B + n * l, w.B + n * r, true);

        // Türen und Fenster dieser Wand: Bereich entlang der Wand (ab A gemessen)
        var oeff = new List<(double von, double bis)>();
        foreach (var s in oeffnungen ?? [])
        {
            if (s.Wand != w.Id) continue;
            // Nur wenn das Symbol wirklich in der Wand sitzt (eine Kopie woanders öffnet die Wand nicht)
            var quer = Vec2.Skalar(s.Position - w.A, n);
            if (quer > Math.Max(l, r) + Tol || quer < Math.Min(l, r) - Tol) continue;
            var t = Vec2.Skalar(s.Position - w.A, d);
            var (von, bis) = (Math.Max(t - s.Breite / 2, 0), Math.Min(t + s.Breite / 2, w.Laenge));
            if (bis - von > 1e-6) oeff.Add((von, bis));
        }

        var kanten = new List<Strecke>();
        kanten.AddRange(Luecken(w, new Strecke(sl, el), alle, oeff));
        kanten.AddRange(Luecken(w, new Strecke(sr, er), alle, oeff));
        if (kappeA) kanten.Add(new Strecke(sl, sr));
        if (kappeB) kanten.Add(new Strecke(el, er));
        var verschluss = new List<Strecke>();
        foreach (var (von, bis) in oeff)
        {
            // Laibungen quer durch die Wand, Verschluss in beiden Wandflächen
            foreach (var x in new[] { von, bis }) kanten.Add(new Strecke(w.A + d * x + n * l, w.A + d * x + n * r));
            verschluss.Add(new Strecke(w.A + d * von + n * l, w.A + d * bis + n * l));
            verschluss.Add(new Strecke(w.A + d * von + n * r, w.A + d * bis + n * r));
        }
        return new WandForm([sl, el, er, sr], kanten, verschluss);
    }

    /// <summary>
    /// Anschluss am Wandende p (aussen = Richtung aus der Wand hinaus). Liefert die Endpunkte der linken und
    /// rechten Fläche und ob dort eine Abschlusslinie gezeichnet wird; null = freies Ende.
    /// </summary>
    private static (Vec2 l, Vec2 r, bool kappe)? Ende(Wand w, Vec2 p, Vec2 aussen, Gerade fl, Gerade fr, IReadOnlyList<Wand> alle)
    {
        // Ecke: genau eine andere Wand endet am selben Punkt
        var ecke = alle.Where(o => o.Id != w.Id && (Vec2.Abstand(o.A, p) < Tol || Vec2.Abstand(o.B, p) < Tol)).ToList();
        if (ecke.Count == 1)
        {
            var o = ecke[0];
            var odir = Vec2.Abstand(o.A, p) < Tol ? o.Richtung() : -o.Richtung(); // von der Ecke in die andere Wand
            if (Math.Abs(Vec2.Kreuz(odir, aussen)) > 1e-6) // nicht gerade weiter
            {
                var (ol, or) = Flaechen(o);
                // Innen ist die Fläche, die zur jeweils anderen Wand zeigt
                var n = w.Richtung().Senkrecht();
                var on = o.Richtung().Senkrecht();
                var wInnenLinks = Vec2.Skalar(n, odir) > 0;
                var oInnenLinks = Vec2.Skalar(on, -aussen) > 0;
                var innenW = wInnenLinks ? fl : fr;
                var aussenW = wInnenLinks ? fr : fl;
                var innenO = oInnenLinks ? ol : or;
                var aussenO = oInnenLinks ? or : ol;
                if (innenW.Schnitt(innenO) is Vec2 pi && aussenW.Schnitt(aussenO) is Vec2 pa)
                {
                    var (pl, pr) = wInnenLinks ? (pi, pa) : (pa, pi);
                    return (pl, pr, false);
                }
            }
        }
        if (ecke.Count > 0) return null;

        // T-Stoß: das Ende liegt auf einer anderen Wand (zwischen deren Flächen, nicht an deren Enden)
        foreach (var o in alle)
        {
            if (o.Id == w.Id) continue;
            var (ol, or) = Flaechen(o);
            var od = o.Richtung();
            var t = Vec2.Skalar(p - o.A, od);
            if (t < -Tol || t > o.Laenge + Tol) continue;
            var on = od.Senkrecht();
            var s = Vec2.Skalar(p - o.A, on);
            var (vl, vr) = o.Versatz();
            if (s > vl + Tol || s < vr - Tol) continue;
            if (Math.Abs(Vec2.Kreuz(od, aussen)) < 1e-6) continue; // parallel: kein Stoß
            // Die Fläche der anderen Wand, die dieser Wand zugewandt ist
            var zugewandt = Vec2.Skalar(on, -aussen) > 0 ? ol : or;
            if (fl.Schnitt(zugewandt) is Vec2 a && fr.Schnitt(zugewandt) is Vec2 b) return (a, b, false);
        }
        return null;
    }

    /// <summary>Teilt eine Wandfläche dort auf, wo eine andere Wand stumpf anstößt (T-Stoß): dort keine Linie.</summary>
    private static IEnumerable<Strecke> Luecken(Wand w, Strecke flaeche, IReadOnlyList<Wand> alle, IEnumerable<(double von, double bis)> oeffnungen)
    {
        var d = flaeche.B - flaeche.A;
        var len = d.Laenge;
        if (len < 1e-9) yield break;
        d *= 1 / len;
        var versatz = Vec2.Skalar(w.A - flaeche.A, d); // Öffnungen sind ab A gemessen, die Fläche beginnt evtl. woanders
        var luecken = oeffnungen.Select(o => (von: o.von + versatz, bis: o.bis + versatz)).ToList();
        foreach (var o in alle)
        {
            if (o.Id == w.Id) continue;
            foreach (var p in new[] { o.A, o.B })
            {
                // Endet o auf w (nicht an w's Enden)? Dann trifft o diese Fläche vielleicht
                var t = Vec2.Skalar(p - w.A, w.Richtung());
                if (t < Tol || t > w.Laenge - Tol) continue;
                var s = Vec2.Skalar(p - w.A, w.Richtung().Senkrecht());
                var (vl, vr) = w.Versatz();
                if (s > vl + Tol || s < vr - Tol) continue;
                var (ol, or) = Flaechen(o);
                var g = new Gerade(flaeche.A, d);
                if (g.Schnitt(ol) is not Vec2 a || g.Schnitt(or) is not Vec2 b) continue;
                // nur die Fläche, auf deren Seite o liegt
                var anderesEnde = Vec2.Abstand(o.A, p) < Tol ? o.B : o.A;
                var seiteO = Vec2.Skalar(anderesEnde - flaeche.A, d.Senkrecht());
                var seiteW = Vec2.Skalar(Vec2.Mitte(w.Achse().a, w.Achse().b) - flaeche.A, d.Senkrecht());
                if (Math.Sign(seiteO) == Math.Sign(seiteW)) continue;
                var ta = Vec2.Skalar(a - flaeche.A, d);
                var tb = Vec2.Skalar(b - flaeche.A, d);
                luecken.Add((Math.Min(ta, tb), Math.Max(ta, tb)));
            }
        }
        var pos = 0.0;
        foreach (var (von, bis) in luecken.OrderBy(x => x.von))
        {
            if (von > pos + 1e-6) yield return new Strecke(flaeche.A + d * pos, flaeche.A + d * Math.Min(von, len));
            pos = Math.Max(pos, bis);
        }
        if (pos < len - 1e-6) yield return new Strecke(flaeche.A + d * pos, flaeche.B);
    }
}
