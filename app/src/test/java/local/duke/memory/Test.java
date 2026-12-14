package local.duke.memory;

public final class Test {
  public static void main(String[] args) {
    int checks = 0;
    for (int m : new int[] {7, 15, 25, 30, 100, 150}) {
      for (int cap = 0; cap <= 100; cap++) {
        for (int request = -1; request <= m + 1; request++) {
          int chosen = Rule.manual(request, m, cap);
          assert chosen >= 0 && chosen <= m && chosen * 100 <= m * cap;
          if (request >= 0 && request * 100 <= m * cap) assert chosen == request;
        }
        int q = Rule.quiet(m, cap);
        assert q >= 0 && q <= Math.max(1, m / 10) && q * 100 <= cap * m;
      }
      for (int s = 0; s <= m; s++)
        for (int v = 0; v <= m; v++) {
          assert Rule.spike(s, v, m, true) == (v > s);
          if (v <= s + 1) assert !Rule.spike(s, v, m, false);
          if (v - s > 1 && (v - s) * 100 >= 15 * m) assert Rule.spike(s, v, m, false);
          for (int cap : new int[] {0, 7, 20, 30, 50, 90, 99, 100}) {
            for (int reconnect = 0; reconnect <= 1; reconnect++) {
              int goal = Rule.goal(s, v, m, reconnect == 1, cap);
              assert goal >= 0 && goal <= v && goal * 100 <= cap * m;
              if (reconnect == 1) assert goal <= s;
              if (cap == 100 && v <= s) assert goal == v;
              checks++;
            }
          }
        }
    }
    assert !Rule.permitRaise(4, 13, false, false);
    assert Rule.permitRaise(4, 13, false, true);
    assert Rule.permitRaise(4, 5, false, false);
    assert Rule.permitRaise(4, 1, false, false);
    assert !Rule.permitRaise(0, 1, true, false);
    assert Rule.permitRaise(0, 1, true, true);
    assert Rule.manual(13, 15, 24) == 3;
    assert Rule.goal(5, 13, 15, false, 100) == 5;
    assert Rule.goal(5, 6, 15, false, 100) == 6;
    assert Rule.goal(5, 6, 15, true, 100) == 5;
    assert Rule.goal(5, 5, 15, false, 20) == 3;
    assert Rule.goal(19, 88, 100, false, 100) == 19;
    assert Rule.quiet(7, 100) == 1 && Rule.quiet(15, 100) == 1 && Rule.quiet(150, 100) == 15;
    assert Rule.quiet(100, 6) == 6;
    assert !Rule.fresh(0, 1, 3000) && !Rule.fresh(101, 100, 3000);
    assert Rule.fresh(100, 3099, 3000) && !Rule.fresh(100, 3100, 3000);
    assert Rule.baseline(12, -1, true) == 12 && Rule.baseline(12, 1, true) == 1;
    assert Rule.goal(Rule.baseline(12, 1, false), 12, 15, false, 100) == 1;
    for (int old = 1; old < 15; old++) {
      assert Rule.goal(Rule.baseline(1, old, false), old + 1, 15, false, 100) == old + 1;
    }
    System.out.println(checks + " combinations passed");
  }
}
