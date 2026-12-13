# What should a Bluetooth volume app do?

December 2026 research notes for Duke Memory 4.0. These are product priorities and test ideas. For actual behavior, check the [release notes](https://github.com/ParthKhansali/Duke-Memory/releases) and [test record](TESTING.md).

A listener switches from a loud car stereo to earbuds. Another walks away from a laptop while the headset stays connected to the phone. The first case needs a remembered level per output. The second can slip past a rule that only runs when the phone reconnects.

## What people download

Google Play displays cumulative download bands for entire apps. The sample below covers four related products. It tells us little about active use, willingness to switch or which feature drove an install. Reviews change by date and region.

| Google Play listing | Band observed | Evidence from individual reviews |
| --- | --- | --- |
| [Bluetooth Volume Manager](https://play.google.com/store/apps/details?id=eu.darken.bluemusic) | 1M+ | Listeners valued putting on different earbuds and switching between speaker and car without adjusting volume each time. |
| [Volume Lock](https://play.google.com/store/apps/details?id=volumelock.vlocker) | 1M+ | A reviewer wanted Bluetooth to activate a saved limit automatically in the free version. |
| [Precise Volume](https://play.google.com/store/apps/details?id=com.phascinate.precisevolume) | 5M+ | Reviewers described fine volume adjustments, channel balance and having to reopen the app to restore EQ settings. |
| [Bluetooth Audio Connect Widget](https://play.google.com/store/apps/details?id=com.tom.bluetoothDevicesWidget) | 5M+ | A reviewer valued a direct control for switching between several speakers and headsets. |

## Requests worth testing first

These priorities reflect the consequences of a mistake and how often a task recurs for one listener. We did not run a survey. Individual threads can show that a problem exists, but cannot establish a popularity ranking. Several linked BlueMusic issues are historical or closed.

1. **Start with the output already in use.** A [BlueMusic request about new devices](https://github.com/d4rken-org/bluemusic/issues/41) and the Volume Lock review point to repeated setup friction. After permission, try setting up the first identifiable active stereo headset. Leave other paired devices alone. A [Galaxy user reported media reaching the speaker despite a Bluetooth connection](https://www.reddit.com/r/AndroidQuestions/comments/1xgwy51/sound_playing_through_phone_speakers_instead_of/). If the route is unclear, show what Android reports and offer a [Bluetooth settings shortcut](https://github.com/d4rken-org/bluemusic/issues/52).
2. **Remember preferences independently.** A [Pixel owner](https://www.reddit.com/r/GooglePixel/comments/1y3iu1h/pixel_7_pro_constant_volume_issues_and_no/) described levels carrying across devices. A [Samsung report](https://github.com/d4rken-org/bluemusic/issues/232) describes a muted speaker and a car connection unexpectedly going to zero. Learn small changes per output. Let the listener [pause one profile without deleting it](https://github.com/d4rken-org/bluemusic/issues/48) or pin a preferred level. Keep quieter choices quiet.
3. **Make it easy to go quieter.** A [volume control report](https://github.com/d4rken-org/bluemusic/issues/127) describes difficulty quickly undoing an increase. Another request asks for [different maxima for speakers and headphones](https://github.com/d4rken-org/bluemusic/issues/280). Offer an optional device ceiling and test a one-tap quiet action. A quiet shortcut is a design hypothesis. Check that it can never turn volume up, unmute a device or affect a different output.
4. **Give listeners control over unwanted playback.** [Galaxy S23 and S24 users](https://www.reddit.com/r/samsung/comments/1dvassg/) and a [One UI user](https://www.reddit.com/r/samsunggalaxy/comments/1tia1kk/dont_play_media_automatically_when_connecting_to/) describe playback starting on connection. [Other listeners want a player launched before a play command](https://github.com/d4rken-org/bluemusic/issues/299). Keep playback untouched by default. Test an optional, per-device pause attempt during connection. A player can ignore the request. Repeated pause commands could interrupt deliberate playback.
5. **Explain the number and the last action.** [Samsung Sound Assistant](https://galaxystore.samsung.com/detail/com.samsung.android.soundassistant) supports fine adjustments. Android's [AudioManager](https://developer.android.com/reference/android/media/AudioManager) exposes media steps. Show that index and maximum separately from the saved level. [Bluetooth absolute volume](https://source.android.com/docs/core/connect/bluetooth/services) depends on the remote device. A headset-only gain change can leave Android's reading untouched. A percentage cannot measure sound pressure.

## Where open-source alternatives overlap

[BlueMusic](https://github.com/d4rken-org/bluemusic) is the closest match. Its [changelog](https://bluemusic.darken.eu/changelog) documents rate limiting, per-device bounds, equalization, blocked actions and restoration after another device disconnects. The last feature does not establish that Android can see a remote laptop disconnect from a multipoint headset. Compare actual media changes on hardware. No relative speed or battery advantage has been measured.

[VolumeLockr](https://f-droid.org/en/packages/com.klee.volumelockr/) focuses on locking volume settings. [Tune](https://github.com/PremPoddar/Tune) targets per-app audio and [Audio Balance](https://github.com/Benibur/android-audio-balance) targets channel imbalance. These are useful alternatives when a listener needs those controls.

| Broader automation | Reason to keep it outside the default experience |
| --- | --- |
| Minimum volume, exact upward restoration or boost | Could override a deliberate reduction or silence. |
| Ringtone, alarm, notification and call profiles | These affect unrelated sounds and require separate expectations for calls and alerts. |
| Launch apps, send play commands or keep the screen awake | Can surprise the listener, interrupt another app or add power use. Android can block background launches. |
| EQ, channel balance and per-app mixing | Require separate compatibility and energy tests across players and outputs. |
| Continuous device scans and battery widgets | A one-tap shortcut can be tested without scheduling recurring background work. |

## Evidence still needed

- Test first use with a connected device, with none, after permission denial and with a paused profile. Record whether the listener can tell which output is active and resume without recreating a profile.
- On a Galaxy and Pixel compare current steps, saved steps and last correction during reconnect, second-host disconnect and intentional playback. Count false corrections and unwanted pauses. Keep playback off and headphones removed for volume-change tests.
- [Bluetooth broadcasts](https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions) can wake a receiver, but [Android startup restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) can prevent monitoring. The [volume broadcast](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/media/java/android/media/AudioManager.java) is undocumented. Test delayed or missing events and recovery after reboot.
- Use the [power protocol](TESTING.md) to compare disconnected idle, connected idle and matched playback. Ask for [voluntary device reports](../.github/ISSUE_TEMPLATE/device.yml) without identifiers. Keep the app offline and avoid silent telemetry.


## UI and power choices

The design combines a single large reading with a playful record and keeps optional controls in sheets. See [DESIGN.md](../DESIGN.md). [Listener reports about background battery use](https://www.reddit.com/r/YouTubeMusicClients/comments/1xu6fkl/any_music_apps_thats_not_draining_too_much_battery/) motivate checking power on hardware. They do not quantify Duke’s impact. Android recommends [active Quick Settings tiles](https://developer.android.com/develop/ui/views/quicksettings-tiles) when the app can signal its own state changes. Duke requests updates around route changes and only for users who add the shortcut.
