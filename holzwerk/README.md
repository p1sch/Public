# Holzwerk

Schlankes Holzbau-CAD für Windows, für die Zimmerei.
Holzwerk ist ein Arbeitstitel. Das Programm hat einen eigenen Namen und ein eigenes Aussehen, angelehnt ist nur der Funktionsumfang großer BIM-Programme.

## Stand (v0.1)

- **Dach-Assistent:** Satteldach und Pultdach mit Fußpfetten, Firstpfette, optionalen Mittelpfetten und Sparren.
  - Alles ist parametrisch: Neigung, Maße, Überstände oder Querschnitte ändern, und alle Bauteile passen sich sofort an.
- **3D-Ansicht:** drehen mit der rechten Maustaste, zoomen mit dem Mausrad. Ein Klick auf ein Bauteil zeigt Position, Querschnitt und Zuschnittlänge.
- **Holzliste:** gleiche Teile werden automatisch zusammengefasst und mit Positionsnummern versehen. Angezeigt werden Länge (auf volle cm aufgerundet), Anzahl, laufende Meter und m³.
  - Export als CSV für Excel.
- **Projektdatei `.holzwerk`:** offenes, lesbares JSON. Die Daten gehören dem Betrieb.
  - Gespeichert wird sicher: erst in eine temporäre Datei, dann umbenennen.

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
| `src/Holzwerk.Core` | Modell, Geometrie, Dach-Assistent, Holzliste, Dateiformat. Ohne Oberfläche, voll testbar. |
| `src/Holzwerk.App` | WPF-Oberfläche (.NET 10), 3D mit HelixToolkit |
| `tests/Holzwerk.Core.Tests` | xUnit-Tests, z. B. Sparrenlängen nachgerechnet |

Konventionen:
- Alle Maße in **mm**.
- Koordinaten: X entlang des Firsts, Y quer, Z nach oben.
- Die Achse eines Stabs liegt in der Mitte seiner Unterkante.

Plan und Recherche stehen in [`docs/PLAN.md`](docs/PLAN.md) und [`docs/recherche/`](docs/recherche/).
