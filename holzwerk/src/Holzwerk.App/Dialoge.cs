using System.Windows;
using System.Windows.Controls;
using Holzwerk.Core.Export;
using Holzwerk.Core.Modell;

namespace Holzwerk.App;

/// <summary>Kleine Dialoge, ohne XAML gebaut.</summary>
public static class Dialoge
{
    private static Window Fenster(Window? owner, string titel, UIElement inhalt, out Button ok, double breite = 420)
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
    public static PlanEinstellungen? Plan(Window? owner, Projekt p, string planinhalt)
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

        var w = Fenster(owner, "Plan als PDF", grid, out _, 480);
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
}
