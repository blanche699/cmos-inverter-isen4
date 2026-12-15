# Firmware

> **Écran (14/12/2026) :** l'écran de la maquette est désormais un **TFT ILI9341** en SPI fourni par M. Marietti, branché directement sur la NUCLEO-WB55RG (SCK D13, MOSI D11, MISO D12, CS D10 ; DC et RESET sur 2 broches libres). Le pilote est à écrire (Jira KAN-44). La STM32H750B-DK n'est plus utilisée.

| Dossier | Contenu |
| --- | --- |
| `wb55/` | Programme de la NUCLEO-WB55RG (Bluetooth, USB, mesures, LED). Guide : `wb55/INTEGRATION_WB55.md` |
| `wb55/binaire/` | Programme compilé `CMOS_WB55.hex` + `FLASHER_WB55.bat` (flashé et vérifié le 25/11/2026) |
| `wb55/projet_BLE_p2pServer_CMOS/` | Projet ST complet, déjà modifié (nos fichiers sont dans `extra/`) |
| `h750/` | **Ancien écran, plus utilisé** (STM32H750B-DK 4,3"), gardé pour mémoire. Le code d'affichage `cmos_display.c` peut servir de base au pilote ILI9341 (KAN-44) |
| `common/` | Modèle du transistor en C, le même que dans les applis |
| `test/` | Tests du code C sur PC |

Protocole des messages : `../docs/technique/PROTOCOLE.md`.
