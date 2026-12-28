package tv.horizon;

/** Remembers whether Horizon has been on screen since the last Home press. Plain Java, so it can be tested off the TV. */
final class Showing {
    // now = on screen at this moment; sincePress = on screen at any time since the last press.
    private boolean now, sincePress;

    void started() { now = true; sincePress = true; }
    void stopped() { now = false; }
    /** If Horizon is already in front, it counts as shown straight away. */
    void homePressed() { sincePress = now; }

    /** True only if Horizon never came up after the press. Leaving it for an app doesn't count. */
    boolean failed() { return !sincePress; }
}
