# Working on Duke Memory

Read CONTEXT.md first, then docs/TESTING.md and docs/RESEARCH.md. The most recent release, git log and open issues establish what actually shipped. Update these notes when behavior or release steps change. Local maintainers may have an ignored HANDOFF.local.md with machine-specific instructions. Never publish that file or its contents.

- Keep the current Android level distinct from a profile's saved target. Automatic corrections and Quiet now must never increase output. Only the explicit foreground waveform gesture or its accessible range action may raise media volume. Recheck the single route, current level and normal audio mode before writing. Automatic writes require an enrolled active profile. See docs/adr/0002-manual-volume.md.
- No polling loops, persistent scanning, wake locks, automatic playback, analytics or background animation. Keep the service out of disconnected idle. Document measurable cost for proposed background work.
- Preserve local.duke.memory and the legacy preference keys. Keep the signing key outside Git. Do not generate a replacement key for an upgrade.
- Run ./build.sh test and ./build.sh with the Android SDK. Check both themes and large text. Use an isolated emulator with audio disabled for spike simulations. Never ship an emulator identity override.
- The Mac app lives under macos/. Run ./macos/build.sh before releasing it. Keep the portfolio and private legacy builds separate. Keep cross-project changes in separate commits. Review staged files and avoid unrelated edits. Update the public docs and links when the UI or app behavior changes.
