using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Export;

public enum Blattformat { A4, A3, A2, A1, A0 }

public sealed class PlanEinstellungen
{
    public Blattformat Format { get; set; } = Blattformat.A3;
    public bool Hochformat { get; set; }
    public bool MitPlankopf { get; set; } = true;

    /// <summary>Planinhalt für den Plankopf, sonst Name der Zeichnung.</summary>
    public string? Planinhalt { get; set; }

    /// <summary>Ausschnitt (Naturmaß). Null = ganze Zeichnung.</summary>
    public Rahmen? Ausschnitt { get; set; }

    public DateTime Datum { get; set; } = DateTime.Today;
}

/// <summary>Setzt eine Zeichnung maßstäblich auf ein Blatt mit Rahmen und Plankopf und schreibt PDF.</summary>
public static class Plan
{
    public static (double b, double h) Groesse(Blattformat f, bool hoch)
    {
        var (b, h) = f switch
        {
            Blattformat.A4 => (297.0, 210.0),
            Blattformat.A3 => (420.0, 297.0),
            Blattformat.A2 => (594.0, 420.0),
            Blattformat.A1 => (841.0, 594.0),
            _ => (1189.0, 841.0),
        };
        return hoch ? (h, b) : (b, h);
    }

    /// <summary>Zeichenbereich innerhalb des Rahmens (Heftrand links 20 mm, sonst 5 mm), in mm auf dem Blatt.</summary>
    public static Rahmen Zeichenbereich(PlanEinstellungen e)
    {
        var (b, h) = Groesse(e.Format, e.Hochformat);
        return new Rahmen(20, 5, b - 5, h - 5);
    }

    public const double KopfBreite = 180;
    public const double KopfHoehe = 52;

    /// <summary>Prüft, ob die Zeichnung im Maßstab auf das Blatt passt. Liefert eine Warnung oder null.</summary>
    public static string? Pruefe(Zeichnung z, PlanEinstellungen e)
    {
        var aus = e.Ausschnitt ?? z.Ausdehnung();
        if (aus.IsLeer()) return "Die Zeichnung ist leer.";
        var bereich = Zeichenbereich(e);
        var nutzH = bereich.Hoehe - (e.MitPlankopf ? KopfHoehe : 0);
        var b = aus.Breite / z.Massstab;
        var h = aus.Hoehe / z.Massstab;
        if (b > bereich.Breite - 10 || h > nutzH - 10 && b > bereich.Breite - KopfBreite - 10)
            return $"Die Zeichnung ({b:0} × {h:0} mm auf dem Papier) passt im Maßstab 1:{z.Massstab:0.##} nicht auf {e.Format}. " +
                   "Größeres Blatt oder anderen Maßstab wählen.";
        return null;
    }

    public static byte[] AlsPdf(Projekt p, Zeichnung z, PlanEinstellungen e)
    {
        var pdf = new PdfSchreiber();
        Zeichne(pdf, p, z, e);
        return pdf.Fertig(e.Planinhalt ?? z.Name);
    }

    public static void Zeichne(PdfSchreiber pdf, Projekt p, Zeichnung z, PlanEinstellungen e)
    {
        var (bb, hh) = Groesse(e.Format, e.Hochformat);
        pdf.NeueSeite(bb, hh);
        Inhalt(pdf, p, z, e);
    }

    /// <summary>Plan auf ein leeres Blatt zeichnen (PDF, Druck).</summary>
    public static void Inhalt(IPlanZeichner pdf, Projekt p, Zeichnung z, PlanEinstellungen e)
    {
        var bereich = Zeichenbereich(e);

        ZeichneRahmen(pdf, Groesse(e.Format, e.Hochformat).h, bereich);

        // Platz für die Zeichnung: über dem Plankopf, oder links daneben, je nachdem, wo mehr Platz ist
        var aus = e.Ausschnitt ?? z.Ausdehnung();
        if (!aus.IsLeer())
        {
            var m = z.Massstab;
            var b = aus.Breite / m;
            var h = aus.Hoehe / m;
            var nutz = bereich.Erweitert(-8);
            if (e.MitPlankopf)
            {
                var oben = new Rahmen(nutz.MinX, bereich.MinY + KopfHoehe + 8, nutz.MaxX, nutz.MaxY);
                var links = new Rahmen(nutz.MinX, nutz.MinY, bereich.MaxX - KopfBreite - 8, nutz.MaxY);
                nutz = (b <= oben.Breite && h <= oben.Hoehe) || links.Breite < b ? oben : links;
            }
            var ursprung = new Vec2(nutz.Mitte.X - b / 2, nutz.Mitte.Y - h / 2);
            Vec2 T(Vec2 w) => ursprung + (w - new Vec2(aus.MinX, aus.MinY)) * (1 / m);
            ZeichnePrimitive(pdf, Darstellung.Alle(z), T, m);
        }

        if (e.MitPlankopf) ZeichneKopf(pdf, p, e.Planinhalt ?? z.Name, $"1:{z.Massstab:0.##}", p.Plankopf.PlanNummer, p.Plankopf.Index, e.Datum, bereich);
    }

    internal static void ZeichneRahmen(IPlanZeichner pdf, double hoehe, Rahmen bereich)
    {
        pdf.Farbe("#000000").Strich(0.5).Muster().Rechteck(bereich.MinX, bereich.MinY, bereich.Breite, bereich.Hoehe);
        // Schnittmarke / Faltmarke für Heftrand
        pdf.Strich(0.18).Linie(5, hoehe / 2, 10, hoehe / 2);
    }

    internal static void ZeichnePrimitive(IPlanZeichner pdf, IEnumerable<Primitiv> prims, Func<Vec2, Vec2> T, double m)
    {
        foreach (var pr in prims)
        {
            var st = pr.Stil;
            pdf.Farbe(st.Farbe).Farbe(st.Farbe, true).Strich(st.Breite);
            switch (st.Typ)
            {
                case Linientyp.Gestrichelt: pdf.Muster(3, 1.5); break;
                case Linientyp.Strichpunkt: pdf.Muster(8, 1.5, 0.01, 1.5); break;
                case Linientyp.Punktiert: pdf.Muster(0.01, 1.2); break;
                default: pdf.Muster(); break;
            }
            switch (pr)
            {
                case StrichP s:
                    var a = T(s.A);
                    var b = T(s.B);
                    pdf.Linie(a.X, a.Y, b.X, b.Y);
                    break;
                case BogenP bo:
                    var mm = T(bo.M);
                    pdf.Bogen(mm.X, mm.Y, bo.R / m, bo.Start, bo.Ende);
                    break;
                case FlaecheP f:
                    pdf.Pfad(f.Punkte.Select(q => { var t = T(q); return (t.X, t.Y); }).ToList(), true, true);
                    break;
                case TextP t:
                    var pos = T(t.Position);
                    var ausr = t.Ausrichtung switch { TextAusrichtung.Mitte => 0.5, TextAusrichtung.Rechts => 1.0, _ => 0.0 };
                    TextMitHochzahl(pdf, pos.X, pos.Y, t.Inhalt, t.Hoehe / m / Schrift.Versalhoehe, t.WinkelRad, ausr);
                    break;
            }
        }
    }

    /// <summary>Schreibt Text; ein abschließendes „⁵“ (Baumaß) wird klein und hochgestellt gesetzt.</summary>
    private static void TextMitHochzahl(IPlanZeichner pdf, double x, double y, string text, double groesse, double w, double ausr)
    {
        if (!text.EndsWith(Masszahl.Hoch5))
        {
            pdf.Text(x, y, text, groesse, w, ausr);
            return;
        }
        var haupt = text[..^1];
        var bH = haupt.Sum(Schrift.Zeichenbreite) * groesse;
        var klein = groesse * 0.65;
        var bK = Schrift.Zeichenbreite('5') * klein;
        var gesamt = bH + bK;
        var start = -gesamt * ausr;
        var r = new Vec2(Math.Cos(w), Math.Sin(w));
        var o = r.Senkrecht();
        var p0 = new Vec2(x, y) + r * start;
        pdf.Text(p0.X, p0.Y, haupt, groesse, w);
        var p1 = p0 + r * bH + o * (groesse * 0.4);
        pdf.Text(p1.X, p1.Y, "5", klein, w);
    }

    internal static void ZeichneKopf(IPlanZeichner pdf, Projekt p, string planinhalt, string massstab, string planNummer, string index, DateTime datum, Rahmen bereich)
    {
        var x0 = bereich.MaxX - KopfBreite;
        var y0 = bereich.MinY;
        var k = p.Plankopf;
        pdf.Farbe("#FFFFFF", true).Rechteck(x0, y0, KopfBreite, KopfHoehe, true);
        pdf.Farbe("#000000").Farbe("#000000", true).Strich(0.5).Muster().Rechteck(x0, y0, KopfBreite, KopfHoehe);
        pdf.Strich(0.25);

        // Zeilen von oben: Bauvorhaben | Bauherr | Planinhalt | Maßstab/Datum/Plan-Nr | Firma/Gezeichnet
        double[] zeilen = [12, 10, 12, 9, 9];
        var y = y0 + KopfHoehe;
        var felder = new List<(string titel, string wert, double x, double b, double y, double h, bool gross)>();
        void Feld(string titel, string wert, double x, double b, double yo, double h, bool gross = false) =>
            felder.Add((titel, wert, x, b, yo, h, gross));

        var bv = string.IsNullOrWhiteSpace(k.Bauvorhaben) ? p.Name : k.Bauvorhaben;
        Feld("Bauvorhaben", bv + (string.IsNullOrWhiteSpace(k.Bauort) ? "" : ", " + k.Bauort), x0, KopfBreite, y, zeilen[0], true); y -= zeilen[0];
        Feld("Bauherr", p.Bauherr, x0, 100, y, zeilen[1]);
        Feld("Entwurfsverfasser", k.Entwurfsverfasser, x0 + 100, 80, y, zeilen[1]); y -= zeilen[1];
        Feld("Planinhalt", planinhalt, x0, KopfBreite, y, zeilen[2], true); y -= zeilen[2];
        Feld("Maßstab", massstab, x0, 40, y, zeilen[3]);
        Feld("Datum", datum.ToString("dd.MM.yyyy"), x0 + 40, 45, y, zeilen[3]);
        Feld("Plan-Nr.", planNummer, x0 + 85, 55, y, zeilen[3]);
        Feld("Index", index, x0 + 140, 40, y, zeilen[3]); y -= zeilen[3];
        Feld("Firma", k.Firma, x0, 120, y, zeilen[4]);
        Feld("Gezeichnet", k.Gezeichnet, x0 + 120, 60, y, zeilen[4]);

        foreach (var f in felder)
        {
            pdf.Rechteck(f.x, f.y - f.h, f.b, f.h);
            pdf.Text(f.x + 1.5, f.y - 2.8, f.titel, 2.0);
            var groesse = f.gross ? 4.2 : 3.2;
            var wert = Kuerzen(f.wert, f.b - 3, groesse);
            pdf.Text(f.x + 1.5, f.y - f.h + 2, wert, groesse, 0, 0, f.gross);
        }
    }

    private static string Kuerzen(string s, double breite, double groesse)
    {
        if (string.IsNullOrEmpty(s)) return "";
        while (s.Length > 1 && s.Sum(Schrift.Zeichenbreite) * groesse > breite) s = s[..^2] + "…";
        return s;
    }

    private static bool IsLeer(this Rahmen r) => r.IstLeer;
}
