package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** Unsichtbare Zwischenstation: öffnet einen angetippten Widget-Eintrag in Teams, Outlook oder der App. */
public class WidgetOeffnenActivity extends Activity {

    static final String EXTRA_LINK = "link", EXTRA_BAUSTELLE = "baustelle", EXTRA_ART = "art",
            EXTRA_AKTION = "aktion", EXTRA_SCHLUESSEL = "schluessel", EXTRA_FERTIG = "fertig";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String link = getIntent().getStringExtra(EXTRA_LINK);
        String baustelle = getIntent().getStringExtra(EXTRA_BAUSTELLE);
        String art = getIntent().getStringExtra(EXTRA_ART);
        String schluessel = getIntent().getStringExtra(EXTRA_SCHLUESSEL);
        String fertig = getIntent().getStringExtra(EXTRA_FERTIG);
        if (fertig != null && !fertig.isEmpty()) { // Antwort auf meine Freigabe angesehen → raus aus Glocke und Widget
            Glocke.Eintrag e = new Glocke.Eintrag();
            e.art = Glocke.FREIGABE; e.id = fertig;
            Glocke.freigabeFertig(this, e);
            Glocke.statusSpaeterAbgleichen(this);
            MaterialWidget.datenGeaendert(this);
        }
        if (schluessel != null && !schluessel.isEmpty()) { // 👁 / ✓ im Widget: nur Status setzen, nichts öffnen
            String aktion = getIntent().getStringExtra(EXTRA_AKTION);
            Glocke.setzeStatus(this, schluessel, aktion);
            Glocke.statusSpaeterAbgleichen(this);
            MaterialWidget.datenGeaendert(this);
            Erinnerung.aktualisieren(this);
            Toast.makeText(this, Glocke.ERLEDIGT.equals(aktion) ? "✓ Erledigt" : Glocke.GESEHEN.equals(aktion) ? "👁 Gesehen" : "Wieder offen",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        try {
            if (baustelle != null && !baustelle.isEmpty() && Storage.laden(this, baustelle) != null) {
                Intent i = new Intent(this, BaustelleActivity.class);
                i.putExtra(BaustelleActivity.EXTRA_ID, baustelle);
                startActivity(i);
            } else if (link != null && link.startsWith(Glocke.FREIGABE_LINK)) {
                startActivity(new Intent(this, FreigabenActivity.class).putExtra(FreigabenActivity.EXTRA_ID, link.substring(Glocke.FREIGABE_LINK.length())));
            } else if (Chat.LINK.equals(link)) {
                startActivity(new Intent(this, ChatActivity.class));
            } else if (link != null && !link.isEmpty()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (Glocke.MAIL.equals(art) || Glocke.TERMIN.equals(art)) {
                Intent app = getPackageManager().getLaunchIntentForPackage(MainActivity.OUTLOOK_PAKET);
                startActivity(app != null ? app : new Intent(this, GlockeActivity.class));
            } else {
                startActivity(new Intent(this, GlockeActivity.class));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Kann nicht geöffnet werden", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
