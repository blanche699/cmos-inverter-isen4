package fr.isen.cmos;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.nio.charset.StandardCharsets;

/**
 * Client Bluetooth Low Energy : recherche la carte "CMOS-WB55", s'y connecte,
 * s'abonne aux mesures et envoie les commandes. Les permissions sont vérifiées par MainActivity.
 */
@SuppressLint("MissingPermission")
public final class BleClient {

    public interface Listener {
        void onStatus(String text, boolean connected);
        void onLine(String line);
    }

    private final Context context;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic commandChar;
    private boolean scanning;

    public BleClient(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    private void status(String text, boolean connected) { main.post(() -> listener.onStatus(text, connected)); }

    public boolean isConnected() { return gatt != null && commandChar != null; }

    /** Lance la recherche de la carte, puis la connexion automatique. */
    public void connect() {
        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
        if (adapter == null) { status("Bluetooth indisponible sur ce téléphone", false); return; }
        if (!adapter.isEnabled()) { status("Activez le Bluetooth puis réessayez", false); return; }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) { status("Recherche Bluetooth impossible", false); return; }
        scanning = true;
        status("Recherche de la carte " + BleConfig.NAME_PREFIX + "…", false);
        scanner.startScan(scanCallback);
        main.postDelayed(() -> {
            if (scanning) { stopScan(); status("Carte introuvable : vérifiez qu'elle est alimentée", false); }
        }, BleConfig.SCAN_TIMEOUT_MS);
    }

    private void stopScan() {
        if (scanning && scanner != null) { scanner.stopScan(scanCallback); }
        scanning = false;
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice d = result.getDevice();
            String name = result.getScanRecord() != null ? result.getScanRecord().getDeviceName() : null;
            if (name == null) name = d.getName();
            if (name != null && name.startsWith(BleConfig.NAME_PREFIX) && scanning) {
                stopScan();
                status("Connexion à " + name + "…", false);
                gatt = d.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE);
            }
        }
        @Override public void onScanFailed(int errorCode) { scanning = false; status("Échec de la recherche (code " + errorCode + ")", false); }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(BluetoothGatt g, int st, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                status("Connectée, découverte des services…", false);
                g.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                commandChar = null;
                g.close();
                if (gatt == g) gatt = null;
                status("Déconnectée", false);
            }
        }

        @Override public void onServicesDiscovered(BluetoothGatt g, int st) {
            BluetoothGattService s = g.getService(BleConfig.SERVICE);
            if (s == null) { status("Service CMOS absent : vérifiez le firmware", false); return; }
            commandChar = s.getCharacteristic(BleConfig.CHAR_COMMAND);
            BluetoothGattCharacteristic measure = s.getCharacteristic(BleConfig.CHAR_MEASURE);
            if (measure == null) { status("Caractéristique de mesure absente", false); return; }
            g.setCharacteristicNotification(measure, true);
            BluetoothGattDescriptor cccd = measure.getDescriptor(BleConfig.CCCD);
            if (cccd != null) {
                if (Build.VERSION.SDK_INT >= 33) {
                    g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                } else {
                    writeDescriptorLegacy(g, cccd);
                }
            }
            status("Connectée à la maquette", true);
        }

        @SuppressWarnings("deprecation")
        private void writeDescriptorLegacy(BluetoothGatt g, BluetoothGattDescriptor d) {
            d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            g.writeDescriptor(d);
        }

        // Android 13 et plus
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value) {
            deliver(value);
        }

        // Android 12 et moins
        @SuppressWarnings("deprecation")
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            if (Build.VERSION.SDK_INT < 33) deliver(c.getValue());
        }
    };

    private void deliver(byte[] value) {
        if (value == null) return;
        String line = new String(value, StandardCharsets.US_ASCII).trim();
        main.post(() -> listener.onLine(line));
    }

    /** Envoie une commande (SET,HIGH / SET,LOW / SET,POT). */
    public void send(String command) {
        if (gatt == null || commandChar == null) return;
        byte[] data = command.getBytes(StandardCharsets.US_ASCII);
        if (Build.VERSION.SDK_INT >= 33) {
            gatt.writeCharacteristic(commandChar, data, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        } else {
            writeLegacy(data);
        }
    }

    @SuppressWarnings("deprecation")
    private void writeLegacy(byte[] data) {
        commandChar.setValue(data);
        commandChar.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        gatt.writeCharacteristic(commandChar);
    }

    public void disconnect() {
        stopScan();
        if (gatt != null) { gatt.disconnect(); }
    }
}
