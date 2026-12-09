using System.Text;
using Holzwerk.Core.Bearbeitung;
using Holzwerk.Core.Export;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Import;
using Holzwerk.Core.Modell;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Tests;

public class DxfImportTests
{
    /// <summary>Kleine DXF aus Gruppen (Code, Wert) zusammenbauen.</summary>
    private static string Dxf(params object[] g)
    {
        var sb = new StringBuilder();
        for (var i = 0; i < g.Length; i += 2) sb.Append(g[i]).Append("\r\n").Append(Convert.ToString(g[i + 1], System.Globalization.CultureInfo.InvariantCulture)).Append("\r\n");
        return sb.ToString();
    }

    private static string Entities(params object[] g) =>
        Dxf([0, "SECTION", 2, "ENTITIES", .. g, 0, "ENDSEC", 0, "EOF"]);

    [Fact]
    public void Linie_Kreis_Bogen_und_Ebenen()
    {
        var text = Dxf(
            0, "SECTION", 2, "HEADER", 9, "$INSUNITS", 70, 6, 0, "ENDSEC",
            0, "SECTION", 2, "TABLES", 0, "TABLE", 2, "LAYER",
            0, "LAYER", 2, "Wände", 70, 0, 62, 1, 6, "CONTINUOUS",
            0, "LAYER", 2, "Achsen", 70, 0, 62, -3, 6, "DASHDOT",
            0, "ENDTAB", 0, "ENDSEC",
            0, "SECTION", 2, "ENTITIES",
            0, "LINE", 8, "Wände", 10, 0.0, 20, 0.0, 11, 5.0, 21, 0.0,
            0, "CIRCLE", 8, "Achsen", 10, 1.0, 20, 1.0, 40, 0.5,
            0, "ARC", 8, "0", 10, 0.0, 20, 0.0, 40, 2.0, 50, 0.0, 51, 90.0,
            0, "ENDSEC", 0, "EOF");
        var inhalt = DxfImport.Lese(text);
        Assert.Equal(1000, inhalt.EinheitAusDatei);
        Assert.Equal(3, inhalt.Elemente.Count);
        Assert.Equal("#FF0000", inhalt.Ebenen["Wände"].Farbe);
        Assert.False(inhalt.Ebenen["Achsen"].Sichtbar); // negative Farbe = ausgeschaltet
        Assert.Equal(Linientyp.Strichpunkt, inhalt.Ebenen["Achsen"].Linientyp);

        var z = Zeichnung.Eingabeplan();
        var (ebenen, elemente) = DxfImport.Uebernehmen(z, inhalt, 1000, true, Vec2.Null);
        var l = elemente.OfType<Linie>().Single();
        Assert.Equal(new Vec2(5000, 0), l.B);
        Assert.Equal("DXF: Wände", l.Ebene);
        Assert.Equal(500, elemente.OfType<Kreis>().Single().Radius, 9);
        Assert.All(ebenen, e => Assert.True(e.Gesperrt));
        Assert.Contains(ebenen, e => e.Name == "DXF: 0");
    }

    [Fact]
    public void LwPolylinie_mit_Bulge_wird_Bogen()
    {
        // Rechteck 2 × 1 mit Halbkreis auf der rechten Seite (bulge 1 = 180°)
        var inhalt = DxfImport.Lese(Entities(
            0, "LWPOLYLINE", 8, "0", 90, 4, 70, 1,
            10, 0.0, 20, 0.0,
            10, 2.0, 20, 0.0, 42, 1.0,
            10, 2.0, 20, 1.0,
            10, 0.0, 20, 1.0));
        var bogen = inhalt.Elemente.OfType<Bogen>().Single();
        Assert.Equal(new Vec2(2, 0.5), new Vec2(Math.Round(bogen.Mitte.X, 9), Math.Round(bogen.Mitte.Y, 9)));
        Assert.Equal(0.5, bogen.Radius, 9);
        // Gegen den Uhrzeigersinn von (2,0) nach (2,1): Bogen geht rechts herum über x = 2,5
        var k = bogen.AlsKurve();
        Assert.Equal(2.5, k.PunktBei((k.Start + k.Ende) / 2).X, 9);
        var linien = inhalt.Elemente.OfType<Polylinie>().Sum(p => p.Strecken().Count());
        Assert.Equal(3, linien); // unten, oben, links (Schluss)
    }

    [Fact]
    public void Block_mit_Drehung_Massstab_und_Ebene_0()
    {
        var text = Dxf(
            0, "SECTION", 2, "BLOCKS",
            0, "BLOCK", 2, "Stuetze", 10, 0.0, 20, 0.0,
            0, "LINE", 8, "0", 10, 0.0, 20, 0.0, 11, 1.0, 21, 0.0,
            0, "ENDBLK",
            0, "ENDSEC",
            0, "SECTION", 2, "ENTITIES",
            0, "INSERT", 8, "Tragwerk", 2, "Stuetze", 10, 10.0, 20, 5.0, 41, 2.0, 42, 2.0, 50, 90.0,
            0, "ENDSEC", 0, "EOF");
        var l = DxfImport.Lese(text).Elemente.OfType<Linie>().Single();
        Assert.Equal("Tragwerk", l.Ebene);
        Assert.Equal(10, l.A.X, 9); Assert.Equal(5, l.A.Y, 9);
        Assert.Equal(10, l.B.X, 9); Assert.Equal(7, l.B.Y, 9);
    }

    [Fact]
    public void Gespiegelter_Bogen_mit_Extrusion_minus_Z()
    {
        var b = DxfImport.Lese(Entities(0, "ARC", 8, "0", 10, 5.0, 20, 0.0, 40, 1.0, 50, 0.0, 51, 90.0, 210, 0.0, 220, 0.0, 230, -1.0))
            .Elemente.OfType<Bogen>().Single();
        Assert.Equal(-5, b.Mitte.X, 9);
        var k = b.AlsKurve();
        var mitte = k.PunktBei((k.Start + k.Ende) / 2);
        Assert.True(mitte.X < -5 && mitte.Y > 0); // Viertelkreis oben links statt oben rechts
    }

    [Fact]
    public void Texte_MText_und_Sonderzeichen()
    {
        var inhalt = DxfImport.Lese(Entities(
            0, "TEXT", 8, "T", 10, 0.0, 20, 0.0, 40, 0.25, 1, "%%c 12",
            0, "MTEXT", 8, "T", 10, 0.0, 20, 5.0, 40, 0.2, 71, 7, 1, @"{\fArial|b1;Wohnen}\PFl\U+00E4che 24,5 m\S2^;"));
        var t = inhalt.Elemente.OfType<Text>().ToList();
        Assert.Equal("Ø 12", t[0].Inhalt);
        Assert.Equal("Wohnen\nFläche 24,5 m²", t[1].Inhalt);
        var z = Zeichnung.Eingabeplan(); // 1:100
        var (_, el) = DxfImport.Uebernehmen(z, inhalt, 1000, true, Vec2.Null);
        Assert.Equal(2.5, el.OfType<Text>().First().Hoehe, 9); // 0,25 m bei 1:100 = 2,5 mm auf dem Papier
    }

    [Fact]
    public void Altes_Polyline_mit_Vertex_und_Papierbereich()
    {
        var inhalt = DxfImport.Lese(Entities(
            0, "POLYLINE", 8, "0", 66, 1, 70, 1,
            0, "VERTEX", 8, "0", 10, 0.0, 20, 0.0,
            0, "VERTEX", 8, "0", 10, 4.0, 20, 0.0,
            0, "VERTEX", 8, "0", 10, 4.0, 20, 3.0,
            0, "SEQEND",
            0, "LINE", 8, "Plankopf", 67, 1, 10, 0.0, 20, 0.0, 11, 1.0, 21, 1.0,
            0, "HATCH", 8, "0",
            0, "LINE", 8, "0", 10, 0.0, 20, 0.0, 11, 0.0, 21, 3.0));
        var p = inhalt.Elemente.OfType<Polylinie>().Single();
        Assert.True(p.Geschlossen);
        Assert.Equal(3, p.Punkte.Count);
        Assert.Single(inhalt.Elemente.OfType<Linie>()); // Papierbereich übersprungen
        Assert.Equal(1, inhalt.Uebersprungen["Schraffuren"]);
    }

    [Fact]
    public void Einheit_wird_geschaetzt()
    {
        var z = Zeichnung.Eingabeplan();
        var inMetern = DxfImport.Lese(Entities(0, "LINE", 8, "0", 10, 0.0, 20, 0.0, 11, 12.5, 21, 9.0));
        Assert.Null(inMetern.EinheitAusDatei);
        Assert.Equal(1000, inMetern.VermuteteEinheit(z));
        var inMm = DxfImport.Lese(Entities(0, "LINE", 8, "0", 10, 0.0, 20, 0.0, 11, 12500.0, 21, 9000.0));
        Assert.Equal(1, inMm.VermuteteEinheit(z));
    }

    [Fact]
    public void DWG_gibt_verstaendliche_Meldung()
    {
        var ex = Assert.Throws<DxfImport.DxfFehler>(() => DxfImport.Lese(Encoding.ASCII.GetBytes("AC1032xxxxxxxxxxxxxxxx")));
        Assert.Contains("DXF", ex.Message);
    }

    [Fact]
    public void Rundlauf_Export_und_Import()
    {
        var z = Beispiele.Grundriss();
        var dxf = DxfExport.Erzeuge(z);
        var inhalt = DxfImport.Lese(Encoding.Latin1.GetBytes(dxf));
        Assert.Equal(1, inhalt.EinheitAusDatei);
        Assert.True(inhalt.Elemente.Count > 20);

        var original = z.Ausdehnung();
        var r = inhalt.Ausdehnung(z);
        Assert.InRange(r.MinX, original.MinX - 1000, original.MaxX);
        Assert.InRange(r.MaxX, original.MinX, original.MaxX + 1000);
        Assert.InRange(r.MaxY, original.MinY, original.MaxY + 1000);

        // In den Editor übernehmen, Unterlage entfernen, rückgängig
        var ed = new Editor(new Projekt());
        var vorher = ed.Zeichnung.Elemente.Count;
        var (eb, el) = DxfImport.Uebernehmen(ed.Zeichnung, inhalt, 1, true, Vec2.Null);
        ed.Importieren(eb, el, "DXF eingelesen");
        Assert.Equal(vorher + el.Count, ed.Zeichnung.Elemente.Count);
        Assert.Empty(Auswahl.ImRahmen(ed.Zeichnung, new(-1e9, -1e9), new(1e9, 1e9))); // gesperrt
        Assert.Equal(el.Count, ed.UnterlageEntfernen());
        Assert.DoesNotContain(ed.Zeichnung.Ebenen, x => x.Name.StartsWith("DXF: "));
        ed.Rueckgaengig();
        Assert.Equal(vorher + el.Count, ed.Zeichnung.Elemente.Count);
    }
}
