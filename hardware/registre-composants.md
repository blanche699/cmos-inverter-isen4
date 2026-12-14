# Registre des composants (PROVISOIRE)

À mettre à jour à chaque changement (et le ticket Jira KAN-61). Les alternatives écartées sont gardées : elles servent à justifier les choix dans les documents finaux.

| Fonction | Choix actuel | Alternatives étudiées | Pourquoi ce choix | Statut |
| --- | --- | --- | --- | --- |
| Carte de la maquette | NUCLEO-WB55RG | B-U585I-IOT02A (secours) ; NUCLEO-8L152R8 (écartée : STM8, pas de BLE) ; STM32H750B-DK seule | NUCLEO comme le demande le sujet, et la seule de nos cartes avec le Bluetooth LE intégré (téléphone) | Flashée et vérifiée le 25/11 |
| Écran | TFT ILI9341 (SPI, 240 × 320), fourni par M. Marietti, branché directement sur la WB55 | STM32H750B-DK (écran 4,3" relié en UART) ; OLED 0,96" ; PC seul | Annoncé par M. Marietti le 14/12 ; plus de 2ᵉ carte à programmer | Pilote à écrire (KAN-44) |
| LED canal et porteurs | Ruban 2 m, 120 LED adressables WS2812, 5 V (Go Tronic 03943) | SK6812 ; APA102 | Courante, peu chère, une seule broche | Commandé le 11/12 |
| Commande de Vin | Potentiomètre linéaire Piher 10 kΩ (Go Tronic 04506) + bouton B3F-4055 | Slider ; encodeur rotatif | Balayage 0 → Vdd demandé par le sujet | Potentiomètre commandé le 11/12 ; bouton à se procurer |
| LED d'état | LED RGB 5 mm RGB5-DIF, 1 par transistor (4 commandées, dont 2 de réserve) | 3 LED simples ; LED de la bande | Une couleur par régime | Commandées le 11/12 |
| Alimentation | Secteur : adaptateur 5 V 4 A M25E05 ; batterie : Nedis PBKPD20W125BK + cordon USB → jack 5,5 × 2,1 ; entrée jack femelle, porte-fusible PF5 + fusible temporisé 2 A | USB de la carte | Maquette autonome sur batterie et sur secteur ; fusible de protection | Commandée le 11/12 ; luminosité des LED à limiter (120 × 40 mA = 4,8 A max) |
| Structure | Impression 3D PLA (fablab) ; bobine PLA Basic 1,75 mm 1 kg commandée | Découpe laser | Fablab disponible, formation faite | v1 imprimée le 03/12 ; filament commandé le 11/12 |
| Vrai inverseur CMOS + adaptateur de niveau | CD4007UBE (Farnell 3120104) et SN74AHCT125N (3,3 V → 5 V), sur 2 supports tulipe DIL14 (Go Tronic 08172) | Simulation seule ; liaison directe 3,3 V | Mesurer un vrai inverseur ; signal fiable vers les LED en 5 V | Supports commandés le 11/12 ; circuits à se procurer |
| Liaison PC | USB : port COM du ST-LINK (115 200 bauds) | Clé USB STM32WB en pont Bluetooth | Java ne gère pas bien le Bluetooth LE sous Windows ; le câble USB est simple et fiable | Testée le 25/11 (COM6) |
| Liaison téléphone | Bluetooth LE (service ST P2P, nom CMOS-WB55) | Bluetooth classique (absent de la WB55) | Natif sur la WB55 et sur Android | À tester |

## Journal des changements

| Date | Changement | Raison |
| --- | --- | --- |
| 23/11/2026 | Création du registre | Tous les choix sont provisoires |
| 25/11/2026 | Carte de la maquette : NUCLEO-WB55RG ; H750B-DK gardée pour l'écran ; ajout de la liaison Bluetooth vers le téléphone | Demande d'applications PC et téléphone en Java avec Bluetooth ; la WB55 est la seule carte avec BLE et elle est conforme au sujet |
| 03/12/2026 | Structure : première version imprimée (maquette v1, environ 79 × 114 × 102 mm) | Valider la forme ; une v2 plus grande est prévue (KAN-81) |
| 10/12/2026 | Liste du matériel v0.7 : potentiomètre à tourner (au lieu de la glissière), vrai CMOS CD4007UBE, ruban 120 LED, fonctionnement sur secteur ou batterie, écran fourni par M. Marietti, assemblage sur breadboard puis plaque soudée avant le PCB Altium | Retirer le risque du PCB, mesurer un vrai inverseur, rester sous 200 € ; circuit de signatures en page 1 du document (KAN-25) |
| 14/12/2026 | Commande n°1 passée par M. Marietti (offre fournisseur du 11/12/2026, 11 lignes, 134,24 € HT, délai 2 semaines) : ruban WS2812, LED RGB ×4, potentiomètre, alimentation secteur 5 V 4 A + batterie USB + fusible 2 A, 2 supports DIL14, PLA. Restent à se procurer : bouton B3F-4055, CD4007UBE, SN74AHCT125N, condensateur 1000 µF, résistance 330 Ω, câblage | Composants commandés par le client ; détail dans `docs/gestion-projet/achats/21_EmbeddedSystems_CMOS_BOM_v0.2.xlsx` (onglet Suivi achats) |
| 14/12/2026 | Écran : TFT ILI9341 en SPI fourni par M. Marietti, à la place de la STM32H750B-DK | Choix du client ; une seule carte (WB55) pilote tout. Liste du matériel v0.9 |
