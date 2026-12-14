# <img src="docs/icon.png" width="58" alt=""> Duke Memory

When a laptop drops off a multipoint headset, the phone can stay connected and the volume can jump. Duke Memory watches Android's media level, remembers gradual adjustments for each enrolled Bluetooth device and turns a sudden increase back down.

**[Download the signed APK](https://github.com/ParthKhansali/Duke-Memory/releases/latest)** · [How it started](https://www.parthkhansali.tech/projects/duke-memory/) · [Report a device issue](https://github.com/ParthKhansali/Duke-Memory/issues/new/choose)

Android 13+ · Bluetooth Classic stereo (A2DP) · Apache 2.0

<p>
  <img src="docs/connected.png" width="245" alt="Simulated Bluetooth output restored to step 4 of 15 in dark mode">
  <img src="docs/disconnected.png" width="245" alt="Phone media in light mode with the headphones disconnected.">
  <img src="docs/settings.png" width="245" alt="Sky record color, motion preferences, devices and Quick Settings">
</p>

These are Android emulator captures. The dark screens use a simulated headphone identity. The light screen shows the release app with no headset connected.

## Get started

1. Pause playback and take off your headphones for setup. Open Duke Memory and allow **Nearby devices**. The first identifiable Bluetooth Classic stereo output you use becomes your first profile. Connect it now or later.
2. A new profile starts low, around 10% rounded down or one step on short scales. Duke leaves a quieter level alone. Wait two seconds, then use your volume buttons one step at a time. Duke learns those adjustments.
3. For another device, select it as Android’s media output and tap **Add device**. Notifications are optional. Enable them for a connected shortcut and a reminder if Android blocks a restart.

## Set the level

Drag the handle on the waveform. The number previews the Android media step. Release once to set it, or cancel to leave the volume alone. You can tap to lower the level or raise it one step. To make a larger increase or come out of mute, drag from the handle. Moving the waveform can change the **phone speaker** when that is the current output. Check the output before adjusting it.

Duke checks for one supported local media route and normal audio mode before writing. An enabled, unpaused device maximum also applies to the slider. A pin keeps the reconnect level even if you adjust the current session. Only a deliberate slider action can ask Duke to raise media volume. All automatic corrections remain downward only.

## Choose what to remember

- **Quiet now** lowers an active saved output to the starting range. It also updates memory unless the target is pinned. You can add the shortcut from Settings to Quick Settings, or use the connected notification.
- **Device controls** lets you pin a reconnect level, set a maximum, pause one device or forget it. The maximum rounds down to whole media steps. Move it to 100% to turn it off.
- **Stop autoplay** is off by default. If music was idle at connection, Duke can send a single pause request for music detected in the first three seconds. A player may ignore it. It can also pause a song you start yourself.
- **Activity** shows the last confirmed automatic correction and a manual refresh. **Settings** includes four record colors and reduced motion. Tap the record for a silent spin. A back swipe on supported Android versions previews the previous page. Cancel to keep editing.

Installing over an earlier Duke build preserves its ZEB-DUKE settings if the signing certificate matches. Use the release APK for upgrades. A locally built debug APK uses a different key.

**A loud burst can still occur.** Duke responds after Android reports a change. It cannot intercept the audio signal, control a headset's internal gain or change its startup tones. It cannot measure loudness at your ear. Keep the headset off during reconnection tests.

## What the numbers mean

The big number is the current Android media step divided by the maximum, rounded to a percent. The smaller number is the stored target for the selected headset, subject to its optional limit. Your speaker and headphones can have different levels. Tap refresh to read the current level again. Some Samsung controls show finer increments than Android reports.

On reconnect Duke lowers levels above the stored target for about 1.8 seconds. After that, an increase of at least two steps triggers a correction if it spans 15% of the range or ends at 86% or above. Large changes in other apps or the system volume panel can trigger it too. Duke recognizes its own slider change only when Android confirms the selected step on the same route. A pin keeps the reconnect target fixed while jump detection follows your latest accepted step. Duke leaves lower readings alone. Muting does not intentionally erase the previous level.

## Battery, compatibility and privacy

- No repeating polling loop, network access, analytics, microphone, location access, wake locks or audio processing. While connected, a foreground service listens for volume, routing and playback changes. Short checks follow transitions. It exits after the last enrolled output disappears.
- The app stores device identifiers, display names, preferences and the most recent correction per device locally. Android backup is disabled. See [privacy and permissions](docs/PRIVACY.md).
- Automatic memory requires a single identifiable active A2DP output. LE Audio, simultaneous routes and firmware-only jumps are outside this release. Android may delay or suppress events. Reopen Duke and tap Retry monitor if monitoring does not resume.
- Device-specific behavior and battery costs still need measurements on phones. [Test plan](docs/TESTING.md) · [Research and alternatives](docs/RESEARCH.md)

## Build

Use JDK 21, Bash, zip, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK directory. No Gradle or external app dependencies are required.

```sh
./build.sh test
./build.sh
```

The second command runs tests, builds and signs a debug APK at `build/Duke-Memory.apk`. See [CONTEXT.md](CONTEXT.md) for the source map and release checklist. Contributions that improve device compatibility, event reliability and accessibility are welcome. Include a reproducible test and describe any background work added.

Created by [Parth Khansali](https://www.parthkhansali.tech/). [Apache License 2.0](LICENSE). The [design notes](DESIGN.md) cover the visual references and motion budget. Duke uses its own Java views, vector icon and drawings.
