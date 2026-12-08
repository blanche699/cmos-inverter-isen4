package fr.isen.cmos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/** Coupe animée de l'inverseur : canal, électrons (bleu), trous (rouge), LED d'état. */
public final class InverterView extends View {
    static final int NMOS = 0xFF2F6FDF, PMOS = 0xFFD6453D, OFF = 0xFF8A93A3, LIN = 0xFFE0A100, SAT = 0xFF1F9D5A;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] pn = new float[30][2], pp = new float[30][2];
    private CmosModel model;
    private CmosModel.State state;
    private long last = 0;

    public InverterView(Context c, AttributeSet a) {
        super(c, a);
        Random r = new Random(1);
        for (int i = 0; i < 30; i++) { pn[i][0] = r.nextFloat(); pn[i][1] = r.nextFloat(); pp[i][0] = r.nextFloat(); pp[i][1] = r.nextFloat(); }
    }

    public void setState(CmosModel m, CmosModel.State s) { model = m; state = s; invalidate(); }

    static int regionColor(CmosModel.Region r) { return r == CmosModel.Region.OFF ? OFF : r == CmosModel.Region.LINEAR ? LIN : SAT; }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (model == null || state == null) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        float s = Math.min(getWidth() / 1000f, getHeight() / 300f);
        c.save();
        c.translate((getWidth() - 1000 * s) / 2f, 0);
        c.scale(s, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFC9CED8); c.drawRect(20, 150, 980, 280, p);
        p.setColor(0xFFE7C3BF); c.drawRect(520, 150, 960, 245, p);
        p.setColor(0xFF1D2633); p.setTextSize(22); p.setFakeBoldText(true);
        c.drawText("Substrat P", 40, 268, p); c.drawText("Caisson N", 820, 236, p);
        double imax = model.solve(model.switchingPoint()).id;
        if (imax <= 0) imax = 1;
        drawTransistor(c, 80, true, dt, imax);
        drawTransistor(c, 580, false, dt, imax);
        p.setColor(Color.DKGRAY); p.setTextSize(24); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(String.format("Vout = %.2f V", state.vout), 500, 30, p);
        c.drawText(String.format("Vin = %.2f V", state.vin), 500, 298, p);
        p.setTextAlign(Paint.Align.LEFT); p.setFakeBoldText(false);
        c.restore();
        postInvalidateOnAnimation();
    }

    private void drawTransistor(Canvas c, int x0, boolean n, float dt, double imax) {
        int sX = x0, dX = x0 + 260, gX = x0 + 110, gW = 150;
        CmosModel.Region reg = n ? state.regN : state.regP;
        double ov = n ? state.vgs - model.vtn : state.vsg - model.vtp;
        float str = (float) Math.max(0, Math.min(1, ov / (model.vdd - model.vtn)));
        p.setColor(n ? 0xFF9DB8EF : 0xFFF2A7A1);
        c.drawRect(sX, 150, sX + 110, 190, p); c.drawRect(dX, 150, dX + 110, 190, p);
        if (str > 0) { p.setColor(Color.argb((int) (80 + 175 * str), 244, 211, 94)); c.drawRect(gX, 150, gX + gW, 156 + 10 * str, p); }
        p.setColor(0xFFF4ECC2); c.drawRect(gX, 140, gX + gW, 150, p);
        p.setColor(0xFF6B717C); c.drawRect(gX, 100, gX + gW, 140, p);
        p.setColor(0xFF9AA3B0); c.drawRect(sX + 35, 110, sX + 75, 150, p); c.drawRect(dX + 35, 110, dX + 75, 150, p);
        p.setColor(Color.WHITE); p.setTextSize(20); c.drawText("Grille", gX + 45, 127, p);
        p.setColor(n ? NMOS : PMOS); p.setTextSize(26); c.drawText(n ? "NMOS" : "PMOS", x0 + 135, 62, p);
        p.setColor(regionColor(reg)); c.drawCircle(x0 + 250, 53, 11, p);
        p.setColor(Color.DKGRAY); p.setTextSize(20); c.drawText(reg.label, x0 + 268, 60, p);
        for (int i = 0; i < 5; i++) {
            p.setColor(str > i / 5f ? Color.argb((int) (90 + 165 * str), 244, 211, 94) : 0xFF4B515B);
            c.drawCircle(gX + 15 + i * 30, 86, 7, p);
        }
        float speed = (float) (1.6 * Math.min(1.2, state.id / imax));   // KAN-73 : aucun mouvement si Id = 0 (plateaux)
        if (speed < 1e-3f) speed = 0;
        p.setColor(n ? NMOS : PMOS);
        for (float[] q : n ? pn : pp) {
            if (str > 0) { q[0] += speed * dt; if (q[0] > 1) { q[0] -= 1; q[1] = (float) Math.random(); } }
            float xx = sX + 55 + q[0] * (dX - sX);
            boolean inChan = xx > gX && xx < gX + gW;
            if (str <= 0 && inChan) continue;
            float yy = inChan ? 152 + q[1] * (4 + 10 * str) : 155 + q[1] * 30;
            c.drawCircle(xx, yy, 4, p);
        }
    }
}
