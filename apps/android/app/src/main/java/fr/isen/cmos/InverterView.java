package fr.isen.cmos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;
import java.util.Random;

/**
 * Coupe animée de l'inverseur : canal, électrons (bleu), trous (rouge), LED d'état.
 * v0.4 (KAN-84, ANO-06) : même rendu que l'application PC – vitesse des porteurs proportionnelle au courant
 * de CHAQUE transistor (immobiles quand il est nul), canal qui s'amincit vers le drain en linéaire et se pince
 * en saturation (« pincement »), jauge de la capacité de sortie en mode charge / décharge.
 */
public final class InverterView extends View {
    static final int NMOS = 0xFF2F6FDF, PMOS = 0xFFD6453D, OFF = 0xFF8A93A3, LIN = 0xFFE0A100, SAT = 0xFF1F9D5A, INK = 0xFF1D2633;
    /** Courant net en dessous duquel la capacité de sortie est « stable » (même seuil que le PC). */
    static final double STABLE_CURRENT = 0.1e-6;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] pn = new float[30][2], pp = new float[30][2];
    private final Path channel = new Path();
    private final RectF box = new RectF();
    private CmosModel model;
    private CmosModel.State state;
    private boolean transientMode;
    private long last = 0;

    public InverterView(Context c, AttributeSet a) {
        super(c, a);
        Random r = new Random(1);
        for (int i = 0; i < 30; i++) { pn[i][0] = r.nextFloat(); pn[i][1] = r.nextFloat(); pp[i][0] = r.nextFloat(); pp[i][1] = r.nextFloat(); }
    }

    public void setState(CmosModel m, CmosModel.State s, boolean transientMode) {
        model = m; state = s; this.transientMode = transientMode; invalidate();
    }

    static int regionColor(CmosModel.Region r) { return r == CmosModel.Region.OFF ? OFF : r == CmosModel.Region.LINEAR ? LIN : SAT; }

    /** Courant de référence pour la vitesse : pic statique, ou courant de saturation en mode charge / décharge. */
    private double iRef() {
        if (transientMode) { double i = model.iMaxSat(); return i <= 0 ? 1 : i; }
        // NEW-17 : le pic de courant n'est recalculé que si les paramètres changent (avant : 60 fois par seconde)
        String key = model.vdd + "|" + model.vtn + "|" + model.vtp + "|" + model.kn + "|" + model.kp + "|" + model.lambda;
        if (!key.equals(peakKey)) { peak = model.solve(model.switchingPoint()).id; peakKey = key; }
        return peak <= 0 ? 1 : peak;
    }
    private double peak; private String peakKey = "";

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (model == null || state == null) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        // dessin de 1000 × 292 (y de 15 à 307) agrandi au maximum et centré dans les deux sens
        float s = Math.min(getWidth() / 1000f, getHeight() / 292f);
        c.save();
        c.translate((getWidth() - 1000 * s) / 2f, (getHeight() - 292 * s) / 2f - 15 * s);
        c.scale(s, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFC9CED8); c.drawRect(20, 150, 980, 280, p);
        p.setColor(0xFFE7C3BF); c.drawRect(520, 150, 960, 245, p);
        p.setColor(INK); p.setTextSize(22); p.setFakeBoldText(true);
        c.drawText("Substrat P", 40, 268, p); c.drawText("Caisson N", 820, 236, p);
        double ref = iRef();
        drawTransistor(c, 80, true, dt, state.idN / ref);
        drawTransistor(c, 580, false, dt, state.idP / ref);
        p.setColor(Color.DKGRAY); p.setTextSize(24); p.setTextAlign(Paint.Align.CENTER);
        // ANO-15 : même séparateur décimal (virgule) partout ; AM-01 : au millivolt
        c.drawText(String.format(Locale.FRANCE, "Drains reliés : Vout = %.3f V", state.vout), 500, 30, p);
        c.drawText(String.format(Locale.FRANCE, "Grilles reliées : Vin = %.3f V", state.vin), 500, 300, p);
        p.setTextAlign(Paint.Align.LEFT); p.setFakeBoldText(false);
        if (transientMode) drawCapacitor(c);
        c.restore();
        postInvalidateOnAnimation();
    }

    /** +1 = charge par le PMOS, −1 = décharge par le NMOS, 0 = stable. */
    private int capacitorDirection() {
        double net = state.idP - state.idN;
        boolean atRail = state.vout < 1e-3 || state.vout > model.vdd - 1e-3;
        if (Math.abs(net) < STABLE_CURRENT || atRail && Math.abs(net) < 10 * STABLE_CURRENT) return 0;
        return net > 0 ? 1 : -1;
    }

    private void drawCapacitor(Canvas c) {
        float x = 440, y = 48, w = 120, h = 18;
        double f = state.vout / model.vdd;
        int dir = capacitorDirection();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFEEF1F5); c.drawRect(x, y, x + w, y + h, p);
        p.setColor(dir > 0 ? PMOS : dir < 0 ? NMOS : 0xFF6B717C); c.drawRect(x, y, x + (float) (w * f), y + h, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0xFF6B717C); c.drawRect(x, y, x + w, y + h, p);
        p.setStyle(Paint.Style.FILL); p.setColor(Color.DKGRAY); p.setTextSize(18); p.setTextAlign(Paint.Align.CENTER);
        String what = dir > 0 ? "charge (PMOS)" : dir < 0 ? "décharge (NMOS)" : "stable";
        c.drawText("C_L " + Math.round(f * 100) + " % – " + what, 500, 88, p);
        p.setTextAlign(Paint.Align.LEFT);
    }

    /**
     * Épaisseur du canal le long de la grille (u = 0 côté source, 1 côté drain), proportionnelle à la charge
     * d'inversion. En linéaire elle diminue vers le drain ; en saturation le canal est pincé avant le drain.
     */
    static double thickness(double u, double ov, double vds, double str) {
        if (ov <= 0) return 0;
        double t0 = 6 + 10 * str;
        double r = Math.min(1, vds / ov);
        if (r < 1) return t0 * Math.sqrt(Math.max(0, 1 - r * u));
        double up = 0.86;
        return u <= up ? t0 * Math.sqrt(Math.max(0.04, 1 - u / up)) : 0;
    }

    private void drawTransistor(Canvas c, int x0, boolean n, float dt, double iRel) {
        int sX = x0, dX = x0 + 260, gX = x0 + 110, gW = 150;
        CmosModel.Region reg = n ? state.regN : state.regP;
        double ov = n ? state.vgs - model.vtn : state.vsg - model.vtp;
        double vds = n ? state.vds : state.vsd;
        float str = (float) Math.max(0, Math.min(1, ov / (model.vdd - model.vtn)));
        p.setStyle(Paint.Style.FILL);
        p.setColor(n ? 0xFF9DB8EF : 0xFFF2A7A1);
        c.drawRect(sX, 150, sX + 110, 190, p); c.drawRect(dX, 150, dX + 110, 190, p);
        if (str > 0) {   // canal d'inversion, avec pincement côté drain en saturation
            channel.reset(); channel.moveTo(gX, 150);
            for (int i = 0; i <= 40; i++) { double u = i / 40.0; channel.lineTo((float) (gX + u * gW), (float) (150 + thickness(u, ov, vds, str))); }
            channel.lineTo(gX + gW, 150); channel.close();
            p.setColor(Color.argb((int) (80 + 175 * str), 244, 211, 94)); c.drawPath(channel, p);
            if (reg == CmosModel.Region.SATURATION) {
                p.setColor(0xFF8A6D00); p.setTextSize(16); c.drawText("pincement", gX + gW - 70, 208, p);
            }
        }
        p.setColor(0xFFF4ECC2); c.drawRect(gX, 140, gX + gW, 150, p);
        p.setColor(0xFF6B717C); c.drawRect(gX, 100, gX + gW, 140, p);
        p.setColor(0xFF9AA3B0); c.drawRect(sX + 35, 110, sX + 75, 150, p); c.drawRect(dX + 35, 110, dX + 75, 150, p);
        p.setColor(Color.WHITE); p.setTextSize(20); c.drawText("Grille", gX + 45, 127, p);
        p.setColor(n ? NMOS : PMOS); p.setTextSize(26); c.drawText(n ? "NMOS" : "PMOS", x0 + 135, 62, p);
        p.setColor(regionColor(reg)); c.drawCircle(x0 + 250, 53, 11, p);
        p.setColor(Color.DKGRAY); p.setTextSize(20); c.drawText(reg.label, x0 + 268, 60, p);
        for (int i = 0; i < 5; i++) {   // jauge de commande de grille (= rubans LED du canal sur la maquette)
            p.setColor(str > i / 5f ? Color.argb((int) (90 + 165 * str), 244, 211, 94) : 0xFF4B515B);
            c.drawCircle(gX + 15 + i * 30, 86, 7, p);
        }
        // vitesse proportionnelle au courant DU transistor : aucun déplacement si ce courant est nul (KAN-73, AND-10)
        float speed = iRel <= 1e-4 ? 0 : (float) (1.6 * Math.min(1.2, iRel));
        p.setColor(n ? NMOS : PMOS);
        for (float[] q : n ? pn : pp) {
            if (speed > 0) { q[0] += speed * dt; if (q[0] > 1) { q[0] -= 1; q[1] = (float) Math.random(); } }
            float xx = sX + 55 + q[0] * (dX - sX);
            boolean inChan = xx > gX && xx < gX + gW;
            float yy;
            if (inChan) {
                if (str <= 0) continue;
                double th = thickness((xx - gX) / gW, ov, vds, str);
                yy = th <= 0.5 ? 152 + q[1] * 3 : (float) (151 + q[1] * Math.max(1, th - 2));
            } else yy = 155 + q[1] * 30;
            c.drawCircle(xx, yy, 4, p);
        }
        // étiquettes dessinées après les porteurs, sur fond clair (ANO-13 côté PC)
        p.setTextSize(20); p.setFakeBoldText(true);
        String lab = n ? "n+" : "p+";
        float lw = p.measureText(lab);
        for (int bx : new int[] { sX, dX }) {
            box.set(bx + 55 - lw / 2 - 5, 160, bx + 55 + lw / 2 + 5, 184);
            p.setColor(Color.argb(215, 255, 255, 255)); c.drawRoundRect(box, 6, 6, p);
            p.setColor(INK); c.drawText(lab, bx + 55 - lw / 2, 179, p);
        }
        p.setFakeBoldText(false);
    }
}
