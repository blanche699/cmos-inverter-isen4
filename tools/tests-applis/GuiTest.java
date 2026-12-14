package harness;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

/**
 * Banc de test de l'application PC (fr.isen.cmos.MainApp) : pilote l'interface Swing par reflexion
 * (champs et methodes de MainApp), prend des captures et ecrit les mesures dans <out>/gui_results.txt.
 *
 * Usage (sous xvfb-run) :
 *   java -cp <classes_app>:<classes_harness> harness.GuiTest <dossier_sortie> <harness_dir> [tests...]
 * Tests : sweep transient layout csv serial nan misc  (tous par defaut)
 * Les noms de champs utilises sont ceux de MainApp v0.3 ; un champ absent donne "N/A" sans arreter le banc.
 */
public final class GuiTest {
    static Object app; static JFrame frame; static File out; static File harnessDir; static PrintStream res;
    static final List<String> edtErrors = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] a) throws Exception {
        out = new File(a[0]); out.mkdirs(); harnessDir = new File(a[1]);
        new File(out, "captures").mkdirs();
        res = new PrintStream(new FileOutputStream(new File(out, "gui_results.txt"), true), true, StandardCharsets.UTF_8);
        List<String> tests = a.length > 2 ? Arrays.asList(a).subList(2, a.length) : List.of("sweep", "transient", "layout", "csv", "serial", "serialclose", "serialhangup", "nan", "misc");
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { edtErrors.add(t.getName() + ": " + e); log("EXCEPTION non interceptee (" + t.getName() + ") : " + e); });
        log("=== GuiTest " + new Date() + " locale=" + Locale.getDefault() + " ecran=" + Toolkit.getDefaultToolkit().getScreenSize() + " tests=" + tests);
        for (String t : tests) {
            try {
                newApp();
                switch (t) {
                    case "sweep": testSweep(); break;
                    case "transient": testTransient(); break;
                    case "layout": testLayout(); break;
                    case "csv": testCsv(); break;
                    case "serial": testSerial(); break;
                    case "serialclose": testSerialClose(); break;
                    case "serialhangup": testSerialHangup(); break;
                    case "nan": testNan(); break;
                    case "misc": testMisc(); break;
                    default: log("test inconnu " + t);
                }
            } catch (Throwable e) { log("ERREUR test " + t + " : " + e); e.printStackTrace(res); }
            finally { disposeApp(); }
        }
        log("Exceptions non interceptees pendant la campagne : " + edtErrors.size());
        System.exit(0);
    }

    // ------------------------------------------------------------------ utilitaires
    static void log(String s) { System.out.println(s); res.println(s); }
    static <T> T edt(Callable<T> c) throws Exception {
        final Object[] r = new Object[1]; final Exception[] ex = new Exception[1];
        SwingUtilities.invokeAndWait(() -> { try { r[0] = c.call(); } catch (Exception e) { ex[0] = e; } });
        if (ex[0] != null) throw ex[0];
        @SuppressWarnings("unchecked") T t = (T) r[0]; return t;
    }
    static void run(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
    static Field field(Object o, String n) throws NoSuchFieldException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(n);
    }
    static Object get(Object o, String n) { try { return field(o, n).get(o); } catch (Exception e) { return "N/A(" + n + ")"; } }
    static void set(Object o, String n, Object v) throws Exception { field(o, n).set(o, v); }
    static double d(Object o, String n) { Object v = get(o, n); return v instanceof Number ? ((Number) v).doubleValue() : Double.NaN; }
    static Object call(Object o, String n, Object... args) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            for (Method m : c.getDeclaredMethods())
                if (m.getName().equals(n) && m.getParameterCount() == args.length) { m.setAccessible(true); return m.invoke(o, args); }
        throw new NoSuchMethodException(n);
    }
    static <T> T comp(String n) { @SuppressWarnings("unchecked") T t = (T) get(app, n); return t; }
    static Object state() { return get(app, "state"); }
    static double vin() throws Exception { return edt(() -> d(state(), "vin")); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    static boolean firstApp = true;
    static void newApp() throws Exception {
        Class<?> c = Class.forName("fr.isen.cmos.MainApp");
        Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true);
        app = edt(() -> k.newInstance()); frame = (JFrame) app;
        run(() -> { frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE); frame.setVisible(true); });
        sleep(600);
        if (firstApp) { firstApp = false;
            log("Fenetre a l'ouverture : " + edt(frame::getBounds) + " ; taille minimale " + edt(frame::getMinimumSize) + " ; etat=" + edt(frame::getExtendedState)); }
    }
    /** Lance une action qui peut ouvrir une boite modale (ne bloque pas le banc). */
    static void async(Runnable r) { SwingUtilities.invokeLater(r); }
    /** Boites de dialogue ouvertes (titre + message) ; les ferme si close. */
    static List<String> dialogs(boolean close) throws Exception {
        return edt(() -> { List<String> l = new ArrayList<>();
            for (Window w : Window.getWindows()) if (w.isShowing() && w != frame && w instanceof Dialog) {
                JOptionPane op = find((Container) w, JOptionPane.class);
                l.add("[" + ((Dialog) w).getTitle() + "] " + (op == null ? "" : String.valueOf(op.getMessage()).replace("\n", " / ")));
                if (close) w.dispose();
            }
            return l; });
    }
    static List<String> waitShotClose(long ms, String shot) throws Exception {
        long t0 = System.currentTimeMillis();
        while (dialogs(false).isEmpty() && System.currentTimeMillis() - t0 < ms) sleep(100);
        shotScreen(shot);
        return dialogs(true);
    }
    static List<String> waitDialogs(long ms) throws Exception {
        long t0 = System.currentTimeMillis(); List<String> d;
        do { sleep(100); d = dialogs(false); } while (d.isEmpty() && System.currentTimeMillis() - t0 < ms);
        return dialogs(true);
    }
    /** Textes dessines par un composant, avec leur rectangle en pixels du composant (Graphics2D enregistreur). */
    static List<Object[]> texts(JComponent c) throws Exception {
        return edt(() -> { List<Object[]> l = new ArrayList<>();
            BufferedImage b = new BufferedImage(Math.max(1, c.getWidth()), Math.max(1, c.getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = b.createGraphics(); c.paint(new RecG(g, l)); g.dispose(); return l; });
    }
    /** Chevauchements entre textes : liste "a / b : aire px2". */
    static List<String> overlaps(List<Object[]> t) {
        List<String> r = new ArrayList<>();
        for (int i = 0; i < t.size(); i++) for (int j = i + 1; j < t.size(); j++) {
            Rectangle a = (Rectangle) t.get(i)[1], b = (Rectangle) t.get(j)[1];
            Rectangle x = a.intersection(b);
            // on retire 1 px de marge (lignes de base voisines)
            if (x.width > 1 && x.height > 1 && !t.get(i)[0].toString().isBlank() && !t.get(j)[0].toString().isBlank())
                r.add("'" + t.get(i)[0] + "' / '" + t.get(j)[0] + "' : " + (x.width * x.height) + " px2");
        }
        return r;
    }
    /** Part de la hauteur du composant occupee par le dessin (lignes contenant au moins un pixel non blanc). */
    static double drawnHeightFraction(JComponent c) throws Exception {
        BufferedImage img = edt(() -> { BufferedImage bi = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = bi.createGraphics(); c.paint(g); g.dispose(); return bi; });
        int first = -1, last = -1;
        for (int y = 0; y < img.getHeight(); y++) { boolean any = false;
            for (int x = 0; x < img.getWidth() && !any; x++) { int p = img.getRGB(x, y) & 0xFFFFFF; if (p != 0xFFFFFF) any = true; }
            if (any) { if (first < 0) first = y; last = y; } }
        return first < 0 ? 0 : (last - first + 1) / (double) img.getHeight();
    }
    static void disposeApp() {
        try { run(() -> { Object l = get(app, "link"); if (l instanceof Closeable) try { ((Closeable) l).close(); } catch (IOException ignored) { } frame.dispose(); }); } catch (Exception ignored) { }
        sleep(300);
    }
    static void shotComponent(Component c, String name) throws Exception {
        BufferedImage img = edt(() -> { BufferedImage b = new BufferedImage(Math.max(1, c.getWidth()), Math.max(1, c.getHeight()), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = b.createGraphics(); c.paint(g); g.dispose(); return b; });
        ImageIO.write(img, "png", new File(out, "captures/" + name + ".png")); log("  capture : captures/" + name + ".png");
    }
    static void shotScreen(String name) throws Exception {
        sleep(400);
        Rectangle r = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        BufferedImage img = new Robot().createScreenCapture(r);
        ImageIO.write(img, "png", new File(out, "captures/" + name + ".png")); log("  capture ecran : captures/" + name + ".png (" + r.width + "x" + r.height + ")");
    }

    // ------------------------------------------------------------------ ANO-01 / PC-11 / PC-12 : balayage auto
    static void testSweep() throws Exception {
        log("\n[SWEEP] ANO-01 : balayage automatique");
        JButton sweepBtn = comp("sweepBtn");
        run(sweepBtn::doClick);
        List<Double> v = new ArrayList<>();
        long t0 = System.currentTimeMillis();
        while (System.currentTimeMillis() - t0 < 14000) { v.add(vin()); sleep(100); }
        double max = Collections.max(v), min = Collections.min(v.subList(v.size() / 2, v.size()));
        int distinct = (int) v.stream().distinct().count();
        int reversals = 0; for (int i = 2; i < v.size(); i++) { double d1 = v.get(i - 1) - v.get(i - 2), d2 = v.get(i) - v.get(i - 1); if (d1 * d2 < 0) reversals++; }
        log(String.format(Locale.ROOT, "  14 s apres 1 clic : %d valeurs distinctes de Vin sur %d echantillons, max=%.3f V, min (2e moitie)=%.3f V, inversions=%d, bouton='%s'",
                distinct, v.size(), max, min, reversals, edt(sweepBtn::getText)));
        log("  echantillons Vin (toutes les 0,5 s) : " + sample(v, 5));
        log("  VERDICT ANO-01 (balayage continu) : " + (distinct > 50 && max > 3.2 ? "CORRIGE" : "ENCORE PRESENT"));
        // vitesse reelle : pas de 22 mV toutes les 40 ms attendu = 0,55 V/s -> 6 s par aller
        // PC-12 : l'utilisateur deplace le curseur (vrai glisser a la souris avec java.awt.Robot)
        JSlider s = comp("vinSlider");
        Point p = edt(() -> { Point q = s.getLocationOnScreen(); return new Point(q.x + s.getWidth() / 2, q.y + s.getHeight() / 2 - 6); });
        Robot r = new Robot(); r.setAutoDelay(30);
        r.mouseMove(p.x, p.y); r.mousePress(InputEvent.BUTTON1_DOWN_MASK); r.mouseMove(p.x + 20, p.y); r.mouseMove(p.x + 40, p.y); r.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        sleep(300);
        double a1 = vin(); sleep(1500); double a2 = vin();
        log(String.format(Locale.ROOT, "  PC-12 : apres un glisser du curseur, Vin=%.3f puis %.3f V 1,5 s plus tard ; sweepTimer=%s ; bouton='%s'",
                a1, a2, edt(() -> get(app, "sweepTimer")), edt(sweepBtn::getText)));
        log("  VERDICT PC-12 (le curseur arrete le balayage) : " + (Math.abs(a1 - a2) < 1e-9 && edt(() -> get(app, "sweepTimer")) == null ? "OK" : "KO"));
        // arret par le bouton
        run(sweepBtn::doClick); sleep(1000); double b1 = vin(); run(sweepBtn::doClick); sleep(1000); double b2 = vin(); sleep(1000); double b3 = vin();
        log(String.format(Locale.ROOT, "  Arret par le bouton : Vin=%.3f (en marche) -> %.3f -> %.3f V (apres arret) ; sweepTimer=%s",
                b1, b2, b3, edt(() -> get(app, "sweepTimer"))));
        log("  VERDICT arret par le bouton : " + (Math.abs(b2 - b3) < 1e-9 ? "OK" : "KO"));
        // Niveau HAUT pendant le balayage
        run(sweepBtn::doClick); sleep(500); run(() -> ((JButton) comp("levelBtn")).doClick()); double c1 = vin(); sleep(800); double c2 = vin();
        log(String.format(Locale.ROOT, "  Bouton Niveau pendant le balayage : Vin=%.3f puis %.3f V (balayage arrete=%s)", c1, c2, edt(() -> get(app, "sweepTimer")) == null));
        // balayage en mode charge/decharge : est-il possible et que trace-t-on ?
        run(() -> ((JCheckBox) comp("transientBox")).doClick());
        log("  En mode charge/decharge : bouton balayage actif=" + edt(sweepBtn::isEnabled) + ", curseur actif=" + edt(() -> ((JSlider) comp("vinSlider")).isEnabled()));
        double vb = vin();
        run(sweepBtn::doClick); sleep(3000);
        log(String.format(Locale.ROOT, "  clic sur balayage en mode charge/decharge : Vin %.3f -> %.3f V", vb, vin()));
        log(String.format(Locale.ROOT, "  Balayage en mode charge/decharge : Vin=%.3f, Vout=%.3f, taille trace=%s, tp=%s (le balayage reste actif=%s)",
                vin(), edt(() -> d(state(), "vout")), edt(() -> ((List<?>) get(app, "trace")).size()), edt(() -> get(app, "tpNs")), edt(() -> get(app, "sweepTimer")) != null));
        run(sweepBtn::doClick);
        // taille du trace en direct apres balayages repetes (croissance memoire)
        run(() -> ((JCheckBox) comp("transientBox")).doClick());
        run(() -> { try { for (int i = 0; i < 20000; i++) call(app, "setVin", (i % 3301) / 1000.0, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } });
        log("  vtrace apres 20 000 appels setVin : " + edt(() -> ((Map<?, ?>) get(app, "vtrace")).size()) + " entrees (borne attendue 166)");
    }
    static String sample(List<Double> v, int every) { StringBuilder b = new StringBuilder(); for (int i = 0; i < v.size(); i += every) b.append(String.format(Locale.ROOT, "%.3f ", v.get(i))); return b.toString(); }

    // ------------------------------------------------------------------ ANO-02, PC-18..21 : charge / decharge
    static void testTransient() throws Exception {
        log("\n[TRANSIENT] PC-18..PC-21, ANO-02 : charge / decharge de C_L");
        double[][] cfg = { { 200, 200, 100 }, { 200, 80, 100 }, { 200, 200, 200 }, { 80, 200, 100 } };
        String[] lbl = { "defaut", "kp=80", "C_L=200 fF", "kn=80" };
        double[][] expected = { { 0.224, 0.224 }, { 0.224, 0.559 }, { 0.447, 0.447 }, { 0.559, 0.224 } };
        for (int c = 0; c < cfg.length; c++) {
            final int cc = c;
            run(() -> { ((JSpinner) comp("knSp")).setValue(cfg[cc][0]); ((JSpinner) comp("kpSp")).setValue(cfg[cc][1]); ((JSpinner) comp("clSp")).setValue(cfg[cc][2]); ((JSpinner) comp("vthSp")).setValue(0.7); });
            if (!edt(() -> ((JCheckBox) comp("transientBox")).isSelected())) run(() -> ((JCheckBox) comp("transientBox")).doClick());
            // le temps simule depend de tick(0.030) : on appelle tick dans un seul invokeAndWait pour ne pas etre perturbe par le Timer reel
            run(() -> { try { call(app, "setVin", 0.0, Double.NaN); for (int i = 0; i < 2000; i++) call(app, "tick", 0.030); } catch (Exception e) { throw new RuntimeException(e); } });
            double[] tp = new double[2];
            for (int dir = 0; dir < 2; dir++) {
                final int dd = dir;
                tp[dir] = edt(() -> { ((JButton) comp("levelBtn")).doClick(); for (int i = 0; i < 400; i++) call(app, "tick", 0.030); return d(app, "tpNs"); });
                if (c == 0) {
                    shotComponent(((JComponent) comp("cut")), "transient_coupe_" + (dd == 0 ? "decharge" : "charge") + "_12s");
                    shotComponent(((JComponent) comp("curve")).getParent(), "transient_courbe_" + (dd == 0 ? "decharge" : "charge"));
                }
                double ref = refTp(cfg[cc][0] * 1e-6, cfg[cc][1] * 1e-6, cfg[cc][2] * 1e-15, dd == 0);
                log(String.format(Locale.ROOT, "  %-10s %-9s tp app=%.4f ns  attendu (rapport)=%.3f  reference RK4 independante=%.4f ns  ecart=%.2f %%",
                        lbl[c], dd == 0 ? "decharge" : "charge", tp[dir], expected[c][dir], ref, 100 * (tp[dir] - ref) / ref));
            }
        }
        // ANO-02 : libelle de la jauge apres la transition, en fonction du temps ecoule
        run(() -> { ((JSpinner) comp("knSp")).setValue(200.0); ((JSpinner) comp("kpSp")).setValue(200.0); ((JSpinner) comp("clSp")).setValue(100.0); });
        // libelle reellement dessine (Graphics2D enregistreur) et temps pour atteindre "stable"
        for (int dir = 0; dir < 2; dir++) {
            run(() -> ((JButton) comp("levelBtn")).doClick());
            String first = null; double tStable = -1; String lab = "";
            for (int sec = 1; sec <= 600; sec++) {
                run(() -> { try { for (int i = 0; i < 33; i++) call(app, "tick", 0.030); } catch (Exception e) { throw new RuntimeException(e); } });
                lab = texts(comp("cut")).stream().map(o -> o[0].toString()).filter(s -> s.startsWith("C_L")).findFirst().orElse("(pas de jauge)");
                if (first == null) first = lab;
                if (lab.contains("stable")) { tStable = sec * 0.99; break; }
            }
            log(String.format(Locale.ROOT, "  Jauge (%s) : libelle a ~1 s = '%s' ; 'stable' atteint apres %s ; libelle final '%s'",
                    dir == 0 ? "decharge" : "charge", first, tStable < 0 ? "JAMAIS (600 s)" : String.format(Locale.ROOT, "%.0f s d'ecran", tStable), lab));
        }
        for (int dir = 0; dir < 2; dir++) {
            run(() -> ((JButton) comp("levelBtn")).doClick());
            StringBuilder sb = new StringBuilder();
            int[] at = { 33, 100, 333, 1000, 2000, 4000, 10000, 20000 };
            int done = 0;
            for (int n : at) {
                final int k = n - done; done = n;
                String r = edt(() -> { for (int i = 0; i < k; i++) call(app, "tick", 0.030); Object s = state();
                    double iP = d(s, "idP"), iN = d(s, "idN"), vo = d(s, "vout"), vdd = 3.3;
                    return String.format(Locale.ROOT, "(Vout=%.17g, iN=%.2e, iP=%.2e A)", vo, iN, iP); });
                String lab = texts(comp("cut")).stream().map(o -> o[0].toString()).filter(x -> x.startsWith("C_L")).findFirst().orElse("?");
                sb.append(String.format(Locale.ROOT, "\n    apres %5.0f s ecran : '%s' ", n * 0.030, lab)).append(r);
            }
            log("  Jauge C_L, " + (dir == 0 ? "decharge (Vin->Vdd)" : "charge (Vin->0)") + " :" + sb);
            shotComponent(((JComponent) comp("cut")), "ANO02_jauge_" + (dir == 0 ? "decharge" : "charge") + "_600s");
        }
        // croissance de la liste trace
        log("  taille de la liste trace apres 20 000 pas : " + edt(() -> ((List<?>) get(app, "trace")).size()) + " (bornee par windowNs)");
        // windowNs ne diminue jamais (axe des temps)
        run(() -> ((JSpinner) comp("kpSp")).setValue(20.0)); double w1 = edt(() -> d(app, "windowNs"));
        run(() -> ((JSpinner) comp("kpSp")).setValue(200.0)); double w2 = edt(() -> d(app, "windowNs"));
        log(String.format(Locale.ROOT, "  windowNs : kp=20 -> %.3f ns ; retour kp=200 -> %.3f ns (valeur attendue 4,5*tau=%.3f ns) ; points de trace apres le changement=%s",
                w1, w2, 4.5 * 0.48817, edt(() -> ((List<?>) get(app, "trace")).size())));
        // libelle "Ralenti" (ANO-07)
        JLabel slow = comp("slowLbl");
        log(String.format(Locale.ROOT, "  ANO-07 libelle ralenti : largeur preferee=%d px, largeur affichee=%d px, texte='%s' -> %s",
                edt(() -> slow.getPreferredSize().width), edt(slow::getWidth), edt(slow::getText),
                edt(() -> slow.getPreferredSize().width > slow.getWidth()) ? "TRONQUE" : "entier"));
        // tp affiche apres un changement de parametre : reste l'ancien ?
        run(() -> ((JSpinner) comp("clSp")).setValue(500.0));
        log("  apres C_L=500 fF sans nouvelle transition, tp affiche = " + edt(() -> ((JLabel) comp("tpLbl")).getText()) + " (valeur de l'ancienne transition)");
        shotScreen("transient_ecran");
    }
    /** tp de reference : integration RK4 a pas tres fin de dVout/dt = (Ip - In)/C_L, avec les equations du PROTOCOLE. */
    static double refTp(double kn, double kp, double cl, boolean discharge) {
        double vdd = 3.3, vt = 0.7, lam = 0.05, vin = discharge ? vdd : 0, v = discharge ? vdd : 0, t = 0, h = 1e-15;
        while (true) {
            double k1 = f(vin, v, kn, kp, cl), k2 = f(vin, v + h / 2 * k1, kn, kp, cl), k3 = f(vin, v + h / 2 * k2, kn, kp, cl), k4 = f(vin, v + h * k3, kn, kp, cl);
            double nv = v + h / 6 * (k1 + 2 * k2 + 2 * k3 + k4);
            if ((v - vdd / 2) * (nv - vdd / 2) <= 0) return (t + h * (v - vdd / 2) / (v - nv)) * 1e9;
            v = nv; t += h;
        }
    }
    static double I(double vov, double vds, double k) { double lam = 0.05; if (vov <= 0 || vds <= 0) return 0; return vds < vov ? k * (vov * vds - vds * vds / 2) * (1 + lam * vds) : 0.5 * k * vov * vov * (1 + lam * vds); }
    static double f(double vin, double v, double kn, double kp, double cl) { return (I(3.3 - vin - 0.7, 3.3 - v, kp) - I(vin - 0.7, v, kn)) / cl; }

    // ------------------------------------------------------------------ ANO-03/04/05/12/13 : mise en page
    static void testLayout() throws Exception {
        log("\n[LAYOUT] ANO-03/04/05/12/13");
        Dimension min = edt(frame::getMinimumSize);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        log("  taille minimale imposee : " + min.width + "x" + min.height + " ; ecran : " + scr.width + "x" + scr.height);
        int[][] sizes = { { 1366, 768 }, { 1024, 768 }, { 1000, 680 }, { 800, 600 } };
        for (int[] sz : sizes) {
            if (sz[0] > scr.width || sz[1] > scr.height) continue;
            run(() -> { frame.setExtendedState(JFrame.NORMAL); frame.setBounds(0, 0, sz[0], sz[1]); frame.validate(); });
            sleep(700);
            Rectangle b = edt(frame::getBounds);
            JComponent cut = comp("cut");
            Dimension cs = edt(cut::getSize);
            double frac = drawnHeightFraction(cut);
            JButton csv = comp("csvBtn");
            boolean csvVisible = edt(() -> { JViewport vp = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, csv);
                return vp.getViewRect().contains(SwingUtilities.convertRectangle(csv.getParent(), csv.getBounds(), vp.getView())); });
            Rectangle onScreen = edt(() -> { Point q = csv.getLocationOnScreen(); return new Rectangle(q, csv.getSize()); });
            boolean csvOnScreen = new Rectangle(scr).contains(onScreen) && csvVisible;
            JComponent curve = comp("curve");
            List<String> ovc = overlaps(texts(curve)), ovk = overlaps(texts(cut));
            log(String.format(Locale.ROOT, "  demande %dx%d -> fenetre reelle %dx%d ; hors ecran en bas %d px ; coupe %dx%d, dessin sur %.0f %% de la hauteur ; 'Exporter CSV' visible sans defiler : %s ; courbe %dx%d ; textes qui se chevauchent : courbe %s, coupe %s",
                    sz[0], sz[1], b.width, b.height, Math.max(0, b.y + b.height - scr.height), cs.width, cs.height, frac * 100, csvOnScreen ? "oui" : "NON",
                    edt(curve::getWidth), edt(curve::getHeight), ovc, ovk));
            shotScreen("layout_" + sz[0] + "x" + sz[1]);
        }
        run(() -> { frame.setBounds(0, 0, Math.min(1366, scr.width), Math.min(768, scr.height)); frame.validate(); });
        sleep(500);
        // ANO-04 avec la courbe theorique affichee
        run(() -> ((JCheckBox) comp("theoryBox")).doClick());
        sleep(300);
        List<Object[]> tc = texts(comp("curve"));
        log("  ANO-04 (courbe theorique, fenetre " + edt(frame::getWidth) + "x" + edt(frame::getHeight) + ") : chevauchements de textes = " + overlaps(tc));
        shotComponent(((JComponent) comp("curve")).getParent(), "ANO04_courbe_theorie");
        // ANO-13 : porteurs (pixels de couleur pleine) dans le cadre des etiquettes n+/p+ reellement dessinees
        run(() -> { try { call(app, "setVin", 1.65, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } });
        JComponent cut = comp("cut");
        List<Rectangle> boxes = new ArrayList<>();
        // cadre du texte reduit de 2 px de chaque cote (les boites de police debordent un peu des glyphes)
        for (Object[] o : texts(cut)) if (o[0].equals("n+") || o[0].equals("p+")) { Rectangle r = new Rectangle((Rectangle) o[1]); r.grow(-2, -2); boxes.add(r); }
        int over = 0, frames = 40;
        for (int i = 0; i < frames; i++) {
            sleep(120);
            BufferedImage img = edt(() -> { BufferedImage bi = new BufferedImage(cut.getWidth(), cut.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = bi.createGraphics(); cut.paint(g); g.dispose(); return bi; });
            boolean hit = false;
            for (Rectangle r : boxes) for (int x = r.x; x < r.x + r.width && !hit; x++) for (int y = r.y; y < r.y + r.height && !hit; y++)
                if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() && isCarrier(new Color(img.getRGB(x, y)))) hit = true;
            if (hit) over++;
        }
        log(String.format("  ANO-13 : %d etiquettes n+/p+ trouvees ; %d images sur %d ont un porteur (couleur pleine) dans le cadre d'une etiquette", boxes.size(), over, frames));
        shotComponent(cut, "ANO13_coupe_1V65");
        // AM-01
        run(() -> { try { call(app, "setVin", 1.646, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } });
        log("  AM-01 : Vin reel 1,646 V -> Vin affiche '" + edt(() -> ((JLabel) comp("vinLbl")).getText()) + "', Vout '" + edt(() -> ((JLabel) comp("voutLbl")).getText())
                + "', VM '" + edt(() -> ((JLabel) comp("vmLbl")).getText()) + "', coupe : " + texts(cut).stream().map(o -> o[0].toString()).filter(s -> s.contains("reli")).toList());
        shotScreen("layout_vin1646");
    }
    static boolean isCarrier(Color c) {
        // NMOS 0x2F6FDF / PMOS 0xD6453D, avec anticrenelage
        return (Math.abs(c.getRed() - 0x2F) < 30 && Math.abs(c.getGreen() - 0x6F) < 30 && Math.abs(c.getBlue() - 0xDF) < 30)
            || (Math.abs(c.getRed() - 0xD6) < 30 && Math.abs(c.getGreen() - 0x45) < 30 && Math.abs(c.getBlue() - 0x3D) < 30);
    }

    // ------------------------------------------------------------------ ANO-08/09/11 : exports CSV
    static String lastChoices = "";
    /** Lance l'export ; si l'application demande quoi exporter, choisit l'option qui commence par 'choice'. */
    static void exportTo(File f, String choice) throws Exception {
        SwingUtilities.invokeLater(() -> { try { call(app, "exportCsv"); } catch (Exception e) { log("  exportCsv : " + e); } });
        JFileChooser fc = null; lastChoices = "(pas de question)";
        for (int i = 0; i < 60 && fc == null; i++) {
            sleep(100);
            Object[] r = edt(() -> { for (Window w : Window.getWindows()) if (w.isShowing() && w instanceof JDialog) {
                JFileChooser c = find((Container) w, JFileChooser.class); if (c != null) return new Object[] { c };
                JOptionPane op = find((Container) w, JOptionPane.class); JComboBox<?> cb = op == null ? null : find(op, JComboBox.class);
                if (cb != null) { List<String> items = new ArrayList<>(); Object pick = null;
                    for (int k = 0; k < cb.getItemCount(); k++) { items.add(String.valueOf(cb.getItemAt(k))); if (pick == null && String.valueOf(cb.getItemAt(k)).startsWith(choice)) pick = cb.getItemAt(k); }
                    lastChoices = items + " -> choisi : " + pick;
                    if (pick == null) { w.dispose(); return new Object[] { "annule" }; }
                    cb.setSelectedItem(pick); okButton(op).doClick(); return null; }
            } return null; });
            if (r != null && r[0] instanceof JFileChooser) fc = (JFileChooser) r[0];
            if (r != null && "annule".equals(r[0])) { log("  question d'export : " + lastChoices + " (option '" + choice + "' absente)"); return; }
        }
        log("  question d'export : " + lastChoices);
        if (fc == null) { log("  boite de dialogue d'enregistrement introuvable"); return; }
        final JFileChooser ffc = fc;
        String proposed = edt(() -> ffc.getSelectedFile() == null ? "?" : ffc.getSelectedFile().getName());
        log("  nom propose par l'application : " + proposed);
        run(() -> { ffc.setSelectedFile(f); ffc.approveSelection(); });
        sleep(800);
    }
    static void exportTo(File f) throws Exception { exportTo(f, ""); }
    /** Bouton OK d'une JOptionPane (pas la fleche d'une liste deroulante, qui est aussi un JButton). */
    static JButton okButton(Container c) {
        String ok = UIManager.getString("OptionPane.okButtonText", Locale.getDefault());
        for (Component x : c.getComponents()) {
            if (x instanceof JButton && ((JButton) x).getText() != null && (((JButton) x).getText().equals(ok) || ((JButton) x).getText().equalsIgnoreCase("OK"))) return (JButton) x;
            if (x instanceof Container) { JButton b = okButton((Container) x); if (b != null) return b; }
        }
        return null;
    }
    static <T> T find(Container c, Class<T> k) {
        for (Component x : c.getComponents()) { if (k.isInstance(x)) return k.cast(x); if (x instanceof Container) { T t = find((Container) x, k); if (t != null) return t; } }
        return null;
    }
    static void analyseCsv(File f, String what) throws Exception {
        if (!f.exists()) { log("  " + what + " : FICHIER ABSENT"); return; }
        byte[] raw = Files.readAllBytes(f.toPath());
        String txt = new String(raw, StandardCharsets.UTF_8);
        boolean bom = raw.length > 3 && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF;
        String[] lines = txt.replace("﻿", "").split("\r?\n");
        int sci = 0, longDec = 0, cells = 0, maxDec = 0; Set<Integer> cols = new TreeSet<>(); Set<Integer> decs = new TreeSet<>();
        String exSci = null, exLong = null;
        for (int i = 1; i < lines.length; i++) {
            String[] c = lines[i].split(";", -1); cols.add(c.length);
            for (String v : c) {
                if (!v.matches("-?[0-9].*")) continue; cells++;
                if (v.matches(".*[0-9][Ee]-?[0-9]+")) { sci++; if (exSci == null) exSci = v; }
                int k = v.indexOf(','); if (k >= 0 && !v.contains(":")) { int nd = v.replaceAll("[Ee].*", "").length() - k - 1; decs.add(nd); maxDec = Math.max(maxDec, nd); if (nd > 10) { longDec++; if (exLong == null) exLong = v; } }
            }
        }
        log(String.format("  %s : %d octets, BOM UTF-8=%s, fins de ligne=%s, en-tete='%s', %d lignes de donnees, colonnes par ligne=%s",
                what, raw.length, bom, txt.contains("\r\n") ? "CRLF" : "LF", lines[0], lines.length - 1, cols));
        log(String.format("     %d cellules numeriques : %d en notation scientifique (ex. %s), %d avec plus de 10 decimales (ex. %s), nombres de decimales observes=%s",
                cells, sci, exSci, longDec, exLong, decs));
        log("     3 premieres lignes : " + String.join(" | ", Arrays.copyOfRange(lines, 0, Math.min(4, lines.length))));
        Files.copy(f.toPath(), new File(out, "csv_" + f.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
    static void testCsv() throws Exception {
        log("\n[CSV] ANO-08, ANO-09, ANO-11, NEW-04");
        File dir = new File(out, "csv_tmp"); dir.mkdirs();
        File f1 = new File(dir, "courbe_modele_cmos.csv"); f1.delete();
        exportTo(f1, "Courbe"); analyseCsv(f1, "Courbe statique");
        run(() -> ((JButton) comp("recBtn")).doClick());
        for (int i = 0; i <= 20; i++) { final double v = 1.5 + i * 0.01; run(() -> { try { call(app, "setVin", v, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } }); sleep(7); }
        run(() -> ((JButton) comp("recBtn")).doClick());
        File f2 = new File(dir, "mesures_cmos.csv"); f2.delete(); exportTo(f2, "Enregistrement"); analyseCsv(f2, "Enregistrement");
        // NEW-04 : apres un enregistrement, on demande la courbe du modele
        File f3 = new File(dir, "apres_enregistrement.csv"); f3.delete(); exportTo(f3, "Courbe");
        log("  NEW-04 : export 'courbe du modele' APRES un enregistrement : " + (f3.exists() ? "en-tete='" + Files.readAllLines(f3.toPath()).get(0).replace("\uFEFF", "") + "', lignes=" + (Files.readAllLines(f3.toPath()).size() - 1) + " (201 attendues)" : "fichier absent"));
        run(() -> ((JCheckBox) comp("transientBox")).doClick());
        run(() -> { try { ((JButton) comp("levelBtn")).doClick(); for (int i = 0; i < 300; i++) call(app, "tick", 0.030); } catch (Exception e) { throw new RuntimeException(e); } });
        File f4 = new File(dir, "charge_decharge_cmos.csv"); f4.delete(); exportTo(f4, "Charge");
        log("  NEW-04 : export 'charge/decharge' APRES un enregistrement : " + (f4.exists() ? "en-tete='" + Files.readAllLines(f4.toPath()).get(0).replace("\uFEFF", "") + "'" : "fichier absent"));
        analyseCsv(f4, "Charge/decharge");
        // annulation de la question
        SwingUtilities.invokeLater(() -> { try { call(app, "exportCsv"); } catch (Exception e) { } });
        List<String> q = waitDialogs(3000);
        log("  annulation de la question d'export (fermeture) -> boites ouvertes puis fermees : " + q + " ; autre boite ensuite : " + waitDialogs(1500));
        // ANO-11 : export impossible (dossier en lecture seule : /proc, refuse meme a root)
        exportTo(new File("/proc/cmos_test_impossible.csv"), "Courbe");
        List<String> d = waitShotClose(3000, "ANO11_export_echoue");
        String logTxt = edt(() -> ((JTextArea) comp("log")).getText());
        log("  ANO-11 : export vers un emplacement non inscriptible -> boites de dialogue : " + d
                + " ; journal : '" + logTxt.lines().filter(l -> l.contains("Export")).findFirst().orElse("(rien)") + "'");
    }

    // ------------------------------------------------------------------ liaison serie (carte simulee sur pty)
    static Process board; static BufferedWriter boardIn; static final List<String> rx = Collections.synchronizedList(new ArrayList<>());
    static String startBoard() throws Exception {
        board = new ProcessBuilder("python3", new File(harnessDir, "fake_board.py").getPath()).redirectErrorStream(true).start();
        BufferedReader br = new BufferedReader(new InputStreamReader(board.getInputStream(), StandardCharsets.UTF_8));
        String pts = br.readLine();
        Thread t = new Thread(() -> { try { String l; while ((l = br.readLine()) != null) rx.add(l); } catch (IOException ignored) { } }); t.setDaemon(true); t.start();
        boardIn = new BufferedWriter(new OutputStreamWriter(board.getOutputStream(), StandardCharsets.UTF_8));
        return pts;
    }
    static void boardCmd(String c) throws Exception { boardIn.write(c + "\n"); boardIn.flush(); sleep(250); }
    static String snap() throws Exception {
        return edt(() -> String.format("Vin='%s' Vout='%s' Id='%s' regN='%s' regP='%s' src='%s' connecte=%s",
                ((JLabel) comp("vinLbl")).getText(), ((JLabel) comp("voutLbl")).getText(), ((JLabel) comp("idLbl")).getText(),
                ((JLabel) comp("regN")).getText(), ((JLabel) comp("regP")).getText(), ((JLabel) comp("srcLbl")).getText(), get(app, "link") != null));
    }
    static void testSerial() throws Exception {
        log("\n[SERIAL] SerialLink + analyse des lignes (carte simulee sur pseudo-terminal)");
        String pts = startBoard();
        log("  port simule : " + pts);
        run(() -> { ((JComboBox<?>) comp("modeBox")).setSelectedIndex(1); ((JTextField) comp("portField")).setText(pts); ((JButton) comp("connectBtn")).doClick(); });
        sleep(800);
        log("  connexion : " + snap());
        String[] lines = { "CMOS,1650", "CMOS,1000,1200", "CMOS,abc", "", "CMOS,,,", "CMOS,", "CMOS,16", "CMOS,NaN", "CMOS,-500,99999",
                "CMOS,1650,abc", "CMOS,1650d", "CMOS,1e3", "CMOS, 1650 , 1700", "CMOS,5500", "CMOS,5501", "CMOS,99999", "CMOS,1650,", "ERR,COMMANDE", "INFO,SIM,SWEEP", "INFO,MES", "INFO,MES,POT", "Nom de périphérique non autorisé", "CMOS,1650,1712" };
        for (String l : lines) {
            int errs = edtErrors.size();
            boardCmd("W " + l);
            log(String.format("  reçu '%s' -> %s%s", l, snap(), edtErrors.size() > errs ? "  !! EXCEPTION : " + edtErrors.get(edtErrors.size() - 1) : ""));
        }
        shotScreen("serial_apres_lignes_malformees");
        // ligne decoupee en deux paquets
        boardCmd("B 434d4f532c"); boardCmd("B 3830300a");
        log("  ligne envoyee en 2 paquets 'CMOS,' + '800\\n' -> " + snap());
        // octets latin-1 (accent) : comment le texte est-il decode ?
        boardCmd("B " + hex("Arrêt\n".getBytes(StandardCharsets.UTF_8)));
        boardCmd("B " + hex("Arrêt\n".getBytes(StandardCharsets.ISO_8859_1)));
        String lt = edt(() -> ((JTextArea) comp("log")).getText());
        log("  journal (2 dernieres lignes) pour 'Arrêt' envoye en UTF-8 puis en Latin-1 : " + lt.lines().skip(Math.max(0, lt.lines().count() - 2)).toList());
        // NEW-16 : balayage commande a la carte
        boardCmd("W INFO,SIM,SWEEP");
        log("  apres 'INFO,SIM,SWEEP' : bouton balayage='" + edt(() -> ((JButton) comp("sweepBtn")).getText()) + "'");
        rx.clear(); run(() -> ((JButton) comp("sweepBtn")).doClick()); sleep(400);
        log("  clic sur ce bouton -> commande envoyee : " + new ArrayList<>(rx));
        boardCmd("W INFO,MES,POT");
        // commandes envoyees par l'application
        rx.clear();
        run(() -> ((JButton) comp("levelBtn")).doClick()); sleep(300);
        run(() -> ((JButton) comp("sweepBtn")).doClick()); sleep(300);
        run(() -> ((JButton) comp("potBtn")).doClick()); sleep(300);
        run(() -> ((JComboBox<?>) comp("boardMode")).setSelectedIndex(1)); sleep(300);
        run(() -> ((JSlider) comp("vinSlider")).setValue(2500)); sleep(300);
        run(() -> ((JSlider) comp("vinSlider")).setValue(2510)); sleep(300);
        log("  commandes recues par la carte : " + new ArrayList<>(rx) + " (le dernier deplacement de 10 mV n'est pas envoye si < 25 mV d'ecart)");
        // flot a 10 Hz pendant 5 s : perte de lignes ?
        rx.clear();
        int n = 0;
        for (int i = 0; i < 50; i++) { boardIn.write("W CMOS," + (i * 60) + "\n"); n++; } boardIn.flush(); sleep(1500);
        log("  apres une rafale de 50 lignes : dernier Vin affiche " + snap());
        // debranchement
        boardCmd("CLOSE"); sleep(300);
        List<String> lost = waitShotClose(3000, "serial_liaison_perdue");
        log("  boites de dialogue apres debranchement : " + lost);
        String lt2 = edt(() -> ((JTextArea) comp("log")).getText());
        log("  apres debranchement (fermeture du maitre pty) : " + snap() + " ; journal : " + lt2.lines().skip(Math.max(0, lt2.lines().count() - 2)).toList());
        shotScreen("serial_apres_debranchement");
        // port inexistant sous Linux : RandomAccessFile(...,"rw") cree un fichier ordinaire
        File cwd = new File(System.getProperty("user.dir"));
        File fake = new File(cwd, "COM3"); fake.delete();
        async(() -> { ((JTextField) comp("portField")).setText("COM3"); if (get(app, "link") != null) ((JButton) comp("connectBtn")).doClick(); ((JButton) comp("connectBtn")).doClick(); });
        List<String> dd = waitDialogs(3000);
        log("  port 'COM3' saisi sous Linux : fichier ordinaire cree=" + fake.exists() + " ; " + snap() + " ; bouton='" + edt(() -> ((JButton) comp("connectBtn")).getText()) + "' ; boites de dialogue=" + dd);
        fake.delete();
        // ANO-10 : demonstration du decodage de la sortie de "mode" (Windows, page de code OEM 850) en UTF-8
        byte[] oem = "Nom de périphérique non autorisé".getBytes(Charset.forName("IBM850"));
        log("  ANO-10 (demo) : texte OEM-850 relu en UTF-8 comme a SerialLink.java:29 -> '" + new String(oem, StandardCharsets.UTF_8) + "'");
    }
    /** Deconnexion volontaire pendant que le fil de lecture est bloque dans read() : fils orphelins, lignes fantomes. */
    static void testSerialClose() throws Exception {
        log("\n[SERIAL-CLOSE] Deconnexion volontaire (bouton) puis donnees tardives");
        String pts = startBoard();
        run(() -> { ((JComboBox<?>) comp("modeBox")).setSelectedIndex(1); ((JTextField) comp("portField")).setText(pts); });
        long worst = 0;
        for (int i = 0; i < 5; i++) {
            run(() -> ((JButton) comp("connectBtn")).doClick()); sleep(400);   // connecter
            long t0 = System.nanoTime();
            run(() -> ((JButton) comp("connectBtn")).doClick());               // deconnecter (duree sur le fil Swing)
            worst = Math.max(worst, (System.nanoTime() - t0) / 1_000_000); sleep(400);
        }
        log("  duree d'un clic 'Deconnecter' (interface bloquee) : jusqu'a " + worst + " ms");
        long readers = Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().equals("serial-reader") && t.isAlive()).count();
        log("  apres 5 cycles connexion/deconnexion : fils 'serial-reader' encore vivants = " + readers + " (attendu 0)");
        int errs = edtErrors.size();
        run(() -> { try { call(app, "setVin", 0.0, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } });
        boardCmd("W CMOS,2500"); sleep(500);
        log("  la carte envoie 'CMOS,2500' APRES la deconnexion : " + snap() + (edtErrors.size() > errs ? " ; exceptions : " + edtErrors.subList(errs, edtErrors.size()) : " ; aucune exception"));
        sleep(800);
        log("  fils 'serial-reader' encore vivants apres l'arrivee de cette ligne : " + Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().equals("serial-reader") && t.isAlive()).count());
        boardCmd("CLOSE");
    }

    /** Raccrochage du terminal (debranchement USB sous Linux) : la perte de liaison est-elle detectee ? CPU du fil de lecture ? */
    static void testSerialHangup() throws Exception {
        log("\n[SERIAL-HANGUP] Terminal raccroche (equivalent d'un cable USB debranche sous Linux)");
        String pts = startBoard();
        run(() -> { ((JComboBox<?>) comp("modeBox")).setSelectedIndex(1); ((JTextField) comp("portField")).setText(pts); ((JButton) comp("connectBtn")).doClick(); });
        sleep(600); boardCmd("W CMOS,1000"); sleep(300);
        log("  avant : " + snap() + " ; reponse de la carte simulee : " + rx);
        java.lang.management.ThreadMXBean mx = java.lang.management.ManagementFactory.getThreadMXBean();
        boardCmd("HANGUP"); sleep(300);
        Thread rd = Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().equals("serial-reader") && t.isAlive()).findFirst().orElse(null);
        long c0 = rd == null ? 0 : mx.getThreadCpuTime(rd.getId()); long t0 = System.nanoTime();
        sleep(3000);
        long c1 = rd == null ? 0 : mx.getThreadCpuTime(rd.getId());
        List<String> d = dialogs(true);
        log(String.format(Locale.ROOT, "  3 s apres le raccrochage : fil de lecture vivant=%s, CPU du fil=%.0f %% d'un coeur ; %s ; boites de dialogue=%s",
                rd != null && rd.isAlive(), rd == null ? 0.0 : 100.0 * (c1 - c0) / (System.nanoTime() - t0), snap(), d));
        log("  journal : " + edt(() -> ((JTextArea) comp("log")).getText()).lines().skip(Math.max(0, edt(() -> ((JTextArea) comp("log")).getText()).lines().count() - 2)).toList());
        boardCmd("CLOSE");
    }

    static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }

    // ------------------------------------------------------------------ valeurs non finies
    static void testNan() throws Exception {
        log("\n[NAN] Vin non fini (ligne 'CMOS,NaN' acceptee par parse)");
        run(() -> { try { call(app, "setVin", Double.NaN, Double.NaN); } catch (Exception e) { throw new RuntimeException(e); } });
        sleep(300);
        log("  apres setVin(NaN) : " + snap() + " ; curseur=" + edt(() -> ((JSlider) comp("vinSlider")).getValue()) + " ; VM='" + edt(() -> ((JLabel) comp("vmLbl")).getText()) + "'");
        shotScreen("NaN_vin");
        run(() -> { try { call(app, "setVin", 0.0, 99.999); } catch (Exception e) { throw new RuntimeException(e); } });
        log("  Vout mesure = 99,999 V (ligne CMOS,-500,99999) : " + snap());
    }

    // ------------------------------------------------------------------ divers : cout CPU, journal, locale
    static void testMisc() throws Exception {
        log("\n[MISC]");
        long t0 = System.nanoTime();
        run(() -> { try { for (int i = 0; i < 100; i++) call(app, "refreshLabels"); } catch (Exception e) { throw new RuntimeException(e); } });
        log(String.format(Locale.ROOT, "  refreshLabels : %.2f ms par appel (appele toutes les 30 ms en mode charge/decharge)", (System.nanoTime() - t0) / 1e6 / 100));
        JComponent curve = comp("curve");
        t0 = System.nanoTime();
        run(() -> { BufferedImage b = new BufferedImage(curve.getWidth(), curve.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = b.createGraphics(); for (int i = 0; i < 50; i++) curve.paint(g); g.dispose(); });
        log(String.format(Locale.ROOT, "  CurvePanel.paint : %.2f ms par dessin (201 resolutions du modele a chaque dessin)", (System.nanoTime() - t0) / 1e6 / 50));
        JComponent cut = comp("cut");
        t0 = System.nanoTime();
        run(() -> { try { for (int i = 0; i < 100; i++) call(cut, "iRef"); } catch (Exception e) { throw new RuntimeException(e); } });
        log(String.format(Locale.ROOT, "  CutPanel.iRef (recalcule VM a chaque pas de 30 ms) : %.3f ms", (System.nanoTime() - t0) / 1e6 / 100));
        // spinners : valeurs hors bornes
        JSpinner vth = comp("vthSp");
        run(() -> { try { vth.setValue(1.6); } catch (Exception e) { log("  vthSp.setValue(1.6) -> " + e); } });
        log("  Vth demande 1,6 V (> max 1,5) -> valeur du champ " + edt(vth::getValue) + " ; modele vtn=" + edt(() -> d(get(app, "model"), "vtn")));
        log("  Titre de la fenetre : '" + edt(frame::getTitle) + "'");
        shotScreen("misc_final");
    }
}
