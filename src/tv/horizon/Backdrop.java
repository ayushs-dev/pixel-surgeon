package tv.horizon;

import android.graphics.*;

/** Paints the horizon once into a bitmap, so the TV only ever copies a still picture. */
final class Backdrop {
    /** Returns the finished picture. Colours are written as 0xAARRGGBB, where AA is how solid they are. */
    static Bitmap paint() {
        Bitmap b = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        Shader.TileMode clamp = Shader.TileMode.CLAMP;

        // The sky: dark at the top, teal towards the horizon.
        p.setShader(new LinearGradient(0, 0, 0, 446, 0xff031a24, 0xff0d5a68, clamp));
        c.drawRect(0, 0, 1280, 720, p);

        // The sunrise: a round glow, squashed into a wide oval and moved behind the planet's edge.
        RadialGradient glow = new RadialGradient(0, 0, 620,
            new int[] { 0xf2ffe9c9, 0x73ffc79a, 0x00ffb98a }, new float[] { 0, .22f, 1 }, clamp);
        Matrix m = new Matrix();
        m.setScale(1, 300f / 620);
        m.postTranslate(860, 384);
        glow.setLocalMatrix(m);
        p.setShader(glow);
        c.drawRect(0, 0, 1280, 720, p);

        // The planet: a shallow curve, with everything below it filled in.
        Path land = new Path();
        land.moveTo(0, 470);
        land.quadTo(640, 270, 1280, 470);
        Path rim = new Path(land);
        land.lineTo(1280, 720);
        land.lineTo(0, 720);
        land.close();
        p.setShader(new LinearGradient(0, 370, 0, 720, 0xff062a35, 0xff02131a, clamp));
        c.drawPath(land, p);

        // The bright rim along the curve, fading out at both ends.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setShader(new LinearGradient(0, 0, 1280, 0,
            new int[] { 0x007fe0ea, 0xffa9f0f5, 0xfffff6e6, 0x007fe0ea }, new float[] { .12f, .45f, .64f, .92f }, clamp));
        c.drawPath(rim, p);
        return b;
    }

    private Backdrop() { }
}
