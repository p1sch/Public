using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>
/// Raum anlegen: in eine geschlossene Fläche klicken oder den Umriss Punkt für Punkt setzen (Enter schließt).
/// Danach fragt die Oberfläche nach dem Namen. Anrechnung für die Wohnfläche mit „50%“ usw. eintippen.
/// </summary>
public sealed class RaumWerkzeug : Werkzeug
{
    private readonly List<Vec2> _punkte = [];
    private Raum? _letzter;

    /// <summary>Anrechnungsfaktor für die Wohnfläche (1 = 100 %).</summary>
    public double Faktor { get; set; } = 1;

    public override string Name => "Raum";
    public override bool RechtsklickFertig => _punkte.Count > 0;
    public override bool SchrittZurueck() => OhneLetzten(_punkte);
    public override string Hinweis => _punkte.Count == 0
        ? $"Raum (Wohnfläche {Raum.Prozent(Faktor)}): in eine geschlossene Fläche klicken oder Umriss Punkt für Punkt klicken – Anrechnung ändern mit z. B. 50%"
        : $"Raum: weitere Umrisspunkte – Enter: fertig ({Raum.Qm(Math.Abs(Schnitt.Flaeche([.. _punkte, Aktuell])))})";
    public override Vec2? Bezugspunkt => _punkte.Count > 0 ? _punkte[^1] : null;

    public override IEnumerable<Element> Vorschau =>
        _punkte.Count == 0 ? [] : [new Polylinie { Punkte = [.. _punkte, Aktuell], Geschlossen = _punkte.Count > 1, Ebene = "Hilfslinien" }];

    public override IEnumerable<Element>? FangZusatz =>
        _punkte.Count > 1 ? [new Polylinie { Punkte = [.. _punkte] }] : null;

    public override void Klick(Vec2 p)
    {
        if (_punkte.Count == 0 && Editor.FreierPunkt(p) is Vec2 frei && Konturen.Bei(Z, frei) is { } umriss)
        {
            Anlegen(umriss);
            return;
        }
        if (_punkte.Count >= 3 && Vec2.Abstand(p, _punkte[0]) < 1e-6) { Enter(); return; }
        if (_punkte.Count > 0 && Vec2.Abstand(p, _punkte[^1]) < 1e-6) return;
        _punkte.Add(p);
    }

    public override bool Eingabe(string text)
    {
        var t = text.Replace(" ", "");
        if (t.EndsWith('%') && Ausdruck.Versuche(t[..^1], out var prozent) && prozent is >= 0 and <= 100)
        {
            Faktor = prozent / 100;
            if (_letzter is not null && _punkte.Count == 0 && Z.Elemente.Contains(_letzter))
            {
                // gleich auf den eben angelegten Raum anwenden
                _letzter.Faktor = Faktor;
                Editor.Fertig($"Anrechnung {Raum.Prozent(Faktor)}");
            }
            return true;
        }
        return base.Eingabe(text);
    }

    public override void Enter()
    {
        if (_punkte.Count >= 3) Anlegen([.. _punkte]);
        _punkte.Clear();
    }

    private void Anlegen(List<Vec2> umriss)
    {
        if (Math.Abs(Schnitt.Flaeche(umriss)) < 1e-6) { Editor.Meldung = "Der Umriss hat keine Fläche."; return; }
        var nummer = Z.Elemente.OfType<Raum>().Count() + 1;
        var r = new Raum
        {
            Umriss = umriss, Name = $"Raum {nummer}", Faktor = Faktor,
            StempelPosition = Raum.Innenpunkt(umriss),
        };
        Editor.Hinzufuegen(r);
        _letzter = r;
        _punkte.Clear();
        Editor.Meldung = $"{r.Name}: {Raum.Qm(r.Flaeche)}, Umfang {Raum.M(r.Umfang)}";
        Editor.FrageText(r.StempelPosition);
    }

    /// <summary>Von der Oberfläche aufgerufen, wenn der Name eingegeben wurde.</summary>
    public void Benenne(string name)
    {
        if (_letzter is null || string.IsNullOrWhiteSpace(name) || !Z.Elemente.Contains(_letzter)) return;
        _letzter.Name = name.Trim();
        Editor.Fertig($"Raum „{_letzter.Name}“ benannt");
    }

    public override bool Abbrechen()
    {
        if (_punkte.Count == 0) return true;
        _punkte.Clear();
        return false;
    }
}
