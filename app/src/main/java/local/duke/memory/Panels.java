package local.duke.memory;

import static android.view.ViewGroup.LayoutParams.*;
import static local.duke.memory.Glyph.Type.*;
import static local.duke.memory.Home.*;

import android.app.NotificationManager;
import android.content.*;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.Set;
import java.util.function.Consumer;

final class Panels {
  final Home h;
  LinearLayout body;
  TextView targetLabel, limitNote, deviceNote, alertNote;
  String targetId;
  Palette palette;
  Switch motionSwitch;
  LinearLayout deviceList;
  View prompt, aboutBadge;
  SeekBar draft;
  boolean addShown, wasEnabled;
  String lastActive;

  void route(String name, String id) {
    Bundle page = new Bundle();
    page.putString("path", name);
    page.putString("id", id);
    h.stage.top().setTag(page);
  }

  void save(Bundle out) {
    java.util.ArrayList<Bundle> pages = new java.util.ArrayList<>();
    for (int i = 1; i < h.stage.getChildCount(); i++) {
      View v = h.stage.getChildAt(i);
      if (!(v.getTag() instanceof Bundle)) break; // never replay destructive confirmations
      Bundle page = new Bundle((Bundle) v.getTag());
      page.putInt("scroll", v.getScrollY());
      if ("limit".equals(page.getString("path")) && draft != null)
        page.putInt("draft", draft.getProgress());
      pages.add(page);
    }
    out.putParcelableArrayList("pages", pages);
  }

  void restore(Bundle saved) {
    java.util.ArrayList<Bundle> pages = saved.getParcelableArrayList("pages", Bundle.class);
    if (pages == null) return;
    for (Bundle page : pages) {
      String id = page.getString("id", "");
      if (id != null && !id.isEmpty() && !Devices.list(h.prefs).contains(id)) break;
      switch (page.getString("path", "")) {
        case "settings":
          settings();
          break;
        case "devices":
          devices();
          break;
        case "paired":
          paired();
          break;
        case "device":
          controls(id);
          break;
        case "activity":
          activity(id);
          break;
        case "about":
          about();
          break;
        case "limit":
          ceiling(id);
          draft.setProgress(page.getInt("draft", 100));
          break;
        default:
          return;
      }
      View v = h.stage.top();
      v.post(() -> v.scrollTo(0, page.getInt("scroll", 0)));
    }
  }

  final java.util.Map<String, TextView> deviceLabels = new java.util.HashMap<>();

  Panels(Home h) {
    this.h = h;
  }

  void finishMotion() {
    if (palette != null) palette.finish();
  }

  void returned() {
    if (picker != null && !picker.isAttachedToWindow()) picker = null;
    if (h.stage.isHome()) {
      body = null;
      targetLabel = null;
      targetId = null;
      limitNote = null;
      alertNote = null;
      deviceNote = null;
      palette = null;
      deviceLabels.clear();
      draft = null;
      aboutBadge = latest = null;
      motionSwitch = null;
      prompt = null;
      deviceList = null;
      h.render();
    } else {
      body = (LinearLayout) ((ScrollView) h.stage.top()).getChildAt(0);
      if (deviceList != null && !deviceList.isAttachedToWindow()) {
        deviceList = null;
        deviceLabels.clear();
      }
      if (prompt != null && !prompt.isAttachedToWindow()) prompt = null;
      if (draft != null && !draft.isAttachedToWindow()) draft = null;
      if (aboutBadge != null && !aboutBadge.isAttachedToWindow()) aboutBadge = null;
      if (targetLabel != null && !targetLabel.isAttachedToWindow()) {
        targetLabel = null;
        targetId = null;
        limitNote = null;
      }
      refreshTarget(h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
    }
  }

  void sheet(String title) {
    ScrollView sc = h.stage.screen();
    sc.setAccessibilityPaneTitle(title);
    LinearLayout next = h.group(null, false, 0);
    sc.addView(next);
    LinearLayout bar = h.group(next, true, 0);
    LinearLayout back = h.circle(bar, ARROW, h.card, "Back", h.stage::pop);
    back.getChildAt(0).setRotation(180);
    h.gap(bar, 14);
    TextView heading = h.text(bar, title, 27, h.ink, 770);
    heading.setAccessibilityHeading(true);
    h.flex(heading);
    heading.setMaxLines(3);
    heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
    h.gap(next, 16);
    h.stage.push(sc);
    body = next;
  }

  TextView copy(String s) {
    TextView v = h.text(body, s, 15, h.muted, 420);
    v.setLineSpacing(h.dp(4), 1);
    v.setPadding(0, h.dp(11), 0, h.dp(11));
    return v;
  }

  void section(String s) {
    TextView t = h.text(body, s, 14, h.muted, 650);
    t.setAccessibilityHeading(true);
    t.setPadding(h.dp(7), h.dp(20), 0, h.dp(7));
  }

  int color(Glyph.Type glyph) {
    switch (glyph) {
      case HEAD:
      case DISC:
      case GEAR:
        return LILAC;
      case QUIET:
      case PIN:
      case REFRESH:
        return LIME;
      case PLAY:
      case CLOCK:
      case HEART:
      case CLOSE:
        return PEACH;
      default:
        return SKY;
    }
  }

  TextView latest;

  LinearLayout row(Glyph.Type glyph, String label, String note) {
    LinearLayout line = h.group(body, true, 5);
    line.setMinimumHeight(h.dp(70));
    line.setBackground(h.round(h.card, 22));
    h.pad(line, 14, 13);
    LinearLayout well = h.group(null, true, 0);
    well.setGravity(Gravity.CENTER);
    well.setBackground(h.round(color(glyph), 21));
    line.addView(well, h.lp(h.dp(40), h.dp(40)));
    h.icon(well, glyph, 21, INK);
    h.gap(line, 13);
    LinearLayout desc = h.group(line, false, 0);
    h.flex(desc);
    desc.setPadding(0, 0, h.dp(7), 0);
    h.text(desc, label, 17, h.ink, 640);
    latest = null;
    if (!note.isEmpty()) {
      latest = h.text(desc, note, 14, h.muted, 425);
      latest.setPadding(0, h.dp(4), 0, 0);
    }
    return line;
  }

  TextView action(Glyph.Type glyph, String label, String note, Runnable action) {
    LinearLayout r = row(glyph, label, note);
    h.icon(r, CHEVRON, 18, h.muted);
    h.click(r, h.card, 22, action);
    return latest;
  }

  Switch option(
      Glyph.Type glyph, String label, String note, boolean checked, Consumer<Boolean> action) {
    LinearLayout line = row(glyph, label, note);
    Switch sw = h.switchView(line, label);
    sw.setChecked(checked);
    sw.setOnCheckedChangeListener((v, enabled) -> action.accept(enabled));
    h.click(line, h.card, 22, sw::performClick);
    return sw;
  }

  void primary(String title, Runnable action) {
    LinearLayout line = h.group(body, true, 12);
    line.setGravity(Gravity.CENTER);
    line.setMinimumHeight(h.dp(54));
    h.pad(line, 14, 10);
    h.text(line, title, 16, INK, 680);
    h.click(
        line,
        h.contrast,
        28,
        () -> {
          h.stage.home();
          action.run();
        });
  }

  void info(String title, String detail) {
    sheet(title);
    copy(detail);
    action(CHECK, "Done", "", h.stage::pop);
  }

  void confirm(String title, String message, String yes, Runnable ok) {
    sheet(title);
    copy(message);
    primary(yes, ok);
    action(CLOSE, "Cancel", "", h.stage::pop);
  }

  void devices() {
    sheet("My devices");
    route("devices", "");
    deviceList = h.group(body, false, 0);
    rebuildDevices(Devices.list(h.prefs), Devices.current(h), h.bluetoothOutput());
  }

  void rebuildDevices(Set<String> ids, String active, boolean bt) {
    LinearLayout host = body;
    body = deviceList;
    deviceList.removeAllViews();
    deviceLabels.clear();
    addShown = active == null && bt;
    lastActive = active;
    wasEnabled = Watch.enabled(h);
    new Jacket(h, body, "Bluetooth audio", ids.isEmpty() ? "Ready to pair" : devicesNote());
    if (ids.isEmpty())
      copy("Save headphones, speakers or car audio. Duke follows one media output at a" + " time.");
    action(BT, "Add device", "Choose from paired devices", h::addDevice);
    if (active != null) deviceRow(active, true);
    for (String id : ids) if (!id.equals(active)) deviceRow(id, false);
    if (addShown) primary("Remember current output", h::enroll);
    action(BT, "Bluetooth settings", "Pair or switch audio devices", h::bluetooth);
    if (ids.isEmpty() && !wasEnabled) primary("Start volume memory", h::requestFirst);
    body = host;
  }

  private LinearLayout picker;
  private int request;

  void paired() {
    if (picker != null && picker.getParent() == body) {
      refreshPaired();
      return;
    }
    sheet("Add device");
    route("paired", "");
    picker = h.group(body, false, 0);
    refreshPaired();
  }

  void refreshPaired() {
    LinearLayout list = picker;
    if (list == null || list.getParent() != body || !h.visible) return;
    int token = ++request;
    list.removeAllViews();
    LinearLayout previous = body;
    body = list;
    copy("Reading paired devices...");
    body = previous;
    new Thread(
            () -> {
              try {
                java.util.List<Devices.Paired> results = Devices.paired(h.getApplicationContext());
                h.ui.post(() -> showPaired(token, results, false));
              } catch (RuntimeException unavailable) {
                h.ui.post(() -> showPaired(token, null, true));
              }
            },
            "Paired devices")
        .start();
  }

  void showPaired(int token, java.util.List<Devices.Paired> results, boolean error) {
    if (token != request
        || picker == null
        || picker.getParent() != body
        || !h.visible
        || h.isDestroyed()) return;
    LinearLayout previous = body;
    body = picker;
    picker.removeAllViews();
    if (!h.nearby()) {
      copy("Allow Nearby devices to choose a paired headset.");
      action(BT, "Allow Nearby devices", "", h::addDevice);
    } else if (results == null) {
      copy(
          error
              ? "Android couldn't read the paired devices."
              : "Turn on Bluetooth to see paired devices.");
    } else {
      String active = Devices.current(h);
      if (active == null && h.bluetoothOutput())
        action(HEAD, "Remember current output", "Use the active Bluetooth audio device", h::enroll);
      if (results.isEmpty())
        copy(
            "No paired devices yet. Pair your headphones, speaker or car in Bluetooth settings,"
                + " then return here.");
      else copy("Choose a media device. You can save it even while disconnected.");
      boolean other = false;
      java.util.Map<String, Integer> counts = new java.util.HashMap<>();
      for (Devices.Paired p : results) counts.merge(p.name, 1, Integer::sum);
      for (Devices.Paired p : results) {
        if (!p.audio && !other) {
          section("Other paired devices");
          copy("Only devices that play Bluetooth media can use volume memory.");
          other = true;
        }
        String name = counts.get(p.name) > 1 ? p.name + " · " + p.id.substring(12) : p.name;
        String saved = Devices.resolve(h.prefs, p.id, name);
        if (saved != null) {
          action(
              HEAD,
              counts.get(p.name) > 1 ? name : h.name(saved),
              saved.equals(active) ? "Active output" : "Saved · Device controls",
              () -> controls(saved));
        } else {
          action(p.audio ? HEAD : BT, name, "Add to volume memory", () -> addPaired(p.id, name));
        }
      }
    }
    action(BT, "Bluetooth settings", "Pair a new device", h::bluetooth);
    if (h.nearby()) action(REFRESH, "Refresh list", "", this::refreshPaired);
    body = previous;
  }

  void addPaired(String id, String name) {
    boolean on = Watch.enabled(h);
    confirm(
        "Add " + name + "?",
        (on
                ? "The first time this device plays media, Duke can turn it down to about 10% or"
                    + " one step. "
                : "Volume memory is off. You can turn it on from Home when you're ready. ")
            + "This saves a separate profile. It doesn't switch your audio output.",
        "Save device",
        () -> {
          if (!h.nearby() || !Devices.bonded(h, id)) {
            info("Device unavailable", "Check Bluetooth settings and refresh the paired list.");
            return;
          }
          String existing = Devices.resolve(h.prefs, id, name);
          String saved = existing == null ? Devices.saveProfile(h.prefs, id, name) : existing;
          if (saved == null) return;
          h.resync();
          controls(saved);
        });
  }

  void deviceRow(String id, boolean active) {
    String state =
        Devices.paused(h.prefs, id)
            ? "Paused"
            : !Watch.enabled(h) ? "Memory off" : active ? "Active output" : "Remembered";
    deviceLabels.put(
        id,
        action(
            HEAD,
            h.name(id),
            state,
            () -> {
              h.prefs.edit().putString("selected", id).apply();
              h.render();
              controls(id);
            }));
  }

  void refreshTarget(int max) {
    if (aboutBadge != null) {
      aboutBadge.setClickable(h.motion());
      aboutBadge.setImportantForAccessibility(
          h.motion() ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    if (prompt != null) prompt.setVisibility(h.noticesMissing() ? View.VISIBLE : View.GONE);
    if (deviceList != null) {
      Set<String> ids = Devices.list(h.prefs);
      boolean bt = h.bluetoothOutput();
      if (!deviceLabels.keySet().equals(ids)
          || !java.util.Objects.equals(h.active, lastActive)
          || addShown != (h.active == null && bt)
          || wasEnabled != Watch.enabled(h)) rebuildDevices(ids, h.active, bt);
    }
    if (alertNote != null)
      h.set(
          alertNote,
          h.getSystemService(NotificationManager.class).areNotificationsEnabled()
              ? "On · Quiet now and restart alerts"
              : "Off · Allow connected shortcuts");
    if (deviceNote != null) h.set(deviceNote, devicesNote());
    if (!deviceLabels.isEmpty())
      for (java.util.Map.Entry<String, TextView> item : deviceLabels.entrySet()) {
        String id = item.getKey();
        h.set(
            item.getValue(),
            Devices.paused(h.prefs, id)
                ? "Paused"
                : !Watch.enabled(h)
                    ? "Memory off"
                    : id.equals(h.active) ? "Active output" : "Remembered");
      }
    if (targetLabel == null || targetId == null) return;
    if (limitNote != null) {
      int cap = h.prefs.getInt(Devices.key(targetId, "limit"), 100);
      h.set(limitNote, cap == 100 ? "Off" : cap + "%  ·  " + max * cap / 100 + " steps");
    }
    h.set(
        targetLabel,
        Watch.target(h.prefs, targetId, max)
            + " of "
            + max
            + " steps"
            + (!Watch.enabled(h) ? "  ·  Memory off" : ""));
  }

  void controls(String id) {
    if (!Devices.list(h.prefs).contains(id)) {
      devices();
      return;
    }
    sheet(h.name(id));
    route("device", id);
    String pin = Devices.key(id, "pin"),
        pause = Devices.key(id, "paused"),
        auto = Devices.key(id, "pausePlay"),
        limit = Devices.key(id, "limit");
    int max = h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    int cap = h.prefs.getInt(limit, 100);
    targetId = id;
    targetLabel = new Jacket(h, body, "Reconnect target", "").detail;
    limitNote = null;
    refreshTarget(max);
    limitNote =
        action(
            TUNE,
            "Maximum volume",
            cap == 100 ? "Off" : cap + "%  ·  " + max * cap / 100 + " steps",
            () -> ceiling(id));
    option(
        PIN,
        "Pin saved level",
        "Keep this target for reconnects. Quieter changes still work.",
        h.prefs.getBoolean(pin, false),
        b -> {
          SharedPreferences.Editor e = h.prefs.edit();
          String level = Devices.key(id, "level");
          if (b && !h.prefs.contains(level))
            e.putFloat(level, Watch.target(h.prefs, id, max) / (float) Math.max(1, max));
          e.putBoolean(pin, b).apply();
          h.resync();
        });
    option(
        PLAY,
        "Stop autoplay",
        "Try pausing music that starts in the first 3 seconds. This can also pause a song you start"
            + " yourself.",
        h.prefs.getBoolean(auto, false),
        b -> {
          h.prefs.edit().putBoolean(auto, b).apply();
          h.resync();
        });
    option(
        HEAD,
        "Pause this device",
        "Stop applying these rules without losing them.",
        h.prefs.getBoolean(pause, false),
        b -> {
          h.prefs.edit().putBoolean(pause, b).apply();
          h.resync();
        });
    action(CLOCK, "Last correction", "", () -> activity(id));
    action(
        CLOSE,
        "Forget device",
        "",
        () ->
            confirm(
                "Forget " + h.name(id) + "?",
                "This removes its saved level, limit and correction record from your phone.",
                "Forget",
                () -> {
                  Devices.forget(h.prefs, id);
                  h.resync();
                }));
  }

  void ceiling(String id) {
    sheet("Maximum volume");
    route("limit", id);
    int max = h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    String key = Devices.key(id, "limit");
    int original = h.prefs.getInt(key, 100);
    Jacket meter = new Jacket(h, body, h.name(id), "");
    TextView value = meter.detail;
    SeekBar bar = new SeekBar(h);
    draft = bar;
    bar.setMax(100);
    bar.setMin(Math.max(1, (int) Math.ceil(100.0 / Math.max(1, max))));
    bar.setProgress(original);
    bar.setContentDescription("Maximum media percentage");
    bar.setProgressTintList(ColorStateList.valueOf(h.accent));
    bar.setThumbTintList(ColorStateList.valueOf(h.accent));
    body.addView(bar, h.lp(MATCH_PARENT, h.dp(60)));
    Runnable read =
        () -> {
          int n = bar.getProgress();
          int steps = n * max / 100;
          meter.level(n);
          value.setText(n == 100 ? "No limit" : n + "%  ·  " + steps + " of " + max + " steps");
        };
    read.run();
    bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar s) {}

          public void onStopTrackingTouch(SeekBar s) {}

          public void onProgressChanged(SeekBar s, int v, boolean b) {
            read.run();
          }
        });
    copy("Android rounds down to a whole step. Slide to 100% to remove the limit.");
    copy(
        "Saving a lower limit can turn this device down while memory is on. Automatic corrections"
            + " only lower volume.");
    action(
        CHECK,
        "Save limit",
        "",
        () -> {
          h.prefs.edit().putInt(key, bar.getProgress()).apply();
          h.resync();
          h.stage.pop();
        });
  }

  void activity() {
    activity(h.profile);
  }

  void activity(String id) {
    sheet("Activity");
    route("activity", id);
    if (!id.isEmpty()) {
      String key = Devices.key(id, "last");
      long ts = h.prefs.getLong(Devices.key(id, "time"), 0);
      new Jacket(h, body, h.name(id), h.prefs.getString(key, "No corrections yet"));
      if (ts != 0)
        row(
            CLOCK,
            "Last correction",
            ts == 0
                ? ""
                : android.text.format.DateUtils.formatDateTime(
                    h,
                    ts,
                    android.text.format.DateUtils.FORMAT_SHOW_DATE
                        | android.text.format.DateUtils.FORMAT_SHOW_TIME));
    }
    row(
        HEAD,
        Watch.live == null ? "Monitor idle" : Watch.state,
        "The large number follows Android media volume. The saved number belongs to your device."
            + " Samsung may show finer steps.");
    action(
        REFRESH,
        "Refresh reading",
        "Read Android again without changing volume.",
        () -> {
          h.render();
          h.stage.home();
          h.record.playRecord();
        });
    if (h.noticesMissing()) {
      action(
          BELL,
          "Enable notifications",
          "Get a reminder if Android blocks automatic startup.",
          h::notices);
      prompt = body.getChildAt(body.getChildCount() - 1);
    }
    action(TUNE, "How it works", "", this::about);
  }

  String devicesNote() {
    int count = Devices.list(h.prefs).size();
    return count == 0
        ? "Connect a Bluetooth output"
        : count == 1 ? "1 saved device" : count + " saved devices";
  }

  void settings() {
    sheet("Settings");
    route("settings", "");
    palette = new Palette(h);
    body.addView(palette, h.lp(MATCH_PARENT, WRAP_CONTENT));
    h.gap(body, 5);
    motionSwitch =
        option(
            DISC,
            "Reduce motion",
            "Keep the record and pages still",
            h.prefs.getBoolean("still", false),
            b -> {
              h.prefs.edit().putBoolean("still", b).apply();
              h.readMotionPreference();
            });

    section("Listening");
    deviceNote = action(HEAD, "My devices", devicesNote(), this::devices);
    action(QUIET, "Quiet now tile", "Add to Quick Settings", () -> QuietTile.request(h));
    alertNote = action(BELL, "Notifications", "Quiet now and restart alerts", h::notices);
    section("About");
    action(HEART, "How Duke works", "Version 5.1.1  ·  Works offline", this::about);
    refreshTarget(h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
  }

  void about() {
    sheet("About Duke");
    route("about", "");
    ImageView logo = new ImageView(h);
    logo.setImageResource(R.mipmap.duke);
    LinearLayout.LayoutParams params = h.lp(h.dp(92), h.dp(92));
    params.gravity = Gravity.CENTER_HORIZONTAL;
    body.addView(logo, params);
    logo.setOnClickListener(
        v -> {
          if (h.motion())
            logo.animate().rotationBy(360).setInterpolator(h.ease).setDuration(560).start();
        });
    aboutBadge = logo;
    logo.setContentDescription("Spin Duke");
    logo.setClickable(h.motion());
    section("Volume memory");
    copy(
        "Duke remembers small volume changes and turns down sudden increases. On reconnect it uses"
            + " the saved level only if the current level is higher.");
    copy(
        "New devices start around 10% or one step. Wait two seconds, then use your volume keys."
            + " Quiet now lowers to that range and updates memory unless you pin your level.");
    copy(
        "Drag from the waveform handle and release to set Android media volume. Tap to lower it or"
            + " move up one step. Your active device limit still applies. A pin keeps the reconnect"
            + " target separate.");
    section("What can still get through");
    copy(
        "A brief burst can still get through. Keep headphones off during setup. Duke cannot control"
            + " sounds generated inside a headset.");
    section("Permissions and battery");
    copy(
        "Nearby devices identifies Bluetooth audio. The monitor sleeps between events and stops"
            + " when the last monitored device disconnects. Settings stay on this phone.");
    action(
        HEART,
        "Source and support",
        "GitHub  ·  Apache 2.0",
        () ->
            h.open(
                new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/ParthKhansali/Duke-Memory"))));
  }
}
