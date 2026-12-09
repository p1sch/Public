# VisKon: Funktionsumfang (Holzbau-CAD/CAM)

Stand: 09.12.2026. Quellen: Herstellerseiten, Produktflyer, Preisliste, Handbuch und Händlerseite (Links bei jedem Abschnitt und am Ende).
Zweck: Ein Steckbrief, was VisKon kann und wie eine Zimmerei damit arbeitet. Daraus leiten wir Anforderungen für Holzwerk ab.
Hinweis: Wir übernehmen nur den fachlichen Funktionsumfang. Namen, Icons, Texte und Oberflächen von VisKon werden nicht kopiert.

**Kennzeichnung im Text**
- **[B]** = belegt durch eine verlinkte Quelle (Hersteller, Handbuch, Preisliste, Händler)
- **[V]** = Vermutung oder eigene Schlussfolgerung, nicht direkt belegt
- **[alt]** = belegt, aber die Quelle ist älter (z. B. Handbuch V16 von 2022, Flyer V18), der Stand kann abweichen

---

## 0. Wichtige Korrektur vorab: VisKon ist nicht von Sander & Doll

Laut Auftrag ist VisKon ein Produkt von Sander & Doll. Die Recherche zeigt etwas anderes:

- **VisKon wird von der WETO AG entwickelt und vertrieben** (Sitz Muth 2, 94104 Tittling bei Passau). **[B]** [Q1], [Q8], [Q9]
- **Sander & Doll** (Casa Zimmerer) ist **kaufmännische Handwerkersoftware**: Angebot, Kalkulation, Holzliste, Projekt- und Zeitplanung, Handwerker-App, E-Rechnung, GAEB, Datev. Ein eigenes 3D-Holzbau-CAD bietet Sander & Doll nicht an. Es gibt eine „universelle CAD-Schnittstelle“, über die Holzlisten aus CAD-Programmen in die Kalkulation übernommen werden. Genannt wird ausdrücklich **Dietrich's**, nicht VisKon. **[B]** [Q10], [Q11]
- Eine Suche nach „VisKon“ zusammen mit „Sander & Doll“ ergab **keinen einzigen Treffer**. **[B]**
- WETO hat ein **eigenes** Kalkulations- und Auftragsprogramm, **VisKalk**, an das VisKon Mengen direkt übergibt. **[B]** [Q3], [Q7]

**Vermutung [V]:** Die Verwechslung kommt vermutlich daher, dass Zimmereien oft beides nutzen: ein Abbund-CAD (z. B. VisKon oder Dietrich's) und eine kaufmännische Software (z. B. Sander & Doll). Falls der Betrieb **Sander & Doll** nutzt, ist für Holzwerk vor allem wichtig, eine **Holzliste in einem Format zu exportieren, das Casa Zimmerer einlesen kann**. Siehe Abschnitt 9.

**Bezug zu Bericht 02:** Dort steht, dass „Allplan Timber“ auf einer Kooperation mit WETO beruht. Das passt: WETO meldet 2009 eine „integrierte Holzbaulösung von Nemetschek und Weto“, ist Allplan-Goldpartner und seit 2024 „Allplan-Lösungspartner im Bereich Holzbau“. **[B]** [Q8], [Q9] Dass hinter dem Allplan-Holzbau-Add-in technisch der VisKon-Kern steckt, ist naheliegend, aber nicht ausdrücklich belegt. **[V]**

---

## 1. Steckbrief

| Punkt | Inhalt | Beleg |
|---|---|---|
| Hersteller | WETO AG, Tittling (Niederbayern). Laut Firmendatenbank 1–10 Mitarbeiter. Vertriebspartner in AT, CZ, IT, PL, RO, HR, FR und weiteren Ländern | [B] [Q8], [Q9] |
| Herkunft | 1992 Abbundrechner „Schiftrapid“ auf einem Taschenrechner, danach W-Abbund für Windows (1994). VisKon gibt es seit 2004 | [B] [Q8] |
| Aktuelle Version | **VisKon V20** (Messeauftritt Dach + Holz 2026). V19 kam 2025, V18 2024 | [B] [Q1], [Q2], [Q8] |
| Plattform | Windows 10/11 64-Bit, .NET und DirectX, eigener 3D-Kern. Seit V11 (2017) auch als 64-Bit-Version | [B] [Q3], [Q5] |
| Hardware (Flyer V18) | i5, 8 GB RAM, Grafikkarte mit 2 GB, ca. 4 GB Platte | [B][alt] [Q3] |
| Aufbau | Drei „Sektoren“: **A = Dach/Abbund**, **B = Wand (Holzrahmen-, Massiv- und Blockbau)**, **C = Maschinenansteuerung**. Dazu Zusatzmodule | [B] [Q1], [Q7] |
| Zielgruppe | Zimmerei, Holzbaubetrieb, Ingenieurbüro, Dachdecker, Fertigbau, Blockbau, Abbundzentrum | [B] [Q5], [Q7] |
| Einstiegsprodukte | Darunter liegt die Reihe **LigniKon** (Small / Large / XL). VisKon Sektor A enthält alle Funktionen von LigniKon | [B] [Q1], [Q6] |
| Lizenzschutz | Softlock (Lizenzmanager, kein Dongle), Lizenz kann zwischen Rechnern verschoben werden | [B][alt] [Q4] |

**In einem Satz:** VisKon ist ein mittelgroßes Abbund- und Holzbau-CAD aus Bayern. Es geht vom Dachassistenten über Holzrahmenwände und Blockbau bis zur Abbundmaschine. Es ist deutlich günstiger als die Marktführer, und auch die Firma ist deutlich kleiner.

---

## 2. Module, Pakete und Preise

### 2.1 Produktreihe von WETO (Preisliste, Stand Dezember 2026, alle Preise netto) [B] [Q7]

| Produkt | Kauf Erstlizenz | Folgelizenz | Laufend | Einsatz |
|---|---|---|---|---|
| Liberta / Holzhausplaner Free | kostenlos | – | – | Einstieg/Planer |
| LigniKon Small | 399 € | 239,40 € | 120 €/Jahr | einfache Dachstühle |
| LigniKon Large | 2.100 € | 1.260 € | 540 €/Jahr | Dachstühle, Carports, Pergolen, Fachwerkwände |
| LigniKon XL | 4.100 € | 2.460 € | 660 €/Jahr | dazu Hallenbau und Wände mit Elementierung |
| **VisKon Sektor A (Dach/Abbund)** | **6.100 €** | 3.660 € | Pflege 90 €/Monat (mit Support 135 €) | komplexe Dachstühle, Sonderbauten, Sanierung, Hallen, freie Konstruktionen, Ingenieurholzbau-Verbindungen |
| **VisKon Sektor B (Wand)** | **6.100 €** | 3.660 € | wie A | Holzrahmen-, Ständer-, Fachwerk- und Blockbau mit mehrschichtigen Wänden |
| Blockbauspezial (Zusatz zu B) | 1.900 € | 1.140 € | 380 €/Jahr | Verkämmungen, Tiroler Schloss, Gleiteisen usw. |
| **VisKon Sektor C (Maschine)** | **4.000 €** je Maschinenhersteller | 2.400 € | Pflege 70 €/Monat | Ausgabe an die Abbundmaschine, setzt A oder B voraus |
| Sektor C Hundegger Cambium (BVX) | auf Anfrage | – | – | neue Hundegger-Plattform |
| Erweiterung Massivholzplatte (Cambium) | 2.000 € | – | 300 €/Jahr | Brettsperrholz an Portalanlagen |
| Erweiterung Weinmann WUP | 2.000 € | – | 300 €/Jahr | Multifunktionsbrücke |
| Konverter K1/K2 → P8/P10, Schmidler, Integra | 2.000 € | 1.200 € | – | ältere Maschinen |
| Aufmaß-Modul (Leica, Hilti, Flexijet, Geomax) | 500 € | 300 € | 100 €/Jahr | Tachymeter-Import |
| VisKon Treppe Fertigung | 1.980 € | – | – | Holztreppen |
| VisKalk Basic / Professional | 1.200 € / 2.200 € | 720 € / 1.320 € | 300 €/Jahr bzw. 35 €/Monat | Auftrag, Kalkulation, Rechnung |
| WoodCon (Architekten/Planer) | 800 € je Modul A/B | – | 160 €/Jahr | Planung ohne Fertigung |

### 2.2 Mietmodell [B] [Q1], [Q12]
- Auf der Produktseite wird VisKon zur **Miete** angeboten: Sektor A und Sektor B je **90 €/Monat**, Sektor C **70 €/Monat**. Ab 2027 steigt der Preis auf 100 € bzw. 80 €.
- Im Webshop (weto.store) gibt es ein **Dach-und-Wand-Paket für 2 Monate** als Einstieg.
- Es gibt eine **kostenlose Schülerversion** für Meisterschüler (über den Händler JK-Dachsoftware). [B] [Q5]

**Einordnung [V]:** Die Vollausstattung A + B + C kostet zum Kauf etwa 16.200 € netto, zur Miete etwa 250 €/Monat. Das liegt deutlich unter den großen Anbietern (vgl. Bericht 02). Für eine kleine Zimmerei, die nur Dachstühle macht, reicht wahrscheinlich LigniKon Large oder XL.

### 2.3 Schulung und Support
- Schulungsraum am Firmensitz (seit 2005), **Online-Schulungen seit 2020**, Fernwartung, Hotline nur für Kunden mit Servicevertrag. [B] [Q4], [Q8]
- Konkrete Schulungspreise oder Kurspläne fanden sich öffentlich nicht. [B: nicht gefunden]
- Es gibt viele Demo- und Neuerungsvideos auf dem YouTube-Kanal von WETO und in einer Playlist des Händlers. [B] [Q1], [Q5]

---

## 3. Dach (Sektor A)

### 3.1 Eingabewege [B] [Q2], [Q3], [Q4]
1. **Dachassistent bzw. Gebäudeassistent** in sechs Schritten (laut Handbuch):
   - **Geschosse:** Niveau, Wandtyp (massiv oder Holzrahmenbau), Wand- und Deckendicke, Deckenrücksprung, Fußbodenaufbau. Optional werden Wände, Decken und Wandteilung gleich mit erzeugt.
   - **Grundrissform:** Vorlagen oder freie Eingabe als Wandzug mit Länge und Winkel. Der Zug lässt sich „über Ecke“ oder rechtwinklig schließen, es gibt einen Ortho-Modus.
   - **Dachform:** Alle Kanten sind zuerst **Walm**. Jede Fläche lässt sich umschalten auf **Hauptdach, Walm, Anbau oder Ortgang**. Teildächer können gelöscht und verschnitten werden.
   - **Innenwände und Öffnungen:** Fenster und Türen mit Breite, Höhe und Brüstung. Öffnungen lassen sich auf andere Geschosse übertragen.
   - **Profileingabe je Dachseite** auf Registerkarten: Profil/Neigung, Sparren links/rechts, Fußpfette, Mittelpfette, **Zangen**, Firstpfette. Dazu Lattung und Dachaufbau, Traufbohle, Sichtdachstuhl und eine Live-Vorschau des Profils.
   - **Automatische Holzkonstruktion:** Das Dach „hängt an der Maus“ und wird auf die Bodenplatte gesetzt.
2. **Freie Dacheingabe:** Hauptdach über „2 Kanten“ oder „5 Punkte“, Walm/Pult über „1 Kante“ oder „2 Punkte“, Anbau über 2 Kanten oder mit Ortgang/Walm.
3. **Dach über Polygonerkennung:** Aus Wandkonturen oder Platten wird automatisch eine **Dachausmittlung** erzeugt. Grundrisse lassen sich auch aus **PDF, DXF, DWG, IFC oder BTL** einlesen (automatische Dachkonturerkennung). Seit V18 lassen sich auch 3D-Flächen in echte Dachausmittlungen wandeln.

### 3.2 Dachformen und Geometrie [B]
- Satteldach, Walm, Pult, Anbau mit Anschlussfirst, **Krüppelwalm** (das Handbuch hat ein eigenes Eingabebeispiel „Krüppelwalmdach mit Anbau“), Flachdach mit 0°, Mansarde und Knicke („Knicke“ im Profil, Bild „Dachstuhl mit Dachknick“), **windschiefe Dächer bei schiefwinkligen Grundrissen**, Mandala-Dächer, Tonnen und Bögen (Rundbogen, gebogene Binder). [Q1], [Q3], [Q4]
- **Ortgang** entsteht, wenn man die Neigung einer Walmfläche auf 90° setzt. Das ist ein interessanter Kniff im Datenmodell: Ein Ortgang ist ein Sonderfall der Walmfläche. [B] [Q4]
- Traufabsätze, Traufpunkte, Gesimskasten-Assistent, Dachöffnungen als Polygon (Dachterrasse), Polygonbearbeitung von Dachkanten und Punkten, „Dächer vereinigen“ bzw. „Dachflächen verschmelzen“. [B] [Q3], [Q4], [Q13]
- **Firsthöhe anpassen** über wählbare Drehpunkte: Traufe fest, Fußpfette, Höhe über Wand, Kniestock, Mittelpfette. „Profilbreite fix“ trennt ein Hauptdach in zwei unabhängige Flächen. [B] [Q4]
- **Anschlussfirst über Firstlatte:** Die Walmfläche wird an die Lattung der Gegenfläche angepasst. [B] [Q4]

### 3.3 Hölzer [B] [Q3], [Q4], [Q13]
- **Sparrenlage** mit festem oder variablem Achsmaß. Die „Sparrenautomatik“ hat folgende Einstellungen: maximaler Abstand (z. B. 75 cm), an der Giebelwand fixiert, Wandabstand, Pfettenrücksprung, Endsparren ein/aus. Dazu Einzelsparren, Sparren in andere Fläche oder über Dachkante kopieren, schräge Flugsparren, Sparren- und Pfettenaufdoppler, Aufschieblinge, Sparrenkonsolen.
- **Pfetten:** Fuß-, Mittel- und Firstpfette im Profil, mit Aufholz rechtwinklig/senkrecht, Kerve, Abgratung und Kopfprofil.
- **Zangen/Kehlbalken:** Zangenlagen aus dem Profil, auch „Zangen mit Gegenfläche“. Im Menü heißt der Punkt ausdrücklich „Zangen/Kehlbalken“. [B] [Q4]
- **Grat- und Kehlsparren sowie Kehlbohle:** Klick auf die Grat- bzw. Kehllinie. Die konstruktive Mindesthöhe wird berechnet. Optionen: „Grundverschiebung“, „unten abgraten“, „tiefer legen“ (dann ohne Abgratung), Kehlbohle mit Auflagerhöhe. [B] [Q4]
- **Bundholz** (freie Hölzer für die Unterkonstruktion: Stiele, Kopfbänder, Streben) mit vielen Ausrichtungsarten. Eine Bundholzautomatik ist vorhanden. [B] [Q4], [Q6]
- **Balkenlagen** horizontal oder in beliebiger Ebene, Stahlträger nach DIN 1025/1026, Holz-Doppel-T-Träger, freie Grundkörper. [B] [Q3]
- **Sichtdachstuhl** als zweite Sparrenlage, Sichtschalung mit Optimierung nach Rohbrettlänge, Hexenschnitt am Sichtsparren (V20). [B] [Q3], [Q2]

### 3.4 Gauben, Dachfenster, Kamine [B] [Q3], [Q4]
- Gaubenassistent für Satteldach-, Walmdach-, Schlepp-, Trapez-, Rund-, Fledermaus- und Spitzgauben. Einstellungen für Ortgang, Sturz/Brüstung, Anbauseiten und Pfosten/Auflager.
- **Beim Absetzen der Gaube werden Sparren und Zangen automatisch ausgewechselt**, Pfosten und Bundhölzer werden gleich mitberechnet.
- Dachfenster und Schornsteine mit automatischer Auswechslung. Der Wechselabstand wird berechnet. Die Dachlatten lassen sich mit F7 nachberechnen.

### 3.5 Dachhaut und Mengen [B] [Q3], [Q4]
- Mehrschichtiger Dachaufbau (Schalung, Dämmung, Konterlattung, Lattung, Eindeckung) aus einem Katalog. Erzeugt wird er mit F9.
- **Lattenteilung** mit erstem und letztem Lattenabstand, Firstlattenabstand, Anzahl Ziegelreihen. Dazu ein Ziegelkatalog mit über 800 Typen und eine **Ziegelstückzahl**.
- Dachflächenberechnung über ein „Dachgrundpolygon“ für die Massenermittlung.
- **Dachelementierung** (neu seit V18/V19): Dachflächen werden in vorgefertigte Elemente geteilt und paketiert (Produktion in der Halle, Richten der Elemente).

### 3.6 Statik [B] [Q3], [Q14]
- „Statische Vorbemessung“ für Sparren, Pfetten und Unterzüge. Möglich sind Kragarm, Mehrfeldträger mit Gelenken und Einfeldträger mit Punktlast.
- Optional gibt es eine Anbindung an **FriLo-Statik** (gegen Aufpreis) und ein Zusatzmodul Windsog (seit 2016).

---

## 4. Holzbearbeitungen und Verbindungen [B] [Q1], [Q3], [Q4], [Q13]

Im Handbuch heißen die Bearbeitungen **„Maschineneinheiten“**. Jede Bearbeitung ist also gleich eine Anweisung für die CNC-Maschine. Das ist der Kern für die spätere Abbundausgabe.

| Gruppe | Bearbeitungen |
|---|---|
| Schnitte | Anschmiegen/Anschneiden an Ebenen, Abschneiden, Trennen/Verbinden, Abgraten/Auskehlen |
| Kerven | Kerve, Kerven mehrfach, freie Kerve, Zangenmarkierung als Kerve (V20) |
| Blätter | Eck- und Längsverblattung, Kreuzblatt, Ausblatten, Blatt stirnseitig, Hakenblatt, Gerberstoß, Abschneiden mit Blattung, Schwalbenschwanzblatt |
| Zapfen | Zapfen/Zapfenloch, **Schwalbenschwanzzapfen** (gibt es nur in VisKon, nicht in LigniKon), mehrere Bohrungen je Zapfen (V20) |
| Versätze | Stirn- und Fersenversatz, doppelter Versatz |
| Profile | Sparren- und Pfettenkopfprofilierung, freie Balkenkopfprofile, Umfälzen |
| Sonstige | Bohrungen, Nuten, Falzen, Fasen, Schlitzen, Hobeln, Stellbrett mit Nut, Ausschnitt Traufschalung, freie Markierung, Startmarkierung, Blockhausverbindung |
| Stahl | Metallverbinder-Bibliothek mit Maschineneinheiten, eigene Stahlverbinder als Element speichern, Balkenschuh-Markierung, Import von Verbindern aus 3D-Formaten, X-Fix-Verbinder für Massivplatten (V20) |

- **Verbindungen werden nachgeführt:** Schwalbenschwanz- und Zapfenverbindungen werden beim Verschieben oder Kopieren automatisch neu berechnet. [B] [Q13]
- **Kollisionskontrolle:** Kollidierende Bauteile werden angezeigt und mit einem Symbol markiert. [B] [Q1], [Q3]
- **Rot = manuell geändert:** Wurde ein Dachbauteil von Hand bearbeitet, zeigt VisKon das nach der Profiländerung rot an. Man kann es dann zurücksetzen („manuell sofort aufheben“) oder behalten. [B] [Q4] Das ist ein nützliches Muster für parametrische Bauteile mit manuellen Ausnahmen.

---

## 5. Wand, Elementbau, Decken, Blockbau (Sektor B) [B] [Q1], [Q3], [Q4], [Q13]

- **Schichtdefinitionen mit bis zu 10 Schichten:** Ständer (auch Metallprofil), Platten, Lattung, Schalung, Dämmung, Blockbohle, Massivschicht (Brettsperrholz). Die Definitionen lassen sich speichern und aus vorhandenen Wänden übernehmen.
- **Eck-, Längs- und T-Anschlusssysteme** sind frei definierbar, mit Echtzeitvorschau. Die Wände werden automatisch nach den Eckdefinitionen verschnitten, Schichten können beliebig verschnitten werden.
- **Elementierung (Teilung):** automatisch oder einzeln, plus Bereichsteilung. Wände lassen sich vertikal und horizontal trennen. Paketierung: Aus jeder Wand wird ein Layer.
- **Öffnungen:** Fenster- und Türdesigner mit den Grundformen Rechteck, Raute, Dreieck, Kreis und Bogen, auch kombiniert. **Auswechslungen** (Sturz, Brüstung, Füllhölzer) werden automatisch erzeugt, auch schräge Stürze bei nicht rechtwinkligen Fenstern. Dazu Rollladenkasten und Fensterladen (V20).
- **Ständer:** Kollisionserkennung und -korrektur bei übereinanderliegenden Ständern. Stiele werden mit Schwelle und Rähm verbunden (Markierung, Ausblattung, Zapfen, SW-Zapfen).
- **Installation:** Steckdosen setzen, Bohrungen und Schlitze für Leitungen, **Einblaslöcher** für Einblasdämmung je Gefach (V20).
- **Wand ans Dach anpassen**, runde Wände, gemauerte Wände (Bestand).
- **Decken:** polygonale Decken mit bis zu 10 Schichten, Balkendecke mit Öffnungen, automatische 2D-Deckenansicht. Dazu Estrich- und Raumflächen mit Mengen.
- **Plattenaufteilung:** fortlaufende Plattenteilung auf Dach-, Wand- und 3D-Flächen, „Fläche anhand Sparren aufteilen“, Scharenteilung, Nesting bei Massivplatten, Automatik für (Glas-)Plattenelemente.
- **Schalungsassistent** für Stülpschalung und Boden-Deckel-Schalung.
- **Blockbau** (Zusatzmodul Blockbauspezial): Verkämmungen bei unterschiedlichen Bohlenstärken, Tiroler Schloss (mit und ohne Frosch), Schwalbenschwanz, Fugen, Gleitleisten, Sägenut, Rundbohlen und profilierte Bohlen. Neu in V20: stehende Blockwand.
- **Ladeplan / Verladeplan** für den Transport der Elemente, mit HTML-Export (V20).
- **Geländemodell** mit verwundenen Flächen.

---

## 6. Ausgaben

### 6.1 Pläne und Zeichnungen [B] [Q1], [Q3], [Q4], [Q13]
- **2D und 3D hängen zusammen:** Änderungen im 3D-Modell werden in die 2D-Ansichten übernommen.
- Ansichten auf Knopfdruck: Draufsicht, Ansichten V/H/L/R, freie Schnitte, Perspektiven, **Dachprofilzeichnung**, **Gaubenplan** (automatisch vermaßt), **Wandansichten** (automatisch und schichtweise vermaßt, mit Farben je Schicht), Deckenansichten, **Einzelholzzeichnungen** (automatische Bauteilzeichnung mit Beschriftung und Maßen), 3D-Flächenzeichnungen.
- **Planzusammenstellung** in 2D und 3D: mehrere Zeichnungen auf einem Blatt.
- Bemaßung einzeln, mehrfach (Kette) und automatisch, 3D-Maßlinien, Höhenkoten in 3D, Text mit Bezugslinie (z. B. Auflagerhöhe oder Unterkante Pfette), Infostempel für Dach, Wand, Raum und Platte, 2D-Bibliothek für Eingabe- und Werkplanung.
- **Anreißhilfe:** Das Handbuch zeigt, wie man **Grat- und Kehlsparren von Hand anreißt** (Ursenkel, Verstichmaß, Kervenwinkel, Abschnittswinkel). Die Grundlage ist die Einzelholzzeichnung mit Maschinenwerten. Wichtig für Betriebe **ohne** Abbundmaschine. [B][alt] [Q4]

### 6.2 Listen [B] [Q3], [Q4], [Q13]
- **Zimmererliste** (Holzliste) mit den Spalten Pos.-Nr., Bauteilname, Stück, Breite, Höhe, Länge, lfm, Fläche, Volumen, Material, CNC-Nr. und Bemerkung. Dazu **Zuschlag** und **Toleranz** für die Länge, Zwischensummen, Filter nach Geschoss, Bauabschnitt, Layer, Material und Bauteilgruppe.
- Weitere Listen: Schifterliste, Dachteileliste, HRB-Massenliste mit Öffnungen, 3D-Flächenliste, Ziegelliste, Klein- und Formteile, Stahlteile, Wandflächen einzeln (mit wahrer Fläche und Gewicht), Deckenliste, Zuschnittliste Wände, Flächenliste.
- **Sägewerksliste** mit oder ohne **Querschnitts- und Längenoptimierung** (bis zu 6 Optimierungsprofile). Dazu gibt es eine Schnittstelle zur Optimierungssoftware „LP Optimex“.
- **Export als Excel oder PDF.** Eine Liste kann man „vom Projekt trennen“, um sie von Hand zu ändern.

### 6.3 Kalkulation [B] [Q4], [Q7]
- Übergabe an **VisKalk** (eigenes Programm von WETO). Übergeben werden Adresse, Geschosse, Bauabschnitte und Layer, je Material Volumen und Länge (Zimmerer und Sägewerk), Dachflächen netto und brutto, Wandschichtflächen. Dazu kommen eine Mindestöffnungsgröße für den Abzug und eine Zugabe für Stabbauteile.
- Für VisKalk gibt es ein Paket „Leistungen Dach“ mit 2.084 Leistungstexten mit Zeitwerten.
- **Ein direkter Export zu Sander & Doll ist nicht belegt.** [B: nicht gefunden] Vermutlich ginge es über Excel/CSV oder die „universelle CAD-Schnittstelle“ von Sander & Doll. [V]

### 6.4 Abbundmaschinen (Sektor C) [B] [Q1], [Q3], [Q4], [Q7]
- **Unterstützte Hersteller laut Produktseite:** Hundegger, Weinmann, Homag, Krüsi, Schmidler, Soukup, Technowood, SCM, Weinig, Essetre, Biesse, Auertech, Baljer & Zembrod. Auch Mafell wird als Logo gezeigt.
- **Formate:** Hundegger K1/K2/K2-5/K3/Speedcut (**BVN**), Hundegger Cambium (**BVX**), **BTL** (im Dialog des Handbuchs auch „BTL 4“), Krüsimatic und Schmidler (**IST**/BTL), Weinmann (**WUP**), Auer BTL. Für P8/P10, Schmidler und Integra gibt es einen Konverter.
- **BTLx:** In keiner WETO-Quelle wird „BTLx“ ausdrücklich genannt, nur „BTL“. [B: nicht gefunden] Ob BTLx (XML) unterstützt wird, ist offen. [V]
- **Plattenbearbeitung und Multifunktionsbrücken:** Brettsperrholz und Platten gehen als BTL/BVX an Portalanlagen. Wand- und Dachelemente gehen vollautomatisch an die Weinmann-Brücke (WUP: fräsen, sägen, bohren, klammern, markieren, nageln).
- **Ablauf der Übergabe:** Menü Ausgaben → Maschinen-Übergabe. Dann wählen: Projekt, Geschoss oder Bauabschnitt. Alte Positionsnummern lassen sich einfrieren. Bauabschnitte lassen sich zu Paketen zusammenfassen. Weitere Einstellungen: Maschinentyp und Pfad zur Maschinensoftware, Markierungen als Kerven ja/nein, Bauteilauswahl (Blockbohle, Stiele, Platten, Schalung, Lattung …), Kervenbohrung, ausrissfrei oder mit Freistich, Beschriftung (Positions- und Paketnummer, flach oder hochkant).
- **CNC-Positionsnummern** gelten im ganzen Projekt: dieselbe Nummer in Liste, Zeichnung und 3D-Beschriftung, mit automatischer Entzerrung.
- **CenterMail:** Ein Projekt kann direkt aus dem Programm **an ein Abbundzentrum geschickt** werden (Lohnabbund). Die Funktion gibt es seit 2004. [B] [Q4], [Q8]
- **BTL-Import:** Fremde Abbunddateien können eingelesen werden. [B] [Q3], [Q13]

### 6.5 Austauschformate [B] [Q3], [Q2], [Q13]
- **IFC4** Import und Export (Wände, Fenster, Türen, Sparren/Balken, Dach- und 3D-Flächen). Seit V20 werden auch Löcher übergeben.
- **DXF/DWG** 2D und 3D, Import und Export, PDF-Import als Unterlage, **3D-PDF**, Collada, glTF, WebGL/HTML, OBJ/3DS/STL/IGES/STEP.
- Veröffentlichung der 3D-Modelle über **Sketchfab** zur Kundenpräsentation im Browser. [B] [Q5]
- Allplan Import/Export (gegen Aufpreis), Arcon und Vi2000, Cascados, SDS 3D-DachCAD.
- **Aufmaß:** Import von Tachymetern und Scannern (Leica, Hilti POS, Flexijet, Geomax), über TosCAD auch weitere Geräte.

---

## 7. Bedienung

### 7.1 Oberfläche (Handbuch V16) [B][alt] [Q4]
- **Links eine „Was-Leiste“** mit Bereichen (Wände, Platte/Fläche, Fenster/Türen, Dach, Kamin/Dachfenster, Gauben, Polygon, Sparren, Zangen, Grat/Kehle, Bundholz, Rundbogen, Balkenlage, Hilfslinien, Maschineneinheiten, Löschen, Bearbeiten, Vermaßung, Messen, Stahlteile). Ein Klick öffnet eine zweite Leiste mit den Unterfunktionen.
- **Rechts** sind Ansichten und Zeichnungsausgabe, **oben** das klassische Menü (Datei, Einstellungen, Fenster, Bearbeiten, Einfügen, Stockwerke, Bauabschnitt, Layer, Dach, Ausgaben, HRB, Hilfe).
- **Unten Statuszeile in zwei Teilen:** links die aktive Funktion, rechts der **erwartete nächste Schritt** (z. B. „Klick: Bestätigen, Rechts-Klick: Zurück“). Diesen Hinweis gibt es auf Wunsch auch als Popup.
- **Erst auswählen, dann Rechtsklick** öffnet ein Kontextmenü mit passenden Befehlen. ESC bricht ab.
- Viele Tastenkürzel: F7 Lattung, F9 Dachaufbau. Seit V20 lassen sich Selektionsbefehle auf Kürzel legen.
- **Projektstruktur:** Stockwerke, Bauabschnitte, Layer. Alle Ausgaben (Listen, Maschine, VisKalk) lassen sich danach filtern.
- Seit V20 können Projektdateien **gesperrt** werden, wenn ein zweiter Nutzer das Projekt öffnet. Einen echten Teamserver gibt es nicht.

### 7.2 2D gegen 3D [B] [Q1], [Q3], [Q4]
- Man kann **in 2D und 3D gleichzeitig** arbeiten. Die Eingabe erfolgt in Grundriss bzw. Draufsicht oder direkt im 3D-Modell.
- Das Modell ist immer 3D. 2D-Pläne werden davon abgeleitet und aktualisiert. Zusätzlich gibt es reine 2D-Zeichenfunktionen (Strecke, Kreis, Polygon, Kurve) für Detail- und Eingabepläne.
- Hölzer können an Ebenen oder **frei im Raum** erzeugt werden. [B] [Q5]

### 7.3 Typischer Arbeitsablauf einer Zimmerei (zusammengesetzt aus Handbuch und Flyer) [B] für die Schritte, [V] für die Reihenfolge im Alltag

1. **Aufmaß:** Bestand mit Tachymeter, Flexijet o. Ä. aufnehmen und importieren (Zusatzmodul). Alternativ einen Architektenplan als DXF, DWG, PDF oder IFC einlesen.
2. **Gebäude anlegen:** Dachassistent bzw. Gebäudeassistent starten, Geschosse, Grundriss, Außen- und Innenwände, Öffnungen.
3. **Dach festlegen:** Dachform per Ausmittlung, Flächentypen (Haupt, Walm, Anbau, Ortgang), Profil je Seite (Neigung, Überstand, Traufhöhe, Pfetten, Sparrenquerschnitt, Zangen, Dachaufbau).
4. **Dach absetzen** und nacharbeiten: Firsthöhen und Traufen anpassen, Grat- und Kehlsparren erzeugen, Sparrenlage einteilen, Gauben und Dachfenster setzen (automatische Wechsel), Bundhölzer für die Unterkonstruktion.
5. **Verbindungen und Bearbeitungen** ergänzen: Kerven, Blätter, Zapfen, Versätze, Stahlteile. Dann die Kollisionskontrolle laufen lassen.
6. **Wände und Decken** (wenn Holzrahmenbau): Schichtdefinition zuweisen, an das Dach anpassen, verschneiden, Elemente teilen, paketieren, Ladeplan.
7. **Ausgaben:** Profilzeichnung, Gaubenplan, Wandansichten und Einzelholzzeichnungen in der Planzusammenstellung. Zimmererliste und Sägewerksliste (optimiert) als PDF/Excel.
8. **Kalkulation:** Übergabe der Mengen an VisKalk, dort Angebot, Auftrag und Rechnung.
9. **Fertigung:** Maschinenübergabe an die eigene Abbundanlage oder per CenterMail an ein Abbundzentrum. Ohne Maschine: Abbund von Hand mithilfe der Einzelholzzeichnungen und der Anreißhilfe.
10. **Kundenpräsentation:** 3D-PDF, HTML oder Sketchfab-Link.

Das Handbuch hat drei Übungsbeispiele, die genau diesen Ablauf zeigen: **Krüppelwalmdach mit Anbau, Gaube und Dachfenster**, **Carport** und **Holzrahmenbau**. [B][alt] [Q4]

---

## 8. Stärken und Schwächen (Einschätzung)

| Stärken | Schwächen / offene Punkte |
|---|---|
| Sehr breiter Funktionsumfang zu niedrigem Preis, Miete ab 90 €/Monat [B] | Kleiner Hersteller (1–10 Mitarbeiter laut Datenbank). Das ist ein Risiko für Support und Weiterentwicklung [B]/[V] |
| Starke Assistenten (Gebäude, Dach, Gauben, Anbau, Gesims, Schalung, Nagelbinder in V20) [B] | Klassische Oberfläche mit zwei Werkzeugleisten, Menü und vielen Dialogen mit Registerkarten. Die Lernkurve ist wahrscheinlich mittel bis hoch [V] |
| Fast alle Abbundmaschinen werden angesteuert, plus CenterMail an Abbundzentren [B] | BTLx (XML) nicht ausdrücklich genannt, nur BTL [B: nicht gefunden] |
| Ingenieurholzbau-Verbindungen, Schwalbenschwanz, gebogene Binder, Stahl [B] | Kaum unabhängige Nutzerberichte, Testberichte oder Forenbeiträge auffindbar [B: nicht gefunden] |
| Blockbau-Tiefe (Tiroler Schloss, stehende Blockwand) [B] | Eigenes Listenformat („nur mit VisKon zu öffnen“). Austausch nur über Excel/PDF [B][alt] |
| IFC4, DWG, 3D-PDF, Sketchfab [B] | Kalkulation bevorzugt im eigenen VisKalk. Fremdsoftware (z. B. Sander & Doll) nicht direkt angebunden [B]/[V] |

**Hinweis zur Quellenlage:** Messeberichte in mikado oder bauen mit holz mit Details zu VisKon fanden sich nicht. VisKon wird in der Fachpresse deutlich seltener erwähnt als cadwork, Dietrich's oder SEMA. **[B: nicht gefunden]** Die Funktionsangaben stammen daher fast nur vom Hersteller und von einem Händler. Unabhängige Erfahrungen fehlen.

---

## 9. Was heißt das für Holzwerk?

Vorschläge, abgeleitet aus VisKon. Alles hier ist **[V]**, also eigene Bewertung.

1. **Der Dachassistent als Gebäudeassistent ist ein guter Ansatz:** Grundriss → alle Kanten Walm → pro Kante umschalten (Haupt, Walm, Anbau, Ortgang) → Profil je Seite → absetzen. Das passt zu unserem ruhenden M1 und sollte das Muster für M7 (Dachsysteme) sein. Die Profil-Registerkarten (Sparren, Fußpfette, Mittelpfette, Zangen, Firstpfette) beschreiben genau ein **Pfettendach**. Das deckt sich mit der Reihenfolge in PLAN.md.
2. **Ortgang als Walm mit 90°** ist ein einfaches Datenmodell. Dachflächen sind dann nur Polygone mit Neigung, und die Ausmittlung macht der Algorithmus.
3. **„Manuell geändert“ sichtbar machen** (rot) und gezielt zurücksetzen. Damit lösen wir den Konflikt „parametrisch gegen Handarbeit“, der in Bericht 03 als Schmerzpunkt auftaucht.
4. **Statuszeile mit dem nächsten erwarteten Schritt** („Klick: Punkt setzen, Rechtsklick: zurück“). Das ist billig und hilft Einsteigern stark. Es passt zu unserem Ziel „in 30 Minuten produktiv“.
5. **Holzliste wie die Zimmererliste:** Spalten Pos., Name, Stk, B, H, L, lfm, m², m³, Material, Bemerkung. Dazu **Zuschlag/Toleranz** (vgl. offene Frage in PLAN.md zu „+10 cm je Sparren“), Filter nach Geschoss und Bauabschnitt, Export als **xlsx/CSV/PDF**. Das ist M6.
6. **Kalkulations-Export offen halten:** Falls der Betrieb Sander & Doll (Casa) nutzt, sollte Holzwerk eine Holzliste als CSV/xlsx ausgeben, die die CAD-Schnittstelle von Casa einlesen kann. → **Beim Betrieb nachfragen, welche Kaufmanns-Software läuft und welches Importformat sie erwartet.**
7. **Ohne Abbundmaschine:** Einzelholzzeichnungen mit Anreißmaßen (Ursenkel, Verstich, Kervenwinkel, Abschnittswinkel bei Grat und Kehle) sind für eine kleine Zimmerei vermutlich wertvoller als die Maschinenausgabe. Das ist ein Kandidat für M4/M7.
8. **Mit Abbundpartner:** BTLx-Export (M8) plus ein „Projekt an Abbundzentrum senden“ per Mail oder Datei. Das entspricht CenterMail und lässt sich leicht umsetzen.
9. **Nicht nachbauen** (zu groß für uns): Blockbau-Verkämmungen, Multifunktionsbrücke/WUP, Plattennesting, Treppenmodul, Tachymeter-Import, Ladeplan.

---

## Quellen

- [Q1] WETO, Produktseite VisKon (Sektoren A/B/C, Mietpreise, Maschinenhersteller): https://www.weto.de/viskon.html
- [Q2] WETO, Neuerungen VisKon V20: https://www.weto.de/viskon-neuerungen-v20.html
- [Q3] WETO, Produktflyer VisKon (Stand V18, 4 Seiten): https://www.weto.de/pdf/produkte/viskon.pdf
- [Q4] WETO, Handbuch VisKon (Stand V16, 267 Seiten; Dachassistent S. 179 ff., Listen S. 211, VisKalk S. 214, Maschine S. 217, Beispiele S. 227 ff., Anreißhilfe S. 258): https://www.weto.de/pdf/handbuecher/handbuch_v16.pdf
- [Q5] JK-Dachsoftware (Händler), VisKon-Seite mit Schülerversion, Sketchfab, .NET/DirectX: https://www.jk-dachsoftware.de/viskon
- [Q6] WETO, LigniKon Small/Large/XL: https://www.weto.de/lignikon.html
- [Q7] WETO, Preisliste (alle Produkte, Kauf/Folgelizenz/Wartung): https://www.weto.de/preisliste.html
- [Q8] WETO, Firmengeschichte (1992–2025): https://www.weto.de/firmengeschichte.html
- [Q9] WETO, Kontakt/Anschrift Tittling: https://www.weto-technologies.de/index.html ; Firmendaten (Mitarbeiterzahl) laut Firmendatenbank, Stand 08/2024
- [Q10] Sander & Doll, Zimmerer-Software (Casa Zimmerer): https://sander-doll.com/branchen/zimmerer-software
- [Q11] Sander & Doll, CAD-Schnittstelle: https://sander-doll.com/meisterwissen/schnittstellen-fuers-handwerk/cad-schnittstelle
- [Q12] WETO Webshop, VisKon Dach + Wand 2 Monate: https://www.weto.store/50508-2/
- [Q13] JK-Dachsoftware / WETO, Funktionsübersicht LigniKon XL vs. VisKon A/B (2023, PDF über die Händlerseite [Q5] verlinkt)
- [Q14] WETO, VisKon-Flyer [Q3], Abschnitt „NEU“ (Statik erweitert); Windsog-Modul laut [Q8]
- Videos (nicht ausgewertet, nur Titel/Beschreibung): YouTube-Kanal WETO AG https://www.youtube.com/@wetoag3491 ; „VisKon 3D-CAD/CAM – Programmsektor A“ https://www.youtube.com/watch?v=VaX3nq5TdPE ; „Programmsektor B“ https://www.youtube.com/watch?v=I0IhUlCOVs4
