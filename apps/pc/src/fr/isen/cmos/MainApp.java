package fr.isen.cmos;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application PC du projet "CMOS Inverter Simulator & Scale Model" (ISEN4).
 *
 * Version corrigée (30/11/2026) :
 *  - les porteurs ne bougent que s'il y a du courant (plus de déplacement à Id = 0) ;
 *  - pincement du canal côté drain en saturation ;
 *  - bouton « Potentiomètre » (commande SET,POT) en mode carte ;
 *  - envoi des commandes en arrière-plan (la fenêtre ne peut plus se figer) ;
 *  - graduations rondes, légende de la jauge au-dessus des grilles ;
 *  - paramètres du modèle réglables (Vth, kn, kp, C_L) ;
 *  - mode « charge / décharge » : la capacité de sortie se charge par le PMOS et se décharge par le NMOS.
 *
 * Fusion v0.3 (08/12/2026) : tracé en direct de Vout = f(Vin), théorie à la demande, commandes carte
 * SET,V / SET,SWEEP / MODE,SIM|MES et lecture des lignes INFO (synchronisation PC, téléphone, écran).
 *
 * v0.4 (14/12/2026, KAN-84) : corrections du rapport de tests v0.3 de Louis (ANO-01 à ANO-13, AM-01),
 * voir LISEZMOI_CORRECTIONS.md.
 */
public final class MainApp extends JFrame {
    static final Color NMOS = new Color(0x2F6FDF), PMOS = new Color(0xD6453D), CHANNEL = new Color(0xF4D35E),
            OFF = new Color(0x8A93A3), LIN = new Color(0xE0A100), SAT = new Color(0x1F9D5A), ACCENT = new Color(0x2A5BD7),
            INK = new Color(0x1D2633);
    // NEW-09 : virgule décimale partout (écran, graduations et CSV), quelle que soit la langue de Windows
    static final java.text.DecimalFormatSymbols FR = java.text.DecimalFormatSymbols.getInstance(Locale.FRANCE);
    static final DecimalFormat F2 = new DecimalFormat("0.00", FR), F1 = new DecimalFormat("0.0", FR), F3 = new DecimalFormat("0.000", FR);

    final CmosModel model = new CmosModel();
    CmosModel.State state = model.solve(0);
    /** Tracé Vout = f(Vin) : Vout par tranche de 20 mV de Vin, rempli au fil des mesures (ou de la simulation). */
    final TreeMap<Integer, Double> vtrace = new TreeMap<>();
    double shownVout = Double.NaN;   // Vout mesuré par la carte (sinon : modèle)
    final JCheckBox theoryBox = new JCheckBox("Afficher la courbe théorique", false);
    final JButton clearBtn = new JButton("Effacer le tracé");
    final JComboBox<String> boardMode = new JComboBox<>(new String[] { "Vout calculé (sans transistor)", "Vout mesuré (maquette, A1)" });
    boolean boardModeUpdating = false, sliderSync = false, boardSweeping = false;
    String lastInfo = "";
    final List<String> recording = new ArrayList<>();
    boolean recordingOn = false;
    SerialLink link;
    Timer sweepTimer;
    final ExecutorService sender = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "serial-send"); t.setDaemon(true); return t; });

    // ---- mode charge / décharge ----
    boolean transientMode = false;
    double tNs = 0, tpNs = Double.NaN, stepTarget = Double.NaN, windowNs = 1;
    final List<double[]> trace = new ArrayList<>();   // {t_ns, vout, iN, iP}

    final JSlider vinSlider = new JSlider(0, 3300, 0);
    final JLabel vinLbl = big("0.000 V"), voutLbl = big("3.300 V"), idLbl = val(""), vmLbl = val(""), srcLbl = val("Modèle"),
            tpLbl = val("–"), slowLbl = new JLabel("");
    final JLabel regN = pill(), regP = pill(), vgsLbl = val(""), vdsLbl = val(""), vsgLbl = val(""), vsdLbl = val("");
    final JButton levelBtn = new JButton("Niveau HAUT"), sweepBtn = new JButton("Balayage auto"), potBtn = new JButton("Potentiomètre");
    final JCheckBox transientBox = new JCheckBox("Charge / décharge de la capacité de sortie");
    final JSpinner vthSp = spinner(0.7, 0.2, 1.5, 0.05), knSp = spinner(200, 20, 1000, 10), kpSp = spinner(200, 20, 1000, 10),
            clSp = spinner(100, 10, 1000, 10);
    final JComboBox<String> modeBox = new JComboBox<>(new String[] { "Simulation", "Carte STM32 (port série / pont Bluetooth)" });
    final JTextField portField = new JTextField(SerialLink.isWindows() ? "COM3" : "/dev/ttyACM0", 10);
    final JButton connectBtn = new JButton("Connecter");
    final JTextArea log = new JTextArea(6, 30);
    final JButton recBtn = new JButton("Enregistrer"), csvBtn = new JButton("Exporter CSV");
    final CutPanel cut = new CutPanel();
    final CurvePanel curve = new CurvePanel();
    TitledBorder curveBorder;

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new MainApp().setVisible(true));
    }

    MainApp() {
        super("CMOS Inverter Simulator & Scale Model – Application PC");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // ANO-12 : tient sur les écrans de 768 px de haut (vidéoprojecteurs, portables 1366 × 768 et 1024 × 768)
        setMinimumSize(new Dimension(MIN_W, MIN_H));

        // ANO-03 : la coupe (très large, peu haute) prend moins de hauteur que les courbes
        JPanel left = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0; gc.fill = GridBagConstraints.BOTH; gc.weightx = 1;
        gc.gridy = 0; gc.weighty = 0.42; left.add(box("Coupe de l'inverseur CMOS planaire", cut), gc);
        JPanel cb = box("Tracé Vout = f(Vin) : jaune = points tracés · bleu / vert = théorie (Vout, Id)", curve); curveBorder = (TitledBorder) cb.getBorder();
        gc.gridy = 1; gc.weighty = 0.58; gc.insets = new Insets(10, 0, 0, 0); left.add(cb, gc);

        JPanel right = new TrackingPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        // ANO-05 : les mesures et les boutons d'export juste sous la commande de Vin, toujours visibles
        right.add(modePanel());
        right.add(vinPanel());
        right.add(measuresPanel());
        right.add(paramsPanel());          // visibles sans défiler en 1366 × 768 (PC-14 à PC-17)
        right.add(transistorsPanel());     // l'état des transistors est aussi affiché sur la coupe
        right.add(logPanel());

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        root.add(left, BorderLayout.CENTER);
        JScrollPane rs = new JScrollPane(right);
        rs.setBorder(null);
        rs.setPreferredSize(new Dimension(narrowScreen() ? 400 : 450, 640));   // ANO-03 : plus de place pour la coupe en 1024 px
        rs.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rs.getVerticalScrollBar().setUnitIncrement(16);
        root.add(rs, BorderLayout.EAST);
        setContentPane(root);
        pack();
        fitToScreen();
        setLocationRelativeTo(null);

        vinSlider.addChangeListener(e -> {
            if (sliderSync) return;
            if (link == null) { stopSweep(); setVin(vinSlider.getValue() / 1000.0, Double.NaN); }
            else if (!vinSlider.getValueIsAdjusting() && Math.abs(vinSlider.getValue() - state.vin * 1000) > 25) send("SET,V," + vinSlider.getValue());
        });
        levelBtn.addActionListener(e -> {
            double target = state.vin > model.vdd / 2 ? 0 : model.vdd;
            if (link != null) { send(target > 0 ? "SET,HIGH" : "SET,LOW"); return; }
            stopSweep(); setVin(target, Double.NaN);
        });
        potBtn.addActionListener(e -> { if (link != null) send("SET,POT"); });
        sweepBtn.addActionListener(e -> {
            if (link == null) { toggleSweep(); return; }
            // NEW-16 : avec la carte aussi, le même bouton lance et arrête le balayage
            if (boardSweeping) send("SET,V," + Math.round(state.vin * 1000)); else send("SET,SWEEP");
        });
        theoryBox.addActionListener(e -> curve.repaint());
        clearBtn.addActionListener(e -> { vtrace.clear(); if (transientMode) { trace.clear(); tpNs = Double.NaN; stepTarget = Double.NaN; } curve.repaint(); });
        boardMode.addActionListener(e -> { if (link != null && !boardModeUpdating) send(boardMode.getSelectedIndex() == 0 ? "MODE,SIM" : "MODE,MES"); });
        connectBtn.addActionListener(e -> toggleConnection());
        modeBox.addActionListener(e -> updateMode());
        transientBox.addActionListener(e -> setTransient(transientBox.isSelected()));
        for (JSpinner sp : new JSpinner[] { vthSp, knSp, kpSp, clSp }) sp.addChangeListener(e -> applyParams());
        recBtn.addActionListener(e -> { recordingOn = !recordingOn; if (recordingOn) recording.clear();
            recBtn.setText(recordingOn ? "Arrêter (" + recording.size() + ")" : "Enregistrer"); });
        csvBtn.addActionListener(e -> exportCsv());
        new Timer(30, e -> tick(0.030)).start();
        updateMode();
        applyParams();
        setVin(0, Double.NaN);
    }

    static final int MIN_W = 1000, MIN_H = 680, MAX_RECORDING = 72_000, MAX_LOG_CHARS = 20_000;
    /** Courant net en dessous duquel la capacité de sortie est « stable » (ANO-02). */
    static final double STABLE_CURRENT = 0.1e-6;

    static boolean narrowScreen() {
        try { return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().width < 1200; }
        catch (HeadlessException e) { return false; }
    }

    /** ANO-12 : la fenêtre ne dépasse jamais la zone utile de l'écran (barre des tâches exclue). */
    void fitToScreen() {
        Rectangle scr;
        try { scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds(); }
        catch (HeadlessException e) { return; }
        int w = Math.max(MIN_W, Math.min(getWidth(), scr.width)), h = Math.max(MIN_H, Math.min(getHeight(), scr.height));
        setSize(w, h);
        if (getWidth() >= scr.width || getHeight() >= scr.height) setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
    }

    /** VM mis en cache (NEW-17) : recalculé seulement quand les paramètres changent. */
    double vmCache = Double.NaN;
    double vm() { if (Double.isNaN(vmCache)) vmCache = model.switchingPoint(); return vmCache; }

    // ---------- état ----------
    void setVin(double vin, double measuredVout) {
        double old = state.vin;
        if (transientMode) {
            // la sortie ne saute pas : elle évolue dans le temps (voir tick)
            state = model.at(vin, state.vout);
            if (Math.abs(state.vin - old) > model.vdd / 4) startTransition();
        } else {
            state = model.solve(vin);
        }
        shownVout = measuredVout;
        if (!transientMode) vtrace.put((int) Math.round(state.vin * 1000 / 20), Double.isNaN(measuredVout) ? state.vout : measuredVout);
        if (recordingOn && recording.size() >= MAX_RECORDING) {   // NEW-17 : 10 Hz pendant 2 h au maximum
            recordingOn = false; logLine("Enregistrement arrêté : " + MAX_RECORDING + " mesures atteintes");
            recBtn.setText("Enregistrer (" + recording.size() + ")");
        }
        if (recordingOn) {
            recording.add(LocalDateTime.now().format(STAMP) + ";" + num(state.vin, 4) + ";" + num(state.vout, 4) + ";" + num(state.id * 1e6, 3) + ";"
                    + (Double.isNaN(measuredVout) ? "" : num(measuredVout, 4)) + ";" + state.regN.label + ";" + state.regP.label);
            recBtn.setText("Arrêter (" + recording.size() + ")");
        }
        if (!vinSlider.getValueIsAdjusting() && vinSlider.getValue() != (int) Math.round(state.vin * 1000)) { sliderSync = true; vinSlider.setValue((int) Math.round(state.vin * 1000)); sliderSync = false; }
        refreshLabels();
    }

    void refreshLabels() {
        // AM-01 : Vin et Vout au millivolt (près de VM, 4 mV sur Vin déplacent Vout de 0,18 V)
        vinLbl.setText(F3.format(state.vin) + " V");
        voutLbl.setText(F3.format(!transientMode && !Double.isNaN(shownVout) ? shownVout : state.vout) + " V");
        if (transientMode) idLbl.setText("N " + F1.format(state.idN * 1e6) + " · P " + F1.format(state.idP * 1e6) + " µA");
        else idLbl.setText(F1.format(state.id * 1e6) + " µA");
        vmLbl.setText(F3.format(vm()) + " V");
        tpLbl.setText(transientMode ? (Double.isNaN(tpNs) ? "–" : F3.format(tpNs) + " ns") : "–");
        vgsLbl.setText(F2.format(state.vgs) + " V"); vdsLbl.setText(F2.format(state.vds) + " V");
        vsgLbl.setText(F2.format(state.vsg) + " V"); vsdLbl.setText(F2.format(state.vsd) + " V");
        style(regN, state.regN); style(regP, state.regP);
        levelBtn.setText(state.vin > model.vdd / 2 ? "Niveau BAS" : "Niveau HAUT");
        cut.repaint(); curve.repaint();
    }

    /** ANO-09 : un seul format d'horodatage, avec la date, lisible par Excel. */
    static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /** ANO-08 : nombre de décimales fixe, virgule décimale, jamais de notation scientifique (Excel le lit comme un nombre). */
    static String num(double d, int decimals) {
        String s = String.format(Locale.FRANCE, "%." + decimals + "f", d + 0.0);
        return s.matches("-0,0*") ? s.substring(1) : s;
    }

    /** Appelé toutes les 30 ms : intégration de la charge / décharge, puis animation de la coupe. */
    void tick(double realDt) {
        if (transientMode) {
            double simDt = realDt * nsPerSecond() * 1e-9;           // secondes simulées pendant ce pas
            int n = 200; double h = simDt / n, v = state.vout, vin = state.vin;
            for (int i = 0; i < n; i++) v = Math.max(0, Math.min(model.vdd, v + h * model.dVoutDt(vin, v)));
            double before = state.vout, t0 = tNs;
            state = model.at(vin, v);
            tNs += simDt * 1e9;
            if (!Double.isNaN(stepTarget) && Double.isNaN(tpNs)
                    && ((before - model.vdd / 2) * (v - model.vdd / 2) <= 0) && before != v)
                tpNs = t0 + (tNs - t0) * (before - model.vdd / 2) / (before - v);   // interpolation du passage à Vdd/2
            if (!Double.isNaN(stepTarget) && tNs <= windowNs) trace.add(new double[] { tNs, state.vout, state.idN, state.idP });
            refreshLabels();
        }
        cut.step();
    }

    /** Ralenti : une transition de ~3 constantes de temps dure environ 3,5 s à l'écran. */
    double nsPerSecond() { return model.tau() * 1e9 / 1.2; }

    void startTransition() {
        trace.clear(); tNs = 0; tpNs = Double.NaN; stepTarget = state.vin;
        windowNs = 4.5 * model.tau() * 1e9;
        trace.add(new double[] { 0, state.vout, state.idN, state.idP });
    }

    /** ANO-07 : texte d'aide du ralenti renvoyé à la ligne au lieu d'être coupé. */
    String slowHint() {
        return "<html><small>Ralenti : 1 s à l'écran = " + F3.format(nsPerSecond())
                + " ns.<br>« Niveau HAUT / BAS » fait basculer Vin.</small></html>";
    }

    void setTransient(boolean on) {
        stopSweep();                       // le balayage n'a pas de sens pendant une charge / décharge
        sweepBtn.setEnabled(!on || link != null);
        vinSlider.setEnabled(!on || link != null);   // NEW-08 : en charge / décharge, Vin bascule avec « Niveau HAUT / BAS »
        transientMode = on;
        trace.clear(); tNs = 0; tpNs = Double.NaN; stepTarget = Double.NaN; windowNs = 4.5 * model.tau() * 1e9;
        if (!on) state = model.solve(state.vin);
        curveBorder.setTitle(on ? "Charge / décharge : Vout(t) (noir), courant PMOS (rouge), courant NMOS (bleu)"
                : "Tracé Vout = f(Vin) : jaune = points tracés · bleu / vert = théorie (Vout, Id)");
        slowLbl.setText(on ? slowHint() : "");
        ((JComponent) curve.getParent()).repaint();
        refreshLabels();
    }

    void applyParams() {
        double vth = ((Number) vthSp.getValue()).doubleValue();
        model.vtn = vth; model.vtp = vth;
        model.kn = ((Number) knSp.getValue()).doubleValue() * 1e-6;
        model.kp = ((Number) kpSp.getValue()).doubleValue() * 1e-6;
        model.cl = ((Number) clSp.getValue()).doubleValue() * 1e-15;
        if (link == null) vtrace.clear();   // nouveaux paramètres : on retrace la courbe
        vmCache = Double.NaN;
        if (transientMode) {   // NEW-07 : nouvelle transition, nouvelle échelle de temps, ancien tp effacé
            trace.clear(); tNs = 0; tpNs = Double.NaN; stepTarget = Double.NaN; windowNs = 4.5 * model.tau() * 1e9;
            slowLbl.setText(slowHint()); }
        setVin(state.vin, Double.NaN);
    }

    void toggleSweep() {
        if (sweepTimer != null) { stopSweep(); return; }
        final double[] dir = { 1 };
        sweepTimer = new Timer(40, e -> {
            double v = state.vin + dir[0] * model.vdd / 150;
            if (v >= model.vdd || v <= 0) dir[0] = -dir[0];
            setVin(v, Double.NaN);
        });
        sweepTimer.start(); sweepBtn.setText("Arrêter");
    }
    void stopSweep() { if (sweepTimer != null) { sweepTimer.stop(); sweepTimer = null; sweepBtn.setText("Balayage auto"); } }

    // ---------- liaison carte ----------
    void updateMode() {
        boolean board = modeBox.getSelectedIndex() == 1;
        portField.setEnabled(board && link == null); connectBtn.setEnabled(board);
        if (!board && link != null) toggleConnection();
        potBtn.setEnabled(link != null); boardMode.setEnabled(link != null);
        sweepBtn.setEnabled(!transientMode || link != null); vinSlider.setEnabled(!transientMode || link != null);
        srcLbl.setText(link != null ? "Carte (" + portField.getText() + ")" : "Modèle");
    }

    void toggleConnection() {
        if (link != null) { link.close(); link = null; boardSweeping = false; sweepBtn.setText("Balayage auto"); connectBtn.setText("Connecter"); logLine("Déconnecté"); updateMode(); return; }
        stopSweep();
        SerialLink l = new SerialLink(portField.getText());
        try {
            l.open(115200,
                    line -> SwingUtilities.invokeLater(() -> {
                        if (link != l) return;              // NEW-01 : ligne arrivée après la déconnexion
                        double[] m = CmosModel.parse(line);
                        if (m != null) { setVin(m[0], m[1]); return; }
                        if (CmosModel.isMalformedMeasure(line)) { logLine("Ligne ignorée (mesure invalide) : " + line); return; }
                        if (line.startsWith("INFO,")) { if (!line.equals(lastInfo)) { lastInfo = line; logLine(line); } onInfo(line.trim().split(",")); }
                        else logLine(line);
                    }),
                    err -> SwingUtilities.invokeLater(() -> {
                        if (link != l) return;
                        logLine("Erreur : " + err); toggleConnection();
                        // NEW-16 : la perte de liaison est montrée, pas seulement écrite dans le journal
                        JOptionPane.showMessageDialog(this, "La liaison avec la carte a été perdue (" + err + ").\n"
                                + "Vérifiez le câble USB ou le pont Bluetooth, puis cliquez sur « Connecter ».",
                                "Liaison perdue", JOptionPane.WARNING_MESSAGE);
                    }));
            link = l; connectBtn.setText("Déconnecter"); logLine("Connecté à " + portField.getText() + " (115200 bauds)");
        } catch (Exception ex) {
            logLine("Connexion impossible : " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Impossible d'ouvrir " + portField.getText() + ".\nVérifiez le numéro du port (Gestionnaire de périphériques → Ports COM).\n\nDétail : " + ex.getMessage(),
                    "Port série", JOptionPane.WARNING_MESSAGE);
        }
        updateMode();
    }

    /** Ligne d'état de la carte : INFO,<SIM|MES>,<SWEEP|POT|HIGH|LOW|FIXE>. */
    void onInfo(String[] f) {
        if (f.length < 3) return;
        boolean sim = f[1].equals("SIM");
        String src = switch (f[2]) { case "SWEEP" -> "balayage"; case "POT" -> "potentiomètre"; case "HIGH" -> "niveau haut"; case "LOW" -> "niveau bas"; default -> "valeur fixe"; };
        srcLbl.setText("Carte : " + (sim ? "simulation" : "mesure") + ", " + src);
        boardSweeping = f[2].equals("SWEEP");
        sweepBtn.setText(boardSweeping ? "Arrêter" : "Balayage auto");
        boardModeUpdating = true; boardMode.setSelectedIndex(sim ? 0 : 1); boardModeUpdating = false;
    }

    /** Envoi hors de l'interface : sous Windows, une écriture peut attendre la fin d'une lecture en cours. */
    void send(String cmd) {
        final SerialLink l = link;
        if (l == null) return;
        logLine("→ " + cmd);
        sender.submit(() -> {
            try { l.send(cmd); }
            catch (Exception e) { SwingUtilities.invokeLater(() -> logLine("Envoi impossible : " + e.getMessage())); }
        });
    }

    void logLine(String s) {
        log.append(s + "\n");
        int extra = log.getDocument().getLength() - MAX_LOG_CHARS;   // NEW-17 : journal borné
        if (extra > 0) log.replaceRange("", 0, extra);
        log.setCaretPosition(log.getDocument().getLength());
    }

    void exportCsv() {
        // NEW-04 : on choisit ce qu'on exporte ; un ancien enregistrement ne bloque plus les autres exports
        List<String> kinds = new ArrayList<>();
        if (transientMode && trace.size() > 1) kinds.add("Charge / décharge (Vout(t), courants)");
        if (!recording.isEmpty()) kinds.add("Enregistrement (" + recording.size() + " mesures)");
        kinds.add("Courbe du modèle (201 points)");
        String kind = kinds.get(0);
        if (kinds.size() > 1) {
            Object c = JOptionPane.showInputDialog(this, "Que voulez-vous exporter ?", "Exporter CSV", JOptionPane.QUESTION_MESSAGE, null, kinds.toArray(), kind);
            if (c == null) return;
            kind = c.toString();
        }
        boolean tr = kind.startsWith("Charge"), rec = kind.startsWith("Enregistrement");
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(tr ? "charge_decharge_cmos.csv" : rec ? "mesures_cmos.csv" : "courbe_modele_cmos.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            w.print('﻿');
            if (tr) {
                w.println("t_ns;vout_V;i_NMOS_uA;i_PMOS_uA");
                for (double[] p : trace) w.println(num(p[0], 5) + ";" + num(p[1], 5) + ";" + num(p[2] * 1e6, 3) + ";" + num(p[3] * 1e6, 3));
            } else {
                w.println("horodatage;vin_V;vout_modele_V;id_uA;vout_mesure_V;regime_NMOS;regime_PMOS");
                if (rec) recording.forEach(w::println);
                else for (int i = 0; i <= 200; i++) {
                    CmosModel.State s = model.solve(model.vdd * i / 200);
                    w.println(";" + num(s.vin, 4) + ";" + num(s.vout, 4) + ";" + num(s.id * 1e6, 3) + ";;" + s.regN.label + ";" + s.regP.label);
                }
            }
            if (w.checkError()) throw new java.io.IOException("erreur d'écriture");
            logLine("CSV enregistré : " + fc.getSelectedFile().getName());
        } catch (Exception e) {
            // ANO-11 : l'échec est montré à l'utilisateur, pas seulement écrit dans le journal
            logLine("Export impossible : " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Le fichier « " + fc.getSelectedFile().getName() + " » n'a pas pu être enregistré.\n"
                    + "S'il est ouvert dans Excel, fermez-le puis recommencez.\n\nDétail : " + e.getMessage(),
                    "Export CSV impossible", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- panneaux de droite ----------
    JPanel modePanel() {
        JPanel p = section("Mode");
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r.add(new JLabel("Port :")); r.add(portField); r.add(connectBtn);
        modeBox.setMaximumSize(new Dimension(420, 28)); modeBox.setAlignmentX(0); r.setAlignmentX(0);
        p.add(modeBox); p.add(r);
        p.add(note("Câble USB : port du ST-LINK. Bluetooth : port de la clé USB BLE (pont)."));
        return p;
    }
    JPanel vinPanel() {
        JPanel p = section("Commande de Vin");
        vinSlider.setMajorTickSpacing(500); vinSlider.setPaintTicks(true); vinSlider.setAlignmentX(0);
        p.add(vinSlider);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r.add(new JLabel("Vin =")); r.add(vinLbl); r.add(levelBtn); r.add(sweepBtn);
        r.setAlignmentX(0); p.add(r);
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r2.add(potBtn); r2.add(clearBtn);
        r2.setAlignmentX(0); p.add(r2);
        JPanel r3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r3.add(new JLabel("Carte :")); r3.add(boardMode); r3.setAlignmentX(0); p.add(r3);
        theoryBox.setAlignmentX(0); p.add(theoryBox);
        p.add(note("Avec la carte : le curseur envoie SET,V, le balayage SET,SWEEP, « Potentiomètre » SET,POT. La carte renvoie la mesure à tous les écrans (PC, téléphone, écran ILI9341 de la carte)."));
        transientBox.setAlignmentX(0); p.add(transientBox);
        p.add(slowLbl);
        return p;
    }
    JPanel paramsPanel() {
        JPanel p = section("Paramètres du modèle");
        JPanel g = new JPanel(new GridLayout(0, 4, 6, 4));
        g.add(new JLabel("Vth (V)")); g.add(vthSp); g.add(new JLabel("C_L (fF)")); g.add(clSp);
        g.add(new JLabel("kn (µA/V²)")); g.add(knSp); g.add(new JLabel("kp (µA/V²)")); g.add(kpSp);
        g.setAlignmentX(0); p.add(g);
        p.add(note("kp &lt; kn : PMOS plus faible (trous moins mobiles) → VM baisse et la charge devient plus lente que la décharge."));
        return p;
    }
    JPanel transistorsPanel() {
        JPanel p = section("État des transistors");
        JPanel g = new JPanel(new GridLayout(2, 1, 0, 6));
        g.add(card("PMOS (haut)", PMOS, regP, "VSG", vsgLbl, "VSD", vsdLbl));
        g.add(card("NMOS (bas)", NMOS, regN, "VGS", vgsLbl, "VDS", vdsLbl));
        p.add(g);
        p.add(note("Gris = bloqué · Jaune = linéaire · Vert = saturé"));
        return p;
    }
    JPanel measuresPanel() {
        JPanel p = section("Mesures");
        JPanel g = new JPanel(new GridLayout(0, 2, 6, 4));
        g.add(new JLabel("Vout")); g.add(voutLbl);
        g.add(new JLabel("Courant")); g.add(idLbl);
        g.add(new JLabel("Seuil de basculement VM")); g.add(vmLbl);
        g.add(new JLabel("Temps de propagation (50 %)")); g.add(tpLbl);
        g.add(new JLabel("Source des données")); g.add(srcLbl);
        p.add(g);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r.add(recBtn); r.add(csvBtn); p.add(r);
        return p;
    }
    JPanel logPanel() {
        JPanel p = section("Journal de la liaison");
        log.setRows(4); log.setEditable(false); log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        p.add(new JScrollPane(log));
        p.add(note("Reçu : CMOS,&lt;vin_mV&gt;,&lt;vout_mV&gt; et INFO,&lt;SIM|MES&gt;,&lt;source&gt;<br>Envoyé : SET,HIGH / LOW / POT / SWEEP / V,&lt;mV&gt; · MODE,SIM / MES"));
        return p;
    }

    /** Panneau qui prend la largeur de la zone de défilement (pas de débordement à droite). */
    static final class TrackingPanel extends JPanel implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // ---------- petits composants ----------
    static JLabel big(String t) { JLabel l = new JLabel(t); l.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20)); return l; }
    static JLabel val(String t) { JLabel l = new JLabel(t); l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13)); return l; }
    static JLabel pill() { JLabel l = new JLabel(" ", SwingConstants.CENTER); l.setOpaque(true); l.setForeground(Color.WHITE); l.setFont(l.getFont().deriveFont(Font.BOLD)); return l; }
    static JSpinner spinner(double v, double min, double max, double step) { JSpinner s = new JSpinner(new SpinnerNumberModel(v, min, max, step)); return s; }
    static Color color(CmosModel.Region r) { return r == CmosModel.Region.OFF ? OFF : r == CmosModel.Region.LINEAR ? LIN : SAT; }
    static void style(JLabel l, CmosModel.Region r) { l.setText(r.label); l.setBackground(color(r)); }
    static JLabel note(String t) { JLabel l = new JLabel("<html><div style='width:330px'><small>" + t + "</small></div></html>"); l.setForeground(Color.GRAY); l.setAlignmentX(0); return l; }
    static JPanel section(String title) {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(new TitledBorder(title), new EmptyBorder(4, 6, 6, 6)));
        p.setAlignmentX(0); return p;
    }
    static JPanel box(String title, JComponent c) { JPanel p = new JPanel(new BorderLayout()); p.setBorder(new TitledBorder(title)); p.add(c); return p; }
    static JPanel card(String title, Color c, JLabel reg, String k1, JLabel v1, String k2, JLabel v2) {
        JPanel p = new JPanel(new GridLayout(0, 2, 4, 4));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xD8DDE5)), new EmptyBorder(6, 6, 6, 6)));
        JLabel t = new JLabel(title); t.setForeground(c); t.setFont(t.getFont().deriveFont(Font.BOLD));
        p.add(t); p.add(reg); p.add(new JLabel(k1)); p.add(v1); p.add(new JLabel(k2)); p.add(v2);
        return p;
    }

    /** Pas de graduation « rond » (1, 2, 2,5 ou 5 × 10^n) pour environ n intervalles. */
    static double niceStep(double range, int n) {
        double raw = range / Math.max(1, n), mag = Math.pow(10, Math.floor(Math.log10(raw))), f = raw / mag;
        double nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nf * mag;
    }
    static String tickLabel(double v) { return Math.abs(v - Math.round(v)) < 1e-9 ? String.valueOf(Math.round(v)) : new DecimalFormat("0.##", FR).format(v); }

    // ---------- coupe animée ----------
    final class CutPanel extends JPanel {
        final double[][] pn = new double[40][2], pp = new double[40][2];
        CutPanel() { Random r = new Random(1); for (int i = 0; i < 40; i++) { pn[i][0] = r.nextDouble(); pn[i][1] = r.nextDouble(); pp[i][0] = r.nextDouble(); pp[i][1] = r.nextDouble(); }
            setPreferredSize(new Dimension(700, 230)); setMinimumSize(new Dimension(400, 140)); setBackground(Color.WHITE); }

        /** Courant de référence pour la vitesse : pic statique, ou courant de saturation en mode charge / décharge. */
        double iRef() {
            double i = transientMode ? model.iMaxSat() : model.solve(vm()).id;
            return i <= 0 ? 1 : i;
        }
        void step() {
            double ref = iRef();
            move(pn, state.idN / ref); move(pp, state.idP / ref); repaint();
        }
        /** Vitesse proportionnelle au courant du transistor : aucun déplacement si le courant est nul. */
        void move(double[][] ps, double iRel) {
            if (iRel <= 1e-4) return;
            double speed = 1.6 * Math.min(1.2, iRel);
            for (double[] p : ps) { p[0] += speed * 0.03; if (p[0] > 1) { p[0] -= 1; p[1] = Math.random(); } }
        }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // ANO-03 : le dessin (zone utile 1000 × 290, de y = 15 à 305) est agrandi au maximum et centré dans les deux sens
            double s = Math.min(getWidth() / 1000.0, getHeight() / 292.0);
            g.translate((getWidth() - 1000 * s) / 2, (getHeight() - 292 * s) / 2 - 14 * s); g.scale(s, s);
            g.setColor(new Color(0xC9CED8)); g.fillRect(20, 150, 960, 130);
            g.setColor(new Color(0xE7C3BF)); g.fillRect(520, 150, 440, 95);
            g.setColor(INK); g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.drawString("Substrat P", 40, 268); g.drawString("Caisson N", 840, 236);
            drawT(g, 80, true); drawT(g, 580, false);
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.BOLD, 14));
            center(g, "Drains reliés : Vout = " + F3.format(state.vout) + " V", 500, 30);
            center(g, "Grilles reliées : Vin = " + F3.format(state.vin) + " V", 500, 296);
            if (transientMode) drawCapacitor(g);
        }
        /** Jauge de la capacité de sortie : se remplit pendant la charge (PMOS), se vide pendant la décharge (NMOS). */
        void drawCapacitor(Graphics2D g) {
            int x = 455, y = 52, w = 90, h = 14;
            g.setColor(new Color(0xEEF1F5)); g.fillRect(x, y, w, h);
            double f = state.vout / model.vdd;
            // ANO-02 : Vout ne fait que tendre vers 0 ou Vdd, il reste un courant infime ; sous 0,1 µA de courant net
            // (ou à moins de 1 mV du rail) la capacité est considérée comme stable.
            int dir = capacitorDirection();
            g.setColor(dir > 0 ? PMOS : dir < 0 ? NMOS : new Color(0x6B717C));
            g.fillRect(x, y, (int) Math.round(w * f), h);
            g.setColor(new Color(0x6B717C)); g.drawRect(x, y, w, h);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12)); g.setColor(Color.DARK_GRAY);
            String what = dir > 0 ? "charge (PMOS)" : dir < 0 ? "décharge (NMOS)" : "stable";
            center(g, "C_L " + Math.round(f * 100) + " % – " + what, 500, 84);
        }
        /** +1 = charge par le PMOS, −1 = décharge par le NMOS, 0 = stable. */
        int capacitorDirection() {
            double net = state.idP - state.idN;
            boolean atRail = state.vout < 1e-3 || state.vout > model.vdd - 1e-3;
            if (Math.abs(net) < STABLE_CURRENT || atRail && Math.abs(net) < 10 * STABLE_CURRENT) return 0;
            return net > 0 ? 1 : -1;
        }
        void center(Graphics2D g, String t, int x, int y) { g.drawString(t, x - g.getFontMetrics().stringWidth(t) / 2, y); }

        /**
         * Épaisseur du canal le long de la grille (u = 0 côté source, 1 côté drain), proportionnelle à la charge
         * d'inversion Vov − V(x). En linéaire elle diminue vers le drain ; en saturation le canal est pincé avant le drain.
         */
        double thickness(double u, double ov, double vds, double str) {
            if (ov <= 0) return 0;
            double t0 = 6 + 10 * str;
            double r = Math.min(1, vds / ov);                    // 1 = pincement
            if (r < 1) return t0 * Math.sqrt(Math.max(0, 1 - r * u));
            double up = 0.86;                                    // point de pincement
            return u <= up ? t0 * Math.sqrt(Math.max(0.04, 1 - u / up)) : 0;
        }

        void drawT(Graphics2D g, int x0, boolean n) {
            int sX = x0, dX = x0 + 260, gX = x0 + 110, gW = 150;
            Color col = n ? NMOS : PMOS; CmosModel.Region reg = n ? state.regN : state.regP;
            double ov = n ? state.vgs - model.vtn : state.vsg - model.vtp;
            double vds = n ? state.vds : state.vsd;
            double str = Math.max(0, Math.min(1, ov / (model.vdd - model.vtn)));
            g.setColor(n ? new Color(0x9DB8EF) : new Color(0xF2A7A1)); g.fillRect(sX, 150, 110, 40); g.fillRect(dX, 150, 110, 40);
            if (str > 0) {   // canal d'inversion, avec pincement côté drain en saturation
                Path2D.Double ch = new Path2D.Double(); ch.moveTo(gX, 150);
                for (int i = 0; i <= 40; i++) { double u = i / 40.0; ch.lineTo(gX + u * gW, 150 + thickness(u, ov, vds, str)); }
                ch.lineTo(gX + gW, 150); ch.closePath();
                g.setColor(new Color(244, 211, 94, (int) (80 + 175 * str))); g.fill(ch);
                if (reg == CmosModel.Region.SATURATION) {
                    g.setColor(new Color(0x8A6D00)); g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    g.drawString("pincement", gX + gW - 52, 205);
                }
            }
            g.setColor(new Color(0xF4ECC2)); g.fillRect(gX, 140, gW, 10);
            g.setColor(new Color(0x6B717C)); g.fillRect(gX, 100, gW, 40);
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.drawString("Grille", gX + 55, 125);
            g.setColor(new Color(0x9AA3B0)); g.fillRect(sX + 35, 110, 40, 40); g.fillRect(dX + 35, 110, 40, 40);
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(n ? "S (GND)" : "S (Vdd)", sX + 22, 104); g.drawString("D (Vout)", dX + 22, 104);
            g.setColor(col); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString(n ? "NMOS" : "PMOS", x0 + 140, 60);
            g.setColor(color(reg)); g.fill(new Ellipse2D.Double(x0 + 210, 46, 18, 18));
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.drawString(reg.label, x0 + 234, 60);
            for (int i = 0; i < 5; i++) {   // jauge de commande de grille (= rubans LED du canal sur la maquette)
                g.setColor(str > i / 5.0 ? new Color(244, 211, 94, (int) (90 + 165 * str)) : new Color(0x4B515B));
                g.fill(new Ellipse2D.Double(gX + 9 + i * 30, 80, 12, 12));
            }
            g.setColor(Color.GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.drawString(n ? "VGS − Vth" : "VSG − |Vtp|", gX - 72, 91);
            g.setColor(col);
            for (double[] p : n ? pn : pp) {
                double xx = sX + 55 + p[0] * (dX - sX);
                boolean inChan = xx > gX && xx < gX + gW;
                double yy;
                if (inChan) {
                    double th = thickness((xx - gX) / gW, ov, vds, str);
                    if (th <= 0.5) {   // zone de charge d'espace après le pincement : les porteurs la traversent
                        if (str <= 0) continue;
                        yy = 152 + p[1] * 3;
                    } else yy = 151 + p[1] * Math.max(1, th - 2);
                } else yy = 155 + p[1] * 30;
                g.fill(new Ellipse2D.Double(xx - 3, yy - 3, 6.4, 6.4));
            }
            // ANO-13 : étiquettes dessinées APRÈS les porteurs, sur un fond clair, pour rester lisibles
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            String lab = n ? "n+" : "p+";
            int lw = g.getFontMetrics().stringWidth(lab);
            for (int bx : new int[] { sX, dX }) {
                g.setColor(new Color(255, 255, 255, 215)); g.fillRoundRect(bx + 55 - lw / 2 - 4, 162, lw + 8, 18, 6, 6);
                g.setColor(INK); g.drawString(lab, bx + 55 - lw / 2, 176);
            }
        }
    }

    // ---------- courbes ----------
    final class CurvePanel extends JPanel {
        CurvePanel() { setPreferredSize(new Dimension(700, 260)); setMinimumSize(new Dimension(400, 160)); setBackground(Color.WHITE); }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (transientMode) paintTransient(g); else paintStatic(g);
        }

        void axes(Graphics2D g, int L, int T, int pw, int ph, double xmax, double sx, double y1max, double y2max, double s2, String xl, String y1l, String y2l, int w, int h) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            double sy = 0.5;
            for (double v = 0; v <= xmax + 1e-9; v += sx) {
                int x = L + (int) (v / xmax * pw);
                g.setColor(new Color(0xE3E7EE)); g.drawLine(x, T, x, T + ph);
                g.setColor(Color.GRAY); String t = tickLabel(v); g.drawString(t, x - g.getFontMetrics().stringWidth(t) / 2, T + ph + 15);
            }
            for (double v = 0; v <= y1max + 1e-9; v += sy) {
                int y = T + ph - (int) (v / y1max * ph);
                g.setColor(new Color(0xE3E7EE)); g.drawLine(L, y, L + pw, y);
                g.setColor(Color.GRAY); String t = tickLabel(v); g.drawString(t, L - 6 - g.getFontMetrics().stringWidth(t), y + 4);
            }
            for (double v = 0; v <= y2max + 1e-9; v += s2) {
                int y = T + ph - (int) (v / y2max * ph);
                g.setColor(Color.GRAY); g.drawString(tickLabel(v), L + pw + 6, y + 4);
            }
            g.drawString(xl, L + pw / 2 - g.getFontMetrics().stringWidth(xl) / 2, h - 4);
            // ANO-04 : titres des axes verticaux AU-DESSUS de la zone de tracé, plus de recouvrement avec les graduations
            g.setColor(Color.DARK_GRAY);
            g.drawString(y1l, Math.max(2, L - g.getFontMetrics().stringWidth(y1l) / 2), T - 8);
            g.drawString(y2l, Math.min(w - 2 - g.getFontMetrics().stringWidth(y2l), L + pw - g.getFontMetrics().stringWidth(y2l) / 2 + 6), T - 8);
        }

        void paintStatic(Graphics2D g) {
            int L = 50, R = 60, T = 26, B = 34, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
            int N = 200; double[] vx = new double[N + 1], vo = new double[N + 1], ii = new double[N + 1]; double imax = 0;
            for (int i = 0; i <= N; i++) { CmosModel.State s = model.solve(model.vdd * i / N); vx[i] = s.vin; vo[i] = s.vout; ii[i] = s.id; imax = Math.max(imax, s.id); }
            double step = niceStep(imax * 1e6 * 1.1, 5);
            double imaxUa = Math.max(step, Math.ceil(imax * 1e6 * 1.05 / step) * step);
            double ymax = Math.ceil(model.vdd / 0.5) * 0.5;
            axes(g, L, T, pw, ph, model.vdd, 0.5, ymax, imaxUa, step, "Vin (V)", "Vout (V)", "Id (µA)", w, h);
            g.setStroke(new BasicStroke(2f));
            if (theoryBox.isSelected()) {
                g.setColor(SAT); poly(g, vx, ii, 1e-6 * imaxUa, model.vdd, L, T, pw, ph);
                g.setColor(ACCENT); poly(g, vx, vo, ymax, model.vdd, L, T, pw, ph);
                g.setColor(PMOS);
                g.fill(new Ellipse2D.Double(L + state.vin / model.vdd * pw - 4.5, T + ph - state.id / (1e-6 * imaxUa) * ph - 4.5, 9, 9));
            }
            // tracé en direct : points voisins reliés (pas de trait au-dessus d'un trou de plus de 3 tranches)
            g.setColor(LIN); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Map.Entry<Integer, Double> prev = null;
            for (Map.Entry<Integer, Double> e : vtrace.entrySet()) {
                int x = L + (int) (e.getKey() * 0.020 / model.vdd * pw), y = T + ph - (int) (e.getValue() / ymax * ph);
                if (prev != null && e.getKey() - prev.getKey() <= 3)
                    g.drawLine(L + (int) (prev.getKey() * 0.020 / model.vdd * pw), T + ph - (int) (prev.getValue() / ymax * ph), x, y);
                g.fill(new Ellipse2D.Double(x - 2.5, y - 2.5, 5, 5));
                prev = e;
            }
            Double cur = vtrace.get((int) Math.round(state.vin * 1000 / 20));
            double cy = cur != null ? cur : state.vout;
            g.setColor(PMOS);
            g.fill(new Ellipse2D.Double(L + state.vin / model.vdd * pw - 6, T + ph - cy / ymax * ph - 6, 12, 12));
            if (vtrace.size() < 2 && !theoryBox.isSelected()) {
                g.setColor(Color.GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g.drawString("Bougez Vin (curseur, balayage ou potentiomètre) : la courbe se trace ici", L + 20, T + 30);
            }
        }

        void paintTransient(Graphics2D g) {
            int L = 50, R = 60, T = 26, B = 34, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
            double xmax = windowNs, ymax = Math.ceil(model.vdd / 0.5) * 0.5;
            double imax = model.iMaxSat() * 1e6, step = niceStep(imax * 1.1, 5);
            double imaxUa = Math.max(step, Math.ceil(imax * 1.05 / step) * step);
            axes(g, L, T, pw, ph, xmax, niceStep(xmax, 6), ymax, imaxUa, step, "Temps (ns)", "Vout (V)", "I (µA)", w, h);
            if (trace.size() < 2) {
                g.setColor(Color.GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 13));
                String t = "Cliquez sur « Niveau HAUT » ou « Niveau BAS » pour faire basculer Vin.";
                g.drawString(t, L + pw / 2 - g.getFontMetrics().stringWidth(t) / 2, T + ph / 2);
                return;
            }
            int n = trace.size(); double[] tx = new double[n], vo = new double[n], in = new double[n], ip = new double[n];
            for (int i = 0; i < n; i++) { double[] p = trace.get(i); tx[i] = p[0]; vo[i] = p[1]; in[i] = p[2] * 1e6; ip[i] = p[3] * 1e6; }
            g.setStroke(new BasicStroke(2f));
            g.setColor(PMOS); poly(g, tx, ip, imaxUa, xmax, L, T, pw, ph);
            g.setColor(NMOS); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] { 6, 4 }, 0));
            poly(g, tx, in, imaxUa, xmax, L, T, pw, ph);
            g.setStroke(new BasicStroke(2.2f)); g.setColor(INK); poly(g, tx, vo, ymax, xmax, L, T, pw, ph);
            int yh = T + ph - (int) (model.vdd / 2 / ymax * ph);
            g.setColor(new Color(0xB0B6C0)); g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[] { 3, 3 }, 0));
            g.drawLine(L, yh, L + pw, yh);
            g.setFont(new Font("SansSerif", Font.PLAIN, 11)); g.drawString("Vdd / 2", L + 4, yh - 4);
            if (!Double.isNaN(tpNs)) {
                int xp = L + (int) (tpNs / xmax * pw);
                g.drawLine(xp, T, xp, T + ph);
                g.setColor(Color.DARK_GRAY); g.drawString("tp = " + F3.format(tpNs) + " ns", xp + 4, T + 12);
            }
        }

        void poly(Graphics2D g, double[] x, double[] y, double ymax, double xmax, int L, int T, int pw, int ph) {
            int n = x.length; int[] px = new int[n], py = new int[n];
            for (int i = 0; i < n; i++) { px[i] = L + (int) (x[i] / xmax * pw); py[i] = T + ph - (int) (Math.min(y[i], ymax) / ymax * ph); }
            g.drawPolyline(px, py, n);
        }
    }
}
