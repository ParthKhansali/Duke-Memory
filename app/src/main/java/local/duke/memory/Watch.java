package local.duke.memory;

import static android.media.AudioManager.STREAM_MUSIC;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.util.List;

public class Watch extends Service {
  static Watch live;
  static Runnable observer;
  static String state = "";
  static final String CH = "duke";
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
    return Devices.lookup(c, d) != null;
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

  static Notification notice(Context c, boolean blocked) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm.getNotificationChannel(CH) == null)
      nm.createNotificationChannel(
          new NotificationChannel(CH, "Volume memory", NotificationManager.IMPORTANCE_LOW));
    return new Notification.Builder(c, CH)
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
    int saved = p.contains(key) ? Math.round(max * p.getFloat(key, .1f)) : max / 10;
    return Math.min(saved, max * p.getInt(Devices.key(id, "limit"), 100) / 100);
  }

  // One best-effort reduction during a Bluetooth connection broadcast if a
  // vendor prevents the connected-device service from starting.
  static void firstCheck(Context c) {
    try {
      AudioManager a = c.getSystemService(AudioManager.class);
      if (a.getMode() != AudioManager.MODE_NORMAL || a.isVolumeFixed()) return;
      int max = a.getStreamMaxVolume(STREAM_MUSIC);
      if (max <= 0) return;
      String id = Devices.current(c);
      if (id == null) return;
      int goal = target(prefs(c), id, max);
      List<AudioDeviceInfo> out = a.getAudioDevicesForAttributes(MEDIA);
      if (out.size() == 1
          && id.equals(Devices.lookup(c, out.get(0)))
          && a.getStreamVolume(STREAM_MUSIC) > goal) a.setStreamVolume(STREAM_MUSIC, goal, 0);
    } catch (RuntimeException ignored) {
    }
  }

  static void blocked(Context c) {
    if (enabled(c)) firstCheck(c);
    show("Open the app to resume");
    try {
      c.getSystemService(NotificationManager.class).notify(2, notice(c, true));
    } catch (RuntimeException ignored) {
    }
  }

  static void start(Context c, boolean connecting) {
    if (!enabled(c)) return;
    if (live != null && !live.stopping) {
      live.burst();
      return;
    }
    if (!connecting && !present(c)) {
      show("");
      return;
    }
    try {
      c.startForegroundService(new Intent(c, Watch.class));
    } catch (RuntimeException e) {
      blocked(c);
    }
  }

  final Handler h = new Handler(Looper.getMainLooper());
  AudioManager audio;
  SharedPreferences p;
  String profile = "";
  int route = -1;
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
    stopAt = SystemClock.elapsedRealtime() + 6000;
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
    return START_STICKY;
  }

  public void onDestroy() {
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

  void disconnected() {
    stopAt = 0;
    route = -1;
    if (!present(this)) {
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

  int pending = -1, from, attempts;
  long lastWrite = -10000;

  void check() {
    if (stopping || live != this) return;
    if (!enabled(this)) {
      finishWatch();
      return;
    }
    try {
      long now = SystemClock.elapsedRealtime();
      AudioDeviceInfo device = Devices.output(audio);
      String key = Devices.lookup(this, device);
      int id = key == null ? -1 : device.getId();
      if (id < 0) {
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
      if (audio.getMode() != AudioManager.MODE_NORMAL || audio.isVolumeFixed()) {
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
      int goal = Rule.goal(saved, v, max, now < until, cap);
      if (pending >= 0 && v <= pending) {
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
            || audio.getMode() != AudioManager.MODE_NORMAL
            || audio.getStreamVolume(STREAM_MUSIC) <= goal) return;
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
      if (now >= until
          && !audio.isStreamMute(STREAM_MUSIC)
          && (v != Math.round(max * p.getFloat(level, -1f)))) {
        p.edit().putFloat(level, (float) v / max).apply();
      }
      show("Connected");
    } catch (RuntimeException error) {
      show("Check audio access");
    }
  }
}
