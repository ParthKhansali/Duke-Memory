# Duke Memory for Mac 1.0

<img src="preview.png" width="320" alt="Dark Mac preview with a simulated Studio Headphones profile at 31 percent">

The preview uses a simulated output. The Mac release targets Apple silicon and macOS 13 or later. It uses SwiftUI, AppKit and Core Audio. There are no third-party runtime dependencies.

## Set up once

1. [Download the Mac release](https://github.com/ParthKhansali/Duke-Memory/releases/tag/mac-v1.0) and move the unzipped app to Applications. This build has an ad hoc signature and has not been notarized. Gatekeeper may refuse it. You can review the source and build locally using the commands below.
2. Pause playback and take off the headphones. Select the Bluetooth output in System Settings → Sound, unmute it and set a comfortable level. Open Duke Memory → My devices → Save current level. Repeat for each Bluetooth output. The app reads available outputs without pairing or scanning. A disconnected saved device keeps its profile.
3. Open Settings to enable **Open at login**. By default a headphones icon appears only while watching a saved output. Choose Always or Hidden to change that. Closing the window leaves the listener running. Reopen from Applications or Spotlight. Quit Duke stops the listener.
4. Drag the waveform handle to preview a level, then release to set it. Clicking elsewhere can lower volume or raise it by at most 2.5 percentage points. The focused waveform also supports the arrow keys. Check the current output first. The manual control can affect speakers. Quiet now can only lower the level.
5. Use Device controls to pause one profile, pin its reconnect target, cap its maximum or forget it. Settings has appearance, record colors and Reduce motion.

## What the app can detect

Only a saved Bluetooth device selected as the default output can receive automatic changes. A profile is keyed by its Core Audio device UID. The first matching ZEB-DUKE output can import an existing level from the original Mac utility. Other devices need an explicit save. The Android and Mac apps keep separate local settings.

Core Audio callbacks report changes to the output and its level. There are short confirmation checks after connecting or writing, and no recurring poll. During reconnection Duke can lower the level toward the saved target. Later, a single jump of about 15 percentage points, or over 8 points into the top 14%, can trigger a correction. Slow adjustments can become the next target. A large deliberate change made outside Duke can look like a jump.

Automatic corrections only lower the level. macOS must report the change and expose writable output volume. A burst can be audible before the notification. Duke cannot control internal startup tones, independent headset gain or the volume of another device.

## Build and test

With a current Xcode command line toolchain on a Mac, run these from the repository root.

```sh
./macos/build.sh test
./macos/build.sh
unzip -tq build/Duke-Memory-macOS.zip
```

The build detects Apple silicon even in a translated Terminal and uses the existing cat icon. Intel Macs can build for their host locally. Maintainers use `./macos/build.sh release` for an ARM64 release on either host. The build verifies the resulting architecture and signature. For a first local install use `./macos/build.sh install`. This checks for a previous copy, puts the app in the user's Applications folder and opens it. Quit and archive the previous bundle before upgrading. Keep the bundle identifier unchanged to preserve profiles. Do not publish preferences or device IDs.

Before a release, verify one Spotlight result, reopen twice, close the window, check login registration and test light and dark themes. Test volume jumps with simulated values. With a real output, use paused playback and low levels to check reconnects, ordinary steps, mute, pause, output changes during a drag and profile isolation.
