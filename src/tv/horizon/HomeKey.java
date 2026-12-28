package tv.horizon;

/** Decides who gets a Home press. Plain Java, so it can be tested off the TV. */
final class HomeKey {
    interface Opener { boolean open(); }

    private boolean ours;

    /** Returns true if Horizon takes the event, false if the TV should handle it as usual. */
    boolean onKey(boolean down, int repeat, Opener horizon) {
        if (down && repeat == 0) ours = horizon.open();
        boolean taken = ours;
        if (!down) ours = false;
        return taken;
    }
}
