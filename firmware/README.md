# Firmware

> **Écran (14/12/2026) :** l'écran de la maquette est désormais un **TFT ILI9341** en SPI fourni par M. Marietti, branché directement sur la NUCLEO-WB55RG (SCK D13, MOSI D11, CS D10, RESET D8, DC D9). Le pilote est écrit (`ecran/`, 15/12/2026) et intégré au programme de la WB55 ; reste à le tester avec le vrai écran (Jira KAN-44). La STM32H750B-DK n'est plus utilisée.

| Dossier | Contenu |
| --- | --- |
| `wb55/` | Programme de la NUCLEO-WB55RG (Bluetooth, USB, mesures, LED). Guide : `wb55/INTEGRATION_WB55.md` |
| `wb55/binaire/` | Programme compilé `CMOS_WB55.hex` + `FLASHER_WB55.bat` (recompilé le 15/12/2026 avec l'écran ILI9341 ; version du 25/11 flashée et vérifiée) |
| `wb55/projet_BLE_p2pServer_CMOS/` | Projet ST complet, déjà modifié (nos fichiers sont dans `extra/`) |
| `ecran/` | Écran TFT ILI9341 en SPI : pilote, dessin, affichage de la courbe. Branchement : `ecran/README.md` |
| `archive/h750_ancien_ecran/` | Ancien écran 4,3" de la STM32H750B-DK, **plus utilisé**, gardé pour mémoire |
| `common/` | Modèle du transistor en C, le même que dans les applis |
| `test/` | Tests du code C sur PC |

Protocole des messages : `../docs/technique/PROTOCOLE.md`.
