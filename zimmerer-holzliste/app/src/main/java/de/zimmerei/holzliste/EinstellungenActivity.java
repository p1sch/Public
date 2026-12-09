package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** ⚙️ Einstellungen: Allgemein, Startseite, Microsoft Teams, Eingabe, Stunden, Excel, Daten, Über. */
public class EinstellungenActivity extends Activity {

    static final int REQ_SICHERUNG_SPEICHERN = 91, REQ_SICHERUNG_LADEN = 92, REQ_TON = 93, REQ_LOGO = 94;
    private android.widget.ImageView logoVorschau;

    /** 🏢 Briefkopf: einmal einrichten, gilt für Rapport, Bautagebuch, Abnahme und Excel. */
    void briefkopfDialog() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        b.setPadding(p, Ui.dp(this, 8), p, 0);
        b.addView(Ui.text(this, "Firmenname", 12, Ui.GRAU, false));
        android.widget.EditText name = new android.widget.EditText(this);
        name.setText(Einstellungen.firma(this));
        name.setHint("z. B. Zimmerei Muster GmbH");
        name.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        b.addView(name);
        b.addView(Ui.text(this, "Anschrift, Telefon, E-Mail (eine Angabe pro Zeile)", 12, Ui.GRAU, false));
        android.widget.EditText adr = new android.widget.EditText(this);
        adr.setText(RapportDateien.firmaAdresse(this));
        adr.setHint("Straße 1\n12345 Ort\nTel. 0123 456789");
        adr.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        adr.setMinLines(3);
        b.addView(adr);
        b.addView(Ui.text(this, "Logo (oben rechts auf den PDFs)", 12, Ui.GRAU, false));
        logoVorschau = new android.widget.ImageView(this);
        logoVorschau.setAdjustViewBounds(true);
        logoVorschau.setMaxHeight(Ui.dp(this, 80));
        android.graphics.Bitmap lg = RapportDateien.bild(RapportDateien.logo(this), 600);
        if (lg != null) logoVorschau.setImageBitmap(lg);
        b.addView(logoVorschau);
        LinearLayout r = new LinearLayout(this);
        android.widget.Button waehlen = new android.widget.Button(this);
        waehlen.setText("🖼 Logo wählen …");
        waehlen.setAllCaps(false);
        waehlen.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(Intent.createChooser(i, "Logo auswählen"), REQ_LOGO); }
            catch (Exception e) { Toast.makeText(this, "Keine passende App gefunden", Toast.LENGTH_SHORT).show(); }
        });
        android.widget.Button weg = new android.widget.Button(this);
        weg.setText("✕ Entfernen");
        weg.setAllCaps(false);
        weg.setOnClickListener(v -> { RapportDateien.logo(this).delete(); logoVorschau.setImageDrawable(null); });
        r.addView(waehlen, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(weg, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        b.addView(r);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(b);
        new AlertDialog.Builder(this).setTitle("🏢 Firma & Briefkopf").setView(sv)
                .setPositiveButton("Speichern", (d, w) -> {
                    String n = name.getText().toString().trim();
                    RapportDateien.setFirma(this, n, adr.getText().toString().trim());
                    Einstellungen.setze(this, Einstellungen.FIRMA, n); // Excel nimmt denselben Namen
                    aufbauen();
                })
                .setNegativeButton("Abbrechen", null)
                .setOnDismissListener(d -> logoVorschau = null).show();
    }
    static final String RELEASES = "https://github.com/p1sch/Public/releases";

    private LinearLayout inhalt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle("⚙️ Einstellungen");
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.HINTERGRUND);
        inhalt = new LinearLayout(this);
        inhalt.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 12);
        inhalt.setPadding(p, p / 2, p, Ui.dp(this, 32));
        sv.addView(inhalt);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        aufbauen();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    private String tonName() {
        String t = Einstellungen.erinnerungTon(this);
        if (t.isEmpty()) return "Standard-Benachrichtigungston";
        try {
            android.media.Ringtone r = android.media.RingtoneManager.getRingtone(this, Uri.parse(t));
            return r == null ? "Eigener Ton" : r.getTitle(this);
        } catch (Exception e) {
            return "Eigener Ton";
        }
    }

    // ================================================================ Aufbau

    private void aufbauen() {
        inhalt.removeAllViews();

        LinearLayout k = karte("👤  Allgemein");
        textZeile(k, "Dein Name", "Wird als Bearbeiter in neue Baustellen und Listen eingetragen", Einstellungen.BEARBEITER, "z. B. Florian");

        textZeile(k, "📞 Meine Telefonnummer", "Für Rückrufe bei Freigaben („Anrufen“)", Einstellungen.TELEFON, "z. B. 0171 2345678");

        k = karte("🏢  Firma & Briefkopf");
        String fn = Einstellungen.firma(this);
        zeile(k, "Firmenname, Anschrift, Logo", fn.isEmpty() ? "Noch nicht eingetragen – steht oben auf Rapport, Bautagebuch, Abnahme und in der Excel-Liste"
                : fn + (RapportDateien.logo(this).exists() ? " · mit Logo" : "") + " – für alle PDFs und die Excel-Liste", v -> briefkopfDialog());

        k = karte("🏠  Startseite");
        schalter(k, "⏱ Stunden-Knopf zeigen", null, Einstellungen.START_STUNDEN, true);
        schalter(k, "👥 Teams-Knopf zeigen", null, Einstellungen.START_TEAMS, true);
        schalter(k, "📧 Outlook-Knopf zeigen", "Öffnet die Outlook-App", Einstellungen.START_OUTLOOK, true);
        schalter(k, "💬 Chat-Knopf zeigen", "Großer grüner Knopf unten (Firmen-Chat), „＋ Baustelle“ wandert nach oben. Aus: unten wieder „＋ Neue Baustelle“", Einstellungen.START_CHAT, true);
        schalter(k, "🧹 Baustelle: nur Genutztes groß", "Leere Bereiche (Material, Werkzeug, Rapport …) stehen klein unten unter „Weitere Bereiche“ und werden groß, sobald etwas drin ist. Aus: immer alle Kacheln groß",
                Einstellungen.KOMPAKT, true);
        schalter(k, "💡 Arbeitsanweisung: Vorschläge getrennt", "Beim Einlesen kommt nichts direkt in Material oder Aufgaben – alles liegt unter „💡 Vorschläge“ zum Aussuchen. Aus: wie früher Auswahl mit Häkchen beim Einlesen",
                Einstellungen.VORSCHLAEGE_GETRENNT, true);
        String sort = Einstellungen.sortierung(this);
        String[] sortNamen = {"Zuletzt geändert zuerst", "Nach Name (A–Z)", "Nach Datum (neueste zuerst)"};
        String[] sortWerte = {Einstellungen.SORT_GEAENDERT, Einstellungen.SORT_NAME, Einstellungen.SORT_DATUM};
        int si = 0;
        for (int i = 0; i < sortWerte.length; i++) if (sortWerte[i].equals(sort)) si = i;
        zeile(k, "Baustellen sortieren", sortNamen[si], v -> new AlertDialog.Builder(this).setTitle("Baustellen sortieren")
                .setItems(sortNamen, (d, w) -> { Einstellungen.setze(this, Einstellungen.SORTIERUNG, sortWerte[w]); aufbauen(); }).show());

        k = karte("👥  Microsoft Teams");
        String status = !TeamsKonto.eingerichtet(this) ? "Noch nicht eingerichtet"
                : TeamsKonto.angemeldet(this) ? "✓ Angemeldet" + (TeamsKonto.name(this).isEmpty() ? "" : " als " + TeamsKonto.name(this))
                : "Eingerichtet, nicht angemeldet";
        zeile(k, TeamsKonto.angemeldet(this) ? "Meine Teams öffnen" : "Verbinden / einrichten", status,
                v -> startActivity(new Intent(this, TeamsActivity.class)));
        if (TeamsKonto.angemeldet(this)) zeile(k, "Abmelden", "Die Baustellen bleiben auf dem Handy", v ->
                new AlertDialog.Builder(this).setTitle("Bei Microsoft abmelden?")
                        .setMessage("Die Baustellen bleiben auf dem Handy. Der Abgleich mit den Teams pausiert, bis du dich wieder anmeldest.")
                        .setPositiveButton("Abmelden", (d, w) -> { TeamsKonto.abmelden(this); aufbauen(); })
                        .setNegativeButton("Abbrechen", null).show());
        zeile(k, "💬 Firmen-Chat", "Fest im Team „" + Chat.FEST_TEAM + "“ › General"
                + (Chat.festEingerichtet(this) ? " ✓" : " – wird beim ersten Öffnen eingerichtet"), v -> {
            if (!TeamsKonto.angemeldet(this)) { startActivity(new Intent(this, TeamsActivity.class)); return; }
            startActivity(new Intent(this, ChatActivity.class));
        });
        Graph.Person fa = Einstellungen.freigabeAn(this);
        zeile(k, "🟠 Freigaben gehen an", fa == null ? "Wird bei der ersten Anfrage gewählt" : fa.name + " (antippen zum Zurücksetzen)", v -> {
            Einstellungen.setzeFreigabeAn(this, null);
            aufbauen();
        });
        zeile(k, "📋 Freigaben-Archiv", "Alle Anfragen mit Entscheidung und Verlauf", v -> startActivity(new Intent(this, FreigabenActivity.class)));
        schalter(k, "Automatisch abgleichen", "Änderungen gehen im Hintergrund ins Team. Aus: nur über ⟳ in der Baustelle",
                Einstellungen.TEAMS_AUTO, true);
        schalter(k, "Berichte automatisch ins Team", "Beim Speichern und nach dem Unterschreiben: PDF in die Team-Dateien und ein Beitrag im Kanal – auch ohne Unterschrift",
                Einstellungen.TEAMS_BERICHTE_AUTO, true);

        k = karte("🔔  Glocke und Widget");
        schalter(k, "Glocke auf der Startseite", "Zeigt die Zahl neuer Meldungen oben rechts", Einstellungen.GLOCKE, true);
        schalter(k, "📋 Neuer Stand in Team-Baustellen", "Wenn jemand anders im Team gespeichert hat", Einstellungen.GLOCKE_AENDERUNGEN, true);
        schalter(k, "💬 Erwähnungen in Teams", "Beiträge mit deinem @Namen im Firmen-Chat und in den Kanälen deiner Baustellen", Einstellungen.GLOCKE_ERWAEHNUNGEN, true);
        schalter(k, "💬 Auch in allen anderen Teams", "Nicht nur in den Kanälen der Baustellen-Teams", Einstellungen.GLOCKE_ALLE_TEAMS, true);
        schalter(k, "💬 Erwähnungen in Teams-Chats", "Einzel- und Gruppenchats", Einstellungen.GLOCKE_CHATS, true);
        schalter(k, "📧 E-Mails mit @Erwähnung", null, Einstellungen.GLOCKE_MAIL_ERW, true);
        schalter(k, "📧 Ungelesene Outlook-E-Mails", null, Einstellungen.GLOCKE_MAILS, true);
        schalter(k, "📅 Termine aus dem Outlook-Kalender", "Die nächsten 7 Tage – auch im Widget", Einstellungen.GLOCKE_TERMINE, true);
        int takt = Einstellungen.widgetTakt(this);
        zeile(k, "📱 Widget aktualisieren", "alle " + takt + " Minuten (Android kann bei Energiesparen verzögern)", v ->
                new AlertDialog.Builder(this).setTitle("Widget aktualisieren")
                        .setSingleChoiceItems(new String[]{"alle 10 Minuten", "alle 15 Minuten"}, takt == 10 ? 0 : 1, (d, w) -> {
                            Einstellungen.setzeWidgetTakt(this, w == 0 ? 10 : 15);
                            WidgetJob.naechsten(this);
                            d.dismiss();
                            aufbauen();
                        }).setNegativeButton("Abbrechen", null).show());
        schalter(k, "🔁 Erinnerungston bei offenen Meldungen", "Klingelt, bis eine Meldung „👁 gesehen“ oder „✓ erledigt“ ist",
                Einstellungen.ERINNERUNG, true);
        int et = Einstellungen.erinnerungTakt(this);
        zeile(k, "⏰ Erinnern", "alle " + et + " Minuten", v ->
                new AlertDialog.Builder(this).setTitle("Erinnern")
                        .setSingleChoiceItems(new String[]{"alle 15 Minuten", "alle 20 Minuten"}, et == 15 ? 0 : 1, (d, w) -> {
                            Einstellungen.setzeErinnerungTakt(this, w == 0 ? 15 : 20);
                            WidgetJob.naechsten(this);
                            d.dismiss();
                            aufbauen();
                        }).setNegativeButton("Abbrechen", null).show());
        zeile(k, "🎵 Ton", tonName(), v -> {
            Intent i = new Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER);
            i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION);
            i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "Erinnerungston");
            i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
            i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
            String t = Einstellungen.erinnerungTon(this);
            i.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                    t.isEmpty() ? android.provider.Settings.System.DEFAULT_NOTIFICATION_URI : Uri.parse(t));
            try { startActivityForResult(i, REQ_TON); } catch (Exception e) { Toast.makeText(this, "Keine Ton-Auswahl auf diesem Handy", Toast.LENGTH_SHORT).show(); }
        });
        if (TeamsKonto.angemeldet(this) && !TeamsKonto.glockeErlaubt(this))
            zeile(k, "⚠ Für Erwähnungen, E-Mails und Termine neu anmelden", "Einmalig – die App fragt dabei die zusätzlichen Rechte an ("
                    + android.text.TextUtils.join(", ", TeamsKonto.fehlendeScopes(this)) + "; der Admin muss sie freigegeben haben)", v -> {
                TeamsKonto.abmelden(this);
                startActivity(new Intent(this, TeamsActivity.class));
            });

        k = karte("📦  Eingabe");
        zahlZeile(k, "Verschnitt für Platten", "Vorschlag bei neuen Platten", Einstellungen.VS_PLATTE, Einstellungen.verschnittPlatte(this), "%");
        zahlZeile(k, "Reserve für Material", "Vorschlag bei neuem Material", Einstellungen.RESERVE_MATERIAL, Einstellungen.reserveMaterial(this), "%");
        TextView hin = Ui.text(this, "Nacheinander hinzufügen – nach dem Speichern öffnet sich gleich die nächste Eingabe:", 13, Ui.GRAU, false);
        hin.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        k.addView(hin);
        schalter(k, "📦 Material", null, Einstellungen.WEITER_MATERIAL, false);
        schalter(k, "🔧 Werkzeug", null, Einstellungen.WEITER_WERKZEUG, true);
        schalter(k, "✅ Aufgaben", null, Einstellungen.WEITER_AUFGABEN, true);

        k = karte("⏱  Stunden");
        zeile(k, "Soll-Stunden pro Woche", Fmt.num(Zeiten.sollWoche(this)) + " h (0 = keine Soll-Anzeige)", v -> zahlDialog("Soll-Stunden pro Woche",
                Zeiten.sollWoche(this), "h", x -> { Zeiten.setSollWoche(this, x); aufbauen(); }));
        uhrzeit(k, "Vorauswahl Beginn", "beim Stunden-Eintragen", Einstellungen.ZEIT_VON, Einstellungen.zeitVon(this));
        uhrzeit(k, "Vorauswahl Ende", "beim Stunden-Eintragen", Einstellungen.ZEIT_BIS, Einstellungen.zeitBis(this));
        int pz = Einstellungen.zeitPause(this);
        zeile(k, "Vorauswahl Pause", Zeiten.hMin(pz) + " – beim Stunden-Eintragen", v ->
                new android.app.TimePickerDialog(this, (tp, h, m) -> {
                    Einstellungen.setzeZeit(this, Einstellungen.ZEIT_PAUSE, h * 60 + m);
                    aufbauen();
                }, pz / 60, pz % 60, true).show());
        schalter(k, "▶ Stoppuhr (Kommen / Gehen live)", "Ein: beim Kommen und Gehen stempeln. Aus: nach Feierabend die Stunden in einem Rutsch eintragen",
                Einstellungen.STOPPUHR, false);
        schalter(k, "⏱ „Stunden geschrieben?“", "Mo–Fr nach Feierabend erinnern – nur wenn noch eingestempelt oder nichts eingetragen",
                Einstellungen.STUNDEN_ERINNERUNG, true);
        int sz = Einstellungen.stundenErinnerungZeit(this);
        zeile(k, "Uhrzeit der Erinnerung", String.format(java.util.Locale.GERMANY, "%02d:%02d Uhr", sz / 60, sz % 60), v ->
                new android.app.TimePickerDialog(this, (tp, h, m) -> {
                    Einstellungen.setzeStundenErinnerungZeit(this, h * 60 + m);
                    StundenErinnerung.planen(this);
                    aufbauen();
                }, sz / 60, sz % 60, true).show());

        k = karte("📊  Excel");
        schalter(k, "Preise in die Excel-Liste", "Aus: Preise und Beträge bleiben in der Datei leer (z. B. für den Kunden)",
                Einstellungen.EXCEL_PREISE, true);

        k = karte("💾  Daten");
        zeile(k, "Artikellisten verwalten", "Inventar- und Händlerlisten (Excel / DATANORM)", v -> KatalogAuswahl.verwalten(this));
        zeile(k, "Baustelle aus Datei laden", "z. B. vom PC oder von einem Kollegen", v -> DateiAustausch.dateiWaehlen(this));
        zeile(k, "Sicherung speichern", "Alle Baustellen in eine Datei (z. B. Google Drive)", v -> sicherungSpeichern());
        zeile(k, "Sicherung laden", "Baustellen aus einer Sicherung zurückholen", v -> sicherungLaden());

        k = karte("ℹ️  Über die App");
        zeile(k, "Version", version(), null);
        zeile(k, "Neueste Version herunterladen", "Öffnet die Download-Seite", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES))); }
            catch (Exception e) { Toast.makeText(this, RELEASES, Toast.LENGTH_LONG).show(); }
        });
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    // ================================================================ Bausteine

    private LinearLayout karte(String titel) {
        TextView t = Ui.text(this, titel, 15, Ui.PRIMAER, true);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 18), 0, Ui.dp(this, 6));
        inhalt.addView(t);
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        k.setPadding(p, Ui.dp(this, 4), p, Ui.dp(this, 4));
        k.setBackground(Ui.rounded(Ui.WEISS, Ui.LINIE, Ui.dp(this, 12), 1));
        inhalt.addView(k, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return k;
    }

    private LinearLayout zeileBasis(LinearLayout k, String titel, String unter) {
        if (k.getChildCount() > 0) {
            View linie = new View(this);
            linie.setBackgroundColor(Ui.LINIE);
            k.addView(linie, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        }
        LinearLayout z = new LinearLayout(this);
        z.setOrientation(LinearLayout.HORIZONTAL);
        z.setGravity(Gravity.CENTER_VERTICAL);
        z.setMinimumHeight(Ui.dp(this, 56));
        z.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(Ui.text(this, titel, 17, Ui.TEXT, false));
        if (unter != null && !unter.isEmpty()) txt.addView(Ui.text(this, unter, 13, Ui.GRAU, false));
        z.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        k.addView(z);
        return z;
    }

    private void zeile(LinearLayout k, String titel, String unter, View.OnClickListener klick) {
        LinearLayout z = zeileBasis(k, titel, unter);
        if (klick != null) {
            z.setBackground(Ui.touchBg(Ui.WEISS));
            z.setOnClickListener(klick);
            z.addView(Ui.text(this, "›", 24, Ui.GRAU, false));
        }
    }

    private void schalter(LinearLayout k, String titel, String unter, String key, boolean std) {
        LinearLayout z = zeileBasis(k, titel, unter);
        Switch sw = new Switch(this);
        sw.setChecked(Einstellungen.prefs(this).getBoolean(key, std));
        sw.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Ui.AKZENT, 0xFFF1F1F1}));
        sw.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0x99E67E22, 0xFFB0B8C0}));
        sw.setOnCheckedChangeListener((b, an) -> Einstellungen.setze(this, key, an));
        z.setOnClickListener(v -> sw.toggle());
        z.addView(sw);
    }

    private void textZeile(LinearLayout k, String titel, String unter, String key, String hinweis) {
        String wert = Einstellungen.prefs(this).getString(key, "");
        zeile(k, titel, wert.isEmpty() ? unter : wert, v -> {
            EditText e = new EditText(this);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            e.setText(wert);
            e.setHint(hinweis);
            e.setSelectAllOnFocus(true);
            LinearLayout box = new LinearLayout(this);
            int p = Ui.dp(this, 20);
            box.setPadding(p, Ui.dp(this, 8), p, 0);
            box.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            new AlertDialog.Builder(this).setTitle(titel).setMessage(unter).setView(box)
                    .setPositiveButton("Speichern", (d, w) -> { Einstellungen.setze(this, key, e.getText().toString()); aufbauen(); })
                    .setNegativeButton("Abbrechen", null).show();
        });
    }

    private void zahlZeile(LinearLayout k, String titel, String unter, String key, double wert, String einheit) {
        zeile(k, titel, Fmt.num(wert) + " " + einheit + " · " + unter, v -> zahlDialog(titel, wert, einheit, x -> {
            Einstellungen.setze(this, key, x);
            aufbauen();
        }));
    }

    interface ZahlFertig { void fertig(double wert); }

    private void zahlDialog(String titel, double wert, String einheit, ZahlFertig fertig) {
        EditText e = new EditText(this);
        Ui.decimalInput(e);
        e.setText(Fmt.num(wert));
        e.setGravity(Gravity.END);
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 8), p, 0);
        box.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView u = Ui.text(this, " " + einheit, 18, Ui.GRAU, false);
        box.addView(u);
        new AlertDialog.Builder(this).setTitle(titel).setView(box)
                .setPositiveButton("Speichern", (d, w) -> {
                    Double x = Fmt.parse(e.getText().toString());
                    if (x == null || x < 0) { Toast.makeText(this, "Bitte eine Zahl eingeben", Toast.LENGTH_SHORT).show(); return; }
                    fertig.fertig(x);
                })
                .setNegativeButton("Abbrechen", null).show();
    }

    // ================================================================ Sicherung

    private void sicherungSpeichern() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "Materialliste-Sicherung_" + new SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).format(new Date()) + ".json");
        try { startActivityForResult(i, REQ_SICHERUNG_SPEICHERN); }
        catch (Exception e) { Toast.makeText(this, "Kein Datei-Dialog verfügbar", Toast.LENGTH_LONG).show(); }
    }

    private void sicherungLaden() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try { startActivityForResult(i, REQ_SICHERUNG_LADEN); }
        catch (Exception e) { Toast.makeText(this, "Kein Datei-Dialog verfügbar", Toast.LENGTH_LONG).show(); }
    }

    /** Alle Baustellen als JSON – dasselbe Format wie die Sicherung der Web-App. */
    static byte[] sicherung(Activity act) throws Exception {
        JSONArray a = new JSONArray();
        for (Holzliste h : Storage.alle(act)) a.put(h.toJson());
        JSONObject o = new JSONObject();
        o.put("app", "materialliste");
        o.put("version", 1);
        o.put("erstellt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date()));
        o.put("listen", a);
        return o.toString(1).getBytes(StandardCharsets.UTF_8);
    }

    /** Liest eine Sicherung (oder eine einzelne Baustelle) und speichert die Baustellen. @return {neu, ersetzt} */
    static int[] sicherungEinlesen(Activity act, String text) throws Exception {
        String t = text.trim();
        List<JSONObject> listen = new ArrayList<>();
        if (t.startsWith("[")) {
            JSONArray a = new JSONArray(t);
            for (int i = 0; i < a.length(); i++) listen.add(a.getJSONObject(i));
        } else {
            JSONObject o = new JSONObject(t);
            JSONArray a = o.optJSONArray("listen");
            if (a != null) for (int i = 0; i < a.length(); i++) listen.add(a.getJSONObject(i));
            else if (o.has("positionen")) listen.add(o);
        }
        if (listen.isEmpty()) throw new Exception("keine Baustellen in der Datei");
        int neu = 0, ersetzt = 0;
        for (JSONObject o : listen) {
            Holzliste h = Holzliste.fromJson(o);
            if (h.id == null || h.id.isEmpty()) h.id = null;
            if (h.id != null && Storage.laden(act, h.id) != null) ersetzt++; else neu++;
            Storage.speichern(act, h);
        }
        return new int[]{neu, ersetzt};
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (DateiAustausch.onActivityResult(this, req, res, data, h -> {
            Intent i = new Intent(this, BaustelleActivity.class);
            i.putExtra(BaustelleActivity.EXTRA_ID, h.id);
            startActivity(i);
        })) return;
        if (KatalogAuswahl.onActivityResult(this, req, res, data)) return;
        if (req == REQ_LOGO) {
            if (res != RESULT_OK || data == null || data.getData() == null) return;
            try {
                RapportDateien.logoSpeichern(this, data.getData());
                if (logoVorschau != null) logoVorschau.setImageBitmap(RapportDateien.bild(RapportDateien.logo(this), 600));
                Toast.makeText(this, "Logo übernommen", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Logo konnte nicht gelesen werden: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            aufbauen();
            return;
        }
        if (req == REQ_TON) {
            if (res != RESULT_OK || data == null) return;
            Uri u = data.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            boolean standard = u == null || u.equals(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI);
            Einstellungen.setze(this, Einstellungen.ERINNERUNG_TON, standard ? "" : u.toString());
            aufbauen();
            return;
        }
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (req == REQ_SICHERUNG_SPEICHERN) {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) throw new Exception("Datei kann nicht geschrieben werden");
                out.write(sicherung(this));
                Toast.makeText(this, "✓ Sicherung gespeichert (" + Storage.alle(this).size() + " Baustellen)", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Fehler: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else if (req == REQ_SICHERUNG_LADEN) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("Datei kann nicht geöffnet werden");
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                int[] r = sicherungEinlesen(this, bos.toString("UTF-8"));
                new AlertDialog.Builder(this).setTitle("✓ Sicherung geladen")
                        .setMessage(r[0] + " Baustellen neu, " + r[1] + " aktualisiert.")
                        .setPositiveButton("OK", null).show();
            } catch (Exception e) {
                new AlertDialog.Builder(this).setTitle("Datei nicht lesbar")
                        .setMessage("Das ist keine Sicherung der Materialliste (" + e.getMessage() + ").")
                        .setPositiveButton("OK", null).show();
            }
        }
    }

    /** Zeile mit Uhrzeit, antippen öffnet die Uhr. */
    private void uhrzeit(LinearLayout k, String titel, String info, String key, int min) {
        zeile(k, titel, String.format(java.util.Locale.GERMANY, "%02d:%02d Uhr – %s", min / 60, min % 60, info), v ->
                new android.app.TimePickerDialog(this, (tp, h, m) -> {
                    Einstellungen.setzeZeit(this, key, h * 60 + m);
                    aufbauen();
                }, min / 60, min % 60, true).show());
    }
}
