using System.Windows;
using System.Windows.Controls;
using Holzwerk.Core.Export;
using Holzwerk.Core.Modell;

namespace Holzwerk.App;

/// <summary>Kleine Dialoge, ohne XAML gebaut.</summary>
public static class Dialoge
{
    internal static Window Fenster(Window? owner, string titel, UIElement inhalt, out Button ok, double breite = 420)
    {
        var w = new Window
        {
            Title = titel, Owner = owner, Width = breite, SizeToContent = SizeToContent.Height,
            WindowStartupLocation = WindowStartupLocation.CenterOwner, ResizeMode = ResizeMode.NoResize, ShowInTaskbar = false,
        };
        ok = new Button { Content = "OK", IsDefault = true, MinWidth = 80, Margin = new Thickness(0, 0, 8, 0), Padding = new Thickness(8, 3, 8, 3) };
        var abbr = new Button { Content = "Abbrechen", IsCancel = true, MinWidth = 80, Padding = new Thickness(8, 3, 8, 3) };
        var knoepfe = new StackPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Right, Margin = new Thickness(0, 12, 0, 0) };
        knoepfe.Children.Add(ok);
        knoepfe.Children.Add(abbr);
        var dock = new StackPanel { Margin = new Thickness(12) };
        dock.Children.Add(inhalt);
        dock.Children.Add(knoepfe);
        w.Content = dock;
        var fenster = w;
        ok.Click += (_, _) => fenster.DialogResult = true;
        return w;
    }

    /// <summary>Mehrzeiliger Text (Enter = neue Zeile, Strg+Enter oder OK = fertig).</summary>
    public static string? Text(Window? owner, string titel, string vorgabe = "")
    {
        var tb = new TextBox
        {
            Text = vorgabe, AcceptsReturn = true, TextWrapping = TextWrapping.Wrap, MinHeight = 70, FontSize = 14,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
        };
        var panel = new StackPanel();
        panel.Children.Add(new TextBlock { Text = "Text (Enter = neue Zeile, Strg+Enter = fertig):", Margin = new Thickness(0, 0, 0, 4) });
        panel.Children.Add(tb);
        var w = Fenster(owner, titel, panel, out _);
        tb.KeyDown += (_, e) =>
        {
            if (e.Key == System.Windows.Input.Key.Enter && (System.Windows.Input.Keyboard.Modifiers & System.Windows.Input.ModifierKeys.Control) != 0)
            {
                w.DialogResult = true;
                e.Handled = true;
            }
        };
        w.Loaded += (_, _) => { tb.Focus(); tb.SelectAll(); };
        return w.ShowDialog() == true ? tb.Text.Replace("\r", "") : null;
    }

    public static string? Zeile(Window? owner, string titel, string frage, string vorgabe = "")
    {
        var tb = new TextBox { Text = vorgabe, FontSize = 14 };
        var panel = new StackPanel();
        panel.Children.Add(new TextBlock { Text = frage, Margin = new Thickness(0, 0, 0, 4) });
        panel.Children.Add(tb);
        var w = Fenster(owner, titel, panel, out _);
        w.Loaded += (_, _) => { tb.Focus(); tb.SelectAll(); };
        return w.ShowDialog() == true ? tb.Text : null;
    }

    /// <summary>Plan-Einstellungen und Plankopf. Rückgabe null = abgebrochen.</summary>
    public static PlanEinstellungen? Plan(Window? owner, Projekt p, string planinhalt, string titel = "Plan als PDF")
    {
        var grid = new Grid();
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(140) });
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        var zeile = 0;
        T Feld<T>(string name, T element) where T : FrameworkElement
        {
            grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            var l = new TextBlock { Text = name, Margin = new Thickness(0, 5, 8, 0) };
            Grid.SetRow(l, zeile);
            Grid.SetRow(element, zeile);
            Grid.SetColumn(element, 1);
            element.Margin = new Thickness(0, 2, 0, 2);
            grid.Children.Add(l);
            grid.Children.Add(element);
            zeile++;
            return element;
        }
        var format = Feld("Blattformat", new ComboBox { ItemsSource = Enum.GetValues<Blattformat>(), SelectedItem = Blattformat.A3 });
        var hoch = Feld("Ausrichtung", new CheckBox { Content = "Hochformat" });
        var kopf = Feld("Plankopf", new CheckBox { Content = "mit Plankopf", IsChecked = true });
        var inhalt = Feld("Planinhalt", new TextBox { Text = planinhalt });
        var k = p.Plankopf;
        var bv = Feld("Bauvorhaben", new TextBox { Text = string.IsNullOrWhiteSpace(k.Bauvorhaben) ? p.Name : k.Bauvorhaben });
        var ort = Feld("Bauort", new TextBox { Text = k.Bauort });
        var bh = Feld("Bauherr", new TextBox { Text = p.Bauherr });
        var ev = Feld("Entwurfsverfasser", new TextBox { Text = k.Entwurfsverfasser });
        var firma = Feld("Firma", new TextBox { Text = k.Firma });
        var gez = Feld("Gezeichnet", new TextBox { Text = k.Gezeichnet });
        var nr = Feld("Plan-Nr.", new TextBox { Text = k.PlanNummer });
        var idx = Feld("Index", new TextBox { Text = k.Index });

        var w = Fenster(owner, titel, grid, out _, 480);
        if (w.ShowDialog() != true) return null;
        k.Bauvorhaben = bv.Text;
        k.Bauort = ort.Text;
        p.Bauherr = bh.Text;
        k.Entwurfsverfasser = ev.Text;
        k.Firma = firma.Text;
        k.Gezeichnet = gez.Text;
        k.PlanNummer = nr.Text;
        k.Index = idx.Text;
        return new PlanEinstellungen
        {
            Format = (Blattformat)format.SelectedItem, Hochformat = hoch.IsChecked == true,
            MitPlankopf = kopf.IsChecked == true, Planinhalt = inhalt.Text,
        };
    }

    /// <summary>Angaben im Plankopf, die für alle Blätter gelten. Rückgabe false = abgebrochen.</summary>
    public static bool Plankopf(Window? owner, Projekt p)
    {
        var panel = new StackPanel();
        TextBox Feld(string name, string wert)
        {
            panel.Children.Add(new TextBlock { Text = name, Margin = new Thickness(0, 5, 0, 1) });
            var tb = new TextBox { Text = wert };
            panel.Children.Add(tb);
            return tb;
        }
        var k = p.Plankopf;
        var bv = Feld("Bauvorhaben", string.IsNullOrWhiteSpace(k.Bauvorhaben) ? p.Name : k.Bauvorhaben);
        var ort = Feld("Bauort", k.Bauort);
        var bh = Feld("Bauherr", p.Bauherr);
        var ev = Feld("Entwurfsverfasser", k.Entwurfsverfasser);
        var firma = Feld("Firma", k.Firma);
        var gez = Feld("Gezeichnet", k.Gezeichnet);
        if (Fenster(owner, "Plankopf", panel, out _).ShowDialog() != true) return false;
        k.Bauvorhaben = bv.Text;
        k.Bauort = ort.Text;
        p.Bauherr = bh.Text;
        k.Entwurfsverfasser = ev.Text;
        k.Firma = firma.Text;
        k.Gezeichnet = gez.Text;
        return true;
    }

    public sealed record DxfWahl(double Einheit, bool AlsUnterlage, bool ZumNullpunkt);

    /// <summary>Einstellungen für den DXF-Import mit Vorschau der Größe. Rückgabe null = abgebrochen.</summary>
    public static DxfWahl? DxfImport(Window? owner, string datei, Holzwerk.Core.Import.DxfInhalt inhalt, Holzwerk.Core.Zeichnen.Zeichnung z)
    {
        var r = inhalt.Ausdehnung(z);
        var vermutet = inhalt.VermuteteEinheit(z);
        (string Name, double Faktor)[] einheiten =
            [("Millimeter", 1), ("Zentimeter", 10), ("Dezimeter", 100), ("Meter", 1000), ("Zoll", 25.4), ("Fuß", 304.8)];

        var panel = new StackPanel();
        var ebenen = inhalt.Elemente.Select(e => e.Ebene).Distinct().Count();
        var info = $"{System.IO.Path.GetFileName(datei)}\n{inhalt.Elemente.Count} Elemente auf {ebenen} Ebenen";
        if (inhalt.Uebersprungen.Count > 0)
            info += "\nNicht übernommen: " + string.Join(", ", inhalt.Uebersprungen.Select(u => $"{u.Value} {u.Key}"));
        panel.Children.Add(new TextBlock { Text = info, TextWrapping = TextWrapping.Wrap, Margin = new Thickness(0, 0, 0, 10) });

        var zeile = new StackPanel { Orientation = Orientation.Horizontal };
        zeile.Children.Add(new TextBlock { Text = "Einheit der Datei: ", VerticalAlignment = VerticalAlignment.Center });
        var wahl = new ComboBox { MinWidth = 130 };
        foreach (var (name, _) in einheiten) wahl.Items.Add(name);
        var start = Array.FindIndex(einheiten, x => Math.Abs(x.Faktor - vermutet) < 1e-9);
        wahl.SelectedIndex = start < 0 ? 0 : start;
        zeile.Children.Add(wahl);
        zeile.Children.Add(new TextBlock
        {
            Text = inhalt.EinheitAusDatei is null ? "  (geschätzt)" : "  (aus der Datei)",
            Foreground = System.Windows.Media.Brushes.Gray, VerticalAlignment = VerticalAlignment.Center,
        });
        panel.Children.Add(zeile);

        var groesse = new TextBlock { Margin = new Thickness(0, 6, 0, 10), FontWeight = FontWeights.SemiBold, TextWrapping = TextWrapping.Wrap };
        panel.Children.Add(groesse);
        var unterlage = new CheckBox { Content = "Als Unterlage: grau und gesperrt (Fangen geht, Auswählen nicht)", IsChecked = true, Margin = new Thickness(0, 0, 0, 4) };
        var nullpunkt = new CheckBox { Content = "Zum Nullpunkt verschieben (linke untere Ecke auf 0;0)" };
        panel.Children.Add(unterlage);
        panel.Children.Add(nullpunkt);

        void Neu()
        {
            if (r.IstLeer) { groesse.Text = "Die Datei enthält keine Zeichnungselemente im Modellbereich."; return; }
            var f = einheiten[Math.Max(0, wahl.SelectedIndex)].Faktor;
            var b = (r.MaxX - r.MinX) * f / 1000;
            var h = (r.MaxY - r.MinY) * f / 1000;
            groesse.Text = $"Größe: {b:0.00} × {h:0.00} m – passt das zum Plan? Sonst Einheit ändern.";
            var weit = Math.Max(Math.Abs(r.MinX), Math.Abs(r.MinY)) * f > 1_000_000; // über 1 km vom Nullpunkt (Landeskoordinaten)
            if (weit) nullpunkt.IsChecked = true;
        }
        wahl.SelectionChanged += (_, _) => Neu();
        Neu();

        var w = Fenster(owner, "DXF als Unterlage einlesen", panel, out _, 480);
        if (w.ShowDialog() != true || r.IstLeer) return null;
        return new DxfWahl(einheiten[Math.Max(0, wahl.SelectedIndex)].Faktor, unterlage.IsChecked == true, nullpunkt.IsChecked == true);
    }
}
