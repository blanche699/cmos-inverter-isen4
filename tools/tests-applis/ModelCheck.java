package harness;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;

/**
 * Banc de test du modele physique (classe fr.isen.cmos.CmosModel) - PC ou Android.
 * Charge la classe compilee depuis un dossier donne (chargeur isole) et l'appelle par reflexion,
 * pour pouvoir comparer deux versions qui portent le meme nom de classe.
 *
 * Usage : java -cp <harness_build> harness.ModelCheck <label> <dossier_classes> <sortie.json>
 * Les cas de test sont lus dans harness/cases.txt (meme fichier que pour le modele web).
 */
public final class ModelCheck {
    static Class<?> cls; static Object model;

    public static void main(String[] a) throws Exception {
        String label = a[0]; File dir = new File(a[1]); String out = a[2]; String casesFile = a.length > 3 ? a[3] : "cases.txt";
        URLClassLoader cl = new URLClassLoader(new URL[] { dir.toURI().toURL() }, null);
        cls = cl.loadClass("fr.isen.cmos.CmosModel");
        StringBuilder js = new StringBuilder("{\"label\":\"" + label + "\",\"cases\":[\n");
        boolean first = true;
        for (String line : java.nio.file.Files.readAllLines(new File(casesFile).toPath())) {
            line = line.trim(); if (line.isEmpty() || line.startsWith("#")) continue;
            // format : id | param=val,param=val | kind | vin
            String[] f = line.split("\\|");
            String id = f[0].trim(), params = f[1].trim(), kind = f[2].trim(), vinS = f.length > 3 ? f[3].trim() : "";
            model = cls.getDeclaredConstructor().newInstance();
            for (String kv : params.isEmpty() || params.equals("-") ? new String[0] : params.split(",")) {
                String[] p = kv.split("=");
                String name = p[0].trim(); double v = Double.parseDouble(p[1].trim());
                if (name.equals("vth")) { set("vtn", v); set("vtp", v); }
                else if (name.equals("lam")) set("lambda", v);
                else set(name, v);
            }
            String res;
            long t0 = System.nanoTime();
            try {
                switch (kind) {
                    case "solve": res = solveJson(Double.parseDouble(vinS)); break;
                    case "vm": { double vm = (double) cls.getMethod("switchingPoint").invoke(model); res = "\"vm\":" + num(vm); break; }
                    case "monotonic": res = monotonic(); break;
                    case "residual": res = residual(); break;
                    case "parse": res = parse(vinS); break;
                    default: res = "\"error\":\"kind inconnu\"";
                }
            } catch (Throwable e) {
                Throwable c = e instanceof java.lang.reflect.InvocationTargetException ? e.getCause() : e;
                res = "\"exception\":\"" + c.getClass().getSimpleName() + ": " + String.valueOf(c.getMessage()).replace("\"", "'") + "\"";
            }
            double ms = (System.nanoTime() - t0) / 1e6;
            js.append(first ? "" : ",\n").append("{\"id\":\"").append(id).append("\",\"kind\":\"").append(kind)
              .append("\",\"input\":\"").append(vinS.replace("\\", "\\\\").replace("\"", "'")).append("\",").append(res).append(",\"ms\":").append(String.format(Locale.ROOT, "%.3f", ms)).append("}");
            first = false;
        }
        js.append("\n]}\n");
        java.nio.file.Files.writeString(new File(out).toPath(), js.toString());
        System.out.println("[" + label + "] OK -> " + out);
    }

    static void set(String n, double v) throws Exception { Field f = cls.getField(n); f.setDouble(model, v); }
    static double get(Object o, String n) throws Exception { return o.getClass().getField(n).getDouble(o); }
    static String num(double d) { return Double.isNaN(d) ? "\"NaN\"" : Double.isInfinite(d) ? "\"" + d + "\"" : String.valueOf(d); }
    static String reg(Object r) { String s = String.valueOf(r); return s.equals("OFF") ? "off" : s.equals("LINEAR") ? "lin" : s.equals("SATURATION") ? "sat" : s; }

    static Object solve(double vin) throws Exception { return cls.getMethod("solve", double.class).invoke(model, vin); }

    static String solveJson(double vin) throws Exception {
        Object s = solve(vin);
        double vout = get(s, "vout");
        // residu de Kirchhoff |In - Ip| recalcule independamment avec les equations du PROTOCOLE
        double vdd = cls.getField("vdd").getDouble(model), vtn = cls.getField("vtn").getDouble(model), vtp = cls.getField("vtp").getDouble(model),
               kn = cls.getField("kn").getDouble(model), kp = cls.getField("kp").getDouble(model), lam = cls.getField("lambda").getDouble(model);
        double v = get(s, "vin");
        double in = ref(v - vtn, vout, kn, lam), ip = ref(vdd - v - vtp, vdd - vout, kp, lam);
        return "\"vin\":" + num(v) + ",\"vout\":" + num(vout) + ",\"idA\":" + num(get(s, "id")) + ",\"regN\":\"" + reg(s.getClass().getField("regN").get(s))
                + "\",\"regP\":\"" + reg(s.getClass().getField("regP").get(s)) + "\",\"refIn\":" + num(in) + ",\"refIp\":" + num(ip);
    }
    static double ref(double vov, double vds, double k, double lam) {
        if (vov <= 0 || vds <= 0) return 0;
        if (vds < vov) return k * (vov * vds - vds * vds / 2) * (1 + lam * vds);
        return 0.5 * k * vov * vov * (1 + lam * vds);
    }

    /** Vout doit decroitre quand Vin croit (pas de 1 mV) ; on releve aussi le plus grand saut. */
    static String monotonic() throws Exception {
        double vdd = cls.getField("vdd").getDouble(model);
        int n = (int) Math.round(vdd * 1000); double prev = Double.NaN, maxUp = 0, maxJump = 0, atUp = -1, atJump = -1;
        for (int i = 0; i <= n; i++) {
            double vin = i / 1000.0, vo = get(solve(vin), "vout");
            if (!Double.isNaN(prev)) {
                if (vo - prev > maxUp) { maxUp = vo - prev; atUp = vin; }
                if (Math.abs(vo - prev) > maxJump) { maxJump = Math.abs(vo - prev); atJump = vin; }
            }
            prev = vo;
        }
        return "\"maxIncrease\":" + num(maxUp) + ",\"atIncrease\":" + num(atUp) + ",\"maxJump1mV\":" + num(maxJump) + ",\"atJump\":" + num(atJump);
    }

    /** Residu relatif max |In-Ip|/max(In,Ip) sur 0..Vdd (pas 1 mV) : convergence de la bissection. */
    static String residual() throws Exception {
        double vdd = cls.getField("vdd").getDouble(model), vtn = cls.getField("vtn").getDouble(model), vtp = cls.getField("vtp").getDouble(model),
               kn = cls.getField("kn").getDouble(model), kp = cls.getField("kp").getDouble(model), lam = cls.getField("lambda").getDouble(model);
        double worst = 0, at = -1, worstAbs = 0;
        int n = (int) Math.round(vdd * 1000);
        for (int i = 0; i <= n; i++) {
            double vin = i / 1000.0; Object s = solve(vin); double vo = get(s, "vout");
            double in = ref(vin - vtn, vo, kn, lam), ip = ref(vdd - vin - vtp, vdd - vo, kp, lam);
            double m = Math.max(in, ip);
            if (m > 1e-15) { double r = Math.abs(in - ip) / m; if (r > worst) { worst = r; at = vin; worstAbs = Math.abs(in - ip); } }
        }
        return "\"maxRelResidual\":" + num(worst) + ",\"at\":" + num(at) + ",\"absResidualA\":" + num(worstAbs);
    }

    static String parse(String in) throws Exception {
        String s = in.replace("\\n", "\n").replace("<empty>", "");
        if (s.equals("<null>")) s = null;
        Method m = cls.getMethod("parse", String.class);
        double[] r = (double[]) m.invoke(null, s);
        return r == null ? "\"parsed\":null" : "\"parsed\":[" + num(r[0]) + "," + num(r[1]) + "]";
    }
}
