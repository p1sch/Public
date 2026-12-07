using System.Text.Json.Serialization;
using Holzwerk.Core.Geometrie;
using Holzwerk.Core.Modell;

namespace Holzwerk.Core.Assistenten;

/// <summary>
/// Parametrisches Pfettendach (Sattel- oder Pultdach). Die Bauteile werden nicht
/// gespeichert, sondern immer aus den Parametern erzeugt: Wird die Neigung
/// geändert, passen sich alle Sparren und Pfetten automatisch an.
///
/// Koordinaten: Ursprung = Außenecke Fußpfette Traufe vorne links, Oberkante Fußpfette.
/// X = entlang First (Gebäudelänge), Y = quer (Gebäudebreite), Z = oben.
/// </summary>
public sealed class Satteldach
{
    public Guid Id { get; init; } = Guid.NewGuid();
    public string Name { get; set; } = "Dach";
    public bool Pultdach { get; set; }

    /// <summary>Gebäudelänge entlang First, Außenkante Fußpfetten (mm).</summary>
    public double Laenge { get; set; } = 10000;

    /// <summary>Abstand Außenkante Fußpfette zu Außenkante Fußpfette quer (mm).</summary>
    public double Breite { get; set; } = 8000;

    public double NeigungGrad { get; set; } = 35;
    public double UeberstandTraufe { get; set; } = 600;   // horizontal
    public double UeberstandOrtgang { get; set; } = 400;
    public double SparrenabstandMax { get; set; } = 800;  // Achsabstand
    public Vec3 Ursprung { get; set; } = Vec3.Null;

    public Querschnitt Sparren { get; set; } = new(80, 200);
    public Querschnitt Fusspfette { get; set; } = new(140, 140);
    public Querschnitt Firstpfette { get; set; } = new(160, 240);
    public Material Material { get; set; } = Material.KvhC24;

    /// <summary>Optional Mittelpfetten (nur Satteldach), Abstand von Traufe horizontal; 0 = keine.</summary>
    public double MittelpfetteAbstand { get; set; }
    public Querschnitt Mittelpfette { get; set; } = new(140, 200);

    /// <summary>Abstand Oberkante Rohdecke bis Unterkante Fußpfette (mm). Bestimmt, wo die Pfosten stehen.</summary>
    public double Kniestock { get; set; }

    /// <summary>Maximaler Abstand der Pfosten unter First-/Mittelpfetten (mm); 0 = keine Pfosten.</summary>
    public double PfostenAbstandMax { get; set; }
    public Querschnitt Pfosten { get; set; } = new(140, 140);

    /// <summary>Höhe Unterkante Kehlbalken über Oberkante Fußpfette (mm); 0 = keine. Nur Satteldach.</summary>
    public double KehlbalkenHoehe { get; set; }
    public Querschnitt Kehlbalken { get; set; } = new(60, 180);

    /// <summary>Statt eines Kehlbalkens je Sparrenpaar beidseitig je eine Zange.</summary>
    public bool Zangen { get; set; }

    /// <summary>Oberkante Rohdecke relativ zum Ursprung (Oberkante Fußpfette).</summary>
    [JsonIgnore]
    public double DeckeZ => -Fusspfette.Hoehe - Kniestock;

    [JsonIgnore]
    public double Neigung => NeigungGrad * Math.PI / 180;

    /// <summary>Horizontale Spannweite eines Sparrens von Außenkante Fußpfette bis First (bzw. bis zur anderen Seite beim Pultdach).</summary>
    [JsonIgnore]
    public double Lauf => Pultdach ? Breite : Breite / 2;

    /// <summary>Höhe der Sparrenunterkante am First über Oberkante Fußpfette.</summary>
    [JsonIgnore]
    public double Firsthoehe => Lauf * Math.Tan(Neigung);

    /// <summary>Anzahl Sparren je Dachseite, gleichmäßig verteilt.</summary>
    [JsonIgnore]
    public int SparrenAnzahl
    {
        get
        {
            var nutz = Laenge + 2 * UeberstandOrtgang - Sparren.Breite;
            return Math.Max(2, (int)Math.Ceiling(nutz / SparrenabstandMax - 1e-9) + 1);
        }
    }

    [JsonIgnore]
    public double Sparrenabstand => (Laenge + 2 * UeberstandOrtgang - Sparren.Breite) / (SparrenAnzahl - 1);

    public void Pruefe()
    {
        if (Laenge <= 0 || Breite <= 0) throw new ArgumentException("Länge und Breite müssen größer 0 sein.");
        if (NeigungGrad is <= 0 or >= 80) throw new ArgumentException("Neigung muss zwischen 0° und 80° liegen.");
        if (SparrenabstandMax < Sparren.Breite) throw new ArgumentException("Sparrenabstand ist kleiner als die Sparrenbreite.");
        if (Kniestock < 0) throw new ArgumentException("Kniestock darf nicht negativ sein.");
        if (PfostenAbstandMax is > 0 and < 500) throw new ArgumentException("Pfostenabstand: mindestens 500 mm (oder 0 = keine Pfosten).");
        if (!Pultdach && KehlbalkenHoehe > 0 && KehlbalkenHoehe + Kehlbalken.Hoehe >= Firsthoehe)
            throw new ArgumentException("Kehlbalken liegt über dem First – Höhe verringern.");
    }

    public IReadOnlyList<Stab> Erzeuge()
    {
        Pruefe();
        var liste = new List<Stab>();
        var t = Math.Tan(Neigung);
        var o = Ursprung;
        var xA = -UeberstandOrtgang;
        var xE = Laenge + UeberstandOrtgang;

        Stab Neu(BauteilTyp typ, string bez, Vec3 a, Vec3 b, Querschnitt q, Vec3? hoch = null, double zugabe = 0) => new()
        {
            Typ = typ, Bezeichnung = bez, Start = o + a, Ende = o + b, Querschnitt = q, Material = Material,
            Hochrichtung = hoch ?? Vec3.EinsZ, Zuschnittzugabe = zugabe, ErzeugtVon = Id,
        };

        // Fußpfetten: Oberkante auf z = 0, Außenkante bündig mit y = 0 bzw. y = Breite
        var fz = -Fusspfette.Hoehe;
        liste.Add(Neu(BauteilTyp.Fusspfette, "Fußpfette vorne",
            new(xA, Fusspfette.Breite / 2, fz), new(xE, Fusspfette.Breite / 2, fz), Fusspfette));
        if (!Pultdach)
            liste.Add(Neu(BauteilTyp.Fusspfette, "Fußpfette hinten",
                new(xA, Breite - Fusspfette.Breite / 2, fz), new(xE, Breite - Fusspfette.Breite / 2, fz), Fusspfette));

        // Oberer Abschluss: Firstpfette (Satteldach) bzw. hintere Pfette (Pultdach) unter der Sparrenunterkante.
        if (Pultdach)
        {
            var y = Breite - Fusspfette.Breite / 2;
            var z = (Breite - Fusspfette.Breite / 2) * t - Fusspfette.Hoehe;
            liste.Add(Neu(BauteilTyp.Pfette, "Pfette hoch", new(xA, y, z), new(xE, y, z), Fusspfette));
        }
        else
        {
            var z = Lauf * t - Firstpfette.Hoehe;
            liste.Add(Neu(BauteilTyp.Firstpfette, "Firstpfette", new(xA, Lauf, z), new(xE, Lauf, z), Firstpfette));
        }

        // Mittelpfetten
        if (!Pultdach && MittelpfetteAbstand > 0 && MittelpfetteAbstand < Lauf)
        {
            foreach (var (y, seite) in new[] { (MittelpfetteAbstand, "vorne"), (Breite - MittelpfetteAbstand, "hinten") })
            {
                var z = MittelpfetteAbstand * t - Mittelpfette.Hoehe;
                liste.Add(Neu(BauteilTyp.Mittelpfette, $"Mittelpfette {seite}", new(xA, y, z), new(xE, y, z), Mittelpfette));
            }
        }

        // Sparren: Unterkante liegt auf den Pfetten. Achse = Mitte Unterkante.
        // Zugabe am First für den Lotschnitt: Oberkante ist um h·tan(α) länger.
        var zugabeFirst = Pultdach ? 0 : Sparren.Hoehe * t;
        var ueb = UeberstandTraufe;
        var n = SparrenAnzahl;
        var abstand = Sparrenabstand;
        for (var i = 0; i < n; i++)
        {
            var x = xA + Sparren.Breite / 2 + i * abstand;
            var nr = i + 1;
            // vordere Seite: von Traufe (y = -ü) bis First (y = Lauf)
            var hochV = new Vec3(0, -Math.Sin(Neigung), Math.Cos(Neigung));
            liste.Add(Neu(BauteilTyp.Sparren, $"Sparren {nr} vorne",
                new(x, -ueb, -ueb * t), new(x, Lauf, Lauf * t), Sparren, hochV, zugabeFirst));
            if (Pultdach)
            {
                // Pultdach: Sparren läuft über die ganze Breite plus Überstand hinten
                var s = liste[^1];
                s.Ende = o + new Vec3(x, Breite + ueb, (Breite + ueb) * t);
                s.Bezeichnung = $"Sparren {nr}";
            }
            else
            {
                var hochH = new Vec3(0, Math.Sin(Neigung), Math.Cos(Neigung));
                liste.Add(Neu(BauteilTyp.Sparren, $"Sparren {nr} hinten",
                    new(x, Breite + ueb, -ueb * t), new(x, Lauf, Lauf * t), Sparren, hochH, zugabeFirst));
            }
        }
        // Pfosten unter First-/Mittelpfetten (bzw. hoher Pfette beim Pultdach)
        if (PfostenAbstandMax > 0)
        {
            var pfetten = liste.Where(p => p.Typ is BauteilTyp.Firstpfette or BauteilTyp.Mittelpfette
                                           || (Pultdach && p.Typ == BauteilTyp.Pfette)).ToList();
            var felder = Math.Max(1, (int)Math.Ceiling((Laenge - Pfosten.Breite) / PfostenAbstandMax - 1e-9));
            var schritt = (Laenge - Pfosten.Breite) / felder;
            foreach (var pf in pfetten)
            {
                var y = pf.Start.Y - o.Y;
                var oben = pf.Start.Z - o.Z; // Unterkante Pfette
                if (oben - DeckeZ < 100) continue;
                for (var i = 0; i <= felder; i++)
                {
                    var x = Pfosten.Breite / 2 + i * schritt;
                    var st = Neu(BauteilTyp.Stuetze, $"Pfosten {i + 1} unter {pf.Bezeichnung}",
                        new(x, y - Pfosten.Hoehe / 2, DeckeZ), new(x, y - Pfosten.Hoehe / 2, oben), Pfosten, new Vec3(0, 1, 0));
                    // Achse = Mitte der Unterkante → bei Stützen Mitte der Seite; Hochrichtung Y zentriert den Querschnitt
                    liste.Add(st);
                }
            }
        }

        // Kehlbalken / Zangen: waagrecht, seitlich an jedem Sparrenpaar, bündig mit Sparrenoberkante
        if (!Pultdach && KehlbalkenHoehe > 0)
        {
            var zOben = KehlbalkenHoehe + Kehlbalken.Hoehe;
            var yAussen = (zOben - Sparren.Hoehe / Math.Cos(Neigung)) / t; // Schnitt mit Sparrenoberkante
            var y0 = Math.Max(0, yAussen);
            var versatz = (Sparren.Breite + Kehlbalken.Breite) / 2;
            for (var i = 0; i < n; i++)
            {
                var x = xA + Sparren.Breite / 2 + i * abstand;
                var seiten = Zangen ? new[] { -versatz, versatz } : new[] { versatz };
                var nrZ = 0;
                foreach (var dx in seiten)
                {
                    nrZ++;
                    var typ = Zangen ? BauteilTyp.Zange : BauteilTyp.Kehlbalken;
                    var bez = Zangen ? $"Zange {i + 1}.{nrZ}" : $"Kehlbalken {i + 1}";
                    liste.Add(Neu(typ, bez, new(x + dx, y0, KehlbalkenHoehe), new(x + dx, Breite - y0, KehlbalkenHoehe), Kehlbalken));
                }
            }
        }

        return liste;
    }
}
