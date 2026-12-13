package local.duke.memory;

import android.bluetooth.*;
import android.content.*;

public class Boot extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    String a = i.getAction();
    if (!Watch.enabled(c)) return;
    if (BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED.equals(a)) {
      BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
      try {
        if (d == null || !Devices.known(c, d)) return;
      } catch (SecurityException denied) {
        return;
      }
      int state = i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
      if (state == BluetoothProfile.STATE_DISCONNECTED) {
        Watch.cancel(c);
        if (Watch.live != null) Watch.live.disconnected();
      } else if (state == BluetoothProfile.STATE_CONNECTED) Watch.start(c, true);
    } else if (Intent.ACTION_BOOT_COMPLETED.equals(a)
        || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
      Watch.start(c, false);
    }
  }
}
