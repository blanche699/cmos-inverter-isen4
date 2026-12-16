# -*- coding: utf-8 -*-
"""Contenu des reportings hebdomadaires S49 à S51 (reconstitués le 16/12/2026
à partir de Jira, projet KAN, et de l'historique GitHub).

Pour une nouvelle semaine : copier un bloc, changer les textes, relancer
    python3 tools/reportings/gen_reportings.py
"""
from datetime import date

GENERATED_ON = "16/12/2026"

# Couleurs par personne dans le diagramme Jira
OWNERS = {"donald": "Donald", "yahn": "Yahn", "adel": "Adel", "louis": "Louis", "equipe": "Équipe", "client": "Client"}

WEEKS = [
    dict(
        num=49,
        slide_done=[
            "Maquette v1 imprimée au fablab le 03/12 (KAN-30)",
            "Documents v0.1 rédigés : charte, exigences, WBS, RACI",
            "Retour du prof du 26/11 transformé en tâches Jira",
        ],
        slide_ongoing=["Maquette (Yahn, KAN-30)", "Firmware Bluetooth WB55 (Adel, KAN-71)", "Courbes sur PC (Donald, KAN-45)", "Recueil des exigences (KAN-12)"],
        start=date(2026, 11, 30), end=date(2026, 12, 6),
        report_date="04/12/2026",
        team="Donald (chef de projet), Yahn (3D), Adel (électronique), Louis (revue et tests)",
        headline="La maquette v1 est imprimée au fablab (03/12) : la forme est validée, une v2 plus grande est prévue pour loger les LED.",
        done=[
            "Maquette v1 imprimée au fablab le 03/12 (environ 79 × 114 × 102 mm), photos et vidéo (Yahn, KAN-30)",
            "Documents de gestion de projet v0.1 rédigés : charte, exigences, WBS, RACI (FR et EN)",
            "Réunion de suivi du projet, prof présent",
            "Retour du prof du 26/11 sur le simulateur transformé en tâches : courant seulement dans la zone de transition, largeur W, mode dynamique",
        ],
        ongoing=[
            "Impression et finition de la maquette (Yahn, KAN-30)",
            "Firmware Bluetooth de la NUCLEO-WB55RG (Adel, KAN-71)",
            "Courbes en temps réel sur PC (Donald, KAN-45)",
            "Recueil des exigences, chacun sur sa partie (KAN-12)",
        ],
        planned=[
            "Mettre les documents, les applications et la maquette v1 sur GitHub (KAN-10)",
            "Documents v0.2 : charte, exigences, WBS, RACI, risques, Gantt (KAN-11 à KAN-16)",
            "Corriger l'animation selon le retour du prof (KAN-73)",
            "Préparer la première demande de matériel (KAN-25)",
        ],
        risks=[
            "Beaucoup de documents à finir avant la soutenance du 17/12",
            "Maquette v1 trop petite pour loger les LED",
            "Budget de 200 € et délais de livraison des composants",
        ],
        decisions=[
            "Prise : la maquette v1 sert à valider la forme ; une v2 plus grande sera dessinée (KAN-81)",
            "Prise : on garde l'animation des porteurs, mais la maquette fera exactement comme le simulateur",
            "En attente : choix définitif de la carte et de l'écran",
        ],
        alerts=[
            "Soutenance mi-parcours le 17/12 : plus que 2 semaines",
        ],
        milestones=[  # (libellé, % semaine, % semaine précédente)
            ("Project Charter (v0.1 rédigée)", 0.9, 0.8),
            ("Recueil des exigences (v0.1 rédigé)", 0.8, 0.6),
            ("Maquette 3D (v1 imprimée le 03/12)", 0.6, 0.5),
        ],
        gantt=[  # (libellé, propriétaire, début, fin) ; début == fin -> jalon
            ("KAN-30 Impression 3D", "yahn", date(2026, 11, 30), date(2026, 12, 9)),
            ("KAN-71 Firmware BLE", "adel", date(2026, 11, 30), date(2026, 12, 18)),
            ("KAN-11/12 Charte, exigences", "donald", date(2026, 11, 30), date(2026, 12, 8)),
            ("KAN-13/14 WBS, RACI", "donald", date(2026, 12, 1), date(2026, 12, 8)),
            ("KAN-15/16 Risques, Gantt", "equipe", date(2026, 12, 3), date(2026, 12, 9)),
            ("KAN-25 Demande de matériel", "adel", date(2026, 12, 7), date(2026, 12, 18)),
            ("KAN-17 Support soutenance", "donald", date(2026, 12, 7), date(2026, 12, 16)),
            ("KAN-18 Soutenance mi-parcours", "equipe", date(2026, 12, 17), date(2026, 12, 17)),
        ],
        status="green", trend="green",
    ),
    dict(
        num=50,
        slide_done=[
            "Dépôt GitHub public (08/12) et relié à Jira (09/12)",
            "Documents v0.2 EN et FR : charte, exigences, WBS, RACI, risques, Gantt",
            "Support de soutenance v1.1 (09/12)",
            "Animation corrigée (KAN-73), applications v0.3",
            "Rapport de tests v0.3 de Louis (10/12) : 15 anomalies",
            "Commande n°1 passée le 11/12 (134,24 € HT)",
        ],
        slide_ongoing=["Firmware Bluetooth (Adel, KAN-71)", "Maquette v2 (Yahn, KAN-81)"],
        start=date(2026, 12, 7), end=date(2026, 12, 13),
        report_date="11/12/2026",
        team="Donald (chef de projet), Yahn (3D), Adel (électronique), Louis (revue et tests)",
        headline="Tous les livrables de gestion de projet sont en v0.2, le dépôt GitHub est public et relié à Jira, et la commande n°1 est passée (11/12).",
        done=[
            "Dépôt GitHub rempli (documents, applications, firmware, maquette v1), rendu public le 08/12 et relié à Jira le 09/12 (KAN-10)",
            "Documents v0.2 en anglais et en français : charte, exigences SMART, WBS, RACI, risques, Gantt et PERT ; Louis ajouté à l'équipe (09/12)",
            "Support de soutenance v1.1 en anglais et en français (09/12) ; réunion de suivi, prof présent",
            "Animation corrigée : le courant ne circule que dans la zone de transition (KAN-73), applications v0.3",
            "Rapport de tests v0.3 de Louis (10/12) : 28 tests PC, 11 tests Android, 15 anomalies",
            "Liste du matériel v0.7 (10/12), puis commande n°1 passée par M. Marietti le 11/12 (134,24 € HT)",
        ],
        ongoing=[
            "Firmware Bluetooth de la NUCLEO-WB55RG (Adel, KAN-71)",
            "Maquette v2 plus grande, avec la place pour les LED (Yahn, KAN-81)",
            "Preuves de pilotage pour la soutenance (Donald, KAN-79, en revue)",
            "Registre des composants (KAN-61)",
        ],
        planned=[
            "Corriger les anomalies du rapport de tests v0.3, puis re-tester (KAN-84)",
            "Support de soutenance v1.2 et répétition chronométrée (KAN-17)",
            "Mettre à jour la liste du matériel avec la commande n°1 (KAN-25, KAN-61)",
            "Faire relire les applications par le client (KAN-82, KAN-83)",
        ],
        risks=[
            "Livraison sous 2 semaines, fournisseur fermé du 25/12 au 03/01 : montage en janvier",
            "Composants encore à se procurer : bouton, CD4007UBE, SN74AHCT125N",
            "Présentation de 15 min en anglais à répéter",
        ],
        decisions=[
            "Prise : dépôt public, sans devis ni données fournisseur",
            "Prise (10/12) : potentiomètre à tourner, vrai CMOS CD4007UBE, ruban de 120 LED, secteur ou batterie",
            "Prise (10/12) : montage sur breadboard puis plaque soudée avant le PCB Altium",
            "En attente : écran de la maquette (proposé par M. Marietti)",
        ],
        alerts=[
            "En retard : simulations du TP S8 avec le prof (KAN-76, prévu le 12/12) et revues client des applications (KAN-82, KAN-83, prévues le 10/12)",
            "Soutenance mi-parcours le 17/12",
        ],
        milestones=[
            ("Project Charter (v0.2 en EN et FR)", 1.0, 0.9),
            ("Recueil des exigences (v0.2, exigences SMART)", 0.9, 0.8),
            ("Maquette 3D (v2 en cours)", 0.6, 0.6),
            ("Support de soutenance (v1.1)", 0.7, 0.2),
        ],
        gantt=[
            ("KAN-78 Rapport de tests", "louis", date(2026, 12, 8), date(2026, 12, 15)),
            ("KAN-71 Firmware BLE", "adel", date(2026, 12, 7), date(2026, 12, 18)),
            ("KAN-81 Maquette v2", "yahn", date(2026, 12, 9), date(2027, 1, 22)),
            ("KAN-25 Nomenclature, budget", "donald", date(2026, 12, 7), date(2026, 12, 18)),
            ("KAN-74 Largeur W", "adel", date(2026, 12, 8), date(2026, 12, 15)),
            ("KAN-17 Support soutenance", "donald", date(2026, 12, 7), date(2026, 12, 16)),
            ("KAN-24 Architecture", "adel", date(2026, 12, 14), date(2026, 12, 18)),
            ("KAN-18 Soutenance mi-parcours", "equipe", date(2026, 12, 17), date(2026, 12, 17)),
        ],
        status="green", trend="green",
    ),
    dict(
        num=51,
        slide_done=[
            "Écran ILI9341 fourni (14/12) : une seule carte, la WB55",
            "Applications v0.4 : anomalies corrigées, re-test (KAN-84)",
            "Pilote écran écrit, firmware reflashé et vérifié (15/12)",
            "Bluetooth visible après 60 s (KAN-71)",
            "Maquette v2 avec logements LED (Yahn, KAN-81)",
            "Soutenance v1.2 (15/12), Jira relié à Teams (16/12)",
        ],
        slide_ongoing=["Revue maquette v2 (KAN-81)", "Rapport de tests (Louis, KAN-78)"],
        start=date(2026, 12, 14), end=date(2026, 12, 20),
        report_date="16/12/2026",
        team="Donald (chef de projet), Yahn (3D), Adel (électronique), Louis (revue et tests)",
        headline="Une seule carte pilote désormais toute la maquette (WB55 + écran ILI9341), les applications sont en v0.4 et le support de soutenance est prêt (v1.2).",
        done=[
            "Écran TFT ILI9341 fourni par M. Marietti (14/12) : la STM32H750B-DK n'est plus utilisée ; liste du matériel v0.9",
            "Applications PC et Android v0.4 : anomalies du rapport v0.3 corrigées et re-test automatique (KAN-84, 14/12)",
            "Pilote de l'écran ILI9341 écrit ; firmware reflashé et vérifié avec l'application PC le 15/12",
            "Bluetooth : la carte reste visible après 60 s (KAN-71) ; réunion de suivi, prof présent",
            "Maquette v2 avec les logements du ruban LED (Yahn, KAN-81), pull request en revue",
            "Support de soutenance v1.2 en anglais et en français (15/12) ; Jira relié au canal Teams de l'équipe (16/12)",
        ],
        ongoing=[
            "Revue de la maquette v2 (KAN-81)",
            "Bluetooth à valider avec le téléphone (KAN-71)",
            "Rapport de tests et validation (Louis, KAN-78)",
            "Architecture statique et dynamique (KAN-24, prévue le 18/12)",
        ],
        planned=[
            "Répétition chronométrée de la soutenance (KAN-17)",
            "Soutenance mi-parcours le 17/12 (KAN-18)",
            "Tester l'écran ILI9341 une fois branché (KAN-44)",
            "Fusionner la maquette v2 sur GitHub et finir la nomenclature (KAN-25, 18/12)",
        ],
        risks=[
            "Commande livrée sous 2 semaines, fournisseur fermé du 25/12 au 03/01",
            "Composants encore à se procurer : bouton, CD4007UBE, SN74AHCT125N, condensateur 1000 µF, résistance 330 Ω",
            "Courant du ruban LED : jusqu'à 4,8 A, luminosité à limiter",
        ],
        decisions=[
            "Prise (14/12) : écran ILI9341 en SPI branché sur la WB55, une seule carte",
            "Prise (16/12) : tableau Jira en Kanban, sans sprints",
            "En attente : retours du client sur les applications (KAN-82, KAN-83)",
        ],
        alerts=[
            "En retard : largeur W dans le simulateur (KAN-74, prévue le 15/12) et simulations du TP S8 (KAN-76)",
            "Soutenance mi-parcours demain, le 17/12",
        ],
        milestones=[
            ("Recueil des exigences (clôturé dans Jira le 16/12)", 1.0, 0.9),
            ("Maquette 3D (v2 dessinée, en revue)", 0.7, 0.6),
            ("Support de soutenance (v1.2, répétition à faire)", 0.95, 0.7),
            ("Applications PC et Android (v0.4)", 0.7, 0.6),
        ],
        gantt=[
            ("KAN-17 Répétition soutenance", "donald", date(2026, 12, 14), date(2026, 12, 16)),
            ("KAN-18 Soutenance mi-parcours", "equipe", date(2026, 12, 17), date(2026, 12, 17)),
            ("KAN-24 Architecture", "adel", date(2026, 12, 14), date(2026, 12, 18)),
            ("KAN-25 Nomenclature, budget", "donald", date(2026, 12, 14), date(2026, 12, 18)),
            ("KAN-71 Firmware BLE", "adel", date(2026, 12, 14), date(2026, 12, 18)),
            ("KAN-81 Maquette v2", "yahn", date(2026, 12, 14), date(2027, 1, 22)),
            ("KAN-26 Schéma électrique", "adel", date(2027, 1, 4), date(2027, 1, 13)),
            ("KAN-25 Réception commande", "donald", date(2026, 12, 18), date(2027, 1, 8)),
        ],
        status="green", trend="green",
    ),
]

# ------------------------------------------------------------------
# Rubriques du modèle ISEN « 5.2 Project_Status_Reporting Template 1 »
# (Teams PROJET TECHNIQUE ISEN4 - 2026 2027) : un texte qui commence
# par « # » est un sous-titre de la case.
TEMPLATE = {
    49: dict(
        fait=["#Livrables :", "Maquette v1 imprimée au fablab le 03/12, photos et vidéo (KAN-30)",
              "Documents v0.1 : charte, exigences, WBS, RACI",
              "#Réunions :", "Réunion de suivi du projet, prof présent",
              "#Faits marquants :", "Retour du prof du 26/11 transformé en tâches Jira",
              "Décision : une maquette v2 plus grande pour loger les LED",
              "#Rencontres :", "Fablab : impression de la maquette v1"],
        afaire=["#RAF de la période écoulée :", "Recueil des exigences à finir (KAN-12)",
                "#RAF pour la période suivante :", "Documents v0.2 (KAN-11 à KAN-16)", "Dépôt GitHub complet (KAN-10)",
                "Corriger l'animation (KAN-73)", "Demande de matériel n°1 (KAN-25)"],
        risques=["#Apparus et parades :", "Maquette v1 trop petite pour les LED → v2 plus grande (KAN-81)",
                 "#Latents :", "Beaucoup de documents à finir avant le 17/12", "Budget de 200 € et délais de livraison",
                 "#Disparus :", "Dessin 3D à corriger avant impression (v1 imprimée)"],
        decisions=["#Prises :", "Maquette v2 plus grande (KAN-81)", "On garde les porteurs ; la maquette fera comme le simulateur",
                   "#En attente :", "Choix définitif de la carte et de l'écran"],
        alertes=["Soutenance mi-parcours le 17/12 : plus que 2 semaines"],
    ),
    50: dict(
        fait=["#Livrables :", "Documents v0.2 EN et FR : charte, exigences, WBS, RACI, risques, Gantt, PERT",
              "Support de soutenance v1.1 ; applications v0.3 (animation corrigée, KAN-73)",
              "Rapport de tests v0.3 de Louis (10/12) ; liste du matériel v0.7",
              "#Réunions :", "Réunion de suivi du projet, prof présent", "10/12 : choix du matériel arrêtés (liste v0.7)",
              "#Faits marquants :", "Dépôt GitHub public (08/12) et relié à Jira (09/12)",
              "Commande n°1 passée le 11/12 (134,24 € HT)",
              "#Rencontres :", "M. Marietti (client) : commande du matériel"],
        afaire=["#RAF de la période écoulée :", "Simulations du TP S8 avec le prof (KAN-76)",
                "Revues client des applications (KAN-82, KAN-83)",
                "#RAF pour la période suivante :", "Corriger les anomalies des tests (KAN-84)",
                "Soutenance v1.2 et répétition (KAN-17)", "Liste du matériel à jour (KAN-25, KAN-61)"],
        risques=["#Apparus et parades :", "Livraison sous 2 semaines et fournisseur fermé du 25/12 au 03/01 → montage en janvier, logiciel avancé d'ici là",
                 "#Latents :", "Composants à se procurer : bouton, CD4007UBE, SN74AHCT125N", "Présentation de 15 min en anglais",
                 "#Disparus :", "Dépassement du budget (commande à 134,24 € HT pour 200 €)"],
        decisions=["#Prises :", "Dépôt public, sans devis ni données fournisseur",
                   "Potentiomètre, vrai CD4007UBE, ruban 120 LED, secteur ou batterie (10/12)",
                   "Breadboard puis plaque soudée avant le PCB Altium (10/12)",
                   "#En attente :", "Écran de la maquette (proposé par M. Marietti)"],
        alertes=["En retard : KAN-76 (12/12), KAN-82 et KAN-83 (10/12)", "Soutenance mi-parcours le 17/12"],
    ),
    51: dict(
        fait=["#Livrables :", "Applications v0.4 + re-test automatique (KAN-84)",
              "Pilote de l'écran ILI9341 ; liste du matériel v0.9 et BOM v0.2",
              "Maquette v2 avec logements LED (KAN-81, en revue) ; soutenance v1.2",
              "#Réunions :", "Réunion de suivi du projet, prof présent", "Préparation de la soutenance du 17/12",
              "#Faits marquants :", "Une seule carte : WB55 + écran ILI9341 (14/12)",
              "Firmware reflashé et vérifié avec l'appli PC (15/12) ; Bluetooth visible après 60 s",
              "#Rencontres :", "M. Marietti (client) : écran ILI9341 fourni le 14/12"],
        afaire=["#RAF de la période écoulée :", "Largeur W dans le simulateur (KAN-74)", "Simulations du TP S8 (KAN-76)",
                "#RAF pour la période suivante :", "Répétition et soutenance du 17/12 (KAN-17, KAN-18)",
                "Tester l'écran branché (KAN-44)", "Architecture (KAN-24) et nomenclature (KAN-25) pour le 18/12"],
        risques=["#Apparus et parades :", "Ruban LED jusqu'à 4,8 A → luminosité limitée par le programme",
                 "#Latents :", "Livraison sous 2 semaines, fournisseur fermé du 25/12 au 03/01",
                 "Bouton, CD4007UBE, SN74AHCT125N, condensateur, résistance encore à se procurer",
                 "#Disparus :", "Choix de la carte et de l'écran (WB55 + ILI9341)"],
        decisions=["#Prises :", "Écran ILI9341 en SPI sur la WB55, une seule carte (14/12)", "Tableau Jira en Kanban, sans sprints (16/12)",
                   "#En attente :", "Retours du client sur les applications (KAN-82, KAN-83)"],
        alertes=["En retard : KAN-74 (15/12) et KAN-76", "Soutenance mi-parcours demain, le 17/12"],
    ),
}
