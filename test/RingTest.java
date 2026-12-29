package tv.horizon;

/** Checks the ring of apps: which app is on top, how it wraps round, and that it comes to rest. */
public class RingTest {
    static void eq(Object want, Object got) {
        if (!want.equals(got)) throw new AssertionError("wanted " + want + " but got " + got);
    }

    public static void main(String[] args) {
        Ring r = new Ring();
        // An empty ring must not crash anything.
        r.set(0, 0);
        eq(-1, r.selected());
        eq(false, r.turn(1));

        // Six apps go all the way round, in both directions.
        r.set(6, 0);
        eq(true, r.turn(-1));
        eq(5, r.selected());
        r.turn(1);
        r.turn(1);
        eq(1, r.selected());

        // It moves smoothly, doesn't overshoot, and stops.
        float was = r.spin;
        int frames = 0;
        while (r.step(1 / 60f)) {
            if (r.spin < was || r.spin > 1) throw new AssertionError("went the wrong way or too far: " + r.spin);
            was = r.spin;
            if (++frames > 90) throw new AssertionError("still moving after a second and a half");
        }
        eq(1f, r.spin);
        eq(0f, r.offset(1));
        eq(-1f, r.offset(0));
        // The last app sits just left of the first one.
        eq(-2f, r.offset(5));

        // A short ring has two ends.
        r.set(3, 2);
        eq(false, r.turn(1));
        eq(2, r.selected());
        eq(-2f, r.offset(0));
        // Asking for an app that isn't there gives the nearest one.
        r.set(3, 9);
        eq(2, r.selected());
        System.out.println("Ring: all checks passed");
    }
}
