# Duke Memory

When a laptop drops off a multipoint headset, the phone can stay connected and the volume can jump. Duke Memory watches Android's media level, remembers gradual adjustments for each enrolled Bluetooth device and turns a sudden increase back down.

**[Download the signed APK](https://github.com/ParthKhansali/Duke-Memory/releases/latest)** · [How it started](https://www.parthkhansali.tech/projects/duke-memory/) · [Report a device issue](https://github.com/ParthKhansali/Duke-Memory/issues/new/choose)

Android 13+ · Bluetooth Classic stereo (A2DP) · Apache 2.0

<p>
  <img src="docs/connected.png" width="245" alt="Simulated Bluetooth output restored to step 3 of 15 in dark mode">
  <img src="docs/disconnected.png" width="245" alt="The current output is 4 of 15. The headset remembers 3 of 15.">
</p>

These captures use an Android emulator. The left screen uses a simulated headphone identity. The right screen shows the release app with the headphones disconnected.

## Set up a device

1. Pause playback and take off your headphones. Connect them and select them as Android's media output.
2. Open **Devices** and choose **Add current Bluetooth output**. Allow Nearby devices to identify the output. Notifications let Android tell you when it blocks an automatic restart.
3. Confirm the device and enable **Volume memory**. A new profile starts at 10% or lower, rounded down to a whole step. Wait two seconds, then use your volume buttons one step at a time.
4. Optionally set a **Limit** for this device. The default is off. **Activity** shows the latest correction. To delete a profile, select it in Devices and tap **Forget**.

Installing over an earlier Duke build preserves its ZEB-DUKE settings if the signing certificate matches. Use the release APK for upgrades. A locally built debug APK uses a different key.

**A loud burst can still occur.** Duke responds after Android reports a change. It cannot intercept the audio signal, control a headset's internal gain or change its startup tones. It cannot measure loudness at your ear. Keep the headset off during reconnection tests.

## What the numbers mean

The big number is the current Android media step divided by the maximum, rounded to a percent. The smaller number is the stored target for the selected headset, subject to its optional limit. Your speaker and headphones can have different levels. Tap refresh to read the current level again. Some Samsung controls show finer increments than Android reports.

On reconnect Duke lowers levels above the stored target for about 1.8 seconds. After that, an increase of at least two steps triggers a correction if it spans 15% of the range or ends at 86% or above. Large intentional slider changes can trigger it too. Duke leaves lower readings alone. Muting does not intentionally erase the previous level.

## Battery, compatibility and privacy

- No repeating polling loop, network access, analytics, microphone, location access, wake locks or audio processing. While connected, a foreground service listens for volume, routing and playback changes. Short checks follow transitions. It exits after the last enrolled output disappears.
- The app stores device identifiers, display names, preferences and the most recent correction per device locally. Android backup is disabled. See [privacy and permissions](docs/PRIVACY.md).
- A single identifiable active A2DP output is required. LE Audio, simultaneous routes and firmware-only jumps are outside this release. Android may delay or suppress events. Reopen Duke if monitoring does not resume.
- Device-specific behavior and battery costs still need measurements on phones. [Test plan](docs/TESTING.md) · [Research and alternatives](docs/RESEARCH.md)

## Build

Use JDK 21, Bash, zip, Android SDK Platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK directory. No Gradle or external app dependencies are required.

```sh
./build.sh test
./build.sh
```

The second command runs tests, builds and signs a debug APK at `build/Duke-Memory.apk`. See [CONTEXT.md](CONTEXT.md) for the source map and release checklist. Contributions that improve device compatibility, event reliability and accessibility are welcome. Include a reproducible test and describe any background work added.

Created by [Parth Khansali](https://www.parthkhansali.tech/). [Apache License 2.0](LICENSE). The visual direction takes inspiration from [Metiq](https://github.com/metiq-xyz/android-app). Duke uses its own Java views, vector icon and drawings.
