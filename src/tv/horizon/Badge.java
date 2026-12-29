package tv.horizon;

import android.graphics.*;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/** An app's icon as a round picture, with the colour that suits it. Made once per app, off the main thread. */
final class Badge {
    // Used for icons that are only black, white or grey.
    private static final int PLAIN = 0xff4fa9b8;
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
        } else {
            // Older icons can be any shape, so they sit inside the circle, small enough for their corners to fit.
            int edge = Math.round(size * .19f);
            icon.setBounds(edge, edge, size - edge, size - edge);
            icon.draw(c);
        }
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
