package local.duke.memory;

import static android.Manifest.permission.*;
import static android.media.AudioManager.STREAM_MUSIC;
import static android.view.ViewGroup.LayoutParams.*;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Home extends Activity {
  static final int LIME = 0xffdbf1b3, SKY = 0xffcae7f3, LILAC = 0xffabaafe, BLACK = 0xff1e2024;
  int bg, surface, ink, muted, accent, fill;
  AudioManager audio;
  SharedPreferences prefs;
  TextView status, title, percent, steps, level, limit, latest, hint, control;
  Switch toggle;
  Wave wave;
  String profile = "";

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  GradientDrawable round(int color, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(radius));
    return g;
  }

  LinearLayout group(LinearLayout parent, boolean row, int space) {
    LinearLayout v = new LinearLayout(this);
    v.setOrientation(row ? 0 : 1);
    v.setGravity(Gravity.CENTER);
    if (parent != null) {
      LinearLayout.LayoutParams params = lp(MATCH_PARENT, WRAP_CONTENT);
      params.topMargin = dp(space);
      parent.addView(v, params);
    }
    return v;
  }

  TextView label(LinearLayout parent, String value, int size, int color, boolean medium) {
    TextView t = new TextView(this);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setText(value);
    t.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", 0));
    t.setIncludeFontPadding(false);
    t.setLineSpacing(dp(2), 1);
    t.setGravity(Gravity.CENTER);
    parent.addView(t, lp(WRAP_CONTENT, WRAP_CONTENT));
    return t;
  }

  void flex(View v) {
    v.setLayoutParams(new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
  }

  void click(View v, int color, int radius, View.OnClickListener l) {
    v.setBackground(
        new RippleDrawable(ColorStateList.valueOf(0x447f848a), round(color, radius), null));
    v.setOnClickListener(l);
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  TextView orb(LinearLayout row, int kind, String name, int color, Runnable action) {
    LinearLayout col = group(row, false, 0);
    flex(col);
    Glyph glyph = new Glyph(kind);
    col.addView(glyph, lp(dp(66), dp(66)));
    glyph.setBackground(round(color, 36));
    TextView text = label(col, name, 15, ink, true);
    text.setPadding(0, dp(9), 0, dp(3));
    click(col, 0, 22, v -> action.run());
    return text;
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = Watch.prefs(this);
    audio = getSystemService(AudioManager.class);
    setVolumeControlStream(STREAM_MUSIC);
    boolean dark = getResources().getConfiguration().isNightModeActive();
    bg = dark ? 0xff111010 : 0xffe5e7eb;
    surface = dark ? 0xff222121 : 0xfff5f7fa;
    ink = dark ? 0xfffafafa : 0xff111827;
    muted = dark ? 0xffc2bfc1 : 0xff555b67;
    accent = dark ? LIME : 0xff45611e;
    fill = dark ? 0xff302e30 : 0xffe6e9ef;
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(bg);
    scroll.setFillViewport(true);
    scroll.setOnApplyWindowInsetsListener(
        (v, i) -> {
          Insets x =
              i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
          int m = dp(Math.max(9, (getResources().getConfiguration().screenWidthDp - 520) / 2));
          v.setPadding(x.left + m, x.top + dp(8), x.right + m, x.bottom + dp(10));
          return i;
        });
    LinearLayout body = group(null, false, 0);
    body.setGravity(Gravity.CENTER_HORIZONTAL);
    body.setBackground(round(surface, 32));
    pad(body, 16, 14);
    scroll.addView(body);
    LinearLayout top = group(body, true, 0);
    Glyph refresh = new Glyph(3);
    refresh.setContentDescription("Refresh media volume");
    top.addView(refresh, lp(dp(48), dp(48)));
    click(
        refresh,
        0,
        24,
        v -> {
          render();
          Toast.makeText(this, "Media level refreshed", Toast.LENGTH_SHORT).show();
        });
    TextView logo = label(top, "duke memory", 22, accent, true);
    logo.setLetterSpacing(-.035f);
    flex(logo);
    Glyph help = new Glyph(4);
    help.setContentDescription("How it works");
    top.addView(help, lp(dp(48), dp(48)));
    click(help, 0, 24, v -> about());
    LinearLayout hero = group(body, false, 18);
    hero.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1));
    title = label(hero, "", 17, ink, true);
    title.setMaxLines(2);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    status = label(hero, "", 14, muted, false);
    pad(status, 0, 6);
    percent = label(hero, "", 74, ink, false);
    percent.setLetterSpacing(-.04f);
    percent.setTypeface(Typeface.create("sans-serif-light", 0));
    percent.setMaxLines(1);
    steps = label(hero, "", 15, muted, false);
    wave = new Wave();
    hero.addView(wave, lp(MATCH_PARENT, dp(92)));
    level = label(hero, "", 15, ink, true);
    level.setBackground(round(fill, 22));
    pad(level, 16, 10);
    LinearLayout row = group(body, true, 26);
    orb(row, 0, "Devices", SKY, this::devices);
    limit = orb(row, 1, "Limit", LIME, this::limits);
    orb(row, 2, "Activity", LILAC, this::activity);
    View spacer = new View(this);
    body.addView(spacer, new LinearLayout.LayoutParams(MATCH_PARENT, dp(22), .23f));
    LinearLayout panel = group(body, false, 0);
    panel.setBackground(round(fill, 25));
    pad(panel, 17, 10);
    LinearLayout line = group(panel, true, 0);
    control = label(line, "Volume memory", 18, ink, true);
    control.setGravity(Gravity.START);
    flex(control);
    toggle = new Switch(this);
    toggle.setContentDescription("Volume memory");
    toggle.setMinHeight(dp(48));
    toggle.setThumbTintList(
        new ColorStateList(
            new int[][] {{android.R.attr.state_checked}, {}}, new int[] {accent, muted}));
    toggle.setTrackTintList(
        new ColorStateList(
            new int[][] {{android.R.attr.state_checked}, {}}, new int[] {0x997d9c59, 0x6689928e}));
    line.addView(toggle, lp(WRAP_CONTENT, WRAP_CONTENT));
    toggle.setOnClickListener(v -> change(toggle.isChecked()));
    click(line, 0, 14, v -> toggle.performClick());
    hint = label(panel, "", 14, muted, false);
    hint.setLayoutParams(lp(MATCH_PARENT, WRAP_CONTENT));
    hint.setGravity(Gravity.START);
    hint.setPadding(0, 0, 0, dp(7));
    latest = label(body, "", 13, muted, false);
    latest.setPadding(0, dp(15), 0, dp(4));
    setContentView(scroll);
    render();
  }

  final Handler ui = new Handler(Looper.getMainLooper());
  final Runnable draw = this::render;

  void refresh() {
    ui.removeCallbacks(draw);
    ui.post(draw);
  }

  final android.database.ContentObserver settings =
      new android.database.ContentObserver(ui) {
        public void onChange(boolean self) {
          refresh();
        }

        public void onChange(boolean self, android.net.Uri uri) {
          if (Watch.related(uri)) refresh();
        }
      };
  final AudioDeviceCallback changes =
      new AudioDeviceCallback() {
        public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
          if (Watch.enabled(Home.this) && Watch.live == null) Watch.start(Home.this, false);
          refresh();
        }

        public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) {
          refresh();
        }
      };
  final BroadcastReceiver volume =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          refresh();
        }
      };

  public void onResume() {
    super.onResume();
    Watch.observer = this::refresh;
    audio.registerAudioDeviceCallback(changes, ui);
    registerReceiver(volume, new IntentFilter(Watch.VOLUME), RECEIVER_NOT_EXPORTED);
    getContentResolver()
        .registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, settings);
    render();
  }

  public void onPause() {
    Watch.observer = null;
    audio.unregisterAudioDeviceCallback(changes);
    unregisterReceiver(volume);
    getContentResolver().unregisterContentObserver(settings);
    ui.removeCallbacks(draw);
    super.onPause();
  }

  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus && audio != null) refresh();
  }

  String key(String field) {
    return profile.isEmpty() ? "none." + field : Devices.key(profile, field);
  }

  String name() {
    return profile.isEmpty() ? "No device selected" : Devices.label(prefs, profile);
  }

  String when() {
    long time = prefs.getLong(key("time"), 0);
    return time == 0
        ? ""
        : android.text.format.DateUtils.formatDateTime(
            this,
            time,
            android.text.format.DateUtils.FORMAT_SHOW_TIME
                | android.text.format.DateUtils.FORMAT_SHOW_DATE);
  }

  void render() {
    boolean enabled = Watch.enabled(this);
    String id = Devices.current(this);
    profile = id == null ? Devices.focus(prefs) : id;
    boolean known = !profile.isEmpty() && prefs.contains(key("level"));
    toggle.setChecked(enabled);
    int max = audio.getStreamMaxVolume(STREAM_MUSIC), v = audio.getStreamVolume(STREAM_MUSIC);
    int saved = Watch.target(prefs, profile, max);
    title.setText(id == null ? "Media volume" : name());
    status.setText(id == null ? "Current Android output" : "Bluetooth media · current");
    if (profile.isEmpty()) status.setText("Current media volume");
    percent.setText(max > 0 ? Math.round(100f * v / max) + "%" : "?");
    steps.setText(
        (audio.isStreamMute(STREAM_MUSIC) ? "Muted · " : "") + v + " of " + max + " Android steps");
    wave.display(v, max);
    level.setText(
        profile.isEmpty()
            ? "Add headphones in Devices"
            : (id == null ? name() + "  ·  " : "")
                + (known
                    ? "Saved  "
                        + saved
                        + " / "
                        + max
                        + "   ·   "
                        + Math.round(100f * saved / Math.max(1, max))
                        + "%"
                    : "First connection  ·  " + saved + " / " + max));
    int cap = prefs.getInt(key("limit"), 100);
    limit.setText(cap == 100 ? "Limit" : "Limit " + cap + "%");
    boolean denied = prefs.getBoolean("enabled", false) && !enabled;
    hint.setText(
        denied
            ? "Allow Nearby devices to resume."
            : !enabled
                ? "Turn on to remember gradual changes and undo sudden increases."
                : id == null
                    ? "Waiting for a saved device. No background volume checks while disconnected."
                    : Watch.live == null
                        ? "Waiting for Android. Reopen if monitoring stays paused."
                        : "Connected".equals(Watch.state)
                            ? "Listening for changes. Adjust one step at a time."
                            : Watch.state);
    latest.setText(
        !enabled
            ? "Monitoring off"
            : !getSystemService(NotificationManager.class).areNotificationsEnabled()
                ? "Notifications off · open the app after reconnecting"
                : id == null
                    ? "Saved levels stay on this phone"
                    : prefs.contains(key("last"))
                        ? "Last correction   " + prefs.getString(key("last"), "")
                        : "No corrections yet");
  }

  void message(String title, String text) {
    new AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(text)
        .setPositiveButton("Done", null)
        .show();
  }

  void devices() {
    ArrayList<String> ids = new ArrayList<>(Devices.list(prefs));
    List<String> labels = new ArrayList<>();
    labels.add("Add current Bluetooth output");
    for (String id : ids)
      labels.add(
          Devices.label(prefs, id) + (id.equals(Devices.current(this)) ? "  ·  Active" : ""));
    new AlertDialog.Builder(this)
        .setTitle("Remembered devices")
        .setItems(
            labels.toArray(new String[0]),
            (d, i) -> {
              if (i == 0) {
                enroll();
                return;
              }
              String id = ids.get(i - 1);
              new AlertDialog.Builder(this)
                  .setTitle(Devices.label(prefs, id))
                  .setMessage(
                      "Each device has its own saved level and optional limit. The active media"
                          + " output takes priority.")
                  .setPositiveButton(
                      "Select",
                      (x, w) -> {
                        prefs.edit().putString("selected", id).apply();
                        render();
                      })
                  .setNeutralButton(
                      "Forget",
                      (x, w) -> {
                        Devices.forget(prefs, id);
                        resync();
                      })
                  .setNegativeButton("Cancel", null)
                  .show();
            })
        .setNegativeButton("Close", null)
        .show();
  }

  void resync() {
    if (!Watch.enabled(this)) {
      Watch.cancel(this);
      stopService(new Intent(this, Watch.class));
      Watch.show("");
    } else Watch.start(this, false);
    render();
  }

  void enroll() {
    if (checkSelfPermission(BLUETOOTH_CONNECT) != 0) {
      requestPermissions(new String[] {BLUETOOTH_CONNECT}, 7);
      return;
    }
    AudioDeviceInfo output = Devices.output(audio);
    if (output == null || output.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) {
      message(
          "Choose Bluetooth media",
          "Connect your headphones, choose them in Android's media output menu, then try again."
              + " Duke supports one active Bluetooth Classic stereo output.");
      return;
    }
    int deviceId = output.getId();
    new AlertDialog.Builder(this)
        .setTitle("Remember " + output.getProductName() + "?")
        .setMessage(
            "Pause playback and take off your headphones first. A new device starts at 10% or"
                + " lower. Adjust gradually after two seconds. A brief burst can still get"
                + " through.")
        .setPositiveButton(
            "Remember",
            (x, w) -> {
              AudioDeviceInfo current = Devices.output(audio);
              if (current == null
                  || current.getId() != deviceId
                  || Devices.add(prefs, current) == null) {
                message(
                    "Can't identify device",
                    "Check the active output. Android must expose a stable Bluetooth identity for"
                        + " this device.");
                return;
              }
              if (!Watch.enabled(this)) allow();
              else resync();
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  void limits() {
    if (profile.isEmpty()) {
      devices();
      return;
    }
    String id = profile;
    String[] items = {"Off", "20%", "30%", "40%", "50%", "60%", "70%", "80%", "90%"};
    int value = prefs.getInt(key("limit"), 100);
    new AlertDialog.Builder(this)
        .setTitle("Maximum · " + name())
        .setSingleChoiceItems(
            items,
            value == 100 ? 0 : value / 10 - 1,
            (d, i) -> {
              prefs.edit().putInt(Devices.key(id, "limit"), i == 0 ? 100 : (i + 1) * 10).apply();
              d.dismiss();
              resync();
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  void activity() {
    message(
        "Activity · " + name(),
        (profile.isEmpty()
                ? "No device selected"
                : prefs.getString(key("last"), "No jumps corrected yet"))
            + "\n"
            + when()
            + "\n\n"
            + (Watch.live == null ? "Monitor idle" : Watch.state)
            + "\n\n"
            + "The large number is Android's current media level. The saved level belongs to the"
            + " headphones. Samsung may display finer steps. Tap refresh to read the level again.");
  }

  void change(boolean on) {
    if (!on) {
      prefs.edit().putBoolean("enabled", false).apply();
      resync();
      return;
    }
    render();
    if (profile.isEmpty()) enroll();
    else allow();
  }

  void allow() {
    if (checkSelfPermission(BLUETOOTH_CONNECT) != 0
        || (!prefs.getBoolean("intro", false) && checkSelfPermission(POST_NOTIFICATIONS) != 0)) {
      requestPermissions(new String[] {BLUETOOTH_CONNECT, POST_NOTIFICATIONS}, 5);
    } else begin();
  }

  public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(code, permissions, results);
    if (checkSelfPermission(BLUETOOTH_CONNECT) == 0) {
      if (code == 7) enroll();
      else begin();
    } else
      new AlertDialog.Builder(this)
          .setTitle("Nearby devices required")
          .setMessage("Allow Nearby devices so Duke can identify your headphones.")
          .setPositiveButton(
              "App settings",
              (d, w) ->
                  startActivity(
                      new Intent(
                          android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          android.net.Uri.parse("package:" + getPackageName()))))
          .setNegativeButton("Cancel", null)
          .show();
  }

  void begin() {
    prefs.edit().putBoolean("enabled", true).putBoolean("intro", true).apply();
    resync();
  }

  void about() {
    new AlertDialog.Builder(this)
        .setTitle("Duke Memory")
        .setMessage(
            "Add the active Bluetooth output under Devices. Duke remembers gradual changes and"
                + " lowers sudden increases. After connecting, wait two seconds before"
                + " adjusting.\n\n"
                + "Limit is optional. It rounds down to an Android step and works only with memory"
                + " on. Duke never intentionally turns volume up. Corrections follow a spike, so"
                + " brief bursts remain possible.\n\n"
                + "If Android blocks a restart, reopen Duke. Nearby devices identifies your"
                + " headphones. No internet, microphone or location access.\n\n"
                + "Version 3.0")
        .setPositiveButton("Done", null)
        .setNeutralButton(
            "Notifications",
            (d, w) ->
                startActivity(
                    new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName())))
        .show();
  }

  class Wave extends View {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    int value, max;

    Wave() {
      super(Home.this);
    }

    void display(int v, int m) {
      if (value != v || max != m) {
        value = v;
        max = m;
        invalidate();
      }
    }

    protected void onDraw(Canvas c) {
      int bars = 49;
      float dx = getWidth() / (bars + 3f), cy = getHeight() * .5f;
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setStrokeWidth(dx * .52f);
      for (int i = 0; i < bars; i++) {
        float x = (i + 2) * dx;
        double t = (i - 24) / 24.;
        float height =
            dp(2)
                + (float)
                    (dp(30)
                        * Math.pow(1 - t * t, 2)
                        * (.28 + .72 * Math.abs(Math.sin(i * .42) * Math.cos(i * .77))));
        p.setColor(
            i < Math.round(bars * value / (float) Math.max(1, max))
                ? accent
                : (ink == 0xfffafafa ? 0xff585458 : 0xffbec5d0));
        c.drawLine(x, cy - height, x, cy + height, p);
      }
    }
  }

  class Glyph extends View {
    int kind;
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Glyph(int n) {
      super(Home.this);
      kind = n;
    }

    protected void onDraw(Canvas c) {
      c.translate(getWidth() / 2f, getHeight() / 2f);
      float scale = dp(kind < 3 ? 30 : 23) / 24f;
      c.scale(scale, scale);
      p.setStyle(Paint.Style.STROKE);
      p.setColor(kind < 3 ? BLACK : ink);
      p.setStrokeWidth(1.8f);
      p.setStrokeCap(Paint.Cap.ROUND);
      if (kind == 0) {
        c.drawArc(-9, -9, 9, 9, 180, 180, false, p);
        c.drawRoundRect(-9, -1, -4, 8, 2, 2, p);
        c.drawRoundRect(4, -1, 9, 8, 2, 2, p);
      }
      if (kind == 1) {
        c.drawLine(-9, -8, 9, -8, p);
        for (int a = -1; a <= 1; a++) {
          c.drawLine(6 * a, 8, 6 * a, a == 0 ? -3 : 1, p);
        }
      }
      if (kind == 2) {
        c.drawArc(-8, -8, 8, 8, -157, 302, false, p);
        c.drawLine(-9, -7, -9, -2, p);
        c.drawLine(-9, -2, -4, -2, p);
        c.drawLine(0, -4, 0, 0, p);
        c.drawLine(0, 0, 3, 2, p);
      }
      if (kind == 3) {
        c.drawArc(-8, -8, 8, 8, 3, 308, false, p);
        c.drawLine(7, -10, 7, -5, p);
        c.drawLine(7, -5, 2, -5, p);
      }
      if (kind == 4) {
        c.drawCircle(0, 0, 9, p);
        c.drawLine(0, 4, 0, 0, p);
        p.setStrokeWidth(2.6f);
        c.drawPoint(0, -4, p);
      }
    }
  }
}
