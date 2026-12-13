package local.duke.memory;

public final class Test {
  public static void main(String[] args) {
    int checks = 0;
    for (int m : new int[] {7, 15, 25, 30, 100, 150}) {
      for (int s = 0; s <= m; s++)
        for (int v = 0; v <= m; v++) {
          assert Rule.spike(s, v, m, true) == (v > s);
          if (v <= s + 1) assert !Rule.spike(s, v, m, false);
          if (v - s > 1 && (v - s) * 100 >= 15 * m) assert Rule.spike(s, v, m, false);
          for (int cap : new int[] {20, 30, 50, 90, 100}) {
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
    assert Rule.goal(5, 13, 15, false, 100) == 5;
    assert Rule.goal(5, 6, 15, false, 100) == 6;
    assert Rule.goal(5, 6, 15, true, 100) == 5;
    assert Rule.goal(5, 5, 15, false, 20) == 3;
    assert Rule.goal(19, 88, 100, false, 100) == 19;
    System.out.println(checks + " combinations passed");
  }
}
