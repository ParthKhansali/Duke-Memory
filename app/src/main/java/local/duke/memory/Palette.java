package local.duke.memory;

import android.animation.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A live sleeve and a row of little two-tone records. No activity restart on selection. */
final class Palette extends LinearLayout {
  final Home h;
  final TextView label;
  final Sleeve art;
  final ArrayList<Disc> discs = new ArrayList<>();
  int chosen, front, back;
  final ArgbEvaluator argb = new ArgbEvaluator();
  ValueAnimator change;

  Palette(Home h) {
    super(h);
    this.h = h;
    setOrientation(VERTICAL);
    setBackground(h.round(h.card, 28));
    h.pad(this, 10, 10);
    art = new Sleeve();
    FrameLayout frame = art;
    frame.setMinimumHeight(h.dp(135));
    frame.setClipToOutline(true);
    addView(frame, h.lp(-1, -2));
    front = h.tint;
    back = h.contrast;
    frame.setBackground(h.round(h.tint, 21));

    LinearLayout copy = h.group(null, false, 0);
    copy.setPadding(h.dp(14), h.dp(18), 0, h.dp(18));
    TextView tag = h.text(copy, "RECORD COLOR", 11, Home.INK, 770);
    tag.setLetterSpacing(.07f);
    h.gap(copy, 6);
    chosen = index();
    label = h.text(copy, Home.COLORS[chosen], 32, Home.INK, 790);
    frame.addView(
        copy,
        new FrameLayout.LayoutParams(
            h.dp(Math.min(210, (getResources().getConfiguration().screenWidthDp - 58) * 52 / 100)),
            -2,
            Gravity.CENTER_VERTICAL));
    LinearLayout row = h.group(this, true, 8);
    for (int i = 0; i < Home.THEMES.length; i++) {
      Disc d = new Disc(i);
      discs.add(d);
      row.addView(d, new LinearLayout.LayoutParams(0, h.dp(58), 1));
    }
  }

  int index() {
    return Math.max(0, Math.min(Home.COLORS.length - 1, h.prefs.getInt("style", 0)));
  }

  void choose(int n) {
    if (chosen == n) return;
    if (change != null) change.end();
    chosen = n;
    h.prefs.edit().putInt("style", n).apply();
    h.colors();
    label.setText(Home.COLORS[n]);
    int before = front, other = back;
    for (Disc d : discs) d.select();
    if (!h.motion()) {
      paint(h.tint, h.contrast, 1);
      return;
    }
    change = ValueAnimator.ofFloat(0, 1);
    change.setDuration(370);
    change.setInterpolator(h.ease);
    change.addUpdateListener(
        a -> {
          float f = (float) a.getAnimatedValue();
          paint(
              (int) argb.evaluate(f, before, h.tint), (int) argb.evaluate(f, other, h.contrast), f);
        });
    change.start();
  }

  void paint(int a, int b, float f) {
    front = a;
    back = b;
    art.t = f;
    art.invalidate();
    label.setTranslationX((1 - f) * h.dp(14));
    label.setAlpha(.25f + .75f * f);
    h.applyColor(a, b);
  }

  void finish() {
    if (change != null) change.end();
  }

  class Disc extends View {
    final int id;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Disc(int i) {
      super(h);
      id = i;
      setContentDescription(Home.COLORS[i]);
      setFocusable(true);
      setSelected(i == chosen);
      h.click(this, 0, 26, () -> choose(i));
    }

    void select() {
      setSelected(id == chosen);
      invalidate();
    }

    protected void onDraw(Canvas c) {
      c.translate(getWidth() / 2f, getHeight() / 2f);
      float u = Math.min(getWidth(), getHeight()) / 58f;
      c.scale(u, u);
      p.setStyle(Paint.Style.FILL);
      p.setColor(Home.THEMES[id]);
      c.drawCircle(0, 0, 19, p);
      p.setColor(Home.MATCH[id]);
      c.drawArc(-19, -19, 19, 19, -40, 180, true, p);
      p.setColor(Home.INK);
      c.drawCircle(0, 0, 8, p);
      p.setColor(Home.THEMES[id]);
      c.drawCircle(0, 0, 2.6f, p);
      if (isSelected() || isFocused()) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f);
        p.setColor(h.ink);
        c.drawCircle(0, 0, 24, p);
      }
    }
  }

  class Sleeve extends FrameLayout {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Drawable cat;
    float t = 1;

    Sleeve() {
      super(h);
      setWillNotDraw(false);
      cat = h.getDrawable(R.drawable.mark);
      cat.setBounds(-85, -85, 85, 85);
    }

    protected void onDraw(Canvas c) {
      c.save();
      c.drawColor(front);
      float w = getWidth(), height = getHeight(), s = Math.min(w * .48f, height) / 132;
      c.translate(w * .775f, height * .55f);
      c.scale(s, s);
      float e = (float) Math.sin(t * Math.PI);
      c.rotate(-20 * (1 - t));
      p.setColor(0x4affffff);
      for (int i = 0; i < 4; i++) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f);
        c.drawCircle(0, 0, 81 + i * 7, p);
      }
      p.setStyle(Paint.Style.FILL);
      p.setColor(back);
      for (int i = 0; i < 12; i++) {
        c.rotate(30);
        c.drawRoundRect(-17, -76, 17, 0, 17, 17, p);
      }
      p.setColor(Home.INK);
      c.drawCircle(0, 0, 57, p);
      p.setColor(front);
      c.drawCircle(0, 0, 52, p);
      c.rotate(12 * e);
      cat.draw(c);
      c.restore();
    }
  }
}
