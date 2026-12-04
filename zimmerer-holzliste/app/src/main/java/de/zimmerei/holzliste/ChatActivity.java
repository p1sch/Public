package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 💬 Firmen-Chat wie eine WhatsApp-Gruppe – im Hintergrund ein Kanal in Microsoft Teams. */
public class ChatActivity extends Activity {

    static final String EXTRA_KANAL_WAEHLEN = "kanal_waehlen";
    static final long TAKT = 5000;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Chat.Nachricht> nachrichten = new ArrayList<>();
    private List<Graph.Person> personen = new ArrayList<>();
    /** ID → Name für die Reaktionen (Absender, Team-Mitglieder). */
    private java.util.Map<String, String> namen = new java.util.HashMap<>();
    /** Teams, deren Mitglieder (für Reaktions-Namen) in dieser Sitzung schon geladen wurden. */
    private final java.util.Set<String> mitgliederGeladen = new java.util.HashSet<>();
    private final List<Graph.Person> erwaehnt = new ArrayList<>();
    private ListView lv;
    private BaseAdapter adapter;
    private EditText eingabe;
    private TextView senden, leer, antwortLeiste;
    private LinearLayout vorschlaege;
    private HorizontalScrollView vorschlagLeiste;
    private Chat.Nachricht antwortAuf;
    private boolean laeuft, laedt;
    private String ich = "";

    /** Für Tests: Graph ersetzen. */
    static Graph testGraph;

    /** Aus einer Baustelle geöffnet: deren Team-Kanal (dann gibt es den Schalter Team-Chat / Alle). */
    static final String EXTRA_TEAM = "team", EXTRA_KANAL = "kanal", EXTRA_NAME = "name";
    private String teamT = "", kanalT = "", nameT = "";
    /** true = Team-Chat der Baustelle, false = Firmen-Chat (alle). */
    private boolean imTeam;
    private TextView knopfTeam, knopfAlle;

    /** Freigaben in diesem Kanal (nach ID), für die Karten in den Sprechblasen. */
    private java.util.Map<String, Freigabe> freigaben = new java.util.HashMap<>();
    private volatile java.util.Map<String, Freigabe> freigabenNeu;

    private boolean hatTeam() { return !teamT.isEmpty() && !kanalT.isEmpty(); }
    private String aktTeam() { return imTeam ? teamT : Chat.teamId(this); }
    private String aktKanal() { return imTeam ? kanalT : Chat.kanalId(this); }
    private String aktName() { return imTeam ? nameT : Chat.name(this); }
    private boolean aktiv() { return imTeam ? hatTeam() : Chat.eingerichtet(this); }

    /** Zwischen Team-Chat und Firmen-Chat umschalten. */
    void umschalten(boolean team) {
        if (team == imTeam) return;
        imTeam = team;
        nachrichten.clear();
        adapter.notifyDataSetChanged();
        personen = new ArrayList<>();
        antwortAuf = null;
        antwortLeiste.setVisibility(View.GONE);
        schalterZeigen();
        setTitle("💬 " + aktName());
        zustandZeigen();
        abrufen();
    }

    private void schalterZeigen() {
        if (knopfTeam == null) return;
        for (TextView k : new TextView[]{knopfTeam, knopfAlle}) {
            boolean an = (k == knopfTeam) == imTeam;
            k.setTextColor(an ? Ui.WEISS : Ui.PRIMAER);
            k.setBackground(Ui.rounded(an ? Ui.PRIMAER : Ui.WEISS, Ui.PRIMAER, Ui.dp(this, 18), Ui.dp(this, 2)));
        }
    }

    private Graph graph() { return testGraph != null ? testGraph : TeamSync.graph(this); }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        Intent in = getIntent();
        teamT = in.getStringExtra(EXTRA_TEAM) == null ? "" : in.getStringExtra(EXTRA_TEAM);
        kanalT = in.getStringExtra(EXTRA_KANAL) == null ? "" : in.getStringExtra(EXTRA_KANAL);
        nameT = in.getStringExtra(EXTRA_NAME) == null ? "Team-Chat" : in.getStringExtra(EXTRA_NAME);
        imTeam = hatTeam(); // aus der Baustelle: immer der passende Team-Chat
        setTitle("💬 " + aktName());
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFECE5DD);
        if (hatTeam()) { // Schalter: 👥 Team-Chat | 🏢 Alle
            LinearLayout sch = new LinearLayout(this);
            sch.setBackgroundColor(Ui.WEISS);
            sch.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
            knopfTeam = Ui.text(this, "👥  " + nameT, 15, Ui.PRIMAER, true);
            knopfAlle = Ui.text(this, "🏢  Alle", 15, Ui.PRIMAER, true);
            for (TextView k : new TextView[]{knopfTeam, knopfAlle}) {
                k.setGravity(Gravity.CENTER);
                k.setSingleLine(true);
                k.setEllipsize(android.text.TextUtils.TruncateAt.END);
                k.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
            }
            knopfTeam.setOnClickListener(v -> umschalten(true));
            knopfAlle.setOnClickListener(v -> {
                if (!Chat.eingerichtet(this)) { Toast.makeText(this, "Firmen-Chat erst in den Einstellungen wählen (⚙️ → Microsoft Teams)", Toast.LENGTH_LONG).show(); return; }
                umschalten(false);
            });
            LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 2);
            l1.setMarginEnd(Ui.dp(this, 8));
            sch.addView(knopfTeam, l1);
            sch.addView(knopfAlle, new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1));
            root.addView(sch);
            schalterZeigen();
        }

        android.widget.FrameLayout rahmen = new android.widget.FrameLayout(this);
        lv = new ListView(this);
        lv.setDivider(null);
        lv.setStackFromBottom(true);
        lv.setTranscriptMode(ListView.TRANSCRIPT_MODE_NORMAL);
        lv.setClipToPadding(false);
        lv.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        adapter = new Adapter();
        lv.setAdapter(adapter);
        lv.setOnItemLongClickListener((p, v, pos, id) -> { aktionen(nachrichten.get(pos)); return true; });
        rahmen.addView(lv);
        leer = Ui.text(this, "", 16, Ui.GRAU, false);
        leer.setGravity(Gravity.CENTER);
        leer.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), 0);
        rahmen.addView(leer, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(rahmen, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // @-Vorschläge
        vorschlagLeiste = new HorizontalScrollView(this);
        vorschlagLeiste.setBackgroundColor(Ui.WEISS);
        vorschlagLeiste.setHorizontalScrollBarEnabled(false);
        vorschlaege = new LinearLayout(this);
        vorschlaege.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        vorschlagLeiste.addView(vorschlaege);
        vorschlagLeiste.setVisibility(View.GONE);
        root.addView(vorschlagLeiste);

        // Antworten auf …
        antwortLeiste = Ui.text(this, "", 13, Ui.PRIMAER, false);
        antwortLeiste.setBackgroundColor(Ui.FLAECHE);
        antwortLeiste.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        antwortLeiste.setVisibility(View.GONE);
        antwortLeiste.setOnClickListener(v -> { antwortAuf = null; antwortLeiste.setVisibility(View.GONE); });
        root.addView(antwortLeiste);

        // Eingabe
        LinearLayout leiste = new LinearLayout(this);
        leiste.setGravity(Gravity.BOTTOM);
        leiste.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8));
        eingabe = new EditText(this);
        eingabe.setHint("Nachricht – mit @ jemanden erwähnen");
        eingabe.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        eingabe.setMaxLines(5);
        eingabe.setTextSize(16);
        eingabe.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        eingabe.setBackground(Ui.rounded(Ui.WEISS, 0, Ui.dp(this, 24), 0));
        eingabe.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { vorschlaegeZeigen(); senden.setAlpha(s.toString().trim().isEmpty() ? 0.5f : 1f); }
        });
        // 📎 links (bewusst weit weg vom Senden-Knopf): Foto, Datei, Freigabe anfragen
        TextView klammer = Ui.text(this, "📎", 22, Ui.PRIMAER, false);
        klammer.setGravity(Gravity.CENTER);
        klammer.setContentDescription("Foto, Datei oder Freigabe");
        klammer.setBackground(Ui.rounded(Ui.WEISS, 0, Ui.dp(this, 24), 0));
        klammer.setOnClickListener(v -> anhangMenue());
        LinearLayout.LayoutParams lpK = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        lpK.setMarginEnd(Ui.dp(this, 6));
        leiste.addView(klammer, lpK);
        leiste.addView(eingabe, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        senden = Ui.text(this, "➤", 22, Ui.WEISS, true);
        senden.setGravity(Gravity.CENTER);
        senden.setBackground(Ui.rounded(Ui.PRIMAER, 0, Ui.dp(this, 24), 0));
        senden.setAlpha(0.5f);
        senden.setContentDescription("Senden");
        senden.setOnClickListener(v -> senden());
        LinearLayout.LayoutParams lpS = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        lpS.setMarginStart(Ui.dp(this, 6));
        leiste.addView(senden, lpS);
        anhangLeiste = Ui.text(this, "", 14, Ui.PRIMAER, true);
        anhangLeiste.setBackground(Ui.rounded(Ui.WEISS, Ui.HELL, 0, Ui.dp(this, 1)));
        anhangLeiste.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        anhangLeiste.setVisibility(View.GONE);
        anhangLeiste.setOnClickListener(v -> anhangWeg());
        root.addView(anhangLeiste);
        root.addView(leiste);
        setContentView(root);

        if (getIntent().getBooleanExtra(EXTRA_KANAL_WAEHLEN, false) || (!imTeam && TeamsKonto.angemeldet(this) && !Chat.eingerichtet(this))) kanalWaehlen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        laeuft = true;
        setTitle("💬 " + aktName());
        zustandZeigen();
        abrufen();
    }

    @Override
    protected void onPause() {
        super.onPause();
        laeuft = false;
        ui.removeCallbacksAndMessages(null);
    }

    private void zustandZeigen() {
        boolean an = TeamsKonto.angemeldet(this) || testGraph != null;
        eingabe.setEnabled(an && aktiv());
        if (!an) leer.setText("Für den Chat mit Microsoft anmelden:\nauf der Startseite den Teams-Knopf antippen.");
        else if (!aktiv()) leer.setText("Noch kein Chat-Kanal gewählt.\n⋮ → „Kanal wählen“");
        else if (nachrichten.isEmpty()) leer.setText(laedt ? "Wird geladen …" : "Noch keine Nachrichten.\nSchreib die erste!");
        leer.setVisibility(nachrichten.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ================================================================ Abrufen (alle 5 s, solange offen)

    private volatile java.util.Map<String, String> namenNeu;

    void abrufen() {
        ui.removeCallbacksAndMessages(null);
        if (!aktiv() || !(TeamsKonto.angemeldet(this) || testGraph != null)) return;
        laedt = true;
        String team = aktTeam(), kanal = aktKanal();
        boolean modus = imTeam;
        new Thread(() -> {
            List<Chat.Nachricht> l = null;
            List<Graph.Person> p = null;
            String fehler = null;
            try {
                Graph g = graph();
                String id = TeamsKonto.meineId(this);
                if (id.isEmpty()) { id = g.meineId(); TeamsKonto.setzeMeineId(this, id); }
                ich = id;
                List<JSONObject> roh = g.kanalBeitraege(team, kanal, 50);
                l = Chat.aus(roh, id);
                p = Chat.personen(roh, id);
                java.util.Map<String, String> nm = Chat.namenAus(roh);
                if (mitgliederGeladen.add(team)) {
                    try { for (Graph.Person x : g.mitglieder(team)) nm.put(x.id.toLowerCase(Locale.ROOT), x.name); }
                    catch (Exception ignored) {} // ohne TeamMember.Read.All: nur bekannte Namen
                }
                Chat.namenMerken(this, nm);
                namenNeu = Chat.gemerkteNamen(this);
                List<Freigabe> fr = Freigabe.aus(roh, team, kanal, modus ? nameT : Chat.name(this));
                List<Freigabe> frA = new java.util.ArrayList<>();
                for (Freigabe x : fr) { Freigabe.merken(this, x); frA.add(Freigabe.aktuell(this, x)); }
                FreigabeMeldung.melden(this, frA);
                java.util.Map<String, Freigabe> m = new java.util.HashMap<>();
                for (Freigabe x : frA) m.put(x.id, x);
                freigabenNeu = m;
            } catch (Exception e) {
                fehler = e.getMessage();
            }
            List<Chat.Nachricht> fl = l;
            List<Graph.Person> fp = p;
            String ff = fehler;
            ui.post(() -> {
                laedt = false;
                if (isFinishing()) return;
                if (modus != imTeam) return; // inzwischen umgeschaltet
                if (fl != null) {
                    boolean neu = !Chat.signatur(fl).equals(Chat.signatur(nachrichten)); // auch neue Reaktionen
                    if (namenNeu != null && !namenNeu.equals(namen)) { namen = namenNeu; neu = true; }
                    if (freigabenNeu != null) { neu = neu || !freigabenNeu.keySet().equals(freigaben.keySet()); freigaben = freigabenNeu; }
                    if (neu) {
                        nachrichten.clear();
                        nachrichten.addAll(fl);
                        adapter.notifyDataSetChanged();
                    }
                    personen = fp;
                    if (!fl.isEmpty() && !imTeam) Chat.gelesen(this, fl.get(fl.size() - 1).zeit);
                } else if (ff != null && nachrichten.isEmpty()) {
                    leer.setText("Chat nicht erreichbar:\n" + ff);
                }
                zustandZeigen();
                if (fl == null && ff != null && !nachrichten.isEmpty()) setTitle("💬 " + aktName() + " · offline");
                else setTitle("💬 " + aktName());
                if (laeuft) ui.postDelayed(this::abrufen, TAKT);
            });
        }).start();
    }

    // ================================================================ Senden

    void senden() {
        String text = eingabe.getText().toString().trim();
        if ((text.isEmpty() && anhang == null) || !aktiv()) return;
        android.net.Uri datei = anhang;
        String dateiName = anhangName;
        boolean bild = anhangBild;
        List<Graph.Person> wer = new ArrayList<>();
        for (Graph.Person p : erwaehnt) if (text.contains("@" + p.name)) wer.add(p);
        String antwort = antwortAuf == null ? null : (antwortAuf.antwortAuf.isEmpty() ? antwortAuf.id : antwortAuf.antwortAuf);
        senden.setEnabled(false);
        String team = aktTeam(), kanal = aktKanal();
        new Thread(() -> {
            String fehler = null;
            try {
                Graph g = graph();
                List<Graph.Datei> dateien = new ArrayList<>();
                if (datei != null) dateien.add(hochladen(g, team, kanal, datei, dateiName, bild));
                g.nachrichtSenden(team, kanal, antwort, text, wer, dateien);
            } catch (Exception e) {
                fehler = e.getMessage();
            }
            String f = fehler;
            ui.post(() -> {
                senden.setEnabled(true);
                if (f != null) {
                    Toast.makeText(this, "Nicht gesendet: " + f, Toast.LENGTH_LONG).show();
                    return;
                }
                eingabe.setText("");
                anhangWeg();
                erwaehnt.clear();
                antwortAuf = null;
                antwortLeiste.setVisibility(View.GONE);
                abrufen();
            });
        }).start();
    }

    // ================================================================ Anhänge: Fotos und Dateien

    static final int REQ_KAMERA = 71, REQ_GALERIE = 72, REQ_DATEI = 73;
    private android.net.Uri anhang;
    private String anhangName = "", kameraDatei;
    private boolean anhangBild;
    private TextView anhangLeiste;

    /** 📎: Foto, Bild, Datei – oder eine Freigabe anfragen. */
    void anhangMenue() {
        if (!aktiv()) { Toast.makeText(this, "Erst einen Chat-Kanal wählen", Toast.LENGTH_SHORT).show(); return; }
        String[] w = {"📷  Foto aufnehmen", "🖼  Bild aus der Galerie", "📄  Datei (PDF, Excel …)", "🟠  Freigabe anfragen …", "📋  Freigaben-Archiv"};
        new AlertDialog.Builder(this).setItems(w, (d, i) -> {
            if (i == 0) kamera();
            else if (i == 1) waehlen("image/*", REQ_GALERIE);
            else if (i == 2) waehlen("*/*", REQ_DATEI);
            else if (i == 3) FreigabeUi.anfragen(this, aktTeam(), aktKanal(), aktName(), eingabe.getText().toString().trim(), personen, () -> {
                eingabe.setText("");
                abrufen();
            });
            else startActivity(new Intent(this, FreigabenActivity.class));
        }).show();
    }

    private void waehlen(String typ, int req) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType(typ).addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(i, "Auswählen"), req); }
        catch (Exception e) { Toast.makeText(this, "Keine passende App gefunden", Toast.LENGTH_SHORT).show(); }
    }

    private void kamera() {
        java.io.File dir = new java.io.File(getCacheDir(), "export");
        if (!dir.exists()) dir.mkdirs();
        kameraDatei = "kamera_" + System.currentTimeMillis() + ".jpg";
        android.net.Uri uri = ExportProvider.uriFor(kameraDatei);
        Intent i = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri);
        i.setClipData(ClipData.newRawUri("", uri));
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(i, REQ_KAMERA); } catch (Exception e) { Toast.makeText(this, "Keine Kamera-App gefunden", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK) return;
        if (req == REQ_KAMERA && kameraDatei != null) {
            java.io.File f = new java.io.File(new java.io.File(getCacheDir(), "export"), kameraDatei);
            if (f.length() > 0) anhangSetzen(android.net.Uri.fromFile(f), "Foto_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.GERMANY).format(new Date()) + ".jpg", true);
        } else if ((req == REQ_GALERIE || req == REQ_DATEI) && data != null && data.getData() != null) {
            String name = KatalogAuswahl.dateiname(this, data.getData());
            anhangSetzen(data.getData(), name == null || name.isEmpty() ? "Datei" : name, req == REQ_GALERIE || Chat.istBild(name));
        }
    }

    void anhangSetzen(android.net.Uri u, String name, boolean bild) {
        anhang = u;
        anhangName = name;
        anhangBild = bild;
        anhangLeiste.setText((bild ? "🖼  " : "📄  ") + name + "   ✕");
        anhangLeiste.setVisibility(View.VISIBLE);
        senden.setAlpha(1f);
    }

    void anhangWeg() {
        anhang = null;
        anhangName = "";
        anhangLeiste.setVisibility(View.GONE);
        senden.setAlpha(eingabe.getText().toString().trim().isEmpty() ? 0.5f : 1f);
    }

    /** Datei in die Team-Dateien laden (Ordner „Chat-Anhänge“ des Kanals). Fotos werden vorher verkleinert. */
    private Graph.Datei hochladen(Graph g, String team, String kanal, android.net.Uri u, String name, boolean bild) throws Exception {
        byte[] daten;
        String typ;
        if (bild) {
            String f = RapportDateien.fotoSpeichern(this, u); // dreht richtig, verkleinert, JPEG
            java.io.File d = RapportDateien.datei(this, f);
            daten = java.nio.file.Files.readAllBytes(d.toPath());
            d.delete();
            typ = "image/jpeg";
            if (!name.toLowerCase(Locale.ROOT).endsWith(".jpg") && !name.toLowerCase(Locale.ROOT).endsWith(".jpeg")) name = name.replaceAll("\\.[A-Za-z0-9]+$", "") + ".jpg";
        } else {
            try (java.io.InputStream in = getContentResolver().openInputStream(u)) {
                if (in == null) throw new java.io.IOException("Datei nicht lesbar");
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    b.write(buf, 0, n);
                    if (b.size() > 50 * 1024 * 1024) throw new java.io.IOException("Datei zu groß (max. 50 MB)");
                }
                daten = b.toByteArray();
            }
            typ = getContentResolver().getType(u) == null ? "application/octet-stream" : getContentResolver().getType(u);
        }
        String[] ordner = g.dateiOrdner(team, kanal);
        String sauber = name.replaceAll("[\\\\/:*?\"<>|#%]", "_");
        String pfad = "Chat-Anhänge/" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.GERMANY).format(new Date()) + "_" + sauber;
        return g.hochladen(ordner[0], ordner[1], pfad, daten, typ, null);
    }

    // ================================================================ @-Vorschläge

    /** Wort vor dem Cursor, wenn es mit @ beginnt (sonst null). */
    private String atWort() {
        int pos = eingabe.getSelectionStart();
        String t = eingabe.getText().toString();
        if (pos < 0 || pos > t.length()) return null;
        int i = t.lastIndexOf('@', pos - 1);
        if (i < 0 || (i > 0 && !Character.isWhitespace(t.charAt(i - 1)))) return null;
        String w = t.substring(i + 1, pos);
        if (w.contains("\n") || w.length() > 30) return null;
        return w;
    }

    void vorschlaegeZeigen() {
        String w = atWort();
        vorschlaege.removeAllViews();
        if (w == null) { vorschlagLeiste.setVisibility(View.GONE); return; }
        String klein = w.toLowerCase(Locale.GERMANY);
        for (Graph.Person p : personen) {
            if (!klein.isEmpty() && !p.name.toLowerCase(Locale.GERMANY).contains(klein)) continue;
            TextView chip = Ui.text(this, "@" + p.name, 15, Ui.PRIMAER, true);
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
            chip.setBackground(Ui.rounded(Ui.FLAECHE, Ui.HELL, Ui.dp(this, 16), 1));
            chip.setOnClickListener(v -> einsetzen(p));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            vorschlaege.addView(chip, lp);
        }
        if (vorschlaege.getChildCount() == 0) {
            vorschlaege.addView(Ui.text(this, personen.isEmpty() ? "Noch niemand zum Erwähnen – erst wenn jemand im Chat geschrieben hat"
                    : "Niemand mit „" + w + "“", 13, Ui.GRAU, false));
        }
        vorschlagLeiste.setVisibility(View.VISIBLE);
    }

    void einsetzen(Graph.Person p) {
        int pos = eingabe.getSelectionStart();
        String t = eingabe.getText().toString();
        int i = t.lastIndexOf('@', pos - 1);
        if (i < 0) return;
        String neu = t.substring(0, i) + "@" + p.name + " " + t.substring(pos);
        eingabe.setText(neu);
        eingabe.setSelection(Math.min(neu.length(), i + p.name.length() + 2));
        boolean schon = false;
        for (Graph.Person x : erwaehnt) if (x.id.equals(p.id)) schon = true;
        if (!schon) erwaehnt.add(p);
        vorschlagLeiste.setVisibility(View.GONE);
    }

    // ================================================================ Aktionen

    private void aktionen(Chat.Nachricht n) {
        new AlertDialog.Builder(this).setTitle(n.vonName.isEmpty() ? "Nachricht" : n.vonName)
                .setItems(new String[]{"↩  Antworten", "⧉  Text kopieren", "📋  Als Aufgabe übernehmen"}, (d, w) -> {
                    if (w == 2) {
                        NachrichtAufgabe.dialog(this, NachrichtAufgabe.aus(n, aktTeam(), aktKanal(), aktName()), null);
                    } else if (w == 0) {
                        antwortAuf = n;
                        antwortLeiste.setText("↩ Antwort an " + (n.meine ? "dich" : n.vonName) + ": " + n.text.replace('\n', ' ') + "   ✕");
                        antwortLeiste.setVisibility(View.VISIBLE);
                        if (!n.meine && !n.vonId.isEmpty()) {
                            Graph.Person p = new Graph.Person(n.vonId, n.vonName);
                            if (!eingabe.getText().toString().contains("@" + p.name)) {
                                eingabe.setText("@" + p.name + " " + eingabe.getText());
                                eingabe.setSelection(eingabe.getText().length());
                                erwaehnt.add(p);
                            }
                        }
                        eingabe.requestFocus();
                    } else {
                        ClipboardManager cm = getSystemService(ClipboardManager.class);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Nachricht", n.text));
                        Toast.makeText(this, "Kopiert", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    /** Team und Kanal für den Chat wählen (z. B. „Firma › Mitarbeiter-Chat“). */
    void kanalWaehlen() {
        if (!TeamsKonto.angemeldet(this) && testGraph == null) {
            startActivity(new Intent(this, TeamsActivity.class));
            return;
        }
        Toast.makeText(this, "Teams werden geladen …", Toast.LENGTH_SHORT).show();
        TeamSync.imHintergrund(() -> graph().meineTeams(), (teams, f) -> {
            if (f != null || teams == null) { Toast.makeText(this, "Teams nicht erreichbar: " + (f == null ? "" : f.getMessage()), Toast.LENGTH_LONG).show(); return; }
            String[] namen = new String[teams.size()];
            for (int i = 0; i < teams.size(); i++) namen[i] = teams.get(i).name;
            new AlertDialog.Builder(this).setTitle("In welchem Team ist der Chat?")
                    .setItems(namen, (d, w) -> {
                        Graph.Team t = teams.get(w);
                        TeamSync.imHintergrund(() -> graph().kanaele(t.id), (kanaele, f2) -> {
                            if (f2 != null || kanaele == null) { Toast.makeText(this, "Kanäle nicht erreichbar", Toast.LENGTH_LONG).show(); return; }
                            String[] kn = new String[kanaele.size()];
                            for (int i = 0; i < kanaele.size(); i++) kn[i] = kanaele.get(i).optString("displayName");
                            new AlertDialog.Builder(this).setTitle("Welcher Kanal ist der Chat?")
                                    .setMessage(kanaele.isEmpty() ? "Tipp: In Teams einen Kanal „Mitarbeiter-Chat“ anlegen." : null)
                                    .setItems(kn, (d2, w2) -> {
                                        Chat.einrichten(this, t.id, kanaele.get(w2).optString("id"), t.name + " › " + kn[w2]);
                                        imTeam = false;
                                        schalterZeigen();
                                        nachrichten.clear();
                                        adapter.notifyDataSetChanged();
                                        setTitle("💬 " + aktName());
                                        zustandZeigen();
                                        abrufen();
                                    }).setNegativeButton("Abbrechen", null).show();
                        });
                    }).setNegativeButton("Abbrechen", null).show();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Kanal wählen …");
        menu.add(0, 2, 1, "In Teams öffnen");
        menu.add(0, 3, 2, "📋 Freigaben-Archiv");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        if (item.getItemId() == 1) { kanalWaehlen(); return true; }
        if (item.getItemId() == 3) { startActivity(new Intent(this, FreigabenActivity.class)); return true; }
        if (item.getItemId() == 2) {
            Intent app = getPackageManager().getLaunchIntentForPackage("com.microsoft.teams");
            if (app != null) startActivity(app);
            else Toast.makeText(this, "Teams-App nicht installiert", Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ================================================================ Sprechblasen

    static String tag(long t) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.GERMANY);
        String d = f.format(new Date(t));
        long jetzt = System.currentTimeMillis();
        if (d.equals(f.format(new Date(jetzt)))) return "Heute";
        if (d.equals(f.format(new Date(jetzt - 24L * 3600 * 1000)))) return "Gestern";
        return new SimpleDateFormat("EEEE, dd.MM.yyyy", Locale.GERMANY).format(new Date(t));
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return nachrichten.size(); }
        @Override public Object getItem(int i) { return nachrichten.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            Chat.Nachricht n = nachrichten.get(i);
            LinearLayout zeile = new LinearLayout(ChatActivity.this);
            zeile.setOrientation(LinearLayout.VERTICAL);
            String t = tag(n.zeit);
            if (i == 0 || !t.equals(tag(nachrichten.get(i - 1).zeit))) {
                TextView d = Ui.text(ChatActivity.this, t, 12, Ui.DUNKEL, true);
                d.setPadding(Ui.dp(ChatActivity.this, 10), Ui.dp(ChatActivity.this, 3), Ui.dp(ChatActivity.this, 10), Ui.dp(ChatActivity.this, 3));
                d.setBackground(Ui.rounded(0xFFE1F0F8, 0, Ui.dp(ChatActivity.this, 8), 0));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.gravity = Gravity.CENTER_HORIZONTAL;
                lp.setMargins(0, Ui.dp(ChatActivity.this, 8), 0, Ui.dp(ChatActivity.this, 6));
                zeile.addView(d, lp);
            }
            LinearLayout blase = new LinearLayout(ChatActivity.this);
            blase.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(ChatActivity.this, 10);
            blase.setPadding(p, Ui.dp(ChatActivity.this, 6), p, Ui.dp(ChatActivity.this, 6));
            int farbe = n.meine ? 0xFFDCF8C6 : Ui.WEISS;
            blase.setBackground(Ui.rounded(farbe, n.erwaehntMich ? Ui.AKZENT : 0, Ui.dp(ChatActivity.this, 10), Ui.dp(ChatActivity.this, 2)));
            boolean gleicherAbsender = i > 0 && nachrichten.get(i - 1).vonId.equals(n.vonId) && t.equals(tag(nachrichten.get(i - 1).zeit));
            if (!n.meine && !gleicherAbsender) {
                TextView name = Ui.text(ChatActivity.this, n.vonName, 13, namensFarbe(n.vonId), true);
                blase.addView(name);
            }
            if (!n.zitat.isEmpty()) {
                TextView z = Ui.text(ChatActivity.this, n.zitat, 12, Ui.GRAU, false);
                z.setMaxLines(2);
                z.setPadding(Ui.dp(ChatActivity.this, 8), Ui.dp(ChatActivity.this, 4), Ui.dp(ChatActivity.this, 8), Ui.dp(ChatActivity.this, 4));
                z.setBackground(Ui.rounded(n.meine ? 0xFFCFE9BA : 0xFFF1F1F1, 0, Ui.dp(ChatActivity.this, 6), 0));
                LinearLayout.LayoutParams lz = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lz.bottomMargin = Ui.dp(ChatActivity.this, 4);
                blase.addView(z, lz);
            }
            String fid = Freigabe.idIn(n.text);
            Freigabe fr = fid.isEmpty() ? null : freigaben.get(fid);
            if (fr != null && n.antwortAuf.isEmpty()) {
                // 🟠 Freigabe-Anfrage als Karte (mit Knöpfen, wenn ich entscheide)
                blase.addView(FreigabeUi.karte(ChatActivity.this, fr, null, ChatActivity.this::abrufen));
            } else if (!n.text.isEmpty()) {
                TextView text = Ui.text(ChatActivity.this, "", 16, Ui.TEXT, !fid.isEmpty());
                text.setText(hervorheben(n.text));
                if (!fid.isEmpty()) text.setTextColor(n.text.contains("ABGELEHNT") ? 0xFFC62828 : n.text.contains("ANRUFEN") ? Ui.BLAU : Ui.GRUEN);
                blase.addView(text);
            }
            for (String[] an : n.anhaenge) {
                TextView a = Ui.text(ChatActivity.this, ("bild".equals(an[2]) ? "🖼  " : "📄  ") + an[0], 15, Ui.BLAU, true);
                a.setPadding(Ui.dp(ChatActivity.this, 10), Ui.dp(ChatActivity.this, 8), Ui.dp(ChatActivity.this, 10), Ui.dp(ChatActivity.this, 8));
                a.setBackground(Ui.rounded(n.meine ? 0xFFCFE9BA : 0xFFF1F4F8, 0, Ui.dp(ChatActivity.this, 8), 0));
                a.setOnClickListener(v -> {
                    if (an[1].isEmpty()) return;
                    try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(an[1]))); }
                    catch (Exception e) { Toast.makeText(ChatActivity.this, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show(); }
                });
                LinearLayout.LayoutParams la = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                la.topMargin = Ui.dp(ChatActivity.this, 4);
                blase.addView(a, la);
            }
            if (!n.reaktionen.isEmpty()) {
                // 👍 Reaktionen aus Teams („Leopold Göring gefällt das“) – antippen zeigt alle Namen
                java.util.Map<String, List<String>> gr = Chat.reaktionsGruppen(n, namen, ich);
                TextView r = Ui.text(ChatActivity.this, Chat.reaktionsZeile(gr), 13, Ui.DUNKEL, false);
                r.setPadding(Ui.dp(ChatActivity.this, 8), Ui.dp(ChatActivity.this, 3), Ui.dp(ChatActivity.this, 8), Ui.dp(ChatActivity.this, 3));
                r.setBackground(Ui.rounded(n.meine ? 0xFFCFE9BA : 0xFFF1F4F8, Ui.LINIE, Ui.dp(ChatActivity.this, 12), Ui.dp(ChatActivity.this, 1)));
                r.setOnClickListener(v -> {
                    StringBuilder b = new StringBuilder();
                    for (java.util.Map.Entry<String, List<String>> e : gr.entrySet())
                        b.append(b.length() > 0 ? "\n\n" : "").append(e.getKey()).append("  ").append(String.join(", ", e.getValue()));
                    new AlertDialog.Builder(ChatActivity.this).setTitle("Reaktionen").setMessage(b).setPositiveButton("OK", null).show();
                });
                LinearLayout.LayoutParams lr = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lr.topMargin = Ui.dp(ChatActivity.this, 4);
                blase.addView(r, lr);
            }
            TextView zeit = Ui.text(ChatActivity.this, new SimpleDateFormat("HH:mm", Locale.GERMANY).format(new Date(n.zeit)), 11, Ui.GRAU, false);
            zeit.setGravity(Gravity.END);
            blase.addView(zeit, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams lb = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lb.gravity = n.meine ? Gravity.END : Gravity.START;
            int rand = Ui.dp(ChatActivity.this, 48);
            lb.setMargins(n.meine ? rand : 0, Ui.dp(ChatActivity.this, gleicherAbsender ? 2 : 6), n.meine ? 0 : rand, 0);
            zeile.addView(blase, lb);
            return zeile;
        }
    }

    /** @Namen im Text fett und blau. */
    private CharSequence hervorheben(String t) {
        android.text.SpannableString s = new android.text.SpannableString(t);
        int i = t.indexOf('@');
        while (i >= 0) {
            // bekannte Namen (auch mehrteilig, z. B. „@Max Polier“) – sonst nur das eine Wort
            int ende = -1;
            List<String> namen = new ArrayList<>();
            for (Graph.Person p : personen) namen.add(p.name);
            namen.add(TeamsKonto.name(this));
            for (String n : namen)
                if (!n.isEmpty() && t.startsWith(n, i + 1) && i + 1 + n.length() > ende) ende = i + 1 + n.length();
            if (ende < 0) {
                ende = i + 1;
                while (ende < t.length() && (Character.isLetterOrDigit(t.charAt(ende)) || t.charAt(ende) == '.' || t.charAt(ende) == '-')) ende++;
            }
            if (ende > i + 1) {
                s.setSpan(new android.text.style.ForegroundColorSpan(Ui.BLAU), i, ende, 0);
                s.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), i, ende, 0);
            }
            i = t.indexOf('@', Math.max(ende, i + 1));
        }
        return s;
    }

    private static final int[] NAMENSFARBEN = {0xFF1565C0, 0xFF2E7D32, 0xFF6A4C93, 0xFFC62828, 0xFF8D5A2B, 0xFF00838F, 0xFFAD1457};

    static int namensFarbe(String id) {
        return NAMENSFARBEN[Math.abs(id.hashCode()) % NAMENSFARBEN.length];
    }
}
