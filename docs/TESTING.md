# Verification and remaining tests

## 3.0 results

- The JVM test checked 349,590 combinations across stream maxima of 7, 15, 25, 30, 100 and 150. It checks downward-only behavior, cap rounding, reconnects and single-step increases. These are inputs, not people or devices.
- An Android 16 emulator installed the signed update over 2.0. The enabled switch persisted. With no enrolled route, the release app showed Android's 4/15 reading while the saved value stayed 3/15. The service list was empty.
- In a separate no-audio emulator build, the test substituted the built-in route identity for an enrolled headset. The system slider went from 3 to 13 and Duke reduced it to 3 in the background. A separate 5 to 13 test returned to 5. A 20% cap brought 5 down to 3. This tests Android media callbacks but does not emulate Bluetooth firmware or prove a response time on hardware.
- The release code accepts Bluetooth Classic stereo only. Neither the test substitution nor test-only audio controls ship. Check the install certificate before upgrading.

## Repeatable checks

Run ./build.sh test. For a clean build use JDK 21, ANDROID_HOME, SDK Platform 36, Build Tools 36.0.0 and ./build.sh. Use an isolated emulator with audio disabled. Confirm the default speaker cannot be enrolled, fresh setup asks permission only on request, the activity updates after a media key, and the background service is absent without a supported device.

On real hardware pause playback, remove the headphones and use low levels. Do not create a high-volume event to test. Record the phone model, OS, audio features and headset model without serial identifiers.

| Scenario | Check |
| --- | --- |
| Pair, enroll, wait two seconds | First target at or below 10%. Gradual steps update memory |
| Disconnect and reconnect | Target survives, lower input stays quiet, speaker stays untouched |
| Disconnect second host | If Android reports a jump, verify the last correction and level |
| Mute then unmute | Previous memory survives temporary mute |
| Alternate two devices | Different stored levels and ceilings, no correction on unselected outputs |
| Restart and screen off | Check notification or blocked-start recovery |
| Call, dual audio, LE-only or unknown device | No writes to ambiguous or unsupported routes |
| Samsung slider | Compare media index/max to displayed percent. Check manual refresh and Sound Assistant settings |

## Power protocol

On the same phone compare monitoring off and on. Repeat with no paired device connected, with connected but idle headphones, and with identical local playback. Keep brightness, screen-off time, radio state and duration fixed. Alternate order and repeat each run. Record elapsed time, battery charge change, per-UID CPU time, wakeups and service uptime from Android's battery tools. Check for zero recurring jobs during disconnected idle. Report uncertainty and Android version. Do not extrapolate from APK size or a single short run.
