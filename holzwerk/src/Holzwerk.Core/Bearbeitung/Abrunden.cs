using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>Ergebnis von Abrunden/Fase: die beiden gekürzten (oder verlängerten) Linien und das Verbindungsstück.</summary>
public sealed record EckErgebnis(Linie Erste, Linie Zweite, Element? Verbindung);

public static class Ecke
{
    /// <summary>
    /// Verbindet zwei Linien an ihrer (gedachten) Ecke. Behalten wird jeweils das Stück auf der Seite,
    /// auf der die Linie angeklickt wurde. radius &gt; 0: Rundung; fase &gt; 0: gerade Fase mit diesem Abstand
    /// auf beiden Schenkeln; beide 0: Linien bis zur Ecke stutzen bzw. dehnen.
    /// Gibt null und einen Grund zurück, wenn es nicht geht.
    /// </summary>
    public static EckErgebnis? Verbinde(Linie l1, Vec2 klick1, Linie l2, Vec2 klick2, double radius, double fase, out string? grund)
    {
        grund = null;
        if (ReferenceEquals(l1, l2) || l1.Id == l2.Id) { grund = "Bitte zwei verschiedene Linien anklicken."; return null; }
        var d1 = l1.B - l1.A;
        var d2 = l2.B - l2.A;
        var n = Vec2.Kreuz(d1, d2);
        if (Math.Abs(n) < 1e-9 * d1.Laenge * d2.Laenge) { grund = "Die Linien sind parallel – sie haben keine Ecke."; return null; }
        var x = l1.A + d1 * (Vec2.Kreuz(l2.A - l1.A, d2) / n); // Schnittpunkt der Geraden

        // Richtung vom Eckpunkt zum behaltenen Teil: dorthin, wo geklickt wurde
        var u1 = Schenkel(l1, x, klick1);
        var u2 = Schenkel(l2, x, klick2);
        if (u1 is null || u2 is null) { grund = "Bitte nicht genau auf die Ecke klicken, sondern auf das Stück, das bleiben soll."; return null; }
        var (r1, ende1) = u1.Value;
        var (r2, ende2) = u2.Value;

        var winkel = Math.Acos(Math.Clamp(Vec2.Skalar(r1, r2), -1, 1));
        if (winkel < 1e-6 || Math.PI - winkel < 1e-6) { grund = "Die Linien liegen auf einer Geraden."; return null; }

        double t1, t2;
        Element? verbindung = null;
        if (radius > 0)
        {
            var t = radius / Math.Tan(winkel / 2);
            t1 = t2 = t;
            var p1 = x + r1 * t;
            var p2 = x + r2 * t;
            var winkelhalbierende = (r1 + r2).Normiert();
            var mitte = x + winkelhalbierende * (radius / Math.Sin(winkel / 2));
            var aufBogen = mitte - winkelhalbierende * radius;
            verbindung = Bogen.DurchDreiPunkte(p1, aufBogen, p2);
        }
        else if (fase > 0)
        {
            t1 = t2 = fase;
            verbindung = new Linie { A = x + r1 * t1, B = x + r2 * t2 };
        }
        else t1 = t2 = 0;

        if (t1 > Vec2.Abstand(x, ende1) - 1e-6 || t2 > Vec2.Abstand(x, ende2) - 1e-6)
        {
            grund = radius > 0 ? "Der Radius ist zu groß für diese Linien." : "Die Fase ist zu groß für diese Linien.";
            return null;
        }

        var neu1 = Gleich(l1, new Linie { A = ende1, B = x + r1 * t1 });
        var neu2 = Gleich(l2, new Linie { A = x + r2 * t2, B = ende2 });
        if (verbindung is not null)
        {
            verbindung.Ebene = l1.Ebene;
            verbindung.Farbe = l1.Farbe;
            verbindung.Strichstaerke = l1.Strichstaerke;
            verbindung.Linientyp = l1.Linientyp;
        }
        return new EckErgebnis(neu1, neu2, verbindung);
    }

    /// <summary>Richtung von der Ecke zum behaltenen Ende und dieses Ende.</summary>
    private static (Vec2 richtung, Vec2 ende)? Schenkel(Linie l, Vec2 ecke, Vec2 klick)
    {
        var d = (l.B - l.A).Normiert();
        var s = Vec2.Skalar(klick - ecke, d);
        if (Math.Abs(s) < 1e-9)
        {
            // Klick genau auf Höhe der Ecke: das weiter entfernte Ende behalten
            s = Vec2.Abstand(l.A, ecke) > Vec2.Abstand(l.B, ecke) ? Vec2.Skalar(l.A - ecke, d) : Vec2.Skalar(l.B - ecke, d);
            if (Math.Abs(s) < 1e-9) return null;
        }
        var r = s > 0 ? d : -d;
        // behalten wird das Linienende, das am weitesten in Richtung r liegt
        var ende = Vec2.Skalar(l.A - ecke, r) >= Vec2.Skalar(l.B - ecke, r) ? l.A : l.B;
        if (Vec2.Skalar(ende - ecke, r) < 1e-9) return null;
        return (r, ende);
    }

    private static Linie Gleich(Linie alt, Linie neu)
    {
        neu.Id = alt.Id;
        neu.Ebene = alt.Ebene;
        neu.Farbe = alt.Farbe;
        neu.Strichstaerke = alt.Strichstaerke;
        neu.Linientyp = alt.Linientyp;
        return neu;
    }
}

/// <summary>
/// Abrunden bzw. Fase zwischen zwei Linien: erste Linie anklicken, dann die zweite – jeweils auf dem Stück,
/// das bleiben soll. Radius bzw. Fasenabstand einfach eintippen; 0 schließt die Ecke ohne Rundung.
/// </summary>
public sealed class EckWerkzeug(bool fase) : Werkzeug
{
    private Linie? _erste;
    private Vec2 _klick1;
    public bool Fase { get; } = fase;

    /// <summary>Radius (Abrunden) bzw. Abstand (Fase) in mm.</summary>
    public double Mass { get; set; } = fase ? 20 : 50;

    public override bool WaehltElement => true;
    public override string Name => Fase ? "Fase" : "Abrunden";
    public override string Hinweis => _erste is null
        ? $"{Name} ({(Fase ? "Abstand" : "Radius")} {Mm(Mass)}): erste Linie auf dem Stück anklicken, das bleiben soll – anderes Maß einfach eintippen, 0 = Ecke schließen"
        : $"{Name}: zweite Linie anklicken";

    private double Toleranz() => Math.Max(Math.Max(1, Z.Massstab * 1.5), Editor.Toleranz);

    public override IEnumerable<Element> Vorschau
    {
        get
        {
            if (_erste is null || Auswahl.Treffer(Z, Aktuell, Toleranz()) is not Linie zweite || zweite.Id == _erste.Id) return [];
            var e = Berechne(_erste, _klick1, zweite, Aktuell, out _);
            return e is null ? [] : e.Verbindung is { } v ? [e.Erste, e.Zweite, v] : [e.Erste, e.Zweite];
        }
    }

    private EckErgebnis? Berechne(Linie a, Vec2 ka, Linie b, Vec2 kb, out string? grund) =>
        Ecke.Verbinde(a, ka, b, kb, Fase ? 0 : Mass, Fase ? Mass : 0, out grund);

    public override void Klick(Vec2 p)
    {
        var t = Auswahl.Treffer(Z, p, Toleranz());
        if (t is not Linie l)
        {
            Editor.Meldung = t is Polylinie
                ? $"{Name} geht mit Linien. Polylinien vorher zerlegen (Bearbeiten → Polylinie zerlegen)."
                : $"Bitte eine Linie anklicken.";
            return;
        }
        if (_erste is null) { _erste = l; _klick1 = p; return; }
        var e = Berechne(_erste, _klick1, l, p, out var grund);
        if (e is null) { Editor.Meldung = grund; return; }

        var i1 = Z.Elemente.FindIndex(x => x.Id == e.Erste.Id);
        var i2 = Z.Elemente.FindIndex(x => x.Id == e.Zweite.Id);
        if (i1 < 0 || i2 < 0) { _erste = null; return; }
        Z.Elemente[i1] = e.Erste;
        Z.Elemente[i2] = e.Zweite;
        if (e.Verbindung is { } v) Z.Elemente.Insert(Math.Max(i1, i2) + 1, v);
        Editor.Fertig(Mass <= 0 ? "Ecke geschlossen" : Fase ? $"Fase {Mm(Mass)}" : $"Abgerundet R {Mm(Mass)}");
        _erste = null;
    }

    public override bool Eingabe(string text)
    {
        if (Ausdruck.Versuche(text, out var m) && m >= 0) { Mass = m; return true; }
        Editor.Meldung = Fase ? "Fasenabstand als Zahl eingeben, z. B. 20." : "Radius als Zahl eingeben, z. B. 50 (0 = Ecke schließen).";
        return false;
    }

    public override bool Abbrechen()
    {
        if (_erste is null) return true;
        _erste = null;
        return false;
    }
}
