package tv.horizon;

import java.util.Arrays;

/** Checks how icons are recognised: solid squares are carried out to the circle, other shapes are left alone. */
public class BadgeTest {
    static final int N = 96;

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    /** A made-up icon: a filled box on a see-through background. */
    static int[] box(int left, int top, int right, int bottom, int color) {
        int[] dots = new int[N * N];
        for (int y = top; y < bottom; y++) for (int x = left; x < right; x++) dots[y * N + x] = color;
        return dots;
    }

    public static void main(String[] args) {
        int[] found = Badge.square(box(8, 8, 88, 88, 0xffff0000), N);
        check(Arrays.equals(found, new int[] { 8, 8, 88, 88, 0xffff0000, 1 }), "a red square with space around it");

        // A square in two colours has no single edge colour.
        int[] two = box(0, 0, 96, 96, 0xffff0000);
        Arrays.fill(two, N * 48, N * N, 0xff0000ff);
        check(Badge.square(two, N)[5] == 0, "two colours are noticed");

        check(Badge.square(box(0, 30, 96, 66, 0xffffffff), N) == null, "a wide logo is not a square");
        check(Badge.square(new int[N * N], N) == null, "an empty icon is not a square");
        // A plus sign fills a square's width and height, but not its sides.
        int[] plus = box(44, 0, 52, 96, 0xffffffff), bar = box(0, 44, 96, 52, 0xffffffff);
        for (int i = 0; i < plus.length; i++) plus[i] |= bar[i];
        check(Badge.square(plus, N) == null, "a plus sign is not a square");

        // The colour comes from the strong parts of an icon, and grey icons get the standard one.
        check(Badge.strongest(box(0, 0, 96, 40, 0xffff0000)) == 0xffff0000, "red icon gives red");
        check(Badge.strongest(box(0, 0, 96, 96, 0xff808080)) == 0xff4fa9b8, "grey icon gives the standard colour");
        System.out.println("Badge: all checks passed");
    }
}
