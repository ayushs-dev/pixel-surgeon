package tv.horizon;

import android.view.Choreographer;
import android.view.View;

/**
 * Grows or shrinks a tile over 150 ms, one step per screen frame.
 * Some TVs ship with Android's animator speed set to 0, which makes normal animations jump.
 */
final class Glide implements Choreographer.FrameCallback {
    private static final long LENGTH = 150000000L;
    private final View view;
    private float from = 1, to = 1;
    private long start;

    Glide(View view) { this.view = view; }

    void to(float scale) {
        if (scale == to) return;
        from = view.getScaleX();
        to = scale;
        start = 0;
        Choreographer.getInstance().removeFrameCallback(this);
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override public void doFrame(long now) {
        if (start == 0) start = now;
        float left = 1 - Math.min(1f, (now - start) / (float) LENGTH);
        float s = to + (from - to) * left * left * left;
        view.setScaleX(s);
        view.setScaleY(s);
        if (left > 0) Choreographer.getInstance().postFrameCallback(this);
    }
}
