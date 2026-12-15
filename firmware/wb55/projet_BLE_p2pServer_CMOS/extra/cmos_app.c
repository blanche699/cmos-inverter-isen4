/* cmos_app.c – voir cmos_app.h. Code portable : aucune dépendance à la HAL ici. */
#include "cmos_app.h"
#include "cmos_model.h"
#include <stdio.h>
#include <string.h>
#include <stdlib.h>

#define VDD_MV        3300u
#define CMD_MAX       24

static cmos_mode_t mode = CMOS_DEFAULT_MODE;
static cmos_src_t  src  = CMOS_DEFAULT_SRC;
static uint32_t    vin_mv = 0, fixed_mv = 0;
static int         sweep_dir = 1;
static uint32_t    ticks = 0;

/* une commande en attente (écrite par le BLE ou l'UART, lue par le Tick) */
static volatile uint8_t cmd_ready = 0;
static char cmd_buf[CMD_MAX + 1];
/* ligne en cours de réception sur l'UART */
static char rx_line[CMD_MAX + 1];
static uint8_t rx_len = 0;

static const char *mode_name(void) { return mode == CMOS_MODE_SIM ? "SIM" : "MES"; }
static const char *src_name(void)
{
    switch (src) {
    case CMOS_SRC_SWEEP: return "SWEEP";
    case CMOS_SRC_POT:   return "POT";
    case CMOS_SRC_HIGH:  return "HIGH";
    case CMOS_SRC_LOW:   return "LOW";
    default:             return "FIXE";
    }
}

static void broadcast(const char *msg)
{
    uint16_t n = (uint16_t)strlen(msg);
    CMOS_HW_SendBle(msg, n);      /* téléphone */
    CMOS_HW_SendSerial(msg, n);   /* PC + écran ILI9341 */
}

static void send_info(void)
{
    char msg[24];
    snprintf(msg, sizeof msg, "INFO,%s,%s", mode_name(), src_name());
    broadcast(msg);
}

void CMOS_Init(void)
{
    mode = CMOS_DEFAULT_MODE;
    src = CMOS_DEFAULT_SRC;
    vin_mv = 0; sweep_dir = 1; ticks = 0; cmd_ready = 0; rx_len = 0;
    send_info();
}

cmos_mode_t CMOS_GetMode(void)   { return mode; }
cmos_src_t  CMOS_GetSource(void) { return src; }

void CMOS_OnCommand(const uint8_t *data, uint16_t len)
{
    if (cmd_ready) return;                       /* la précédente n'est pas encore traitée : on ignore */
    if (len > CMD_MAX) len = CMD_MAX;
    memcpy(cmd_buf, data, len);
    cmd_buf[len] = 0;
    cmd_ready = 1;
}

void CMOS_OnUartByte(uint8_t c)
{
    if (c == '\r') return;
    if (c == '\n') {
        if (rx_len) CMOS_OnCommand((const uint8_t *)rx_line, rx_len);
        rx_len = 0;
        return;
    }
    if (rx_len < CMD_MAX) rx_line[rx_len++] = (char)c;
}

static void handle_command(char *c)
{
    /* enlever espaces / fin de ligne, passer en majuscules */
    size_t n = strlen(c);
    while (n && (c[n - 1] == '\n' || c[n - 1] == '\r' || c[n - 1] == ' ')) c[--n] = 0;
    for (size_t i = 0; i < n; i++) if (c[i] >= 'a' && c[i] <= 'z') c[i] = (char)(c[i] - 32);

    if      (!strcmp(c, "SET,HIGH"))  src = CMOS_SRC_HIGH;
    else if (!strcmp(c, "SET,LOW"))   src = CMOS_SRC_LOW;
    else if (!strcmp(c, "SET,POT"))   src = CMOS_SRC_POT;
    else if (!strcmp(c, "SET,SWEEP")) src = CMOS_SRC_SWEEP;
    else if (!strncmp(c, "SET,V,", 6)) {
        long v = strtol(c + 6, NULL, 10);
        if (v < 0) v = 0;
        if (v > (long)VDD_MV) v = VDD_MV;
        fixed_mv = (uint32_t)v; src = CMOS_SRC_FIXED;
    }
    else if (!strcmp(c, "MODE,SIM"))  mode = CMOS_MODE_SIM;
    else if (!strcmp(c, "MODE,MES"))  mode = CMOS_MODE_MES;
    else if (strcmp(c, "GET") != 0)  { broadcast("ERR,COMMANDE"); return; }
    send_info();
}

void CMOS_Tick(void)
{
    if (cmd_ready) { char c[CMD_MAX + 1]; strcpy(c, cmd_buf); cmd_ready = 0; handle_command(c); }

    /* 1. Vin */
    switch (src) {
    case CMOS_SRC_SWEEP:
        if (sweep_dir > 0) { vin_mv += CMOS_SWEEP_STEP_MV; if (vin_mv >= VDD_MV) { vin_mv = VDD_MV; sweep_dir = -1; } }
        else { vin_mv = vin_mv > CMOS_SWEEP_STEP_MV ? vin_mv - CMOS_SWEEP_STEP_MV : 0; if (vin_mv == 0) sweep_dir = 1; }
        break;
    case CMOS_SRC_POT:   vin_mv = CMOS_HW_ReadVin_mV(); break;
    case CMOS_SRC_HIGH:  vin_mv = VDD_MV; break;
    case CMOS_SRC_LOW:   vin_mv = 0; break;
    case CMOS_SRC_FIXED: vin_mv = fixed_mv; break;
    }
    /* circuit réel : la tension présente sur les grilles est mesurée (A0), quelle que soit la source */
    if (mode == CMOS_MODE_MES) vin_mv = CMOS_HW_ReadVin_mV();
    if (vin_mv > VDD_MV) vin_mv = VDD_MV;

    /* 2. Vout : calculé (SIM) ou mesuré (MES) */
    uint32_t vout_mv;
    if (mode == CMOS_MODE_MES) {
        vout_mv = CMOS_HW_ReadVout_mV();
    } else {
        cmos_state_t s;
        cmos_solve(&CMOS_DEFAULT_PARAMS, vin_mv / 1000.0, &s);
        vout_mv = (uint32_t)(s.vout * 1000.0 + 0.5);
    }

    /* 3. envoi à tout le monde */
    char msg[32];
    snprintf(msg, sizeof msg, "CMOS,%lu,%lu", (unsigned long)vin_mv, (unsigned long)vout_mv);
    broadcast(msg);

    /* 4. LED : bleue = entrée haute, verte = sortie haute */
    CMOS_HW_Leds(vin_mv > VDD_MV / 2, vout_mv > VDD_MV / 2);

    if (++ticks % 20 == 0) send_info();   /* rappel de l'état toutes les 2 s (pour un appareil qui vient de se connecter) */
}
