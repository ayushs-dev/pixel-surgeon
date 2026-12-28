package tv.horizon;

import java.util.*;

public class AppRowTest {
    static void eq(Object want, Object got) { if (!want.equals(got)) throw new AssertionError("want " + want + " got " + got); }
    static AppRow.App a(String p, String n) { return new AppRow.App(p, n); }
    public static void main(String[] x) {
        List<AppRow.App> in = Arrays.asList(a("z", "zeta"), a("com.netflix.ninja", "Netflix"), a("b", "Beta"),
            a("com.google.android.youtube.tv", "YouTube"), a("c", "alpha"), a("d", "Delta"), a("e", "Echo"));
        StringBuilder s = new StringBuilder();
        for (AppRow.App r : AppRow.pick(in)) s.append(r.name).append(' ');
        eq("YouTube Netflix alpha Beta Delta Echo ", s.toString());
        eq(2, AppRow.pick(in.subList(0, 2)).size());
        eq(0, AppRow.pick(new ArrayList<AppRow.App>()).size());
        eq(in, AppRow.load(AppRow.save(in)));
        eq(0, AppRow.load("").size());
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
