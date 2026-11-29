# Holz-CAD (Android)

Eigene Android-App für das Holz-CAD. Sie zeigt die Web-App aus `docs/cad/` (wird beim Bauen
in die APK kopiert, läuft offline) und verbindet sie mit dem Handy:

- 📷 Skizze: Foto machen oder aus der Galerie wählen (Fotos landen in Bilder/Holz-CAD)
- 🎤 Spracheingabe über die Spracherkennung des Handys
- Export (PNG, DXF, Datei) nach Downloads/Holz-CAD, „Als Bild teilen“ über das Teilen-Menü
- Drucken / PDF über den Android-Druckdialog
- Zurück-Taste schließt erst Dialoge und Zeichnung

Gebaut wird automatisch von `.github/workflows/holzcad-android.yml`; die APK erscheint als
Release `holzcad-v1.0.N`. Reines Java, keine Zusatzbibliotheken.
