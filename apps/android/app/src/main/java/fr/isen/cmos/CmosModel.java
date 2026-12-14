package fr.isen.cmos;

/**
 * Modèle physique de l'inverseur CMOS (modèle quadratique + modulation de longueur de canal).
 * Même modèle que le firmware (voir PROTOCOLE.md). Fichier IDENTIQUE dans apps/pc et apps/android
 * (KAN-84, ANO-06) : toute modification se fait dans les deux, sans API propre à Swing ou à Android.
 *
 * Deux usages :
 *  - solve(vin)        : point d'équilibre (régime statique, courbe de transfert) ;
 *  - at(vin, vout)     : état hors équilibre, utilisé pour la charge / décharge de la capacité de sortie.
 */
public final class CmosModel {
    public enum Region { OFF("Bloqué"), LINEAR("Linéaire"), SATURATION("Saturé");
        public final String label; Region(String l) { label = l; } }

    public double vdd = 3.3, vtn = 0.7, vtp = 0.7, kn = 200e-6, kp = 200e-6, lambda = 0.05;
    /** Capacité de charge en sortie (grilles suivantes + pistes), en farads. */
    public double cl = 100e-15;

    /** Résultat d'un calcul pour une tension d'entrée donnée. */
    public static final class State {
        public double vin, vout, id, idN, idP, vgs, vds, vsg, vsd;
        public Region regN, regP;
    }

    static double current(double vov, double vds, double k, double lam) {
        if (vov <= 0 || vds <= 0) return 0;
        if (vds < vov) return k * (vov * vds - vds * vds / 2) * (1 + lam * vds);
        return 0.5 * k * vov * vov * (1 + lam * vds);
    }

    static Region region(double vov, double vds) {
        if (vov <= 0) return Region.OFF;
        return vds < vov ? Region.LINEAR : Region.SATURATION;
    }

    /** Courant du NMOS et du PMOS pour un couple (Vin, Vout) quelconque. */
    public double[] currents(double vin, double vout) {
        double in = current(vin - vtn, vout, kn, lambda);
        double ip = current((vdd - vin) - vtp, vdd - vout, kp, lambda);
        return new double[] { in, ip };
    }

    /** État pour un Vout imposé (hors équilibre : la capacité se charge ou se décharge). */
    public State at(double vin, double vout) {
        vin = clamp(vin); vout = clamp(vout);
        State s = new State();
        s.vin = vin; s.vout = vout;
        s.vgs = vin; s.vds = vout; s.vsg = vdd - vin; s.vsd = vdd - vout;
        double[] i = currents(vin, vout);
        s.idN = i[0]; s.idP = i[1];
        s.id = (s.idN + s.idP) / 2;
        s.regN = region(vin - vtn, vout);
        s.regP = region((vdd - vin) - vtp, vdd - vout);
        return s;
    }

    /** Point d'équilibre : le Vout pour lequel le courant du NMOS égale celui du PMOS. */
    public State solve(double vin) {
        vin = clamp(vin);
        double vovN = vin - vtn, vovP = (vdd - vin) - vtp, vout;
        if (vovN <= 0 && vovP <= 0) vout = vdd / 2;
        else if (vovN <= 0) vout = vdd;
        else if (vovP <= 0) vout = 0;
        else {
            double a = 0, b = vdd;
            for (int k = 0; k < 60; k++) {
                double m = (a + b) / 2;
                double f = current(vovN, m, kn, lambda) - current(vovP, vdd - m, kp, lambda);
                if (f > 0) b = m; else a = m;
            }
            vout = (a + b) / 2;
        }
        return at(vin, vout);
    }

    /** dVout/dt (V/s) : le PMOS charge la capacité, le NMOS la décharge. */
    public double dVoutDt(double vin, double vout) {
        double[] i = currents(vin, vout);
        return (i[1] - i[0]) / cl;
    }

    /** Courant de saturation maximal des deux transistors (référence pour les animations). */
    public double iMaxSat() {
        double n = 0.5 * kn * Math.max(0, vdd - vtn) * Math.max(0, vdd - vtn);
        double p = 0.5 * kp * Math.max(0, vdd - vtp) * Math.max(0, vdd - vtp);
        return Math.max(1e-12, Math.max(n, p));
    }

    /** Constante de temps caractéristique de la charge / décharge (s). */
    public double tau() {
        double iMin = 0.5 * Math.min(kn, kp) * Math.pow(Math.max(0.05, vdd - Math.max(vtn, vtp)), 2);
        return cl * vdd / Math.max(1e-12, iMin);
    }

    /** Tension de basculement : Vout = Vin. */
    public double switchingPoint() {
        double a = 0, b = vdd;
        for (int k = 0; k < 50; k++) { double m = (a + b) / 2; if (solve(m).vout > m) a = m; else b = m; }
        return (a + b) / 2;
    }

    /** Ramène v dans [0, Vdd] ; une valeur non finie (NaN) donne 0 au lieu de se propager à tout l'affichage. */
    private double clamp(double v) { return Double.isNaN(v) ? 0 : Math.max(0, Math.min(vdd, v)); }

    /** Plus grande tension acceptée dans une ligne de la carte (alimentation 5 V maximum, exigence 8), en mV. */
    public static final int MAX_MV = 5500;
    private static final java.util.regex.Pattern LINE = java.util.regex.Pattern.compile("CMOS,(\\d{1,5})(?:,(\\d{1,5})?)?");

    /**
     * Lit une ligne "CMOS,<vin_mV>[,<vout_mV>]". Renvoie {vin, vout ou NaN} en volts, ou null si la ligne
     * n'est pas une mesure valide (KAN-84, NEW-02/NEW-03 : "CMOS,,,", "CMOS,NaN", "CMOS,-500", "CMOS,1650d",
     * valeurs au-delà de 5,5 V… sont refusées au lieu de planter ou d'afficher n'importe quoi).
     */
    public static double[] parse(String line) {
        if (line == null) return null;
        java.util.regex.Matcher m = LINE.matcher(line.trim());
        if (!m.matches()) return null;
        int vin = Integer.parseInt(m.group(1));
        int vout = m.group(2) == null ? -1 : Integer.parseInt(m.group(2));
        if (vin > MAX_MV || vout > MAX_MV) return null;
        return new double[] { vin / 1000.0, vout < 0 ? Double.NaN : vout / 1000.0 };
    }

    /** Vrai si la ligne commence comme une mesure mais n'est pas valide (à signaler dans le journal). */
    public static boolean isMalformedMeasure(String line) { return line != null && line.trim().startsWith("CMOS,") && parse(line) == null; }
}
