using Holzwerk.Core.Geometrie;

namespace Holzwerk.Core.Zeichnen;

/// <summary>Strichstil: Farbe #RRGGBB, Breite in mm Papier.</summary>
public sealed record Stil(string Farbe, double Breite, Linientyp Typ);

/// <summary>
/// Zeichenprimitive, aus denen Bildschirm, PDF und DXF gleichermaßen gezeichnet werden.
/// Koordinaten im Naturmaß (mm).
/// </summary>
public abstract record Primitiv(Stil Stil, Element? Quelle);

public sealed record StrichP(Vec2 A, Vec2 B, Stil Stil, Element? Quelle) : Primitiv(Stil, Quelle);

public sealed record BogenP(Vec2 M, double R, double Start, double Ende, Stil Stil, Element? Quelle) : Primitiv(Stil, Quelle)
{
    public bool IstVollkreis => Ende - Start >= 2 * Math.PI - 1e-9;
}

/// <summary>Text, Höhe = Versalhöhe im Naturmaß. Position = linker/mittiger/rechter Grundlinienpunkt.</summary>
public sealed record TextP(Vec2 Position, string Inhalt, double Hoehe, double WinkelRad, TextAusrichtung Ausrichtung, Stil Stil, Element? Quelle)
    : Primitiv(Stil, Quelle);

public sealed record FlaecheP(IReadOnlyList<Vec2> Punkte, Stil Stil, Element? Quelle) : Primitiv(Stil, Quelle);

public static class Darstellung
{
    public static Stil StilVon(Zeichnung z, Element e)
    {
        var eb = z.EbeneVon(e);
        return new Stil(e.Farbe ?? eb.Farbe, e.Strichstaerke ?? eb.Strichstaerke, e.Linientyp ?? eb.Linientyp);
    }

    public static IEnumerable<Primitiv> Alle(Zeichnung z) =>
        z.Elemente.Where(z.Sichtbar).SelectMany(e => Von(z, e));

    public static IEnumerable<Primitiv> Von(Zeichnung z, Element e)
    {
        var st = StilVon(z, e);
        switch (e)
        {
            case Linie l:
                yield return new StrichP(l.A, l.B, st, e);
                break;
            case Polylinie p:
                foreach (var s in p.Strecken()) yield return new StrichP(s.A, s.B, st, e);
                break;
            case Kreis k:
                yield return new BogenP(k.Mitte, k.Radius, 0, 2 * Math.PI, st, e);
                break;
            case Bogen b:
                var kb = b.AlsKurve();
                yield return new BogenP(kb.M, kb.R, kb.Start, kb.Ende, st, e);
                break;
            case Text t:
                var h = t.Hoehe * z.Massstab;
                var w = t.WinkelGrad * Math.PI / 180;
                var zeilen = t.Inhalt.Split('\n');
                for (var i = 0; i < zeilen.Length; i++)
                {
                    var pos = t.Position + new Vec2(0, -i * h * Schrift.Zeilenabstand).Gedreht(w);
                    yield return new TextP(pos, zeilen[i], h, w, t.Ausrichtung, st with { Typ = Linientyp.Durchgezogen }, e);
                }
                break;
            case Bemassung m:
                foreach (var p in BemassungZeichnen(z, m, st)) yield return p;
                break;
            case Schraffur s:
                foreach (var p in SchraffurMuster.Erzeuge(z, s, st)) yield return p;
                break;
            case Wand wd:
            {
                var form = WandForm.Von(z, wd);
                if (wd.Muster is Muster mu && form.Umriss.Count >= 3 && Math.Abs(Schnitt.Flaeche(form.Umriss)) > 1e-6)
                {
                    var fuell = new Schraffur { Umriss = form.Umriss, Muster = mu, Ebene = wd.Ebene };
                    foreach (var p in SchraffurMuster.Erzeuge(z, fuell, st with { Breite = 0.13 })) yield return p with { Quelle = e };
                }
                foreach (var k in form.Kanten) yield return new StrichP(k.A, k.B, st, e);
                break;
            }
            case Symbol sy:
                foreach (var teil in sy.Teile(z))
                foreach (var p in Von(z, teil))
                    yield return p with { Quelle = e };
                break;
            case Aufbau au:
                foreach (var teil in au.Teile(z).Where(z.Sichtbar))
                foreach (var p in Von(z, teil))
                    yield return p with { Quelle = e };
                break;
            case Raum r:
            {
                foreach (var s in r.Rand()) yield return new StrichP(s.A, s.B, st, e);
                var hr = r.Texthoehe * z.Massstab;
                var i = 0;
                foreach (var zeile in r.Stempel())
                {
                    // Name etwas größer, wie auf einem Raumstempel üblich
                    var pos = r.StempelPosition + new Vec2(0, -i * hr * Schrift.Zeilenabstand);
                    yield return new TextP(pos, zeile, i == 0 ? hr * 1.2 : hr, 0, TextAusrichtung.Mitte, st with { Typ = Linientyp.Durchgezogen, Breite = 0.25 }, e);
                    i++;
                }
                break;
            }
        }
    }

    private static IEnumerable<Primitiv> BemassungZeichnen(Zeichnung z, Bemassung m, Stil st)
    {
        var stil = z.Bemassung;
        var f = z.Massstab;
        var dur = st with { Typ = Linientyp.Durchgezogen };
        var (a, b) = m.Masslinie();
        var d = m.MassRichtung();
        var n = d.Senkrecht();

        // Maßhilfslinien: vom Bauteil (mit kleiner Lücke) bis etwas über die Maßlinie hinaus
        foreach (var (p, q) in new[] { (m.P1, a), (m.P2, b) })
        {
            var v = q - p;
            var l = v.Laenge;
            if (l < 1e-9) continue;
            var r = v * (1 / l);
            var luecke = Math.Min(stil.Abstand * f, l);
            yield return new StrichP(p + r * luecke, q + r * (stil.Ueberstand * f), dur, m);
        }

        // Maßlinie, etwas über die Hilfslinien hinaus (bei Schrägstrichen üblich)
        var ueber = stil.Endzeichen == Endzeichen.Schraegstrich ? stil.Endzeichengroesse * f * 0.5 : 0;
        var richtung = (b - a).Laenge < 1e-9 ? d : (b - a).Normiert();
        yield return new StrichP(a - richtung * ueber, b + richtung * ueber, dur, m);

        // Endzeichen
        var g = stil.Endzeichengroesse * f;
        foreach (var (p, sgn) in new[] { (a, 1.0), (b, -1.0) })
        {
            switch (stil.Endzeichen)
            {
                case Endzeichen.Schraegstrich:
                    var sr = (richtung + richtung.Senkrecht()).Normiert() * (g / 2);
                    yield return new StrichP(p - sr, p + sr, dur with { Breite = Math.Max(dur.Breite, 0.35) }, m);
                    break;
                case Endzeichen.Pfeil:
                    var spitze = richtung * sgn;
                    var basis = p + spitze * g;
                    var quer = spitze.Senkrecht() * (g / 6);
                    yield return new FlaecheP([p, basis + quer, basis - quer], dur, m);
                    break;
                case Endzeichen.Punkt:
                    yield return new FlaecheP(KreisPolygon(p, g / 5, 12), dur, m);
                    break;
            }
        }

        // Maßzahl über der Maßlinie, lesbar von unten bzw. von rechts (DIN 406)
        var text = m.TextUeberschreiben is { Length: > 0 } tx ? tx.Replace("<>", z.MassText(m.Wert)) : z.MassText(m.Wert);
        var w = richtung.Winkel;
        if (w > Math.PI / 2 + 1e-9 || w <= -Math.PI / 2 + 1e-9) w += Math.PI; // nie auf dem Kopf
        var oben = Vec2.AusWinkel(w).Senkrecht();
        var mitte = Vec2.Mitte(a, b) + oben * (stil.TextAbstand * f);
        // Passt die Zahl nicht zwischen die Maßhilfslinien, weicht sie aus: auf die Seite ohne Nachbarmaß
        // in derselben Kette, sonst eine Zeile höher.
        var textBreite = Schrift.Breite(text) * stil.Texthoehe * f;
        var platz = Vec2.Abstand(a, b);
        if (m.TextPosition is Vec2 tp)
        {
            mitte = tp;
            // Weit weg gezogen: dünne Hinweislinie von der Maßlinie zur Zahl, damit klar bleibt, wozu sie gehört
            var fuss = a + d * Math.Clamp(Vec2.Skalar(tp - a, d), Math.Min(0, Vec2.Skalar(b - a, d)), Math.Max(0, Vec2.Skalar(b - a, d)));
            var weg = Vec2.Abstand(tp, fuss);
            if (weg > stil.Texthoehe * f * 2.5)
            {
                var ziel = tp - (tp - fuss).Normiert() * (stil.Texthoehe * f * 0.6);
                yield return new StrichP(fuss, ziel, dur with { Breite = 0.13 }, m);
            }
        }
        else if (textBreite + 2 * stil.Endzeichengroesse * f > platz)
        {
            var lese = Vec2.AusWinkel(w);
            var (vorn, hinten) = Vec2.Skalar(b - a, lese) >= 0 ? (a, b) : (b, a);
            var (nachbarVorn, nachbarHinten) = Nachbarn(z, m, vorn, hinten);
            var weg = textBreite / 2 + stil.Endzeichengroesse * f;
            if (!nachbarHinten)
                mitte = hinten + lese * weg + oben * (stil.TextAbstand * f);
            else if (!nachbarVorn)
                mitte = vorn - lese * weg + oben * (stil.TextAbstand * f);
            else
            {
                // eingeklemmt: über der Kette, mit kleiner Hinweislinie zur Maßlinie
                var hoch = oben * (stil.TextAbstand * f + stil.Texthoehe * f * 1.8);
                mitte = Vec2.Mitte(a, b) + hoch;
                yield return new StrichP(Vec2.Mitte(a, b), mitte - oben * (stil.TextAbstand * f * 0.5), dur with { Breite = 0.13 }, m);
            }
        }
        yield return new TextP(mitte, text, stil.Texthoehe * f, w, TextAusrichtung.Mitte, dur, m);
    }

    /// <summary>Wo die Maßzahl gerade steht (Mitte ihrer Grundlinie), auch wenn sie automatisch ausgewichen ist.</summary>
    public static Vec2 MasstextPosition(Zeichnung z, Bemassung m) =>
        BemassungZeichnen(z, m, StilVon(z, m)).OfType<TextP>().Select(t => t.Position).DefaultIfEmpty(Vec2.Mitte(m.P1, m.P2)).Last();

    /// <summary>Gibt es in derselben Maßkette (gleiche Maßlinie) ein Maß, das bei vorn bzw. hinten anschließt?</summary>
    private static (bool vorn, bool hinten) Nachbarn(Zeichnung z, Bemassung m, Vec2 vorn, Vec2 hinten)
    {
        var tol = 0.01 * z.Massstab;
        bool v = false, h = false;
        var d = m.MassRichtung();
        foreach (var o in z.Elemente.OfType<Bemassung>())
        {
            if (ReferenceEquals(o, m) || !z.Sichtbar(o)) continue;
            if (Math.Abs(Vec2.Kreuz(o.MassRichtung(), d)) > 1e-9) continue;
            var (oa, ob) = o.Masslinie();
            if (Math.Abs(Vec2.Kreuz(oa - vorn, d)) > tol) continue; // nicht auf derselben Linie
            foreach (var p in new[] { oa, ob })
            {
                if (Vec2.Abstand(p, vorn) < tol) v = true;
                if (Vec2.Abstand(p, hinten) < tol) h = true;
            }
        }
        return (v, h);
    }

    public static List<Vec2> KreisPolygon(Vec2 m, double r, int n) =>
        Enumerable.Range(0, n).Select(i => m + Vec2.AusWinkel(2 * Math.PI * i / n, r)).ToList();

    /// <summary>Approximiert Bögen durch Strecken (z. B. für Prüfungen und Export-Vorschauen).</summary>
    public static IEnumerable<Vec2> BogenPunkte(BogenP b, double maxWinkelGrad = 5)
    {
        var n = Math.Max(2, (int)Math.Ceiling((b.Ende - b.Start) / (maxWinkelGrad * Math.PI / 180)));
        for (var i = 0; i <= n; i++) yield return b.M + Vec2.AusWinkel(b.Start + (b.Ende - b.Start) * i / n, b.R);
    }
}
