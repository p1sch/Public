using System.Windows.Media;
using System.Windows.Media.Media3D;
using HelixToolkit.Wpf;
using Holzwerk.Core.Modell;

namespace Holzwerk.App;

/// <summary>Baut aus den Stäben ein 3D-Modell (1 Einheit = 1 m).</summary>
public static class Modell3D
{
    public static Color Farbe(BauteilTyp typ) => typ switch
    {
        BauteilTyp.Sparren => Color.FromRgb(0xD9, 0xA4, 0x65),
        BauteilTyp.Firstpfette or BauteilTyp.Fusspfette or BauteilTyp.Mittelpfette or BauteilTyp.Pfette
            => Color.FromRgb(0xB0, 0x72, 0x3A),
        BauteilTyp.Stuetze => Color.FromRgb(0x8C, 0x5A, 0x2B),
        _ => Color.FromRgb(0xC8, 0x92, 0x55),
    };

    public static (Model3DGroup gruppe, Dictionary<GeometryModel3D, Stab> zuordnung) Erzeuge(IEnumerable<Stab> staebe, Stab? auswahl)
    {
        var gruppe = new Model3DGroup();
        var map = new Dictionary<GeometryModel3D, Stab>();
        foreach (var s in staebe)
        {
            if (s.Achslaenge < 1) continue;
            var e = s.Eckpunkte().Select(p => new Point3D(p.X / 1000, p.Y / 1000, p.Z / 1000)).ToArray();
            // Quader aus 6 Flächen (0-3 Start, 4-7 Ende), je Fläche eigene Ecken für harte Kanten
            var mesh = new MeshGeometry3D();
            void Flaeche(int a, int b, int c, int d)
            {
                var i = mesh.Positions.Count;
                foreach (var k in new[] { a, b, c, d }) mesh.Positions.Add(e[k]);
                foreach (var k in new[] { 0, 1, 2, 0, 2, 3 }) mesh.TriangleIndices.Add(i + k);
            }
            Flaeche(0, 1, 2, 3);
            Flaeche(7, 6, 5, 4);
            Flaeche(0, 4, 5, 1);
            Flaeche(1, 5, 6, 2);
            Flaeche(2, 6, 7, 3);
            Flaeche(3, 7, 4, 0);
            mesh.Freeze();
            var farbe = ReferenceEquals(s, auswahl) ? Colors.DodgerBlue : Farbe(s.Typ);
            var mat = MaterialHelper.CreateMaterial(farbe);
            var gm = new GeometryModel3D(mesh, mat) { BackMaterial = mat };
            gruppe.Children.Add(gm);
            map[gm] = s;
        }
        return (gruppe, map);
    }
}
