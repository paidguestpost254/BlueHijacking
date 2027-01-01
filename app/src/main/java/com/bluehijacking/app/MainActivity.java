package com.bluehijacking.app;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int REQUEST_ENABLE_BT = 41;
    private static final int REQUEST_LOCATION = 42;
    private BluetoothAdapter adapter;
    private LinearLayout root, deviceList;
    private TextView status, scanStatus, rootStatus;
    private final Set<String> seen = new HashSet<>();
    private boolean receiverRegistered = false;

    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device != null) addDevice(device, "Nearby device");
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                scanStatus.setText("Scan complete");
            } else if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                updateStatus();
            }
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        adapter = BluetoothAdapter.getDefaultAdapter();
        if (!Build.MODEL.toUpperCase().contains("X650C")) {
            showDeviceLock();
            return;
        }
        buildDashboard();
        updateStatus();
        showPairedDevices();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        root.setBackgroundColor(Color.rgb(7, 13, 29));
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("BLUE CONTROL", 27, Color.WHITE, true);
        root.addView(brand);
        TextView subtitle = text("LOCAL BLUETOOTH TEST LAB  •  X650C", 11, Color.rgb(74, 211, 255), true);
        subtitle.setPadding(0, dp(5), 0, dp(18));
        root.addView(subtitle);

        LinearLayout panel = panel();
        root.addView(panel);
        TextView heading = text("DEVICE STATUS", 12, Color.rgb(125, 151, 190), true);
        panel.addView(heading);
        status = text("Checking Bluetooth…", 19, Color.WHITE, true);
        status.setPadding(0, dp(12), 0, dp(6));
        panel.addView(status);
        rootStatus = text(rootAvailable() ? "ROOT: DETECTED" : "ROOT: NOT DETECTED", 11,
                rootAvailable() ? Color.rgb(81, 220, 158) : Color.rgb(255, 190, 90), true);
        panel.addView(rootStatus);

        Button toggle = button("ENABLE / OPEN BLUETOOTH");
        toggle.setOnClickListener(v -> requestBluetooth());
        root.addView(toggle, spacedParams());

        Button scan = button("SCAN NEARBY DEVICES");
        scan.setOnClickListener(v -> startScan());
        root.addView(scan, spacedParams());

        scanStatus = text("Ready to scan", 12, Color.rgb(125, 151, 190), false);
        scanStatus.setPadding(dp(3), dp(10), 0, dp(12));
        root.addView(scanStatus);

        TextView pairedTitle = text("PAIRED DEVICES", 14, Color.WHITE, true);
        pairedTitle.setPadding(0, dp(20), 0, dp(8));
        root.addView(pairedTitle);
        deviceList = new LinearLayout(this);
        deviceList.setOrientation(LinearLayout.VERTICAL);
        root.addView(deviceList);

        TextView note = text("This build works locally on supported Infinix X650C devices. Pairing always requires your Android system's confirmation. No internet access or remote-control service is used.", 11, Color.rgb(132, 149, 177), false);
        note.setPadding(0, dp(24), 0, 0);
        root.addView(note);
    }

    private void showDeviceLock() {
        TextView message = new TextView(this);
        message.setText("BLUE CONTROL LAB\n\nThis test build is restricted to the Infinix X650C device family.\n\nDetected model: " + Build.MODEL);
        message.setTextColor(Color.WHITE);
        message.setTextSize(18);
        message.setGravity(Gravity.CENTER);
        message.setPadding(dp(28), dp(28), dp(28), dp(28));
        message.setBackgroundColor(Color.rgb(7, 13, 29));
        setContentView(message);
    }

    private void requestBluetooth() {
        if (adapter == null) {
            toast("This phone does not support Bluetooth");
            return;
        }
        if (!adapter.isEnabled()) {
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQUEST_ENABLE_BT);
        } else {
            updateStatus();
            startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));
        }
    }

    private void startScan() {
        if (adapter == null) { toast("Bluetooth is not supported"); return; }
        if (!adapter.isEnabled()) {
            toast("Enable Bluetooth first");
            requestBluetooth();
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        seen.clear();
        deviceList.removeAllViews();
        scanStatus.setText("Scanning nearby devices…");
        if (adapter.isDiscovering()) adapter.cancelDiscovery();
        boolean started = adapter.startDiscovery();
        if (!started) scanStatus.setText("Could not start scan. Check Location is enabled.");
        showPairedDevices();
    }

    private void showPairedDevices() {
        if (deviceList == null) return;
        if (adapter == null) return;
        try {
            Set<BluetoothDevice> paired = adapter.getBondedDevices();
            if (paired.isEmpty()) addEmpty("No paired devices yet");
            else for (BluetoothDevice d : paired) addDevice(d, "Paired device");
        } catch (SecurityException e) {
            addEmpty("Bluetooth permission is not available");
        }
    }

    private void addDevice(BluetoothDevice device, String label) {
        try {
            String address = device.getAddress();
            if (!seen.add(address)) return;
            String name = device.getName();
            if (name == null || name.trim().isEmpty()) name = "Unknown Bluetooth device";
            final String deviceName = name;
            final boolean paired = device.getBondState() == BluetoothDevice.BOND_BONDED;
            LinearLayout card = panel();
            card.setPadding(dp(14), dp(13), dp(14), dp(13));
            TextView title = text(deviceName, 15, Color.WHITE, true);
            card.addView(title);
            TextView detail = text(label + "  •  " + address, 10, Color.rgb(125, 151, 190), false);
            detail.setPadding(0, dp(5), 0, dp(8));
            card.addView(detail);
            Button action = button(paired ? "PAIRED  •  DEVICE SETTINGS" : "PAIR WITH ANDROID");
            action.setOnClickListener(v -> {
                if (paired) {
                    Intent settings = new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);
                    startActivity(settings);
                } else {
                    try {
                        boolean started = device.createBond();
                        toast(started ? "Pairing request sent. Confirm on Android." : "Android could not start pairing.");
                    } catch (SecurityException e) {
                        toast("Android blocked pairing. Check permissions.");
                    }
                }
            });
            card.addView(action);
            LinearLayout.LayoutParams params = spacedParams();
            deviceList.addView(card, params);
        } catch (SecurityException e) {
            addEmpty("Android blocked access to a device detail");
        }
    }

    private void addEmpty(String value) {
        TextView empty = text(value, 12, Color.rgb(132, 149, 177), false);
        empty.setPadding(dp(4), dp(12), dp(4), dp(12));
        deviceList.addView(empty);
    }

    private void updateStatus() {
        if (status == null) return;
        if (adapter == null) status.setText("Bluetooth not supported");
        else status.setText(adapter.isEnabled() ? "●  BLUETOOTH ON" : "○  BLUETOOTH OFF");
    }

    @Override protected void onResume() {
        super.onResume();
        if (Build.MODEL.toUpperCase().contains("X650C") && !receiverRegistered) {
            IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
            filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            registerReceiver(bluetoothReceiver, filter);
            receiverRegistered = true;
        }
        updateStatus();
    }

    @Override protected void onPause() {
        super.onPause();
        if (receiverRegistered) {
            try { unregisterReceiver(bluetoothReceiver); } catch (Exception ignored) {}
            receiverRegistered = false;
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_LOCATION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startScan();
        else if (requestCode == REQUEST_LOCATION) toast("Location permission is needed for Bluetooth scanning on Android 9.");
    }

    private boolean rootAvailable() {
        return new File("/system/bin/su").exists() || new File("/system/xbin/su").exists() || new File("/sbin/su").exists();
    }

    private LinearLayout panel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(15, 27, 51));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.rgb(32, 64, 103));
        box.setBackground(bg);
        return box;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(12);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(0, 117, 196), Color.rgb(0, 176, 204)});
        bg.setCornerRadius(dp(12));
        b.setBackground(bg);
        return b;
    }

    private LinearLayout.LayoutParams spacedParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.topMargin = dp(10);
        return p;
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private void toast(String value) { Toast.makeText(this, value, Toast.LENGTH_LONG).show(); }
}
