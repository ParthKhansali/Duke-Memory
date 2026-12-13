# What should a Bluetooth volume app do?

Research snapshot, December 2026. Public store listings, issue reports and source review give us hypotheses. We have no interviews, conversion data or controlled market survey. Download bands are cumulative for the whole listing. They do not indicate active users, revenue or demand for one feature.

## What people download

| Google Play listing | Download band seen | Task people can use it for | Duke decision |
| --- | --- | --- | --- |
| [Bluetooth Volume Manager](https://play.google.com/store/apps/details?id=eu.darken.bluemusic) | 1M+ | Switch between devices with different saved volumes and automations | Remember each enrolled device independently |
| [Volume Lock](https://play.google.com/store/apps/details?id=volumelock.vlocker) | 1M+ | Stop accidental changes and restrict allowed ranges | Offer an optional maximum, keep quieter choices |
| [Precise Volume](https://play.google.com/store/apps/details?id=com.phascinate.precisevolume) | 5M+ | Fine adjustments, effects and presets | Show real Android steps. Avoid an always-running audio processor |
| [Bluetooth Audio Connect Widget](https://play.google.com/store/apps/details?id=com.tom.bluetoothDevicesWidget) | 5M+ | Quick access to devices, connections and battery information | Make output state easy to find. Test interest in shortcuts before adding a widget |

## Where other projects overlap

**High overlap.** [BlueMusic](https://github.com/d4rken-org/bluemusic) already covers per-device restoration, locking and rate limiting as well as other streams and automations. Its [rate limiter](https://github.com/d4rken-org/bluemusic/blob/b7abbb5/app/src/main/java/eu/darken/bluemusic/monitor/core/modules/volume/VolumeRateLimiterModule.kt) addresses sudden changes. Users who want launch actions or multiple streams should consider it. Duke's narrower choice is an offline, media-only tool with no upward restoration, one last correction, and no background polling loop. No comparative power or speed claims have been tested.

**Partial overlap.** [VolumeLockr](https://f-droid.org/en/packages/com.klee.volumelockr/) locks volume settings. [Tune](https://github.com/PremPoddar/Tune) targets per-app control. [Audio Balance](https://github.com/Benibur/android-audio-balance) addresses left/right imbalance, a different issue that needs separate testing. [Metiq](https://github.com/metiq-xyz/android-app) informed the visual design. We studied the projects and wrote the implementation independently. No third-party app code, branding, screenshots or sound assets were incorporated.

## Signals behind the release

- A [Pixel report](https://www.reddit.com/r/GooglePixel/comments/1y3iu1h/pixel_7_pro_constant_volume_issues_and_no/) describes levels carrying across Bluetooth devices. [Google issue 373681731](https://issuetracker.google.com/issues/373681731) concerns JBL earbuds starting at high volume. These reports and the original ZEB-DUKE case motivated memory on reconnect plus checks during an existing connection.
- [A per-output ceiling request](https://github.com/d4rken-org/bluemusic/issues/280) describes different limits for headphones and speakers. [A Samsung user report](https://github.com/d4rken-org/bluemusic/issues/232) describes unexpected zero volume on connection. We made the ceiling optional, avoid saving a temporary mute and never deliberately raise an output from silence.
- [Samsung Sound Assistant](https://galaxystore.samsung.com/detail/com.samsung.android.soundassistant) supports fine volume increments. The public [AudioManager](https://developer.android.com/reference/android/media/AudioManager) supplies the stream index. [Bluetooth absolute volume](https://source.android.com/docs/core/connect/bluetooth/services) also depends on headset support. Keep the current reading separate from the remembered value and never label a percent as decibels.
- Bluetooth [connection broadcasts](https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions) can wake the receiver. [Foreground service restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) can still prevent automatic monitoring. The [system volume broadcast](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/media/java/android/media/AudioManager.java) is undocumented. We use it as a hint alongside volume-related settings notifications, routing callbacks and an explicit refresh.

## What to test next

1. Ask people with two paired hosts to report whether the change appeared in Android's media slider, in Duke, or only in the headset. A firmware-only change is a different problem.
2. Compare a Galaxy phone and a Pixel at idle and during identical playback. Measure startup success, missed changes, false corrections and energy use. Record both positive and negative results.
3. If reports show repeated setup friction, prototype a user-triggered Quick Settings shortcut that opens device controls without background updates. If intentional increases are often undone, test a temporary adjustment mode that never raises volume on its own.
4. Defer battery scanning, EQ, automatic playback and app-specific control. They introduce extra device support, processing, permissions or unwanted playback. A download count alone does not justify those costs.

The [device report form](../.github/ISSUE_TEMPLATE/device.yml) collects voluntary evidence. Do not infer retention from release downloads or add silent telemetry.
