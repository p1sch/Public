using System.Globalization;
using System.Text;

namespace Holzwerk.Core.Export;

/// <summary>
/// Minimaler PDF-Schreiber (PDF 1.4) für Vektorpläne: Linien, Bézierkurven, Flächen, Text in Helvetica.
/// Koordinaten in Millimetern, Ursprung unten links.
/// </summary>
public sealed class PdfSchreiber : IPlanZeichner
{
    private static readonly CultureInfo Inv = CultureInfo.InvariantCulture;
    private const double Pt = 72 / 25.4;
    private readonly List<(double b, double h, StringBuilder inhalt)> _seiten = [];
    private StringBuilder _s = new();

    public void NeueSeite(double breiteMm, double hoeheMm)
    {
        _s = new StringBuilder();
        _seiten.Add((breiteMm, hoeheMm, _s));
        _s.Append(F(Pt)).Append(" 0 0 ").Append(F(Pt)).Append(" 0 0 cm\n"); // ab hier mm
        _s.Append("1 J 1 j\n"); // runde Linienenden und -ecken
    }

    private static string F(double v) => Math.Round(v, 4).ToString("0.####", Inv);

    public IPlanZeichner Farbe(string hex, bool fuellung = false)
    {
        var (r, g, b) = Rgb(hex);
        _s.Append($"{F(r)} {F(g)} {F(b)} {(fuellung ? "rg" : "RG")}\n");
        return this;
    }

    public static (double r, double g, double b) Rgb(string hex)
    {
        hex = hex.TrimStart('#');
        if (hex.Length != 6) return (0, 0, 0);
        int H(int i) => int.Parse(hex.Substring(i, 2), NumberStyles.HexNumber);
        return (H(0) / 255.0, H(2) / 255.0, H(4) / 255.0);
    }

    public IPlanZeichner Strich(double breiteMm) { _s.Append($"{F(breiteMm)} w\n"); return this; }

    /// <summary>Strichmuster in mm; leer = durchgezogen.</summary>
    public IPlanZeichner Muster(params double[] mm)
    {
        _s.Append('[').Append(string.Join(' ', mm.Select(F))).Append("] 0 d\n");
        return this;
    }

    public IPlanZeichner Linie(double x1, double y1, double x2, double y2)
    {
        _s.Append($"{F(x1)} {F(y1)} m {F(x2)} {F(y2)} l S\n");
        return this;
    }

    public IPlanZeichner Rechteck(double x, double y, double b, double h, bool fuellen = false)
    {
        _s.Append($"{F(x)} {F(y)} {F(b)} {F(h)} re {(fuellen ? "f" : "S")}\n");
        return this;
    }

    public IPlanZeichner Pfad(IReadOnlyList<(double x, double y)> p, bool schliessen, bool fuellen)
    {
        if (p.Count == 0) return this;
        _s.Append($"{F(p[0].x)} {F(p[0].y)} m\n");
        for (var i = 1; i < p.Count; i++) _s.Append($"{F(p[i].x)} {F(p[i].y)} l\n");
        _s.Append(fuellen ? "f\n" : schliessen ? "s\n" : "S\n");
        return this;
    }

    /// <summary>Kreisbogen gegen den Uhrzeigersinn (Bogenmaß) als Bézierkurven.</summary>
    public IPlanZeichner Bogen(double mx, double my, double r, double start, double ende)
    {
        var n = Math.Max(1, (int)Math.Ceiling((ende - start) / (Math.PI / 2) - 1e-9));
        var d = (ende - start) / n;
        var k = 4.0 / 3 * Math.Tan(d / 4);
        _s.Append($"{F(mx + r * Math.Cos(start))} {F(my + r * Math.Sin(start))} m\n");
        for (var i = 0; i < n; i++)
        {
            var a = start + i * d;
            var b = a + d;
            double ca = Math.Cos(a), sa = Math.Sin(a), cb = Math.Cos(b), sb = Math.Sin(b);
            _s.Append($"{F(mx + r * (ca - k * sa))} {F(my + r * (sa + k * ca))} ");
            _s.Append($"{F(mx + r * (cb + k * sb))} {F(my + r * (sb - k * cb))} ");
            _s.Append($"{F(mx + r * cb)} {F(my + r * sb)} c\n");
        }
        _s.Append("S\n");
        return this;
    }

    /// <summary>Text, Größe = Schriftgröße in mm (nicht Versalhöhe), Position = Grundlinie, ausgerichtet nach ausrichtung (0 links, 0,5 Mitte, 1 rechts).</summary>
    public IPlanZeichner Text(double x, double y, string text, double groesseMm, double winkelRad = 0, double ausrichtung = 0, bool fett = false)
    {
        if (string.IsNullOrEmpty(text)) return this;
        var breite = text.Sum(Zeichnen.Schrift.Zeichenbreite) * groesseMm;
        var c = Math.Cos(winkelRad);
        var s = Math.Sin(winkelRad);
        var dx = -breite * ausrichtung;
        var px = x + dx * c;
        var py = y + dx * s;
        _s.Append($"BT /{(fett ? "F2" : "F1")} {F(groesseMm)} Tf {F(c)} {F(s)} {F(-s)} {F(c)} {F(px)} {F(py)} Tm (");
        _s.Append(Escape(text)).Append(") Tj ET\n");
        return this;
    }

    private static string Escape(string t)
    {
        var sb = new StringBuilder();
        foreach (var ch in t)
        {
            var c = ch == '⁵' ? '5' : ch; // hochgestellt: vereinfacht (siehe Plan.TextHoch)
            if (c is '(' or ')' or '\\') sb.Append('\\').Append(c);
            else if (c < 128 && c >= 32) sb.Append(c);
            else
            {
                // WinAnsi: Latin-1 für Umlaute, ° ² ³ usw.
                var code = c switch { '€' => 128, '–' => 150, '—' => 151, '„' => 132, '“' => 147, '”' => 148, _ => c < 256 ? c : '?' };
                sb.Append('\\').Append(Convert.ToString(code, 8).PadLeft(3, '0'));
            }
        }
        return sb.ToString();
    }

    public byte[] Fertig(string titel = "Plan")
    {
        var obj = new List<string>();
        var n = _seiten.Count;
        // 1 Katalog, 2 Seiten, 3 Schrift normal, 4 Schrift fett, 5 Info, dann je Seite: Seite + Inhalt
        obj.Add("<< /Type /Catalog /Pages 2 0 R >>");
        var kinder = string.Join(' ', Enumerable.Range(0, n).Select(i => $"{6 + 2 * i} 0 R"));
        obj.Add($"<< /Type /Pages /Kids [{kinder}] /Count {n} >>");
        obj.Add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        obj.Add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        obj.Add($"<< /Title ({Escape(titel)}) /Producer (Holzwerk) /CreationDate (D:{DateTime.Now:yyyyMMddHHmmss}) >>");
        for (var i = 0; i < n; i++)
        {
            var (b, h, inhalt) = _seiten[i];
            obj.Add($"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {F(b * Pt)} {F(h * Pt)}] " +
                    $"/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents {7 + 2 * i} 0 R >>");
            var daten = Encoding.Latin1.GetBytes(inhalt.ToString());
            obj.Add($"<< /Length {daten.Length} >>\nstream\n{inhalt}endstream");
        }

        var ms = new MemoryStream();
        void W(string t) { var by = Encoding.Latin1.GetBytes(t); ms.Write(by); }
        W("%PDF-1.4\n%âãÏÓ\n");
        var offsets = new List<long>();
        for (var i = 0; i < obj.Count; i++)
        {
            offsets.Add(ms.Position);
            W($"{i + 1} 0 obj\n{obj[i]}\nendobj\n");
        }
        var xref = ms.Position;
        W($"xref\n0 {obj.Count + 1}\n0000000000 65535 f \n");
        foreach (var o in offsets) W($"{o:0000000000} 00000 n \n");
        W($"trailer\n<< /Size {obj.Count + 1} /Root 1 0 R /Info 5 0 R >>\nstartxref\n{xref}\n%%EOF\n");
        return ms.ToArray();
    }
}
