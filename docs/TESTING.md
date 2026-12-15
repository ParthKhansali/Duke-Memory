# Verification and remaining tests

## 5.1.2 results

- Passed 559,344 rule combinations. Verified the 5.1.1 signing certificate and the same six permissions on 5.1.2. The permission check rejected a separate test manifest that added internet access.
- On a silent Android 36.1 emulator, upgraded 5.1.1 with Nearby devices granted and notifications denied. Both choices survived. The status opened Activity, the volume stayed at 5 of 15 and no monitoring service ran while disconnected.
- On a clean install, denied Nearby devices and relaunched. There was no repeat prompt. Chose Turn on memory and granted access. Only Settings > Notifications asked for alerts. After denial and relaunch, Home still showed the disconnected status. Checked light and dark Settings, including 150% text in dark mode. A second explicit tap opened Android's notification settings.
- This patch has emulator coverage. The Galaxy S23 checks below apply to 5.1.1.

## Mac distribution checks

- The public Mac 1.0 ARM64 ZIP passed strict code signature verification. Its ad hoc signature failed Gatekeeper distribution assessment. No ticket is claimed.
- The local release build passed 20,402 checks, architecture verification, ZIP integrity and SHA-256 verification. The notarization command refused missing credentials and an unavailable identity before upload. A live Apple submission, stapling and accepted Gatekeeper assessment remain untested.

## 5.1.1 results

- Passed 559,344 rule combinations. Compared permissions and the release signing certificate with 5.1.
- Upgraded 5.1 in a silent Android emulator. Rendered the installed package’s adaptive icon, square layers and themed silhouette and opened Home.
- Updated a Galaxy S23 in place. Verified that the installed APK matched the release bytes, existing Bluetooth and notification permissions remained granted, the media level was unchanged and no Duke monitoring service was running while disconnected. The launcher mask and themed colors depend on the device.

## 5.1 results

- Checked an in-place signed upgrade from 5.0, including a legacy ZEB-DUKE entry. The Add device page and refresh worked with an empty paired list. No monitoring service ran while disconnected.
- In a separate, disposable debug build, simulated a paired speaker, two identically named earbuds, an unavailable car and an active ZEB-DUKE. Added the speaker, pinned and paused it, then saved one set of earbuds. Restarted with three profiles, rejected the unavailable pairing, and forgot the speaker. Two profiles remained. The active output stayed at 4/15. No simulated route or fixture ships in the APK.
- With emulator Battery Saver on and Reduce motion off, dragged 8 to 3 to 11. Reviewed frames during the drag and volume key changes from 11 to 12 and back. Checked manual motion preference across an upgrade and restart, a cancelled drag, a blocked high tap, and a simulated background correction from 13 back to 4. The 559,344 rule checks passed.
- Pending hardware tests include switching between two paired audio products, LE Audio group and address reporting, and resuming after background restrictions. Test from low levels with playback stopped. Keep any spike simulations on a silent emulator.

## 5.0 results

- Upgraded a signed v2 installation via v4 to v5 in a silent emulator. The legacy ZEB-DUKE entry remained, including in a second run with memory explicitly disabled in v4. With only the speaker connected, a deliberate waveform drag changed Android from 4 to 5 of 15 in the signed release. The display read 33% and the monitoring service was absent.
- The suite still covers 559,344 automatic rule combinations. Additional assertions cover all manual ceilings across six scales, out-of-range requests, one-step taps, intentional increases and mute.
- In a muted Android 16 emulator, a separate debug source copy stood in for a single active headset. A waveform drag from 4 to 11 wrote one level on release. Moving back to 4 updated the saved step. A 24% cap stopped at 3/15. With a pin at 3 and the cap off, a drag to 9 and back to 4 left the pin at 3. A cancelled drag and a far-right tap left the level unchanged. After returning to Home, a simulated system increase from 4 to 13 was corrected to 4 in the background.
- Checked a cold launch, record spin, color change, large text, reduced motion, Back from both edges, cancelled Back, Android 13-style button navigation on the emulator and restoring an unsaved limit after a light/dark change. Android exposed the waveform as a SeekBar. Repeat with TalkBack and physical headphones before drawing wider accessibility or device conclusions.
- On real hardware check the active output before using the waveform. Keep increases and mute tests on an isolated emulator. Android may report a different or delayed step. Physical multipoint and battery measurements remain open.

## 4.0 results

- The JVM policy suite exercises 559,344 level, limit and reconnect combinations across six scales. Separate assertions cover quiet targets, pin versus current level, single-step changes and the expiry boundary for the autoplay window. The suite cannot validate Android event delivery.
- On a muted Android 16 emulator the signed v4 upgrade preserved a ZEB-DUKE profile and an explicit off setting from v3. Turning monitoring on with only the built-in speaker left the speaker at 5/15 and no Watch service running. Fresh setup prompted for Nearby devices. Tested denial, retry, the disconnected screen, large text, light and dark modes, and changing the record color.
- In a separate debug-only copy the emulator's speaker stood in for a single identifiable A2DP output. The first permission grant enrolled it and brought 5/15 down to 1. Gradual steps reached 4. With Duke in the background, a system slider change from 4 to 13 returned to 4. A 20% limit lowered 5 to 3. Pausing the only profile stopped the monitor. With 4 pinned, Quiet now took the media step to 1. A jump to 13 returned to 1 and left the pin at 4. Gradual increases still worked with a low pin.
- The Quick Settings tile and connected notification each lowered 4 to 1 on that simulated output. The notification appeared when permission was granted during a session. Android can briefly bind the tile service independently of the volume monitor. No test route, media setter or emulator key is present in the release.
- Physical A2DP, player-specific pause behavior, battery cost, actual reconnect timing, screen-off reliability and the Galaxy S23 slider still need device tests. Never treat the APK as hearing protection.

## 3.0 results

- The JVM test checked 349,590 combinations across stream maxima of 7, 15, 25, 30, 100 and 150. It checks downward-only behavior, cap rounding, reconnects and single-step increases. These are inputs, not people or devices.
- An Android 16 emulator installed the signed update over 2.0. The enabled switch persisted. With no enrolled route, the release app showed Android's 4/15 reading while the saved value stayed 3/15. The service list was empty.
- In a separate no-audio emulator build, the test substituted the built-in route identity for an enrolled headset. The system slider went from 3 to 13 and Duke reduced it to 3 in the background. A separate 5 to 13 test returned to 5. A 20% cap brought 5 down to 3. This tests Android media callbacks but does not emulate Bluetooth firmware or prove a response time on hardware.
- The release code accepts Bluetooth Classic stereo only. Neither the test substitution nor test-only audio controls ship. Check the install certificate before upgrading.

## Repeatable checks

Run ./build.sh test. For a clean build use JDK 21, ANDROID_HOME, SDK Platform 36, Build Tools 36.0.0 and ./build.sh. Use an isolated emulator with audio disabled. Confirm the default speaker cannot be enrolled, fresh setup requests Nearby devices once and denial leaves monitoring off, the activity updates after a media key, and the background service is absent without a supported device.

On real hardware pause playback, remove the headphones and use low levels. Do not create a high-volume event to test. Record the phone model, OS, audio features and headset model without serial identifiers.

| Scenario | Check |
| --- | --- |
| Pair, enroll, wait two seconds | First target around 10% rounded down, minimum one step. Gradual steps update memory |
| Disconnect and reconnect | Target survives, lower input stays quiet, speaker stays untouched |
| Disconnect second host | If Android reports a jump, verify the last correction and level |
| Mute then unmute | Previous memory survives temporary mute |
| Alternate two devices | Different stored levels and ceilings, no correction on unselected outputs |
| Restart and screen off | Check notification or blocked-start recovery |
| Call, dual audio, LE-only or unknown device | No writes to ambiguous or unsupported routes |
| Pinned level | Lower the current level. Confirm reconnect target stays pinned and gradual changes still work |
| Optional pause | Check already playing, newly playing, deliberate playback, other devices, calls and expiry. No play command or repeated pause |
| Quiet now | Test muted, low, paused, disconnected, call and route-switch cases. Check notification and tile as well as the home action |
| Samsung slider | Compare media index/max to displayed percent. Check manual refresh and Sound Assistant settings |

## Power protocol

On the same phone compare monitoring off and on. Repeat with no paired device connected, with connected but idle headphones, and with identical local playback. Keep brightness, screen-off time, radio state and duration fixed. Alternate order and repeat each run. Record elapsed time, battery charge change, per-UID CPU time, wakeups and service uptime from Android's battery tools. Check for zero recurring jobs during disconnected idle. Report uncertainty and Android version. Do not extrapolate from APK size or a single short run.
