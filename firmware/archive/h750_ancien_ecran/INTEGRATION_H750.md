# Écran 4,3" de la STM32H750B-DK – même affichage que les applications

> ⚠️ **Plus utilisé depuis le 14/12/2026.** L'écran de la maquette est un **TFT ILI9341** en SPI fourni par M. Marietti, branché directement sur la WB55 (Jira KAN-44). Ce guide est gardé pour mémoire ; `cmos_display.c` peut servir de base au nouveau pilote.

La H750 ne fait qu'**afficher** : elle reçoit les lignes `CMOS,…` et `INFO,…` de la NUCLEO-WB55RG par un fil série. Elle montre donc exactement les mêmes valeurs que le PC et le téléphone, au même moment.

![Aperçu](apercu_ecran_h750.png)

## Câblage (3 fils)

| NUCLEO-WB55RG | STM32H750B-DK |
| --- | --- |
| D1 (PA2, TX) | D0 (PB7, RX) |
| D0 (PA3, RX) | D1 (PB6, TX) – facultatif |
| GND | GND |

Les deux cartes sont en logique 3,3 V : branchement direct, sans adaptateur.

## Projet

1. Dans STM32CubeIDE, importer l'exemple **BSP** de STM32CubeH7 : `Projects/STM32H750B-DK/Examples/BSP`. L'écran, le tactile et la SDRAM y sont déjà configurés. Le compiler et le flasher tel quel pour vérifier que l'écran s'allume.
2. Activer **USART1** : 115200 8N1 sur PB6/PB7, interruption USART1 activée (CubeMX, ou `MX_USART1_UART_Init` écrit à la main).
3. Copier dans le projet : `common/cmos_model.c/.h`, `h750/cmos_display.c/.h`, `h750/cmos_main_h750.c`.
4. Dans `main.c`, remplacer la démo BSP par :

```c
void CMOS_H750_Start(void);
void CMOS_H750_Loop(void);
...
CMOS_H750_Start();
while (1) { CMOS_H750_Loop(); }
```

5. Vérifier que la bibliothèque `Utilities/lcd/stm32_lcd.c` et les polices `Utilities/Fonts` (`Font12`, `Font16`) sont bien dans le projet. Elles le sont dans l'exemple BSP.

## Ce qu'on voit

- **Gauche** : graphique Vout = f(Vin). La courbe **jaune se dessine au fil des mesures**. La courbe **bleue** est la théorie. Les **triangles rouges** sur les axes indiquent la valeur actuelle de Vin et de Vout.
- **Droite** : Vin, Vout, Id, seuil VM, régime du PMOS et du NMOS (gris = bloqué, jaune = linéaire, vert = saturé), mode de la carte.
- **Boutons tactiles** : *Theorie* (affiche ou masque la courbe bleue), *Effacer* (recommence le tracé).
- **Bandeau** : point vert « carte OK », ou rouge « pas de donnees » si rien n'arrive depuis 1,5 s.

Les accents sont volontairement absents à l'écran : les polices ST ne les contiennent pas.
