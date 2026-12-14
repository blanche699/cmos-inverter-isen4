# Bancs de test – simulateur d'inverseur CMOS (ISEN4)

Bancs de non-régression réutilisables. Le dossier des sources est **toujours un paramètre** :
on peut les relancer sur une autre version (par exemple `cmos-inverter-isen4/apps`)
sans rien modifier.

Le dossier `<apps>` doit contenir `pc/src/fr/isen/cmos/*.java`,
`android/app/src/main/java/fr/isen/cmos/CmosModel.java` et `web/CMOS_Inverter_App.html`.

## Prérequis

JDK 17 ou plus récent (`javac`, `java`), `node`, `python3` avec `playwright`
(`pip install playwright --break-system-packages`), et Google Chrome ou Chromium (le navigateur
du système suffit : `playwright install` n'est pas nécessaire). Il faut aussi `xvfb-run`.

## Lancer toute la campagne

```sh
./run_all.sh <apps> [dossier_sortie] [écran, 1366x768 par défaut]
# exemple
./run_all.sh baseline/apps ../out_full 1366x768
./run_all.sh baseline/apps ../out_1080 1920x1080   # même campagne sur un écran Full HD
```

Résultats écrits dans le dossier de sortie :

| Fichier | Contenu |
| --- | --- |
| `physique.md` | Tableau PC-01, VM, symétrie, comparaison croisée PC / Android / web, monotonie, convergence, `parse()` |
| `model_{pc,android,web}.json` | Valeurs brutes de chaque modèle pour chaque cas de `cases.txt` |
| `gui_results.txt` | Mesures sur l'application PC : balayage, charge et décharge, mise en page, CSV, liaison série, NaN |
| `web_results.txt` | Mesures sur le simulateur web : PC-01 via l'interface, porteurs, balayage, lignes série, paramètres, CSV, mise en page |
| `captures/*.png` | Captures d'écran (Xvfb et Chrome headless) |
| `csv_*.csv`, `web_*.csv` | Fichiers CSV exportés par les applications |

## Lancer un seul banc

| Script | Rôle |
| --- | --- |
| `run_model_tests.sh <apps> [sortie]` | Modèle seul (rapide, sans interface). Le code de sortie de `compare.py` vaut 1 si une valeur attendue est hors tolérance |
| `ModelCheck.java` | Charge `fr.isen.cmos.CmosModel` (PC ou Android) dans un chargeur isolé et l'appelle par réflexion |
| `web_model.js` | Extrait du HTML le bloc « Modèle physique » (entre les commentaires `/* ---------- Modèle physique` et `/* ---------- État`) et l'exécute dans node |
| `cases.txt` | Cas de test, au format `id \| paramètres \| type \| entrée`. Types : `solve`, `vm`, `monotonic`, `residual`, `parse`. On peut en ajouter |
| `compare.py <sortie>` | Fusionne les trois JSON et écrit `physique.md` |
| `GuiTest.java` | Pilote `MainApp` (Swing) par réflexion : clics, curseur à la souris (`java.awt.Robot`), cases à cocher, champs numériques, `tick()`, boîte d'enregistrement. Tests : `sweep transient layout csv serial serialclose nan misc` et `serialhangup` (raccrochage du terminal). Les boîtes modales (choix de l'export, erreurs, liaison perdue) sont reconnues et fermées automatiquement, et leur texte est écrit dans les résultats |
| `fake_board.py` | Carte STM32 simulée sur un pseudo-terminal Linux, pour tester `SerialLink` sans matériel |
| `web_ui_test.py <html> <sortie> [chrome]` | Banc Playwright du simulateur web |
| `RecG.java` | `Graphics2D` « enregistreur » (généré par `GenRecG.java.txt`) : relève le texte et la position en pixels de chaque `drawString`. Sert à mesurer les chevauchements de textes (ANO-04), à trouver les cadres des étiquettes n+/p+ (ANO-13) et à lire le libellé réellement dessiné de la jauge C_L (ANO-02), quelle que soit la version du code |
| `android_compile_check.sh <apps>` | Compile le Java Android avec des bouchons de l'API 34 (`android_stubs/`) et une classe `R` générée à partir du layout. Détecte les erreurs de syntaxe, de type et de symbole. **Ne remplace pas** une compilation Gradle avec le SDK |

Pour lancer un seul test de l'application PC :

```sh
B=$(mktemp -d); javac -encoding UTF-8 -d $B/pc <apps>/pc/src/fr/isen/cmos/*.java
javac -encoding UTF-8 -cp $B/pc -d $B/gh GuiTest.java RecG.java
xvfb-run -a -s "-screen 0 1366x768x24" java -Dstdout.encoding=UTF-8 -Duser.language=fr -Duser.country=FR \
   -cp $B/pc:$B/gh harness.GuiTest <sortie> <ce_dossier> sweep transient
```

## Limites

- `GuiTest` utilise les noms de champs de `MainApp` v0.3 (`vinSlider`, `sweepBtn`, `transientBox`,
  `state`, `tpNs`, `trace`, etc.). Si un champ est renommé, la mesure concernée affiche `N/A(nom)`
  ou lève une erreur dans ce test seulement : les autres tests continuent.
- Les polices Linux (DejaVu) ne sont pas les polices Windows. Les largeurs en pixels peuvent
  différer de quelques pour cent de celles mesurées sous Windows 11.
- Le banc série tourne sur un pseudo-terminal Linux. Les cas propres à Windows (commande
  `mode`, ANO-10) sont démontrés par décodage, pas exécutés.
- L'application Android ne peut pas être compilée ici (pas de SDK). Seul son `CmosModel` est
  testé ; le reste est revu à la lecture du code.
