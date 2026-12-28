# Pixel Surgeon

Making a slow Google TV lighter without replacing its software. The main part is **Horizon**, a small, quiet home screen for Android TV and Google TV: a clock, six apps, your HDMI inputs, and nothing else. The TV it was made for has 2 GB of memory.

> **Status: early version.** Version 0.3 is tested on one TV, with Android 11 and 2 GB of memory.

| Measured while open | Google's home screen | Horizon 0.3 |
| --- | --- | --- |
| Memory (main process) | 125 MB | 38 MB |
| Idle processor use (one core) | 19% | 0.2% |

One measurement each, so treat them as a guide. Google's figure may be high, because its banner rotates. Google's home screen also stays loaded behind Horizon, so its memory isn't freed.

- No ads, no recommendations, no accounts
- No internet permission, so it can't send data anywhere
- One still background picture; only the selected tile moves
- An app of under 100 KB, with no third-party libraries

## Use

Arrows move and OK opens. Hold OK on a tile to move or remove it, and hold OK on an app in All apps to add it to the home row.

All apps leaves out built-in apps that have no TV version, such as Camera and Messaging.

## Install

You need a TV with Android 8 or later, and `adb` on a computer on the same network.

1. On the TV, open Settings > System > About and press OK seven times on "Android TV OS build". Then turn on USB debugging under Developer options.
2. Build the app (below).
3. Run:

```
adb connect YOUR_TV_IP
adb install -r build/horizon-test.apk
```

Horizon then opens like any other app. Your current home screen stays as it is. Turn USB debugging off when you're finished.

To remove it, run `adb uninstall tv.horizon`. If you have made Horizon your home screen, switch back to the original one first.

## Build

On Ubuntu 24.04:

```
./setup.sh   # once
./build.sh   # makes build/horizon-test.apk
```

The first build creates `horizon-test.keystore`, your own signing key. Keep it, because updates signed with a different key won't install over the old app. Don't commit it.

## Good to know

- The Home button may still open the original home screen. On the TV this was tested on, `adb shell cmd package set-home-activity tv.horizon/.HomeActivity` replied "Success", but Home kept opening Google TV. Google's home screen has a higher built-in priority than any app you install. You can still open Horizon from the apps list, and move it to the front of the row there.
- Back doesn't return to Horizon from an HDMI input, because the TV's own input screen handles that button.
- HDMI buttons appear only if the TV shares its inputs with other apps.
- Horizon makes the home screen lighter. It doesn't make other apps open faster.
- Don't switch off your TV's original home screen until you know Horizon handles the Home button, or you could be left with a blank screen.

[How it works](docs/HOW-IT-WORKS.md) explains the code. [Speeding up the TV](docs/SPEED-UP.md) lists the other changes made to the TV, what they did, and how to undo them.

## Licence

MIT. The Sora font in `assets/` has its own licence, the SIL Open Font License (`assets/sora-OFL.txt`).

Not affiliated with Google or any TV maker. Use at your own risk.
