package tv.horizon;

/**
 * Works out what the sky looks like at a given time: its colours, and where the sun or moon is.
 * Plain Java, so it can be tested off the TV. SkyView does the drawing.
 */
final class Sky {
    // One line per moment of the day: hour, sky top, sky bottom, light, planet, stars (0 to 100).
    // Between two lines the colours are blended. The first and last line match, so midnight has no jump.
    private static final float[] HOURS = { 0, 4.8f, 6.4f, 8.5f, 13, 16.8f, 18.8f, 20.3f, 24 };
    private static final int[][] LOOKS = {
        { 0xff040716, 0xff172a58, 0xff8fb4e0, 0xff0a2a3c, 100 },
        { 0xff06102a, 0xff2a3a66, 0xff9aa0c8, 0xff0a2a3a, 90 },
        { 0xff163a5c, 0xffc98078, 0xffffd2a0, 0xff0f3442, 25 },
        { 0xff125a86, 0xff6fb4c8, 0xfffff0cf, 0xff0d4650, 0 },
        { 0xff0a5490, 0xff5fb0d6, 0xffffffff, 0xff0e4c58, 0 },
        { 0xff14507e, 0xffb7a88c, 0xffffe6b0, 0xff0d424c, 0 },
        { 0xff2a2352, 0xffd0685a, 0xffffc08a, 0xff122c3c, 20 },
        { 0xff0a1230, 0xff4a3568, 0xffc77f96, 0xff0c2434, 80 },
        { 0xff040716, 0xff172a58, 0xff8fb4e0, 0xff0a2a3c, 100 } };
    static final float SUNRISE = 5.7f, SUNSET = 19.5f;

    int top, bottom, light, planet;
    /** How visible the stars are, from 0 to 1. */
    float stars;
    /** The sun or moon, on the 1280 by 720 design grid. */
    float x, y;
    boolean night;

    /** Sets everything for an hour of the day. Hours outside 0 to 24 wrap round. */
    void set(float hour) {
        hour = ((hour % 24) + 24) % 24;
        int i = 1;
        while (HOURS[i] < hour) i++;
        float t = (hour - HOURS[i - 1]) / (HOURS[i] - HOURS[i - 1]);
        int[] a = LOOKS[i - 1], b = LOOKS[i];
        top = mix(a[0], b[0], t);
        bottom = mix(a[1], b[1], t);
        light = mix(a[2], b[2], t);
        planet = mix(a[3], b[3], t);
        stars = (a[4] + (b[4] - a[4]) * t) / 100;

        // The sun crosses the sky from left to right by day, and the moon does the same by night.
        night = hour < SUNRISE || hour > SUNSET;
        float day = SUNSET - SUNRISE;
        float p = night ? ((hour - SUNSET + 24) % 24) / (24 - day) : (hour - SUNRISE) / day;
        // Low at both ends, and just between the clock and the apps in the middle.
        x = 60 + p * 1160;
        y = 640 - (float) Math.sin(p * Math.PI) * 420;
    }

    /** Blends two colours: t is 0 for the first and 1 for the second. */
    static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int from = a >>> s & 255, to = b >>> s & 255;
            out |= Math.round(from + (to - from) * t) << s;
        }
        return out;
    }

    /** The same colour with a different solidity, from 0 (invisible) to 1 (solid). */
    static int fade(int color, float alpha) {
        return color & 0xffffff | Math.round(255 * Math.max(0, Math.min(1, alpha))) << 24;
    }
}
