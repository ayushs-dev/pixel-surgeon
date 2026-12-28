package tv.horizon;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Optional helper for TVs that ignore a new default home screen. It is off until someone turns it on.
 * It acts on the Home button only. Every other button is passed on untouched and never logged.
 */
public class HomeKeyService extends AccessibilityService {
    private static final String TAG = "Horizon";
    // How long to wait for Horizon to appear, in milliseconds.
    private static final long PATIENCE = 3000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final HomeKey key = new HomeKey();
    private final HomeKey.Opener opener = new HomeKey.Opener() {
        @Override public boolean open() { return openHorizon(); }
    };
    /** Android can refuse to open a screen without saying so. If Horizon never shows, go to the TV's own home. */
    private final Runnable rescue = new Runnable() {
        @Override public void run() {
            if (!HomeActivity.SHOWING.failed()) return;
            Log.w(TAG, "Horizon didn't appear, so opening the TV's own home screen");
            performGlobalAction(GLOBAL_ACTION_HOME);
        }
    };

    @Override protected void onServiceConnected() { Log.i(TAG, "Home button helper is on"); }

    /** Android calls this for every button press. Returning false passes the press on as normal. */
    @Override protected boolean onKeyEvent(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_HOME) return false;
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean taken = key.onKey(down, e.getRepeatCount(), opener);
        if (e.getRepeatCount() == 0)
            Log.i(TAG, "Home key " + e.getKeyCode() + (down ? " down" : " up") + (taken ? ", taken" : ", passed on"));
        return taken;
    }

    /** Opens Horizon and starts the safety timer. */
    private boolean openHorizon() {
        HomeActivity.SHOWING.homePressed();
        try {
            startActivity(new Intent(this, HomeActivity.class).putExtra(HomeActivity.FROM_HOME_KEY, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Log.w(TAG, "could not open Horizon", e);
            return false;
        }
        handler.removeCallbacks(rescue);
        handler.postDelayed(rescue, PATIENCE);
        return true;
    }

    @Override public boolean onUnbind(Intent i) {
        handler.removeCallbacks(rescue);
        Log.i(TAG, "Home button helper is off");
        return super.onUnbind(i);
    }

    // Required by Android, but unused: the helper asks for no information about the screen.
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
