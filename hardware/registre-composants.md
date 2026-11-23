# Registre des composants (PROVISOIRE)

À mettre à jour à chaque changement (et le ticket Jira KAN-61). Les alternatives écartées sont gardées : elles servent à justifier les choix dans les documents finaux.

| Fonction | Choix actuel | Alternatives étudiées | Pourquoi ce choix | Statut |
| --- | --- | --- | --- | --- |
| Carte microcontrôleur | STM32H750B-DK (écran tactile 4,3") | NUCLEO (proposée par le sujet) ; B-U585I-IOT02A | Écran pour afficher Vout = f(Vin) sans PC | À valider avec Y. Marietti |
| LED canal et porteurs | Bande WS2812B (5 V, 1 fil) | SK6812 ; APA102 | Courante, peu chère, une seule broche | À confirmer |
| Commande de Vin | Potentiomètre linéaire 10 kΩ + bouton | Slider ; encodeur rotatif | Balayage 0 → Vdd demandé par le sujet | À confirmer |
| LED d'état | 1 LED RGB par transistor | 3 LED simples ; LED de la bande | Une couleur par régime | À confirmer |
| Alimentation LED | 5 V dédiée, à dimensionner | USB de la carte | Éviter les chutes de tension | À dimensionner |
| Structure | Impression 3D PLA (fablab) | Découpe laser | Fablab disponible, formation faite | En cours |
| Liaison PC | UART via ST-LINK | Bluetooth | Simple, sans matériel en plus | Provisoire |

## Journal des changements

| Date | Changement | Raison |
| --- | --- | --- |
| 23/11/2026 | Création du registre | Tous les choix sont provisoires |
