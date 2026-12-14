package local.duke.memory;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Original record sleeve illustration. All geometry is drawn at the current density. */
final class RecordArt extends FrameLayout {
  static final int INK = 0xff252032, CREAM = 0xfffff7e4;
  final Home home;
  final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path path = new Path();
  final RectF box = new RectF();
  final PathInterpolator ease = new PathInterpolator(.18f, .84f, .25f, 1f);
  ValueAnimator beat, progress, spin;
  float platter, label;
  private boolean scrubbing, released;
  private float wave, direction = 1, tilt;
  Shader pane;

  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    super.onSizeChanged(w, h, oldW, oldH);
    pane = new LinearGradient(0, h * .72f, w, h, 0x85ffffff, 0x3cffffff, Shader.TileMode.CLAMP);
  }

  // One finite coast. A quick second tap continues the platter from its actual angle.
  void turn(boolean full) {
    if (!home.motion() || !home.stage.isHome()) return;
    if (spin != null && spin.isRunning()) {
      if (!full) return;
      spin.cancel();
    }
    float start = platter % 360, face = label % 360;
    float distance = full ? 720 : 125;
    spin = ValueAnimator.ofFloat(0, 1);
    spin.setDuration(full ? 1550 : 700);
    spin.setInterpolator(new PathInterpolator(.18f, .42f, .17f, 1));
    spin.addUpdateListener(
        a -> {
          float f = (float) a.getAnimatedValue();
          platter = start + distance * f;
          label = full ? face + (360 - face) * f : 0;
          invalidate();
        });
    spin.start();
  }

  float phase = 1, value = -1, target = -1;
  int secondary;

  RecordArt(Home h) {
    super(h);
    home = h;
    setWillNotDraw(false);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    setOnClickListener(v -> playRecord());
  }

  void colors(int other) {
    secondary = other;
    invalidate();
  }

  // Finger movement drives the drawing directly, with no timer while held still.
  void scrub(float position) {
    if (!scrubbing) {
      if (progress != null) progress.cancel();
      if (spin != null) spin.cancel();
      if (beat != null) beat.cancel();
      phase = 1;
      scrubbing = true;
    }
    float delta = position - value;
    if (home.motion() && delta != 0) {
      direction = Math.signum(delta);
      platter = (platter + delta * 540) % 360;
      label = (label + delta * 300) % 360;
      wave = Math.min(1, wave + Math.abs(delta) * 30);
    }
    value = position;
    invalidate();
  }

  void finishScrub() {
    if (!scrubbing) return;
    scrubbing = false;
    released = true;
    invalidate();
  }

  // Both a hardware key and a release settle on Android's confirmed step.
  // A new key press starts at the current frame, even during an earlier turn.
  void display(int v, int max) {
    float next = v / (float) Math.max(1, max);
    if (scrubbing || (target == next && !released)) return;
    boolean settling = released;
    released = false;
    target = next;
    if (progress != null) progress.cancel();
    if (value < 0 || !home.motion() || !home.stage.isHome()) {
      value = next;
      wave = tilt = 0;
      invalidate();
      return;
    }
    if (spin != null) spin.cancel();
    float from = value, start = platter % 360, face = ((label + 540) % 360) - 180;
    if (!settling) direction = Math.signum(next - from);
    float distance =
        settling
            ? 540 * (next - from) + direction * 16
            : direction * (68 + Math.min(170, Math.abs(next - from) * 320));
    float initialTilt = tilt, initialWave = wave;
    progress = ValueAnimator.ofFloat(0, 1);
    progress.setDuration(settling ? 340 : 460);
    progress.setInterpolator(new android.view.animation.LinearInterpolator());
    progress.addUpdateListener(
        a -> {
          float t = (float) a.getAnimatedValue();
          float glide = ease.getInterpolation(Math.min(1, t * 1.9f));
          float arc = 1 - (1 - t) * (1 - t);
          float pulse = (float) Math.sin(t * Math.PI);
          value = from + (next - from) * glide;
          platter = start + distance * arc;
          label = face * (1 - arc);
          tilt = initialTilt * (1 - arc) + direction * (settling ? 3 : 21) * pulse;
          wave = Math.min(1, initialWave * (1 - t) + pulse);
          invalidate();
        });
    progress.start();
  }

  void playRecord() {
    if (!home.motion() || !home.stage.isHome()) return;
    if (scrubbing) return;
    if (progress != null && progress.isRunning()) progress.end();
    turn(true);
    if (beat != null) beat.cancel();
    beat = ValueAnimator.ofFloat(0, 1);
    beat.setDuration(660);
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
    if (spin != null) spin.cancel();
    scrubbing = released = false;
    wave = tilt = label = 0;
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

  // Short accents only while the character is responding to a tap.
  void note(Canvas c, float x, float y, float size, int ink) {
    c.save();
    c.translate(x, y);
    c.scale(size, size);
    c.rotate(12);
    line(ink, 2.8f);
    c.drawLine(0, 3, 0, -8, paint);
    c.drawLine(0, -8, 5, -6, paint);
    fill(ink);
    box.set(-7, 1, 1, 7);
    c.drawOval(box, paint);
    c.restore();
  }

  protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
    float e = (float) Math.sin(Math.PI * phase);
    // Oversized offset rings wrap the record and clip at the sleeve.
    float scale = Math.min(w * .472f, h - 65 * d) / 170;
    float discX = w * .75f, discY = (h - 46 * d) * .5f;
    line(0x35ffffff, 1.2f * d);
    for (int i = 0; i < 4; i++) c.drawCircle(discX, discY, scale * (89 + i * 6 + e * 2), paint);
    if (scale <= 0) return;
    c.save();
    c.translate(discX, discY);
    c.scale(scale, scale);
    c.rotate(-11);
    fill(INK);
    c.drawCircle(0, 0, 78, paint);
    c.save();
    c.rotate(platter);
    for (int i = 0; i < 6; i++) {
      float r = 55 + i * 3.6f;
      line(0xff413e49, 1.1f);
      c.drawCircle(0, 0, r, paint);
      line(0xff938ca6, 1.4f);
      arc(c, 0, 0, r, r, 199, 26);
      arc(c, 0, 0, r, r, 19, 26);
    }
    line(0xbafff7e4, 2.2f);
    arc(c, 0, 0, 74, 74, 270, 14);
    arc(c, 0, 0, 59, 59, 48, 11);
    fill(secondary);
    c.drawCircle(0, -66, 2.6f, paint);
    c.restore();
    fill(secondary);
    c.drawCircle(0, 0, 52, paint);
    c.save();
    c.rotate(label + tilt);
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
    line(0xffffe69a, 3.5f);
    arc(c, 0, 0, 39, 40, 168, 204);
    for (int side = -1; side <= 1; side += 2) {
      c.save();
      c.scale(side, 1);
      pill(c, 30, -7, 17, 29, 8, INK);
      pill(c, 33, -4, 11, 23, 5.5f, 0xffffc156);
      pill(c, 33, -4, 8, 23, 4f, 0xffffe795);
      pill(c, 35, -1, 3, 9, 2f, CREAM);
      fill(0xfffe97a1);
      path.rewind();
      path.moveTo(19, -21);
      path.lineTo(26, -27);
      path.lineTo(27, -18);
      path.close();
      c.drawPath(path, paint);
      if (side == 1 && phase > .13 && phase < .63) {
        line(CREAM, 3);
        arc(c, 13, 4, 5, 4, 195, 148);
      } else {
        pill(c, 9, -6, 7, 13, 4, CREAM);
        fill(INK);
        c.drawCircle(12, 1, 2.1f, paint);
      }
      line(CREAM, 2.2f);
      arc(c, 3.5f, 10, 3.5f, 4, 0, 180);
      line(0xffff919f, 3);
      c.drawLine(18, 10, 21, 10, paint);
      c.restore();
    }
    c.restore();
    star(c, -60, -55, 12 + e * 4, CREAM);
    star(c, 57, 52, 10 + e * 3, CREAM);
    star(c, 73, -42, 7 + e * 3, INK);
    star(c, -78, 39, 6 + e * 3, INK);
    if (e > .01f) {
      note(c, -76 + phase * 12, -24 - 52 * phase, e, INK);
      note(c, 55 + phase * 8, -36 - 41 * phase, e * .85f, CREAM);
    }
    c.restore();
    // The meter is an index, not an audio waveform.
    float left = 29 * d, step = (w - 2 * left) / 47f, mid = h - 36 * d;
    fill(0xffffffff);
    paint.setShader(pane);
    c.drawRoundRect(d * 12, mid - 23 * d, w - 12 * d, mid + 23 * d, 24 * d, 24 * d, paint);
    paint.setShader(null);
    line(0x99ffffff, d * .85f);
    c.drawRoundRect(d * 12, mid - 23 * d, w - 12 * d, mid + 23 * d, 24 * d, 24 * d, paint);
    float progress = Math.max(0, value);
    float cursor = left + (w - left * 2) * progress;
    if (home.slider != null && home.slider.hasFocus()) {
      line(INK, 1.6f * d);
      c.drawRoundRect(d * 12, mid - 23 * d, w - 12 * d, mid + 23 * d, 24 * d, 24 * d, paint);
    }
    for (int i = 0; i < 48; i++) {
      boolean lit = i < Math.round(progress * 48);
      float a = i / 47f;
      // A short crest travels with the handle. The bars rest at their original heights.
      float offset = (a - progress) * direction;
      float falloff = Math.max(0, 1 - Math.abs(offset) * 1.9f);
      float ripple = wave * falloff * (float) Math.cos(offset * 39 - Math.toRadians(platter * 3));
      float pulse = e * (float) Math.cos(13 * a - phase * 6);
      float x = left + i * step;
      float base = (float) Math.abs(Math.sin(13 * a) * Math.cos(24 * a));
      float r = d * Math.max(2, Math.min(19, 5.5f + base * 9 + 3 * pulse + 7 * ripple));
      line(lit ? INK : 0x4b242129, Math.min(step * .56f, 3.7f * d));
      if (Math.abs(x - cursor) > d * 7) c.drawLine(x, mid - r, x, mid + r, paint);
    }
    float half = (scrubbing ? 8 : 6) * d, ht = (scrubbing ? 20 : 17) * d;
    pill(
        c, cursor - half - d, mid - ht - d, 2 * half + 2 * d, 2 * ht + 2 * d, half + d, 0xbaffffff);
    pill(c, cursor - half, mid - ht, 2 * half, 2 * ht, half, INK);
    pill(c, cursor - 1.3f * d, mid - 6 * d, 2.6f * d, 12 * d, d, CREAM);
  }
}
