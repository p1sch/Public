# Materialliste – Android-App für Holz, Platten und Baustoffe

(früher „Holzliste“) – Materiallisten direkt am Handy erfassen, mit Artikeln und Preisen aus den
**DATANORM-Dateien deiner Holz- und Baustoffhändler**, und als formatierte **Excel-Datei (.xlsx)** speichern oder senden.

## So einfach geht's

1. **＋ Neue Liste** – eine Liste je Baustelle/Projekt (Projekt, Kunde, Datum oben antippen)
2. **＋ Hinzufügen** – große Auswahl, was dazukommt:
   - 🌲 **Balken & Kanthölzer** – Stückzahl × Länge, Querschnitt → m und m³
   - 📏 **Latten & Bretter** – Meter gesamt, Querschnitt → m³
   - ▦ **Platten** (OSB, Gips, Dreischicht …) – zu belegende Fläche + Verschnitt → **Plattenanzahl wird berechnet**
   - 📦 **Sonstiges Material** – Schrauben, Dämmung, Folie, Mörtel … mit Menge und Einheit
     (Stk, m, m², kg, Sack, Paket, Rolle …), Reserve in % und optional Packungsinhalt
     (z. B. „Paket à 5,2 m²“ → **Anzahl Pakete wird berechnet**)
   - 🔍 **Aus Artikelliste suchen** – aus deiner Inventarliste oder Händlerliste, nach Kategorien; Art, Maße und Preis werden übernommen
   - ≡ **Überschrift** – z. B. „Dachstuhl“, „Dämmung“
3. Jede Position erscheint als gut lesbare Karte: links **was bestellt wird** (z. B. „24 Stk“, „74 Platten“, „20 Paket“),
   daneben Bezeichnung, Material, Maße und Preis. Antippen = ändern, **⋮** = kopieren, verschieben, löschen.
4. Unten stehen Summen (antippen für Details) – mit Preisen auch der **Gesamtbetrag netto**.

Weitere Angaben wie Preis, Artikelnummer, Bemerkung und Fertigmaß (gehobelt) liegen im Eingabedialog unter
„Weitere Angaben“, damit die Eingabe übersichtlich bleibt.

## Artikellisten: eigene Inventarliste (Excel) oder DATANORM

Menü → „Artikellisten (Inventar / DATANORM) …“ → Datei laden:
- **Excel-Inventarliste (.xlsx oder altes .xls) oder CSV**: Spalten werden über die Überschriften erkannt
  (z. B. „Bezeichnung“, „Art.-Nr.“, „Einheit“, „Bestand“, „Preis“, „Kategorie“). Kategorien kommen aus einer
  Kategorie-Spalte, aus Zwischenüberschriften, aus den Blattnamen oder werden automatisch aus der Bezeichnung
  erkannt (26 Kategorien wie Verankerungsmittel, Schrauben, Dämmung, Folien, Trockenbau, Dachfenster …;
  geprüft an einer Baustoffhändler-Liste mit rund 9.600 Artikeln, davon landen unter 1 % in „Sonstiges“). Beispiel: `beispiel/Beispiel-Inventarliste.xlsx`
- **DATANORM 4** vom Holz-/Baustoffhändler (DATANORM.001 … oder ZIP). Beispiel: `beispiel/Beispiel-DATANORM.001`

Bei „🔍 Aus Artikelliste suchen“ kann man oben eine Kategorie antippen und sieht nur deren Artikel.
Die App erkennt automatisch Hölzer (Querschnitt/Länge), Platten (Format/Dicke) und sonstiges Material.

## Excel-Export

Menü oben rechts: **Speichern** (Diskette), **Senden** (WhatsApp, E-Mail …), **In Excel öffnen**.
Die Arbeitsmappe enthält:
1. **Materialliste** – alle Positionen mit Formeln für Laufmeter, Volumen, Plattenanzahl, Menge × Preis = Betrag und Summen
2. **Bestellübersicht** – nach Material und Querschnitt/Format bzw. Einheit zusammengefasst, mit Beträgen

Beispiel: [`beispiel/Beispiel-Materialliste.xlsx`](beispiel/Beispiel-Materialliste.xlsx)

Zeilen aus der Zwischenablage einfügen (z. B. aus Excel kopiert, Tab- oder Semikolon-getrennt):
`Bezeichnung; Stück/Menge; Breite; Höhe; Länge; Material; Bemerkung; Einheit`

## 📋 Rapport (Tagesbericht mit Unterschrift)

Auf der Baustellen-Seite → **📋 Rapport** → „＋ Rapport für heute“. Der Titel wird automatisch gebildet als
**Nummer_Art_Baustelle_Tätigkeit**, z. B. `01_Rapport_EFH Huber – Dachstuhl_Dachstuhl richten` – die Baustelle heißt wie das
gewählte Team, die **Tätigkeit** trägt man selbst ein. Die Nummer läuft je Baustelle fortlaufend (Bautagebuch und Abnahme
zählen getrennt); die PDF heißt genauso. **Nachträglich** (Tage oder Wochen später) über „📅 Nachträglich: Rapport für
anderen Tag …“: gibt es schon Berichte für spätere Tage, bekommt der nachgetragene die Nummer des Berichts davor mit
Unternummer – z. B. `02.1_Rapport_…`, `02.2_Rapport_…`; die normale Zählung läuft danach unverändert weiter (liegt er vor
allen anderen, wird er Nr. 1, solange die frei ist).

**✎ Entwurf und ✅ Abschließen:** Alles wird beim Tippen automatisch gespeichert – ein neuer Bericht bleibt aber zunächst ein
**Entwurf** (orange in der Liste, mit „⏳ wird in x Tagen gelöscht“). Fest wird er mit **✅ Abschließen** (bei einer
Team-Baustelle „✅ Abschließen & ins Team“), mit der Unterschrift oder beim Senden; erst dann bekommt er seine endgültige
Nummer. Nicht abgeschlossene Entwürfe löschen sich nach 7 Tagen von selbst:

- **⏱ Zeiten** werden aus der Zeiterfassung dieser Baustelle für den Tag übernommen. Kollegen per „＋ Mitarbeiter“
  ergänzen (Zeiten der letzten Zeile werden vorgeschlagen).
- **📦 Material** direkt aus der Materialliste der Baustelle ankreuzen (ist noch keine da: „📋 Neue Liste“ – was man
  hier einträgt, landet auch in der Materialliste der Baustelle und bleibt dort), Menge anpassen, wenn nur ein Teil verbaut wurde,
  oder frei eingeben.
- **📝 Dokumentation**: Wetter antippen, Temperatur, ausgeführte Arbeiten und Behinderungen – auch per 🎤 Spracheingabe.
- **📷 Fotos** mit der Kamera oder aus der Galerie (kommen ans Ende der PDF, je eine halbe Seite).
- **👁 Vorschau** zeigt die Seiten genau wie in der PDF, **✍ Kunde unterschreibt** mit dem Finger am Handy,
  **📤 PDF senden** per WhatsApp, E-Mail …
- Änderungen nach dem Unterschreiben entfernen die Unterschrift (der Kunde muss neu unterschreiben).

Einmalig unter ⚙️ Einstellungen → **🏢 Firma & Briefkopf**: Firmenname, Anschrift und Logo – gilt für alle PDFs (Rapport, Bautagebuch, Abnahme) und die Excel-Liste.
Menü ⋮ → **💬 Hinweistext-Vorlage**: Text unter „Bemerkung“ für neue Rapporte (mit Vorschlag zum Widerspruchsrecht
nach VOB/B § 15 Abs. 3 – bitte selbst prüfen).

## 📷 Dokumentation (Bautagebuch) und 🤝 Abnahme

Ebenfalls auf der Baustellen-Seite, mit denselben Fotos, Vorschau, Unterschrift und PDF wie der Rapport:

- **📷 Doku**: Bautagebuch-Eintrag mit anwesenden Mitarbeitern (vorgeschlagen aus den gestempelten Zeiten),
  Wetter, Temperatur, ausgeführten Arbeiten, Behinderungen und Fotos. Unterschrift optional.
- **🤝 Abnahme**: Teil- oder Gesamtabnahme, Leistungszeitraum, Ergebnis (ohne Mängel / mit Mängeln / abgelehnt),
  Mängelliste mit Status und Frist. Auftraggeber **und** Auftragnehmer unterschreiben am Handy.
  „→ Offene Mängel als Aufgaben“ legt sie als 🔴 dringende Aufgaben (mit Frist) in der Baustelle an.

## 👥 Microsoft Teams (ein Team pro Baustelle)

Startseite → **👥 Meine Teams** zeigt alle Teams, in denen du Mitglied bist. Ein Team ist eine Baustelle:
antippen → die Baustelle öffnet sich (beim ersten Mal wird sie aus dem Team geladen oder neu angelegt).
Eine vorhandene Baustelle verknüpft man über die Kachel **👥 Teams** auf der Baustellen-Seite.

- **Gemeinsamer Stand:** Jede Änderung (Material, Werkzeug, Aufgaben, Rapporte …) wird im Hintergrund ins Team
  hochgeladen; beim Öffnen der Baustelle holt die App den neuesten Stand. Haben zwei gleichzeitig geändert, fragt
  die App, welcher Stand gilt – überschrieben wird nie ohne Nachfrage. Ohne Netz wird später nachgeholt.
- **Berichte ins Team (automatisch):** Bei Rapport, Dokumentation und Abnahme genügt **✅ Abschließen & ins Team** – auch
  ohne Unterschrift (der Beitrag zeigt dann „○ noch nicht unterschrieben“). Nach dem Unterschreiben geht der Bericht
  ebenfalls von selbst ins Team. Abschaltbar unter ⚙️ Einstellungen → „Berichte automatisch ins Team“; von Hand
  jederzeit über „📤 PDF senden“ → **👥 Ins Team**. Die PDF landet im
  Kanal „Allgemein“ unter *Dateien* in „Rapporte“, „Bautagebuch“ bzw. „Abnahmen“, dazu ein Beitrag im Kanal mit
  Link – sichtbar für alle am PC. Ohne Netz wartet der Bericht im Postausgang.
- Im Team liegen die App-Daten unter *Dateien → Materialliste* (`baustelle.json` und Fotos). Diese Dateien bitte nicht
  von Hand ändern.

### Microsoft Teams einrichten (einmalig, Admin von Microsoft 365)

Die App muss im Microsoft-365-Verzeichnis registriert werden (kostenlos). Die Menüs heißen je nach Stand leicht anders.

1. <https://entra.microsoft.com> öffnen → **Anwendungen → App-Registrierungen → Neue Registrierung**
   - Name: `Materialliste`
   - Unterstützte Kontotypen: **Nur Konten in diesem Organisationsverzeichnis**
   - Umleitungs-URI: Plattform **Öffentlicher Client/nativ (mobil und Desktop)**, Wert **`de.zimmerei.holzliste://auth`**
   - **Registrieren**
2. **API-Berechtigungen → Berechtigung hinzufügen → Microsoft Graph → Delegierte Berechtigungen**:
   `User.Read`, `Team.ReadBasic.All`, `Channel.ReadBasic.All`, `ChannelMessage.Send`, `Files.ReadWrite.All`, `offline_access`
   und für die **🔔 Glocke und das Widget** zusätzlich `Mail.Read` (E-Mails, E-Mail-Erwähnungen), `ChannelMessage.Read.All`
   (Erwähnungen in Kanälen), `Chat.Read` (Erwähnungen in Chats), `Calendars.Read` (Termine) und `TeamMember.Read.All` (Aufgaben per @ zuweisen)
   → danach **Administratorzustimmung für „Firma“ erteilen**.
   (Wer schon angemeldet war: einmal in der App unter ⚙️ Einstellungen → 🔔 Glocke und Widget **neu anmelden**.
   Fehlt ein Recht, funktioniert alles andere weiter; die App fragt nur die Rechte der eingeschalteten Funktionen an.)
3. Auf der **Übersicht** stehen **Anwendungs-ID (Client-ID)** und **Verzeichnis-ID (Mandanten-ID)**. Beide in der App unter
   **👥 Meine Teams** eintragen, dann **Mit Microsoft anmelden**. (Die Client-ID ist kein Geheimnis; ein geheimer
   Schlüssel wird nicht gebraucht.)
4. Für die **PC-Version im Browser**: unter **Authentifizierung → Plattform hinzufügen → Single-Page-Anwendung** die Adresse
   **`https://p1sch.github.io/Public/`** eintragen.

Die App arbeitet nur im Namen des angemeldeten Benutzers: Sie sieht nur Teams, in denen er Mitglied ist.

## 📱 Widget „Termine & Erwähnungen“

Auf dem Startbildschirm des Handys lange auf eine freie Stelle drücken → **Widgets** → **Materialliste** → auf den
Startbildschirm ziehen. Das Widget zeigt die **nächsten Termine** aus dem Outlook-Kalender und alle **Erwähnungen mit
deinem Namen** (@Name) aus Teams-Kanälen, Teams-Chats und E-Mails, dazu neue Stände der Team-Baustellen.
Antippen öffnet Termin, Chat oder Mail in Teams/Outlook; **⟳** aktualisiert sofort, sonst alle 10 oder 15 Minuten im Hintergrund (Einstellung, Standard 15).
Was abgerufen wird, steht unter ⚙️ Einstellungen → 🔔 Glocke und Widget. Voraussetzung: mit Microsoft angemeldet und die
Rechte oben freigegeben.

**👁 Gesehen / ✓ Erledigt:** In der 🔔 Glocke wird gewischt: **nach rechts = ✓ Erledigt** (verschwindet; zurückholen: Glocke
→ ⋮ → „Erledigte wieder anzeigen“), **nach links = 👁 Gesehen** (wird ausgeblendet, oben bleibt der Zähler „👁 3 gesehen –
noch offen“; antippen klappt sie auf, dort nach links = wieder neu). Freigaben lassen sich nicht wegwischen: offene Anfragen
verschwinden, sobald entschieden ist, die Antwort auf die eigene Anfrage, sobald man sie angesehen hat. Im Widget bleiben
die zwei Knöpfe. **🔁 Erinnerungston:** Solange eine Meldung weder gesehen noch erledigt ist, klingelt das
Handy alle 15 oder 20 Minuten (Einstellung; Ton wählbar unter ⚙️ Einstellungen → 🔔 Glocke und Widget → 🎵 Ton).
In der Benachrichtigung setzt „👁 Alle gesehen“ alles auf einmal auf in Bearbeitung. Termine klingeln nicht.

## ⏱ „Stunden geschrieben?“

Montag bis Freitag um **17:30 Uhr** (Uhrzeit unter ⚙️ Einstellungen → Stunden änderbar) erinnert das Handy – aber nur, wenn
etwas fehlt: **noch eingestempelt** („Feierabend? Antippen zum Ausstempeln“) oder **heute noch nichts eingetragen**.
Antippen öffnet die Zeiterfassung. Ersetzt den früheren Pausen-Hinweis.

## 👤 Aufgaben zuweisen

Bei einer Team-Baustelle in der Aufgabe **@** tippen (oder „👤 Zuweisen …“) und Kollegen aus dem Team ankreuzen. Die
Person bekommt im Kanal der Baustelle eine echte **Teams-Erwähnung** („@Tim – ✅ neue Aufgabe für dich: …“) – also eine
Teams-Benachrichtigung, und in der App Glocke, Widget und Erinnerungston. In der Liste steht „👤 für dich“ bzw. der Name.
Ohne Netz wartet die Nachricht und geht beim nächsten Abgleich raus.

## Neu im ersten Update

- **📋 Nachricht als Aufgabe:** Kommt ein Auftrag per Nachricht statt als Aufgabe, macht man daraus mit einem Tipp eine
  Aufgabe: in der 🔔 Glocke bei Erwähnungen und E-Mails der Knopf **„📋 Als Aufgabe“** (oder Karte lange drücken), im
  💬 Chat Sprechblase lange drücken → **„📋 Als Aufgabe übernehmen“**. Text ist vorbefüllt, die passende Baustelle (zum Team
  der Nachricht, sonst die zuletzt benutzte) vorausgewählt, „Für: mich“ (änderbar), Info „von … · Datum · aus Teams-Chat/E-Mail“.
  Die Aufgabe steht unter „📨 Aus Nachrichten“ und hat einen Link **„💬 Nachricht öffnen“** zurück zur Original-Nachricht;
  die Glocke-Meldung wird dabei (abwählbar) als erledigt abgehakt.
- **💡 Vorschläge getrennt** (Vorschau): Beim Einlesen einer Arbeitsanweisung kommt nichts mehr direkt in Material oder
  Aufgaben und es gibt keine Häkchen-Liste mehr. Alles liegt unter „💡 Vorschläge“ (schmale Leiste oben im Material bzw. in
  den Aufgaben, und in der Arbeitsanweisungs-Kachel). Wer mag, hakt an und übernimmt; wer nicht, muss nichts aufräumen.
  Abschaltbar in den Einstellungen („Arbeitsanweisung: Vorschläge getrennt“).
- **🧹 Baustelle: nur Genutztes groß** (Vorschau): Leere Bereiche (Material, Werkzeug, Rapport …) stehen klein unter
  „Weitere Bereiche“ und werden zur großen Kachel, sobald etwas drin ist. Sind alle Aufgaben erledigt, wandern sie mit
  ☑️ „alle erledigt“ wieder klein nach unten. Auf einer frischen Baustelle: „Loslegen – was
  brauchst du?“. Abschaltbar in den Einstellungen (Startseite → „Baustelle: nur Genutztes groß“).
- **📄 Arbeitsanweisung in der App** (Vorschau): Antippen der Kachel zeigt die PDF direkt in der App, Seite für Seite auf
  Bildschirmbreite zum Scrollen; „🔍 Größer“ verdoppelt die Größe (dann auch seitlich schieben). Oben die Knöpfe für die
  💡 Vorschläge, „Weitere PDF“ und „In PDF-App“.
- **📝 Notiz oben** (Vorschau): Die Notiz steht direkt unter der Arbeitsanweisung über die ganze Breite, gut lesbar bis zu
  4 Zeilen; Material rückt dafür nach unten. Ist sie leer, steht dort ein schmales Feld „📝 Notiz – antippen zum Schreiben“.
- **✍ Stunden nach Feierabend** (Vorschau): Statt live Kommen/Gehen zu stempeln, trägt man abends die Stunden in einem
  Rutsch ein (Tag, Kommen, Gehen, Pause, Baustelle, Tätigkeit) – Beginn und Ende sind vorausgewählt (⚙️ Einstellungen →
  Stunden → „Vorauswahl Beginn/Ende/Pause“, Standard 7:00–16:00 und 0:30 h); die Pause wählt man wie die Zeiten mit der Uhr.
  **🔨 Tätigkeit** aus einer Liste mit Suche: oben die 4 zuletzt benutzten, darunter alle (A–Z). Was fehlt, oben eintippen →
  „＋ hinzufügen“. Die Liste ist **eine gemeinsame Firmenliste**: Sie liegt im Team „Mitarbeiter“ (Dateien → General →
  `Materialliste/Taetigkeiten.json`), was einer hinzufügt, haben alle; lange drücken = für alle entfernen. Ohne Netz wird
  die Änderung vorgemerkt und später hochgeladen.
  Die Stunden-Kachel auf der Baustelle öffnet gleich das Eintragen und bleibt klein unter „Weitere Bereiche“. Die
  Feierabend-Erinnerung öffnet ebenfalls direkt das Eintragen. Wer die Stoppuhr will: Einstellungen → Stunden → „▶ Stoppuhr“.
- **📷 Fotoknopf** (Vorschau): Oben rechts auf der Baustellen-Seite. **Erster Tipp: „📷 Fotos der Baustelle“** – alle Fotos aus
  dem Team nach Tagen; antippen = auswählen, lange drücken = groß. Mit Auswahl unten **⬇ Speichern** (in die Galerie,
  Ordner „Materialliste“), **💬 Senden** (ein Foto in den Team-Chat der Baustelle, mit „@“ für eine Frage an jemanden) und
  **🗑 Löschen** (auch im Team, für alle). **Zweiter Tipp** (oben rechts an derselben Stelle) oder „📷 Foto aufnehmen“:
  Kamera; danach geht es zurück zu den Fotos. Die Kamera speichert jedes Foto verkleinert
  (1600 px) ins Team der Baustelle nach `Materialliste/Fotos/JJJJ-MM-TT/`. Nach dem Foto geht die Kamera gleich wieder
  auf, „Zurück“ beendet. Ohne Netz warten die Fotos auf dem Handy und gehen später automatisch hoch.
  Im Rapport und in der Doku holt **„👥 Aus Baustellen-Fotos“** sie wieder: Vorschaubilder nach Tagen (neueste zuerst),
  antippen = auswählen, lange drücken = groß ansehen, dann „✓ n Fotos übernehmen“. Noch wartende Fotos (⏳) sind auch dabei.
- **Farben** (Vorschau): Aufbau wie bisher, aber Hintergrund, Karten und Felder in hellem Grau statt Weiß;
  normale Schrift etwas kräftiger („medium“), Grau-Text dunkler – besser lesbar, auch draußen.
- **📄 Arbeitsanweisung fürs ganze Team** (Vorschau): Einer liest die AW ein, alle haben sie. Bei einer Team-Baustelle
  geht die PDF (vom Handy eingelesen) ins Team nach `Materialliste/Arbeitsanweisung/`; kam sie schon aus den Team-Dateien,
  merkt sich die App nur diese Datei. Die Kollegen bekommen die PDF beim Öffnen der Baustelle automatisch aufs Handy
  (danach auch ohne Netz) bzw. spätestens beim Antippen von „Arbeitsanweisung“. Liest jemand eine neue AW ein, holen sich
  alle anderen die neue. Oben in der Ansicht steht dann „👥 im Team“.
- **📍 Objektadresse → Google Maps:** oben links auf der Baustellen-Seite. Die Adresse liest die App aus dem Teamnamen
  („25-00661 - BV Ahornstr. 11 Eichenau …“ → „Ahornstr. 11 Eichenau“); in den Kopfdaten kann man sie von Hand eintragen
  (geht vor und wird ans Team mitgegeben). Ohne erkennbare Adresse kein Knopf.
- **👍 Reaktionen aus Teams im Chat:** Unter jeder Sprechblase steht, wer wie reagiert hat („👍 Leopold Göring, Max Polier ·
  ❤️ Chef“, ab 3 Namen „👍 Leopold Göring +2“, eigene als „Du“). Antippen zeigt alle Namen. Namen kommen aus den
  Team-Mitgliedern; unbekannte heißen „Jemand“. Neue Reaktionen erscheinen beim nächsten Abruf. Reagieren selbst geht in Teams.
- **💬 Team-Chat auf der Baustelle:** oben auf der Baustellen-Seite. Der Chat öffnet immer im Kanal des Baustellen-Teams; oben
  schaltet man zwischen **👥 Team-Chat** und **🏢 Alle** (Firmen-Chat aus den Einstellungen) um.
- **🔍 Suche, ⇅ Sortieren, ⭐ Favoriten** auf der Startseite und in „Meine Teams“. Stern antippen = oben anpinnen.
- **„bearbeitet 12.12.26 FP“:** unter jedem Material, Werkzeug, jeder Aufgabe und jedem Bericht steht, wer zuletzt geändert hat.
  Änderungen anderer seit dem letzten Ansehen sind **orange „● neu“** markiert, die Kacheln der Baustelle zeigen „● 2 neu von MM“.
- **🔔 Glocke:** Gesehen/Erledigt-Knöpfe und Erinnerungston nur noch bei **Erwähnungen**; Änderungen und Mails werden nur angezeigt.
- **📄 Arbeitsanweisung aus Teams:** Bei Team-Baustellen öffnet „PDF einlesen“ die **Dateien des Teams** (Ordner durchblättern,
  PDF antippen). „📱 Vom Handy“ gibt es nur noch als Ausweichknopf, z. B. ohne Netz.

## 🟠 Freigaben und 📎 Anhänge im Chat

- **📎 links neben der Eingabe:** 📷 Foto aufnehmen · 🖼 Bild aus der Galerie · 📄 Datei · 🟠 Freigabe anfragen · 📋 Archiv.
  Fotos werden verkleinert, Dateien landen im Team unter *Dateien → (Kanal) → Chat-Anhänge* und erscheinen im Chat (und in
  Teams) als antippbarer Anhang.
- **🟠 Freigabe anfragen:** Worum geht es? Wer entscheidet? → die Person bekommt eine **Benachrichtigung** (einmal mit Ton beim
  Eingang, Erinnerung alle 10 Minuten, solange offen; mit „✅ Ja“ / „❌ Nein“ direkt in der Benachrichtigung) und im Chat eine Karte mit
  **✅ Ja · ❌ Nein · ✏️ Angepasst · 📞 Anrufen**. Die Entscheidung geht als Antwort mit @Erwähnung zurück – der Anfragende wird
  benachrichtigt. Bei „Anrufen“ öffnet sich das Telefon mit der Nummer des Anfragenden; die eigene Nummer steht in
  ⚙️ Einstellungen → „📞 Meine Telefonnummer“.
- **📋 Archiv:** jede Freigabe mit Verlauf (wer, wann, was, Kommentar) – auf dem Handy (⚙️ Einstellungen oder Chat ⋮ →
  „Freigaben-Archiv“) und als Protokoll im Team unter *Dateien → Freigaben* (SharePoint hebt jede Version auf).
- **Startseite:** unten der große grüne **💬 Chat**-Knopf (mit Zahl neuer Nachrichten), „＋ Baustelle“ oben in der Knopfreihe.

## 💬 Firmen-Chat (wie eine WhatsApp-Gruppe)

Auf der Startseite **💬 Chat** antippen: ein gemeinsamer Chat für alle Mitarbeiter – eigene Nachrichten grün rechts,
die der anderen links mit Name und Uhrzeit. Mit **@** jemanden erwähnen (Vorschläge erscheinen beim Tippen),
lange auf eine Nachricht drücken zum **Antworten** oder Kopieren. Neue Nachrichten kommen alle paar Sekunden,
solange der Chat offen ist; der Chat-Knopf zeigt die Zahl der ungelesenen Nachrichten.

Im Hintergrund ist der Chat ein **Kanal in Microsoft Teams** (kein eigener Server, alles bleibt in Microsoft 365,
keine zusätzlichen Rechte nötig). Der Chat läuft **fest im Team „Mitarbeiter“, Kanal „General“** (Allgemein) – die App
richtet ihn beim ersten Öffnen selbst ein, eine Auswahl gibt es nicht mehr. Wer nicht Mitglied im Team „Mitarbeiter“ ist,
sieht einen Hinweis.
Wer nur Teams benutzt, schreibt im selben Kanal mit. **@Erwähnungen im Chat sind echte Teams-Erwähnungen** –
sie erscheinen in der 🔔 Glocke, im 📱 Widget und auch in der Teams-App wie jede andere Erwähnung.

## 💻 PC-Version im Browser

**https://p1sch.github.io/Public/** – dieselben Baustellen aus Microsoft Teams am PC (Code in `docs/` im Repository-Hauptordner):
Übersicht mit Summen und offenen Mängeln, Materialliste (Rechnung genau wie in der App) **bearbeiten** – Balken, Latten,
Platten (Plattenanzahl wird berechnet), Material mit Packungen, Preise, Überschriften; ändern, löschen, verschieben –
mit Export für Excel (CSV),
Aufgaben anlegen/abhaken/löschen, Werkzeug abhaken, alle Rapporte, Bautagebuch-Einträge und Abnahmen mit Fotos,
Unterschriften und Link zur PDF im Team, Mängel abhaken, Notiz, Drucken. Änderungen sind sofort auf den Handys
(beim nächsten Öffnen der Baustelle). Speichert gleichzeitig ein Handy, lädt die Web-App den neuen Stand und wendet die
eigene Änderung erneut an – es geht nichts verloren.

**Ohne Microsoft:** Startseite → „💻 Ohne Microsoft – auf diesem PC“. Die Baustellen liegen dann im Browser dieses PCs.
Austausch mit dem Handy per Datei: in der App Baustelle → Menü ⋮ → **„📤 Baustelle als Datei senden (für den PC)“**
(z. B. per E-Mail an sich selbst), am PC **„📂 Datei vom Handy öffnen“**; zurück mit **„⬇ Datei speichern“** und in der App
Startseite → Menü ⋮ → **„📥 Baustelle aus Datei laden“**. Fotos und Unterschriften bleiben auf dem Handy.

**Mit Microsoft Teams** – einmal einrichten: Seite öffnen, Client-ID eintragen (oder Link `https://p1sch.github.io/Public/?client=<Client-ID>&mandant=<Verzeichnis-ID>`
verschicken), anmelden. Voraussetzung: Schritt 4 der Teams-Einrichtung oben und GitHub Pages ist eingeschaltet
(Repository → Settings → Pages → „Deploy from a branch“, Ordner `/docs`).

Test im Browser gegen ein nachgebautes Microsoft 365: `node web-test/webtest.js` (nach `gradle testDebugUnitTest`, braucht Playwright).

## Installation

Die APK wird automatisch per GitHub Actions gebaut (`.github/workflows/holzliste-android.yml`)
und als Release „Materialliste App 2.0.x“ veröffentlicht:

1. Am Handy die Release-Seite des Repositorys öffnen und `Materialliste.apk` herunterladen
2. Datei öffnen, ggf. „Installation aus unbekannten Quellen“ erlauben
3. Die App installiert sich **über die alte Holzliste** – alle Listen und Kataloge bleiben erhalten

Mindestens Android 8.0.

## Selbst bauen

```
cd zimmerer-holzliste
gradle assembleRelease      # benötigt Android SDK (ANDROID_HOME) und JDK 17
gradle testReleaseUnitTest  # Tests + Screenshots nach app/build/screenshots
```

Die App kommt ohne externe Bibliotheken aus; die .xlsx-Datei wird von `XlsxWriter.java` selbst erzeugt.
Paket- und Klassennamen (`de.zimmerei.holzliste`) sind bewusst geblieben, damit Updates über die alte Version funktionieren.
Hinweis: `app/holzliste.keystore` ist ein bewusst mitgelieferter Signaturschlüssel nur für diese private
App (damit Updates ohne Deinstallation funktionieren) – für den Play Store einen eigenen, geheimen Schlüssel verwenden.
