package local.duke.memory;

import android.graphics.*;
import android.view.View;

final class Glyph extends View {
  enum Type {
    HEAD,
    CLOCK,
    GEAR,
    BT,
    QUIET,
    CLOSE,
    CHEVRON,
    TUNE,
    CHECK,
    PIN,
    REFRESH,
    PLAY,
    SPEAKER,
    BELL,
    ARROW,
    HEART,
    DISC
  }

  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  Type kind;

  void type(Type next) {
    if (kind != next) {
      kind = next;
      invalidate();
    }
  }

  final Path path = new Path();
  int color;

  Glyph(Home h, Type type, int tint) {
    super(h);
    kind = type;
    color = tint;
  }

  void stroke(Canvas c, float... coords) {
    path.rewind();
    path.moveTo(coords[0], coords[1]);
    for (int i = 2; i < coords.length; i += 2) path.lineTo(coords[i], coords[i + 1]);
    c.drawPath(path, p);
  }

  protected void onDraw(Canvas c) {
    float s = Math.min(getWidth(), getHeight()) / 24f;
    c.translate(getWidth() * .5f, getHeight() * .5f);
    c.scale(s, s);
    p.setStrokeWidth(1.9f);
    p.setColor(color);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    p.setStyle(Paint.Style.STROKE);
    switch (kind) {
      case HEAD:
        c.drawArc(-9, -9, 9, 9, 180, 180, false, p);
        c.drawRoundRect(-9, -1, -4, 8, 2, 2, p);
        c.drawRoundRect(4, -1, 9, 8, 2, 2, p);
        break;
      case CLOCK:
        c.drawArc(-8, -8, 8, 8, -157, 302, false, p);
        stroke(c, -9, -7, -9, -2, -4, -2);
        stroke(c, 0, -4, 0, 0, 3, 2);
        break;
      case GEAR:
        c.drawCircle(0, 0, 3, p);
        c.drawCircle(0, 0, 7.6f, p);
        p.setStrokeWidth(3.2f);
        for (int i = 0; i < 8; i++) {
          c.drawLine(0, -8, 0, -9, p);
          c.rotate(45);
        }
        break;
      case BT:
        stroke(c, -6, -6, 6, 5, 0, 10, 0, -10, 6, -5, -6, 6);
        break;
      case QUIET:
        stroke(c, -9, -3, -5, -3, 0, -8, 0, 8, -5, 3, -9, 3, -9, -3);
        c.drawArc(-3, -5, 5, 5, -48, 96, false, p);
        break;
      case CLOSE:
        stroke(c, -6, -6, 6, 6);
        stroke(c, 6, -6, -6, 6);
        break;
      case CHEVRON:
        stroke(c, -2, -5, 3, 0, -2, 5);
        break;
      case TUNE:
        for (int i = -1; i <= 1; i++) {
          float y = 6 * i, x = i == 0 ? -3 : 3;
          c.drawLine(-9, y, x - 2, y, p);
          c.drawCircle(x, y, 2, p);
          c.drawLine(x + 2, y, 9, y, p);
        }
        break;
      case CHECK:
        stroke(c, -7, 0, -2, 5, 8, -6);
        break;
      case PIN:
        stroke(c, -4, -9, 4, -9, 3, -2, 7, 2, -7, 2, -3, -2, -4, -9);
        c.drawLine(0, 2, 0, 9, p);
        break;
      case REFRESH:
        c.drawArc(-8, -8, 8, 8, 3, 308, false, p);
        stroke(c, 7, -10, 7, -5, 2, -5);
        break;
      case PLAY:
        c.drawCircle(0, 0, 9, p);
        stroke(c, -2, -4, -2, 4, 4, 0, -2, -4);
        break;
      case SPEAKER:
        c.drawRoundRect(-7, -9, 7, 9, 3, 3, p);
        c.drawCircle(0, 2, 3.2f, p);
        c.drawPoint(0, -5, p);
        break;
      case BELL:
        c.drawArc(-6, -8, 6, 4, 180, 180, false, p);
        stroke(c, -6, -2, -6, 0, -8, 5, 8, 5, 6, 0, 6, -2);
        stroke(c, -1, 8, 1, 8);
        break;
      case ARROW:
        stroke(c, -8, 0, 8, 0);
        stroke(c, 2, -6, 8, 0, 2, 6);
        break;
      case HEART:
        path.rewind();
        path.moveTo(0, 8);
        path.cubicTo(-20, -5, -5, -12, 0, -5);
        path.cubicTo(5, -12, 20, -5, 0, 8);
        c.drawPath(path, p);
        break;
      case DISC:
        c.drawCircle(0, 0, 9, p);
        c.drawCircle(0, 0, 3, p);
        c.drawArc(-6, -6, 6, 6, 200, 40, false, p);
        break;
    }
  }
}
