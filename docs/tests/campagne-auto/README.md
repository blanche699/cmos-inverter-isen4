# Campagne de tests automatique des applications (14/12/2026, KAN-84)

Complète le rapport de tests v0.3 de Louis (KAN-78). Applications PC, Android et web passées en **v0.4** : les 15 anomalies et l'amélioration AM-01 du rapport v0.3 sont traitées, ainsi que 17 défauts trouvés par cette campagne. Détail des corrections : `apps/pc/LISEZMOI_CORRECTIONS.md`.

| Fichier | Contenu |
| --- | --- |
| `01_Campagne_auto_v0.3_2026-12-14.md` | Campagne sur la v0.3 : état de chaque anomalie de Louis + 17 nouveaux défauts (NEW-01 à NEW-17) |
| `02_Retest_v0.4_2026-12-14.md` | Re-test de la v0.4, tableaux avant / après |
| `03_Physique_v0.4_final.md` | Comparaison du modèle PC / Android / web sur la version finale |

| Test de validation | v0.3 (Louis, build du 30/11) | v0.4 (campagne automatique) |
| --- | --- | --- |
| PC-01 (non-régression) | OK | OK, 10/10 sur PC, Android et web |
| PC-11 balayage auto | KO | OK |
| PC-12 curseur pendant le balayage | Bloqué | OK |
| PC-21 jauge C_L « stable » | Partiel | OK (« stable » après ~5 s dans les deux sens) |
| PC-22 à PC-24 CSV | OK (ANO-08/09) | OK, décimales fixes, courants en µA |
| PC-26 redimensionnement | Partiel | OK en 1366 × 768, 1024 × 768 et 1000 × 680 |
| PC-28 inspection visuelle | Partiel | OK |
| AND-10, AND-11 | KO | OK à la lecture du code — **à rejouer dans Android Studio** |

> **À rejouer par Louis sur le matériel :** PC-11, PC-12, PC-21, PC-26, PC-28 sous Windows ; PC-22 à PC-24 (nouvelles colonnes `id_uA`, `i_NMOS_uA`, `i_PMOS_uA`) ; toute la campagne AND dans Android Studio (build Gradle, BLE avec la WB55) ; affichage sur le vidéoprojecteur de la soutenance.

Limites : campagne faite sous Linux (Xvfb, Chrome sans interface, carte simulée sur un port série virtuel). Windows, le téléphone et la vraie carte n'ont pas pu être testés. Les bancs de test sont dans `tools/tests-applis/` (`./run_all.sh ../../apps sortie 1366x768`).
