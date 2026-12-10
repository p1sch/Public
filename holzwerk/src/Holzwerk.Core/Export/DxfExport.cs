using System.Globalization;
using System.Text;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Export;

/// <summary>
/// DXF-Export (AutoCAD R12, ASCII) für den Austausch mit Architekten und anderen CAD-Programmen.
/// Bemaßungen und Schraffuren werden als Linien, Bögen und Texte ausgegeben. Einheiten: mm.
/// </summary>
public static class DxfExport
{
    private static readonly CultureInfo Inv = CultureInfo.InvariantCulture;

    public static string Erzeuge(Zeichnung z)
    {
        var sb = new StringBuilder();
        void G(int code, object wert) => sb.Append(code).Append('\n').Append(Convert.ToString(wert, Inv)).Append('\n');
        void D(int code, double v) => G(code, Math.Round(v, 6).ToString("0.######", Inv));

        var ausd = z.Ausdehnung();
        G(0, "SECTION"); G(2, "HEADER");
        G(9, "$ACADVER"); G(1, "AC1009");
        G(9, "$INSUNITS"); G(70, 4);
        if (!ausd.IstLeer)
        {
            G(9, "$EXTMIN"); D(10, ausd.MinX); D(20, ausd.MinY);
            G(9, "$EXTMAX"); D(10, ausd.MaxX); D(20, ausd.MaxY);
        }
        G(0, "ENDSEC");

        G(0, "SECTION"); G(2, "TABLES");
        G(0, "TABLE"); G(2, "LTYPE"); G(70, 4);
        void LtypTab(string name, string text, params double[] muster)
        {
            G(0, "LTYPE"); G(2, name); G(70, 0); G(3, text); G(72, 65); G(73, muster.Length);
            D(40, muster.Sum(Math.Abs));
            foreach (var m in muster) D(49, m);
        }
        var f = z.Massstab;
        LtypTab("CONTINUOUS", "Solid line");
        LtypTab("DASHED", "__ __ __", 3 * f, -1.5 * f);
        LtypTab("CENTER", "____ _ ____", 8 * f, -1.5 * f, 0.5 * f, -1.5 * f);
        LtypTab("DOT", ". . . .", 0, -1.2 * f);
        G(0, "ENDTAB");

        G(0, "TABLE"); G(2, "LAYER"); G(70, z.Ebenen.Count);
        foreach (var e in z.Ebenen)
        {
            G(0, "LAYER"); G(2, Name(e.Name)); G(70, e.Gesperrt ? 4 : 0);
            G(62, e.Sichtbar ? Aci(e.Farbe) : -Aci(e.Farbe)); G(6, Ltyp(e.Linientyp));
        }
        G(0, "ENDTAB");
        G(0, "TABLE"); G(2, "STYLE"); G(70, 1);
        G(0, "STYLE"); G(2, "STANDARD"); G(70, 0); D(40, 0); D(41, 1); D(50, 0); G(71, 0); D(42, 2.5); G(3, "arial.ttf"); G(4, "");
        G(0, "ENDTAB");
        G(0, "ENDSEC");

        G(0, "SECTION"); G(2, "ENTITIES");
        // Schichtaufbauten in Einzelteilen, damit Holz, Dämmung und Text auf ihren Ebenen landen
        IEnumerable<Element> Einzeln(Element e) => e is Aufbau a ? a.Teile(z).Where(z.Sichtbar) : [e];
        foreach (var el in z.Elemente.Where(z.Sichtbar).SelectMany(Einzeln))
        {
            var ebene = Name(el.Ebene);
            foreach (var pr in Darstellung.Von(z, el))
            {
                var eigeneFarbe = el.Farbe is not null ? Aci(pr.Stil.Farbe) : 256; // 256 = VONLAYER
                void Kopf(string typ)
                {
                    G(0, typ); G(8, ebene);
                    if (eigeneFarbe != 256) G(62, eigeneFarbe);
                    if (el.Linientyp is not null) G(6, Ltyp(pr.Stil.Typ));
                }
                switch (pr)
                {
                    case StrichP s:
                        Kopf("LINE"); D(10, s.A.X); D(20, s.A.Y); D(30, 0); D(11, s.B.X); D(21, s.B.Y); D(31, 0);
                        break;
                    case BogenP b when b.IstVollkreis:
                        Kopf("CIRCLE"); D(10, b.M.X); D(20, b.M.Y); D(30, 0); D(40, b.R);
                        break;
                    case BogenP b:
                        Kopf("ARC"); D(10, b.M.X); D(20, b.M.Y); D(30, 0); D(40, b.R);
                        D(50, b.Start * 180 / Math.PI); D(51, b.Ende * 180 / Math.PI);
                        break;
                    case FlaecheP fl when fl.Punkte.Count is 3 or 4:
                        Kopf("SOLID");
                        var p = fl.Punkte;
                        // SOLID-Reihenfolge: 1, 2, 4, 3
                        var q = p.Count == 4 ? new[] { p[0], p[1], p[3], p[2] } : new[] { p[0], p[1], p[2], p[2] };
                        for (var i = 0; i < 4; i++) { D(10 + i, q[i].X); D(20 + i, q[i].Y); D(30 + i, 0); }
                        break;
                    case FlaecheP fl:
                        // Größere Flächen als geschlossene Polylinie
                        Kopf("POLYLINE"); G(66, 1); D(10, 0); D(20, 0); D(30, 0); G(70, 1);
                        foreach (var pt in fl.Punkte) { G(0, "VERTEX"); G(8, ebene); D(10, pt.X); D(20, pt.Y); D(30, 0); }
                        G(0, "SEQEND"); G(8, ebene);
                        break;
                    case TextP t:
                        Kopf("TEXT");
                        var inhalt = t.Inhalt.Replace(Masszahl.Hoch5.ToString(), "5");
                        D(10, t.Position.X); D(20, t.Position.Y); D(30, 0);
                        D(40, t.Hoehe); G(1, Umlaute(inhalt)); D(50, t.WinkelRad * 180 / Math.PI);
                        if (t.Ausrichtung != TextAusrichtung.Links)
                        {
                            G(72, t.Ausrichtung == TextAusrichtung.Mitte ? 1 : 2);
                            D(11, t.Position.X); D(21, t.Position.Y); D(31, 0);
                        }
                        break;
                }
            }
        }
        G(0, "ENDSEC");
        G(0, "EOF");
        return sb.ToString();
    }

    private static string Ltyp(Linientyp t) => t switch
    {
        Linientyp.Gestrichelt => "DASHED",
        Linientyp.Strichpunkt => "CENTER",
        Linientyp.Punktiert => "DOT",
        _ => "CONTINUOUS",
    };

    /// <summary>Ebenennamen in DXF R12: Großbuchstaben, keine Leer- oder Sonderzeichen.</summary>
    public static string Name(string s)
    {
        var t = s.ToUpperInvariant().Replace("Ä", "AE").Replace("Ö", "OE").Replace("Ü", "UE").Replace("ß", "SS");
        return new string(t.Select(c => char.IsAsciiLetterOrDigit(c) || c is '-' or '_' ? c : '_').ToArray());
    }

    /// <summary>Umlaute in der R12-Schreibweise \U+XXXX.</summary>
    private static string Umlaute(string s)
    {
        var sb = new StringBuilder();
        foreach (var c in s)
            if (c < 128) sb.Append(c);
            else sb.Append("\\U+").Append(((int)c).ToString("X4"));
        return sb.ToString();
    }

    /// <summary>Nächste AutoCAD-Grundfarbe (1–7, 8 grau) zu #RRGGBB.</summary>
    public static int Aci(string hex)
    {
        var (r, g, b) = PdfSchreiber.Rgb(hex);
        (int aci, double r, double g, double b)[] basis =
        [
            (1, 1, 0, 0), (2, 1, 1, 0), (3, 0, 1, 0), (4, 0, 1, 1), (5, 0, 0, 1), (6, 1, 0, 1), (7, 0, 0, 0), (8, 0.5, 0.5, 0.5),
            (30, 1, 0.5, 0), (34, 0.55, 0.27, 0.07),
        ];
        return basis.OrderBy(x => (x.r - r) * (x.r - r) + (x.g - g) * (x.g - g) + (x.b - b) * (x.b - b)).First().aci;
    }
}
