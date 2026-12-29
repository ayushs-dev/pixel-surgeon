package tv.horizon;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Choreographer;
import android.view.KeyEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The ring of apps. Left and right turn it, and the app at the top is the selected one.
 *
 * Android sees this as a single button, whose tag is the selected app's package name. The whole ring is
 * drawn here from ready-made round pictures, which is much lighter than moving six separate views.
 * It draws only while something moves, then rests.
 */
final class OrbitView extends View implements Choreographer.FrameCallback {
    // On the design grid: the ring's radius, a resting and a selected app, and the angle between two apps.
    private static final float RING = 780, SMALL = 52, BIG = 88, ANGLE = .26f;
    // Apps further than this from the top are out of sight, and fade out just before it.
    private static final float EDGE = 2.95f;

    private final Ring ring = new Ring();
    private final SkyView sky;
    private final Map<String, Badge> badges;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint art = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint soft = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final TextPaint words = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap halo = SkyView.halo();
    private final RectF spot = new RectF();
    private List<AppRow.App> apps = new ArrayList<AppRow.App>();
    private float unit = 1;
    private long last;
    private boolean moving;
    // Goes from 0 to 1 while the ring has the selection, so the white outline fades in and out.
    private float lit;
    // The app being opened, and how far its colour has spread over the screen, from 0 to 1.
    private String opening;
    private float spread;
    // Clears the colour if the app never appears, so the screen can't get stuck on it.
    private final Runnable giveUp = new Runnable() {
        @Override public void run() { rest(); }
    };

    OrbitView(Context c, SkyView sky, Map<String, Badge> badges, Typeface face) {
        super(c);
        this.sky = sky;
        this.badges = badges;
        words.setTypeface(face);
        words.setTextAlign(Paint.Align.CENTER);
        line.setStyle(Paint.Style.STROKE);
        setFocusable(true);
        setClickable(true);
        setDefaultFocusHighlightEnabled(false);
        // If nothing is selected when the screen appears, Android starts here.
        setFocusedByDefault(true);
    }

    /** Shows these apps with one of them already at the top. */
    void show(List<AppRow.App> apps, int selected) {
        this.apps = apps;
        ring.set(apps.size(), selected);
        settle();
    }

    /** Draws again, for example when the pictures have loaded. */
    void refresh() { move(); }

    AppRow.App selected() { return apps.isEmpty() ? null : apps.get(ring.selected()); }

    /** Fills the screen with the app's colour while the app loads, so there is an answer straight away. */
    void opening(String name) {
        opening = name;
        spread = 0;
        removeCallbacks(giveUp);
        postDelayed(giveUp, 8000);
        move();
    }

    /** Back to the ring, once Horizon is on screen again or the app didn't open. */
    void rest() {
        removeCallbacks(giveUp);
        opening = null;
        spread = 0;
        invalidate();
    }

    @Override public boolean onKeyDown(int code, KeyEvent e) {
        int by = code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : code == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        // OK and holding OK are handled by Android, and up and down move the selection as usual.
        if (by == 0) return super.onKeyDown(code, e);
        if (ring.turn(by)) settle();
        // Taken even at the end of a short ring, so the selection can't jump somewhere odd.
        return true;
    }

    /** Remembers the selected app, reads its name out for screen readers, and starts the movement. */
    private void settle() {
        AppRow.App app = selected();
        setTag(app == null ? null : app.pkg);
        setContentDescription(app == null ? null : app.name);
        move();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Button");
    }

    @Override protected void onFocusChanged(boolean on, int direction, Rect from) {
        super.onFocusChanged(on, direction, from);
        move();
    }

    /** This view covers the screen, so tell Android the selection is really at the top app. */
    @Override public void getFocusedRect(Rect r) {
        float y = SkyView.CENTRE_Y - RING;
        r.set(Math.round((640 - BIG) * unit), Math.round((y - BIG) * unit), Math.round((640 + BIG) * unit), Math.round((y + BIG) * unit));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { unit = w / 1280f; }

    // ---- movement ----

    private void move() {
        if (moving || !isAttachedToWindow()) { invalidate(); return; }
        moving = true;
        last = 0;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); move(); }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        moving = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    /** One step of whatever is moving. Android calls this just before each screen frame. */
    @Override public void doFrame(long now) {
        // After a hiccup, carry on smoothly instead of jumping ahead.
        float seconds = last == 0 ? 0 : Math.min(.05f, (now - last) / 1e9f);
        last = now;
        boolean more = ring.step(seconds);
        float want = isFocused() ? 1 : 0;
        lit += Math.max(-seconds * 7, Math.min(seconds * 7, want - lit));
        if (opening != null) spread = Math.min(1, spread + seconds * 3.2f);
        sky.follow(ring.spin, tint());
        invalidate();
        moving = more || lit != want || opening != null && spread < 1;
        if (moving) Choreographer.getInstance().postFrameCallback(this);
    }

    /** The colour for the planet's edge: a blend of the two apps nearest the top. */
    private int tint() {
        int out = 0xff7fe0ea;
        for (int i = 0; i < apps.size(); i++) {
            float near = 1 - Math.abs(ring.offset(i));
            if (near > 0) out = Sky.mix(out, color(i), near);
        }
        return out;
    }

    private int color(int app) {
        Badge b = badges.get(apps.get(app).pkg);
        return b == null ? 0xff4fa9b8 : b.color;
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas c) {
        c.save();
        c.scale(unit, unit);
        line.setStrokeWidth(1.5f);
        line.setColor(0x47c8e6ff);
        c.drawCircle(SkyView.CENTRE_X, SkyView.CENTRE_Y, RING, line);
        for (int i = 0; i < apps.size(); i++) drawApp(c, i);
        if (opening != null) drawOpening(c);
        c.restore();
    }

    private void drawApp(Canvas c, int i) {
        float o = ring.offset(i), far = Math.abs(o);
        if (far >= EDGE) return;
        float alpha = Math.min(1, (EDGE - far) * 2), near = Math.max(0, 1 - far);
        float r = SMALL + (BIG - SMALL) * near;
        float x = SkyView.CENTRE_X + (float) Math.sin(o * ANGLE) * RING;
        float y = SkyView.CENTRE_Y - (float) Math.cos(o * ANGLE) * RING;
        if (near > .02f) {
            spot.set(x - r * 2.1f, y - r * 2.1f, x + r * 2.1f, y + r * 2.1f);
            soft.setColor(Sky.fade(color(i), .75f * near));
            c.drawBitmap(halo, null, spot, soft);
        }
        drawBadge(c, i, x, y, r, alpha);
        line.setStrokeWidth(1.5f + 3 * near * lit);
        line.setColor(Sky.fade(0xffffffff, alpha * (.25f + .75f * near * lit)));
        c.drawCircle(x, y, r, line);
        // The name fades in as its app reaches the top.
        if (near > .5f) name(c, apps.get(i).name, 575, 36, (near - .5f) * 2);
    }

    private void drawBadge(Canvas c, int i, float x, float y, float r, float alpha) {
        Badge b = badges.get(apps.get(i).pkg);
        if (b != null) {
            spot.set(x - r, y - r, x + r, y + r);
            art.setAlpha(Math.round(255 * alpha));
            c.drawBitmap(b.picture, null, spot, art);
            return;
        }
        // The picture is still loading: show the first letter for a moment.
        disc.setColor(Sky.fade(0xff1d5866, alpha));
        c.drawCircle(x, y, r, disc);
        String name = apps.get(i).name;
        if (name.isEmpty()) return;
        words.setTextSize(r * .8f);
        words.setColor(Sky.fade(0xffffffff, alpha));
        c.drawText(name, 0, name.offsetByCodePoints(0, 1), x, y + r * .28f, words);
    }

    private void drawOpening(Canvas c) {
        int i = ring.selected();
        float left = 1 - spread, done = 1 - left * left * left;
        float y = SkyView.CENTRE_Y - RING;
        disc.setColor(Sky.mix(color(i), 0xff000000, .55f));
        c.drawCircle(640, y, BIG + done * 700, disc);
        drawBadge(c, i, 640, y, BIG + 22 * done, 1);
        name(c, "Opening " + opening, 575, 32, done);
    }

    private void name(Canvas c, String text, float y, float size, float alpha) {
        words.setTextSize(size);
        words.setColor(Sky.fade(0xffffffff, alpha));
        c.drawText(TextUtils.ellipsize(text, words, 560, TextUtils.TruncateAt.END).toString(), 640, y, words);
    }
}
