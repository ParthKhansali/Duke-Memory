package local.duke.memory;

import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.drawable.Icon;
import android.service.quicksettings.*;

public final class QuietTile extends TileService {
  static void request(Home h) {
    try {
      h.getSystemService(StatusBarManager.class)
          .requestAddTileService(
              new ComponentName(h, QuietTile.class),
              "Quiet now",
              Icon.createWithResource(h, R.drawable.mini),
              h.getMainExecutor(),
              result -> {
                if (!h.isFinishing()
                    && !h.isDestroyed()
                    && result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
                  h.panels.info(
                      "Already added",
                      "Open Quick Settings and tap Quiet now with a saved Bluetooth output"
                          + " active.");
              });
    } catch (RuntimeException e) {
      h.panels.info("Add manually", "Edit Quick Settings and drag Quiet now into your tiles.");
    }
  }

  public void onTileAdded() {
    Watch.prefs(this).edit().putBoolean("tile", true).apply();
    refresh(this);
  }

  public void onTileRemoved() {
    Watch.prefs(this).edit().remove("tile").apply();
  }

  // Active tiles don't need a binding for every opening of the notification shade.
  static void refresh(Context c) {
    if (!Watch.prefs(c).getBoolean("tile", false)) return;
    try {
      requestListeningState(c, new ComponentName(c, QuietTile.class));
    } catch (RuntimeException unavailable) {
      // A missing system tile must never interrupt a volume check.
    }
  }

  public void onStartListening() {
    update();
  }

  void update() {
    Tile t = getQsTile();
    if (t == null) return;
    String id = Devices.current(this);
    android.media.AudioManager audio = getSystemService(android.media.AudioManager.class);
    boolean ready =
        Watch.enabled(this)
            && id != null
            && !Devices.paused(Watch.prefs(this), id)
            && Watch.controllable(audio);
    t.setState(ready ? Tile.STATE_INACTIVE : Tile.STATE_UNAVAILABLE);
    t.setSubtitle(ready ? "Lower volume" : "No active device");
    t.updateTile();
  }

  public void onClick() {
    if (Watch.enabled(this)) Watch.quiet(this, Devices.current(this));
  }
}
