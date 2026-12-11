using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Media3D;
using System.Windows.Threading;
using HelixToolkit.Wpf;
using Holzwerk.Core.Assistenten;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Datei;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Listen;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;
using Microsoft.Win32;

namespace Holzwerk.App;

public partial class MainWindow : Window
{
    public static double[] Staerken { get; } = Ebene.Normstaerken;

    private static readonly CultureInfo De = CultureInfo.GetCultureInfo("de-DE");
    private const string NachEbene = "nach Ebene";

    private readonly Editor _editor;
    private string? _pfad;
    private int _gespeichertVersion;
    private int _autosaveVersion;
    private bool _aktualisiere;
    private readonly DispatcherTimer _autosave = new() { Interval = TimeSpan.FromSeconds(60) };

    // 3D-Vorschau
    private Stab? _auswahl3D;
    private Dictionary<GeometryModel3D, Stab> _zuordnung = [];
    private IReadOnlyList<HolzlistenZeile> _liste = [];

    private static string Wiederherstellungsdatei =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Holzwerk", "Wiederherstellung" + ProjektDatei.Endung);

    private Projekt Projekt => _editor.Projekt;

    public MainWindow()
    {
        InitializeComponent();

        MassArtWahl.ItemsSource = Enum.GetValues<MassArt>();
        MassArtWahl.SelectedItem = MassArt.Automatisch;
        TextAusrichtungWahl.ItemsSource = Enum.GetValues<TextAusrichtung>();
        TextAusrichtungWahl.SelectedItem = TextAusrichtung.Links;
        MusterWahl.ItemsSource = Enum.GetValues<Muster>();
        MusterWahl.SelectedItem = Muster.Diagonal;
        AuswahlMuster.ItemsSource = Enum.GetValues<Muster>();
        EinheitWahl.ItemsSource = Enum.GetValues<MassEinheit>();
        AuswahlLinientyp.ItemsSource = new object[] { NachEbene }.Concat(Enum.GetValues<Linientyp>().Cast<object>()).ToList();
        AuswahlStaerke.ItemsSource = new object[] { NachEbene }.Concat(Ebene.Normstaerken.Cast<object>()).ToList();

        var projekt = new Projekt();
        projekt.Zeichnungen.Add(Zeichnung.Detail("Detail 1"));
        _editor = new Editor(projekt);
        _editor.Geaendert += Aktualisiere;
        _editor.HinweisGeaendert += AktualisiereHinweis;
        _rasterFenster = new RasterFenster(_editor, RasterPfeil);
        RundeWahl.ItemsSource = new[] { "aus", "1", "5", "10", "50", "62,5", "100", "125" };
        RundeWahl.SelectedIndex = 0;
        Flaeche.MenueGewuenscht += ZeigeMenue;
        Flaeche.RasterTextGeaendert += () => RasterKnopf.Content = Flaeche.RasterText + " (F7)";
        Deactivated += (_, _) => _editor.FangPause = false;
        _editor.TextGewuenscht += TextEingeben;
        Flaeche.Editor = _editor;
        Blattansicht.Editor = _editor;
        Flaeche.MausBewegt += p => Koordinaten.Text = $"x {p.X,9:0.#}  y {p.Y,9:0.#}";
        Flaeche.TextDoppelklick += TextBearbeiten;
        Flaeche.RaumDoppelklick += RaumBearbeiten;
        Flaeche.AufbauDoppelklick += AufbauBearbeiten;

        _autosave.Tick += (_, _) => AutoSpeichern();
        _autosave.Start();
        Loaded += (_, _) => { Wiederherstellen(); Flaeche.Focus(); Flaeche.AllesZeigen(); };
        Closing += (_, e) =>
        {
            e.Cancel = !VerwerfenOk();
            if (!e.Cancel) LoescheWiederherstellung();
        };
        Aktualisiere();
    }

    private readonly RasterFenster _rasterFenster;
    private string? _letztesWerkzeug;

    private bool Ungespeichert => _editor.Version != _gespeichertVersion;

    // =================================================================== Oberfläche aktualisieren

    private void Aktualisiere()
    {
        if (_aktualisiere) return;
        _aktualisiere = true;
        try
        {
            var z = _editor.Zeichnung;
            Title = $"Holzwerk – {Projekt.Name}{(_pfad is null ? "" : $" ({Path.GetFileName(_pfad)})")}{(Ungespeichert ? " *" : "")}";

            // Werkzeugknöpfe
            var name = _editor.Werkzeug is null ? "Auswahl" : WerkzeugTag(_editor.Werkzeug);
            foreach (var tb in Werkzeugknoepfe()) tb.IsChecked = (string)tb.Tag == name;
            OptMass.Visibility = Sichtbar(_editor.Werkzeug is MassWerkzeug);
            OptText.Visibility = Sichtbar(_editor.Werkzeug is TextWerkzeug);
            OptSchraffur.Visibility = Sichtbar(_editor.Werkzeug is SchraffurWerkzeug);
            OptKantholz.Visibility = Sichtbar(_editor.Werkzeug is KantholzWerkzeug);
            OptParallele.Visibility = Sichtbar(_editor.Werkzeug is ParalleleWerkzeug);
            if (_editor.Werkzeug is ParalleleWerkzeug pw) ParalleleAbstand.Text = Editor.Zahl(pw.Abstand);
            if (_editor.Werkzeug is KantholzWerkzeug kw) KantholzWahl.Text = $"{Editor.Zahl(kw.Breite)}/{Editor.Zahl(kw.Hoehe)}";

            AktualisiereHinweis();

            MenuRueck.Header = _editor.Verlauf.NaechstesRueckgaengig is { } r ? $"_Rückgängig: {r}" : "_Rückgängig";
            MenuRueck.IsEnabled = _editor.Verlauf.KannRueckgaengig;
            MenuWieder.Header = _editor.Verlauf.NaechstesWiederholen is { } w ? $"_Wiederholen: {w}" : "_Wiederholen";
            MenuWieder.IsEnabled = _editor.Verlauf.KannWiederholen;

            FangKnopf.IsChecked = _editor.FangAn;
            OrthoKnopf.IsChecked = _editor.Ortho;
            RasterKnopf.IsChecked = z.Raster.Anzeigen;
            RasterfangKnopf.IsChecked = z.Raster.Fangen;

            // Zeichnungen
            if (!ReferenceEquals(ZeichnungListe.ItemsSource, Projekt.Zeichnungen) || ZeichnungListe.Items.Count != Projekt.Zeichnungen.Count)
                ZeichnungListe.ItemsSource = null;
            ZeichnungListe.ItemsSource = Projekt.Zeichnungen;
            ZeichnungListe.Items.Refresh();
            ZeichnungListe.SelectedItem = z;
            MassstabWahl.Text = z.Massstab.ToString("0.##", De);
            EinheitWahl.SelectedItem = z.Bemassung.Einheit;

            // Ebenen
            EbenenListe.ItemsSource = null;
            EbenenListe.ItemsSource = z.Ebenen;
            var namen = z.Ebenen.Select(e => e.Name).ToList();
            AktiveEbeneWahl.ItemsSource = namen;
            AktiveEbeneWahl.SelectedItem = _editor.AktiveEbene;
            AuswahlEbene.ItemsSource = namen;
            EbeneAuto.IsChecked = _editor.EbeneAutomatisch;

            AktualisiereEigenschaften();
        }
        finally { _aktualisiere = false; }
        Flaeche.ModellGeaendert();
    }

    /// <summary>Hinweiszeile und Meldung; läuft auch bei jeder Mausbewegung, daher nur das Nötigste.</summary>
    private void AktualisiereHinweis()
    {
        Hinweis.Text = _editor.Werkzeug?.Hinweis
            ?? "Auswahl: anklicken (Umschalt = hinzufügen), Rahmen nach rechts = ganz drin, nach links = berührt · Rechtsklick = Menü";
        Status.Text = _editor.Meldung ?? (_editor.Auswahl.Count > 0 ? $"{_editor.Auswahl.Count} ausgewählt" : "Bereit");
        Status.Foreground = _editor.Meldung is null ? Brushes.Black : Brushes.DarkRed;
    }

    private static Visibility Sichtbar(bool b) => b ? Visibility.Visible : Visibility.Collapsed;

    private IEnumerable<ToggleButton> Werkzeugknoepfe() =>
        ((Panel)WzAuswahl.Parent).Children.OfType<ToggleButton>().Where(t => t.Tag is string);

    private void AktualisiereEigenschaften()
    {
        var sel = _editor.Ausgewaehlt().ToList();
        EigenschaftenPanel.Visibility = Sichtbar(sel.Count > 0);
        if (sel.Count == 0) { AuswahlInfo.Text = "Nichts ausgewählt"; return; }

        AuswahlInfo.Text = sel.Count == 1 ? Info(sel[0]) : $"{sel.Count} Elemente: " +
            string.Join(", ", sel.GroupBy(Editor.Beschreibung).Select(g => $"{g.Count()} {g.Key}"));
        var ebenen = sel.Select(e => e.Ebene).Distinct().ToList();
        AuswahlEbene.SelectedItem = ebenen.Count == 1 ? ebenen[0] : null;
        var st = sel.Select(e => e.Strichstaerke).Distinct().ToList();
        AuswahlStaerke.SelectedItem = st.Count == 1 ? (st[0] is double d ? d : NachEbene) : null;
        var lt = sel.Select(e => e.Linientyp).Distinct().ToList();
        AuswahlLinientyp.SelectedItem = lt.Count == 1 ? (lt[0] is Linientyp l ? l : NachEbene) : null;

        TextEigenschaften.Visibility = Sichtbar(sel.Count == 1 && sel[0] is Text);
        SchraffurEigenschaften.Visibility = Sichtbar(sel.All(e => e is Schraffur));
        MassEigenschaften.Visibility = Sichtbar(sel.Count == 1 && sel[0] is Bemassung);
        if (sel.Count == 1 && sel[0] is Text t) { AuswahlText.Text = t.Inhalt; AuswahlTextHoehe.Text = Editor.Zahl(t.Hoehe); }
        if (sel.All(e => e is Schraffur) && sel[0] is Schraffur s) { AuswahlMuster.SelectedItem = s.Muster; AuswahlAbstand.Text = Editor.Zahl(s.Abstand); }
        if (sel.Count == 1 && sel[0] is Bemassung m) AuswahlMasstext.Text = m.TextUeberschreiben ?? "";
    }

    private string Info(Element e) => e switch
    {
        Linie l => $"Linie, Länge {Editor.Zahl(l.Laenge)} mm, Winkel {Editor.Zahl((l.B - l.A).Winkel * 180 / Math.PI)}°",
        Polylinie p => p.Geschlossen
            ? $"Polygon, Umfang {Editor.Zahl(p.Laenge)} mm, Fläche {p.Flaeche / 1e6:0.###} m²"
            : $"Polylinie, Länge {Editor.Zahl(p.Laenge)} mm",
        Kreis k => $"Kreis, r = {Editor.Zahl(k.Radius)} mm, Ø {Editor.Zahl(2 * k.Radius)} mm",
        Bogen b => $"Bogen, r = {Editor.Zahl(b.Radius)} mm",
        Text t => $"Text, Höhe {Editor.Zahl(t.Hoehe)} mm",
        Bemassung m => $"Maß {_editor.Zeichnung.MassText(m.Wert)} ({Editor.Zahl(m.Wert)} mm)",
        Schraffur s => $"Schraffur {s.Muster}, Fläche {s.Flaeche / 1e6:0.###} m²",
        _ => Editor.Beschreibung(e),
    };

    // =================================================================== Werkzeuge

    private static string WerkzeugTag(Werkzeug w) => w switch
    {
        LinienWerkzeug => "Linie",
        PolylinienWerkzeug => "Polylinie",
        RechteckWerkzeug => "Rechteck",
        KreisWerkzeug => "Kreis",
        BogenWerkzeug => "Bogen",
        MassWerkzeug => "Mass",
        TextWerkzeug => "Text",
        SchraffurWerkzeug => "Schraffur",
        KantholzWerkzeug => "Kantholz",
        VerschiebenWerkzeug { Kopieren: true } => "Kopieren",
        VerschiebenWerkzeug => "Verschieben",
        DrehenWerkzeug => "Drehen",
        SpiegelnWerkzeug => "Spiegeln",
        ParalleleWerkzeug => "Parallele",
        StutzenWerkzeug => "Stutzen",
        DehnenWerkzeug => "Dehnen",
        EckWerkzeug { Fase: true } => "Fase",
        EckWerkzeug => "Abrunden",
        RaumWerkzeug => "Raum",
        WandWerkzeug => "Wand",
        SymbolWerkzeug => "Symbol",
        AufbauWerkzeug => "Aufbau",
        MessenWerkzeug => "Messen",
        _ => "",
    };

    private Werkzeug? NeuesWerkzeug(string tag) => tag switch
    {
        "Linie" => new LinienWerkzeug(),
        "Polylinie" => new PolylinienWerkzeug(),
        "Rechteck" => new RechteckWerkzeug(),
        "Kreis" => new KreisWerkzeug(),
        "Bogen" => new BogenWerkzeug(),
        "Mass" => new MassWerkzeug { Art = MassArtWahl.SelectedItem is MassArt a ? a : MassArt.Automatisch },
        "Text" => Optionen(new TextWerkzeug()),
        "Schraffur" => Optionen(new SchraffurWerkzeug()),
        "Kantholz" => Optionen(new KantholzWerkzeug()),
        "Verschieben" => new VerschiebenWerkzeug(false),
        "Kopieren" => new VerschiebenWerkzeug(true),
        "Drehen" => new DrehenWerkzeug(Keyboard.Modifiers.HasFlag(ModifierKeys.Control)),
        "Spiegeln" => new SpiegelnWerkzeug(Keyboard.Modifiers.HasFlag(ModifierKeys.Control)),
        "Parallele" => Optionen(new ParalleleWerkzeug()),
        "Stutzen" => new StutzenWerkzeug(),
        "Dehnen" => new DehnenWerkzeug(),
        "Abrunden" => new EckWerkzeug(false),
        "Fase" => new EckWerkzeug(true),
        "Raum" => new RaumWerkzeug(),
        "Wand" => new WandWerkzeug(),
        _ when tag.StartsWith("Symbol:") && Enum.TryParse<SymbolArt>(tag[7..], out var art) => new SymbolWerkzeug(art),
        "Messen" => new MessenWerkzeug(),
        _ => null,
    };

    private T Optionen<T>(T w) where T : Werkzeug
    {
        switch (w)
        {
            case TextWerkzeug t:
                if (Zahl(TextHoeheWahl.Text) is double h && h > 0) t.Hoehe = h;
                if (TextAusrichtungWahl.SelectedItem is TextAusrichtung a) t.Ausrichtung = a;
                if (Zahl(TextWinkel.Text) is double tw) t.WinkelGrad = tw;
                break;
            case SchraffurWerkzeug s:
                if (MusterWahl.SelectedItem is Muster m) s.Muster = m;
                if (Zahl(SchraffurAbstand.Text) is double ab && ab > 0) s.Abstand = ab;
                s.WinkelGrad = Zahl(SchraffurWinkel.Text);
                break;
            case KantholzWerkzeug k:
                var teile = KantholzWahl.Text.Replace(';', '/').Replace('x', '/').Split('/');
                if (teile.Length == 2 && Zahl(teile[0]) is double b && Zahl(teile[1]) is double hh && b > 0 && hh > 0) { k.Breite = b; k.Hoehe = hh; }
                break;
            case ParalleleWerkzeug p:
                if (Zahl(ParalleleAbstand.Text) is double d && d > 0) p.Abstand = d;
                break;
        }
        return w;
    }

    private static double? Zahl(string? s) =>
        !string.IsNullOrWhiteSpace(s) && Ausdruck.Versuche(s, out var v) ? v : null;

    private void StarteWerkzeug(string tag)
    {
        if (tag == "Auswahl") { while (_editor.Werkzeug is not null) _editor.Abbrechen(); Aktualisiere(); return; }
        if (tag == "Symbol")
        {
            // Bibliothek als Menü am Knopf aufklappen; das Werkzeug startet erst mit der Auswahl
            WzSymbol.ContextMenu.PlacementTarget = WzSymbol;
            WzSymbol.ContextMenu.Placement = System.Windows.Controls.Primitives.PlacementMode.Bottom;
            WzSymbol.ContextMenu.IsOpen = true;
            Aktualisiere();
            return;
        }
        if (tag == "Aufbau")
        {
            if (AufbauDialog.Zeige(this, _letzterAufbau, Projekt) is { } neu)
            {
                _letzterAufbau = neu;
                _editor.Starte(new AufbauWerkzeug(neu));
            }
            Aktualisiere();
            Flaeche.Focus();
            return;
        }
        if (NeuesWerkzeug(tag) is { } w)
        {
            _letztesWerkzeug = tag;
            _editor.Starte(w);
        }
        Aktualisiere();
        Flaeche.Focus();
    }

    private void Werkzeug_Click(object sender, RoutedEventArgs e)
    {
        if (sender is ToggleButton { Tag: string tag }) StarteWerkzeug(tag);
    }

    private void SymbolWahl_Click(object sender, RoutedEventArgs e)
    {
        if (sender is MenuItem { Tag: string tag }) StarteWerkzeug(tag);
    }

    private void Option_Changed(object sender, RoutedEventArgs e)
    {
        if (_aktualisiere || _editor?.Werkzeug is null) return;
        switch (_editor.Werkzeug)
        {
            case MassWerkzeug m when MassArtWahl.SelectedItem is MassArt a: m.Art = a; break;
            case TextWerkzeug t: Optionen(t); break;
            case SchraffurWerkzeug s: Optionen(s); break;
            case KantholzWerkzeug k: Optionen(k); break;
            case ParalleleWerkzeug p: Optionen(p); break;
        }
        Aktualisiere();
    }

    private void TextEingeben(Vec2 p)
    {
        if (_editor.Werkzeug is RaumWerkzeug rw)
        {
            var name = Dialoge.Zeile(this, "Raum", "Name des Raums (z. B. Wohnen, Bad, Flur):", "");
            if (name is not null) rw.Benenne(name);
            Flaeche.Focus();
            return;
        }
        if (_editor.Werkzeug is not TextWerkzeug tw) return;
        var text = Dialoge.Text(this, "Text eingeben");
        if (text is not null) tw.Setze(p, text);
        Flaeche.Focus();
    }

    private void RaumBearbeiten(Raum r)
    {
        var name = Dialoge.Zeile(this, "Raum", "Name des Raums:", r.Name);
        if (name is null) return;
        var anteil = Dialoge.Zeile(this, "Raum", "Anrechnung zur Wohnfläche in % (100 = voll, 50 = Höhe 1–2 m, 25 = Balkon, 0 = unter 1 m):",
            Editor.Zahl(r.Faktor * 100));
        if (!string.IsNullOrWhiteSpace(name)) r.Name = name.Trim();
        if (anteil is not null && Zahl(anteil.Replace("%", "")) is double pz && pz is >= 0 and <= 100) r.Faktor = pz / 100;
        _editor.Fertig($"Raum „{r.Name}“ geändert");
    }

    private Aufbau? _letzterAufbau;

    private void AufbauBearbeiten(Aufbau a)
    {
        if (AufbauDialog.Zeige(this, a, Projekt) is not { } neu) return;
        a.Name = neu.Name;
        a.Schichten = neu.Schichten;
        a.MitText = neu.MitText;
        a.MitMass = neu.MitMass;
        _editor.Fertig("Schichtaufbau geändert");
        Flaeche.Focus();
    }

    private void Wohnflaeche_Click(object sender, RoutedEventArgs e)
    {
        var zeilen = Flaechen.Aufstellung(_editor.Zeichnung);
        if (zeilen.Count == 0)
        {
            MessageBox.Show(this, "In dieser Zeichnung gibt es noch keine Räume.\nWerkzeug „Raum“ (Taste G): in eine geschlossene Fläche klicken.",
                "Wohnfläche", MessageBoxButton.OK, MessageBoxImage.Information);
            return;
        }
        var text = Flaechen.AlsText(_editor.Zeichnung);
        var lesbar = string.Join("\n", text.TrimEnd().Split('\n').Select(z => string.Join("   ", z.TrimEnd('\r').Split('\t'))));
        var antwort = MessageBox.Show(this, lesbar + "\n\nIn die Zwischenablage kopieren (zum Einfügen in Excel)?",
            "Wohnfläche – " + _editor.Zeichnung.Name, MessageBoxButton.YesNo, MessageBoxImage.Information);
        if (antwort == MessageBoxResult.Yes) Clipboard.SetText(text);
    }

    private void TextBearbeiten(Text t)
    {
        var neu = Dialoge.Text(this, "Text bearbeiten", t.Inhalt);
        if (neu is null || neu == t.Inhalt) return;
        t.Inhalt = neu;
        _editor.Fertig("Text geändert");
    }

    // =================================================================== Tastatur

    private bool FokusInTextfeld => Keyboard.FocusedElement is TextBox or ComboBox || Keyboard.FocusedElement is FrameworkElement { TemplatedParent: ComboBox };

    private bool ZeichnenAktiv => Reiter.SelectedIndex == 0;

    private void Window_PreviewKeyDown(object sender, KeyEventArgs e)
    {
        var strg = Keyboard.Modifiers.HasFlag(ModifierKeys.Control);
        if (strg)
        {
            switch (e.Key)
            {
                case Key.Z: _editor.Rueckgaengig(); e.Handled = true; return;
                case Key.Y: _editor.Wiederholen(); e.Handled = true; return;
                case Key.S: Speichern(false); e.Handled = true; return;
                case Key.O: Oeffnen_Click(this, e); e.Handled = true; return;
                case Key.N: Neu_Click(this, e); e.Handled = true; return;
                case Key.P when Keyboard.Modifiers.HasFlag(ModifierKeys.Shift): Drucken_Click(this, e); e.Handled = true; return;
                case Key.P: PdfExport_Click(this, e); e.Handled = true; return;
                case Key.I: DxfImport_Click(this, e); e.Handled = true; return;
                case Key.A when !FokusInTextfeld && ZeichnenAktiv: _editor.AllesAuswaehlen(); e.Handled = true; return;
            }
        }
        if (!ZeichnenAktiv) return;
        switch (e.Key)
        {
            case Key.F3: _editor.FangAn = !_editor.FangAn; Aktualisiere(); e.Handled = true; return;
            case Key.F8: _editor.Ortho = !_editor.Ortho; Aktualisiere(); e.Handled = true; return;
            case Key.F7: RasterUmschalten(); e.Handled = true; return;
            case Key.F9: RasterfangUmschalten(); e.Handled = true; return;
            // Alt über der Zeichnung: Fang kurz aus (nicht ins Menü springen)
            case Key.System when e.SystemKey == Key.LeftAlt && (Flaeche.IsMouseOver || _editor.FangPause):
                if (!_editor.FangPause) { _editor.FangPause = true; Flaeche.FangNeu(); }
                e.Handled = true;
                return;
            case Key.Escape:
                Eingabe.Clear();
                _editor.Abbrechen();
                Flaeche.Focus();
                e.Handled = true;
                return;
        }
        if (FokusInTextfeld) return;
        switch (e.Key)
        {
            case Key.Delete: _editor.Loeschen(); e.Handled = true; return;
            case Key.Enter: _editor.Enter(); e.Handled = true; return;
            case Key.Home: Flaeche.AllesZeigen(); e.Handled = true; return;
            case Key.Space: Flaeche.Leertaste(true); e.Handled = true; return;
        }
        if (Keyboard.Modifiers != ModifierKeys.None) return;
        var tag = e.Key switch
        {
            Key.L => "Linie", Key.P => "Polylinie", Key.R => "Rechteck", Key.K => "Kreis", Key.B => "Bogen",
            Key.M => "Mass", Key.T => "Text", Key.H => "Schraffur", Key.Q => "Kantholz",
            Key.V => "Verschieben", Key.C => "Kopieren", Key.O => "Parallele", Key.X => "Stutzen", Key.D => "Dehnen", Key.A => "Abrunden", Key.F => "Fase", Key.G => "Raum", Key.W => "Wand", Key.Y => "Symbol", Key.U => "Aufbau",
            _ => null,
        };
        if (e.Key == Key.S && _editor.Werkzeug is PolylinienWerkzeug) { _editor.Eingabe("s"); e.Handled = true; return; }
        if (e.Key == Key.S && _editor.Werkzeug is AufbauWerkzeug) { _editor.Eingabe("s"); Aktualisiere(); e.Handled = true; return; }
        if (_editor.Werkzeug is SymbolWerkzeug)
        {
            // a = Anschlag, u = andere Seite; b/l/d/h/n/k beginnen eine Maßeingabe (z. B. b1010)
            if (e.Key is Key.A or Key.U) { _editor.Eingabe(e.Key.ToString().ToLowerInvariant()); Aktualisiere(); e.Handled = true; return; }
            if (e.Key is Key.B or Key.L or Key.D or Key.H or Key.N or Key.K)
            {
                Eingabe.Focus();
                Eingabe.Text = e.Key.ToString().ToLowerInvariant();
                Eingabe.CaretIndex = 1;
                e.Handled = true;
                return;
            }
        }
        if (_editor.Werkzeug is WandWerkzeug)
        {
            // Beim Wandzeichnen sind l/m/r/s Einstellungen, „d“ beginnt die Dicke (z. B. d175)
            if (e.Key is Key.L or Key.M or Key.R or Key.S) { _editor.Eingabe(e.Key.ToString().ToLowerInvariant()); Aktualisiere(); e.Handled = true; return; }
            if (e.Key == Key.D)
            {
                Eingabe.Focus();
                Eingabe.Text = "d";
                Eingabe.CaretIndex = 1;
                e.Handled = true;
                return;
            }
        }
        if (tag is not null) { StarteWerkzeug(tag); e.Handled = true; }
    }

    private void Window_PreviewKeyUp(object sender, KeyEventArgs e)
    {
        if (e.Key == Key.Space) Flaeche.Leertaste(false);
        if (_editor.FangPause && (e.Key == Key.LeftAlt || e.SystemKey == Key.LeftAlt))
        {
            _editor.FangPause = false;
            Flaeche.FangNeu();
            e.Handled = true;
        }
    }

    /// <summary>Zahlen, die auf der Zeichenfläche getippt werden, landen in der Eingabezeile.</summary>
    protected override void OnPreviewTextInput(TextCompositionEventArgs e)
    {
        base.OnPreviewTextInput(e);
        if (!ZeichnenAktiv || FokusInTextfeld || string.IsNullOrEmpty(e.Text)) return;
        var c = e.Text[0];
        if (char.IsDigit(c) || c is '-' or '#' or '@' or '(' or ',' or '.')
        {
            Eingabe.Focus();
            Eingabe.Text += e.Text;
            Eingabe.CaretIndex = Eingabe.Text.Length;
            e.Handled = true;
        }
    }

    private void Eingabe_KeyDown(object sender, KeyEventArgs e)
    {
        if (e.Key != Key.Enter) return;
        var text = Eingabe.Text.Trim();
        Eingabe.Clear();
        if (text.Length == 0) _editor.Enter();
        else _editor.Eingabe(text);
        Flaeche.Focus(); // Tasten (Entf, L, P …) sollen gleich wieder wirken
        e.Handled = true;
    }

    // =================================================================== Statuszeile

    private void FangKnopf_Click(object sender, RoutedEventArgs e) { _editor.FangAn = FangKnopf.IsChecked == true; Aktualisiere(); }
    private void OrthoKnopf_Click(object sender, RoutedEventArgs e) { _editor.Ortho = OrthoKnopf.IsChecked == true; Aktualisiere(); }
    private void RasterKnopf_Click(object sender, RoutedEventArgs e) => RasterUmschalten();

    private void RasterfangKnopf_Click(object sender, RoutedEventArgs e) => RasterfangUmschalten();

    private void RasterUmschalten()
    {
        var r = _editor.Zeichnung.Raster;
        r.Anzeigen = !r.Anzeigen;
        _editor.RasterGeaendert();
    }

    private void RasterfangUmschalten()
    {
        var r = _editor.Zeichnung.Raster;
        r.Fangen = !r.Fangen;
        _editor.RasterGeaendert();
    }

    private void RasterPfeil_Click(object sender, RoutedEventArgs e)
    {
        Reiter.SelectedIndex = 0;
        _rasterFenster.IsOpen = true;
        e.Handled = true;
    }

    private void RundeWahl_Changed(object sender, SelectionChangedEventArgs e)
    {
        _editor.RundeLaenge = Zahl(RundeWahl.SelectedItem as string) ?? 0; // „aus“ ist keine Zahl
        if (IsLoaded) Flaeche.Focus();
    }

    // =================================================================== Rechte Maustaste

    private void ZeigeMenue()
    {
        var m = new ContextMenu { PlacementTarget = Flaeche, Placement = PlacementMode.MousePoint };
        MenuItem Punkt(string text, Action aktion, string taste = "", bool an = true)
        {
            var p = new MenuItem { Header = text, InputGestureText = taste, IsEnabled = an };
            p.Click += (_, _) => aktion();
            m.Items.Add(p);
            return p;
        }
        void Strich() => m.Items.Add(new Separator());

        var sel = _editor.Ausgewaehlt().ToList();
        if (_editor.Werkzeug is { } w)
        {
            Punkt($"{w.Name} beenden", () =>
            {
                _editor.Abbrechen();
                if (_editor.Werkzeug is not null) _editor.Abbrechen();
            }, "Esc");
        }
        else if (sel.Count > 0)
        {
            if (sel.Count == 1)
                switch (sel[0])
                {
                    case Text t: Punkt("Text bearbeiten …", () => TextBearbeiten(t)); break;
                    case Raum r: Punkt("Raum bearbeiten …", () => RaumBearbeiten(r)); break;
                    case Aufbau a: Punkt("Schichtaufbau bearbeiten …", () => AufbauBearbeiten(a)); break;
                }
            Punkt("Verschieben", () => StarteWerkzeug("Verschieben"), "V");
            Punkt("Kopieren", () => StarteWerkzeug("Kopieren"), "C");
            Punkt("Drehen", () => StarteWerkzeug("Drehen"));
            Punkt("Spiegeln", () => StarteWerkzeug("Spiegeln"));
            if (sel.Any(x => x is Polylinie or Aufbau)) Punkt("Zerlegen", () => _editor.Zerlegen());
            if (sel.Any(x => x is Linie))
            {
                Strich();
                Punkt("Stutzen", () => StarteWerkzeug("Stutzen"), "X");
                Punkt("Dehnen", () => StarteWerkzeug("Dehnen"), "D");
                Punkt("Abrunden", () => StarteWerkzeug("Abrunden"), "A");
            }
            Strich();
            Punkt(sel.Count == 1 ? "Löschen" : $"{sel.Count} Elemente löschen", () => _editor.Loeschen(), "Entf");
        }
        else
        {
            if (_letztesWerkzeug is { } tag) Punkt($"Nochmal: {tag.Replace("Symbol:", "Symbol ").Replace("Mass", "Bemaßung")}", () => StarteWerkzeug(tag));
            Punkt("Alles auswählen", () => _editor.AllesAuswaehlen(), "Strg+A");
        }
        Strich();
        Punkt("Rückgängig", () => _editor.Rueckgaengig(), "Strg+Z", _editor.Verlauf.KannRueckgaengig);
        Punkt("Wiederholen", () => _editor.Wiederholen(), "Strg+Y", _editor.Verlauf.KannWiederholen);
        Strich();
        Punkt("Raster anzeigen", RasterUmschalten, "F7").IsChecked = _editor.Zeichnung.Raster.Anzeigen;
        Punkt("Auf Raster fangen", RasterfangUmschalten, "F9").IsChecked = _editor.Zeichnung.Raster.Fangen;
        Punkt("Raster einstellen …", () => _rasterFenster.IsOpen = true);
        Punkt("Alles zeigen", () => Flaeche.AllesZeigen(), "Pos1");
        m.IsOpen = true;
    }

    // =================================================================== Zeichnungen und Ebenen

    private void ZeichnungListe_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (_aktualisiere || ZeichnungListe.SelectedItem is not Zeichnung z || ReferenceEquals(z, _editor.Zeichnung)) return;
        _editor.Waehle(z);
        Flaeche.AllesZeigen();
    }

    private void NeuDetail_Click(object sender, RoutedEventArgs e)
    {
        _editor.NeueZeichnung(Zeichnung.Detail($"Detail {Projekt.Zeichnungen.Count + 1}"));
        Flaeche.AllesZeigen();
    }

    private void NeuPlan_Click(object sender, RoutedEventArgs e)
    {
        _editor.NeueZeichnung(Zeichnung.Eingabeplan($"Plan {Projekt.Zeichnungen.Count + 1}"));
        Flaeche.AllesZeigen();
    }

    private void Umbenennen_Click(object sender, RoutedEventArgs e)
    {
        var name = Dialoge.Zeile(this, "Zeichnung umbenennen", "Name:", _editor.Zeichnung.Name);
        if (string.IsNullOrWhiteSpace(name)) return;
        _editor.Zeichnung.Name = name.Trim();
        _editor.Fertig("Zeichnung umbenannt");
    }

    private void ZeichnungLoeschen_Click(object sender, RoutedEventArgs e)
    {
        var z = _editor.Zeichnung;
        if (Projekt.Zeichnungen.Count <= 1) { MessageBox.Show("Die letzte Zeichnung kann nicht gelöscht werden.", "Holzwerk"); return; }
        if (MessageBox.Show($"Zeichnung „{z.Name}“ löschen?", "Holzwerk", MessageBoxButton.YesNo, MessageBoxImage.Question) != MessageBoxResult.Yes) return;
        Projekt.Zeichnungen.Remove(z);
        foreach (var b in Projekt.Blaetter) b.Fenster.RemoveAll(f => f.Zeichnung == z.Id);
        _editor.Waehle(Projekt.Zeichnungen[0]);
        _editor.Fertig($"Zeichnung „{z.Name}“ gelöscht");
        Flaeche.AllesZeigen();
    }

    private void BeispielDetail_Click(object sender, RoutedEventArgs e)
    {
        _editor.NeueZeichnung(Beispiele.Wandaufbau());
        Flaeche.AllesZeigen();
    }

    private void BeispielGrundriss_Click(object sender, RoutedEventArgs e)
    {
        _editor.NeueZeichnung(Beispiele.Grundriss());
        Flaeche.AllesZeigen();
    }

    private void Massstab_Changed(object sender, RoutedEventArgs e)
    {
        if (_aktualisiere) return;
        var text = MassstabWahl.SelectedItem is ComboBoxItem { Content: string s } && e is SelectionChangedEventArgs ? s : MassstabWahl.Text;
        if (Zahl(text) is not double m || m <= 0 || Math.Abs(m - _editor.Zeichnung.Massstab) < 1e-9) return;
        _editor.Zeichnung.Massstab = m;
        _editor.Fertig($"Maßstab 1:{Editor.Zahl(m)}");
    }

    private void Einheit_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (_aktualisiere || EinheitWahl.SelectedItem is not MassEinheit me || me == _editor.Zeichnung.Bemassung.Einheit) return;
        _editor.Zeichnung.Bemassung.Einheit = me;
        _editor.Fertig("Maßeinheit geändert");
    }

    private void AktiveEbene_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (_aktualisiere || AktiveEbeneWahl.SelectedItem is not string s) return;
        _editor.AktiveEbene = s;
    }

    private void EbeneAuto_Click(object sender, RoutedEventArgs e) => _editor.EbeneAutomatisch = EbeneAuto.IsChecked == true;

    private void Ebene_Click(object sender, RoutedEventArgs e)
    {
        // Gesperrte/unsichtbare Elemente aus der Auswahl nehmen
        _editor.Auswahl.RemoveWhere(id => _editor.Zeichnung.Elemente.FirstOrDefault(x => x.Id == id) is { } el && !_editor.Zeichnung.Bearbeitbar(el));
        _editor.Fertig("Ebene geändert");
    }

    private void EbeneStaerke_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (_aktualisiere || e.AddedItems.Count == 0 || e.RemovedItems.Count == 0) return;
        _editor.Fertig("Strichstärke der Ebene geändert");
    }

    private static readonly (string name, string hex)[] Farben =
    [
        ("Schwarz", "#000000"), ("Grau", "#555555"), ("Hellgrau", "#A0A0A0"), ("Rot", "#C00000"), ("Orange", "#E07000"),
        ("Braun (Holz)", "#8B4513"), ("Ocker (Dämmung)", "#B8860B"), ("Grün", "#008000"), ("Türkis", "#00A0A0"), ("Blau", "#0000A0"), ("Violett", "#800080"),
    ];

    private void EbeneFarbe_Click(object sender, MouseButtonEventArgs e)
    {
        if (sender is not FrameworkElement { DataContext: Ebene ebene } fe) return;
        var menu = new ContextMenu();
        foreach (var (name, hex) in Farben)
        {
            var item = new MenuItem
            {
                Header = name,
                Icon = new Border { Width = 14, Height = 14, Background = (Brush)new BrushConverter().ConvertFromString(hex)! },
            };
            item.Click += (_, _) => { ebene.Farbe = hex; _editor.Fertig($"Farbe der Ebene {ebene.Name}"); };
            menu.Items.Add(item);
        }
        menu.PlacementTarget = fe;
        menu.IsOpen = true;
    }

    // =================================================================== Eigenschaften der Auswahl

    private void AendereAuswahl(Action<Element> a, string beschreibung)
    {
        if (_aktualisiere) return;
        var sel = _editor.Ausgewaehlt().ToList();
        if (sel.Count == 0) return;
        foreach (var e in sel) a(e);
        _editor.Fertig(beschreibung);
    }

    private void AuswahlEbene_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (AuswahlEbene.SelectedItem is string s) AendereAuswahl(el => el.Ebene = s, $"Auf Ebene {s}");
    }

    private void AuswahlStaerke_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (AuswahlStaerke.SelectedItem is null) return;
        var wert = AuswahlStaerke.SelectedItem as double?;
        AendereAuswahl(el => el.Strichstaerke = wert, "Strichstärke geändert");
    }

    private void AuswahlLinientyp_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (AuswahlLinientyp.SelectedItem is null) return;
        var wert = AuswahlLinientyp.SelectedItem as Linientyp?;
        AendereAuswahl(el => el.Linientyp = wert, "Linientyp geändert");
    }

    private void AuswahlText_LostFocus(object sender, RoutedEventArgs e) =>
        AendereAuswahl(el => { if (el is Text t && t.Inhalt != AuswahlText.Text) t.Inhalt = AuswahlText.Text.Replace("\r", ""); }, "Text geändert");

    private void AuswahlTextHoehe_LostFocus(object sender, RoutedEventArgs e)
    {
        if (Zahl(AuswahlTextHoehe.Text) is double h && h > 0) AendereAuswahl(el => { if (el is Text t) t.Hoehe = h; }, "Texthöhe geändert");
    }

    private void AuswahlMuster_Changed(object sender, SelectionChangedEventArgs e)
    {
        if (AuswahlMuster.SelectedItem is Muster m) AendereAuswahl(el => { if (el is Schraffur s) s.Muster = m; }, "Muster geändert");
    }

    private void AuswahlAbstand_LostFocus(object sender, RoutedEventArgs e)
    {
        if (Zahl(AuswahlAbstand.Text) is double a && a > 0) AendereAuswahl(el => { if (el is Schraffur s) s.Abstand = a; }, "Schraffurabstand geändert");
    }

    private void AuswahlMasstext_LostFocus(object sender, RoutedEventArgs e)
    {
        var t = AuswahlMasstext.Text.Trim();
        AendereAuswahl(el => { if (el is Bemassung m) m.TextUeberschreiben = t.Length == 0 ? null : t; }, "Maßtext geändert");
    }

    // =================================================================== Bearbeiten-Menü

    private void Rueckgaengig_Click(object sender, RoutedEventArgs e) => _editor.Rueckgaengig();
    private void Wiederholen_Click(object sender, RoutedEventArgs e) => _editor.Wiederholen();
    private void AllesAuswaehlen_Click(object sender, RoutedEventArgs e) => _editor.AllesAuswaehlen();
    private void Loeschen_Click(object sender, RoutedEventArgs e) => _editor.Loeschen();
    private void Zerlegen_Click(object sender, RoutedEventArgs e) => _editor.Zerlegen();
    private void MasstextZurueck_Click(object sender, RoutedEventArgs e) => _editor.MasstextZuruecksetzen();
    private void AllesZeigen_Click(object sender, RoutedEventArgs e) => Flaeche.AllesZeigen();

    private void Staerken_Click(object sender, RoutedEventArgs e)
    {
        Flaeche.StrichstaerkenAnzeigen = MenuStaerken.IsChecked;
        Flaeche.ModellGeaendert();
    }

    private void Hilfe_Click(object sender, RoutedEventArgs e) => MessageBox.Show(
        """
        WERKZEUGE (Taste)
        L Linie · P Polylinie · R Rechteck · K Kreis · B Bogen
        M Maß (mit Maßkette) · T Text · H Schraffur · Q Kantholz
        V Verschieben · C Kopieren · O Parallele · X Stutzen · D Dehnen · A Abrunden · F Fase
        W Wand (d240 = Dicke, l/m/r = Lage, s = Füllung) · G Raum (auch in von Wänden umschlossene Flächen klicken)
        Doppelklick auf einen Raumstempel ändert Name und Anrechnung
        Y Symbol: Tür/Fenster in eine Wand klicken (a = Anschlag, u = Seite, b885 = Breite), sonst Punkt + Richtung;
          Maße vorher eintippen: d8 l200 (Verbindungsmittel), h2750 n16 (Treppe), h2,75 (Höhenmarke)
        U Schichtaufbau: Schichten wählen, Innenseite zeichnen (s = andere Seite) · Doppelklick auf den Aufbau ändert ihn
        Griffe: Element auswählen, blauen Griff ziehen (grüner Griff = Maßzahl)
        Esc: Schritt abbrechen, zweimal: Werkzeug beenden / Auswahl aufheben
        Enter oder rechte Maustaste: Linienzug fertig · sonst öffnet die rechte Maustaste ein Menü

        EINGABEN (einfach lostippen, Enter bestätigt)
        1250          Länge in Richtung der Maus
        600;-300      relativ: dx;dy vom letzten Punkt
        1200<30       Länge und Winkel (Grad, gegen den Uhrzeigersinn)
        #0;0          absoluter Punkt
        2*625+80      Rechnen ist überall erlaubt
        Kantholz: 60;160 ändert den Querschnitt · Parallele: Zahl = Abstand
        Kreis: Zahl = Radius · Drehen: Zahl = Winkel · Maß: Zahl = Abstand der Maßlinie

        PLÄNE (Reiter „Pläne (Blatt)“)
        Mehrere Zeichnungen in eigenem Maßstab auf ein Blatt setzen, mit der Maus verschieben,
        Entf nimmt sie vom Blatt · Strg+P PDF · Strg+Umschalt+P Drucken

        ANSICHT
        Mausrad: Zoom · Mittlere Maustaste oder Leertaste + linke Maustaste: verschieben
        Pos1: alles zeigen · F3 Punktfang · F8 Ortho · F7 Raster anzeigen · F9 auf Raster fangen
        Alt gedrückt halten: Fang kurz aus · Pfeil neben „Raster“: Abstand, Drehung, Nullpunkt

        AUSWAHL
        Klick wählt, Umschalt+Klick fügt hinzu · Rahmen nach rechts: nur ganz Enthaltenes
        Rahmen nach links: alles, was berührt wird · Strg+A: alles · Entf: löschen
        Drehen/Spiegeln mit gedrückter Strg-Taste starten: Original bleibt stehen
        """, "Holzwerk – Bedienung", MessageBoxButton.OK, MessageBoxImage.Information);

    // =================================================================== Datei

    private bool VerwerfenOk()
    {
        if (!Ungespeichert) return true;
        var r = MessageBox.Show("Änderungen speichern?", "Holzwerk", MessageBoxButton.YesNoCancel, MessageBoxImage.Question);
        if (r == MessageBoxResult.Cancel) return false;
        return r == MessageBoxResult.No || Speichern(false);
    }

    private bool Speichern(bool neuerPfad)
    {
        if (neuerPfad || _pfad is null)
        {
            var dlg = new SaveFileDialog
            {
                Filter = $"Holzwerk-Projekt (*{ProjektDatei.Endung})|*{ProjektDatei.Endung}",
                FileName = Projekt.Name + ProjektDatei.Endung,
            };
            if (dlg.ShowDialog(this) != true) return false;
            _pfad = dlg.FileName;
            Projekt.Name = Path.GetFileNameWithoutExtension(_pfad);
        }
        ProjektDatei.Speichern(Projekt, _pfad);
        _gespeichertVersion = _editor.Version;
        LoescheWiederherstellung();
        _editor.Meldung = $"Gespeichert: {_pfad}";
        Aktualisiere();
        return true;
    }

    private void Neu_Click(object sender, RoutedEventArgs e)
    {
        if (!VerwerfenOk()) return;
        var p = new Projekt();
        p.Zeichnungen.Add(Zeichnung.Detail("Detail 1"));
        _editor.Lade(p);
        _pfad = null;
        _gespeichertVersion = _editor.Version;
        Flaeche.AllesZeigen();
    }

    private void Oeffnen_Click(object sender, RoutedEventArgs e)
    {
        if (!VerwerfenOk()) return;
        var dlg = new OpenFileDialog { Filter = $"Holzwerk-Projekt (*{ProjektDatei.Endung})|*{ProjektDatei.Endung}|Alle Dateien|*.*" };
        if (dlg.ShowDialog(this) != true) return;
        try
        {
            _editor.Lade(ProjektDatei.Laden(dlg.FileName));
        }
        catch (Exception ex) when (ex is IOException or InvalidDataException or System.Text.Json.JsonException)
        {
            MessageBox.Show($"Die Datei konnte nicht geöffnet werden:\n{ex.Message}", "Holzwerk", MessageBoxButton.OK, MessageBoxImage.Warning);
            return;
        }
        _pfad = dlg.FileName;
        _gespeichertVersion = _editor.Version;
        Aktualisiere();
        Flaeche.AllesZeigen();
    }

    private void Speichern_Click(object sender, RoutedEventArgs e) => Speichern(false);
    private void SpeichernUnter_Click(object sender, RoutedEventArgs e) => Speichern(true);
    private void Beenden_Click(object sender, RoutedEventArgs e) => Close();

    private bool BlattAktiv => BlattReiter.IsSelected && Projekt.Blaetter.Count > 0;

    /// <summary>Im Reiter „Pläne“ das Blatt drucken, sonst die aktive Zeichnung.</summary>
    private void Drucken_Click(object sender, RoutedEventArgs e)
    {
        if (BlattAktiv) { Blattansicht.Drucken(); return; }
        var z = _editor.Zeichnung;
        if (Dialoge.Plan(this, Projekt, z.Name, "Drucken") is not { } einst) return;
        _editor.Fertig("Plankopf geändert");
        if (Plan.Pruefe(z, einst) is { } warnung &&
            MessageBox.Show(warnung + "\n\nTrotzdem drucken?", "Holzwerk", MessageBoxButton.YesNo, MessageBoxImage.Warning) != MessageBoxResult.Yes)
            return;
        Druck.Drucke(this, $"{Projekt.Name} - {z.Name}", einst.Format, einst.Hochformat, ziel => Plan.Inhalt(ziel, Projekt, z, einst));
    }

    private void PdfExport_Click(object sender, RoutedEventArgs e)
    {
        if (BlattAktiv) { Blattansicht.Pdf(false); return; }
        var z = _editor.Zeichnung;
        var einst = Dialoge.Plan(this, Projekt, z.Name);
        if (einst is null) return;
        _editor.Fertig("Plankopf geändert");
        if (Plan.Pruefe(z, einst) is { } warnung &&
            MessageBox.Show(warnung + "\n\nTrotzdem erzeugen?", "Holzwerk", MessageBoxButton.YesNo, MessageBoxImage.Warning) != MessageBoxResult.Yes)
            return;
        var dlg = new SaveFileDialog { Filter = "PDF (*.pdf)|*.pdf", FileName = $"{Projekt.Name} - {z.Name}.pdf" };
        if (dlg.ShowDialog(this) != true) return;
        try
        {
            File.WriteAllBytes(dlg.FileName, Plan.AlsPdf(Projekt, z, einst));
            Process.Start(new ProcessStartInfo(dlg.FileName) { UseShellExecute = true });
        }
        catch (IOException ex)
        {
            MessageBox.Show($"PDF konnte nicht geschrieben werden (ist sie noch geöffnet?):\n{ex.Message}", "Holzwerk");
        }
    }


    private void DxfImport_Click(object sender, RoutedEventArgs e)
    {
        var dlg = new OpenFileDialog { Filter = "DXF-Zeichnung (*.dxf)|*.dxf|Alle Dateien|*.*", Title = "Architektenplan als Unterlage" };
        if (dlg.ShowDialog(this) != true) return;
        var z = _editor.Zeichnung;
        Holzwerk.Core.Import.DxfInhalt inhalt;
        try
        {
            Mouse.OverrideCursor = Cursors.Wait;
            inhalt = Holzwerk.Core.Import.DxfImport.Lese(File.ReadAllBytes(dlg.FileName));
        }
        catch (Exception ex)
        {
            MessageBox.Show(this, ex is Holzwerk.Core.Import.DxfImport.DxfFehler ? ex.Message : "Die Datei konnte nicht gelesen werden:\n" + ex.Message,
                "DXF einlesen", MessageBoxButton.OK, MessageBoxImage.Warning);
            return;
        }
        finally { Mouse.OverrideCursor = null; }

        if (Dialoge.DxfImport(this, dlg.FileName, inhalt, z) is not { } wahl) return;
        var r = inhalt.Ausdehnung(z);
        var verschiebung = wahl.ZumNullpunkt && !r.IstLeer ? new Holzwerk.Core.Geometrie.Vec2(-r.MinX * wahl.Einheit, -r.MinY * wahl.Einheit) : Holzwerk.Core.Geometrie.Vec2.Null;
        var (ebenen, elemente) = Holzwerk.Core.Import.DxfImport.Uebernehmen(z, inhalt, wahl.Einheit, wahl.AlsUnterlage, verschiebung);
        _editor.Importieren(ebenen, elemente, $"DXF „{Path.GetFileName(dlg.FileName)}“ eingelesen");
        _editor.Meldung = $"{elemente.Count} Elemente aus „{Path.GetFileName(dlg.FileName)}“ eingelesen" +
            (wahl.AlsUnterlage ? " – als graue, gesperrte Unterlage (Ebenen „DXF: …“). Entfernen: Datei → Unterlage entfernen." : ".");
        Flaeche.AllesZeigen();
        Aktualisiere();
    }

    private void UnterlageEntfernen_Click(object sender, RoutedEventArgs e)
    {
        if (_editor.Zeichnung.Ebenen.All(x => !x.Name.StartsWith("DXF: ")))
        {
            _editor.Meldung = "In dieser Zeichnung gibt es keine DXF-Unterlage.";
            Aktualisiere();
            return;
        }
        var n = _editor.UnterlageEntfernen();
        _editor.Meldung = $"Unterlage entfernt ({n} Elemente). Rückgängig mit Strg+Z.";
        Aktualisiere();
    }
    private void DxfExport_Click(object sender, RoutedEventArgs e)
    {
        var z = _editor.Zeichnung;
        var dlg = new SaveFileDialog { Filter = "DXF (*.dxf)|*.dxf", FileName = $"{Projekt.Name} - {z.Name}.dxf" };
        if (dlg.ShowDialog(this) != true) return;
        File.WriteAllText(dlg.FileName, DxfExport.Erzeuge(z), System.Text.Encoding.Latin1);
        _editor.Meldung = $"DXF gespeichert: {dlg.FileName}";
        Aktualisiere();
    }

    private void CsvExport_Click(object sender, RoutedEventArgs e)
    {
        var liste = Holzliste.Erstelle(Projekt.AlleStaebe());
        if (liste.Count == 0) { MessageBox.Show("Die Holzliste ist leer (es gibt noch keine Bauteile im 3D-Modell).", "Holzwerk"); return; }
        var dlg = new SaveFileDialog { Filter = "CSV für Excel (*.csv)|*.csv", FileName = $"Holzliste {Projekt.Name}.csv" };
        if (dlg.ShowDialog(this) != true) return;
        File.WriteAllText(dlg.FileName, Holzliste.AlsCsv(liste), new System.Text.UTF8Encoding(true));
    }

    // =================================================================== Automatisch sichern

    private void AutoSpeichern()
    {
        if (!Ungespeichert || _editor.Version == _autosaveVersion) return;
        try
        {
            Directory.CreateDirectory(Path.GetDirectoryName(Wiederherstellungsdatei)!);
            ProjektDatei.Speichern(Projekt, Wiederherstellungsdatei);
            _autosaveVersion = _editor.Version;
        }
        catch (IOException) { /* nächster Versuch in einer Minute */ }
    }

    private void Wiederherstellen()
    {
        if (!File.Exists(Wiederherstellungsdatei)) return;
        var zeit = File.GetLastWriteTime(Wiederherstellungsdatei);
        var r = MessageBox.Show($"Es gibt ungespeicherte Arbeit vom {zeit:dd.MM.yyyy HH:mm}.\nWiederherstellen?",
            "Holzwerk – Wiederherstellung", MessageBoxButton.YesNo, MessageBoxImage.Question);
        if (r == MessageBoxResult.Yes)
        {
            try
            {
                _editor.Lade(ProjektDatei.Laden(Wiederherstellungsdatei));
                _gespeichertVersion = -1; // als ungespeichert markieren
                Aktualisiere();
                Flaeche.AllesZeigen();
                return;
            }
            catch (Exception ex) when (ex is IOException or InvalidDataException or System.Text.Json.JsonException)
            {
                MessageBox.Show("Die Wiederherstellung ist fehlgeschlagen: " + ex.Message, "Holzwerk");
            }
        }
        LoescheWiederherstellung();
    }

    private static void LoescheWiederherstellung()
    {
        try
        {
            foreach (var f in new[] { Wiederherstellungsdatei, Wiederherstellungsdatei + ".bak" })
                if (File.Exists(f)) File.Delete(f);
        }
        catch (IOException) { }
    }

    // =================================================================== 3D-Vorschau (Dach-Assistent ruht)

    private void Reiter_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (!ReferenceEquals(e.OriginalSource, Reiter)) return;
        if (Reiter.SelectedIndex == 2) Lade3D();
        else if (ZeichnenAktiv) Flaeche.Focus();
    }

    private void Lade3D()
    {
        DachListe.Items.Clear();
        foreach (var d in Projekt.Daecher) DachListe.Items.Add(NeuesVm(d));
        DachListe.SelectedIndex = DachListe.Items.Count > 0 ? 0 : -1;
        DachEditor.Visibility = Sichtbar(DachListe.SelectedItem is not null);
        Aktualisiere3D();
        Viewport.ZoomExtents();
    }

    private DachVm NeuesVm(Satteldach d)
    {
        var vm = new DachVm(d);
        vm.Geaendert += () => { _editor.Fertig("Dach geändert"); Aktualisiere3D(); DachListe.Items.Refresh(); };
        return vm;
    }

    private void Aktualisiere3D()
    {
        List<Stab> staebe;
        try { staebe = [.. Projekt.AlleStaebe()]; }
        catch (ArgumentException ex) { _editor.Meldung = "⚠ " + ex.Message; Aktualisiere(); return; }

        _liste = Holzliste.Erstelle(staebe);
        if (_auswahl3D is not null)
            _auswahl3D = staebe.FirstOrDefault(s => s.Bezeichnung == _auswahl3D.Bezeichnung && s.ErzeugtVon == _auswahl3D.ErzeugtVon);
        var (gruppe, map) = Modell3D.Erzeuge(staebe, _auswahl3D);
        ModellVisual.Content = gruppe;
        _zuordnung = map;
        HolzlisteGrid.ItemsSource = _liste.Select(z => new
        {
            z.Position, Bauteil = z.Typ.Anzeige(), z.Anzahl, Querschnitt = z.Querschnitt.ToString(),
            Laenge = z.LaengeMm / 1000, Material = z.Material.ToString(),
            Laufmeter = z.LaufmeterGesamt, Volumen = z.VolumenM3,
        }).ToList();
        ListenSumme.Text = $"{staebe.Count} Teile · {_liste.Sum(z => z.LaufmeterGesamt):0.0} lfm · {_liste.Sum(z => z.VolumenM3):0.000} m³";
        if (_auswahl3D is not null)
            _editor.Meldung = $"{_auswahl3D.Bezeichnung}: Pos. {_auswahl3D.Positionsnummer}, {_auswahl3D.Querschnitt} mm, Zuschnitt {_auswahl3D.Zuschnittlaenge / 1000:0.000} m";
    }

    private void DachListe_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        DachEditor.DataContext = DachListe.SelectedItem;
        DachEditor.Visibility = Sichtbar(DachListe.SelectedItem is not null);
    }

    private void DachHinzufuegen(bool pult)
    {
        var d = new Satteldach
        {
            Pultdach = pult, NeigungGrad = pult ? 10 : 35,
            Name = $"{(pult ? "Pultdach" : "Satteldach")} {Projekt.Daecher.Count + 1}",
        };
        Projekt.Daecher.Add(d);
        _editor.Fertig("Dach eingefügt");
        Lade3D();
        DachListe.SelectedIndex = DachListe.Items.Count - 1;
    }

    private void SatteldachNeu_Click(object sender, RoutedEventArgs e) => DachHinzufuegen(false);
    private void PultdachNeu_Click(object sender, RoutedEventArgs e) => DachHinzufuegen(true);

    private void DachEntfernen_Click(object sender, RoutedEventArgs e)
    {
        if (DachListe.SelectedItem is not DachVm vm) return;
        if (MessageBox.Show($"„{vm.Name}“ entfernen?", "Holzwerk", MessageBoxButton.YesNo) != MessageBoxResult.Yes) return;
        Projekt.Daecher.Remove(vm.Dach);
        _editor.Fertig("Dach entfernt");
        Lade3D();
    }

    private void Feld_KeyDown(object sender, KeyEventArgs e)
    {
        if (e.Key == Key.Enter && sender is TextBox tb)
            tb.GetBindingExpression(TextBox.TextProperty)?.UpdateSource();
    }

    private void Viewport_MouseLeftButtonUp(object sender, MouseButtonEventArgs e)
    {
        var treffer = Viewport.Viewport.FindHits(e.GetPosition(Viewport.Viewport)).FirstOrDefault();
        _auswahl3D = treffer?.Model is GeometryModel3D gm && _zuordnung.TryGetValue(gm, out var s) ? s : null;
        Aktualisiere3D();
        Aktualisiere();
    }
}
