# A pocket record player

Duke wears yellow headphones on the launcher, the record label and the settings preview. The Android 5.1.1 adaptive icon places the same face on a dark gradient and a lavender curve. Its small foreground inset leaves room for circular masks. The monochrome silhouette includes two sparks. The launcher handles the mask and any themed colors. The Mac build uses docs/icon.png, while docs/android-icon.png is the Android round rendering. The waveform is a translucent control over the colored sleeve. Its handle shows a media step. Neither the artwork nor the animation samples audio.

## Interaction

The launcher mark lands in the header while the main controls rise in sequence. Dragging rotates the vinyl and label with the handle. A localized ripple follows the thumb. Volume keys trigger short turns in the direction of the confirmed change. Tapping the disc spins the vinyl twice while the label turns once and settles upright. A drag on the waveform previews the step and commits only when released. The ceiling dial moves with the slider without applying the limit until Save.

Settings keeps the selected color visible and updates the home sleeve without restarting. A back gesture moves the current page with the finger and reveals the previous page. Cancelling restores the current page. The system owns the final gesture to the launcher.

## Motion budget and references

The launch flight lasts 560 ms, a volume-key response 460 ms, the release settle 340 ms, and the tap spin 1.55 seconds. The artwork rests between interactions. Leaving Home stops the record. Reduce motion defaults to off. Only the in-app switch changes it. Duke does not observe Battery Saver. Android can independently suppress animators. A stationary drag starts no repeating animation. The translucent surfaces use paint and gradients, with no live blur or audio processing.

[Mochy Music](https://github.com/realidkroo/Mochy-Music) inspired the launch choreography, grouped settings and touch feedback. [Metiq](https://github.com/metiq-xyz/android-app) and [BitChord](https://github.com/kushagrasinghx/BitChord/releases) were additional visual references. Duke uses original Android views, artwork and motion code. See Android's [predictive back callbacks](https://developer.android.com/reference/android/window/OnBackAnimationCallback).
