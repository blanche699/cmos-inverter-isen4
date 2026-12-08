# Firmware

| Dossier | Contenu |
| --- | --- |
| `wb55/` | Programme de la NUCLEO-WB55RG (Bluetooth, USB, mesures, LED). Guide : `wb55/INTEGRATION_WB55.md` |
| `wb55/binaire/` | Programme compilé `CMOS_WB55.hex` + `FLASHER_WB55.bat` (flashé et vérifié le 25/11/2026) |
| `wb55/projet_BLE_p2pServer_CMOS/` | Projet ST complet, déjà modifié (nos fichiers sont dans `extra/`) |
| `h750/` | Écran 4,3" de la STM32H750B-DK. Guide : `h750/INTEGRATION_H750.md` |
| `common/` | Modèle du transistor en C, le même que dans les applis |
| `test/` | Tests du code C sur PC |

Protocole des messages : `../docs/technique/PROTOCOLE.md`.
