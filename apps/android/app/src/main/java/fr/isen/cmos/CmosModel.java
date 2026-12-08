package fr.isen.cmos;

/**
 * Modèle physique de l'inverseur CMOS (modèle quadratique + modulation de longueur de canal).
 * Même modèle que le firmware et l'application Android (voir PROTOCOLE.md).
 */
public final class CmosModel {
    public enum Region { OFF("Bloqué"), LINEAR("Linéaire"), SATURATION("Saturé");
        public final String label; Region(String l) { label = l; } }

    public double vdd = 3.3, vtn = 0.7, vtp = 0.7, kn = 200e-6, kp = 200e-6, lambda = 0.05;

    /** Résultat d'un calcul pour une tension d'entrée donnée. */
    public static final class State {
        public double vin, vout, id, vgs, vds, vsg, vsd;
        public Region regN, regP;
    }

    private static double current(double vov, double vds, double k, double lam) {
        if (vov <= 0) return 0;
        if (vds < vov) return k * (vov * vds - vds * vds / 2) * (1 + lam * vds);
        return 0.5 * k * vov * vov * (1 + lam * vds);
    }

    private static Region region(double vov, double vds) {
        if (vov <= 0) return Region.OFF;
        return vds < vov ? Region.LINEAR : Region.SATURATION;
    }

    public State solve(double vin) {
        vin = Math.max(0, Math.min(vdd, vin));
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
        State s = new State();
        s.vin = vin; s.vout = vout;
        s.vgs = vin; s.vds = vout; s.vsg = vdd - vin; s.vsd = vdd - vout;
        double in = current(vovN, vout, kn, lambda), ip = current(vovP, vdd - vout, kp, lambda);
        s.id = (in + ip) / 2;
        s.regN = region(vovN, vout);
        s.regP = region(vovP, vdd - vout);
        return s;
    }

    /** Tension de basculement : Vout = Vin. */
    public double switchingPoint() {
        double a = 0, b = vdd;
        for (int k = 0; k < 50; k++) { double m = (a + b) / 2; if (solve(m).vout > m) a = m; else b = m; }
        return (a + b) / 2;
    }

    /** Lit une ligne "CMOS,<vin_mV>[,<vout_mV>]". Renvoie {vin, vout ou NaN} en volts, ou null. */
    public static double[] parse(String line) {
        if (line == null) return null;
        line = line.trim();
        if (!line.startsWith("CMOS,")) return null;
        String[] f = line.substring(5).split(",");
        try {
            double vin = Double.parseDouble(f[0].trim()) / 1000.0;
            double vout = f.length > 1 && !f[1].trim().isEmpty() ? Double.parseDouble(f[1].trim()) / 1000.0 : Double.NaN;
            return new double[] { vin, vout };
        } catch (NumberFormatException e) { return null; }
    }
}
