package tv.horizon;

/** Decides who gets a Home press. Plain Java, so it can be tested off the TV. */
final class HomeKey {
    /** Tries to open Horizon, and returns true if Android accepted. */
    interface Opener { boolean open(); }

    // True from a press we took until its release.
    private boolean ours;

    /** Returns true if Horizon takes the event, false if the TV should handle it as usual. */
    boolean onKey(boolean down, int repeat, Opener horizon) {
        // Decide once, on the first press. The repeats and the release must follow the same decision,
        // or the TV would see half a button press.
        if (down && repeat == 0) ours = horizon.open();
        boolean taken = ours;
        if (!down) ours = false;
        return taken;
    }
}
