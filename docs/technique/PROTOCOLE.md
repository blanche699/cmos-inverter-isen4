# Protocole de communication – Maquette inverseur CMOS

Une seule syntaxe de messages, utilisée sur les deux liaisons :

| Liaison | Côté carte | Côté application |
| --- | --- | --- |
| **Bluetooth Low Energy** | NUCLEO-WB55RG (service GATT ci-dessous) | Application Android (Java) |
| **Port série USB** (câble, ou pont BLE → USB) | Port virtuel du ST-LINK, 115 200 bauds, 8N1 | Application PC (Java) et page HTML |
| **SPI** (dans la carte) | SPI1 de la WB55 | Écran TFT ILI9341 branché sur la carte (`firmware/ecran/`) : il reçoit les mêmes lignes |

La carte envoie **la même ligne en même temps** au téléphone, au PC et à son écran, et accepte les commandes du PC comme du téléphone : tous les écrans restent synchronisés.

## 1. Messages envoyés par la carte (mesures)

Une ligne ASCII par mesure, environ 10 fois par seconde :

```
CMOS,<vin_mV>[,<vout_mV>]
```

| Champ | Type | Exemple | Obligatoire |
| --- | --- | --- | --- |
| `vin_mV` | entier, millivolts (0 à Vdd) | `1650` | oui |
| `vout_mV` | entier, millivolts, si la carte le calcule ou le mesure | `1712` | non |

- Sur le port série, chaque message se termine par `\n`.
- En BLE, un message = une notification (14 octets au maximum, donc sous la limite de 20 octets d'une notification BLE standard).
- Si seul Vin est envoyé, les applications calculent Vout, Id et les régimes avec le même modèle physique que la carte.
- Toute ligne qui ne commence pas par `CMOS,` est affichée dans le journal (utile pour le debug).
- État de la carte, après chaque commande et toutes les 2 s : `INFO,<SIM|MES>,<SWEEP|POT|HIGH|LOW|FIXE>`.
  `SIM` = Vout calculé par la carte (pas besoin de transistor), `MES` = Vout mesuré sur l'entrée A1.

## 2. Commandes envoyées par l'application vers la carte

| Commande | Effet |
| --- | --- |
| `SET,HIGH` | Force Vin au niveau haut (comme le bouton de la maquette) |
| `SET,LOW` | Force Vin au niveau bas |
| `SET,POT` | Rend la main au potentiomètre |
| `SET,SWEEP` | Balayage automatique 0 → 3,3 V → 0 (5 s dans chaque sens) |
| `SET,V,<mV>` | Fixe Vin, par exemple `SET,V,1650` |
| `MODE,SIM` | Vout calculé par la carte avec le modèle (sans transistor) |
| `MODE,MES` | Vout mesuré sur la maquette (A1), Vin lu sur A0 |
| `GET` | Demande l'état (`INFO,…`) |

Sur le port série : terminées par `\n`. En BLE : écrites dans la caractéristique d'écriture.

## 3. Service BLE (NUCLEO-WB55RG)

On part de l'exemple ST **BLE_p2pServer** (STM32CubeWB), qui définit déjà un service avec une caractéristique d'écriture et une caractéristique de notification. Les applications utilisent ses UUID :

| Élément | UUID | Propriétés |
| --- | --- | --- |
| Service | `0000fe40-cc7a-482a-984a-7f2ed5b3e58f` | – |
| Caractéristique commandes (appli → carte) | `0000fe41-8e22-4541-9d4c-21edae82ed19` | Write, Write without response |
| Caractéristique mesures (carte → appli) | `0000fe42-8e22-4541-9d4c-21edae82ed19` | Notify |

Nom annoncé par la carte : **`CMOS-WB55`** (l'application Android cherche les appareils dont le nom commence par `CMOS`).

> Vérifier ces UUID dans le fichier `p2p_stm.c` de la version de STM32CubeWB utilisée : s'ils diffèrent, les modifier dans `BleConfig.java` (Android).

## 4. Modèle physique commun

Modèle quadratique du MOSFET avec modulation de longueur de canal, paramètres par défaut :
Vdd = 3,3 V, VTN = 0,7 V, |VTP| = 0,7 V, kn = kp = 200 µA/V², λ = 0,05 V⁻¹.

- Bloqué : Vov = VGS − VT ≤ 0 → I = 0
- Linéaire : VDS < Vov → I = k (Vov·VDS − VDS²/2)(1 + λ VDS)
- Saturé : VDS ≥ Vov → I = (k/2) Vov² (1 + λ VDS)

Vout est la tension qui égalise le courant du NMOS et celui du PMOS (recherche par dichotomie).
