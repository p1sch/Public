using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>
/// Symbol aus der Bibliothek einsetzen. Türen und Fenster: in eine Wand klicken, sie richten sich nach der Wand.
/// Alle anderen: Einfügepunkt klicken, dann Richtung klicken oder Winkel eintippen (Enter = Winkel beibehalten).
/// Maße vorher eintippen: b885 (Breite), l200 (Länge), d8 (Durchmesser), h2,75 (Höhe), n16 (Steigungen),
/// kB (Kennung); a = Anschlag wechseln, u = Aufschlag auf die andere Wandseite.
/// </summary>
public sealed class SymbolWerkzeug : Werkzeug
{
    private Vec2? _punkt;
    public Symbol Vorlage { get; }

    public SymbolWerkzeug(SymbolArt art) => Vorlage = Symbol.Neu(art);

    public override string Name => "Symbol";

    private string Parameter => Vorlage.Art switch
    {
        SymbolArt.Tuer => $"b{Editor.Zahl(Vorlage.Breite)}, Anschlag {(Vorlage.AnschlagRechts ? "rechts" : "links")} (a), Seite wechseln (u)",
        SymbolArt.Fenster => $"b{Editor.Zahl(Vorlage.Breite)}",
        SymbolArt.Treppe => TreppenText(),
        SymbolArt.Schraube or SymbolArt.Bolzen or SymbolArt.Stabduebel or SymbolArt.Nagel =>
            $"d{Editor.Zahl(Vorlage.Durchmesser)} × l{Editor.Zahl(Vorlage.Laenge)}",
        SymbolArt.Querschnitt => $"d{Editor.Zahl(Vorlage.Durchmesser)}",
        SymbolArt.Winkelverbinder => $"b{Editor.Zahl(Vorlage.Breite)} Schenkel",
        SymbolArt.Balkenschuh => $"b{Editor.Zahl(Vorlage.Breite)} × h{Editor.Zahl(Vorlage.Tiefe)} Balken",
        SymbolArt.Hoehenmarke => $"h{Vorlage.Wert.ToString("0.00", System.Globalization.CultureInfo.GetCultureInfo("de-DE"))} m",
        SymbolArt.Schnittpfeil => $"k{Vorlage.Kennung}",
        _ => "",
    };

    private string TreppenText()
    {
        var (n, s, a) = Vorlage.Treppenmasse();
        var regel = 2 * s + a;
        return $"Geschosshöhe h{Editor.Zahl(Vorlage.Wert)}, n{n} Steigungen à {Editor.Zahl(Math.Round(s, 1))} mm, Auftritt {Editor.Zahl(Math.Round(a))} mm (2s+a = {Editor.Zahl(Math.Round(regel))}), Laufbreite b{Editor.Zahl(Vorlage.Breite)}";
    }

    public override string Hinweis
    {
        get
        {
            var name = Symbol.Name(Vorlage.Art);
            if (Vorlage.IstOeffnung)
                return $"{name} ({Parameter}): in eine Wand klicken" + (WandBei(Aktuell) is null ? "" : " – Vorschau sitzt in der Wand");
            return _punkt is null
                ? $"{name} ({Parameter}): Einfügepunkt klicken"
                : $"{name}: Richtung klicken oder Winkel eingeben – Enter: {Editor.Zahl(Vorlage.WinkelGrad)}° beibehalten";
        }
    }

    public override Vec2? Bezugspunkt => _punkt;

    public override IEnumerable<Element> Vorschau
    {
        get
        {
            var s = Platziert(Aktuell);
            return s is null ? [] : [s];
        }
    }

    /// <summary>Wand, in deren Bereich p liegt (Achsabstand höchstens halbe Dicke plus etwas Spiel).</summary>
    private Wand? WandBei(Vec2 p)
    {
        Wand? beste = null;
        var bestAbstand = double.MaxValue;
        foreach (var w in Z.Elemente.OfType<Wand>().Where(Z.Sichtbar))
        {
            var d = w.Richtung();
            var t = Vec2.Skalar(p - w.A, d);
            if (t < 0 || t > w.Laenge) continue;
            var (l, r) = w.Versatz();
            var q = Vec2.Skalar(p - w.A, d.Senkrecht());
            var abstand = q > l ? q - l : q < r ? r - q : 0;
            if (abstand < Math.Max(w.Dicke, 3 * Z.Massstab) && abstand < bestAbstand) { beste = w; bestAbstand = abstand; }
        }
        return beste;
    }

    /// <summary>Öffnung so an p in die Wand setzen, dass sie mittig in der Wanddicke sitzt und ganz in der Wand bleibt.</summary>
    public static Symbol InWand(Symbol vorlage, Wand w, Vec2 p)
    {
        var s = (Symbol)vorlage.Abgebildet(Abbildung.Identitaet);
        var d = w.Richtung();
        var n = d.Senkrecht();
        var (l, r) = w.Versatz();
        var halb = Math.Min(s.Breite, w.Laenge) / 2;
        var t = Math.Clamp(Vec2.Skalar(p - w.A, d), halb, w.Laenge - halb);
        s.Position = w.A + d * t + n * ((l + r) / 2);
        s.WinkelGrad = Math.Round(d.Winkel * 180 / Math.PI, 9);
        s.Tiefe = w.Dicke;
        s.Wand = w.Id;
        return s;
    }

    private Symbol? Platziert(Vec2 p)
    {
        if (Vorlage.IstOeffnung)
            return WandBei(p) is { } w ? InWand(Vorlage, w, p) : null;
        var s = (Symbol)Vorlage.Abgebildet(Abbildung.Identitaet);
        if (_punkt is Vec2 start)
        {
            s.Position = start;
            if (Vec2.Abstand(start, p) > 1e-6) s.WinkelGrad = Math.Round((p - start).Winkel * 180 / Math.PI, 9);
        }
        else s.Position = p;
        return s;
    }

    private void Setzen(Symbol s)
    {
        var neu = (Symbol)s.Kopie();
        Editor.Hinzufuegen(neu);
        Vorlage.WinkelGrad = s.WinkelGrad; // nächstes Symbol gleich ausgerichtet
        _punkt = null;
    }

    public override void Klick(Vec2 p)
    {
        if (Vorlage.IstOeffnung)
        {
            if (Platziert(p) is { } s) Setzen(s);
            else Editor.Meldung = $"{Symbol.Name(Vorlage.Art)} bitte in eine Wand klicken.";
            return;
        }
        if (_punkt is null) { _punkt = p; return; }
        Setzen(Platziert(p)!);
    }

    public override bool RechtsklickFertig => _punkt is not null;

    public override void Enter()
    {
        if (_punkt is not Vec2 start) return;
        var s = (Symbol)Vorlage.Abgebildet(Abbildung.Identitaet);
        s.Position = start;
        Setzen(s);
    }

    public override bool Eingabe(string text)
    {
        var t = text.Trim();
        var k = t.ToLowerInvariant();
        switch (k)
        {
            case "a": Vorlage.AnschlagRechts = !Vorlage.AnschlagRechts; return true;
            case "u": Vorlage.Gespiegelt = !Vorlage.Gespiegelt; return true;
        }
        if (k.StartsWith('k') && t.Length > 1 && Vorlage.Art == SymbolArt.Schnittpfeil)
        {
            Vorlage.Kennung = t[1..].Trim();
            return true;
        }
        if (k.Length > 1 && char.IsLetter(k[0]) && Ausdruck.Versuche(k[1..].TrimStart('='), out var v))
        {
            switch (k[0])
            {
                case 'h' when Vorlage.Art == SymbolArt.Hoehenmarke: Vorlage.Wert = v; return true;
                case 'h' when Vorlage.Art == SymbolArt.Treppe && v > 0: Vorlage.Wert = v; Vorlage.Anzahl = 0; return true;
                case 'h' when Vorlage.Art == SymbolArt.Balkenschuh && v > 0: Vorlage.Tiefe = v; return true;
                case 'n' when Vorlage.Art == SymbolArt.Treppe && v >= 2: Vorlage.Anzahl = (int)Math.Round(v); return true;
                case 'b' when v > 0: Vorlage.Breite = v; return true;
                case 'l' when v > 0: Vorlage.Laenge = v; return true;
                case 'd' when v > 0: Vorlage.Durchmesser = v; return true;
            }
            Editor.Meldung = $"„{t}“ passt nicht zu {Symbol.Name(Vorlage.Art)}.";
            return false;
        }
        // Nach dem Einfügepunkt: reine Zahl = Winkel in Grad
        if (_punkt is Vec2 start && !Vorlage.IstOeffnung && Ausdruck.Versuche(t, out var winkel))
        {
            var s = (Symbol)Vorlage.Abgebildet(Abbildung.Identitaet);
            s.Position = start;
            s.WinkelGrad = winkel;
            Setzen(s);
            return true;
        }
        return base.Eingabe(text);
    }

    public override bool Abbrechen()
    {
        if (_punkt is null) return true;
        _punkt = null;
        return false;
    }
}
