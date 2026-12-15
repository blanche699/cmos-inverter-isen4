# Tests et validation

Rapport tenu par **Louis DURAND** (tests et validation), relu par Donald NJAPA. Jira : **KAN-78**.

| Version | Date | Contenu |
| --- | --- | --- |
| [v0.3](21_EmbeddedSystems_CMOS_TestReport_v0.3.pdf) | 10/12/2026 | Campagne PC complète (28 tests) et campagne Android complète (11 tests), comparaison PC / Android, 15 anomalies + 1 amélioration |

## État au 10/12/2026

39 tests sur 75 exécutés : **32 OK, 3 KO, 3 partiels, 1 bloqué**.

| Campagne | Prévus | Exécutés | OK | KO | Partiel | Bloqué |
| --- | --- | --- | --- | --- | --- | --- |
| Application PC (PC) | 28 | 28 | 23 | 1 | 3 | 1 |
| Application Android (AND) | 11 | 11 | 9 | 2 | 0 | 0 |
| Modèle, firmware, BLE, électronique, maquette, intégration, recette, pédagogie, doc | 36 | 0 | – | – | – | – |

Anomalies de priorité 1 : **ANO-01** (balayage auto qui s'arrête après un pas), **ANO-06** (Android sans les corrections PC du 30/11), **ANO-12** (fenêtre trop haute pour un écran de 768 px).

Critères de validation : campagne PC validée quand PC-11, PC-12, PC-21, PC-26 et PC-28 passent au re-test ; campagne Android validée quand AND-10 et AND-11 passent. Après toute modification du code, PC-01 et AND-03 sont rejoués (non-régression).

## Questions ouvertes pour l'équipe

- ~~Carte définitive~~ : réglé le 14/12/2026, une seule carte, la NUCLEO-WB55RG, avec l'écran ILI9341 en SPI (la STM32H750B-DK n'est plus utilisée).
- Le convertisseur de niveau 3,3 V → 5 V est-il dans la nomenclature ? HW-03 ne peut pas passer sans lui.
