package tv.horizon;

import java.util.*;

/**
 * Tests for the home row. They run on a computer, with no TV and no test library: build.sh runs main(),
 * and any failed check stops the build.
 */
public class AppRowTest {
    /** Fails the build if the two values differ. */
    static void eq(Object want, Object got) { if (!want.equals(got)) throw new AssertionError("want " + want + " got " + got); }
    /** Short way to make an app: package name, then display name. */
    static AppRow.App a(String p, String n) { return new AppRow.App(p, n); }
    public static void main(String[] x) {
        // A made-up TV with seven apps, listed in no particular order.
        List<AppRow.App> in = Arrays.asList(a("z", "zeta"), a("com.netflix.ninja", "Netflix"), a("b", "Beta"),
            a("com.google.android.youtube.tv", "YouTube"), a("c", "alpha"), a("d", "Delta"), a("e", "Echo"));
        // Streaming apps come first in the preferred order, then the others by name. The seventh is left out.
        StringBuilder s = new StringBuilder();
        for (AppRow.App r : AppRow.pick(in)) s.append(r.name).append(' ');
        eq("YouTube Netflix alpha Beta Delta Echo ", s.toString());
        // Fewer than six apps, or none at all, is fine.
        eq(2, AppRow.pick(in.subList(0, 2)).size());
        eq(0, AppRow.pick(new ArrayList<AppRow.App>()).size());
        // Saving and loading gives back the same row, and nothing saved gives an empty one.
        eq(in, AppRow.load(AppRow.save(in)));
        eq(0, AppRow.load("").size());
        // A tab inside a name would break the saved format, so it becomes a space.
        eq("a b", AppRow.load(AppRow.save(Arrays.asList(a("p", "a\tb")))).get(0).name);
        // A row the person has edited keeps its order, drops uninstalled apps and isn't refilled.
        List<AppRow.App> mine = Arrays.asList(a("e", "Echo"), a("gone", "Gone"), a("b", "Old name"));
        eq(Arrays.asList(a("e", "Echo"), a("b", "Beta")), AppRow.keep(mine, in));
        eq(0, AppRow.keep(new ArrayList<AppRow.App>(), in).size());
        // Moving swaps neighbours and stops at the ends.
        List<AppRow.App> three = Arrays.asList(a("1", "1"), a("2", "2"), a("3", "3"));
        eq(Arrays.asList(a("2", "2"), a("1", "1"), a("3", "3")), AppRow.move(three, "2", -1));
        eq(three, AppRow.move(three, "1", -1));
        eq(three, AppRow.move(three, "3", 1));
        eq(three, AppRow.move(three, "missing", 1));
        eq(Arrays.asList(a("1", "1"), a("3", "3")), AppRow.remove(three, "2"));
        System.out.println("AppRow: all checks passed");
    }
}
