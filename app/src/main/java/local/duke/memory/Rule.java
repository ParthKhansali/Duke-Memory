package local.duke.memory;

final class Rule {
  static int manual(int requested, int max, int cap) {
    return Math.max(0, Math.min(requested, (int) ((long) max * cap / 100)));
  }

  static boolean permitRaise(int original, int requested, boolean muted, boolean deliberate) {
    return requested <= original || deliberate || (!muted && requested == original + 1);
  }

  static boolean fresh(long then, long now, long duration) {
    return then > 0 && now >= then && now - then < duration;
  }

  static int quiet(int max, int cap) {
    return Math.min(Math.max(1, max / 10), max * cap / 100);
  }

  // Pinning only affects reconnects. A quiet choice in the current session
  // immediately becomes the reference for subsequent jumps, even with a high pin.
  static int baseline(int saved, int accepted, boolean reconnect) {
    if (accepted < 0) return saved;
    return reconnect ? Math.min(saved, accepted) : accepted;
  }

  static boolean spike(int saved, int v, int max, boolean reconnect) {
    int delta = v - saved;
    return delta > 0
        && (reconnect || (delta > 1 && (delta * 100 >= 15 * max || v * 100 >= 86 * max)));
  }

  static int goal(int saved, int v, int max, boolean reconnect, int cap) {
    int allowed = cap >= 100 ? max : (int) ((long) max * cap / 100);
    return Math.min(allowed, spike(saved, v, max, reconnect) ? saved : v);
  }
}
