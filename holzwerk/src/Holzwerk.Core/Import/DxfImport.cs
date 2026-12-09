using System.Globalization;
using System.Text;
using System.Text.RegularExpressions;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Import;

/// <summary>Ebene aus der DXF-Datei mit ihrer Darstellung.</summary>
public sealed record DxfEbene(string Name, string Farbe, Linientyp Linientyp, bool Sichtbar);

/// <summary>Gelesener Inhalt einer DXF-Datei, noch in Dateieinheiten.</summary>
public sealed class DxfInhalt
{
    public List<Element> Elemente { get; } = [];
    public Dictionary<string, DxfEbene> Ebenen { get; } = new(StringComparer.OrdinalIgnoreCase);

    /// <summary>$INSUNITS als Faktor nach mm, null = in der Datei nicht angegeben.</summary>
    public double? EinheitAusDatei { get; set; }

    /// <summary>Übersprungene Objektarten mit Anzahl (3D-Körper, Schraffuren …).</summary>
    public SortedDictionary<string, int> Uebersprungen { get; } = [];

    // Texthöhen sind hier noch in Dateieinheiten: für die Größe nur ihre Einfügepunkte zählen
    public Rahmen Ausdehnung(Zeichnung z) => Elemente.Aggregate(Rahmen.Leer, (r, e) => r.Mit(e is Text t ? Rahmen.Aus(t.Position, t.Position) : e.Rahmen(z)));

    /// <summary>Einheit nach mm: aus der Datei, sonst aus der Größe geschätzt (ein Plan ist einige Meter bis 100 m groß).</summary>
    public double VermuteteEinheit(Zeichnung z)
    {
        if (EinheitAusDatei is double e) return e;
        var r = Ausdehnung(z);
        if (r.IstLeer) return 1;
        var spanne = Math.Max(r.MaxX - r.MinX, r.MaxY - r.MinY);
        return spanne < 500 ? 1000 : 1; // unter 500 Einheiten: Meter, sonst mm
    }
}

/// <summary>
/// DXF-Import (ASCII, R12 bis 2018) für Architektenpläne als Unterlage. Liest Linien, Polylinien mit Bögen,
/// Kreise, Bögen, Ellipsen und Splines (als Polylinie), Texte, MTexte, Blöcke (auch verschachtelt und als Feld),
/// Bemaßungen (über ihre Blöcke) und Flächen (SOLID) aus dem Modellbereich. Schraffuren und 3D-Körper werden gezählt
/// und übersprungen.
/// </summary>
public static class DxfImport
{
    private static readonly CultureInfo Inv = CultureInfo.InvariantCulture;

    public sealed class DxfFehler(string meldung) : Exception(meldung);

    // ---------------------------------------------------------------- Rohdaten

    private sealed class Objekt
    {
        public string Typ = "";
        public List<(int Code, string Wert)> Gruppen = [];
        public List<Objekt> Unter = []; // VERTEX bzw. ATTRIB

        public string? S(int code) { foreach (var g in Gruppen) if (g.Code == code) return g.Wert; return null; }

        public double D(int code, double standard = 0) =>
            S(code) is { } s && double.TryParse(s, NumberStyles.Float, Inv, out var v) ? v : standard;

        public int I(int code, int standard = 0) =>
            S(code) is { } s && int.TryParse(s.Trim(), NumberStyles.Integer, Inv, out var v) ? v : standard;

        public Vec2 P(int code) => new(D(code), D(code + 10));
        public string Ebene => S(8) ?? "0";
    }

    private sealed class Block
    {
        public string Name = "";
        public Vec2 Basis;
        public List<Objekt> Objekte = [];
    }

    public static DxfInhalt Lese(byte[] daten)
    {
        if (daten.Length >= 6 && Encoding.ASCII.GetString(daten, 0, 4) == "AC10")
            throw new DxfFehler("Das ist eine DWG-Datei. Bitte beim Architekten als DXF anfordern oder mit dem kostenlosen „ODA File Converter“ in DXF umwandeln.");
        if (daten.Length >= 18 && Encoding.ASCII.GetString(daten, 0, 18) == "AutoCAD Binary DXF")
            throw new DxfFehler("Binäre DXF-Dateien werden nicht unterstützt. Bitte als ASCII-DXF speichern lassen.");
        return Lese(Dekodiere(daten));
    }

    /// <summary>Ab AutoCAD 2007 ist DXF UTF-8, davor meist Windows-1252.</summary>
    private static string Dekodiere(byte[] daten)
    {
        try { return new UTF8Encoding(false, true).GetString(daten); }
        catch (DecoderFallbackException) { return Encoding.Latin1.GetString(daten); }
    }

    public static DxfInhalt Lese(string text)
    {
        var gruppen = Gruppen(text);
        var inhalt = new DxfInhalt();
        var bloecke = new Dictionary<string, Block>(StringComparer.OrdinalIgnoreCase);
        var objekte = new List<Objekt>();
        var linientypen = new Dictionary<string, Linientyp>(StringComparer.OrdinalIgnoreCase);

        var i = 0;
        while (i < gruppen.Count)
        {
            if (gruppen[i] is not (0, "SECTION")) { i++; continue; }
            var name = i + 1 < gruppen.Count && gruppen[i + 1].Code == 2 ? gruppen[i + 1].Wert.Trim().ToUpperInvariant() : "";
            i += 2;
            var ende = i;
            while (ende < gruppen.Count && gruppen[ende] is not (0, "ENDSEC")) ende++;
            var abschnitt = gruppen.GetRange(i, ende - i);
            switch (name)
            {
                case "HEADER": LeseKopf(abschnitt, inhalt); break;
                case "TABLES": LeseEbenen(abschnitt, inhalt); break;
                case "BLOCKS":
                    foreach (var b in LeseBloecke(abschnitt)) bloecke[b.Name] = b;
                    break;
                case "ENTITIES": objekte.AddRange(Objekte(abschnitt)); break;
            }
            i = ende + 1;
        }

        foreach (var o in objekte)
        {
            if (o.I(67) == 1) continue; // Papierbereich: Planrahmen, Plankopf
            Wandle(o, Abbildung.Identitaet, null, bloecke, inhalt, 0);
        }
        return inhalt;
    }

    private static List<(int Code, string Wert)> Gruppen(string text)
    {
        var zeilen = text.Split('\n');
        var g = new List<(int, string)>(zeilen.Length / 2);
        for (var i = 0; i + 1 < zeilen.Length; i += 2)
        {
            if (!int.TryParse(zeilen[i].Trim(), NumberStyles.Integer, Inv, out var code))
                throw new DxfFehler($"Die Datei ist keine lesbare DXF-Datei (Zeile {i + 1}).");
            g.Add((code, zeilen[i + 1].TrimEnd('\r')));
        }
        return g;
    }

    private static IEnumerable<Objekt> Objekte(List<(int Code, string Wert)> g)
    {
        Objekt? akt = null;
        Objekt? eltern = null; // POLYLINE mit VERTEX bzw. INSERT mit ATTRIB, abgeschlossen durch SEQEND
        foreach (var (code, wert) in g)
        {
            if (code != 0) { akt?.Gruppen.Add((code, wert)); continue; }
            var typ = wert.Trim().ToUpperInvariant();
            if (eltern is not null)
            {
                if (typ is "VERTEX" or "ATTRIB")
                {
                    akt = new Objekt { Typ = typ };
                    eltern.Unter.Add(akt);
                    continue;
                }
                yield return eltern;
                eltern = null;
                akt = null;
                if (typ == "SEQEND") continue;
            }
            else if (akt is not null) yield return akt;
            akt = new Objekt { Typ = typ };
            if (typ is "POLYLINE" or "INSERT") eltern = akt;
        }
        if (eltern is not null) yield return eltern;
        else if (akt is not null) yield return akt;
    }

    private static void LeseKopf(List<(int Code, string Wert)> g, DxfInhalt inhalt)
    {
        for (var i = 0; i + 1 < g.Count; i++)
        {
            if (g[i].Code != 9 || g[i].Wert.Trim() != "$INSUNITS") continue;
            if (!int.TryParse(g[i + 1].Wert.Trim(), out var u)) continue;
            inhalt.EinheitAusDatei = u switch
            {
                1 => 25.4, 2 => 304.8, 4 => 1, 5 => 10, 6 => 1000, 14 => 100,
                _ => null,
            };
        }
    }

    private static void LeseEbenen(List<(int Code, string Wert)> g, DxfInhalt inhalt)
    {
        foreach (var o in Objekte(g))
        {
            if (o.Typ != "LAYER" || o.S(2) is not { } name) continue;
            var farbe = o.I(62, 7);
            inhalt.Ebenen[name] = new DxfEbene(name, AciFarbe(Math.Abs(farbe)), Linie(o.S(6)), farbe >= 0 && (o.I(70) & 1) == 0);
        }
    }

    private static IEnumerable<Block> LeseBloecke(List<(int Code, string Wert)> g)
    {
        Block? b = null;
        foreach (var o in Objekte(g))
        {
            switch (o.Typ)
            {
                case "BLOCK":
                    b = new Block { Name = o.S(2) ?? "", Basis = o.P(10) };
                    break;
                case "ENDBLK":
                    if (b is not null) yield return b;
                    b = null;
                    break;
                default:
                    b?.Objekte.Add(o);
                    break;
            }
        }
    }

    // ---------------------------------------------------------------- Umwandlung

    /// <summary>
    /// Objektkoordinatensystem: 2D-Objekte mit Extrusion (0,0,-1) sind an der Y-Achse gespiegelt
    /// (kommt beim Spiegeln in AutoCAD häufig vor).
    /// </summary>
    private static Abbildung Ocs(Objekt o) =>
        o.D(230, 1) < 0 ? new Abbildung(-1, 0, 0, 0, 1, 0) : Abbildung.Identitaet;

    private static void Wandle(Objekt o, Abbildung m, string? blockEbene, Dictionary<string, Block> bloecke, DxfInhalt inhalt, int tiefe)
    {
        // Ebene „0“ in Blöcken übernimmt die Ebene der Einfügung
        var ebene = o.Ebene == "0" && blockEbene is not null ? blockEbene : o.Ebene;
        var ocs = Ocs(o);
        void Neu(Element e)
        {
            e.Ebene = ebene;
            var farbe = o.I(62, 256);
            if (farbe is > 0 and < 256) e.Farbe = AciFarbe(farbe);
            if (o.S(6) is { } lt && !lt.Equals("BYLAYER", StringComparison.OrdinalIgnoreCase) && !lt.Equals("BYBLOCK", StringComparison.OrdinalIgnoreCase))
                e.Linientyp = Linie(lt);
            var x = e.Abgebildet(ocs.Dann(m));
            if (x is Text t) t.Hoehe *= Math.Sqrt(Math.Abs(ocs.Dann(m).Determinante));
            x.Ebene = e.Ebene;
            x.Farbe = e.Farbe;
            x.Linientyp = e.Linientyp;
            inhalt.Elemente.Add(x);
        }

        switch (o.Typ)
        {
            case "LINE":
            {
                // LINE hat WCS-Koordinaten, keine OCS-Spiegelung
                var l = new Linie { A = o.P(10), B = o.P(11), Ebene = ebene };
                if (Vec2.Abstand(l.A, l.B) < 1e-9) break;
                ocs = Abbildung.Identitaet;
                Neu(l);
                break;
            }
            case "CIRCLE":
                if (o.D(40) > 0) Neu(new Kreis { Mitte = o.P(10), Radius = o.D(40) });
                break;
            case "ARC":
                if (o.D(40) > 0) Neu(new Bogen { Mitte = o.P(10), Radius = o.D(40), StartGrad = o.D(50), EndGrad = o.D(51) });
                break;
            case "LWPOLYLINE":
            {
                var punkte = new List<Vec2>();
                var bulges = new List<double>();
                double? x = null;
                foreach (var (code, wert) in o.Gruppen)
                {
                    var v = double.TryParse(wert, NumberStyles.Float, Inv, out var d) ? d : 0;
                    switch (code)
                    {
                        case 10: x = v; break;
                        case 20 when x is double px: punkte.Add(new(px, v)); bulges.Add(0); x = null; break;
                        case 42 when bulges.Count > 0: bulges[^1] = v; break;
                    }
                }
                foreach (var e in Polylinie(punkte, bulges, (o.I(70) & 1) == 1)) Neu(e);
                break;
            }
            case "POLYLINE":
            {
                var flags = o.I(70);
                if ((flags & (16 | 64)) != 0) { Zaehle(inhalt, "3D-Netz"); break; }
                var punkte = new List<Vec2>();
                var bulges = new List<double>();
                foreach (var v in o.Unter.Where(u => u.Typ == "VERTEX"))
                {
                    if ((v.I(70) & 16) != 0) continue; // Spline-Rahmenpunkt
                    punkte.Add(v.P(10));
                    bulges.Add(v.D(42));
                }
                if ((flags & 8) != 0) ocs = Abbildung.Identitaet; // 3D-Polylinie: Weltkoordinaten
                foreach (var e in Polylinie(punkte, bulges, (flags & 1) == 1)) Neu(e);
                break;
            }
            case "SOLID":
            case "TRACE":
            {
                Vec2[] p = [o.P(10), o.P(11), o.P(13), o.P(12)]; // DXF-Reihenfolge 1-2-4-3
                var punkte = p.Where((q, k) => k == 0 || Vec2.Abstand(q, p[k - 1]) > 1e-9).ToList();
                if (punkte.Count >= 3) Neu(new Polylinie { Punkte = punkte, Geschlossen = true });
                break;
            }
            case "ELLIPSE":
            {
                ocs = Abbildung.Identitaet; // Ellipsen sind in Weltkoordinaten
                var mitte = o.P(10);
                var achse = o.P(11);
                var verh = o.D(40, 1);
                var t0 = o.D(41);
                var t1 = o.D(42, 2 * Math.PI);
                while (t1 <= t0 + 1e-12) t1 += 2 * Math.PI;
                var neben = achse.Senkrecht() * verh;
                if (o.D(230, 1) < 0) neben = -neben;
                var n = Math.Max(8, (int)Math.Ceiling((t1 - t0) / (2 * Math.PI) * 72));
                var punkte = Enumerable.Range(0, n + 1)
                    .Select(k => t0 + (t1 - t0) * k / n)
                    .Select(t => mitte + achse * Math.Cos(t) + neben * Math.Sin(t)).ToList();
                var zu = Math.Abs(t1 - t0 - 2 * Math.PI) < 1e-9;
                if (zu) punkte.RemoveAt(punkte.Count - 1);
                Neu(new Polylinie { Punkte = punkte, Geschlossen = zu });
                break;
            }
            case "SPLINE":
            {
                ocs = Abbildung.Identitaet;
                var punkte = Spline(o);
                if (punkte.Count >= 2) Neu(new Polylinie { Punkte = punkte, Geschlossen = (o.I(70) & 1) == 1 });
                break;
            }
            case "TEXT":
            case "ATTRIB":
            {
                if (o.Typ == "ATTRIB" && (o.I(70) & 1) != 0) break; // unsichtbares Attribut
                var inhaltText = Klartext(o.S(1) ?? "");
                if (inhaltText.Trim().Length == 0) break;
                var h72 = o.I(72);
                var v73 = o.I(o.Typ == "ATTRIB" ? 74 : 73);
                var pos = (h72 != 0 || v73 != 0) && o.S(11) is not null ? o.P(11) : o.P(10);
                var h = o.D(40, 2.5);
                var ausrichtung = h72 switch { 1 or 4 => TextAusrichtung.Mitte, 2 => TextAusrichtung.Rechts, _ => TextAusrichtung.Links };
                var w = o.D(50) * Math.PI / 180;
                // Holzwerk setzt Texte auf die Grundlinie: Mitte und oben in DXF entsprechend nach unten verschieben
                var senk = v73 switch { 2 => h / 2, 3 => h, _ => 0 } + (h72 == 4 ? h / 2 : 0);
                pos -= Vec2.AusWinkel(w + Math.PI / 2, senk);
                Neu(new Text { Position = pos, Inhalt = inhaltText, Hoehe = h, WinkelGrad = o.D(50), Ausrichtung = ausrichtung });
                break;
            }
            case "MTEXT":
            {
                var roh = string.Concat(o.Gruppen.Where(g => g.Code == 3).Select(g => g.Wert)) + (o.S(1) ?? "");
                var inhaltText = MText(roh);
                if (inhaltText.Trim().Length == 0) break;
                var h = o.D(40, 2.5);
                var w = o.S(11) is not null ? o.P(11).Winkel : o.D(50) * Math.PI / 180;
                var anhang = o.I(71, 1);
                var zeilen = inhaltText.Split('\n').Length;
                var hoeheGesamt = h * (1 + (zeilen - 1) * Schrift.Zeilenabstand);
                // Bezugspunkt der ersten Grundlinie aus dem Anhängepunkt (1–3 oben, 4–6 Mitte, 7–9 unten)
                var runter = ((anhang - 1) / 3) switch { 0 => h, 1 => h - hoeheGesamt / 2, _ => h - hoeheGesamt };
                var pos = o.P(10) - Vec2.AusWinkel(w + Math.PI / 2, runter);
                var ausrichtung = ((anhang - 1) % 3) switch { 1 => TextAusrichtung.Mitte, 2 => TextAusrichtung.Rechts, _ => TextAusrichtung.Links };
                ocs = Abbildung.Identitaet;
                Neu(new Text { Position = pos, Inhalt = inhaltText, Hoehe = h, WinkelGrad = w * 180 / Math.PI, Ausrichtung = ausrichtung });
                break;
            }
            case "INSERT":
            case "DIMENSION":
            {
                if (tiefe > 16) break; // Schutz vor rekursiven Blöcken
                if (o.S(2) is not { } name || !bloecke.TryGetValue(name, out var b)) break;
                if (o.Typ == "DIMENSION")
                {
                    // Bemaßungsblöcke liegen schon in Weltkoordinaten
                    foreach (var u in b.Objekte) Wandle(u, m, ebene, bloecke, inhalt, tiefe + 1);
                    break;
                }
                var sx = o.D(41, 1);
                var sy = o.D(42, 1);
                var rot = o.D(50) * Math.PI / 180;
                var spalten = Math.Max(1, o.I(70, 1));
                var reihen = Math.Max(1, o.I(71, 1));
                for (var r = 0; r < reihen; r++)
                for (var s = 0; s < spalten; s++)
                {
                    var versatz = new Vec2(s * o.D(44), r * o.D(45)).Gedreht(rot);
                    var lage = Abbildung.Verschiebung(-b.Basis)
                        .Dann(new Abbildung(sx, 0, 0, 0, sy, 0))
                        .Dann(Abbildung.Drehung(Vec2.Null, rot))
                        .Dann(Abbildung.Verschiebung(o.P(10) + versatz))
                        .Dann(ocs)
                        .Dann(m);
                    foreach (var u in b.Objekte)
                        if (u.Typ != "ATTDEF") Wandle(u, lage, ebene, bloecke, inhalt, tiefe + 1);
                }
                foreach (var a in o.Unter.Where(u => u.Typ == "ATTRIB")) Wandle(a, m, blockEbene, bloecke, inhalt, tiefe + 1);
                break;
            }
            case "POINT":
            case "ATTDEF":
            case "VIEWPORT":
            case "SEQEND":
                break;
            case "HATCH": Zaehle(inhalt, "Schraffuren"); break;
            case "3DSOLID" or "BODY" or "REGION" or "3DFACE" or "MESH" or "SURFACE": Zaehle(inhalt, "3D-Körper"); break;
            case "IMAGE": Zaehle(inhalt, "Bilder"); break;
            default: Zaehle(inhalt, o.Typ); break;
        }
    }

    private static void Zaehle(DxfInhalt inhalt, string art) =>
        inhalt.Uebersprungen[art] = inhalt.Uebersprungen.GetValueOrDefault(art) + 1;

    /// <summary>Polylinie mit Bögen (bulge = tan(Öffnungswinkel/4)): gerade Abschnitte als Polylinie, Bögen einzeln.</summary>
    private static IEnumerable<Element> Polylinie(List<Vec2> p, List<double> bulge, bool zu)
    {
        if (p.Count < 2) yield break;
        if (bulge.All(b => Math.Abs(b) < 1e-12))
        {
            var pts = p.Where((q, k) => k == 0 || Vec2.Abstand(q, p[k - 1]) > 1e-9).ToList();
            if (zu && pts.Count > 1 && Vec2.Abstand(pts[0], pts[^1]) < 1e-9) pts.RemoveAt(pts.Count - 1);
            if (pts.Count >= 2) yield return new Polylinie { Punkte = pts, Geschlossen = zu && pts.Count > 2 };
            yield break;
        }
        var lauf = new List<Vec2> { p[0] };
        var n = zu ? p.Count : p.Count - 1;
        for (var k = 0; k < n; k++)
        {
            var a = p[k];
            var e = p[(k + 1) % p.Count];
            if (Vec2.Abstand(a, e) < 1e-9) continue;
            var b = bulge[k];
            if (Math.Abs(b) < 1e-12) { lauf.Add(e); continue; }
            if (lauf.Count >= 2) yield return new Polylinie { Punkte = lauf };
            lauf = [e];
            yield return AusBulge(a, e, b);
        }
        if (lauf.Count >= 2) yield return new Polylinie { Punkte = lauf };
    }

    public static Bogen AusBulge(Vec2 a, Vec2 e, double bulge)
    {
        var theta = 4 * Math.Atan(bulge);
        var sehne = e - a;
        var c = sehne.Laenge;
        var mitte = Vec2.Mitte(a, e) + sehne.Senkrecht() * (1 / c) * (c / 2 / Math.Tan(theta / 2));
        var r = Math.Abs(c / 2 / Math.Sin(theta / 2));
        var wa = (a - mitte).Winkel * 180 / Math.PI;
        var we = (e - mitte).Winkel * 180 / Math.PI;
        return bulge > 0
            ? new Bogen { Mitte = mitte, Radius = r, StartGrad = wa, EndGrad = we }
            : new Bogen { Mitte = mitte, Radius = r, StartGrad = we, EndGrad = wa };
    }

    /// <summary>B-Spline (auch rational) mit de Boor auswerten; ohne Knoten die Stützpunkte verbinden.</summary>
    private static List<Vec2> Spline(Objekt o)
    {
        var grad = o.I(71, 3);
        var knoten = o.Gruppen.Where(g => g.Code == 40).Select(g => double.Parse(g.Wert, Inv)).ToList();
        var gewichte = o.Gruppen.Where(g => g.Code == 41).Select(g => double.Parse(g.Wert, Inv)).ToList();
        var kp = Paare(o, 10);
        if (kp.Count < 2 || knoten.Count != kp.Count + grad + 1)
        {
            var fit = Paare(o, 11);
            return fit.Count >= 2 ? fit : kp;
        }
        var w = gewichte.Count == kp.Count ? gewichte : Enumerable.Repeat(1.0, kp.Count).ToList();
        var u0 = knoten[grad];
        var u1 = knoten[kp.Count];
        var schritte = Math.Clamp(kp.Count * 8, 16, 400);
        var erg = new List<Vec2>(schritte + 1);
        for (var s = 0; s <= schritte; s++)
        {
            var u = u0 + (u1 - u0) * s / schritte;
            var k = grad;
            while (k < kp.Count - 1 && u >= knoten[k + 1]) k++;
            var dx = new double[grad + 1];
            var dy = new double[grad + 1];
            var dw = new double[grad + 1];
            for (var j = 0; j <= grad; j++)
            {
                var idx = k - grad + j;
                dw[j] = w[idx]; dx[j] = kp[idx].X * w[idx]; dy[j] = kp[idx].Y * w[idx];
            }
            for (var r = 1; r <= grad; r++)
            for (var j = grad; j >= r; j--)
            {
                var i = k - grad + j;
                var nenner = knoten[i + grad - r + 1] - knoten[i];
                var alpha = nenner < 1e-12 ? 0 : (u - knoten[i]) / nenner;
                dx[j] = (1 - alpha) * dx[j - 1] + alpha * dx[j];
                dy[j] = (1 - alpha) * dy[j - 1] + alpha * dy[j];
                dw[j] = (1 - alpha) * dw[j - 1] + alpha * dw[j];
            }
            if (Math.Abs(dw[grad]) > 1e-12) erg.Add(new(dx[grad] / dw[grad], dy[grad] / dw[grad]));
        }
        return erg;
    }

    private static List<Vec2> Paare(Objekt o, int code)
    {
        var l = new List<Vec2>();
        double? x = null;
        foreach (var (c, wert) in o.Gruppen)
        {
            if (c == code) x = double.Parse(wert, Inv);
            else if (c == code + 10 && x is double px) { l.Add(new(px, double.Parse(wert, Inv))); x = null; }
        }
        return l;
    }

    // ---------------------------------------------------------------- Texte

    private static string Sonderzeichen(string s)
    {
        s = Regex.Replace(s, @"\\U\+([0-9A-Fa-f]{4})", m => ((char)Convert.ToInt32(m.Groups[1].Value, 16)).ToString());
        s = Regex.Replace(s, "%%[cC]", "Ø");
        s = Regex.Replace(s, "%%[dD]", "°");
        s = Regex.Replace(s, "%%[pP]", "±");
        s = Regex.Replace(s, "%%[uUoOkK]", "");
        s = s.Replace("%%%", "%");
        return s;
    }

    private static string Klartext(string s) => Sonderzeichen(s);

    /// <summary>MText-Formatierung entfernen: Absätze werden Zeilen, Schrift- und Farbbefehle fallen weg.</summary>
    public static string MText(string s)
    {
        s = Sonderzeichen(s);
        s = s.Replace(@"\\", "\u0001").Replace(@"\{", "\u0002").Replace(@"\}", "\u0003");
        s = Regex.Replace(s, @"\\[Pp]", "\n");
        // Hoch-/Tiefstellung und Brüche: \S2^; = ², \S1/2; = 1/2
        s = Regex.Replace(s, @"\\S([^;^/#]*)([\^/#])([^;]*);", m =>
            m.Groups[2].Value == "^" && m.Groups[3].Value.Trim().Length == 0
                ? m.Groups[1].Value switch { "2" => "²", "3" => "³", var x => x }
                : m.Groups[1].Value + "/" + m.Groups[3].Value);
        s = Regex.Replace(s, @"\\[ACcFfHhQqTtWwp][^;]*;", "");
        s = Regex.Replace(s, @"\\[LlOoKkNn]", "");
        s = s.Replace(@"\~", " ").Replace("{", "").Replace("}", "");
        return s.Replace("\u0001", "\\").Replace("\u0002", "{").Replace("\u0003", "}").Trim('\n');
    }

    // ---------------------------------------------------------------- Darstellung

    public static Linientyp Linie(string? name)
    {
        var n = (name ?? "").ToUpperInvariant();
        if (n.Contains("DASHDOT") || n.Contains("CENTER") || n.Contains("ACHS") || n.Contains("STRICHPUNKT") || n.Contains("DIVIDE") || n.Contains("PHANTOM"))
            return Linientyp.Strichpunkt;
        if (n.Contains("DASH") || n.Contains("HIDDEN") || n.Contains("STRICH") || n.Contains("VERDECKT"))
            return Linientyp.Gestrichelt;
        if (n.Contains("DOT") || n.Contains("PUNKT"))
            return Linientyp.Punktiert;
        return Linientyp.Durchgezogen;
    }

    /// <summary>AutoCAD-Farbindex nach #RRGGBB (Weiß wird auf Papier Schwarz).</summary>
    public static string AciFarbe(int aci)
    {
        (int r, int g, int b) rgb = aci switch
        {
            1 => (255, 0, 0), 2 => (255, 255, 0), 3 => (0, 255, 0), 4 => (0, 255, 255),
            5 => (0, 0, 255), 6 => (255, 0, 255), 7 or 0 or 256 or 255 => (0, 0, 0),
            8 => (128, 128, 128), 9 => (192, 192, 192),
            >= 250 and <= 254 => Grau(new[] { 51, 91, 132, 173, 214 }[aci - 250]),
            >= 10 and < 250 => Bunt(aci),
            _ => (0, 0, 0),
        };
        // Gelb und Hellgrün sind auf weißem Papier kaum lesbar: abdunkeln
        if (rgb.r + rgb.g + rgb.b > 600) rgb = ((int)(rgb.r * 0.7), (int)(rgb.g * 0.7), (int)(rgb.b * 0.7));
        return $"#{rgb.r:X2}{rgb.g:X2}{rgb.b:X2}";

        static (int, int, int) Grau(int v) => (v, v, v);

        static (int, int, int) Bunt(int aci)
        {
            var farbton = (aci / 10 - 1) * 15.0;
            var stufe = aci % 10;
            var v = (stufe / 2) switch { 0 => 1.0, 1 => 0.8, 2 => 0.6, 3 => 0.5, _ => 0.3 };
            var s = stufe % 2 == 0 ? 1.0 : 0.5;
            var c = v * s;
            var x = c * (1 - Math.Abs(farbton / 60 % 2 - 1));
            var mm = v - c;
            var (r, g, b) = (int)(farbton / 60) switch
            {
                0 => (c, x, 0.0), 1 => (x, c, 0.0), 2 => (0.0, c, x), 3 => (0.0, x, c), 4 => (x, 0.0, c), _ => (c, 0.0, x),
            };
            return ((int)((r + mm) * 255), (int)((g + mm) * 255), (int)((b + mm) * 255));
        }
    }

    // ---------------------------------------------------------------- Übernehmen

    /// <summary>
    /// Elemente in die Zeichnung übernehmen: auf mm skalieren, Texthöhen auf Papier-mm umrechnen, Ebenen „DXF: …“ anlegen.
    /// Als Unterlage sind alle Ebenen grau, dünn und gesperrt (fangen geht, auswählen nicht).
    /// </summary>
    public static (List<Ebene> Ebenen, List<Element> Elemente) Uebernehmen(Zeichnung z, DxfInhalt inhalt, double einheit, bool alsUnterlage, Vec2 verschiebung)
    {
        var m = Abbildung.Skalierung(Vec2.Null, einheit).Dann(Abbildung.Verschiebung(verschiebung));
        var ebenen = new Dictionary<string, Ebene>(StringComparer.OrdinalIgnoreCase);
        var elemente = new List<Element>();
        foreach (var e in inhalt.Elemente)
        {
            var dxfEbene = inhalt.Ebenen.GetValueOrDefault(e.Ebene) ?? new DxfEbene(e.Ebene, "#000000", Linientyp.Durchgezogen, true);
            var name = "DXF: " + dxfEbene.Name;
            if (!ebenen.ContainsKey(name))
                ebenen[name] = new Ebene
                {
                    Name = name,
                    Farbe = alsUnterlage ? "#8C8C8C" : dxfEbene.Farbe,
                    Strichstaerke = alsUnterlage ? 0.13 : 0.18,
                    Linientyp = dxfEbene.Linientyp,
                    Sichtbar = dxfEbene.Sichtbar,
                    Gesperrt = alsUnterlage,
                };
            var n = e.Abgebildet(m);
            n.Id = Guid.NewGuid();
            n.Ebene = name;
            n.Farbe = alsUnterlage ? null : e.Farbe;
            n.Linientyp = e.Linientyp;
            if (n is Text t) t.Hoehe = Math.Max(0.5, t.Hoehe * einheit / z.Massstab);
            elemente.Add(n);
        }
        return (ebenen.Values.Where(x => z.Ebenen.All(v => v.Name != x.Name)).ToList(), elemente);
    }
}
