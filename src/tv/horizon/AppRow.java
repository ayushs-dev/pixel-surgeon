package tv.horizon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Decides which apps go in the home row. Plain Java, so it can be tested off the TV. */
final class AppRow {
    // How many tiles fit across the home screen.
    static final int SIZE = 6;

    /** An app: its package name (unique, used by Android) and the name people see. */
    static final class App {
        final String pkg, name;
        App(String pkg, String name) { this.pkg = pkg; this.name = name; }
        @Override public boolean equals(Object o) {
            return o instanceof App && ((App) o).pkg.equals(pkg) && ((App) o).name.equals(name);
        }
        @Override public int hashCode() { return pkg.hashCode(); }
    }

    // Package names of common streaming apps, in the order they should appear.
    // Add your own here to change what a new installation starts with.
    private static final String[] PREFERRED = {
        "com.google.android.youtube.tv", "com.netflix.ninja", "com.amazon.amazonvideo.livingroom",
        "com.spotify.tv.android", "com.disney.disneyplus", "in.startv.hotstar", "com.plexapp.android",
        "com.apple.atve.androidtv.appletv", "com.wbd.stream", "com.hulu.livingroomplus" };

    /** Well-known streaming apps first, then the rest by name. */
    static List<App> pick(List<App> installed) {
        List<App> row = new ArrayList<App>();
        for (String p : PREFERRED) for (App a : installed)
            if (a.pkg.equals(p) && row.size() < SIZE) row.add(a);
        for (App a : sorted(installed))
            if (row.size() < SIZE && !row.contains(a)) row.add(a);
        return row;
    }

    /** A row the person has edited: same order, without apps that are gone, with current names. */
    static List<App> keep(List<App> row, List<App> installed) {
        List<App> out = new ArrayList<App>();
        for (App r : row) for (App a : installed) if (a.pkg.equals(r.pkg)) out.add(a);
        return out;
    }

    /** The app's position in the list, or -1 if it isn't there. */
    static int find(List<App> apps, String pkg) {
        for (int i = 0; i < apps.size(); i++) if (apps.get(i).pkg.equals(pkg)) return i;
        return -1;
    }

    /** Swaps an app with its neighbour: by is -1 for left and 1 for right. At either end nothing happens. */
    static List<App> move(List<App> row, String pkg, int by) {
        List<App> out = new ArrayList<App>(row);
        int from = find(row, pkg), to = from + by;
        if (from >= 0 && to >= 0 && to < out.size()) Collections.swap(out, from, to);
        return out;
    }

    /** A copy of the row without this app. The app itself stays installed. */
    static List<App> remove(List<App> row, String pkg) {
        List<App> out = new ArrayList<App>(row);
        int i = find(row, pkg);
        if (i >= 0) out.remove(i);
        return out;
    }

    /** A copy in alphabetical order, ignoring capitals. */
    static List<App> sorted(List<App> apps) {
        List<App> out = new ArrayList<App>(apps);
        Collections.sort(out, new Comparator<App>() {
            @Override public int compare(App a, App b) { return a.name.compareToIgnoreCase(b.name); }
        });
        return out;
    }

    /** Turns the row into text for saving: one app a line, package and name separated by a tab. */
    static String save(List<App> apps) {
        StringBuilder s = new StringBuilder();
        for (App a : apps) s.append(a.pkg).append('\t').append(a.name.replaceAll("[\\t\\n]", " ")).append('\n');
        return s.toString();
    }

    /** Reads back what save wrote. Damaged lines are skipped rather than causing a crash. */
    static List<App> load(String saved) {
        List<App> out = new ArrayList<App>();
        for (String line : saved.split("\n")) {
            int t = line.indexOf('\t');
            if (t > 0) out.add(new App(line.substring(0, t), line.substring(t + 1)));
        }
        return out;
    }

    private AppRow() { }
}
