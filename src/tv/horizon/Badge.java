package tv.horizon;

import android.graphics.*;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/** An app's icon as a round picture, with the colour that suits it. Made once per app, off the main thread. */
final class Badge {
    // Used for icons that are only black, white or grey.
    private static final int PLAIN = 0xff4fa9b8;
    // Icons are checked for their shape at this many pixels across.
    private static final int SAMPLE = 96;
    final Bitmap picture;
    final int color;

    /** Size is the width in real pixels. */
    Badge(Drawable icon, int size) {
        color = colorOf(icon);
        picture = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(picture);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, size, size, Sky.mix(color, 0xffffffff, .2f), Sky.mix(color, 0xff000000, .6f),
            Shader.TileMode.CLAMP));
        c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        Drawable back = null, front = null;
        if (icon instanceof AdaptiveIconDrawable) {
            back = ((AdaptiveIconDrawable) icon).getBackground();
            front = ((AdaptiveIconDrawable) icon).getForeground();
        }
        if (back != null && front != null) {
            // Newer icons come as two layers made to be cut to any shape, with a quarter spare on each side.
            Bitmap square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas s = new Canvas(square);
            int spare = size / 4;
            back.setBounds(-spare, -spare, size + spare, size + spare);
            back.draw(s);
            front.setBounds(-spare, -spare, size + spare, size + spare);
            front.draw(s);
            Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
            cut.setShader(new BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            c.drawCircle(size / 2f, size / 2f, size / 2f, cut);
            square.recycle();
        } else if (!fill(c, icon, size)) {
            // Older icons can be any shape, so they sit inside the circle, small enough for their corners to fit.
            int edge = Math.round(size * .19f);
            icon.setBounds(edge, edge, size - edge, size - edge);
            icon.draw(c);
        }
    }

    /**
     * Many older icons are a solid square, which looks odd as a square inside a circle. For those, carry the
     * square's own edge colour out to the circle. False if the icon isn't a solid square.
     */
    private static boolean fill(Canvas c, Drawable icon, int size) {
        Bitmap b = Bitmap.createBitmap(SAMPLE, SAMPLE, Bitmap.Config.ARGB_8888);
        icon.setBounds(0, 0, SAMPLE, SAMPLE);
        icon.draw(new Canvas(b));
        int[] dots = new int[SAMPLE * SAMPLE];
        b.getPixels(dots, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE);
        b.recycle();
        int[] box = square(dots, SAMPLE);
        if (box == null) return false;
        Bitmap whole = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas w = new Canvas(whole);
        // With one plain edge colour the icon can be a little smaller than the circle, so nothing gets cut off.
        // Otherwise it has to reach the circle's edge.
        w.drawColor(box[4]);
        float room = box[5] == 1 ? size * .88f : size;
        float scale = room / Math.max(box[2] - box[0], box[3] - box[1]);
        w.translate(size / 2f, size / 2f);
        w.scale(scale, scale);
        w.translate(-(box[0] + box[2]) / 2f, -(box[1] + box[3]) / 2f);
        // Draw from the original at full sharpness, not from the small sample.
        icon.setBounds(0, 0, SAMPLE, SAMPLE);
        icon.draw(w);
        Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        cut.setShader(new BitmapShader(whole, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        c.drawCircle(size / 2f, size / 2f, size / 2f, cut);
        whole.recycle();
        return true;
    }

    /**
     * Looks for a solid square (rounded corners are fine) in a small picture of an icon.
     * Gives its left, top, right and bottom, its edge colour, and 1 if that colour is the same on all sides.
     * Null if the icon is some other shape.
     */
    static int[] square(int[] dots, int n) {
        int left = n, top = n, right = 0, bottom = 0;
        for (int i = 0; i < dots.length; i++) if (dots[i] >>> 24 > 200) {
            left = Math.min(left, i % n);
            right = Math.max(right, i % n + 1);
            top = Math.min(top, i / n);
            bottom = Math.max(bottom, i / n + 1);
        }
        int wide = right - left, high = bottom - top;
        if (wide < n / 2 || Math.abs(wide - high) > n / 12) return null;
        // Walk along the middle of each side, just inside it. Every dot has to be solid.
        int in = Math.max(1, n / 24), first = 0;
        boolean same = true;
        for (int i = 3; i <= 7; i++) {
            int x = left + wide * i / 10, y = top + high * i / 10;
            int[] edge = { dots[(top + in) * n + x], dots[(bottom - 1 - in) * n + x], dots[y * n + left + in], dots[y * n + right - 1 - in] };
            for (int d : edge) {
                if (d >>> 24 <= 200) return null;
                if (first == 0) first = d | 0xff000000;
                for (int s = 0; s < 24; s += 8) if (Math.abs((d >> s & 255) - (first >> s & 255)) > 24) same = false;
            }
        }
        return new int[] { left, top, right, bottom, first, same ? 1 : 0 };
    }

    /** The average of the icon's strong colours. Pale and grey parts hardly count. */
    private static int colorOf(Drawable icon) {
        Bitmap b = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
        icon.setBounds(0, 0, 24, 24);
        icon.draw(new Canvas(b));
        int[] dots = new int[24 * 24];
        b.getPixels(dots, 0, 24, 0, 0, 24, 24);
        b.recycle();
        return strongest(dots);
    }

    static int strongest(int[] dots) {
        float r = 0, g = 0, b = 0, sum = 0;
        for (int d : dots) {
            int dr = d >> 16 & 255, dg = d >> 8 & 255, db = d & 255;
            float strength = (Math.max(dr, Math.max(dg, db)) - Math.min(dr, Math.min(dg, db))) / 255f;
            float weight = strength * strength * (d >>> 24);
            r += dr * weight;
            g += dg * weight;
            b += db * weight;
            sum += weight;
        }
        // Too little colour in the whole icon to mean anything.
        if (sum < dots.length * 3) return PLAIN;
        return 0xff000000 | Math.round(r / sum) << 16 | Math.round(g / sum) << 8 | Math.round(b / sum);
    }
}
