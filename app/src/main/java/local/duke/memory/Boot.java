package local.duke.memory;

import android.bluetooth.*;
import android.content.*;
import android.media.AudioManager;
import android.os.SystemClock;

public class Boot extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    if (!Watch.enabled(c)) return;
    String action = i.getAction();
    if (Intent.ACTION_BOOT_COMPLETED.equals(action)
        || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
      QuietTile.refresh(c);
      Watch.start(c, false);
      return;
    }
    boolean le = BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED.equals(action);
    if (!le && !BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED.equals(action)) return;
    int state = i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
    if (state != BluetoothProfile.STATE_CONNECTED && state != BluetoothProfile.STATE_DISCONNECTED)
      return;
    long now = SystemClock.elapsedRealtime();
    SharedPreferences p = Watch.prefs(c);
    BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
    if (d == null) return;
    String id;
    try {
      id = Devices.connectionId(c, d);
    } catch (SecurityException denied) {
      return;
    }
    if (id == null && (le || !p.getBoolean("armed", false))) return;
    if (Devices.paused(p, id)) return;
    if (state == BluetoothProfile.STATE_DISCONNECTED) {
      if (Watch.live != null) Watch.live.disconnected(id);
      else QuietTile.refresh(c);
      if (!Watch.present(c)) Watch.cancel(c);
      return;
    }
    // Only an actual connection broadcast may open the short autoplay window.
    boolean allowPause = false;
    if (id != null
        && p.getBoolean(Devices.key(id, "pausePlay"), false)
        && i.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, -1)
            != BluetoothProfile.STATE_CONNECTED) {
      try {
        AudioManager a = c.getSystemService(AudioManager.class);
        allowPause = a.getMode() == AudioManager.MODE_NORMAL && !a.isMusicActive();
      } catch (RuntimeException ignored) {
      }
    }
    Watch.start(c, true, allowPause ? id : null, now);
  }
}
