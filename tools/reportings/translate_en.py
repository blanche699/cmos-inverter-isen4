# -*- coding: utf-8 -*-
"""Traduit en anglais toutes les diapos du Project Status Reporting (S38 à S51).

Les livrables ISEN se rendent en anglais. gen_reportings.py produit le PowerPoint
avec le texte français ; ce script remplace chaque texte par sa traduction, refait
le PDF et les fiches isen-hebdo (une diapo par fichier).
Usage : python3 tools/reportings/translate_en.py   (après gen_reportings.py)
"""
import glob, os, re, subprocess, sys

sys.path.insert(0, os.path.dirname(__file__))
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
EN = os.path.join(ROOT, "docs", "gestion-projet", "en")
HEBDO = os.path.join(ROOT, "docs", "reportings", "isen-hebdo")

T = {
    "Réalisé :": "Done:",
    "Kick-off général des projets techniques (16/09)": "General kick-off of the technical projects (16/09)",
    "Kick-off de la spécialité et présentation du sujet par Y. Marietti": "Specialisation kick-off and presentation of the topic by Y. Marietti",
    "Constitution de l'équipe : Donald, Yahn, Adel": "Team formed: Donald, Yahn, Adel",
    "Désignation du chef de projet : Donald (KAN-54)": "Project manager appointed: Donald (KAN-54)",
    "En cours :": "In progress:",
    "Compréhension du sujet : maquette 3D d'un inverseur CMOS animée par une carte ST": "Understanding the topic: 3D scale model of a CMOS inverter driven by an ST board",
    "Principales réalisations  (Fait) ": "Main achievements (Done)",
    "Se documenter sur le sujet": "Research the topic",
    "Organiser le travail de l'équipe": "Organise the team's work",
    "Prochaines étapes (A Faire)": "Next steps (To do)",
    "Aucune": "None",
    "Prises :": "Taken:",
    "Donald désigné chef de projet": "Donald appointed project manager",
    "En attente :": "Pending:",
    "Décisions en attente / prises": "Pending / taken decisions",
    "STATUT  ": "STATUS ",
    "(ACTUEL)": "(CURRENT)",
    "TENDANCE ": "TREND ",
    "(A VENIR) ": "(UPCOMING)",
    "PROJET CMOS INVERTER": "CMOS INVERTER PROJECT",
    "Aucun point bloquant noté": "No blocking issue recorded",
    "Alertes": "Alerts",
    "Risques": "Risks",
    "À compléter par l'équipe (lectures, réunions, recherches)": "To be completed by the team (reading, meetings, research)",
    "À compléter": "To be completed",
    "Créer un outil de suivi des tâches (fait la semaine 42 avec Jira)": "Set up a task-tracking tool (done in week 42 with Jira)",
    "Fiche à compléter par l'équipe (pas de suivi écrit)": "Sheet to be completed by the team (no written tracking)",
    "Choix de l'outil de suivi des tâches": "Choice of the task-tracking tool",
    "Pas de suivi écrit des tâches à cette période": "No written task tracking during this period",
    "Création du tableau Jira et des premières tâches": "Jira board and first tasks created",
    "Réponse au mail de l'enseignant pour fixer le meeting (Yahn)": "Replied to the teacher's email to schedule the meeting (Yahn)",
    "Récupération du rapport du projet de l'année dernière (Yahn)": "Retrieved last year's project report (Yahn)",
    "Ressource trouvée : simulateur de logique CMOS de l'université du Mans": "Resource found: CMOS logic simulator from Le Mans University",
    "Recherches et documentation générale (Adel)": "General research and documentation (Adel)",
    "Recherche d'une application pédagogique utile du CMOS, à valider avec les enseignants (Adel)": "Looking for a useful teaching application of CMOS, to be validated with the teachers (Adel)",
    "Inscription au fablab (Donald et Yahn)": "Register at the fablab (Donald and Yahn)",
    "Décider : modéliser la maquette nous-mêmes ou partir d'un modèle existant": "Decide: model the scale model ourselves or start from an existing model",
    "Suivi des tâches dans Jira": "Task tracking in Jira",
    "Modéliser la maquette nous-mêmes ou reprendre un modèle existant": "Model the scale model ourselves or reuse an existing model",
    "Décision : copie agrandie du modèle Sketchfab « planar_Invertor », LED posées au-dessus sans trous (KAN-59)": "Decision: enlarged copy of the Sketchfab model \"planar_Invertor\", LEDs placed on top without holes (KAN-59)",
    "Dessin 3D de la maquette sous Blender, avec un script Python (Yahn)": "3D drawing of the scale model in Blender, with a Python script (Yahn)",
    "Carte retenue : STM32H750B-DK, pour son écran tactile 4,3\"": "Board chosen: STM32H750B-DK, for its 4.3\" touch screen",
    "Documentation du projet, de l'application et du programme (Adel)": "Documentation of the project, the application and the program (Adel)",
    "Formation à l'impression 3D au fablab": "3D printing training at the fablab",
    "Demander au responsable d'option une carte avec Bluetooth": "Ask the head of option for a board with Bluetooth",
    "Écarts au sujet (carte, position des LED) à justifier en recette": "Deviations from the topic (board, LED position) to be justified at the technical acceptance",
    "Copie agrandie du modèle Sketchfab, LED posées au-dessus sans trous": "Enlarged copy of the Sketchfab model, LEDs placed on top without holes",
    "Carte STM32H750B-DK (provisoire)": "STM32H750B-DK board (provisional)",
    "Validation de la carte par Y. Marietti": "Board to be validated by Y. Marietti",
    "Le sujet prévoit une carte NUCLEO et des LED sous la grille : ces deux écarts seront à justifier en recette": "The topic specifies a NUCLEO board and LEDs under the gate: both deviations must be justified at the technical acceptance",
    "Inscription et formation à l'impression 3D au fablab (Donald et Yahn, KAN-28)": "Registration and 3D printing training at the fablab (Donald and Yahn, KAN-28)",
    "Réception du mail de P-A Boscher (17/11) sur la soutenance mi-parcours": "Email from P-A Boscher (17/11) about the mid-term review received",
    "Corrections du dessin 3D suite aux remarques du fablab (Yahn, KAN-27)": "Corrections to the 3D drawing after the fablab's comments (Yahn, KAN-27)",
    "Documentation de l'application et du programme (Adel, KAN-21, KAN-58)": "Documentation of the application and the program (Adel, KAN-21, KAN-58)",
    "Point d'avancement envoyé à Louis Durant, en attente de retour (Donald, KAN-56)": "Progress update sent to Louis Durant, awaiting his reply (Donald, KAN-56)",
    "Savoir s'il faut ajouter notre responsable dans Jira (Donald, KAN-57)": "Find out whether our supervisor should be added to Jira (Donald, KAN-57)",
    "Réserver le créneau de soutenance avant le 01/12": "Book the mid-term review slot before 01/12",
    "Préparer les documents demandés pour la soutenance": "Prepare the documents required for the review",
    "Dessin 3D à corriger avant de lancer l'impression": "3D drawing to be corrected before printing",
    "Faut-il ajouter le responsable dans Jira ?": "Should the supervisor be added to Jira?",
    "Retour de Louis Durant": "Reply from Louis Durant",
    "Le dessin 3D doit être corrigé avant de lancer l'impression": "The 3D drawing must be corrected before printing",
    "Nouveau Jira : 6 lots de travail, toutes les tâches datées, 10 jalons, reprise des tâches MISSM": "New Jira: 6 work packages, all tasks dated, 10 milestones, MISSM tasks carried over",
    "Créneau de soutenance mi-parcours réservé (KAN-8)": "Mid-term review slot booked (KAN-8)",
    "Corrections du dessin 3D (Yahn)": "Corrections to the 3D drawing (Yahn)",
    "Documentation de l'application et du programme (Adel)": "Documentation of the application and the program (Adel)",
    "Recueil des exigences, chacun sur sa partie (KAN-12)": "Requirements gathering, each member on their own part (KAN-12)",
    "Mise en place des outils (Donald)": "Tool set-up (Donald)",
    "Inscrire le groupe dans la liste Excel des projets (KAN-7)": "Register the group in the projects Excel list (KAN-7)",
    "Atelier aspects financiers, vendredi 27/11 (toute l'équipe)": "Financial aspects workshop, Friday 27/11 (whole team)",
    "Inviter Yahn et Adel dans le nouveau Jira": "Invite Yahn and Adel to the new Jira",
    "Démarrer la Project Charter (KAN-11) et le recueil des exigences, en anglais": "Start the Project Charter (KAN-11) and the requirements, in English",
    "Soutenance mi-parcours le 17 ou 18/12 : Charter, exigences, risques, RACI, Gantt à finaliser": "Mid-term review on 17 or 18/12: Charter, requirements, risks, RACI, Gantt to finalise",
    "Nouveau Jira (projet KAN) et dépôt GitHub": "New Jira (KAN project) and GitHub repository",
    "Tous les composants sont provisoires (registre KAN-61)": "All components are provisional (register KAN-61)",
    "Validation de la carte STM32H750B-DK par Y. Marietti": "Validation of the STM32H750B-DK board by Y. Marietti",
    "Dessin 3D à corriger avant impression": "3D drawing to be corrected before printing",
    "Choix de la carte STM32H750B-DK à faire valider par Y. Marietti": "Choice of the STM32H750B-DK board to be validated by Y. Marietti",
    "Risques suivis : retard de l'impression 3D, budget de 200 €, présentations en anglais": "Risks tracked: 3D printing delay, €200 budget, presentations in English",
    "Livrables :": "Deliverables:",
    "Maquette v1 imprimée au fablab le 03/12, photos et vidéo (KAN-30)": "Scale model v1 printed at the fablab on 03/12, photos and video (KAN-30)",
    "Documents v0.1 : charte, exigences, WBS, RACI": "Documents v0.1: charter, requirements, WBS, RACI",
    "Réunions :": "Meetings:",
    "Réunion de suivi du projet, prof présent": "Project follow-up meeting, teacher present",
    "Faits marquants :": "Key facts:",
    "Retour du prof du 26/11 transformé en tâches Jira": "Teacher's feedback of 26/11 turned into Jira tasks",
    "Décision : une maquette v2 plus grande pour loger les LED": "Decision: a larger scale model v2 to fit the LEDs",
    "Rencontres :": "Encounters:",
    "Fablab : impression de la maquette v1": "Fablab: printing of scale model v1",
    "RAF de la période écoulée :": "Still to do from the past period:",
    "Recueil des exigences à finir (KAN-12)": "Requirements to be finished (KAN-12)",
    "RAF pour la période suivante :": "To do for the next period:",
    "Documents v0.2 (KAN-11 à KAN-16)": "Documents v0.2 (KAN-11 to KAN-16)",
    "Dépôt GitHub complet (KAN-10)": "Complete GitHub repository (KAN-10)",
    "Corriger l'animation (KAN-73)": "Fix the animation (KAN-73)",
    "Demande de matériel n°1 (KAN-25)": "Equipment request no. 1 (KAN-25)",
    "Soutenance mi-parcours le 17/12 : plus que 2 semaines": "Mid-term review on 17/12: only 2 weeks left",
    "Reconstitué le 16/12/2026 (Jira + GitHub)": "Reconstructed on 16/12/2026 (Jira + GitHub)",
    "Maquette v2 plus grande (KAN-81)": "Larger scale model v2 (KAN-81)",
    "On garde les porteurs ; la maquette fera comme le simulateur": "We keep the carriers; the scale model will behave like the simulator",
    "Choix définitif de la carte et de l'écran": "Final choice of the board and the screen",
    "Apparus et parades :": "Arisen and countermeasures:",
    "Maquette v1 trop petite pour les LED → v2 plus grande (KAN-81)": "Scale model v1 too small for the LEDs → larger v2 (KAN-81)",
    "Latents :": "Latent:",
    "Beaucoup de documents à finir avant le 17/12": "Many documents to finish before 17/12",
    "Budget de 200 € et délais de livraison": "€200 budget and delivery times",
    "Disparus :": "Gone:",
    "Dessin 3D à corriger avant impression (v1 imprimée)": "3D drawing to be corrected before printing (v1 printed)",
    "Documents v0.2 EN et FR : charte, exigences, WBS, RACI, risques, Gantt, PERT": "Documents v0.2: charter, requirements, WBS, RACI, risks, Gantt, PERT",
    "Support de soutenance v1.1 ; applications v0.3 (animation corrigée, KAN-73)": "Review slides v1.1; applications v0.3 (animation fixed, KAN-73)",
    "Rapport de tests v0.3 de Louis (10/12) ; liste du matériel v0.7": "Test report v0.3 by Louis (10/12); bill of materials v0.7",
    "10/12 : choix du matériel arrêtés (liste v0.7)": "10/12: hardware choices settled (list v0.7)",
    "Dépôt GitHub public (08/12) et relié à Jira (09/12)": "GitHub repository made public (08/12) and linked to Jira (09/12)",
    "Commande n°1 passée le 11/12 (134,24 € HT)": "Order no. 1 placed on 11/12 (€134.24 excl. VAT)",
    "M. Marietti (client) : commande du matériel": "Mr Marietti (client): hardware order",
    "Simulations du TP S8 avec le prof (KAN-76)": "S8 lab simulations with the teacher (KAN-76)",
    "Revues client des applications (KAN-82, KAN-83)": "Client reviews of the applications (KAN-82, KAN-83)",
    "Corriger les anomalies des tests (KAN-84)": "Fix the test anomalies (KAN-84)",
    "Soutenance v1.2 et répétition (KAN-17)": "Review slides v1.2 and rehearsal (KAN-17)",
    "Liste du matériel à jour (KAN-25, KAN-61)": "Bill of materials updated (KAN-25, KAN-61)",
    "En retard : KAN-76 (12/12), KAN-82 et KAN-83 (10/12)": "Late: KAN-76 (12/12), KAN-82 and KAN-83 (10/12)",
    "Soutenance mi-parcours le 17/12": "Mid-term review on 17/12",
    "Dépôt public, sans devis ni données fournisseur": "Public repository, without quotes or supplier data",
    "Potentiomètre, vrai CD4007UBE, ruban 120 LED, secteur ou batterie (10/12)": "Potentiometer, real CD4007UBE, 120-LED strip, mains or battery (10/12)",
    "Breadboard puis plaque soudée avant le PCB Altium (10/12)": "Breadboard, then soldered board, before the Altium PCB (10/12)",
    "Écran de la maquette (proposé par M. Marietti)": "Scale model screen (offered by Mr Marietti)",
    "Livraison sous 2 semaines et fournisseur fermé du 25/12 au 03/01 → montage en janvier, logiciel avancé d'ici là": "Delivery within 2 weeks, supplier closed 25/12 to 03/01 → assembly in January, software progressed meanwhile",
    "Composants à se procurer : bouton, CD4007UBE, SN74AHCT125N": "Components still to obtain: button, CD4007UBE, SN74AHCT125N",
    "Présentation de 15 min en anglais": "15-minute presentation in English",
    "Dépassement du budget (commande à 134,24 € HT pour 200 €)": "Budget overrun (order at €134.24 excl. VAT for €200)",
    "Applications v0.4 + re-test automatique (KAN-84)": "Applications v0.4 + automatic re-test (KAN-84)",
    "Pilote de l'écran ILI9341 ; liste du matériel v0.9 et BOM v0.2": "ILI9341 screen driver; bill of materials v0.9 and BOM v0.2",
    "Maquette v2 avec logements LED (KAN-81, en revue) ; soutenance v1.2": "Scale model v2 with LED pockets (KAN-81, in review); review slides v1.2",
    "Préparation de la soutenance du 17/12": "Preparation of the 17/12 review",
    "Une seule carte : WB55 + écran ILI9341 (14/12)": "A single board: WB55 + ILI9341 screen (14/12)",
    "Firmware reflashé et vérifié avec l'appli PC (15/12) ; Bluetooth visible après 60 s": "Firmware reflashed and checked with the PC app (15/12); Bluetooth visible after 60 s",
    "M. Marietti (client) : écran ILI9341 fourni le 14/12": "Mr Marietti (client): ILI9341 screen supplied on 14/12",
    "Largeur W dans le simulateur (KAN-74)": "Width W in the simulator (KAN-74)",
    "Simulations du TP S8 (KAN-76)": "S8 lab simulations (KAN-76)",
    "Répétition et soutenance du 17/12 (KAN-17, KAN-18)": "Rehearsal and review on 17/12 (KAN-17, KAN-18)",
    "Tester l'écran branché (KAN-44)": "Test the connected screen (KAN-44)",
    "Architecture (KAN-24) et nomenclature (KAN-25) pour le 18/12": "Architecture (KAN-24) and bill of materials (KAN-25) by 18/12",
    "En retard : KAN-74 (15/12) et KAN-76": "Late: KAN-74 (15/12) and KAN-76",
    "Soutenance mi-parcours demain, le 17/12": "Mid-term review tomorrow, 17/12",
    "Écran ILI9341 en SPI sur la WB55, une seule carte (14/12)": "ILI9341 screen over SPI on the WB55, a single board (14/12)",
    "Tableau Jira en Kanban, sans sprints (16/12)": "Jira board in Kanban, without sprints (16/12)",
    "Retours du client sur les applications (KAN-82, KAN-83)": "Client feedback on the applications (KAN-82, KAN-83)",
    "Ruban LED jusqu'à 4,8 A → luminosité limitée par le programme": "LED strip up to 4.8 A → brightness limited by the firmware",
    "Livraison sous 2 semaines, fournisseur fermé du 25/12 au 03/01": "Delivery within 2 weeks, supplier closed 25/12 to 03/01",
    "Bouton, CD4007UBE, SN74AHCT125N, condensateur, résistance encore à se procurer": "Button, CD4007UBE, SN74AHCT125N, capacitor, resistor still to obtain",
    "Choix de la carte et de l'écran (WB55 + ILI9341)": "Choice of the board and the screen (WB55 + ILI9341)",
}

def week_title(t):
    m = re.match(r"Semaines? (.+?) – (\d\d/\d\d) au (\d\d/\d\d/\d{4})$", t)
    if not m:
        return None
    nums = m.group(1).replace(" à ", " to ")
    return f"Week{'s' if t.startswith('Semaines') else ''} {nums} – {m.group(2)} to {m.group(3)}"

def main():
    from pptx import Presentation
    src = sorted(glob.glob(os.path.join(EN, "21_EmbeddedSystems_CMOS_5.2_ProjectStatusReporting_S38-S*.pptx")))[-1]
    prs = Presentation(src)
    missing = []
    for s in prs.slides:
        for sh in s.shapes:
            if not sh.has_text_frame:
                continue
            for p in sh.text_frame.paragraphs:
                for r in p.runs:
                    t = r.text
                    if not t.strip() or 0xF000 <= ord(t[0]) <= 0xF0FF:
                        continue
                    if t in T:
                        r.text = T[t]
                    elif week_title(t):
                        r.text = week_title(t)
                    elif re.search(r"[àâçéèêëîïôûùüÿœ]|\b(le|la|les|des|du|et|à)\b", t):
                        missing.append(t)
    if missing:
        raise SystemExit("Textes sans traduction :\n" + "\n".join(missing))
    prs.save(src)
    subprocess.run(["soffice", "--headless", "--convert-to", "pdf", "--outdir", EN, src], check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    pdf = src[:-5] + ".pdf"
    from pypdf import PdfReader, PdfWriter
    names = ["S38-S39", "S40-S41", "S42-S43", "S44-S46", "S47", "S48", "S49", "S50", "S51"]
    r = PdfReader(pdf)
    assert len(r.pages) == len(names), len(r.pages)
    for i, n in enumerate(names):
        w = PdfWriter(); w.add_page(r.pages[i])
        w.write(os.path.join(HEBDO, f"21_EmbeddedSystems_CMOS_WeeklyReporting_{n}.pdf"))
    print("OK", src)

if __name__ == "__main__":
    main()
