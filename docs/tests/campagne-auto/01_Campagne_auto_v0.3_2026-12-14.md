# Rapport de test indépendant – simulateur d'inverseur CMOS, v0.3 du 08/12/2026

**Objet :** applications PC (Java Swing), Android (revue du code) et web (page unique),
copie figée `baseline/apps`.
**Référence :** rapport de test v0.3 de Louis DURAND (campagne sur le build du 30/11).
**Date :** 14/12/2026.

## 0. Conditions de test

| Élément | Valeur |
| --- | --- |
| JDK | OpenJDK 21. Compilation avec `javac -encoding UTF-8`, comme dans `build.sh` |
| Affichage | Xvfb, écrans de 1366×768 et 1920×1080 en 24 bits, sans gestionnaire de fenêtres. Polices DejaVu, pas Segoe UI |
| Locale | fr_FR, comme le poste Windows de Louis. Une seconde passe en en_US a servi à vérifier la dépendance à la locale |
| Navigateur | Google Chrome for Testing 158 sans interface, piloté par Playwright |
| Liaison série | Carte simulée sur un pseudo-terminal Linux (`harness/fake_board.py`). Les chemins propres à Windows (`mode`, COMx) sont analysés à la lecture du code |
| Android | Pas de SDK. `CmosModel.java` est compilé et testé avec javac ; le reste est revu à la lecture du code |
| JAR livré | `pc/CmosInverterPC.jar` contient exactement le code source v0.3 : bytecode identique, à l'ordre du pool de constantes près (`javap -c`, 5 classes sur 5) |

Toutes les mesures sont reproductibles avec `harness/run_all.sh <apps> <sortie>` (voir `harness/README.md`).

Résultats bruts :
- `out_full/gui_results.txt`
- `out_full/web_results.txt`
- `out_full/physique.md`
- `out_full/model_*.json`
- les CSV exportés, dans `out_full/`

Les captures sont dans `captures/`.

---

## (a) Anomalies de Louis : état dans la v0.3

| ID | État v0.3 | Preuve (fichier:ligne et mesure) |
| --- | --- | --- |
| **ANO-01** Balayage auto qui s'arrête | **Corrigé** | `MainApp.java:51,119,163` : le drapeau `sliderSync` ignore les mises à jour du curseur faites par le programme. **Mesure :** après 1 clic, Vin prend 130 valeurs distinctes en 14 s, va de 0 à 3,300 V puis redescend (deux inversions), environ 0,55 V/s. **PC-12 :** un glisser du curseur à la souris (`java.awt.Robot`) arrête le balayage ; Vin reste à 1,123 V pendant 1,5 s. Le bouton « Arrêter » fonctionne aussi. PC-11 et PC-12 : **OK** |
| **ANO-02** Jauge C_L jamais « stable » | **Encore présent** | `MainApp.java:466,470` : le seuil est relatif (`idP > idN*1.01`), donc un courant de 1e-16 A suffit à afficher « charge ». **Mesure :** en décharge, « 0 % – décharge (NMOS) » reste affiché pendant 300 s ; « stable » n'apparaît qu'après environ 600 s, quand Vout = 4,7e-321 V, valeur sous-normale. En charge, « 100 % – charge (PMOS) » reste affiché **indéfiniment** : Vout se bloque à 3,2999999999993004 V avec iP = 3,6e-16 A, car le pas d'Euler devient plus petit que l'écart entre deux nombres flottants consécutifs autour de 3,3. Captures `ANO02_jauge_*.png` |
| **ANO-03** Coupe petite, zone vide | **Encore présent** | `MainApp.java:91` (GridLayout 2×1) et `:449` (`s = min(w/1000, h/300)`). **Mesure :** le dessin occupe 63 % de la hauteur du panneau en 1260×800, 72 % en 1366×800 et 85 % en 1920×1080. Captures `layout_*.png` |
| **ANO-04** Graduations sur les titres d'axe | **Encore présent** | `MainApp.java:559` (graduation du haut en y = T+4) et `:566` (titre en (4, T+10)). **Mesure :** les rectangles de « 3,5 » et de « Vout (V) » se recouvrent sur 136 px² ; « 125 » chevauche aussi « Id (µA) ». Capture `ANO04_courbe_theorie.png` |
| **ANO-05** Panneau Mesures coupé | **Encore présent** | `MainApp.java:96-113`. **Mesure :** le bouton « Exporter CSV » n'est pas visible sans faire défiler pour une fenêtre de 1260×800 ou 1366×800, même sur un écran 1080p. Il n'est visible qu'avec une fenêtre de 1920×1080 |
| **ANO-06** Android sans les corrections PC | **Partiel** | Corrigé : les porteurs sont immobiles quand Id = 0 (`InverterView.java:78-79,82` : vitesse ∝ Id, mise à 0 sous 1e-3 ; Id = 0,000 µA mesuré à Vin = 0 et à 3,3 V sur le `CmosModel` Android). Toujours absents : canal uniforme sans pincement (`InverterView.java:66`), réglage des paramètres, mode charge/décharge, enregistrement et export CSV, graduations rondes (`CurveView.java:47-49` : `%.1f` de Vdd·k/5 donne 0,7 / 1,3 / 2,0 / 2,6, et Id arrondi donne 22 / 45 / 67…), résolution de la courbe inchangée (`CurveView.java:36` : n = 160) |
| **ANO-07** Indication « Ralenti » tronquée | **Encore présent** | `MainApp.java:65,216` : JLabel en police à chasse fixe, sans retour à la ligne. **Mesure :** 536 px nécessaires pour 421 px disponibles, d'où « … Utilisez « Ni… ». Capture `transient_ecran.png` |
| **ANO-08** Nombres CSV bruts | **Encore présent** | `MainApp.java:181` (`String.valueOf(d).replace('.',',')`), `:307,313`. **Mesure, courbe statique :** 118 cellules sur 603 en notation scientifique (`1,051411245169993E-8`) et 295 avec plus de 10 décimales (`0,049499999999999995`). **Charge/décharge :** 220 sur 720 en notation scientifique (`7,875399999999998E-4`). Fichiers `out_full/csv_*.csv` |
| **ANO-09** Horodatage sans date | **Encore présent** | `MainApp.java:159` (`LocalTime.now()`). **Mesure :** `09:37:40.381768792`, sans date, à 9 décimales |
| **ANO-10** Accents perdus (sortie de `mode`) | **Encore présent** | `SerialLink.java:29` : la sortie de `mode` est lue en UTF-8 alors que Windows l'écrit dans la page de code OEM. **Démonstration :** un texte encodé en CP850 et relu comme à la ligne 29 donne `Nom de p�riph�rique non autoris�` |
| **ANO-11** Échec d'export silencieux | **Encore présent** | `MainApp.java:317` : l'erreur va seulement dans le journal. **Mesure :** un export vers `/proc/…` échoue sans aucune boîte de dialogue ; le journal indique « Export impossible : … », hors de la zone visible. Capture `ANO11_export_echoue.png` |
| **ANO-12** Fenêtre trop grande pour 768 px | **Encore présent** | `MainApp.java:89` (`setMinimumSize(1260, 800)`). **Mesure :** une fenêtre demandée en 1366×768, 1024×768 ou 800×600 fait en réalité 1366×800, 1260×800 et 1260×800. Sur un écran de 768 px, les 32 derniers pixels sont hors écran (titre « Vin (V) » et bas du panneau de droite coupés). Captures `layout_1366x768.png`, `layout_1024x768.png` |
| **ANO-13** Porteurs sur les étiquettes n+/p+ | **Encore présent**, aussi sur le web et sur Android | `MainApp.java:496` (étiquettes dessinées **avant** les porteurs, `:523-535`). **Mesure :** sur 40 images à Vin = 1,65 V, 39 montrent au moins un porteur dans le cadre d'une étiquette. Captures `ANO13_coupe_1V65.png`, `ANO13_zoom_nmos.png`. Même ordre de dessin sur le web (`html:267` puis `:288-295`) et sur Android |
| **ANO-14** Bouton « POTENTIOMÈTRE » coupé (Android) | **Encore présent** (revue du code) | `activity_main.xml:154-159` inchangé : trois boutons de même poids (`weight=1`) sur une ligne, libellé de 13 lettres en majuscules |
| **ANO-15** Séparateur décimal (Android) | **Encore présent** (revue du code) | `InverterView.java:52-53` et `CurveView.java:47-48` utilisent `String.format` sans locale (le point ou la virgule dépend du téléphone), alors que `MainActivity.java:100-104` impose `Locale.FRANCE` |
| **AM-01** Vin en mV | **Non traité** | `MainApp.java:168` (format `0.00`). **Mesure :** pour un Vin réel de 1,646 V, l'écran affiche « Vin 1,65 V » et « Vout 1,83 V ». Capture `layout_1366x768_vin1646.png` |

**Bilan :** 1 anomalie corrigée (ANO-01), 1 partiellement (ANO-06) et 13 encore présentes. AM-01 n'est pas traité.
Les tests de Louis PC-01 à PC-03, PC-14 à PC-20 et PC-22 à PC-24 repassent avec des valeurs identiques (section c).

---

## (b) Nouveaux défauts

Échelle de gravité :
- **Majeure :** plantage, perte de données ou résultat faux présenté comme juste.
- **Moyenne :** fonction dégradée, contournement possible.
- **Mineure :** confort, cosmétique.

### NEW-01 – Moyenne – PC : après une déconnexion, les fils de lecture série restent actifs et les lignes tardives de la carte modifient encore l'affichage

- **Où :** `SerialLink.java:40-58` (la boucle ne teste `running` qu'avant `read`), `:67-71` (`close` sans attendre la fin du fil) ; `MainApp.java:255,260-265` (le rappel ne vérifie pas que `link` est toujours la liaison d'origine).
- **Reproduction :**
  1. Mode Carte, Connecter.
  2. Déconnecter, puis recommencer quatre fois.
  3. La carte envoie `CMOS,2500`.
- **Mesuré :**
  - Après 5 cycles, **5 fils `serial-reader` sont toujours en vie** (0 attendu).
  - La ligne reçue *après* la déconnexion fait passer l'affichage à Vin = 2,50 V, alors que la source affichée est « Modèle ».
- **Risque sous Windows (non vérifié) :** si le descripteur du port COM n'est pas libéré, la reconnexion peut être refusée (« Accès refusé »).
- **Correctif :**
  - Côté application : dans le rappel, `if (link != l) return;`.
  - Dans `SerialLink` : tester `running` avant `onLine.accept`, et dans `close()` appeler `reader.join(500)`.
  - Sous Windows, ouvrir le port avec un délai de lecture (`to=on`) pour que `read` rende la main.

### NEW-02 – Majeure (Android) / Mineure (PC) – `parse("CMOS,,,")` lève une `ArrayIndexOutOfBoundsException`

- **Où :** `CmosModel.java:109-114` (PC) et `CmosModel.java:67-72` (Android) : `"CMOS,,,".substring(5).split(",")` donne un tableau vide, puis `f[0]` échoue. Seule `NumberFormatException` est interceptée.
- **Mesuré :**
  - Banc du modèle : exception sur PC et sur Android pour `CMOS,,,`.
  - Application PC : exception non interceptée dans `AWT-EventQueue-0`, ligne ignorée, l'application continue.
- **Android :** `onLine` est exécuté sur le fil principal (`BleClient.java:139`, `main.post`), où une exception non interceptée **ferme l'application**. Cette conséquence est déduite du code, faute de téléphone. Il suffit d'une notification BLE corrompue (`CMOS,,`).
- **Correctif :** `if (f.length == 0) return null;` et intercepter `RuntimeException`. Ajouter les cas `cases.txt:P_commas` aux tests de non-régression.

### NEW-03 – Moyenne – Valeurs non finies ou hors plage acceptées depuis la carte

- **Où :** `CmosModel.parse` (PC et Android) ne valide rien. `clamp(NaN)` reste NaN (`CmosModel.java:102`).
- **Mesuré sur le PC (pseudo-terminal) :**

  | Ligne reçue | Affichage |
  | --- | --- |
  | `CMOS,NaN` | Vin = **« NaN V »**, Id = « NaN µA », **les deux transistors « Saturé »** (faux), et un point jaune parasite en (0 ; 3,3) sur le tracé. Capture `NaN_vin.png` |
  | `CMOS,-500,99999` | Vout = **« 100,00 V »** |
  | `CMOS,1e400` | Vin = 3,30 V |
  | `CMOS,1650d` | Accepté (`parseDouble` accepte le suffixe `d`) |

- **Web :** NaN est refusé, mais `CMOS,1650abc` est accepté (`parseFloat`, `html:363`) et une mesure de 99,999 V est ajoutée au tracé.
- **Correctif :** n'accepter que des entiers (`\d{1,5}`), vérifier `Double.isFinite` et 0 ≤ v ≤ Vdd + 10 %. Sinon, ignorer la ligne et l'écrire dans le journal.

### NEW-04 – Moyenne – PC : après un enregistrement, on ne peut plus exporter la courbe du modèle ni la charge/décharge

- **Où :** `MainApp.java:137` (`recording` n'est vidée qu'au *démarrage* d'un enregistrement) et `:300-301,310` (la liste non vide est prioritaire).
- **Reproduction :**
  1. Enregistrer, faire varier Vin, Arrêter, Exporter. Le fichier est correct.
  2. Exporter de nouveau.
  3. Cocher « Charge / décharge », basculer, Exporter.
- **Mesuré :**
  - Étape 2 : le nom proposé est `mesures_cmos.csv` et le fichier contient 21 lignes au lieu des 201 de la courbe du modèle.
  - Étape 3 : l'en-tête est celui de l'enregistrement, au lieu de `t_ns;vout_V;i_NMOS_A;i_PMOS_A`.
  - Seul un redémarrage rétablit les exports.
- **Correctif :** un bouton par export (« Exporter courbe », « Exporter mesures », « Exporter transitoire »), ou vider `recording` après l'export.

### NEW-05 – Mineure – PC sous Linux ou macOS : un nom de port erroné crée un fichier et affiche « Connecté »

- **Où :**
  - `SerialLink.java:34-36` : le code retour de `stty` est ignoré.
  - `:38` : `RandomAccessFile(path, "rw")` crée le fichier s'il n'existe pas.
  - `:46` : la fin de fichier arrête la lecture sans appeler `onError`.
- **Mesuré :** avec « COM3 » saisi sous Linux, un fichier ordinaire `COM3` est créé dans le dossier courant. Le bouton passe à « Déconnecter » et la source à « Carte (COM3) », sans aucun message.
- **Correctif :**
  - Vérifier `p.waitFor() == 0`.
  - Vérifier que le chemin existe et n'est pas un fichier ordinaire.
  - Appeler `onError("fin de flux")` sur une fin de fichier.

### NEW-06 – Mineure – PC : les octets reçus sont décodés en Latin-1

- **Où :** `SerialLink.java:48` (`(char)(buf[i] & 0xFF)`).
- **Mesuré :** `Arrêt` envoyé en UTF-8 apparaît comme `ArrÃªt` dans le journal.
- **Correctif :** accumuler les octets dans un `ByteArrayOutputStream` et décoder chaque ligne en UTF-8. Limiter aussi la longueur d'une ligne : aujourd'hui, le `StringBuilder` grossit sans limite tant qu'aucun `\n` n'arrive, par exemple avec un mauvais débit.

### NEW-07 – Mineure – PC, charge/décharge : changer un paramètre laisse affichés le tp, l'axe et la courbe de l'ancienne transition

- **Où :** `MainApp.java:228` (`windowNs = max(...)` ne diminue jamais) ; `tpNs` n'est pas remis à zéro.
- **Mesuré :**
  - Avec kp = 20, puis de nouveau 200 : l'axe des temps reste à 21,97 ns au lieu de 2,20 ns, et la courbe est tassée dans les 10 % de gauche (capture `transient_ecran.png`).
  - Avec C_L = 500 fF : l'écran affiche encore « tp = 0,224 ns », la valeur obtenue avec 100 fF.
  - Tout se corrige au clic suivant sur « Niveau ».
- **Correctif :** dans `applyParams()`, en mode transitoire, vider `trace` et `tpNs`, et recalculer `windowNs = 4,5·τ`.

### NEW-08 – Mineure – PC : balayage et curseur restent actifs en mode charge/décharge, mais le tracé se fige

- **Où :** `MainApp.java:129,152,195`. Une transition n'est lancée que pour un saut de plus de Vdd/4, et le tracé s'arrête à `windowNs`.
- **Mesuré :** balayage pendant 3 s en mode charge/décharge : le tracé s'arrête à 101 points et `tp` vaut NaN. Le bouton « Effacer le tracé » n'agit pas dans ce mode (il vide `vtrace`, pas `trace`).
- **Correctif :** griser « Balayage auto » et le curseur dans ce mode, ou relancer une transition. Faire vider `trace` par « Effacer ».

### NEW-09 – Mineure – Séparateur décimal différent entre l'écran et le CSV

- **Où :** `MainApp.java:41,423` (`DecimalFormat` dans la locale du système) et `:181` (le CSV force la virgule).
- **Mesuré en en_US :** l'écran affiche « 1.65 V » et « 3.5 », mais le CSV contient `1,65` avec le séparateur `;`. Un Excel en anglais lira ces cellules comme du texte. Le web impose fr-FR partout.
- **Correctif :** choisir une seule convention, par exemple `Locale.FRANCE` partout comme sur Android, ou un CSV « international » (point et virgule). La même règle corrigera ANO-15.

### NEW-10 – Moyenne – Web : aucun contrôle des paramètres du modèle ; Vth ≥ Vdd/2 non traité dans les trois modèles

- **Où :**
  - `CMOS_Inverter_App.html:327-331` : seul `v < 0` est refusé.
  - `:269` : intensité du canal = `ovs / (Vdd − Vtn)`.
  - `CmosModel.java:61` (PC et Android) et `html:184` : si les deux transistors sont bloqués, Vout = Vdd/2, valeur arbitraire puisque la sortie est flottante.
- **Mesuré (Playwright) :**

  | Paramètre | Résultat |
  | --- | --- |
  | Vdd = 0 | Courbes vides. Les deux canaux et les 5 points de jauge sont dessinés **pleins** alors que les deux transistors sont « Bloqué ». Capture `web_vdd0.png` |
  | Vdd = 50 V | Accepté (Vout = 49,97 V) |
  | λ = 5 | Accepté (Id = 834,8 µA) |
  | kn = 0 | Accepté |
  | Vtn = Vtp = 2 V | Accepté. Zone morte de 1,3 à 2,0 V où Vout = 1,65 V |
  | Vth = 0 | À Vin = 1,65 V, l'écran affiche NMOS « Saturé » et PMOS « Linéaire » pour un cas symétrique (frontière de régime à 1e-15 près) |

  Le PC limite Vth à 1,5 V, donc ces cas ne sont pas accessibles depuis son interface.
- **Correctif :** reprendre les bornes du PC (Vth de 0,2 à 1,5 V et < Vdd/2, k de 20 à 1000 µA/V², Vdd de 1 à 5 V, λ de 0 à 0,2) et afficher un message si une valeur est refusée.

### NEW-11 – Mineure – Web : libellés des paramètres cassés sur trois lignes

- **Où :** `CMOS_Inverter_App.html:54`. `.params label{display:grid}` place chaque nœud (texte, `<sub>`) sur sa propre ligne, d'où « V / TN / (V) » et « k / n / (µA/V²) ».
- **Preuve :** capture `web_vdd0.png`.
- **Correctif :** entourer le texte du libellé d'un `<span>`.

### NEW-12 – Moyenne (revue du code, non vérifiable sans carte) – Web : la déconnexion Web Serial laisse probablement le port ouvert

- **Où :** `CMOS_Inverter_App.html:346,351`. `port.close()` est appelé sans attendre la fin du `pipeTo`, et le flux lisible est encore verrouillé. L'erreur est avalée par `catch(e){}`, puis `port = null` est exécuté.
- **Conséquence attendue :** la reconnexion échoue avec « port already open ».
- **Correctif :**

  ```js
  const closed = port.readable.pipeTo(dec.writable);
  // à la déconnexion :
  await reader.cancel(); await closed.catch(() => {}); await port.close();
  ```

### NEW-13 – Moyenne – Web : en retard sur le PC v0.3, et sorties différentes du PC

Vérifié : les porteurs sont immobiles quand Id = 0. L'image de la coupe est identique après 0,5 s à 0 V et à 3,3 V, et différente à 1,65 V.

Écarts relevés :
- pas de pincement ni d'amincissement du canal (`html:270`, capture `web_coupe_1V70.png`) ;
- pas de mode charge/décharge ni de tracé en direct ;
- graduations non rondes : 0,7 / 1,3 / 2,0 / 2,6 V et 22 / 45 / 67 / 90 / 112 µA (`html:230-232`) ;
- curseur au pas de 10 mV (le PC est au mV) ;
- une mesure de Vout reçue de la carte n'est pas affichée dans « Vout » (le PC l'affiche) : `CMOS,1000,1200` donne Vout = 3,27 V sur le web et 1,20 V sur le PC ;
- CSV : régimes écrits `off` / `lin` / `sat` au lieu de `Bloqué` / `Linéaire` / `Saturé` ; horodatage ISO en UTC (`…T08:39:42.325Z`) au lieu de l'heure locale sans date sur le PC ; 295 cellules avec plus de 10 décimales ;
- page intitulée « CMOS Inverter – Application PC » ;
- porteurs dessinés sur les étiquettes n+/p+ (ANO-13).

Aucune erreur dans la console JavaScript pendant toute la session.

**Correctif :** mettre les sorties en commun (même format CSV, mêmes libellés) et reporter les corrections du 30/11.

### NEW-14 – Moyenne (revue du code) – Android : robustesse de la liaison BLE

Les cinq points ci-dessous viennent de la lecture du code.

1. **Double appui sur « Connecter » pendant la recherche** (`BleClient.java:53-66,84`) : aucune garde sur `scanning`. Le second `startScan` provoque `onScanFailed(SCAN_FAILED_ALREADY_STARTED)`, qui met `scanning = false`. La première recherche n'est alors **jamais arrêtée** (le délai de 10 s ne fait plus rien) et ses résultats sont ignorés.
2. **Échec de la découverte des services** (`BleClient.java:100-102`) : le statut `st` n'est pas testé. Si le service est absent, la connexion GATT reste ouverte et n'est jamais fermée. La connexion suivante écrase `gatt`, d'où une fuite, et la carte peut rester attachée à un client mort.
3. **Écritures GATT non vérifiées** (`BleClient.java:110,147,157`) : Android n'accepte qu'une opération GATT à la fois. Une commande envoyée pendant l'écriture du CCCD, juste après « Connectée », ou deux appuis rapprochés sont **perdus sans message**. Il faut une file d'attente vidée dans `onCharacteristicWrite` et `onDescriptorWrite`.
4. **Accès concurrents** : `gatt`, `commandChar` et `scanning` sont modifiés dans le fil Binder et lus dans le fil principal, sans `volatile` ni synchronisation.
5. **API 24 à 30** : la localisation doit être activée pour recevoir des résultats de recherche. Ce n'est pas vérifié, et l'utilisateur voit « Carte introuvable », un message trompeur.

Le manifeste est correct pour l'API 31 et plus (`BLUETOOTH_SCAN` avec `neverForLocation`, `BLUETOOTH_CONNECT`, `ACCESS_FINE_LOCATION` limité à l'API 30), et la permission est demandée au bon moment.

### NEW-15 – Mineure (revue du code) – Android : cycle de vie

- Le balayage continue en arrière-plan : il n'y a ni `onPause` ni `onStop` (`MainActivity.java:114-126,188`).
- Il n'y a pas d'`onSaveInstanceState`. Le blocage en portrait évite seulement la rotation. Un changement de thème sombre, de taille de police, de langue ou le mode multi-fenêtre recrée l'activité : Vin revient à 0 et la liaison BLE est coupée par `onDestroy`. Les rappels BLE suivants arrivent ensuite sur une activité détruite.
- **Correctif :** arrêter le balayage dans `onPause`, sauvegarder Vin, le mode et l'état du tracé dans `onSaveInstanceState`, et déclarer `configChanges="uiMode|fontScale|screenSize|smallestScreenSize|screenLayout"` ou déplacer `BleClient` dans un `ViewModel` ou un service.

### NEW-16 – Mineure – PC : une perte de liaison et un balayage commandé à la carte ne sont pas signalés clairement

- Débranchement simulé (fermeture du pseudo-terminal) : l'application se déconnecte correctement, mais l'information n'apparaît que dans le journal (« Erreur : Input/output error », « Déconnecté »), invisible à 1366×768. C'est le même problème qu'ANO-11.
- En mode carte, « Balayage auto » envoie `SET,SWEEP`, mais son libellé ne change jamais et il ne permet pas d'arrêter le balayage (`MainApp.java:129`). Pour l'arrêter, il faut passer par le curseur ou le bouton « Niveau ». Le comportement est le même sur Android (`MainActivity.java:75-78`).

### NEW-17 – Mineure – Calculs répétés et listes sans limite

**Calculs :**
- PC : `CutPanel.iRef()` recalcule VM toutes les 30 ms (`MainApp.java:433`), et le dessin de la courbe statique refait 201 résolutions à chaque affichage. Coût mesuré : 0,45 ms par dessin, négligeable sur PC.
- Android : `InverterView.onDraw` recalcule VM (50 résolutions) **à chaque image**, soit 60 fois par seconde, et redessine en continu (`InverterView.java:47,56`). `CurveView` refait 161 résolutions à chaque dessin. Cela consomme de la batterie inutilement.
- **Correctif :** mettre en cache VM et la courbe, et les recalculer seulement quand un paramètre change.

**Mémoire :**
- PC : la liste `recording` et le journal `JTextArea` grossissent sans limite (`MainApp.java:53,159,296`). Le web plafonne son journal à 8000 caractères, mais pas `rec` (`html:201`).
- Mesuré : `vtrace` est bien bornée à 166 entrées après 20 000 appels, et `trace` à 180 points.
- À 10 Hz, l'enregistrement gagne 36 000 lignes par heure : c'est acceptable pour une démonstration, mais un plafond reste conseillé.

### Remarques sans gravité

- Langue de l'interface : français, avec des titres en anglais (« CMOS Inverter Simulator & Scale Model – Application PC »). L'exigence 13 demande une documentation en anglais, pas l'interface ; à trancher avec le client.
- Valeurs magiques : vitesse de balayage Vdd/150 (PC, web) contre Vdd/120 (Android), seuil d'envoi de `SET,V` à 25 mV (`MainApp.java:121`), seuil `1e-4` / `1e-3` de mise à l'arrêt des porteurs, géométrie 1000×300 codée en dur. Les trois coupes (PC, Android, web) dupliquent le même code de dessin, ce qui explique ANO-06, NEW-13 et le défaut ANO-13 commun.
- Exceptions ignorées sans trace : `MainApp.java:82` (look and feel), `SerialLink.java:69`, `html:346` (`catch(e){}`).
- Le minuteur d'animation (`MainApp.java:140`) n'est jamais arrêté. C'est sans conséquence avec `EXIT_ON_CLOSE`.

---

## (c) Physique : comparaison PC / Android / web

**Méthode :**
- PC et Android : `CmosModel` chargé par réflexion.
- Web : bloc JavaScript du modèle extrait du HTML et exécuté dans node, puis contrôle par l'interface avec Playwright.
- Le **résidu de Kirchhoff** |In − Ip| est recalculé indépendamment avec les équations du PROTOCOLE §4.

Tableau complet : `out_full/physique.md`.

### Tableau PC-01 (Vdd = 3,3 V, Vth = 0,7 V, kn = kp = 200 µA/V², λ = 0,05 V⁻¹)

Les trois modèles donnent les **mêmes valeurs, au bit près** (écart max = 0).

| Vin (V) | Vout att. | Vout mesuré | Id att. (µA) | Id mesuré (µA) | NMOS / PMOS | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| 0,00 | 3,30 | 3,3000 | 0,0 | 0,000 | Bloqué / Linéaire | OK |
| 0,50 | 3,30 | 3,3000 | 0,0 | 0,000 | Bloqué / Linéaire | OK |
| 1,00 | 3,27 | 3,2670 | 10,5 | 10,470 | Saturé / Linéaire | OK |
| 1,30 | 3,13 | 3,1301 | 41,6 | 41,634 | Saturé / Linéaire | OK |
| 1,50 | 2,90 | 2,9011 | 73,3 | 73,283 | Saturé / Linéaire | OK |
| 1,65 | 1,65 | 1,6500 | 97,7 | 97,696 | Saturé / Saturé | OK |
| 1,80 | 0,40 | 0,3989 | 73,3 | 73,283 | Linéaire / Saturé | OK |
| 2,00 | 0,17 | 0,1699 | 41,6 | 41,634 | Linéaire / Saturé | OK |
| 2,30 | 0,03 | 0,0330 | 10,5 | 10,470 | Linéaire / Saturé | OK |
| 3,30 | 0,00 | 0,0000 | 0,0 | 0,000 | Linéaire / Bloqué | OK |

Par l'interface web, 10 valeurs sur 10 sont conformes. Pour Vin = 1,646 V, Vout vaut 1,8323 V et Id 97,690 µA, ce qui explique le « 1,83 V » de Louis (AM-01).

### VM, symétrie, Vth = 1 V

| Cas | Attendu | PC | Android | Web |
| --- | --- | --- | --- | --- |
| VM, valeurs par défaut | 1,65 | 1,6500 | 1,6500 | 1,6500 |
| VM, kp = 80 | 1,44 | 1,4405 | 1,4405 | 1,4405 |
| VM, kn = 80 | 1,86 | 1,8595 | 1,8595 | 1,8595 |
| Vth = 1,0 : VM | 1,65 | 1,6500 | 1,6500 | 1,6500 |
| Vth = 1,0 : Id(0,90 / 0,99 / 1,00 V) | 0 / 0 / 0 | 0 / 0 / 0 | identique | identique |
| Vth = 1,0 : Id(1,65 V) | 45,7 µA | 45,736 | 45,736 | 45,736 |
| Symétrie Id(1,65 ± d), d = 0,05 à 0,65 | égalité | ΔId ≤ 7e-20 A, ΣVout − Vdd ≤ 4,4e-16 V | identique | identique |

Pour vérification, les formules sans modulation de longueur de canal (λ = 0) donnent VM = 1,436 V pour kp = 80 et 1,864 V pour kn = 80, cohérents avec les valeurs calculées.

### Temps de propagation (application PC, `tick()` appelé 400 fois)

La référence est une intégration RK4 indépendante, au pas de 1 fs.

| Cas | Attendu | Application (décharge / charge) | Référence RK4 | Écart |
| --- | --- | --- | --- | --- |
| Défaut | 0,224 / 0,224 ns | 0,2236 / 0,2236 | 0,2235 | 0,01 % |
| kp = 80 | 0,224 / 0,559 | 0,2238 / 0,5589 | 0,2235 / 0,5588 | 0,10 % / 0,01 % |
| C_L = 200 fF | 0,447 / 0,447 | 0,4471 / 0,4471 | 0,4471 | 0,01 % |
| kn = 80 | 0,559 / 0,224 | 0,5589 / 0,2238 | 0,5588 / 0,2235 | 0,01 % / 0,10 % |

### Cas limites et convergence (même résultat sur les trois modèles)

| Cas | Résultat | Commentaire |
| --- | --- | --- |
| Vin exactement égal à Vth (0,700 V) | Id = 0, NMOS Bloqué | Correct ; à 0,71 V, Id = 0,012 µA |
| Vth = Vdd/2 (1,65 V) ou 2,0 V | Vout = Vdd/2 = 1,65 V, les deux transistors Bloqué, VM = 1,65 V | Sortie flottante, Vout arbitraire, zone morte (NEW-10). Inaccessible sur le PC (Vth ≤ 1,5 V) |
| Vth = 0 | VM = 1,65 V, Id(1,65 V) = 294,7 µA, régimes affichés Saturé / Linéaire | Frontière de régime à 1e-15 près (cosmétique) |
| kn = 1e-15 ou kn = 0 | Vout = 3,3 V, VM = 2,60 V (= Vdd − Vtp) | Limite correcte, aucun NaN |
| kp = 1e-15 | Vout = 0 V | Correct |
| λ = 0 | Vout(1,65 V) = 2,35 V (milieu du plateau), Id = 90,25 µA | Indéterminé en λ = 0 ; la bissection rend le milieu de l'intervalle. Acceptable |
| Vin = −1 / 5 / +∞ | Borné à 0 / 3,3 / 3,3 V | Correct |
| **Vin = NaN** | Vin = NaN, Id = NaN, régimes **Saturé / Saturé**, Vout = 3,3 V | Défaut NEW-03 (PC et Android ; le web refuse NaN) |
| Monotonie, pas de 1 mV de 0 à Vdd | aucune remontée (hausse max = 0) ; plus grand saut 0,046 V/mV à 1,651 V (gain ≈ −46) | Correct |
| Convergence de la bissection (60 itérations) | résidu relatif max 6,2e-10 (valeurs par défaut), 2,5e-10 (kp = 80), 4,9e-5 avec kn = 1e-15 (courants de 1e-20 A) | Correct |

### `parse()` (PC et Android, même comportement)

| Ligne | Résultat |
| --- | --- |
| `CMOS,abc`, `CMOS,`, ligne vide, `CMOS,0x10`, `cmos,1650`, `CMOS,1650,abc` | `null` (refusé), sans problème |
| `CMOS,16` | 0,016 V (ligne tronquée acceptée comme 16 mV) |
| `CMOS,1650,` | Accepté, Vout = NaN, sans problème |
| **`CMOS,,,`** | **`ArrayIndexOutOfBoundsException`** (NEW-02) |
| **`CMOS,NaN`**, **`CMOS,Infinity`**, **`CMOS,1e400`**, `CMOS,1650d`, **`CMOS,-500,99999`** | Acceptés sans validation (NEW-03) |

Une ligne reçue en deux morceaux (`CMOS,` puis `800\n`) est correctement reconstituée par `SerialLink`, et après une rafale de 50 lignes, la dernière valeur (2,94 V) est bien affichée. La perte éventuelle de lignes intermédiaires n’a pas été mesurée.

---

## (d) Captures (`captures/`)

| Fichier | Contenu |
| --- | --- |
| `layout_1366x768.png`, `layout_1024x768.png`, `layout_800x600.png` | ANO-03, ANO-05 et ANO-12 : fenêtre forcée à 1260 ou 1366 × 800 sur un écran de 768 px, bas coupé |
| `layout_ecran1080_fenetre1920x1080.png`, `layout_ecran1080_fenetre1366x800.png` | Même interface sur un écran 1080p |
| `ANO04_courbe_theorie.png` | Graduations « 3,5 » et « 125 » sur les titres d'axe |
| `ANO13_coupe_1V65.png`, `ANO13_zoom_nmos.png` | Porteurs sur les étiquettes n+/p+ |
| `ANO02_jauge_charge_600s.png`, `ANO02_jauge_decharge_600s.png` | Jauge C_L après 600 s simulées à l'écran |
| `transient_ecran.png`, `transient_courbe_*.png`, `transient_coupe_*.png` | Mode charge/décharge (ANO-07 tronqué, NEW-07 axe à 22 ns, tp périmé) |
| `ANO11_export_echoue.png` | Export échoué sans boîte de dialogue |
| `NaN_vin.png` | NEW-03 : « Vin = NaN V », deux transistors « Saturé » |
| `serial_apres_lignes_malformees.png`, `serial_apres_debranchement.png` | Liaison série simulée |
| `layout_1366x768_vin1646.png` | AM-01 |
| `web_1366x768.png`, `web_1024x768.png`, `web_mobile_390x844.png`, `web_sombre.png` | Simulateur web |
| `web_vdd0.png`, `web_vth2.png` | NEW-10 et NEW-11 |
| `web_coupe_1V70.png` | NEW-13 : canal uniforme, pas de pincement |
| `web_apres_lignes.png` | Lignes série simulées sur le web |

## Bancs de test (`harness/`)

`run_all.sh <apps> [sortie] [écran]` lance toute la campagne. Le dossier des sources est un paramètre, donc on peut relancer sur une autre version. Mode d'emploi : `harness/README.md`.

Composants :
- `ModelCheck.java`, `web_model.js`, `cases.txt`, `compare.py` : modèle physique, PC-01, VM, symétrie et cas limites. Le code de sortie vaut 1 en cas de régression.
- `GuiTest.java` : application Swing pilotée par réflexion et par `java.awt.Robot`.
- `fake_board.py` : carte série simulée sur un pseudo-terminal.
- `web_ui_test.py` : simulateur web avec Playwright et Chrome.
