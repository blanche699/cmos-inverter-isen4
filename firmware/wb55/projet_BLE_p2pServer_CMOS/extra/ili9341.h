/**
 * ili9341.h – Pilote de l'écran TFT ILI9341 (240 x 320) en SPI sur la NUCLEO-WB55RG.
 * Écran fourni par M. Marietti (14/12/2026). Utilisé en paysage : 320 x 240.
 *
 * Branchement (connecteur Arduino de la NUCLEO) :
 *   Écran      NUCLEO-WB55RG
 *   VCC        3V3 ou 5V selon le module (lire la sérigraphie : beaucoup de modules ont un régulateur)
 *   GND        GND
 *   CS         D10 = PA4          (UM2819 : D10 = PA4 par défaut, ou PB10 si les ponts de soudure ont été changés)
 *   RESET      D8  = PC12
 *   DC (D/C)   D9  = PA9
 *   SDI(MOSI)  D11 = PA7          (SPI1)
 *   SCK        D13 = PA5          (SPI1)
 *   LED        3V3 (rétroéclairage ; certains modules veulent une résistance, voir la sérigraphie)
 *   SDO(MISO)  D12 = PA6          (facultatif : l'écran n'est jamais lu)
 *
 * Broches vérifiées dans le manuel ST UM2819 (NUCLEO-WB55RG), tableau des connecteurs ARDUINO.
 * Pour changer DC ou RESET, il suffit de modifier les 4 définitions ci-dessous.
 * Ne pas utiliser A0/A1 (mesures de Vin et Vout) ni D7 (PC13 = bouton SW1).
 * D6 (PA8) reste libre pour le ruban LED (KAN-34).
 */
#ifndef ILI9341_H
#define ILI9341_H

#include <stdint.h>

#ifndef ILI9341_DC_PORT
#define ILI9341_DC_PORT   GPIOA
#define ILI9341_DC_PIN    GPIO_PIN_9    /* D9  = PA9  */
#define ILI9341_RST_PORT  GPIOC
#define ILI9341_RST_PIN   GPIO_PIN_12   /* D8  = PC12 */
#endif
#define ILI9341_CS_PORT   GPIOA
#define ILI9341_CS_PIN    GPIO_PIN_4    /* D10 */

/* Orientation : 0x28 = paysage. Si l'image est à l'envers, essayer 0xE8 ; si les couleurs
   rouge et bleu sont inversées, enlever le bit 0x08 (BGR). */
#ifndef ILI9341_MADCTL
#define ILI9341_MADCTL    0x28
#endif

int ILI9341_Init(void);   /* SPI1 + broches + séquence d'initialisation ; renvoie 0 si OK */

#endif
