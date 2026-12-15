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
| Synchronisation | Lecture des lignes `INFO,<SIM|MES>,<source>` : PC, téléphone et écran ILI9341 de la carte affichent la même chose |

Le tracé est mis en pause en mode « Charge / décharge » (qui trace Vout(t)) et il est effacé quand on change les paramètres du modèle en simulation.
La correction KAN-73 (aucun mouvement des porteurs quand Id = 0) a aussi été appliquée à l'application Android et au simulateur web.

Vérifié avec une carte WB55 simulée : tracé en direct, envoi de `SET,LOW` et réception de `INFO,SIM,LOW`, courant 0 µA à Vin = 0 V.

# Version 0.4 (14/12/2026) – corrections du rapport de tests v0.3 (KAN-84)

Le rapport de tests v0.3 de Louis (`docs/tests/`) a été fait sur le build du 30/11. Chaque anomalie a d'abord été vérifiée sur la v0.3, puis corrigée.

## Application PC

| Anomalie | Problème | Correction |
| --- | --- | --- |
| ANO-01 | Balayage auto qui s'arrête après un pas | Déjà corrigé en v0.3 (les mouvements du curseur faits par le programme sont ignorés). Vérifié : le balayage tourne en continu et un déplacement du curseur par l'utilisateur l'arrête (PC-11, PC-12). Le balayage est désactivé en mode charge / décharge. |
| ANO-02 | Jauge C_L jamais « stable » | Sous 0,1 µA de courant net (ou à moins de 1 mV du rail), la capacité est affichée « stable » |
| ANO-03 | Coupe dessinée petite, grand vide dessous | La coupe prend 42 % de la hauteur (au lieu de 50 %) et le dessin est agrandi et centré dans les deux sens |
| ANO-04 | Titres d'axes recouverts par les graduations | Titres « Vout (V) », « Id (µA) », « I (µA) » placés au-dessus de la zone de tracé |
| ANO-05 | Mesures et boutons d'export cachés | Panneau « Mesures » placé juste sous la commande de Vin ; journal réduit à 4 lignes |
| ANO-07 | Texte d'aide du ralenti coupé | Renvoyé à la ligne |
| ANO-08 | Nombres bruts dans les CSV (17 chiffres, 7.88E-04) | Décimales fixes, virgule décimale, jamais de notation scientifique ; courants en µA (`id_uA`, `i_NMOS_uA`, `i_PMOS_uA`) |
| ANO-09 | Horodatage sans date, décimales variables | Format unique `2026-12-14 09:41:07.215` |
| ANO-10 | Accents illisibles dans le journal (commande Windows `mode`) | Sortie lue avec la page de code de la console (CP850) + message clair de l'application |
| ANO-11 | Échec d'export signalé seulement dans le journal | Fenêtre d'erreur (« fermez le fichier dans Excel puis recommencez ») |
| ANO-12 | Fenêtre trop haute pour un écran de 768 px | Taille minimale 1000 × 680 px ; à l'ouverture la fenêtre ne dépasse jamais la zone utile de l'écran (sinon elle s'ouvre agrandie) |
| ANO-13 | Porteurs dessinés sur les étiquettes n+ / p+ | Étiquettes dessinées après les porteurs, sur un fond clair |
| AM-01 | Vin affiché à 2 décimales (Vout = 1,83 V « à Vin = 1,65 V ») | Vin, Vout et VM affichés au millivolt |

> **Format CSV modifié** : les colonnes de courant sont maintenant en µA (`id_uA`, `i_NMOS_uA`, `i_PMOS_uA`). À reprendre dans PC-22 à PC-24 et dans MOD-01.

## Application Android (ANO-06, ANO-14, ANO-15)

| Écart avec le PC (rapport v0.3) | Correction |
| --- | --- |
| Trous du PMOS qui bougent quand Id = 0 (AND-10) | Vitesse proportionnelle au courant de **chaque** transistor : immobiles quand il est nul |
| Pas de pincement ni d'amincissement du canal (AND-11) | Même canal que sur PC : s'amincit vers le drain en linéaire, pincé avant le drain en saturation, étiquette « pincement » |
| Pas de paramètres du modèle | Bouton « Paramètres » : Vth, kn, kp, C_L (mêmes plages que le PC, valeur hors plage refusée), « Par défaut » |
| Pas de mode charge / décharge | Bouton « Charge / décharge » : Vout(t), courants PMOS et NMOS, tp à 50 %, jauge C_L sur la coupe (même calcul que le PC) |
| Pas d'export CSV | Bouton « Exporter CSV » (choix de l'emplacement), même format que le PC |
| Graduations non rondes, courbe anguleuse près de VM | Graduations rondes (0,5 V ; 25 µA…), courbe théorique sur 400 points |
| ANO-14 : « POTENTIOMÈTR / E » | Deux boutons par ligne, texte en minuscules |
| ANO-15 : point et virgule mélangés | Virgule décimale partout (Locale.FRANCE), tensions au millivolt |
| État perdu si Android ferme l'appli en arrière-plan (remarque AND-08) | Vin, paramètres, théorie et mode conservés (`onSaveInstanceState`) |

`CmosModel.java` est maintenant **le même fichier** dans `apps/pc` et `apps/android` : toute modification du modèle se fait dans les deux.

L'application Android n'a pas pu être compilée avec Gradle ici (pas de SDK Android) : le code Java a été vérifié avec un compilateur Java et le modèle comparé au PC. **À recompiler dans Android Studio et à re-tester (AND-01 à AND-11).**

## Défauts trouvés par la campagne de tests automatique (14/12/2026)

Une campagne automatique (modèle, application PC pilotée sous Xvfb, carte simulée sur un port série virtuel, simulateur web dans Chrome) a été lancée sur la v0.3. Elle a confirmé les anomalies de Louis et trouvé 17 autres défauts, corrigés aussi :

| Défaut | Gravité | Correction |
| --- | --- | --- |
| NEW-01 | Moyenne | Déconnexion série : le fil de lecture s'arrête et est attendu ; une ligne arrivée après la déconnexion est ignorée |
| NEW-02 | Majeure (Android) | `CMOS,,,` faisait planter l'appli Android : la lecture des lignes n'accepte plus que `CMOS,<mV>[,<mV>]` |
| NEW-03 | Moyenne | `CMOS,NaN`, `CMOS,-500`, `CMOS,1650d`, tensions > 5,5 V : ligne ignorée et signalée dans le journal |
| NEW-04 | Moyenne | Après un enregistrement, l'export demande quoi exporter (courbe du modèle, enregistrement ou charge / décharge) |
| NEW-05 | Mineure | Linux / macOS : un port inexistant est refusé (plus de faux « Connecté ») |
| NEW-06 | Mineure | Lignes reçues décodées en UTF-8, longueur bornée |
| NEW-07 | Mineure | Changer un paramètre en charge / décharge efface l'ancienne transition (tp, axe des temps) |
| NEW-08 | Mineure | En charge / décharge (simulation), curseur et balayage grisés ; « Effacer le tracé » efface aussi Vout(t) |
| NEW-09 | Mineure | Virgule décimale partout (écran, graduations, CSV), quelle que soit la langue de Windows |
| NEW-10 | Moyenne (web) | Paramètres bornés comme sur PC (Vdd 1 à 5 V, Vth 0,2 à 1,5 V et < Vdd/2, k 20 à 1000 µA/V², λ 0 à 0,2) |
| NEW-11 | Mineure (web) | Libellés des paramètres sur une seule ligne |
| NEW-12 | Moyenne (web) | Déconnexion Web Serial : le flux est libéré avant de fermer le port |
| NEW-13 | Moyenne (web) | Web rattrapé en partie : pincement, porteurs par transistor, graduations rondes, Vout mesuré affiché, curseur au mV, CSV au format PC, titre « Simulateur web ». Pas de mode charge / décharge sur le web |
| NEW-14 | Moyenne (Android) | BLE : une seule recherche à la fois, connexion refermée si le service est absent, file d'attente des écritures (commandes plus perdues), localisation vérifiée (Android ≤ 11) |
| NEW-15 | Mineure (Android) | Balayage arrêté quand l'appli passe en arrière-plan ; plus de redémarrage de l'activité sur thème sombre / taille de police |
| NEW-16 | Mineure | Perte de liaison signalée par une fenêtre ; avec la carte, « Balayage auto » devient « Arrêter » pendant le balayage (PC et Android) |
| NEW-17 | Mineure | VM et pic de courant mis en cache (Android ne recalcule plus VM 60 fois par seconde) ; journal et enregistrement bornés |

## Re-test de la v0.4 (14/12/2026)

Toute la campagne automatique a été relancée sur la v0.4 (écrans 1366 × 768, 1024 × 768 et 1000 × 680). Les derniers écarts trouvés ont été corrigés : texte du ralenti sur deux lignes (ANO-07), panneau de droite plus étroit sur les écrans de moins de 1200 px (ANO-03), carte débranchée détectée sous Linux / macOS sans faire tourner le processeur, Vout(t) qui ne se remplit plus d'une ligne plate après un changement de paramètre, saisie « 0,8 » acceptée sur le web, curseur et « Effacer » en mode charge / décharge sur Android, connexion BLE bloquée qu'on peut abandonner en rappuyant sur « Connecter ».

Résultat final : **physique inchangée** (PC-01 10/10 sur PC, Android et web ; VM et tp identiques à 0,1 % près d'une intégration RK4 indépendante), **aucune vérification en échec**. Détails : `docs/tests/campagne-auto/`. Les bancs de test sont dans `tools/tests-applis/` (voir son README) : `./run_all.sh ../../apps sortie 1366x768`.

Restent à faire sur le matériel réel : compilation Gradle et campagne Android dans Android Studio (AND-01 à AND-11, BLE avec la WB55), port COM sous Windows (ANO-10, déconnexion), affichage sur le vidéoprojecteur de la soutenance.

## Ajouts du 14/12/2026 (après re-test)

- **Simulateur web : mode « Charge / décharge »**, même calcul que le PC : Vout(t), courants PMOS et NMOS, tp à 50 % (0,224 ns par défaut, 0,559 ns en charge avec kp = 80), jauge C_L sur la coupe, paramètre C_L, export CSV `t_ns;vout_V;i_NMOS_uA;i_PMOS_uA`.
- **PC : panneau « Paramètres du modèle » remonté** sous les mesures : visible sans défiler en 1366 × 768.
- **Compilation automatique sur GitHub** (`.github/workflows/applications.yml`) : à chaque modification de `apps/`, GitHub compile l'APK Android, le JAR PC et rejoue le banc du modèle physique. L'APK se télécharge dans l'onglet *Actions* (artefact « CmosInverter-apk »).
