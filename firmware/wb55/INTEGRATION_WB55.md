# Programme de la NUCLEO-WB55RG – intégration dans l'exemple ST BLE_p2pServer

La carte fonctionne **seule, sans transistor ni potentiomètre** : au démarrage elle est en mode **simulation + balayage**. Elle fait varier Vin de 0 à 3,3 V, calcule Vout avec le modèle et envoie les mesures au téléphone, au PC et à l'écran. C'est ce qui permet de tester tout de suite la synchronisation.

| Fichier | Rôle |
| --- | --- |
| `common/cmos_model.c/.h` | Modèle du transistor (le même que dans les applis) |
| `wb55/cmos_app.c/.h` | Logique : Vin, Vout, commandes, envoi à tout le monde |
| `wb55/cmos_hw_wb55.c` | Partie matérielle : ADC, UART, LED |
| `wb55/binaire/` | **Programme déjà compilé** `CMOS_WB55.hex` + `FLASHER_WB55.bat` (double-clic : programme la carte et vérifie le port COM) |
| `wb55/projet_BLE_p2pServer_CMOS/` | Projet ST complet déjà modifié (dossier `extra/` = nos fichiers) |
| `wb55/outils/` | Script qui applique les modifications à l'exemple ST et compile avec arm-none-eabi-gcc |

> **25/11/2026 : programme flashé et vérifié sur la carte** (STM32CubeWB 1.25, pile BLE déjà présente sur la carte). Le port COM reçoit `CMOS,…` et `INFO,SIM,SWEEP`, et la commande `SET,HIGH` envoyée par le PC est bien exécutée.
> Pour reflasher : double-cliquer sur `binaire/FLASHER_WB55.bat` (il utilise le programmeur inclus dans STM32CubeIDE).
> Pour modifier le code dans STM32CubeIDE : copier `projet_BLE_p2pServer_CMOS` à côté de l'exemple d'origine, dans `Projects/P-NUCLEO-WB55.Nucleo/Applications/BLE/` du package STM32CubeWB, l'importer, puis ajouter le dossier `extra/` aux sources et aux chemins d'inclusion et retirer `p2p_stm.c` du middleware (la copie modifiée est dans `extra/`).

Les étapes ci-dessous décrivent les modifications, déjà faites dans ce projet.

## 0. Une seule fois : pile Bluetooth

Avec STM32CubeProgrammer, flasher le **FUS** puis `stm32wb5x_BLE_Stack_full_fw.bin` (dossier `Projects/STM32WB_Copro_Wireless_Binaries/STM32WB5x/` du package STM32CubeWB, adresses dans `Release_Notes.html`).

## 1. Ouvrir l'exemple et vérifier qu'il marche tel quel

`Projects/P-NUCLEO-WB55.Nucleo/Applications/BLE/BLE_p2pServer` → compiler, flasher, voir la carte dans l'appli **ST BLE Toolbox**.

## 2. CubeMX (fichier .ioc)

- **ADC1** : IN1 (PC0 / A0) et IN2 (PC1 / A1), résolution 12 bits, mode simple conversion.
- **USART1** : asynchrone 115200 8N1, interruption activée (NVIC). C'est le port COM du ST-LINK.
- **SPI1** : rien à faire dans CubeMX, `ecran/ili9341.c` le configure lui-même (SCK PA5 = D13, MOSI PA7 = D11, CS PA4 = D10, RESET PC12 = D8, DC PA9 = D9). Il faut seulement activer `HAL_SPI_MODULE_ENABLED` dans `stm32wbxx_hal_conf.h` et compiler `stm32wbxx_hal_spi.c`. LPUART1 (D0/D1) n'est plus utilisé. Le ruban LED (KAN-34) peut aller sur D6 = PA8.
- Dans `app_conf.h` : `CFG_DEBUG_TRACE 0` et `CFG_DEBUG_BLE_TRACE 0`, pour que le port COM ne transporte que nos lignes.

## 3. Copier les fichiers

`cmos_model.c/.h`, `cmos_app.c/.h`, `cmos_hw_wb55.c` et tous les fichiers de `../ecran/` dans `Core/Src` et `Core/Inc` (ou `STM32_WPAN/App`). Le projet `projet_BLE_p2pServer_CMOS/` les contient déjà dans `extra/`.

## 4. Nom Bluetooth

Dans `app_ble.c`, remplacer le nom annoncé par `CMOS-WB55` (tableau `a_LocalName`, en gardant le premier octet `AD_TYPE_COMPLETE_LOCAL_NAME`).

Dans `app_ble.c`, fonction `Adv_Cancel()` (zone `USER CODE Adv_Cancel_2`) : relancer l'annonce lente avec `Adv_Request(APP_BLE_LP_ADV)`. Sans cela, l'exemple ST arrête l'annonce au bout de 60 s et « CMOS-WB55 » n'apparaît plus sur le téléphone (corrigé le 15/12/2026, KAN-71).

## 5. `p2p_stm.c` – notifications de 20 octets

Dans `P2PS_STM_Init()`, caractéristique NOTIFY : longueur `2` → `20` et `isVariable` → `1`.

À la fin du fichier, ajouter :

```c
void CMOS_BLE_Notify(const uint8_t *data, uint16_t len)
{
  if (len > 20) len = 20;
  aci_gatt_update_char_value(aPeerToPeerContext.PeerToPeerSvcHdle,
                             aPeerToPeerContext.P2PNotifyServerToClientCharHdle,
                             0, len, (uint8_t *)data);
}
```

## 6. `app_conf.h` – nouvelle tâche

Dans l'énumération `CFG_Task_Id_With_HCI_Cmd_t`, ajouter avant `CFG_LAST_TASK_ID_WITH_HCICMD` :

```c
  CFG_TASK_CMOS_ID,
```

## 7. `p2p_server_app.c`

En haut :

```c
#include "cmos_app.h"
extern void CMOS_HW_StartUartRx(void);
static uint8_t CmosTimerId;
static void CmosTimerCb(void) { UTIL_SEQ_SetTask(1 << CFG_TASK_CMOS_ID, CFG_SCH_PRIO_0); }
uint8_t CMOS_BLE_IsSubscribed(void) { return P2P_Server_App_Context.Notification_Status; }
```

Dans `P2PS_STM_App_Notification()` :

```c
case P2PS_STM_WRITE_EVT:
  CMOS_OnCommand(pNotification->DataTransfered.pPayload, pNotification->DataTransfered.Length);
  break;
```

(Remplace le code d'origine qui allumait la LED : la carte reçoit maintenant `SET,HIGH`, `MODE,SIM`… depuis le téléphone. Les cas `NOTIFY_ENABLED` / `NOTIFY_DISABLED` de l'exemple mettent déjà à jour `Notification_Status`.)

À la fin de `P2PS_APP_Init()` :

```c
UTIL_SEQ_RegTask(1 << CFG_TASK_CMOS_ID, UTIL_SEQ_RFU, CMOS_Tick);
HW_TS_Create(CFG_TIM_PROC_ID_ISR, &CmosTimerId, hw_ts_Repeated, CmosTimerCb);
HW_TS_Start(CmosTimerId, (100 * 1000 / CFG_TS_TICK_VAL));   /* 100 ms */
CMOS_Init();
CMOS_HW_StartUartRx();
```

## 8. Tester

| Test | Résultat attendu |
| --- | --- |
| Carte seule, LED | Bleue = entrée haute, rouge = sortie haute ; elles s'inversent toutes les ~5 s. Verte = téléphone connecté |
| Appli PC (mode Carte, port COM du ST-LINK) | La courbe se trace toute seule ; journal : `INFO,SIM,SWEEP` |
| Appli téléphone, *Connecter la maquette* | Même courbe, mêmes valeurs que le PC |
| Bouton *Niveau HAUT* sur le téléphone | Le PC passe aussi à Vin = 3,3 V |
| Écran ILI9341 branché (D8 à D13, voir `../ecran/README.md`) | Même courbe et mêmes valeurs que le PC et le téléphone |

## 9. Commandes

| Commande | Effet |
| --- | --- |
| `SET,SWEEP` | Balayage automatique 0 → 3,3 V → 0 (5 s dans chaque sens) |
| `SET,POT` | Vin = potentiomètre sur A0 |
| `SET,HIGH` / `SET,LOW` | Vin = 3,3 V / 0 V |
| `SET,V,1650` | Vin = 1,650 V |
| `MODE,SIM` | Vout calculé par le modèle (**sans transistor**) |
| `MODE,MES` | Vout mesuré sur A1 (circuit réel branché) |
| `GET` | Renvoie l'état `INFO,…` |

Quand les vrais transistors seront câblés : sortie de l'inverseur sur **A1** (avec un pont diviseur si elle peut dépasser 3,3 V), potentiomètre sur **A0**, puis `MODE,MES` et `SET,POT`.
