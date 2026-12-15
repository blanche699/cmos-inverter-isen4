/**
 * cmos_app.h – Logique de la maquette sur la NUCLEO-WB55RG.
 *
 * Toutes les 100 ms (CMOS_Tick) la carte :
 *   1. choisit Vin (balayage automatique, potentiomètre, niveau HAUT/BAS ou valeur fixe) ;
 *   2. calcule Vout avec le modèle (mode SIM, sans transistor) ou le mesure sur l'ADC (mode MES) ;
 *   3. envoie "CMOS,<vin_mV>,<vout_mV>" au téléphone (BLE), au PC (USB) et à l'écran ILI9341 (SPI) ;
 *   4. allume les LED (bleue = Vin haut, rouge = Vout haut).
 * Les commandes peuvent venir du téléphone OU du PC : la carte garde l'état et tout le monde
 * reçoit la même mesure -> PC, téléphone et écran sont synchronisés.
 *
 * Commandes (une ligne, terminée par \n côté série) :
 *   SET,HIGH  SET,LOW  SET,POT  SET,SWEEP  SET,V,<mV>   MODE,SIM  MODE,MES   GET
 * Réponse d'état (après chaque commande et toutes les 2 s) :
 *   INFO,<SIM|MES>,<SWEEP|POT|HIGH|LOW|FIXE>
 */
#ifndef CMOS_APP_H
#define CMOS_APP_H

#include <stdint.h>

typedef enum { CMOS_MODE_SIM = 0, CMOS_MODE_MES = 1 } cmos_mode_t;
typedef enum { CMOS_SRC_SWEEP = 0, CMOS_SRC_POT, CMOS_SRC_HIGH, CMOS_SRC_LOW, CMOS_SRC_FIXED } cmos_src_t;

/* Réglages au démarrage : simulation + balayage -> fonctionne avec la carte seule (sans transistor ni potentiomètre). */
#ifndef CMOS_DEFAULT_MODE
#define CMOS_DEFAULT_MODE  CMOS_MODE_SIM
#endif
#ifndef CMOS_DEFAULT_SRC
#define CMOS_DEFAULT_SRC   CMOS_SRC_SWEEP
#endif
#define CMOS_SWEEP_STEP_MV  66u     /* 66 mV / 100 ms -> 5 s de 0 à 3,3 V, puis retour */

void CMOS_Init(void);
void CMOS_Tick(void);                                     /* à appeler toutes les 100 ms (hors interruption) */
void CMOS_OnCommand(const uint8_t *data, uint16_t len);   /* copie la commande ; traitée au prochain Tick */
void CMOS_OnUartByte(uint8_t c);                          /* octet reçu du PC (USB) ; appelable en interruption */

cmos_mode_t CMOS_GetMode(void);
cmos_src_t  CMOS_GetSource(void);

/* ---- fonctions matérielles, implémentées dans cmos_hw_wb55.c ---- */
uint32_t CMOS_HW_ReadVin_mV(void);                  /* potentiomètre (A0) */
uint32_t CMOS_HW_ReadVout_mV(void);                 /* sortie de l'inverseur réel (A1), mode MES */
void     CMOS_HW_SendBle(const char *s, uint16_t n);     /* notification Bluetooth (si un téléphone est abonné) */
void     CMOS_HW_SendSerial(const char *s, uint16_t n);  /* PC (ST-LINK USB, avec \n) + écran ILI9341 */
void     CMOS_HW_Leds(int vin_high, int vout_high);

#endif
