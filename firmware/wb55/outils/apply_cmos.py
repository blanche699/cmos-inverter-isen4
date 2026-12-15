#!/usr/bin/env python3
"""Transforme une copie de BLE_p2pServer (STM32CubeWB) en firmware de la maquette CMOS."""
import sys, os, shutil, re
PJ, CUBE, FW = sys.argv[1], sys.argv[2], sys.argv[3]   # projet, racine STM32CubeWB, dossier firmware du projet CMOS
def patch(path, a, b, count=1):
    s = open(path, encoding='latin-1').read()
    if a not in s: raise SystemExit(f"motif absent dans {path}: {a[:60]!r}")
    s = s.replace(a, b, count); open(path, 'w', encoding='latin-1').write(s)

# 1. app_conf.h : traces coupées (le port COM ne transporte que nos lignes), pas de veille, nouvelle tâche, nom de 9 lettres
c = f'{PJ}/Core/Inc/app_conf.h'
patch(c, '#define CFG_DEBUG_BLE_TRACE     1', '#define CFG_DEBUG_BLE_TRACE     0')
patch(c, '#define CFG_DEBUG_APP_TRACE     1', '#define CFG_DEBUG_APP_TRACE     0')
patch(c, '#if (CFG_DEBUG_TRACE != 0)\n#undef CFG_LPM_SUPPORTED',
         '/* CMOS : pas de mode basse consommation (UART et ADC toujours actifs) */\n#undef CFG_LPM_SUPPORTED\n#define CFG_LPM_SUPPORTED 0\n\n#if (CFG_DEBUG_TRACE != 0)\n#undef CFG_LPM_SUPPORTED')
patch(c, '  CFG_LAST_TASK_ID_WITH_HCICMD,', '  CFG_TASK_CMOS_ID,                                                            /* CMOS : mesure toutes les 100 ms */\n  CFG_LAST_TASK_ID_WITH_HCICMD,')
patch(c, '#define CFG_GAP_DEVICE_NAME_LENGTH      (8)', '#define CFG_GAP_DEVICE_NAME_LENGTH      (9)')

# 2. hal_conf : ADC
patch(f'{PJ}/Core/Inc/stm32wbxx_hal_conf.h', '/*#define HAL_ADC_MODULE_ENABLED   */', '#define HAL_ADC_MODULE_ENABLED')
# 2b. hal_conf : SPI (écran ILI9341)
patch(f'{PJ}/Core/Inc/stm32wbxx_hal_conf.h', '/*#define HAL_SPI_MODULE_ENABLED   */', '#define HAL_SPI_MODULE_ENABLED')

# 3. app_ble.c : nom Bluetooth CMOS-WB55
b = f'{PJ}/STM32_WPAN/App/app_ble.c'
patch(b, "{AD_TYPE_COMPLETE_LOCAL_NAME , 'P', '2', 'P', 'S', 'R', 'V', '1'}", "{AD_TYPE_COMPLETE_LOCAL_NAME , 'C', 'M', 'O', 'S', '-', 'W', 'B', '5', '5'}")
patch(b, 'const char *name = "P2PSRV1";', 'const char *name = "CMOS-WB55";')
# 3b. app_ble.c : annonce Bluetooth permanente (lente après 60 s) au lieu de s'arrêter
patch(b, '  /* USER CODE BEGIN Adv_Cancel_2 */', '''  /* USER CODE BEGIN Adv_Cancel_2 */
  /* CMOS : la maquette doit rester visible pour le téléphone (annonce lente après 60 s). */
  if (BleApplicationContext.Device_Connection_Status == APP_BLE_IDLE)
  {
    Adv_Request(APP_BLE_LP_ADV);
  }''')

# 4. app_entry.c : l'UART du ST-LINK est gérée par cmos_hw_wb55.c
patch(f'{PJ}/Core/Src/app_entry.c', '  RxUART_Init();\n', '  /* RxUART_Init(); -> remplacé par CMOS_HW_Init() */\n')

# 5. p2p_server_app.c : commandes reçues du téléphone + tâche périodique
a = f'{PJ}/STM32_WPAN/App/p2p_server_app.c'
s = open(a, encoding='latin-1').read()
s = re.sub(r'(    case P2PS_STM_WRITE_EVT:\n/\* USER CODE BEGIN P2PS_STM_WRITE_EVT \*/\n).*?(/\* USER CODE END P2PS_STM_WRITE_EVT \*/)',
           r'\1      CMOS_OnCommand(pNotification->DataTransfered.pPayload, pNotification->DataTransfered.Length);\n\2', s, flags=re.S)
s = s.replace('/* USER CODE BEGIN PEER_DISCON_HANDLE_EVT */', '/* USER CODE BEGIN PEER_DISCON_HANDLE_EVT */\n       P2P_Server_App_Context.Notification_Status = 0;', 1)
s = s.replace('  P2PS_APP_LED_BUTTON_context_Init();\n/* USER CODE END P2PS_APP_Init */',
 '''  P2PS_APP_LED_BUTTON_context_Init();

  /* CMOS : UART, ADC, puis mesure toutes les 100 ms */
  CMOS_HW_Init();
  UTIL_SEQ_RegTask(1 << CFG_TASK_CMOS_ID, UTIL_SEQ_RFU, CMOS_Tick);
  HW_TS_Create(CFG_TIM_PROC_ID_ISR, &CmosTimerId, hw_ts_Repeated, CmosTimerCb);
  HW_TS_Start(CmosTimerId, (100 * 1000 / CFG_TS_TICK_VAL));
  CMOS_Init();
/* USER CODE END P2PS_APP_Init */''', 1)
s = s.replace('/* USER CODE BEGIN FD */', '''/* USER CODE BEGIN FD */
uint8_t CMOS_BLE_IsSubscribed(void) { return P2P_Server_App_Context.Notification_Status; }
''', 1)
s = s.replace('#include "stm32_seq.h"', '#include "stm32_seq.h"\n#include "cmos_app.h"\nextern void CMOS_HW_Init(void);\nstatic uint8_t CmosTimerId;\nstatic void CmosTimerCb(void) { UTIL_SEQ_SetTask(1 << CFG_TASK_CMOS_ID, CFG_SCH_PRIO_0); }', 1)
for m in ['CMOS_OnCommand(', 'CMOS_HW_Init();', 'CMOS_BLE_IsSubscribed', 'static uint8_t CmosTimerId']:
    if m not in s: raise SystemExit('patch p2p_server_app manquant: ' + m)
open(a, 'w', encoding='latin-1').write(s)

# 6. p2p_stm.c : copie locale, caractéristiques de 20 octets, écriture avec ou sans réponse, fonction de notification
os.makedirs(f'{PJ}/extra', exist_ok=True)
p = f'{PJ}/extra/p2p_stm.c'
shutil.copy(f'{CUBE}/Middlewares/ST/STM32_WPAN/ble/svc/Src/p2p_stm.c', p)
s = open(p, encoding='latin-1').read()
s = s.replace('''                      2,                                   
                      CHAR_PROP_WRITE_WITHOUT_RESP|CHAR_PROP_READ,''', '''                      20,
                      CHAR_PROP_WRITE_WITHOUT_RESP|CHAR_PROP_WRITE|CHAR_PROP_READ,''', 1)
s = s.replace('''                      2,
                      CHAR_PROP_NOTIFY,''', '''                      20,
                      CHAR_PROP_NOTIFY,''', 1)
if s.count('20,') < 2 or 'CHAR_PROP_WRITE|' not in s: raise SystemExit('patch p2p_stm.c incomplet')
s += '''
/* CMOS : envoie une ligne de texte (au plus 20 octets) au téléphone abonné */
void CMOS_BLE_Notify(const uint8_t *data, uint16_t len)
{
  if (len > 20) len = 20;
  aci_gatt_update_char_value(aPeerToPeerContext.PeerToPeerSvcHdle,
                             aPeerToPeerContext.P2PNotifyServerToClientCharHdle,
                             0, len, (uint8_t *)data);
}
'''
open(p, 'w', encoding='latin-1').write(s)

# 7. fichiers CMOS
for f in ['common/cmos_model.c', 'common/cmos_model.h', 'wb55/cmos_app.c', 'wb55/cmos_app.h']:
    shutil.copy(f'{FW}/{f}', f'{PJ}/extra/')
shutil.copy(f'{FW}/wb55/cmos_hw_wb55.c', f'{PJ}/extra/')
for f in ['ili9341.c', 'ili9341.h', 'gfx.c', 'gfx.h', 'font7x12.h', 'cmos_display.c', 'cmos_display.h']:   # écran ILI9341
    shutil.copy(f'{FW}/ecran/{f}', f'{PJ}/extra/')
print('OK : projet modifié')
