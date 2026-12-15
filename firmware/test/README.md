# Tests du code C sur PC (sans carte)

```sh
gcc -I. -I../common -I../wb55 -I../ecran -o t test_all.c mock_gfx.c ../common/cmos_model.c ../wb55/cmos_app.c ../ecran/cmos_display.c ../ecran/gfx.c -lm && ./t
```

Vérifie le modèle (Vout(1,65 V) = 1,650 V, Id = 97,7 µA, VM = 1,65 V), les commandes venant du PC et du téléphone, les modes SIM/MES, et produit `screen_balayage.ppm` et `screen.ppm`, les images de l'écran ILI9341 (320 × 240) telles que la carte les dessine. `mock_gfx.c` remplace le pilote `ili9341.c` par une image en mémoire.

`fake_board.c` (Linux) fait tourner `cmos_app.c` sur un pseudo-terminal : l'application PC s'y connecte comme à la vraie carte.
