# Recherche: Holzbau-/Abbund-CAD – Allplan (Timber), cadwork, Dietrich's, SEMA, hsbcad und schlanke Web-Tools

Stand: 04.12.2026. Quellen: öffentliche Webseiten (Links bei jedem Abschnitt und am Ende).
Ziel: Grundlage für eine eigene, schlanke Web-Holzbau-CAD (JS/Three.js) für eine kleine Zimmerei, verbunden mit der vorhandenen Materialliste-App.
Hinweis: Keine Übernahme von Marken, Logos oder Oberflächen anderer Produkte. Gelernt wird nur der fachliche Funktionsumfang und die offenen Formate.

---

## 0. Kurzfazit

- **„Allplan Timber“ ist heute kein eigenständiges, aktiv beworbenes Produkt.** Allplan (Nemetschek) hat im Kern nur einen Aufgabenbereich **Dach** (Dachebenen, Gauben, Sparren, Pfetten, Kehlbalken, Wechsel, Zangen, Pfosten). Der fertigungsnahe Holzbau (Abbund, Verbindungen, Abbundlisten, CNC) kam 2009 über eine Kooperation mit der **Weto AG** dazu (Module „Design / Production / CNC Controlling“, später „All Add-In Dach / Planung“). In der offiziellen Liste der Allplan-Datenformate steht **kein BTL/BTLx**, die Maschinenanbindung läuft also über das Weto-Add-In.
- Die echten Branchenstandards in DACH-Zimmereien sind **cadwork, Dietrich's, SEMA** (eigenständige Windows-Programme), daneben **hsbcad** (auf AutoCAD/Revit) und kleinere Anbieter (Weto, TrimFox/Bachinger, Nussreiner, Kessels, S&S).
- Das offene Austauschformat für die Maschine ist **BTLx** (XML, frei, mit XSD, aktuell **Version 2.4**, Doku vom 01.12.2026). Eine kleine Web-App kann BTLx schreiben, ohne Lizenzgebühren, und damit an praktisch jede Abbundmaschine (Hundegger, Krüsi, Weinmann, Schmidler, Essetre …) anbinden.
- Seit 2025/26 gibt es erste **Browser-Tools** (Krokwio, HolzBau 3D, Timra). Sie bestätigen die Lücke: einfache Dachstühle, Carports, Pergolen im Browser, mit Holzliste und PDF, aber ohne echte Abbundtiefe. Keines davon deckt Aufmaß vor Ort am Handy + deutsche Zimmerei-Praxis + BTLx + Materialliste zusammen ab.

---

## 1. Allplan (Nemetschek) – Holzbau-Funktionsumfang

### 1.1 Was Allplan selbst mitbringt (Aufgabenbereich „Dach“)
Quelle: Allplan-Hilfe 2026/2027 (help.allplan.com)

| Bereich | Funktion laut Hilfe |
|---|---|
| Dachgeometrie | Funktion **Dachebene** für Sattel-, Pult-, Mansard- und Tonnendächer; Dächer sind intern **Dach-Ebenenpaare**, keine Dachkörper. First-, Traufhöhe, Neigung beziehen sich auf die Ebenen. Dachhaut separat. [6486] |
| Gauben | Funktion **Gaube** innerhalb der Dachebenen [6486] |
| Sparren | „Sparren“: Sparrenlage in Dachebene legen; Eingabe frei / Ebene / Dachhaut; Bereich markieren, Parameter setzen, automatisch 3D [6702, 6698] |
| Pfetten, Kehlbalken | eigene Funktionen **Pfette** (Höhenlage über Ebene/Punkt) und **Kehlbalken** (Höhe am angeklickten Punkt) [6706, 6708] |
| Weitere Hölzer | Gratsparren, Pfosten, **Wechsel** (bei Sparren, Sparrenpfetten, Balken, Zangen, Kehlbalken), Zangen [6698, 6704] |
| Funktion zuweisen | Holzbauteilen eine Funktion zuweisen, z. B. Windrispe, Kopfband, Strebe [10205] |
| Verschneidung | Alle Bauteile 3D, verschneiden sich „nach eingestellter Priorität“ [6698] |
| Listen | Auswertung über Listen nach Typ und Material [6698] |
| Ändern | „Stahl-, Holzbauverlegungen modifizieren“ – Parameter einer Sparren-/Balken-/Sparrenpfettenverlegung nachträglich ändern [6714] |
| Einschränkung | Sparrenlage hängt bei der Erstellung von den Dachebenen ab, wird aber bei späterer Änderung der Ebenen **nicht** nachgeführt [6698] |

Fazit: Allplan ist ein Architektur-/Ingenieur-BIM-System. Der Dach-Teil ist für Entwurf, Massen und Pläne gut, aber **kein Abbundprogramm** (keine zimmermannsmäßigen Verbindungen, keine Maschinenausgabe im Standard).

### 1.2 „Allplan Timber“ = Weto-Integration
Quelle: Pressemitteilung Allplan/Weto 23.04.2009; Weto-Seite „AllPlan All Add-In“; BFW-Übersicht Holzbau-CAD

- 2009: Allplan + Weto AG stellen eine integrierte Lösung „für Entwurf, Produktion und Maschinensteuerung im Holzbau“ vor: Module **Design** (Dächer, Holzwände, Decken in 2D/3D; Abbund, Fachwerk, Holzrahmen, Block- und Massivholzbau, freier Holzbau), **Production** (Abbund für Zimmereien, Fertighaus, Blockhaus; „produktionsspezifische Verbindungen, Listen und Zeichnungen“) und **CNC Controlling** (Datenübergabe an CNC-Abbundmaschine). Allplan 2009 konnte erstmals dreischichtige Holzbauwände ohne Zusatzsoftware.
- Weto „All Add-In Dach“ (Listenpreis **580 €**): Dachassistent, **Gaubenassistent** (Satteldach-, Walm-, Schlepp-, Trapez-, Pyramidengaube; Gaubenhölzer wie Pfosten, Brüstungshölzer, Kehlbohlen werden in Echtzeit erzeugt), Sparren per 2 Klicks mit festem/variablem Achsmaß, Grat-/Kehlsparren per Klick, Dachfenster/Kamine mit **automatischer Auswechslung** (inkl. Lattung), Verschneidung („Anschluss/Ausklinkung“), Bauteil brechen/teilen, Profilierung (Sparrenköpfe), Allplan-Reports.
- Weto „All Add-In Planung / Timber House Planner“ (Listenpreis **1.980 €**): zusätzlich Wände mit bis zu **10 Schichten** (Holzrahmen, Beplankung, Lattung, Schalung, Blockbohlen), Eck-/Anschlussständer, Wandeck- und Stoßregeln, Öffnungen mit automatischer Holzanpassung, Stahlträger (ISO-Profile), **Verbindungen: Blatt / Überblattung / Stoß (Kopf/Längs), Hakenblatt, mehrfache und freie Klauen (Kerven), Abgratung, Wechsel, Nut, Fase, gerader Stoß, freie Markierung**, Zimmererlisten.
- BFW-Übersicht nennt außerdem für Weto/Allplan: „Exakte Grat-/Kehlsparrenverschneidungen“, Design2Cost-Kostenermittlung, CNC-Schnittstellen (Hundegger, Schmidler …) und Preise Dachkonstruktion 2.500 €, Wandkonstruktion 1.500 €, **Maschinenansteuerung 4.000 €** (Zusatzmodule, älterer Listenstand).
- Allplan-Datenformate (offizielle Liste): DWG/DXF, DGN, RVT, PDF/3D-PDF, **IFC 2x3 und 4**, SKP, OBJ, 3DM, CPIXML … – **kein BTL/BTLx**. Maschinenausgabe also nur über das Add-In.

### 1.3 Funktionskatalog „Allplan-Timber-Klasse“ (zusammengeführt, als Checkliste für uns)

| Thema | Funktionen |
|---|---|
| Dach | Satteldach, Pultdach, Walmdach, Krüppelwalm, Mansard, Zeltdach; Dachassistent aus Grundriss (Traufpunkte + Neigung je Seite); Dachausmittlung (Grat, Kehle, First automatisch) |
| Gauben | Schlepp-, Sattel-, Walm-, Trapez-, Spitzgaube; automatische Auswechslung, Gaubenpfosten, Kehlbohlen |
| Hölzer | Sparren (Achsmaß fest/variabel), Grat-/Kehlsparren, Schifter, Pfetten (First-, Mittel-, Fußpfette), Kehlbalken, Zangen, Stuhlsäulen/Pfosten, Kopfbänder, Streben, Windrispen, Wechsel |
| Wand/Decke | Holzrahmenbau (Schwelle, Rähm, Ständer, Riegel, Sturz), Mehrschicht-Aufbau (Beplankung, Dämmung, Lattung), Öffnungen mit automatischer Holzverteilung, Deckenbalken; Element-/Rippenbau |
| Verbindungen | Zapfen/Zapfenloch, Versatz (Stirn-, Fersen-, doppelter Versatz), Klaue/Kerve, Blatt (Überblattung, Hakenblatt, gerades Blatt), Schwalbenschwanz, Abgratung, Nut, Fase, Bohrung |
| Abbund | Bauteilnummerierung (Position), gleiche Teile zusammenfassen, Abbundzeichnungen je Stab |
| Listen | Holzliste/Stückliste (Querschnitt, Länge, Anzahl, m³, lfm, m²), Zimmererlisten, Massen für Kalkulation |
| Pläne | Grundriss, Schnitte, Ansichten, Werkpläne mit automatischer Bemaßung |
| Export | IFC, DWG/DXF, PDF; BTL/BTLx bzw. Maschinenformat über Add-In |

Quellen: help.allplan.com 6486/6698/6702/6704/6706/6708/10205/6714; weto.com/allplan-all-add-in.html; allplan.com Pressemitteilung 2009; bfw-suedbaden.de CAD-Übersicht; allplan.com/de/system/datenaustauschformate/

---

## 2. Maschinen- und Datenformate

### 2.1 BTL (klassisch) und BTLx (design2machine)
Quelle: design2machine.com (BTLx-Seite, Dokumentation, XSD 2.4)

- 2006 von **cadwork und SEMA** gestartet, „Industriestandard für den Datentransfer zwischen Konstruktionssoftware und NC-Maschinen“. Ergebnis: BTL V10 (ASCII). **BTLx** ist der XML-Nachfolger.
- BTLx ist **frei nutzbar**, hat ein **XML-Schema (XSD)** zur Validierung, beschreibt Bauteile **maschinenunabhängig**, enthält **alle Bearbeitungen** vollständig dokumentiert.
- Dateien: `*.btlx` (XML-Text) oder `*.btlz` (ZIP-komprimiert).
- Aktuell: **BTLx 2.4** (PDF-Doku 07.09.2026, HTML-Doku 01.12.2026); ältere 2.1/2.2/2.3 verfügbar.
- Werkzeuge: kostenloser **BTL-Viewer** von design2machine (auch GitHub `design2machine/BtlViewer`), Beispieldateien unter design2machine.com/example-btlx.

#### Aufbau einer BTLx-Datei (aus dem XSD 2.4)

```
<BTLx Version="2.4" Language="...">            (Namespace https://www.design2machine.com)
  <FileHistory>                                  optional: InitialExportProgram, EditingProgram
  <Project Name="..." Number Customer Architect Editor DeliveryDate ...>
    <UserAttributes/>                            optional
    <Rawparts>  <Rawpart/>  ...                  optional (Rohteile/Nesting)
    <Parts>
      <Part SingleMemberNumber AssemblyNumber OrderNumber Designation Annotation
            Storey Group Package Material TimberGrade QualityGrade
            Count Length Width Height  PlaningLength StartOffset EndOffset Weight ...>
        <Transformations/>                       Lage im Gesamtmodell (für 3D-Viewer)
        <GrainDirection/> <ReferenceSide Side="1..4" Align/>
        <UserReferencePlanes/>
        <Processings>
          <JackRafterCut .../> <Lap .../> <Tenon .../> <Drilling .../> ...
        </Processings>
        <Shape/>                                 optional: 3D-Geometrie zur Kontrolle
      </Part>
    </Parts>
    <Composites>                                 optional: Module/Layers/Elements (Elementbau)
  </Project>
</BTLx>
```

- **Pflicht je Part:** `Length`, `Width`, `Height` (mm). Bauteil = Quader (Rohquerschnitt); alle Bearbeitungen beziehen sich auf eine **Bezugsseite** (`ReferencePlaneID`, Seiten 1–4 längs, dazu Stirnseiten) mit lokalem Koordinatensystem (X entlang der Länge, Y quer, Tiefe ins Holz).
- **Pflicht je Processing** (ProcessingBaseType): `Name`, `ProcessID` (eindeutige Nummer), dazu `ReferencePlaneID`; optional `Process` (yes/no), `Priority`, `ProcessingQuality` (automatic/visible/fast), `Recess`, `Comment`.

#### Wichtige Bearbeitungen (Processings) und ihre Parameter (XSD 2.4)

| BTLx-Processing | Zimmerer-Begriff | Parameter (Elemente) |
|---|---|---|
| **JackRafterCut** | Schifterschnitt / schräger Abschnitt am Stabende (Sparrenfuß/-kopf, Lotschnitt, Gratanschluss) | Orientation (start/end), StartX, StartY, StartDepth, Angle (Standard 90°), Inclination (Standard 90°) |
| DoubleCut | Doppelschnitt (z. B. Gratsparrenkopf, zwei Ebenen) | – |
| RidgeValleyCut | First-/Kehlschnitt | – |
| LongitudinalCut | Längsschnitt (Abgratung, Ausklinken längs) | – |
| **Lap** | Blatt / Überblattung / Ausklinkung / Kerve (rechteckige Tasche vom Rand) | Orientation, StartX, StartY, Angle, Inclination, Slope, Length, Width, Depth, LeadAngle(Parallel), LeadInclination(Parallel), MachiningLimits |
| BirdsMouth | **Klaue** (Sparrenklaue auf der Pfette) | – |
| HipValleyRafterNotch | Grat-/Kehlsparrenklaue | – |
| **Tenon** | **Zapfen** | Orientation, StartX, StartY, StartDepth, Angle, Inclination, Rotation, LengthLimitedTop/Bottom, Length, Width, Height, Shape, ShapeRadius, Chamfer |
| **Mortise** | **Zapfenloch** | StartX, StartY, StartDepth, Angle, Slope, Inclination, LengthLimitedTop/Bottom, Length, Width, Depth, Shape, ShapeRadius |
| StepJoint / StepJointNotch | **Versatz** (Stirnversatz, Fersenversatz) am Strebenende / Gegenstück im Balken | – |
| DovetailTenon / DovetailMortise | **Schwalbenschwanz**-Zapfen / -Loch | – |
| Dovetail, TyroleanDovetail | Schwalbenschwanz, Tiroler Schloss (Blockbau) | – |
| SimpleScarf, ScarfJoint | gerader Stoß / Hakenblatt, Längsstoß | – |
| FrenchRidgeLap | Firstblatt (Französisches Blatt) | – |
| House / HouseMortise | Einlassung (Balken in Balken eingelassen) | – |
| Slot | Schlitz (z. B. für Stahlblech) | – |
| **Drilling** | **Bohrung** (Stabdübel, Bolzen) | StartX, StartY, Angle, Inclination, DepthLimited (yes/no), Depth (Std. 50), Diameter (Std. 20) |
| Pocket | Tasche | – |
| Chamfer | Fase | – |
| Marking, Text | Anriss, Beschriftung (Positionsnummer auf dem Holz) | – |
| ProfileHead, RoundArch, ProfileCambered | Sparrenkopf-Profil, Bogen, Überhöhung | – |
| FreeContour, SawContour, MillContour | freie Kontur (Platten, Elemente) | – |
| LogHouseHalfLap, LogHouseJoint, LogHouseFront | Blockbau | – |
| NailContour, StapleContour, ScrewContour, GlueArea, InsulationArea … | Elementbau (Nagelbrücke, Dämmung, Kleber) | – |

Vollständige Liste der `ProcessingElements` in 2.4: JackRafterCut, LongitudinalCut, DoubleCut, RidgeValleyCut, SawCut, Slot, BirdsMouth, HipValleyRafterNotch, Lap, LogHouseHalfLap, FrenchRidgeLap, Chamfer, LogHouseJoint, LogHouseFront, Pocket, Drilling, Tenon, Mortise, House, HouseMortise, DovetailTenon, DovetailMortise, JapaneseTenon, JapaneseMortise, Marking, Text, SimpleScarf, ScarfJoint, StepJoint, StepJointNotch, ProfileFront, ProfileCambered, RoundArch, Planing, ProfileHead, Sphere, TriangleCut, TyroleanDovetail, Dovetail, FreeContour, SawContour, MillContour, NailContour, StapleContour, ScrewContour, TapeContour, PenContour, GlueArea, PlaningArea, PlasterArea, InsulationArea, LockoutArea, FreeSurface, Variant, PatternContour, Labeling (+ ProcessingGroup, Connector).

#### Was wir für einen BTLx-Export brauchen
1. **Stabmodell**: jedes Holz als Quader mit lokalem Koordinatensystem (Ursprung, Längsachse, Bezugsseite 1) + Transformation ins Gesamtmodell.
2. **Verbindungen als Parameter, nicht als Mesh**: Eine Verbindung (z. B. Sparren auf Pfette) erzeugt je beteiligtem Stab ein Processing (Sparren: BirdsMouth/Lap; Pfette: nichts oder Lap). Geometrie in Three.js wird aus denselben Parametern erzeugt (CSG nur zur Anzeige).
3. **Umrechnung** Welt → Bauteilkoordinaten (StartX, StartY, Winkel Angle/Inclination auf Bezugsseite) – das ist die eigentliche Arbeit; bei JackRafterCut, Lap, Drilling überschaubar.
4. **Nummerierung** (SingleMemberNumber, Designation, Count für gleiche Teile), Material/TimberGrade (z. B. C24, BSH GL24h).
5. **Validierung** gegen die XSD 2.4 (z. B. im Test mit xmllint) und Sichtkontrolle im **kostenlosen BTL-Viewer**. Danach Test mit dem Abbundzentrum/Maschinenlieferanten des Betriebs (falls vorhanden) – Maschinensoftware (z. B. Hundegger Cambium) importiert BTLx.

### 2.2 BVX (Hundegger)
- **BVX** ist das Hundegger-eigene Format (Vorläufer BVN für K1, BVX1 für SC3, aktuell BVX für die Hundegger-Software **Cambium**) – laut Erfahrungsbericht eines Zimmermeisters auf baubeaver.de.
- cadwork: Datenübergabe an Hundeggers EKP bzw. Cambium „via BVX oder BTLx“ (cadwork.de Joinery Center).
- Be.Smart-Doku: BVX erlaubt das Vordefinieren von Bearbeitungen und Regeln (Sägen etc.) für Holzrahmenbau-Fertigung.
- Hundegger-Prospekte nennen „CAMBIUM BVX STANDARD“ als Modul. → Für uns: **BTLx reicht**, Cambium liest BTLx; BVX ist proprietär, nicht nötig.

### 2.3 IFC im Holzbau
- Allplan exportiert IFC 2x3/4; cadwork, Dietrich's, SEMA, hsbcad ebenfalls (BFW-Übersicht).
- Holzrahmenwand in IFC (buildingSMART-Forum): **IfcWall als Aggregat ohne eigene Geometrie**, Teile als **IfcMember** (Ständer, Riegel), **IfcCovering/IfcPlate** (Beplankung), **IfcMechanicalFastener** (Verbinder), über IfcElementAssembly/IfcRelAggregates. Balken/Sparren = IfcBeam/IfcMember.
- IFC transportiert **Geometrie und Eigenschaften**, aber **keine parametrischen Abbundbearbeitungen** in der Form, die eine Maschine braucht → IFC für Architekt/Statiker/Koordination, BTLx für die Maschine. Holzbau-Konfigurator.de nutzt IFC gerade als Übergabe *in* cadwork/SEMA/Dietrich's („nimmt die lästige Ersterfassung ab“).
- Für uns: IFC-Export später (Phase 3), z. B. mit web-ifc / IfcOpenShell-wasm; nicht MVP.

### 2.4 Sonstige
- DXF/DWG (2D-Pläne, Platten), PDF (Werkpläne), CSV/XLS (Holzlisten), HLI (alte Holzlisten-Schnittstelle, Dietrich's/S&S).

---

## 3. Vergleichstabelle

Preisangaben: wo nicht anders genannt aus der BFW-Südbaden-Übersicht (Herstellerangaben, **älterer Listenstand**, nur Richtwert, heute meist Miete/Wartung zusätzlich).

| | **Allplan + Weto (Timber)** | **cadwork** | **Dietrich's** | **SEMA** | **hsbcad** |
|---|---|---|---|---|---|
| Hersteller/Sitz | Allplan GmbH (Nemetschek), München + Weto AG, Tittling | cadwork (CH, DE-Niederlassung Hildesheim) | Dietrich's Technology, Neubiberg (DE) | SEMA GmbH, Wildpoldsried (DE) | hsbcad (NL/BE; früher über ITW Befestigungssysteme, Kaufbeuren) |
| Plattform | Windows, Plug-in in Allplan | Windows, eigenständig (2D + 3D) | Windows, eigenständig, modular | Windows, eigenständig, modular | Plug-in auf **AutoCAD** und **Revit** („hsbDesign for Revit“) |
| Stärken | Architektur + Holzbau in einem BIM-System, Dach-/Gaubenassistent, IFC, Kostenermittlung | „3D-CAD/CAM-Referenz im Holzbau“; sehr frei modellierbar, Ingenieurholzbau, viele Formate (IFC, BTL, DSTV, STEP …), Leica-Tachymeter, Schul-/Studentenversion | Komplettpaket Zimmerei: Eingabeplanung, Statik, Bauphysik, Treppen, Blockbau, **HRB-Editor** (Holzrahmenbau mit Vorgaben sehr schnell), Tachymeter/Leica/Flexijet | Sehr komplex/mächtig; Dach, Treppen, Blockbau, Bauphysik; 11+ Sprachen; Mitbegründer BTL/BTLx; Zimmerer-Paket und Holzsystembau-Paket | Vorfertigung/Elementbau, CLT, große Fertighaus-/Offsite-Betriebe, Revit-Integration für BIM |
| Schwächen | Holzbau nur über Add-In, kein BTLx im Standard, Sparren folgen Dachänderung nicht | Einarbeitung, Preis | Schulung nötig, Preis auf Anfrage | Hohe Einarbeitungszeit (baubeaver), Preiserhöhungen (Forum) | braucht AutoCAD/Revit-Lizenz zusätzlich |
| Preis (öffentlich) | Weto All Add-In Dach 580 €, Planung 1.980 €; Dachkonstr. 2.500 €, Wand 1.500 €, Maschinenansteuerung 4.000 € (+ Allplan-Lizenz; Allplan US-Pakete ab ca. 3.480 $/Jahr) | Basispaket 9.000 €, Standard (mit Abbund) 10.800 €, Elementbau 13.800 €, Maschine 5.000 € (älterer Stand); heute „nicht öffentlich“, Studentenversion ab CHF 100 | „auf Anfrage“ | nicht öffentlich (Kauf oder Miete, Cloud-Lizenz) | „auf Anfrage“; Preis-Matching-Aktion; + Autodesk-Abo |
| Typische Nutzer | Architekten, Ingenieure, Bauunternehmen, Zimmereien mit Planungsleistung | Zimmereien, Ingenieurholzbau, Abbundzentren, Fassade, Treppen, Schreinereien | Zimmereien jeder Größe, Holzhausbau, Abbunddienstleister, Dachdecker | Zimmereien (Meisterschulen), Treppenbauer, Fertighaus | Fertighaus, Offsite, CLT-Hersteller, große Holzbaufirmen |
| Maschinenausgabe | über Weto (Hundegger, Schmidler …) | BTL/BTLx, BVX, Hundegger, Krüsi, Weinmann … | alle gängigen Abbund- und Elementanlagen | BTL/BTLx, alle gängigen | alle gängigen (Stab-, Platten-, Elementbearbeitung) |

Weitere günstige Anbieter (zur Einordnung): **Kessels Abbund** ab 790 € (Dach-Dialogeingabe, Sparren, Schifter, Grat/Kehle, Wechsel, Gauben, Holzliste, BTL), **Nussreiner** (MegaCAD-basiert, Einsteiger 2D 1.500 €, BTL 10 an Hundegger/Krüsi/Weinmann), **TrimFox** (ca. 3.500 € fürs Dach, Miete möglich, BVX), **Alpha-Software/AlphaSchift** (2.900 € Grundprogramm, „sehr benutzerfreundlich“ laut Nutzer), **Weto** Freeware mit eingeschränktem Umfang.

Neue **Browser-Tools** (2025/26):
| Tool | Was | Grenzen |
|---|---|---|
| **Krokwio** (krokwio.pl, v1.0, Okt. 2026) | Browser-Dachstuhlplanung für Zimmerer: Sattel- und Walmdach, Sparren/Kehlbalken, Kerven, 2D/3D, Werkstattkarten je Holz, PDF, **QR-Codes**; PL/EN | kein Deutsch, kein BTLx erkennbar, nur Dach |
| **HolzBau 3D** (holzbau3d.app) | kostenlos bis 40 Teile, Pergola/Carport/Dachstuhl, Holzliste; Premium: Abbundpläne, Zuschnittoptimierung, PDF | eher Heimwerker/kleine Bauten |
| **Timra** (timra.app) | Sauna, Gartenhaus, Carport parametrisch, Doku für 34,50 $ | Endkunden, keine Zimmerei-Tiefe |
| Holzbau-Konfigurator.de | Ersterfassung + Kalkulation, IFC-Übergabe an cadwork/SEMA/Dietrich's | kein Abbund |

---

## 4. Lücken und Chancen für ein kleines, modernes Web-/Mobil-Tool

1. **Aufmaß auf der Baustelle am Handy**: Alle großen Systeme sind Windows-Desktop. Aufmaß läuft heute über Zettel, Laser + Foto oder teure Tachymeter-Anbindung (Leica/Flexijet). Chance: Aufmaß-Skizze am Handy (Wände, Traufhöhen, Dachneigung, Sparrenabstände), Foto als Hintergrund, Bluetooth-Laser später. (Die bestehende Holz-CAD hat bereits Skizzenfoto als kalibrierten Hintergrund – aus Projektnotizen.)
2. **Einfachheit**: SEMA/Dietrich's/cadwork brauchen Schulungen (baubeaver, Nutzerkommentare). Kleine Betriebe vergeben 3D-Planung oft extern (zimmerer-treff.com). Chance: geführte Assistenten für 80 % der Alltagsaufträge (Satteldach-Sanierung, Carport, Gaube, Anbau, Terrassendach, Pultdach).
3. **Preis**: 5.000–15.000 € + Wartung + Maschinenmodul 4.000–5.000 €. Chance: kostenlos/geringes Abo, BTLx-Export ohne Aufpreis (Format ist frei).
4. **Durchgängigkeit zur Materialliste/Bestellung**: Holzliste direkt in Bestellung/Materialliste, Baustelle, Rapport, Teams – das bieten die CAD-Systeme nur über ERP-Schnittstellen.
5. **Werkstatt/Abbund am Handy**: Werkstattkarten je Holz mit QR-Code (Krokwio zeigt die Idee), Abbund-Checkliste, Bauteil abhaken, Montageplan am Tablet.
6. **Handabbund-Unterstützung**: Kleine Betriebe ohne CNC brauchen **Anrisspläne** (Längen, Winkel, Klauenmaße, Schifterwinkel) statt Maschinendaten – fast kein Tool ist darauf optimiert.
7. **Offline & sofort**: PWA ohne Installation, auf jedem Gerät, Daten lokal + Sync.
8. **Übergabe nach außen**: BTLx an Lohnabbund (Abbundzentrum), IFC/PDF an Architekt/Statiker – statt eigener Maschine.

Risiken: Statik-Nachweise (nicht anbieten, nur Vorbemessung/Hinweis), Haftung bei Maßfehlern, Grat-/Kehlgeometrie bei ungleichen Neigungen ist mathematisch anspruchsvoll, Maschinenpraxis (Werkzeugradien, Bezugsseiten) muss mit realer Maschine getestet werden.

---

## 5. Empfohlenes MVP (Priorität, mit Schwierigkeit)

Schwierigkeit: S = klein (Tage), M = mittel (1–2 Wochen), L = groß (Wochen), XL = sehr groß.

| Prio | Funktion | Inhalt | Schwierigkeit |
|---|---|---|---|
| 1 | **Datenmodell Stab/Bauteil** | Holz = Quader (Querschnitt b/h, Länge, Lage, Achse), Material/Güte, Positionsnummer, Gruppe (Dach/Wand/Decke); Projekt = Baustelle der Materialliste | S |
| 2 | **Holzliste/Stückliste → Materialliste** | Gruppieren gleicher Teile, Anzahl, lfm, m³, Handelslängen-Zuschlag/Verschnitt, Export in Materialliste (gleiches JSON) + CSV/PDF | S–M |
| 3 | **Satteldach-/Pultdach-Assistent** | Eingabe: Grundriss (Rechteck), Traufhöhe, Neigung, Überstände, Sparrenquerschnitt, Achsmaß → Sparren, Fuß-/Mittel-/Firstpfette, Kehlbalken, Zangen, Stuhlsäulen; 3D-Ansicht (Three.js) + 2D-Schnitt | M |
| 4 | **Aufmaß am Handy** | Grundriss-/Giebelaufmaß per Touch mit Maßeingabe, Foto-Hintergrund (vorhanden), Übernahme in Dach-Assistenten | M |
| 5 | **Sparrenzuschnitt/Anrissblatt** | je Sparren: Länge, Lotschnitt-/Fußwinkel, Klauentiefe und -lage, Kopfprofil; druckbare Werkstattkarte mit QR | M |
| 6 | **Grundverbindungen** | Klaue (BirdsMouth), Lot-/Schifterschnitt (JackRafterCut), Blatt/Ausklinkung (Lap), Bohrung (Drilling) – parametrisch, in 3D sichtbar | M–L |
| 7 | **BTLx-Export (Grundstock)** | Parts + JackRafterCut, Lap, BirdsMouth, Drilling, Marking/Text; XSD-Validierung; Prüfung im BTL-Viewer | M |
| 8 | **Wechsel/Auswechslung** | Dachfenster, Kamin: Sparren unterbrechen, Wechsel einfügen | M |
| 9 | **Walmdach + Grat-/Kehlsparren, Schifter** | Dachausmittlung, Gratsparren, Schifter mit Doppelschnitt (DoubleCut/JackRafterCut), Kehle | L |
| 10 | **Gauben** | Schleppgaube, dann Satteldachgaube mit Auswechslung und Kehlbohlen | L |
| 11 | **Holzrahmenwand** | Wand mit Schwelle/Rähm/Ständer (Achsmaß), Öffnungen mit Sturz/Brüstung, Beplankung als Platten-Stückliste | M–L |
| 12 | **Zapfen/Zapfenloch, Versatz, Schwalbenschwanz** | Tenon/Mortise, StepJoint/StepJointNotch, DovetailTenon/Mortise inkl. BTLx | L |
| 13 | **Werkpläne PDF** | Grundriss, Schnitt, Sparrenlage, bemaßt; Abbundzeichnung je Holz | M–L |
| 14 | **IFC-Export** | IfcBeam/IfcMember, Aggregate | M |
| 15 | Später | Decken-/Elementbau, Kalkulation, Statik-Vorbemessung (nur Hinweis), Bluetooth-Laser, Zuschnittoptimierung (Handelslängen) | L–XL |

Empfehlung zur Architektur (kurz):
- **Ein Kernmodell, zwei Ansichten**: parametrische Objekte (Dach, Wand, Verbindung) erzeugen Stäbe; Three.js nur Darstellung. Keine Geometrie-Kernel-Abhängigkeit am Anfang; CSG (z. B. three-bvh-csg) nur für die Anzeige von Ausschnitten.
- **Alle Maße in mm**, Winkel in Grad wie BTLx; Bauteil-Lokalkoordinaten von Anfang an mitführen, sonst wird der BTLx-Export später teuer.
- **BTLx-Export früh testen** mit einem echten Abbundzentrum/Lohnabbund aus der Region (Datei + Rückmeldung), weil Bezugsseiten/Orientierung die häufigste Fehlerquelle sind.
- Bestehende Holz-CAD (2D, Offline-PWA, Android-WebView) als Aufmaß-/Skizzenmodul weiterverwenden; 3D-Dachmodul als neuer Teil.

---

## Quellen

- Allplan-Hilfe Dachmodellierung: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6486.htm
- Allplan-Hilfe Sparrenkonstruktion/Skelettbau: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6698.htm
- Allplan-Hilfe Sparren: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6702.htm
- Allplan-Hilfe Wechsel: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6704.htm
- Allplan-Hilfe Pfette: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6706.htm
- Allplan-Hilfe Kehlbalken: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6708.htm
- Allplan-Hilfe Holzbauverlegungen modifizieren: https://help.allplan.com/Allplan/2026-1/1031/Allplan/6714.htm
- Allplan-Hilfe Funktion (Windrispe, Kopfband …): https://help.allplan.com/Allplan/2027-0/1031/Allplan/10205.htm
- Allplan Datenaustauschformate: https://www.allplan.com/de/system/datenaustauschformate/
- Allplan/Weto Pressemitteilung 2009: https://www.allplan.com/press-reports/press-report/optimized-work-processes-in-timber-construction-with-integrated-solution-from-weto-and-nemetschek-al/
- Allplan Pakete/Preise (US): https://www.allplan.com/us_en/package-overview/
- Weto All Add-In für Allplan: https://www.weto.com/allplan-all-add-in.html
- design2machine BTLx: https://design2machine.com/btlx/index.html
- BTLx Dokumentation: https://design2machine.com/btlx/documentation.html
- BTLx 2.4 HTML-Doku/XSD: https://design2machine.com/btlx/documentation24/BTLx_2_4_0.html , https://design2machine.com/btlx/BTLx_2_4_0.xsd
- BTLx 2.4 PDF: https://design2machine.com/btlx/BTLx_2_4_0.pdf
- BTL-Viewer: https://github.com/design2machine/BtlViewer
- Lignocam zu BTLx: https://lignocam.com/btlx/?lang=en
- SoftXpert BTLx-CNC-Anbindung (ab CHF 7.000): https://www.softxpert.ch/btlx-cnc-anbindung.php
- cadwork Joinery Center (BVX/BTLx an Hundegger): https://cadwork.de/en/solutions/joinery-center/
- Be.Smart Hundegger BVX: https://docs.besmart.software/design-data-management-and-exchange/cnc-exporters/cnc-wood-exporters/hundegger-bvx/introduction
- Hundegger Maschinen/Cambium: https://www.hundegger.com/en/machines
- buildingSMART-Forum Holzrahmenwand in IFC: https://forums.buildingsmart.org/t/ideal-description-of-a-timber-frame-wall-in-ifc-schema/3525
- Holzbau-Konfigurator IFC-Export: https://holzbau-konfigurator.de/ifc-export-abbundsoftware/
- BFW Südbaden, Übersicht CAD-Software Holzbau (Preise, Herstellerangaben): https://www.bfw-suedbaden.de/wp-content/uploads/2023/04/2.1.2_CAD-Uebersicht.pdf
- BauBeaver Abbundprogramme im Vergleich: https://baubeaver.de/abbundprogramme-holzbau-software/
- cadwork: https://cadwork.swiss/ ; Schreinerdigital cadwork: https://schreinerdigital.de/digitalisierung/software/cadwork
- Dietrich's: https://en.dietrichs.com/
- SEMA Zimmerer-Paket: https://www.sema-soft.com/de/solutions/sema-zimmerer-paket ; Holzsystembau: https://www.sema-soft.com/de/solutions/sema-holzsystembau-paket
- SEMA Forum (Vergleich zu Dietrich's): https://www.sema-soft.net/viewtopic.php?t=3114
- hsbcad Revit: https://www.hsbcad.com/solutions/design-toolset-revit ; AutoCAD StickFrame: https://www.hsbcad.com/tools/hsbstickframe-hsbdesign-autocad
- Zimmerer-Treff (CAD im Betrieb oder extern): https://zimmerer-treff.com/blog/detail/7907/3d-cad-planung-im-eigenen-betrieb-oder-extern-vergeben-
- Krokwio: https://krokwio.pl/en/
- HolzBau 3D: https://holzbau3d.app/en
- Timra: https://www.timra.app/en

Unsicherheiten: Preise der BFW-Übersicht sind ein älterer Listenstand (Datei 2023 hochgeladen, Daten vermutlich älter); aktuelle Preise der großen Anbieter sind nicht öffentlich. Die Parameternamen der Processings stammen aus der XSD 2.4; die genaue Bedeutung (Bezugsseiten, Winkelkonventionen) muss vor der Umsetzung im BTLx-2.4-PDF mit Skizzen nachgelesen werden.
