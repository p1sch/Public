# Allplan: 2D-Zeichnen, Konstruieren und Planerstellung – Vertiefung für Holzwerk M4/M5

Stand der Recherche: 09.12.2026. Grundlage ist die Online-Hilfe zu Allplan 2026 (teils 2025 und 2027), dazu Forenbeiträge aus Allplan Connect und Campus. Diese Datei ergänzt `01-allplan-funktionsumfang.md`. Was dort steht (Punkteingabe, Fangmethoden, Spurlinien, Teilbildstatus, Planlayout-Grundzüge, Reports, Dateiformate), wird hier nicht wiederholt.

Kennzeichnung wie in 01: **[Q]** = durch Quelle belegt, **[A]** = eigene Einschätzung, **[unsicher]** = nicht verifiziert.

Zur Eigenständigkeit: Hier werden nur Funktionsprinzipien beschrieben. Begriffe wie „Teilbild“, „Planfenster“, „Beschriftungsbild“, „Stilfläche“ oder „SmartPart“ sind Allplan-Vokabular und kommen in Holzwerk nicht in die Oberfläche. Vorschläge für eigene Namen stehen jeweils dabei.

---

## 0. Kurzfassung

1. Allplan hat über **90 einzelne 2D-Funktionen**, verteilt auf die Bereiche „2D-Objekte“, „Ändern“, „Bemaßung“, „2D-Flächen“ und „Planbearbeitung“. Für Zimmereidetails werden davon etwa **25** regelmäßig gebraucht. [Q/A]
2. Die stärksten Ideen sind: **maßstabsunabhängiges Zeichnen in Naturmaß** (Text, Maße und Muster passen sich dem Bezugsmaßstab an), **Flächenstile je Maßstabsbereich**, **assoziative Wandbemaßung**, **Plankopf mit automatisch nachgeführten Attributen** und **Flächenberechnung nach WoFlV mit Höhenteilung**. [Q]
3. Die größten Schmerzpunkte sind: die verschachtelte Stift-/Layer-/Linienstil-Logik („500 Möglichkeiten, Einstellungen zu treffen“), Schrift- und Symbolgrößen, die beim Maßstabswechsel oder Import nicht stimmen, der **DWG-Import mit Zuordnungsdialogen**, ein Plankopf, der den Maßstab **nicht** automatisch anzeigt, und überladene Paletten (Treppe: über 250 Parameter). [Q]

---

## 1. 2D-Werkzeuge im Detail

### 1.1 Zeichenwerkzeuge (Bereich „2D-Objekte“)
Quelle: https://help.allplan.com/Allplan/2026-0/1031/Allplan/92348.htm [Q]

| Funktion | Was sie kann | Relevanz Zimmerei |
|---|---|---|
| Linie | Einzellinien oder zusammenhängender Linienzug | hoch |
| Polygonzug | neu zeichnen **oder aus vorhandenen Elementen abgreifen**, die Originale bleiben erhalten | hoch (Umrisse, Schraffurgrenzen) |
| Rechteck | 4 Arten: zwei Diagonalpunkte, Grundlinie + Höhe, **Mittellinie + Höhe**, Zentrum + Ecke | hoch: „Mittellinie + Höhe“ ist ideal für Balkenquerschnitte in der Ansicht |
| Kreis | Mittelpunkt + Radius, Teilkreis mit Winkeln oder Bogenlänge, 2 Punkte, 3 Punkte, 2 Punkte + Radius | mittel |
| Ellipse, N-Eck, Spline, Freihandlinie, Fülllinie, Funktion zeichnen | Spezialfälle | niedrig (Spline mittel für Bestandsdetails) |
| Einzelpunkt / Punkt | Punktsymbol aus Katalog bzw. ausdehnungsloser Punkt | niedrig |
| **Revisionswolke** | markiert Änderungen auf Plänen | mittel (Planindex) |
| Parallele zu Element, paralleler Linienzug, (Teil-)Parallele | Parallelen mit Abstand und Anzahl | **sehr hoch**: Schichtaufbauten (Lattung, Dämmung, Beplankung) |
| Geschlossener Linienzug | zu beliebigen Linien | mittel |
| Mittelsenkrechte, Winkelhalbierende, Tangente, Lot | Konstruktionshilfen | mittel (Winkelhalbierende für Kehl- und Gratanschlüsse) |
| **Element teilen** | Element oder Strecke in n gleiche Teile, Teilungspunkte als Punkte | **hoch**: Sparren- und Lattenabstände |
| **Musterlinie zwischen Elementen / Element mit Musterlinie versehen / Gehrungspolygon** | z. B. Dämmungs-Zickzack verzerrt zwischen zwei Linien | **sehr hoch**: Dämmung im Holzbaudetail |
| Zwei Elemente verschneiden | beide bis zum Schnittpunkt verlängern/kürzen | sehr hoch (= „Ecke schließen“) |
| Zwei Elemente ausrunden | Radius zwischen zwei Elementen | mittel |
| Fasen | auch bei Polygonen; fügt Teilstück ein oder löscht Zwischenstücke | hoch (Kantenfasen an Hölzern) |
| Elemente und Element schneiden | teilt alle Elemente an einer Schnittlinie | hoch |
| Bereich ausschneiden | schneidet Linien, Kreise **und Schraffuren** an einem Rechteck/Polygon auf; danach Doppel-Rechtsklick = Inhalt auswählen | mittel |
| **Linien auf Element trimmen** | auf Bezugselement, optional auch auf dessen gedachte Verlängerung | sehr hoch |
| **Element zwischen Schnittpunkten löschen** | ein Klick löscht das Stück zwischen den nächsten zwei Schnittpunkten; bei Polygon Rückfrage „nur Segment oder ganzes Polygon“ (https://help.allplan.com/Allplan/2026-0/1031/Allplan/5906.htm) | **sehr hoch**: das schnellste Aufräumwerkzeug für Details |
| Teilelement löschen | Ausschnitt zwischen zwei Punkten löschen | mittel |
| Doppelten Linienteil löschen | entfernt übereinanderliegende Linien | hoch nach DXF-Import |

### 1.2 Modifizieren (Bereich „Ändern“)
Quelle: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91013.htm [Q]

- **Punkte modifizieren**: Punkte per Rahmen aktivieren, dann Ausgangspunkt → Zielpunkt bzw. dX/dY. Wirkt auf **alle** Elemente, deren Punkte im Rahmen liegen, also auch auf Maßketten und Schraffurränder. Das ist das klassische „Stretch“ und für Details zentral (Balken um 2 cm länger, alles läuft mit). [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/10570.htm
- **Punktabstand modifizieren**: Abstand zweier Punkte auf Zahlenwert setzen. [Q]
- **Abstand paralleler Linien modifizieren**: Abstand zweier Parallelen direkt eintippen, z. B. Dämmstärke von 160 auf 200. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/5923.htm
- **Linie knicken**: Linie in zwei Linien teilen; deckungsgleiche Linien und Schraffurränder werden **mitgeknickt**. [Q]
- **Format übertragen / Übernahme (Pipette)**: Stift, Strich, Farbe, Layer von einem Element auf andere übertragen bzw. als aktuelle Einstellung übernehmen. [Q]
- **Linien zu Polygonen verbinden / Polygon zerlegen / deckungsgleiche Linien vereinen / überlagernde Linien vereinen**: Aufräumen nach Import. [Q]
- **Flächenelement trennen, vereinigen, Bereich hinzufügen/entfernen**: Schraffuren und Füllflächen nachträglich teilen, zusammenführen oder Löcher ausschneiden. [Q]
- **Elementgruppe** (änderbar, im Gegensatz zum Makro) und **Makro/SmartPart tauschen** (eine oder alle Verlegungen eines Symbols ersetzen). [Q]
- **Text ersetzen** (Suchen/Ersetzen in Texten). [Q]
- **Direkte Objektmodifikation**: Elemente aktivieren, Griffe erscheinen, ziehen. Mit Zahleneingabe während des Ziehens. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/5615.htm

**Lernpunkt [A]:** Allplan hat für fast jeden Fall eine eigene Funktion. Das ist mächtig, aber genau der Grund für die Lernkurve. Holzwerk sollte diese Fälle auf **wenige Werkzeuge mit Modifikatoren** abbilden. Beispiel: ein Werkzeug „Stutzen“, das mit Klick auf ein Teilstück zwischen Schnittpunkten löscht (Allplan: „Element zwischen Schnittpunkten löschen“), mit Klick + Shift bis zur Grenzkante verlängert (Allplan: „Linien auf Element trimmen“), und mit Klick auf zwei Elemente die Ecke schließt (Allplan: „Zwei Elemente verschneiden“).

### 1.3 Ebenen, Teilbilder, Stifte – und warum das Nutzer quält
- **Formateigenschaften** eines Elements: Stift (Strichstärke), Strich (Linienart), Farbe, Layer, Hilfskonstruktion, Gruppe/Segment. [Q] (91013.htm)
- Jede Eigenschaft kann fest am Element hängen **oder „von Layer“** kommen. Zusätzlich gibt es **Linienstile** (Stift/Strich/Farbe je Maßstabsbereich oder Zeichnungstyp), **Zeichnungstypen** (Darstellungsvarianten, in der Statusleiste bzw. beim Absetzen auf dem Plan gewählt) und im Planlayout eine **„Stift- und Farbzuweisung“** zur Überdefinition beim Druck. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/5854.htm
- Wirksam ist der Linienstil nur, wenn das Element „von Layer“ steht **und** die Linienstil-Option aktiv ist. [Q] ebd.

**Schmerzpunkte [Q]:**
- „Ständig ändert sich die Stiftdicke … Meistens fällt es dann erst auf, wenn der Plan beim Bauherren ist und der sich beschwert, er könne nichts erkennen.“ Antwort eines langjährigen Nutzers: „Warum ich bei Allplan immer 500 Möglichkeiten habe, Einstellungen zu treffen … früher gab es Einstellungen, dann kamen neue, bessere dazu und die alte hat man belassen.“ – https://campus.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/stift-und-farbzuweisung-aendert-sich-staendig.html
- Mehrere Threads, in denen Stiftstärke „sich nicht ändern lässt“, weil „von Layer“ aktiv, aber in der Formatdefinition ausgeschaltet ist: https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/stiftstaerke-laesst-sich-nicht-aendern.html , https://campus.allplan.com/ch_de/forum/themen/topic/topics/cad-allgemein-1/layereinstellungen-formatdefinition.html
- Strichstärke von Mustern in Wänden ist nicht dort einstellbar, wo man sie sucht (Muster übernimmt Stift des Bauteils, außer anders definiert). – https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/aendern-der-strichstaerke-bei-wand-mit-muster.html

**Besser machen [A]:** Genau **eine** Regel: Jedes Element hat eine Ebene. Darstellung kommt von der Ebene, außer am Element ist sichtbar „eigene Darstellung“ gesetzt (Symbol in der Eigenschaftenleiste, ein Klick „zurück auf Ebene“). Keine Druck-Überdefinition. Holzwerk hat das mit `Ebene` (Farbe, Strichstärke in Papier-mm, Linientyp) im Kern schon richtig angelegt.

### 1.4 Schraffur, Muster, Füllfläche, Stilfläche
Quellen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5631.htm , 5854.htm , 5867.htm , 10582.htm [Q]

- Fünf Flächenarten: **Schraffur** (Linienschar), **Muster** (Bildmuster, z. B. Dämmung, Holz-Jahresringe), **Füllfläche** (Farbe, auch Verlauf und Transparenz), **Pixelfläche** (Bild), **Stilfläche**.
- **Stilfläche/Flächenstil** = benannte Kombination aus Schraffur/Muster/Füllung, die **je Maßstabsbereich oder Zeichnungstyp** unterschiedlich aussieht. Beispiel: „Brettschichtholz“ bei 1:100 als leichte Füllung, bei 1:10 als Holzmaserung mit Kontur. [Q]
- Muster haben die Option „**Maßstabsgerechte Anpassung im Plan**“ oder „**gleichbleibend im Plan**“. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/5867.htm
- Füllfläche kann als Hintergrund unter einer Schraffur liegen. [Q] 9840.htm
- **Schmerzpunkte:** Schraffur-/Musterrichtung und -größe an Bauteile anpassen ist umständlich („Musterlinie einstellen … auf das weiße Feld mit der Musterliniennr.“) – https://campus.allplan.com/at/forum/themen/topic/topics/von-anwendern-fuer-anwender/schraffur-an-bauteil-anpassen.html . Die Ausdehnung von Dämmungs-Stilflächen in abgeleiteten Schnitten passt nicht – https://connect.allplan.com/de/forum/themen/topic/topics/2d-elemente/ausdehnung-ibd-stilflaeche-daemmung.html

**Besser machen [A]:**
- Ein **Material** (Nadelholz, BSH, Holzfaserdämmung, Mineralwolle, OSB, Gipskarton, Beton, Mauerwerk) trägt seine Darstellung **je Maßstabsstufe** (≤ 1:20, 1:50, ≥ 1:100). Der Nutzer wählt „Material“, nicht „Schraffur Nr. 7“.
- Schraffurwinkel und -ursprung am **Griff** auf der Fläche drehen/verschieben. Für Holz im Querschnitt (Jahresringe/Diagonalkreuz) und Längsschnitt (Maserung parallel zur Faser) eine Option „Faserrichtung = längste Kante“.
- Die **Dämmungs-Zickzacklinie** ist kein Muster, sondern ein eigenes Element „Dämmschicht“ zwischen zwei Kanten, das die Wellenhöhe automatisch an die Dicke anpasst (Allplan: „Musterlinie zwischen Elementen“, verzerrt).

### 1.5 Bemaßung
Quelle: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91030.htm , Maßlinienparameter https://help.allplan.com/Allplan/2025-1/1031/Allplan/83077.htm [Q]

**Erzeugen:**
- Maßlinie (horizontal, vertikal, beliebiger Winkel), **Maßlinien in Blockform** (mehrere parallele Ketten in einem Zug), **Automatikbemaßung** (Linie durch Bauteile ziehen, alle Schnittpunkte werden bemaßt), Kote und **automatische Kotenbemaßung**, Kurvenbemaßung (Radius, Bogenlänge), Winkelbemaßung, Absteckung/Orthogonalbemaßung, Achsbemaßung.
- **Wände bemaßen**: erzeugt assoziative Maßketten; fügt man ein Fenster ein, erweitert sich die Öffnungskette automatisch. [Q]
- **Brüstungshöhe** und **Höhenkote** (OK/UK eines Bauteils als Kotenpaar). [Q]

**Ändern:**
- Maßlinienpunkt einfügen/löschen, Referenzpunkt modifizieren, Maßhilfslinien kürzen/verlängern, **Maßlinie verschieben** (mehrere parallel, Abstände egalisieren/ausrichten), **Maßzahl verschieben**, Maßlinie aufteilen, **Maßlinien zusammenfügen**, Maßzahl aus-/einblenden, **Maßzahlort anpassen** (zurück in die Mitte). [Q]
- **„Bemaßung kontrollieren“**: findet Maßpunkte, die nicht auf einem echten Geometriepunkt liegen („freie Referenzpunkte“), und markiert sie. Sehr gute Qualitätsprüfung. [Q]

**Maßzahl-Format:** Einheit (m, cm, mm, Baumaß), Rundung in mm (5 mm → 0,1137 m wird 0,115), Nachkomma- und Nullstellen, **Hochzahlschreibweise** der letzten Stelle (die deutsche „hochgestellte 5“), Zeichen vor/nach der Zahl (z. B. „OK“, „NN“), ±0 bei Koten, **Maßzahl mit Füllfläche unterlegen** (freistellen über Schraffur), Begrenzungssymbol (Schrägstrich, Pfeil, Punkt) mit Größe, Abstand der Zahl von der Linie, Maßhilfslinien: keine / bis Referenzpunkt / feste Länge. Maßzahlen verhalten sich bei Maßstabsänderung wie Texte (feste Papiergröße). [Q]

**Schmerzpunkte [Q]:**
- Die Maßzahl „wandert“ beim Maßstabswechsel von ihrem Platz, weil der Abstand zur Linie am Text-Anbindepunkt hängt; Abhilfe ist eine eigene Funktion „Maßzahlort anpassen“. Ein Nutzer: „Die Einstellung ist mehr als überfällig, der Wunsch ist 20 Jahre und mehr alt.“ – https://campus.allplan.com/de/forum/themen/topic/topics/cad-text-masslinie/wunsch-masslinien-gleichbleibend-in-jeden-massstab.html
- Allplan 2026: Zusatztext einer Maßlinie ist nur noch über mehrere Klicks in der Palette änderbar, vorher direkt. „Sinnlose Klicks“ – https://campus.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/sinnlose-klicks-bei-zusatztexten-in-masslinie-ueber-palette-aendern-in-allplan-2026.html
- Bemaßung und Beschriftung sind der langsamste Teil des Workflows (siehe 03, Abschnitt 1.8).

**Besser machen [A]:**
- Maßzahl liegt **in Papier-mm relativ zur Maßlinie**, nicht in Modellkoordinaten. Dann wandert nichts beim Maßstabswechsel, und „Maßzahlort anpassen“ wird überflüssig.
- Doppelklick auf eine einzelne Maßzahl öffnet ein Inline-Textfeld (Zusatztext, Überschreiben mit Warnfarbe, wenn der Wert nicht mehr der Geometrie entspricht).
- „Bemaßung prüfen“ übernehmen: Maßpunkte, die nicht auf Fangpunkten liegen, werden orange markiert.
- „Automatikbemaßung per Schnittlinie“ übernehmen: Linie quer durch ein Detail ziehen, und alle geschnittenen Kanten werden bemaßt. Das ist für Wand- und Dachaufbauten (Lattung 30 | Dämmung 200 | OSB 15) der schnellste Weg.

### 1.6 Text und Beschriftung
- Texte haben eine Höhe in Papier-mm. Option „**Größe gleichbleibend im Plan**“ entscheidet, ob ein Text beim Maßstabswechsel mitwächst. [Q] (Forenthread oben, 83077.htm)
- **Beschriftungsbild**: eine Vorlage aus Text, Linien und Attribut-Platzhaltern, die assoziativ an einem Element hängt (Raumstempel, Positionsnummer, Plankopf). Ändert sich das Element, ändert sich der Text. [Q] https://help.allplan.com/Allplan/2026-1/1031/Allplan/6351.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/6636.htm
- **Beschriftungsbild tauschen**: alle Raumstempel eines Typs gegen einen anderen austauschen. [Q] 91013.htm
- Seit 2027 gibt es automatische Hinweislinien, die beim Ändern verbunden bleiben (siehe 01).

**Schmerzpunkte [Q]:** Texte werden nach Maßstabswechsel „entweder zu klein oder viel zu groß“ (https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/massstab-nachtraeglich-aendern-1.html); aus anderen Projekten kopierte Texte erscheinen riesig, weil der Plan auf 1:1 statt 1:50 steht (https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/planlayout-massstab-aendern-kopierte-texte-zu-gross-geloest.html).

### 1.7 Symbole, Makros, SmartParts
- **Symbol** = einfache 2D-Gruppe aus der Bibliothek. **Makro** = Symbol mit bis zu mehreren **Folien**, die je nach Maßstab oder Darstellungsart ein- bzw. ausgeblendet werden (z. B. Tür bei 1:100 nur als Bogen, bei 1:50 mit Zarge). **SmartPart** = parametrisches Objekt (Skriptsprache). [Q, teilweise A]
- **Fenster/Tür-SmartPart**: vier vordefinierte 2D-Darstellungen, jeweils einem **Maßstabsbereich** zugeordnet; Anschlag als Bogen, Linie oder ohne; Öffnungswinkel in %; Flügel in realer Tiefe; Falzform; Höhenlage des Grundrissschnitts in %. Elemente liegen auf eigenen Layern (Fenster, Tür, Aufschlag). [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/79755.htm
- Öffnungen und ihr Inhalt sind getrennt: erst Öffnung in der Wand, dann **Makro/SmartPart in Öffnung einsetzen**. [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/6565.htm

**Schmerzpunkt [Q]:** Ein Symbol, das in einem 1:50-Teilbild erzeugt und in ein anderes 1:50-Teilbild geladen wird, kommt mit viel zu großen Texten und Maßketten an. Ursache ist ein Haken oder ein Bezugsmaßstab, der beim leeren Teilbild auf 1:100 steht. – https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/schriftgroesse-von-symbol-bibliothek-nicht-passend-zum-massstab.html

**Besser machen [A]:** Ein Symbol speichert Geometrie in Naturmaß und Text/Maße in Papier-mm. Damit gibt es beim Einfügen keine Maßstabsfrage. Darstellung je Maßstabsstufe wie bei den Materialien (≤ 1:20 / 1:50 / ≥ 1:100).

---

## 2. Architektur-Grundriss

### 2.1 Wände
Quellen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6544.htm , Release Notes 2026-0-4 https://www.allplan.com/de/system/releasenotes/2026/allplan-2026-0-4/ [Q]

- Jede Wand hat eine **Bauteilachse** = die Eingabelinie (gerade, Kreis, Spline oder Polygon). Die **Lage der Achse** in der Wand (links, Mitte, rechts, beliebig) bestimmt, wohin die Wand wächst. Per Tastenkürzel lässt sich die Wand während der Eingabe um die Achse kippen. [Q] (2027: https://help.allplan.com/Allplan/2027-0/1031/Allplan/10368.htm)
- **Mehrschichtige Wände**: Schichten mit Dicke, Material, Schraffur/Muster/Stilfläche, Layer und **Priorität**. Gleiche Priorität verschneidet sich bei T- und L-Anschlüssen; höhere Priorität läuft durch. [Q] (Prioritäten: https://help.allplan.com/Allplan/2014-1/1031/Allplan/10274.htm)
- **Achse sichtbar vs. unsichtbar** ändert das Verhalten der 2D-Werkzeuge: Mit sichtbarer Achse dreht „Punkte modifizieren“ die Wand, die Dicke bleibt, und „Linie knicken“ teilt sie in zwei Wände. Ohne Achse wird nur die 2D-Kontur verbogen und die Wand wird trapezförmig. [Q] 6544.htm
- Anschlussfunktionen: **Bauteil an Bauteil**, **Bauteil an Linie** (Wand an eine beliebige Linie verlängern/kürzen), **Linienbauteil teilweise löschen**, **Außenwandmodifikation** (Öffnungen und angehängte Bauteile wandern mit). [Q] 91013.htm, 6544.htm
- Höhe an Standardebenen oder an Dachebene gebunden (siehe 01).

**Besser machen [A]:** Die Achse ist **immer** da und wird beim Anwählen als Griff gezeigt. 2D-Werkzeuge wirken auf Wände immer „bauteilgerecht“, nie auf die Kontur. Die verwirrende Doppelbedeutung, je nachdem ob die Achse eingeblendet ist, entfällt.

### 2.2 Öffnungen, Türen, Fenster
- Öffnung = Aussparung in der Wand mit Breite, Höhe, Brüstung, Laibung/Anschlag. Inhalt = Makro oder SmartPart. Die 2D-Darstellung im Grundriss hängt vom Maßstab ab (siehe 1.7). Die Maßkette der Wand passt sich an (siehe 1.5). [Q]
- Ab 2027 laufen Fenster und Türen über **eine** Eigenschaftenpalette mit Favoriten (siehe 01).

### 2.3 Treppen
- Seit 2026 gibt es einen **Treppenmodellierer** für Freiformtreppen. Er erzeugt intern eine Grundrissdarstellung (Lauflinie, Stufennummern, Schnittlinie), daraus dann das 3D-Modell. [Q] https://campus.allplan.com/at/forum/themen/topic/topics/cad-allgemein-1/treppenmodellierer-dreilaeufige-treppe-2d-darstellung.html
- **Schmerzpunkte [Q]:**
  - Die Palette hat „**über 250 Controls für über 250 Parameter**“ (Aussage eines Entwicklers bzw. Moderators im Forum). Nutzer missbrauchen den Parameter „Lage des Unterbaus“, um die Treppe zu verlängern. Richtig wäre: die Treppe mit dem Griff an der Achse ziehen. – https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/grundrissdarstellung-treppenmodellierer.html
  - 2026: Treppen erscheinen im Schnitt nur teilweise, erst nach Doppelklick vollständig. – https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/treppenmodellierer-allplan-2026-treppen-im-schnitt-immer-nur-teilweise-sichtbar.html
- **Für die Zimmerei [A]:** Treppen baut meist der Treppenbauer. Im Eingabeplan reicht ein **2D-Treppensymbol** (gerade, viertelgewendelt, halbgewendelt, Podest) mit Steigungsverhältnis-Rechner (Schrittmaßregel 2s + a = 59–65 cm), Lauflinie, Pfeil und Stufennummern. Ein Assistent mit fünf Eingaben schlägt 250 Parameter.

### 2.4 Räume, Flächen, Wohnfläche
Quellen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6640.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/69589.htm , https://help.allplan.com/Allplan/2025-1/1031/Allplan/10165.htm [Q]

- **Raum** = Polygon mit Höhe (an Ebenen gebunden, also auch an die Dachschräge) und Attributen (Name, Nummer, Nutzung).
- **Ausbauflächen**: Dicke von Wand-, Boden- und Deckenbelägen je Raum. Daraus ergibt sich das **Fertigmaß**. [Q]
- **Flächenart** je Raum: Wohnraum, Zubehörraum, Wirtschaftsraum, kein Wohnraum, dazu ein **Faktor** (z. B. 0,5 für Balkon). DIN 277 mit Flächenarten NUF/TF/VF und „Keine Höhenteilung (DIN 277:2021-08)“. [Q]
- **Höhenteilung nach WoFlV**: < 1 m = 0 %, 1–2 m = 50 %, ≥ 2 m = 100 % (Faktoren nach § 4 WoFlV). Dazu Regeln, ab welcher Tiefe Nischen und ab welcher Fläche Stützen/Schornsteine abgezogen werden. Alternativ II. BV mit pauschalem Putzabzug 3 %. [Q] (Höhenstufen nach WoFlV § 4 [A, Normwissen])
- **Bauantrag-Listen** mit Grundstücksfläche, Baukosten je m³, Rohbau-/Ausbauanteil (für Kubatur und Kostenschätzung). [Q] 10165.htm
- **Raumstempel** = Beschriftungsbild mit Attributen (Name, Fläche, Umfang, lichte Höhe, Bodenbelag). [Q] https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/beschriftungsbild-attribut-lichte-hoehe-funktioniert-nicht.html

**Schmerzpunkte [Q]:**
- Raumhöhe im Dachgeschoss: Der Raumstempel zeigt „völlig willkürliche Werte“. Ursache: Das Attribut „Höhe“ ist die **mittlere** Rohbauhöhe, „Höhe_absolut“ die maximale. Die Erklärung steht nur in einem kostenpflichtigen How-to. Zitat: Man setze „quasi das Nutzerhandbuch von vorne bis hinten unter Bezahlschranke“. – https://campus.allplan.com/ch_de/forum/themen/topic/topics/cad-architektur/wie-ermittelt-allplan-die-raumhoehe-im-dachgeschoss.html
- Raumflächen werden nach „Punkte modifizieren“ falsch (zu groß) angezeigt – https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/raumflaechen-1.html ; „Raumgröße falsch“ – https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/raumgroesse-falsch.html

**Für die Zimmerei sehr relevant [A]:** Dachausbau, Aufstockung und Gauben sind typische Zimmereiaufträge, und für den Bauantrag wird die Wohnfläche unter Schrägen gebraucht. Holzwerk kann hier klar besser sein:
- Raum als Polygon, Schrägen über **Kniestockhöhe + Dachneigung je Kante** (oder aus dem Dach-Assistenten übernommen).
- Holzwerk berechnet automatisch die **1-m- und 2-m-Linien**, zeichnet sie gestrichelt in den Grundriss und weist die Teilflächen 0/50/100 % aus.
- **Nachvollziehbare Berechnung** als Tabelle auf dem Plan (Teilfläche, Maße, Faktor, Ergebnis), nicht als Blackbox. Raumstempel zeigt „lichte Höhe min/max“ statt eines rätselhaften Mittelwerts.

---

## 3. Planlayout und Austausch

### 3.1 Bezugsmaßstab und Naturmaß
- Konstruiert wird immer in Naturmaß. Der **Bezugsmaßstab** sagt dem System nur, in welchem Maßstab voraussichtlich gedruckt wird, damit Schrift, Maßlinien, Muster und Schraffuren am Bildschirm in richtiger Proportion erscheinen. [Q] https://help.allplan.com/Allplan/2027-0/1031/Allplan/12086.htm
- Auf dem Plan wird das Dokument dann in einem **beliebigen** Maßstab abgesetzt. Texte behalten je nach Option ihre Papiergröße oder skalieren mit. [Q] 6223.htm

### 3.2 Planelement und Planfenster
Quellen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91741.htm , https://help.allplan.com/Allplan/2026-0/1031/Allplan/6225.htm [Q]

- **Planelement**: Ein Teilbild oder eine Zeichnung wird mit Maßstab, Winkel, Schriftgröße, Layer-Sichtbarkeit (Druckset) und Zeichnungstyp auf das Blatt gesetzt.
- **Planfenster**: ein **polygonaler Ausschnitt** (keine Löcher), der mehrere Dokumente deckungsgleich zeigt. Dasselbe Dokument kann mehrfach in verschiedenen Fenstern liegen, z. B. ein 1:100-Grundriss und daneben ein 1:10-Detailausschnitt desselben Modells. Der Planfensterrahmen wird standardmäßig nicht gedruckt. Ändert man den Maßstab, skaliert der Inhalt um den Mittelpunkt des Fensters. [Q]
- **Planelemente listen**: tabellarische Übersicht aller Inhalte eines Blattes mit Druckreihenfolge, Austauschen, Entfernen. [Q]
- **Ausdehnung der Planelemente anpassen**: nötig, wenn im Teilbild später gezeichnet wurde. Das ist ein Hinweis auf eine statische Kopplung. [Q]
- **Layer-Sichtbarkeit übertragen**: dasselbe Blatt in Varianten (mit/ohne Bemaßung, Eingabeplan/Werkplan). [Q]
- Workflow aus dem Forum für Details: „TB 1 und TB 2 im Maßstab 1:50 zusammen absetzen, danach ESC drücken und gewünschten Ausschnitt mit Maus einrahmen. Das ist das Planfenster.“ – https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/details-erstellen-zeichnen.html

### 3.3 Plankopf, Rahmen, Legende
- **Seite einrichten**: Format, Ausrichtung, Ränder, dazu Planrahmen, Plankopf und Hintergrund als Seiteneigenschaft. [Q] 91741.htm
- **Planrahmen beschriften**: Beschriftungsbild mit Plan- und Projektattributen, aktualisiert sich vor jedem Druck. **Legende/Plankopf** werten Plan- und Projektattribute live aus. [Q]
- **Schmerzpunkt [Q]:** Der **Maßstab** im Plankopf wird **nicht** aus den Planfenstern abgeleitet, sondern muss als Planattribut von Hand gepflegt werden. „Es geht darum, dass man oft vergisst, die Maßstabsangabe mit zu ändern“. – https://connect.allplan.com/at/forum/themen/topic/topics/cad-allgemein-1/massstabangabe-fuer-plankopf.html

**Besser machen [A]:** Der Plankopf liest den Maßstab aus den Ansichtsfenstern: ein Maßstab, wenn alle gleich sind, sonst „1:100 / 1:10“. Zusätzlich bekommt jedes Ansichtsfenster ein eigenes kleines **Titelfeld** („Detail 3 – Traufe, M 1:10“).

### 3.4 Ausgabe
- Drucken über Windows-Treiber oder eigenen Vektortreiber, **Druckprofile**, **Stapeldruck**. [Q] 91741.htm
- PDF mit Transparenz und Layern (nicht bei PDF/A), DWG/DXF/DGN-Export (V12 bis 2018), SVG, HPGL, NID-Paket für Partnerbüros. [Q]
- PDF-Export ist laut 03 eine Dauerbaustelle (Linien zu dick, Schrift zu groß, Abstürze).

### 3.5 Import von Architektenplänen
Quellen: 6234.htm, Forum [Q]

- DWG/DXF-Import über eine Schnittstelle mit **Austauschfavoriten** (z. B. „Modell auf ein Teilbild mit Layer“ oder „Papierbereich als Plan“), **Konfigurationsdateien** und einer **manuellen Zuordnung** von Layern, Stiften, Linienarten, Schraffuren und Schriften. Danach folgt eine Protokolldatei. Der Import auf einen Plan geht nur, wenn die DWG einen Papierbereich hat. „Dieser Vorgang kann nicht rückgängig gemacht werden.“ [Q] https://help.allplan.com/Allplan/2026-0/1031/Allplan/6234.htm
- **PDF-Import** (Vektor): Linien, Text, Pixelflächen, Layer, als Planungsgrundlage oder für Herstellerdetails. [Q] 91741.htm

**Schmerzpunkte [Q]:**
- „Muster, Schraffuren, Linien und Maßketten werden beim Import einfach nicht richtig zugeordnet und skaliert … ich habe vom selben Hersteller weitere 100 Details.“ Antwort: beim ersten Import alles zuordnen, als Konfiguration speichern. – https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/dwg-import-probleme.html
- DWG mit **Grundriss 1:50 und Details 1:5/1:2/1:10 auf einem Blatt**: Es gibt keinen Weg, das sauber zu importieren. „Ich lese dann den Plan mehrfach in verschiedenen Maßstäben ein.“ – https://connect.allplan.com/de/forum/themen/topic/topics/schnittstellen/dwg-import-mit-details-unterschiedlicher-massstaebe.html
- Einheiten und Maßstab verwechselt: „Planmaßstab ändert nur den Bezugsmaßstab des Teilbildes, nicht die Größe“; die richtige Stellschraube ist „Einheit“ bzw. „Skalierungsfaktor“. Der Support rät: Ist die Ausdehnung kleiner als 1 m, ist die Einheit wohl mm. – https://campus.allplan.com/ch_de/forum/themen/topic/topics/cad-architektur/dwg-autocad-import-wie-passt-man-den-masstab-an.html , https://campus.allplan.com/de/forum/themen/topic/topics/aus-dem-technischen-support/import-von-dxf-und-dwg-daten.html

**Besser machen [A]:** Für die Zimmerei ist der Architektenplan **nur eine Unterlage**. Daraus folgt:
1. Import als **Referenz** (gesperrte, grau dargestellte Unterlage), nicht als eigene Elemente. Fangen geht trotzdem. „In eigene Elemente umwandeln“ ist ein optionaler zweiter Schritt.
2. **Einheit automatisch erkennen** (über `$INSUNITS`, dazu Plausibilität aus der Ausdehnung: ein Haus ist 8–20 m breit) und das Ergebnis mit einer Bemaßung zur Kontrolle anzeigen: „Wandlänge 1.249 → 12,49 m? Bestätigen“.
3. **Nachkalibrieren mit zwei Klicks**: Eine bekannte Strecke anklicken, Sollmaß eintippen, fertig. Das hilft auch bei PDF-Unterlagen.
4. Layer der DWG als ein-/ausblendbare Liste, ohne Zuordnungsdialog. Schraffuren optional weglassen (sie sind die Hauptquelle von Müll).
5. Bei Blättern mit mehreren Maßstäben: Rechteck aufziehen → „dieser Ausschnitt ist 1:10“.

---

## 4. Priorisierung für eine Zimmerei

Typische Pläne einer Zimmerei: **Detailzeichnungen 1:10/1:5** (Traufe, Ortgang, First, Anschlüsse, Wandaufbauten), **Eingabepläne 1:100** (Dachausbau, Aufstockung, Carport, Anbau, Gaube), **Werkpläne** (Dachdraufsicht mit Sparrenlage 1:50, Balkenlage, Abbundskizzen) [A].

| Prio | Funktion | Detail 1:10 | Eingabeplan 1:100 | Werkplan | Stand Holzwerk (aus Code) |
|---|---|---|---|---|---|
| **A** | Parallele mit Abstand und Anzahl, Schichtaufbau in einem Zug | ●●● | ● | ●● | Parallele vorhanden |
| **A** | Stutzen zwischen Schnittpunkten, Dehnen auf Grenze, Ecke schließen | ●●● | ●● | ●● | Stutzen/Dehnen vorhanden |
| **A** | Punkte strecken per Rahmen (inkl. Maße, Schraffuren) | ●●● | ●● | ●● | Griffe einzeln vorhanden, Rahmen-Strecken fehlt |
| **A** | Abrunden, Fase | ●● | ● | ● | M4 geplant |
| **A** | Dämmschicht (Zickzack/Wolke zwischen zwei Kanten) | ●●● | ● | ● | fehlt (Muster vorhanden) |
| **A** | Material mit maßstabsabhängiger Darstellung (Holz quer/längs, Dämmung, OSB, GK) | ●●● | ●● | ●● | Schraffurmuster vorhanden, Materialbindung fehlt |
| **A** | Maßkette, Automatikmaß per Schnittlinie, Höhenkote, Winkel/Neigung (° und %) | ●●● | ●●● | ●●● | Maßkette vorhanden, Rest fehlt |
| **A** | Maßtext frei verschieben, Zusatztext inline, Baumaß mit hochgestellter 5 | ●● | ●●● | ●● | vorhanden (Griff Masstext, `Masszahl.Baumass`) |
| **A** | Text mit Hinweislinie (Pfeil/Punkt), Positionsnummer im Kreis | ●●● | ●● | ●●● | Text vorhanden, Hinweislinie fehlt |
| **B** | Symbolbibliothek: Verbindungsmittel (Schraube, Bolzen, Stabdübel, Winkelverbinder, Balkenschuh), Folie/Bahn, Höhenmarke, Nordpfeil, Schnittpfeil | ●●● | ●● | ●● | M4 geplant |
| **B** | Wände im Grundriss (Achse, Dicke, Schichten, L/T-Anschluss) | – | ●●● | ●● | M4 geplant |
| **B** | Türen/Fenster als parametrische Symbole in Wandöffnung, mit automatischer Maßkette | – | ●●● | ● | M4 geplant |
| **B** | Raum + Wohnfläche nach WoFlV mit Dachschrägen (1-m-/2-m-Linien), Raumstempel, Flächentabelle | – | ●●● | – | M4 geplant |
| **B** | Treppensymbol mit Steigungsrechner | – | ●● | – | fehlt |
| **B** | Blatt mit mehreren Ansichtsfenstern und Maßstäben, Plankopf mit Auto-Maßstab | ●●● | ●●● | ●●● | M5 geplant (heute: ein Ausschnitt je Blatt) |
| **B** | DXF/DWG als Referenz-Unterlage mit Einheitenerkennung und Kalibrieren | ● | ●●● | ●● | M5 geplant |
| **C** | PDF als Unterlage (Vektor oder Bild, kalibrierbar) | ● | ●●● | ● | fehlt |
| **C** | Revisionswolke + Planindex im Plankopf | ● | ●● | ●● | fehlt |
| **C** | Bemaßung prüfen (freie Maßpunkte markieren) | ●● | ●● | ●● | fehlt |
| **C** | Symbol tauschen (alle Verlegungen) | ● | ●● | ● | fehlt |
| **C** | Layer-Varianten je Blatt (Eingabeplan ohne Werkplanmaße) | ● | ●● | ●● | fehlt |
| – | Spline, Ellipse, Funktion, Freihand, N-Eck, Pixelfläche, Absteckung, Achsbemaßung, Kurvenbemaßung | – | – | – | bewusst weglassen bzw. später |

● = nützlich, ●● = wichtig, ●●● = täglich gebraucht.

---

## 5. Bedienideen: übernehmen und besser machen

| # | Allplan-Prinzip | Übernehmen | Besser machen [A] |
|---|---|---|---|
| 1 | Naturmaß + Bezugsmaßstab | ja, Kern von Holzwerk (`Zeichnung.Massstab`) | Maßstab der Zeichnung = Vorschau-Maßstab. Auf dem Blatt kann ein Fenster einen anderen Maßstab haben; Texte und Maße bleiben in Papier-mm korrekt, ohne Haken. |
| 2 | Flächenstil je Maßstabsbereich | ja | Als **Material** mit drei Stufen statt als eigener Elementtyp „Stilfläche“. |
| 3 | Element zwischen Schnittpunkten löschen | ja | In ein einziges „Stutzen“-Werkzeug integrieren (Klick = Teilstück weg, Shift = Dehnen). |
| 4 | Punkte modifizieren mit Rahmen | ja | Rahmen von rechts nach links = Strecken. Live-Vorschau, Zahleneingabe für dX/dY, Maße laufen mit. |
| 5 | Abstand paralleler Linien ändern | ja | Bei Auswahl zweier Parallelen zeigt die Eigenschaftenleiste den Abstand direkt als editierbares Feld. |
| 6 | Automatikbemaßung per Schnittlinie | ja | Ergebnis gleich als Kette mit Gesamtmaß darüber (zweizeilig). |
| 7 | Assoziative Wandbemaßung | ja (M4/M5) | Zusätzlich für Holzteile: Maßkette an Sparrenachsen, die sich beim Ändern des Achsabstands neu verteilt. |
| 8 | Maßzahlort anpassen | **nein** | Problem durch Papier-mm-Versatz vermeiden (siehe 1.5). |
| 9 | Bemaßung kontrollieren | ja | Dauerhaft als dezente Markierung statt als eigene Funktion. |
| 10 | Beschriftungsbild/Raumstempel | ja, als „Etikett“ | Vorlagen mit `{Fläche}`, `{Höhe min}`, `{Höhe max}`; Platzhalter in einer Liste wählbar, nicht kryptische Attributnamen. |
| 11 | Plankopf mit Attributen | ja (M3 hat Plankopf) | Maßstab und Datum automatisch, Index mit Änderungstabelle, Firmenlogo einmal in den Einstellungen. |
| 12 | Planfenster (polygonal, mehrfach) | ja, als „Ansichtsfenster“ | Rechteckig reicht zuerst. Fenster zeigt eine Zeichnung live (keine „Ausdehnung anpassen“-Funktion nötig), Maßstab per Liste, Titelfeld automatisch. |
| 13 | Layer-Sichtbarkeit je Planelement | ja, später | Vordefinierte Varianten „Eingabeplan“ / „Werkplan“. |
| 14 | Makro mit Folien je Maßstab | ja | Symbol-Darstellung je Maßstabsstufe, Texte in Papier-mm. |
| 15 | DWG-Import mit Zuordnungsdialog | **nein** | Referenz-Unterlage, Einheit raten + kalibrieren, Layerliste zum Ausblenden (siehe 3.5). |
| 16 | Stift/Strich/Farbe von Layer + Linienstil + Druck-Überdefinition | **nein** | Eine Regel: von Ebene, außer sichtbar „eigene Darstellung“. |
| 17 | Paletten mit hunderten Parametern (Treppe) | **nein** | Assistent mit 5–8 Feldern, Rest unter „Mehr“. Griffe für Länge und Lage. |
| 18 | Wohnflächenberechnung mit Höhenteilung | ja | 1-m-/2-m-Linien im Grundriss zeichnen, Rechenweg als Tabelle ausgeben. |
| 19 | Favoriten je Werkzeug (Maßlinie, Wand, Text) | ja | Firmenstandard als Projektvorlage. Die „20 zuletzt verwendeten“ als Schnellwahl. |
| 20 | Revisionswolke | ja, später | Verknüpft mit Planindex: Wolke bekommt Indexbuchstaben, der Plankopf listet die Änderung. |

---

## 6. Typische Schmerzpunkte aus Foren (Übersicht)

| Thema | Kern der Beschwerde | Quelle |
|---|---|---|
| Stiftdicken | ändern sich „ständig“ im Planlayout; Fehler fällt erst beim Bauherrn auf; „500 Möglichkeiten, Einstellungen zu treffen“ | https://campus.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/stift-und-farbzuweisung-aendert-sich-staendig.html |
| „von Layer“ | Stiftstärke lässt sich nicht ändern, weil eine zweite Einstellung fehlt | https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/stiftstaerke-laesst-sich-nicht-aendern.html |
| Maßzahl und Maßstab | Maßzahl wandert; Wunsch „20 Jahre und mehr alt“ | https://campus.allplan.com/de/forum/themen/topic/topics/cad-text-masslinie/wunsch-masslinien-gleichbleibend-in-jeden-massstab.html |
| Mehr Klicks nach Update | Zusatztext einer Maßlinie in 2026 umständlicher als in 2025 | https://campus.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/sinnlose-klicks-bei-zusatztexten-in-masslinie-ueber-palette-aendern-in-allplan-2026.html |
| Textgrößen | nach Maßstabswechsel oder Kopieren zu groß/zu klein | https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/massstab-nachtraeglich-aendern-1.html , https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/planlayout-massstab-aendern-kopierte-texte-zu-gross-geloest.html |
| Symbole | Schrift im Bibliothekssymbol falsch skaliert | https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/schriftgroesse-von-symbol-bibliothek-nicht-passend-zum-massstab.html |
| Plankopf | Maßstab nicht automatisch, wird vergessen | https://connect.allplan.com/at/forum/themen/topic/topics/cad-allgemein-1/massstabangabe-fuer-plankopf.html |
| DWG-Import | Schraffuren, Linien, Maßketten falsch zugeordnet; bei 100 Details jedes Mal | https://connect.allplan.com/de/forum/themen/topic/topics/cad-allgemein-1/dwg-import-probleme.html |
| DWG mit mehreren Maßstäben | kein sauberer Weg, mehrfach einlesen | https://connect.allplan.com/de/forum/themen/topic/topics/schnittstellen/dwg-import-mit-details-unterschiedlicher-massstaebe.html |
| Einheit beim Import | Planmaßstab vs. Einheit vs. Skalierung verwechselt | https://campus.allplan.com/ch_de/forum/themen/topic/topics/cad-architektur/dwg-autocad-import-wie-passt-man-den-masstab-an.html |
| Raumhöhe im DG | Raumstempel zeigt „willkürliche“ Höhe; Doku hinter Bezahlschranke | https://campus.allplan.com/ch_de/forum/themen/topic/topics/cad-architektur/wie-ermittelt-allplan-die-raumhoehe-im-dachgeschoss.html |
| Raumfläche | nach Punktänderung falsch | https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/raumflaechen-1.html |
| Treppe | 250+ Parameter, Parameter werden falsch benutzt; 2026 im Schnitt unvollständig | https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/grundrissdarstellung-treppenmodellierer.html , https://connect.allplan.com/at/forum/themen/topic/topics/cad-architektur/treppenmodellierer-allplan-2026-treppen-im-schnitt-immer-nur-teilweise-sichtbar.html |
| Schraffur an Bauteil | Richtung/Größe anpassen nur über versteckte Einstellungen | https://campus.allplan.com/at/forum/themen/topic/topics/von-anwendern-fuer-anwender/schraffur-an-bauteil-anpassen.html |

Gemeinsames Muster [A]: Fast alle Probleme entstehen dort, wo **Maßstab** (Bildschirm, Teilbild, Plan, Import) und **Darstellung** (Stift, Layer, Linienstil, Druck) über mehrere unabhängige Einstellungen verteilt sind. Holzwerk gewinnt am meisten, wenn es dafür jeweils **eine** sichtbare Quelle der Wahrheit hat.

---

## 7. Empfehlung für Holzwerk M4/M5

Reihenfolge nach Nutzen für den Betrieb geteilt durch Aufwand. Dabei ist berücksichtigt, was laut Code schon da ist (Griffe für Punkte, Maßlinie und Maßtext; Parallele; Stutzen; Dehnen; Baumaß-Formatierung; Schraffurmuster; Ebenen mit Normstrichstärken).

### M4 – 2D-Ausbau (Details und Grundriss)

1. **Abrunden und Fase** (zwei Elemente, Radius bzw. Abstand per Zahleneingabe; Polylinien-Ecken). Klein, wird täglich vermisst.
2. **Stutzen erweitern**: Klick auf Teilstück löscht zwischen den Schnittpunkten (auch bei Polylinie/Kreis), Shift+Klick dehnt bis zur nächsten Kante, Klick auf zwei Linien schließt die Ecke. Ein Werkzeug statt drei.
3. **Strecken per Rahmen**: Kreuzungsrahmen wählt Punkte, Verschieben per dX/dY. Maße und Schraffurränder laufen mit.
4. **Parallele als Schichtaufbau**: Eingabe „30/200/15“ erzeugt drei Parallelen auf einmal und ordnet sie optional den Ebenen „Holz/Dämmung/Beplankung“ zu.
5. **Dämmschicht-Element**: Zickzack (weich) oder Wolke zwischen zwei Kanten, Wellenhöhe = Dicke, verschiebt sich beim Strecken mit.
6. **Material statt Musternummer**: 8–10 Materialien (Nadelholz quer/längs, BSH, OSB, Holzfaser, Mineralwolle, Gipskarton, Beton, Mauerwerk, Folie) mit Darstellung je Maßstabsstufe (≤ 1:20 / 1:50 / ≥ 1:100). Schraffur-Griff zum Drehen. Faserrichtung bei Holz automatisch.
7. **Bemaßung ergänzen**: Höhenkote (±0,00 mit Dreieck), Winkel- und Neigungsmaß (° und %), Automatikmaß per Schnittlinie, Gesamtmaß über der Kette, Zusatztext per Doppelklick, Maßzahl-Versatz in Papier-mm, dezente Markierung freier Maßpunkte.
8. **Text mit Hinweislinie** und **Positionsnummer** (Kreis/Rechteck), Hinweislinie hängt am Element.
9. **Symbolbibliothek v1**: Verbindungsmittel in Schnitt und Ansicht (Schraube, Bolzen + Scheibe, Stabdübel, Nagel, Winkelverbinder, Balkenschuh, Sparrenpfettenanker), Folie/Bahn, Höhenmarke, Schnittpfeil, Nordpfeil, Türen und Fenster in drei Maßstabsstufen. Geometrie in Naturmaß, Text in Papier-mm, Tauschen aller Verlegungen.
10. **Wände im Grundriss**: Achse immer sichtbar beim Anwählen, Lage links/Mitte/rechts, Schichten aus Materialien, L/T-Anschluss automatisch (gleiche Schicht verschneidet), Wand an Linie anschließen.
11. **Öffnungen in Wänden** mit Tür-/Fenstersymbol und **automatischer Öffnungsmaßkette** (Rohbaumaß, Brüstung als Zusatztext).
12. **Raum und Wohnfläche**: Raum per Klick in geschlossenen Umriss (Flächensuche), Flächenart und Faktor, Dachschräge über Kniestock + Neigung je Kante. Automatische 1-m-/2-m-Linien, Teilflächen 0/50/100 %, Raumstempel mit Fläche und lichter Höhe min/max, **Flächentabelle mit Rechenweg** auf dem Blatt. DIN 277 (BGF/NRF) als zweite Auswertung.
13. **Treppensymbol** (gerade, ¼, ½ gewendelt) mit Steigungsrechner, Lauflinie und Stufennummern. Wenige Felder, Griffe für Länge.

### M5 – Pläne und Austausch

14. **Blatt mit mehreren Ansichtsfenstern**: Rechteck aufziehen, Zeichnung und Maßstab wählen. Das Fenster zeigt den Zeichnungsinhalt live, ein Titelfeld („Detail Traufe M 1:10“) wird automatisch erzeugt. Fenster zum Verschieben und Größe ändern per Griff.
15. **Plankopf automatisch**: Maßstab(e) aus den Fenstern, Datum, Planindex mit Änderungstabelle, Bauherr/Bauvorhaben aus dem Projekt, Logo aus den Einstellungen.
16. **DXF-Import als Referenz-Unterlage**: grau und gesperrt, aber fangbar. Einheit aus `$INSUNITS` plus Plausibilität aus der Ausdehnung, **Kalibrieren mit zwei Klicks und Sollmaß**, Layerliste zum Ein-/Ausblenden, Schraffuren optional ignorieren, „Ausschnitt ist 1:10“ für gemischte Blätter. „In eigene Elemente umwandeln“ als zweiter Schritt mit Aufräumen (doppelte Linien entfernen, Linien zu Polylinien).
17. **DWG**: nur, wenn eine bezahlbare Bibliothek gefunden wird (sonst Hinweis „in DXF speichern“). Zuerst DXF sauber machen.
18. **PDF als Unterlage**: Seite als Bild einlegen und mit zwei Klicks kalibrieren. Vektorimport später.
19. **Druck** (Windows-Drucker, maßstabsgetreu, Strichstärken aus Ebenen, Vorschau = Ausgabe, keine Überdefinition) und **Stapel-PDF** aller Blätter eines Projekts.
20. **Blatt-Varianten**: Ebenen-Sichtbarkeit je Ansichtsfenster („Eingabeplan“ ohne Werkplanmaße).
21. Optional: **Revisionswolke** mit Indexbuchstaben, verknüpft mit der Änderungstabelle im Plankopf.

### Bewusst nicht in M4/M5
Spline-/Ellipsen-Werkzeuge, Funktion zeichnen, Absteck- und Achsbemaßung, Pixelflächen, Zeichnungstypen, Linienstile, Druck-Stiftzuweisung, NID/HPGL-Export, ein eigener Treppenmodellierer in 3D.

---

## Quellen

**Allplan-Hilfe (2025/2026/2027):**
- Aufgabenbereich 2D-Objekte: https://help.allplan.com/Allplan/2026-0/1031/Allplan/92348.htm
- Aufgabenbereich Ändern: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91013.htm
- Punkte modifizieren (2D): https://help.allplan.com/Allplan/2026-0/1031/Allplan/10570.htm
- Abstand paralleler Linien: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5923.htm
- Element zwischen Schnittpunkten löschen: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5906.htm
- Direkte Objektmodifikation: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5615.htm
- Aufgabenbereich Bemaßung: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91030.htm
- Maßlinienparameter: https://help.allplan.com/Allplan/2025-1/1031/Allplan/83077.htm
- Schraffur, Muster, Füllfarbe, Stilfläche: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5631.htm
- Flächenstile: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5854.htm
- Muster maßstabsgerecht: https://help.allplan.com/Allplan/2026-0/1031/Allplan/5867.htm
- Füllfläche: https://help.allplan.com/Allplan/2026-0/1031/Allplan/10582.htm
- Bezugsmaßstab: https://help.allplan.com/Allplan/2027-0/1031/Allplan/12086.htm
- Bauteilachse: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6544.htm ; Achse per Shortcut: https://help.allplan.com/Allplan/2027-0/1031/Allplan/10368.htm
- Prioritäten mehrschaliger Wände: https://help.allplan.com/Allplan/2014-1/1031/Allplan/10274.htm
- SmartPart Fenster/Tür 2D-Darstellung: https://help.allplan.com/Allplan/2026-0/1031/Allplan/79755.htm
- Makro/SmartPart in Öffnung: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6565.htm
- Wohnfläche nach WoFlV: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6640.htm
- Wohnfläche, DIN277, Bauantrag: https://help.allplan.com/Allplan/2026-0/1031/Allplan/69589.htm ; Parameter: https://help.allplan.com/Allplan/2025-1/1031/Allplan/10165.htm
- Beschriftungsbild: https://help.allplan.com/Allplan/2026-1/1031/Allplan/6351.htm ; Beschriften: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6636.htm
- Aufgabenbereich Planbearbeitung: https://help.allplan.com/Allplan/2026-0/1031/Allplan/91741.htm
- Planfenster: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6225.htm
- Pläne importieren: https://help.allplan.com/Allplan/2026-0/1031/Allplan/6234.htm
- Release Notes Hotfix 2026-0-4: https://www.allplan.com/de/system/releasenotes/2026/allplan-2026-0-4/ ; 2026-1-8: https://www.allplan.com/at/system/releasenotes/2026/allplan-2026-1-8/

**Foren (Allplan Connect/Campus):** alle in Abschnitt 6 verlinkt, dazu
- Details erstellen mit Planfenster: https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/details-erstellen-zeichnen.html
- Treppenmodellierer 2D-Darstellung: https://campus.allplan.com/at/forum/themen/topic/topics/cad-allgemein-1/treppenmodellierer-dreilaeufige-treppe-2d-darstellung.html
- Stilfläche Dämmung: https://connect.allplan.com/de/forum/themen/topic/topics/2d-elemente/ausdehnung-ibd-stilflaeche-daemmung.html
- Strichstärke Wand mit Muster: https://campus.allplan.com/at/forum/themen/topic/topics/cad-architektur/aendern-der-strichstaerke-bei-wand-mit-muster.html
- Raumstempel lichte Höhe: https://connect.allplan.com/de/forum/themen/topic/topics/cad-architektur/beschriftungsbild-attribut-lichte-hoehe-funktioniert-nicht.html
- Import DXF/DWG (Support): https://campus.allplan.com/de/forum/themen/topic/topics/aus-dem-technischen-support/import-von-dxf-und-dwg-daten.html
