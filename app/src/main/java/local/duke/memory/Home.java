package local.duke.memory;

import static android.Manifest.permission.*;
import static android.media.AudioManager.STREAM_MUSIC;
import static android.view.ViewGroup.LayoutParams.*;
import static local.duke.memory.Glyph.Type.*;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

public class Home extends Activity {
  static final int INK = RecordArt.INK,
      LIME = 0xffdbf3a0,
      SKY = 0xffb6defc,
      LILAC = 0xffcbbaff,
      PEACH = 0xffffb697;
  static final int[] THEMES = {LILAC, PEACH, LIME, SKY};
  static final int[] MATCH = {LIME, 0xffffde88, SKY, PEACH};
  static final String[] COLORS = {"Lilac", "Peach", "Lime", "Sky"};
  int bg, card, ink, muted, sub, accent, tint, contrast;
  boolean dark, visible, reduced;
  AudioManager audio;
  SharedPreferences prefs;
  boolean firstPermission;
  String profile = "", active;
  TextView percent, step, device, subDevice, status, cta, details, capLabel;
  LinearLayout mainAction, modeRow, capRow, header, hero;
  Switch toggle;
  Glyph actionIcon;
  RecordArt record;
  MediaSlider slider;
  TextView tag;
  Panels panels;
  Stage stage;
  ImageView badge;
  Glyph routeIcon;
  LinearLayout foot;
  GradientDrawable sleeve, actionSurface;

  final Handler ui = new Handler(Looper.getMainLooper());
  final Runnable draw = this::render;
  final PathInterpolator ease = new PathInterpolator(.2f, 0, .18f, 1);

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  boolean motion() {
    return visible && !reduced && ValueAnimator.areAnimatorsEnabled();
  }

  LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  GradientDrawable round(int color, int r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(r));
    return g;
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  void gap(LinearLayout p, int size) {
    p.addView(new Space(this), lp(dp(size), dp(size)));
  }

  LinearLayout group(LinearLayout parent, boolean row, int top) {
    LinearLayout v = new LinearLayout(this);
    v.setOrientation(row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    v.setGravity(row ? Gravity.CENTER_VERTICAL : Gravity.START);
    if (parent != null) {
      LinearLayout.LayoutParams params = lp(MATCH_PARENT, WRAP_CONTENT);
      params.topMargin = dp(top);
      parent.addView(v, params);
    }
    return v;
  }

  void flex(View v) {
    v.setLayoutParams(new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
  }

  TextView text(LinearLayout parent, String s, int size, int color, int weight) {
    TextView t = new TextView(this);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setText(s);
    t.setTypeface(Typeface.create(Typeface.DEFAULT, weight, false));
    t.setIncludeFontPadding(false);
    if (size >= 18) t.setLetterSpacing(-.025f);
    t.setLineSpacing(dp(2), 1);
    parent.addView(t, lp(WRAP_CONTENT, WRAP_CONTENT));
    return t;
  }

  void set(TextView t, String value) {
    if (!TextUtils.equals(t.getText(), value)) t.setText(value);
  }

  Glyph icon(LinearLayout parent, Glyph.Type type, int size, int color) {
    Glyph g = new Glyph(this, type, color);
    parent.addView(g, lp(dp(size), dp(size)));
    return g;
  }

  void click(View v, int color, int radius, Runnable r) {
    v.setBackground(
        new RippleDrawable(ColorStateList.valueOf(0x22656075), round(color, radius), null));
    v.setFocusable(true);
    v.setOnClickListener(view -> r.run());
    v.setOnTouchListener(
        (view, event) -> {
          if (!motion()) return false;
          int action = event.getActionMasked();
          if (action == MotionEvent.ACTION_DOWN
              || action == MotionEvent.ACTION_UP
              || action == MotionEvent.ACTION_CANCEL) {
            boolean down = action == MotionEvent.ACTION_DOWN;
            float s = down ? .965f : 1f;
            float tilt =
                down && view.getWidth() > 0 ? (event.getX() / view.getWidth() - .5f) * 6 : 0;
            view.setCameraDistance(dp(1700));
            view.animate()
                .scaleX(s)
                .scaleY(s)
                .rotationY(tilt)
                .setStartDelay(0)
                .setDuration(down ? 80 : 155)
                .setInterpolator(ease)
                .start();
          }
          return false;
        });
  }

  LinearLayout circle(LinearLayout parent, Glyph.Type type, int shade, String label, Runnable r) {
    LinearLayout shell = group(null, true, 0);
    parent.addView(shell, lp(dp(50), dp(50)));
    shell.setGravity(Gravity.CENTER);
    icon(shell, type, 23, ink);
    shell.setContentDescription(label);
    click(shell, shade, 26, r);
    return shell;
  }

  Switch switchView(LinearLayout parent, String label) {
    Switch sw = new MemorySwitch(this, label);
    parent.addView(sw, lp(dp(54), dp(50)));
    return sw;
  }

  void applyColor(int a, int b) {
    sleeve.setColor(a);
    actionSurface.setColor(b);
    record.colors(b);
    toggle.invalidate();
    if (panels.motionSwitch != null) panels.motionSwitch.invalidate();
  }

  void settleMotion() {
    record.stop();
    stage.finishMotion();
    panels.finishMotion();
  }

  void colors() {
    dark = getResources().getConfiguration().isNightModeActive();
    bg = dark ? 0xff161519 : 0xfff6f5f1;
    card = dark ? 0xff232227 : 0xffffffff;
    sub = dark ? 0xff302f36 : 0xffeae8e5;
    ink = dark ? 0xfffaf9fb : INK;
    muted = dark ? 0xffc2bdc9 : 0xff605c66;
    int i = Math.max(0, Math.min(THEMES.length - 1, prefs.getInt("style", 0)));
    tint = THEMES[i];
    contrast = MATCH[i];
    accent = dark ? tint : new int[] {0xff584291, 0xff8c431c, 0xff3e6518, 0xff205781}[i];
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = Watch.prefs(this);
    audio = getSystemService(AudioManager.class);
    setVolumeControlStream(STREAM_MUSIC);
    panels = new Panels(this);
    colors();
    stage = new Stage(this);
    ScrollView sc = stage.screen();
    stage.addView(sc);
    LinearLayout page = group(null, false, 0);
    sc.addView(page);
    header = group(page, true, 0);
    badge = new ImageView(this);
    badge.setImageResource(R.mipmap.duke);
    header.addView(badge, lp(dp(43), dp(43)));
    gap(header, 9);
    TextView logo = text(header, "Duke Memory", 24, ink, 780);
    flex(logo);
    LinearLayout settingsButton = circle(header, GEAR, card, "Settings", panels::settings);
    final View cog = settingsButton.getChildAt(0);
    settingsButton.setOnClickListener(
        v -> {
          if (motion()) cog.animate().rotationBy(75).setDuration(330).setInterpolator(ease).start();
          panels.settings();
        });
    hero = group(page, false, 16);
    sleeve = round(tint, 32);
    hero.setBackground(sleeve);

    hero.setClipToOutline(true);
    record = new RecordArt(this);
    record.colors(contrast);
    int ht =
        Math.max(232, Math.min(290, getResources().getConfiguration().screenWidthDp * 63 / 100));
    record.setMinimumHeight(dp(ht));
    hero.addView(record, lp(MATCH_PARENT, WRAP_CONTENT));
    LinearLayout copy = group(null, false, 0);
    copy.setPadding(dp(22), dp(22), dp(3), dp(67));
    FrameLayout.LayoutParams box =
        new FrameLayout.LayoutParams(
            WRAP_CONTENT, WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL);
    record.addView(copy, box);
    copy.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    tag = text(copy, "ANDROID MEDIA", 12, INK, 740);
    tag.setLetterSpacing(.08f);
    percent = text(copy, "0%", 60, INK, 760);
    percent.setLetterSpacing(-.05f);
    int copyW = dp(Math.min(490, getResources().getConfiguration().screenWidthDp - 36) * 45 / 100);
    tag.setMaxWidth(copyW);
    percent.setSingleLine(true);
    percent.setAutoSizeTextTypeUniformWithConfiguration(
        20, 74, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    percent.setLayoutParams(lp(copyW, dp(86)));
    step = text(copy, "", 14, INK, 520);
    step.setMaxWidth(copyW);
    slider = new MediaSlider(this);
    FrameLayout.LayoutParams touch =
        new FrameLayout.LayoutParams(MATCH_PARENT, dp(56), Gravity.BOTTOM);
    touch.bottomMargin = dp(8);
    record.addView(slider, touch);
    LinearLayout output = group(page, true, 22);
    output.setMinimumHeight(dp(59));
    LinearLayout med = group(null, true, 0);
    med.setGravity(Gravity.CENTER);
    med.setBackground(round(card, 26));
    output.addView(med, lp(dp(50), dp(50)));
    routeIcon = icon(med, HEAD, 26, ink);
    gap(output, 13);
    LinearLayout names = group(output, false, 0);
    flex(names);
    device = text(names, "", 19, ink, 680);
    device.setMaxLines(2);
    device.setEllipsize(TextUtils.TruncateAt.END);
    subDevice = text(names, "", 14, muted, 430);
    subDevice.setPadding(0, dp(4), 0, 0);
    icon(output, CHEVRON, 21, muted);
    click(output, 0, 16, panels::devices);
    LinearLayout actions = group(page, true, 17);
    mainAction = group(null, true, 0);
    actions.addView(mainAction, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
    mainAction.setGravity(Gravity.CENTER);
    mainAction.setMinimumHeight(dp(56));
    pad(mainAction, 10, 9);
    actionIcon = icon(mainAction, QUIET, 23, INK);
    actionIcon.setPadding(0, 0, dp(7), 0);
    actionIcon.setLayoutParams(lp(dp(31), dp(24)));
    cta = text(mainAction, "Quiet now", 16, INK, 675);
    cta.setGravity(Gravity.CENTER);
    click(mainAction, contrast, 30, this::primary);
    actionSurface = (GradientDrawable) ((RippleDrawable) mainAction.getBackground()).getDrawable(0);
    gap(actions, 9);
    circle(actions, BT, card, "Bluetooth settings", this::bluetooth);
    gap(actions, 9);
    circle(actions, CLOCK, card, "Recent activity", panels::activity);
    LinearLayout panel = group(page, false, 20);
    panel.setBackground(round(card, 27));
    pad(panel, 16, 9);
    modeRow = group(panel, true, 0);
    modeRow.setMinimumHeight(dp(72));
    LinearLayout labels = group(modeRow, false, 0);
    flex(labels);
    labels.setPadding(0, dp(6), dp(10), dp(6));
    text(labels, "Volume memory", 18, ink, 670);
    details = text(labels, "", 14, muted, 430);
    details.setPadding(0, dp(4), 0, 0);
    toggle = switchView(modeRow, "Volume memory");
    toggle.setOnCheckedChangeListener(
        (sw, checked) -> {
          if (checked != Watch.enabled(this)) change(checked);
        });
    click(modeRow, 0, 12, () -> toggle.performClick());
    View divider = new View(this);
    divider.setBackgroundColor(sub);
    panel.addView(divider, lp(MATCH_PARENT, dp(1)));
    capRow = group(panel, true, 0);
    capRow.setMinimumHeight(dp(62));
    icon(capRow, TUNE, 22, ink);
    gap(capRow, 11);
    TextView rules = text(capRow, "Device controls", 16, ink, 570);
    flex(rules);
    capLabel = text(capRow, "", 13, muted, 520);
    capLabel.setMaxWidth(dp(96));
    gap(capRow, 4);
    icon(capRow, CHEVRON, 18, muted);
    click(
        capRow,
        0,
        14,
        () -> {
          if (profile.isEmpty()) panels.devices();
          else panels.controls(profile);
        });
    foot = group(page, true, 13);
    foot.setMinimumHeight(dp(50));
    foot.setGravity(Gravity.CENTER);
    icon(foot, CLOCK, 17, muted);
    status = text(foot, "", 13, muted, 530);
    status.setGravity(Gravity.CENTER);
    pad(status, 6, 7);
    click(
        foot,
        0,
        20,
        () -> {
          if (noticesMissing()) notices();
          else panels.activity();
        });
    boolean fresh =
        !prefs.contains("enabled")
            && !prefs.contains("level")
            && !prefs.contains("asked")
            && b == null;
    if (b == null && !fresh)
      getSplashScreen().setOnExitAnimationListener(v -> stage.launch(v, badge));
    setContentView(stage);
    if (b == null && !fresh)
      page.post(
          () -> {
            if (visible && stage.isHome()) stage.rise(page, true);
          });
    render();
    if (b != null) panels.restore(b);
    if (fresh) {
      firstPermission = true;
      prefs.edit().putBoolean("asked", true).apply();
      sc.post(
          () -> {
            if (!isFinishing() && !isDestroyed()) requestFirst();
          });
    }
  }

  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    panels.save(out);
  }

  boolean noticesMissing() {
    return Watch.enabled(this)
        && !getSystemService(NotificationManager.class).areNotificationsEnabled();
  }

  void refresh() {
    if (visible && !ui.hasCallbacks(draw)) ui.post(draw);
  }

  final android.database.ContentObserver settings =
      new android.database.ContentObserver(ui) {
        public void onChange(boolean self) {
          refresh();
        }

        public void onChange(boolean self, Uri uri) {
          if (Watch.related(uri)) refresh();
        }
      };
  final AudioDeviceCallback changes =
      new AudioDeviceCallback() {
        public void onAudioDevicesAdded(AudioDeviceInfo[] devices) {
          if (Watch.enabled(Home.this) && Watch.live == null) Watch.start(Home.this, false);
          refresh();
        }

        public void onAudioDevicesRemoved(AudioDeviceInfo[] devices) {
          refresh();
        }
      };
  final BroadcastReceiver volume =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(i.getAction())) budget();
          refresh();
        }
      };

  void budget() {
    reduced =
        prefs.getBoolean("still", false) || getSystemService(PowerManager.class).isPowerSaveMode();
    if (reduced) settleMotion();
    refresh();
  }

  public void onResume() {
    super.onResume();
    visible = true;
    budget();
    Watch.observer = this::refresh;
    audio.registerAudioDeviceCallback(changes, ui);
    IntentFilter f = new IntentFilter(Watch.VOLUME);
    f.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
    registerReceiver(volume, f, RECEIVER_NOT_EXPORTED);
    getContentResolver().registerContentObserver(Settings.System.CONTENT_URI, true, settings);
    // registerAudioDeviceCallback delivers the initial devices on resume.
    render();
  }

  public void onPause() {
    visible = false;
    slider.cancel();
    settleMotion();
    Watch.observer = null;
    audio.unregisterAudioDeviceCallback(changes);
    unregisterReceiver(volume);
    getContentResolver().unregisterContentObserver(settings);
    ui.removeCallbacks(draw);
    super.onPause();
  }

  public void onDestroy() {
    stage.destroy();
    super.onDestroy();
  }

  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus) refresh();
    else if (record != null) {
      slider.cancel();
      record.stop();
    }
  }

  String name(String id) {
    return Devices.label(prefs, id);
  }

  String key(String field) {
    return profile.isEmpty() ? "none." + field : Devices.key(profile, field);
  }

  boolean nearby() {
    return checkSelfPermission(BLUETOOTH_CONNECT) == 0;
  }

  AudioDeviceInfo output() {
    try {
      return Devices.output(audio);
    } catch (RuntimeException unavailable) {
      return null;
    }
  }

  boolean bluetoothOutput() {
    AudioDeviceInfo a = output();
    return a != null && a.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP;
  }

  void reading(int v, int max, boolean preview) {
    String reading = max > 0 ? Math.round(v * 100f / max) + "%" : "?";
    if (!TextUtils.equals(percent.getText(), reading)) {
      android.text.SpannableString display = new android.text.SpannableString(reading);
      if (max > 0)
        display.setSpan(
            new android.text.style.RelativeSizeSpan(.64f),
            reading.length() - 1,
            reading.length(),
            0);
      percent.setText(display);
    }
    set(tag, preview ? "RELEASE TO SET" : "ANDROID MEDIA");
    set(
        step,
        (!preview && audio.isStreamMute(STREAM_MUSIC) ? "Muted · " : "")
            + v
            + " of "
            + max
            + " steps");
  }

  void render() {
    boolean on = Watch.enabled(this), armed = on && prefs.getBoolean("armed", false);
    active = Devices.current(this);
    profile = active == null ? Devices.focus(prefs) : active;
    AudioDeviceInfo displayedOutput = output();
    boolean known = !profile.isEmpty(),
        paused = Devices.paused(prefs, active),
        bt =
            displayedOutput != null
                && displayedOutput.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP;
    boolean pin = prefs.getBoolean(key("pin"), false);
    int max = audio.getStreamMaxVolume(STREAM_MUSIC), v = audio.getStreamVolume(STREAM_MUSIC);
    int saved = Watch.target(prefs, profile, max), cap = prefs.getInt(key("limit"), 100);
    routeIcon.type(active != null ? HEAD : bt || !known ? BT : SPEAKER);
    slider.sync(v, max, displayedOutput);
    if (!slider.previewing()) reading(v, max, false);
    record.display(v, max);
    panels.refreshTarget(max);
    set(
        device,
        active != null
            ? name(active)
            : bt
                ? "Bluetooth audio"
                : known ? "Phone media" : armed ? "Ready to connect" : "Remember my volume");
    String memory =
        (pin ? "Pinned" : prefs.contains(key("level")) ? "Saved" : "First level")
            + "  "
            + saved
            + " / "
            + max;
    set(
        subDevice,
        active != null
            ? memory + (paused ? "  ·  Paused" : "")
            : bt
                ? "Add this output to remember it"
                : known
                    ? name(profile) + "  ·  " + memory
                    : armed
                        ? "Waiting for your first Bluetooth output"
                        : "Allow Nearby devices to get started");
    String button =
        paused
            ? "Resume device"
            : !on
                ? "Turn on memory"
                : active != null
                    ? Watch.live == null ? "Retry monitor" : "Quiet now"
                    : bt ? "Add device" : armed ? "Connect audio" : "My devices";
    if (!TextUtils.equals(cta.getText(), button) && motion() && stage.isHome()) {
      cta.setAlpha(.35f);
      cta.setTranslationY(dp(4));
      cta.animate().alpha(1).translationY(0).setDuration(180).start();
    }
    set(cta, button);
    record.setClickable(motion());
    record.setContentDescription(
        "Media level "
            + percent.getText()
            + ", "
            + step.getText()
            + (motion() ? ". Tap to spin the record." : ""));
    actionIcon.setVisibility(button.equals("Quiet now") ? View.VISIBLE : View.GONE);
    toggle.setChecked(on);
    String state = Watch.state;
    String summary =
        !on
            ? "Remembers gradual changes and turns down sudden jumps."
            : armed
                ? "The next Bluetooth stereo output starts low, near 10%."
                : paused
                    ? "Paused for this device. Other profiles stay on."
                    : active == null
                        ? "Waiting for a saved device."
                        : Watch.live == null
                            ? "Monitoring paused. Tap Retry monitor."
                            : !"Connected".equals(state) && !state.isEmpty()
                                ? state
                                : pin
                                    ? "Pinned for reconnects. Quieter levels stay quiet."
                                    : "Drag the waveform to set your level.";
    set(details, summary);
    set(capLabel, known ? cap < 100 ? "Max " + cap + "%" : pin ? "Pinned" : "No limit" : "Set up");
    set(
        status,
        !on
            ? "Memory off  ·  View activity"
            : noticesMissing()
                ? "Enable alerts for blocked restarts  ↗"
                : prefs.contains(key("last"))
                    ? "Last correction   " + prefs.getString(key("last"), "")
                    : active == null
                        ? "No background checks while disconnected"
                        : "Activity  ·  No corrections yet");
  }

  void primary() {
    render();
    if (Devices.paused(prefs, active)) {
      prefs.edit().putBoolean(key("paused"), false).apply();
      if (!Watch.enabled(this)) change(true);
      else resync();
      return;
    }
    if (!Watch.enabled(this)) {
      change(true);
      return;
    }
    if (active != null) {
      if (Watch.live == null) {
        resync();
        return;
      }
      String id = active;
      if (Watch.quiet(this, id)) {
        render();
        record.nod(false);
      } else
        panels.info(
            "Volume unchanged",
            "Check that this output is still active and no call is in progress.");
      return;
    }
    if (bluetoothOutput()) {
      enroll();
      return;
    }
    if (prefs.getBoolean("armed", false)) bluetooth();
    else panels.devices();
  }

  void resync() {
    if (!Watch.enabled(this)) {
      Watch.cancel(this);
      QuietTile.refresh(this);
      stopService(new Intent(this, Watch.class));
      Watch.show("");
    } else Watch.start(this, false);
    render();
  }

  void requestFirst() {
    if (!nearby()) {
      requestPermissions(new String[] {BLUETOOTH_CONNECT}, 1);
      return;
    }
    Devices.arm(this);
    render();
  }

  void change(boolean on) {
    if (!on) {
      prefs.edit().putBoolean("enabled", false).putBoolean("armed", false).apply();
      resync();
    } else {
      render();
      requestFirst();
    }
  }

  void enroll() {
    if (!nearby()) {
      requestPermissions(new String[] {BLUETOOTH_CONNECT}, 2);
      return;
    }
    AudioDeviceInfo d = output();
    if (d == null || d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) {
      bluetooth();
      return;
    }
    String id = Devices.current(this);
    if (id != null) {
      panels.controls(id);
      return;
    }
    int expected = d.getId();
    panels.confirm(
        "Remember " + d.getProductName() + "?",
        "The first connection starts near 10% or one step. Pause playback and take off your"
            + " headphones for setup.",
        "Remember",
        () -> {
          AudioDeviceInfo current = output();
          if (current == null
              || current.getId() != expected
              || !java.util.Objects.equals(current.getAddress(), d.getAddress())
              || Devices.add(prefs, current) == null) {
            panels.info(
                "Can't identify this output",
                "Choose one Bluetooth Classic stereo output with an available device address.");
            return;
          }
          prefs.edit().putBoolean("enabled", true).apply();
          resync();
        });
  }

  void notices() {
    if (checkSelfPermission(POST_NOTIFICATIONS) != 0 && !prefs.getBoolean("notifyAsked", false)) {
      prefs.edit().putBoolean("notifyAsked", true).apply();
      requestPermissions(new String[] {POST_NOTIFICATIONS}, 3);
    } else
      open(
          new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
              .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
  }

  void open(Intent i) {
    try {
      startActivity(i);
    } catch (ActivityNotFoundException unavailable) {
      panels.info("Unavailable", "Open your phone's Settings to change this option.");
    }
  }

  void bluetooth() {
    open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
  }

  public void onRequestPermissionsResult(int code, String[] p, int[] results) {
    super.onRequestPermissionsResult(code, p, results);
    if (firstPermission) {
      firstPermission = false;
      stage.post(
          () -> {
            if (stage.isHome())
              stage.rise((ViewGroup) ((ScrollView) stage.top()).getChildAt(0), true);
          });
    }
    if (code == 3) {
      if (Watch.live != null) Watch.live.refreshNotice();
      render();
      return;
    }
    if (nearby()) {
      if (code == 2) enroll();
      else requestFirst();
    } else if (!shouldShowRequestPermissionRationale(BLUETOOTH_CONNECT) && results.length > 0)
      panels.confirm(
          "Nearby devices",
          "Duke uses this permission to identify your headphones. You can enable it in app"
              + " permissions.",
          "Open settings",
          () ->
              open(
                  new Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.parse("package:" + getPackageName()))));
    render();
  }
}
