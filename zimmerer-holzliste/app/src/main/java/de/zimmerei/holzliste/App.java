package de.zimmerei.holzliste;

import android.app.Application;
import android.content.Context;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Merkt sich einen Absturz (Fehlerbericht), damit er beim nächsten Öffnen angezeigt und geteilt werden kann. */
public class App extends Application {

    static final String DATEI = "absturz.txt";

    @Override
    public void onCreate() {
        super.onCreate();
        Thread.UncaughtExceptionHandler vorher = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try { merken(this, t, e); } catch (Throwable ignored) {}
            if (vorher != null) vorher.uncaughtException(t, e);
        });
    }

    static void merken(Context c, Thread t, Throwable e) throws Exception {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String version = "?";
        try { version = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception ignored) {}
        String s = "Materialliste " + version + " · Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ") · "
                + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.GERMANY).format(new Date()) + " · Thread " + t.getName() + "\n\n" + sw;
        try (FileOutputStream out = new FileOutputStream(new File(c.getFilesDir(), DATEI))) {
            out.write(s.getBytes(StandardCharsets.UTF_8));
        }
    }

    static File datei(Context c) { return new File(c.getFilesDir(), DATEI); }
}
