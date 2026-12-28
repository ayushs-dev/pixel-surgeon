package tv.horizon;

/** Checks who gets a Home press: Horizon, or the TV as usual. */
public class HomeKeyTest {
    static int opened;
    /** Stands in for Android: pretends that opening Horizon works or fails, and counts the attempts. */
    static HomeKey.Opener says(final boolean works) {
        return new HomeKey.Opener() { public boolean open() { opened++; return works; } };
    }
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] x) {
        HomeKey k = new HomeKey();
        // A normal press: first press, repeats while held, then the release. Horizon takes all of it.
        check(k.onKey(true, 0, says(true)), "press is taken");
        check(k.onKey(true, 1, says(true)), "holding is taken");
        check(k.onKey(false, 0, says(true)), "release is taken");
        check(opened == 1, "one press opens once");
        // Horizon can't open: the whole press goes to the TV, so Home still does something.
        check(!k.onKey(true, 0, says(false)), "press passes on if Horizon can't open");
        check(!k.onKey(true, 1, says(true)), "the rest of that press passes on too");
        check(!k.onKey(false, 0, says(true)), "and so does its release");
        check(!k.onKey(false, 0, says(true)), "a stray release passes on");
        check(k.onKey(true, 0, says(true)), "the next press works again");
        System.out.println("HomeKey: all checks passed");
    }
}
