package local.duke.memory;

import android.bluetooth.BluetoothDevice;
import android.content.*;
import android.media.*;
import java.util.*;

final class Devices {
  static final String LEGACY = "ZEB-DUKE";

  static String address(String s) {
    if (s == null || s.equals("02:00:00:00:00:00") || s.equals("00:00:00:00:00:00")) return "";
    return android.bluetooth.BluetoothAdapter.checkBluetoothAddress(s) ? s : "";
  }

  static String label(SharedPreferences p, String id) {
    return p.getString("name." + id, id);
  }

  // Only v1 / v2 installs can have enabled and no explicit profile collection.
  private static Set<String> saved(SharedPreferences p) {
    return p.getStringSet(
        "devices",
        p.contains("enabled") || p.contains("level")
            ? Collections.singleton(LEGACY)
            : Collections.emptySet());
  }

  static Set<String> list(SharedPreferences p) {
    return new TreeSet<>(saved(p));
  }

  static boolean paused(SharedPreferences p, String id) {
    return id != null && !id.isEmpty() && p.getBoolean(key(id, "paused"), false);
  }

  // Called only after consent. Opening an upgraded installation must never turn it back on.
  static boolean arm(Context c) {
    if (c.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != 0) return false;
    SharedPreferences p = Watch.prefs(c);
    Set<String> existing = list(p);
    p.edit()
        .putStringSet("devices", existing)
        .putBoolean("armed", existing.isEmpty())
        .putBoolean("enabled", true)
        .apply();
    Watch.start(c, false);
    return true;
  }

  // Consume the single-use setup flag only for a stable, uniquely routed stereo device.
  static void enrollIfArmed(Context c) {
    SharedPreferences p = Watch.prefs(c);
    if (!p.getBoolean("armed", false) || !Watch.enabled(c) || !saved(p).isEmpty()) return;
    AudioManager a = c.getSystemService(AudioManager.class);
    if (a.getMode() != AudioManager.MODE_NORMAL || a.isVolumeFixed()) return;
    AudioDeviceInfo device = output(a);
    if (device == null || device.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) return;
    AudioDeviceInfo latest = output(a);
    if (latest != null
        && latest.getId() == device.getId()
        && Objects.equals(device.getAddress(), latest.getAddress())) add(p, latest);
  }

  static String key(String id, String field) {
    return id.equals(LEGACY) ? field : id + "." + field;
  }

  static String resolve(SharedPreferences p, String id, String name) {
    Set<String> devices = saved(p);
    if (!id.isEmpty() && devices.contains(id)) return id;
    if (devices.contains(LEGACY) && LEGACY.equalsIgnoreCase(name.trim())) return LEGACY;
    return null;
  }

  static String lookup(Context c, AudioDeviceInfo d) {
    if (d == null || d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) return null;
    SharedPreferences prefs = Watch.prefs(c);
    String address = address(d.getAddress());
    String match = resolve(prefs, address, String.valueOf(d.getProductName()));
    if (match != null || address.isEmpty() || !saved(prefs).contains(LEGACY)) return match;
    // Some Samsung routes report a generic product name. Keep the v2 Bluetooth name fallback.
    try {
      android.bluetooth.BluetoothAdapter adapter =
          c.getSystemService(android.bluetooth.BluetoothManager.class).getAdapter();
      if (adapter != null && LEGACY.equalsIgnoreCase(adapter.getRemoteDevice(address).getName()))
        return LEGACY;
    } catch (SecurityException denied) {
      return null;
    }
    return null;
  }

  static String connectionId(Context c, BluetoothDevice d) {
    SharedPreferences p = Watch.prefs(c);
    String id = address(d.getAddress());
    if (!id.isEmpty() && saved(p).contains(id)) return id;
    return saved(p).contains(LEGACY) ? resolve(p, id, String.valueOf(d.getName())) : null;
  }

  static AudioDeviceInfo output(AudioManager a) {
    List<AudioDeviceInfo> out = a.getAudioDevicesForAttributes(Watch.MEDIA);
    return out.size() == 1 ? out.get(0) : null;
  }

  static String current(Context c) {
    try {
      return lookup(c, output(c.getSystemService(AudioManager.class)));
    } catch (RuntimeException ignored) {
      return null;
    }
  }

  static String focus(SharedPreferences p) {
    Set<String> devices = list(p);
    String id = p.getString("selected", "");
    return devices.contains(id) ? id : devices.isEmpty() ? "" : devices.iterator().next();
  }

  static String add(SharedPreferences p, AudioDeviceInfo d) {
    if (d == null || d.getType() != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) return null;
    String name = d.getProductName().toString().trim();
    String id = address(d.getAddress());
    if (id.isEmpty() && !LEGACY.equalsIgnoreCase(name)) return null;
    if (id.isEmpty()) id = LEGACY;
    Set<String> devices = list(p);
    devices.add(id);
    p.edit()
        .putStringSet("devices", devices)
        .putString("name." + id, name)
        .putString("selected", id)
        .putBoolean("armed", false)
        .apply();
    return id;
  }

  static void forget(SharedPreferences p, String id) {
    Set<String> devices = list(p);
    devices.remove(id);
    SharedPreferences.Editor e =
        p.edit().putStringSet("devices", devices).remove("name." + id).putBoolean("armed", false);
    for (String key :
        new String[] {"level", "last", "time", "limit", "count", "paused", "pin", "pausePlay"})
      e.remove(key(id, key));
    if (id.equals(p.getString("selected", ""))) e.remove("selected");
    if (devices.isEmpty()) e.putBoolean("enabled", false);
    e.apply();
  }
}
