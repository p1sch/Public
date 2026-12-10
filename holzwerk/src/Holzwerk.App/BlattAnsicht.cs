using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Threading;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;
using Microsoft.Win32;

namespace Holzwerk.App;

/// <summary>Vorschau eines Planblatts. Fenster anklicken und mit der Maus verschieben, Mausrad = Zoom.</summary>
public sealed class BlattFlaeche : FrameworkElement
{
    private const double K = WpfPlanZeichner.K;
    private Projekt? _projekt;
    private Blatt? _blatt;
    private DrawingGroup? _bild;
    private double _s = 1;          // Pixel je mm
    private Point _ursprung;        // linke obere Blattecke in Pixel
    private bool _eingepasst;
    private Point? _pan;
    private Point _panUrsprung;
    private Vec2? _zugStart;
    private Vec2 _zug;

    /// <summary>Id des ausgewählten Fensters.</summary>
    public Guid? Auswahl { get; set; }

    public event Action? AuswahlGeaendert;
    public event Action? Verschoben;
    public event Action? LoeschenGewuenscht;

    public BlattFlaeche()
    {
        Focusable = true;
        ClipToBounds = true;
        FocusVisualStyle = null;
    }

    public void Zeige(Projekt p, Blatt? b)
    {
        if (_blatt?.Id != b?.Id || _blatt?.Groesse() != b?.Groesse()) _eingepasst = false;
        _projekt = p;
        _blatt = b;
        _bild = null;
        InvalidateVisual();
    }

    public void Einpassen()
    {
        _eingepasst = false;
        InvalidateVisual();
    }

    private Vec2 ZuBlatt(Point p) => new((p.X - _ursprung.X) / _s, _blatt!.Groesse().h - (p.Y - _ursprung.Y) / _s);
    private Point ZuBild(Vec2 v) => new(_ursprung.X + v.X * _s, _ursprung.Y + (_blatt!.Groesse().h - v.Y) * _s);

    protected override void OnRenderSizeChanged(SizeChangedInfo info)
    {
        base.OnRenderSizeChanged(info);
        _eingepasst = false;
    }

    protected override void OnRender(DrawingContext dc)
    {
        dc.DrawRectangle(Brushes.Gainsboro, null, new Rect(0, 0, ActualWidth, ActualHeight));
        if (_projekt is null || _blatt is null || ActualWidth < 20 || ActualHeight < 20) return;
        var (b, h) = _blatt.Groesse();
        if (!_eingepasst)
        {
            _s = Math.Max(0.05, Math.Min((ActualWidth - 30) / b, (ActualHeight - 30) / h));
            _ursprung = new Point((ActualWidth - b * _s) / 2, (ActualHeight - h * _s) / 2);
            _eingepasst = true;
        }
        dc.DrawRectangle(Brushes.White, new Pen(Brushes.Gray, 1), new Rect(_ursprung.X, _ursprung.Y, b * _s, h * _s));
        _bild ??= WpfPlanZeichner.Bild(h, z => BlattPlan.Zeichne(z, _projekt, _blatt));
        dc.PushTransform(new MatrixTransform(_s / K, 0, 0, _s / K, _ursprung.X, _ursprung.Y));
        dc.DrawDrawing(_bild);
        dc.Pop();

        if (_blatt.Fenster.FirstOrDefault(f => f.Id == Auswahl) is { } sel && BlattPlan.Bereich(_projekt, sel) is { } r)
        {
            r = r.Erweitert(2);
            var rechteck = new Rect(ZuBild(new Vec2(r.MinX, r.MaxY) + _zug), ZuBild(new Vec2(r.MaxX, r.MinY) + _zug));
            dc.DrawRectangle(new SolidColorBrush(Color.FromArgb(0x18, 0x1E, 0x90, 0xFF)), new Pen(Brushes.DodgerBlue, 1.5), rechteck);
        }
    }

    protected override void OnMouseWheel(MouseWheelEventArgs e)
    {
        var p = e.GetPosition(this);
        var neu = Math.Clamp(_s * (e.Delta > 0 ? 1.25 : 0.8), 0.05, 60);
        // Punkt unter der Maus bleibt stehen
        _ursprung = new Point(p.X - (p.X - _ursprung.X) * neu / _s, p.Y - (p.Y - _ursprung.Y) * neu / _s);
        _s = neu;
        InvalidateVisual();
        e.Handled = true;
    }

    protected override void OnMouseDown(MouseButtonEventArgs e)
    {
        Focus();
        if (_projekt is null || _blatt is null) return;
        var p = e.GetPosition(this);
        if (e.ChangedButton == MouseButton.Middle)
        {
            _pan = p;
            _panUrsprung = _ursprung;
            CaptureMouse();
        }
        else if (e.ChangedButton == MouseButton.Left)
        {
            var f = BlattPlan.Treffer(_projekt, _blatt, ZuBlatt(p));
            Auswahl = f?.Id;
            AuswahlGeaendert?.Invoke();
            if (f is not null)
            {
                _zugStart = ZuBlatt(p);
                CaptureMouse();
            }
            InvalidateVisual();
        }
        e.Handled = true;
    }

    protected override void OnMouseMove(MouseEventArgs e)
    {
        var p = e.GetPosition(this);
        if (_pan is Point s)
        {
            _ursprung = _panUrsprung + (p - s);
            InvalidateVisual();
        }
        else if (_zugStart is Vec2 z && _blatt is not null)
        {
            var d = ZuBlatt(p) - z;
            _zug = new Vec2(Math.Round(d.X), Math.Round(d.Y)); // auf ganze mm
            InvalidateVisual();
        }
    }

    protected override void OnMouseUp(MouseButtonEventArgs e)
    {
        if (_pan is not null && e.ChangedButton == MouseButton.Middle)
        {
            _pan = null;
            ReleaseMouseCapture();
        }
        if (_zugStart is null || e.ChangedButton != MouseButton.Left) return;
        var zug = _zug;
        ReleaseMouseCapture(); // setzt den Zug zurück
        if (zug.Laenge > 0 && _blatt?.Fenster.FirstOrDefault(f => f.Id == Auswahl) is { } sel)
        {
            sel.Mitte += zug;
            Verschoben?.Invoke();
        }
    }

    protected override void OnLostMouseCapture(MouseEventArgs e)
    {
        base.OnLostMouseCapture(e);
        _zugStart = null;
        _zug = Vec2.Null;
        _pan = null;
        InvalidateVisual();
    }

    protected override void OnKeyDown(KeyEventArgs e)
    {
        if (e.Key == Key.Delete) { LoeschenGewuenscht?.Invoke(); e.Handled = true; }
        else if (e.Key == Key.Home) { Einpassen(); e.Handled = true; }
        else if (e.Key == Key.Escape) { Auswahl = null; AuswahlGeaendert?.Invoke(); InvalidateVisual(); e.Handled = true; }
        base.OnKeyDown(e);
    }
}

/// <summary>Reiter „Pläne“: Blätter zusammenstellen, drucken und als PDF ausgeben.</summary>
public sealed class BlattAnsicht : DockPanel
{
    private Editor? _editor;
    private Guid? _blattId;
    private bool _aktualisiere;

    private readonly BlattFlaeche _flaeche = new();
    private readonly ComboBox _blaetter = new() { MinWidth = 150 };
    private readonly TextBox _name = new();
    private readonly ComboBox _format = new() { ItemsSource = Enum.GetValues<Blattformat>() };
    private readonly CheckBox _hoch = new() { Content = "Hochformat" };
    private readonly CheckBox _kopf = new() { Content = "Plankopf" };
    private readonly TextBox _nummer = new();
    private readonly TextBox _index = new();
    private readonly ListBox _zeichnungen = new() { Height = 120, DisplayMemberPath = nameof(Zeichnung.Name) };
    private readonly StackPanel _blattFelder = new();
    private readonly StackPanel _fensterFelder = new();
    private readonly TextBlock _fensterName = new() { FontWeight = FontWeights.SemiBold, TextWrapping = TextWrapping.Wrap };
    private readonly ComboBox _massstab = new() { IsEditable = true };
    private readonly CheckBox _mitTitel = new() { Content = "Titel mit Maßstab darunter" };
    private readonly TextBox _titel = new();
    private readonly TextBlock _warnung = new() { Foreground = Brushes.Firebrick, TextWrapping = TextWrapping.Wrap, Margin = new Thickness(0, 10, 0, 0) };

    public BlattAnsicht()
    {
        var links = new StackPanel { Margin = new Thickness(8), Width = 250 };

        links.Children.Add(Ueberschrift("Blatt"));
        links.Children.Add(_blaetter);
        links.Children.Add(Zeile(Knopf("+ Neues Blatt", NeuesBlatt), Knopf("Blatt löschen", BlattLoeschen)));

        _blattFelder.Children.Add(Feld("Planinhalt", _name));
        _blattFelder.Children.Add(Feld("Format", _format));
        _blattFelder.Children.Add(Zeile(_hoch, _kopf));
        _blattFelder.Children.Add(Feld("Plan-Nr.", _nummer));
        _blattFelder.Children.Add(Feld("Index", _index));
        _blattFelder.Children.Add(Knopf("Plankopf ausfüllen …", PlankopfBearbeiten));

        _blattFelder.Children.Add(Ueberschrift("Zeichnungen"));
        _blattFelder.Children.Add(_zeichnungen);
        _blattFelder.Children.Add(Knopf("→ Auf das Blatt setzen", Einfuegen));

        _fensterFelder.Children.Add(Ueberschrift("Ausgewählte Zeichnung"));
        _fensterFelder.Children.Add(_fensterName);
        _fensterFelder.Children.Add(Feld("Maßstab 1:", _massstab));
        _fensterFelder.Children.Add(_mitTitel);
        _fensterFelder.Children.Add(Feld("Eigener Titel", _titel));
        _fensterFelder.Children.Add(Knopf("Vom Blatt nehmen (Entf)", FensterLoeschen));
        _blattFelder.Children.Add(_fensterFelder);

        _blattFelder.Children.Add(Ueberschrift("Ausgabe"));
        _blattFelder.Children.Add(Zeile(Knopf("🖨 Drucken …", Drucken), Knopf("PDF …", () => Pdf(false))));
        _blattFelder.Children.Add(Knopf("Alle Blätter als ein PDF …", () => Pdf(true)));
        _blattFelder.Children.Add(_warnung);
        links.Children.Add(_blattFelder);

        foreach (var m in new[] { 1, 5, 10, 20, 25, 50, 100, 200 }) _massstab.Items.Add(m.ToString());

        var rollen = new ScrollViewer { Content = links, VerticalScrollBarVisibility = ScrollBarVisibility.Auto };
        SetDock(rollen, Dock.Left);
        Children.Add(rollen);
        Children.Add(_flaeche);

        _blaetter.SelectionChanged += (_, _) =>
        {
            if (_aktualisiere || _blaetter.SelectedItem is not Eintrag e) return;
            _blattId = e.Id;
            _flaeche.Auswahl = null;
            Aktualisiere();
        };
        BeiEingabe(_name, () => Aendere(b => b.Name = _name.Text.Trim().Length > 0 ? _name.Text.Trim() : b.Name, "Blatt umbenannt"));
        BeiEingabe(_nummer, () => Aendere(b => b.PlanNummer = _nummer.Text.Trim(), "Plan-Nr. geändert"));
        BeiEingabe(_index, () => Aendere(b => b.Index = _index.Text.Trim(), "Index geändert"));
        BeiEingabe(_titel, () => AendereFenster(f => f.Titel = _titel.Text.Trim().Length > 0 ? _titel.Text.Trim() : null, "Titel geändert"));
        _format.SelectionChanged += (_, _) => Aendere(b => b.Format = _format.SelectedItem is Blattformat f ? f : b.Format, "Blattformat geändert");
        _hoch.Click += (_, _) => Aendere(b => b.Hochformat = _hoch.IsChecked == true, "Ausrichtung geändert");
        _kopf.Click += (_, _) => Aendere(b => b.MitPlankopf = _kopf.IsChecked == true, "Plankopf geändert");
        _mitTitel.Click += (_, _) => AendereFenster(f => f.MitTitel = _mitTitel.IsChecked == true, "Titel geändert");
        _massstab.LostKeyboardFocus += (_, _) => MassstabUebernehmen();
        _massstab.KeyDown += (_, e) => { if (e.Key == Key.Enter) MassstabUebernehmen(); };
        // Der Text der Auswahl steht erst nach dem Ereignis im Feld
        _massstab.SelectionChanged += (_, _) => { if (!_aktualisiere) Dispatcher.BeginInvoke(MassstabUebernehmen, DispatcherPriority.Input); };
        _zeichnungen.MouseDoubleClick += (_, _) => Einfuegen();
        _flaeche.AuswahlGeaendert += Aktualisiere;
        _flaeche.Verschoben += () => _editor?.Fertig("Zeichnung auf dem Blatt verschoben");
        _flaeche.LoeschenGewuenscht += FensterLoeschen;
    }

    private sealed record Eintrag(Guid Id, string Name)
    {
        public override string ToString() => Name;
    }

    public Editor? Editor
    {
        get => _editor;
        set
        {
            _editor = value;
            if (value is not null) value.Geaendert += () => { if (IsVisible) Aktualisiere(); };
            IsVisibleChanged += (_, _) => { if (IsVisible) Dispatcher.BeginInvoke(Aktualisiere); };
        }
    }

    private Projekt Projekt => _editor!.Projekt;

    /// <summary>Aktuelles Blatt, immer frisch aus dem Projekt (Rückgängig tauscht das ganze Projekt aus).</summary>
    private Blatt? Blatt => Projekt.Blaetter.FirstOrDefault(b => b.Id == _blattId) ?? Projekt.Blaetter.FirstOrDefault();

    private Ansichtsfenster? Fenster => Blatt?.Fenster.FirstOrDefault(f => f.Id == _flaeche.Auswahl);

    // ---------- Aufbau der Leiste ----------

    private static TextBlock Ueberschrift(string t) => new() { Text = t, FontWeight = FontWeights.Bold, Margin = new Thickness(0, 12, 0, 4) };

    private static FrameworkElement Feld(string name, FrameworkElement feld)
    {
        var g = new Grid { Margin = new Thickness(0, 3, 0, 3) };
        g.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(85) });
        g.ColumnDefinitions.Add(new ColumnDefinition());
        var l = new TextBlock { Text = name, VerticalAlignment = VerticalAlignment.Center };
        SetzeSpalte(feld);
        g.Children.Add(l);
        g.Children.Add(feld);
        return g;

        static void SetzeSpalte(UIElement e) => Grid.SetColumn(e, 1);
    }

    private static Button Knopf(string text, Action aktion)
    {
        var b = new Button { Content = text, Margin = new Thickness(0, 4, 6, 0), Padding = new Thickness(8, 3, 8, 3), HorizontalAlignment = HorizontalAlignment.Left };
        b.Click += (_, _) => aktion();
        return b;
    }

    private static WrapPanel Zeile(params FrameworkElement[] teile)
    {
        var p = new WrapPanel();
        foreach (var t in teile)
        {
            if (t is CheckBox) t.Margin = new Thickness(0, 4, 14, 4);
            p.Children.Add(t);
        }
        return p;
    }

    private static void BeiEingabe(TextBox tb, Action fertig)
    {
        tb.LostKeyboardFocus += (_, _) => fertig();
        tb.KeyDown += (_, e) => { if (e.Key == Key.Enter) fertig(); };
    }

    // ---------- Aktualisieren ----------

    public void Aktualisiere()
    {
        if (_editor is null || _aktualisiere) return;
        _aktualisiere = true;
        try
        {
            var blatt = Blatt;
            _blattId = blatt?.Id;
            var eintraege = Projekt.Blaetter.Select(b => new Eintrag(b.Id, b.Name)).ToList();
            _blaetter.ItemsSource = eintraege;
            _blaetter.SelectedItem = eintraege.FirstOrDefault(x => x.Id == _blattId);
            _blattFelder.Visibility = blatt is null ? Visibility.Collapsed : Visibility.Visible;

            var gewaehlt = (_zeichnungen.SelectedItem as Zeichnung)?.Id;
            _zeichnungen.ItemsSource = Projekt.Zeichnungen.ToList();
            _zeichnungen.SelectedItem = Projekt.Zeichnungen.FirstOrDefault(z => z.Id == gewaehlt) ?? Projekt.Zeichnungen.FirstOrDefault();
            if (blatt is not null)
            {
                _name.Text = blatt.Name;
                _format.SelectedItem = blatt.Format;
                _hoch.IsChecked = blatt.Hochformat;
                _kopf.IsChecked = blatt.MitPlankopf;
                _nummer.Text = blatt.PlanNummer;
                _index.Text = blatt.Index;
                _warnung.Text = string.Join("\n", BlattPlan.Pruefe(Projekt, blatt).Select(w => "⚠ " + w));
            }
            var f = Fenster;
            _fensterFelder.Visibility = f is null ? Visibility.Collapsed : Visibility.Visible;
            if (f is not null)
            {
                _fensterName.Text = Projekt.Zeichnungen.FirstOrDefault(z => z.Id == f.Zeichnung)?.Name ?? "";
                _massstab.Text = Editor.Zahl(f.Massstab);
                _mitTitel.IsChecked = f.MitTitel;
                _titel.Text = f.Titel ?? "";
            }
            _flaeche.Zeige(Projekt, blatt);
        }
        finally { _aktualisiere = false; }
    }

    // ---------- Änderungen ----------

    private void Aendere(Action<Blatt> a, string beschreibung)
    {
        if (_aktualisiere || _editor is null || Blatt is not { } b) return;
        MerkeWennGeaendert(() => a(b), beschreibung);
    }

    private void AendereFenster(Action<Ansichtsfenster> a, string beschreibung)
    {
        if (_aktualisiere || _editor is null || Fenster is not { } f) return;
        MerkeWennGeaendert(() => a(f), beschreibung);
    }

    /// <summary>Felder melden sich auch beim bloßen Verlassen: nur echte Änderungen zählen als Schritt.</summary>
    private void MerkeWennGeaendert(Action aendern, string beschreibung)
    {
        string Stand() => System.Text.Json.JsonSerializer.Serialize(Projekt.Blaetter);
        var vorher = Stand();
        aendern();
        if (Stand() != vorher) _editor!.Fertig(beschreibung);
    }

    private void MassstabUebernehmen()
    {
        if (_aktualisiere || Fenster is not { } f) return;
        var text = _massstab.Text.Trim();
        if (text.StartsWith("1:")) text = text[2..];
        if (Ausdruck.Versuche(text, out var m) && m is > 0 and <= 10000) AendereFenster(x => x.Massstab = m, $"Maßstab 1:{Editor.Zahl(m)}");
        else _massstab.Text = Editor.Zahl(f.Massstab);
    }

    private void NeuesBlatt()
    {
        if (_editor is null) return;
        var b = new Blatt { Name = $"Plan {Projekt.Blaetter.Count + 1}" };
        Projekt.Blaetter.Add(b);
        _blattId = b.Id;
        _flaeche.Auswahl = null;
        _editor.Fertig("Blatt angelegt");
    }

    private void BlattLoeschen()
    {
        if (_editor is null || Blatt is not { } b) return;
        if (MessageBox.Show(Window.GetWindow(this)!, $"Blatt „{b.Name}“ löschen? Die Zeichnungen selbst bleiben erhalten.", "Holzwerk",
                MessageBoxButton.YesNo, MessageBoxImage.Question) != MessageBoxResult.Yes) return;
        Projekt.Blaetter.Remove(b);
        _blattId = null;
        _editor.Fertig("Blatt gelöscht");
    }

    private void PlankopfBearbeiten()
    {
        if (_editor is not null && Dialoge.Plankopf(Window.GetWindow(this), Projekt)) _editor.Fertig("Plankopf geändert");
    }

    private void Einfuegen()
    {
        if (_editor is null || Blatt is not { } b || _zeichnungen.SelectedItem is not Zeichnung z) return;
        _flaeche.Auswahl = BlattPlan.Einfuegen(Projekt, b, z).Id;
        _editor.Fertig($"„{z.Name}“ auf das Blatt gesetzt");
    }

    private void FensterLoeschen()
    {
        if (_editor is null || Blatt is not { } b || Fenster is not { } f) return;
        b.Fenster.Remove(f);
        _flaeche.Auswahl = null;
        _editor.Fertig("Zeichnung vom Blatt genommen");
    }

    // ---------- Ausgabe ----------

    public void Drucken()
    {
        if (_editor is null || Blatt is not { } b) return;
        Druck.Drucke(Window.GetWindow(this)!, $"{Projekt.Name} - {b.Name}", b.Format, b.Hochformat, z => BlattPlan.Zeichne(z, Projekt, b));
    }

    public void Pdf(bool alle)
    {
        if (_editor is null || Blatt is not { } b) return;
        var dlg = new SaveFileDialog { Filter = "PDF (*.pdf)|*.pdf", FileName = Dateiname(alle ? $"{Projekt.Name} - Pläne.pdf" : $"{Projekt.Name} - {b.Name}.pdf") };
        if (dlg.ShowDialog(Window.GetWindow(this)) != true) return;
        try
        {
            File.WriteAllBytes(dlg.FileName, BlattPlan.AlsPdf(Projekt, alle ? Projekt.Blaetter : [b]));
            Process.Start(new ProcessStartInfo(dlg.FileName) { UseShellExecute = true });
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        {
            MessageBox.Show($"PDF konnte nicht geschrieben werden (ist sie noch geöffnet?):\n{ex.Message}", "Holzwerk");
        }
    }

    private static string Dateiname(string s) => string.Concat(s.Select(c => Path.GetInvalidFileNameChars().Contains(c) ? '-' : c));
}
