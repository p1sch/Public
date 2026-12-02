package de.zimmerei.holzliste;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Dialoge rund um Freigaben: anfragen und entscheiden. */
public final class FreigabeUi {

    private FreigabeUi() {}

    /** Für Tests. */
    static Graph testGraph;

    private static Graph graph(Activity a) { return testGraph != null ? testGraph : TeamSync.graph(a); }

    /** 🟠 Freigabe anfragen: Worum geht es? Wer entscheidet? */
    static void anfragen(Activity a, String team, String kanal, String kanalName, String vorschlag, List<Graph.Person> bekannte, Runnable nachher) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 20);
        l.setPadding(p, Ui.dp(a, 8), p, 0);
        l.addView(Ui.text(a, "Worum geht es?", 13, Ui.GRAU, false));
        EditText was = new EditText(a);
        was.setText(vorschlag);
        was.setHint("z. B. Zusätzlich 4 Platten OSB bestellen (ca. 180 €)");
        was.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        was.setMinLines(3);
        l.addView(was);
        l.addView(Ui.text(a, "Wer entscheidet?", 13, Ui.GRAU, false));
        Graph.Person[] an = {Einstellungen.freigabeAn(a)};
        TextView wer = Ui.text(a, "", 17, Ui.BLAU, true);
        wer.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        Runnable zeigen = () -> wer.setText(an[0] == null ? "👤  Person wählen …" : "👤  " + an[0].name + "   ✎");
        zeigen.run();
        wer.setOnClickListener(v -> personWaehlen(a, team, bekannte, x -> { an[0] = x; zeigen.run(); }));
        l.addView(wer);
        TextView info = Ui.text(a, "Die Person bekommt eine auffällige Benachrichtigung und entscheidet mit Ja · Nein · Angepasst · Anrufen. "
                + "Du wirst über die Entscheidung benachrichtigt. Alles wird archiviert."
                + (Einstellungen.telefon(a).isEmpty() ? "\n\nTipp: Deine Telefonnummer in den Einstellungen eintragen – dann kann man dich direkt zurückrufen." : ""),
                13, Ui.GRAU, false);
        info.setPadding(0, Ui.dp(a, 6), 0, 0);
        l.addView(info);
        ScrollView sv = new ScrollView(a);
        sv.addView(l);
        AlertDialog d = new AlertDialog.Builder(a).setTitle("🟠 Freigabe anfragen").setView(sv)
                .setPositiveButton("Anfrage senden", null).setNegativeButton("Abbrechen", null).create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = was.getText().toString().trim();
            if (text.isEmpty()) { Toast.makeText(a, "Bitte beschreiben, worum es geht", Toast.LENGTH_SHORT).show(); return; }
            if (an[0] == null) { Toast.makeText(a, "Bitte wählen, wer entscheidet", Toast.LENGTH_SHORT).show(); return; }
            Einstellungen.setzeFreigabeAn(a, an[0]);
            d.dismiss();
            Graph.Person ziel = an[0];
            TeamSync.imHintergrund(() -> {
                Graph g = graph(a);
                if (TeamsKonto.meineId(a).isEmpty()) TeamsKonto.setzeMeineId(a, g.meineId());
                return Freigabe.anfragen(a, g, team, kanal, kanalName, text, ziel);
            }, (f, fehler) -> {
                if (fehler != null) { Toast.makeText(a, "Nicht gesendet: " + fehler.getMessage(), Toast.LENGTH_LONG).show(); return; }
                Toast.makeText(a, "🟠 Freigabe-Anfrage " + f.id + " an " + ziel.name + " gesendet", Toast.LENGTH_LONG).show();
                if (nachher != null) nachher.run();
            });
        }));
        d.show();
    }

    interface Person { void gewaehlt(Graph.Person p); }

    /** Mitglieder des Teams (Rechte vorausgesetzt), sonst die Leute, die schon im Chat geschrieben haben. */
    static void personWaehlen(Activity a, String team, List<Graph.Person> bekannte, Person fertig) {
        TeamSync.imHintergrund(() -> graph(a).mitglieder(team), (m, f) -> {
            List<Graph.Person> l = new ArrayList<>(m != null && !m.isEmpty() ? m : bekannte);
            String ich = TeamsKonto.meineId(a);
            l.removeIf(x -> x.id.equalsIgnoreCase(ich));
            if (l.isEmpty()) { Toast.makeText(a, "Keine Personen gefunden", Toast.LENGTH_LONG).show(); return; }
            String[] n = new String[l.size()];
            for (int i = 0; i < l.size(); i++) n[i] = l.get(i).name;
            new AlertDialog.Builder(a).setTitle("Wer entscheidet?").setItems(n, (d, w) -> fertig.gewaehlt(l.get(w)))
                    .setNegativeButton("Abbrechen", null).show();
        });
    }

    /** Entscheiden: Karte mit den vier Knöpfen ✅ Ja · ❌ Nein · ✏️ Angepasst · 📞 Anrufen. */
    static void entscheiden(Activity a, Freigabe f, Runnable nachher) {
        AlertDialog[] d = new AlertDialog[1];
        LinearLayout k = karte(a, f, null, () -> { if (d[0] != null) d[0].dismiss(); if (nachher != null) nachher.run(); });
        LinearLayout rahmen = new LinearLayout(a);
        int p = Ui.dp(a, 14);
        rahmen.setPadding(p, p, p, 0);
        rahmen.addView(k);
        d[0] = new AlertDialog.Builder(a).setTitle("🟠 Freigabe entscheiden").setView(rahmen).setNegativeButton("Später", null).show();
    }

    private static void kommentar(Activity a, Freigabe f, String status, Runnable nachher) {
        boolean pflicht = Freigabe.ANGEPASST.equals(status);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 20);
        l.setPadding(p, Ui.dp(a, 8), p, 0);
        EditText k = new EditText(a);
        k.setHint(pflicht ? "Was ändert sich? (z. B. „Ja, aber nur 2 Platten“)" : "Kommentar (optional)");
        k.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        l.addView(k);
        if (Freigabe.ANRUFEN.equals(status)) {
            String hinweis = !f.vonTelefon.isEmpty() ? "Nach dem Senden öffnet sich das Telefon mit der Nummer von " + f.vonName + "."
                    : Einstellungen.telefon(a).isEmpty() ? "Tipp: Deine Nummer in den Einstellungen eintragen, dann kann " + f.vonName + " dich zurückrufen."
                    : f.vonName + " bekommt deine Nummer " + Einstellungen.telefon(a) + " zum Zurückrufen.";
            TextView t = Ui.text(a, hinweis, 13, Ui.GRAU, false);
            t.setPadding(0, Ui.dp(a, 8), 0, 0);
            l.addView(t);
        }
        AlertDialog d = new AlertDialog.Builder(a).setTitle(Freigabe.statusText(status)).setView(l)
                .setPositiveButton("Senden", null).setNegativeButton("Zurück", null).create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = k.getText().toString().trim();
            if (pflicht && text.isEmpty()) { Toast.makeText(a, "Bitte kurz schreiben, was sich ändert", Toast.LENGTH_SHORT).show(); return; }
            d.dismiss();
            TeamSync.imHintergrund(() -> { Freigabe.entscheiden(a, graph(a), f, status, text); return f; }, (r, fehler) -> {
                if (fehler != null) { Toast.makeText(a, "Nicht gesendet: " + fehler.getMessage(), Toast.LENGTH_LONG).show(); return; }
                Toast.makeText(a, Freigabe.statusText(status) + " – " + f.vonName + " wird benachrichtigt", Toast.LENGTH_LONG).show();
                if (Freigabe.ANRUFEN.equals(status) && !f.vonTelefon.isEmpty()) {
                    try { a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + f.vonTelefon.replaceAll("[^0-9+]", "")))); }
                    catch (Exception ignored) {}
                }
                if (nachher != null) nachher.run();
            });
        }));
        d.show();
    }

    /** Karte für Archiv und Glocke: Kopf, Text, Verlauf, ggf. Knöpfe zum Entscheiden. */
    static LinearLayout karte(Activity a, Freigabe f, List<String> verlauf, Runnable nachher) {
        LinearLayout k = new LinearLayout(a);
        k.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 14);
        k.setPadding(p, p, p, p);
        boolean offen = Freigabe.OFFEN.equals(f.status);
        int farbe = offen ? Ui.AKZENT : Freigabe.NEIN.equals(f.status) ? 0xFFC62828 : Freigabe.ANRUFEN.equals(f.status) ? Ui.BLAU : Ui.GRUEN;
        k.setBackground(Ui.rounded(offen ? 0xFFFFF3E3 : Ui.WEISS, farbe, Ui.dp(a, 12), Ui.dp(a, offen ? 3 : 2)));
        k.addView(Ui.text(a, Freigabe.statusText(f.status), 15, farbe, true));
        TextView t = Ui.text(a, f.text, 17, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 4));
        k.addView(t);
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("dd.MM.yy HH:mm", java.util.Locale.GERMANY);
        k.addView(Ui.text(a, f.vonName + " → " + f.anName + " · " + df.format(new java.util.Date(f.zeit)) + "\n" + f.id
                + (f.kanalName.isEmpty() ? "" : " · " + f.kanalName), 13, Ui.GRAU, false));
        if (!offen) {
            String e = "Entschieden von " + f.entschiedenVon + " am " + df.format(new java.util.Date(f.entschiedenAm))
                    + (f.kommentar.isEmpty() ? "" : "\n💬 " + f.kommentar) + (f.telefonEntscheider.isEmpty() ? "" : "\n📞 " + f.telefonEntscheider);
            TextView et = Ui.text(a, e, 14, Ui.DUNKEL, false);
            et.setPadding(0, Ui.dp(a, 6), 0, 0);
            k.addView(et);
            if (!f.telefonEntscheider.isEmpty()) et.setOnClickListener(v -> {
                try { a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + f.telefonEntscheider.replaceAll("[^0-9+]", "")))); } catch (Exception ignored) {}
            });
        }
        if (verlauf != null && verlauf.size() > 1) {
            TextView v = Ui.text(a, "Verlauf:\n" + android.text.TextUtils.join("\n", verlauf), 12, Ui.GRAU, false);
            v.setPadding(0, Ui.dp(a, 8), 0, 0);
            k.addView(v);
        }
        if (offen && TeamsKonto.meineId(a).equalsIgnoreCase(f.anId)) {
            // 2 × 2 große Knöpfe – passt auch in die Sprechblase
            String[][] kn = {{"✅  Ja", Freigabe.JA}, {"❌  Nein", Freigabe.NEIN}, {"✏️  Angepasst", Freigabe.ANGEPASST}, {"📞  Anrufen", Freigabe.ANRUFEN}};
            for (int zeile = 0; zeile < 2; zeile++) {
                LinearLayout r = new LinearLayout(a);
                r.setPadding(0, Ui.dp(a, zeile == 0 ? 10 : 6), 0, 0);
                for (int sp = 0; sp < 2; sp++) {
                    String[] x = kn[zeile * 2 + sp];
                    String status = x[1];
                    TextView b = Ui.text(a, x[0], 15, Ui.WEISS, true);
                    b.setGravity(Gravity.CENTER);
                    b.setSingleLine(true);
                    int c = Freigabe.JA.equals(status) ? Ui.GRUEN : Freigabe.NEIN.equals(status) ? 0xFFC62828 : Freigabe.ANGEPASST.equals(status) ? Ui.AKZENT : Ui.BLAU;
                    b.setBackground(Ui.rounded(c, 0, Ui.dp(a, 20), 0));
                    b.setOnClickListener(v -> kommentar(a, f, status, nachher));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 44), 1f);
                    if (sp == 0) lp.setMarginEnd(Ui.dp(a, 6));
                    r.addView(b, lp);
                }
                k.addView(r);
            }
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(a, 10);
        k.setLayoutParams(lp);
        return k;
    }
}
