package tv.horizon;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Horizon home screen: everything you see, and what each button does.
 *
 * Reading order: onCreate builds the screen, refreshApps finds the apps, showRow draws the tiles, and
 * showDock draws the lower row (HDMI inputs, All apps, Settings, Google TV). The "looks" section at the
 * bottom holds the small helpers that style things.
 *
 * The layout is built in code rather than XML, which keeps the app small and in one place.
 * To see what it is doing on a TV, run "adb logcat -s Horizon".
 */
public class HomeActivity extends Activity {
    private static final String TAG = "Horizon";
    // Tiles per line in All apps.
    private static final int COLUMNS = 6;
    // Set by HomeKeyService when it opens this screen, so we know the Home button was used.
    static final String FROM_HOME_KEY = "home";
    // Shared with HomeKeyService, which checks that this screen really appeared.
    static final Showing SHOWING = new Showing();

    /** Real screen pixels per design unit. The design is drawn on a grid 1280 units wide. */
    private float unit;
    private Typeface light, regular, bold;
    private FrameLayout root;
    // row = the six app tiles; dock = the smaller buttons underneath.
    private LinearLayout row, dock;
    // The All apps page while it is open, otherwise null.
    private View allApps;
    // shown = the apps in the row now; installed = every app, for All apps.
    private List<AppRow.App> shown = new ArrayList<AppRow.App>();
    private List<AppRow.App> installed = new ArrayList<AppRow.App>();
    // True when opened by the Home button. Back then does nothing, as on any home screen.
    private boolean isHome;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        unit = getResources().getDisplayMetrics().widthPixels / 1280f;
        light = font(300);
        regular = font(400);
        bold = font(600);
        root = new FrameLayout(this);
        // Lets the selected tile grow past its own edges instead of being cut off.
        root.setClipChildren(false);
        root.setBackground(new BitmapDrawable(getResources(), Backdrop.paint()));

        root.addView(clock("H:mm", "h:mm", 104, light, 0xffe9f8fb), at(76, 44));
        root.addView(clock("EEEE d MMMM", "EEEE d MMMM", 24, regular, 0xffc5e6eb), at(76, 176));

        row = line();
        root.addView(row, at(76, 440));
        dock = line();
        root.addView(dock, at(76, 620));
        setContentView(root);

        // The last known row is drawn at once; the real list is read off the main thread.
        showDock();
        showRow(AppRow.load(prefs().getString("row", "")));
        select(prefs().getString("selected", null));
        noteLaunch(getIntent());
    }

    /** Runs each time the screen comes back, so newly installed or removed apps are noticed. */
    @Override protected void onStart() {
        super.onStart();
        SHOWING.started();
        refreshApps();
    }

    /** Runs instead of onCreate when Horizon is opened again while it is still in memory. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        noteLaunch(intent);
        closeAllApps();
    }

    /** Remembers the selection, because a TV short of memory often closes this screen. */
    @Override protected void onStop() {
        super.onStop();
        SHOWING.stopped();
        View v = getCurrentFocus();
        if (allApps == null && v != null && v.getTag() != null)
            prefs().edit().putString("selected", (String) v.getTag()).apply();
    }

    /** Selects a tile by its app's package name, or a lower button by its label. False if it isn't there. */
    private boolean select(String key) {
        View v = key == null ? null : row.findViewWithTag(key);
        if (v == null && key != null) v = dock.findViewWithTag(key);
        return v != null && v.requestFocus();
    }

    private void noteLaunch(Intent i) {
        isHome = i.hasCategory(Intent.CATEGORY_HOME) || i.getBooleanExtra(FROM_HOME_KEY, false);
        Log.i(TAG, isHome ? "opened by the Home button" : "opened as an app");
    }

    /** Back closes All apps. It leaves Horizon only if Horizon was opened like a normal app. */
    @Override public void onBackPressed() {
        if (allApps != null) closeAllApps();
        else if (!isHome) super.onBackPressed();
    }

    // ---- apps ----

    /**
     * Reads the installed apps on a second thread, because loading every name is slow and would freeze the
     * screen. The row is redrawn only if something changed. All drawing has to go back to the main thread.
     */
    private void refreshApps() {
        new Thread("apps") {
            @Override public void run() {
                final List<AppRow.App> found = readApps();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed()) return;
                        installed = AppRow.sorted(found);
                        // Once you have edited the row, keep your choices. Until then, choose the apps for you.
                        List<AppRow.App> next = prefs().getBoolean("edited", false)
                            ? AppRow.keep(shown, found) : AppRow.pick(found);
                        if (!next.equals(shown)) saveRow(next);
                    }
                });
            }
        }.start();
    }

    /** Everything that can be opened: TV apps first, then phone apps you installed yourself. */
    private List<AppRow.App> readApps() {
        PackageManager pm = getPackageManager();
        List<AppRow.App> out = new ArrayList<AppRow.App>();
        Set<String> seen = new HashSet<String>();
        // Leave Horizon itself out, and list an app once even if it appears in both groups.
        seen.add(getPackageName());
        for (String category : new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER })
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0))
                // Built-in apps without a TV version (Camera, Messaging) are leftovers from phone Android.
                if ((category.equals(Intent.CATEGORY_LEANBACK_LAUNCHER)
                        || (r.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0)
                        && seen.add(r.activityInfo.packageName))
                    out.add(new AppRow.App(r.activityInfo.packageName, r.loadLabel(pm).toString()));
        Log.i(TAG, out.size() + " apps found");
        return out;
    }

    private void saveRow(List<AppRow.App> apps) {
        prefs().edit().putString("row", AppRow.save(apps)).apply();
        showRow(apps);
    }

    private void showRow(List<AppRow.App> apps) {
        // Redrawing removes the old tiles, so remember which one was selected.
        View focused = row.getFocusedChild();
        int at = row.indexOfChild(focused);
        boolean first = shown.isEmpty();
        shown = apps;
        row.removeAllViews();
        for (int i = 0; i < apps.size(); i++) row.addView(tile(apps.get(i)), cell(i == 0 ? 0 : 20));
        // Don't steal the selection if it is somewhere else, such as All apps or the lower row.
        if (allApps != null || !first && at < 0) return;
        // Same app if it is still there, otherwise the tile now in that position.
        if (focused != null && select((String) focused.getTag())) return;
        if (apps.isEmpty()) dock.getChildAt(0).requestFocus();
        else row.getChildAt(Math.max(0, Math.min(at, apps.size() - 1))).requestFocus();
    }

    /** One app tile. OK opens the app, and holding OK opens the edit menu. */
    private View tile(final AppRow.App app) {
        TextView v = button(app.name, 22, bold, 22, 0x2b96dce8, 0x57c8f0f6);
        v.setMaxLines(2);
        v.setTag(app.pkg);
        final Glide glide = new Glide(v);
        v.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean on) {
                glide.to(on ? 1.12f : 1f);
            }
        });
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                PackageManager pm = getPackageManager();
                // Prefer the app's TV screen, and fall back to its phone screen.
                Intent i = pm.getLeanbackLaunchIntentForPackage(app.pkg);
                open(i != null ? i : pm.getLaunchIntentForPackage(app.pkg), app.name);
            }
        });
        v.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { edit(app); return true; }
        });
        return v;
    }

    /** Holding OK on a tile: change the home row. */
    private void edit(final AppRow.App app) {
        // The choices depend on whether the app is on the home row, and on where the menu was opened.
        final boolean inRow = AppRow.find(shown, app.pkg) >= 0;
        final String[] choices = !inRow ? new String[] { "Add to home" }
            : allApps != null ? new String[] { "Remove from home" }
            : new String[] { "Move left", "Move right", "Remove from home" };
        new AlertDialog.Builder(this, R.style.Menu).setTitle(app.name).setItems(choices, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int which) {
                List<AppRow.App> next;
                if (!inRow) {
                    if (shown.size() >= AppRow.SIZE) {
                        Toast.makeText(HomeActivity.this, "Home is full. Remove an app first.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    next = new ArrayList<AppRow.App>(shown);
                    next.add(app);
                // "Remove" is always the last choice for an app that is in the row.
                } else if (which == choices.length - 1) next = AppRow.remove(shown, app.pkg);
                else next = AppRow.move(shown, app.pkg, which == 0 ? -1 : 1);
                prefs().edit().putBoolean("edited", true).apply();
                saveRow(next);
            }
        }).show();
    }

    /** Opens something, or says so on screen. One broken app must never crash the home screen. */
    private void open(Intent i, String name) {
        try {
            if (i == null) throw new IllegalStateException("nothing to open");
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            Log.i(TAG, "opened " + name);
        } catch (RuntimeException e) {
            Log.w(TAG, "could not open " + name, e);
            Toast.makeText(this, name + " can't be opened from here", Toast.LENGTH_SHORT).show();
        }
    }

    // ---- inputs, All apps, Settings ----

    /** Fills the lower row. It is built once, when the screen is created. */
    private void showDock() {
        for (final TvInputInfo input : hdmiInputs()) {
            CharSequence label = input.loadLabel(this);
            final String name = TextUtils.isEmpty(label) ? "HDMI" : label.toString();
            addDock(name, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    // Asks the TV's own viewer to show this input.
                    open(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.getId())), name);
                }
            });
        }
        addDock("All apps", new View.OnClickListener() {
            @Override public void onClick(View v) { openAllApps(); }
        });
        addDock("Settings", new View.OnClickListener() {
            @Override public void onClick(View v) { open(new Intent(Settings.ACTION_SETTINGS), "Settings"); }
        });
        addOriginalHome();
    }

    /** A way back to the TV's own home screen, which matters once Home opens Horizon. */
    private void addOriginalHome() {
        PackageManager pm = getPackageManager();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)) {
            // Horizon is a home screen too, so skip it and take the first other one.
            if (r.activityInfo.packageName.equals(getPackageName())) continue;
            final Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .setClassName(r.activityInfo.packageName, r.activityInfo.name);
            final String name = r.activityInfo.packageName.startsWith("com.google.") ? "Google TV" : r.loadLabel(pm).toString();
            addDock(name, new View.OnClickListener() {
                @Override public void onClick(View v) { open(i, name); }
            });
            return;
        }
    }

    /** The HDMI sockets the TV is willing to share. Empty if it won't share any. */
    private List<TvInputInfo> hdmiInputs() {
        List<TvInputInfo> out = new ArrayList<TvInputInfo>();
        TvInputManager tv = (TvInputManager) getSystemService(Context.TV_INPUT_SERVICE);
        if (tv == null) { Log.w(TAG, "no TV input service"); return out; }
        try {
            for (TvInputInfo i : tv.getTvInputList()) {
                Log.i(TAG, "input " + i.getId() + " type " + i.getType() + " parent " + i.getParentId());
                // A parent means it is a device plugged into a socket, not the socket itself.
                if (i.getType() == TvInputInfo.TYPE_HDMI && i.isPassthroughInput() && i.getParentId() == null) out.add(i);
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "the TV won't list its inputs", e);
        }
        // The TV can list its ports in any order; their ids follow the sockets.
        Collections.sort(out, new Comparator<TvInputInfo>() {
            @Override public int compare(TvInputInfo a, TvInputInfo b) { return a.getId().compareTo(b.getId()); }
        });
        return out;
    }

    /** Adds one button to the lower row. Its label doubles as the key used to remember the selection. */
    private void addDock(String name, View.OnClickListener action) {
        TextView v = button(name, 20, regular, 26, 0x1a96dce8, 0x33c8f0f6);
        v.setPadding(px(24), 0, px(24), 0);
        v.setSingleLine();
        v.setTag(name);
        v.setOnClickListener(action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(52));
        p.leftMargin = dock.getChildCount() == 0 ? 0 : px(12);
        dock.addView(v, p);
    }

    /** Builds the All apps page on demand, and throws it away on closing, to save memory. */
    private void openAllApps() {
        if (allApps != null || installed.isEmpty()) return;
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(px(76), px(60), px(76), px(60));
        LinearLayout line = null;
        for (int i = 0; i < installed.size(); i++) {
            if (i % COLUMNS == 0) {
                line = line();
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                p.bottomMargin = px(24);
                grid.addView(line, p);
            }
            line.addView(tile(installed.get(i)), cell(i % COLUMNS == 0 ? 0 : 20));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(0xff04202a);
        scroll.addView(grid);
        allApps = scroll;
        // Hide the home screen underneath, so the arrows can't wander onto it.
        for (int i = 0; i < root.getChildCount(); i++) root.getChildAt(i).setVisibility(View.INVISIBLE);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        ((ViewGroup) grid.getChildAt(0)).getChildAt(0).requestFocus();
    }

    private void closeAllApps() {
        if (allApps == null) return;
        for (int i = 0; i < root.getChildCount(); i++) root.getChildAt(i).setVisibility(View.VISIBLE);
        root.removeView(allApps);
        allApps = null;
        select("All apps");
    }

    // ---- looks ----

    /** The shared look of every tile and button: see-through normally, white with dark text when selected. */
    private TextView button(String text, int size, Typeface face, int radius, int fill, int edge) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTypeface(face);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        v.setGravity(Gravity.CENTER);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setPadding(px(10), 0, px(10), 0);
        v.setFocusable(true);
        v.setClickable(true);
        int[] focused = { android.R.attr.state_focused };
        v.setTextColor(new ColorStateList(new int[][] { focused, { } }, new int[] { 0xff04202a, 0xffe9f8fb }));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(focused, shape(radius, 0xfff2fdff, 0xffffffff));
        bg.addState(new int[0], shape(radius, fill, edge));
        v.setBackground(bg);
        // Android adds its own highlight, which would sit on top of ours.
        v.setDefaultFocusHighlightEnabled(false);
        return v;
    }

    /** A rounded box with a thin edge. This is the "glass": a see-through colour, with no real blur. */
    private GradientDrawable shape(int radius, int fill, int edge) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(px(radius));
        d.setColor(fill);
        d.setStroke(Math.max(1, px(1)), edge);
        return d;
    }

    /** Text that keeps its own time, following the TV's 12 or 24 hour setting. */
    private TextClock clock(String h24, String h12, int size, Typeface face, int color) {
        TextClock c = new TextClock(this);
        c.setFormat24Hour(h24);
        c.setFormat12Hour(h12);
        c.setTypeface(face);
        c.setTextColor(color);
        c.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        c.setIncludeFontPadding(false);
        return c;
    }

    /** An empty horizontal line of tiles or buttons. */
    private LinearLayout line() {
        LinearLayout l = new LinearLayout(this);
        // Otherwise a tile with a two-line name would sit lower than its neighbours.
        l.setBaselineAligned(false);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    /** The size of a tile, with a gap on its left. */
    private LinearLayout.LayoutParams cell(int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(px(171), px(116));
        p.leftMargin = px(gap);
        return p;
    }

    /** A position on the 1280-wide design grid. */
    private FrameLayout.LayoutParams at(int left, int top) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = px(left);
        p.topMargin = px(top);
        return p;
    }

    /** The Sora font at a given thickness: 300 is light and 600 is bold. */
    private Typeface font(int weight) {
        return new Typeface.Builder(getAssets(), "sora.ttf").setFontVariationSettings("'wght' " + weight).build();
    }

    /** Design units to real pixels. */
    private int px(float v) { return Math.round(v * unit); }

    /** Small saved settings: "row", "edited" and "selected". They never leave the TV. */
    private SharedPreferences prefs() { return getSharedPreferences("home", MODE_PRIVATE); }
}
