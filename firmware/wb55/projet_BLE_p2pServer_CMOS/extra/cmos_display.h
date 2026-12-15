/**
 * cmos_display.h – Affichage de la maquette CMOS sur l'écran TFT ILI9341 (320 x 240, SPI1),
 * branché directement sur la NUCLEO-WB55RG (plus de deuxième carte pour l'écran).
 *
 * Affiche :
 *   - la courbe Vout = f(Vin) qui se TRACE au fil des mesures (jaune),
 *   - la courbe théorique du modèle (bleue),
 *   - Vin, Vout, Id, seuil VM, régime de chaque transistor, mode de la carte.
 * Il reçoit exactement les mêmes lignes que le PC : "CMOS,<vin_mV>,<vout_mV>" et "INFO,<mode>,<source>".
 * Le tracé jaune est effacé automatiquement quand le mode ou la source change.
 */
#ifndef CMOS_DISPLAY_H
#define CMOS_DISPLAY_H

void CMOS_Display_Init(void);                 /* après ILI9341_Init() */
void CMOS_Display_OnLine(const char *line);   /* une ligne du protocole, sans le '\n' */
void CMOS_Display_ToggleTheory(void);         /* affiche / masque la courbe bleue (pour le bouton, KAN-32) */
void CMOS_Display_Clear(void);                /* recommence le tracé jaune */

#endif
