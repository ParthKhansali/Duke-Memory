package local.duke.memory;

import android.animation.*;
import android.graphics.*;
import android.os.Build;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import android.window.*;

/** Keep one lightweight view per open page. The system owns Back at the root. */
final class Stage extends FrameLayout {
  private final Home h;
  private final OnBackInvokedCallback back;
  private ValueAnimator slide, flight;
  private boolean registered, dragging;
  private float progress, corner;
  private int side = 1;
  private final ViewOutlineProvider outline =
      new ViewOutlineProvider() {
        public void getOutline(View v, Outline o) {
          o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), corner);
        }
      };

  Stage(Home h) {
    super(h);
    this.h = h;
    setBackgroundColor(h.dark ? 0xff0b090e : 0xffe3e0e8);
    back = Build.VERSION.SDK_INT >= 34 ? new Gesture(this) : this::pop;
  }

  ScrollView screen() {
    ScrollView scroll = new ScrollView(h);
    scroll.setFillViewport(true);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setBackgroundColor(h.bg);
    scroll.setOnApplyWindowInsetsListener(
        (v, i) -> {
          Insets x =
              i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
          int margin =
              h.dp(Math.max(18, (getResources().getConfiguration().screenWidthDp - 500) / 2));
          v.setPadding(x.left + margin, x.top + h.dp(10), x.right + margin, x.bottom + h.dp(20));
          return i;
        });
    return scroll;
  }

  boolean isHome() {
    return getChildCount() == 1;
  }

  View top() {
    return getChildAt(getChildCount() - 1);
  }

  View below() {
    return getChildAt(getChildCount() - 2);
  }

  void finishMotion() {
    if (flight != null) flight.end();
    if (slide != null) slide.end();
    if (dragging) {
      dragging = false;
      settle(false);
    }
    for (int n = 0; n < getChildCount(); n++) endRows(getChildAt(n));
  }

  private void endRows(View v) {
    ViewGroup rows = (ViewGroup) ((ScrollView) v).getChildAt(0);
    for (int i = 0; i < rows.getChildCount(); i++) {
      View row = rows.getChildAt(i);
      row.animate().cancel();
      row.setTranslationY(0);
      row.setAlpha(1);
      row.setScaleX(1);
      row.setScaleY(1);
      row.setRotationX(0);
      row.setRotationY(0);
    }
  }

  private void callbacks() {
    if (registered == !isHome()) return;
    registered = !isHome();
    if (registered)
      h.getOnBackInvokedDispatcher()
          .registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, back);
    else h.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(back);
  }

  void destroy() {
    finishMotion();
    if (registered) h.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(back);
    registered = false;
  }

  void push(ScrollView page) {
    finishMotion();
    h.record.stop();
    View old = top();
    old.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    ((ViewGroup) old).setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
    addView(page);
    page.requestApplyInsets();
    callbacks();
    side = 1;
    page.setOutlineProvider(outline);
    page.setClipToOutline(true);
    if (!h.motion()) {
      settle(false);
      return;
    }
    frame(1);
    animateTo(false, 335);
    page.post(
        () -> {
          if (h.motion() && top() == page) rise((ViewGroup) page.getChildAt(0), false);
        });
  }

  void home() {
    finishMotion();
    if (isHome()) return;
    if (getChildCount() > 2) removeViews(1, getChildCount() - 2);
    pop();
  }

  void pop() {
    if (isHome()) return;
    if (!dragging) {
      if (slide != null) slide.end();
      if (isHome()) return;
      side = 1;
    }
    dragging = false;
    below().setVisibility(VISIBLE);
    if (!h.motion()) {
      settle(true);
      return;
    }
    animateTo(true, Math.round(245 - 110 * progress));
  }

  private void animateTo(boolean remove, int ms) {
    slide = ValueAnimator.ofFloat(progress, remove ? 1 : 0);
    slide.setDuration(ms);
    slide.setInterpolator(h.ease);
    slide.addUpdateListener(a -> frame((float) a.getAnimatedValue()));
    slide.addListener(
        new AnimatorListenerAdapter() {
          public void onAnimationEnd(Animator a) {
            slide = null;
            settle(remove);
          }
        });
    slide.start();
  }

  private void settle(boolean remove) {
    if (remove) removeView(top());
    if (!isHome()) {
      restore(below());
      below().setVisibility(INVISIBLE);
    }
    View now = top();
    restore(now);
    now.setVisibility(VISIBLE);
    now.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    ((ViewGroup) now).setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
    progress = 0;
    callbacks();
    if (remove) h.panels.returned();
  }

  private void restore(View page) {
    page.setTranslationX(0);
    page.setScaleX(1);
    page.setScaleY(1);
    page.setAlpha(1);
    page.setClipToOutline(false);
  }

  private void frame(float p) {
    progress = p;
    float w = getWidth();
    View a = top(), b = below();
    a.setClipToOutline(true);
    corner = h.dp(36) * Math.min(1, p * 3.5f);
    a.invalidateOutline();
    a.setTranslationX(side * w * p);
    a.setScaleX(1 - .10f * p);
    a.setScaleY(1 - .10f * p);
    a.setAlpha(1f);
    float depth = 1 - p;
    b.setScaleX(1 - .06f * depth);
    b.setScaleY(1 - .06f * depth);
    b.setTranslationX(-side * w * .08f * depth);
    b.setAlpha(1 - .15f * depth);
  }

  // Isolate API 34 types so Android 13 only resolves the invoked callback.
  private static final class Gesture implements OnBackAnimationCallback {
    final Stage s;

    Gesture(Stage s) {
      this.s = s;
    }

    public void onBackStarted(BackEvent e) {
      if (s.slide != null) s.slide.end();
      if (s.isHome() || !s.h.motion()) return;
      s.side = e.getSwipeEdge() == BackEvent.EDGE_RIGHT ? -1 : 1;
      s.dragging = true;
      s.below().setVisibility(VISIBLE);
      s.frame(0);
    }

    public void onBackProgressed(BackEvent e) {
      if (s.dragging) s.frame(Math.min(.84f, e.getProgress() * .93f));
    }

    public void onBackCancelled() {
      if (!s.dragging) return;
      s.dragging = false;
      s.animateTo(false, 185);
    }

    public void onBackInvoked() {
      s.pop();
    }
  }

  public boolean onInterceptTouchEvent(MotionEvent event) {
    return dragging || slide != null || super.onInterceptTouchEvent(event);
  }

  void rise(ViewGroup rows, boolean home) {
    if (!h.motion()) return;
    if (home) h.record.turn(false);
    for (int i = 0; i < rows.getChildCount(); i++) {
      View v = rows.getChildAt(i);
      if (!home && i == 0) continue;
      v.setAlpha(0);
      v.setTranslationY(h.dp(home ? 32 : 18));
      v.animate()
          .alpha(1)
          .translationY(0)
          .setStartDelay(Math.min(6, i) * (home ? 38 : 25))
          .setDuration(home ? 395 : 290)
          .setInterpolator(h.ease)
          .start();
      // Do not carry the entrance delay over to the next press.
      v.animate().setStartDelay(0);
    }
  }

  void launch(SplashScreenView splash, ImageView badge) {
    View icon = splash.getIconView();
    if (!h.motion() || icon == null || icon.getWidth() == 0 || badge.getWidth() == 0 || !isHome()) {
      splash.remove();
      return;
    }
    int[] from = new int[2], dest = new int[2];
    icon.getLocationOnScreen(from);
    badge.getLocationOnScreen(dest);
    float x = dest[0] + badge.getWidth() * .5f - from[0] - icon.getWidth() * .5f;
    float y =
        dest[1]
            + badge.getHeight() * .5f
            - from[1]
            - icon.getHeight() * .5f
            - h.header.getTranslationY();
    float ratio = badge.getWidth() * 1.5f / icon.getWidth();
    badge.setAlpha(0f);
    splash.setBackgroundColor(Color.TRANSPARENT);
    PathInterpolator travel = new PathInterpolator(.46f, 0, .13f, 1);
    flight = ValueAnimator.ofFloat(0, 1);
    flight.setDuration(560);
    flight.setInterpolator(travel);
    flight.addUpdateListener(
        a -> {
          float t = (float) a.getAnimatedValue(), size = 1 + (ratio - 1) * (1 - (1 - t) * (1 - t));
          icon.setScaleX(size);
          icon.setScaleY(size);
          icon.setTranslationX(x * t);
          icon.setTranslationY(y * t - h.dp(30) * 4 * t * (1 - t));
          icon.setRotation(-18 * 4 * t * (1 - t));
          float blend = Math.max(0, (t - .84f) / .16f);
          badge.setAlpha(blend);
          icon.setAlpha(1 - blend);
        });
    flight.addListener(
        new AnimatorListenerAdapter() {
          public void onAnimationEnd(Animator a) {
            badge.setAlpha(1f);
            splash.remove();
            flight = null;
          }
        });
    flight.start();
  }
}
