/* gfx.c – voir gfx.h. Code portable, sans HAL. */
#include "gfx.h"
#include "font7x12.h"
#include <stdlib.h>
#include <string.h>

static int clip(int *x, int *y, int *w, int *h)
{
    if (*x < 0) { *w += *x; *x = 0; }
    if (*y < 0) { *h += *y; *y = 0; }
    if (*x + *w > GFX_W) *w = GFX_W - *x;
    if (*y + *h > GFX_H) *h = GFX_H - *y;
    return *w > 0 && *h > 0;
}

void gfx_fill_rect(int x, int y, int w, int h, uint16_t c) { if (clip(&x, &y, &w, &h)) gfx_hw_fill(x, y, w, h, c); }
void gfx_clear(uint16_t c)                        { gfx_hw_fill(0, 0, GFX_W, GFX_H, c); }
void gfx_hline(int x, int y, int w, uint16_t c)   { gfx_fill_rect(x, y, w, 1, c); }
void gfx_vline(int x, int y, int h, uint16_t c)   { gfx_fill_rect(x, y, 1, h, c); }

void gfx_rect(int x, int y, int w, int h, uint16_t c)
{
    gfx_hline(x, y, w, c); gfx_hline(x, y + h - 1, w, c);
    gfx_vline(x, y, h, c); gfx_vline(x + w - 1, y, h, c);
}

/* Bresenham : les morceaux horizontaux ou verticaux sont envoyés en un seul rectangle (plus rapide en SPI) */
void gfx_line(int x0, int y0, int x1, int y1, uint16_t c)
{
    if (y0 == y1) { if (x1 < x0) { int t = x0; x0 = x1; x1 = t; } gfx_hline(x0, y0, x1 - x0 + 1, c); return; }
    if (x0 == x1) { if (y1 < y0) { int t = y0; y0 = y1; y1 = t; } gfx_vline(x0, y0, y1 - y0 + 1, c); return; }
    int dx = abs(x1 - x0), dy = -abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, e = dx + dy;
    for (;;) {
        gfx_fill_rect(x0, y0, 1, 1, c);
        if (x0 == x1 && y0 == y1) break;
        int e2 = 2 * e;
        if (e2 >= dy) { e += dy; x0 += sx; }
        if (e2 <= dx) { e += dx; y0 += sy; }
    }
}

void gfx_fill_circle(int x, int y, int r, uint16_t c)
{
    for (int j = -r; j <= r; j++) {
        int w = 0;
        while ((w + 1) * (w + 1) + j * j <= r * r) w++;
        gfx_hline(x - w, y + j, 2 * w + 1, c);
    }
}

int gfx_text_width(const char *s, int scale) { return (int)strlen(s) * FONT_W * scale; }

void gfx_text(int x, int y, const char *s, int scale, uint16_t fg, uint16_t bg)
{
    for (; *s; s++, x += FONT_W * scale) {
        unsigned char ch = (unsigned char)*s;
        if (ch < 32 || ch > 126) ch = '?';
        if (x + FONT_W * scale > GFX_W || y + FONT_H * scale > GFX_H || x < 0 || y < 0) continue;
        gfx_hw_blit1(x, y, FONT_W, FONT_H, font7x12[ch - 32], scale, fg, bg);
    }
}
