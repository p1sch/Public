# Allplan (Nemetschek): Funktionsanalyse als Inspiration für ein schlankes Web-CAD/BIM für eine Zimmerei

Stand der Recherche: 04.12.2026. Ziel: Konzepte verstehen, nicht kopieren. Name, Branding, Icons und Optik von Allplan werden **nicht** übernommen; die eigenen Begriffe sollten neutral sein (z. B. „Ebene/Folie“ statt „Teilbild“, „Gebäudestruktur“ statt „Bauwerksstruktur“, „Blatt“ statt „Planlayout“).

Kennzeichnung: **[Q]** = durch Quelle belegt, **[A]** = eigene Einschätzung/Ableitung, **[unsicher]** = nicht verifiziert.

---

## 0. Steckbrief

- Hersteller: Allplan GmbH (München), Tochter der Nemetschek SE; seit 1984; Windows 64-Bit; über 240.000 Anwender, ca. 20 Sprachen. [Q] https://de.wikipedia.org/wiki/Allplan
- **Aktuelle Version: Allplan 2027**, veröffentlicht am 28.10.2026, zusammen mit der KI-Schicht **„Allplan Max 2027“** (Feature Builder, Workflow Builder, AI Formula Writer, AI BIM Analyst, AI Drafter u. a.). [Q] https://de.wikipedia.org/wiki/Allplan , https://www.publicnow.com/view/B8D551400F20930434BE1680D0BCF94C6318B827
- Vorgänger: Allplan 2026 (08.10.2025) und 2026-1. [Q] https://www.allplan.com/us_en/system/releasenotes/2026/allplan-2026/
- Modellierkern: Siemens **Parasolid** (seit 2016). Grafik: Vulkan. [Q] Wikipedia; Editionsblatt https://softwareshop.net/wp-content/uploads/2025/10/Allplan_2026_Functions.pdf
- Relevante Meilensteine (Wikipedia): Bauwerksstruktur und Eigenschaften-Paletten (2008), SmartParts (2012), automatische Schnitte/Ansichten, IFC4, PythonParts (2017), Actionbar (2018), Attribut-Management (2019), Visual Scripting und Dach-Modellierer (2020), Formel-Attribute (2021), konfigurierbare Attributsets und Öffnungsobjekte (2023), Informationspalette und IDS (2025).

---

## 1. Produktlinie, Editionen, Preise

### 1.1 Editionen (Stand 2026/2027)
Allplan wird nicht mehr als „Architecture/Engineering“ verkauft, sondern als **eine** Plattform in gestaffelten Editionen [Q] (Editionsblatt 2026, Vergleichsseite 2027 https://www.allplan.com/fr/comparaison-des-packages/compare-allplan-features-2027/):

| Edition | Inhalt (gekürzt) |
|---|---|
| **Basic** | Schnittstellen, 3D-Modellierung (Parasolid), 2D-Zeichnen, Kollisionsprüfung, Visualisierung, Content-Paket „BIM Easy“ |
| **Concept** | + Bauteile (Wand, Decke, Unterzug, Stütze, Fundament, Treppe, Dach, Fenster, Tür, Fassade), Informationspalette, Xref-Manager, Geländemodell, Städtebau, Kanal/Leitungen, **Mengen und Kosten** |
| **Professional** | + Redshift-Rendering, erweitertes Informationsmanagement (Cloud-Referenzen, IDS, bSDD, Graphic Override), **Bewehrung**, Stahlbau-Anschlüsse, Straße, Baustelleneinrichtung |
| **Ultimate** | + Verbau/Baugrube, **Fertigteile (Precast)**, Elementpläne, parametrische Modellierung (Brücke/Tunnel), Vorspannung, Brückenstatik |
| **Civil** | Infrastruktur/Brücke (früher „Allplan Bridge“, seit 2018; „Allplan Road“ seit 2020) |
| **Precast** | Fertigteil-Spezialisierung (Elementplanung, MES/ERP-Export wie PXML, UniCAM) |

- Cloud-Dienste in allen Editionen (nur im Abo): **BIMPLUS** (Cloud-Plattform), Allplan Share (Teamarbeit), Allplan Exchange (Planverteilung), Model Viewer, Bluebeam-Anbindung. [Q] Editionsblatt
- **Holzbau/Timber**: Eine eigene Timber-Edition gibt es 2026/2027 **nicht**. Holzbau-Funktionen stecken im Aufgabenbereich **Dach** (Dachebene, Dachhaut, Sparren, Pfetten, Kehlbalken, Zangen, Pfosten, Wechsel, Grat-/Kehlsparren, „Allgemeines Stahl-/Holzbauteil“). [Q] https://help.allplan.com/Allplan/2027-0/1031/Allplan/10208.htm . Für Abbund/CNC (BTL) ist Allplan nicht das Werkzeug; im Nemetschek-Konzern übernimmt das traditionell SEMA bzw. Zimmereisoftware anderer Anbieter (cadwork, Dietrich's, hsbcad). [A] Ein früheres Add-on „Allplan Timber“ gab es um 2014–2016. [unsicher]

### 1.2 Preismodell
- Überwiegend **Abo (Subscription)**; Kauflizenzen nur auf Anfrage. Listenpreise laut offizieller Paketübersicht, zitiert von einem Wettbewerber: **Basic ab 123 €/Monat, Concept ab 210 €, Professional 263 €, Ultimate 353 €** (ca. 1.476–4.236 €/Jahr; netto/brutto nicht angegeben). [Q, Zweitquelle] https://plan7architekt.com/i/allplan-kosten-cla1/
- Händlerangabe: Abo 12 Monate ab 1.920 €. [Q] https://www.allplan-nicke.com/produkte/
- Optionen gegen Aufpreis: Lizenzserver, BIMPLUS-Pro-Speicher, BIM'form (Schalung). [Q] Editionsblatt

**Folgerung [A]:** Eine kleine Zimmerei bräuchte mindestens „Concept“ (über 2.500 €/Jahr je Platz) und nutzt davon nur einen Bruchteil. Genau hier hat ein eigenes Werkzeug seine Berechtigung.

---

## 2. Grundkonzepte der Modellierung

### 2.1 Projektstruktur
Quelle: https://help.allplan.com/Allplan/2027-0/1031/Allplan/5515.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/87849.htm
- **Projekt** = Ordner („Schublade“). Es besteht aus Teilbildern, Zeichnungen, Plänen und Layern. Bis zu 9999 Teilbilder und 9999 Pläne. Dazu ein namenloses „Privatprojekt“ zum Üben.
- **Teilbild** = die eigentliche Arbeitsdatei, wie eine **Transparentfolie** beim klassischen Bauzeichnen. Bis zu 1024 Teilbilder sind gleichzeitig sichtbar, also mehrere Dateien zugleich offen. Klassisch zeichnet man ohne Layer und trennt Wände, Treppe und Beschriftung auf eigene Teilbilder.
- **Teilbildstatus** (zentrales UX-Konzept): *aktiv* (hier wird gezeichnet), *aktiv im Hintergrund* (sichtbar und änderbar), *passiv* (sichtbar, gesperrt, grau), *nicht angewählt*. Die Leertaste schaltet zyklisch durch. [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/46798.htm
- **Bauwerksstruktur (BWS)**: frei konfigurierbarer Baum (z. B. Liegenschaft > Gebäude > Geschoss > Teilbilder). Jeder Strukturstufe lassen sich **Standardebenen** (OK/UK) zuordnen, die die Teilbilder erben. Ändert man die Geschosshöhe, passen sich die Bauteile an. **Schnitte, Ansichten und Reports werden direkt aus der BWS abgeleitet.** Vordefinierte Strukturen werden mitgeliefert.
- **Zeichnungsstruktur**: Eine Zeichnung fasst bis zu 128 Teilbilder zusammen, ein Teilbild kann in mehreren Zeichnungen stecken. Eine Zeichnung lässt sich mit einem Befehl auf einen Plan legen.
- **Layer**: optionale Gliederung innerhalb der Teilbilder, projektweit gültig. Bauteile bekommen ihren Layer automatisch, Layer lassen sich zu **Rechtesets** und **Plansets** bündeln. 2026 kam eine neue Layerverwaltung dazu.

**Empfehlung [A]:** Für den Browser genügt ein einziges Projektmodell (JSON/IndexedDB) mit (a) einem Strukturbaum Gebäude > Geschoss > Folie, (b) einem Status je Folie (aktiv / sichtbar-gesperrt / aus) und (c) Layern als Attribut. Die Grenze von 128/1024 Dateien ist ein Erbe der Desktop-Architektur und muss nicht nachgebaut werden.

### 2.2 Intelligente Bauteile (Architekturelemente)
- Wände (mehrschichtig, Prioritäten für Verschneidungen seit 2022), Decken/Platten (2026 auch mehrschichtige Bodenplatten), Unterzüge, Stützen, Fundamente, **Öffnungen** (Fenster/Tür als „SmartParts“ oder Öffnungsobjekte; 2027 vereinheitlicht in **einer** Eigenschaftenpalette mit Favoriten), Treppen (2026 neu: Freiform-Treppenmodellierer), Fassaden, Räume, Ausbau (2026: mehrschichtige Wandbekleidungen, Sockelleisten). [Q] Release Notes 2026, Seite „Novedades 2027“ https://www.allplan.com/es/productos/allplan-2027-novedades/
- **Höhenanbindung**: Bauteilhöhen beziehen sich auf Standardebenen oder auf **freie Ebenen und Dachebenen**. Ändert man die Dachebene, passen sich ebenenbezogene Wände automatisch an (z. B. Giebelwand unter dem Dach). [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/6494.htm
- **Dach** (für die Zimmerei am wichtigsten):
  - **Dachebene**: Umriss als Polygon, Traufhöhe, je Traufkante ein Profil (Pult, Sattel, Mansard, Tonne, „durch zwei Punkte“), frei kombinierbar. Ergebnis ist ein **Dachebenenkörper**, der Wände kappt. [Q] 6494.htm
  - **Dachhaut**: Dachschichten bzw. Eindeckung auf der Dachebene. Dazu Gauben.
  - **Sparrenlage**: Ebene wählen (frei, Dachebene oder Dachhaut), Bereich festlegen, Parameter (Querschnitt, Abstand) eingeben, einzelne Sparren fixieren (z. B. über Innenwänden). Die Sparren entstehen danach als 3D-Elemente. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/10185.htm
  - Weitere Holzbauteile: Pfette, Sparrenpfette, Wechsel, Grat-/Kehlsparren, Zange, Kehlbalken, Pfosten, „Allgemeines Stahl-/Holzbauteil“. Neigung und Traufhöhe lassen sich nachträglich ändern. [Q] 10208.htm, https://help.allplan.com/Allplan/2017-0/1031/Allplan/6720.htm
- **Parametrische Objekte**: SmartParts (Skript), **PythonParts** (Python, siehe 5.4), Visual Scripting (Knoten). Ein PythonPart besteht aus Placement (Matrix und Attribute), Definition und mehreren **Views je Maßstab bzw. LOD**, z. B. Detail bei 1:1–1:50 und vereinfacht ab 1:50. [Q] https://pythonparts.allplan.com/latest/manual/features/pythonpart/

### 2.3 2D aus 3D: Ansichten, Schnitte, Assoziativität
Quelle: https://help.allplan.com/Allplan/2026-0/1031/Allplan/92026.htm
- **Grundriss**: Bauteile sind „hybrid“, d. h. 3D-Körper mit eigener 2D-Grundrissdarstellung je Maßstab und Darstellungsart. Der Grundriss ist **die Modellansicht selbst** und keine abgeleitete Zeichnung. Ein Forumsbeitrag wünscht sich ausdrücklich einen Grundriss als assoziative Ansicht, die es also bisher nicht gibt. [Q] https://campus.allplan.com/de/forum/themen/topic/topics/cad-architektur/grundriss-als-assozative-ansicht.html
- **Schnittführung**: Linie mit Richtung, Tiefe und Bezeichnung. Daraus entsteht ein **„Schnitt generieren“**, und mit **„Ansicht generieren“** eine Ansicht. Beide werden assoziativ (sie aktualisieren sich bei Modelländerungen) entweder aus der BWS oder frei erzeugt.
- **Assoziativ beschriften und bemaßen**: Beschriftungen und Maßketten haften an Ansichten/Schnitten. 2027 kamen automatische Hinweislinien hinzu, die beim Ändern der Geometrie verbunden bleiben. [Q] Novedades 2027
- Weitere Werkzeuge: „Elemente entfernen/hinzufügen“ je Ansicht, Achsraster ein-/ausblenden, „Schnitt entlang beliebiger Kurve“ (ohne Tiefe) mit Kotenbemaßung, **„In 2D konvertieren“** für eine nicht-assoziative Kopie.
- 2027: IFC-Xrefs erscheinen direkt in Ansichten und Schnitten. Grafische Overrides gibt es je Planelement. [Q] Novedades 2027

**Empfehlung [A]:** Im Browser lässt sich dieselbe Trennung einhalten. (1) Der Grundriss wird live aus dem Modell erzeugt, als 2D-Darstellung je Bauteiltyp (kein Mesh-Schnitt nötig, wenn die Bauteile parametrisch sind). (2) Ansichten und Schnitte werden als Objekte mit Ebene, Richtung und Tiefe gespeichert und bei Bedarf über Mesh-Plane-Clipping und Kantenextraktion (Three.js `EdgesGeometry` bzw. ein eigener Hidden-Line-Pass) neu berechnet. Bemaßungen referenzieren Bauteil-IDs und Kanten und nicht Koordinaten.

---

## 3. Planlayout und Ausgabe

Quellen: https://help.allplan.com/Allplan/2027-0/1031/Allplan/6175.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/77138.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/6228.htm
- **Plan** = das, was gedruckt wird. Blattgröße und Aufteilung stehen **erst am Ende** fest: Man konstruiert maßstabsfrei bzw. im Bezugsmaßstab und setzt dann Teilbilder oder Zeichnungen als **Planelemente** ab. Mehrere Planelemente lassen sich durch Klick deckungsgleich übereinander legen. **Planfenster** schneiden Ausschnitte heraus.
- Bestandteile: Seite und Druckbereich (abhängig vom Ausgabegerät), **Planrahmen** (vordefiniert oder eigen), **Plankopf** als **Beschriftungsbild**, das Plan- und Projektattribute (Bauherr, Datum, Maßstab, Index) automatisch nachführt, **Legenden**, die Attribute live auswerten, Text und Maße nur auf dem Plan.
- **Reports Planinhalt**: Auswertung der auf dem Plan abgesetzten Dokumente, auch als PDF auf den Plan gesetzt. [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/6232.htm
- Darstellung: Strichstärken, Stifte, Farben, Linienarten je Layer bzw. „Formateigenschaft aus Layer“. Maßstabsabhängige Darstellung über Bezugsmaßstab und Views der PythonParts. [A, aus Kenntnis von Allplan]
- **Ausgabe**: Drucken/Plotten, **PDF mit Layern** (aus Teilbild und Plan), PDF/A, 3D-PDF (U3D), DWG/DXF-Export bis Version 2018 (Import bis 2025), DGN, SVG, HPGL. Planverteilung über **Allplan Exchange** (Web, mit Benachrichtigungen). 2027: georeferenziertes PDF. [Q] https://www.allplan.com/de/system/datenaustauschformate/

**Empfehlung [A]:** Das Blatt als Seite mit Rahmen und Plankopf-Vorlage (SVG-Template mit `{{projekt.bauherr}}`-Platzhaltern) aufbauen. Viewports referenzieren Ansichten mit Maßstab. Die Ausgabe erfolgt als Vektor-PDF über eine SVG-zu-PDF-Kette (z. B. jsPDF mit svg2pdf oder pdf-lib). Für DXF reicht ein schlanker R12/R2000-Writer, DWG ist im Browser nur mit kommerzieller Bibliothek (ODA) oder gar nicht machbar.

---

## 4. Mengen, Listen, Raumbuch, Attribute

- **Attribute**: Jedes Element trägt Attribute (System-, Benutzer- und **Formelattribute**, seit 2021), gebündelt in **konfigurierbaren Attributsets** (2023) und dem Attribut-Management (2019). bSDD-Klassen werden importiert (2027 mit URI-Attribut). Referenz-ID und Referenzname sind als berechnete Attribute verfügbar (2027). [Q] Wikipedia, Novedades 2027
- **Informationspalette** (2025, stark überarbeitet 2026): tabellarische Sicht auf Modellelemente mit **Gruppierung, Summen, Filtern, Sortierung, IDS-Validierung, Katalogen**. 2027 folgt als **„Cloud BIM Manager“ (Informationspalette 2.0)** zentrales Prüfen, Filtern und Bearbeiten von BIM-Daten und Mengen, Desktop und Cloud. [Q] Release Notes 2026, Novedades 2027
- **Reports**: Vorlagen im **RDLC-Format** (Microsoft Report Definition), Report Viewer, Layout Designer, Export nach **Excel (.xlsx), Word, PDF**. Elemente auf unsichtbaren, gesperrten Layern werden nicht ausgewertet. Es gibt eigene „Dachobjekte“-Reports. [Q] 6232.htm; YouTube „Dachobjekte Report“ https://www.youtube.com/watch?v=5orhtvH_NBE
- **Nachvollziehbare Mengenansätze**: Mengen werden mit Rechenweg dargestellt. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/79586.htm
- **Mengen und Kosten (QTO)**: ab Concept. 2027 kommen **Internationale Messregeln und TRADE-Verwaltung** mit Regel-Editor und regionalen Vorlagen dazu, sowie Mark Numbering 2.0, also automatische **Positionsnummerierung** gleicher Bauteile mit Toleranzen, Präfixen und Neunummerierung. [Q] Novedades 2027
- **Raumbuch und Ausbau**: Räume mit Ausbauflächen (Boden, Decke, Wand, Leisten), daraus Raumbuch-Reports (Flächen nach DIN 277, Wohnfläche). 2026 neu: Raumfilter und mehrschichtige Wandbekleidungen. [Q] Release Notes 2026; Details DIN 277/WoFlV [A]
- Exporte zu AVA und Kalkulation: CPIXML (iTWO), Kern Dämmwerk (.cdk) u. a. [Q] Datenaustauschformate

**Empfehlung [A]:** Für die Zimmerei sind **Holzliste/Abbundliste** (Pos.-Nr., Querschnitt b×h, Länge, Stückzahl, m³, lfm, Holzart/Güte) und Dachflächen bzw. Dämmflächen in m² am wichtigsten. Positionsnummerierung „gleiche Geometrie ergibt gleiche Nummer“ nach Allplan-Vorbild ist sehr wertvoll und im Browser gut umsetzbar (Hash aus normierter Geometrie plus Attributen). Export als XLSX (SheetJS) und CSV.

---

## 5. Interoperabilität

### 5.1 Dateiformate [Q] https://www.allplan.com/de/system/datenaustauschformate/
- **IFC Import**: 2x3 und 4 (.ifc, .ifcXML, .ifcZIP). **IFC Export**: 2x3 und **4.3** (.ifc, .ifcXML). Der Exportdialog unterstützt 2x3/4/4.3 mit Attribut-Mapping und Property-Sets. [Q] https://help.allplan.com/Allplan/2023-0/1031/Allplan/87733.htm . IFC4-Import wurde 2026 verbessert (mehrschichtige Decken), und 2027 läuft eine Zertifizierung bei buildingSMART (noch ausstehend). [Q] Novedades 2027
- **IDS** (Information Delivery Specification): seit 2026 voll unterstützt, inkl. automatischer Attributset-Übernahme. [Q] Release Notes 2026
- **BCF**: über BIMPLUS (Issues/Taskboard) und ein BIMcollab-Plugin (seit 2024). [Q, Wikipedia; BCF-Version nicht verifiziert]
- DWG/DXF (Import bis 2025, Export 12–2018, ACIS), DGN 7/8, **Revit .rvt Import (bis 2026)**, SketchUp, Rhino, OBJ, STL, C4D, Collada, 3DS, VRML, KMZ, LandXML, XPlanung, GeoPackage (2026), SAF (Statik), PDF-Import (Vektor), Pixelformate.
- Statik: AutoConverter erzeugt aus dem geometrischen Modell ein analytisches Modell (Frilo, SCIA), dazu ASF-Austausch. [Q] Editionsblatt

### 5.2 BIMPLUS (Cloud)
- Herstellerneutrale BIM-Cloud seit 2014: Modelle (IFC, SAF), Dokumente, Issues, Team- und Lizenzverwaltung, Model Viewer, Bluebeam-Integration. 2026 kamen **IFC-Cloud-Xrefs** hinzu (IFC aus BIMPLUS wird referenziert statt importiert). [Q] Release Notes 2026, Wikipedia
- BIMPLUS hat eine öffentliche REST-API (developer.bimplus.net). [unsicher, nicht abgerufen]

### 5.3 Teamarbeit
- Allplan Share (Cloud-Projektserver), Workgroup (LAN), TeamWork (2027: IFC-Export während laufender Teamarbeit). [Q]

### 5.4 APIs und Erweiterbarkeit
- **Python API / PythonParts**: offizielles SDK, Doku unter https://pythonparts.allplan.com/ . PythonParts sind parametrische Objekte mit **Eigenschaftenpalette, die aus einer Parameterdefinition generiert wird**, Views je Maßstab/LOD, Attributen und Handles (Griffe zum Ziehen). Bei Parameteränderung werden alle Instanzen neu erzeugt. Ein Framework-Layer ist komplett in Python geschrieben. Seit 2026 gibt es das Paketformat **ALLEP** (Assets, Report-Templates, Visual-Scripting-Knoten, Content-Connector-Provider). [Q] https://pythonparts.allplan.com/latest/manual/features/pythonpart/ , Release Notes 2026
- **Visual Scripting** (knotenbasiert, seit 2020). 2027 mit KI: **Feature Builder und Workflow Builder** (Allplan Max) erzeugen eigene Funktionen und Abläufe. [Q] Nemetschek-Pressemitteilung 28.10.2026

**Empfehlung [A]:** Das PythonPart-Muster passt sehr gut ins Web. Ein Bauteiltyp ist dann eine **JS-Funktion** `build(params) -> {mesh3d, plan2d[maßstab], attribute, handles}` plus ein **Parameterschema** (JSON-Schema), aus dem die Eigenschaftenpalette automatisch entsteht. So werden Sparren, Pfette, Kehlbalken, Wandelement usw. zu Plugins. Für IFC ist **web-ifc / That Open Engine** (IFC2x3/4/4.3 lesen und schreiben, WASM) der naheliegende Baustein. BCF 2.1/3.0 ist reines XML/ZIP bzw. REST und leicht umzusetzen.

---

## 6. Bedien- und Interaktionskonzepte zum Lernen

1. **Actionbar mit Rollen > Aufgaben > Aufgabenbereichen** (z. B. Architektur > Rohbau > Dach), ribbon-artig seit 2018, rollenbasiert konfigurierbar. 2027 neu **„Toolscape“**: andockbare Werkzeugsets, Favoriten, **globale Werkzeugsuche**. [Q] https://help.allplan.com/Allplan/2026-1/1033/Allplan/88767.htm , Novedades 2027
   *Lernpunkt:* Werkzeuge nach Arbeitsschritten gruppieren (Grundriss, Dach, Holzbau, Plan, Listen) und eine Befehlssuche anbieten (Strg+K-Palette).
2. **Eigenschaftenpalette als zentrale Eingabe**, 2026 auf ein einheitliches Framework umgestellt. Dieselbe Palette dient zum Erzeugen und zum Ändern, mit **Favoriten** (gespeicherte Parametersätze). 2027 laufen auch Fenster/Türöffnungen darüber statt über Dialoge. [Q] Release Notes 2026, Novedades 2027
   *Lernpunkt:* eine kontextabhängige Seitenleiste, Live-Vorschau, Favoriten bzw. Vorlagen je Bauteiltyp, keine modalen Dialoge.
3. **Punkteingabe in der Dialogzeile** [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/5597.htm :
   - Felder dX/dY (dZ) beziehen sich auf den **gefangenen** Punkt (gelb hinterlegt) oder den **zuletzt abgesetzten** Punkt (weiß). Der Bezugspunkt lässt sich vor dem Klick durch Zeigen auf einen anderen Punkt wechseln.
   - **Rechenausdrücke** in Feldern (`4*2`, `4/3`), Tab wechselt das Feld, Enter setzt ab, **Live-Vorschau** des resultierenden Punkts.
   - Klick auf das Feldsymbol **merkt den Wert** für Folgeeingaben vor. Werte (Abstand, Winkel) lassen sich per Rechtsklick **aus der Zeichnung abgreifen**.
4. **Punktfang und Konstruktionshilfen** [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/5593.htm : Letzter Punkt, Hilfspunkt fixieren, X/Y/Z-fest (Flucht), Schnittpunkt, Mittelpunkt, Bogenmittelpunkt, **Teilungspunkt** (n Teile), Lotfußpunkt, **Bezugspunkt** (Abstand vom Elementende), Bogenschnitt, Global- und Deltapunkt, Winkel/Länge, **Flächensuche** (geschlossene Umrandung automatisch erkennen), **Länge rastern** mit Rastermaß, rechtwinklige Eingabe, Winkelsprung (z. B. 15°).
5. **Spurlinien und Spurverfolgung** (F11): Fluchtlinien von zuvor berührten Punkten, Schnittpunkte von Spuren, Abstandseingabe entlang der Spur. [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/10635.htm
6. **Kontextmenü 2.0** (2026): oben eine Werkzeugleiste, darunter eine Funktionsliste mit angezeigten Shortcuts und „Wiederholen“. [Q] Release Notes 2026
7. **Objektpalette mit Farbcodierung, Informationspalette als Tabelle, Tooltip mit BIM-Attributen** beim Überfahren (2027). [Q] Wikipedia, Novedades 2027
8. **Folienstatus über die Leertaste** (siehe 2.1): sehr schnelles Umschalten der Sichtbarkeit und Bearbeitbarkeit. [Q]
9. **Light/Dark Mode**, flaches Design (2026). [Q]

**Hinweis zur Eigenständigkeit [A]:** Diese Interaktionsmuster sind in CAD üblich (vergleichbar mit AutoCAD Dynamic Input/Object Snap Tracking oder SketchUp Inference) und nicht urheberrechtlich an Allplan gebunden. Name, Icons, Farbwelt und Begriffe wie „Actionbar“ oder „Teilbild“ sollten trotzdem nicht übernommen werden.

---

## 7. Die ~15 wichtigsten Funktionen für eine kleine Zimmerei (gewichtet)

Schwierigkeit im Browser (JS/TS + Three.js): ★ = leicht, ★★★★★ = sehr schwer.

| # | Funktion | Warum wichtig für die Zimmerei | Umsetzung im Browser |
|---|---|---|---|
| 1 | **Präzise Punkteingabe + Fang** (Endpunkt, Mitte, Schnitt, Lot, Teilung, dX/dY-Felder mit Rechenausdrücken, Ortho/Winkelsprung) | Ohne maßgenaue Eingabe ist alles andere wertlos | ★★★: Snapping-Index (räumliches Grid/R-Tree) + Overlay-Eingabefelder; Spurlinien zusätzlich ★ |
| 2 | **Dachebene/Dachkörper** aus Grundrissumriss + Profil je Traufkante (Pult, Sattel, Walm, Krüppelwalm) | Kern jedes Zimmerei-Auftrags | ★★★★: Walm/Grat/Kehl-Verschneidung benötigt Straight-Skeleton-Algorithmus; Sattel/Pult ★★ |
| 3 | **Sparrenlage automatisch verlegen** (Bereich, Achsmaß, Querschnitt, fixierte Sparren, Wechsel an Öffnungen) | Spart die meiste Zeichenzeit | ★★★: Linienschar auf Dachebene clippen, Längen aus Traufe/First berechnen |
| 4 | **Holzbauteile parametrisch**: Pfette, Kehlbalken, Zange, Pfosten, Strebe, Grat/Kehlsparren, Balkenlage | Konstruktionsvollständigkeit | ★★★: Quader mit Schnitten an Ebenen (Halfspace-Clipping); echte Abbundverbindungen ★★★★★ |
| 5 | **Holzliste / Materialliste** (Pos., b×h, Länge, Stück, m³, lfm, Güte) + XLSX/PDF-Export | Direkter Nutzen für Bestellung und Kalkulation | ★★: Aggregation über Attribute, SheetJS/pdf-lib |
| 6 | **Automatische Positionsnummerierung** (gleiche Teile ergeben gleiche Pos.) | Fertigung und Abbund | ★★: kanonischer Geometrie-Hash + Toleranz |
| 7 | **Grundriss/2D-Ansicht live aus dem Modell** mit maßstabsabhängiger Darstellung | Bauantrag und Werkplan | ★★★: eigene 2D-Symbolik je Bauteiltyp statt Mesh-Schnitt |
| 8 | **Schnitte und Ansichten, assoziativ** (Schnittlinie mit Tiefe, Hidden-Line) | Dachschnitt ist Pflichtplan | ★★★★: Plane-Clipping + Kantenextraktion + Sichtbarkeit (Hidden-Line ist der aufwendigste Teil) |
| 9 | **Bemaßung** (Maßkette, Höhenkote, Winkel/Neigung, assoziativ an Kanten) | Werkplan | ★★★: Darstellung ★★, Assoziativität über Element-IDs ★★★ |
| 10 | **Blatt/Plan mit Rahmen + Plankopf-Vorlage mit Projektattributen**, Viewports mit Maßstab | Abgabe an Bauherr und Behörde | ★★: SVG-Template + Platzhalter |
| 11 | **Vektor-PDF-Export** (maßstabsgetreu, Strichstärken, Layer optional) | Standardausgabe | ★★: jsPDF+svg2pdf / pdf-lib; PDF-Layer (OCG) ★★★ |
| 12 | **Projekt-/Gebäudestruktur mit Geschossen und Höhenbezug** + Folien-/Layerstatus | Ordnung; Wände und Dach hängen an Höhen | ★★: Baum + Store; Höhenvererbung ★★ |
| 13 | **Wände (einfach + mehrschichtig) mit Öffnungen**, Höhe an Dachebene gebunden | Bestandsaufnahme, Giebelwände, Holzrahmenbau-Wände | ★★★: CSG für Öffnungen (three-bvh-csg) bzw. Extrusion mit Löchern |
| 14 | **Eigenschaftenpalette aus Parameterschema** + Favoriten je Bauteil | Bedienbarkeit, Firmenstandards | ★★: JSON-Schema → Formular, LocalStorage/DB |
| 15 | **DXF-Import (Bestandsplan, Vermessung) und DXF-Export** | Datenaustausch mit Architekt | ★★★: dxf-parser für Import; Export-Writer ★★; DWG ★★★★★ (nur mit ODA-Lizenz) |
| 16 | **IFC-Export (IFC4/4.3, IfcMember/IfcBeam/IfcRoof) und IFC-Referenz-Import** | Austausch mit Planern, BIM-Ausschreibungen | ★★★: web-ifc kann schreiben; sauberes Mapping und Psets ★★★ |
| 17 | *(optional)* **Abbund-Export BTL/BTLx** für CNC (Hundegger usw.) | Fertigung | ★★★★: BTLx-XML ist offen, aber die Bearbeitungen (Zapfen, Versätze, Kerven) sind fachlich anspruchsvoll |

**Sinnvolle Reihenfolge [A]:** 1 → 12 → 2 → 3/4 → 5/6 → 7 → 9 → 10/11 → 8 → 13 → 14 → 15 → 16 → (17).

**Bewusst weglassen [A]:** Bewehrung, Fertigteile, Brücke/Straße, Gelände, Rendering (Redshift/CineWare), Kanal, Stahlbau-Anschlüsse, Teamwork-Server, KI-Funktionen. Diese Bereiche machen den Großteil von Allplans Umfang und Preis aus und bringen einer Zimmerei kaum etwas.

---

## Quellen
- Allplan 2026 Release Notes: https://www.allplan.com/us_en/system/releasenotes/2026/allplan-2026/
- Allplan 2026 Features: https://www.allplan.com/us_en/products/allplan-2026-features/
- Allplan 2027 Neuerungen (ES): https://www.allplan.com/es/productos/allplan-2027-novedades/
- Editionsvergleich 2027: https://www.allplan.com/fr/comparaison-des-packages/compare-allplan-features-2027/
- Editionsblatt 2026 (PDF, Händler): https://softwareshop.net/wp-content/uploads/2025/10/Allplan_2026_Functions.pdf
- Nemetschek-Pressemitteilung Allplan Max 2027 (28.10.2026): https://www.publicnow.com/view/B8D551400F20930434BE1680D0BCF94C6318B827
- Wikipedia: https://de.wikipedia.org/wiki/Allplan
- Preise (Zweitquelle): https://plan7architekt.com/i/allplan-kosten-cla1/ ; https://www.allplan-nicke.com/produkte/
- Datenaustauschformate: https://www.allplan.com/de/system/datenaustauschformate/ (PDF 2027: https://www.allplan.com/fileadmin/user_upload/countries/germany/pdfs/system/Data_Exchange_Formats_ALLPLAN_2027-de.pdf)
- Hilfe Projekte/BWS/Teilbilder: https://help.allplan.com/Allplan/2027-0/1031/Allplan/5515.htm
- Hilfe Bauwerksstruktur: https://help.allplan.com/Allplan/2026-0/1031/Allplan/87849.htm
- Hilfe Teilbildstatus: https://help.allplan.com/Allplan/2026-1/1031/Allplan/46798.htm
- Hilfe Ansichten und Schnitte: https://help.allplan.com/Allplan/2026-0/1031/Allplan/92026.htm
- Hilfe Dachebene: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6494.htm
- Hilfe Sparren verlegen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/10185.htm
- Hilfe Holzbauteile (Übersicht): https://help.allplan.com/Allplan/2027-0/1031/Allplan/10208.htm
- Hilfe Punkteingabe: https://help.allplan.com/Allplan/2026-1/1031/Allplan/5597.htm
- Hilfe Punktfangmethoden: https://help.allplan.com/Allplan/2026-1/1031/Allplan/5593.htm
- Hilfe Spurlinien: https://help.allplan.com/Allplan/2026-1/1031/Allplan/10635.htm
- Hilfe Actionbar: https://help.allplan.com/Allplan/2026-1/1033/Allplan/88767.htm
- Hilfe Planzusammenstellung: https://help.allplan.com/Allplan/2027-0/1031/Allplan/6175.htm
- Hilfe Reports: https://help.allplan.com/Allplan/2026-1/1031/Allplan/6232.htm
- Hilfe Legende/Plankopf: https://help.allplan.com/Allplan/2026-0/1031/Allplan/77138.htm
- Hilfe IFC-Export-Einstellungen: https://help.allplan.com/Allplan/2023-0/1031/Allplan/87733.htm
- Python API: https://pythonparts.allplan.com/ ; https://pythonparts.allplan.com/latest/manual/features/pythonpart/
