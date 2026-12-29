# How Horizon works

A home screen is an ordinary Android app that tells the system "I can be the home screen". Horizon does that in `AndroidManifest.xml`, with the `HOME` category. Everything else is one screen of plain Java.

## The files

| File | What it does |
| --- | --- |
| `AndroidManifest.xml` | Declares the app as a possible home screen, and asks for no internet access |
| `src/tv/horizon/HomeActivity.java` | The screen: clock, inputs, All apps, and what each button does |
| `src/tv/horizon/AppRow.java` | Chooses the six apps: known streaming apps first, then the rest by name |
| `src/tv/horizon/Glide.java` | Grows and shrinks the selected tile in All apps |
| `src/tv/horizon/OrbitView.java`, `Ring.java` | The ring of apps: drawing it, and working out where each app is |
| `src/tv/horizon/SkyView.java`, `Sky.java` | The moving sky: drawing it, and its colours and sun for each time of day |
| `src/tv/horizon/Badge.java` | Turns an app's icon into a round picture and picks its colour |
| `src/tv/horizon/HomeKeyService.java` | The optional Home button helper |
| `src/tv/horizon/HomeKey.java`, `Showing.java` | Decide when the helper takes a Home press, and when to fall back |
| `test/` | Tests for the parts that don't need a TV |
| `build.sh` | Compiles, tests, packages and signs the app |

## How it stays light

- **The sky moves slowly on purpose.** It is redrawn about four times a second, which is enough for such a slow drift, and at full speed only while the ring turns or the sun slides into place. It stops when anything else is in front.
- **Every glow is the same small picture.** One soft 128-pixel spot is stretched and coloured for the sun, the moon and the selected app.
- **The ring appears at once.** The last known six apps are saved and drawn immediately. The real list and the icons are read on a second thread, and the ring changes only if the apps did.
- **The selection is saved,** because a TV short of memory often closes apps you've left.
- **All apps is built only when opened,** and thrown away when closed.
- **Glass is faked.** The buttons are see-through with a thin light edge. Real blur is slow on TV chips.
- **The ring is one view.** Six ready-made round pictures are drawn in one go, which is lighter than moving six separate buttons. `OrbitView` and `Glide` move things one step per screen frame, because the test TV had Android's normal animations set to zero speed.

## How the inputs work

Android TV keeps a list of the TV's inputs. Horizon asks for it, keeps the HDMI ones, and opens an input through the TV's own viewer. If the TV won't share the list, the buttons don't appear.

## How the Home button helper works

Some TVs give the original home screen priority over any app you install. The helper gets around that by seeing the Home press before the TV acts on it.

1. Android sends each button press to the helper. If it isn't Home, the helper passes it on and doesn't record it.
2. On Home, the helper opens Horizon and tells Android the press is dealt with.
3. If Horizon can't open, the press goes through as normal. If Horizon hasn't appeared after 3 seconds, the helper asks for the TV's own home screen, so the button is never dead.

Holding Home is taken too, so anything the TV did on a long press no longer happens.

## How the layout fits any TV

The design is drawn on a grid 1280 units wide. `px()` converts it to the real screen, so it keeps the same proportions at 720p, 1080p or 4K.

## Finding problems

`adb logcat -s Horizon AndroidRuntime` shows how the app was opened, which inputs the TV shares, and any crash.

## Ideas that came from others

- [spundone/tvhome](https://github.com/spundone/tvhome): glass panels over a picture that is already blurred
- [Nader Chatti's launcher](https://naderchatti.com/log/custom-google-tv-launcher/): avoiding live blur on weak TV graphics chips
- [yunar-prawira/atelier-tv-launcher](https://github.com/yunar-prawira/atelier-tv-launcher): a tiny plain Java launcher built without Gradle

No code was copied from these projects.
