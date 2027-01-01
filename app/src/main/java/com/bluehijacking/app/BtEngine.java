package com.bluehijacking.app;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import java.util.Set;

/**
 * Safe local Bluetooth helpers. All pairing is initiated by the phone owner
 * and confirmed through Android's normal system pairing flow.
 */
public final class BtEngine {
    private final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();

    public boolean isBluetoothSupported() {
        return adapter != null;
    }

    public boolean isBluetoothEnabled() {
        return adapter != null && adapter.isEnabled();
    }

    public Set<BluetoothDevice> getPairedDevices() {
        return adapter == null ? java.util.Collections.<BluetoothDevice>emptySet()
                : adapter.getBondedDevices();
    }

    public boolean startDiscovery() {
        if (adapter == null || !adapter.isEnabled()) return false;
        if (adapter.isDiscovering()) adapter.cancelDiscovery();
        return adapter.startDiscovery();
    }

    public void stopDiscovery() {
        if (adapter != null && adapter.isDiscovering()) adapter.cancelDiscovery();
    }

    public boolean requestPairing(BluetoothDevice device) {
        return device != null && device.createBond();
    }
}
