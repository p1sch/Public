using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media.Media3D;
using HelixToolkit.Wpf;
using Holzwerk.Core.Assistenten;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Listen;
using Holzwerk.Core.Modell;
using Microsoft.Win32;

namespace Holzwerk.App;

public partial class MainWindow : Window
{
    private Projekt _projekt = new();
    private string? _pfad;
    private bool _geaendert;
    private Stab? _auswahl;
    private Dictionary<GeometryModel3D, Stab> _zuordnung = [];
    private IReadOnlyList<HolzlistenZeile> _liste = [];

    public MainWindow()
    {
        InitializeComponent();
        NeuesProjekt();
        Closing += (_, e) => e.Cancel = !VerwerfenOk();
    }

    // ---------- Projekt ----------

    private void NeuesProjekt()
    {
        _projekt = new Projekt();
        _projekt.Daecher.Add(new Satteldach { Name = "Satteldach 1" });
        _pfad = null;
        LadeInOberflaeche();
        _geaendert = false;
        Titel();
    }

    private void LadeInOberflaeche()
    {
        ProjektName.Text = _projekt.Name;
        ProjektBauherr.Text = _projekt.Bauherr;
        DachListe.Items.Clear();
        foreach (var d in _projekt.Daecher) DachListe.Items.Add(NeuesVm(d));
        DachListe.SelectedIndex = DachListe.Items.Count > 0 ? 0 : -1;
        _auswahl = null;
        Aktualisiere();
        Viewport.ZoomExtents();
    }

    private DachVm NeuesVm(Satteldach d)
    {
        var vm = new DachVm(d);
        vm.Geaendert += () => { _geaendert = true; Titel(); Aktualisiere(); DachListe.Items.Refresh(); };
        return vm;
    }

    private void Titel() =>
        Title = $"Holzwerk – {_projekt.Name}{(_pfad is null ? "" : $" ({Path.GetFileName(_pfad)})")}{(_geaendert ? " *" : "")}";

    /// <summary>Erzeugt 3D-Modell und Holzliste neu aus dem Projekt.</summary>
    private void Aktualisiere()
    {
        List<Stab> staebe;
        try
        {
            staebe = [.. _projekt.AlleStaebe()];
        }
        catch (ArgumentException e)
        {
            Status.Text = "⚠ " + e.Message;
            return;
        }

        _liste = Holzliste.Erstelle(staebe);
        if (_auswahl is not null)
            _auswahl = staebe.FirstOrDefault(s => s.Bezeichnung == _auswahl.Bezeichnung && s.ErzeugtVon == _auswahl.ErzeugtVon);

        var (gruppe, map) = Modell3D.Erzeuge(staebe, _auswahl);
        ModellVisual.Content = gruppe;
        _zuordnung = map;

        HolzlisteGrid.ItemsSource = _liste.Select(z => new
        {
            z.Position, Bauteil = z.Typ.Anzeige(), z.Anzahl, Querschnitt = z.Querschnitt.ToString(),
            Laenge = z.LaengeMm / 1000, Material = z.Material.ToString(),
            Laufmeter = z.LaufmeterGesamt, Volumen = z.VolumenM3,
        }).ToList();
        ListenSumme.Text = $"{staebe.Count} Teile · {_liste.Sum(z => z.LaufmeterGesamt):0.0} lfm · {_liste.Sum(z => z.VolumenM3):0.000} m³";
        Status.Text = _auswahl is null
            ? "Bereit – Bauteil im 3D-Fenster anklicken für Details"
            : $"{_auswahl.Bezeichnung}: Pos. {_auswahl.Positionsnummer}, {_auswahl.Querschnitt} mm, " +
              $"Zuschnitt {_auswahl.Zuschnittlaenge / 1000:0.000} m, {_auswahl.Material}";
    }

    // ---------- Dächer ----------

    private void DachListe_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        DachEditor.DataContext = DachListe.SelectedItem;
        DachEditor.Visibility = DachListe.SelectedItem is null ? Visibility.Collapsed : Visibility.Visible;
    }

    private void DachHinzufuegen(bool pult)
    {
        var d = new Satteldach
        {
            Pultdach = pult,
            NeigungGrad = pult ? 10 : 35,
            Name = $"{(pult ? "Pultdach" : "Satteldach")} {_projekt.Daecher.Count + 1}",
        };
        _projekt.Daecher.Add(d);
        DachListe.Items.Add(NeuesVm(d));
        DachListe.SelectedIndex = DachListe.Items.Count - 1;
        _geaendert = true;
        Titel();
        Aktualisiere();
        Viewport.ZoomExtents();
    }

    private void SatteldachNeu_Click(object sender, RoutedEventArgs e) => DachHinzufuegen(false);
    private void PultdachNeu_Click(object sender, RoutedEventArgs e) => DachHinzufuegen(true);

    private void DachEntfernen_Click(object sender, RoutedEventArgs e)
    {
        if (DachListe.SelectedItem is not DachVm vm) return;
        if (MessageBox.Show($"„{vm.Name}“ entfernen?", "Holzwerk", MessageBoxButton.YesNo) != MessageBoxResult.Yes) return;
        _projekt.Daecher.Remove(vm.Dach);
        DachListe.Items.Remove(vm);
        _geaendert = true;
        Titel();
        Aktualisiere();
    }

    /// <summary>Enter übernimmt den Wert sofort.</summary>
    private void Feld_KeyDown(object sender, KeyEventArgs e)
    {
        if (e.Key == Key.Enter && sender is TextBox tb)
            tb.GetBindingExpression(TextBox.TextProperty)?.UpdateSource();
    }

    private void ProjektDaten_LostFocus(object sender, RoutedEventArgs e)
    {
        if (_projekt.Name == ProjektName.Text && _projekt.Bauherr == ProjektBauherr.Text) return;
        _projekt.Name = ProjektName.Text;
        _projekt.Bauherr = ProjektBauherr.Text;
        _geaendert = true;
        Titel();
    }

    // ---------- 3D ----------

    private void Viewport_MouseLeftButtonUp(object sender, MouseButtonEventArgs e)
    {
        var treffer = Viewport.Viewport.FindHits(e.GetPosition(Viewport.Viewport)).FirstOrDefault();
        _auswahl = treffer?.Model is GeometryModel3D gm && _zuordnung.TryGetValue(gm, out var s) ? s : null;
        Aktualisiere();
    }

    private void Zoom_Click(object sender, RoutedEventArgs e) => Viewport.ZoomExtents();

    // ---------- Datei ----------

    private bool VerwerfenOk()
    {
        if (!_geaendert) return true;
        var r = MessageBox.Show("Änderungen speichern?", "Holzwerk", MessageBoxButton.YesNoCancel, MessageBoxImage.Question);
        if (r == MessageBoxResult.Cancel) return false;
        return r == MessageBoxResult.No || Speichern(false);
    }

    private bool Speichern(bool neuerPfad)
    {
        ProjektDaten_LostFocus(this, new RoutedEventArgs());
        if (neuerPfad || _pfad is null)
        {
            var dlg = new SaveFileDialog
            {
                Filter = $"Holzwerk-Projekt (*{ProjektDatei.Endung})|*{ProjektDatei.Endung}",
                FileName = _projekt.Name + ProjektDatei.Endung,
            };
            if (dlg.ShowDialog(this) != true) return false;
            _pfad = dlg.FileName;
        }
        ProjektDatei.Speichern(_projekt, _pfad);
        _geaendert = false;
        Titel();
        Status.Text = $"Gespeichert: {_pfad}";
        return true;
    }

    private void Neu_Click(object sender, RoutedEventArgs e)
    {
        if (VerwerfenOk()) NeuesProjekt();
    }

    private void Oeffnen_Click(object sender, RoutedEventArgs e)
    {
        if (!VerwerfenOk()) return;
        var dlg = new OpenFileDialog { Filter = $"Holzwerk-Projekt (*{ProjektDatei.Endung})|*{ProjektDatei.Endung}|Alle Dateien|*.*" };
        if (dlg.ShowDialog(this) != true) return;
        _projekt = ProjektDatei.Laden(dlg.FileName);
        _pfad = dlg.FileName;
        LadeInOberflaeche();
        _geaendert = false;
        Titel();
    }

    private void Speichern_Click(object sender, RoutedEventArgs e) => Speichern(false);
    private void SpeichernUnter_Click(object sender, RoutedEventArgs e) => Speichern(true);

    private void CsvExport_Click(object sender, RoutedEventArgs e)
    {
        var dlg = new SaveFileDialog { Filter = "CSV für Excel (*.csv)|*.csv", FileName = $"Holzliste {_projekt.Name}.csv" };
        if (dlg.ShowDialog(this) != true) return;
        // UTF-8 mit BOM, damit Excel die Umlaute richtig zeigt
        File.WriteAllText(dlg.FileName, Holzliste.AlsCsv(_liste), new System.Text.UTF8Encoding(true));
        Status.Text = $"Holzliste exportiert: {dlg.FileName}";
    }

    private void Beenden_Click(object sender, RoutedEventArgs e) => Close();
}
