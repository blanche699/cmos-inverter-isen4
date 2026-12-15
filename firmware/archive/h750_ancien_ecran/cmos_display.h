/**
 * cmos_display.h – Écran 4,3" (480 x 272) de la STM32H750B-DK pour la maquette CMOS.
 * Reçoit les lignes de la NUCLEO-WB55RG sur USART1 (connecteur Arduino D0/D1) et affiche :
 *   - la courbe Vout = f(Vin) qui se TRACE au fil des mesures (jaune),
 *   - la courbe théorique du modèle (bleue, affichable/masquable au toucher),
 *   - Vin, Vout, Id, seuil VM, régime de chaque transistor, mode de la carte.
 * Zones tactiles : « Theorie » (affiche/masque la courbe bleue) et « Effacer » (recommence le tracé).
 */
#ifndef CMOS_DISPLAY_H
#define CMOS_DISPLAY_H

#include <stdint.h>

void CMOS_Display_Init(void);             /* après BSP_LCD_Init / UTIL_LCD_SetFuncDriver / BSP_TS_Init */
void CMOS_Display_OnLine(const char *line);   /* "CMOS,<vin_mV>,<vout_mV>" ou "INFO,<mode>,<source>" */
void CMOS_Display_OnTouch(uint16_t x, uint16_t y);
void CMOS_Display_Tick(uint32_t now_ms);  /* surveille la liaison (affiche « pas de donnees » après 1,5 s) */

#endif
