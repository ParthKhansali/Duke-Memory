package local.duke.memory;

import static android.media.AudioManager.STREAM_MUSIC;

import android.media.*;
import android.view.*;
import android.widget.*;
import java.util.Objects;

/** The waveform is a seek bar. Dragging previews a step and release commits once. */
final class MediaSlider extends SeekBar {
  private final Home h;
  private final int slop;
  private float startX, startY;
  private int original, range, limit;
  private AudioDeviceInfo route, displayedOutput;
  private int displayedLevel = -1;
  private String profile;
  private boolean muted, tracking, fromThumb;

  MediaSlider(Home h) {
    super(h);
    this.h = h;
    slop = ViewConfiguration.get(h).getScaledTouchSlop();
    setContentDescription("Media volume");
    setBackground(null);
    setProgressDrawable(null);
    setThumb(null);
    setFocusable(true);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    setOnSeekBarChangeListener(
        new OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar bar) {}

          public void onStopTrackingTouch(SeekBar bar) {}

          public void onProgressChanged(SeekBar bar, int value, boolean byUser) {
            // Android handles keyboard and accessibility range actions.
            if (byUser) {
              if (begin()) commit(value);
              else h.render();
            }
          }
        });
  }

  void sync(int now, int max, AudioDeviceInfo output) {
    displayedOutput = output;
    displayedLevel = now;
    if (route != null && (now != original || max != range || !sameOutput(route, output))) cancel();
    if (tracking) return;
    if (max > 0 && max != getMax()) {
      setMax(max);
      setKeyProgressIncrement(1);
    }
    if (now != getProgress()) setProgress(now);
  }

  boolean previewing() {
    return tracking;
  }

  private int cap(String id) {
    return id == null || !Watch.enabled(h) || Devices.paused(h.prefs, id)
        ? 100
        : h.prefs.getInt(Devices.key(id, "limit"), 100);
  }

  private boolean begin() {
    route = null;
    if (!h.visible || !h.hasWindowFocus() || !h.stage.isHome()) return false;
    try {
      AudioManager audio = h.audio;
      AudioDeviceInfo device = Devices.output(audio);
      // A key or accessibility action can change SeekBar progress before this callback.
      // Compare the last system reading shown to the user, never the requested progress.
      if (!sameOutput(displayedOutput, device) || !Watch.controllable(audio)) return false;
      int type = device.getType();
      if (type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
          && type != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
          && type != AudioDeviceInfo.TYPE_WIRED_HEADPHONES
          && type != AudioDeviceInfo.TYPE_WIRED_HEADSET
          && type != AudioDeviceInfo.TYPE_USB_HEADSET
          && type != AudioDeviceInfo.TYPE_BLE_HEADSET) return false;
      profile = Devices.lookup(h, device);
      range = audio.getStreamMaxVolume(STREAM_MUSIC);
      original = audio.getStreamVolume(STREAM_MUSIC);
      if (original != displayedLevel
          || range <= 0
          || range != getMax()
          || original < 0
          || original > range) return false;
      limit = cap(profile);
      muted = audio.isStreamMute(STREAM_MUSIC);
      route = device;
      return true;
    } catch (RuntimeException unavailable) {
      return false;
    }
  }

  private boolean sameOutput(AudioDeviceInfo first, AudioDeviceInfo now) {
    return first != null
        && now != null
        && first.getId() == now.getId()
        && first.getType() == now.getType()
        && Objects.equals(first.getAddress(), now.getAddress());
  }

  private boolean same(AudioDeviceInfo first, AudioDeviceInfo now) {
    return sameOutput(first, now) && Objects.equals(profile, Devices.lookup(h, now));
  }

  private void commit(int requested) {
    AudioDeviceInfo initial = route;
    boolean previewed = tracking;
    cancel();
    if (initial == null) return;
    try {
      AudioManager audio = h.audio;
      if (!h.visible
          || !h.hasWindowFocus()
          || !h.stage.isHome()
          || !Watch.controllable(audio)
          || audio.getStreamMaxVolume(STREAM_MUSIC) != range
          || !same(initial, Devices.output(audio))
          || audio.isStreamMute(STREAM_MUSIC) != muted
          || audio.getStreamVolume(STREAM_MUSIC) != original) return;
      int goal = Rule.manual(requested, range, Math.min(limit, cap(profile)));
      if (goal == original) return;
      if (!same(initial, Devices.output(audio))
          || !Watch.controllable(audio)
          || audio.getStreamVolume(STREAM_MUSIC) != original) return;
      audio.setStreamVolume(STREAM_MUSIC, goal, 0);
      if (previewed && audio.getStreamVolume(STREAM_MUSIC) == goal) {
        if (h.record.progress != null) h.record.progress.cancel();
        h.record.value = goal / (float) range;
      }
      // No grace period for unrelated jumps. Accept only exact, same-route readback.
      if (Watch.live != null
          && profile != null
          && same(initial, Devices.output(audio))
          && audio.getStreamVolume(STREAM_MUSIC) == goal
          && !audio.isStreamMute(STREAM_MUSIC))
        Watch.live.manualLevel(profile, initial.getId(), range, goal);
    } catch (RuntimeException unavailable) {
      hint("Android couldn't change this volume.");
    } finally {
      h.render();
      h.refresh();
    }
  }

  private void hint(String message) {
    Toast.makeText(h, message, Toast.LENGTH_SHORT).show();
  }

  void cancel() {
    route = null;
    tracking = false;
    setPressed(false);
    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    h.record.preview = -1;
    h.record.invalidate();
  }

  private float thumbPosition() {
    return h.dp(29) + (getWidth() - 2 * h.dp(29)) * original / (float) range;
  }

  private int stepAt(float x) {
    float inset = h.dp(29);
    return Math.round(
        range * Math.max(0, Math.min(1, (x - inset) / Math.max(1, getWidth() - 2 * inset))));
  }

  public boolean onTouchEvent(MotionEvent event) {
    int action = event.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      if (!begin()) {
        hint("Select one media output outside a call.");
        h.render();
        return true;
      }
      startX = event.getX();
      startY = event.getY();
      float thumb = thumbPosition();
      fromThumb = Math.abs(startX - thumb) <= h.dp(28);
      return true;
    }
    if (route == null) return true;
    if (action == MotionEvent.ACTION_CANCEL || event.getPointerCount() > 1) {
      cancel();
      h.render();
      return true;
    }
    float dx = event.getX() - startX, dy = event.getY() - startY;
    if (!tracking && Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx)) {
      cancel();
      h.render();
      return true;
    }
    if (!tracking && Math.abs(dx) > slop) {
      tracking = true;
      setPressed(true);
      getParent().requestDisallowInterceptTouchEvent(true);
    }
    int goal = Rule.manual(stepAt(event.getX()), range, limit);
    if (!Rule.permitRaise(original, goal, muted, tracking && fromThumb && dx > slop)) {
      if (action == MotionEvent.ACTION_UP) {
        cancel();
        h.render();
        hint("Drag from the handle to turn up.");
        return true;
      }
      goal = original;
    }
    if (action == MotionEvent.ACTION_UP) {
      if (!tracking
          && fromThumb
          && Math.abs(dx) <= slop
          && Math.abs(startX - thumbPosition()) < h.dp(9)) goal = original;
      commit(goal);
      return true;
    }
    if (tracking) {
      h.record.preview = goal / (float) range;
      h.record.invalidate();
      h.reading(goal, range, true);
    }
    return true;
  }

  protected void onFocusChanged(boolean gain, int direction, android.graphics.Rect rect) {
    super.onFocusChanged(gain, direction, rect);
    if (h != null && h.record != null) h.record.invalidate();
  }
}
