# Écran TFT ILI9341 (320 × 240, SPI) – KAN-44

Écran fourni par M. Marietti le 14/12/2026. Il est branché **directement sur la NUCLEO-WB55RG** : plus besoin de la STM32H750B-DK.
La carte affiche la même chose que le PC et le téléphone : la courbe Vout = f(Vin) qui se trace au fil des mesures (jaune), la courbe théorique (bleue), Vin, Vout, Id, VM, le régime de chaque transistor et le mode de la carte.

![Aperçu (image produite par les tests sur PC)](apercu_ecran_ili9341.png)

## Branchement

| Broche de l'écran | NUCLEO-WB55RG | Remarque |
| --- | --- | --- |
| VCC | 3V3 (ou 5V) | Lire la sérigraphie du module : beaucoup de modules ont un régulateur et acceptent 5 V |
| GND | GND | Masse commune avec le reste de la maquette |
| CS | D10 = PA4 | SPI1 (D10 = PA4 par défaut sur la carte, manuel ST UM2819) |
| RESET | D8 = PC12 | |
| DC (ou D/C, RS) | D9 = PA9 | |
| SDI (MOSI) | D11 = PA7 | SPI1 |
| SCK | D13 = PA5 | SPI1 |
| LED | 3V3 | Rétroéclairage |
| SDO (MISO) | D12 = PA6 | Facultatif (l'écran n'est jamais lu) |

Broches qui restent libres : D6 = PA8 pour le ruban LED (KAN-34). Ne pas utiliser A0/A1 (mesures de Vin et Vout) ni D7 (PC13 = bouton SW1).

## Fichiers

| Fichier | Rôle |
| --- | --- |
| `ili9341.c/.h` | Pilote : SPI1 à 16 MHz, initialisation de l'écran, remplissage de rectangles. Seul fichier qui dépend de la carte |
| `gfx.c/.h`, `font7x12.h` | Dessin : lignes, rectangles, disques, texte (police 7 × 12, sans accents) |
| `cmos_display.c/.h` | Écran de la maquette. Reçoit les mêmes lignes que le PC (`CMOS,...` et `INFO,...`) |

Dans le programme de la carte, `cmos_hw_wb55.c` initialise l'écran au démarrage et lui passe chaque ligne envoyée au PC. Si l'écran n'est pas branché, le reste fonctionne normalement.
Le tracé jaune recommence quand le mode ou la source change. `CMOS_Display_ToggleTheory()` et `CMOS_Display_Clear()` sont prêtes pour le bouton (KAN-32).

## Si l'image n'est pas bonne

- **Image à l'envers** : dans `ili9341.h`, remplacer `ILI9341_MADCTL 0x28` par `0xE8`.
- **Rouge et bleu inversés** : remplacer `0x28` par `0x20` (ou `0xE8` par `0xE0`).
- **Écran blanc** : vérifier CS, DC, RESET et l'alimentation ; essayer `SPI_BAUDRATEPRESCALER_8` dans `ili9341.c` (fils longs).

## État

Code compilé pour la carte (`../wb55/binaire/CMOS_WB55.hex`, 15/12/2026) et testé sur PC (`../test/`). **Reste à tester avec le vrai écran** (Adel, KAN-44).
