package local.duke.memory;

import android.animation.*;
import android.graphics.*;
import android.widget.Switch;

/** Retains Android's switch role, checked state, keyboard and drag handling. */
final class MemorySwitch extends Switch {
  private final Home h;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private float fraction;
  private ValueAnimator slide;
  private final ArgbEvaluator blend = new ArgbEvaluator();

  MemorySwitch(Home h, String label) {
    super(h);
    this.h = h;
    setShowText(false);
    setContentDescription(label);
    setMinHeight(h.dp(50));
    setMinWidth(h.dp(54));
    setSwitchMinWidth(h.dp(52));
    setTrackTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
    setThumbTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
    setBackground(null);
  }

  public void setChecked(boolean b) {
    boolean before = isChecked();
    super.setChecked(b);
    if (h == null || before == isChecked()) return;
    float goal = isChecked() ? 1 : 0;
    if (slide != null) slide.cancel();
    if (!h.motion() || !isLaidOut() || !isShown()) {
      fraction = goal;
      invalidate();
      return;
    }
    slide = ValueAnimator.ofFloat(fraction, goal);
    slide.setDuration(178);
    slide.setInterpolator(h.ease);
    slide.addUpdateListener(
        a -> {
          fraction = (float) a.getAnimatedValue();
          invalidate();
        });
    slide.start();
  }

  protected void onDraw(Canvas c) {
    float d = h.getResources().getDisplayMetrics().density;
    c.save();
    c.translate(getWidth() * .5f, getHeight() * .5f);
    c.scale(d, d);
    if (isFocused()) {
      p.setStyle(Paint.Style.STROKE);
      p.setColor(h.accent);
      p.setStrokeWidth(1.5f);
      c.drawRoundRect(-26, -18, 26, 18, 18, 18, p);
      p.setStyle(Paint.Style.FILL);
    }
    float f = fraction;
    int off = h.dark ? 0xff55515c : 0xffccc8d0;
    p.setColor((int) blend.evaluate(f, off, h.dark ? h.tint : h.accent));
    c.drawRoundRect(-25, -15, 25, 15, 15, 15, p);
    p.setColor(
        (int) blend.evaluate(f, h.dark ? 0xffece7f4 : 0xffffffff, h.dark ? Home.INK : 0xffffffff));
    float x = (f * 20 - 10) * (getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1 : 1);
    c.drawCircle(x, 0, 10.5f + (isPressed() ? 1 : 0), p);
    c.restore();
  }

  protected void onDetachedFromWindow() {
    if (slide != null) slide.end();
    super.onDetachedFromWindow();
  }
}
