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
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;

/**
 * Client Bluetooth Low Energy : recherche la carte "CMOS-WB55", s'y connecte,
 * s'abonne aux mesures et envoie les commandes. Les permissions sont vérifiées par MainActivity.
 *
 * v0.4 (KAN-84, NEW-14) : une seule recherche à la fois, connexion refermée si le service est absent,
 * file d'attente des écritures GATT (Android n'en accepte qu'une à la fois : les commandes ne sont plus perdues),
 * vérification de la localisation (obligatoire pour la recherche BLE jusqu'à Android 11).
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
    private volatile BluetoothLeScanner scanner;
    private volatile BluetoothGatt gatt;
    private volatile BluetoothGattCharacteristic commandChar;
    private volatile boolean scanning;
    /** Opérations GATT en attente : une seule à la fois, la suivante part dans onDescriptorWrite / onCharacteristicWrite. */
    private final ArrayDeque<Runnable> gattOps = new ArrayDeque<>();
    private boolean gattBusy;
    private volatile String failure;
    private final Runnable scanTimeout = () -> {
        if (scanning) { stopScan(); status("Carte introuvable : vérifiez qu'elle est alimentée", false); }
    };

    public BleClient(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    private void status(String text, boolean connected) { main.post(() -> listener.onStatus(text, connected)); }

    public boolean isConnected() { return gatt != null && commandChar != null; }

    /** Lance la recherche de la carte, puis la connexion automatique. */
    public void connect() {
        if (scanning) return;                   // recherche déjà en cours (double appui)
        if (gatt != null) {                     // V-7 : connexion bloquée (« Connexion à… ») : on l'abandonne
            BluetoothGatt g = gatt; gatt = null; commandChar = null;
            g.disconnect(); g.close();
            status("Connexion abandonnée : appuyez de nouveau pour relancer la recherche", false);
            return;
        }
        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
        if (adapter == null) { status("Bluetooth indisponible sur ce téléphone", false); return; }
        if (!adapter.isEnabled()) { status("Activez le Bluetooth puis réessayez", false); return; }
        if (Build.VERSION.SDK_INT < 31 && !locationEnabled()) { status("Activez la localisation : Android en a besoin pour la recherche Bluetooth", false); return; }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) { status("Recherche Bluetooth impossible", false); return; }
        scanning = true;
        status("Recherche de la carte " + BleConfig.NAME_PREFIX + "…", false);
        scanner.startScan(scanCallback);
        main.removeCallbacks(scanTimeout);
        main.postDelayed(scanTimeout, BleConfig.SCAN_TIMEOUT_MS);
    }

    @SuppressWarnings("deprecation")
    private boolean locationEnabled() {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return true;
        if (Build.VERSION.SDK_INT >= 28) return lm.isLocationEnabled();
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    private void stopScan() {
        main.removeCallbacks(scanTimeout);
        if (scanning && scanner != null) { try { scanner.stopScan(scanCallback); } catch (IllegalStateException ignored) { /* Bluetooth coupé */ } }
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
                synchronized (gattOps) { gattOps.clear(); gattBusy = false; }
                g.close();
                if (gatt == g) gatt = null;
                status(failure != null ? failure : "Déconnectée", false);   // V-7 : la cause reste affichée
                failure = null;
            }
        }

        @Override public void onServicesDiscovered(BluetoothGatt g, int st) {
            BluetoothGattService s = st == BluetoothGatt.GATT_SUCCESS ? g.getService(BleConfig.SERVICE) : null;
            BluetoothGattCharacteristic measure = s == null ? null : s.getCharacteristic(BleConfig.CHAR_MEASURE);
            BluetoothGattCharacteristic command = s == null ? null : s.getCharacteristic(BleConfig.CHAR_COMMAND);
            if (measure == null || command == null) {
                // la connexion est refermée, sinon la carte reste attachée à un client inutile
                failure = s == null ? "Service CMOS absent : vérifiez le firmware" : "Caractéristiques CMOS absentes : vérifiez le firmware";
                status(failure, false);
                g.disconnect();
                return;
            }
            commandChar = command;
            g.setCharacteristicNotification(measure, true);
            BluetoothGattDescriptor cccd = measure.getDescriptor(BleConfig.CCCD);
            if (cccd != null) enqueue(() -> {
                if (Build.VERSION.SDK_INT >= 33) return g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == 0;
                return writeDescriptorLegacy(g, cccd);
            });
            enqueue(() -> writeNow("GET"));   // l'état (INFO,…) arrive tout de suite
            status("Connectée à la maquette", true);
        }

        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int st) { next(); }
        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int st) { next(); }

        @SuppressWarnings("deprecation")
        private boolean writeDescriptorLegacy(BluetoothGatt g, BluetoothGattDescriptor d) {
            d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            return g.writeDescriptor(d);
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
        String line = new String(value, StandardCharsets.UTF_8).trim();
        main.post(() -> listener.onLine(line));
    }

    /** Opération GATT : renvoie true si Android l'a acceptée (sa fin est signalée par un rappel). */
    private interface GattOp { boolean start(); }

    private void enqueue(GattOp op) {
        synchronized (gattOps) { gattOps.add(() -> { if (!op.start()) next(); }); }
        main.post(this::drive);
    }

    private void drive() {
        Runnable r;
        synchronized (gattOps) {
            if (gattBusy || gattOps.isEmpty()) return;
            gattBusy = true; r = gattOps.poll();
        }
        r.run();
    }

    private void next() {
        synchronized (gattOps) { gattBusy = false; }
        main.post(this::drive);
    }

    /** Envoie une commande (SET,HIGH / SET,LOW / SET,POT / SET,SWEEP / SET,V,<mV> / MODE,… / GET), dans l'ordre, sans en perdre. */
    public void send(String command) {
        if (gatt == null || commandChar == null) return;
        enqueue(() -> writeNow(command));
    }

    private boolean writeNow(String command) {
        BluetoothGatt g = gatt; BluetoothGattCharacteristic c = commandChar;
        if (g == null || c == null) return false;
        byte[] data = command.getBytes(StandardCharsets.US_ASCII);
        if (Build.VERSION.SDK_INT >= 33) return g.writeCharacteristic(c, data, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == 0;
        return writeLegacy(g, c, data);
    }

    @SuppressWarnings("deprecation")
    private boolean writeLegacy(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] data) {
        c.setValue(data);
        c.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        return g.writeCharacteristic(c);
    }

    public void disconnect() {
        stopScan();
        BluetoothGatt g = gatt;
        if (g != null) g.disconnect();
    }
}
