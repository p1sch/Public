package de.zimmerei.holzcad;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holz-CAD als App: zeigt die Web-App aus den Assets (offline) und verbindet sie mit
 * Kamera/Galerie, Spracherkennung, Speichern, Teilen und Drucken des Handys.
 */
public class MainActivity extends Activity {

    /** Feste https-Adresse für die mitgelieferten Dateien (Speicher bleibt erhalten, KI-Anfragen sind erlaubt). */
    static final String HOST = "appassets.androidplatform.net";
    static final String START = "https://" + HOST + "/cad/index.html";
    static final String CLAUDE_PKG = "com.anthropic.claude";
    private static final int REQ_FILE = 1, REQ_SPEECH = 2;

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private Uri cameraUri;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setTextZoom(100);
        s.setUserAgentString(s.getUserAgentString() + " HolzCAD-App");

        web.addJavascriptInterface(new Bridge(), "HolzCAD");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                return HOST.equals(u.getHost()) ? asset(u.getPath()) : null;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) { /* egal */ }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                return chooseFile(cb, params);
            }
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(START);
    }

    /** Liefert eine Datei aus den Assets (assets/cad/...). */
    private WebResourceResponse asset(String path) {
        if (path == null || path.isEmpty() || path.equals("/")) path = "/cad/index.html";
        if (path.endsWith("/")) path += "index.html";
        String p = path.substring(1);
        Map<String, String> headers = new HashMap<>();
        headers.put("Cache-Control", "no-cache");
        try {
            InputStream in = getAssets().open(p);
            return new WebResourceResponse(mimeOf(p), "utf-8", 200, "OK", headers, in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", headers, new ByteArrayInputStream(new byte[0]));
        }
    }

    static String mimeOf(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js") || n.endsWith(".mjs")) return "text/javascript";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".webmanifest")) return "application/manifest+json";
        if (n.endsWith(".dxf")) return "application/dxf";
        if (n.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    // ---------- Datei wählen (Skizze: Kamera oder Galerie; Import: beliebige Datei) ----------
    private boolean chooseFile(ValueCallback<Uri[]> cb, WebChromeClient.FileChooserParams params) {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        fileCallback = cb;
        boolean image = false;
        for (String t : params.getAcceptTypes()) if (t != null && t.startsWith("image")) image = true;

        Intent get = new Intent(Intent.ACTION_GET_CONTENT);
        get.addCategory(Intent.CATEGORY_OPENABLE);
        get.setType(image ? "image/*" : "*/*");
        Intent chooser = Intent.createChooser(get, image ? "Skizze: Foto machen oder wählen" : "Datei wählen");

        cameraUri = null;
        if (image && Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, "Skizze_" + System.currentTimeMillis() + ".jpg");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Holz-CAD");
            try { cameraUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv); } catch (Exception e) { cameraUri = null; }
            if (cameraUri != null) {
                Intent cam = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                cam.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
                cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cam});
            }
        }
        try {
            startActivityForResult(chooser, REQ_FILE);
            return true;
        } catch (ActivityNotFoundException e) {
            fileCallback = null;
            dropCameraUri();
            toast("Keine App zum Auswählen gefunden");
            return false;
        }
    }

    private void dropCameraUri() {
        if (cameraUri != null) {
            try { getContentResolver().delete(cameraUri, null, null); } catch (Exception e) { /* egal */ }
            cameraUri = null;
        }
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req == REQ_FILE) {
            Uri[] res = null;
            if (result == RESULT_OK) {
                if (data != null && data.getData() != null) res = new Uri[]{data.getData()};
                else if (cameraUri != null) res = new Uri[]{cameraUri};
            }
            if (res == null || !res[0].equals(cameraUri)) dropCameraUri();
            cameraUri = null;
            if (fileCallback != null) fileCallback.onReceiveValue(res);
            fileCallback = null;
        } else if (req == REQ_SPEECH) {
            String text = "";
            if (result == RESULT_OK && data != null) {
                ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (r != null && !r.isEmpty()) text = r.get(0);
            }
            js("window.__holzcadSpeech && window.__holzcadSpeech(" + JSONObject.quote(text) + ")");
        }
    }

    private void js(String code) {
        runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    private void toast(String msg) {
        runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
    }

    // ---------- Zurück-Taste: erst Dialog/Zeichnung schließen, dann App ----------
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("window.__holzcadBack ? window.__holzcadBack() : false", v -> {
            if (!"true".equals(v)) finish();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    /** Wird im JavaScript als window.HolzCAD angeboten. */
    class Bridge {
        @JavascriptInterface
        public boolean hasSpeech() {
            return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).resolveActivity(getPackageManager()) != null;
        }

        @JavascriptInterface
        public void speech() {
            runOnUiThread(() -> {
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE");
                i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Detail beschreiben");
                try {
                    startActivityForResult(i, REQ_SPEECH);
                } catch (ActivityNotFoundException e) {
                    toast("Keine Spracherkennung auf dem Handy – Mikrofon der Tastatur nutzen");
                    js("window.__holzcadSpeech && window.__holzcadSpeech('')");
                }
            });
        }

        /** Speichert eine exportierte Datei in Downloads/Holz-CAD. */
        @JavascriptInterface
        public void saveFile(String name, String mime, String base64) {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            String safe = safeName(name);
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                    cv.put(MediaStore.Downloads.MIME_TYPE, mime == null || mime.isEmpty() ? mimeOf(safe) : mime);
                    cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Holz-CAD");
                    Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (u == null) throw new IOException("kein Speicherplatz");
                    try (OutputStream out = getContentResolver().openOutputStream(u)) { out.write(bytes); }
                    toast("Gespeichert: Downloads/Holz-CAD/" + safe);
                } else {
                    File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "");
                    dir.mkdirs();
                    File f = new File(dir, safe);
                    try (OutputStream out = new FileOutputStream(f)) { out.write(bytes); }
                    toast("Gespeichert: " + f.getAbsolutePath());
                }
            } catch (Exception e) {
                toast("Speichern fehlgeschlagen: " + e.getMessage());
            }
        }

        /** Teilt eine Datei (WhatsApp, Mail, …). */
        @JavascriptInterface
        public void shareFile(String name, String mime, String base64) {
            String safe = safeName(name);
            try {
                File dir = new File(getCacheDir(), "share");
                dir.mkdirs();
                File f = new File(dir, safe);
                try (OutputStream out = new FileOutputStream(f)) { out.write(Base64.decode(base64, Base64.DEFAULT)); }
                Uri u = Uri.parse("content://" + ShareProvider.AUTHORITY + "/" + Uri.encode(safe));
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(mime == null || mime.isEmpty() ? mimeOf(safe) : mime);
                send.putExtra(Intent.EXTRA_STREAM, u);
                send.setClipData(ClipData.newRawUri(safe, u));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> {
                    try { startActivity(Intent.createChooser(send, "Zeichnung teilen")); }
                    catch (ActivityNotFoundException e) { toast("Keine App zum Teilen gefunden"); }
                });
            } catch (Exception e) {
                toast("Teilen fehlgeschlagen: " + e.getMessage());
            }
        }

        /** Übergibt Auftrag (und Skizze) an die Claude-App bzw. ins Teilen-Menü. Rückgabe: "claude", "chooser" oder "". */
        @JavascriptInterface
        public String shareToClaude(String text, String jpegBase64) {
            try {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.putExtra(Intent.EXTRA_TEXT, text);
                if (jpegBase64 != null && !jpegBase64.isEmpty()) {
                    File dir = new File(getCacheDir(), "share");
                    dir.mkdirs();
                    String name = "Skizze.jpg";
                    try (OutputStream out = new FileOutputStream(new File(dir, name))) { out.write(Base64.decode(jpegBase64, Base64.DEFAULT)); }
                    Uri u = Uri.parse("content://" + ShareProvider.AUTHORITY + "/" + name);
                    send.setType("image/jpeg");
                    send.putExtra(Intent.EXTRA_STREAM, u);
                    send.setClipData(ClipData.newRawUri(name, u));
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } else {
                    send.setType("text/plain");
                }
                Intent direct = new Intent(send).setPackage(CLAUDE_PKG);
                final boolean hasClaude = direct.resolveActivity(getPackageManager()) != null;
                runOnUiThread(() -> {
                    try {
                        startActivity(hasClaude ? direct : Intent.createChooser(send, "An Claude senden"));
                    } catch (ActivityNotFoundException e) {
                        toast("Keine passende App gefunden – Claude-App installieren oder claude.ai im Browser öffnen");
                    }
                });
                return hasClaude ? "claude" : "chooser";
            } catch (Exception e) {
                toast("Übergabe fehlgeschlagen: " + e.getMessage());
                return "";
            }
        }

        @JavascriptInterface
        public void copyText(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Holz-CAD Auftrag", text));
            });
        }

        /** Liest die Zwischenablage (nur solange die App im Vordergrund ist). */
        @JavascriptInterface
        public String readClipboard() {
            AtomicReference<String> res = new AtomicReference<>("");
            CountDownLatch done = new CountDownLatch(1);
            runOnUiThread(() -> {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData c = cm.getPrimaryClip();
                    if (c != null && c.getItemCount() > 0) {
                        CharSequence t = c.getItemAt(0).coerceToText(MainActivity.this);
                        if (t != null) res.set(t.toString());
                    }
                } catch (Exception e) { /* kein Zugriff */ }
                done.countDown();
            });
            try { done.await(2, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            return res.get();
        }

        /** Druckt bzw. erzeugt ein PDF (Android-Druckdialog, A4 quer). */
        @JavascriptInterface
        public void print(String title) {
            runOnUiThread(() -> {
                PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                String job = title == null || title.isEmpty() ? "Holz-CAD" : title;
                pm.print(job, web.createPrintDocumentAdapter(job),
                        new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape()).build());
            });
        }
    }

    static String safeName(String name) {
        String n = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\n\\r]+", "_").trim();
        return n.isEmpty() ? "zeichnung" : n;
    }
}
