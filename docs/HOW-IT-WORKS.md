# How Horizon works

A home screen is an ordinary Android app that tells the system "I can be the home screen". Horizon does that in `AndroidManifest.xml`, with the `HOME` category. Everything else is one screen of plain Java.

## The files

| File | What it does |
| --- | --- |
| `AndroidManifest.xml` | Declares the app as a possible home screen, and asks for no internet access |
| `src/tv/horizon/HomeActivity.java` | The screen: clock, tiles, inputs, All apps, and what each button does |
| `src/tv/horizon/AppRow.java` | Chooses the six apps: known streaming apps first, then the rest by name |
| `src/tv/horizon/Glide.java` | Grows and shrinks the selected tile smoothly |
| `src/tv/horizon/Backdrop.java` | Paints the planet and sunrise |
| `src/tv/horizon/HomeKeyService.java` | The optional Home button helper |
| `src/tv/horizon/HomeKey.java`, `Showing.java` | Decide when the helper takes a Home press, and when to fall back |
| `test/` | Tests for the parts that don't need a TV |
| `build.sh` | Compiles, tests, packages and signs the app |

## How it stays light

- **The background is painted once.** `Backdrop` draws it into a 1280x720 picture when the screen starts. After that, the TV only copies a finished picture.
- **The row appears at once.** The last known six apps are saved and drawn immediately. The real list is read on a second thread, and the row is redrawn only if it changed.
- **The selection is saved,** because a TV short of memory often closes apps you've left.
- **All apps is built only when opened,** and thrown away when closed.
- **Glass is faked.** The tiles are see-through with a thin light edge. Real blur is slow on TV chips.
- **Only the selected tile animates,** for 0.15 seconds. `Glide` moves it one step per screen frame, because the test TV had Android's normal animations set to zero speed.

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
