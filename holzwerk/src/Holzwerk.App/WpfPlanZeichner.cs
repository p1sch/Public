using System.Globalization;
using System.Printing;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;

namespace Holzwerk.App;

/// <summary>Plan auf Bildschirm oder Drucker zeichnen, 1 mm Papier = 96/25,4 WPF-Einheiten.</summary>
public sealed class WpfPlanZeichner(DrawingContext dc, double blattHoehe) : IPlanZeichner
{
    public const double K = 96 / 25.4;

    private static readonly Typeface Normal = new(new FontFamily("Arial"), FontStyles.Normal, FontWeights.Normal, FontStretches.Normal);
    private static readonly Typeface Fett = new(new FontFamily("Arial"), FontStyles.Normal, FontWeights.Bold, FontStretches.Normal);

    private Brush _linie = Brushes.Black;
    private Brush _fuellung = Brushes.Black;
    private double _breite = 0.25;
    private double[] _muster = [];
    private Pen? _stift;

    private Point P(double x, double y) => new(x * K, (blattHoehe - y) * K);

    private Pen Stift()
    {
        if (_stift is not null) return _stift;
        var pen = new Pen(_linie, _breite * K) { StartLineCap = PenLineCap.Round, EndLineCap = PenLineCap.Round, LineJoin = PenLineJoin.Round };
        if (_muster.Length > 0)
        {
            // DashStyle rechnet in Vielfachen der Strichstärke
            pen.DashStyle = new DashStyle(_muster.Select(m => m / _breite), 0);
            pen.DashCap = PenLineCap.Round; // wie im PDF; flach wären Punkte unsichtbar
        }
        pen.Freeze();
        return _stift = pen;
    }

    public IPlanZeichner Farbe(string hex, bool fuellung = false)
    {
        var (r, g, b) = PdfSchreiber.Rgb(hex);
        var pinsel = new SolidColorBrush(Color.FromRgb((byte)(r * 255), (byte)(g * 255), (byte)(b * 255)));
        pinsel.Freeze();
        if (fuellung) _fuellung = pinsel;
        else { _linie = pinsel; _stift = null; }
        return this;
    }

    public IPlanZeichner Strich(double breiteMm) { _breite = Math.Max(breiteMm, 0.01); _stift = null; return this; }
    public IPlanZeichner Muster(params double[] mm) { _muster = mm; _stift = null; return this; }

    public IPlanZeichner Linie(double x1, double y1, double x2, double y2)
    {
        dc.DrawLine(Stift(), P(x1, y1), P(x2, y2));
        return this;
    }

    public IPlanZeichner Rechteck(double x, double y, double b, double h, bool fuellen = false)
    {
        dc.DrawRectangle(fuellen ? _fuellung : null, fuellen ? null : Stift(), new Rect(P(x, y + h), P(x + b, y)));
        return this;
    }

    public IPlanZeichner Pfad(IReadOnlyList<(double x, double y)> p, bool schliessen, bool fuellen)
    {
        if (p.Count == 0) return this;
        var geo = new StreamGeometry { FillRule = FillRule.Nonzero };
        using (var ctx = geo.Open())
        {
            ctx.BeginFigure(P(p[0].x, p[0].y), fuellen, schliessen);
            ctx.PolyLineTo(p.Skip(1).Select(q => P(q.x, q.y)).ToList(), true, true);
        }
        geo.Freeze();
        dc.DrawGeometry(fuellen ? _fuellung : null, fuellen ? null : Stift(), geo);
        return this;
    }

    public IPlanZeichner Bogen(double mx, double my, double r, double start, double ende)
    {
        if (ende - start >= 2 * Math.PI - 1e-9)
        {
            dc.DrawEllipse(null, Stift(), P(mx, my), r * K, r * K);
            return this;
        }
        var geo = new StreamGeometry();
        using (var ctx = geo.Open())
        {
            ctx.BeginFigure(P(mx + r * Math.Cos(start), my + r * Math.Sin(start)), false, false);
            ctx.ArcTo(P(mx + r * Math.Cos(ende), my + r * Math.Sin(ende)), new Size(r * K, r * K), 0,
                ende - start > Math.PI, SweepDirection.Counterclockwise, true, true);
        }
        geo.Freeze();
        dc.DrawGeometry(null, Stift(), geo);
        return this;
    }

    public IPlanZeichner Text(double x, double y, string text, double groesseMm, double winkelRad = 0, double ausrichtung = 0, bool fett = false)
    {
        if (string.IsNullOrEmpty(text) || groesseMm <= 0) return this;
        var ft = new FormattedText(text, CultureInfo.CurrentUICulture, FlowDirection.LeftToRight, fett ? Fett : Normal, groesseMm * K, _fuellung, 1);
        var p = P(x, y);
        dc.PushTransform(new RotateTransform(-winkelRad * 180 / Math.PI, p.X, p.Y));
        dc.DrawText(ft, new Point(p.X - ft.WidthIncludingTrailingWhitespace * ausrichtung, p.Y - ft.Baseline));
        dc.Pop();
        return this;
    }

    /// <summary>Zeichnet ein Blatt als Bild für die Vorschau.</summary>
    public static DrawingGroup Bild(double hoehe, Action<IPlanZeichner> zeichne)
    {
        var g = new DrawingGroup();
        using (var dc = g.Open()) zeichne(new WpfPlanZeichner(dc, hoehe));
        g.Freeze();
        return g;
    }
}

public static class Druck
{
    /// <summary>Druckt ein Blatt maßstäblich über den Windows-Druckdialog. Rückgabe false = abgebrochen.</summary>
    public static bool Drucke(Window owner, string titel, Blattformat format, bool hoch, Action<IPlanZeichner> zeichne)
    {
        var (b, h) = Plan.Groesse(format, hoch);
        var dlg = new PrintDialog { UserPageRangeEnabled = false };
        try
        {
            // Papier und Ausrichtung des Blatts vorschlagen, im Dialog änderbar
            dlg.PrintTicket.PageMediaSize = new PageMediaSize(format switch
            {
                Blattformat.A4 => PageMediaSizeName.ISOA4,
                Blattformat.A3 => PageMediaSizeName.ISOA3,
                Blattformat.A2 => PageMediaSizeName.ISOA2,
                Blattformat.A1 => PageMediaSizeName.ISOA1,
                _ => PageMediaSizeName.ISOA0,
            });
            dlg.PrintTicket.PageOrientation = hoch ? PageOrientation.Portrait : PageOrientation.Landscape;
            if (dlg.ShowDialog() != true) return false;

            var (bw, hw) = (b * WpfPlanZeichner.K, h * WpfPlanZeichner.K);
            var faktor = Math.Min(dlg.PrintableAreaWidth / bw, dlg.PrintableAreaHeight / hw);
            if (faktor < 0.99)
            {
                var antwort = MessageBox.Show(owner,
                    $"Das Blatt {format} ist größer als das gewählte Papier.\n\n" +
                    $"Ja = auf {faktor:P0} verkleinern (der Maßstab stimmt dann nicht mehr)\nNein = maßstäblich drucken, der Rand wird abgeschnitten",
                    "Drucken", MessageBoxButton.YesNoCancel, MessageBoxImage.Warning);
                if (antwort == MessageBoxResult.Cancel) return false;
                if (antwort == MessageBoxResult.No) faktor = 1;
            }
            else faktor = 1;

            var bild = WpfPlanZeichner.Bild(h, zeichne);
            var seite = new DrawingVisual();
            using (var dc = seite.RenderOpen())
            {
                dc.PushTransform(new ScaleTransform(faktor, faktor));
                dc.DrawDrawing(bild);
                dc.Pop();
            }
            dlg.PrintVisual(seite, titel);
            return true;
        }
        catch (Exception ex) when (ex is PrintSystemException or PrintDialogException or System.ComponentModel.Win32Exception)
        {
            MessageBox.Show(owner, "Drucken nicht möglich:\n" + ex.Message, "Drucken", MessageBoxButton.OK, MessageBoxImage.Warning);
            return false;
        }
    }
}
