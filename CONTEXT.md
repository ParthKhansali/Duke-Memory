# Duke Memory maintainer context

## Problem and history

The original ZEB-DUKE headphones paired simultaneously with a Mac and a phone. During a phone connection test the Mac stayed on Bluetooth and its volume went from 19% to 88%. A private macOS menu bar utility first capped the volume, then learned gradual changes and started at login. A Mac cannot correct Android after the user walks out of range. The Android and macOS apps now share this repository and artwork. They keep independent local profiles and neither changes headset firmware.

- v1 was a local Android prototype. It sampled every 200 ms when connected and every 1.5 seconds while waiting. Its UI refreshed every 500 ms.
- v2 added the adaptive icon, light and dark modes, a dial and event-based connected-device monitoring. It only targeted ZEB-DUKE and displayed the stored target. A reported mismatch exposed an ambiguity between the current stream and saved profile.
- v3 is the first public source release. It shows the current Android step and saved target separately, supports additional enrolled Classic Bluetooth outputs and optional ceilings, and adds refresh, profile management, activity details and a volume-related settings fallback. The UI takes cues from Metiq's large rounded surface and pastel circular controls. The waveform is a static level illustration. No audio is sampled. Native views and system fonts avoid bundling a UI toolkit or extra fonts.

- v4 adds one-time setup after Nearby devices consent, per-profile pin and pause, optional autoplay pause, Quiet now, an adjustable maximum and a new native record sleeve with finite motion. See [PRODUCT.md](PRODUCT.md), [DESIGN.md](DESIGN.md) and [the research](docs/RESEARCH.md) for the priorities and omissions. A saved off state must survive upgrades.

- v5 adds an original adaptive cat icon and monochrome layer, a splash-to-header transition, a full-page navigation stack, an interactive record and waveform, live color previews, and an illustrated ceiling editor. See [the manual control decision](docs/adr/0002-manual-volume.md). No additional Android permissions.

- v5.1 adds an always-available Bluetooth shortcut, paired-device picker, explicit LE headset and speaker enrollment, manual Reduce motion and a record and waveform that follow manual and system volume changes. Version code 6. Preserve earlier manual motion choices.

- v5.1.1 (code 7) updates the Android launcher, round icon and themed silhouette to match the dark Mac appearance. Keep the new Android background separate from the record artwork and the original Mac source asset.

- v5.1.2 (code 8) keeps notification consent in Settings. The footer opens Activity even after a denial. The Bluetooth request stays separate. Full builds compare the packaged manifest to app/permissions.txt. Review permission changes explicitly and update docs/PRIVACY.md.

## Mac 1.0

[Mac setup and release checks](macos/README.md) cover installation and limits. Profile.swift holds correction rules and gesture bounds, Audio.swift bridges output notifications and preferences, Views.swift holds the panel and main.swift owns the application lifecycle. Icon.swift runs only at build time. Preserve local.parth.DukeMemory, the legacy level migration, one main app login item and menu visibility. Keep independent mac-v tags for Mac. The GitHub Latest page must offer both installers together so the stable APK and ZIP download URLs keep working. No real Bluetooth output was available for the initial Mac 1.0 UI and installation checks. Test multi-device reconnect and actual login on hardware when available.

## Android source map

The source root is app/src/main/java/local/duke/memory. AndroidManifest.xml is under app/src/main. API 33 minimum, compile and target 36. Bash and Android SDK tools build this repository directly. No Gradle sync is needed.

- Home.java builds the interface. A visible activity listens for Android changes even with monitoring disabled. Manual refresh reads the stream. UI subscriptions end on pause. The selected profile is used for editing when no enrolled output is active.
- Stage.java owns the screen stack, splash exit, page transitions and Android 14+ interactive Back. On Android 13 an invoked callback pops one page. Root Back belongs to the system. Panels.java owns full-page device controls and settings, and saves non-destructive page paths, scroll and the limit draft on recreation. Palette.java previews colors. Jacket.java draws small status sleeves. MemorySwitch.java keeps the platform switch semantics.
- MediaSlider.java is an accessible seek bar above the illustrated meter. During a drag, its preview is intentionally distinct from Android's confirmed index. Release commits one media adjustment. Watch.manualLevel accepts only exact readback on the same active route for a new session baseline. A failed manual change never opens a period of disabled corrections.
- Glyph.java and RecordArt.java draw the icons and animated record. QuietTile.java is an optional active Quick Settings tile. It runs only on Android tile events and explicit refresh requests. Never publish a tile carrying a Bluetooth name or address.
- Panels.paired reads the Android bonded list on a one-shot worker on opening, refreshing or resuming the picker. Revalidate the bond at save time. Do not switch outputs, enable disabled memory, or store unsaved devices. Device class only affects grouping. A saved profile does not mean an endpoint can play media. LE headsets and speakers require an address match and explicit enrollment. First-use automatic setup remains A2DP only. No additional permissions.
- Devices.java maps one active media route to a profile. Standard A2DP device addresses identify most devices. The legacy ZEB-DUKE name retains v1/v2 keys and a Bluetooth name fallback. Prefer a real address on new enrollments. Identically named Dukes can still share a legacy profile when the address is hidden or an old name-only profile exists. Other devices require Android to expose an address. No scan. No simultaneous output correction.
- Boot.java handles A2DP and LE Audio transitions, boot and app upgrades. Watch.java runs a connected-device foreground service, observes changes, reads the current route, rechecks it before writing and verifies the reduction. Android can deny background startup. A one-off check and notification are fallback paths. The service has short finite transition checks, a six-second initial wait for routing and a retry guard. No repeating timer. Only a real connection broadcast can start the optional three-second playback check. Never send a play or play/pause toggle. A pinned level is a reconnect upper bound. Watch.accepted is the actual live reference for the next spike and resets on route change. Keep the two distinct.
- Quiet now and the blocked-start fallback share Watch.reduce. Each revalidates output, normal audio mode, mute, paused status and current level before a write. The notification action is bound to its original route. The system tile acts on the currently active enrolled route.
- Rule.java is pure Java. Rule.goal selects the lower of the spike policy and an optional ceiling rounded down to whole steps. Muting should not overwrite the previous non-muted level. Preserve the downward-only invariant in all automatic operations. Rule.manual and Rule.permitRaise have separate tests for explicit input. Test.java covers the policy, not OS callbacks.

## Data and deployment

SharedPreferences file duke stores enabled, selected, devices and the legacy intro flag. The first launch sets asked. Permission arms a one-use armed flag only if the device list is empty. Forgetting the last device or switching memory off clears it. The tile, notifyAsked, still and style preferences describe optional UI choices. Each profile can also have pin, paused and pausePlay flags. The original ZEB-DUKE profile uses unprefixed level, last, time and limit. New profiles use an identifier prefix and name.<identifier>. level is a fraction of maximum. time is epoch milliseconds. Only the latest correction is retained. Forget removes profile fields. App-private local storage is not a reason to share raw logs.

The public repo is ParthKhansali/Duke-Memory. The canonical project page is https://www.parthkhansali.tech/projects/duke-memory/. Portfolio content lives in the separate parthkhansali.tech repository. Read its CONTEXT.md before updating project details. Keep the screenshots honest about simulated routes. The Android app does not depend on that site.

## Releases

Use a version code above 8. Increment versionCode and versionName in AndroidManifest.xml and update the version in Panels.java and the separate website src/data/duke.ts. Run tests from a clean checkout. Debug signing stays local. For authorized releases set DUKE_KEYSTORE and DUKE_PASS_FILE to paths outside the checkout. Run ./build.sh, verify apksigner output against the previous release and compute SHA-256. Keep the tag, manifest and published APK aligned. CI builds with a throwaway debug key. Never use that binary as a release.

### Download visibility

Mac 1.0 and Android 5.1.2 share the Latest page at v5.1.2. The Mac ZIP there is identical to the mac-v1.0 asset. When preparing a new Latest page, include Duke-Memory.apk and Duke-Memory-macOS.zip with their .sha256 files before publishing. Carry forward the other platform’s verified asset if it did not change. Link both installers above the release notes, list platform versions separately and keep macOS signing status clear. Check both public /releases/latest/download/ URLs against the original files. Update the versioned README links, the dedicated platform tags and the portfolio. For a Mac release run ./macos/build.sh release and verify the extracted ARM64 executable. Never substitute an Android debug build. Default Mac releases remain ad hoc. The separate [notarization command](macos/README.md#optional-notarization-for-maintainers) requires an authorized Developer ID and explicit upload. Keep notarized archives separate and verify the stapled ticket on the download before changing status.

## Next priorities

1. Test on a Galaxy S23 5G and a second manufacturer. Log Android/One UI versions, current and saved steps, headset type, whether manual refresh helps and whether a second host disconnects. Exact physical-device cause is unresolved.
2. Measure screen-off missed events and battery use with the protocol in docs/TESTING.md. No claim of zero power draw.
3. Test a second physical A2DP device, user-renamed headphones, restricted firmware and BLE-only devices. Investigate a public callback alternative if Android withdraws volume broadcasts. Avoid silent fallback to the phone speaker.
4. Improve localization, accessibility and large text based on reports. Test the Quick Settings tile and the optional pause rule across player apps. Collect real false-positive reports before broadening automation.
