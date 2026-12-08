package de.zimmerei.holzliste;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Karte zum Wischen: nach rechts = „✓ Erledigt“ (grün), nach links = „👁 Gesehen“ (orange). Darunter erscheint beim
 * Wischen die Farbe mit der Aktion; ab gut einem Drittel der Breite (oder schnellem Wisch) gilt es, sonst springt die Karte zurück.
 * Antippen bleibt normal (öffnen), senkrechtes Scrollen der Liste auch.
 */
final class WischKarte extends FrameLayout {

    interface Aktion { void gewischt(boolean nachRechts); }

    static final int GRUEN = 0xFF2E7D32, ORANGE = 0xFFE08600;

    private final View karte;
    private final TextView unten;
    private final Aktion aktion;
    private final String rechtsText, linksText;
    private final int slop;
    private float startX, startY;
    private long startZeit;
    private boolean wischt;
    /** Schon weggewischt (Animation läuft) – weitere Berührungen zählen nicht, sonst doppelt umgeschaltet. */
    private boolean fertig;

    WischKarte(Context c, View karte, String rechtsText, String linksText, Aktion aktion) {
        super(c);
        this.karte = karte;
        this.aktion = aktion;
        this.rechtsText = rechtsText;
        this.linksText = linksText;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        unten = Ui.text(c, "", 16, Ui.WEISS, true);
        int p = Ui.dp(c, 20);
        unten.setPadding(p, 0, p, 0);
        unten.setGravity(Gravity.CENTER_VERTICAL);
        unten.setVisibility(INVISIBLE);
        addView(unten, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ViewGroup.LayoutParams alt = karte.getLayoutParams();
        if (alt instanceof ViewGroup.MarginLayoutParams) setLayoutParams(new android.widget.LinearLayout.LayoutParams((ViewGroup.MarginLayoutParams) alt));
        karte.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(karte);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (fertig) return true;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = ev.getRawX(); startY = ev.getRawY(); startZeit = ev.getEventTime(); wischt = false;
                return false;
            case MotionEvent.ACTION_MOVE:
                float dx = ev.getRawX() - startX, dy = ev.getRawY() - startY;
                if (!wischt && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    wischt = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                }
                return wischt;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (fertig) return true;
        float dx = ev.getRawX() - startX;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!wischt && Math.abs(dx) > slop) {
                    wischt = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (wischt) verschieben(dx);
                return true;
            case MotionEvent.ACTION_UP:
                long dauer = Math.max(1, ev.getEventTime() - startZeit);
                boolean schnell = Math.abs(dx) > getWidth() / 5f && Math.abs(dx) / dauer > 1.2f;
                if (wischt && (Math.abs(dx) > getWidth() / 3f || schnell)) ausfuehren(dx > 0);
                else zurueck();
                wischt = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                zurueck();
                wischt = false;
                return true;
        }
        return super.onTouchEvent(ev);
    }

    private void verschieben(float dx) {
        karte.setTranslationX(dx);
        boolean rechts = dx > 0;
        unten.setVisibility(dx == 0 ? INVISIBLE : VISIBLE);
        unten.setText(rechts ? rechtsText : linksText);
        unten.setGravity((rechts ? Gravity.START : Gravity.END) | Gravity.CENTER_VERTICAL);
        unten.setBackground(Ui.rounded(rechts ? GRUEN : ORANGE, 0, Ui.dp(getContext(), 10), 0));
    }

    private void zurueck() {
        karte.animate().translationX(0).setDuration(150).withEndAction(() -> unten.setVisibility(INVISIBLE)).start();
    }

    /** Wischen zu Ende führen (auch für Tests ohne Fingerbewegung). */
    void ausfuehren(boolean nachRechts) {
        if (fertig) return;
        fertig = true;
        verschieben(nachRechts ? 1 : -1);
        float ziel = (nachRechts ? 1 : -1) * Math.max(getWidth(), 1);
        karte.animate().translationX(ziel).setDuration(160).withEndAction(() -> aktion.gewischt(nachRechts)).start();
    }
}
