/**
 * cmos_model.h – Modèle physique de l'inverseur CMOS (identique aux applications PC et Android).
 * Modèle quadratique + modulation de longueur de canal (lambda). Voir PROTOCOLE.md.
 * Fichier commun : utilisé par le programme de la WB55 et par les tests sur PC.
 */
#ifndef CMOS_MODEL_H
#define CMOS_MODEL_H

#include <stdint.h>

typedef enum { CMOS_OFF = 0, CMOS_LINEAR = 1, CMOS_SATURATION = 2 } cmos_region_t;

typedef struct {
    double vdd, vtn, vtp, kn, kp, lambda;   /* V, V, V (|Vtp|), A/V², A/V², 1/V */
} cmos_params_t;

typedef struct {
    double vin, vout, id;                   /* V, V, A */
    cmos_region_t reg_n, reg_p;
} cmos_state_t;

/* Paramètres par défaut : Vdd 3,3 V, Vtn = |Vtp| = 0,7 V, kn = kp = 200 µA/V², lambda = 0,05 */
extern const cmos_params_t CMOS_DEFAULT_PARAMS;

void   cmos_solve(const cmos_params_t *p, double vin, cmos_state_t *out);
double cmos_switching_point(const cmos_params_t *p);
const char *cmos_region_label(cmos_region_t r);   /* "Bloque", "Lineaire", "Sature" (sans accent pour l'écran) */

#endif
