using System.Globalization;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.App;

/// <summary>
/// Die Zeichenfläche: zeigt die aktive Zeichnung, leitet Maus und Tastatur an den Editor weiter.
/// Mausrad = Zoom, mittlere Taste (oder Leertaste + linke Taste) = Verschieben, rechte Taste = Enter.
/// </summary>
public sealed class Zeichenflaeche : FrameworkElement
{
    private Editor? _editor;
    private double _k = 0.5;              // Pixel je mm Naturmaß
    private Vec2 _mitte = new(0, 0);       // Naturmaß in Bildmitte
    private Point? _panStart;
    private Vec2 _panMitte;
    private Point? _auswahlStart;
    private Point? _griffPx;
    private Point _mausPx;
    private bool _mausDrin;
    private DrawingGroup? _cache;
    private bool _leertaste;

    private static readonly Typeface Schrift = new(new FontFamily("Arial"), FontStyles.Normal, FontWeights.Normal, FontStretches.Normal);
    private static readonly Brush Hintergrund = Brushes.White;
    private static readonly Color Auswahlfarbe = Color.FromRgb(0x1E, 0x90, 0xFF);
    private static readonly Color Vorschaufarbe = Color.FromRgb(0xE0, 0x60, 0x00);

    /// <summary>Strichstärken maßstäblich anzeigen (sonst alle dünn).</summary>
    public bool StrichstaerkenAnzeigen { get; set; } = true;

    public event Action<Vec2>? MausBewegt;
    public event Action<Text>? TextDoppelklick;
    public event Action<Raum>? RaumDoppelklick;
    public event Action<Aufbau>? AufbauDoppelklick;

    public Zeichenflaeche()
    {
        Focusable = true;
        ClipToBounds = true;
        Cursor = Cursors.Cross;
        SnapsToDevicePixels = true;
    }

    public Editor? Editor
    {
        get => _editor;
        set
        {
            if (_editor is not null) _editor.Geaendert -= ModellGeaendert;
            _editor = value;
            if (_editor is not null) _editor.Geaendert += ModellGeaendert;
            ModellGeaendert();
        }
    }

    public void ModellGeaendert()
    {
        _cache = null;
        InvalidateVisual();
    }

    // ---------- Ansicht ----------

    public Vec2 ZuWelt(Point p) => new(_mitte.X + (p.X - ActualWidth / 2) / _k, _mitte.Y - (p.Y - ActualHeight / 2) / _k);
    public Point ZuBild(Vec2 w) => new((w.X - _mitte.X) * _k + ActualWidth / 2, ActualHeight / 2 - (w.Y - _mitte.Y) * _k);

    public void AllesZeigen()
    {
        if (_editor is null || ActualWidth < 10) return;
        var r = _editor.Zeichnung.Ausdehnung();
        if (r.IstLeer) { _mitte = Vec2.Null; _k = ActualWidth / (2000.0 * _editor.Zeichnung.Massstab / 10); }
        else
        {
            var rand = Math.Max(r.Breite, r.Hoehe) * 0.08 + 1;
            r = r.Erweitert(rand);
            _mitte = r.Mitte;
            _k = Math.Min(ActualWidth / Math.Max(r.Breite, 1), ActualHeight / Math.Max(r.Hoehe, 1));
        }
        ModellGeaendert();
    }

    public void Zoom(double faktor, Point um)
    {
        var w = ZuWelt(um);
        _k = Math.Clamp(_k * faktor, 1e-5, 500);
        // Punkt unter der Maus bleibt stehen
        _mitte = new Vec2(w.X - (um.X - ActualWidth / 2) / _k, w.Y + (um.Y - ActualHeight / 2) / _k);
        ModellGeaendert();
    }

    protected override void OnRenderSizeChanged(SizeChangedInfo info)
    {
        base.OnRenderSizeChanged(info);
        if (info.PreviousSize.Width < 10) AllesZeigen(); else ModellGeaendert();
    }

    private double Toleranz => 8 / _k;

    // ---------- Maus ----------

    protected override void OnMouseWheel(MouseWheelEventArgs e)
    {
        Zoom(e.Delta > 0 ? 1.25 : 1 / 1.25, e.GetPosition(this));
        e.Handled = true;
    }

    protected override void OnMouseDown(MouseButtonEventArgs e)
    {
        Focus();
        var p = e.GetPosition(this);
        if (e.ChangedButton == MouseButton.Middle || (e.ChangedButton == MouseButton.Left && _leertaste))
        {
            _panStart = p;
            _panMitte = _mitte;
            CaptureMouse();
            Cursor = Cursors.SizeAll;
            e.Handled = true;
            return;
        }
        if (_editor is null) return;
        if (e.ChangedButton == MouseButton.Right)
        {
            if (_editor.Werkzeug is not null) _editor.Enter();
            e.Handled = true;
            return;
        }
        if (e.ChangedButton != MouseButton.Left) return;

        if (_editor.Werkzeug is not null)
        {
            _editor.Klick(ZuWelt(p), Toleranz);
            InvalidateVisual();
        }
        else if (e.ClickCount == 2 && Auswahl.Treffer(_editor.Zeichnung, ZuWelt(p), Toleranz) is Text t)
        {
            TextDoppelklick?.Invoke(t);
        }
        else if (e.ClickCount == 2 && Auswahl.Treffer(_editor.Zeichnung, ZuWelt(p), Toleranz) is Raum r)
        {
            RaumDoppelklick?.Invoke(r);
        }
        else if (e.ClickCount == 2 && Auswahl.Treffer(_editor.Zeichnung, ZuWelt(p), Toleranz) is Aufbau au)
        {
            AufbauDoppelklick?.Invoke(au);
        }
        else if (_editor.GriffAnfassen(ZuWelt(p), Toleranz))
        {
            // Griff angefasst: Ziehen und Loslassen setzt ihn, oder Klick – Bewegen – Klick
            _griffPx = p;
            CaptureMouse();
        }
        else
        {
            _auswahlStart = p;
            CaptureMouse();
        }
        e.Handled = true;
    }

    protected override void OnMouseUp(MouseButtonEventArgs e)
    {
        var p = e.GetPosition(this);
        if (_panStart is not null && (e.ChangedButton == MouseButton.Middle || e.ChangedButton == MouseButton.Left))
        {
            _panStart = null;
            ReleaseMouseCapture();
            Cursor = Cursors.Cross;
            return;
        }
        if (_griffPx is Point g && e.ChangedButton == MouseButton.Left)
        {
            _griffPx = null;
            ReleaseMouseCapture();
            if ((p - g).Length > 4 && _editor?.Werkzeug is GriffWerkzeug)
            {
                _editor.Klick(ZuWelt(p), Toleranz);
                InvalidateVisual();
            }
            return;
        }
        if (_auswahlStart is Point s && e.ChangedButton == MouseButton.Left && _editor is not null)
        {
            _auswahlStart = null;
            ReleaseMouseCapture();
            var umschalten = (Keyboard.Modifiers & ModifierKeys.Shift) != 0 || (Keyboard.Modifiers & ModifierKeys.Control) != 0;
            if ((p - s).Length > 4) _editor.AuswahlRahmen(ZuWelt(s), ZuWelt(p), umschalten);
            else _editor.AuswahlKlick(ZuWelt(p), Toleranz, umschalten);
        }
    }

    protected override void OnMouseMove(MouseEventArgs e)
    {
        _mausPx = e.GetPosition(this);
        _mausDrin = true;
        if (_panStart is Point s)
        {
            var d = _mausPx - s;
            _mitte = new Vec2(_panMitte.X - d.X / _k, _panMitte.Y + d.Y / _k);
            ModellGeaendert();
            return;
        }
        if (_editor is null) return;
        var w = _editor.Bewege(ZuWelt(_mausPx), Toleranz);
        MausBewegt?.Invoke(w);
        InvalidateVisual();
    }

    protected override void OnMouseLeave(MouseEventArgs e)
    {
        _mausDrin = false;
        InvalidateVisual();
    }

    public void Leertaste(bool gedrueckt)
    {
        _leertaste = gedrueckt;
        Cursor = gedrueckt ? Cursors.Hand : Cursors.Cross;
    }

    // ---------- Zeichnen ----------

    protected override void OnRender(DrawingContext dc)
    {
        dc.DrawRectangle(Hintergrund, null, new Rect(0, 0, ActualWidth, ActualHeight));
        if (_editor is null) return;
        try
        {
            _cache ??= BaueCache();
            dc.DrawDrawing(_cache);
            ZeichneUeberlagerung(dc);
        }
        catch (Exception ex)
        {
            var ft = new FormattedText("Darstellungsfehler: " + ex.Message, CultureInfo.CurrentUICulture, FlowDirection.LeftToRight, Schrift, 13, Brushes.Red, 1);
            dc.DrawText(ft, new Point(10, 10));
        }
    }

    private DrawingGroup BaueCache()
    {
        var g = new DrawingGroup();
        using (var dc = g.Open())
        {
            var z = _editor!.Zeichnung;
            ZeichneRaster(dc);
            foreach (var p in Darstellung.Alle(z)) Zeichne(dc, p, null, 1);
            // Auswahl hervorheben, mit Griffen zum Anfassen
            var griffFuellung = new SolidColorBrush(Auswahlfarbe);
            var griffRand = new Pen(Brushes.White, 1);
            var textGriff = new SolidColorBrush(Color.FromRgb(0x00, 0x99, 0x55));
            foreach (var e in _editor.Ausgewaehlt())
            {
                foreach (var p in Darstellung.Von(z, e)) Zeichne(dc, p, Auswahlfarbe, 1.6);
                if (!z.Bearbeitbar(e)) continue;
                foreach (var gr in Griffe.Von(z, e))
                {
                    var b = ZuBild(gr.Punkt);
                    if (gr.Art == GriffArt.Masstext) dc.DrawEllipse(textGriff, griffRand, b, 5, 5);
                    else dc.DrawRectangle(griffFuellung, griffRand, new Rect(b.X - 4, b.Y - 4, 8, 8));
                }
            }
        }
        g.Freeze();
        return g;
    }

    private void ZeichneRaster(DrawingContext dc)
    {
        var raster = _editor!.Rasterweite;
        if (!_editor.Fangmodi.HasFlag(FangModi.Raster) || raster <= 0) return;
        // Nur zeigen, wenn die Punkte nicht zu dicht liegen
        var schritt = raster;
        while (schritt * _k < 12) schritt *= 5;
        var a = ZuWelt(new Point(0, ActualHeight));
        var b = ZuWelt(new Point(ActualWidth, 0));
        var pinsel = new SolidColorBrush(Color.FromRgb(0xC8, 0xC8, 0xC8));
        var n = 0;
        for (var x = Math.Floor(a.X / schritt) * schritt; x <= b.X && n < 20000; x += schritt)
        for (var y = Math.Floor(a.Y / schritt) * schritt; y <= b.Y && n < 20000; y += schritt, n++)
        {
            var p = ZuBild(new Vec2(x, y));
            dc.DrawRectangle(pinsel, null, new Rect(p.X, p.Y, 1, 1));
        }
    }

    private Pen Stift(Stil st, Color? farbe, double extra)
    {
        var c = farbe ?? Farbe(st.Farbe);
        var px = StrichstaerkenAnzeigen ? st.Breite * _editor!.Zeichnung.Massstab * _k : 1;
        // am Bildschirm lesbar halten: nie dünner als 1 px, nie dicker als 8 px
        px = Math.Clamp(px, 1, 8) * extra;
        var pen = new Pen(new SolidColorBrush(c), px) { StartLineCap = PenLineCap.Round, EndLineCap = PenLineCap.Round, LineJoin = PenLineJoin.Round };
        var m = _editor!.Zeichnung.Massstab * _k; // mm Papier → Pixel
        double[]? muster = st.Typ switch
        {
            Linientyp.Gestrichelt => [3 * m, 1.5 * m],
            Linientyp.Strichpunkt => [8 * m, 1.5 * m, 0.1 * m, 1.5 * m],
            Linientyp.Punktiert => [0.1 * m, 1.2 * m],
            _ => null,
        };
        if (muster is not null)
        {
            // DashStyle rechnet in Vielfachen der Strichstärke; unter 2 px Musterlänge wird es durchgezogen
            if (muster.Sum() > 4) pen.DashStyle = new DashStyle(muster.Select(v => Math.Max(v / px, 0.01)), 0);
            pen.DashCap = PenLineCap.Flat;
        }
        pen.Freeze();
        return pen;
    }

    private static Color Farbe(string hex)
    {
        try { return (Color)ColorConverter.ConvertFromString(hex); }
        catch (FormatException) { return Colors.Black; }
    }

    private void Zeichne(DrawingContext dc, Primitiv pr, Color? farbe, double extra)
    {
        switch (pr)
        {
            case StrichP s:
                dc.DrawLine(Stift(s.Stil, farbe, extra), ZuBild(s.A), ZuBild(s.B));
                break;
            case BogenP b:
            {
                var stift = Stift(b.Stil, farbe, extra);
                if (b.IstVollkreis)
                {
                    var r = b.R * _k;
                    dc.DrawEllipse(null, stift, ZuBild(b.M), r, r);
                }
                else
                {
                    var geo = new StreamGeometry();
                    using (var ctx = geo.Open())
                    {
                        ctx.BeginFigure(ZuBild(b.M + Vec2.AusWinkel(b.Start, b.R)), false, false);
                        var spanne = b.Ende - b.Start;
                        ctx.ArcTo(ZuBild(b.M + Vec2.AusWinkel(b.Ende, b.R)), new Size(b.R * _k, b.R * _k), 0,
                            spanne > Math.PI, SweepDirection.Counterclockwise, true, false);
                    }
                    geo.Freeze();
                    dc.DrawGeometry(null, stift, geo);
                }
                break;
            }
            case FlaecheP f when f.Punkte.Count >= 3:
            {
                var geo = new StreamGeometry();
                using (var ctx = geo.Open())
                {
                    ctx.BeginFigure(ZuBild(f.Punkte[0]), true, true);
                    ctx.PolyLineTo(f.Punkte.Skip(1).Select(ZuBild).ToList(), true, false);
                }
                geo.Freeze();
                var pinsel = new SolidColorBrush(farbe is Color c ? Color.FromArgb(0x60, c.R, c.G, c.B) : Farbe(f.Stil.Farbe));
                dc.DrawGeometry(pinsel, null, geo);
                break;
            }
            case TextP t:
                ZeichneText(dc, t, farbe);
                break;
        }
    }

    private void ZeichneText(DrawingContext dc, TextP t, Color? farbe)
    {
        var emPx = t.Hoehe * _k / Core.Zeichnen.Schrift.Versalhoehe;
        if (emPx < 2) return; // zu klein zum Lesen
        var pinsel = new SolidColorBrush(farbe ?? Farbe(t.Stil.Farbe));
        var text = t.Inhalt;
        var hoch5 = text.EndsWith(Masszahl.Hoch5);
        if (hoch5) text = text[..^1];
        var ft = new FormattedText(text, CultureInfo.CurrentUICulture, FlowDirection.LeftToRight, Schrift, emPx, pinsel, 1);
        FormattedText? klein = hoch5 ? new FormattedText("5", CultureInfo.CurrentUICulture, FlowDirection.LeftToRight, Schrift, emPx * 0.65, pinsel, 1) : null;
        var breite = ft.WidthIncludingTrailingWhitespace + (klein?.WidthIncludingTrailingWhitespace ?? 0);
        var ausr = t.Ausrichtung switch { TextAusrichtung.Mitte => 0.5, TextAusrichtung.Rechts => 1.0, _ => 0.0 };
        var p = ZuBild(t.Position);
        dc.PushTransform(new RotateTransform(-t.WinkelRad * 180 / Math.PI, p.X, p.Y));
        var x = p.X - breite * ausr;
        dc.DrawText(ft, new Point(x, p.Y - ft.Baseline));
        if (klein is not null)
            dc.DrawText(klein, new Point(x + ft.WidthIncludingTrailingWhitespace, p.Y - ft.Baseline - emPx * 0.25));
        dc.Pop();
    }

    private void ZeichneUeberlagerung(DrawingContext dc)
    {
        var ed = _editor!;
        var z = ed.Zeichnung;

        // Vorschau des Werkzeugs
        if (ed.Werkzeug is { } w)
            foreach (var e in w.Vorschau)
                foreach (var p in Darstellung.Von(z, e)) Zeichne(dc, p, Vorschaufarbe, 1);

        // Gummiband zum Bezugspunkt bei Ortho
        // Auswahlrahmen
        if (_auswahlStart is Point s)
        {
            var kreuzen = _mausPx.X < s.X;
            var stift = new Pen(new SolidColorBrush(kreuzen ? Color.FromRgb(0, 0xA0, 0) : Auswahlfarbe), 1);
            if (kreuzen) stift.DashStyle = DashStyles.Dash;
            var fuell = new SolidColorBrush(kreuzen ? Color.FromArgb(0x20, 0, 0xA0, 0) : Color.FromArgb(0x20, Auswahlfarbe.R, Auswahlfarbe.G, Auswahlfarbe.B));
            dc.DrawRectangle(fuell, stift, new Rect(s, _mausPx));
        }

        // Fangsymbol
        if (_mausDrin && ed.LetzterFang.Art is not FangArt.Keiner and not FangArt.Raster && (ed.Werkzeug is not null || _auswahlStart is null))
        {
            var p = ZuBild(ed.LetzterFang.Punkt);
            var stift = new Pen(new SolidColorBrush(Color.FromRgb(0xD0, 0x00, 0x80)), 2);
            const double r = 6;
            switch (ed.LetzterFang.Art)
            {
                case FangArt.Endpunkt: dc.DrawRectangle(null, stift, new Rect(p.X - r, p.Y - r, 2 * r, 2 * r)); break;
                case FangArt.Mitte:
                    dc.DrawGeometry(null, stift, Geometry.Parse(FormattableString.Invariant($"M{p.X - r},{p.Y + r} L{p.X + r},{p.Y + r} L{p.X},{p.Y - r} Z")));
                    break;
                case FangArt.Zentrum or FangArt.Quadrant: dc.DrawEllipse(null, stift, p, r, r); break;
                case FangArt.Schnittpunkt:
                    dc.DrawLine(stift, new Point(p.X - r, p.Y - r), new Point(p.X + r, p.Y + r));
                    dc.DrawLine(stift, new Point(p.X - r, p.Y + r), new Point(p.X + r, p.Y - r));
                    break;
                case FangArt.Lot:
                    dc.DrawLine(stift, new Point(p.X - r, p.Y + r), new Point(p.X + r, p.Y + r));
                    dc.DrawLine(stift, new Point(p.X, p.Y + r), new Point(p.X, p.Y - r));
                    break;
                default: dc.DrawEllipse(null, stift, p, 3, 3); break;
            }
            var ft = new FormattedText(Fang.Name(ed.LetzterFang.Art), CultureInfo.CurrentUICulture, FlowDirection.LeftToRight, Schrift, 11, stift.Brush, 1);
            dc.DrawText(ft, new Point(p.X + 10, p.Y + 8));
        }
    }
}
