using System.Collections.ObjectModel;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Data;
using System.Windows.Media;
using System.Windows.Threading;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.App;

/// <summary>Schichtaufbau zusammenstellen, mit Vorlagen und Vorschau.</summary>
public static class AufbauDialog
{
    /// <summary>Zeile der Schichtentabelle; Zahlen als Text, damit Komma und Rechnen (z. B. 2*12,5) gehen.</summary>
    private sealed class SchichtZeile
    {
        public string Name { get; set; } = "";
        public string Dicke { get; set; } = "0";
        public string Fuellung { get; set; } = KeineFuellung;
        public string Holz { get; set; } = "";
    }

    private const string KeineFuellung = "–";

    private static readonly (string Text, Muster? Wert)[] Fuellungen =
    [
        (KeineFuellung, null), ("Dämmung weich", Muster.Daemmung), ("Dämmplatte", Muster.Kreuz), ("Holz längs", Muster.Laengsholz),
        ("Holzwerkstoff", Muster.Diagonal), ("Hirnholz", Muster.Hirnholz), ("Beton, Estrich", Muster.Beton), ("Erdreich", Muster.Erdreich), ("Voll", Muster.Voll),
    ];

    private static SchichtZeile AlsZeile(Schicht s) => new()
    {
        Name = s.Name, Dicke = Editor.Zahl(s.Dicke), Fuellung = Fuellungen.First(f => f.Wert == s.Muster).Text,
        Holz = s.HolzBreite > 0 ? $"{Editor.Zahl(s.HolzBreite)}/{Editor.Zahl(s.HolzAbstand)}" : "",
    };

    /// <summary>Null und eine Fehlermeldung, wenn die Zeile nicht stimmt.</summary>
    private static Schicht? AusZeile(SchichtZeile z, out string? fehler)
    {
        fehler = null;
        var s = new Schicht { Name = z.Name?.Trim() ?? "", Muster = Fuellungen.FirstOrDefault(f => f.Text == z.Fuellung).Wert };
        if (!Ausdruck.Versuche(z.Dicke ?? "", out var d) || d < 0 || d > 5000)
        {
            fehler = $"Schicht „{s.Name}“: Die Dicke muss eine Zahl von 0 bis 5000 sein.";
            return null;
        }
        s.Dicke = d;
        if (string.IsNullOrWhiteSpace(z.Holz)) return s;
        var teile = z.Holz.Split('/');
        if (teile.Length != 2 || !Ausdruck.Versuche(teile[0], out var b) || !Ausdruck.Versuche(teile[1], out var e) || b <= 0 || e <= b)
        {
            fehler = $"Schicht „{s.Name}“: Hölzer als Breite/Achsabstand eingeben, z. B. 60/625.";
            return null;
        }
        s.HolzBreite = b;
        s.HolzAbstand = e;
        return s;
    }

    /// <summary>Rückgabe null = abgebrochen.</summary>
    public static Aufbau? Zeige(Window? owner, Aufbau? start, Projekt projekt)
    {
        // Eigene Aufbauten aus dem Projekt stehen vor den mitgelieferten Vorlagen
        var vorlagen = projekt.Zeichnungen.SelectMany(z => z.Elemente).OfType<Aufbau>().DistinctBy(a => a.Name)
            .Select(a => (Titel: $"{(a.Name.Length > 0 ? a.Name : "ohne Namen")} (aus diesem Projekt)", Aufbau: a))
            .Concat(Aufbau.Vorlagen().Select(a => (Titel: a.Name, Aufbau: a))).ToList();
        var basis = start ?? Aufbau.Vorlagen()[0];
        var zeilen = new ObservableCollection<SchichtZeile>(basis.Schichten.Select(AlsZeile));

        var wahl = new ComboBox();
        foreach (var v in vorlagen) wahl.Items.Add(v.Titel);
        var name = new TextBox { Text = basis.Name };
        var kopf = new Grid { Margin = new Thickness(0, 0, 0, 8) };
        kopf.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(150) });
        kopf.ColumnDefinitions.Add(new ColumnDefinition());
        void Kopfzeile(string text, FrameworkElement feld)
        {
            var zeile = kopf.RowDefinitions.Count;
            kopf.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            var l = new TextBlock { Text = text, VerticalAlignment = VerticalAlignment.Center };
            feld.Margin = new Thickness(0, 2, 0, 2);
            Grid.SetRow(l, zeile);
            Grid.SetRow(feld, zeile);
            Grid.SetColumn(feld, 1);
            kopf.Children.Add(l);
            kopf.Children.Add(feld);
        }
        Kopfzeile("Vorlage übernehmen", wahl);
        Kopfzeile("Name des Aufbaus", name);

        static Binding Bindung(string pfad) => new(pfad) { UpdateSourceTrigger = UpdateSourceTrigger.PropertyChanged };
        var tabelle = new DataGrid
        {
            ItemsSource = zeilen, AutoGenerateColumns = false, CanUserAddRows = false, CanUserSortColumns = false, CanUserDeleteRows = false,
            SelectionMode = DataGridSelectionMode.Single, HeadersVisibility = DataGridHeadersVisibility.Column, Height = 190,
        };
        tabelle.Columns.Add(new DataGridTextColumn { Header = "Schicht (von innen nach außen)", Binding = Bindung(nameof(SchichtZeile.Name)), Width = new DataGridLength(1, DataGridLengthUnitType.Star) });
        tabelle.Columns.Add(new DataGridTextColumn { Header = "Dicke mm", Binding = Bindung(nameof(SchichtZeile.Dicke)), Width = 75 });
        tabelle.Columns.Add(new DataGridComboBoxColumn { Header = "Füllung", SelectedItemBinding = Bindung(nameof(SchichtZeile.Fuellung)), ItemsSource = Fuellungen.Select(f => f.Text).ToList(), Width = 120 });
        tabelle.Columns.Add(new DataGridTextColumn { Header = "Hölzer b/Abstand", Binding = Bindung(nameof(SchichtZeile.Holz)), Width = 115 });

        var vorschauZ = Zeichnung.Detail("Vorschau");
        var vorschauP = new Projekt();
        vorschauP.Zeichnungen.Add(vorschauZ);
        var vorschau = new Zeichenflaeche { Height = 220, IsHitTestVisible = false, Focusable = false, Editor = new Editor(vorschauP) };
        var info = new TextBlock { Margin = new Thickness(0, 4, 0, 4), FontWeight = FontWeights.SemiBold, TextWrapping = TextWrapping.Wrap };
        var mitText = new CheckBox { Content = "Schichten beschriften", IsChecked = basis.MitText, Margin = new Thickness(0, 0, 16, 0) };
        var mitMass = new CheckBox { Content = "Gesamtdicke bemaßen", IsChecked = basis.MitMass };

        Aufbau? Lies(out string? fehler)
        {
            fehler = null;
            var a = new Aufbau { Name = name.Text.Trim(), MitText = mitText.IsChecked == true, MitMass = mitMass.IsChecked == true, Rechts = basis.Rechts };
            foreach (var z in zeilen)
            {
                if (AusZeile(z, out fehler) is not { } s) return null;
                a.Schichten.Add(s);
            }
            if (a.Gesamtdicke > 0) return a;
            fehler = "Der Aufbau braucht mindestens eine Schicht mit einer Dicke.";
            return null;
        }
        void Melde(string? fehler, string sonst)
        {
            info.Text = fehler ?? sonst;
            info.Foreground = fehler is null ? Brushes.Black : Brushes.Firebrick;
        }
        void Neu()
        {
            var a = Lies(out var fehler);
            Melde(fehler, $"Gesamtdicke {Editor.Zahl(a?.Gesamtdicke ?? 0)} mm");
            if (a is null) return;
            a.Rechts = false;
            a.B = new Vec2(1700, 0);
            vorschauZ.Elemente.Clear();
            vorschauZ.Elemente.Add(a);
            vorschau.AllesZeigen();
        }

        Button Knopf(string text, Action aktion)
        {
            var b = new Button { Content = text, Margin = new Thickness(0, 4, 6, 0), Padding = new Thickness(8, 2, 8, 2) };
            b.Click += (_, _) => { tabelle.CommitEdit(DataGridEditingUnit.Row, true); aktion(); Neu(); };
            return b;
        }
        void Schiebe(int um)
        {
            var i = tabelle.SelectedIndex;
            if (i < 0 || i + um < 0 || i + um >= zeilen.Count) return;
            zeilen.Move(i, i + um);
            tabelle.SelectedIndex = i + um;
        }
        var knoepfe = new StackPanel { Orientation = Orientation.Horizontal };
        knoepfe.Children.Add(Knopf("+ Schicht", () =>
        {
            var i = tabelle.SelectedIndex < 0 ? zeilen.Count : tabelle.SelectedIndex + 1;
            zeilen.Insert(i, new SchichtZeile { Name = "Neue Schicht", Dicke = "20" });
            tabelle.SelectedIndex = i;
        }));
        knoepfe.Children.Add(Knopf("Löschen", () => { if (tabelle.SelectedIndex >= 0) zeilen.RemoveAt(tabelle.SelectedIndex); }));
        knoepfe.Children.Add(Knopf("▲ nach innen", () => Schiebe(-1)));
        knoepfe.Children.Add(Knopf("▼ nach außen", () => Schiebe(1)));
        knoepfe.Children.Add(Knopf("⇅ umkehren", () =>
        {
            for (var i = 1; i < zeilen.Count; i++) zeilen.Move(i, 0);
        }));

        wahl.SelectionChanged += (_, _) =>
        {
            if (wahl.SelectedIndex < 0) return;
            tabelle.CommitEdit(DataGridEditingUnit.Row, true);
            var v = vorlagen[wahl.SelectedIndex].Aufbau;
            name.Text = v.Name;
            zeilen.Clear();
            foreach (var s in v.Schichten) zeilen.Add(AlsZeile(s));
            Neu();
        };
        tabelle.CellEditEnding += (_, _) => tabelle.Dispatcher.BeginInvoke(Neu, DispatcherPriority.Background);
        name.TextChanged += (_, _) => Neu();
        mitText.Click += (_, _) => Neu();
        mitMass.Click += (_, _) => Neu();

        var haken = new StackPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 8, 0, 4) };
        haken.Children.Add(mitText);
        haken.Children.Add(mitMass);
        var panel = new StackPanel();
        panel.Children.Add(kopf);
        panel.Children.Add(tabelle);
        panel.Children.Add(knoepfe);
        panel.Children.Add(new TextBlock
        {
            Text = "Dicke 0 = Folie oder Bahn. Hölzer: Breite/Achsabstand, z. B. 60/625 für Ständer. Bei Decken: von unten nach oben.",
            Foreground = Brushes.Gray, Margin = new Thickness(0, 6, 0, 0), TextWrapping = TextWrapping.Wrap,
        });
        panel.Children.Add(haken);
        panel.Children.Add(info);
        panel.Children.Add(new Border { BorderBrush = Brushes.LightGray, BorderThickness = new Thickness(1), Child = vorschau });

        var w = Dialoge.Fenster(owner, "Schichtaufbau", panel, out _, 720);
        Aufbau? ergebnis = null;
        // Vor dem Schließen prüfen: bei einem Fehler bleibt der Dialog offen
        w.Closing += (_, e) =>
        {
            if (w.DialogResult != true) return;
            tabelle.CommitEdit(DataGridEditingUnit.Row, true);
            ergebnis = Lies(out var fehler);
            if (ergebnis is not null) return;
            e.Cancel = true;
            Melde(fehler, "");
        };
        w.Loaded += (_, _) => Neu();
        return w.ShowDialog() == true ? ergebnis : null;
    }
}
