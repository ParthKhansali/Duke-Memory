package local.duke.memory;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Original record sleeve illustration. All geometry is drawn at the current density. */
final class RecordArt extends FrameLayout {
  static final int INK = 0xff242129, CREAM = 0xfffff7e4;
  final Home home;
  final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path path = new Path();
  final RectF box = new RectF();
  final PathInterpolator ease = new PathInterpolator(.18f, .84f, .25f, 1f);
  ValueAnimator beat, progress;
  float phase = 1, value = -1, target = -1;
  boolean wink;
  int color, secondary;

  RecordArt(Home h) {
    super(h);
    home = h;
    setWillNotDraw(false);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    setOnClickListener(v -> nod(true));
  }

  void colors(int main, int other) {
    color = main;
    secondary = other;
    invalidate();
  }

  void display(int v, int max) {
    float next = v / (float) Math.max(1, max);
    if (target == next) return;
    target = next;
    if (progress != null) progress.cancel();
    if (value < 0 || !home.motion()) {
      value = next;
      invalidate();
      return;
    }
    progress = ValueAnimator.ofFloat(value, next);
    progress.setDuration(190);
    progress.setInterpolator(ease);
    progress.addUpdateListener(
        a -> {
          value = (float) a.getAnimatedValue();
          invalidate();
        });
    progress.start();
    if (beat == null || !beat.isRunning()) nod(false);
  }

  void nod(boolean manual) {
    if (!home.motion()) return;
    if (beat != null) beat.cancel();
    wink = manual;
    beat = ValueAnimator.ofFloat(0, 1);
    beat.setDuration(manual ? 660 : 395);
    beat.setInterpolator(new android.view.animation.LinearInterpolator());
    beat.addUpdateListener(
        a -> {
          phase = (float) a.getAnimatedValue();
          invalidate();
        });
    beat.start();
  }

  void stop() {
    if (beat != null) beat.cancel();
    if (progress != null) progress.cancel();
    phase = 1;
    value = target;
    invalidate();
  }

  protected void onDetachedFromWindow() {
    stop();
    super.onDetachedFromWindow();
  }

  void fill(int color) {
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(color);
  }

  void line(int color, float w) {
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(w);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setColor(color);
  }

  void arc(Canvas c, float x, float y, float rx, float ry, float start, float sweep) {
    box.set(x - rx, y - ry, x + rx, y + ry);
    c.drawArc(box, start, sweep, false, paint);
  }

  void pill(Canvas c, float x, float y, float w, float h, float r, int col) {
    fill(col);
    c.drawRoundRect(x, y, x + w, y + h, r, r, paint);
  }

  void star(Canvas c, float x, float y, float r, int col) {
    path.rewind();
    path.moveTo(x, y - r);
    path.quadTo(x + r * .1f, y - r * .1f, x + r, y);
    path.quadTo(x + r * .1f, y + r * .1f, x, y + r);
    path.quadTo(x - r * .1f, y + r * .1f, x - r, y);
    path.quadTo(x - r * .1f, y - r * .1f, x, y - r);
    fill(col);
    c.drawPath(path, paint);
  }

  protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
    float e = (float) Math.sin(Math.PI * phase);
    float scale = Math.min(w * .46f, h - 61 * d) / 170;
    if (scale <= 0) return;
    c.save();
    c.translate(w * .747f, (h - 41 * d) * .5f);
    c.scale(scale, scale);
    c.rotate(-11);
    fill(INK);
    c.drawCircle(0, 0, 78, paint);
    c.save();
    c.rotate((wink ? 48 : 14) * e);
    for (int i = 0; i < 6; i++) {
      float r = 55 + i * 3.6f;
      line(0xff413e49, 1.1f);
      c.drawCircle(0, 0, r, paint);
      line(0xff696575, 1.2f);
      arc(c, 0, 0, r, r, 199, 26);
      arc(c, 0, 0, r, r, 19, 26);
    }
    c.restore();
    fill(secondary);
    c.drawCircle(0, 0, 51, paint);
    c.save();
    c.translate(0, -5 * e);
    c.rotate((float) Math.sin(phase * 2 * Math.PI) * e * 12);
    // Cat ears and soft cheeks.
    path.rewind();
    path.moveTo(-34, 0);
    path.lineTo(-31, -31);
    path.quadTo(-30, -36, -25, -33);
    path.lineTo(-12, -22);
    path.quadTo(0, -26, 12, -22);
    path.lineTo(25, -33);
    path.quadTo(30, -36, 31, -31);
    path.lineTo(34, 0);
    path.close();
    fill(INK);
    c.drawPath(path, paint);
    box.set(-35, -20, 35, 32);
    c.drawOval(box, paint);
    line(INK, 7);
    arc(c, 0, 0, 39, 40, 168, 204);
    line(CREAM, 3.5f);
    arc(c, 0, 0, 39, 40, 168, 204);
    for (int side = -1; side <= 1; side += 2) {
      c.save();
      c.scale(side, 1);
      pill(c, 30, -7, 17, 29, 8, INK);
      pill(c, 33, -4, 11, 23, 5.5f, CREAM);
      if (wink && side == 1 && phase > .13 && phase < .63) {
        line(CREAM, 3);
        arc(c, 13, 4, 5, 4, 195, 148);
      } else {
        pill(c, 9, -6, 7, 13, 4, CREAM);
        fill(INK);
        c.drawCircle(12, 1, 2.1f, paint);
      }
      line(CREAM, 2.2f);
      arc(c, 3.5f, 10, 3.5f, 4, 0, 180);
      line(0xffff9686, 3);
      c.drawLine(18, 10, 21, 10, paint);
      c.restore();
    }
    c.restore();
    star(c, -60, -55, 12 + e * 4, CREAM);
    star(c, 57, 52, 10 + e * 3, CREAM);
    star(c, 73, -42, 7 + e * 3, INK);
    star(c, -78, 39, 6 + e * 3, INK);
    c.restore();
    // The meter is an index, not an audio waveform.
    float left = 23 * d, step = (w - 2 * left) / 47f, mid = h - 30 * d;
    for (int i = 0; i < 48; i++) {
      boolean lit = i < Math.round(Math.max(0, value) * 48);
      float x = left + i * step, r = d * ((i % 4 == 0) ? 9 : 5);
      line(lit ? INK : 0x4b242129, Math.min(step * .56f, 3.7f * d));
      c.drawLine(x, mid - r, x, mid + r, paint);
    }
  }
}
