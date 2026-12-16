# Modèle Blender (Yahn)

| Fichier | Contenu |
| --- | --- |
| `demo_cmos.blend` | Modèle de la maquette v1 : inverseur CMOS (PMOS et NMOS), couleurs par zone (source, drain, grille, oxyde, caissons) |
| `demo_cmos_v2.blend` | Maquette v2 (KAN-81) : × 3 en plan, × 2 en hauteur, ruban WS2812 logé dans le haut des puits ; le script est inclus dans le fichier (texte `cmos_v2_ruban.py`) |
| `cmos_v2_ruban.py` | Script de la v2 : celui de la v1 (texte du fichier `demo_cmos.blend`) avec SCALE = 12, épaisseurs doublées, option `LED_STRIP` (logements, trous et rainures des fils), plaque coupée en deux (`SPLIT_PLATE`) ; les changements sont marqués « v2 » |

Exporter les pièces en STL dans `../stl/`. Ne pas committer les fichiers `*.blend1` (sauvegardes automatiques de Blender).


## Générer la v2

Blender > Scripting > Text > Open `cmos_v2_ruban.py` > Run Script. Mettre `EXPORT_STL = True` pour écrire un STL par couche. Résultat attendu dans la console : `64 pieces, 112 tenons/mortaises, hauteur totale 132 mm` et `Ruban : 10 segments, 50 LED`.
