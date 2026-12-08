/* cmos_model.c – voir cmos_model.h */
#include "cmos_model.h"

const cmos_params_t CMOS_DEFAULT_PARAMS = { 3.3, 0.7, 0.7, 200e-6, 200e-6, 0.05 };

static double current(double vov, double vds, double k, double lam)
{
    if (vov <= 0.0) return 0.0;
    if (vds < vov) return k * (vov * vds - vds * vds / 2.0) * (1.0 + lam * vds);
    return 0.5 * k * vov * vov * (1.0 + lam * vds);
}

static cmos_region_t region(double vov, double vds)
{
    if (vov <= 0.0) return CMOS_OFF;
    return vds < vov ? CMOS_LINEAR : CMOS_SATURATION;
}

void cmos_solve(const cmos_params_t *p, double vin, cmos_state_t *s)
{
    if (vin < 0.0) vin = 0.0;
    if (vin > p->vdd) vin = p->vdd;
    double vov_n = vin - p->vtn, vov_p = (p->vdd - vin) - p->vtp, vout;

    if (vov_n <= 0.0 && vov_p <= 0.0)      vout = p->vdd / 2.0;
    else if (vov_n <= 0.0)                 vout = p->vdd;
    else if (vov_p <= 0.0)                 vout = 0.0;
    else {
        double a = 0.0, b = p->vdd;        /* dichotomie : I_NMOS(Vout) = I_PMOS(Vout) */
        for (int k = 0; k < 40; k++) {
            double m = (a + b) / 2.0;
            double f = current(vov_n, m, p->kn, p->lambda) - current(vov_p, p->vdd - m, p->kp, p->lambda);
            if (f > 0.0) b = m; else a = m;
        }
        vout = (a + b) / 2.0;
    }
    s->vin = vin;
    s->vout = vout;
    s->id = (current(vov_n, vout, p->kn, p->lambda) + current(vov_p, p->vdd - vout, p->kp, p->lambda)) / 2.0;
    s->reg_n = region(vov_n, vout);
    s->reg_p = region(vov_p, p->vdd - vout);
}

double cmos_switching_point(const cmos_params_t *p)
{
    double a = 0.0, b = p->vdd;
    cmos_state_t s;
    for (int k = 0; k < 40; k++) {
        double m = (a + b) / 2.0;
        cmos_solve(p, m, &s);
        if (s.vout > m) a = m; else b = m;
    }
    return (a + b) / 2.0;
}

const char *cmos_region_label(cmos_region_t r)
{
    return r == CMOS_OFF ? "Bloque" : r == CMOS_LINEAR ? "Lineaire" : "Sature";
}
