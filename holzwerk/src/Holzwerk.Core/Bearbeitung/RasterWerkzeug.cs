using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Zeichnen;

namespace Holzwerk.Core.Bearbeitung;

/// <summary>Rasterursprung mit einem Klick setzen oder das Raster an einer Linie ausrichten.</summary>
public sealed class RasterWerkzeug(bool ausrichten) : Werkzeug
{
    public override string Name => "Raster";
    public override string Hinweis => ausrichten
        ? "Raster ausrichten: eine Linie anklicken – Esc: abbrechen"
        : "Rasterursprung: Punkt anklicken oder #x;y eingeben – Esc: abbrechen";

    public override bool WaehltElement => ausrichten;

    public override void Klick(Vec2 p)
    {
        if (!ausrichten)
        {
            Z.Raster.Ursprung = p;
        }
        else
        {
            var tol = Math.Max(Editor.Toleranz, 1e-6);
            var kante = Z.Elemente.Where(Z.Sichtbar).SelectMany(e => e.Kurven(Z)).OfType<Strecke>()
                .Where(s => s.Laenge > 1e-6 && s.Abstand(p) <= tol).MinBy(s => s.Abstand(p));
            if (kante is null) { Editor.Meldung = "Hier ist keine gerade Linie."; return; }
            // Ein Raster sieht nach 90° wieder gleich aus: Winkel zwischen −45° und 45° halten
            var w = (kante.B - kante.A).Winkel * 180 / Math.PI;
            Z.Raster.WinkelGrad = Math.Round(w - 90 * Math.Round(w / 90), 6);
        }
        Beenden();
        Editor.RasterGeaendert();
    }
}
