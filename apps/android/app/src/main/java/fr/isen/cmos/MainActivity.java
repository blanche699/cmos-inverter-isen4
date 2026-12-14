package fr.isen.cmos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Application téléphone du projet "CMOS Inverter Simulator & Scale Model".
 * Mode simulation (sans carte) et mode maquette (Bluetooth LE avec la NUCLEO-WB55RG).
 *
 * v0.4 (14/12/2026, KAN-84) : rattrape l'application PC (ANO-06) – modèle partagé, porteurs immobiles quand le
 * courant est nul, pincement, graduations rondes, paramètres du modèle (Vth, kn, kp, C_L), mode charge / décharge
 * avec temps de propagation, export CSV ; virgule décimale partout (ANO-15) ; boutons sur deux colonnes (ANO-14) ;
 * état conservé si Android ferme l'application en arrière-plan.
 */
public final class MainActivity extends Activity implements BleClient.Listener {
    private static final int REQ_PERMS = 1, REQ_CSV = 2;
    private static final long FRAME_MS = 30;

    private final CmosModel model = new CmosModel();
    private CmosModel.State state;
    private BleClient ble;
    private boolean connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable sweep;
    private final StringBuilder logText = new StringBuilder();

    private TextView status, vinLabel, values, regN, regP, log;
    private SeekBar vinSeek;
    private Button btnConnect, btnLevel, btnSweep, btnPot, btnTheory, btnClear, btnBoardMode, btnParams, btnTransient, btnCsv;
    private boolean boardSim = true, boardSweeping = false;
    private double vmCache = Double.NaN;
    private String lastInfo = "";
    private InverterView inverter;
    private CurveView curve;
    private double shownVout = Double.NaN;

    // ---- mode charge / décharge (même calcul que le PC) ----
    private boolean transientMode;
    private double tNs, tpNs = Double.NaN, windowNs = 1;
    private boolean stepping;
    private final List<double[]> trace = new ArrayList<>();   // {t_ns, vout, iN, iP}
    private final Runnable tick = new Runnable() {
        @Override public void run() { integrate(FRAME_MS / 1000.0); if (transientMode) handler.postDelayed(this, FRAME_MS); }
    };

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
        btnParams = findViewById(R.id.btnParams);
        btnTransient = findViewById(R.id.btnTransient);
        btnCsv = findViewById(R.id.btnCsv);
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
            if (connected) { ble.send(boardSweeping ? "SET,V," + Math.round(state.vin * 1000) : "SET,SWEEP"); return; }   // NEW-16
            if (sweep != null) stopSweep(); else startSweep();
        });
        btnTheory.setOnClickListener(v -> { curve.setShowTheory(!curve.isShowingTheory()); updateButtons(); });
        btnClear.setOnClickListener(v -> {
            curve.clearTrace();
            if (transientMode) { trace.clear(); tpNs = Double.NaN; stepping = false; refresh(); }   // V-6
        });
        btnBoardMode.setOnClickListener(v -> {
            if (connected) ble.send(boardSim ? "MODE,MES" : "MODE,SIM");
            else Toast.makeText(this, "Disponible une fois la maquette connectée", Toast.LENGTH_SHORT).show();
        });
        btnConnect.setOnClickListener(v -> {
            if (connected) { ble.disconnect(); return; }
            if (hasBlePermissions()) ble.connect(); else requestBlePermissions();
        });
        btnParams.setOnClickListener(v -> showParamsDialog());
        btnTransient.setOnClickListener(v -> setTransient(!transientMode));
        btnCsv.setOnClickListener(v -> exportCsv());

        double vin0 = 0;
        if (b != null) {   // AND-08 : Android a pu fermer l'application en arrière-plan
            model.vtn = model.vtp = b.getDouble("vth", model.vtn);
            model.kn = b.getDouble("kn", model.kn);
            model.kp = b.getDouble("kp", model.kp);
            model.cl = b.getDouble("cl", model.cl);
            curve.setShowTheory(b.getBoolean("theory", false));
            vin0 = b.getDouble("vin", 0);
        }
        setVin(vin0, Double.NaN);
        if (b != null && b.getBoolean("transient", false)) setTransient(true);
        updateButtons();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putDouble("vin", state.vin);
        out.putDouble("vth", model.vtn); out.putDouble("kn", model.kn); out.putDouble("kp", model.kp); out.putDouble("cl", model.cl);
        out.putBoolean("theory", curve.isShowingTheory());
        out.putBoolean("transient", transientMode);
    }

    // ---------- état ----------
    private void setVin(double vin, double measuredVout) {
        double old = state == null ? vin : state.vin;
        if (transientMode && state != null) {
            // la sortie ne saute pas : elle évolue dans le temps (voir integrate)
            state = model.at(vin, state.vout);
            if (Math.abs(state.vin - old) > model.vdd / 4) startTransition();
        } else {
            state = model.solve(vin);
            curve.addPoint(state.vin, Double.isNaN(measuredVout) ? state.vout : measuredVout);
        }
        shownVout = measuredVout;
        if (!vinSeek.isPressed()) vinSeek.setProgress((int) Math.round(state.vin * 1000));
        refresh();
    }

    /** ANO-15 : tous les nombres avec la virgule décimale (Locale.FRANCE) ; AM-01 : tensions au millivolt. */
    private void refresh() {
        double shown = transientMode || Double.isNaN(shownVout) ? state.vout : shownVout;
        vinLabel.setText(String.format(Locale.FRANCE, "Vin = %.3f V", state.vin));
        String current = transientMode
                ? String.format(Locale.FRANCE, "I NMOS = %.1f µA   I PMOS = %.1f µA", state.idN * 1e6, state.idP * 1e6)
                : String.format(Locale.FRANCE, "Id   = %.1f µA", state.id * 1e6);
        String tp = transientMode ? "\ntp (50 %) = " + (Double.isNaN(tpNs) ? "–" : String.format(Locale.FRANCE, "%.3f ns", tpNs)) : "";
        values.setText(String.format(Locale.FRANCE,
                "Vout = %.3f V\n%s\nVM   = %.3f V (basculement)\nVGS (NMOS) = %.2f V   VSG (PMOS) = %.2f V%s",
                shown, current, vm(), state.vgs, state.vsg, tp));
        regN.setText("NMOS : " + state.regN.label);
        regN.setBackgroundColor(InverterView.regionColor(state.regN));
        regP.setText("PMOS : " + state.regP.label);
        regP.setBackgroundColor(InverterView.regionColor(state.regP));
        btnLevel.setText(state.vin > model.vdd / 2 ? "Niveau BAS" : "Niveau HAUT");
        inverter.setState(model, state, transientMode);
        curve.setState(model, state);
        if (transientMode) curve.setTransient(trace, windowNs, tpNs);
    }

    /** VM mis en cache (NEW-17) : recalculé seulement quand les paramètres changent. */
    private double vm() { if (Double.isNaN(vmCache)) vmCache = model.switchingPoint(); return vmCache; }

    private void updateButtons() {
        btnTheory.setText(curve.isShowingTheory() ? "Théorie : oui" : "Théorie : non");
        btnTransient.setText(transientMode ? "Charge / décharge : oui" : "Charge / décharge : non");
        btnSweep.setEnabled(!transientMode || connected);
        vinSeek.setEnabled(!transientMode || connected);   // V-6 : en charge / décharge, Vin bascule avec « Niveau HAUT / BAS »
    }

    private void startSweep() {
        if (transientMode) return;
        final double[] dir = { 1 };
        sweep = new Runnable() {
            @Override public void run() {
                double v = state.vin + dir[0] * model.vdd / 150;   // même pas que le PC (22 mV toutes les 40 ms)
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

    // ---------- charge / décharge de la capacité de sortie ----------
    /** Ralenti : une transition de ~3 constantes de temps dure environ 3,5 s à l'écran (comme sur PC). */
    private double nsPerSecond() { return model.tau() * 1e9 / 1.2; }

    private void setTransient(boolean on) {
        stopSweep();
        transientMode = on;
        trace.clear(); tNs = 0; tpNs = Double.NaN; stepping = false; windowNs = 4.5 * model.tau() * 1e9;
        handler.removeCallbacks(tick);
        if (on) {
            handler.postDelayed(tick, FRAME_MS);
            Toast.makeText(this, String.format(Locale.FRANCE, "Ralenti : 1 s à l'écran = %.3f ns. Appuyez sur « Niveau HAUT / BAS ».", nsPerSecond()), Toast.LENGTH_LONG).show();
        } else {
            state = model.solve(state.vin);
            curve.setTransient(null, 1, Double.NaN);
        }
        updateButtons();
        refresh();
    }

    private void startTransition() {
        trace.clear(); tNs = 0; tpNs = Double.NaN; stepping = true;
        windowNs = 4.5 * model.tau() * 1e9;
        trace.add(new double[] { 0, state.vout, state.idN, state.idP });
    }

    /** dVout/dt = (I_PMOS − I_NMOS) / C_L, intégré en 200 sous-pas par image. */
    private void integrate(double realDt) {
        double simDt = realDt * nsPerSecond() * 1e-9;
        int n = 200; double h = simDt / n, v = state.vout, vin = state.vin;
        for (int i = 0; i < n; i++) v = Math.max(0, Math.min(model.vdd, v + h * model.dVoutDt(vin, v)));
        double before = state.vout, t0 = tNs;
        state = model.at(vin, v);
        tNs += simDt * 1e9;
        double half = model.vdd / 2;
        if (stepping && Double.isNaN(tpNs) && (before - half) * (v - half) <= 0 && before != v)
            tpNs = t0 + (tNs - t0) * (before - half) / (before - v);   // passage à Vdd/2 interpolé
        if (stepping && tNs <= windowNs) trace.add(new double[] { tNs, state.vout, state.idN, state.idP });
        refresh();
    }

    // ---------- paramètres du modèle ----------
    private void showParamsDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        EditText vth = field(box, "Vth (V) – 0,2 à 1,5", model.vtn);
        EditText kn = field(box, "kn (µA/V²) – 20 à 1000", model.kn * 1e6);
        EditText kp = field(box, "kp (µA/V²) – 20 à 1000", model.kp * 1e6);
        EditText cl = field(box, "C_L (fF) – 10 à 1000", model.cl * 1e15);
        new AlertDialog.Builder(this)
                .setTitle("Paramètres du modèle")
                .setView(box)
                .setPositiveButton("Appliquer", (d, w) -> {
                    // même plages que l'application PC ; une valeur hors plage est refusée et l'ancienne est gardée (PC-17)
                    double nVth = read(vth, 0.2, 1.5, model.vtn), nKn = read(kn, 20, 1000, model.kn * 1e6),
                            nKp = read(kp, 20, 1000, model.kp * 1e6), nCl = read(cl, 10, 1000, model.cl * 1e15);
                    boolean refused = nVth != parse(vth) || nKn != parse(kn) || nKp != parse(kp) || nCl != parse(cl);
                    model.vtn = model.vtp = nVth; model.kn = nKn * 1e-6; model.kp = nKp * 1e-6; model.cl = nCl * 1e-15; vmCache = Double.NaN;
                    if (!connected) curve.clearTrace();   // nouveaux paramètres : on retrace la courbe
                    if (transientMode) setTransient(true); else setVin(state.vin, Double.NaN);
                    if (refused) Toast.makeText(this, "Valeur hors plage refusée : l'ancienne valeur est gardée", Toast.LENGTH_LONG).show();
                })
                .setNeutralButton("Par défaut", (d, w) -> {
                    model.vtn = model.vtp = 0.7; model.kn = model.kp = 200e-6; model.cl = 100e-15; vmCache = Double.NaN;
                    if (!connected) curve.clearTrace();
                    if (transientMode) setTransient(true); else setVin(state.vin, Double.NaN);
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private EditText field(LinearLayout box, String label, double value) {
        TextView t = new TextView(this); t.setText(label); box.addView(t);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(String.format(Locale.FRANCE, "%.6g", value).replaceAll("(,\\d*?)0+$", "$1").replaceAll(",$", ""));
        box.addView(e);
        return e;
    }

    /** Accepte la virgule ou le point. NaN si le texte n'est pas un nombre. */
    private static double parse(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim().replace(',', '.')); }
        catch (NumberFormatException ex) { return Double.NaN; }
    }

    private static double read(EditText e, double min, double max, double old) {
        double v = parse(e);
        return Double.isNaN(v) || v < min || v > max ? old : v;
    }

    // ---------- export CSV (même format que le PC : point-virgule, virgule décimale, décimales fixes) ----------
    private void exportCsv() {
        boolean tr = transientMode && trace.size() > 1;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_TITLE, tr ? "charge_decharge_cmos.csv" : "courbe_modele_cmos.csv");
        try { startActivityForResult(i, REQ_CSV); }
        catch (Exception ex) { Toast.makeText(this, "Aucune application pour enregistrer le fichier", Toast.LENGTH_LONG).show(); }
    }

    static String num(double d, int decimals) {
        String s = String.format(Locale.FRANCE, "%." + decimals + "f", d + 0.0);
        return s.matches("-0,0*") ? s.substring(1) : s;
    }

    private String csvContent() {
        StringBuilder sb = new StringBuilder("﻿");
        if (transientMode && trace.size() > 1) {
            sb.append("t_ns;vout_V;i_NMOS_uA;i_PMOS_uA\n");
            for (double[] q : trace) sb.append(num(q[0], 5)).append(';').append(num(q[1], 5)).append(';')
                    .append(num(q[2] * 1e6, 3)).append(';').append(num(q[3] * 1e6, 3)).append('\n');
        } else {
            sb.append("horodatage;vin_V;vout_modele_V;id_uA;vout_mesure_V;regime_NMOS;regime_PMOS\n");
            for (int k = 0; k <= 200; k++) {
                CmosModel.State s = model.solve(model.vdd * k / 200);
                sb.append(';').append(num(s.vin, 4)).append(';').append(num(s.vout, 4)).append(';')
                        .append(num(s.id * 1e6, 3)).append(";;").append(s.regN.label).append(';').append(s.regP.label).append('\n');
            }
        }
        return sb.toString();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_CSV || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os == null) throw new java.io.IOException("fichier inaccessible");
            os.write(csvContent().getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this, "CSV enregistré", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) {
            new AlertDialog.Builder(this).setTitle("Export CSV impossible").setMessage(String.valueOf(ex.getMessage()))
                    .setPositiveButton("OK", null).show();
        }
    }

    // ---------- Bluetooth ----------
    @Override public void onStatus(String text, boolean isConnected) {
        connected = isConnected;
        status.setText(text);
        btnConnect.setText(isConnected ? "Déconnecter" : "Connecter la maquette");
        if (isConnected) { stopSweep(); if (transientMode) setTransient(false); }
        else { boardSweeping = false; btnSweep.setText(sweep != null ? "Arrêter" : "Balayage"); }
        updateButtons();
        appendLog(text);
    }

    @Override public void onLine(String line) {
        double[] m = CmosModel.parse(line);   // NEW-02 : une ligne invalide ("CMOS,,,") ne fait plus planter l'appli
        if (m == null) {
            if (CmosModel.isMalformedMeasure(line)) { appendLog("Ligne ignorée : " + line); return; }
            if (line.startsWith("INFO,")) {
                String[] f = line.trim().split(",");
                if (f.length >= 3) {
                    boardSim = f[1].equals("SIM");
                    btnBoardMode.setText(boardSim ? "Carte : calcul" : "Carte : mesure");
                    status.setText("Maquette connectée · " + (boardSim ? "simulation" : "mesure") + " · " + f[2].toLowerCase(Locale.FRANCE));
                    boardSweeping = f[2].equals("SWEEP");
                    btnSweep.setText(boardSweeping ? "Arrêter" : "Balayage");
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
        if (req != REQ_PERMS) return;
        if (hasBlePermissions()) ble.connect();
        else Toast.makeText(this, "Autorisation Bluetooth refusée", Toast.LENGTH_LONG).show();
    }

    /** NEW-15 : le balayage et l'animation ne tournent pas en arrière-plan. */
    @Override protected void onPause() { stopSweep(); handler.removeCallbacks(tick); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if (transientMode) { handler.removeCallbacks(tick); handler.postDelayed(tick, FRAME_MS); } }

    @Override protected void onDestroy() { stopSweep(); handler.removeCallbacks(tick); ble.disconnect(); super.onDestroy(); }
}
