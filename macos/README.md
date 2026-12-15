# Duke Memory for Mac 1.0

<img src="preview.png" width="320" alt="Dark Mac preview with a simulated Studio Headphones profile at 31 percent">

The preview uses a simulated output. The Mac release targets Apple silicon and macOS 13 or later. It uses SwiftUI, AppKit and Core Audio. There are no third-party runtime dependencies.

## Set up once

1. [Download the Mac release](https://github.com/ParthKhansali/Duke-Memory/releases/tag/mac-v1.0) and move the unzipped app to Applications. This build has an ad hoc signature and has not been notarized. Gatekeeper may refuse it. You can review the source and build locally with the [free local build](#build-and-test).
2. Pause playback and take off the headphones. Select the Bluetooth output in System Settings → Sound, unmute it and set a comfortable level. Open Duke Memory → My devices → Save current level. Repeat for each Bluetooth output. The app reads available outputs without pairing or scanning. A disconnected saved device keeps its profile.
3. Open Settings to enable **Open at login**. By default a headphones icon appears only while watching a saved output. Choose Always or Hidden to change that. Closing the window leaves the listener running. Reopen from Applications or Spotlight. Quit Duke stops the listener.
4. Drag the waveform handle to preview a level, then release to set it. Clicking elsewhere can lower volume or raise it by at most 2.5 percentage points. The focused waveform also supports the arrow keys. Check the current output first. The manual control can affect speakers. Quiet now can only lower the level.
5. Use Device controls to pause one profile, pin its reconnect target, cap its maximum or forget it. Settings has appearance, record colors and Reduce motion.

## What the app can detect

Only a saved Bluetooth device selected as the default output can receive automatic changes. A profile is keyed by its Core Audio device UID. The first matching ZEB-DUKE output can import an existing level from the original Mac utility. Other devices need an explicit save. The Android and Mac apps keep separate local settings.

Core Audio callbacks report changes to the output and its level. There are short confirmation checks after connecting or writing, and no recurring poll. During reconnection Duke can lower the level toward the saved target. Later, a single jump of about 15 percentage points, or over 8 points into the top 14%, can trigger a correction. Slow adjustments can become the next target. A large deliberate change made outside Duke can look like a jump.

Automatic corrections only lower the level. macOS must report the change and expose writable output volume. A burst can be audible before the notification. Duke cannot control internal startup tones, independent headset gain or the volume of another device.

## Build and test

### Free local install

If the ZIP is blocked, leave Gatekeeper enabled. You can compile Duke on your Mac without a developer membership. You need a Mac with current Xcode Command Line Tools. If needed, run `xcode-select --install` first and finish Apple's installer.

Clone the repository in a directory where you want to keep the source. Review the [build script](build.sh) and [Swift files](.) before running the last command.

```sh
git clone --depth 1 https://github.com/ParthKhansali/Duke-Memory.git
cd Duke-Memory
./macos/build.sh install
```

This runs the tests, builds for your Mac, installs one copy in your Applications folder and opens it. It stops if Duke is already installed. For an upgrade, quit Duke and archive the existing app first. Keep the bundle identifier to preserve profiles.

### Verify without installing

From the repository root, run

```sh
./macos/build.sh test
./macos/build.sh
unzip -tq build/Duke-Memory-macOS.zip
```

The build detects Apple silicon even in a translated Terminal and uses the existing cat icon. Intel Macs can build for their host locally. Maintainers use `./macos/build.sh release` for an ARM64 release on either host. The build verifies the architecture and signature, then writes the ZIP and SHA-256 file in `build/`. The default signature is ad hoc. Neither this command nor CI submits to Apple. Keep preferences and device IDs private.

Before a release, verify one Spotlight result, reopen twice, close the window, check login registration and test light and dark themes. Test volume jumps with simulated values. With a real output, use paused playback and low levels to check reconnects, ordinary steps, mute, pause, output changes during a drag and profile isolation.

## Optional notarization for maintainers

**Mac 1.0 has no Apple notarization ticket.** The local build above is free. Public notarization needs an authorized [Developer ID Application certificate](https://developer.apple.com/developer-id/) and its private key. A personal Xcode team cannot issue one. Even with a ticket, macOS can ask the user to confirm a downloaded app on first open.

On an authorized release Mac, use `security find-identity -v -p codesigning` to find the exact certificate name. Set up the Keychain profile interactively once. Keep passwords, keys and credentials out of scripts, Git and issue reports.

```sh
xcrun notarytool store-credentials DukeMemory
```

Only run the following command when ready to submit an ARM64 build to Apple. Replace the sample identity with the full name from Keychain.

```sh
DUKE_SIGN_IDENTITY='Developer ID Application: Your Name (TEAMID)' \
DUKE_NOTARY_PROFILE='DukeMemory' ./macos/build.sh notarize
```

The script uses the hardened runtime and a secure timestamp. It waits for Apple to accept the submission, staples the ticket to the app, then creates a fresh archive. It extracts that archive and checks the signature, ticket and Gatekeeper assessment before writing `build/notarized/Duke-Memory-macOS.zip` and its checksum. It runs `syspolicy_check distribution` where available. On failure, stop. Older output may still be present. For a rejected submission use `xcrun notarytool log SUBMISSION_ID --keychain-profile DukeMemory` and address Apple's report.

Test the final download on another Mac before publishing. Only describe a release as notarized after verifying its actual ticket. The command never uploads to GitHub.
