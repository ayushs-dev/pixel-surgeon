package tv.horizon;

/** Remembers whether Horizon has been on screen since the last Home press. Plain Java, so it can be tested off the TV. */
final class Showing {
    private boolean now, sincePress;

    void started() { now = true; sincePress = true; }
    void stopped() { now = false; }
    void homePressed() { sincePress = now; }

    /** True only if Horizon never came up after the press. Leaving it for an app doesn't count. */
    boolean failed() { return !sincePress; }
}
