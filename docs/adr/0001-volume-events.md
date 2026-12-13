# Decision 1. Use audio events and a downward-only policy

Accepted for 3.0. A disconnect from a second host may produce a volume change without a local reconnect. Checking only the Bluetooth connection misses that case. A constant timer adds work for every idle hour.

Use a connection receiver, a foreground service while an enrolled output is present, and bounded rechecks around transitions. An undocumented volume broadcast is only a hint. Pair it with playback and device callbacks and settings notifications filtered for volume. On each signal read AudioManager directly. No internet or audio capture.

The tradeoff is vendor-dependent delivery and the possibility of a brief burst before correction. Correct only upward changes. Keep calls, fixed outputs and multiple routes out of the normal write path. Prefer a missed correction to deliberately turning up a quiet device. The user can disable memory, inspect the last correction or forget a profile.
