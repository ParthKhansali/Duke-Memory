# Privacy and permissions

Duke Memory works offline. There is no account, ad SDK, analytics backend, crash upload or network permission. GitHub handles downloads and issue submissions under its own policies.

- Nearby devices (Bluetooth connect) identifies the current A2DP output. The app does not perform a discovery scan.
- Modify audio settings lets the app reduce Android's media stream. This affects all apps playing through that stream.
- Connected-device foreground service permissions allow background observation while an enrolled device is present. Notifications show monitoring or a request to resume.
- Boot completed lets Android check saved devices after restart if enabled. Device settings changes are signals to recheck media volume. Duke does not store unrelated settings.
- App-private preferences can include the Bluetooth address, device name, remembered level, cap, selected profile, enabled state, setup status and last correction with time. Forget removes the selected profile. Clear app storage to erase all settings.

Please redact personal device names, Bluetooth addresses and unrelated notifications before posting a public issue.
