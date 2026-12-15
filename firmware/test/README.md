# Tests du code C sur PC (sans carte)

```sh
gcc -I. -I../common -I../wb55 -I../h750 -o t test_all.c mock_lcd.c ../common/cmos_model.c ../wb55/cmos_app.c ../h750/cmos_display.c -lm && ./t
```

Vérifie le modèle (Vout(1,65 V) = 1,650 V, Id = 97,7 µA, VM = 1,65 V), les commandes venant du PC et du téléphone, les modes SIM/MES, et produit `screen.ppm`, l'image de l'ancien écran H750 (plus utilisé depuis le 14/12/2026 ; l'écran est désormais un ILI9341, voir KAN-44).

`fake_board.c` (Linux) fait tourner `cmos_app.c` sur un pseudo-terminal : l'application PC s'y connecte comme à la vraie carte.
