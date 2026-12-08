package fr.isen.cmos;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Application téléphone du projet "CMOS Inverter Simulator & Scale Model".
 * Mode simulation (sans carte) et mode maquette (Bluetooth LE avec la NUCLEO-WB55RG).
 */
public final class MainActivity extends Activity implements BleClient.Listener {
    private static final int REQ_PERMS = 1;

    private final CmosModel model = new CmosModel();
    private CmosModel.State state;
    private BleClient ble;
    private boolean connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable sweep;
    private final StringBuilder logText = new StringBuilder();

    private TextView status, vinLabel, values, regN, regP, log;
    private SeekBar vinSeek;
    private Button btnConnect, btnLevel, btnSweep, btnPot, btnTheory, btnClear, btnBoardMode;
    private boolean boardSim = true;
    private String lastInfo = "";
    private InverterView inverter;
    private CurveView curve;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        vinLabel = findViewById(R.id.vinLabel);
        values = findViewById(R.id.values);
        regN = findViewById(R.id.regN);
        regP = findViewById(R.id.regP);
        log = findViewById(R.id.log);
        vinSeek = findViewById(R.id.vinSeek);
        btnConnect = findViewById(R.id.btnConnect);
        btnLevel = findViewById(R.id.btnLevel);
        btnSweep = findViewById(R.id.btnSweep);
        btnPot = findViewById(R.id.btnPot);
        btnTheory = findViewById(R.id.btnTheory);
        btnClear = findViewById(R.id.btnClear);
        btnBoardMode = findViewById(R.id.btnBoardMode);
        inverter = findViewById(R.id.inverter);
        curve = findViewById(R.id.curve);

        ble = new BleClient(this, this);
        vinSeek.setMax((int) Math.round(model.vdd * 1000));
        vinSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean fromUser) { if (fromUser && !connected) { stopSweep(); setVin(v / 1000.0, Double.NaN); } }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { if (connected) ble.send("SET,V," + s.getProgress()); }
        });
        btnLevel.setOnClickListener(v -> {
            boolean high = state.vin <= model.vdd / 2;
            if (connected) ble.send(high ? "SET,HIGH" : "SET,LOW");
            else { stopSweep(); setVin(high ? model.vdd : 0, Double.NaN); }
        });
        btnPot.setOnClickListener(v -> { if (connected) ble.send("SET,POT"); else Toast.makeText(this, "Disponible une fois la maquette connectée", Toast.LENGTH_SHORT).show(); });
        btnSweep.setOnClickListener(v -> {
            if (connected) { ble.send("SET,SWEEP"); return; }
            if (sweep != null) stopSweep(); else startSweep();
        });
        btnTheory.setOnClickListener(v -> {
            curve.setShowTheory(!curve.isShowingTheory());
            btnTheory.setText(curve.isShowingTheory() ? "Théorie : oui" : "Théorie : non");
        });
        btnClear.setOnClickListener(v -> curve.clearTrace());
        btnBoardMode.setOnClickListener(v -> {
            if (connected) ble.send(boardSim ? "MODE,MES" : "MODE,SIM");
            else Toast.makeText(this, "Disponible une fois la maquette connectée", Toast.LENGTH_SHORT).show();
        });
        btnConnect.setOnClickListener(v -> {
            if (connected) { ble.disconnect(); return; }
            if (hasBlePermissions()) ble.connect(); else requestBlePermissions();
        });
        setVin(0, Double.NaN);
    }

    // ---------- état ----------
    private void setVin(double vin, double measuredVout) {
        state = model.solve(vin);
        double shown = Double.isNaN(measuredVout) ? state.vout : measuredVout;
        curve.addPoint(state.vin, shown);
        vinLabel.setText(String.format(Locale.FRANCE, "Vin = %.2f V", state.vin));
        if (!vinSeek.isPressed()) vinSeek.setProgress((int) Math.round(state.vin * 1000));
        values.setText(String.format(Locale.FRANCE,
                "Vout = %.2f V\nId   = %.1f µA\nVM   = %.2f V (basculement)\nVGS (NMOS) = %.2f V   VSG (PMOS) = %.2f V",
                shown, state.id * 1e6, model.switchingPoint(), state.vgs, state.vsg));
        regN.setText("NMOS : " + state.regN.label);
        regN.setBackgroundColor(InverterView.regionColor(state.regN));
        regP.setText("PMOS : " + state.regP.label);
        regP.setBackgroundColor(InverterView.regionColor(state.regP));
        btnLevel.setText(state.vin > model.vdd / 2 ? "Niveau BAS" : "Niveau HAUT");
        inverter.setState(model, state);
        curve.setState(model, state);
    }

    private void startSweep() {
        final double[] dir = { 1 };
        sweep = new Runnable() {
            @Override public void run() {
                double v = state.vin + dir[0] * model.vdd / 120;
                if (v >= model.vdd || v <= 0) dir[0] = -dir[0];
                setVin(v, Double.NaN);
                handler.postDelayed(this, 40);
            }
        };
        handler.post(sweep);
        btnSweep.setText("Arrêter");
    }

    private void stopSweep() {
        if (sweep != null) { handler.removeCallbacks(sweep); sweep = null; btnSweep.setText("Balayage"); }
    }

    // ---------- Bluetooth ----------
    @Override public void onStatus(String text, boolean isConnected) {
        connected = isConnected;
        status.setText(text);
        btnConnect.setText(isConnected ? "Déconnecter" : "Connecter la maquette");
        if (isConnected) stopSweep();
        appendLog(text);
    }

    @Override public void onLine(String line) {
        double[] m = CmosModel.parse(line);
        if (m == null) {
            if (line.startsWith("INFO,")) {
                String[] f = line.trim().split(",");
                if (f.length >= 3) {
                    boardSim = f[1].equals("SIM");
                    btnBoardMode.setText(boardSim ? "Carte : calcul" : "Carte : mesure");
                    status.setText("Maquette connectée · " + (boardSim ? "simulation" : "mesure") + " · " + f[2].toLowerCase(Locale.FRANCE));
                }
                if (line.equals(lastInfo)) return;
                lastInfo = line;
            }
            appendLog(line);
            return;
        }
        setVin(m[0], m[1]);
    }

    private void appendLog(String s) {
        List<String> lines = new ArrayList<>();
        for (String l : (logText + s).split("\n")) lines.add(l);
        int from = Math.max(0, lines.size() - 6);
        logText.setLength(0);
        for (int i = from; i < lines.size(); i++) logText.append(lines.get(i)).append('\n');
        log.setText(logText.toString());
    }

    private String[] blePermissions() {
        if (Build.VERSION.SDK_INT >= 31) return new String[] { Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT };
        return new String[] { Manifest.permission.ACCESS_FINE_LOCATION };
    }

    private boolean hasBlePermissions() {
        if (Build.VERSION.SDK_INT < 23) return true;
        for (String p : blePermissions()) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    private void requestBlePermissions() { if (Build.VERSION.SDK_INT >= 23) requestPermissions(blePermissions(), REQ_PERMS); }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_PERMS && hasBlePermissions()) ble.connect();
        else Toast.makeText(this, "Autorisation Bluetooth refusée", Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() { stopSweep(); ble.disconnect(); super.onDestroy(); }
}
