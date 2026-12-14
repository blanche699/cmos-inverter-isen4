package fr.isen.cmos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tracé Vout = f(Vin) qui se dessine au fil des mesures (jaune), théorie Vout/Id en option (bleu/vert), point courant (rouge).
 * En mode charge / décharge : Vout(t) (noir), courant PMOS (rouge), courant NMOS (bleu, pointillés), tp à 50 %.
 * v0.4 (KAN-84, ANO-06) : graduations rondes comme sur PC, courbe théorique calculée sur 400 points (plus d'angle près de VM).
 */
public final class CurveView extends View {
    private static final int N_THEORY = 400;
    private static final DecimalFormat TICK = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.FRANCE));

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TreeMap<Integer, Float> trace = new TreeMap<>();   // Vout par tranche de 20 mV de Vin
    private final DashPathEffect dash = new DashPathEffect(new float[] { 12, 8 }, 0);
    private boolean showTheory = false;
    private CmosModel model;
    private CmosModel.State state;
    // mode charge / décharge
    private List<double[]> transientTrace;   // {t_ns, vout, iN, iP}
    private double windowNs = 1, tpNs = Double.NaN;
    // théorie mise en cache : recalculée seulement quand les paramètres du modèle changent
    private double[] cacheVo, cacheId; private double cacheImax; private String cacheKey = "";

    public CurveView(Context c, AttributeSet a) { super(c, a); }

    public void setState(CmosModel m, CmosModel.State s) { model = m; state = s; invalidate(); }
    public void setTransient(List<double[]> trace, double windowNs, double tpNs) { transientTrace = trace; this.windowNs = windowNs; this.tpNs = tpNs; invalidate(); }

    public void addPoint(double vin, double vout) { trace.put((int) Math.round(vin * 1000 / 20), (float) vout); }
    public void clearTrace() { trace.clear(); invalidate(); }
    public void setShowTheory(boolean b) { showTheory = b; invalidate(); }
    public boolean isShowingTheory() { return showTheory; }

    /** Pas de graduation « rond » (1, 2, 2,5 ou 5 × 10^n) pour environ n intervalles. */
    static double niceStep(double range, int n) {
        double raw = range / Math.max(1, n), mag = Math.pow(10, Math.floor(Math.log10(raw))), f = raw / mag;
        double nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nf * mag;
    }

    private void theory() {
        String key = model.vdd + "|" + model.vtn + "|" + model.vtp + "|" + model.kn + "|" + model.kp + "|" + model.lambda;
        if (key.equals(cacheKey)) return;
        cacheVo = new double[N_THEORY + 1]; cacheId = new double[N_THEORY + 1]; cacheImax = 0;
        for (int i = 0; i <= N_THEORY; i++) {
            CmosModel.State s = model.solve(model.vdd * i / N_THEORY);
            cacheVo[i] = s.vout; cacheId[i] = s.id; cacheImax = Math.max(cacheImax, s.id);
        }
        cacheKey = key;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (model == null || state == null) return;
        if (transientTrace != null) drawTransient(c); else drawStatic(c);
    }

    private void axes(Canvas c, float L, float T, float pw, float ph, double xmax, double sx, double y1max, double sy, double y2max, double s2,
                      String xl, String y1l, String y2l, float d) {
        p.setTextSize(10 * d); p.setStrokeWidth(1); p.setPathEffect(null);
        for (double v = 0; v <= xmax + 1e-9; v += sx) {
            float x = L + (float) (v / xmax) * pw;
            p.setStyle(Paint.Style.STROKE); p.setColor(0xFFE3E7EE); c.drawLine(x, T, x, T + ph, p);
            p.setStyle(Paint.Style.FILL); p.setColor(Color.GRAY); p.setTextAlign(Paint.Align.CENTER);
            c.drawText(TICK.format(v), x, T + ph + 13 * d, p);
        }
        for (double v = 0; v <= y1max + 1e-9; v += sy) {
            float y = T + ph - (float) (v / y1max) * ph;
            p.setStyle(Paint.Style.STROKE); p.setColor(0xFFE3E7EE); c.drawLine(L, y, L + pw, y, p);
            p.setStyle(Paint.Style.FILL); p.setColor(Color.GRAY); p.setTextAlign(Paint.Align.RIGHT);
            c.drawText(TICK.format(v), L - 4 * d, y + 4 * d, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
        for (double v = 0; v <= y2max + 1e-9; v += s2) {
            float y = T + ph - (float) (v / y2max) * ph;
            c.drawText(TICK.format(v), L + pw + 4 * d, y + 4 * d, p);
        }
        p.setColor(Color.DKGRAY);
        p.setTextAlign(Paint.Align.CENTER); c.drawText(xl, L + pw / 2, T + ph + 26 * d, p);
        p.setTextAlign(Paint.Align.LEFT); c.drawText(y1l, 2 * d, T - 5 * d, p);
        p.setTextAlign(Paint.Align.RIGHT); c.drawText(y2l, L + pw + 30 * d, T - 5 * d, p);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private void drawStatic(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float L = 30 * d, R = 34 * d, T = 16 * d, B = 30 * d, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
        theory();
        double step = niceStep(cacheImax * 1e6 * 1.1, 4);
        double imaxUa = Math.max(step, Math.ceil(cacheImax * 1e6 * 1.05 / step) * step);
        double ymax = Math.ceil(model.vdd / 0.5) * 0.5;
        axes(c, L, T, pw, ph, model.vdd, 0.5, ymax, 0.5, imaxUa, step, "Vin (V)", "Vout (V)", "Id (µA)", d);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * d);
        if (showTheory) {
            p.setColor(0xFF1F9D5A); c.drawPath(path(cacheId, imaxUa * 1e-6, L, T, pw, ph), p);
            p.setColor(0xFF2A5BD7); c.drawPath(path(cacheVo, ymax, L, T, pw, ph), p);
        }
        // tracé : points voisins reliés (pas de trait au-dessus d'un trou de plus de 3 tranches)
        p.setColor(0xFFE0A100); p.setStrokeWidth(3 * d);
        Map.Entry<Integer, Float> prev = null;
        for (Map.Entry<Integer, Float> e : trace.entrySet()) {
            float x = L + e.getKey() * 0.020f / (float) model.vdd * pw, y = T + ph - e.getValue() / (float) ymax * ph;
            if (prev != null && e.getKey() - prev.getKey() <= 3) {
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(L + prev.getKey() * 0.020f / (float) model.vdd * pw, T + ph - prev.getValue() / (float) ymax * ph, x, y, p);
            }
            p.setStyle(Paint.Style.FILL); c.drawCircle(x, y, 2.5f * d, p);
            prev = e;
        }
        p.setStyle(Paint.Style.FILL);
        Float cur = trace.get((int) Math.round(state.vin * 1000 / 20));
        float cy = cur != null ? cur : (float) state.vout;
        p.setColor(0xFFD6453D);
        c.drawCircle(L + (float) (state.vin / model.vdd) * pw, T + ph - cy / (float) ymax * ph, 6 * d, p);
        if (trace.size() < 2 && !showTheory) { p.setColor(Color.GRAY); p.setTextSize(12 * d); c.drawText("Bougez Vin : la courbe se trace ici", L + 10 * d, T + 20 * d, p); }
    }

    private void drawTransient(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float L = 30 * d, R = 34 * d, T = 16 * d, B = 30 * d, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
        double ymax = Math.ceil(model.vdd / 0.5) * 0.5, imax = model.iMaxSat() * 1e6, step = niceStep(imax * 1.1, 4);
        double imaxUa = Math.max(step, Math.ceil(imax * 1.05 / step) * step);
        axes(c, L, T, pw, ph, windowNs, niceStep(windowNs, 5), ymax, 0.5, imaxUa, step, "Temps (ns)", "Vout (V)", "I (µA)", d);
        int n = transientTrace.size();
        if (n < 2) {
            p.setColor(Color.GRAY); p.setTextSize(12 * d); p.setTextAlign(Paint.Align.CENTER);
            c.drawText("Appuyez sur « Niveau HAUT / BAS » pour basculer Vin", L + pw / 2, T + ph / 2, p);
            p.setTextAlign(Paint.Align.LEFT);
            return;
        }
        double[] t = new double[n], vo = new double[n], in = new double[n], ip = new double[n];
        for (int i = 0; i < n; i++) { double[] q = transientTrace.get(i); t[i] = q[0]; vo[i] = q[1]; in[i] = q[2] * 1e6; ip[i] = q[3] * 1e6; }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * d);
        p.setColor(InverterView.PMOS); c.drawPath(path(t, ip, windowNs, imaxUa, L, T, pw, ph), p);
        p.setColor(InverterView.NMOS); p.setPathEffect(dash); c.drawPath(path(t, in, windowNs, imaxUa, L, T, pw, ph), p); p.setPathEffect(null);
        p.setColor(InverterView.INK); p.setStrokeWidth(2.4f * d); c.drawPath(path(t, vo, windowNs, ymax, L, T, pw, ph), p);
        float yh = T + ph - (float) (model.vdd / 2 / ymax) * ph;
        p.setStrokeWidth(1); p.setColor(0xFFB0B6C0); c.drawLine(L, yh, L + pw, yh, p);
        if (!Double.isNaN(tpNs)) {
            float xp = L + (float) (tpNs / windowNs) * pw;
            c.drawLine(xp, T, xp, T + ph, p);
            p.setStyle(Paint.Style.FILL); p.setColor(Color.DKGRAY); p.setTextSize(10 * d);
            c.drawText(String.format(Locale.FRANCE, "tp = %.3f ns", tpNs), xp + 4 * d, T + 12 * d, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** Courbe y(Vin) régulièrement échantillonnée entre 0 et Vdd. */
    private Path path(double[] y, double ymax, float L, float T, float pw, float ph) {
        Path path = new Path();
        int n = y.length - 1;
        for (int i = 0; i <= n; i++) {
            float x = L + pw * i / n, yy = T + ph - (float) (Math.min(y[i], ymax) / ymax) * ph;
            if (i == 0) path.moveTo(x, yy); else path.lineTo(x, yy);
        }
        return path;
    }

    /** Courbe y(x) quelconque. */
    private Path path(double[] x, double[] y, double xmax, double ymax, float L, float T, float pw, float ph) {
        Path path = new Path();
        for (int i = 0; i < x.length; i++) {
            float xx = L + (float) (x[i] / xmax) * pw, yy = T + ph - (float) (Math.min(y[i], ymax) / ymax) * ph;
            if (i == 0) path.moveTo(xx, yy); else path.lineTo(xx, yy);
        }
        return path;
    }
}
