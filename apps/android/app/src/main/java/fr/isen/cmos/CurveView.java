package fr.isen.cmos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.Map;
import java.util.TreeMap;

/** Tracé Vout = f(Vin) qui se dessine au fil des mesures (jaune), théorie Vout/Id en option (bleu/vert), point courant (rouge). */
public final class CurveView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TreeMap<Integer, Float> trace = new TreeMap<>();   // Vout par tranche de 20 mV de Vin
    private boolean showTheory = false;
    private CmosModel model;
    private CmosModel.State state;

    public CurveView(Context c, AttributeSet a) { super(c, a); }

    public void setState(CmosModel m, CmosModel.State s) { model = m; state = s; invalidate(); }

    public void addPoint(double vin, double vout) { trace.put((int) Math.round(vin * 1000 / 20), (float) vout); }
    public void clearTrace() { trace.clear(); invalidate(); }
    public void setShowTheory(boolean b) { showTheory = b; invalidate(); }
    public boolean isShowingTheory() { return showTheory; }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (model == null || state == null) return;
        float d = getResources().getDisplayMetrics().density;
        float L = 34 * d, R = 34 * d, T = 8 * d, B = 22 * d, w = getWidth(), h = getHeight(), pw = w - L - R, ph = h - T - B;
        int n = 160; double imax = 0;
        double[] vo = new double[n + 1], id = new double[n + 1];
        for (int i = 0; i <= n; i++) { CmosModel.State s = model.solve(model.vdd * i / n); vo[i] = s.vout; id[i] = s.id; imax = Math.max(imax, s.id); }
        imax = imax > 0 ? imax * 1.15 : 1;
        p.setStrokeWidth(1); p.setStyle(Paint.Style.STROKE); p.setColor(0xFFE3E7EE);
        p.setTextSize(10 * d);
        for (int k = 0; k <= 5; k++) {
            float x = L + pw * k / 5f, y = T + ph - ph * k / 5f;
            p.setStyle(Paint.Style.STROKE); p.setColor(0xFFE3E7EE);
            c.drawLine(x, T, x, T + ph, p); c.drawLine(L, y, L + pw, y, p);
            p.setStyle(Paint.Style.FILL); p.setColor(Color.GRAY);
            c.drawText(String.format("%.1f", model.vdd * k / 5), x - 8 * d, T + ph + 14 * d, p);
            c.drawText(String.format("%.1f", model.vdd * k / 5), 4 * d, y + 4 * d, p);
            c.drawText(String.valueOf(Math.round(imax * 1e6 * k / 5)), L + pw + 4 * d, y + 4 * d, p);
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * d);
        if (showTheory) {
            p.setColor(0xFF1F9D5A); c.drawPath(path(id, imax, L, T, pw, ph, n), p);
            p.setColor(0xFF2A5BD7); c.drawPath(path(vo, model.vdd, L, T, pw, ph, n), p);
        }
        // tracé : points voisins reliés (pas de trait au-dessus d'un trou de plus de 3 tranches)
        p.setColor(0xFFE0A100); p.setStrokeWidth(3 * d);
        Map.Entry<Integer, Float> prev = null;
        for (Map.Entry<Integer, Float> e : trace.entrySet()) {
            float x = L + e.getKey() * 0.020f / (float) model.vdd * pw, y = T + ph - e.getValue() / (float) model.vdd * ph;
            if (prev != null && e.getKey() - prev.getKey() <= 3) {
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(L + prev.getKey() * 0.020f / (float) model.vdd * pw, T + ph - prev.getValue() / (float) model.vdd * ph, x, y, p);
            }
            p.setStyle(Paint.Style.FILL); c.drawCircle(x, y, 2.5f * d, p);
            prev = e;
        }
        p.setStyle(Paint.Style.FILL);
        Float cur = trace.get((int) Math.round(state.vin * 1000 / 20));
        float cy = cur != null ? cur : (float) state.vout;
        p.setColor(0xFFD6453D);
        c.drawCircle(L + (float) (state.vin / model.vdd) * pw, T + ph - cy / (float) model.vdd * ph, 6 * d, p);
        if (trace.isEmpty() && !showTheory) { p.setColor(Color.GRAY); p.setTextSize(12 * d); c.drawText("Bougez Vin : la courbe se trace ici", L + 10 * d, T + 20 * d, p); }
    }

    private Path path(double[] y, double ymax, float L, float T, float pw, float ph, int n) {
        Path path = new Path();
        for (int i = 0; i <= n; i++) {
            float x = L + pw * i / n, yy = T + ph - (float) (y[i] / ymax) * ph;
            if (i == 0) path.moveTo(x, yy); else path.lineTo(x, yy);
        }
        return path;
    }
}
