package tv.horizon;

/** Checks the sky: day and night, a sun that moves, and no sudden jumps in colour. */
public class SkyTest {
    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    /** The biggest difference between two colours, in any of red, green and blue. */
    static int gap(int a, int b) {
        int most = 0;
        for (int s = 0; s < 24; s += 8) most = Math.max(most, Math.abs((a >> s & 255) - (b >> s & 255)));
        return most;
    }

    public static void main(String[] args) {
        Sky s = new Sky();
        s.set(13);
        check(!s.night && s.stars == 0, "sun and no stars at lunchtime");
        // The clock ends at about 185 and the selected app starts at 262, so the sun must pass between them.
        check(s.y - 28 > 185 && s.y + 28 < 262, "midday sun is clear of the clock and the apps");
        s.set(23.5f);
        check(s.night && s.stars > .8f, "moon and stars late at night");

        s.set(9);
        float morning = s.x;
        s.set(16);
        check(s.x > morning, "the sun moves from left to right");

        // Walk through a day in two-minute steps, past midnight, and look for jumps.
        s.set(0);
        int top = s.top, bottom = s.bottom;
        for (int i = 1; i <= 750; i++) {
            s.set(i / 30f);
            check(gap(top, s.top) <= 6 && gap(bottom, s.bottom) <= 6, "colours change gently at " + i / 30f);
            check(s.top >>> 24 == 255 && s.bottom >>> 24 == 255, "the sky is solid");
            top = s.top;
            bottom = s.bottom;
        }
        s.set(-1);
        int before = s.top;
        s.set(23);
        check(before == s.top, "an hour before midnight can be written as -1");
        check(Sky.fade(0xff123456, .5f) == 0x80123456, "fade keeps the colour");
        System.out.println("Sky: all checks passed");
    }
}
