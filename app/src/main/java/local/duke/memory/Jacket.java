package local.duke.memory;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.*;

/** Mini sleeve for a single status or limit. The rotating dial follows the slider. */
final class Jacket extends FrameLayout {
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  final RectF arc = new RectF();
  final Drawable face;
  final TextView detail;
  final int other;
  int level = 100;

  Jacket(Home h, LinearLayout parent, String title, String text) {
    super(h);
    face = h.getDrawable(R.drawable.mark);
    face.setBounds(-70, -70, 70, 70);
    other = h.contrast;
    setWillNotDraw(false);
    setBackground(h.round(h.tint, 27));
    setClipToOutline(true);
    setMinimumHeight(h.dp(142));
    LinearLayout copy = h.group(null, false, 0);
    h.pad(copy, 18, 19);
    h.text(copy, title, 14, Home.INK, 560);
    h.gap(copy, 7);
    detail = h.text(copy, text, 22, Home.INK, 745);
    int width =
        h.dp(Math.min(500, h.getResources().getConfiguration().screenWidthDp - 36) * 61 / 100);
    addView(copy, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER_VERTICAL));
    parent.addView(this, h.lp(-1, -2));
    h.gap(parent, 9);
  }

  void level(int n) {
    level = n;
    invalidate();
  }

  protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), s = Math.min(w * .4f, h * .9f) / 120;
    c.save();
    c.translate(w * .78f, h * .5f);
    c.scale(s, s);
    p.setStyle(Paint.Style.FILL);
    p.setColor(0x3affffff);
    c.drawCircle(0, 0, 78, p);
    c.drawCircle(0, 0, 66, p);
    p.setColor(Home.INK);
    c.drawCircle(0, 0, 56, p);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeWidth(4f);
    p.setColor(other);
    arc.set(-50, -50, 50, 50);
    c.drawArc(arc, -90, level * 3.6f, false, p);
    c.rotate((level - 100) * .4f);
    p.setStyle(Paint.Style.FILL);
    p.setColor(other);
    c.drawCircle(0, 0, 43, p);
    face.draw(c);
    c.restore();
  }
}
