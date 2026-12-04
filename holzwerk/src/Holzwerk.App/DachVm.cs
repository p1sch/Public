using System.ComponentModel;
using System.Runtime.CompilerServices;
using Holzwerk.Core.Assistenten;
using Holzwerk.Core.Modell;

namespace Holzwerk.App;

/// <summary>Bindet die Dach-Parameter an die Eingabefelder. Jede Änderung löst <see cref="Geaendert"/> aus.</summary>
public sealed class DachVm(Satteldach dach) : INotifyPropertyChanged
{
    public Satteldach Dach { get; } = dach;
    public event PropertyChangedEventHandler? PropertyChanged;
    public event Action? Geaendert;

    private void Setze(Action a, [CallerMemberName] string? name = null)
    {
        a();
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(name));
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Info)));
        Geaendert?.Invoke();
    }

    public string Name { get => Dach.Name; set => Setze(() => Dach.Name = value); }
    public bool Pultdach { get => Dach.Pultdach; set => Setze(() => Dach.Pultdach = value); }
    public double Laenge { get => Dach.Laenge; set => Setze(() => Dach.Laenge = value); }
    public double Breite { get => Dach.Breite; set => Setze(() => Dach.Breite = value); }
    public double NeigungGrad { get => Dach.NeigungGrad; set => Setze(() => Dach.NeigungGrad = value); }
    public double UeberstandTraufe { get => Dach.UeberstandTraufe; set => Setze(() => Dach.UeberstandTraufe = value); }
    public double UeberstandOrtgang { get => Dach.UeberstandOrtgang; set => Setze(() => Dach.UeberstandOrtgang = value); }
    public double SparrenabstandMax { get => Dach.SparrenabstandMax; set => Setze(() => Dach.SparrenabstandMax = value); }
    public double MittelpfetteAbstand { get => Dach.MittelpfetteAbstand; set => Setze(() => Dach.MittelpfetteAbstand = value); }

    public string Sparren { get => Dach.Sparren.ToString(); set => Setze(() => Dach.Sparren = Querschnitt.Parse(value)); }
    public string Fusspfette { get => Dach.Fusspfette.ToString(); set => Setze(() => Dach.Fusspfette = Querschnitt.Parse(value)); }
    public string Firstpfette { get => Dach.Firstpfette.ToString(); set => Setze(() => Dach.Firstpfette = Querschnitt.Parse(value)); }
    public string Mittelpfette { get => Dach.Mittelpfette.ToString(); set => Setze(() => Dach.Mittelpfette = Querschnitt.Parse(value)); }

    public string Info
    {
        get
        {
            try
            {
                return $"{Dach.SparrenAnzahl} Sparren je Seite, Abstand {Dach.Sparrenabstand:0} mm\n" +
                       $"Firsthöhe über Fußpfette: {Dach.Firsthoehe:0} mm";
            }
            catch (Exception e) { return e.Message; }
        }
    }

    public override string ToString() => Name;
}
