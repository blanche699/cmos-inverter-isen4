/* mock_gfx.c – remplace ili9341.c pour les tests sur PC : dessine dans une image 320 x 240 en mémoire. */
#include <stdio.h>
#include "gfx.h"
static uint16_t fb[GFX_H][GFX_W];
void gfx_hw_fill(int x, int y, int w, int h, uint16_t c)
{ for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) fb[j][i] = c; }
void gfx_hw_blit1(int x, int y, int w, int h, const uint8_t *rows, int scale, uint16_t fg, uint16_t bg)
{
    for (int j = 0; j < h * scale; j++) for (int i = 0; i < w * scale; i++)
        fb[y + j][x + i] = (rows[j / scale] & (0x80 >> (i / scale))) ? fg : bg;
}
void dump(const char *name)   /* image PPM, à ouvrir avec GIMP ou à convertir en PNG */
{
    FILE *f = fopen(name, "wb");
    fprintf(f, "P6 %d %d 255\n", GFX_W, GFX_H);
    for (int j = 0; j < GFX_H; j++) for (int i = 0; i < GFX_W; i++) {
        uint16_t c = fb[j][i];
        fputc((c >> 8) & 0xF8, f); fputc((c >> 3) & 0xFC, f); fputc((c << 3) & 0xF8, f);
    }
    fclose(f);
}
