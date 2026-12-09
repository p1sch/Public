# Praxisvergleich VisKon vs. Allplan aus Sicht einer kleinen Zimmerei – und Lückenanalyse für Holzwerk

Recherche vom 09.12.2026, nur öffentliche Quellen. Baut auf 01–04 auf, vor allem auf 01 (Allplan-Umfang), 02 (Holzbau-Software, BTLx) und 03 (Schmerzpunkte). Was dort schon belegt ist, steht hier nur noch als Verweis.

**Kennzeichnung:**
- **[B]** belegt, Quelle verlinkt. Wörtliche Zitate in „…“.
- **[V]** Vermutung oder eigene Einschätzung, nicht belegt.

Hinweis: Holzwerk übernimmt keine Namen, Icons, Texte oder Oberflächen der genannten Programme. Hier geht es nur um den fachlichen Funktionsumfang.

---

## 0. Kurzfazit

1. **Korrektur zur Aufgabenstellung:** VisKon kommt **nicht von Sander & Doll**, sondern von der **Weto AG** (Tittling, Bayern) [B]. Sander & Doll (Remscheid) verkauft kaufmännische Handwerkersoftware („Casa Zimmerer“: Angebot, Kalkulation, Holzliste, Rechnung). Dort ist VisKon nicht erwähnt, genannt wird nur ein Import aus CAD-Programmen „wie Dietrich's 3D“ [B]. In der Praxis ergänzen sich beide: **CAD/Abbund (VisKon) → Holzliste → Kalkulation (Casa Zimmerer oder Wetos eigenes VisKalk)**.
2. **Allplan und VisKon lösen unterschiedliche Aufgaben.** Allplan ist ein Architektur- und Ingenieur-CAD mit einem schwachen Dachmodul. VisKon ist ein Abbundprogramm mit 2D-Planteil. Für Holzbau in Allplan verkauft ausgerechnet Weto ein Zusatzmodul [B].
3. **Typische Kombination in kleinen Zimmereien:** ein Abbundprogramm für Dach, Holzliste und Maschine. Eingabe- und Werkpläne entstehen entweder im Abbundprogramm oder in einem „klassischen“ CAD, das oft auch beim Architekten läuft [B, Beispiele in Abschnitt 2].
4. **Kosten 2026/27 für einen Arbeitsplatz:** VisKon Dach etwa 1.080–1.200 €/Jahr, alles inklusive Maschine etwa 3.000–3.400 €/Jahr. Allplan „Concept“ liegt bei etwa 2.500 €/Jahr und hat **kein** Abbund und kein BTL [B].
5. **Holzwerk heute** ist stark im 2D-Kern (Fang, Zahleneingabe, Bemaßung, Schraffur, PDF mit Plankopf, DXF-Export) und hat einen einfachen parametrischen Pfettendach-Assistenten mit Holzliste.
6. **Für die Alltagsaufgaben fehlen vor allem:**
   - Architektenplan als Unterlage (DXF/PDF-Import)
   - Schnitte und Ansichten aus dem 3D-Modell
   - Wechsel, Kehlbalken und Zangen
   - Gauben
   - Werkstattzeichnung je Holz
   - Bestellliste für den Händler
   - BTLx für den Abbundpartner
   - Symbole für den Eingabeplan

   Details in Abschnitt 6.

---

## 1. Quellenlage

- **Gut belegt:**
  - Herstellerangaben zu VisKon: Webseite, Flyer, Schulungsseite, Preisliste [B]
  - Weto-Add-In für Allplan [B]
  - Allplan-Foren (siehe auch 03) [B]
  - drei ergiebige Threads auf zimmerer-treff.com [B]
  - Dietrich's-Benutzerforum zum IFC-Austausch [B]
- **Dünn:**
  - Unabhängige Nutzerstimmen zu VisKon gibt es kaum, nur ein Forenthread mit vier Antworten und einzelne Kommentare.
  - Auf Reddit gibt es nichts Zimmerei-Spezifisches.
  - Stellenanzeigen nennen VisKon praktisch nie. Allplan taucht fast nur bei Bauzeichnern und Ingenieurbüros auf. Bei „Arbeitsvorbereiter Holzbau“ werden eher SEMA, Dietrich's und cadwork verlangt [B, Indeed-Suchergebnis „Sema Arbeitsvorbereitung“ und StepStone „Allplan“].
- **Daraus folgt [V]:** VisKon ist ein Nischenprodukt mit treuer, eher kleiner Kundschaft, vor allem in Bayern und Österreich. Darauf deuten Firmensitz, AT-Vertrieb und Schulungsorte Tittling und Hameln hin.

---

## 2. Wer nutzt was? Typische Kombinationen

| Betrieb | Typische Software | Beleg |
|---|---|---|
| Architekt, Planungsbüro, Bauunternehmen | Allplan (oder ArchiCAD, Revit, Vectorworks) | [B] Weto bewirbt sein Allplan-Add-In für „Architekt, Bauplaner, Ingenieur, Baugutachter, Bautechniker, Zimmerer, Bauunternehmer“: https://www.weto.de/allplan-all-add-in.html |
| Kleine Zimmerei (1–5 Personen) **ohne** Abbundanlage | günstiges Abbundprogramm (Weto, TrimFox, Nussreiner, Kessels) **oder** Lohnplanung extern | [B] zimmerer-treff „3D-CAD Planung im eigenen Betrieb oder extern vergeben?“ – Nennungen: Trimfox (Chef + 1 MA + Lehrling, „ca. 1000 €/Jahr“ Miete), Dietrich's (Chef + 2), Nussreiner, Weto (13 Gesellen, „seit 25 Jahren Weto“, noch ohne Anlage) |
| Zimmerei mit Lohnabbund | Abbundprogramm, das an das Abbundzentrum übergibt; oft Dietrich's, „somit ist die Übergabe an das Abbundzentrum leichter“ | [B] ebd. |
| Zimmerei mit eigener Anlage | SEMA, Dietrich's, cadwork | [B] ebd.: „wenn man mit einer eigenen Abbundanlage fertigt, gibt es … keine Alternative dazu, die CAD-Software ebenfalls im eigenen Betrieb zu haben“ |
| Mischform Zimmerei mit Allplan + Abbundprogramm | Grundriss in Allplan zeichnen → DXF → Abbundprogramm; Werkplanung für den Prüfstatiker zurück in Allplan | [B] Trimfox-Nutzer im selben Thread: „Den Grundriß hatte ich im Programm Allplan … gezeichnet (war einfach einfacher) als DXF-Datei dort exportiert und im Trimfox importiert … dann im Allplan importiert um die Werkplanung für den Prüfstatiker anzufertigen.“ |
| Allgemein | „In der Konstruktionspraxis der Holzbau-Unternehmen werden klassische CAD-Programme meist mit entsprechenden Abbundprogrammen kombiniert.“ | [B] BFW Südbaden, CAD-Übersicht: https://www.bfw-suedbaden.de/wp-content/uploads/2023/04/2.1.2_CAD-Uebersicht.pdf |
| Büro/kaufmännisch | Casa Zimmerer (Sander & Doll), VisKalk (Weto) u. a.; Holzliste aus dem CAD wird importiert | [B] https://sander-doll.com/branchen/zimmerer-software, https://www.weto.de/schulungstermine.html (VisKalk: „Import/Export (Datanorm/GAEB/Viskon etc.)“) |

**Folgerung für Holzwerk [V]:**
- Der Betrieb bekommt Pläne vom Architekten, meist als PDF, manchmal als DXF/DWG, selten als brauchbares IFC.
- Er gibt Daten weiter:
  - an den Händler (Holzliste)
  - an den Abbundpartner (BTL/BTLx und Kontroll-PDF)
  - an den Statiker (Schnitt, Positionsplan, Querschnitte)
  - an die Behörde (Eingabeplan)
- Holzwerk muss also vor allem **gut lesen und gut weitergeben** können. Ein eigenes BIM-Ökosystem ist nicht nötig.

---

## 3. Steckbriefe

### 3.1 VisKon (Weto AG)

| Punkt | Inhalt | |
|---|---|---|
| Aufbau | **Sektor A** Dach/Abbund (enthält das kleinere LigniKon), **Sektor B** Holzrahmen/Massiv/Blockbau, **Sektor C** Maschinenansteuerung (setzt A oder B voraus), Erweiterung für Plattenbearbeitung/Multifunktionsbrücken | [B] https://www.weto.de/viskon.html |
| Preis (Miete) | A: **90 €/Monat**, B: **90 €/Monat**, C: **70 €/Monat**; „ab 2027“ 100/100/80 €. Netto vermutlich, Österreich nennt Aktionen „netto“ | [B] ebd., https://www.weto-holzbau.at/ |
| Dach | Dachassistent und freie Grundrisseingabe mit Dachausmittlung; **automatische Dachkonturerkennung aus PDF/DXF/DWG/IFC/BTL-Vorlagen**; Gaubenassistent (Satteldach-, Walmdach-, Schlepp-, Trapez-, Rund-, Fledermaus-, Spitzgaube) mit **automatischer Auswechslung beim Absetzen**; Dachfenster/Kamin mit Wechsel; Traufabsätze, Gesimskästen; **Nachberechnung manuell veränderter Sparren/Pfetten** | [B] Flyer https://www.weto.de/pdf/produkte/viskon.pdf |
| Konstruktion | freie Balken in beliebiger Ebene, Stahlträger DIN 1025/1026, gebogene Hölzer, Balken-, Zangen- und Sparrenlagen mit festem oder variablem Achsmaß | [B] ebd. |
| Verbindungen | Profilierungen, Bohrungen, Kerven, Blätter, Zapfen, Schwalbenschwanz, Versätze, Kreuzverblattung; Verbindungsmittel inkl. Vermaßung | [B] ebd. |
| Wand | bis 10 Schichten, Eck-/T-Anschlüsse mit Echtzeitvorschau, Elementierung, Fenster-/Türdesigner, Ladepläne, Blockbohlen (Zusatzmodul) | [B] ebd. |
| 2D/Plan | Draufsicht, Ansichten, freie Schnitte, Gaubenplan, Wandansichten, **Einzelbauteilzeichnungen auf Knopfdruck**, Planzusammenstellung, 2D-Bibliothek für **Eingabe- und Werkplanung**, Autovermaßung | [B] ebd. |
| Listen | Holz, Platten, Stahl, Ziegel (800 Typen), Klein-/Formteile, HRB-Massen, Flächen, Zuschnittlisten Wände | [B] ebd. |
| Statik | „Statische Vorbemessung“ (Sparren, Pfetten, Unterzug; Einfeld-/Mehrfeldträger mit Kragarm); FriLo-Anbindung **gegen Aufpreis** | [B] ebd. |
| Schnittstellen | DXF/DWG 2D/3D, IFC4, 3D-PDF, Collada, WebGL; BTL-Import; ArCon; **Allplan-Import/Export gegen Aufpreis**; Tachymeter (Leica, Hilti, Flexijet, Geomax) **gegen Aufpreis** | [B] ebd. |
| Maschine | BVN/BVX/BTL/WUP; Hundegger (inkl. Cambium), Weinmann, Krüsi, Schmidler, Essetre, Auer u. a.; CNC-Positionsnummern, Kollisionskontrolle | [B] ebd. |
| Hardware | i5, **8 GB RAM, Grafikkarte 2 GB**, ca. 4 GB Platte, Windows 10/11 64 Bit | [B] ebd. |
| Schulung | Tagesschulung 09:00–16:30, **400 €** für die erste Person, 260 € für jede weitere; Grundkurs, Fortgeschrittene, Holzrahmenbau, Workshop; online und vor Ort | [B] https://www.weto.de/schulungstermine.html |
| Nutzerstimmen | „einfach und fast selbsterklärend“; „Einfach und simpel … Ich würde es aber nur Mieten, dann erhältst weiterhin die Updates“; „seit V5 bis zur aktuellen V16 begeisterter Benutzer … Nicht kaufen, sondern mieten“; **Kritik:** „was mir fehlt ist das Konstruieren, ähnlich wie in Cadwork“ | [B] https://zimmerer-treff.com/blog/detail/2032/abbundsoftware |
| Weitere Kritik | Bei LigniKon (kleiner Bruder) funktioniert die Übergabe an eine Hundegger P10 nur mit Zusatzsoftware („nur mit der K2 Software … die wir nicht haben“) | [B] Kommentar auf https://baubeaver.de/abbundprogramme-holzbau-software/ |

**Aufschlussreich: Inhalt des Grundkurses** (Weto-Schulungsseite) [B]:
1. Dachassistent
2. freie Eingabe
3. Gauben
4. Dachfenster und Kamine
5. Holzliste und Dachteileliste
6. Abbundzeichnungen
7. **ein kompletter Carport mit freien Hölzern (Säule, Schwelle, Riegel, Kopfband)**

Genau das ist der Kern dessen, was eine kleine Zimmerei am ersten Tag können muss [V].

### 3.2 Allplan (Nemetschek) für die Zimmerei

Funktionsumfang, Editionen und Preise stehen in 01, Schmerzpunkte in 03. Für den Zimmerei-Blick kommt hinzu:

| Punkt | Inhalt | |
|---|---|---|
| Holzbau im Standard | nur Aufgabenbereich „Dach“: Dachebene, Sparren, Pfetten, Kehlbalken, Wechsel …, kein BTL/BTLx | [B] siehe 01 §1.1, 02 §1 |
| Holzbau per Add-In | **Weto „All Add-In Dach“ 780 €**, „Holzhausplaner“ **1.980 €** (Listenpreise). Dach-/Gaubenassistent, Sparrenlage, Dachfenster mit Wechsel, Kopfprofile, Zimmererlisten; Holzhausplaner zusätzlich Wandschichten, Hakenblatt, Kerven, Gerberstoß, Balkenlage. Weto wirbt: „Nachträgliche Änderungen der Dachprofileinstellungen (z. B. Änderung der Dachneigung) sind jederzeit möglich“ | [B] https://www.weto.de/allplan-all-add-in.html |
| Dachmodul stagniert | Forum 2011: „das zum Thema Dach nichts passieren wird. Wie schon in den vergangenden 8 Jahren, in denen eine Verbesserung gewünscht wurde.“ / „höchst peinlich, wenn andere Anbieter wie Weto dieses Problem in Allplan analysiert hat und reagiert, Nemetschek aber garnicht“ | [B] https://campus.allplan.com/ch_de/forum/themen/topic/topics/2d-elemente/umfrage-dach-sparrenmodul/page/2.html |
| Bestand alter Dachstühle | Holzverbindungen für die Bestandserfassung fehlen: „Klar kann man das auch aufwendig 3D modellieren, das erschlägt allerdings jede Zeit/Kosten-Kalkulation.“ Das Add-In ist für diesen Zweck allein zu teuer | [B] https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/holzbau-bestandserfassung-holzverbindungen.html |
| Stärke für Zimmerei | gute 2D-/Planwerkzeuge, Eingabeplan, Werkplan für den Prüfstatiker; der Trimfox-Nutzer zeichnet Grundriss und Werkplanung lieber in Allplan („war einfach einfacher“) | [B] zimmerer-treff (s. Abschnitt 2) |
| Hardware 2027 | Minimum 8 GB RAM, OpenGL-4.2-Grafik mit 4 GB; **empfohlen 32 GB RAM**, SSD | [B] https://connect.allplan.com/de/support/sysinfo/2027.html, https://www.allplan.com/fileadmin/user_upload/shared-files/pdf/System_requirements_Allplan_2027_en.pdf |
| Lernkurve, Performance, Abstürze | hoch bzw. kritisch | [B] siehe 03 §1.1–1.4 |

### 3.3 Kurzvergleich (für einen Arbeitsplatz)

| | VisKon | Allplan (+ ggf. Weto-Add-In) | Holzwerk (Ziel) |
|---|---|---|---|
| Kernzweck | Abbund + Holzbau-Pläne | Architektur/Ingenieurbau, Holzbau Nebensache | Zimmerei-Alltag: Dach, Holzliste, 2D-Pläne, Übergabe |
| Kosten/Jahr | Dach ≈ 1.080 € (2027: 1.200 €); A+B+C ≈ 3.000 € (2027: 3.360 €) [B] | Concept ≈ 2.500 €, + Add-In 780/1.980 € einmalig, kein BTL [B] | offen (siehe Idee 5) |
| Lernkurve | „fast selbsterklärend“ (Nutzer), trotzdem 1–3 Schulungstage angeboten [B] | hoch, Schulung nötig [B, 03] | Ziel: 30 min bis produktiv |
| Freies Konstruieren | eingeschränkt im Vergleich zu cadwork [B, ein Nutzer] | stark im Massivbau, schwach im Holz-3D [B, 03] | bisher nur 2D frei, 3D nur über Assistenten |
| Architektenplan als Unterlage | PDF/DXF/DWG/IFC mit Konturerkennung [B] | DXF/DWG/IFC/PDF [B, 01] | **fehlt** (M5 geplant) |
| Maschine/Lohnabbund | BTL, BVN/BVX, WUP (Aufpreis-Sektor) [B] | nur über Weto-Lösungen [B] | **fehlt** (M8 geplant) |
| Hardware | 8 GB, 2-GB-Grafik [B] | 8 GB min., 32 GB empf. [B] | Ziel: Laptop mit Onboard-Grafik |
| Support | Hotline, Online-Service bei Miete; Updates nur bei Miete/Wartung [B, Nutzer] | Händler/Hotline; Foren-Kritik an Qualität [B, 03] | offen |

---

## 4. Alltagsaufgaben: Wie lösen es die Programme, was kann Holzwerk?

Legende Holzwerk-Stand (Code-Stand 09.12.2026, `src/Holzwerk.Core`):
- ✅ vorhanden
- ◐ teilweise vorhanden
- ❌ fehlt

| Aufgabe | VisKon [B, Flyer/Schulung] | Allplan [B, 01–03] | Holzwerk heute | Was Holzwerk dafür fehlt |
|---|---|---|---|---|
| **Dachstuhl nach Architektenplan** | Plan (PDF/DXF/DWG/IFC) einlagern, Dachkontur automatisch erkennen, Dachassistent, Holzliste, Abbundpläne | Dachebene über Grundriss; Sparren/Pfetten im Modul, starr bei Änderungen | ◐ Pfettendach (Sattel/Pult) über Rechteck mit Sparren, Fuß-/Mittel-/Firstpfette, parametrisch; 3D; Holzliste | Unterlage (DXF/PDF) importieren und maßstäblich kalibrieren; Kehlbalken, Zangen, Stuhlsäulen, Kopfbänder erzeugen (Typen existieren im Enum, werden aber nicht generiert); Sparrendach/Kehlbalkendach; Dachschnitt und Draufsicht als 2D-Plan aus dem Modell |
| **Aufmaß Altbau** | Tachymeter-/Laser-Import (Aufpreis), Weto „On-Site Photo“ (Fotogrammetrie), freie Grundrisseingabe | 2D-Bestandszeichnen; Holzverbindungen im Bestand fehlen | ◐ präzise 2D-Eingabe mit Rechenausdrücken, Fang, Bemaßung | Aufmaß-Werkzeug: Polygon aus Seitenlängen + Diagonalen (Dreiecksaufmaß) mit Widerspruchsprüfung; Foto als kalibrierte Unterlage; Höhen/Neigungen erfassen; Übergabe an den Dachassistenten |
| **Gaube** | Gaubenassistent (7 Formen), Auswechslung, Pfosten und Brüstung automatisch | im Dachmodul; laut Forum seit Jahren verbesserungsbedürftig; Weto-Add-In als Krücke | ❌ | Wechsel im Dach (Voraussetzung); Schleppgaube, dann Satteldachgaube; Gaubenplan (Ansicht/Schnitt) |
| **Carport** | in der Grundschulung: freie Hölzer (Säule, Schwelle, Riegel, Kopfband), Pult/Satteldach, Abbundpläne | geht, aber mühsam (kein Abbund) | ◐ Pultdach/Satteldach + Balkenlage; keine Stützen/Kopfbänder | Carport-Assistent: Pfosten, Pfetten/Rähm, Kopfbänder, Sparren, Fußpunkt (Pfostenträger als Symbol); freie Einzelhölzer in 3D |
| **Holzrahmenbau-Wand** | Sektor B: Schichten, Ecken, Öffnungen, Elementierung, Wandpläne vermaßt, Massenliste | Wand mehrschichtig, Ständer nur per SmartPart/Bastelei [B, 03] | ❌ | Wand-Assistent: Schwelle, Rähm, Ständer im Achsmaß, Öffnung mit Sturz/Brüstung/Wechsel, Beplankung als Plattenliste; Wandansicht vermaßt |
| **Eingabeplan (Bauantrag)** | 2D-Bibliothek für Eingabeplanung, Planzusammenstellung | Kernstärke (Grundriss, Schnitt, Ansichten, Flächen) | ◐ Zeichnen, Bemaßung mit Baumaß-Hochzahl, Schraffur, PDF mit Plankopf A4–A0, DXF-Export | Symbolbibliothek (Fenster, Türen, Treppe, Nordpfeil, Höhenkote, Schnittlinie); Wände im Grundriss; Flächenberechnung (Wohnfläche) – alles M4; Planlayout mit mehreren Zeichnungen und Maßstäben auf einem Blatt (M5) |
| **Detail für den Statiker** | Statische Vorbemessung; Schnitte; FriLo-Anbindung (Aufpreis) | 2D-Detail, Prüfstatiker-Werkplan (Praxisbeispiel) | ◐ 2D-Detail: Kantholz-Querschnitt mit Hirnholzkreuz, Schraffuren, Bemaßung | Schichtaufbau-Werkzeug (Dach-/Wandaufbau als Schichtenfolge mit Schraffur und Beschriftung); Verbinder-Symbole (M4); Positionsplan aus dem Modell (Pos.-Nr. im Plan); Export Querschnitte/Spannweiten als Tabelle |
| **Holzliste für den Händler** | Holz-, Platten-, Stahllisten; Optimierung über „LP Optimex“ | Mengen/Reports; keine Zimmerer-Holzliste ohne Add-In | ◐ Holzliste mit Gruppierung, Positionsnummern, lfm, m³, CSV | Handelslängen und Zugaben, Stangenoptimierung/Verschnitt, Bestellliste je Händler (PDF/xlsx), Übergabe an die Materialliste (M6), Sortierung nach Güte/Oberfläche |
| **Daten an den Abbundpartner** | Sektor C: BTL/BVX/BVN/WUP, CNC-Nummern, Kollisionskontrolle | nur über Weto | ❌ | BTLx-Export (Grundstock: Parts, Lot-/Schifterschnitt, Klaue, Blatt, Bohrung, Markierung) – M8; Kontroll-PDF je Bauteil; Positionsnummern im Plan; Prüfung vor Export |

---

## 5. Was in Foren am häufigsten vermisst oder kritisiert wird

Gesammelt aus den Quellen dieser Recherche und aus 03. Die Reihenfolge entspricht der gefühlten Häufigkeit [V].

1. **Preis- und Lizenzpolitik.**
   - SEMA-Nutzer: „Bei Sema frustet vor allem, dass der Wartungsvertrag … nicht mehr alle neuen Funktionen bietet“ und dass man „bei Kündigung des Abos ohne funktionierende Software dasteht“ [B]. Quelle: https://zimmerer-treff.com/blog/detail/9026/neues-projekt-individuelle-cad-software-fuer-zimmerer-wir-wollen-von-euch-lernen
   - Wunsch: „Kaufmodell … Pakete … für den Endkunden transparent und vergleichbar“ [B, ebd.].
   - Bei VisKon raten Nutzer selbst zur Miete, „dann erhältst weiterhin die Updates“ [B].
   - Bei Allplan ist der Holzbau ein Zusatzmodul mit Aufpreis [B].
2. **Datenübergabe ins Büro und an Dritte.**
   - Sander & Doll beschreibt das Problem selbst: Konstruktion im Abbundprogramm, „aber Ihre Bürosoftware übernimmt die Daten nicht? … mühsam abzutippen“ [B, sander-doll.com].
   - Beim IFC vom Architekten gilt: „nicht jede Datei die wir erhalten [ist] brauchbar“. Gemeint sind Decken in mehreren Lagen, falsche Geschosszuordnung, „1000000 Wände“ oder nur eine Revit-Datei statt IFC [B]. Quelle: https://forum.dietrichs.com/forum/thread/23442-die-ganze-bim-thematik/
   - Eine HRB-Wand in Schichten kommt als „jede Schicht als eigene Wand“ an [B, ebd.].
3. **Starre Dachbearbeitung im Architektur-CAD.** Gemeint ist Allplan: Bei Änderung der Neigung „fängt das ganze von vorne an“, keine Sparrenkopf-Profile, Dachmodul seit Jahren unverändert [B, 03 §1.2, Forum 2011].
4. **Freies Konstruieren fehlt im einfachen Abbundprogramm.** Zu VisKon: „was mir fehlt ist das Konstruieren, ähnlich wie in Cadwork“ [B].
5. **Holzverbindungen im Bestand.** Alte Dachstühle aufnehmen geht nur mit aufwendigem 3D-Modellieren [B, Allplan-Forum].
6. **Maschinenübergabe nur mit Zusatzprodukt.** Beispiel: LigniKon an Hundegger P10 [B, baubeaver-Kommentar]. Bei VisKon ist es ein eigener Sektor mit Aufpreis [B].
7. **Verständlichkeit statt Blackbox.** „Cad gibt viel vor und korrigiert wenn was nicht sein kann.... Aber wo der Fehler liegt! Bleibt unklar“ [B, zimmerer-treff 7907]. Dazu passt der Ansatz eines neuen Mitbewerbers: „Der Export sagt dir pro Bauteil ehrlich, was die Maschine macht und was Handarbeit bleibt – Ampel je Position“ [B, zimmerer-treff 9026].
8. **Grafik der Pläne.** Zu TrimFox: „Was in dem Programm nicht so schön ist … ist die grafische Darstellung (Mauern usw.)“ [B]. Das spricht für einen guten 2D-Planteil.
9. **Lernkurve und Schulung.** Bei SEMA, Dietrich's und Allplan ist das hoch [B, 02/03]. Bei VisKon und TrimFox gilt es eher als machbar („weitgehend selbst beigebracht“ mit Herstellerhilfe) [B].
10. **Performance und Stabilität.** Bei Allplan ist das massiv kritisiert [B, 03]. Zu VisKon gibt es keine öffentlichen Klagen; das kann aber auch an der kleinen Nutzerbasis liegen [V].

**Marktbeobachtung [B]:**
- Seit Herbst 2026 entwickelt ein Zimmerer zusammen mit einem Entwickler ein neues Programm **für 1–10-Mann-Betriebe**. Es bietet BTLx, DXF, Holz- und Beschlagliste, Händlerbestellung mit Stangenoptimierung und Ampel je Position, mit Kauf statt Abo.
- Dietrich's bietet einen KI-Assistenten („D-Bot“) an, der von Nutzern gelobt wird.

Beides bestätigt die Lücke, macht sie aber auch enger [V].

---

## 6. Lückenanalyse: Was fehlt Holzwerk für die Alltagsaufgaben?

**Priorität:**
- **Muss** – ohne das ist die Aufgabe nicht lösbar
- **Soll** – deutlich weniger Handarbeit
- **Kann** – nett, später

**Aufwand** (ein Entwickler, Einschätzung [V]):
- **klein** – Tage
- **mittel** – 1–3 Wochen
- **groß** – mehr als 3 Wochen

Spalte „Meilenstein“ = Zuordnung zu `PLAN.md`.

### 6.1 Muss

| # | Lücke | Für Aufgabe | Aufwand | Meilenstein | Bemerkung |
|---|---|---|---|---|---|
| M1 | **DXF-Import als Unterlage** (Ebenen, Maßstab/Einheit erkennen, sperren, ausblenden) | Dach nach Architektenplan, Eingabeplan, Aufmaß | mittel | M5 | netDxf ist geplant. DWG nur über Umweg (ODA-Konverter extern) |
| M2 | **PDF als Unterlage** (Seite wählen, über zwei Punkte mit bekanntem Maß kalibrieren) | Dach nach Architektenplan (PDF ist der Regelfall [V]) | mittel | neu | zuerst als Rasterbild, Vektor-PDF später |
| M3 | **Symbolbibliothek + Wände im Grundriss + Wohnfläche** | Eingabeplan, Detail | mittel | M4 | ist bereits geplant |
| M4 | **Planlayout: mehrere Zeichnungen und Maßstäbe auf einem Blatt** | Eingabeplan, Statiker, Abbundpartner | mittel | M5 | baut auf dem vorhandenen `Plan`/`PdfSchreiber` auf |
| M5 | **Dach-Assistent vervollständigen:** Kehlbalken, Zangen, Stuhlsäulen/Kopfbänder, Sparrenkopf-Profil, Sparrendach/Kehlbalkendach | Dachstuhl | mittel | M7 | Enum-Typen existieren bereits |
| M6 | **Wechsel für Dachfenster/Kamin** (Sparren unterbrechen, Wechsel einsetzen, Liste stimmt) | Dachstuhl, Gaube | mittel | neu | Voraussetzung für Gauben |
| M7 | **2D aus 3D:** Dachschnitt, Draufsicht Sparrenlage, Giebelansicht automatisch, bemaßt, mit Positionsnummern | Dachstuhl, Statiker, Abbundpartner | groß | M7 | Für Stäbe genügt zunächst eine eigene 2D-Symbolik je Stab, ohne Hidden-Line (siehe 01 §7) |
| M8 | **Bestellliste für den Händler:** Handelslängen, Zugaben, Rundung, Zusammenfassen nach Querschnitt/Güte, PDF/xlsx/CSV, Übergabe an die Materialliste | Holzliste | klein–mittel | M6 | offene Betriebsfrage: Rundung und Zugaben (PLAN.md) |
| M9 | **Werkstattzeichnung je Holz** (Länge, Schnittwinkel, Klauentiefe, Anriss), A4, mit Pos.-Nr. | Handabbund, Abbundpartner-Kontrolle | mittel | neu | wichtig für kleine Betriebe ohne CNC (siehe 02 §4.6) |
| M10 | **BTLx-Export Grundstock** (Parts, JackRafterCut, BirdsMouth, Lap, Drilling, Marking) mit XSD-Prüfung | Daten an den Abbundpartner | mittel–groß | M8 | **Muss nur, wenn der Betrieb Lohnabbund nutzt.** Das ist eine offene Frage in PLAN.md |

### 6.2 Soll

| # | Lücke | Für Aufgabe | Aufwand | Bemerkung |
|---|---|---|---|---|
| S1 | **Carport-/Terrassendach-Assistent** (Pfosten, Pfetten, Kopfbänder, Sparren, Pfostenträger) | Carport | mittel | häufiger Kleinauftrag; nutzt Pultdach/Satteldach wieder |
| S2 | **Freie Einzelhölzer in 3D** (Stab per zwei Punkten + Querschnitt, an Ebene abschneiden) | Carport, Sonderfälle, Altbau | mittel | adressiert die Kritik „was fehlt ist das Konstruieren“ |
| S3 | **Aufmaß-Werkzeug** (Dreiecksaufmaß mit Diagonalen und Widerspruchsanzeige, Höhen/Neigung, Foto-Unterlage) | Aufmaß Altbau | mittel | Brücke zur Holz-CAD-Aufmaß-App |
| S4 | **Gauben: Schleppgaube, dann Satteldachgaube** | Gaube | groß | erst nach M6 |
| S5 | **Walmdach mit Grat/Kehle/Schifter** | Dachstuhl | groß | Mathematik siehe 02 §5 Nr. 9 |
| S6 | **Holzrahmenwand-Assistent** (Ständer im Achsmaß, Öffnungen, Wechsel, Plattenliste, Wandansicht) | HRB-Wand | mittel–groß | |
| S7 | **Schichtaufbau-Werkzeug für Details** (Aufbau als Liste: Sparren/Dämmung/Lattung …, wird als Schnittdetail gezeichnet und beschriftet) | Detail für den Statiker, Eingabeplan | klein–mittel | starker Hebel im 2D-Fokus |
| S8 | **Grundverbindungen** (Klaue, Kerve, Blatt, Zapfen, Versatz) sichtbar im 3D und in Liste/BTLx | Abbund | groß | |
| S9 | **IFC-Export** (Stäbe als IfcMember/IfcBeam) | Austausch mit Planern, Lieferanten | mittel | geplant M8 |
| S10 | **Prüfung vor Abgabe** (Längen > Handelslänge, Kollisionen, fehlende Pos.-Nr., Handarbeit vs. Maschine) | alle Übergaben | mittel | siehe Idee 4 |

### 6.3 Kann

| # | Lücke | Aufwand | Bemerkung |
|---|---|---|---|
| K1 | Statische **Vorbemessung** Sparren/Pfette als Hinweis (kein Nachweis) | mittel | VisKon hat das [B]; Haftung beachten |
| K2 | IFC-**Import** als Referenz | mittel–groß | laut Praxis ist die Qualität vom Architekten oft schlecht [B] |
| K3 | Laser/Tachymeter/Punktwolke | groß | bei den Großen ein Aufpreismodul [B] |
| K4 | Dachdeckung/Ziegel- und Lattenliste, Schalungsoptimierung | mittel | |
| K5 | Export an kaufmännische Software (Datanorm/GAEB/CSV-Profile) | klein–mittel | CSV ist vorhanden; Profile je Zielprogramm |
| K6 | Visualisierung für Bauherren | mittel | bewusst nachrangig (PLAN.md) |

### 6.4 Empfohlene Reihenfolge [V]

1. M1 + M2 (Unterlage)
2. M3 (Symbole, Wände)
3. M4 (Planlayout)
4. M8 (Bestellliste)
5. S7 (Schichtaufbau)

Damit sind **Eingabeplan, Detail für den Statiker und Holzliste für den Händler** abgedeckt. Das passt zum aktuellen 2D-Fokus des Betriebs.

Danach kommen M5, M6, M7 und M9 (Dach praxistauglich), dann S1 und S2 (Carport, freie Hölzer) und M10 (BTLx). Gauben, Walm und HRB-Wand folgen erst danach.

---

## 7. Fünf Ideen: Wo Holzwerk es einfacher machen kann als beide

1. **„Plan rein, Dach raus“ in drei Klicks.**
   - Architekten-PDF oder -DXF ablegen.
   - Über zwei Punkte ein bekanntes Maß angeben (Kalibrieren).
   - Den Gebäudeumriss antippen: Holzwerk schlägt Rechteck oder Polygon vor.
   - Danach öffnet sich der Dach-Assistent, Länge und Breite sind schon gefüllt.
   - VisKon kann Konturerkennung, aber als Funktion im großen Menü [B]. Bei Allplan muss man erst Dachebenen konstruieren [B].
   - Holzwerk macht daraus den **Startbildschirm** eines neuen Auftrags [V].

2. **Abgabe-Pakete je Empfänger.**
   - Ein Knopf „Weitergeben an …“ mit vier Profilen:
     - **Händler:** Bestellliste mit Handelslängen
     - **Abbundpartner:** BTLx, Kontroll-PDF je Holz, Holzliste
     - **Statiker:** Dachschnitt, Positionsplan, Tabelle mit Querschnitten und Spannweiten
     - **Behörde/Bauherr:** Eingabeplan-PDF
   - Holzwerk schnürt das Paket als ZIP oder Ordner, mit einheitlichen Dateinamen und Projektkopf.
   - In beiden Programmen sind das getrennte Listen- und Exportfunktionen, teils Zusatzmodule [B]. Das Abtipp-Problem ist belegt [B].

3. **Aufmaß wie auf dem Zettel, mit Rechenkontrolle.**
   - Maße so eingeben, wie sie gemessen wurden: Seiten, Diagonalen, Höhen, Neigung.
   - Holzwerk rechnet den Grundriss aus und zeigt **Widersprüche** an, zum Beispiel: „Diagonale passt nicht, Abweichung 3 cm – Wand B schief?“
   - Optional liegt ein Foto als Unterlage darunter.
   - Ergebnis: direkt Unterlage für Dach und Eingabeplan.
   - Die Großen setzen auf Tachymeter-Module gegen Aufpreis [B]. Kleine Betriebe messen aber mit Laser und Zollstock [V]. Und: „Wenn man es selbst aufmisst und eingibt weiß man was man macht“ [B].

4. **Erklärende Prüfampel statt stiller Korrektur.**
   - Vor jeder Abgabe prüft Holzwerk sichtbar und erklärt jeden Punkt in Zimmerer-Sprache. Beispiele:
     - „Sparren Pos. 3 ist 7,40 m – länger als die Handelslänge 7,00 m“
     - „Klaue tiefer als 1/3 Sparrenhöhe“
     - „Pos. 12 hat eine Bearbeitung, die nur von Hand geht“
   - Ein Klick springt zum Bauteil.
   - Antwort auf „CAD korrigiert … aber wo der Fehler liegt bleibt unklar“ [B]. Geht einen Schritt weiter als die reine Maschinen-Ampel des neuen Mitbewerbers [V].

5. **Lernen am echten Auftrag statt Schulungstag – und eine Lizenz, die nicht erpresst.**
   - Die Inhalte, die Weto in einem 400-€-Schulungstag vermittelt (Dachassistent, Gaube, Dachfenster, Holzliste, Abbundpläne, Carport) [B], liefert Holzwerk als **eingebaute Übungsaufträge** mit Schritt-für-Schritt-Hinweisen in der Statuszeile. Die Statuszeile gibt es schon: `Werkzeug.Hinweis`.
   - Dazu ein klares Lizenzversprechen:
     - Holzwerk läuft nach Ende der Wartung weiter.
     - Dateien bleiben immer lesbar (offenes Format, PLAN.md Punkt 4).
     - Dach, 2D und BTLx sind in **einem** Paket, ohne Modul-Salami.
   - Genau das wird bei SEMA und den Abo-Modellen am meisten kritisiert [B].

---

## 8. Offene Fragen an den Betrieb (Ergänzung zu PLAN.md)

1. In welchem Format kommen Architektenpläne meistens: PDF, DXF/DWG oder IFC? Davon hängt ab, ob M1 oder M2 zuerst kommt.
2. Wird mit Lohnabbund gearbeitet? Wenn ja: mit welchem Abbundzentrum, welches Format (BTL, BTLx, BVX), und gibt es eine Testdatei als Referenz?
3. Wie sieht eine typische Händlerbestellung aus? Bitte ein Beispiel mitbringen: Handelslängen, Gütesortierung, Zugaben.
4. Welche Unterlagen will der Statiker? Nur Schnitt und Positionsplan, oder auch Lastannahmen?
5. Wie oft fallen Carports, Gauben, Altbau-Aufmaße und HRB-Wände an? Das bestimmt die Reihenfolge in 6.2.
6. Welche kaufmännische Software läuft im Büro? Daraus ergibt sich das CSV-Profil (K5).

---

## Quellen

**VisKon / Weto**
- VisKon Produktseite, Preise, Sektoren: https://www.weto.de/viskon.html
- VisKon Produktflyer (Funktionen, Schnittstellen, Systemvoraussetzungen): https://www.weto.de/pdf/produkte/viskon.pdf
- Weto Schulungstermine und -inhalte, Preise: https://www.weto.de/schulungstermine.html
- Weto Allplan All Add-In Dach / Holzhausplaner (Preise, Funktionen): https://www.weto.de/allplan-all-add-in.html
- Weto Österreich (Aktionen, Mietpreise netto): https://www.weto-holzbau.at/
- Weto On-Site Photo (Fotogrammetrie): https://www.weto.de/onsitephoto.html
- Holzkurier 2008, VisKon als CAD/CAM-Komplettlösung: https://www.holzkurier.com/content/holz/holzkurier/de/holzbau/2008/01/3d-cad_cam-komplettloesung.html

**Sander & Doll**
- Zimmerer-Software „Casa Zimmerer“: https://sander-doll.com/branchen/zimmerer-software
- trusted.de, Bewertungen und Preisrahmen: https://trusted.de/sander-doll

**Allplan**
- Systemvoraussetzungen 2027: https://connect.allplan.com/de/support/sysinfo/2027.html und https://www.allplan.com/fileadmin/user_upload/shared-files/pdf/System_requirements_Allplan_2027_en.pdf
- Forum „Umfrage – Dach & Sparrenmodul“: https://campus.allplan.com/ch_de/forum/themen/topic/topics/2d-elemente/umfrage-dach-sparrenmodul/page/2.html
- Forum „Holzbau, Bestandserfassung, Holzverbindungen“: https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/holzbau-bestandserfassung-holzverbindungen.html
- weitere Allplan-Quellen: siehe 01 und 03

**Foren und Erfahrungsberichte**
- zimmerer-treff „Abbundsoftware“ (VisKon-Erfahrungen): https://zimmerer-treff.com/blog/detail/2032/abbundsoftware
- zimmerer-treff „3D-CAD Planung im eigenen Betrieb oder extern vergeben?“: https://zimmerer-treff.com/blog/detail/7907/3d-cad-planung-im-eigenen-betrieb-oder-extern-vergeben-
- zimmerer-treff „Neues Projekt: individuelle CAD-Software für Zimmerer“: https://zimmerer-treff.com/blog/detail/9026/neues-projekt-individuelle-cad-software-fuer-zimmerer-wir-wollen-von-euch-lernen
- Dietrich's-Forum „Die ganze BIM Thematik“: https://forum.dietrichs.com/forum/thread/23442-die-ganze-bim-thematik/
- baubeaver, Abbundprogramme mit Leserkommentaren: https://baubeaver.de/abbundprogramme-holzbau-software/
- BFW Südbaden, CAD-Übersicht Holzbau: https://www.bfw-suedbaden.de/wp-content/uploads/2023/04/2.1.2_CAD-Uebersicht.pdf

**Stellenmarkt (nur Suchergebnis-Auszüge)**
- Indeed „Sema Arbeitsvorbereitung“: https://de.indeed.com/q-sema-arbeitsvorbereitung-jobs.html
- StepStone „Allplan“: https://www.stepstone.de/jobs/allplan
