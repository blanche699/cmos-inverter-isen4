/**
 * gfx.h – Petite bibliothèque de dessin pour l'écran TFT ILI9341 (320 x 240, couleurs RGB565).
 * Le code de dessin (gfx.c, cmos_display.c) est portable. Seules deux fonctions dépendent du matériel :
 *   - gfx_hw_fill()  : remplit un rectangle d'une couleur ;
 *   - gfx_hw_blit1() : dessine une image 1 bit (texte) avec une couleur d'avant-plan et de fond.
 * Elles sont fournies par ili9341.c sur la carte, et par test/mock_gfx.c pour les tests sur PC.
 */
#ifndef CMOS_GFX_H
#define CMOS_GFX_H

#include <stdint.h>

#define GFX_W 320
#define GFX_H 240

/* RGB565 à partir de R, G, B sur 8 bits */
#define RGB(r, g, b) ((uint16_t)((((r) & 0xF8) << 8) | (((g) & 0xFC) << 3) | ((b) >> 3)))

/* ---- fournies par le pilote matériel ---- */
void gfx_hw_fill(int x, int y, int w, int h, uint16_t c);
void gfx_hw_blit1(int x, int y, int w, int h, const uint8_t *rows, int scale, uint16_t fg, uint16_t bg);

/* ---- dessin (gfx.c) ---- */
void gfx_clear(uint16_t c);
void gfx_fill_rect(int x, int y, int w, int h, uint16_t c);
void gfx_rect(int x, int y, int w, int h, uint16_t c);
void gfx_hline(int x, int y, int w, uint16_t c);
void gfx_vline(int x, int y, int h, uint16_t c);
void gfx_line(int x0, int y0, int x1, int y1, uint16_t c);
void gfx_fill_circle(int x, int y, int r, uint16_t c);
/* texte ASCII (sans accents), police 7 x 12 ; scale = 1 ou 2 */
void gfx_text(int x, int y, const char *s, int scale, uint16_t fg, uint16_t bg);
int  gfx_text_width(const char *s, int scale);

#endif
