# Holzwerk

Schlankes Holzbau-CAD für Windows, für die Zimmerei.
Holzwerk ist ein Arbeitstitel. Das Programm hat einen eigenen Namen und ein eigenes Aussehen, angelehnt ist nur der Funktionsumfang großer BIM-Programme.

## Stand (v0.2): 2D-Zeichnen

Der Schwerpunkt liegt jetzt auf **2D-Detailzeichnungen und Eingabeplänen**. Der Dach-Assistent ruht, 3D kommt später.

- **Zeichnungen:** Ein Projekt kann mehrere Zeichnungen enthalten, z. B. Details im Maßstab 1:10 und Pläne im Maßstab 1:100 mit Baumaß.
- **Werkzeuge:** Linie, Polylinie, Rechteck, Kreis, Bogen, Bemaßung (mit Maßkette), Text, Schraffur und Kantholz.
  - Verschieben, Kopieren, Drehen und Spiegeln.
  - Parallele, Stutzen, Dehnen und Messen.
- **Schichtaufbau (Taste U):** Wand, Dach oder Decke als Liste von Schichten. Holzwerk zeichnet Hölzer, Dämmung, Beschriftung und Gesamtdicke; Doppelklick ändert den Aufbau.
- **Fang:** Endpunkt, Mitte, Schnittpunkt, Lot und auf Linie (F3), Raster (F9), dazu Ortho (F8) und „Runde Längen“. Alt hält den Fang kurz an.
- **Raster:** anzeigen mit F7; Abstand, Hauptlinien, Nullpunkt und Drehung je Zeichnung einstellbar, wird nie gedruckt.
- **Zahleneingabe:** einfach lostippen.
  - `1250` ist eine Länge in Mausrichtung.
  - `600;-300` ist relativ, `1200<30` ist Länge und Winkel, `#0;0` ist ein absoluter Punkt.
  - Rechnen ist erlaubt, z. B. `2*625+80`.
- **Ebenen:** Farbe, Strichstärke nach DIN, Linientyp, sichtbar und gesperrt. Neue Elemente landen automatisch auf der passenden Ebene.
- **Schraffuren:** Hirnholz, Längsholz, Dämmung, Beton, Erdreich, diagonal, Kreuz und voll.
- **Bemaßung:** in mm, cm, m oder Baumaß (1,25⁵ / 11⁵). Kleine Maßzahlen werden automatisch nach außen gesetzt.
- **Bearbeiten:**
  - Rückgängig und Wiederholen (Strg+Z / Strg+Y) mit bis zu 200 Schritten.
  - Automatische Sicherung jede Minute; nach einem Absturz wird die Wiederherstellung angeboten.
  - `.bak`-Kopie beim Speichern.
- **Ausgabe:**
  - **Planblätter:** mehrere Zeichnungen in verschiedenen Maßstäben auf einem Blatt (Reiter „Pläne“).
  - **Drucken** im Maßstab über den Windows-Druckdialog.
  - **PDF** mit Rahmen und Plankopf, DIN A4 bis A0, als Vektorgrafik.
  - **DXF** (R12) für Architekt und Statiker.
- **Beispiele:** im Menü Zeichnung gibt es einen Wandaufbau in Holzrahmenbau (Detail) und einen Grundriss (Plan).
- **Aus v0.1 (ruht):** Dach-Assistent, 3D-Ansicht und Holzliste im Reiter „3D“.

## Starten

**Fertiges Programm:** Unter GitHub → Releases das neueste `holzwerk-v0.1.*` holen, die ZIP entpacken und `Holzwerk.exe` starten. Eine Installation ist nicht nötig.

**Aus dem Quellcode (Visual Studio 2026):**
1. Visual Studio installieren, Workload **„.NET-Desktopentwicklung“** wählen.
2. `holzwerk/Holzwerk.sln` öffnen.
3. **Holzwerk.App** als Startprojekt festlegen und F5 drücken.

**Per Kommandozeile:** `dotnet run --project src/Holzwerk.App` (nur unter Windows). Die Tests laufen mit `dotnet test` überall, auch unter Linux.

## Aufbau

| Projekt | Inhalt |
|---|---|
| `src/Holzwerk.Core` | Modell, Geometrie, 2D-Zeichnen (`Zeichnen/`), Werkzeuge und Editor (`Bearbeitung/`), PDF/DXF (`Export/`), Holzliste, Dateiformat. Ohne Oberfläche, voll testbar. |
| `src/Holzwerk.App` | WPF-Oberfläche (.NET 10), 3D mit HelixToolkit |
| `tests/Holzwerk.Core.Tests` | xUnit-Tests, z. B. Sparrenlängen nachgerechnet |

Konventionen:
- Alle Maße in **mm**.
- Koordinaten: X entlang des Firsts, Y quer, Z nach oben.
- Die Achse eines Stabs liegt in der Mitte seiner Unterkante.

Plan und Recherche stehen in [`docs/PLAN.md`](docs/PLAN.md) und [`docs/recherche/`](docs/recherche/).
