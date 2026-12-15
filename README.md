# CMOS Inverter Simulator & Scale Model – ISEN4 2026-27

Maquette 3D pédagogique d'un **inverseur CMOS** (un transistor PMOS et un NMOS), animée par une carte STM32. Quand on fait varier la tension d'entrée Vin, la maquette montre ce qui se passe dans le silicium : formation du canal, déplacement des porteurs, régime de chaque transistor. La courbe Vout = f(Vin) s'affiche en même temps sur un écran, un PC et un téléphone.

| | |
| --- | --- |
| **Client** | Yannick Marietti (sujet « CMOS inverter simulator & scale model ») |
| **Suivi de projet** | Pierre-Alain Boscher · responsable d'option : Gilles Debeurme |
| **Équipe** | Donald Njapa (chef de projet) · Joseph Yahn Tientcheu Kemmaze (maquette 3D) · Adel Zoghbi (électronique et firmware) |
| **Suivi des tâches** | [Jira – projet KAN](https://donaldwesleynjapa.atlassian.net/jira/software/projects/KAN/boards) |

<p align="center">
  <img src="docs/images/2026-12-03_maquette_v1_dessus.jpg" alt="Maquette v1 imprimée en 3D" width="300">
  <img src="docs/images/2026-12-03_maquette_v1_et_blender.jpg" alt="Maquette v1 à côté du modèle Blender" width="300">
</p>
<p align="center"><em>Maquette v1 imprimée au fablab (03/12/2026) et son modèle Blender · <a href="docs/videos/2026-12-03_maquette_v1.mp4">vidéo (21 s)</a></em></p>

## Comment ça marche

```mermaid
flowchart LR
    T["Téléphone<br/>appli Android (Java)"] <-- "Bluetooth LE" --> W["NUCLEO-WB55RG<br/>dans la maquette"]
    P["PC<br/>appli Java"] <-- "USB (port COM)" --> W
    W -- "SPI" --> H["Écran TFT ILI9341<br/>fourni par M. Marietti"]
    W --> L["LED de la maquette"]
```

**C'est la carte WB55 qui fait le travail.** Toutes les 100 ms, elle :

1. choisit Vin (balayage automatique, potentiomètre, niveau haut ou bas) ;
2. calcule Vout avec le modèle du transistor (mode SIM, sans transistor) ou le mesure (mode MES) ;
3. envoie la ligne `CMOS,<vin_mV>,<vout_mV>` au téléphone, au PC et à l'écran en même temps.

Les trois affichages sont donc toujours synchronisés. Le détail des messages est dans [`docs/technique/PROTOCOLE.md`](docs/technique/PROTOCOLE.md).

## Contenu du dépôt

| Dossier | Contenu | Responsable |
| --- | --- | --- |
| [`apps/pc/`](apps/pc) | Application PC en Java Swing. `CmosInverterPC.jar` est prêt à lancer. | Donald |
| [`apps/android/`](apps/android) | Application Android en Java, avec Bluetooth (projet Android Studio) | Donald |
| [`apps/web/`](apps/web) | Simulateur dans le navigateur (HTML, Web Serial) | Donald |
| [`firmware/`](firmware) | Programmes C : WB55 (Bluetooth, mesures, LED, écran ILI9341), modèle commun, tests | Adel |
| [`hardware/`](hardware) | Registre des composants (choix et alternatives) | Adel |
| [`3d/`](3d) | Fichier Blender, script Python, pièces STL | Yahn |
| [`docs/gestion-projet/`](docs/gestion-projet) | Documents ISEN : charte, exigences, WBS, RACI, cahier des charges, achats (FR et EN) | Donald |
| [`docs/reportings/`](docs/reportings) | Reportings hebdomadaires | Donald |
| [`docs/technique/`](docs/technique) | Protocole, spécifications, tests et validation | Tous |
| [`docs/images/`](docs/images) | Photos et captures d'écran | Tous |

## Lancer les applications

**PC (Windows, Java 17 ou plus) :** double-cliquer sur `apps/pc/Lancer_CMOS_PC.bat`.
- Mode **Simulation** : fonctionne sans carte.
- Mode **Carte** : choisir le port COM du ST-LINK (par exemple COM6).

**Téléphone :** ouvrir `apps/android/` dans Android Studio, brancher le téléphone en mode développeur, puis cliquer sur *Run*. L'application se connecte à la carte **CMOS-WB55**.

**Carte WB55 :** double-cliquer sur `firmware/wb55/binaire/FLASHER_WB55.bat`. Le script programme la carte avec le programmeur inclus dans STM32CubeIDE.

## État au 15/12/2026

| Élément | État |
| --- | --- |
| Gestion de projet (charte, exigences, WBS, RACI, Gantt) | v0.1 dans `docs/`, suivi dans Jira |
| Maquette 3D | v1 imprimée début décembre (`3d/`), v2 plus grande à venir |
| Firmware WB55 | Nouvelle version flashée et vérifiée le 15/12 (port COM et application PC OK). Bluetooth : la carte reste désormais visible après 60 s (KAN-71), à valider avec le téléphone |
| Application PC | Testée avec la carte le 15/12 (courbe Vout = f(Vin) correcte) |
| Application Android | APK compilé automatiquement (release « apk-latest ») ; à tester en Bluetooth avec la carte |
| Écran ILI9341 (SPI) | Fourni par M. Marietti le 14/12 ; pilote écrit, compilé et flashé le 15/12 (`firmware/ecran/`) ; à tester quand l'écran sera branché (KAN-44) |
| Matériel | Commande n°1 passée le 11/12 par M. Marietti ; liste du matériel v0.9 dans `docs/gestion-projet/achats/` |

Le dépôt est public : le client et l'équipe pédagogique peuvent suivre l'avancement ici à tout moment. Avant de contribuer, lire **[CONTRIBUTING.md](CONTRIBUTING.md)** : il explique comment travailler à trois sans se marcher dessus.
