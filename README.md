# Pixel Surgeon

Making a slow Google TV lighter without replacing its software. The main part is **Horizon**, a small home screen for Android TV and Google TV. Your apps circle a planet, under a sky that follows the real time of day, with a clock and your HDMI inputs. The TV it was made for has 2 GB of memory.

> **Status: early version.** Tested on one TV, with Android 11 and 2 GB of memory. The Home button helper in version 0.4.1 works there, but hasn't been checked after a restart yet.

| Measured while open | Google's home screen | Horizon 0.3 |
| --- | --- | --- |
| Memory (main process) | 125 MB | 38 MB |
| Idle processor use (one core) | 19% | 0.2% |

One measurement each, so treat them as a guide. Google's figure may be high, because its banner rotates. Google's home screen also stays loaded behind Horizon, so its memory isn't freed.

- No ads, no recommendations, no accounts
- No internet permission, so it can't send data anywhere
- A sky with sunrise, daylight, sunset, moon and stars, which rests whenever something else is in front
- An app of about 100 KB, with no third-party libraries

## Use

Left and right turn the ring, down goes to the inputs and settings, and OK opens. Hold OK on an app to move or remove it, and hold OK on an app in All apps to add it to the ring. The ring holds up to six.

All apps leaves out built-in apps that have no TV version, such as Camera and Messaging.

## Install

You need a TV with Android 8 or later, and `adb` on a computer on the same network.

1. On the TV, open Settings > System > About and press OK seven times on "Android TV OS build". Then turn on USB debugging under Developer options.
2. Download [horizon-0.4.1.apk](https://github.com/ayushs-dev/pixel-surgeon/raw/main/download/horizon-0.4.1.apk), or build it yourself (below).
3. Run:

```
adb connect YOUR_TV_IP
adb install -r PATH_TO_THE_APK
```

Horizon then opens like any other app. Your current home screen stays as it is. Turn USB debugging off when you're finished.

To remove it, run `adb uninstall tv.horizon`. If you have changed what the Home button does, undo that first.

## Make the Home button open Horizon

Try the normal way first:

```
adb shell cmd package set-home-activity tv.horizon/.HomeActivity
```

If Home still opens the original screen, your TV ignores that setting. The test TV did, even though the command replied "Success". Horizon includes a helper for this, which is off until you turn it on.

**What you're allowing:** the helper is an Android accessibility service. Android sends it every button press, but it acts only on Home and passes the rest straight on. It can't see what's on the screen, and Horizon has no internet access. The code is in `HomeKeyService.java`.

First check whether other accessibility services are on:

```
adb shell settings get secure enabled_accessibility_services
```

If the answer is `null` or empty, turn the helper on:

```
adb shell settings put secure enabled_accessibility_services tv.horizon/tv.horizon.HomeKeyService
adb shell settings put secure accessibility_enabled 1
```

If it lists other services, don't run those commands as they are, because they would switch the others off. Put the existing list first, then a colon, then the helper's name.

To undo it when nothing else was on:

```
adb shell settings delete secure enabled_accessibility_services
adb shell settings put secure accessibility_enabled 0
```

**After every update of Horizon, check the helper.** On the test TV, installing an update stopped it, and it only came back after being taken off the list and added again. If Home stops opening Horizon, first see what's on the list:

```
adb shell settings get secure enabled_accessibility_services
```

If Horizon is the only one there, run:

```
adb shell settings delete secure enabled_accessibility_services
adb shell settings put secure enabled_accessibility_services tv.horizon/tv.horizon.HomeKeyService
adb shell settings put secure accessibility_enabled 1
```

**These commands switch off any other accessibility service, such as a screen reader.** If the list showed others, put the whole list back in the second command, joined with colons.

Test it with the real remote, because button presses sent through `adb` skip the helper. If Horizon doesn't appear within 3 seconds, the helper asks for the TV's own home screen. The Google TV button takes you there at any time.

## Build

On Ubuntu 24.04:

```
./setup.sh   # once
./build.sh   # makes build/horizon-test.apk
```

The first build creates `horizon-test.keystore`, your own signing key. Keep it, because updates signed with a different key won't install over the old app. That also applies to switching between the downloaded app and one you built: uninstall the old one first. Don't commit it.

## Good to know

- Back doesn't return to Horizon from an HDMI input, because the TV's own input screen handles that button. With the Home button helper on, press Home instead.
- HDMI buttons appear only if the TV shares its inputs with other apps.
- Horizon makes the home screen lighter. It doesn't make other apps open faster.
- Don't switch off your TV's original home screen until you know Horizon handles the Home button, or you could be left with a blank screen.

[How it works](docs/HOW-IT-WORKS.md) explains the code. [Speeding up the TV](docs/SPEED-UP.md) lists the other changes made to the TV, what they did, and how to undo them.

## Licence

MIT. The Sora font in `assets/` has its own licence, the SIL Open Font License (`assets/sora-OFL.txt`).

Not affiliated with Google or any TV maker. Use at your own risk.
