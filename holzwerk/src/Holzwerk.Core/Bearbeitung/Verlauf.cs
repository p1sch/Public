using Holzwerk.Core.Datei;
using Holzwerk.Core.Modell;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>Rückgängig/Wiederholen über Schnappschüsse des ganzen Projekts (robust und einfach).</summary>
public sealed class Verlauf
{
    private readonly List<(string json, string beschreibung)> _zustaende = [];
    private int _index = -1;
    public int MaxSchritte { get; init; } = 200;

    public void Start(Projekt p)
    {
        _zustaende.Clear();
        _zustaende.Add((ProjektDatei.AlsJson(p), "Start"));
        _index = 0;
    }

    /// <summary>Nach einer Änderung aufrufen.</summary>
    public void Merke(Projekt p, string beschreibung)
    {
        var json = ProjektDatei.AlsJson(p);
        if (_index >= 0 && _zustaende[_index].json == json) return;
        if (_index < _zustaende.Count - 1) _zustaende.RemoveRange(_index + 1, _zustaende.Count - _index - 1);
        _zustaende.Add((json, beschreibung));
        if (_zustaende.Count > MaxSchritte + 1) _zustaende.RemoveAt(0);
        _index = _zustaende.Count - 1;
    }

    public bool KannRueckgaengig => _index > 0;
    public bool KannWiederholen => _index < _zustaende.Count - 1;
    public string? NaechstesRueckgaengig => KannRueckgaengig ? _zustaende[_index].beschreibung : null;
    public string? NaechstesWiederholen => KannWiederholen ? _zustaende[_index + 1].beschreibung : null;

    public Projekt? Rueckgaengig() => KannRueckgaengig ? ProjektDatei.AusJson(_zustaende[--_index].json) : null;
    public Projekt? Wiederholen() => KannWiederholen ? ProjektDatei.AusJson(_zustaende[++_index].json) : null;
}
