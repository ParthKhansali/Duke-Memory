# A pocket record player

The album sleeve carries the current level and a friendly headphone character. One short nod and an easing step meter acknowledge a changed volume. Tapping the record elicits a wink without playing sound or changing volume. The actual number updates immediately. Use short press feedback on large touch targets, contextual sheets, a limited pastel palette, and high-contrast type. Avoid idle loops, audio capture, haptics on incoming events, large live shadows and bitmap processing. Stop animations outside the screen and honor reduced motion and battery saver. One action should be obvious even when no device is connected. Keep memory, live output and cap distinguishable.

## References and constraints

[Metiq](https://github.com/metiq-xyz/android-app), [Mochy](https://mochy.app/) and [BitChord](https://github.com/kushagrasinghx/BitChord/releases) were visual references for friendly, music-oriented controls. All illustration geometry and icons in Duke are original Android drawings. No player, artwork downloader or audio visualizer runs behind this screen.

The record responds for 395 ms on a level change and 660 ms on a tap. The meter interpolates for 190 ms. Sheets enter over 205 ms. Battery Saver, Android’s disabled animator setting and Reduce motion suppress custom motion. Use compact and large text checks in both themes before shipping changes. Retain visible whole steps for people comparing different system sliders.
