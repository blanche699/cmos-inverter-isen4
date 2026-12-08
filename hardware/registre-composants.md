# Registre des composants (PROVISOIRE)

À mettre à jour à chaque changement (et le ticket Jira KAN-61). Les alternatives écartées sont gardées : elles servent à justifier les choix dans les documents finaux.

| Fonction | Choix actuel | Alternatives étudiées | Pourquoi ce choix | Statut |
| --- | --- | --- | --- | --- |
| Carte de la maquette | NUCLEO-WB55RG | B-U585I-IOT02A (secours) ; NUCLEO-8L152R8 (écartée : STM8, pas de BLE) ; STM32H750B-DK seule | NUCLEO comme le demande le sujet, et la seule de nos cartes avec le Bluetooth LE intégré (téléphone) | Flashée et vérifiée le 25/11 |
| Écran | STM32H750B-DK (écran tactile 4,3"), reliée en UART à la WB55 | Écran SPI sur la WB55 ; PC seul | Afficher Vout = f(Vin) sur la maquette, sans PC | Code prêt, à intégrer |
| LED canal et porteurs | Bande WS2812B (5 V, 1 fil) | SK6812 ; APA102 | Courante, peu chère, une seule broche | À confirmer |
| Commande de Vin | Potentiomètre linéaire 10 kΩ + bouton | Slider ; encodeur rotatif | Balayage 0 → Vdd demandé par le sujet | À confirmer |
| LED d'état | 1 LED RGB par transistor | 3 LED simples ; LED de la bande | Une couleur par régime | À confirmer |
| Alimentation LED | 5 V dédiée, à dimensionner | USB de la carte | Éviter les chutes de tension | À dimensionner |
| Structure | Impression 3D PLA (fablab) | Découpe laser | Fablab disponible, formation faite | v1 imprimée le 03/12 |
| Liaison PC | USB : port COM du ST-LINK (115 200 bauds) | Clé USB STM32WB en pont Bluetooth | Java ne gère pas bien le Bluetooth LE sous Windows ; le câble USB est simple et fiable | Testée le 25/11 (COM6) |
| Liaison téléphone | Bluetooth LE (service ST P2P, nom CMOS-WB55) | Bluetooth classique (absent de la WB55) | Natif sur la WB55 et sur Android | À tester |

## Journal des changements

| Date | Changement | Raison |
| --- | --- | --- |
| 23/11/2026 | Création du registre | Tous les choix sont provisoires |
| 25/11/2026 | Carte de la maquette : NUCLEO-WB55RG ; H750B-DK gardée pour l'écran ; ajout de la liaison Bluetooth vers le téléphone | Demande d'applications PC et téléphone en Java avec Bluetooth ; la WB55 est la seule carte avec BLE et elle est conforme au sujet |
| 03/12/2026 | Structure : première version imprimée (maquette v1, environ 79 × 114 × 102 mm) | Valider la forme ; une v2 plus grande est prévue (KAN-81) |
