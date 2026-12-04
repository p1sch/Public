package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * „📋 Als Aufgabe“: aus einer Nachricht (Teams-Erwähnung, E-Mail, Chat-Blase) eine Aufgabe in einer Baustelle machen –
 * für Aufträge, die per Nachricht statt als Aufgabe kommen.
 */
final class NachrichtAufgabe {
    private NachrichtAufgabe() {}

    /** Abschnitt, unter dem die übernommenen Aufgaben stehen. */
    static final String ABSCHNITT = "📨 Aus Nachrichten";
    private static final String LETZTE = "aufgabe_aus_nachricht_baustelle";

    /** Was aus der Nachricht übernommen wird. */
    static final class Vorlage {
        String text = "", von = "", herkunft = "Teams-Chat", link = "";
        long zeit;
        /** Hinweise für die passende Baustelle: Team-ID und/oder ein Text, der den Teamnamen enthält. */
        String teamId = "", ort = "";
    }

    /** Vorlage aus einer Glocke-Meldung (Erwähnung oder E-Mail). */
    static Vorlage aus(Glocke.Eintrag e) {
        Vorlage v = new Vorlage();
        String t = e.titel == null ? "" : e.titel;
        boolean mail = t.startsWith("📧") || Glocke.MAIL.equals(e.art);
        v.herkunft = mail ? "E-Mail" : "Teams-Chat";
        String ohne = t.replaceFirst("^\\S+\\s+", ""); // Emoji vorne weg
        int i = ohne.indexOf(" hat dich");
        if (i < 0 && mail) i = ohne.indexOf(": ");
        v.von = i > 0 ? ohne.substring(0, i).trim() : "";
        v.text = e.text;
        v.zeit = e.zeit;
        v.link = e.link;
        v.ort = t;
        return v;
    }

    /** Vorlage aus einer Chat-Blase. */
    static Vorlage aus(Chat.Nachricht n, String teamId, String kanalId, String kanalName) {
        Vorlage v = new Vorlage();
        v.text = n.text;
        v.von = n.meine ? "mir" : n.vonName;
        v.zeit = n.zeit;
        v.herkunft = "Teams-Chat";
        v.teamId = teamId == null ? "" : teamId;
        v.ort = kanalName == null ? "" : kanalName;
        if (!v.teamId.isEmpty() && kanalId != null && !kanalId.isEmpty() && !n.id.isEmpty())
            v.link = "https://teams.microsoft.com/l/message/" + Uri.encode(kanalId) + "/" + Uri.encode(n.id) + "?groupId=" + Uri.encode(v.teamId)
                    + (n.antwortAuf.isEmpty() ? "" : "&parentMessageId=" + Uri.encode(n.antwortAuf));
        return v;
    }

    /** Text bereinigen: Leerraum zusammenfassen, auf 300 Zeichen kürzen. */
    static String bereinigt(String s) {
        if (s == null) return "";
        String t = s.replaceAll("[ \\t\\x0B\\f\\r]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
        return t.length() > 300 ? t.substring(0, 299).trim() + "…" : t;
    }

    /** „von Chef · 04.12. 14:10 · aus Teams-Chat“. */
    static String info(Vorlage v) {
        StringBuilder s = new StringBuilder();
        if (!v.von.isEmpty()) s.append("von ").append(v.von);
        if (v.zeit > 0) s.append(s.length() > 0 ? " · " : "").append(new SimpleDateFormat("dd.MM. HH:mm", Locale.GERMANY).format(new Date(v.zeit)));
        s.append(s.length() > 0 ? " · " : "").append("aus ").append(v.herkunft);
        return s.toString();
    }

    /** Index der vorausgewählten Baustelle: passendes Team, sonst zuletzt benutzte, sonst die erste. */
    static int vorauswahl(Activity act, List<Holzliste> l, Vorlage v) {
        if (!v.teamId.isEmpty()) for (int i = 0; i < l.size(); i++) if (v.teamId.equals(l.get(i).teamId)) return i;
        if (!v.ort.isEmpty()) {
            int best = -1, len = 0;
            for (int i = 0; i < l.size(); i++) {
                Holzliste h = l.get(i);
                for (String n : new String[]{h.teamName, h.titel()}) // längster Treffer gewinnt („BV Huber“ vor „Huber“)
                    if (n != null && n.length() > 2 && v.ort.contains(n) && n.length() > len) { best = i; len = n.length(); }
            }
            if (best >= 0) return best;
        }
        String letzte = act.getSharedPreferences("einstellungen", Activity.MODE_PRIVATE).getString(LETZTE, "");
        for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(letzte)) return i;
        return 0;
    }

    /**
     * Dialog „Aufgabe aus Nachricht“. {@code erledigt} (nur Glocke): wird nach dem Anlegen aufgerufen, wenn
     * „Meldung als erledigt abhaken“ angehakt ist; null blendet die Checkbox aus.
     */
    static void dialog(Activity act, Vorlage v, Runnable erledigt) {
        List<Holzliste> alle = Storage.alle(act);
        if (alle.isEmpty()) {
            new AlertDialog.Builder(act).setTitle("📋 Als Aufgabe")
                    .setMessage("Es gibt noch keine Baustelle. Lege zuerst auf der Startseite eine Baustelle an.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        ScrollView sv = new ScrollView(act);
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(act, 20);
        l.setPadding(pad, Ui.dp(act, 8), pad, 0);
        sv.addView(l);

        EditText eText = feld(act, l, "Was ist zu tun?", bereinigt(v.text));
        eText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        // Baustelle (mit Suche, wenn es viele sind)
        label(act, l, "Baustelle");
        List<Holzliste> sichtbar = new ArrayList<>(alle);
        Spinner sp = new Spinner(act);
        ArrayAdapter<String> ad = new ArrayAdapter<>(act, android.R.layout.simple_spinner_dropdown_item, new ArrayList<>());
        Runnable fuellen = () -> {
            ad.clear();
            for (Holzliste h : sichtbar) ad.add(h.titel() + (h.teamName == null || h.teamName.isEmpty() || h.teamName.equals(h.titel()) ? "" : "  · 👥 " + h.teamName));
            ad.notifyDataSetChanged();
        };
        fuellen.run();
        sp.setAdapter(ad);
        sp.setSelection(vorauswahl(act, alle, v));
        if (alle.size() > 6) {
            EditText such = new EditText(act);
            such.setHint("🔍 Baustelle suchen");
            such.setSingleLine(true);
            l.addView(such);
            such.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) {}
                public void afterTextChanged(android.text.Editable s) {
                    String q = s.toString().trim().toLowerCase(Locale.GERMANY);
                    sichtbar.clear();
                    for (Holzliste h : alle)
                        if (q.isEmpty() || (h.titel() + " " + h.teamName).toLowerCase(Locale.GERMANY).contains(q)) sichtbar.add(h);
                    fuellen.run();
                    if (!sichtbar.isEmpty()) sp.setSelection(0);
                }
            });
        }
        l.addView(sp, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(act, 52)));

        // 👤 Für (Standard: ich)
        List<Graph.Person> wer = new ArrayList<>();
        String ich = TeamsKonto.meineId(act);
        if (!ich.isEmpty()) wer.add(new Graph.Person(ich, TeamsKonto.name(act).isEmpty() ? "ich" : TeamsKonto.name(act)));
        TextView fuer = Ui.text(act, "", 15, Ui.BLAU, true);
        fuer.setPadding(Ui.dp(act, 4), Ui.dp(act, 12), 0, Ui.dp(act, 4));
        Runnable fuerText = () -> fuer.setText(wer.isEmpty() ? "👤  Für: niemand Bestimmtes   ✎" : "👤  Für: " + namenMitIch(wer, ich) + "   ✎");
        fuerText.run();
        fuer.setOnClickListener(x -> {
            if (sichtbar.isEmpty()) return;
            AufgabenAnsicht.zuweisenWaehlen(act, sichtbar.get(Math.max(0, sp.getSelectedItemPosition())), wer, fuerText);
        });
        l.addView(fuer);

        EditText eInfo = feld(act, l, "Info (woher)", info(v));
        eInfo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (!v.link.isEmpty()) {
            TextView link = Ui.text(act, "🔗 Link zur Nachricht wird mitgespeichert", 12, Ui.GRAU, false);
            link.setPadding(Ui.dp(act, 4), Ui.dp(act, 2), 0, 0);
            l.addView(link);
        }
        CheckBox cDringend = new CheckBox(act);
        cDringend.setText("🔴 Dringend");
        l.addView(cDringend);
        CheckBox cErledigt = null;
        if (erledigt != null) {
            cErledigt = new CheckBox(act);
            cErledigt.setText("✓ Meldung danach als erledigt abhaken");
            cErledigt.setChecked(true);
            l.addView(cErledigt);
        }
        CheckBox cErl = cErledigt;
        AlertDialog d = new AlertDialog.Builder(act).setTitle("📋 Aufgabe aus Nachricht").setView(sv)
                .setPositiveButton("Anlegen", null)
                .setNegativeButton("Abbrechen", null).create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String text = eText.getText().toString().trim();
            if (text.isEmpty()) { eText.setError("Bitte eintragen"); return; }
            if (sichtbar.isEmpty()) { Toast.makeText(act, "Keine Baustelle gewählt", Toast.LENGTH_SHORT).show(); return; }
            Holzliste gewaehlt = sichtbar.get(Math.max(0, sp.getSelectedItemPosition()));
            Holzliste h = Storage.laden(act, gewaehlt.id);
            if (h == null) h = gewaehlt;
            Aufgabe a = new Aufgabe(ABSCHNITT, text, eInfo.getText().toString().trim());
            a.quelle = v.link;
            if (cDringend.isChecked()) a.prio = Werkzeug.ROT;
            a.zugewiesen.addAll(wer);
            if (!wer.isEmpty()) {
                a.zugewiesenVon = ich;
                if (!ich.isEmpty()) a.gemeldet.add(ich); // sich selbst keine Teams-Erwähnung schicken
            }
            h.aufgaben.add(a);
            try {
                Storage.speichern(act, h);
            } catch (RuntimeException ex) {
                Toast.makeText(act, ex.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            act.getSharedPreferences("einstellungen", Activity.MODE_PRIVATE).edit().putString(LETZTE, h.id).apply();
            d.dismiss();
            if (cErl != null && cErl.isChecked()) erledigt.run();
            fertig(act, h);
        }));
        d.show();
    }

    /** „📋 Aufgabe in <Baustelle> angelegt“ – mit „Öffnen“. */
    private static void fertig(Activity act, Holzliste h) {
        String titel = "📋 Aufgabe in „" + h.titel() + "“ angelegt";
        Toast.makeText(act, titel, Toast.LENGTH_SHORT).show();
        String id = h.id;
        new AlertDialog.Builder(act).setTitle(titel)
                .setMessage("Sie steht dort unter „" + ABSCHNITT + "“.")
                .setPositiveButton("Öffnen", (x, y) -> act.startActivity(new Intent(act, EditorActivity.class)
                        .putExtra(EditorActivity.EXTRA_ID, id).putExtra(EditorActivity.EXTRA_REITER, EditorActivity.R_AUFGABEN)))
                .setNegativeButton("OK", null).show();
    }

    /** Link einer übernommenen Aufgabe öffnen (Teams-Nachricht, Mail oder Firmen-Chat in der App). */
    static void quelleOeffnen(Activity act, String link) {
        try {
            if (Chat.LINK.equals(link)) act.startActivity(new Intent(act, ChatActivity.class));
            else act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
        } catch (Exception e) {
            Toast.makeText(act, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show();
        }
    }

    private static String namenMitIch(List<Graph.Person> wer, String ich) {
        StringBuilder s = new StringBuilder();
        for (Graph.Person p : wer) s.append(s.length() > 0 ? ", " : "").append(p.id.equalsIgnoreCase(ich) ? "mich" : p.name);
        return s.toString();
    }

    private static void label(Activity act, LinearLayout parent, String text) {
        TextView t = Ui.text(act, text, 12, Ui.GRAU, false);
        t.setPadding(Ui.dp(act, 4), Ui.dp(act, 10), 0, 0);
        parent.addView(t);
    }

    private static EditText feld(Activity act, LinearLayout parent, String label, String wert) {
        label(act, parent, label);
        EditText e = new EditText(act);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setText(wert);
        parent.addView(e);
        return e;
    }
}
