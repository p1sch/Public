using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>
/// Wände als Zug zeichnen wie Linien. Eingaben: Länge / dx;dy / Länge&lt;Winkel wie gewohnt,
/// „d240“ = Dicke, „l“ / „m“ / „r“ = Wand links / mittig / rechts der gezeichneten Linie, „s“ = Füllung an/aus.
/// </summary>
public sealed class WandWerkzeug : Werkzeug
{
    private Vec2? _start;
    public double Dicke { get; set; } = 240;
    public WandSeite Seite { get; set; } = WandSeite.Mitte;
    public Muster? Muster { get; set; }

    public override string Name => "Wand";

    private string Einstellung =>
        $"{Mm(Dicke)}, {Seite switch { WandSeite.Links => "links", WandSeite.Rechts => "rechts", _ => "mittig" }}{(Muster is null ? "" : ", gefüllt")}";

    public override string Hinweis => _start is null
        ? $"Wand ({Einstellung}): Anfangspunkt klicken – d240 = Dicke, l / m / r = Lage zur Linie, s = Füllung"
        : $"Wand ({Einstellung}): Endpunkt klicken oder Länge eingeben (aktuell {Mm(Vec2.Abstand(_start.Value, Aktuell))}) – Esc: neu ansetzen";

    public override Vec2? Bezugspunkt => _start;

    private Wand Neu(Vec2 a, Vec2 b) => new() { A = a, B = b, Dicke = Dicke, Seite = Seite, Muster = Muster };

    public override IEnumerable<Element> Vorschau =>
        _start is Vec2 s && Vec2.Abstand(s, Aktuell) > 1e-6 ? [Neu(s, Aktuell)] : [];

    public override void Klick(Vec2 p)
    {
        if (_start is Vec2 s && Vec2.Abstand(s, p) > 1e-6)
            Editor.Hinzufuegen(Neu(s, p));
        _start = p;
    }

    public override bool Eingabe(string text)
    {
        var t = text.Trim().ToLowerInvariant();
        switch (t)
        {
            case "l": Seite = WandSeite.Links; return true;
            case "m": Seite = WandSeite.Mitte; return true;
            case "r": Seite = WandSeite.Rechts; return true;
            case "s": Muster = Muster is null ? Zeichnen.Muster.Diagonal : null; return true;
        }
        if (t.StartsWith('d') && Ausdruck.Versuche(t[1..].TrimStart('='), out var d))
        {
            if (d <= 0) { Editor.Meldung = "Die Dicke muss größer 0 sein."; return false; }
            Dicke = d;
            return true;
        }
        return base.Eingabe(text);
    }

    public override bool RechtsklickFertig => _start is not null;

    public override void Enter() => _start = null;

    public override bool Abbrechen()
    {
        if (_start is null) return true;
        _start = null;
        return false;
    }
}
