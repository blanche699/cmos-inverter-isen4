# Ruban LED et maquette v2 (KAN-81, KAN-34)

*Version 0.2, 15/12/2026, Yahn. Retenue par Yahn ; validation par Donald à la fusion de la pull request #19, puis présentation à M. Marietti. v0.2 : maquette v2 modélisée.*

Dessins complets du modèle v2 (vue éclatée, vue de dessus numérotée, coupe) : `21_EmbeddedSystems_CMOS_DossierArchitecture_v0.1.html`, dans ce dossier.

## 1. Pourquoi la v1 ne suffit pas

Le ruban WS2812 commandé a 120 LED sur 2 m, soit **une LED tous les 16,7 mm**. Sur la maquette v1 (79,2 × 114,4 × 102 mm) :

- un doigt de grille fait 4,8 × 28,8 mm : une seule LED y tient, donc pas de canal qui s'allume progressivement ;
- de la source au drain, il n'y a que 15 mm : moins que l'écart entre deux LED, donc pas de porteurs qui avancent.

## 2. Ce qui est retenu pour la v2

| Point | Choix |
| --- | --- |
| Échelle | v1 × 3 en longueur et en largeur (343,2 × 237,6 mm), × 2 en hauteur |
| Couche 3 (zones actives + poly) | imprimée en **PETG translucide** (déjà dans la liste d'achats) |
| Plaque | coupée en deux moitiés de 237,6 × 171,5 mm (NMOS / PMOS) pour tenir sur un plateau de 256 mm |
| Logements | 11 × 84,3 mm, 4 mm de profondeur, dans le haut des puits ; un trou de 7 mm pour les fils à l'entrée de chaque segment, à travers le puits et la plaque ; rainures de 9 × 5 mm sous la plaque jusqu'au bord |
| Ruban | 10 segments de 5 LED, logés dans le haut des puits, LED vers le haut, un segment sous chaque S1, G1, D, G2, S2 de chaque transistor |
| LED utilisées | 50 sur 120 (70 en rechange) |
| Câblage | un seul fil de données depuis PA8 (D6), via SN74AHCT125N et 330 Ω, en serpentin |
| LED d'état | 4 : état NMOS, état PMOS (sur les TAP), IN (barre métal 1), OUT (métal 2) |

## 3. Ordre des LED sur le fil (pour le firmware)

| LED | Transistor | Zone | Effet |
| --- | --- | --- | --- |
| 0–4 | NMOS | source S1 | porteurs |
| 5–9 | NMOS | grille G1 | canal + porteurs |
| 10–14 | NMOS | drain D | porteurs |
| 15–19 | NMOS | grille G2 | canal + porteurs |
| 20–24 | NMOS | source S2 | porteurs |
| 25–49 | PMOS | même ordre (S1, G1, D, G2, S2) | idem |

Un segment sur deux est monté dans l'autre sens (serpentin) : les LED 0 à 4 vont dans un sens, 5 à 9 dans l'autre, etc.

## 4. Règles des effets

| Effet | Règle proposée |
| --- | --- |
| 2 · Canal | sur chaque grille, 0 à 5 LED allumées : une de plus tous les 0,52 V au-dessus de Vth (0,70 / 1,22 / 1,74 / 2,26 / 2,78 V), les mêmes seuils que la jauge des applications |
| 3 · Porteurs | sur chacune des 5 rangées, un point avance source → grille → drain ; bleu (électrons) côté NMOS, rouge (trous) côté PMOS ; vitesse proportionnelle à Id, arrêt quand Id = 0 |
| 4 · État | une LED par transistor : rouge = bloqué, orange = linéaire, vert = saturé (à aligner sur les couleurs des applications) |
| IN / OUT | luminosité proportionnelle à Vin et à Vout |

## 5. Alimentation

- 50 LED en blanc plein : environ 3 A, au-dessus du fusible de 2 A.
- Limite à mettre dans le firmware : **40 % de luminosité**, soit environ 1,2 A au pire. En usage normal, seules quelques LED sont allumées en couleur.

## 6. LED d'état : deux options

Les 4 LED RGB 5 mm commandées demandent 3 sorties chacune (12 broches). Option plus simple : découper 4 LED de plus dans le ruban (LED 50 à 53, sur le même fil de données) et garder les LED 5 mm en secours. Décision à prendre avec Adel (KAN-34, KAN-26).

## 7. Modèle v2 (fait le 15/12/2026)

- Script : `3d/blender/cmos_v2_ruban.py`, à partir du script de la v1 (SCALE = 12 au lieu de 4, épaisseurs doublées, options `LED_STRIP` et `SPLIT_PLATE`).
- Fichier Blender : `3d/blender/demo_cmos_v2.blend` (collection « 8 – LED » remplie avec le ruban).
- STL : `3d/stl/v2/`, une couche par fichier ; 64 pièces, 112 tenons et mortaises, toutes les pièces fermées. Les tenons sont décalés pour ne jamais tomber dans un logement.
- Hauteur totale : 132 mm. Pièce la plus longue : métal 2 OUT, 252 mm.

## 8. À faire

- Yahn (KAN-81) : vérifier la v2 dans Blender, puis imprimer une pièce test (un puits + une zone active) pour valider l'emboîtement et la lumière à travers le PETG.
- Adel (KAN-34) : driver du ruban avec l'ordre des LED ci-dessus et la limite de luminosité.
- KAN-26 : ajouter le ruban, le SN74AHCT125N et les LED d'état au schéma électrique.
