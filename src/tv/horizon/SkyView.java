package tv.horizon;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;
import java.util.TimeZone;

/**
 * The moving picture behind everything: sky, stars, sun or moon, and the planet.
 *
 * The sky follows the real time of day. On top of that, the sun drifts slowly back and forth, so there is
 * always some life in it. To stay light, the drift is drawn about four times a second, not sixty, and it
 * stops completely while something else is in front of Horizon.
 */
final class SkyView extends View {
    /** The planet, on the design grid. OrbitView uses the same centre for the ring of apps. */
    static final float CENTRE_X = 640, CENTRE_Y = 1130, PLANET = 620;
    // Milliseconds between frames of the slow drift.
    private static final long CALM = 250;
    // One drift there and back takes this many milliseconds, and moves the sky's clock by DRIFT hours each way.
    private static final float SWAY = 160000;
    private static final float DRIFT = .7f;
    // The sun glides into place over this many milliseconds each time Horizon opens.
    private static final float ARRIVE = 1800;
    // The faint light along the horizon passes through these colours, so the night sky changes too.
    private static final int[] AIR = { 0xff2fb8b0, 0xff5a6cf0, 0xffb055c8, 0xff3f8fe0 };

    private final Sky sky = new Sky();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint back = new Paint(Paint.DITHER_FLAG);
    private final Paint ground = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint soft = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final RectF spot = new RectF();
    private final Path moon = new Path();
    private final Bitmap halo = halo();
    // Three groups of stars, each a list of x, y pairs. Each group twinkles at its own moment.
    private final float[][] stars = new float[3][];
    private float unit = 1, spin;
    private int tint = 0xff7fe0ea, backTop, backBottom, groundTop, rimTint;
    private long opened;
    // showing = on screen; resting = still partly visible perhaps, but another screen is in front.
    private boolean showing, resting;
    // Asks for the next frame. There is only ever one waiting.
    private final Runnable tick = new Runnable() {
        @Override public void run() { invalidate(); }
    };
    /** For tests and pictures: an hour to show instead of the real time, or -1. */
    float pretend = -1;

    SkyView(Context c) {
        super(c);
        // A fixed starting number gives the same stars every time.
        Random r = new Random(77);
        for (int g = 0; g < stars.length; g++) {
            stars[g] = new float[320];
            for (int i = 0; i < stars[g].length; i += 2) {
                // Spread over a band around the planet, so there are always stars as the sky turns.
                double angle = r.nextDouble() * Math.PI * 2, far = 640 + r.nextDouble() * 700;
                stars[g][i] = (float) (Math.sin(angle) * far);
                stars[g][i + 1] = (float) (-Math.cos(angle) * far);
            }
        }
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(4);
        // The moon is a disc with a bite taken out of it.
        Path bite = new Path();
        moon.addCircle(0, 0, 24, Path.Direction.CW);
        bite.addCircle(-11, -7, 21, Path.Direction.CW);
        moon.op(bite, Path.Op.DIFFERENCE);
    }

    /** A small soft white spot. Stretched and coloured, it makes every glow on the screen. */
    static Bitmap halo() {
        Bitmap b = Bitmap.createBitmap(128, 128, Bitmap.Config.ALPHA_8);
        Paint p = new Paint();
        p.setShader(new RadialGradient(64, 64, 64, new int[] { 0xffffffff, 0x73ffffff, 0x26ffffff, 0x00ffffff },
            new float[] { 0, .3f, .6f, 1 }, Shader.TileMode.CLAMP));
        new Canvas(b).drawRect(0, 0, 128, 128, p);
        return b;
    }

    /** Called by the ring of apps while it turns: the stars turn with it, and the planet's edge takes the app's colour. */
    void follow(float spin, int tint) {
        this.spin = spin;
        this.tint = tint;
        invalidate();
    }

    /** Android calls this when the screen is shown or covered. */
    @Override public void onVisibilityAggregated(boolean visible) {
        super.onVisibilityAggregated(visible);
        if (visible && !showing) opened = SystemClock.uptimeMillis();
        showing = visible;
        removeCallbacks(tick);
        if (visible) invalidate();
    }

    /**
     * Pauses or restarts the drift. Some screens, such as the TV's Settings, don't fully cover Horizon as far
     * as Android is concerned, so being invisible isn't enough to go by.
     */
    void rest(boolean on) {
        resting = on;
        removeCallbacks(tick);
        if (!on) invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) { unit = w / 1280f; }

    /** The hour of the day as a number, such as 18.5 for half past six in the evening. */
    private float hour() {
        if (pretend >= 0) return pretend;
        long now = System.currentTimeMillis();
        return (now + TimeZone.getDefault().getOffset(now)) % 86400000L / 3600000f;
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float left = Math.max(0, 1 - (now - opened) / ARRIVE);
        // Start about an hour and a half back, and slow down on arrival. Then drift gently round the real time.
        float sway = (float) Math.sin((now - opened) / SWAY * 2 * Math.PI);
        sky.set(hour() - 1.5f * left * left * left + DRIFT * sway);

        c.save();
        c.scale(unit, unit);
        // Gradients are rebuilt only when their colours have changed.
        if (backTop != sky.top || backBottom != sky.bottom) {
            backTop = sky.top;
            backBottom = sky.bottom;
            back.setShader(new LinearGradient(0, 0, 0, 640, backTop, backBottom, Shader.TileMode.CLAMP));
        }
        c.drawRect(0, 0, 1280, 720, back);
        drawStars(c, now);
        glow(c, 640, 560, 900, 330, air(now), .2f + .14f * sky.stars);
        drawSun(c);
        drawPlanet(c);
        c.restore();

        removeCallbacks(tick);
        if (!showing || resting) return;
        // Full speed while the sun glides in, then calm.
        if (left > 0) postOnAnimation(tick);
        else postDelayed(tick, CALM);
    }

    private void drawStars(Canvas c, long now) {
        if (sky.stars < .02f) return;
        c.save();
        c.translate(CENTRE_X, CENTRE_Y);
        // The sky turns with the apps, plus a very slow turn of its own.
        c.rotate(-spin * 9 - (now - opened) / 8000f % 360);
        for (int g = 0; g < stars.length; g++) {
            float twinkle = .65f + .35f * (float) Math.sin(now / 1100f + g * 2.1f);
            fill.setColor(Sky.fade(0xffeaf6ff, sky.stars * twinkle));
            fill.setStrokeCap(Paint.Cap.ROUND);
            fill.setStrokeWidth(1.3f + g * .8f);
            c.drawPoints(stars[g], fill);
        }
        c.restore();
    }

    private void drawSun(Canvas c) {
        glow(c, sky.x, sky.y, sky.night ? 260 : 460, sky.night ? 200 : 300, sky.light, sky.night ? .4f : .6f);
        fill.setColor(Sky.mix(sky.light, 0xffffffff, .6f));
        if (sky.night) {
            c.save();
            c.translate(sky.x, sky.y);
            c.drawPath(moon, fill);
            c.restore();
        } else c.drawCircle(sky.x, sky.y, 28, fill);
    }

    private void drawPlanet(Canvas c) {
        if (groundTop != sky.planet) {
            groundTop = sky.planet;
            ground.setShader(new LinearGradient(0, 510, 0, 720, groundTop, 0xff02131a, Shader.TileMode.CLAMP));
        }
        c.drawCircle(CENTRE_X, CENTRE_Y, PLANET, ground);
        if (rimTint != tint) {
            rimTint = tint;
            rim.setShader(new LinearGradient(220, 0, 1060, 0,
                new int[] { Sky.fade(tint, 0), tint, 0xfffff6e6, Sky.fade(tint, 0) },
                new float[] { 0, .4f, .6f, 1 }, Shader.TileMode.CLAMP));
        }
        c.drawCircle(CENTRE_X, CENTRE_Y, PLANET, rim);
    }

    /** The colour of the faint light along the horizon. A full round of the colours takes two minutes. */
    private static int air(long now) {
        float at = now % 120000 / 120000f * AIR.length;
        int i = (int) at;
        return Sky.mix(AIR[i], AIR[(i + 1) % AIR.length], at - i);
    }

    private void glow(Canvas c, float x, float y, float w, float h, int color, float alpha) {
        spot.set(x - w, y - h, x + w, y + h);
        soft.setColor(Sky.fade(color, alpha));
        c.drawBitmap(halo, null, spot, soft);
    }
}
