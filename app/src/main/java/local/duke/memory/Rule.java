package local.duke.memory;

final class Rule {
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
