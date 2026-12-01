package de.zimmerei.holzliste;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Nach einem Absturz: Fehlerbericht zeigen, kopieren oder teilen – dann normal weiter. */
public class AbsturzActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle("⚠ Die App ist abgestürzt");
        String bericht;
        try {
            bericht = new String(Files.readAllBytes(App.datei(this).toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            bericht = "(kein Bericht)";
        }
        String text = bericht;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        root.setPadding(p, p, p, p);
        root.addView(Ui.text(this, "Bitte den Fehlerbericht an den Entwickler schicken – damit lässt sich der Fehler schnell beheben.", 16, Ui.DUNKEL, true));
        ScrollView sv = new ScrollView(this);
        TextView t = Ui.text(this, text, 11, Ui.GRAU, false);
        t.setTextIsSelectable(true);
        sv.addView(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        lp.topMargin = p;
        root.addView(sv, lp);
        Button teilen = new Button(this);
        teilen.setText("📤 Fehlerbericht senden");
        teilen.setOnClickListener(v -> {
            Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    .putExtra(Intent.EXTRA_SUBJECT, "Materialliste – Fehlerbericht");
            startActivity(Intent.createChooser(s, "Fehlerbericht senden …"));
        });
        root.addView(teilen);
        Button kopieren = new Button(this);
        kopieren.setText("⧉ Kopieren");
        kopieren.setOnClickListener(v -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Fehlerbericht", text));
            Toast.makeText(this, "Kopiert", Toast.LENGTH_SHORT).show();
        });
        root.addView(kopieren);
        Button weiter = new Button(this);
        weiter.setText("Weiter zur App");
        weiter.setOnClickListener(v -> {
            App.datei(this).delete();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        root.addView(weiter);
        setContentView(root);
    }
}
