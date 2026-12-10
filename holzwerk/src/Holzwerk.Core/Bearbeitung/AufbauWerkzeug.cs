using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>Schichtaufbau zeichnen: Grundlinie (Innen- bzw. Unterseite) mit zwei Punkten, „s“ wechselt die Seite.</summary>
public sealed class AufbauWerkzeug(Aufbau vorlage) : Werkzeug
{
    private Vec2? _start;

    public bool Rechts { get; set; } = vorlage.Rechts;

    public override string Name => "Aufbau";

    public override string Hinweis => _start is null
        ? $"Aufbau „{vorlage.Name}“ ({Mm(vorlage.Gesamtdicke)}): Anfangspunkt der Innen- bzw. Unterseite klicken – s = andere Seite"
        : $"Aufbau: Endpunkt klicken oder Länge eingeben (aktuell {Mm(Vec2.Abstand(_start.Value, Aktuell))}) – s = andere Seite";

    public override Vec2? Bezugspunkt => _start;

    private Aufbau Neu(Vec2 a, Vec2 b) => new()
    {
        Name = vorlage.Name, A = a, B = b, Rechts = Rechts, MitText = vorlage.MitText, MitMass = vorlage.MitMass,
        Schichten = vorlage.Schichten.Select(s => s.Kopie()).ToList(),
    };

    public override IEnumerable<Element> Vorschau =>
        _start is Vec2 s && Vec2.Abstand(s, Aktuell) > 1e-6 ? [Neu(s, Aktuell)] : [];

    public override void Klick(Vec2 p)
    {
        if (_start is not Vec2 s) { _start = p; Aktuell = p; return; }
        if (Vec2.Abstand(s, p) < 1e-6) return;
        Editor.Hinzufuegen(Neu(s, p));
        _start = null;
    }

    public override bool Eingabe(string text)
    {
        if (text.Trim().Equals("s", StringComparison.OrdinalIgnoreCase)) { Rechts = !Rechts; return true; }
        return base.Eingabe(text);
    }

    public override bool Abbrechen()
    {
        if (_start is null) return true;
        _start = null;
        return false;
    }
}
