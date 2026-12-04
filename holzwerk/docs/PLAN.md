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

## Meilensteine (Reihenfolge angepasst)

Der Plan in 04 beginnt mit einem 2D-Port. Wir ziehen den Dach-Assistenten und die Holzliste vor, weil dort der Unterschied zu einem reinen Zeichenprogramm sofort sichtbar wird.

| # | Inhalt | Status |
|---|---|---|
| M0 | Gerüst, CI, Projektdatei | ✅ v0.1 |
| M1 | Dach-Assistent Sattel- und Pultdach, 3D-Ansicht, Holzliste mit CSV | ✅ v0.1, ungetestet unter Windows |
| M2 | Bedienung: Undo/Redo, Autosave, Eigenschaften je Bauteil, Bauteile frei setzen (Balken, Stütze), Kniestock, Kehlbalken, Zangen | als Nächstes |
| M3 | Holzliste → Materialliste (Zwischenablage und `.materialliste.json`), Excel-Export (xlsx) | |
| M4 | 2D-Grundriss und Zeichnen mit Fang und Zahleneingabe, Import des Handy-Aufmaßes aus Holz-CAD | |
| M5 | Sparrenkopf-Profile, Klaue (Kerve), Schifter, Walmdach mit Grat und Kehle, Wechsel, Gauben | |
| M6 | Pläne: Schnitte und Ansichten aus dem Modell, Bemaßung, Plankopf, Vektor-PDF, Druck, DXF | |
| M7 | IFC-Export für Architekt und Statiker | |
| M8 | BTLx-Export für die Abbundmaschine, mit einem echten Abbundzentrum testen | |
| M9 | Holzrahmenwand als Bauteil, Elementierung | |

Grobe Schätzung bis M7: 45 bis 60 Arbeitstage.

## Offene Fragen an den Betrieb

- Welche Aufgaben sind am dringendsten? Dachstuhl, Holzrahmenbau oder Werkpläne?
- Gibt es eine Abbundmaschine bzw. einen Abbundpartner? Welche Software und welches Format nutzen sie (BTLx)?
- Wie wird in der Holzliste gerundet, und welche Zugaben gelten (z. B. +10 cm je Sparren)?
- Name des Programms (Holzwerk ist nur ein Arbeitstitel).
