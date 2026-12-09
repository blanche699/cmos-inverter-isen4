# -*- coding: utf-8 -*-
import sys, copy, docx
sys.path.insert(0, "/home/claude/v02"); sys.path.insert(0, "/home/claude/zz")
exec(open("/home/claude/zz/common.py").read())
from data import *

TXT = {
"en": dict(
 title=TITLE_EN, org="ISEN Méditerranée (Toulon) – group 21, Embedded Systems", date=DATE_EN,
 purpose=["In one sentence: we are building a giant, animated model of the most basic building block of every digital chip, the CMOS inverter, so that students can see what normally happens invisibly inside the silicon.",
  "Every processor contains billions of CMOS inverters, yet students find it hard to picture how the channel forms, how electrons and holes move and when each transistor is off, linear or saturated. Textbook diagrams are static and abstract.",
  "Issues: make this physics visible and correct (teaching value), deliver a robust demonstrator for ISEN courses and open days (image of the school), and show that a student team can manage a complete embedded project (hardware, firmware, software, 3D) within budget and on time."],
 desc=["Our product is a 3D educational scale model of a planar CMOS inverter (one NMOS and one PMOS transistor as laid out in the silicon), 3D-printed at the ISEN fablab and animated by addressable LEDs.",
  "A NUCLEO-WB55RG board (STM32WB55) measures Vin, computes the physical model and drives the LEDs; it sends the values over USB to a PC application and over Bluetooth LE to an Android application, which plot Vout = f(Vin) in real time. In S8, an STM32H750B-DK board displays the curve on its 4.3-inch screen.",
  "Status on 09/12/2026: model v1 printed (03/12), firmware flashed on the WB55, PC application v0.3 with static, dynamic and board modes."],
 usecase=["A teacher turns the potentiometer to sweep Vin from 0 to 3.3 V, or presses the button to switch between low and high level.",
  "The model immediately shows which channel forms, how carriers flow from source to drain (faster when the current is higher) and the state of each transistor; the PC, the phone and later the board screen plot Vout = f(Vin) with the current point.",
  "Settings: lectures, practical sessions, ISEN open days."],
 hlr=["High-level requirements (details and measurable criteria in the Requirements Documentation, REQ-01 to REQ-15):",
  "- Vin control: potentiometer 0 to 3.3 V and a low/high toggle button (customer)",
  "- Channel formation: LEDs on each gate light up gradually when |Vgs| > Vth (customer)",
  "- Moving carriers: electrons in blue (NMOS), holes in red (PMOS), speed proportional to the current (customer)",
  "- Transistor status: off, linear, saturated indicator per transistor (customer)",
  "- Team proposals: PC and Android applications, 4.3-inch screen, dynamic mode (load capacitance)"],
 constr=["- Budget: 200 € per group, every purchase through a signed ISEN purchase order",
  "- Hardware: ST boards (NUCLEO-WB55RG lent, STM32H750B-DK), 5 V maximum, safe for the public",
  "- 3D printing at the ISEN fablab (printer size, booking slots)",
  "- Fixed ISEN calendar: mid-term review 17/12/2026, S7 recipe 10/02/2027, deliverables 30/05/2027, S8 recipe 03/06/2027",
  "- Deliverables in English; code, 3D files and documents on GitHub (protected main branch); follow-up in Jira"],
 risks=["Top 5 risks (full matrix and action plans in the Risk Analysis document):",
  "1. Late delivery of components (P3 × I4 = 12) → final BOM and signed purchase order by 18/12",
  "2. Scope creep delaying the 4 required effects (9) → priorities fixed in the requirements",
  "3. 3D print failures or fablab not available for model v2 (9) → book slots, split into parts",
  "4. Insufficient LED power supply (6) → dedicated 5 V / 4 A supply, brightness limited",
  "5. Misunderstanding of the customer's needs (6) → requirements validated by the customer"],
 obj=[(["Deliver the scale model with the 4 effects required by the customer, plus at least one team proposal"],
       ["4/4 required effects validated at the S7 recipe (10/02/2027)", "At least 1 additional feature validated in S8"], ["MARIETTI Yannick (customer)"]),
      (["Respect the ISEN calendar: mid-term review, S7 recipe and jury, deliverables, S8 jury and recipe"],
       ["100% of milestones met", "1 weekly report every week", "Jira updated every week"], ["BOSCHER Pierre-Alain"]),
      (["Stay within the budget"], ["Total ≤ 200 € incl. VAT (target about 125 €)", "100% of purchases with a signed purchase order"], ["DEBEURME Gilles (option manager)"]),
      (["Documentation and configuration management"], ["All deliverables submitted by 30/05/2027 23:59, in English", "Every commit linked to a Jira key"], ["BOSCHER Pierre-Alain"])],
 ms=[("Model v1 printed (done)", "03/12/2026"), ("Mid-term review (charter, requirements, risks, RACI, Gantt)", "17/12/2026"),
     ("Requirements validated, BOM and purchase order signed", "18/12/2026"), ("Components received", "08/01/2027"),
     ("Model v2 printed (larger, with LED slots)", "22/01/2027"), ("Integration finished, demo ready", "09/02/2027"),
     ("S7 recipe / S7 jury", "10/02/2027 / 12/02/2027"), ("4.3-inch screen working (S8)", "26/03/2027"),
     ("Submission of all deliverables", "30/05/2027, 23:59"), ("S8 jury, S8 recipe, Cowork pitch", "31/05 – 04/06/2027")],
 team=[("NJAPA Donald", ["Project manager", "& engineer"], "Planning, Jira and GitHub, documents, PC and Android applications, purchases", "", ["- Milestones met", "- Documents verified", "- Team coordination"]),
       ("TIENTCHEU KEMMAZE Yahn", ["Engineer"], "3D scale model (Blender, fablab printing, photos, poster)", "", ["- Model v2 printed by 22/01", "- LED slots integrated"]),
       ("ZOGHBI Adel", ["Engineer"], "Electronics, physical model, WB55 and H750 firmware, components", "", ["- 4 effects working", "- Component choices justified"]),
       ("DURANT Louis", ["Engineer"], "Quality: review of every document, test plan and test & validation report", "", ["- Documents reviewed before delivery", "- Tests traced to requirements"])],
 budget=["200 € allocated by ISEN to the group; estimated cost about 125 € incl. VAT (10 € contingency).",
  "Main items: addressable LED strip, 5 V / 4 A supply, level shifter, potentiometer and buttons, wiring, PLA filament. The NUCLEO-WB55RG and STM32H750B-DK boards are lent by ISEN. Detailed BOM and purchase order: Jira KAN-25."],
 st=[("MARIETTI Yannick", "Customer (author of the proposal), sponsor, technical validation"),
     ("DEBEURME Gilles", "Embedded Systems option manager, approves purchase orders"),
     ("BOSCHER Pierre-Alain", "Project management supervisor (reporting, juries)"),
     ("Mid-term, S7 and S8 juries", "Evaluate project management and the product"),
     ("ISEN fablab / GIACOBI Jessica", "3D printing / purchasing"),
     ("ISEN students and teachers", "End users of the scale model")],
),
"fr": dict(
 title=TITLE_FR, org="ISEN Méditerranée (Toulon) – groupe 21, Systèmes embarqués", date=DATE_FR,
 purpose=["En une phrase : nous construisons une maquette géante et animée de la brique de base de toutes les puces numériques, l'inverseur CMOS, pour que les étudiants voient ce qui se passe normalement de façon invisible dans le silicium.",
  "Chaque processeur contient des milliards d'inverseurs CMOS, mais les étudiants ont du mal à se représenter comment le canal se forme, comment bougent les électrons et les trous, et quand chaque transistor est bloqué, linéaire ou saturé. Les schémas des cours sont statiques et abstraits.",
  "Enjeux : rendre cette physique visible et juste (valeur pédagogique), livrer un démonstrateur robuste pour les cours et les portes ouvertes de l'ISEN (image de l'école), et montrer qu'une équipe d'étudiants sait mener un projet embarqué complet (matériel, firmware, logiciel, 3D) dans le budget et les délais."],
 desc=["Notre produit est une maquette pédagogique 3D d'un inverseur CMOS planaire (un transistor NMOS et un PMOS tels qu'implantés dans le silicium), imprimée en 3D au fablab de l'ISEN et animée par des LED adressables.",
  "Une carte NUCLEO-WB55RG (STM32WB55) mesure Vin, calcule le modèle physique et commande les LED ; elle envoie les valeurs par USB à une application PC et en Bluetooth LE à une application Android, qui tracent Vout = f(Vin) en temps réel. En S8, une carte STM32H750B-DK affiche la courbe sur son écran de 4,3 pouces.",
  "État au 09/12/2026 : maquette v1 imprimée (03/12), firmware flashé sur la WB55, application PC v0.3 avec modes statique, dynamique et carte."],
 usecase=["Un enseignant tourne le potentiomètre pour faire varier Vin de 0 à 3,3 V, ou appuie sur le bouton pour passer du niveau bas au niveau haut.",
  "La maquette montre aussitôt quel canal se forme, comment les porteurs vont de la source au drain (plus vite quand le courant est plus fort) et l'état de chaque transistor ; le PC, le téléphone puis l'écran de la carte tracent Vout = f(Vin) avec le point courant.",
  "Contextes : cours magistraux, travaux pratiques, portes ouvertes de l'ISEN."],
 hlr=["Exigences de haut niveau (détail et critères mesurables dans le document des exigences, REQ-01 à REQ-15) :",
  "- Commande de Vin : potentiomètre de 0 à 3,3 V et bouton bas/haut (client)",
  "- Formation du canal : LED sur chaque grille qui s'allument progressivement quand |Vgs| > Vth (client)",
  "- Porteurs en mouvement : électrons en bleu (NMOS), trous en rouge (PMOS), vitesse proportionnelle au courant (client)",
  "- État des transistors : indicateur bloqué, linéaire, saturé par transistor (client)",
  "- Propositions de l'équipe : applications PC et Android, écran 4,3 pouces, mode dynamique (capacité de charge)"],
 constr=["- Budget : 200 € par groupe, chaque achat par un bon de commande ISEN signé",
  "- Matériel : cartes ST (NUCLEO-WB55RG prêtée, STM32H750B-DK), 5 V maximum, sans danger pour le public",
  "- Impression 3D au fablab de l'ISEN (taille de l'imprimante, réservation des créneaux)",
  "- Calendrier ISEN fixe : soutenance mi-parcours 17/12/2026, recette S7 10/02/2027, livrables 30/05/2027, recette S8 03/06/2027",
  "- Livrables en anglais ; code, fichiers 3D et documents sur GitHub (branche main protégée) ; suivi dans Jira"],
 risks=["Les 5 principaux risques (matrice complète et plans d'action dans le document d'analyse des risques) :",
  "1. Retard de livraison des composants (P3 × I4 = 12) → BOM finale et bon de commande signé au 18/12",
  "2. Ajouts de fonctions qui retardent les 4 effets demandés (9) → priorités fixées dans les exigences",
  "3. Échecs d'impression 3D ou fablab indisponible pour la v2 (9) → réserver les créneaux, découper en pièces",
  "4. Alimentation des LED insuffisante (6) → alimentation 5 V / 4 A dédiée, luminosité limitée",
  "5. Mauvaise compréhension du besoin du client (6) → exigences validées par le client"],
 obj=[(["Livrer la maquette avec les 4 effets demandés par le client, plus au moins une proposition de l'équipe"],
       ["4/4 effets demandés validés à la recette S7 (10/02/2027)", "Au moins 1 fonction en plus validée en S8"], ["MARIETTI Yannick (client)"]),
      (["Respecter le calendrier ISEN : soutenance mi-parcours, recette et jury S7, livrables, jury et recette S8"],
       ["100 % des jalons tenus", "1 reporting chaque semaine", "Jira mis à jour chaque semaine"], ["BOSCHER Pierre-Alain"]),
      (["Rester dans le budget"], ["Total ≤ 200 € TTC (objectif environ 125 €)", "100 % des achats avec un bon de commande signé"], ["DEBEURME Gilles (responsable d'option)"]),
      (["Documentation et gestion de configuration"], ["Tous les livrables remis le 30/05/2027 à 23h59, en anglais", "Chaque commit relié à une clé Jira"], ["BOSCHER Pierre-Alain"])],
 ms=[("Maquette v1 imprimée (fait)", "03/12/2026"), ("Soutenance mi-parcours (charte, exigences, risques, RACI, Gantt)", "17/12/2026"),
     ("Exigences validées, BOM et bon de commande signés", "18/12/2026"), ("Composants reçus", "08/01/2027"),
     ("Maquette v2 imprimée (plus grande, avec logements des LED)", "22/01/2027"), ("Intégration terminée, démo prête", "09/02/2027"),
     ("Recette S7 / jury S7", "10/02/2027 / 12/02/2027"), ("Écran 4,3 pouces fonctionnel (S8)", "26/03/2027"),
     ("Remise de tous les livrables", "30/05/2027, 23h59"), ("Jury S8, recette S8, pitch Cowork", "31/05 – 04/06/2027")],
 team=[("NJAPA Donald", ["Chef de projet", "et ingénieur"], "Planning, Jira et GitHub, documents, applications PC et Android, achats", "", ["- Jalons tenus", "- Documents vérifiés", "- Coordination de l'équipe"]),
       ("TIENTCHEU KEMMAZE Yahn", ["Ingénieur"], "Maquette 3D (Blender, impression au fablab, photos, poster)", "", ["- Maquette v2 imprimée au 22/01", "- Logements des LED intégrés"]),
       ("ZOGHBI Adel", ["Ingénieur"], "Électronique, modèle physique, firmware WB55 et H750, composants", "", ["- 4 effets fonctionnels", "- Choix des composants justifiés"]),
       ("DURANT Louis", ["Ingénieur"], "Qualité : relecture de tous les documents, plan de tests et rapport de tests et validation", "", ["- Documents relus avant remise", "- Tests reliés aux exigences"])],
 budget=["200 € alloués par l'ISEN au groupe ; coût estimé environ 125 € TTC (10 € d'imprévus).",
  "Postes principaux : ruban de LED adressables, alimentation 5 V / 4 A, adaptateur de niveau, potentiomètre et boutons, câblage, filament PLA. Les cartes NUCLEO-WB55RG et STM32H750B-DK sont prêtées par l'ISEN. BOM détaillée et bon de commande : Jira KAN-25."],
 st=[("MARIETTI Yannick", "Client (auteur du sujet), commanditaire, validation technique"),
     ("DEBEURME Gilles", "Responsable de l'option Systèmes embarqués, valide les bons de commande"),
     ("BOSCHER Pierre-Alain", "Suivi de la gestion de projet (reporting, jurys)"),
     ("Jurys mi-parcours, S7 et S8", "Évaluent la gestion de projet et le produit"),
     ("Fablab ISEN / GIACOBI Jessica", "Impression 3D / achats"),
     ("Étudiants et enseignants de l'ISEN", "Utilisateurs finaux de la maquette")],
)}

def build(lang, out):
    L = TXT[lang]
    d = docx.Document("/home/claude/zz/1 Project Charte.docx"); T = d.tables
    body = lambda ti, lines: set_cell(T[ti].rows[1].cells[0], lines, bold=False)
    set_cell(T[0].rows[0].cells[1], L["title"], bold=True)
    set_cell(T[0].rows[2].cells[1], L["org"]); set_cell(T[0].rows[2].cells[4], L["date"])
    set_cell(T[0].rows[4].cells[1], "NJAPA Donald"); set_cell(T[0].rows[4].cells[4], "MARIETTI Yannick")
    for ti, k in zip([1, 2, 3, 4, 5, 6], ["purpose", "desc", "usecase", "hlr", "constr", "risks"]): body(ti, L[k])
    for ti, (a, b, c) in zip([8, 9, 10, 11], L["obj"]):
        r = T[ti].rows[1]
        for cell, v in zip(r.cells, (a, b, c)): set_cell(cell, v, bold=False)
    for i, (a, b) in enumerate(L["ms"], start=1):
        set_cell(T[12].rows[i].cells[0], a, bold=False); set_cell(T[12].rows[i].cells[1], b, bold=False)
    for i, row in enumerate(T[13].rows[1:5]):
        for ci, v in enumerate(L["team"][i]): set_cell(row.cells[ci], v, bold=False)
    for row in list(T[13].rows)[5:]: row._tr.getparent().remove(row._tr)
    sib = T[13]._tbl.getnext(); kept = 0
    while sib is not None and sib is not T[14]._tbl:
        nxt = sib.getnext()
        if sib.tag.endswith('}p') and not ''.join(sib.itertext()).strip():
            if kept < 1: kept += 1
            else: sib.getparent().remove(sib)
        sib = nxt
    body(14, L["budget"])
    for i, (a, b) in enumerate(L["st"], start=1):
        set_cell(T[15].rows[i].cells[0], a, bold=False); set_cell(T[15].rows[i].cells[1], b, bold=False)
    set_cell(T[16].rows[2].cells[0], "NJAPA Donald", bold=False)
    set_cell(T[16].rows[2].cells[2], "MARIETTI Yannick", bold=False)
    sib = T[16]._tbl.getnext()
    while sib is not None:
        nxt = sib.getnext()
        if sib.tag.endswith('}p') and not ''.join(sib.itertext()).strip(): sib.getparent().remove(sib)
        sib = nxt
    if lang == "fr":   # libellés fixes du modèle (remplacement au niveau du paragraphe)
        MAP = {"Project Title:": "Titre du projet :", "Project Sponsor:": "Commanditaire :", "Project Sponsor": "Commanditaire",
               "Date Prepared:": "Date :", "Project Manager:": "Chef de projet :", "Project Customer:": "Client :",
               "Project Purpose or Justification, Context:": "Objet, justification et contexte du projet :",
               "Project Description:": "Description du projet :", "Use Case:": "Cas d'utilisation :",
               "High-Level Requirements:": "Exigences de haut niveau :", "Constraints :": "Contraintes :",
               "Project Objectives": "Objectifs du projet", "Success Criteria": "Critères de réussite", "Person Approving": "Approbateur",
               "Scope:": "Périmètre :", "Time:": "Délais :", "Cost:": "Coût :", "Other:": "Autre :",
               "Summary Milestones (must appear on your planning too)": "Jalons principaux (repris dans le planning)",
               "Due Date (not confirmed)": "Échéance", "Estimated Budget:": "Budget estimé :", "Team Organization:": "Organisation de l'équipe :",
               "Stakeholder(s)": "Partie(s) prenante(s)", "Role": "Rôle", "Name": "Nom", "Position": "Fonction",
               "Requirements": "Attentes", "Contact Information": "Coordonnées", "Approvals:": "Approbations :",
               "Project Manager Signature": "Signature du chef de projet", "Sponsor or Originator Signature": "Signature du commanditaire",
               "Project Manager Name": "Nom du chef de projet", "Sponsor or Originator Name": "Nom du commanditaire",
               "PROJECT CHARTER": "CHARTE DE PROJET", "Project Charter Approval": "Approbation de la charte"}
        def paras(root):
            for p in root.iter(docx.oxml.ns.qn("w:p")): yield docx.text.paragraph.Paragraph(p, None)
        roots = [d.element.body] + [s.header._element for s in d.sections] + [s.footer._element for s in d.sections]
        for root in roots:
            for p in paras(root):
                t = p.text.strip()
                if t in MAP and p.runs:
                    p.runs[0].text = MAP[t]
                    for r in p.runs[1:]: r.text = ""
    d.save(out); print(out)

import os; os.makedirs("/home/claude/v02/out", exist_ok=True)
for lang in ("en", "fr"):
    build(lang, "/home/claude/v02/out/" + fname("1", "ProjectCharter", "CharteProjet", "docx", lang))
