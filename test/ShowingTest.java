package tv.horizon;

public class ShowingTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] x) {
        Showing s = new Showing();
        s.homePressed();
        check(s.failed(), "Home, and Horizon never appears");
        s.started();
        check(!s.failed(), "Home, then Horizon appears");
        s.stopped();
        check(!s.failed(), "Home, then an app opened within 3 seconds");
        s.homePressed();
        check(s.failed(), "a later press starts again");
        s.started();
        s.homePressed();
        check(!s.failed(), "Home while Horizon is already in front");
        s.stopped();
        check(!s.failed(), "and then an app opened within 3 seconds");
        System.out.println("Showing: all checks passed");
    }
}
