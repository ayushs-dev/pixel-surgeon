package tv.horizon;

/**
 * The position of the ring of apps. Plain Java, so it can be tested off the TV.
 * "goal" is where the ring should end up and "spin" is where it is right now, both counted in apps.
 */
final class Ring {
    // With fewer apps than this, the ring has two ends instead of going all the way round.
    static final int FULL = 6;
    // Smaller turns faster. At 0.11 seconds the ring has all but arrived after half a second.
    private static final float EASE = .11f;

    private int size, goal;
    float spin;

    /** Starts again with this many apps, already resting on one of them. */
    void set(int size, int selected) {
        this.size = size;
        goal = Math.max(0, Math.min(selected, size - 1));
        spin = goal;
    }

    /** Which app is at the top, or -1 if there are none. */
    int selected() { return size == 0 ? -1 : ((goal % size) + size) % size; }

    /** Turns by one app: 1 for right, -1 for left. False at the end of a short ring. */
    boolean turn(int by) {
        int next = goal + by;
        if (size == 0 || size < FULL && (next < 0 || next >= size)) return false;
        goal = next;
        return true;
    }

    /** Moves a little towards the goal. The time since the last frame keeps the speed even. */
    boolean step(float seconds) {
        spin += (goal - spin) * (1 - (float) Math.exp(-seconds / EASE));
        if (Math.abs(goal - spin) < .002f) spin = goal;
        return spin != goal;
    }

    /** How far an app is from the top right now: 0 is the top, -1 is one place to the left. */
    float offset(int app) {
        float o = app - spin;
        // On a full ring, take the shorter way round.
        if (size >= FULL) o -= size * Math.round(o / size);
        return o;
    }
}
