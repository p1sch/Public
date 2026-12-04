# Holz-CAD → schlanker Holzbau-CAD für Windows in C#/.NET: Analyse und Plan

Stand: 2026-12-04 · Grundlage: Worktree `/home/user/holzcad` (nur gelesen, nichts geändert).
Zeilenangaben ohne Dateiname beziehen sich auf `docs/cad/app.js`.

**Entscheidung des Nutzers:** Das neue Programm wird **nativ in C#/.NET für Windows** gebaut (Variante B).
Kapitel 1–2 analysieren das bestehende Holz-CAD (Web/Android). Es dient als fachliche Vorlage und Spezifikation, sein Code wird nicht weiterverwendet.
Kapitel 3–5 beschreiben die C#-Lösung.

---

## 0. Kurzfassung

- **Ist-Stand Holz-CAD:** Ein einzelnes 1748-Zeilen-Skript (`app.js`) mit Canvas-2D, sechs reinen Zeichnungstypen
  (line, rect, circle, poly, dim, text), Undo über JSON-Schnappschüsse, Fang, DXF/PNG/Druck und KI-Zeichnen.
  Gespeichert wird im `localStorage` (`holzcad.*`). Es gibt **keine Bauteil-Semantik**: Ein Balken ist ein `rect` mit `holz:true`
  und dem Querschnitt nur als Text (539–543). Höhen, Geschosse und Materialstammdaten fehlen.
- **Empfehlung C#:** **.NET 10 (LTS) + WPF** (nicht WinUI 3), MVVM mit CommunityToolkit.Mvvm.
  - 2D-Zeichenfläche mit **SkiaSharp**: Derselbe Renderer erzeugt Bildschirm, PNG und **Vektor-PDF**, und er ist unter Linux testbar.
  - 3D mit **Helix Toolkit (WPF.SharpDX, DirectX 11)** hinter einer eigenen Schnittstelle.
  - DXF mit **netDxf**, IFC mit **xBIM Essentials**, BTLx über XmlSerializer aus der XSD.
  - Installer und Updates mit **Velopack** über GitHub Releases.
- **Solution-Aufbau:** `HolzCad.Core` (Modell, Geometrie, Befehle/Undo, Dach-Generator, Listen; **ohne UI**, `net10.0`, Tests unter Linux),
  `HolzCad.Render2D` (Skia), `HolzCad.Export` (DXF/IFC/BTLx/Materialliste), `HolzCad.App` (WPF, `net10.0-windows`).
- **Projektdatei** `*.holzcad` = ZIP mit `projekt.json` (versioniertes Schema), Bildern und Vorschau. Import alter Holz-CAD-Dateien (`.holzcad.json` v1).
- **Holzliste → Materialliste:** sofort über die Zwischenablage (`ClipboardImport`-Format) oder als `.materialliste.json`. Beides geht ohne Änderung an der Materialliste.
- **Plan:** M0–M7 (Gerüst bis IFC) ≈ 45–60 Arbeitstage. Jeder Meilenstein wird als Setup-.exe in GitHub Actions (`windows-latest`) gebaut und veröffentlicht.
- **Hauptrisiko:** Claude kann die WPF-Oberfläche in seiner Linux-Umgebung nicht ausführen. Die Abnahme der Oberfläche liegt beim Nutzer unter Windows.
  Darum gehört möglichst viel Logik in den testbaren Core.

---

## 1. Ist-Architektur Holz-CAD

### 1.1 Dateistruktur

| Datei | Inhalt |
|---|---|
| `docs/cad/index.html` (125 Z.) | Zwei „Screens“: `#home` (Liste der Zeichnungen, 16–31) und `#editor` mit `<canvas id="cv">` (45), Chips (46–54), `#panel`, `#tools`; Menü (62–75), `<dialog id="dlg">` (77–86), KI-Dialog `#aiDlg` (88–117); **ein** klassisches Skript `<script src="app.js">` (123) |
| `docs/cad/app.js` (1748 Z.) | Gesamte Logik in einer IIFE (4–1748) |
| `docs/cad/style.css` (147 Z.) | CSS-Variablen, Hell- und Dunkelmodus, mobil zuerst |
| `docs/cad/sw.js` (16 Z.) | Service Worker: Cache `holzcad-v3`, Netz zuerst mit Cache als Rückfall |
| `docs/cad/manifest.webmanifest`, Icons | PWA |
| `docs/cad/vendor/anthropic-sdk-1.8.0.mjs` (+LICENSE) | Anthropic-JS-SDK als ES-Modul, wird nur für KI mit API-Schlüssel dynamisch geladen (1413, 1684) |
| `holz-cad-android/` | WebView-Hülle (Java): `MainActivity.java` (382 Z.), `ShareProvider.java`; `app/build.gradle` kopiert `docs/cad` ohne `sw.js` in die Assets (`copyCad`, build.gradle 20–26) |
| `.github/workflows/holzcad-android.yml` | Baut die APK und veröffentlicht sie als Release `holzcad-v1.0.<run>` mit `make_latest: false` |

Es gibt **keine automatisierten Tests** für Holz-CAD. Vorhanden ist nur der Test-Haken `window.__holzcad` (1747).

### 1.2 Zustand und Datenmodell

**Dokument** (`newDocObj`, 228–230):
```json
{ "format":"holzcad", "version":1, "id":"<uid>", "name":"…", "site":"Baustelle/Kunde",
  "kind":"aufmass|detail", "created":0, "updated":0, "entities":[…], "lastPt":{"x":0,"y":0},
  "view":{"s":0.1,"ox":0,"oy":0,"w":0,"h":0},          // gespeicherter Ausschnitt (220)
  "bg":{"src":"data:image/jpeg;base64,…","x":0,"y":0,"s":1,"vis":true} }  // Hintergrundskizze (1211)
```
`kind` beeinflusst nur die Startansicht (632).

**Elementtypen** (`t`). Gemeinsame Felder: `id`, `t`, `layer`:

| t | Felder | Anmerkung |
|---|---|---|
| `line` | `a`, `b`, `mat?` (nur `folie`) | 115, 449–455 |
| `rect` | `x`, `y`, `w`, `h`, `holz?`, `label?`, `mat?` | **nur achsparallel** (105–106, 170); `holz` zeichnet das Querschnittskreuz (460–463) |
| `circle` | `c`, `r` | 474–480 |
| `poly` | `pts[]`, `closed`, `mat?` | geschlossen: Fläche in m² und Schwerpunkt-Beschriftung (488–491) |
| `dim` | `a`, `b`, `off`, `txt?` | lineare Bemaßung, `off` senkrecht zu a→b (107–111) |
| `text` | `p`, `s`, `h` | `h` = Schrifthöhe in mm |

**Ebenen** `LAYERS` (22–28): holz, bestand, mass, hilf, notiz. Jede hat Farbe, Strichstärke, DXF-Name und ACI-Farbe.
**Materialschraffuren** `MATS` (30–35), Schraffur-Darstellung in `hatch()` (380–416).
**Querschnitt-Vorgaben** `PRESETS` b/h in cm (38–39).

**Typ-Verteilung („switch-on-type“):** Das Verhalten jedes Typs ist über ungefähr 14 Funktionen verstreut:
`segmentsOf` 113, `snapPts` 121, `grips` 134, `setGrip` 145, `transformEnt` 163, `bboxOf` 174, `hitDist` 192,
`drawEnt` 443, `infoText` 912, `propValues` 924, `selectPanel` 934, `applyProp` 963, `toDXF` 1317, `entToAI` 1501, `aiToEnt0` 1519.

### 1.3 localStorage-Schlüssel

| Schlüssel | Inhalt | Stelle |
|---|---|---|
| `holzcad.settings` | `S`: grid, snap, ortho, labels, unit, layer, lastAng, beam{b,h,anchor}, textH, aiWeb | 44–46 |
| `holzcad.index` | Liste `{id,name,site,updated,n}` | 214–216, 222–225 |
| `holzcad.doc.<id>` | komplettes Dokument (inklusive Hintergrundbild als Data-URL!) | 221, 1218 |
| `holzcad.thumb.<id>` | PNG-Vorschau 192×138 als Data-URL | 1148, 1233, 1308–1316 |
| `holzcad.apikey` | optionaler Anthropic-Schlüssel | 1500, 1540 |

Wrapper `LS` (9–13) mit try/catch. Wenn der Speicher voll ist, erscheint nur ein Hinweis (226).

### 1.4 Darstellung

- **Canvas 2D**, Sofortmodus: Jede Änderung zeichnet alles neu, gebündelt über `requestAnimationFrame` (333–334).
- `render(g, v, w, h, o)` (342–356) wird für Bildschirm, Export (`exportCanvas` 1292) und Vorschau (1308) verwendet.
- Ansicht `view = {ox, oy, s}`: Bildschirm = Welt·s + o, mit gespiegelter y-Achse (234, 242–243).
  Das Raster passt sich dem Zoom an (`calcGrid` 244, `drawGrid` 357).
- Längenbeschriftung automatisch (`label` 423), außer die Strecke ist schon bemaßt (`hasDim` 525).
- SVG gibt es nur für die Werkzeug-Icons (1084–1095).

### 1.5 Werkzeuge und Eingabe

- `TOOLS` (1094): select, line (Kette), poly (Fläche), rect, circle, beam, dim, text, dazu calib intern (793).
- Punkte setzen: `commitPoint` (756–815). Zahleneingabe für Länge und Winkel: `numericStep` (823), Panel 870–873.
  Rechenausdrücke über `evalExpr` (61–65, `Function` hinter einer Regex-Whitelist).
- Auswahl: Antippen, Shift oder Strg, verschieben, Griffe ziehen. **Verbundene Endpunkte ziehen mit** (`linkedGrips` 155, Toleranz 0,05 mm).
  Aktionen: Verschieben um, Kopie, 90° drehen, Spiegeln, Bemaßen (1047–1078).
- Zeigegerät: Pointer Events, Pinch mit zwei Fingern, Mausrad, mittlere oder rechte Taste zum Schieben (643–752). Tastenkürzel: 1122–1139.

### 1.6 Undo

Schnappschuss = `JSON.stringify(doc.entities)` (250). `change(fn)` speichert den Schnappschuss, führt `fn` aus,
legt ihn auf den Undo-Stapel und speichert das Dokument (252). Höchstens 200 Schritte (251). `doc.bg`, `doc.view` und
Einstellungen gehören **nicht** zum Undo. Für die Linienkette gibt es eine Sonderbehandlung (259–271).

### 1.7 Fang

`snapAt` (276–299): Endpunkt, Schnittpunkt (paarweise über Segmente in der Nähe), Mitte, Zentrum, Quadrant, „auf Linie“
und Raster. Die Toleranz hängt vom Eingabegerät ab (22 px bei Touch, 12 px bei Maus). Ortho- bzw. Winkelfang
mit 90/45/15° oder frei (306–313, 318–328), Umschalten über den Chip (1112).

### 1.8 Einheiten

Intern **mm**, y nach oben (Kopf 1–2). Die Anzeigeeinheit mm/cm/m ist global in `S.unit` (41, 56–60, 1113), nicht je Dokument.
Querschnitte werden in cm eingegeben (999–1000). Komma als Dezimaltrenner (54, 62).

### 1.9 Export und Import

- **JSON** `<name>.holzcad.json` = Dokument 1:1 (1276). Import prüft nur `format==='holzcad'` und ein `entities`-Array (1178–1187).
- **PNG / Teilen / Drucken**: Rasterbild 2480×1754 mit Schriftfeld (1292–1307). Der Ausschnitt wird eingepasst,
  es gibt **keinen Maßstab** (1:50 usw.). Drucken über `window.print()` oder `APP.print` (1270–1273).
- **DXF** (1317–1356): nur `SECTION ENTITIES` mit LINE, CIRCLE und TEXT. Es fehlen HEADER (`$INSUNITS`), TABLES/LAYER,
  LWPOLYLINE, HATCH und DIMENSION. Bemaßungen werden in Linien und Text zerlegt.
- Android-Brücke `window.HolzCAD` (15): `saveFile`, `shareFile`, `print`, `speech`, `shareToClaude`, `copyText`, `readClipboard`
  (MainActivity.java 231–368).

### 1.10 KI-Zeichnen: JSON-Format

Schema `AI_ENT` / `AI_SCHEMA` (1415–1438), Textform `AI_FORMAT` (1609–1610):
```json
{"entities":[{"type":"line|poly|rect|circle|dim|text","layer":"holz|bestand|mass|hilf|notiz",
  "pts":[{"x":0,"y":0}],"closed":false,"r":0,"off":0,"text":"","size":0,"holz":false,"mat":""}],
 "summary":"…","questions":"…"}
```
Alle Felder sind immer vorhanden (strict structured output). Umwandlung: `entToAI` (1501) und `aiToEnt` (1514–1533),
mit Plausibilitätsprüfung (|x| < 1e7, Mindestlängen). Systemprompt mit Holzbau-Fachwissen: 1439–1496.
Wege: API-Schlüssel mit SDK, Modell `claude-opus-5-5` (1414, 1684–1711), oder ohne Schlüssel über die Claude-App
und Einfügen der Antwort (1639–1668).

### 1.11 vendor/

Nur `anthropic-sdk-1.8.0.mjs` (377 KB) und die zugehörige Lizenz. Bisher gibt es keine 3D- oder Geometrie-Bibliothek.

### 1.12 Android-Hülle (nur noch als Referenz)

Die Hülle liefert die Assets unter der festen https-Adresse `https://appassets.androidplatform.net/cad/` aus
(MainActivity.java 51–52, 103–116). Dadurch sind `localStorage` und ES-Module möglich.
`mimeOf` (118–132) kennt **kein `.wasm`**. Das wäre für web-ifc unter Android nachzutragen.
Der Service Worker ist in der App deaktiviert (1744).

---

## 2. Stärken, Schwächen, technische Schulden

**Stärken**
- Ohne Abhängigkeiten, ohne Build-Schritt, offline-fähig und sofort lauffähig (Web, PWA, Android). Die Abläufe sind die Spezifikation für den C#-Port.
- Gute Touch- und Maus-Ergonomie: Zahleneingabe mit Rechenausdrücken, Kettenlinien, Fang, Griffe, die verbundene Punkte mitziehen.
- Sauberes Einheitenkonzept (intern mm) und Formatierung mit deutschem Komma.
- `render()` ist unabhängig vom Ziel (Bildschirm, Export, Vorschau). Das ist eine gute Basis für einen späteren SVG- bzw. PDF-Renderer.
- Ein KI-Austauschformat existiert schon und lässt sich um Bauteile erweitern.
- Das Dokument hat ein Feld `version: 1`, damit ist eine Migration vorgesehen.

**Schwächen und Schulden für die Erweiterung**
1. **Monolith mit globalem, veränderlichem Zustand** (`doc`, `view`, `sel`, `draft`, `tool`, `S`). Ein neuer Typ betrifft etwa 14 Stellen (siehe 1.2). Abhilfe: eine Typ-Registry.
2. **Keine Bauteil-Semantik.** Der Balken ist ein `rect` mit Text-Label. Wenn man `w`/`h` ändert, **bleibt das Label „8/16“ stehen** (968–969 ändern das Label nicht). Das ist ein kleiner, bestehender Fehler.
3. **Rechtecke nur achsparallel.** Freie Drehung ist unmöglich, nur 90°-Drehung und Spiegeln über die Bounding Box (170).
4. **Keine dritte Dimension** (z, Höhen, Geschosse), keine Materialstammdaten, keine Gruppen oder Blöcke.
5. **Speicher:** `localStorage` hat etwa 5–10 MB. Das Hintergrundbild steckt als Data-URL im Dokument, Vorschauen ebenfalls. Für 3D-Modelle und Projekte reicht das nicht. Unter Windows sollen ohnehin **Projektdateien auf der Platte** liegen.
6. **Undo über ganze Schnappschüsse**: Bei Tausenden Bauteilen werden pro Schritt MB-große Strings kopiert. Besser sind Befehle oder Patches. Für den Anfang reichen Schnappschüsse, wenn sie strukturell geteilt werden.
7. **Performance**: Alles wird bei jedem Frame neu gezeichnet. Der Schnittpunkt-Fang ist O(n²) über die nahen Segmente, und die Treffersuche ist linear. Für Aufmaße ist das unkritisch, für Hallen- oder Dachmodelle mit mehreren Tausend Elementen fehlt ein räumlicher Index (Grid/R-Tree).
8. **Export**: DXF ist minimal, PDF ist nur gerastert und hat keinen Maßstab.
9. **Einstellungen global** (`S.unit`, `S.layer`) statt je Dokument oder Projekt.
10. **Keine Tests.** `window.__holzcad` (1747) ist ein guter Einstieg für Playwright-Tests.
11. `sw.js` cacht `vendor/` nicht vorab (FILES, sw.js 3). Der Cache-Name wird von Hand hochgezählt.

---

## 3. Zielarchitektur C#/.NET

### 3.1 Kurzvergleich der Windows-Varianten (Entscheidung: B)

| | A: Web-Code in Hülle (WebView2/Electron) | **B: C#/.NET + WPF** | C: C++/Qt |
|---|---|---|---|
| Wiederverwendung Holz-CAD | 100 % | Logik wird portiert (JS dient als Spezifikation) | Portierung |
| 3D/CAD-Leistung | WebGL, ausreichend | DirectX 11 (Helix), sehr gut | sehr gut |
| Visual Studio | eingeschränkt | **nativ** | mit Add-in |
| IFC/DXF-Bibliotheken | web-ifc | **xBIM, netDxf** (reif, .NET) | IfcOpenShell, OCC |
| Aufwand (2 Personen) | gering | mittel | hoch |

B gewinnt durch die Visual-Studio-Ausrichtung, die besseren nativen CAD- und IFC-Bibliotheken, Dateizugriff, Druck und 3D-Leistung.
Der Nachteil ist die Neu-Implementierung der 2D-Bedienung. Holz-CAD liefert dafür die erprobten Abläufe.

### 3.2 WPF oder WinUI 3 → **WPF**

| Kriterium | **WPF** | WinUI 3 (Windows App SDK) |
|---|---|---|
| Reife, Designer in Visual Studio | sehr reif, XAML-Designer, Hot Reload | jünger, kein vollwertiger Designer |
| 3D-Bibliotheken | **Helix Toolkit WPF / WPF.SharpDX** (verbreitet, Hit-Test, Instancing) | Helix für WinUI weniger ausgereift |
| 2D-Eigenzeichnung | `SKElement`/`SKGLElement` (SkiaSharp.Views.WPF) oder `DrawingContext` | SkiaSharp.Views.WinUI möglich |
| Drucken | `PrintDialog`, `FixedDocument`/XPS, Vektor | Drucken umständlich (PrintManager) |
| Verteilung | einfache .exe/Installer, kein MSIX nötig | MSIX bevorzugt, unverpackt mit mehr Aufwand |
| Optik | ab .NET 9 Fluent-Theme für WPF verfügbar; sonst Bibliotheken wie WPF-UI | modern (Fluent) |
| Touch/Stift | ja (WPF-Touch, Stylus) | ja |

**Laufzeit:** **.NET 10 LTS** (erschienen 11/2025). .NET 8 ist seit 11/2026 außer Support und kommt für einen Neustart daher nicht infrage.
Veröffentlichung „self-contained“ für win-x64, damit kein .NET auf den Büro-PCs installiert werden muss.

### 3.3 3D-Bibliothek

- **Empfehlung:** **HelixToolkit.Wpf.SharpDX** (DirectX 11). Es bietet Instancing, Kanten-Rendering (LineGeometry3D),
  Hit-Test zur Auswahl, Orbit/Zoom/Pan und Schnittebenen. Damit reicht die Leistung für 10.000+ Bauteile.
- **Risiko:** SharpDX selbst wird nicht mehr weiterentwickelt. Helix arbeitet an Nachfolgern; deren Stand ist bei Projektbeginn zu prüfen.
  Gegenmaßnahme: Die App spricht nur mit einer eigenen Schnittstelle `IModelViewport` (Mesh hinzufügen, entfernen, aktualisieren, Auswahl, Kamera).
  Die Meshes erzeugt der **Core** als neutrale Dreiecksnetze (`MeshData`: Positionen, Normalen, Indizes, Kanten).
  So ist ein späterer Wechsel (HelixToolkit.Wpf rein, Helix-Nachfolger, eigene DirectX/OpenGL-Lösung) lokal begrenzt.
- **Rückfall:** `HelixToolkit.Wpf` (WPF-3D) reicht für kleine Modelle (bis etwa 2.000 Teile) und läuft ohne DirectX-11-Besonderheiten. Es eignet sich auch für Fernwartungs- oder VM-Umgebungen.

### 3.4 Solution- und Projektaufbau

```
holz-cad-win/
  HolzCad.sln
  Directory.Build.props            // LangVersion, Nullable, TreatWarningsAsErrors, Version aus CI
  src/
    HolzCad.Core/                  // net10.0, KEINE UI-Abhängigkeit, läuft und testet unter Linux
      Model/        Projekt, Geschoss, Bauteil (abstrakt), Stab, Stuetze, Wand, Dach, Zeichnung2D (Line/Poly/Rect/Circle/Dim/Text),
                    Material, Aufbau/Schicht, Ebene(Layer), Ids
      Geometry/     Vec2, Vec3, Plane, Segment, Polygon (Fläche/Schwerpunkt), ConvexClip (Quader ∩ Halbräume), MeshData, BBox, SpatialGrid
      Editing/      ICommand + UndoStack (Befehle statt Schnappschüsse), Selection, Snap (End/Mitte/Schnitt/Lot/Raster), Ortho, Ausdruck-Rechner (evalExpr-Ersatz)
      Generators/   DachSattel, DachPult, WandStaender (Raster), Positionsnummern
      Listen/       Holzliste (Gruppierung, Rundung, Zugabe), MaterialPosition (Materialliste-Schema)
      Io/           ProjektDatei (ZIP + System.Text.Json, Schema-Version, Migration), HolzCadWebImport (v1 .holzcad.json)
    HolzCad.Render2D/              // net10.0, SkiaSharp: Plan-Renderer (Draufsicht, Schnitt), Schraffuren, Bemaßung, Schriftfeld; PNG + PDF (SKDocument)
    HolzCad.Export/                // net10.0: Dxf (netDxf), Ifc (Xbim.Essentials), Btlx (XmlSerializer aus BTLx-XSD), Materialliste (.materialliste.json, Zwischenablage-Text), Xlsx optional (ClosedXML)
    HolzCad.App/                   // net10.0-windows, WPF, CommunityToolkit.Mvvm
      Views/        MainWindow (Ribbon/Toolbar, Projektbaum, Eigenschaften, 2D | 3D | geteilt), Dialoge (Dach-Assistent, Materialkatalog, Plan-Layout)
      Canvas2D/     SKElement-Host, Eingabe (Maus, Touch, Stift), Werkzeuge (Linie, Polylinie, Rechteck, Kreis, Maß, Text, Balken, Stütze, Wand)
      Viewport3D/   HelixViewport : IModelViewport
      Services/     Dateien, Zuletzt verwendet, Drucken, Updates (Velopack), Einstellungen (%APPDATA%\HolzCAD\settings.json)
  tests/
    HolzCad.Core.Tests/            // xUnit: Geometrie, Fang, Undo, Dach-Generator (Sollwerte aus Handrechnung), Holzliste, Migration
    HolzCad.Export.Tests/          // DXF wieder einlesen (netDxf), IFC-Schema-Prüfung (xBIM), Materialliste-JSON gegen Beispiel
    HolzCad.Render2D.Tests/        // Bildvergleich (Snapshot-PNG), PDF erzeugt
  installer/                       // Velopack-Konfiguration, Icon
```
**Regeln:** Abhängigkeiten nur nach unten (App → Export/Render2D → Core). Der Core kennt weder WPF noch Skia.
Alle fachlichen Abläufe (z. B. „Dach erzeugen“, „Holzliste“) sind Core-Befehle mit Tests. Die App ist eine dünne MVVM-Schicht.
Ein späterer Einsatz des Core in einer .NET-MAUI-Begleit-App oder in einem Server-Dienst ist so möglich.

**Bauen unter Linux (Claude-Umgebung):** `HolzCad.Core`, `Render2D`, `Export` und die Tests bauen und laufen unter Linux.
`HolzCad.App` lässt sich mit `<EnableWindowsTargeting>true</EnableWindowsTargeting>` unter Linux **kompilieren**, aber nicht starten.
UI-Abnahme und Screenshots kommen vom Nutzer unter Windows. Der CI-Build auf `windows-latest` ist maßgeblich.

### 3.5 Datenmodell (Core)

```csharp
public sealed class Projekt {            // Wurzel der Datei projekt.json
    public int Schema { get; set; } = 1; // Schema-Version der Windows-App
    public string Name, Baustelle, Kunde, Bearbeiter;
    public List<Geschoss> Geschosse;     // Id, Name, Z (mm), Hoehe
    public List<Material> Materialien;   // Id, Name, Art(Holz|Platte|Daemmung|Folie|Lattung|Sonstiges), Holzart, Klasse (C24/GL24h), Dichte, Farbe, Plattenformat, Preis/ArtNr
    public List<Aufbau> Aufbauten;       // Id, Name, Schichten[ Material, Dicke, Typ ]
    public List<Element> Elemente;       // polymorph (JSON-Diskriminator "t")
    public List<Plan> Plaene;            // Blattformat, Maßstab, Ansicht(Draufsicht Geschoss X | Schnitt | 3D-Bild), Schriftfeld
    public Einstellungen Einstellungen;  // Einheit-Anzeige, Längenzugabe, Längenraster, Standard-Verschnitt
}
public abstract class Element { public Guid Id; public string Ebene; public string? GeschossId; public string? Gruppe; }
// 2D-Zeichnung (Übernahme aus Holz-CAD): Linie(A,B,Mat?), Polylinie(Pts,Closed,Mat?), Rechteck(Ursprung,B,H,Drehung,HolzKreuz,Label?,Mat?),
//   Kreis(C,R), Bemassung(A,B,Off,Text?), Text(P,S,H,Drehung)
// Bauteile:
public sealed class Stab : Element {     // Balken, Sparren, Pfette, Schwelle, Rähm, Strebe, Kehlbalken, Zange, Latte
    public StabRolle Rolle; public Vec3 A, B;          // Achse in mm
    public double QsB, QsH; public Achsbezug Bezug;    // Mitte|Unten|Oben
    public double Roll;                                // Drehung um die Achse (°)
    public string MaterialId; public string Pos;       // Positionsnummer S1 …
    public List<Endschnitt> Enden;                     // Ebene (Normale) je Ende: Lot, Waage, Winkel
    public List<Bearbeitung> Bearbeitungen;            // Kerve, Blatt, Zapfen, Bohrung (→ BTLx)
}
public sealed class Stuetze : Element { public Vec2 P; public double Z0, Z1, QsB, QsH, Drehung; public string MaterialId, Pos; }
public sealed class Wand : Element { public Vec2 A, B; public double Z0, Hoehe, Dicke; public Ausrichtung Ausr; public string AufbauId;
    public double Raster; public double StaenderB, StaenderH; public List<Oeffnung> Oeffnungen; }
public sealed class Dach : Element {     // parametrischer Generator; erzeugte Stäbe tragen Gruppe = Dach.Id
    public DachTyp Typ; public List<Vec2> Umriss; public Achse FirstRichtung; public double TraufHoehe, Neigung, UeTraufe, UeOrtgang;
    public double SparrenAbstandMax; public Querschnitt Sparren, FussPfette, FirstPfette; public Querschnitt? MittelPfette;
    public double StuetzenAbstandMax; public string? AufbauId; public List<Guid> Kinder; }
```
- **Einheit intern mm** (wie Holz-CAD), Winkel in Grad in der Datei. Anzeige in mm, cm oder m.
- **Abgeleitete Werte** wie Länge, Volumen und 3D-Mesh werden nie gespeichert, sondern aus Geometrie und Endschnitten berechnet.
  `ConvexClip` liefert Mesh, Schnittlänge und Schnittwinkel (für Holzliste, 3D und BTLx).
- **Undo:** Befehlsmuster (`IEditCommand.Do/Undo`) mit Sammelbefehlen. Das ist leichter als die JSON-Schnappschüsse des Web-Codes (250–252).

### 3.6 Projektdatei-Format

- `*.holzcad` = **ZIP** (System.IO.Compression):
  `projekt.json` (UTF-8, eingerückt, Diskriminator `"t"` für Elemente, `"schema": 1`), `bilder/<id>.jpg` (Hintergrundskizzen),
  `vorschau.png`. Optional `historie/` für Sicherungen.
- **Speichern atomar:** in eine temporäre Datei schreiben, dann `File.Replace` mit `.bak`. Dazu Autosave alle N Minuten nach `%LOCALAPPDATA%\HolzCAD\autosave`.
- **Migration:** `ProjektMigration.Migrate(JsonNode, vonSchema)` Schritt für Schritt. Unbekannte Elementtypen bleiben als `UnbekanntesElement`
  (Roh-JSON) erhalten, damit ältere Versionen nichts löschen.
- **Import Holz-CAD Web/Android** (`*.holzcad.json`, `format:'holzcad'`, `version:1`): line/rect/circle/poly/dim/text werden 1:1 übernommen
  (Felder siehe 1.2), Ebenen, `mat`, `bg` (Data-URL → `bilder/`). Optional: `rect` mit `holz:true` und Label „b/h“ → Querschnittssymbol oder `Stab`.
  Das Handy bleibt damit Aufmaß-Werkzeug auf der Baustelle.
- **Dateityp-Verknüpfung** über den Installer (Velopack-Hooks oder Registry beim ersten Start) für Doppelklick-Öffnen.

### 3.7 IFC-Bibliothek

| | **xBIM Essentials** | GeometryGym IFC | IfcOpenShell |
|---|---|---|---|
| Sprache | .NET (netstandard/.NET), reiner Managed-Code | .NET | C++/Python, aus C# nur über Umwege |
| Schreiben IFC2x3/IFC4 | ja | ja | ja |
| Geometrie-Engine | separat (Xbim.Geometry, nativ und Windows-lastig); für Export **nicht** nötig | – | stark (OCC) |
| Lizenz | CDDL (vor Einsatz prüfen) | Open Source (vor Einsatz prüfen) | LGPL |

**Empfehlung:** xBIM Essentials für den **Export** (IfcProject → IfcSite → IfcBuilding → IfcBuildingStorey; IfcBeam/IfcMember/IfcColumn/IfcWall
mit IfcExtrudedAreaSolid + IfcRectangleProfileDef; Endschnitte über IfcBooleanClippingResult oder als IfcFacetedBrep aus `MeshData`; IfcMaterial).
Der Export läuft im `HolzCad.Export` und ist unter Linux testbar. IFC-**Import** mit Geometrie ist ein späteres Thema.

### 3.8 PDF, Drucken, DXF, BTLx

- **Pläne/PDF:** `HolzCad.Render2D` zeichnet über eine Zeichenschnittstelle (`IPlotter`: Linie, Polygon, Schraffur, Text, Bemaßung) **maßstäblich**
  (1:1/1:5/1:10/1:20/1:50/1:100) auf das Blatt (A4/A3, quer/hoch) mit Schriftfeld. Ausgabe als **Vektor-PDF** über `SKDocument.CreatePdf`, PNG über `SKSurface`.
  Listen (Holzliste, Stückliste) als PDF ebenfalls mit Skia-Tabellen oder mit **QuestPDF** (Community-Lizenz für kleine Firmen kostenlos; Bedingungen prüfen).
- **Drucken:** WPF `PrintDialog`. Das Blatt wird in einem `DrawingVisual` gerendert, und zwar über einen zweiten `IPlotter`-Backend auf WPF `DrawingContext`
  (Vektor, druckergenau). Kein Umweg über eine Rasterung.
- **DXF:** **netDxf** (MIT): Layer-Tabelle, `$INSUNITS = mm`, LWPOLYLINE, HATCH, DIMENSION, TEXT/MTEXT. Später auch DXF-**Import** (Bestandspläne).
  Behebt die Lücken des Web-Exports (1317–1356).
- **BTLx:** C#-Klassen aus der offiziellen BTLx-XSD generieren (`xsd.exe`/XmlSerializer). Part = Stab (Länge, Querschnitt, Material),
  Processings aus `Endschnitt`/`Bearbeitung` (z. B. JackRafterCut für Sparrenschnitte, BirdsMouth für Kerven, Drilling). Validierung gegen die XSD in den Tests.
  Eine Testdatei bzw. Rückmeldung vom Abbundbetrieb ist vor der Umsetzung nötig.

### 3.9 Installer, Updates, CI

- **Velopack** (MIT, Nachfolger von Squirrel): `vpk pack` erzeugt `Setup.exe` und Delta-Updates. Die App prüft beim Start GitHub Releases. Ohne Admin-Rechte installierbar (pro Benutzer).
  MSIX/winget nur bei Bedarf. **Code-Signierung:** Ohne Signatur kommt die SmartScreen-Warnung. Später ist ein Signaturdienst (z. B. Azure Trusted Signing) oder ein Zertifikat möglich.
- **GitHub Actions:**
  - Job `test` (ubuntu-latest): `dotnet test` für Core, Render2D und Export.
  - Job `build` (windows-latest): `dotnet publish src/HolzCad.App -c Release -r win-x64 --self-contained`, dann `vpk pack`, Release `holzcad-win-v0.<M>.<run>` (`make_latest: false`, wie bei den anderen Apps).
- Laut Memory ist **GitLab** seit 2026-12-04 der Hauptort der Repos, Builds und Releases laufen aber auf **GitHub**. Der Workflow muss dorthin gespiegelt werden.

### 3.10 KI-Zeichnen und Android-Begleiter

- **KI:** Das bestehende Schema (1415–1438) und der Systemprompt (1439–1496) werden übernommen und um Bauteile erweitert (`stab`/`stuetze`/`wand` mit z, Querschnitt, Rolle, Material).
  Aufruf über das offizielle Anthropic-C#-SDK oder HttpClient. Der API-Schlüssel kommt verschlüsselt in den Benutzereinstellungen (DPAPI).
  Der Weg „ohne Schlüssel“ (Prompt kopieren, Antwort einfügen) bleibt.
- **Android:** Das bestehende Holz-CAD (APK/Web) bleibt die Baustellen-App für Aufmaß. Austausch per `*.holzcad.json` (Import in Windows, siehe 3.6).
  Ein Export in die Gegenrichtung (2D-Draufsicht als v1-JSON) ist einfach. Später ist eine .NET-MAUI-App mit demselben `HolzCad.Core` möglich, aber nicht nötig.

---

## 4. Meilensteinplan (C#/.NET 10, WPF)

Jeder Meilenstein ergibt ein installierbares `Setup.exe` aus der CI. Aufwand in Arbeitstagen (Umsetzung durch Claude, Test und Abnahme durch den Nutzer unter Windows). Grobe Schätzung.

| M | Inhalt | Abnahme (Nutzer) | Aufwand | Risiken |
|---|---|---|---|---|
| **M0 Gerüst + CI** | Solution nach 3.4, leeres WPF-Hauptfenster (Toolbar, Eigenschaften, Zeichenfläche), Core mit ersten Geometrie-Tests, CI (Linux-Tests + Windows-Build + Velopack-Release) | Setup installieren, App startet, Update-Prüfung | 3–4 | Velopack/CI-Einrichtung, SmartScreen |
| **M1 2D-Zeichnen (Port aus Holz-CAD)** | Linie (Kette), Polylinie/Fläche m², Rechteck (drehbar), Kreis, Maß, Text; Fang (End/Mitte/Schnitt/auf Linie/Raster), Ortho 90/45/15°, Zahleneingabe mit Rechenausdrücken, Griffe mit verbundenen Punkten, Undo, Ebenen, Zoom/Pan (Maus, Touch); Projektdatei speichern/öffnen; Import `.holzcad.json` v1 | Aufmaß vom Handy öffnen und weiterzeichnen | 10–14 | Bedien-Feinheiten (Fang, Touch) nur per Rückmeldung des Nutzers prüfbar |
| **M2 Bauteile** | Stab (Balken/Sparren/Pfette …), Stütze, Wand im Grundriss; Querschnitt-Vorgaben (wie PRESETS 38–39), Materialkatalog, Geschosse/Höhen, Positionsnummern, Eigenschaften-Panel | Balkenlage und Wände mit Querschnitt und Material zeichnen | 8–10 | Bedienkonzept für z-Werte in 2D |
| **M3 Holzliste → Materialliste** | Holzliste im Programm (Gruppierung, Zugabe, Längenraster), Export Zwischenablage + `.materialliste.json` (Kap. 5), optional xlsx | Liste in der Materialliste einfügen/öffnen | 3–5 | Rundungsregeln mit dem Betrieb abstimmen |
| **M4 3D-Ansicht** | Helix-Viewport, Meshes aus Core (`ConvexClip`), Kanten, Auswahl in 3D ↔ 2D, geteilte Ansicht, Schnittebene | Modell drehen, Bauteil anklicken | 6–8 | Grafiktreiber/Remote-Desktop; SharpDX-Zukunft (Abstraktion 3.3) |
| **M5 Dach-Assistent** | Sattel- und Pultdach aus Umriss, Neigung, Überständen, Sparrenabstand, Pfetten/Stützen; Kerve; erneut erzeugbar; Ergebnis in Holzliste und 3D | Dachstuhl in Minuten inklusive Liste | 6–8 | Sonderfälle (Kniestock, Mittelpfette, Kehlbalken; Walm/Gaube später); keine Statik |
| **M6 Pläne, PDF, Druck, DXF** | Plan-Layout mit Maßstab und Schriftfeld, Vektor-PDF, Drucken, DXF-Export (netDxf) | Plan 1:50 drucken; DXF in anderem CAD öffnen | 5–7 | DXF-Eigenheiten je Ziel-CAD |
| **M7 IFC-Export** | xBIM: Geschosse, Bauteile, Material, Endschnitte | IFC in einem IFC-Viewer prüfen | 4–6 | Lizenzprüfung xBIM; Geometrie der Endschnitte |
| **M8 BTLx** | Parts + Processings aus Endschnitten/Bearbeitungen, XSD-Validierung | Datei vom Abbundpartner bzw. Viewer gelesen | 6–10 | Maschinen-Eigenheiten, Beispieldatei nötig |
| **M9 KI-Zeichnen** | Schema mit Bauteilen, API und Weg ohne Schlüssel | Beschreibung → Modell | 2–4 | Ausgabequalität |

Summe **M0–M7 ≈ 45–62 Arbeitstage**, M8–M9 zusätzlich ≈ 8–14.
Ab M1 gibt es eine erste nützliche Version (Aufmaß am PC). Ab M3 entsteht echter Betriebsnutzen (Holzliste).

**Übergreifende Risiken und Gegenmaßnahmen**
- **UI-Rückkopplung:** Claude kann die WPF-App nicht selbst starten. Deshalb so viel wie möglich im Core mit Tests umsetzen, Bildvergleichs-Tests für Render2D,
  und pro Meilenstein eine kurze Abnahme-Checkliste für den Nutzer. Optional ein UI-Smoke-Test auf `windows-latest` (z. B. FlaUI) mit Screenshot-Artefakt.
- **Port-Fehler:** Die JS-Funktionen (`snapAt` 276, `applyOrtho` 306, `dimFrame` 107, `hatch` 380, `toDXF` 1317) dienen als Referenz. Testfälle aus dem Web-Code ableiten (z. B. über `window.__holzcad`, 1747).
- **Bibliotheks-Lizenzen** (xBIM CDDL, QuestPDF Community, SkiaSharp/netDxf/Helix MIT) vor M6/M7 kurz prüfen.

---

## 5. Abbildung Modell → Materialliste (automatische Holzliste)

### 5.1 Zielformat (aus dem Materialliste-Code)

`Position` (zimmerer-holzliste/…/Position.java 21–297), JSON-Schlüssel (toJson 232–257):
`typ` (`holz|lfm|platte|material|titel`), `bez`, `stk`, `b` (cm), `h` (cm), `l` (m), `lfm` (m), `fl` (m²), `flL`, `flB` (m),
`vs` (%), `fb`, `fh` (Fertigmaß cm), `holzart`, `bem`, `menge`, `einh`, `pack`, `packName`, `preis`, `preisEinh`, `artNr`.
Baustelle (`Holzliste.toJson`, 145–180; Web `leereBaustelle`, docs/app.js 258–261):
```json
{ "version":1, "id":"<uuid>", "projekt":"…", "kunde":"", "bauteil":"", "datum":"", "bearbeiter":"", "notiz":"",
  "awDatei":"", "awDatum":"", "geaendert":0, "positionen":[…], "werkzeug":[], "aufgaben":[], "rapporte":[] }
```
Dateiname `<Titel>.materialliste.json` mit nur einfachen Zeichen (DateiAustausch.java 34–38). Der Import erkennt die Datei an
`positionen` oder `projekt` (DateiAustausch.java 58, docs/app.js 285) und **ersetzt eine vorhandene Baustelle oder legt eine Kopie an**.
Ein Zusammenführen ist nicht vorgesehen (DateiAustausch.java 116–130).

### 5.2 Regeln je Bauteil

| Modell | Position | Felder |
|---|---|---|
| `Stab` (Balken, Sparren, Pfette, Schwelle, Rähm, Strebe, Kehlbalken, Zange) und `Stuetze` | `holz` | `bez` = Rolle (+ Positionsbereich „S1–S24“), `stk` = Anzahl gleicher Teile, `b = QsB/10`, `h = QsH/10`, `l` = Schnittlänge aus der 3D-Geometrie + Zugabe, aufgerundet auf das Längenraster (Einstellung, z. B. 0,25 m), `holzart` = Materialname (z. B. „KVH C24“), `bem` = „Holz-CAD: <Zeichnung>“ |
| Gruppierung | – | Schlüssel = (Rolle, b, h, gerundete Länge, Material). Je Gruppe eine Zeile, `TITEL`-Zeile je Bauteilgruppe („Dachstuhl“, „Wände EG“) |
| Latten, Konterlatten, Lattung aus `Aufbau` von Dach/Wand | `lfm` | `lfm` = Summe in m (Fläche ÷ Abstand + Zuschlag), `b`, `h` in cm |
| Schalung, OSB, Holzfaserplatten aus `Aufbau` | `platte` | `fl` = belegte Fläche m² (Öffnungen abgezogen), `vs` = Verschnitt (Standard 10 %), Format `l` (m), `b` (cm), Dicke `h` (cm) aus dem Materialkatalog |
| Dämmung, Folien, Bahnen | `material` | `menge` = m², `einh` = „m²“, `vs` = Zuschlag; optional `pack`/`packName` (Rolle, Paket) |
| Verbindungsmittel (z. B. Sparrenpfettenanker je Auflager, Stützenfüße) | `material` | `menge` = Stk, `einh` = „Stk“ (ab M5, regelbasiert) |
| Wandständer, Schwelle und Rähm aus `Wand.Raster` | `holz` | wie `Stab`, Anzahl aus Wandlänge ÷ Raster + Öffnungsränder |

### 5.3 Exportwege

1. **Zwischenablage (sofort nutzbar, hängt an eine bestehende Baustelle an):** Format von `ClipboardImport`
   (ClipboardImport.java 7–9, Hilfetext EditorActivity.java 710–715):
   `Bezeichnung;Stück;Breite;Höhe;Länge;Material;Bemerkung;Einheit`
   Beispiel: `Sparren;24;8;20;7,40;KVH C24` · `Dachlatten;;3;5;620;Fichte S10` · `Dämmung Holzfaser flex;85;;;;;;m²`.
   Einschränkung: Der Typ `platte` wird beim Einfügen nicht erkannt (es wird `holz`, `lfm` oder `material`). Platten gehen deshalb
   als `material` in m² oder werden später durch eine kleine Erweiterung von ClipboardImport erkannt (z. B. Einheit „Platte“ oder 8. Spalte).
   Auf dem PC hat die Web-Materialliste noch keine Einfügen-Funktion (in `docs/app.js` nicht gefunden).
2. **`.materialliste.json` (neue Baustelle):** `projekt` = `Projekt.Baustelle` (sonst `Projekt.Name`), `bauteil` = `Projekt.Name`, `datum` (Text), `geaendert` = jetzt,
   `positionen` nach 5.2, die übrigen Listen leer. Öffnen auf dem Handy mit „Baustelle aus Datei laden“ und am PC mit „Datei vom Handy öffnen“.
3. **Später:** In der Materialliste eine Funktion „Positionen aus Datei anhängen“ (Merge statt Ersetzen), damit Holz-CAD-Listen
   in bestehende Baustellen und Teams-Synchronisierung fließen. Denkbar ist auch eine direkte Übergabe
   (gemeinsamer Ordner bzw. Teams über Graph, wie in der Materialliste).

**Kennzeichnung:** Jede erzeugte Zeile bekommt in `bem` die Quelle (Zeichnung und Positionsnummern). So lässt sich bei einem
erneuten Export erkennen, was aus dem Modell stammt. Ein Abgleich statt Duplikaten ist ein Folgeschritt.

### 5.4 Umsetzung in C#

- `HolzCad.Core/Listen/Holzliste.cs`: `IEnumerable<ListenZeile> Erzeuge(Projekt p, ListenOptionen o)`. Die Gruppierung folgt 5.2,
  die Länge kommt aus `ConvexClip` (Achsausdehnung) plus `o.Zugabe`, aufgerundet auf `o.Raster`.
- `HolzCad.Core/Listen/MaterialPosition.cs`: Record mit **genau den JSON-Schlüsseln** aus Position.toJson
  (`[JsonPropertyName("bez")]` usw., Nullwerte weglassen über `JsonIgnoreCondition.WhenWritingNull`). Einheiten: b/h in cm, l/lfm in m, fl in m².
- `HolzCad.Export/Materialliste/`: `ZwischenablageText(zeilen)` (Semikolon, deutsches Komma) und `BaustellenDatei(projekt, zeilen)` → `.materialliste.json`.
  Der Dateiname wird bereinigt wie `DateiAustausch.dateiname` (Umlaute ersetzen, nur `[A-Za-z0-9 _.-]`).
- **Test:** Die erzeugte Datei wird gegen eine aus der Materialliste exportierte Beispieldatei verglichen (Schlüssel, Typen).
  Die vorhandenen Materialliste-Tests (`DateiAustauschTest`, `WebFormatTest`) zeigen, welche Felder die Android-App erwartet.
