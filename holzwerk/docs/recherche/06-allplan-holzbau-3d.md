# Allplan (Nemetschek): Holzbau, 3D/BIM und Austausch – Vertiefung für Holzwerk M6–M8

Stand: 09.12.2026. Ergänzt die Berichte 01–04 und wiederholt sie nicht. Bereits dort steht:
- **01:** Editionen, Preise, Projektstruktur, Bedienmuster (Punkteingabe, Fang, Eigenschaftenpalette), Reports, Formate.
- **02:** Weto-Add-in, BTLx-Grundstruktur und Liste aller Processings, Vergleich cadwork/Dietrich's/SEMA/hsbcad.
- **03:** allgemeine Schmerzpunkte (Lernkurve, Performance, IFC-Fehler, Holzrahmenwand nur per SmartPart).
- **04:** Zielarchitektur C#/WPF und das geplante Datenmodell.

Dieser Bericht geht tiefer in den **Dach- und Holzbauteil-Teil von Allplan 2026/2027** und in **IFC/BTLx im Detail**. Am Ende steht, was davon für die Meilensteine M6–M8 wirklich nötig ist und was im Datenmodell jetzt schon angelegt werden sollte.

Kennzeichnung: **[Q]** = durch Quelle belegt, **[A]** = eigene Ableitung/Einschätzung, **[unsicher]** = nicht verifiziert.
Keine Übernahme von Namen, Icons, Texten oder Optik. Allplan-Begriffe stehen hier nur zur Beschreibung. In Holzwerk nehmen wir eigene, neutrale Begriffe aus der Zimmerersprache.

---

## 0. Kurzfazit

1. **Allplans Dach ist ein Ebenenmodell, kein Dachstuhl.** Die Hilfe sagt wörtlich: „Dachebenen sind keine Dächer!“. Dachebenen sind Ebenenpaare, an die sich Wände und Dachhaut anpassen. Die Hölzer (Sparren, Pfetten …) werden danach als „Holzbauverlegung“ hineingelegt. [Q]
2. **Die Hölzer kennen ihr Dach nur beim Erzeugen.** Danach sind es laut Nutzer „stumpfe 3D-Bauteile“. Ändert sich die Neigung, gibt man sie an der Verlegung von Hand neu ein und schiebt die Höhe nach. Das ist seit etwa 2003 unverändert. [Q] Holzwerk hat diesen Punkt mit dem parametrischen Dach (v0.1) schon gelöst. Er darf bei Walm, Gauben und Verbindungen nicht wieder verloren gehen.
3. **Verbindungen gibt es in Allplan nur als Verschneidung nach Priorität.** Die Pfette schneidet den Sparren mit einer „Einbindetiefe“ aus, der Gratsparren schneidet die Sparren aus. Ein Objekt wie „Zapfen“, „Klaue“ oder „Versatz“ gibt es im Standard nicht, also auch keine Abbunddaten. [Q] Für BTLx braucht Holzwerk **Verbindungen als eigene Objekte**, die je Stab parametrische Bearbeitungen erzeugen.
4. **Listen:** Im Standard gibt es nur zwei Holzbau-Reports (Querschnitt, Länge, Stück, Volumen, Matrix). Es fehlen Abbundliste, Bestell-Längen mit Zugabe und Handelslängen sowie ein Materialauszug aus dem Dachaufbau. [Q/A]
5. **IFC:** Allplan exportiert Sparren, Pfetten und Balkenlagen **alle als `IfcBeam`**. Andere Programme lesen sie deshalb falsch (z. B. als Stahlträger). [Q] Holzwerk sollte von Anfang an fachlich richtig zuordnen: `IfcMember` mit RAFTER/PURLIN/COLLAR/STUD …, dazu Holz-Material-Psets und **stabile GUIDs**.
6. **BTLx:** Allplan selbst hat keinen BTLx-Export (siehe 02). Eine gute offene Vorlage für die Architektur ist **compas_timber** (ETH Zürich, MIT-Lizenz). Dort erzeugen Verbindungen je Bauteil BTLx-Bearbeitungen, und jede Bearbeitung kann ihre Geometrie selbst berechnen (Parameter → 3D und 3D → Parameter). [Q]
7. **Werkpläne je Bauteil** (Abbundzeichnung, Anrissblatt) hat Allplan im Standard nicht, nur über das Add-in. Für eine kleine Zimmerei ohne Maschine ist das aber der wichtigste Ausgang nach der Holzliste. [A]
8. **Wichtigste Datenmodell-Baustelle jetzt:** Die erzeugten Stäbe bekommen bei jedem `Erzeuge()` eine neue `Guid` (`Satteldach.Erzeuge()` → `new Stab`). Damit sind Overrides, stabile Positionsnummern, IFC-GUIDs und Abgleich mit der Maschine nicht möglich. Das sollte vor M7 behoben werden (Abschnitt 8).

---

## 1. Dach in Allplan 2026: Aufbau und Funktionsweise

### 1.1 Das Ebenenmodell
Quellen: Hilfe „Aufgabenbereich Dach“ (92372), „Dachmodellierung, eine Einführung“ (6486), „Dachfläche“ (254634)

| Werkzeug | Was es tut | Bemerkung |
|---|---|---|
| **Dachebene** | Umriss als Polygon, Traufhöhe, je Traufkante ein Profil (Pult, Sattel, Mansard, Tonne, „durch zwei Punkte“). Ergebnis ist ein Dachebenenkörper (Ebenenpaar oben/unten), der die Standardebenen „ausstanzt“. [Q] | Ein Walmdach entsteht, wenn alle Traufkanten ein geneigtes Profil bekommen; Grat- und Kehllinien ergeben sich aus den Ebenenschnitten. [A] |
| **Gaube in Dachebene** | Gaubenumriss als Polygon *im* Hauptdachkörper, eigene Traufhöhe und Profile (Sattel, Pult/Schlepp, Mansard, Tonne). Danach wird der Dachkörper neu berechnet, und alle ebenenbezogenen Bauteile passen sich an. [Q] | Soll die Gaube eine Dachhaut mit Überstand bekommen, muss der Gaubenkörper vollständig im Hauptdach liegen. [Q] Gaubenhölzer (Pfosten, Brüstung, Kehlbohle) werden im Standard **nicht** erzeugt, das macht erst das Weto-Add-in (02). |
| **Dachfläche** (neuer) | Konturbasierte, einzelne geneigte Fläche mit Kanteneinstellungen; laut Hilfe nicht für Tonnen- oder Mansarddächer. [Q] | Laut Nutzer lassen sich hier **keine Grat- und Kehlsparren** erzeugen. Zudem binden sich Sparren nur über die Dachhaut an eine Dachfläche. [Q, Forum] Es gibt also **zwei konkurrierende Dachkonzepte** im selben Programm. |
| **Freies Ebenenpaar** | Örtlich begrenzte, auch geneigte Ebenen mit Vorrang vor Standardebenen. [Q] | Wird für Sonderfälle genutzt, z. B. eine fallende Traufe über ein 3D-Modell, das in Ebenen umgewandelt wird. [Q, Forum] |
| **Dachhaut** | Mehrschichtiger Dachaufbau (z. B. Dämmung) über einem Dachebenenprofil. [Q] | Bezug für die Sparrenhöhe: Die Oberkante der Sparren kann an die Unterkante der Dachhaut gebunden werden. [Q] |
| **Dachflächenfenster** (+ SmartPart) | Öffnung in der Dachhaut, optional mit Bibliothekselement. [Q] | Die Auswechslung in der Sparrenlage ist ein getrennter Schritt („Wechsel“). [Q] |
| Sichtfilter-Ebene, Splitten und senken, Dachkörper kopieren/spiegeln, Dachebene in freie Ebenen auflösen | Grundriss-Darstellung im DG, Split-Level, Bearbeitung | Architektur-Werkzeuge, für die Zimmerei unwichtig. [A] |

**Kernaussage der Hilfe:** „Sie haben es hier nicht direkt mit Dächern zu tun, sondern mit einer Ansammlung von Dach-Ebenenpaaren!“ First- und Traufhöhe sowie Neigung beziehen sich nur auf die Ebenen. Tipp der Hilfe: „Erzeugen Sie stets nur die Ebenen, die Sie für die Elemente brauchen, die Sie gerade eingeben.“ [Q 6486]

**Folgerung [A]:** Das Ebenenmodell ist für Architekten gebaut: Wände, Räume und Decken sollen sich der Dachform anpassen. Eine Zimmerei denkt umgekehrt. Sie braucht einen **Dachstuhl als Objekt** (System, Neigungen, Querschnitte, Abstände), aus dem die Hölzer entstehen, und die Dachflächen folgen daraus. Holzwerk sollte die Dachfläche nur als **abgeleitete Arbeitsebene** anbieten (für Dachfenster, Lattung, Ansichten) und nicht als eigenständiges Grundobjekt.

### 1.2 Holzbauteile („Skelettbau“)
Quellen: 92372, 6705 (Grat-/Kehlsparren), 6720 (Parameter)

| Bauteil | Erzeugung und Parameter |
|---|---|
| **Sparren** | Eingabe frei, in einer Ebene oder auf der Dachhaut. **Form an Traufe und First** wählbar (Abschluss-Varianten). „Höhe Oberkante über Dach“ wahlweise bezogen auf OK oder UK. Ändert man sie, wird der Sparren senkrecht zur Dachneigung verschoben und im Grundriss automatisch verlängert. Bei der Eingabe sind Dachneigung und Traufhöhe gesperrt (sie kommen aus der Ebene), beim Ändern sind sie frei. **Gegendachneigung und Gegensparrenhöhe** erzeugen schräge Firstausbildungen. [Q] |
| **Grat-/Kehlsparren** | Klick auf die Schnittlinie zweier Ebenen. Vorhandene Sparren werden **sofort ausgeschnitten** (so entstehen Schifter), und die Oberkante bekommt automatisch einen **Knick** (Abgratung/Auskehlung). Eine eigene Funktion passt die Unterseite nachträglich **V-förmig** an die Sparrenschräge an. [Q] |
| **Pfette** | Höhenlage über Ebene oder Punkt, **Einbindetiefe** = wie tief die Pfette den Sparren ausschneidet. [Q] Das ist Allplans Ersatz für die Kerve. |
| **Sparrenpfetten/Konterlattung** | Überstand an Anfang und Ende. [Q] |
| **Kehlbalken, Zange** | Zwischen Sparren bzw. zwischen Sparren und Pfosten. [Q] |
| **Pfosten** | Mit Verlegewinkel im Grundriss. [Q] |
| **Wechsel** | Bei Sparren, Sparrenpfetten, Balken, Zangen und Kehlbalken. [Q] |
| **Balken** | Balkenlagen. [Q] |
| **Allgemeines Holzbauteil** | Freier Stab mit wählbarem oberem/unterem Abschluss und einer **Funktion** (Kopfband, Strebe, Windrispe …), nach der in Listen ausgewertet wird. [Q] |
| **Querschnitt** | Rechteck b/h oder beliebiges Profil aus dem Symbolkatalog (auch selbst gezeichnete 2D-Kontur, Kreisteilung 8–360, Standard 36). [Q] |
| **Priorität / starre Bauteilverschneidung** | Das Bauteil mit höherer Priorität schneidet das andere aus. „Starr“ bedeutet, dass der Ausschnitt bleibt, auch wenn das schneidende Bauteil gelöscht wird. [Q] |
| **Favoriten / Eigenschaften übernehmen** | Parametersätze speichern und laden bzw. von einem vorhandenen Bauteil übernehmen. [Q] |

**Was im Standard fehlt [Q/A]:** Klaue/Kerve als Bearbeitung mit Maßen, Zapfen, Versatz, Blatt, Schwalbenschwanz, Bohrungen für Stabdübel, Sparrenkopf-Profile als Holzbearbeitung, Positionsnummern für den Abbund, Abbundzeichnungen und Maschinenausgabe. Das alles liefert erst das Weto-Add-in (siehe 02, 1.2).

### 1.3 Parametrik und Änderbarkeit: wie es sich im Alltag anfühlt
- „Stahl-, Holzbauverlegungen modifizieren“ ändert die Parameter einer ganzen Verlegung (Abstand, Querschnitt, Neigung). [Q 6714]
- „Stahl-, Holzbauteile aktualisieren“ berechnet nur die 3D-Darstellung neu. Es holt die Hölzer **nicht** an die geänderte Dachebene heran. [Q, Forum 2023]
- Typischer Ablauf nach einer Neigungsänderung: Doppelklick auf die Verlegung, die Dachneigung dort von Hand eintragen, dann die Höhe von Hand nachschieben. [Q, Forum 2023]
- Die Länge einer einzelnen Pfette wird über allgemeine „Punkte modifizieren“ in einer Iso-Ansicht geändert, nicht über eine eigene Funktion. [Q, Forum]

---

## 2. Verbindungen und Bearbeitungen

### 2.1 Allplan-Ansatz: Boolesche Verschneidung
Allplan modelliert Holzanschlüsse über **Priorität + Ausschnitt** (Pfette > Sparren, Gratsparren > Sparren) und über die Einbindetiefe. [Q 6720, 6705] Vorteile: einfach und robust für Pläne und Mengen. Nachteile [A]:
- Die Information „hier ist eine Klaue mit Tiefe 30 mm und Lotschnitt“ geht verloren. Es bleibt nur ein Volumenkörper mit Ausschnitt.
- Deshalb gibt es keine Abbundliste mit Bearbeitungen, keinen BTLx-Export und keine Anrissmaße.
- Aus Volumenkörpern die Bearbeitungen zurückzurechnen („Feature Recognition“) ist sehr aufwendig. Genau deshalb exportieren Holzbaubetriebe aus Allplan nur Grobgeometrie und konstruieren in der Abbundsoftware neu (siehe 03, 1.7).

### 2.2 Holzwerk-Ansatz: Verbindung als Objekt
Vorbild für die Architektur ist **compas_timber** (Open Source, MIT, ETH Zürich; Grasshopper-Plug-in und Python-Bibliothek) [Q]:
- **Element** (Balken/Platte) mit Achse, Breite, Höhe, Hochrichtung und einem **Rohteil (Blank)**, das an den Enden verlängert werden kann.
- Eine **Verbindung (Joint)** zwischen zwei Elementen hat eine **Topologie** (L, T, X …). Sie fügt jedem beteiligten Element **Features** hinzu. Diese Features sind direkt BTLx-Bearbeitungen (`JackRafterCut`, `Lap`, `Drilling`, `DoubleCut`, `FrenchRidgeLap`, `StepJoint`, `Tenon`, `Mortise`, `DovetailTenon` …).
- Jede Bearbeitung kann zweierlei: **Geometrie → Parameter** (z. B. `JackRafterCut.from_plane_and_beam`) und **Parameter → Geometrie** (`plane_from_params_and_beam`) für Anzeige und Volumenberechnung. Alle Parameter stehen im lokalen System der **Bezugsseite** (RS1–RS6, in der Datei 1-basiert).
- `process_joinery()` löscht bei jeder Neuberechnung die Features aller Verbindungen und erzeugt sie neu. Die Verbindungen sind also die Quelle, die Bearbeitungen werden daraus abgeleitet.
- Es gibt einen BTLx-Writer und einen -Reader. Der Reader eignet sich gut für Rundlauf-Tests: schreiben, lesen, vergleichen.

### 2.3 Zuordnung Zimmerer-Verbindung → Bearbeitungen je Stab

| Verbindung (Zimmerersprache) | Stab A bekommt | Stab B bekommt | Priorität für Holzwerk |
|---|---|---|---|
| Sparren auf Pfette (Kerve/Klaue) | `BirdsMouth` (oder `Lap`) | nichts (oder flacher `Lap` bei Aufkämmung) | **hoch** |
| Sparren am First (Lotschnitt, stumpf) | `JackRafterCut` | `JackRafterCut` | **hoch** |
| Sparrenfuß (Lot-/Waageschnitt) | `JackRafterCut` bzw. `DoubleCut` | – | **hoch** |
| Firstblatt (Französisches Blatt) | `FrenchRidgeLap` | `FrenchRidgeLap` | mittel |
| Scherzapfen am First | `Tenon` | `Mortise` | mittel |
| Kehlbalken/Zange an Sparren (Blatt oder angelascht) | `Lap` (optional) + `Drilling` | `Lap` (optional) + `Drilling` | **hoch** (Zange nur Bohrung) |
| Stütze in Schwelle/Pfette | `Tenon` | `Mortise` | mittel |
| Strebe/Kopfband an Stütze/Pfette (Versatz) | `StepJoint` (oder `JackRafterCut` + `Tenon`) | `StepJointNotch` | mittel |
| Pfettenstoß (gerader Stoß / Hakenblatt) | `JackRafterCut` / `SimpleScarf` / `ScarfJoint` | Gegenstück | mittel |
| Wechsel in Sparren/Balken (Einlassung, Schwalbenschwanz) | `House` / `DovetailTenon` | `HouseMortise` / `DovetailMortise` | mittel (Dachfenster, Kamin) |
| Schifter am Gratsparren | `JackRafterCut` mit Winkel **und** Neigung bzw. `DoubleCut` | – | später (mit Walm) |
| Gratsparrenfuß / Kehlsparren auf Pfette | `HipValleyRafterNotch` | – | später |
| Abgratung/Auskehlung Gratsparren | `RidgeValleyCut` bzw. `LongitudinalCut` | – | später |
| Stabdübel/Bolzen | `Drilling` | `Drilling` | **hoch** (einfach) |
| Positionsnummer aufs Holz | `Text` / `Marking` | – | **hoch** (einfach, großer Nutzen) |

Hinweis: Die genauen Parameterbedeutungen (z. B. `Angle` vs. `Inclination`, Lage von StartX) stehen im BTLx-2.4-PDF mit Skizzen und müssen je Bearbeitung dort nachgelesen werden. Die Tabelle legt nur die Zuordnung fest. [A]

### 2.4 Holzrahmenbau und Elementierung
- Allplan: kein Standardbauteil, nur Community-SmartParts oder das Add-in (03, 1.2). Fertigteil-„Elementieren“ gibt es nur für Beton (Precast). [Q 71049]
- Weinmann-Multifunktionsbrücken lesen das Herstellerformat **WUP** (Viewer „wupViewer“). Abbundprogramme geben dazu „BTLx-Wand“ aus. cadwork nennt eine WUP-Schnittstellenversion 3.2. [Q, cadwork-Kompendium V28, Weinmann-Broschüre] Für eine kleine Zimmerei ohne Elementanlage ist das irrelevant. Es zeigt aber, dass BTLx mit `Composites` (Element > Layer > Parts) auch Wände abbilden kann.
- **Für Holzwerk [A]:** Eine Holzrahmenwand ist ein Generator wie das Dach: Achse, Höhe, Aufbau, Ständerraster, Öffnungen ergeben Schwelle, Rähm, Ständer, Sturz, Brüstung, Beplankung (Platten) und Dämmung (Fläche). Die Teilung in transportierbare Elemente kommt später. Für M6–M8 reicht die einzelne Wand mit Liste.

### 2.5 Decken und Balkenlagen
Allplan: „Balken“-Verlegung plus Wechsel, analog zu den Sparren. [Q] Holzwerk hat `Balkenlage` schon als Generator. Ergänzt werden sollten Auflager-Bearbeitungen (Balkenkopf auf Schwelle: `Lap`/`House`) und Wechsel an Deckenöffnungen (Treppe), sobald Verbindungen existieren.

---

## 3. Listen: Holzliste, Abbundliste, Materialauszug

### 3.1 Was Allplan liefert
Quelle: „Reports Skelettbau“ (6712), „Ordner Skelettbau“ (73908)
- Zwei mitgelieferte Report-Vorlagen: **„Sparrenkonstruktion – Ansichten“** und **„– Querschnitte“**. Inhalt: Bauteil mit Grafik (Ansicht oder Querschnitt), Querschnitt in mm, Länge, Stück, Gesamtlänge, Volumen, Gesamtvolumen, Summe je Querschnitt und Bauteil, dazu eine **Matrix Länge × Querschnitt** mit Bruttovolumen. [Q]
- Im Report Viewer kann man filtern, nach Bauteil oder Material sortieren und zwischen Brutto- und Nettovolumen umschalten. Ein Klick auf eine Zeile zoomt das Bauteil in der Zeichnung und markiert es. [Q]
- Gelistet werden nur Elemente aus dem Aufgabenbereich Dach. Allgemeine Holzbauteile erscheinen mit ihrer Funktion. Export nach Excel, PDF, Word; Layout im RDLC-Designer anpassbar. [Q]
- Allplan 2027: allgemeine automatische Positionsnummerierung („Mark Numbering“). [Q, Release Notes 2027; Details zum Holzbau nicht verifiziert]

### 3.2 Was eine Zimmerei tatsächlich braucht [A]

| Liste | Zweck | Inhalt | Status Holzwerk |
|---|---|---|---|
| **Holzliste (Bestellung)** | Holz beim Händler bestellen | Gruppiert nach Querschnitt, Material/Güte und **Bestell-Länge** (Fertiglänge + Zugabe, aufgerundet auf Raster oder Handelslänge), Stück, lfm, m³ | vorhanden (v0.1), Handelslängen fehlen |
| **Abbundliste** | Abbund von Hand oder Prüfung der Maschinendatei | Je **Position**: exakte Länge, Querschnitt, Anzahl, Bearbeitungen in Kurzform (z. B. „Kerve 30 / Lot 35°“), Bezugsseite, Gruppe (Dach, Wand W1) | fehlt (braucht Verbindungen) |
| **Materialauszug** | Bestellung Nicht-Holz | Platten (m², Format, Verschnitt), Latten/Konterlatten (lfm), Dämmung (m²), Folien (m²), Verbinder (Stk), aus dem Aufbau von Dach und Wand | geplant (04, 5.2) |
| **Kalkulationsmengen** | Angebot | m³ netto/brutto, m² Dachfläche, Anzahl Bearbeitungen je Art (als Maß für die Abbundzeit) | später |
| **Werkstattkarte / Anrissblatt** | Handabbund | Je Position eine Skizze mit Maßen und Winkeln, QR-Code | siehe 4.4 |

**Regel [A]:** Die **Holzliste** gruppiert grob (Querschnitt, Material, Bestell-Länge). Die **Positionsnummer** für Abbund und BTLx muss dagegen die **Bearbeitungen** mit einschließen. Zwei gleich lange Sparren mit gespiegelter Kerve sind beim Abbund verschiedene Teile, beim Bestellen aber dieselbe Zeile. Heute vergibt `Holzliste.Erzeuge` die Positionsnummer über `(Typ, Querschnitt, Material, gerundete Länge)`. Das muss bei M8 getrennt werden.

---

## 4. Austausch

### 4.1 BTLx: Ergänzungen zu 02
- Allplan: kein BTLx im Standard (02). Keine Änderung 2026/2027 gefunden. [Q/unsicher]
- **Was die Struktur für unser Modell bedeutet [A]:**
  - Ein `Part` ist der **Hüllquader** des fertigen Bauteils (Length/Width/Height in mm) mit einem lokalen System. Die Bearbeitungen beschreiben, was davon weggenommen wird. Den Rohteil-Zuschnitt (Kappzugabe) berechnet die Maschine selbst. Die Bestell-Zugabe gehört also in die Holzliste und nicht in die BTLx-Datei.
  - Der **Bezug ist immer eine Bezugsseite**: vier Längsseiten und zwei Stirnseiten (RS1–RS6). Wir sollten diese Nummerierung im Kern **einmal** festlegen, abgeleitet von `Stab.Achsen()` (x = Achse, z = Hochrichtung). Alle Bearbeitungen werden auf eine Bezugsseite bezogen gespeichert, nicht in Weltkoordinaten. Welche Seite genau RS1 ist und wo der Ursprung liegt, muss im BTLx-2.4-PDF nachgelesen werden. [unsicher]
  - `Transformations` je Part speichert die Lage im Gesamtmodell. Damit zeigen Viewer und Maschinensoftware das ganze Dach. Das ist leicht aus unserer Achse zu erzeugen.
  - `SingleMemberNumber`, `AssemblyNumber`, `Count`, `Designation`, `Group`, `Storey`, `Package`, `Material`, `TimberGrade` entsprechen unseren Feldern Positionsnummer, Gruppe, Anzahl, Bezeichnung, Geschoss, Material und Güte. Diese Felder sollten schon im Modell existieren (Abschnitt 8).
- **Validierung:** XSD-Prüfung im Test (04), dazu ein **Rundlauf** schreiben → lesen → vergleichen (wie bei compas_timber) und eine Sichtkontrolle im kostenlosen BTL-Viewer.
- **Maschinenlandschaft:** Hundegger (Cambium: BTLx oder BVX), Weinmann-Elementanlagen (WUP bzw. BTLx-Wand), Krüsi, Schmidler, Essetre (BTL/BTLx). Für eine kleine Zimmerei heißt das praktisch: **BTLx an den Lohnabbund**. [Q 02, A]

### 4.2 IFC: Allplans Zuordnung und was wir besser machen
- Allplan-Exportdialog: **„Rafters/purlins – Rafter structures, purlin structures, and beam structures → IfcBeam“**. Länge immer in Metern, mindestens drei Nachkommastellen nötig. Freiformgeometrie wird wahlweise trianguliert oder als B-Rep übertragen. Mehrschichtige Bauteile lassen sich in einzelne Schichten aufteilen. [Q 87733]
- Folge: Ein Autodesk-Support-Artikel beschreibt, dass Allplan-IFCs in Advance Steel als **Stahlbauteile** ankommen, weil alle Träger `IfcBeam` sind. [Q]
- Zertifizierung: IFC4 Reference View Export (Architektur) seit Allplan 2022. [Q] Eine Zertifizierung für 2027 steht laut 01 noch aus.

**IFC-Zuordnung für Holzwerk (IFC4, kompatibel zu 4.3) [Q für die Enum-Werte, A für die Zuordnung]:**

| Holzwerk | IFC-Klasse | PredefinedType |
|---|---|---|
| Sparren, Grat-/Kehlsparren, Schifter | `IfcMember` | `RAFTER` (Grat/Kehle: `RAFTER` + ObjectType „Gratsparren“) |
| Pfette (First, Mittel, Fuß) | `IfcMember` | `PURLIN` |
| Kehlbalken | `IfcMember` | `COLLAR` |
| Zange | `IfcMember` | `USERDEFINED` „Zange“ (oder `TIEBAR` ab 4.3 [unsicher]) |
| Strebe, Kopfband, Windrispe | `IfcMember` | `BRACE` / `STRUT` |
| Ständer (Holzrahmenwand) | `IfcMember` | `STUD` |
| Schwelle, Rähm | `IfcMember` | `PLATE` (Schwelle/Rähm im Rahmenbau) [unsicher, Definition prüfen] |
| Stütze, Stuhlsäule | `IfcColumn` (oder `IfcMember.POST`) | `COLUMN` |
| Deckenbalken | `IfcBeam` | `JOIST` |
| Sturz | `IfcBeam` | `LINTEL` |
| Beplankung, Schalung | `IfcPlate` | `SHEET` |
| Dämmung im Gefach | `IfcBuildingElementPart` | `INSULATION` (IFC4.3) bzw. `IfcCovering.INSULATION` |
| Dachstuhl als Ganzes | `IfcRoof` als Aggregat (`IfcRelAggregates`) der Stäbe | – |
| Holzrahmenwand | `IfcWall` als Aggregat ohne eigene Geometrie, Teile als `IfcMember`/`IfcPlate` (buildingSMART-Forum) | – |
| Verbinder (Schrauben, Winkel, Stabdübel) | `IfcMechanicalFastener` (eine Instanz darf eine ganze Reihe darstellen) | z. B. `BOLT`, `NAIL`, `SCREW`, `DOWEL` |

Ergänzungen [A]:
- **Material:** `IfcMaterial` „Nadelholz C24“ mit Pset für Holz (Holzart, Festigkeitsklasse); Positionsnummer in `Tag` oder `Name`.
- **Bearbeitungen in IFC:** Die Geometrie wird als geschnittener Körper übertragen (Extrusion mit `IfcBooleanClippingResult` oder B-Rep). IFC kennt zwar `IfcVoidingFeature` (Kerbe, Bohrung …), aber andere Programme werten das kaum aus. Die Maschinendaten gehen deshalb **nur über BTLx**.
- **GUIDs:** IFC-`GlobalId` aus unserer stabilen Bauteil-Id ableiten. Dann erkennen Koordinationsprogramme bei erneutem Export dieselben Bauteile wieder. Das geht nur mit stabilen Ids (Abschnitt 8).
- **Einheit:** In mm exportieren (bei uns verlustfrei) oder in m mit ausreichend Nachkommastellen.

### 4.3 DWG/DXF
Allplan exportiert DWG/DXF bis Version 2018. Nutzer melden verzogene Grundrisse und fehlende Linien (03, 1.7). Holzwerk hat bereits einen DXF-Export (M3). Für M7 kommt hinzu: **Schnitte und Ansichten aus dem 3D-Modell als 2D-Zeichnung**, die dann wie jede andere Zeichnung nach DXF/PDF gehen. Ein eigener 3D-DXF-Export ist unnötig. [A]

### 4.4 Schnitte, Ansichten und Werkpläne je Bauteil
- Allplan: assoziative Schnitte und Ansichten aus Schnittführung bzw. Bauwerksstruktur (01, 2.3). Werkpläne je Holz (Abbundzeichnung) gibt es im Standard nicht, nur über das Add-in. [Q/A]
- **Für Holzwerk [A]:**
  1. **Dachschnitt/Giebelansicht** aus dem Modell: Schnittebene + Blickrichtung + Tiefe. Die Stäbe werden als Quader mit Endschnitten geschnitten, die Kanten projiziert, verdeckte Kanten zunächst weggelassen oder gestrichelt. Für Holzstäbe (konvexe Körper) ist das viel einfacher als allgemeines Hidden-Line.
  2. **Sparrenlage in Draufsicht** (Achsmaße, Positionsnummern) als Montageplan.
  3. **Werkstattkarte je Position:** Ansicht auf Bezugsseite 1 und eine Seitenansicht, Bemaßung ab Bezugskante, Winkel der Endschnitte, Kervenmaße, Bohrungen, Anzahl, Querschnitt, Material, QR-Code. Das ist für den Handabbund wertvoller als jede Maschinendatei, und es nutzt dieselben Bearbeitungsparameter wie BTLx.
  - Alle drei sind **abgeleitete Zeichnungen**: Sie werden bei Modelländerung neu erzeugt. Von Hand ergänzte Maße und Texte liegen auf einer eigenen Ebene darüber.

---

## 5. Bedienkonzept 3D: was Allplan macht und was wir übernehmen

| Allplan-Muster | Bewertung | Holzwerk [A] |
|---|---|---|
| Dachebene → Hölzer hineinlegen (zwei Schritte, lose gekoppelt) | Ursache der Hauptklage | **Ein Schritt:** Dachstuhl-Assistent erzeugt Dachflächen *und* Hölzer aus denselben Parametern. |
| Profil je Traufkante anklicken | Gute Idee für unregelmäßige Grundrisse | Je Umrisskante: Traufe (Neigung) oder Giebel/Ortgang. Daraus ergeben sich Satteldach, Pultdach, Walm, Krüppelwalm. |
| Eingaben in Dialog mit Skizze („Verlegeparameter“ grafisch) | Gut verständlich | Eigenschaftenfeld mit kleiner **Systemskizze**, deren Maße live hervorgehoben werden. |
| Favoriten / Eigenschaften übernehmen | Gut, aber dateibasiert | **Betriebs-Vorlagen** (z. B. „Pfettendach KVH 8/20, e = 80“) im Programm und im Projekt gespeichert. |
| Priorität + starre Verschneidung | Unklar und fehleranfällig | Explizite **Verbindungen** mit Typ, sichtbar und änderbar; Regeln je Dachsystem automatisch. |
| „Aktualisieren“-Befehle | Nutzer erwarten Automatik | Alles Abgeleitete wird automatisch neu berechnet; es gibt keinen Aktualisieren-Knopf. |
| Ausdehnungsrichtung per Klick | Normal | Übernehmen, plus Fang auf Achsen und Kanten in 3D. |
| Ebenen-/Höhenbezug (Standardebenen, freie Ebenen) | Für Architektur gut, für die Zimmerei zu abstrakt | **Geschosse mit OK/UK** reichen. Die Dachfläche ist zusätzlich eine **Arbeitsebene**: In der Dachaufsicht zeichnet man Dachfenster, Wechsel und Kamine in 2D, und das Modell rechnet sie in die geneigte Fläche um. |

**Parametrik und Handänderungen vereinbaren [A]:** Das schwierigste Bedienproblem ist dieses: Der Nutzer will einen einzelnen erzeugten Sparren ändern (z. B. Sparren 7 stärker, weil eine Last darauf liegt), und trotzdem soll das Dach parametrisch bleiben. Lösung: Jeder erzeugte Stab hat einen **stabilen Schlüssel** (z. B. `Sparren/links/7`). Handänderungen speichert der Generator als **Abweichung** zu diesem Schlüssel (Querschnitt, Versatz, „entfernt“). Bei der Neuberechnung werden die Abweichungen wieder angewendet. Ein expliziter Befehl „Vom Dach lösen“ macht daraus freie Stäbe. So arbeiten auch Regel- und Assistentensysteme anderer Programme sinngemäß. Allplan hat diesen Mechanismus nicht, deshalb „fängt das ganze von vorne an“ (03, 1.2).

---

## 6. Holzbau-spezifische Schmerzpunkte aus Foren (Ergänzung zu 03)

| # | Schmerzpunkt | Beleg | Gegenmaßnahme Holzwerk |
|---|---|---|---|
| 1 | Sparrenverlegung folgt geänderter Dachneigung nicht. „Aktualisieren“ wirkt nicht, die Höhe muss man von Hand nachschieben. Danach sind es „stumpfe 3D Bauteile ohne Interaktivität“, und „20 Jahre später [ist] keinerlei Unterschied zu erkennen“ (Vergleich mit Schulungsunterlagen von 2003). | connect.allplan.com, Thread „Holzbauverlegung (Sparren), Anpassung an geänderte Dachneigung?“, 22.02.2023 | Dach als Generator (vorhanden), stabile Schlüssel + Abweichungen (5.) |
| 2 | Zwei Dachkonzepte: Mit „Dachfläche“ gibt es keine Grat-/Kehlsparren und keine Höhenlinien, Sparren binden nur über die Dachhaut an. Nutzer weichen auf „Dachebene“ aus. | Thread oben; campus.allplan.com „Kehlsparren konstruieren“ | Genau **ein** Dachobjekt; Dachflächen werden daraus abgeleitet |
| 3 | Gratsparren wird bei ungleich geneigten Dachflächen nicht an beiden Traufen abgeschnitten. Workarounds: „3D Körper mit Ebene trennen“ oder Dachebenen neu anlegen. Dazu die Frage, ob der Hexenschnitt falsch konstruiert wird. | connect.allplan.com „Gratsparren“, 04.04.2020 | Gratgeometrie aus beiden Dachebenen exakt berechnen und mit Tests absichern (ungleiche Neigungen, ungleiche Traufhöhen). Erst nach Satteldach/Pultdach. |
| 4 | Traufhöhe über 9,999 m bei der Sparrenverlegung zunächst nicht möglich (Programmfehler, Hotfix 2017-1-2). | connect.allplan.com „Traufhöhe Bezugsebene nicht höher als 9,9990 m“ | Keine künstlichen Feldgrenzen; Eigenschafts-Tests mit großen und kleinen Werten |
| 5 | Länge einer gezeichneten Pfette ändern: keine eigene Funktion, Umweg über „Punkte modifizieren“ in der Iso-Ansicht, danach die angrenzenden Hölzer nachziehen. | connect.allplan.com „Pfettenlänge modifizieren“ | Griffe an Stabenden in 3D und im Grundriss, Zahleneingabe „Länge“/„Überstand“, Verbindungen ziehen mit |
| 6 | Fallende Traufe (schräge Wand): Sparren und Pfetten schräg abschneiden geht nur über ein freies 3D-Modell, das in Ebenen umgewandelt wird; schräge Balken sind „Sonderlösungen“. | connect.allplan.com „Dach mit fallender Traufe“ | Traufkante darf geneigt sein (Traufhöhe Anfang/Ende); erst nach M8 |
| 7 | Sparren mit Architekturwerkzeugen „basteln“ (Profilwand → 3D-Körper → um 90° drehen). | connect.allplan.com „Wände als Sparren möglich??“ | Freier Stab mit Fang auf alles ist ein Grundwerkzeug (vorhanden als `Stab`) |
| 8 | IFC: alle Hölzer als `IfcBeam`, andere Programme deuten sie falsch (als Stahl). | Autodesk-Support-Artikel; Allplan-Hilfe 87733 | Fachlich richtige IFC-Zuordnung (4.2) |
| 9 | Pfette und Sparren verschneiden sich nur über Priorität/Einbindetiefe, ohne Kervenmaße. | Hilfe 6720 | Verbindungsobjekte mit Maßen (2.2) |

Hinweis zur Quellenlage: Die Foren sind von Architekten geprägt. Zimmerer-Stimmen zu Allplan gibt es wenige, weil Zimmereien meist gleich ein Abbundprogramm nutzen (siehe 02, 03).

---

## 7. Was braucht eine kleine Zimmerei wirklich?

### 7.1 Reihenfolge nach Nutzen [A]
1. **Satteldach und Pultdach als Pfettendach** mit Holzliste: vorhanden.
2. **Kehlbalkendach und Sparrendach** (ohne Pfetten, mit Kehlbalken/Zangen) als Systemwahl im selben Assistenten (PLAN.md: „saubere Wahl des Dachsystems“).
3. **Dachfenster/Kamin mit Auswechslung** (Wechsel, unterbrochene Sparren): kommt in fast jedem Sanierungsauftrag vor.
4. **Dachschnitt und Sparrenlage als Plan** aus dem Modell.
5. **Grundverbindungen**: Kerve, Lot-/Fußschnitt, Kehlbalkenanschluss mit Bohrung, Positionsnummer auf dem Holz.
6. **Werkstattkarte je Position** (Handabbund) + **Abbundliste**.
7. **BTLx-Export** dieser Grundverbindungen für den Lohnabbund.
8. **IFC-Export** für Architekt und Statiker.
9. **Walmdach** mit Grat, Schifter und Kehle; danach **Gauben** (Schlepp-, dann Satteldachgaube).
10. **Holzrahmenwand** als Generator mit Liste.

### 7.2 Überladen für eine kleine Zimmerei [A]
- Allgemeines Ebenenmodell mit Ebenenpaaren, Sichtfilter-Ebenen, Split-Level und „Dachebene in freie Ebenen auflösen“.
- Tonnen- und Mansarddächer, Tonnengauben (selten; später als Sonderfall).
- Stahlprofile aus Katalogen, frei gezeichnete Profilquerschnitte mit Kreisteilung.
- Report-Layout-Designer (RDLC). Feste, gute Listen plus CSV/xlsx reichen.
- IDS-Prüfung, bSDD, Cloud-Modellserver, KI-Assistenten.
- Oberflächen für Animation/Rendering. Eine einfache Holzfarbe je Material reicht.
- Elementierung von Wänden für Elementanlagen (WUP) – nur bei Bedarf.

---

## 8. Datenmodell: was jetzt richtig angelegt werden sollte

Stand im Code (gelesen, nicht geändert):
- `Stab` hat `Id`, `Typ`, `Start/Ende`, `Hochrichtung`, `Querschnitt`, `Material`, `Zuschnittzugabe`, `ErzeugtVon`, `Positionsnummer` und `Achsen()`. Endschnitte und Bearbeitungen fehlen. Sie sind in 04, 3.5 vorgesehen.
- `Satteldach.Erzeuge()` und `Balkenlage.Erzeuge()` legen bei jedem Aufruf **neue** `Stab`-Objekte mit neuer `Guid` an.
- `Holzliste` vergibt Positionsnummern über `(Typ, Querschnitt, Material, gerundete Länge)` und schreibt sie zurück an die Stäbe.

Empfehlungen, in dieser Reihenfolge [A]:

1. **Stabile Schlüssel für erzeugte Stäbe.** `Stab.Id` für erzeugte Teile deterministisch aus `(Generator-Id, Schlüssel)` ableiten (z. B. namensbasierte UUID v5 aus `"{dachId}/Sparren/L/7"`). Zusätzlich `string? Schluessel` am Stab. Davon hängen ab: Abweichungen (5.), IFC-GlobalId (4.2), BTLx-Abgleich, Auswahl über Neuberechnungen hinweg und Undo.
2. **Abweichungen am Generator.** `Dictionary<string, StabAbweichung>` am Dach bzw. an der Balkenlage (Querschnitt, Material, Versatz, Entfernt, Verbindungstyp). Wird nach `Erzeuge()` angewendet. Das bleibt einfaches JSON und braucht kein Diff-Werkzeug.
3. **Bezugsseiten-Konvention festlegen und testen.** Eine Funktion `Bezugsseite(Stab, 1..6) → (Ursprung, X, Y, Z)` auf Basis von `Achsen()`, geprüft per Test gegen eine BTLx-Beispieldatei und den BTL-Viewer. Alle Bearbeitungen speichern ihre Parameter im System **ihrer** Bezugsseite, in mm und Grad, mit **BTLx-nahen Namen** (`StartX`, `StartY`, `StartDepth`, `Angle`, `Inclination`, `Depth`, `Diameter` …). Dann ist der Export eine reine Umbenennung, keine Umrechnung.
4. **Endschnitte als Teil des Stabs, nicht als Verbindung.** `Endschnitt` (Start/Ende: Ebene über Winkel und Neigung relativ zur Achse) bestimmt Fertiglänge, Volumen, 3D-Körper und `JackRafterCut`/`DoubleCut`. Das Dach setzt sie heute schon implizit (Lotschnitt am First), es muss nur sichtbar gespeichert werden.
5. **`Verbindung` als eigenes Objekt** (`Id`, `Typ`, `StabA`, `StabB` über die stabilen Ids, Parameter wie Kerventiefe oder Bohrungsdurchmesser). Die `Bearbeitungen` werden daraus **abgeleitet** und nicht gespeichert (Muster wie compas_timber `process_joinery`). Nur frei gesetzte Bearbeitungen (z. B. eine einzelne Bohrung) werden direkt am Stab gespeichert.
6. **Bearbeitungen polymorph und schmal.** Erste Typen: `Schnitt` (JackRafterCut), `Doppelschnitt`, `Kerve` (BirdsMouth), `Blatt`/`Ausklinkung` (Lap), `Bohrung` (Drilling), `Beschriftung` (Text). Jede Bearbeitung kann (a) ihr Wegnahme-Volumen als konvexe Teilkörper für 3D und Volumen liefern, (b) BTLx-XML schreiben und (c) eine Kurzbeschreibung für Abbundliste und Werkstattkarte erzeugen.
7. **Zwei Nummern trennen.** `Holzlisten-Gruppe` (Querschnitt, Material, Bestell-Länge) für die Bestellung und `Positionsnummer` aus einem **kanonischen Hash** (Querschnitt, Fertiglänge, Endschnitte, Bearbeitungen in Bauteilkoordinaten, Material) für Abbund, BTLx (`SingleMemberNumber`, `Count`) und Werkplan. Spiegelteile optional zusammenfassen (Einstellung).
8. **Material erweitern.** `Holzart`, `Festigkeitsklasse` (C24, GL24h), `Produkt` (KVH, BSH, Bauholz), `Oberfläche` (gehobelt/sägerau), optional `Feuchte`. Ziel: BTLx `Material`/`TimberGrade`, IFC-Material-Pset und Holzliste aus **einer** Quelle.
9. **Gruppen/Baugruppen.** `Gruppe` (Dachstuhl, Wand W1, Decke EG) und `Geschoss` am Stab, abgeleitet vom Generator. Werden zu BTLx `Group`/`Storey`/`Package`, IFC `IfcRoof`/`IfcWall`/`IfcElementAssembly` und Listen-Zwischenüberschriften.
10. **Rolle statt freiem Text.** `BauteilTyp` um `Gratsparren`, `Kehlsparren`, `Schifter`, `Kopfband`, `Windrispe`, `Staender`, `Sturz`, `Bruestung`, `Lattung` erweitern. Aus der Rolle folgen IFC-Typ (4.2), Listen-Sortierung und Standard-Verbindungen. Neue Werte nur anhängen, damit ältere Dateien lesbar bleiben (Migration laut 04, 3.6).
11. **Fertiglänge vs. Bestell-Länge.** `Zuschnittzugabe` am Stab ist eigentlich eine Listen-Regel. Fertiglänge aus Achse + Endschnitten, Bestell-Länge = Fertiglänge + Zugabe (aus `ListenEinstellungen`) aufgerundet. Der Stab selbst sollte nur Geometrie tragen.

---

## 9. Empfehlung für Holzwerk M6–M8

### M6 – Holzliste → Materialliste (laut PLAN.md), dazu Modell-Grundlagen
Funktionen in dieser Reihenfolge:
1. Holzliste als Bestellliste: Bestell-Länge = Fertiglänge + Zugabe, aufgerundet auf Raster **oder** auf eine Handelslängen-Tabelle (Einstellung). Ausgabe über Zwischenablage, `.materialliste.json` und xlsx (wie geplant).
2. Materialauszug aus Dachaufbau: Lattung/Konterlattung (lfm), Schalung/Platten (m² + Verschnitt), Dämmung/Folien (m²) – mit den Regeln aus 04, 5.2.
3. **Unsichtbare Vorarbeit im Kern** (ohne neue Oberfläche): stabile Ids/Schlüssel für erzeugte Stäbe (8.1), Endschnitte sichtbar speichern (8.4), erweitertes Material (8.8), Gruppe/Geschoss am Stab (8.9), BauteilTyp erweitern (8.10). Jede Änderung mit Migrationstest.

Datenmodell-Hinweis M6: Die Holzliste darf die **Positionsnummer nicht mehr an den Stab zurückschreiben**. Sie hat eigene Gruppennummern (8.7). Sonst kollidiert sie in M8 mit der Abbund-Nummer.

### M7 – 3D: Dachsysteme, Schnitte und Ansichten aus dem Modell
1. Dachstuhl-Assistent mit **Systemwahl**: Pfettendach (vorhanden), Kehlbalkendach, Sparrendach. Je Umrisskante „Traufe“ oder „Giebel“. Zunächst Rechteck, Satteldach und Pultdach.
2. **Abweichungen** an erzeugten Stäben (8.2) mit „Vom Dach lösen“.
3. **Auswechslung** für Dachfenster/Kamin: Rechteck in der Dachaufsicht als Arbeitsebene → Sparren unterbrechen, Wechsel einsetzen.
4. **Dachschnitt und Giebelansicht** als abgeleitete 2D-Zeichnung (Schnitt durch konvexe Stabkörper, Kantenprojektion), wird bei Modelländerung neu erzeugt. **Sparrenlage-Draufsicht** mit Positionsnummern.
5. Griffe an Stabenden in 3D (Länge/Überstand) und Fang auf Achsen und Kanten.
6. Erst danach: Walm (Grat, Schifter) mit Tests für ungleiche Neigungen.

Datenmodell-Hinweis M7: `Verbindung` als Objekt (8.5) einführen, **bevor** Kehlbalken- und Sparrendach entstehen. Der Generator legt dann neben den Stäben auch ihre Verbindungen an (Sparren–Pfette, Sparren–First, Kehlbalken–Sparren). Ohne das müssten diese Anschlüsse in M8 rückwirkend erkannt werden.

### M8 – IFC- und BTLx-Export
1. **Bearbeitungen** aus Verbindungen ableiten: Lot-/Fußschnitt (`JackRafterCut`/`DoubleCut`), Kerve (`BirdsMouth`), Blatt (`Lap`), Bohrung (`Drilling`), Positionsnummer (`Text`). In 3D sichtbar.
2. **Positionsnummern aus Geometrie-Hash** (8.7) und **Abbundliste**.
3. **Werkstattkarte je Position** (PDF, A4/A5, QR-Code): der erste greifbare Nutzen auch ohne Maschine.
4. **BTLx 2.4**: Project/Parts mit Transformations, Material, TimberGrade, Count, Group; Processings aus 1. XSD-Validierung, Rundlauf-Test, Prüfung im BTL-Viewer, danach **eine echte Datei an den Lohnabbund** (Rückmeldung zu Bezugsseiten und Winkeln).
5. **IFC4** (xBIM): Zuordnung nach 4.2, `IfcRoof` als Aggregat, Holz-Material, GlobalId aus stabiler Id, Prüfung in einem freien IFC-Viewer.
6. Danach (nicht M8): Zapfen/Zapfenloch, Versatz, Schwalbenschwanz-Wechsel, Firstblatt; Gauben; Holzrahmenwand.

Datenmodell-Hinweis M8: Die BTLx-Parameter liegen schon in Bezugsseiten-Koordinaten mit BTLx-Namen am Modell (8.3). Der Exporter ist dann nur noch Serialisierung. Für Tests empfiehlt sich je Bearbeitung ein kleines **Referenzbeispiel** (ein Sparren mit Kerve), dessen BTLx-Datei einmal im Viewer geprüft und danach als Golden File eingefroren wird.

---

## Quellen

**Allplan-Hilfe 2026 (help.allplan.com, Deutsch)**
- Aufgabenbereich Dach (Funktionsübersicht): https://help.allplan.com/Allplan/2026-0/1031/Allplan/92372.htm
- Dachmodellierung, eine Einführung („Dachebenen sind keine Dächer!“): https://help.allplan.com/Allplan/2026-0/1031/Allplan/6486.htm
- Gaube in Dachebene: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6495.htm
- Dachfläche (konturbasiert): https://help.allplan.com/Allplan/2026-0/1031/Allplan/254634.htm
- Grat-, Kehlsparren: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6705.htm
- Stahl-, Holzbauteile, Parameter (Form Traufe/First, Priorität, Einbindetiefe, Funktion, Gegendachneigung): https://help.allplan.com/Allplan/2026-0/1031/Allplan/6720.htm
- Reports Skelettbau: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6712.htm
- Ordner Skelettbau (Report-Inhalte): https://help.allplan.com/Allplan/2026-0/1031/Allplan/73908.htm
- Elementieren (iWall, Precast): https://help.allplan.com/Allplan/2027-0/1031/Allplan/71049.htm
- IFC Export Settings (advanced), Zuordnung „Rafters/purlins → IfcBeam“: https://help.allplan.com/Allplan/2025-1/1033/Allplan/87733.htm

**Allplan Produkt/News**
- Allplan 2027 Release Notes: https://www.allplan.com/us_en/system/releasenotes/2027/allplan-2027/
- Allplan 2027 Features: https://www.allplan.com/us_en/products/allplan-2027-features/
- IFC4-Reference-View-Zertifizierung 2022: https://www.allplan.com/us_en/press-releases/press-release/allplan-promotes-open-bim-workflows-for-buildings-infrastructure-and-fabrication/
- Allplan BIM-Kompendium (PDF): https://autoupdate.allplan.com/TLDs/downloads/downloads/Allp_komp_bim_en.pdf
- Weto All Add-In: https://www.weto.de/allplan-all-add-in.html

**Foren (Nutzerstimmen)**
- Holzbauverlegung passt sich nicht an Dachneigung an (2023): https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/holzbauverlegung-sparren-anpassung-an-geaenderte-dachneigung.html
- Gratsparren bei ungleicher Neigung (2020): https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/gratsparren.html
- Kehlsparren konstruieren (Dachfläche vs. Dachebene): https://campus.allplan.com/de/forum/themen/topic/topics/cad-architektur/kehlsparren-konstruieren.html
- Traufhöhe nicht höher als 9,999 m: https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/traufhoehe-bezugsebene-nicht-hoeher-als-99990-m.html
- Pfettenlänge modifizieren: https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/pfettenlaenge-modifizieren.html
- Dach mit fallender Traufe: https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/dach-mit-fallender-traufe.html
- Wände als Sparren: https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/waende-als-sparren-moeglich.html
- Autodesk-Support: Allplan-IFC wird als Stahl importiert: https://www.autodesk.com/support/technical/article/caas/sfdcarticles/sfdcarticles/IFC-exported-from-AllPlan-concrete-structure-is-imported-as-steel-elements-in-Advance-Steel.html

**IFC (buildingSMART)**
- IfcMemberTypeEnum (RAFTER, PURLIN, COLLAR, STUD, BRACE, STRUT, POST, PLATE …): https://standards.buildingsmart.org/IFC/DEV/IFC4_3/HTML/lexical/IfcMemberTypeEnum.html
- IfcMechanicalFastener: https://standards.buildingsmart.org/IFC/DEV/IFC4_3/HTML/lexical/IfcMechanicalFastener.html
- IfcElementAssembly: https://standards.buildingsmart.org/IFC/DEV/IFC4_3/HTML/lexical/IfcElementAssembly.html
- IfcBuildingElementPartTypeEnum (INSULATION): https://standards.buildingsmart.org/IFC/DEV/IFC4_3/HTML/lexical/IfcBuildingElementPartTypeEnum.html
- Holzrahmenwand in IFC (Forum): https://forums.buildingsmart.org/t/ideal-description-of-a-timber-frame-wall-in-ifc-schema/3525

**BTL/BTLx und offene Implementierungen**
- BTL 10.6 Schnittstellenbeschreibung (Referenzseiten, Koordinaten): https://www.design2machine.com/btl/btl_v106.pdf
- BTLx-Dokumentation (Übersicht, 2.4): https://design2machine.com/btlx/documentation.html
- compas_timber (MIT, ETH Zürich): https://github.com/gramaziokohler/compas_timber
- compas_timber BTLx-Beitragsleitfaden (Bezugsseiten, bidirektionale Parameter): https://github.com/gramaziokohler/compas_timber/blob/main/docs/contribution/BTLx_contribution_guide.md
- compas_timber Klassendiagramme (Element, Blank, Joint, BTLxWriter/Reader): https://github.com/gramaziokohler/compas_timber/blob/21db42e83bd67d97ce6e2f667dd289a6dc7789b0/docs/contribution/class_diagrams.md
- compas_timber Dokumentation: https://gramaziokohler.github.io/compas_timber/latest/

**Maschinen / Elementbau**
- cadwork Kompendium V28 (Multifunktionsbrücke, BTLx-Wand, WUP 3.2): https://cadwork.de/wp-content/uploads/2021/08/Kompendium-cadwork-Version-28.pdf
- Weinmann WALLTEQ Broschüre (wupViewer): https://stilesmachinery.com/wp-content/uploads/2025/01/weinmann-wallteq-gesamt-brochure-en-202408.pdf

**Holzbau-BIM-Praxis**
- BIMwood / Holz&BIM (TU München): https://www.arc.ed.tum.de/en/holz/forschung/holz-bim/
- „BIM in der Praxis – Holzbaugerechte Planungsprozesse“ (EBH 2023, PDF): https://forum-holzwissen.com/document/secure/ac15043d-0aea-4cab-8008-9832e1e646dd

**Unsicherheiten:**
- Die genaue Lage von RS1–RS6 und des Part-Ursprungs in BTLx 2.4 wurde nicht im Original-PDF geprüft.
- `IfcMemberTypeEnum.PLATE` für Schwelle/Rähm und `TIEBAR` für Zangen sind anhand der Enum-Liste angenommen, die Definitionstexte wurden nicht geprüft.
- Ob „Mark Numbering“ in Allplan 2027 auch Holzbauteile nummeriert, ist nicht belegt.
- Die Forumsbeiträge sind teils älter (2017–2023). Die Hilfe 2026 zeigt aber dieselben Funktionen, eine grundlegende Änderung ist nicht erkennbar.
