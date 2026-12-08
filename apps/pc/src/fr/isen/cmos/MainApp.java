package fr.isen.cmos;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Random;

/** Application PC du projet "CMOS Inverter Simulator & Scale Model" (ISEN4). */
public final class MainApp extends JFrame {
    static final Color NMOS = new Color(0x2F6FDF), PMOS = new Color(0xD6453D), CHANNEL = new Color(0xF4D35E),
            OFF = new Color(0x8A93A3), LIN = new Color(0xE0A100), SAT = new Color(0x1F9D5A), ACCENT = new Color(0x2A5BD7);
    static final DecimalFormat F2 = new DecimalFormat("0.00"), F1 = new DecimalFormat("0.0");

    final CmosModel model = new CmosModel();
    CmosModel.State state = model.solve(0);
    /** Tracé : Vout par tranche de 20 mV de Vin, rempli au fil des mesures (ou de la simulation). */
    final TreeMap<Integer, Double> trace = new TreeMap<>();
    final JCheckBox theoryBox = new JCheckBox("Afficher la courbe théorique", false);
    final JButton clearBtn = new JButton("Effacer le tracé"), potBtn = new JButton("Potentiomètre");
    final JComboBox<String> boardMode = new JComboBox<>(new String[] { "Vout calculé (sans transistor)", "Vout mesuré (maquette, A1)" });
    boolean boardModeUpdating = false;
    String lastInfo = "";
    boolean sliderSync = false;
    final List<String> recording = new ArrayList<>();
    boolean recordingOn = false;
    SerialLink link;
    Timer sweepTimer;

    final JSlider vinSlider = new JSlider(0, 3300, 0);
    final JLabel vinLbl = big("0.00 V"), voutLbl = big("3.30 V"), idLbl = val(""), vmLbl = val(""), srcLbl = val("Modèle");
    final JLabel regN = pill(), regP = pill(), vgsLbl = val(""), vdsLbl = val(""), vsgLbl = val(""), vsdLbl = val("");
    final JButton levelBtn = new JButton("Niveau HAUT"), sweepBtn = new JButton("Balayage auto");
    final JComboBox<String> modeBox = new JComboBox<>(new String[] { "Simulation", "Carte STM32 (port série / pont Bluetooth)" });
    final JTextField portField = new JTextField(SerialLink.isWindows() ? "COM3" : "/dev/ttyACM0", 10);
    final JButton connectBtn = new JButton("Connecter");
    final JTextArea log = new JTextArea(6, 30);
    final JButton recBtn = new JButton("Enregistrer"), csvBtn = new JButton("Exporter CSV");
    final CutPanel cut = new CutPanel();
    final CurvePanel curve = new CurvePanel();

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new MainApp().setVisible(true));
    }

    MainApp() {
        super("CMOS Inverter Simulator & Scale Model – Application PC");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1260, 780));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 10));
        left.add(box("Coupe de l'inverseur CMOS planaire", cut));
        left.add(box("Tracé Vout = f(Vin) : jaune = points tracés, bleu/vert = théorie (Vout, Id)", curve));

        JPanel right = new TrackingPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(modePanel());
        right.add(vinPanel());
        right.add(transistorsPanel());
        right.add(measuresPanel());
        right.add(logPanel());

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        root.add(left, BorderLayout.CENTER);
        JScrollPane rs = new JScrollPane(right);
        rs.setBorder(null);
        rs.setPreferredSize(new Dimension(460, 700));
        rs.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(rs, BorderLayout.EAST);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);

        vinSlider.addChangeListener(e -> {
            if (sliderSync) return;
            if (link == null) { stopSweep(); setVin(vinSlider.getValue() / 1000.0, Double.NaN); }
            else if (!vinSlider.getValueIsAdjusting() && Math.abs(vinSlider.getValue() - state.vin * 1000) > 25) send("SET,V," + vinSlider.getValue());
        });
        levelBtn.addActionListener(e -> {
            if (link != null) { send(state.vin > model.vdd / 2 ? "SET,LOW" : "SET,HIGH"); return; }
            stopSweep(); setVin(state.vin > model.vdd / 2 ? 0 : model.vdd, Double.NaN);
        });
        sweepBtn.addActionListener(e -> { if (link != null) send("SET,SWEEP"); else toggleSweep(); });
        potBtn.addActionListener(e -> { if (link != null) send("SET,POT"); });
        theoryBox.addActionListener(e -> curve.repaint());
        clearBtn.addActionListener(e -> { trace.clear(); curve.repaint(); });
        boardMode.addActionListener(e -> { if (link != null && !boardModeUpdating) send(boardMode.getSelectedIndex() == 0 ? "MODE,SIM" : "MODE,MES"); });
        connectBtn.addActionListener(e -> toggleConnection());
        modeBox.addActionListener(e -> updateMode());
        recBtn.addActionListener(e -> { recordingOn = !recordingOn; if (recordingOn) recording.clear();
            recBtn.setText(recordingOn ? "Arrêter (" + recording.size() + ")" : "Enregistrer"); });
        csvBtn.addActionListener(e -> exportCsv());
        new Timer(30, e -> cut.step()).start();
        updateMode();
        setVin(0, Double.NaN);
    }

    // ---------- état ----------
    void setVin(double vin, double measuredVout) {
        state = model.solve(vin);
        double shown = Double.isNaN(measuredVout) ? state.vout : measuredVout;
        trace.put((int) Math.round(state.vin * 1000 / 20), shown);
        if (recordingOn) {
            recording.add(LocalTime.now() + ";" + fmt(state.vin) + ";" + fmt(state.vout) + ";" + fmt(state.id) + ";"
                    + (Double.isNaN(measuredVout) ? "" : fmt(measuredVout)) + ";" + state.regN.label + ";" + state.regP.label);
            recBtn.setText("Arrêter (" + recording.size() + ")");
        }
        vinLbl.setText(F2.format(state.vin) + " V");
        voutLbl.setText(F2.format(shown) + " V");
        idLbl.setText(F1.format(state.id * 1e6) + " µA");
        vmLbl.setText(F2.format(model.switchingPoint()) + " V");
        vgsLbl.setText(F2.format(state.vgs) + " V"); vdsLbl.setText(F2.format(state.vds) + " V");
        vsgLbl.setText(F2.format(state.vsg) + " V"); vsdLbl.setText(F2.format(state.vsd) + " V");
        style(regN, state.regN); style(regP, state.regP);
        levelBtn.setText(state.vin > model.vdd / 2 ? "Niveau BAS" : "Niveau HAUT");
        if (!vinSlider.getValueIsAdjusting() && vinSlider.getValue() != (int) Math.round(state.vin * 1000)) { sliderSync = true; vinSlider.setValue((int) Math.round(state.vin * 1000)); sliderSync = false; }
        cut.repaint(); curve.repaint();
    }

    static String fmt(double d) { return String.valueOf(d).replace('.', ','); }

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
        srcLbl.setText(link != null ? "Carte (" + portField.getText() + ")" : "Modèle");
    }

    void toggleConnection() {
        if (link != null) { link.close(); link = null; connectBtn.setText("Connecter"); logLine("Déconnecté"); updateMode(); return; }
        stopSweep();
        SerialLink l = new SerialLink(portField.getText());
        try {
            l.open(115200,
                    line -> SwingUtilities.invokeLater(() -> {
                        double[] m = CmosModel.parse(line);
                        if (m != null) { setVin(m[0], m[1]); return; }
                        if (line.startsWith("INFO,")) { if (!line.equals(lastInfo)) { lastInfo = line; logLine(line); } onInfo(line.trim().split(",")); }
                        else logLine(line);
                    }),
                    err -> SwingUtilities.invokeLater(() -> { logLine("Erreur : " + err); if (link != null) toggleConnection(); }));
            link = l; connectBtn.setText("Déconnecter"); logLine("Connecté à " + portField.getText() + " (115200 bauds)");
        } catch (Exception ex) {
            logLine("Connexion impossible : " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Impossible d'ouvrir " + portField.getText() + ".\nVérifiez le numéro du port (Gestionnaire de périphériques → Ports COM).",
                    "Port série", JOptionPane.WARNING_MESSAGE);
        }
        updateMode();
    }

    void onInfo(String[] f) {
        if (f.length < 3) return;
        boolean sim = f[1].equals("SIM");
        String src = switch (f[2]) { case "SWEEP" -> "balayage"; case "POT" -> "potentiomètre"; case "HIGH" -> "niveau haut"; case "LOW" -> "niveau bas"; default -> "valeur fixe"; };
        srcLbl.setText("Carte : " + (sim ? "simulation" : "mesure") + ", " + src);
        boardModeUpdating = true; boardMode.setSelectedIndex(sim ? 0 : 1); boardModeUpdating = false;
    }

    void send(String cmd) {
        try { link.send(cmd); logLine("→ " + cmd); } catch (Exception e) { logLine("Envoi impossible : " + e.getMessage()); }
    }

    void logLine(String s) { log.append(s + "\n"); log.setCaretPosition(log.getDocument().getLength()); }

    void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(recording.isEmpty() ? "courbe_modele_cmos.csv" : "mesures_cmos.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            w.print('﻿');
            w.println("horodatage;vin_V;vout_modele_V;id_A;vout_mesure_V;regime_NMOS;regime_PMOS");
            if (!recording.isEmpty()) recording.forEach(w::println);
            else for (int i = 0; i <= 200; i++) {
                CmosModel.State s = model.solve(model.vdd * i / 200);
                w.println(";" + fmt(s.vin) + ";" + fmt(s.vout) + ";" + fmt(s.id) + ";;" + s.regN.label + ";" + s.regP.label);
            }
            logLine("CSV enregistré : " + fc.getSelectedFile().getName());
        } catch (Exception e) { logLine("Export impossible : " + e.getMessage()); }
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
        vinSlider.setMajorTickSpacing(1100); vinSlider.setPaintTicks(true);
        p.add(vinSlider);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        r.add(new JLabel("Vin =")); r.add(vinLbl); r.add(levelBtn); r.add(sweepBtn);
        p.add(r);
        JPanel r2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r2.setAlignmentX(0);
        r2.add(potBtn); r2.add(clearBtn); p.add(r2);
        JPanel r3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r3.setAlignmentX(0);
        r3.add(new JLabel("Carte :")); r3.add(boardMode); p.add(r3);
        JPanel r4 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r4.setAlignmentX(0);
        r4.add(theoryBox); p.add(r4);
        p.add(note("Avec la carte : le curseur envoie SET,V, le balayage SET,SWEEP. La carte renvoie la mesure à tous les écrans (PC, téléphone, écran 4,3\")."));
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
        g.add(new JLabel("Courant Id")); g.add(idLbl);
        g.add(new JLabel("Seuil de basculement VM")); g.add(vmLbl);
        g.add(new JLabel("Source des données")); g.add(srcLbl);
        p.add(g);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r.add(recBtn); r.add(csvBtn); p.add(r);
        return p;
    }
    JPanel logPanel() {
        JPanel p = section("Journal de la liaison");
        log.setEditable(false); log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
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

    // ---------- coupe animée ----------
    final class CutPanel extends JPanel {
        final double[][] pn = new double[40][2], pp = new double[40][2];
        CutPanel() { Random r = new Random(1); for (int i = 0; i < 40; i++) { pn[i][0] = r.nextDouble(); pn[i][1] = r.nextDouble(); pp[i][0] = r.nextDouble(); pp[i][1] = r.nextDouble(); }
            setPreferredSize(new Dimension(760, 300)); setBackground(Color.WHITE); }
        void step() {
            double imax = model.solve(model.switchingPoint()).id; if (imax <= 0) imax = 1;
            move(pn, state.regN, state.vgs - model.vtn, imax); move(pp, state.regP, state.vsg - model.vtp, imax); repaint();
        }
        void move(double[][] ps, CmosModel.Region reg, double ov, double imax) {
            if (reg == CmosModel.Region.OFF || ov <= 0) return;
            double speed = 0.15 + 1.6 * state.id / imax;
            for (double[] p : ps) { p[0] += speed * 0.03; if (p[0] > 1) { p[0] -= 1; p[1] = Math.random(); } }
        }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double s = Math.min(getWidth() / 1000.0, getHeight() / 300.0);
            g.translate((getWidth() - 1000 * s) / 2, 0); g.scale(s, s);
            g.setColor(new Color(0xC9CED8)); g.fillRect(20, 150, 960, 130);
            g.setColor(new Color(0xE7C3BF)); g.fillRect(520, 150, 440, 95);
            g.setColor(new Color(0x1D2633)); g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.drawString("Substrat P", 40, 268); g.drawString("Caisson N", 840, 236);
            drawT(g, 80, true); drawT(g, 580, false);
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.BOLD, 14));
            center(g, "Drains reliés : Vout = " + F2.format(state.vout) + " V", 500, 30);
            center(g, "Grilles reliées : Vin = " + F2.format(state.vin) + " V", 500, 296);
        }
        void center(Graphics2D g, String t, int x, int y) { g.drawString(t, x - g.getFontMetrics().stringWidth(t) / 2, y); }
        void drawT(Graphics2D g, int x0, boolean n) {
            int sX = x0, dX = x0 + 260, gX = x0 + 110, gW = 150;
            Color col = n ? NMOS : PMOS; CmosModel.Region reg = n ? state.regN : state.regP;
            double ov = n ? state.vgs - model.vtn : state.vsg - model.vtp;
            double str = Math.max(0, Math.min(1, ov / (model.vdd - model.vtn)));
            g.setColor(n ? new Color(0x9DB8EF) : new Color(0xF2A7A1)); g.fillRect(sX, 150, 110, 40); g.fillRect(dX, 150, 110, 40);
            g.setColor(new Color(0x1D2633)); g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g.drawString(n ? "n+" : "p+", sX + 45, 175); g.drawString(n ? "n+" : "p+", dX + 45, 175);
            if (str > 0) { g.setColor(new Color(244, 211, 94, (int) (80 + 175 * str))); g.fillRect(gX, 150, gW, (int) (6 + 10 * str)); }
            g.setColor(new Color(0xF4ECC2)); g.fillRect(gX, 140, gW, 10);
            g.setColor(new Color(0x6B717C)); g.fillRect(gX, 100, gW, 40);
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.drawString("Grille", gX + 55, 125);
            g.setColor(new Color(0x9AA3B0)); g.fillRect(sX + 35, 110, 40, 40); g.fillRect(dX + 35, 110, 40, 40);
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(n ? "S (GND)" : "S (Vdd)", sX + 22, 104); g.drawString("D (Vout)", dX + 22, 104);
            g.setColor(col); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString(n ? "NMOS" : "PMOS", x0 + 140, 60);
            g.setColor(color(reg)); g.fill(new Ellipse2D.Double(x0 + 210, 46, 18, 18));
            g.setColor(Color.DARK_GRAY); g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.drawString(reg.label, x0 + 234, 60);
            for (int i = 0; i < 5; i++) {
                g.setColor(str > i / 5.0 ? new Color(244, 211, 94, (int) (90 + 165 * str)) : new Color(0x4B515B));
                g.fill(new Ellipse2D.Double(gX + 9 + i * 30, 80, 12, 12));
            }
            g.setColor(col);
            for (double[] p : n ? pn : pp) {
                double xx = sX + 55 + p[0] * (dX - sX);
                boolean inChan = xx > gX && xx < gX + gW;
                if (str <= 0 && inChan) continue;
                double yy = inChan ? 152 + p[1] * (4 + 10 * str) : 155 + p[1] * 30;
                g.fill(new Ellipse2D.Double(xx - 3, yy - 3, 6.4, 6.4));
            }
        }
    }

    // ---------- courbes ----------
    final class CurvePanel extends JPanel {
        CurvePanel() { setPreferredSize(new Dimension(760, 280)); setBackground(Color.WHITE); }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int L = 50, R = 60, T = 12, B = 34, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
            int N = 200; double[] vx = new double[N + 1], vo = new double[N + 1], ii = new double[N + 1]; double imax = 0;
            for (int i = 0; i <= N; i++) { CmosModel.State s = model.solve(model.vdd * i / N); vx[i] = s.vin; vo[i] = s.vout; ii[i] = s.id; imax = Math.max(imax, s.id); }
            imax = imax * 1.15; if (imax <= 0) imax = 1;
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (int k = 0; k <= 5; k++) {
                double v = model.vdd * k / 5; int x = L + (int) (v / model.vdd * pw), y = T + ph - (int) (v / model.vdd * ph);
                g.setColor(new Color(0xE3E7EE)); g.drawLine(x, T, x, T + ph); g.drawLine(L, y, L + pw, y);
                g.setColor(Color.GRAY); g.drawString(F1.format(v), x - 8, T + ph + 15); g.drawString(F1.format(v), L - 28, y + 4);
                g.drawString(String.valueOf(Math.round(imax * 1e6 * k / 5)), L + pw + 6, T + ph - (int) (ph * k / 5.0) + 4);
            }
            g.drawString("Vin (V)", L + pw / 2 - 15, h - 4); g.drawString("Vout (V)", 4, T + 10); g.drawString("Id (µA)", w - 50, T + 10);
            g.setStroke(new BasicStroke(2f));
            if (theoryBox.isSelected()) {
                g.setColor(SAT); poly(g, vx, ii, imax, L, T, pw, ph, true);
                g.setColor(ACCENT); poly(g, vx, vo, model.vdd, L, T, pw, ph, true);
            }
            // tracé : points voisins reliés (trou de plus de 3 tranches = pas de trait)
            g.setColor(LIN); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Map.Entry<Integer, Double> prev = null;
            for (Map.Entry<Integer, Double> e : trace.entrySet()) {
                int x = L + (int) (e.getKey() * 0.020 / model.vdd * pw), y = T + ph - (int) (e.getValue() / model.vdd * ph);
                if (prev != null && e.getKey() - prev.getKey() <= 3)
                    g.drawLine(L + (int) (prev.getKey() * 0.020 / model.vdd * pw), T + ph - (int) (prev.getValue() / model.vdd * ph), x, y);
                g.fill(new Ellipse2D.Double(x - 2.5, y - 2.5, 5, 5));
                prev = e;
            }
            g.setColor(PMOS);
            Double cur = trace.get((int) Math.round(state.vin * 1000 / 20));
            double cy = cur != null ? cur : state.vout;
            g.fill(new Ellipse2D.Double(L + state.vin / model.vdd * pw - 6, T + ph - cy / model.vdd * ph - 6, 12, 12));
            if (trace.isEmpty() && !theoryBox.isSelected()) { g.setColor(Color.GRAY); g.drawString("Bougez Vin (curseur, balayage ou potentiomètre) : la courbe se trace ici", L + 20, T + 30); }
        }
        void poly(Graphics2D g, double[] x, double[] y, double ymax, int L, int T, int pw, int ph, boolean b) {
            int n = x.length; int[] px = new int[n], py = new int[n];
            for (int i = 0; i < n; i++) { px[i] = L + (int) (x[i] / model.vdd * pw); py[i] = T + ph - (int) (y[i] / ymax * ph); }
            g.drawPolyline(px, py, n);
        }
    }
}
