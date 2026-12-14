# Privacy and permissions

Duke Memory works offline. There is no account, ad SDK, analytics backend or crash upload. GitHub handles downloads and issue submissions under its own policies.

## Mac

The Mac app reads the current audio output, available Bluetooth outputs and changes to their volume through Core Audio. It stores saved device UIDs, names, volume preferences, appearance and the last correction locally in user defaults. Forget removes a profile. A legacy ZEB-DUKE level can be imported once. Open at login registers the main app with macOS. There is no audio recording, cloud sync or network request from the app.

## Android

The Android app has no network permission.

- Nearby devices (Bluetooth connect) identifies the active Bluetooth media output. The Add device page reads paired names, addresses and device classes from Android when opened, refreshed or resumed. Only saved profiles persist. This does not start a discovery scan, pair devices or redirect playback.
- Modify audio settings lets the app lower the media level automatically and apply deliberate waveform adjustments in either direction. This affects all apps playing through that stream.
- Connected-device foreground service permissions allow background observation while an enrolled device is present. Notifications show monitoring or a request to resume.
- Boot completed lets Android check saved devices after restart if enabled. Device settings changes are signals to recheck media volume. Duke does not store unrelated settings.
- App-private preferences can include the Bluetooth address, device name, remembered level, cap, selected profile, enabled state, setup status, tile choice, motion and color preferences, per-device pause, autoplay and pin choices and last correction with time. Forget removes the selected profile. Clear app storage to erase all settings.
- The optional Quiet now tile is controlled by Android. It displays no device name. A tile tap rechecks the active profile, volume and audio mode. The optional autoplay rule checks whether music is active and sends a pause key. Duke does not collect listening history or player names.
- The source and support link opens your browser. No device or volume data is attached to it.

Please redact personal device names, Bluetooth addresses and unrelated notifications before posting a public issue.
