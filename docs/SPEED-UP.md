# Speeding up the TV

These are the changes made to one slow TCL Google TV (Android 11, four 1.3 GHz cores, 2 GB of memory), and what they did. Everything here can be undone.

**In short:** the TV was short of memory. Switching off a few TCL apps eased that a little, but the home screen wasn't shown to be smoother.

## Measure first

Connect with `adb` (see the [read-me](../README.md)), then look before changing anything:

```
adb shell cat /proc/meminfo
adb shell dumpsys meminfo
adb shell top -n 1 -m 15
adb shell pm list packages -d          # already switched off
```

Save the results. Restart after your changes, wait the same length of time, and measure again.

## What was switched off

Package names differ between models and firmware, so check that each one exists on your TV and what it does. Switch them off one at a time, and test the TV after each.

```
adb shell pm disable-user --user 0 com.tcl.bi
adb shell pm disable-user --user 0 com.tcl.messagebox
adb shell pm disable-user --user 0 com.tcl.smartalexa
adb shell pm disable-user --user 0 com.tcl.ui_mediaCenter
```

To undo one, run `adb shell pm enable` followed by its name.

Window animations were also set to half length. This makes the TV feel quicker without making it faster:

```
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
```

To undo that, set both back to `1.0`, or to whatever yours were before.

## What went wrong

Switching off `com.tcl.usercenter`, the TCL account app, made Google's home screen open on "Unable to load TCL". Switching it back on fixed it. **Leave it on.**

## Leave these alone

These were left on as a precaution, because their names point to inputs, the remote, the network, setup or updates. They weren't tested.

`com.tvos`, and under `com.tcl.`: `suspension`, `providers.config`, `initsetup`, `guard`, `system.server`, `tv`, `tvinput`, `settings`, `partnercustomizer`, `tcl_bt_rcu_service`, `autopair`, `keyhelp`, `versionUpdateApp`

## Results

| About 12 minutes after a restart | Before | After |
| --- | --- | --- |
| Memory available | 528 MB | 608 MB |
| Pauses waiting for memory | 611 | 0 |
| Compressed memory in use | 292 MB | 368 MB |
| Google home screen memory | about 155 MB | about 178 MB |

This was one measurement each way, so small differences could be chance. The "after" numbers were taken while the TCL account app was still off, so the final setup may gain a little less. One remote-control app that the owner no longer wanted had also been uninstalled.
