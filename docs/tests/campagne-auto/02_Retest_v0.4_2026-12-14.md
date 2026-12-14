# Rapport de re-test – simulateur d'inverseur CMOS, v0.4 du 14/12/2026

**Objet :** non-régression et vérification des corrections.
**Code testé :** `cmos-inverter-isen4/apps`, en lecture seule. Le code a été copié et compilé dans `v04/apps` ; les sources n'ont pas été modifiées.
**Références :**
- rapport de test v0.3 de Louis DURAND ;
- `RAPPORT_TESTS_AGENT.md` (campagne du même jour sur la v0.3 : anomalies NEW-01 à NEW-17) ;
- `apps/pc/LISEZMOI_CORRECTIONS.md`, section « Version 0.4 ».

**Date :** 14/12/2026.

> **Attention : deux instantanés du code.** `SerialLink.java`, `LISEZMOI_CORRECTIONS.md` et le JAR ont été **modifiés pendant la campagne**, à 10:03.
>
> - Toute la campagne a tourné sur la copie de 09:53, `v04/apps`.
> - Le volet série a été **repassé** sur la copie de 10:05, `v04b/apps`, identique aux sources actuelles d'après `diff -r`. Résultats dans `out_v04b_serial/`.
> - Hors `SerialLink.java`, les deux copies ont le même code source.
>
> Sauf mention contraire, les verdicts ci-dessous valent pour la version actuelle.

## 0. Méthode

| Élément | Détail |
| --- | --- |
| Campagnes complètes (`harness/run_all.sh`) | v0.4 en écran 1366×768 (`out_v04_1366/`) et 1024×768 (`out_v04_1024/`). La v0.3 a été repassée avec **les mêmes métriques** (`out_v03_newmetrics/`) pour que le tableau avant/après compare des mesures identiques |
| Locale | fr_FR, plus une passe en en_US sur la v0.4 (`out_v04_en/`) pour NEW-09 |
| Améliorations du banc (réutilisables sur toute version) | Un `Graphics2D` enregistreur (`harness/RecG.java`) lit les textes **réellement dessinés** et leur position : chevauchements (ANO-04), cadres n+/p+ (ANO-13), libellé de la jauge (ANO-02). La hauteur dessinée de la coupe est mesurée au pixel (ANO-03). Le banc pilote les boîtes modales : choix de l'export (`showInputDialog`), erreurs, « Liaison perdue ». Les fils `serial-reader` sont comptés avant et après une ligne tardive |
| Android | Pas de SDK, et le dépôt Maven est bloqué par le proxy, donc pas de JAR Android. Le Java est compilé avec des bouchons de l'API 34 écrits pour l'occasion (`harness/android_compile_check.sh`, `harness/android_stubs/`) et une classe `R` générée depuis le layout. **Résultat : compilation OK** pour la v0.4 et pour la v0.3. Ce n'est pas une compilation Gradle : à refaire dans Android Studio (AND-01) |
| Captures | `captures_v04/` : préfixe `1366_` ou `1024_` selon l'écran Xvfb (55 fichiers) |

## 1. Physique : aucun changement

| Contrôle | v0.3 | v0.4 |
| --- | --- | --- |
| PC-01, 10 valeurs (PC / Android / web) | 10/10 | **10/10**, valeurs identiques au bit près aux 80 cas de `cases.txt` |
| VM : valeurs par défaut / kp = 80 / kn = 80 / Vth = 1 | 1,6500 / 1,4405 / 1,8595 / 1,6500 | **identique** |
| tp (décharge / charge), comparé à une référence RK4 | 0,2236 / 0,2236 ; kp = 80 : 0,2238 / 0,5589 ; C_L = 200 fF : 0,4471 / 0,4471 | **identique**, à 0,1 % près de la référence |
| Symétrie, monotonie, convergence | OK | OK |
| Écarts entre v0.3 et v0.4 | – | Seulement les 8 changements voulus : Vin = NaN donne désormais 0 V ; `parse()` refuse `CMOS,,,`, `NaN`, `Infinity`, `1e400`, `-500`, `1650d` et `CMOS, 1650 , 1700` |

`CmosModel.java` est **identique** (diff vide) dans `apps/pc` et `apps/android`.

Le refus des espaces (`CMOS, 1650`) ne pose pas de problème : le micrologiciel envoie `CMOS,%lu,%lu` sans espace (`firmware/wb55/cmos_app.c:135`).

## 2. Anomalies de Louis : avant / après

Toutes les mesures avant/après ont été prises avec le même banc. Les colonnes « v0.3 » et « v0.4 » sont mesurées en Xvfb sur un écran de 1366×768, sauf mention contraire.

| ID | Mesure | v0.3 | v0.4 | Verdict v0.4 |
| --- | --- | --- | --- | --- |
| ANO-01 | Balayage : valeurs distinctes de Vin en 14 s, aller-retour complet | 130, 0 → 3,3 → 0 V | 138, 0 → 3,3 → 0 V. Un glisser à la souris l'arrête, le bouton aussi | **Corrigé** |
| ANO-02 | Temps pour lire « stable » sur la jauge (libellé réellement dessiné) | décharge 347 à 600 s, charge **jamais** | **5 s** en décharge et en charge (`MainApp.java:165,570-576`) | **Corrigé** |
| ANO-03 | Part de la hauteur de la coupe réellement dessinée | 67 % (1366×800), 59 % (1260×800) | **78 %** en 1366×768, mais **50 %** en 1024×768 et 53 % en 1000×680. En 1024, la coupe fait 534 px de large et les textes environ 7 px de haut (capture `1024_transient_ecran.png`) | **Partiel** : corrigé en 1366, coupe petite et peu lisible en 1024 (`MainApp.java:103` poids 0,42 ; `:122` panneau droit fixé à 450 px) |
| ANO-04 | Recouvrement des cadres de texte (graduation du haut et titre d'axe) | 136 px² et 144 px² | 32 px² et 36 px² : les cadres de police se touchent sur 2 px. **Aucun recouvrement visible des caractères** (zoom de `1366_ANO04_courbe_theorie.png`) | **Corrigé** |
| ANO-05 | « Exporter CSV » visible sans faire défiler | NON (toutes tailles) | **oui** en 1366×768, 1024×768 et 1000×680 | **Corrigé** |
| ANO-06 | Android au niveau du PC | Partiel | Revue du code : vitesse des porteurs propre à chaque transistor (`InverterView.java:74-75,151`), pincement (`:130-137`), paramètres (`MainActivity.java:252-301`), charge/décharge (`:214-249`), CSV (`:304-349`), graduations rondes et 400 points (`CurveView.java:201,227-231`). Compilation avec bouchons OK | **Corrigé** (revue du code, à confirmer sur émulateur) |
| ANO-07 | Indication « Ralenti » | 536 px nécessaires pour 421 px, d'où « … Utilisez « Ni… » | 428 px nécessaires pour 411 px. **Toujours coupée**, sur une seule ligne : « … pour faire basculer V » (le « in. » manque), en 1366 et en 1024. Le `<div style='width:330px'>` ne provoque pas de retour à la ligne | **Encore présent** (`MainApp.java:258-260,272`) |
| ANO-08 | CSV : notation scientifique ou plus de 10 décimales | 118 et 295 cellules sur 603 | **0 et 0**. Décimales fixes : 4 pour les tensions, 3 pour les µA, 5 pour t et Vout en transitoire. En-têtes en µA | **Corrigé** |
| ANO-09 | Horodatage | `09:37:40.381768792` | `2026-12-14 09:59:39.980` | **Corrigé** |
| ANO-10 | Encodage de la sortie de `mode` | UTF-8 | Page de code de la console, puis IBM850 (`SerialLink.java:29,80-85`). Revue du code seulement : pas de Windows ici | **Corrigé** (non exécuté) |
| ANO-11 | Échec d'export | journal seulement | Boîte « Export CSV impossible – fermez-le dans Excel… » (capture `1366_ANO11_export_echoue.png`) | **Corrigé** |
| ANO-12 | Fenêtre à l'ouverture et taille minimale | 1260×800, 32 px hors écran | 1190×680 à l'ouverture en 1366 ; 1024×680 en 1024. Minimum 1000×680, 0 px hors écran | **Corrigé** |
| ANO-13 | Images (sur 40) où un porteur de couleur pleine entre dans le cadre d'une étiquette, réduit de 2 px | 38/40 | **0/40**. Étiquettes sur fond blanc, dessinées après les porteurs | **Corrigé** (aussi sur le web et Android) |
| ANO-14 | Bouton « POTENTIOMÈTRE » | 3 boutons par ligne, en majuscules | 2 par ligne, `textAllCaps="false"` (`activity_main.xml`) | **Corrigé** (revue du code) |
| ANO-15 | Séparateur décimal Android | mélange point / virgule | `Locale.FRANCE` partout (`InverterView.java:78-79`, `CurveView.java:202`, `MainActivity.java:164-171`) | **Corrigé** (revue du code) |
| AM-01 | Affichage pour Vin = 1,646 V | 1,65 / 1,83 V | « 1,646 V », Vout « 1,832 V », VM « 1,650 V », aussi sur la coupe | **Corrigé** |

## 3. Nouveaux défauts de la campagne précédente : avant / après

| ID | Mesure | v0.3 | v0.4 | Verdict |
| --- | --- | --- | --- | --- |
| NEW-01 | Ligne arrivée après la déconnexion / fils `serial-reader` après 5 cycles / durée d'un clic « Déconnecter » | Vin passe à 2,50 V / 5 fils / 74 ms | **Copie de 09:53 :** ligne ignorée, mais 5 fils restent bloqués et l'interface se fige 571 ms. **Copie de 10:05 (actuelle) :** ligne ignorée (Vin reste à 0,000 V), **0 fil restant**, 212 ms (`SerialLink.java` : `stty … min 0 time 2`) | **Corrigé** dans la version actuelle, mais **voir V-10** (régression introduite par cette même modification) |
| NEW-02 | `CMOS,,,` | Exception sur le fil Swing (fermeture de l'application probable sur Android) | Refusée, écrite « Ligne ignorée » dans le journal, 0 exception sur toute la campagne. Android utilise le même `parse()` | **Corrigé** |
| NEW-03 | `NaN` / `Infinity` / `1e3` / `-500,99999` / `1650d` / `5501` / `99999` | acceptées | Toutes refusées. `5500` est accepté et ramené à 3,3 V. `setVin(NaN)` donne 0,000 V, les régimes Bloqué / Linéaire | **Corrigé** |
| NEW-04 | Exports après un enregistrement | courbe : 21 lignes ; transitoire : mauvais en-tête | Question « Que voulez-vous exporter ? » ; courbe : **201 lignes** ; transitoire : `t_ns;vout_V;i_NMOS_uA;i_PMOS_uA`. Annuler ferme la question sans autre boîte | **Corrigé** |
| NEW-05 | Port « COM3 » sous Linux | fichier créé, « Connecté » | Aucun fichier, boîte « Port introuvable : COM3 », bouton « Connecter » | **Corrigé** |
| NEW-06 | « Arrêt » envoyé en UTF-8 | `ArrÃªt` | `Arrêt` | **Corrigé** |
| NEW-07 | Axe des temps après kp = 20 puis 200 / tp après C_L = 500 fF | 21,97 ns / 0,224 ns périmé | **2,197 ns** / « – » | **Corrigé** ; voir V-5 pour un effet de bord |
| NEW-08 | Balayage et curseur en charge/décharge | actifs, tracé figé | **désactivés** (le clic ne fait rien, Vin reste à 0,000). « Effacer » vide aussi la courbe transitoire | **Corrigé** sur PC ; sur Android le curseur reste actif (V-6) |
| NEW-09 | Séparateur décimal en en_US | écran « 1.65 », CSV « 1,65 » | Virgule partout, à l'écran comme dans le CSV (`out_v04_en/`) | **Corrigé** |
| NEW-10 | Web : Vdd = 0 ou 50, λ = 5, kn = 0, Vth = 2 | acceptés | Refusés et remis à l'ancienne valeur. Les 17 valeurs légitimes aux bornes sont acceptées (Vdd 5 et 2,5 ; Vth 0,2 et 1,5 ; λ 0 et 0,2 ; k 20 et 1000) | **Corrigé** ; voir V-4 pour la virgule |
| NEW-11 | Libellés des paramètres web | sur 3 lignes | sur une ligne (capture `1366_web_vdd0.png`) | **Corrigé** |
| NEW-12 | Fermeture Web Serial | `pipeTo` non attendu | `await pipeDone` avant `port.close()` (`html:373,378`). Revue du code seulement : pas de carte | **Corrigé** (non exécuté) |
| NEW-13 | Web au niveau du PC | – | Ajouts : pincement, porteurs par transistor, graduations rondes, Vin au mV, curseur au pas de 1 mV, Vout mesuré affiché, CSV au format PC, titre de page. **Reste :** pas de mode charge/décharge, et le sous-titre dit encore « Application PC du projet… » (`html:67`) | **Partiel** |
| NEW-14 | BLE Android | 5 problèmes | Garde contre le double appui (`BleClient.java:66`), fermeture si service absent (`:127-131`), file d'attente GATT (`:174-191`), `volatile`, contrôle de la localisation sous l'API 31 (`:71,82-87`) | **Corrigé** (revue du code) ; remarques V-7 |
| NEW-15 | Cycle de vie Android | – | `onPause` et `onResume` (`MainActivity.java:414-415`), `onSaveInstanceState` (`:137-143`), `configChanges` dans le manifeste | **Corrigé** (revue du code) |
| NEW-16 | Liaison perdue / balayage commandé à la carte | journal seulement / bouton sans effet | Boîte « Liaison perdue ». Après `INFO,SIM,SWEEP`, le bouton affiche « Arrêter » et envoie `SET,V,800` | **Corrigé** |
| NEW-17 | Calculs et listes | dessin de la courbe 0,45 ms ; listes sans limite | 0,22 ms ; VM en cache ; enregistrement limité à 72 000 lignes, journal à 20 000 caractères ; caches côté Android | **Corrigé** |

## 4. Tests de validation de Louis (re-passés)

| Test | Résultat v0.4 | Verdict |
| --- | --- | --- |
| PC-01 | 10/10 (modèle) ; Vin affiché au mV, d'où « 1,646 V → 1,832 V » | OK |
| PC-11 | Balayage continu (voir ANO-01) | OK |
| PC-12 | Glisser à la souris pendant le balayage : arrêt, Vin fixe pendant 1,5 s | OK |
| PC-21 | Rouge ou bleu pendant la transition, « stable » après environ 5 s dans les deux sens | OK |
| PC-22 | 201 lignes × 7 colonnes, `id_uA`, 0 notation scientifique, 4 ou 3 décimales | OK |
| PC-23 | Horodatage `AAAA-MM-JJ hh:mm:ss.mmm`, 21 lignes, régimes corrects | OK |
| PC-24 | 180 lignes × 4, `i_NMOS_uA` / `i_PMOS_uA`, 5 et 3 décimales | OK |
| PC-26 | 1366×768 : tout tient, rien n'est coupé. 1024×768 : tout tient, mais la coupe est petite (50 % de la hauteur, textes d'environ 7 px) | **Partiel** (ANO-03 en 1024) |
| PC-28 | L'indication « Ralenti » reste coupée (ANO-07). Le reste est conforme : n+/p+ lisibles, titres d'axe dégagés | **Partiel** |
| AND-10 | Vitesse de chaque porteur ∝ courant de **son** transistor, nulle quand ce courant est nul (`InverterView.java:74-75,151-154`) | OK (revue du code) |
| AND-11 | Pincement, paramètres, charge/décharge, CSV et graduations présents | OK (revue du code), plus les écarts V-6 |
| AND-01 | Compilation Java avec bouchons de l'API 34 : OK. **La compilation Gradle reste à faire dans Android Studio** | à refaire |

Simulateur web à 1366×768 et 1024×768 :
- PC-01 : 10/10 par l'interface ;
- balayage continu, arrêté par un clic sur le curseur ;
- aucune erreur JavaScript ;
- CSV au format PC (`id_uA`, Bloqué / Linéaire / Saturé, horodatage local).

## 5. Défauts encore présents et régressions de la v0.4

| # | Gravité | Description | Où | Correctif proposé |
| --- | --- | --- | --- | --- |
| V-1 | Mineure | **ANO-07 encore présent.** L'indication « Ralenti » est affichée sur une seule ligne et coupée (« … pour faire basculer V ») : 428 px nécessaires pour 411 px | `MainApp.java:258-260,272` | Utiliser une `JTextArea` non éditable avec retour à la ligne, ou appeler `slowLbl.setMaximumSize`/`setPreferredSize(new Dimension(330, …))`, ou raccourcir le texte |
| V-2 | Mineure | **ANO-03 en 1024×768.** La coupe occupe 50 % de sa hauteur et les textes font environ 7 px, parce que le panneau de droite est fixé à 450 px et que la coupe est limitée par sa largeur (534 px) | `MainApp.java:103,122` | Panneau de droite plus étroit sous 1100 px de large, ou réduire la hauteur de la coupe quand elle est limitée par la largeur |
| V-3 | Mineure | Corrigé sous Linux par la version de 10:03 (0 fil restant, 212 ms). **Sous Windows**, le chemin n'a pas changé (`timedReads = false`, `mode … to=off`) : le fil peut rester bloqué et `close()` attend toujours jusqu'à 500 ms sur le fil Swing. Non mesurable ici | `SerialLink.java` (`join(500)`) | Sous Windows, `mode … to=on`, et `close()` hors du fil Swing |
| **V-10** | **Moyenne (régression du 14/12 à 10:03, Linux et macOS)** | **Un câble débranché n'est plus détecté, et le fil de lecture tourne à vide à 99 % d'un cœur.** Une fois le terminal raccroché, `read()` rend 0 tout de suite ; Java en fait `-1` ; le code fait `continue` quand `timedReads` est vrai, donc boucle active. **Mesuré :** 3 s après le raccrochage (`TIOCVHANGUP`, nouveau test `serialhangup`), fil vivant, CPU du fil à 99 %, toujours « Carte (/dev/pts/0) » connecté, aucune boîte. **Sur la copie de 09:53 :** « Liaison perdue – fin de la liaison (carte débranchée ?) », déconnexion propre, 0 % de CPU. Windows n'est pas concerné | `SerialLink.java`, boucle `if (n <= 0) { … continue; }` | Distinguer délai dépassé et raccrochage : si `read` rend ≤ 0 nettement avant les 200 ms de `VTIME` (par exemple moins de 50 ms plusieurs fois de suite), ou si `new File(path).exists()` devient faux, appeler `onError(...)`. Ajouter `serialhangup` aux tests de non-régression |
| V-4 | Mineure | Web : saisir « 0,8 » au clavier dans un champ numérique donne la valeur « 08 », refusée avec le message « Valeur refusée : 08 ». Observé dans Chrome 158 sans interface en fr-FR ; à vérifier dans Edge ou Chrome sous Windows. Le `replace(",", ".")` ne sert à rien, car le navigateur supprime la virgule avant | `CMOS_Inverter_App.html:353` | Remplacer par `<input type="text" inputmode="decimal">`, puis faire l'analyse et la conversion de la virgule soi-même |
| V-5 | Mineure | PC, charge/décharge : après un changement de paramètre, `trace` se remplit d'une ligne plate (des points sont ajoutés tant que `tNs ≤ windowNs`, même sans transition). L'export propose alors une « Charge / décharge » sans transition. Visible sur `1366_transient_ecran.png` (trait noir de 0 à environ 0,8 ns) | `MainApp.java:242` | N'ajouter des points que si `!Double.isNaN(stepTarget)`, comme le fait déjà Android (`stepping`, `MainActivity.java:247`) |
| V-6 | Mineure | Parité Android : le curseur Vin reste actif en mode charge/décharge (seul le bouton de balayage est désactivé). « Effacer le tracé » ne vide pas la courbe transitoire. Le CSV « courbe » porte un horodatage sur la 1re ligne, alors que la colonne est vide sur le PC | `MainActivity.java:95,185-189,110,330` | Désactiver `vinSeek` comme sur le PC, vider `trace`, aligner le CSV |
| V-7 | Mineure (revue du code) | BLE Android : pendant « Connexion à … », appuyer sur « Connecter » ne fait rien et n'affiche rien (garde `gatt != null`, jusqu'à environ 30 s si la carte a disparu). Le message « Service CMOS absent » est remplacé presque aussitôt par « Déconnectée » (il reste dans le journal) | `BleClient.java:66,129-130,119` | Message « connexion en cours… » ; garder le motif de la déconnexion |
| V-8 | Mineure | Web toujours sans mode charge/décharge, et sous-titre « Application PC du projet technique ISEN4 » | `CMOS_Inverter_App.html:67` | Corriger le sous-titre ; reporter le mode transitoire si le temps le permet |
| V-9 | Info | PC 1366×768 : le panneau « Paramètres du modèle » est maintenant sous la ligne de flottaison, donc il faut défiler pour PC-14 à PC-17. Les cadres de police de « VGS − Vth » et « S (GND) » se touchent (28 à 87 px²), déjà le cas en v0.3, sans recouvrement visible | `MainApp.java:111-114`, `:614,623` | Au choix |

**Aucune régression sur la physique, aucune exception non interceptée (0 sur les campagnes v0.4) et aucune erreur JavaScript.**
**Seule régression fonctionnelle notable : V-10**, introduite par la modification de `SerialLink.java` faite pendant la campagne.

## 6. Fichiers

| Fichier ou dossier | Contenu |
| --- | --- |
| `out_v04_1366/`, `out_v04_1024/` | Résultats bruts v0.4 : `gui_results.txt`, `web_results.txt`, `physique.md`, `model_*.json`, CSV exportés |
| `out_v03_newmetrics/` (+ `l2/`) | v0.3 mesurée avec les mêmes métriques (colonne « avant ») |
| `out_v04_en/` | Passe en en_US (NEW-09) |
| `out_v04b_serial/` | Volet série repassé sur la copie de 10:05 (actuelle) : `serial`, `serialclose`, `serialhangup` (V-10) |
| `v04/apps`, `v04b/apps` | Copies figées de 09:53 et de 10:05 |
| `captures_v04/` | 55 captures (`1366_*`, `1024_*`) |
| `harness/` | Bancs mis à jour : `RecG.java`, gestion des boîtes modales dans `GuiTest.java`, `android_compile_check.sh` et `android_stubs/`, vérification des valeurs légitimes dans `web_ui_test.py`, README à jour |
