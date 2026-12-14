# Decision 2. Explicit media adjustment

In 5.0 the waveform became a real seek bar. A listener needs to set the volume from the app without fighting the jump detector. Changing the global spike threshold or suspending the guard for a few seconds would let a real jump through.

Keep automatic monitoring downward only. Handle a manual edit in the visible Home activity. A horizontal drag previews a step and writes once on release. Larger increases and unmuting require a deliberate drag from the thumb or an accessibility range action. Ignore vertical scroll, cancellation, extra pointers, a lost window or changes in the active output, volume or audio mode. Apply the active device ceiling. The phone speaker, wired, USB headset, BLE headset and Classic stereo routes can support explicit adjustment. Automatic monitoring remains limited to enrolled A2DP devices.

Only after a same-route exact readback can the running monitor accept a new session baseline. A pin still protects the stored reconnect target. No time-based bypass exists. An asynchronous or denied system write can leave the old reading in place. Re-read the Android step and avoid retrying the manual write.
