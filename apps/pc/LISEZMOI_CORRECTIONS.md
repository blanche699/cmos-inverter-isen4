# Application PC – version corrigée (30/11/2026)

Même utilisation que la version d'origine : double-cliquer sur `Lancer_CMOS_PC.bat` (Java 17 ou plus).
Pour recompiler après une modification : `build.bat`. Le dossier `pc/` d'origine n'a pas été modifié.

## Corrections

| # | Problème | Correction |
| --- | --- | --- |
| 1 | Les porteurs bougeaient alors que le courant était nul (Vin = 0 ou Vin = Vdd) | Vitesse strictement proportionnelle au courant de chaque transistor : les porteurs sont immobiles quand Id = 0, le canal reste affiché |
| 2 | Pas de commande `SET,POT` sur PC (impossible de rendre la main au potentiomètre) | Bouton « Potentiomètre », actif en mode carte |
| 3 | Risque de gel de la fenêtre sous Windows à l'envoi d'une commande | Commandes envoyées dans un thread séparé |
| 4 | Canal uniforme en saturation | Canal qui s'amincit vers le drain en linéaire et se pince avant le drain en saturation (étiquette « pincement ») |
| 5 | Graduations 0,7 / 1,3 / 2,0 V et 22 / 45 / 67 µA | Graduations rondes (0,5 V ; 25 µA…) |
| 6 | Points au-dessus des grilles sans légende | Légende « VGS − Vth » / « VSG − |Vtp| » |

## Ajouts

- **Paramètres du modèle réglables** (exigence S4) : Vth, kn, kp, C_L. Avec kp < kn (PMOS plus faible), VM baisse et la charge devient plus lente que la décharge.
- **Mode « Charge / décharge de la capacité de sortie »** (case à cocher) :
  - en cliquant sur « Niveau HAUT / BAS », Vin bascule d'un coup et Vout évolue dans le temps : dVout/dt = (I_PMOS − I_NMOS) / C_L ;
  - le PMOS charge la capacité (trous en mouvement), le NMOS la décharge (électrons), puis tout s'arrête quand la capacité est pleine ou vide ;
  - jauge « C_L » sur la coupe, courbes Vout(t), courant PMOS et courant NMOS, temps de propagation à 50 % ;
  - affichage très ralenti (environ 0,4 ns simulée par seconde avec les valeurs par défaut) ;
  - « Exporter CSV » enregistre alors la courbe t / Vout / I_NMOS / I_PMOS.

## Vérifications faites

| Cas | Résultat |
| --- | --- |
| Vin = 0 V et 3,3 V | Id = 0 µA, porteurs immobiles |
| Vin = 1,65 V | Id = 97,7 µA, NMOS et PMOS saturés, VM = 1,65 V (inchangé) |
| kn = kp = 200 µA/V², C_L = 100 fF | tp charge = tp décharge = 0,224 ns |
| kp = 80 µA/V² | VM = 1,44 V ; tp charge / tp décharge = 2,5 (= kn / kp) |

Non modifié : les couleurs des régimes (gris / jaune / vert), à harmoniser avec les documents du projet une fois la convention choisie.

# Version 0.3 (08/12/2026) – fusion

Les corrections d'Adel (30/11) partaient de la première version (v0.1). Elles ont été fusionnées avec les ajouts de la v0.2 (25/11) :

| Ajout v0.2 conservé | Détail |
| --- | --- |
| Tracé en direct | La courbe jaune Vout = f(Vin) se dessine point par point ; la courbe théorique s'affiche avec la case « Afficher la courbe théorique » ; bouton « Effacer le tracé » |
| Commandes carte | Le curseur envoie `SET,V,<mV>`, « Balayage auto » envoie `SET,SWEEP`, choix « Vout calculé / mesuré » (`MODE,SIM` / `MODE,MES`) |
| Synchronisation | Lecture des lignes `INFO,<SIM|MES>,<source>` : PC, téléphone et écran 4,3" affichent la même chose |

Le tracé est mis en pause en mode « Charge / décharge » (qui trace Vout(t)) et il est effacé quand on change les paramètres du modèle en simulation.
La correction KAN-73 (aucun mouvement des porteurs quand Id = 0) a aussi été appliquée à l'application Android et au simulateur web.

Vérifié avec une carte WB55 simulée : tracé en direct, envoi de `SET,LOW` et réception de `INFO,SIM,LOW`, courant 0 µA à Vin = 0 V.
