package local.duke.memory;

import static android.view.ViewGroup.LayoutParams.*;
import static local.duke.memory.Glyph.Type.*;
import static local.duke.memory.Home.*;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.Set;
import java.util.function.Consumer;

final class Panels {
  final Home h;
  Dialog dialog;
  LinearLayout body;
  TextView targetLabel;
  String targetId;

  Panels(Home home) {
    h = home;
  }

  void close() {
    if (dialog != null) dialog.dismiss();
    dialog = null;
    body = null;
    targetLabel = null;
    targetId = null;
  }

  void sheet(String title) {
    close();
    Dialog d = new Dialog(h, android.R.style.Theme_Material_Dialog_NoActionBar);
    dialog = d;
    d.setOnDismissListener(
        ignore -> {
          if (dialog == d) close();
        });
    d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    Window w = d.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    w.setGravity(Gravity.BOTTOM);
    w.setDimAmount(.41f);
    w.setWindowAnimations(0);
    d.setCanceledOnTouchOutside(true);
    ScrollView sc = new ScrollView(h);
    sc.setVerticalScrollBarEnabled(false);
    body = h.group(null, false, 0);
    body.setBackground(h.round(h.card, 29));
    body.setPadding(h.dp(21), h.dp(14), h.dp(21), h.dp(24));
    sc.addView(body);
    sc.setPadding(h.dp(8), h.dp(8), h.dp(8), h.dp(8));
    sc.setOnApplyWindowInsetsListener(
        (v, i) -> {
          android.graphics.Insets insets =
              i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
          v.setPadding(
              h.dp(8) + insets.left,
              h.dp(8) + insets.top,
              h.dp(8) + insets.right,
              h.dp(8) + insets.bottom);
          return i;
        });
    d.setContentView(sc);
    LinearLayout bar = h.group(body, true, 0);
    TextView heading = h.text(bar, title, 23, h.ink, 710);
    h.flex(heading);
    h.circle(bar, CLOSE, h.sub, "Close", this::close);
    d.show();
    int maxWidth = Math.min(h.dp(510), h.getResources().getDisplayMetrics().widthPixels);
    w.setLayout(maxWidth, WRAP_CONTENT);
    if (h.motion()) {
      sc.setTranslationY(h.dp(40));
      sc.setAlpha(.55f);
      sc.animate().translationY(0).alpha(1).setDuration(205).setInterpolator(h.ease).start();
    }
  }

  TextView copy(String s) {
    TextView v = h.text(body, s, 15, h.muted, 420);
    v.setLineSpacing(h.dp(4), 1);
    v.setPadding(0, h.dp(11), 0, h.dp(11));
    return v;
  }

  void section(String s) {
    TextView t = h.text(body, s, 13, h.muted, 630);
    t.setPadding(0, h.dp(16), 0, h.dp(5));
  }

  LinearLayout row(Glyph.Type glyph, String label, String note) {
    LinearLayout line = h.group(body, true, 3);
    line.setMinimumHeight(h.dp(58));
    h.pad(line, 2, 9);
    h.icon(line, glyph, 22, h.ink);
    h.gap(line, 14);
    LinearLayout desc = h.group(line, false, 0);
    h.flex(desc);
    desc.setPadding(0, 0, h.dp(9), 0);
    h.text(desc, label, 16, h.ink, 605);
    if (!note.isEmpty()) {
      TextView info = h.text(desc, note, 14, h.muted, 410);
      info.setPadding(0, h.dp(4), 0, 0);
    }
    return line;
  }

  void action(Glyph.Type glyph, String label, String note, Runnable action) {
    LinearLayout r = row(glyph, label, note);
    h.icon(r, CHEVRON, 18, h.muted);
    h.click(
        r,
        0,
        15,
        () -> {
          close();
          action.run();
        });
  }

  void option(
      Glyph.Type glyph, String label, String note, boolean checked, Consumer<Boolean> action) {
    LinearLayout line = row(glyph, label, note);
    Switch sw = h.switchView(line, label);
    sw.setChecked(checked);
    sw.setOnCheckedChangeListener((v, enabled) -> action.accept(enabled));
    h.click(line, 0, 15, sw::performClick);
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
          close();
          action.run();
        });
  }

  void info(String title, String detail) {
    sheet(title);
    copy(detail);
    primary("Done", () -> {});
  }

  void confirm(String title, String message, String yes, Runnable ok) {
    sheet(title);
    copy(message);
    primary(yes, ok);
  }

  void devices() {
    sheet("My devices");
    Set<String> ids = Devices.list(h.prefs);
    String active = Devices.current(h);
    if (ids.isEmpty())
      copy(
          "Connect Bluetooth headphones or a speaker and choose them for media. Duke works with one"
              + " Bluetooth Classic stereo output at a time.");
    if (active != null) deviceRow(active, true);
    for (String id : ids) if (!id.equals(active)) deviceRow(id, false);
    if (active == null && h.bluetoothOutput()) primary("Remember current output", h::enroll);
    action(BT, "Bluetooth settings", "Pair or switch audio devices", h::bluetooth);
    if (ids.isEmpty() && !Watch.enabled(h)) primary("Start volume memory", h::requestFirst);
  }

  void deviceRow(String id, boolean active) {
    String state =
        Devices.paused(h.prefs, id)
            ? "Paused"
            : !Watch.enabled(h) ? "Memory off" : active ? "Active output" : "Remembered";
    action(
        HEAD,
        h.name(id),
        state,
        () -> {
          h.prefs.edit().putString("selected", id).apply();
          h.render();
          controls(id);
        });
  }

  void refreshTarget(int max) {
    if (targetLabel == null) return;
    h.set(
        targetLabel,
        "Reconnect target  ·  "
            + Watch.target(h.prefs, targetId, max)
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
    String pin = Devices.key(id, "pin"),
        pause = Devices.key(id, "paused"),
        auto = Devices.key(id, "pausePlay"),
        limit = Devices.key(id, "limit");
    int max = h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    int cap = h.prefs.getInt(limit, 100);
    targetId = id;
    targetLabel = copy("");
    refreshTarget(max);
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
    int max = h.audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    String key = Devices.key(id, "limit");
    int original = h.prefs.getInt(key, 100);
    copy(
        h.name(id)
            + "  ·  Applies while memory is on. This can lower the current volume. Duke never turns"
            + " it up.");
    TextView value = h.text(body, "", 22, h.ink, 660);
    SeekBar bar = new SeekBar(h);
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
    primary(
        "Save limit",
        () -> {
          h.prefs.edit().putInt(key, bar.getProgress()).apply();
          h.resync();
        });
  }

  void activity() {
    activity(h.profile);
  }

  void activity(String id) {
    sheet("Activity");
    if (!id.isEmpty()) {
      String key = Devices.key(id, "last");
      long ts = h.prefs.getLong(Devices.key(id, "time"), 0);
      section(h.name(id));
      row(
          CLOCK,
          h.prefs.getString(key, "No corrections yet"),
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
          h.record.nod(true);
        });
    if (h.noticesMissing())
      action(
          BELL,
          "Enable notifications",
          "Get a reminder if Android blocks automatic startup.",
          h::notices);
    action(TUNE, "How it works", "", this::about);
  }

  void settings() {
    sheet("Settings");
    section("Record color");
    LinearLayout colors = h.group(body, true, 6);
    for (int i = 0; i < THEMES.length; i++) {
      final int choice = i;
      LinearLayout slot = h.group(colors, true, 0);
      h.flex(slot);
      slot.setGravity(Gravity.CENTER);
      LinearLayout button = h.group(null, true, 0);
      slot.addView(button, h.lp(h.dp(50), h.dp(50)));
      button.setGravity(Gravity.CENTER);
      button.setContentDescription(COLORS[i]);
      button.setSelected(h.tint == THEMES[i]);
      if (button.isSelected()) h.icon(button, CHECK, 21, INK);
      h.click(
          button,
          THEMES[i],
          26,
          () -> {
            close();
            h.prefs.edit().putInt("style", choice).apply();
            h.recreate();
          });
    }
    h.gap(body, 9);
    option(
        DISC,
        "Reduce motion",
        "Also automatic with Battery Saver.",
        h.prefs.getBoolean("still", false),
        b -> {
          h.prefs.edit().putBoolean("still", b).apply();
          h.budget();
        });
    action(HEAD, "My devices", "Manage levels, limits and autoplay.", this::devices);
    action(
        QUIET,
        "Add Quiet now tile",
        "Lower a saved device from Quick Settings.",
        () -> QuietTile.request(h));
    action(BELL, "Notifications", "Quiet now and restart reminders", h::notices);
    action(TUNE, "How Duke works", "Version 4.0  ·  No internet access", this::about);
  }

  void about() {
    sheet("About Duke");
    copy(
        "Duke remembers small volume changes and turns down sudden increases. On reconnect it uses"
            + " the saved level only if the current level is higher.");
    copy(
        "New devices start around 10% or one step. Wait two seconds, then use your volume keys."
            + " Quiet now lowers to that range and updates memory unless you pin your level.");
    copy(
        "A brief burst can still get through. Keep headphones off during setup. Duke cannot control"
            + " sounds generated inside a headset.");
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
