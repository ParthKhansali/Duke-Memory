# <img src="docs/android-icon.png" width="58" alt=""> Duke Memory

When a laptop drops off a multipoint headset, the phone can stay connected and the volume can jump. Duke Memory remembers gradual volume adjustments for each saved Bluetooth output on Android and Mac. When the system reports a sudden increase, Duke can turn it back down. Each app works independently.

## Download

| Platform | Installer | Requirements | Setup |
| --- | --- | --- | --- |
| **Mac** | **[Download Mac 1.0 ZIP](https://github.com/ParthKhansali/Duke-Memory/releases/download/mac-v1.0/Duke-Memory-macOS.zip)** | Apple silicon (M1, M2 or later), macOS 13+ | [Mac guide](macos/README.md) |
| **Android** | **[Download Android 5.1.2 APK](https://github.com/ParthKhansali/Duke-Memory/releases/download/v5.1.2/Duke-Memory.apk)** | Android 13+ | [Android guide](#get-started-on-android) |

[Both downloads and checksums](https://github.com/ParthKhansali/Duke-Memory/releases/latest) · [How it started](https://www.parthkhansali.tech/projects/duke-memory/) · [Report a device issue](https://github.com/ParthKhansali/Duke-Memory/issues/new/choose) · Apache 2.0

## Mac

The Mac app runs natively on Apple silicon. Move it to Applications, open it and save the selected Bluetooth output in **My devices**. Enable **Open at login** in Settings. A headphones icon appears while Duke is watching a saved output. Reopen the window from Spotlight.

The Mac ZIP is ad hoc signed and has not been notarized. If Gatekeeper blocks it, [review the source and build locally for free](macos/README.md#free-local-install). Keep Gatekeeper enabled.

<img src="macos/preview.png" width="285" alt="Duke Memory for Mac showing a simulated headset at 31 percent">

## Android

<p>
  <img src="docs/connected.png" width="183" alt="Simulated Bluetooth output restored to step 4 of 15 in dark mode">
  <img src="docs/disconnected.png" width="183" alt="Phone media in light mode with the headphones disconnected.">
  <img src="docs/devices.png" width="183" alt="Add device and manage a headset and speaker independently">
  <img src="docs/settings.png" width="183" alt="Sky record color, motion preferences, devices and Quick Settings">
</p>

These Android 5.1 emulator captures predate the 5.1.1 icon update. The dark screens use simulated headset and speaker profiles. The light screen shows the release app with no headset connected.

## Get started on Android

The signed APK comes from GitHub. Android may ask about installing from outside Google Play. Duke only requests **Nearby devices** on first launch. No microphone, location, Bluetooth scan or internet access is requested. See [permissions and privacy](docs/PRIVACY.md#android).

1. Pause playback and take off your headphones for setup. Open Duke Memory and allow **Nearby devices**. The first identifiable Bluetooth Classic stereo output you use becomes your first profile. Connect it now or later.
2. A new profile starts low, around 10% rounded down or one step on short scales. Duke leaves a quieter level alone. Wait two seconds, then use your volume buttons one step at a time. Duke learns those adjustments.
3. For another device, tap the **Bluetooth icon** on Home or go to **Settings > My devices > Add device**. Choose a paired device and tap **Save device**. You can do this while it is disconnected or while another headset is in use. For optional Quiet now and restart alerts, use **Settings > Notifications**. Memory works with alerts off.

## Add a headset, speaker or car

Pair it in Android Bluetooth settings first. Duke reads your paired list on request. It never starts a scan or switches the route. Check **Other paired devices** if Android has not classified your speaker. Only media outputs can use a saved profile. Each device has its own level, maximum, pause and pin. If memory is off, saving a profile leaves it off.

Duke can watch one identifiable media output at a time. First-use setup supports Bluetooth Classic stereo (A2DP). You can explicitly add LE Audio headphones or speakers. Some phones hide addresses, change them or report a group differently. If a saved profile does not activate, select the device for media in Android, then try **Remember current output** in Duke. A hidden address can prevent a dependable match.

## Set the level

Drag the handle on the waveform. The number previews the Android media step. Release once to set it, or cancel to leave the volume alone. You can tap to lower the level or raise it one step. To make a larger increase or come out of mute, drag from the handle. Moving the waveform can change the **phone speaker** when that is the current output. Check the output before adjusting it.

Duke checks for one supported local media route and normal audio mode before writing. An enabled, unpaused device maximum also applies to the slider. A pin keeps the reconnect level even if you adjust the current session. Only a deliberate slider action can ask Duke to raise media volume. All automatic corrections remain downward only.

## Choose what to remember

- **Quiet now** lowers an active saved output to the starting range. It also updates memory unless the target is pinned. You can add the shortcut from Settings to Quick Settings, or use the connected notification.
- **Device controls** lets you pin a reconnect level, set a maximum, pause one device or forget it. The maximum rounds down to whole media steps. Move it to 100% to turn it off.
- **Stop autoplay** is off by default. If music was idle at connection, Duke can send a single pause request for music detected in the first three seconds. A player may ignore it. It can also pause a song you start yourself.
- **Activity** shows the last confirmed automatic correction and a manual refresh. **Settings** includes four record colors. **Reduce motion** starts off and changes only when you choose it. Android can separately disable system animations. The record and waveform follow slider movement and volume keys while Home is visible. Tap the record for a silent spin. A back swipe on supported Android versions previews the previous page. Cancel to keep editing.

Installing over an earlier Duke build preserves its ZEB-DUKE settings if the signing certificate matches. Use the release APK for upgrades. A locally built debug APK uses a different key.

**A loud burst can still occur.** Duke responds after Android reports a change. It cannot intercept the audio signal, control a headset's internal gain or change its startup tones. It cannot measure loudness at your ear. Keep the headset off during reconnection tests.

## What the numbers mean

The big number is the current Android media step divided by the maximum, rounded to a percent. The smaller number is the stored target for the selected headset, subject to its optional limit. Your speaker and headphones can have different levels. Tap refresh to read the current level again. Some Samsung controls show finer increments than Android reports.

On reconnect Duke lowers levels above the stored target for about 1.8 seconds. After that, an increase of at least two steps triggers a correction if it spans 15% of the range or ends at 86% or above. Large changes in other apps or the system volume panel can trigger it too. Duke recognizes its own slider change only when Android confirms the selected step on the same route. A pin keeps the reconnect target fixed while jump detection follows your latest accepted step. Duke leaves lower readings alone. Muting does not intentionally erase the previous level.

## Battery, compatibility and privacy

- No repeating polling loop, network access, analytics, microphone, location access, wake locks or audio processing. While connected, a foreground service listens for volume, routing and playback changes. Short checks follow transitions. It exits after the last enrolled output disappears.
- The app stores device identifiers, display names, preferences and the most recent correction per device locally. Android backup is disabled. See [privacy and permissions](docs/PRIVACY.md).
- Simultaneous media outputs and firmware-only jumps are outside this release. LE Audio matching and background restart behavior still need physical testing. Android may delay or suppress events. Reopen Duke and tap Retry monitor if monitoring does not resume.
- Device-specific behavior and battery costs still need measurements on phones. [Test plan](docs/TESTING.md) · [Research and alternatives](docs/RESEARCH.md)

## Build

Use JDK 21, Bash, zip, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK directory. No Gradle or external app dependencies are required.

```sh
./build.sh test
./build.sh
```

The second command runs tests, builds and signs a debug APK at `build/Duke-Memory.apk`. See [CONTEXT.md](CONTEXT.md) for the source map and release checklist. Contributions that improve device compatibility, event reliability and accessibility are welcome. Include a reproducible test and describe any background work added.

Created by [Parth Khansali](https://www.parthkhansali.tech/). [Apache License 2.0](LICENSE). The [design notes](DESIGN.md) cover the visual references and motion budget. Duke uses its own Java views, vector icon and drawings.
