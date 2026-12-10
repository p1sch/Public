using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>Was ein Griff an seinem Element verändert (für Anzeige und Hinweis).</summary>
public enum GriffArt
{
    /// <summary>Ein Punkt der Geometrie (Endpunkt, Eckpunkt, Bogenpunkt).</summary>
    Punkt,
    /// <summary>Verschiebt das ganze Element (Linienmitte, Kreismitte, Textposition).</summary>
    Verschieben,
    /// <summary>Ändert den Radius (Kreis).</summary>
    Radius,
    /// <summary>Verschiebt die Maßlinie parallel.</summary>
    Masslinie,
    /// <summary>Verschiebt die Maßzahl frei.</summary>
    Masstext,
}

public readonly record struct Griff(Vec2 Punkt, int Index, GriffArt Art);

/// <summary>
/// Griffe ausgewählter Elemente: Punkte, an denen man ein Element anfasst und zieht.
/// Jeder Griff hat einen Index; <see cref="Gezogen"/> liefert das veränderte Element (gleiche Id).
/// </summary>
public static class Griffe
{
    public static IEnumerable<Griff> Von(Zeichnung z, Element e)
    {
        switch (e)
        {
            case Linie l:
                yield return new(l.A, 0, GriffArt.Punkt);
                yield return new(l.B, 1, GriffArt.Punkt);
                yield return new(Vec2.Mitte(l.A, l.B), 2, GriffArt.Verschieben);
                break;
            case Polylinie p:
                for (var i = 0; i < p.Punkte.Count; i++) yield return new(p.Punkte[i], i, GriffArt.Punkt);
                break;
            case Kreis k:
                yield return new(k.Mitte, 0, GriffArt.Verschieben);
                for (var i = 0; i < 4; i++) yield return new(k.Mitte + Vec2.AusWinkel(i * Math.PI / 2, k.Radius), 1 + i, GriffArt.Radius);
                break;
            case Bogen b:
            {
                var kb = b.AlsKurve();
                yield return new(kb.StartPunkt, 0, GriffArt.Punkt);
                yield return new(kb.PunktBei((kb.Start + kb.Ende) / 2), 1, GriffArt.Punkt);
                yield return new(kb.EndPunkt, 2, GriffArt.Punkt);
                yield return new(b.Mitte, 3, GriffArt.Verschieben);
                break;
            }
            case Text t:
                yield return new(t.Position, 0, GriffArt.Verschieben);
                break;
            case Bemassung m:
            {
                var (a, bb) = m.Masslinie();
                yield return new(m.P1, 0, GriffArt.Punkt);
                yield return new(m.P2, 1, GriffArt.Punkt);
                yield return new(a, 2, GriffArt.Masslinie);
                yield return new(bb, 3, GriffArt.Masslinie);
                yield return new(Darstellung.MasstextPosition(z, m), 4, GriffArt.Masstext);
                break;
            }
            case Schraffur s:
                for (var i = 0; i < s.Umriss.Count; i++) yield return new(s.Umriss[i], i, GriffArt.Punkt);
                break;
            case Wand w:
                yield return new(w.A, 0, GriffArt.Punkt);
                yield return new(w.B, 1, GriffArt.Punkt);
                yield return new(Vec2.Mitte(w.A, w.B), 2, GriffArt.Verschieben);
                break;
            case Aufbau au:
                yield return new(au.A, 0, GriffArt.Punkt);
                yield return new(au.B, 1, GriffArt.Punkt);
                yield return new(Vec2.Mitte(au.A, au.B), 2, GriffArt.Verschieben);
                break;
            case Symbol sy:
                yield return new(sy.Position, 0, GriffArt.Verschieben);
                break;
            case Raum r:
                yield return new(r.StempelPosition, 0, GriffArt.Masstext);
                for (var i = 0; i < r.Umriss.Count; i++) yield return new(r.Umriss[i], i + 1, GriffArt.Punkt);
                break;
        }
    }

    /// <summary>Nächster Griff der ausgewählten Elemente innerhalb der Toleranz.</summary>
    public static (Element Element, Griff Griff)? Bei(Zeichnung z, IEnumerable<Element> auswahl, Vec2 p, double toleranz)
    {
        (Element, Griff)? best = null;
        var bestD = toleranz;
        foreach (var e in auswahl.Where(z.Bearbeitbar))
        foreach (var g in Von(z, e))
        {
            var d = Vec2.Abstand(g.Punkt, p);
            // Bei gleichem Abstand (übereinander liegende Griffe) gewinnt der zuerst gefundene
            if (d < bestD - 1e-9 || (best is null && d <= bestD)) { bestD = d; best = (e, g); }
        }
        return best;
    }

    /// <summary>Element mit dem Griff an die neue Stelle gezogen; null, wenn das Ergebnis ungültig wäre.</summary>
    public static Element? Gezogen(Zeichnung z, Element e, int index, Vec2 neu)
    {
        switch (e)
        {
            case Linie l:
            {
                var n = index switch
                {
                    0 => Kopie(l, new Linie { A = neu, B = l.B }),
                    1 => Kopie(l, new Linie { A = l.A, B = neu }),
                    _ => (Linie)l.Abgebildet(Abbildung.Verschiebung(neu - Vec2.Mitte(l.A, l.B))),
                };
                return n.Laenge > 1e-6 ? n : null;
            }
            case Polylinie p:
            {
                if (index < 0 || index >= p.Punkte.Count) return null;
                var pkt = p.Punkte.ToList();
                pkt[index] = neu;
                return Kopie(p, new Polylinie { Punkte = pkt, Geschlossen = p.Geschlossen });
            }
            case Kreis k:
            {
                if (index == 0) return k.Abgebildet(Abbildung.Verschiebung(neu - k.Mitte));
                var r = Vec2.Abstand(k.Mitte, neu);
                return r > 1e-6 ? Kopie(k, new Kreis { Mitte = k.Mitte, Radius = r }) : null;
            }
            case Bogen b:
            {
                if (index == 3) return b.Abgebildet(Abbildung.Verschiebung(neu - b.Mitte));
                var kb = b.AlsKurve();
                Vec2[] drei = [kb.StartPunkt, kb.PunktBei((kb.Start + kb.Ende) / 2), kb.EndPunkt];
                if (index is < 0 or > 2) return null;
                drei[index] = neu;
                // Der Bogen läuft immer durch Start, Mittelpunkt und Ende in dieser Reihenfolge
                return Bogen.DurchDreiPunkte(drei[0], drei[1], drei[2]) is { } nb ? Kopie(b, nb) : null;
            }
            case Text t:
                return t.Abgebildet(Abbildung.Verschiebung(neu - t.Position));
            case Bemassung m:
            {
                var n = (Bemassung)m.Abgebildet(Abbildung.Identitaet);
                switch (index)
                {
                    case 0: n.P1 = neu; break;
                    case 1: n.P2 = neu; break;
                    case 2 or 3:
                        n.Lage = neu;
                        // Eine frei gesetzte Maßzahl wandert mit der Maßlinie mit
                        if (m.TextPosition is Vec2 tp)
                        {
                            var nrm = m.MassRichtung().Senkrecht();
                            n.TextPosition = tp + nrm * Vec2.Skalar(neu - m.Lage, nrm);
                        }
                        break;
                    case 4: n.TextPosition = neu; break;
                    default: return null;
                }
                if (index is 0 or 1 && n.Wert < 1e-6) return null;
                return n;
            }
            case Schraffur s:
            {
                if (index < 0 || index >= s.Umriss.Count) return null;
                var u = s.Umriss.ToList();
                u[index] = neu;
                var n = (Schraffur)s.Abgebildet(Abbildung.Identitaet);
                n.Umriss = u;
                return n;
            }
            case Wand w:
            {
                var n = (Wand)w.Abgebildet(Abbildung.Identitaet);
                switch (index)
                {
                    case 0: n.A = neu; break;
                    case 1: n.B = neu; break;
                    default: return w.Abgebildet(Abbildung.Verschiebung(neu - Vec2.Mitte(w.A, w.B)));
                }
                return n.Laenge > 1e-6 ? n : null;
            }
            case Aufbau au:
            {
                if (index == 2) return au.Abgebildet(Abbildung.Verschiebung(neu - Vec2.Mitte(au.A, au.B)));
                var n = (Aufbau)au.Abgebildet(Abbildung.Identitaet);
                if (index == 0) n.A = neu; else n.B = neu;
                return n.Laenge > 1e-6 ? n : null;
            }
            case Symbol sy:
            {
                if (index != 0) return null;
                // Türen und Fenster bleiben in ihrer Wand und gleiten nur an ihr entlang
                if (sy.IstOeffnung && z.Elemente.OfType<Wand>().FirstOrDefault(w => w.Id == sy.Wand) is { } wand)
                    return SymbolWerkzeug.InWand(sy, wand, neu);
                return sy.Abgebildet(Abbildung.Verschiebung(neu - sy.Position));
            }
            case Raum r:
            {
                var n = (Raum)r.Abgebildet(Abbildung.Identitaet);
                if (index == 0) { n.StempelPosition = neu; return n; }
                if (index < 1 || index > r.Umriss.Count) return null;
                n.Umriss[index - 1] = neu;
                return n.Flaeche > 1e-6 ? n : null;
            }
        }
        return null;
    }

    /// <summary>Überträgt Id und Darstellung (Ebene, Farbe …) auf ein neu gebautes Element.</summary>
    private static T Kopie<T>(Element alt, T neu) where T : Element
    {
        neu.Id = alt.Id;
        neu.Ebene = alt.Ebene;
        neu.Farbe = alt.Farbe;
        neu.Strichstaerke = alt.Strichstaerke;
        neu.Linientyp = alt.Linientyp;
        return neu;
    }

    public static string Name(GriffArt a) => a switch
    {
        GriffArt.Verschieben => "verschieben",
        GriffArt.Radius => "Radius",
        GriffArt.Masslinie => "Maßlinie",
        GriffArt.Masstext => "Maßzahl",
        _ => "Punkt",
    };
}

/// <summary>
/// Läuft, solange ein Griff gezogen wird: Vorschau des veränderten Elements, Klick (oder Loslassen
/// nach dem Ziehen) setzt den Punkt. Zahleneingaben gelten relativ zur alten Griffposition.
/// </summary>
public sealed class GriffWerkzeug(Element element, Griff griff) : Werkzeug
{
    public Element Element { get; } = element;
    public Griff Griff { get; } = griff;

    public override string Name => "Griff";
    public override string Hinweis =>
        $"Griff ({Griffe.Name(Griff.Art)}): neue Stelle klicken oder dx;dy / Länge eingeben – Esc: abbrechen";
    public override Vec2? Bezugspunkt => Griff.Punkt;

    public override void Gestartet() => Aktuell = Griff.Punkt;

    public override IEnumerable<Element> Vorschau =>
        Griffe.Gezogen(Z, Element, Griff.Index, Aktuell) is { } e ? [e] : [];

    public override void Klick(Vec2 p)
    {
        if (Vec2.Abstand(p, Griff.Punkt) < 1e-9) return; // Klick auf den Griff selbst: weiter ziehen
        var neu = Griffe.Gezogen(Z, Element, Griff.Index, p);
        if (neu is null) { Editor.Meldung = "So geht das nicht: das Element hätte keine Größe mehr."; return; }
        var i = Z.Elemente.FindIndex(e => e.Id == Element.Id);
        if (i < 0) { Beenden(); return; }
        Z.Elemente[i] = neu;
        Editor.Fertig(Griff.Art == GriffArt.Masstext ? (Element is Raum ? "Raumstempel verschoben" : "Maßzahl verschoben") : $"{Editor.Beschreibung(Element)} geändert");
        Beenden();
    }
}
