# -*- coding: utf-8 -*-
"""Données communes v0.2 (09/12/2026) – projet CMOS, groupe 21. EN + FR."""
import datetime as dt
D = lambda s: dt.date(*map(int, reversed(s.split("/")))) if s else None   # "jj/mm/aaaa"

GROUP = "21"
VER = "v0.2"
DATE_EN, DATE_FR = "December 9th, 2026", "9 décembre 2026"
DATE_NUM = "09/12/2026"
TITLE_EN = "CMOS Inverter Simulator & Scale Model"
TITLE_FR = "Maquette pédagogique d'inverseur CMOS (CMOS Inverter Simulator & Scale Model)"
def fname(n, en, fr=None, ext="docx", lang="en"):
    base = f"{GROUP}_EmbeddedSystems_CMOS_{n}_{en if lang == 'en' else fr}_{VER}"
    return base + ("_FR" if lang == "fr" else "") + "." + ext

PEOPLE = {"donald": "Donald", "yahn": "Yahn", "adel": "Adel", "team": "Team", "louis": "Louis"}
PEOPLE_FR = {"donald": "Donald", "yahn": "Yahn", "adel": "Adel", "team": "Équipe", "louis": "Louis"}

# WBS : (code, nom EN, nom FR, responsable, clés Jira, début, fin, prédécesseurs, statut, jalon?)
WBS = [
 ("1", "Project Management", "Gestion de projet", "donald", "KAN-1"),
 ("1.1", "Project Charter", "Charte de projet", "donald", "KAN-11", "24/11/2026", "04/12/2026", [], "done"),
 ("1.2", "Requirements collection (SMART)", "Recueil des exigences (SMART)", "team", "KAN-12, KAN-60", "24/11/2026", "11/12/2026", [], "review"),
 ("1.3", "WBS & OBS", "WBS et OBS", "donald", "KAN-13", "30/11/2026", "06/12/2026", [], "done"),
 ("1.4", "RACI matrix", "Matrice RACI", "donald", "KAN-14", "07/12/2026", "11/12/2026", ["1.3"], "review"),
 ("1.5", "Risk analysis (matrix + action plans)", "Analyse des risques (matrice + plans d'action)", "team", "KAN-15", "01/12/2026", "11/12/2026", [], "review"),
 ("1.6", "Gantt chart & PERT network", "Diagramme de Gantt et réseau PERT", "donald", "KAN-16", "07/12/2026", "11/12/2026", ["1.3"], "review"),
 ("1.7", "Weekly reporting & Jira follow-up", "Reporting hebdomadaire et suivi Jira", "donald", "KAN-19", "23/11/2026", "28/05/2027", [], "ongoing"),
 ("1.8", "Evidence of project steering (replanning)", "Preuves de pilotage (replanifications)", "donald", "KAN-79", "08/12/2026", "14/12/2026", ["1.3"], "todo"),
 ("1.9", "Closeout: lessons learned", "Clôture : retour d'expérience", "team", "", "22/05/2027", "28/05/2027", ["6.3"], "todo"),
 ("2", "Design & Architecture", "Conception et architecture", "adel", "KAN-2"),
 ("2.1", "Physical model of the inverter", "Modèle physique de l'inverseur", "adel", "KAN-22", "30/11/2026", "08/12/2026", [], "done"),
 ("2.2", "Board choice & component register", "Choix de la carte et registre des composants", "adel", "KAN-23, KAN-61", "30/11/2026", "08/12/2026", [], "done"),
 ("2.3", "Static & dynamic architecture, sequence diagrams", "Architecture statique et dynamique, diagrammes de séquence", "adel", "KAN-24", "09/12/2026", "18/12/2026", ["2.2"], "todo"),
 ("2.4", "Bill of materials & purchase order", "Nomenclature (BOM) et bon de commande", "donald", "KAN-25", "09/12/2026", "18/12/2026", ["2.2"], "ongoing"),
 ("2.5", "Order & receive components", "Commande et réception des composants", "donald", "KAN-25", "18/12/2026", "08/01/2027", ["2.4"], "todo"),
 ("2.6", "Wiring diagram & power supply", "Schéma électrique et alimentation", "adel", "KAN-26", "04/01/2027", "13/01/2027", ["2.3"], "todo"),
 ("2.7", "Channel width W in the model", "Largeur de canal W dans le modèle", "adel", "KAN-74", "09/12/2026", "15/12/2026", ["2.1"], "ongoing"),
 ("2.8", "Dynamic mode study (load capacitance)", "Étude du mode dynamique (capacité de charge)", "team", "KAN-75, KAN-76", "14/12/2026", "15/01/2027", ["2.1"], "ongoing"),
 ("3", "3D Scale Model", "Maquette 3D", "yahn", "KAN-3"),
 ("3.1", "Blender model v1", "Modèle Blender v1", "yahn", "KAN-27", "16/11/2026", "01/12/2026", [], "done"),
 ("3.2", "3D print of model v1", "Impression 3D de la maquette v1", "yahn", "KAN-30", "01/12/2026", "03/12/2026", ["3.1"], "done"),
 ("3.3", "Quality photos of the model", "Photos de qualité de la maquette", "yahn", "KAN-80", "08/12/2026", "14/12/2026", ["3.2"], "todo"),
 ("3.4", "Model v2: larger scale, LED slots", "Maquette v2 : plus grande, logements des LED", "yahn", "KAN-81, KAN-29", "09/12/2026", "22/01/2027", ["3.2"], "todo"),
 ("3.5", "LED integration & wiring on the model", "Intégration des LED et câblage sur la maquette", "team", "KAN-31", "25/01/2027", "05/02/2027", ["3.4", "4.4"], "todo"),
 ("4", "Firmware & Software", "Firmware et logiciel", "adel", "KAN-4"),
 ("4.1", "WB55 firmware: measures, commands, Bluetooth", "Firmware WB55 : mesures, commandes, Bluetooth", "adel", "KAN-71", "23/11/2026", "18/12/2026", [], "ongoing"),
 ("4.2", "PC application (static, dynamic, board modes)", "Application PC (modes statique, dynamique, carte)", "donald", "KAN-45, KAN-73", "23/11/2026", "18/12/2026", [], "ongoing"),
 ("4.3", "Android application (Bluetooth LE)", "Application Android (Bluetooth LE)", "donald", "KAN-71", "25/11/2026", "18/12/2026", [], "ongoing"),
 ("4.4", "Vin acquisition & LED driver", "Acquisition de Vin et driver des LED", "adel", "KAN-32, KAN-34", "14/01/2027", "22/01/2027", ["2.5", "2.6"], "todo"),
 ("4.5", "Effects: channel, carriers, states", "Effets : canal, porteurs, états", "adel", "KAN-35, KAN-36, KAN-37", "25/01/2027", "05/02/2027", ["4.4"], "todo"),
 ("4.6", "4.3-inch screen (STM32H750B-DK)", "Écran 4,3 pouces (STM32H750B-DK)", "adel", "KAN-72, KAN-44", "01/03/2027", "26/03/2027", ["5.4"], "todo"),
 ("5", "Tests & Validation", "Tests et validation", "donald", "KAN-5"),
 ("5.1", "Test & validation report v1", "Rapport de tests et validation v1", "louis", "KAN-78", "08/12/2026", "15/12/2026", [], "todo"),
 ("5.2", "Test plan & acceptance criteria", "Plan de tests et critères d'acceptation", "donald", "KAN-38", "04/01/2027", "15/01/2027", ["1.2"], "todo"),
 ("5.3", "Integration tests & demo", "Tests d'intégration et démo", "team", "KAN-39", "06/02/2027", "09/02/2027", ["3.5", "4.5", "5.2"], "todo"),
 ("5.4", "S7 technical recipe", "Recette technique S7", "team", "KAN-42", "10/02/2027", "10/02/2027", ["5.3"], "milestone"),
 ("5.5", "S8 technical recipe", "Recette technique S8", "team", "KAN-52", "03/06/2027", "03/06/2027", ["6.6"], "milestone"),
 ("6", "Deliverables", "Livrables", "team", "KAN-6"),
 ("6.1", "Mid-term review (support + rehearsal)", "Soutenance mi-parcours (support + répétition)", "donald", "KAN-17, KAN-18", "15/12/2026", "17/12/2026", ["1.4", "1.5", "1.6", "1.8"], "milestone"),
 ("6.2", "S7 jury presentation", "Présentation du jury S7", "donald", "KAN-40, KAN-43", "11/02/2027", "12/02/2027", ["5.4"], "milestone"),
 ("6.3", "Technical documentation", "Documentation technique", "team", "KAN-47", "12/04/2027", "21/05/2027", ["4.6"], "todo"),
 ("6.4", "Poster & 2-minute video", "Poster et vidéo de 2 minutes", "yahn", "KAN-48, KAN-49", "03/05/2027", "24/05/2027", ["4.6"], "todo"),
 ("6.5", "GitHub repository (code, 3D, documents)", "Dépôt GitHub (code, 3D, documents)", "donald", "KAN-10", "23/11/2026", "30/05/2027", [], "ongoing"),
 ("6.6", "Submission of all deliverables", "Remise de tous les livrables", "donald", "KAN-50", "30/05/2027", "30/05/2027", ["6.3", "6.4"], "milestone"),
 ("6.7", "S8 jury & Cowork pitch", "Jury S8 et pitch Cowork", "donald", "KAN-51, KAN-53", "31/05/2027", "04/06/2027", ["6.6"], "milestone"),
]
def tasks():
    return [w for w in WBS if len(w) > 5]
def groups():
    return [w for w in WBS if len(w) == 5]

# Statuts lisibles
STATUS = {"done": ("Done", "Terminé"), "review": ("In review", "En revue"), "ongoing": ("In progress", "En cours"),
          "todo": ("To do", "À faire"), "milestone": ("Milestone", "Jalon")}
