/* cmos_display.c – voir cmos_display.h. Dessin avec gfx.h (pilote ili9341.c sur la carte).
 * Pas de printf("%f") : la bibliothèque C « nano » de la carte ne l'affiche pas. Tout est en millivolts entiers. */
#include "cmos_display.h"
#include "cmos_model.h"
#include "gfx.h"
#include <stdio.h>
#include <string.h>
#include <stdlib.h>

/* ---------- couleurs (RGB565) ---------- */
#define C_BG      RGB(0xF2, 0xF4, 0xF7)
#define C_PANEL   RGB(0xFF, 0xFF, 0xFF)
#define C_HEAD    RGB(0x1D, 0x26, 0x33)
#define C_GRID    RGB(0xE3, 0xE7, 0xEE)
#define C_AXIS    RGB(0x8A, 0x93, 0xA3)
#define C_TEXT    RGB(0x1D, 0x26, 0x33)
#define C_MUTED   RGB(0x5D, 0x68, 0x78)
#define C_THEORY  RGB(0x2A, 0x5B, 0xD7)
#define C_TRACE   RGB(0xE0, 0xA1, 0x00)
#define C_CURSOR  RGB(0xD6, 0x45, 0x3D)
#define C_NMOS    RGB(0x2F, 0x6F, 0xDF)
#define C_PMOS    RGB(0xD6, 0x45, 0x3D)
#define C_OFF     RGB(0x8A, 0x93, 0xA3)
#define C_LIN     RGB(0xE0, 0xA1, 0x00)
#define C_SAT     RGB(0x1F, 0x9D, 0x5A)
#define C_WHITE   RGB(0xFF, 0xFF, 0xFF)

/* ---------- géométrie (320 x 240) ---------- */
#define HEAD_H 18
#define PX   34      /* zone du graphique */
#define PY   26
#define PW   176
#define PH   176
#define RX   222     /* panneau de droite */
#define RW   94
#define BIN_MV   20
#define NBINS    (3300 / BIN_MV + 1)
#define VDD_MV   3300

static const cmos_params_t *P = &CMOS_DEFAULT_PARAMS;
static int16_t  trace[NBINS];          /* Vout mesuré (mV) par tranche de 20 mV de Vin, -1 = vide */
static int      show_theory = 1;
static int      last_vin = -1, last_vout = -1;
static int      last_reg_n = -1, last_reg_p = -1;
static char     mode_txt[8] = "?", src_txt[8] = "?";

static int x_of(int mv) { return PX + (mv * PW + VDD_MV / 2) / VDD_MV; }
static int y_of(int mv) { return PY + PH - (mv * PH + VDD_MV / 2) / VDD_MV; }

/* "1.65" à partir de 1650 mV */
static void fmt_v(char *b, size_t n, int mv) { snprintf(b, n, "%d.%02d", (mv / 1000) % 10, (mv % 1000 + 5) / 10 > 99 ? 99 : (mv % 1000 + 5) / 10); }

static uint16_t region_color(cmos_region_t r) { return r == CMOS_OFF ? C_OFF : r == CMOS_LINEAR ? C_LIN : C_SAT; }

/* ---------- graphique ---------- */
static void draw_theory(void)
{
    cmos_state_t s;
    int px = 0, py = 0;
    for (int i = 0; i <= 88; i++) {
        cmos_solve(P, P->vdd * i / 88.0, &s);
        int x = x_of((int)(s.vin * 1000 + 0.5)), y = y_of((int)(s.vout * 1000 + 0.5));
        if (i) { gfx_line(px, py, x, y, C_THEORY); gfx_line(px, py + 1, x, y + 1, C_THEORY); }
        px = x; py = y;
    }
}

static void draw_trace_bin(int b)
{
    if (trace[b] < 0) return;
    int x = x_of(b * BIN_MV), y = y_of(trace[b]);
    for (int d = -3; d <= 3; d++) {           /* relier au point voisin le plus proche de chaque côté */
        int n = b + d;
        if (d == 0 || n < 0 || n >= NBINS || trace[n] < 0) continue;
        if (abs(d) > 1) { int gap = 0; for (int k = (d > 0 ? b + 1 : n + 1); k < (d > 0 ? n : b); k++) if (trace[k] >= 0) gap = 1; if (gap) continue; }
        gfx_line(x, y, x_of(n * BIN_MV), y_of(trace[n]), C_TRACE);
        gfx_line(x, y + 1, x_of(n * BIN_MV), y_of(trace[n]) + 1, C_TRACE);
    }
    gfx_fill_circle(x, y, 2, C_TRACE);
}

static void draw_plot(void)
{
    char buf[12];
    gfx_fill_rect(2, HEAD_H + 2, RX - 6, GFX_H - HEAD_H - 4, C_PANEL);
    for (int k = 0; k <= 5; k++) {
        int mv = VDD_MV * k / 5, x = x_of(mv), y = y_of(mv);
        gfx_vline(x, PY, PH, C_GRID);
        gfx_hline(PX, y, PW, C_GRID);
        fmt_v(buf, sizeof buf, mv); buf[3] = 0;          /* "1.3" */
        gfx_text(x - 10, PY + PH + 10, buf, 1, C_MUTED, C_PANEL);
        gfx_text(4, y - 6, buf, 1, C_MUTED, C_PANEL);
    }
    gfx_rect(PX, PY, PW + 1, PH + 1, C_AXIS);
    gfx_text(PX + PW - 49, PY + PH + 24, "Vin (V)", 1, C_MUTED, C_PANEL);
    gfx_text(PX + 3, PY + PH - 14, "Vout (V)", 1, C_MUTED, C_PANEL);
    if (show_theory) draw_theory();
    for (int b = 0; b < NBINS; b++) draw_trace_bin(b);
}

/* repères rouges sous l'axe X (Vin) et à gauche de l'axe Y (Vout) : seule cette bande est effacée */
static void draw_cursor(int vin_mv, int vout_mv)
{
    gfx_fill_rect(PX - 6, PY + PH + 2, PW + 12, 7, C_PANEL);
    gfx_fill_rect(PX - 9, PY - 6, 7, PH + 12, C_PANEL);
    int x = x_of(vin_mv), y = y_of(vout_mv);
    for (int i = 0; i < 5; i++) {
        gfx_hline(x - i, PY + PH + 3 + i, 2 * i + 1, C_CURSOR);          /* triangle vers le haut */
        gfx_vline(PX - 8 + i, y - (4 - i), 2 * (4 - i) + 1, C_CURSOR);   /* triangle vers la droite */
    }
}

/* ---------- panneau de droite ---------- */
static void draw_region(int y, cmos_region_t r)
{
    gfx_fill_rect(RX + 4, y, RW - 8, 16, region_color(r));
    const char *l = cmos_region_label(r);
    gfx_text(RX + (RW - gfx_text_width(l, 1)) / 2, y + 2, l, 1, C_WHITE, region_color(r));
}

static void draw_values(int vin_mv, int vout_mv)
{
    char buf[24], v[12];
    cmos_state_t s;
    cmos_solve(P, vin_mv / 1000.0, &s);
    fmt_v(v, sizeof v, vin_mv);  snprintf(buf, sizeof buf, "%s V", v); gfx_text(RX + 4, 36, buf, 2, C_TEXT, C_PANEL);
    fmt_v(v, sizeof v, vout_mv); snprintf(buf, sizeof buf, "%s V", v); gfx_text(RX + 4, 76, buf, 2, C_TEXT, C_PANEL);
    int id10 = (int)(s.id * 1e7 + 0.5);                        /* dixièmes de µA */
    snprintf(buf, sizeof buf, "Id %3d.%d uA", id10 / 10, id10 % 10); gfx_text(RX + 4, 104, buf, 1, C_MUTED, C_PANEL);
    if ((int)s.reg_p != last_reg_p) { draw_region(148, s.reg_p); last_reg_p = (int)s.reg_p; }
    if ((int)s.reg_n != last_reg_n) { draw_region(184, s.reg_n); last_reg_n = (int)s.reg_n; }
}

static void draw_mode(void)
{
    char buf[16];
    snprintf(buf, sizeof buf, "%-3s %-6s", mode_txt, src_txt);
    gfx_text(RX + 4, 204, buf, 1, C_MUTED, C_PANEL);
}

static void draw_panel(void)
{
    char buf[24], v[12];
    gfx_fill_rect(RX - 2, HEAD_H + 2, RW + 2, GFX_H - HEAD_H - 4, C_PANEL);
    gfx_text(RX + 4, 22, "Vin", 1, C_MUTED, C_PANEL);
    gfx_text(RX + 4, 62, "Vout", 1, C_MUTED, C_PANEL);
    fmt_v(v, sizeof v, (int)(cmos_switching_point(P) * 1000 + 0.5));
    snprintf(buf, sizeof buf, "VM %s V", v); gfx_text(RX + 4, 118, buf, 1, C_MUTED, C_PANEL);
    gfx_text(RX + 4, 135, "PMOS", 1, C_PMOS, C_PANEL);
    gfx_text(RX + 4, 171, "NMOS", 1, C_NMOS, C_PANEL);
    gfx_text(RX + 4, 216, "Bleu: theorie", 1, C_THEORY, C_PANEL);
    gfx_text(RX + 4, 227, "Jaune: mesure", 1, C_TRACE, C_PANEL);
    last_reg_n = last_reg_p = -1;
    draw_mode();
}

static void draw_header(void)
{
    gfx_fill_rect(0, 0, GFX_W, HEAD_H, C_HEAD);
    gfx_text(6, 3, "Inverseur CMOS - maquette ISEN4", 1, C_WHITE, C_HEAD);
}

static void clear_trace(void) { for (int b = 0; b < NBINS; b++) trace[b] = -1; }

/* ---------- API ---------- */
void CMOS_Display_Init(void)
{
    clear_trace();
    gfx_clear(C_BG);
    draw_header();
    draw_plot();
    draw_panel();
    draw_values(0, VDD_MV);
    last_vin = last_vout = -1;
}

static void redraw_plot(void)
{
    draw_plot();
    if (last_vin >= 0) draw_cursor(last_vin, last_vout);
}

void CMOS_Display_ToggleTheory(void) { show_theory = !show_theory; redraw_plot(); }
void CMOS_Display_Clear(void)        { clear_trace(); redraw_plot(); }

void CMOS_Display_OnLine(const char *line)
{
    if (!strncmp(line, "INFO,", 5)) {
        char m[8] = "", s[8] = "";
        const char *a = line + 5, *c = strchr(a, ',');
        if (!c) return;
        size_t n = (size_t)(c - a); if (n >= sizeof m) n = sizeof m - 1;
        memcpy(m, a, n);
        strncpy(s, c + 1, sizeof s - 1); s[strcspn(s, "\r\n")] = 0;
        if (strcmp(m, mode_txt) || strcmp(s, src_txt)) {      /* nouveau mode ou nouvelle source : nouveau tracé */
            strcpy(mode_txt, m); strcpy(src_txt, s);
            draw_mode();
            CMOS_Display_Clear();
        }
        return;
    }
    if (strncmp(line, "CMOS,", 5) != 0) return;
    char *end;
    long vin = strtol(line + 5, &end, 10), vout;
    if (end == line + 5) return;
    if (*end == ',') vout = strtol(end + 1, NULL, 10);
    else { cmos_state_t st; cmos_solve(P, vin / 1000.0, &st); vout = (long)(st.vout * 1000 + 0.5); }
    if (vin < 0) vin = 0;
    if (vin > VDD_MV) vin = VDD_MV;
    if (vout < 0) vout = 0;
    if (vout > VDD_MV) vout = VDD_MV;

    int b = (int)(vin / BIN_MV);
    if (trace[b] < 0 || abs(trace[b] - (int)vout) > 15) { trace[b] = (int16_t)vout; draw_trace_bin(b); }
    if (vin != last_vin || vout != last_vout) {
        draw_cursor((int)vin, (int)vout);
        draw_values((int)vin, (int)vout);
        last_vin = (int)vin; last_vout = (int)vout;
    }
}
