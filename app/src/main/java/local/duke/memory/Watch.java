package local.duke.memory;

import static android.media.AudioManager.STREAM_MUSIC;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.view.KeyEvent;
import java.util.List;
import java.util.Objects;

public class Watch extends Service {
  static Watch live;
  static Runnable observer;
  static String state = "";
  static final String CH = "duke";
  private static final String QUIET = "local.duke.memory.QUIET";
  static final String VOLUME = "android.media.VOLUME_CHANGED_ACTION";
  static final AudioAttributes MEDIA =
      new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build();

  static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("duke", 0);
  }

  static boolean enabled(Context c) {
    return prefs(c).getBoolean("enabled", false)
        && c.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) == 0;
  }

  static void show(String text) {
    state = text;
    if (observer != null) observer.run();
  }

  static boolean match(Context c, AudioDeviceInfo d) {
    String id = Devices.lookup(c, d);
    return id != null && !Devices.paused(prefs(c), id);
  }

  static boolean present(Context c) {
    try {
      for (AudioDeviceInfo d :
          c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS))
        if (match(c, d)) return true;
    } catch (RuntimeException ignored) {
    }
    return false;
  }

  private PendingIntent quietButton;
  private int quietRoute = -1;
  private String buttonId;

  // Bind the notification action to the route that was visible when it was issued.
  void offerQuiet(String id, int routeId) {
    if (Objects.equals(buttonId, id) && quietRoute == routeId) return;
    if (quietButton != null) quietButton.cancel();
    quietButton = null;
    QuietTile.refresh(this);
    buttonId = id;
    quietRoute = routeId;
    if (id != null) {
      Intent intent =
          new Intent(this, Watch.class)
              .setAction(QUIET)
              .putExtra("route", routeId)
              .putExtra("profile", id);
      quietButton =
          PendingIntent.getService(
              this, 1, intent, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    refreshNotice();
  }

  void refreshNotice() {
    if (stopping) return;
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (nm.areNotificationsEnabled()) nm.notify(1, notice(this, false, quietButton));
  }

  static Notification notice(Context c, boolean blocked) {
    return notice(c, blocked, null);
  }

  private static Notification notice(Context c, boolean blocked, PendingIntent button) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm.getNotificationChannel(CH) == null)
      nm.createNotificationChannel(
          new NotificationChannel(CH, "Volume memory", NotificationManager.IMPORTANCE_LOW));
    Notification.Builder builder = new Notification.Builder(c, CH);
    if (button != null)
      builder.addAction(
          new Notification.Action.Builder(
                  android.graphics.drawable.Icon.createWithResource(c, R.drawable.mini),
                  "Quiet now",
                  button)
              .build());
    return builder
        .setSmallIcon(R.drawable.mini)
        .setColor(0xff59539b)
        .setContentTitle(blocked ? "Tap to resume Duke Memory" : "Duke Memory")
        .setContentText(
            blocked ? "Android paused automatic startup." : "Watching media volume while connected")
        .setOngoing(!blocked)
        .setOnlyAlertOnce(true)
        .setAutoCancel(blocked)
        .setShowWhen(false)
        .setContentIntent(
            PendingIntent.getActivity(
                c,
                0,
                new Intent(c, Home.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE))
        .build();
  }

  static void cancel(Context c) {
    c.getSystemService(NotificationManager.class).cancel(2);
  }

  static int target(SharedPreferences p, String id, int max) {
    String key = Devices.key(id, "level");
    int saved = p.contains(key) ? Math.round(max * p.getFloat(key, .1f)) : Rule.quiet(max, 100);
    return Math.min(saved, max * p.getInt(Devices.key(id, "limit"), 100) / 100);
  }

  static boolean controllable(AudioManager a) {
    return a.getMode() == AudioManager.MODE_NORMAL && !a.isVolumeFixed();
  }

  // Every reduction, including the notification shortcut and denied-start fallback,
  // checks the real output a second time immediately before the media write.
  static boolean quiet(Context c, String id) {
    if (id == null || id.isEmpty()) return false;
    try {
      AudioManager a = c.getSystemService(AudioManager.class);
      int max = a.getStreamMaxVolume(STREAM_MUSIC);
      if (max <= 0) return false;
      return reduce(c, id, Rule.quiet(max, prefs(c).getInt(Devices.key(id, "limit"), 100)));
    } catch (RuntimeException ignored) {
      return false;
    }
  }

  private static boolean reduce(Context c, String id, int goal) {
    AudioManager a = c.getSystemService(AudioManager.class);
    AudioDeviceInfo current = Devices.output(a);
    if (current == null || !id.equals(Devices.lookup(c, current)) || !controllable(a)) return false;
    int level = a.getStreamVolume(STREAM_MUSIC);
    AudioDeviceInfo latest = Devices.output(a);
    if (latest == null
        || latest.getId() != current.getId()
        || !id.equals(Devices.lookup(c, latest))
        || Devices.paused(prefs(c), id)
        || !controllable(a)) return false;
    if (level <= goal || a.getStreamVolume(STREAM_MUSIC) <= goal || a.isStreamMute(STREAM_MUSIC))
      return true;
    a.setStreamVolume(STREAM_MUSIC, goal, 0);
    if (live != null) live.soon();
    return true;
  }

  static void firstCheck(Context c) {
    try {
      Devices.enrollIfArmed(c);
      AudioManager a = c.getSystemService(AudioManager.class);
      int max = a.getStreamMaxVolume(STREAM_MUSIC);
      String id = Devices.current(c);
      if (id != null && max > 0) reduce(c, id, target(prefs(c), id, max));
    } catch (RuntimeException ignored) {
    }
  }

  static void blocked(Context c) {
    if (enabled(c)) firstCheck(c);
    QuietTile.refresh(c);
    show("Open the app to resume");
    try {
      c.getSystemService(NotificationManager.class).notify(2, notice(c, true));
    } catch (RuntimeException ignored) {
    }
  }

  static void start(Context c, boolean connecting) {
    start(c, connecting, null, 0);
  }

  static void start(Context c, boolean connecting, String pauseId, long connectedAt) {
    if (!enabled(c)) return;
    if (!connecting) {
      try {
        Devices.enrollIfArmed(c);
      } catch (RuntimeException ignored) {
      }
    }
    if (live != null && !live.stopping) {
      if (connecting) live.waitForRoute();
      if (pauseId != null) live.openWindow(pauseId, connectedAt);
      live.burst();
      return;
    }
    if (!connecting && !present(c)) {
      show("");
      return;
    }
    try {
      Intent start = new Intent(c, Watch.class);
      if (pauseId != null) start.putExtra("pauseFor", pauseId).putExtra("connectedAt", connectedAt);
      c.startForegroundService(start);
    } catch (RuntimeException e) {
      blocked(c);
    }
  }

  final Handler h = new Handler(Looper.getMainLooper());
  AudioManager audio;
  SharedPreferences p;
  String profile = "";
  int route = -1, accepted = -1, range = -1;
  long until, stopAt;
  boolean registered, stopping;

  public IBinder onBind(Intent i) {
    return null;
  }

  public void onCreate() {
    super.onCreate();
    audio = getSystemService(AudioManager.class);
    p = prefs(this);
    try {
      startForeground(1, notice(this, false));
    } catch (RuntimeException denied) {
      blocked(this);
      stopSelf();
      return;
    }
    live = this;
    cancel(this);
    waitForRoute();
    IntentFilter f = new IntentFilter(VOLUME);
    f.addAction("android.media.STREAM_DEVICES_CHANGED_ACTION");
    f.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
    registerReceiver(volume, f, RECEIVER_NOT_EXPORTED);
    getContentResolver()
        .registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, settings);
    audio.registerAudioDeviceCallback(dev, h);
    audio.registerAudioPlaybackCallback(play, h);
    audio.addOnModeChangedListener(getMainExecutor(), mode);
    registered = true;
    burst();
  }

  public int onStartCommand(Intent i, int flags, int id) {
    if (live != this || stopping) return START_NOT_STICKY;
    if (i != null && QUIET.equals(i.getAction())) {
      if (route >= 0
          && route == i.getIntExtra("route", -1)
          && profile.equals(i.getStringExtra("profile"))
          && enabled(this)) quiet(this, profile);
    } else if (i != null && i.hasExtra("pauseFor")) {
      openWindow(i.getStringExtra("pauseFor"), i.getLongExtra("connectedAt", 0));
    }
    return START_STICKY;
  }

  public void onDestroy() {
    if (quietButton != null) quietButton.cancel();
    QuietTile.refresh(this);
    if (registered) {
      getContentResolver().unregisterContentObserver(settings);
      unregisterReceiver(volume);
      audio.unregisterAudioDeviceCallback(dev);
      audio.unregisterAudioPlaybackCallback(play);
      audio.removeOnModeChangedListener(mode);
    }
    h.removeCallbacksAndMessages(null);
    if (live == this) {
      live = null;
      show("");
    }
    super.onDestroy();
  }

  final AudioManager.OnModeChangedListener mode = m -> burst();
  final AudioManager.AudioPlaybackCallback play =
      new AudioManager.AudioPlaybackCallback() {
        public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
          soon();
        }
      };
  final AudioDeviceCallback dev =
      new AudioDeviceCallback() {
        public void onAudioDevicesAdded(AudioDeviceInfo[] devices) {
          burst();
        }

        public void onAudioDevicesRemoved(AudioDeviceInfo[] devices) {
          burst();
        }
      };
  final BroadcastReceiver volume =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (VOLUME.equals(i.getAction())) {
            if (i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", STREAM_MUSIC)
                == STREAM_MUSIC) soon();
          } else burst();
        }
      };

  // Some Android builds omit the volume broadcast. Only re-read the public
  // media index on a settings signal. No individual system setting is read.
  static boolean related(android.net.Uri uri) {
    if (uri == null || android.provider.Settings.System.CONTENT_URI.equals(uri)) return true;
    String last = uri.getLastPathSegment();
    return last != null && last.contains("volume");
  }

  final android.database.ContentObserver settings =
      new android.database.ContentObserver(h) {
        @Override
        public void onChange(boolean self) {
          soon();
        }

        @Override
        public void onChange(boolean self, android.net.Uri uri) {
          if (related(uri)) soon();
        }
      };
  final Runnable read = this::check;
  final Runnable later = this::check;
  final Runnable settled = this::check;
  final Runnable expire = this::check;
  final Runnable verify = this::check;

  void soon() {
    h.removeCallbacks(read);
    h.post(read);
  }

  void burst() {
    if (live != this) return;
    soon();
    h.removeCallbacks(later);
    h.postDelayed(later, 320);
    h.removeCallbacks(settled);
    h.postDelayed(settled, 2200);
  }

  // A connection may arrive just before Android removes the previous output.
  // Keep a finite grace period even if the service was already running.
  void waitForRoute() {
    stopAt = SystemClock.elapsedRealtime() + 6000;
    h.removeCallbacks(expire);
    h.postDelayed(expire, 6010);
  }

  void disconnected(String id) {
    if (id == null || id.equals(pauseId)) pauseId = null;
    if (id == null || id.equals(lastConnection)) lastConnection = null;
    if (id == null || id.equals(profile)) route = -1;
    if (!present(this) && SystemClock.elapsedRealtime() >= stopAt) {
      finishWatch();
      return;
    }
    burst();
  }

  void finishWatch() {
    stopping = true;
    h.removeCallbacksAndMessages(null);
    stopSelf();
  }

  private String pauseId, lastConnection;
  private long connectedAt;

  void openWindow(String id, long at) {
    if (id == null
        || id.equals(lastConnection)
        || !Rule.fresh(at, SystemClock.elapsedRealtime(), 3000)) return;
    lastConnection = id;
    connectedAt = at;
    pauseId = id;
  }

  void pauseIfNeeded(String id, int routeId, long now) {
    if (pauseId == null) return;
    if (!Rule.fresh(connectedAt, now, 3000)
        || !enabled(this)
        || !controllable(audio)
        || !p.getBoolean(Devices.key(pauseId, "pausePlay"), false)
        || Devices.paused(p, pauseId)) {
      pauseId = null;
      return;
    }
    if (!audio.isMusicActive()) return;
    String expected = pauseId;
    pauseId = null; // Consume before dispatch, including if media appeared on a different device.
    if (!expected.equals(id)) return;
    AudioDeviceInfo current = Devices.output(audio);
    if (current == null
        || current.getId() != routeId
        || !expected.equals(Devices.lookup(this, current))
        || !controllable(audio)
        || !audio.isMusicActive()
        || !Rule.fresh(connectedAt, SystemClock.elapsedRealtime(), 3000)) return;
    try {
      audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
      audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
    } catch (RuntimeException ignored) {
    } // Some players ignore system media keys.
  }

  int pending = -1, from, attempts;
  long lastWrite = -10000;

  // User control only. An exact slider write is the new session reference, even
  // with a pinned reconnect level. A later system event still follows Rule.goal.
  void manualLevel(String id, int output, int max, int step) {
    if (live != this
        || stopping
        || !enabled(this)
        || route != output
        || !id.equals(profile)
        || Devices.paused(p, id)
        || !controllable(audio)
        || audio.getStreamVolume(STREAM_MUSIC) != step) return;
    accepted = step;
    range = max;
    pending = -1;
    attempts = 0;
    until = 0;
    soon();
  }

  void check() {
    if (stopping || live != this) return;
    if (!enabled(this)) {
      finishWatch();
      return;
    }
    try {
      long now = SystemClock.elapsedRealtime();
      Devices.enrollIfArmed(this);
      AudioDeviceInfo device = Devices.output(audio);
      String key = Devices.lookup(this, device);
      if (Devices.paused(p, key)) key = null;
      int id = key == null ? -1 : device.getId();
      try {
        pauseIfNeeded(key, id, now);
      } catch (RuntimeException ignored) {
        pauseId = null;
      }
      if (id < 0) {
        offerQuiet(null, -1);
        route = -1;
        pending = -1;
        if (!present(this)) {
          if (now >= stopAt) {
            finishWatch();
            return;
          }
          h.removeCallbacks(expire);
          h.postDelayed(expire, stopAt - now + 10);
          show("Connecting");
          return;
        }
        show("Choose a monitored output");
        return;
      }
      if (stopAt != 0 && (id != route || now >= stopAt)) {
        stopAt = 0;
        h.removeCallbacks(expire);
      }
      if (!controllable(audio)) {
        offerQuiet(null, -1);
        route = -1;
        pending = -1;
        show("Audio control paused");
        return;
      }

      if (id != route || !key.equals(profile)) {
        profile = key;
        attempts = 0;
        lastWrite = -10000;
        route = id;
        accepted = -1;
        until = now + 1800;
        pending = -1;
        h.removeCallbacks(settled);
        h.postDelayed(settled, 1850);
      }
      int max = audio.getStreamMaxVolume(STREAM_MUSIC), v = audio.getStreamVolume(STREAM_MUSIC);
      if (max <= 0 || v < 0 || v > max) return;
      String level = Devices.key(key, "level");
      int saved = target(p, key, max);
      int cap = p.getInt(Devices.key(key, "limit"), 100);
      if (range != max) {
        accepted = -1;
        range = max;
      }
      boolean reconnect = now < until;
      int goal = Rule.goal(Rule.baseline(saved, accepted, reconnect), v, max, reconnect, cap);
      if (pending >= 0 && !Rule.fresh(lastWrite, now, 1800)) pending = -1;
      if (pending >= 0 && v == pending && !audio.isStreamMute(STREAM_MUSIC)) {
        p.edit()
            .putString(Devices.key(key, "last"), from + " → " + pending + " of " + max)
            .putLong(Devices.key(key, "time"), System.currentTimeMillis())
            .apply();
        pending = -1;
      }
      if (v > goal) {
        if (now - lastWrite > 4000) attempts = 0;
        if (attempts >= 2) {
          show("Check volume manually");
          return;
        }
        if (now - lastWrite < 350) {
          h.removeCallbacks(verify);
          h.postDelayed(verify, 360 - (now - lastWrite));
          show("Checking volume");
          return;
        }
        AudioDeviceInfo latest = Devices.output(audio);
        if (latest == null
            || latest.getId() != id
            || !key.equals(Devices.lookup(this, latest))
            || !controllable(audio)
            || audio.isStreamMute(STREAM_MUSIC)
            || audio.getStreamVolume(STREAM_MUSIC) != v) return;
        attempts++;
        lastWrite = now;
        pending = goal;
        from = v;
        audio.setStreamVolume(STREAM_MUSIC, goal, 0);
        h.removeCallbacks(verify);
        h.postDelayed(verify, 420);
        show("Checking volume");
        return;
      }
      attempts = 0;
      pending = -1;
      offerQuiet(key, id);
      if (!audio.isStreamMute(STREAM_MUSIC)) accepted = v;
      if (now >= until
          && (v != Math.round(max * p.getFloat(level, -1f)))
          && !p.getBoolean(Devices.key(key, "pin"), false)
          && !audio.isStreamMute(STREAM_MUSIC)) {
        AudioDeviceInfo latest = Devices.output(audio);
        if (latest == null
            || latest.getId() != id
            || !key.equals(Devices.lookup(this, latest))
            || !controllable(audio)
            || audio.getStreamVolume(STREAM_MUSIC) != v) return;
        p.edit().putFloat(level, (float) v / max).apply();
      }
      show("Connected");
    } catch (RuntimeException error) {
      if (!present(this) && SystemClock.elapsedRealtime() >= stopAt) {
        finishWatch();
        return;
      }
      show("Check audio access");
    }
  }
}
