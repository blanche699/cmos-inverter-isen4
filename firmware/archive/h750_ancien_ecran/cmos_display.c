/* cmos_display.c – voir cmos_display.h. Dessin avec la bibliothèque ST « stm32_lcd » (Utilities/lcd). */
#include "cmos_display.h"
#include "cmos_model.h"
#include "stm32_lcd.h"
#include <stdio.h>
#include <string.h>
#include <stdlib.h>

/* ---------- couleurs (ARGB8888) ---------- */
#define C_BG      0xFFF2F4F7u
#define C_PANEL   0xFFFFFFFFu
#define C_HEAD    0xFF1D2633u
#define C_GRID    0xFFE3E7EEu
#define C_AXIS    0xFF8A93A3u
#define C_TEXT    0xFF1D2633u
#define C_MUTED   0xFF5D6878u
#define C_THEORY  0xFF2A5BD7u
#define C_TRACE   0xFFE0A100u
#define C_CURSOR  0xFFD6453Du
#define C_NMOS    0xFF2F6FDFu
#define C_PMOS    0xFFD6453Du
#define C_OFF     0xFF8A93A3u
#define C_LIN     0xFFE0A100u
#define C_SAT     0xFF1F9D5Au
#define C_WHITE   0xFFFFFFFFu

/* ---------- géométrie ---------- */
#define PX   46      /* zone du graphique */
#define PY   36
#define PW   252
#define PH   190
#define RX   318     /* panneau de droite */
#define RW   156
#define BIN_MV   20
#define NBINS    (3300 / BIN_MV + 1)

static const cmos_params_t *P = &CMOS_DEFAULT_PARAMS;
static int16_t  trace[NBINS];          /* Vout mesuré (mV) par tranche de 20 mV de Vin, -1 = vide */
static int      show_theory = 1;
static int      last_vin = -1, last_vout = -1;
static uint32_t last_rx_ms = 0, now_ms_cache = 0;
static int      link_ok = 0;
static char     mode_txt[12] = "?", src_txt[12] = "?";

static int x_of(double v) { return PX + (int)(v / P->vdd * PW + 0.5); }
static int y_of(double v) { return PY + PH - (int)(v / P->vdd * PH + 0.5); }

static void text(int x, int y, const char *s, sFONT *f, uint32_t fg, uint32_t bg)
{
    UTIL_LCD_SetFont(f);
    UTIL_LCD_SetTextColor(fg);
    UTIL_LCD_SetBackColor(bg);
    UTIL_LCD_DisplayStringAt((uint32_t)x, (uint32_t)y, (uint8_t *)s, LEFT_MODE);
}

static uint32_t region_color(cmos_region_t r) { return r == CMOS_OFF ? C_OFF : r == CMOS_LINEAR ? C_LIN : C_SAT; }

/* ---------- graphique ---------- */
static void draw_theory(void)
{
    cmos_state_t s;
    int px = 0, py = 0;
    for (int i = 0; i <= 132; i++) {
        cmos_solve(P, P->vdd * i / 132.0, &s);
        int x = x_of(s.vin), y = y_of(s.vout);
        if (i) { UTIL_LCD_DrawLine(px, py, x, y, C_THEORY); UTIL_LCD_DrawLine(px, py + 1, x, y + 1, C_THEORY); }
        px = x; py = y;
    }
}

static void draw_trace_bin(int b)
{
    if (trace[b] < 0) return;
    int x = x_of(b * BIN_MV / 1000.0), y = y_of(trace[b] / 1000.0);
    for (int d = -3; d <= 3; d++) {           /* relier au point voisin le plus proche de chaque côté */
        int n = b + d;
        if (d == 0 || n < 0 || n >= NBINS || trace[n] < 0) continue;
        if (abs(d) > 1) { int gap = 0; for (int k = (d > 0 ? b + 1 : n + 1); k < (d > 0 ? n : b); k++) if (trace[k] >= 0) gap = 1; if (gap) continue; }
        int x2 = x_of(n * BIN_MV / 1000.0), y2 = y_of(trace[n] / 1000.0);
        UTIL_LCD_DrawLine(x, y, x2, y2, C_TRACE);
        UTIL_LCD_DrawLine(x, y + 1, x2, y2 + 1, C_TRACE);
    }
    UTIL_LCD_FillCircle(x, y, 2, C_TRACE);
}

static void draw_plot(void)
{
    char buf[8];
    UTIL_LCD_FillRect(4, 28, RX - 10, 240, C_PANEL);
    for (int k = 0; k <= 5; k++) {
        int x = PX + PW * k / 5, y = PY + PH - PH * k / 5;
        UTIL_LCD_DrawVLine(x, PY, PH, C_GRID);
        UTIL_LCD_DrawHLine(PX, y, PW, C_GRID);
        snprintf(buf, sizeof buf, "%.1f", P->vdd * k / 5);
        text(x - 9, PY + PH + 14, buf, &Font12, C_MUTED, C_PANEL);
        text(6, y - 6, buf, &Font12, C_MUTED, C_PANEL);
    }
    UTIL_LCD_DrawRect(PX, PY, PW + 1, PH + 1, C_AXIS);
    text(PX + PW - 48, PY + PH + 28, "Vin (V)", &Font12, C_MUTED, C_PANEL);
    text(PX + 4, PY + 3, "Vout (V)", &Font12, C_MUTED, C_PANEL);
    if (show_theory) draw_theory();
    for (int b = 0; b < NBINS; b++) draw_trace_bin(b);
}

/* repères rouges sous l'axe X (Vin) et à gauche de l'axe Y (Vout) : seule cette bande est effacée */
static void draw_cursor(int vin_mv, int vout_mv)
{
    UTIL_LCD_FillRect(PX - 6, PY + PH + 2, PW + 12, 10, C_PANEL);
    UTIL_LCD_FillRect(PX - 12, PY - 6, 10, PH + 12, C_PANEL);
    int x = x_of(vin_mv / 1000.0), y = y_of(vout_mv / 1000.0);
    for (int i = 0; i < 7; i++) {
        UTIL_LCD_DrawHLine(x - i, PY + PH + 3 + i, 2 * i + 1, C_CURSOR);   /* triangle pointant vers le haut */
        UTIL_LCD_DrawVLine(PX - 10 + i, y - (6 - i), 2 * (6 - i) + 1, C_CURSOR);   /* triangle pointant vers la droite */
    }
}

/* ---------- panneau de droite ---------- */
static void draw_buttons(void)
{
    UTIL_LCD_FillRect(RX, 226, 74, 40, show_theory ? C_THEORY : C_OFF);
    text(RX + 9, 240, "Theorie", &Font12, C_WHITE, show_theory ? C_THEORY : C_OFF);
    UTIL_LCD_FillRect(RX + 82, 226, 74, 40, C_HEAD);
    text(RX + 93, 240, "Effacer", &Font12, C_WHITE, C_HEAD);
}

static void draw_values(int vin_mv, int vout_mv)
{
    char buf[40];
    cmos_state_t s;
    cmos_solve(P, vin_mv / 1000.0, &s);
    UTIL_LCD_FillRect(RX, 28, RW, 192, C_PANEL);
    snprintf(buf, sizeof buf, "Vin  %4.2f V", vin_mv / 1000.0);   text(RX + 6, 34, buf, &Font16, C_TEXT, C_PANEL);
    snprintf(buf, sizeof buf, "Vout %4.2f V", vout_mv / 1000.0);  text(RX + 6, 54, buf, &Font16, C_TEXT, C_PANEL);
    snprintf(buf, sizeof buf, "Id   %5.1f uA", s.id * 1e6);       text(RX + 6, 76, buf, &Font12, C_MUTED, C_PANEL);
    snprintf(buf, sizeof buf, "VM   %4.2f V", cmos_switching_point(P)); text(RX + 6, 92, buf, &Font12, C_MUTED, C_PANEL);

    text(RX + 6, 114, "PMOS", &Font16, C_PMOS, C_PANEL);
    UTIL_LCD_FillRect(RX + 60, 110, 90, 22, region_color(s.reg_p));
    text(RX + 66, 115, cmos_region_label(s.reg_p), &Font12, C_WHITE, region_color(s.reg_p));
    text(RX + 6, 144, "NMOS", &Font16, C_NMOS, C_PANEL);
    UTIL_LCD_FillRect(RX + 60, 140, 90, 22, region_color(s.reg_n));
    text(RX + 66, 145, cmos_region_label(s.reg_n), &Font12, C_WHITE, region_color(s.reg_n));

    snprintf(buf, sizeof buf, "Carte : %s %s", mode_txt, src_txt);
    text(RX + 6, 172, buf, &Font12, C_MUTED, C_PANEL);
    text(RX + 6, 190, "Bleu : theorie", &Font12, C_THEORY, C_PANEL);
    text(RX + 6, 204, "Jaune: mesures", &Font12, C_TRACE, C_PANEL);
}

static void draw_header(void)
{
    UTIL_LCD_FillRect(0, 0, 480, 24, C_HEAD);
    text(8, 6, "Inverseur CMOS - maquette ISEN4", &Font12, C_WHITE, C_HEAD);
    UTIL_LCD_FillCircle(462, 12, 5, link_ok ? C_SAT : C_CURSOR);
    text(360, 6, link_ok ? "carte OK " : "pas de donnees", &Font12, C_WHITE, C_HEAD);
}

/* ---------- API ---------- */
void CMOS_Display_Init(void)
{
    for (int b = 0; b < NBINS; b++) trace[b] = -1;
    UTIL_LCD_Clear(C_BG);
    draw_header();
    draw_plot();
    draw_values(0, 3300);
    draw_buttons();
}

void CMOS_Display_OnLine(const char *line)
{
    if (!strncmp(line, "INFO,", 5)) {
        const char *m = line + 5, *c = strchr(m, ',');
        if (c) {
            size_t n = (size_t)(c - m); if (n >= sizeof mode_txt) n = sizeof mode_txt - 1;
            memcpy(mode_txt, m, n); mode_txt[n] = 0;
            strncpy(src_txt, c + 1, sizeof src_txt - 1); src_txt[sizeof src_txt - 1] = 0;
            src_txt[strcspn(src_txt, "\r\n")] = 0;
        }
        return;
    }
    if (strncmp(line, "CMOS,", 5) != 0) return;
    char *end;
    long vin = strtol(line + 5, &end, 10), vout;
    if (end == line + 5) return;
    if (*end == ',') vout = strtol(end + 1, NULL, 10);
    else { cmos_state_t s; cmos_solve(P, vin / 1000.0, &s); vout = (long)(s.vout * 1000 + 0.5); }
    if (vin < 0) vin = 0;
    if (vin > 3300) vin = 3300;
    if (vout < 0) vout = 0;
    if (vout > 3300) vout = 3300;

    last_rx_ms = now_ms_cache;
    if (!link_ok) { link_ok = 1; draw_header(); }

    int b = (int)(vin / BIN_MV);
    if (trace[b] < 0 || abs(trace[b] - (int)vout) > 15) { trace[b] = (int16_t)vout; draw_trace_bin(b); }
    if (vin != last_vin || vout != last_vout) {
        draw_cursor((int)vin, (int)vout);
        draw_values((int)vin, (int)vout);
        last_vin = (int)vin; last_vout = (int)vout;
    }
}

void CMOS_Display_OnTouch(uint16_t x, uint16_t y)
{
    if (y < 226) return;
    if (x >= RX && x < RX + 74) show_theory = !show_theory;
    else if (x >= RX + 82 && x < RX + 156) { for (int b = 0; b < NBINS; b++) trace[b] = -1; }
    else return;
    draw_plot();
    draw_buttons();
    if (last_vin >= 0) draw_cursor(last_vin, last_vout);
}

void CMOS_Display_Tick(uint32_t now_ms)
{
    now_ms_cache = now_ms;
    if (link_ok && now_ms - last_rx_ms > 1500) { link_ok = 0; draw_header(); }
}
