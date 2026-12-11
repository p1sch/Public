# Gesamtplan Holzwerk

Stand 04.12.2026. Grundlage sind die vier Rechercheberichte in `recherche/`.

## Ziel

Ein Holzbau-CAD für Windows, das eine Zimmerei an einem Nachmittag lernt.
- Es kann das, was der Betrieb täglich braucht: Dachstuhl, Balkenlagen, Holzliste, Werkplan und Abbund-Export.
- Es ist schnell, stabil und günstig.
- Es ist mit der Materialliste und dem Aufmaß am Handy (Holz-CAD) verbunden.

Bewusst weggelassen werden Bewehrung, Fertigteile, Brücken- und Straßenbau, Gelände, Rendering und ein Teamwork-Server. Diese Bereiche machen den Großteil von Umfang und Preis der großen Programme aus und bringen einer Zimmerei wenig.

## Was wir besser machen (Auszug aus 03)

1. **Parametrisch statt starr.** Ändert man die Neigung von 35° auf 42°, passen sich alle Sparren an. In den großen Programmen fängt man da oft neu an. *(v0.1: erledigt)*
2. **Schnell auf normaler Hardware.** Ziel: Reaktion unter 50 ms auf einem Laptop mit Onboard-Grafik, keine zertifizierte Grafikkarte nötig.
3. **Kein Datenverlust.** Sicheres Speichern *(erledigt)*, dazu Autosave und Sicherungsdatei *(geplant)*.
4. **Offenes Dateiformat.** Lesen und Export bleiben immer möglich, auch ohne Lizenz.
5. **Holzbau-Fachlichkeit als Standard.** Sparrenkopf-Profile, Klaue, Holzrahmenwand mit automatischen Wechseln.
6. **Schnell gelernt.** Ein Zimmerer soll nach 30 Minuten ohne Schulung produktiv sein, mit Assistenten statt Menülabyrinth.
7. **Verbunden.** Aufmaß vom Handy rein, Holzliste in die Materialliste raus, BTLx an die Abbundmaschine.
8. **Jedes Update besteht automatische Tests.** Kein „x.0 nie installieren“.

## Technik (aus 04)

- C# mit .NET 10 LTS und WPF, entwickelt in Visual Studio.
- Die Logik liegt in `Holzwerk.Core` ohne Oberfläche und mit Tests, die auch unter Linux laufen.
- **3D:** HelixToolkit, später hinter einer eigenen Schnittstelle, damit die Bibliothek austauschbar bleibt.
- **Geplant:**
  - SkiaSharp für 2D-Pläne und Vektor-PDF
  - netDxf für DXF
  - xBIM für IFC
  - BTLx 2.4 per XSD für den Abbund
  - Velopack als Installer mit Auto-Update
- **CI:** Bei jedem Push baut GitHub Actions Tests und Windows-Programm und legt ein Release `holzwerk-v0.1.N` an.

## Meilensteine (Stand Dezember 2026)

Auf Wunsch des Betriebs liegt der Fokus jetzt auf 2D-Zeichnungen, also Detailzeichnungen und Eingabeplänen. Der Dach-Assistent ruht. 3D folgt später, dann mit einer sauberen Wahl des Dachsystems (Pfettendach, Sparrendach, Kehlbalkendach).

| # | Inhalt | Status |
|---|---|---|
| M0 | Gerüst, CI, Projektdatei | ✅ v0.1 |
| M1 | Dach-Assistent (Satteldach und Pultdach als Pfettendach), 3D, Holzliste mit CSV | ✅ v0.1, ruht |
| M2 | 2D-Kern: Zeichnungen, Ebenen, Werkzeuge, Fang, Zahleneingabe, Bemaßung, Schraffur, Text, Undo, Autosave | ✅ v0.2, Oberfläche unter Windows zu prüfen |
| M3 | Pläne: PDF mit Plankopf, DXF | ✅ v0.2 (DXF-Import fehlt noch) |
| M4 | 2D-Ausbau: Griffe ziehen, Abrunden und Fase, Maßtext verschieben, Symbolbibliothek (Türen, Fenster, Treppen, Schrauben, Verbinder), Wände im Grundriss, Flächenberechnung (Wohnfläche) | ✅ fertig, Oberfläche unter Windows zu prüfen |
| M5 | DXF/DWG-Import (Architektenpläne als Unterlage), Druck, Planlayout mit mehreren Zeichnungen auf einem Blatt, Schichtaufbau-Werkzeug (Empfehlung aus der Recherche, docs/recherche/08) | ✅ fertig (ohne DWG), Druck noch nicht auf echtem Drucker geprüft |
| M6 | Holzliste → Materialliste (Zwischenablage und `.materialliste.json`), xlsx | zurückgestellt, erst die Basis (siehe unten) |
| M7 | 3D: Dachsysteme, Schnitte und Ansichten aus dem Modell | |
| M8 | IFC-Export, BTLx-Export für die Abbundmaschine | |

## Offene Fragen an den Betrieb

- Welche Aufgaben sind am dringendsten? Dachstuhl, Holzrahmenbau oder Werkpläne?
- Gibt es eine Abbundmaschine bzw. einen Abbundpartner? Welche Software und welches Format nutzen sie (BTLx)?
- Wie wird in der Holzliste gerundet, und welche Zugaben gelten (z. B. +10 cm je Sparren)?
- Name des Programms (Holzwerk ist nur ein Arbeitstitel).

## Basis-Runde (vor M6, vom Nutzer gewünscht)

Vorbild im Funktionsumfang ist Allplan. Reihenfolge:

1. ✅ Raster, Rasterfang, Runde Längen, Maße am Mauszeiger, Hervorheben, sofortige Meldungen, rechte Maustaste
2. Aussehen: eigene Symbole, einheitlicher Stil (Holzton `#B4692B`), Klartext statt Enum-Namen, aufgeräumte Seitenleisten
3. Bedienen: Spurlinien (F11), Punkthilfen per Rechtsklick, Übernahme, Maße am Element, Stift/Farbe vorab, andere Zeichnung als Unterlage
4. Schneiden/Löschen: Stutzen, Dehnen, Ecke, Fase auch für Rechteck, Polylinie, Kreis, Bogen; Teilstück löschen; mehrere auf eine Linie trimmen
5. Ändern: Strecken mit Rahmen, Länge auf Maß, Abstand Paralleler, erst Befehl dann Element; Griff springt nach Klick ohne Ziehen (Fehler)
6. Vervielfachen: Kopieren mit Anzahl/Abstand, fortlaufende Parallelen, Teilen/Verteilen
7. Aufräumen: Linien verbinden, doppelte entfernen, Maßketten, Format übertragen, Gleiche auswählen

Bekannte Fehler: Eingabe `1.250` ergibt 1,25; Fang auf unsichtbare Textrahmen; Raumstempel begrenzt Stutzen/Dehnen;
bei sehr großen Zeichnungen (20.000 Linien) langsamer Zoom.
