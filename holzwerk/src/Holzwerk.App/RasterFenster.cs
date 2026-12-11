using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Input;
using System.Windows.Media;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.App;

/// <summary>Kleines Fenster über der Statusleiste: Raster der aktiven Zeichnung einstellen. Wirkt sofort.</summary>
public sealed class RasterFenster : Popup
{
    private readonly Editor _editor;
    private bool _laedt;

    private readonly CheckBox _anzeigen = new() { Content = "Raster anzeigen (F7)" };
    private readonly CheckBox _fangen = new() { Content = "Auf Raster fangen (F9)" };
    private readonly CheckBox _nah = new() { Content = "nur in der Nähe eines Rasterpunkts" };
    private readonly TextBox _x = new();
    private readonly TextBox _y = new() { ToolTip = "leer = wie x" };
    private readonly TextBox _haupt = new() { ToolTip = "1 = keine Hauptlinien" };
    private readonly TextBox _winkel = new();
    private readonly ComboBox _bild = new() { ItemsSource = Enum.GetValues<RasterBild>() };
    private readonly ComboBox _kraft = new() { ItemsSource = new[] { "schwach", "mittel", "kräftig" } };
    private readonly TextBlock _ursprung = new() { VerticalAlignment = VerticalAlignment.Center };

    private static readonly (string Name, double Abstand, int Haupt)[] Vorlagen =
    [
        ("Detail 10/100", 10, 10), ("50/500", 50, 10), ("Plan 100/1000", 100, 10), ("Baumaß 125/1000", 125, 8), ("Holzrahmen 625/1250", 625, 2),
    ];

    public RasterFenster(Editor editor, UIElement ziel)
    {
        _editor = editor;
        PlacementTarget = ziel;
        Placement = PlacementMode.Top;
        StaysOpen = false;
        AllowsTransparency = true;

        var p = new StackPanel { Width = 290, Margin = new Thickness(12) };
        p.Children.Add(new TextBlock { Text = "Raster dieser Zeichnung", FontWeight = FontWeights.Bold, Margin = new Thickness(0, 0, 0, 6) });
        p.Children.Add(_anzeigen);
        p.Children.Add(_fangen);
        _nah.Margin = new Thickness(20, 2, 0, 2);
        p.Children.Add(_nah);

        var vorlagen = new WrapPanel { Margin = new Thickness(0, 8, 0, 4) };
        foreach (var v in Vorlagen)
            vorlagen.Children.Add(Knopf(v.Name, () => Aendere(r => { r.X = v.Abstand; r.Y = 0; r.HauptJede = v.Haupt; r.Anzeigen = true; })));
        p.Children.Add(vorlagen);

        p.Children.Add(Feld("Abstand x (mm)", _x));
        p.Children.Add(Feld("Abstand y (mm)", _y));
        p.Children.Add(Feld("Hauptlinie alle", _haupt));
        p.Children.Add(Feld("Darstellung", _bild));
        p.Children.Add(Feld("Kräftigkeit", _kraft));
        p.Children.Add(Feld("Drehung (Grad)", _winkel));
        p.Children.Add(Reihe(
            Knopf("an Linie ausrichten", () => Starte(true)),
            Knopf("gerade", () => Aendere(r => r.WinkelGrad = 0))));
        p.Children.Add(Feld("Nullpunkt", _ursprung));
        p.Children.Add(Reihe(
            Knopf("anklicken", () => Starte(false)),
            Knopf("zurück auf 0/0", () => Aendere(r => r.Ursprung = Vec2.Null))));

        Child = new Border { Background = Brushes.White, BorderBrush = Brushes.Gray, BorderThickness = new Thickness(1), Child = p };

        _anzeigen.Click += (_, _) => Aendere(r => r.Anzeigen = _anzeigen.IsChecked == true);
        _fangen.Click += (_, _) => Aendere(r => r.Fangen = _fangen.IsChecked == true);
        _nah.Click += (_, _) => Aendere(r => r.NurInDerNaehe = _nah.IsChecked == true);
        _bild.SelectionChanged += (_, _) => Aendere(r => r.Bild = _bild.SelectedItem is RasterBild b ? b : r.Bild);
        _kraft.SelectionChanged += (_, _) => Aendere(r => r.Kraft = Math.Max(0, _kraft.SelectedIndex));
        Zahl(_x, (r, v) => r.X = v, 0.1, 10000);
        Zahl(_y, (r, v) => r.Y = v, 0.1, 10000, leer: r => r.Y = 0);
        Zahl(_haupt, (r, v) => r.HauptJede = (int)Math.Round(v), 1, 100);
        Zahl(_winkel, (r, v) => r.WinkelGrad = v, -90, 90);
        Child.PreviewKeyDown += (_, e) => { if (e.Key == Key.Escape) { IsOpen = false; e.Handled = true; } };
        Opened += (_, _) => Lade();
    }

    private static FrameworkElement Feld(string name, FrameworkElement feld)
    {
        var g = new Grid { Margin = new Thickness(0, 2, 0, 2) };
        g.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(120) });
        g.ColumnDefinitions.Add(new ColumnDefinition());
        Grid.SetColumn(feld, 1);
        g.Children.Add(new TextBlock { Text = name, VerticalAlignment = VerticalAlignment.Center });
        g.Children.Add(feld);
        return g;
    }

    private static WrapPanel Reihe(params UIElement[] teile)
    {
        var w = new WrapPanel { Margin = new Thickness(120, 0, 0, 4) };
        foreach (var t in teile) w.Children.Add(t);
        return w;
    }

    private static Button Knopf(string text, Action aktion)
    {
        var b = new Button { Content = text, Margin = new Thickness(0, 2, 4, 2), Padding = new Thickness(6, 2, 6, 2) };
        b.Click += (_, _) => aktion();
        return b;
    }

    private void Zahl(TextBox tb, Action<RasterEinstellung, double> setze, double min, double max, Action<RasterEinstellung>? leer = null)
    {
        void Uebernehmen()
        {
            if (_laedt || tb.Text == tb.Tag as string) return; // nichts geändert
            if (leer is not null && tb.Text.Trim().Length == 0) Aendere(leer);
            else if (Ausdruck.Versuche(tb.Text, out var v) && v >= min && v <= max) Aendere(r => setze(r, v));
            else Lade(); // ungültig: alten Wert wieder zeigen
        }
        tb.LostKeyboardFocus += (_, _) => Uebernehmen();
        tb.KeyDown += (_, e) => { if (e.Key == Key.Enter) { Uebernehmen(); e.Handled = true; } };
    }

    private void Lade()
    {
        _laedt = true;
        var r = _editor.Zeichnung.Raster;
        _anzeigen.IsChecked = r.Anzeigen;
        _fangen.IsChecked = r.Fangen;
        _nah.IsChecked = r.NurInDerNaehe;
        _nah.IsEnabled = r.Fangen;
        _x.Text = Editor.Zahl(r.SchrittX);
        _y.Text = r.Y > 0 ? Editor.Zahl(r.Y) : "";
        _haupt.Text = r.HauptJede.ToString();
        _winkel.Text = Editor.Zahl(r.WinkelGrad);
        foreach (var tb in new[] { _x, _y, _haupt, _winkel }) tb.Tag = tb.Text;
        _bild.SelectedItem = r.Bild;
        _kraft.SelectedIndex = Math.Clamp(r.Kraft, 0, 2);
        _ursprung.Text = $"{Editor.Zahl(r.Ursprung.X)} / {Editor.Zahl(r.Ursprung.Y)}";
        _laedt = false;
    }

    private void Aendere(Action<RasterEinstellung> a)
    {
        if (_laedt) return;
        a(_editor.Zeichnung.Raster);
        Lade();
        _editor.RasterGeaendert();
    }

    private void Starte(bool ausrichten)
    {
        IsOpen = false;
        _editor.Starte(new RasterWerkzeug(ausrichten));
    }
}
