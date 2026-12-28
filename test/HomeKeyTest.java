package tv.horizon;

public class HomeKeyTest {
    static int opened;
    static HomeKey.Opener says(final boolean works) {
        return new HomeKey.Opener() { public boolean open() { opened++; return works; } };
    }
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] x) {
        HomeKey k = new HomeKey();
        check(k.onKey(true, 0, says(true)), "press is taken");
        check(k.onKey(true, 1, says(true)), "holding is taken");
        check(k.onKey(false, 0, says(true)), "release is taken");
        check(opened == 1, "one press opens once");
        check(!k.onKey(true, 0, says(false)), "press passes on if Horizon can't open");
        check(!k.onKey(true, 1, says(true)), "the rest of that press passes on too");
        check(!k.onKey(false, 0, says(true)), "and so does its release");
        check(!k.onKey(false, 0, says(true)), "a stray release passes on");
        check(k.onKey(true, 0, says(true)), "the next press works again");
        System.out.println("HomeKey: all checks passed");
    }
}
