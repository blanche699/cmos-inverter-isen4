// Contenu commun PowerPoint + HTML – soutenance mi-parcours, groupe 21 (EN + FR)
const J = "https://donaldwesleynjapa.atlassian.net";
const G = "https://github.com/blanche699/cmos-inverter-isen4";
const L = {
  jiraBoard: J + "/jira/software/projects/KAN/boards",
  jiraTimeline: J + "/jira/software/projects/KAN/boards/1/timeline",
  jiraList: J + "/jira/software/projects/KAN/list",
  issue: k => J + "/browse/" + k,
  repo: G, pulls: G + "/pulls?q=is%3Apr", commits: G + "/commits/main", branches: G + "/branches",
  docsEn: G + "/tree/main/docs/gestion-projet/en", docsFr: G + "/tree/main/docs/gestion-projet/fr",
  file: (lang, f) => G + "/blob/main/docs/gestion-projet/" + lang + "/" + f,
  firmware: G + "/tree/main/firmware", apps: G + "/tree/main/apps", model3d: G + "/tree/main/3d",
  contributing: G + "/blob/main/CONTRIBUTING.md", images: G + "/tree/main/docs/images",
};
const FN = {
  en: { charter: "21_EmbeddedSystems_CMOS_1_ProjectCharter_v0.2.pdf", req: "21_EmbeddedSystems_CMOS_2_RequirementsDocumentation_v0.2.pdf",
        wbs: "21_EmbeddedSystems_CMOS_3_WBS_v0.2.pdf", raci: "21_EmbeddedSystems_CMOS_4_RACI_Matrix_v0.2.pdf",
        risk: "21_EmbeddedSystems_CMOS_5_RiskAnalysis_v0.2.pdf", gantt: "21_EmbeddedSystems_CMOS_6_Gantt_PERT_v0.2.pdf", pert: "21_EmbeddedSystems_CMOS_6_PERT_v0.2.pdf" },
  fr: { charter: "21_EmbeddedSystems_CMOS_1_CharteProjet_v0.2_FR.pdf", req: "21_EmbeddedSystems_CMOS_2_Exigences_v0.2_FR.pdf",
        wbs: "21_EmbeddedSystems_CMOS_3_WBS_v0.2_FR.pdf", raci: "21_EmbeddedSystems_CMOS_4_MatriceRACI_v0.2_FR.pdf",
        risk: "21_EmbeddedSystems_CMOS_5_AnalyseRisques_v0.2_FR.pdf", gantt: "21_EmbeddedSystems_CMOS_6_Gantt_PERT_v0.2_FR.pdf", pert: "21_EmbeddedSystems_CMOS_6_PERT_v0.2_FR.pdf" },
};
const lk = (lang, key) => L.file(lang, FN[lang][key]);

// Chaque slide : kind + champs ; tous les textes ont {en, fr}
function slides(lang) {
  const e = lang === "en", t = (a, b) => (e ? a : b);
  const arr = [
  { kind: "title", section: t("Introduction", "Introduction"),
    title: t("CMOS Inverter Simulator & Scale Model", "Maquette pédagogique d'inverseur CMOS"),
    sub: t("Mid-term review – group 21, Embedded Systems – 18 December 2026", "Soutenance mi-parcours – groupe 21, Systèmes embarqués – 18 décembre 2026"),
    people: t("Donald NJAPA (project manager) · Yahn TIENTCHEU KEMMAZE (3D) · Adel ZOGHBI (electronics) · Louis DURAND (reviews & tests)",
              "Donald NJAPA (chef de projet) · Yahn TIENTCHEU KEMMAZE (3D) · Adel ZOGHBI (électronique) · Louis DURAND (revues et tests)"),
    client: t("Customer: Yannick MARIETTI · Option manager: Gilles DEBEURME · Supervisor: Pierre-Alain BOSCHER",
              "Client : Yannick MARIETTI · Responsable d'option : Gilles DEBEURME · Suivi : Pierre-Alain BOSCHER"),
    notes: t("Donald opens (30 s): greet the jury, introduce the team and the customer, announce the plan: project, method and tools, then the 6 management documents, then a short demo.",
             "Donald ouvre (30 s) : saluer le jury, présenter l'équipe et le client, annoncer le plan : le projet, la méthode et les outils, les 6 documents de gestion, puis une courte démo.") },

  { kind: "hook", section: t("1. Project charter", "1. Charte de projet"),
    title: t("Making the invisible visible", "Rendre visible l'invisible"),
    big: t("Every processor holds billions of CMOS inverters. Nobody can see what happens inside them.",
           "Chaque processeur contient des milliards d'inverseurs CMOS. Personne ne voit ce qui s'y passe."),
    points: [t("Students struggle to picture the channel, the moving electrons and holes, and the off / linear / saturated regions.",
               "Les étudiants ont du mal à se représenter le canal, les électrons et les trous en mouvement, et les régimes bloqué / linéaire / saturé."),
             t("Our answer: a giant 3D-printed inverter, lit by LEDs, that reacts live when you turn a knob.",
               "Notre réponse : un inverseur géant imprimé en 3D, éclairé par des LED, qui réagit en direct quand on tourne un bouton."),
             t("Used in ISEN lectures, practical sessions and open days.", "Utilisé en cours, en TP et aux portes ouvertes de l'ISEN.")],
    img: "2026-12-03_maquette_v1_et_blender.jpg", cap: t("Model v1 printed on 03/12 next to the Blender design", "Maquette v1 imprimée le 03/12 à côté du modèle Blender"),
    notes: t("Louis (1 min): explain the problem with simple words, show the printed model v1. Criterion 1: popularize and present the issues.",
             "Louis (1 min) : expliquer le problème simplement, montrer la maquette v1 imprimée. Critère 1 : vulgariser et présenter les enjeux.") },

  { kind: "charter", section: t("1. Project charter", "1. Charte de projet"),
    title: t("Project charter: scope, constraints, success", "Charte de projet : périmètre, contraintes, réussite"),
    cards: [
      [t("Product", "Produit"), t("3D scale model + addressable LEDs + NUCLEO-WB55 board; PC and Android apps; ILI9341 TFT screen (SPI) in S8",
                                 "Maquette 3D + LED adressables + carte NUCLEO-WB55 ; applis PC et Android ; écran TFT ILI9341 (SPI) en S8")],
      [t("4 customer effects", "4 effets du client"), t("Vin control · channel formation · moving carriers · transistor status",
                                                         "Commande de Vin · formation du canal · porteurs en mouvement · état des transistors")],
      [t("Constraints", "Contraintes"), t("200 € budget · ≤ 5 V, safe · ISEN fablab · fixed ISEN calendar · English deliverables",
                                         "Budget 200 € · ≤ 5 V, sûr · fablab ISEN · calendrier ISEN fixe · livrables en anglais")],
      [t("Success criteria", "Critères de réussite"), t("4/4 effects validated at the S7 recipe (10/02) · 100% milestones met · cost ≤ 200 € (target ~125 €)",
                                                       "4/4 effets validés à la recette S7 (10/02) · 100 % des jalons tenus · coût ≤ 200 € (objectif ~125 €)")],
    ],
    links: [[t("Charter (PDF)", "Charte (PDF)"), lk(lang, "charter")], ["Jira KAN-11", L.issue("KAN-11")]],
    notes: t("Donald (1 min): the 4 cards summarise the charter. Mention that it must be signed by the customer (Y. Marietti) and the project manager.",
             "Donald (1 min) : les 4 cartes résument la charte. Préciser qu'elle doit être signée par le client (Y. Marietti) et le chef de projet.") },

  { kind: "tools", section: t("Method & tools", "Méthode et outils"),
    title: t("How the project is organised in our tools", "Comment le projet est organisé dans nos outils"),
    flow: [[t("Requirement", "Exigence"), "REQ-04"], [t("WBS package", "Lot WBS"), "4.5"], ["Jira", "KAN-36"],
           [t("Git branch", "Branche Git"), "adel/KAN-36-…"], ["Pull request", t("1 review", "1 relecture")], [t("Jira panel", "Panneau Jira"), t("commits linked", "commits reliés")]],
    tools: [
      ["Jira", t("Backlog of 80+ tasks, 6 epics = 6 WBS packages, timeline = Gantt, labels 'client' and 'review' to involve the customer and the option manager.",
                 "Backlog de plus de 80 tâches, 6 epics = 6 lots du WBS, chronologie = Gantt, étiquettes « client » et « review » pour impliquer le client et le responsable d'option."),
               [[t("Board", "Tableau"), L.jiraBoard], [t("Timeline", "Chronologie"), L.jiraTimeline]]],
      ["GitHub", t("Public repository: firmware, PC/Android apps, 3D files, documents. Protected main branch: one branch per person, pull request + 1 approval.",
                   "Dépôt public : firmware, applis PC/Android, fichiers 3D, documents. Branche main protégée : une branche par personne, pull request + 1 validation."),
                 [[t("Repository", "Dépôt"), L.repo], ["Pull requests", L.pulls], [t("Team rules", "Règles d'équipe"), L.contributing]]],
      [t("Documents", "Documents"), t("ISEN templates, EN + FR, versioned (v0.1 → v0.2), generated from the same data as Jira, weekly reporting.",
                                      "Modèles ISEN, EN + FR, versionnés (v0.1 → v0.2), générés à partir des mêmes données que Jira, reporting hebdomadaire."),
                 [[t("Documents EN", "Documents EN"), L.docsEn], [t("Documents FR", "Documents FR"), L.docsFr]]],
    ],
    notes: t("Donald (1 min 30): this is our management system. Every requirement becomes a WBS package and Jira tasks; every code change goes through a branch named after the Jira key and a reviewed pull request, so Jira shows the commits. Click the links live if the network works.",
             "Donald (1 min 30) : voici notre système de pilotage. Chaque exigence devient un lot du WBS et des tâches Jira ; chaque modification passe par une branche nommée avec la clé Jira et une pull request relue, donc Jira affiche les commits. Cliquer les liens en direct si le réseau marche.") },

  { kind: "table", section: t("2. Requirements", "2. Exigences"),
    title: t("Customer needs → SMART requirements", "Besoins du client → exigences SMART"),
    smart: t("S specific · M measurable · A achievable · R realistic · T time-bound", "S spécifique · M mesurable · A atteignable · R réaliste · T temporellement défini"),
    head: [t("ID", "ID"), t("Requirement", "Exigence"), t("Measurable criterion", "Critère mesurable"), t("Due · owner", "Échéance · resp.")],
    rows: [
      ["REQ-01", t("Vin control 0–3.3 V", "Commande de Vin 0–3,3 V"), t("±50 mV, effects updated < 100 ms", "±50 mV, effets mis à jour < 100 ms"), "10/02 · Adel"],
      ["REQ-03", t("Channel formation", "Formation du canal"), t("LEDs off while |Vgs| < 0.7 V; ≥ 5 brightness levels", "LED éteintes si |Vgs| < 0,7 V ; ≥ 5 niveaux"), "10/02 · Adel"],
      ["REQ-04", t("Moving carriers", "Porteurs en mouvement"), t("No motion at Id = 0; max speed at VM = 1.65 V", "Aucun mouvement à Id = 0 ; vitesse max à VM = 1,65 V"), "10/02 · Adel"],
      ["REQ-07", t("3D model v2", "Maquette 3D v2"), t("≥ 2× v1, 5/5 testers name each region", "≥ 2× la v1, 5/5 testeurs nomment chaque zone"), "22/01 · Yahn"],
      ["REQ-09", t("Budget", "Budget"), t("≤ 200 € incl. VAT, 100% signed purchase orders", "≤ 200 € TTC, 100 % de bons de commande signés"), "18/12 · Donald"],
      ["REQ-11", t("PC application", "Application PC"), t("10 measures/s, no loss over 5 min", "10 mesures/s, aucune perte sur 5 min"), "18/12 · Donald"],
    ],
    foot: t("15 requirements in total: 9 must-have, 4 should-have, 2 nice-to-have. Each one has a validation method and a Jira task; Louis traces them in the test plan.",
            "15 exigences au total : 9 obligatoires, 4 souhaitables, 2 optionnelles. Chacune a une méthode de validation et une tâche Jira ; Louis les reprend dans le plan de tests."),
    links: [[t("Requirements (PDF)", "Exigences (PDF)"), lk(lang, "req")], ["Jira KAN-60 (epic)", L.issue("KAN-60")]],
    notes: t("Louis (1 min 30): show how a vague need ('carriers move') became a measurable criterion. Mention that the list is being validated by the customer.",
             "Louis (1 min 30) : montrer comment un besoin flou (« les porteurs bougent ») devient un critère mesurable. Préciser que la liste est en cours de validation par le client.") },

  { kind: "image", section: t("WBS", "WBS"),
    title: t("WBS: 6 packages, 40 tasks, all in Jira", "WBS : 6 lots, 40 tâches, toutes dans Jira"),
    img: "wbs_" + lang + ".png",
    side: [t("1 package = 1 Jira epic (KAN-1 … KAN-6)", "1 lot = 1 epic Jira (KAN-1 … KAN-6)"),
           t("Colour = owner: blue Donald, green Yahn, orange Adel, grey Louis, purple team", "Couleur = responsable : bleu Donald, vert Yahn, orange Adel, gris Louis, violet équipe"),
           t("✓ = done on 09/12 (charter, physical model, components, model v1)", "✓ = fait au 09/12 (charte, modèle physique, composants, maquette v1)")],
    links: [[t("WBS + dictionary (PDF)", "WBS + dictionnaire (PDF)"), lk(lang, "wbs")], [t("Jira epics", "Epics Jira"), L.jiraList]],
    notes: t("Donald (45 s): the WBS is the backbone; each box exists as a Jira task with its key.", "Donald (45 s) : le WBS est la colonne vertébrale ; chaque case existe dans Jira avec sa clé.") },

  { kind: "raci", section: t("5. RACI", "5. RACI"),
    title: t("RACI: who does what, one accountable per task", "RACI : qui fait quoi, un seul responsable par tâche"),
    head: ["", "Donald", "Yahn", "Adel", "Louis", t("Customer", "Client"), t("Option mgr", "Resp. option"), "P-A B.", t("Fablab/purch.", "Fablab/achats")],
    rows: [
      [t("1.2 Requirements (SMART)", "1.2 Exigences (SMART)"), ..."ARRCCCII"],
      [t("2.4 BOM & purchase order", "2.4 BOM et bon de commande"), ..."RIA-CCIC"],
      [t("3.4 Model v2", "3.4 Maquette v2"), ..."CAR-CI-C"],
      [t("4.5 LED effects", "4.5 Effets LED"), ..."CIA-CC--"],
      [t("5.1 Test & validation report", "5.1 Rapport de tests"), ..."ACCRIII-"],
      [t("5.4 S7 recipe", "5.4 Recette S7"), ..."ARR-CCI-"],
      [t("6.1 Mid-term review", "6.1 Soutenance mi-parcours"), ..."ARRCIIC-"],
    ],
    legend: t("R does the work · A accountable (exactly one) · C consulted · I informed. Internal: the 4 team members (Louis reviews every document); external: customer, option manager, supervisor, fablab/purchasing.",
              "R réalise · A rend des comptes (un seul) · C consulté · I informé. Internes : les 4 membres de l'équipe (Louis relit chaque document) ; externes : client, responsable d'option, suivi, fablab/achats."),
    links: [[t("Full RACI (PDF)", "RACI complet (PDF)"), lk(lang, "raci")], ["Jira KAN-14", L.issue("KAN-14")]],
    notes: t("Yahn (1 min): extract of 7 of the 40 rows. Point out the external stakeholders and that each row has exactly one A.",
             "Yahn (1 min) : extrait de 7 des 40 lignes. Souligner les parties prenantes externes et qu'il y a un seul A par ligne.") },

  { kind: "risk", section: t("3. Risk analysis", "3. Analyse des risques"), heat: true,
    title: t("Risk matrix: 13 risks, 9 types, scored P × I", "Matrice des risques : 13 risques, 9 types, notés P × I"),
    img: "heat_" + lang + ".png",
    side: [t("Score = probability (1–4) × impact (1–4)", "Criticité = probabilité (1–4) × impact (1–4)"),
           t("High ≥ 9: R01 late components (12), R02 scope creep (9), R03 3D printing (9)", "Élevé ≥ 9 : R01 retard composants (12), R02 ajouts de fonctions (9), R03 impression 3D (9)"),
           t("Types: technical, logistical, human, financial, schedule, safety, scientific, organisational, communication", "Types : technique, logistique, humain, financier, planning, sécurité, scientifique, organisationnel, communication"),
           t("(brackets) = residual risk after the action plans: no high risk left", "(entre parenthèses) = risque résiduel après les plans d'action : plus aucun risque élevé")],
    links: [[t("Risk analysis (PDF)", "Analyse des risques (PDF)"), lk(lang, "risk")], ["Jira KAN-15", L.issue("KAN-15")]],
    notes: t("Adel (1 min): read the matrix: top-right is critical. Show how the actions move each risk down-left.",
             "Adel (1 min) : lire la matrice : en haut à droite = critique. Montrer comment les actions déplacent chaque risque vers le bas à gauche.") },

  { kind: "table", section: t("4. Risk responses", "4. Réponses aux risques"),
    title: t("An individual action plan for each risk", "Un plan d'action individualisé pour chaque risque"),
    head: [t("Risk", "Risque"), t("Preventive action", "Action préventive"), t("Owner · deadline", "Resp. · échéance"), t("Contingency plan", "Plan de secours")],
    rows: [
      [t("R01 Late components (12)", "R01 Retard composants (12)"), t("Final BOM + signed purchase order by 18/12, fast suppliers", "BOM finale + bon de commande signé au 18/12, fournisseurs rapides"), "Donald · 18/12", t("Lent LED strip, effects simulated in the PC app", "Ruban prêté, effets simulés dans l'appli PC")],
      [t("R02 Scope creep (9)", "R02 Ajouts de fonctions (9)"), t("Priorities 1/2/3 fixed: 4 customer effects first", "Priorités 1/2/3 fixées : 4 effets du client d'abord"), t("Donald · weekly", "Donald · hebdo"), t("Freeze extras until the 4 effects pass", "Geler les ajouts jusqu'aux 4 effets validés")],
      [t("R03 3D printing (9)", "R03 Impression 3D (9)"), t("Book fablab slots, split the model, print a test part", "Réserver le fablab, découper la maquette, pièce test"), "Yahn · 22/01", t("Model v1 + LEDs on a separate board", "Maquette v1 + LED sur une plaque à part")],
      [t("R04 LED power (6)", "R04 Alimentation LED (6)"), t("5 V / 4 A supply, 1000 µF, brightness ≤ 50%", "Alim 5 V / 4 A, 1000 µF, luminosité ≤ 50 %"), "Adel · 15/01", t("Inject power at both ends", "Alimenter par les deux bouts")],
      [t("R12 Customer needs (6)", "R12 Besoin client (6)"), t("Requirements sent to the customer, demo at each step", "Exigences envoyées au client, démo à chaque étape"), "Donald · 18/12", t("Meeting at the next session", "Rendez-vous à la séance suivante")],
    ],
    foot: t("Every risk also has a warning sign (trigger) and a residual score – see the 'Action plans' tab.",
            "Chaque risque a aussi un signal d'alerte et une criticité résiduelle – voir l'onglet « Plans d'action »."),
    links: [[t("All 13 action plans", "Les 13 plans d'action"), lk(lang, "risk")]],
    notes: t("Louis (1 min): 5 highest risks; each plan has an owner and a date, so it appears in the Gantt and in Jira.",
             "Louis (1 min) : les 5 risques les plus forts ; chaque plan a un responsable et une date, donc il apparaît dans le Gantt et dans Jira.") },

  { kind: "image", section: t("6. Gantt & PERT", "6. Gantt et PERT"),
    title: t("Gantt up to the S7 jury: dependencies, milestones, today", "Gantt jusqu'au jury S7 : dépendances, jalons, aujourd'hui"),
    img: "gantt_slide_" + lang + ".png",
    side: [t("Milestones ◆: mid-term 17/12 · components 08/01 · model v2 22/01 · S7 recipe 10/02 · deliverables 30/05",
             "Jalons ◆ : mi-parcours 17/12 · composants 08/01 · maquette v2 22/01 · recette S7 10/02 · livrables 30/05"),
           t("Red bars = critical path", "Barres rouges = chemin critique"),
           t("Full plan to June 2027 (40 tasks) in the Gantt file and in Jira", "Plan complet jusqu'en juin 2027 (40 tâches) dans le fichier Gantt et dans Jira")],
    links: [[t("Full Gantt (PDF)", "Gantt complet (PDF)"), lk(lang, "gantt")], [t("Jira timeline", "Chronologie Jira"), L.jiraTimeline]],
    notes: t("Donald (1 min): explain the Christmas break and why the component order is the first critical task.",
             "Donald (1 min) : expliquer la coupure de Noël et pourquoi la commande des composants est la première tâche critique.") },

  { kind: "pert", section: t("6. Gantt & PERT", "6. Gantt et PERT"),
    title: t("PERT network: the critical path to the S7 jury", "Réseau PERT : le chemin critique jusqu'au jury S7"),
    img: "pert_slide_" + lang + ".png",
    chain: ["2.2 " + t("Board", "Carte"), "2.4 BOM", "2.5 " + t("Order", "Commande"), "4.4 " + t("LED driver", "Driver LED"),
            "4.5 " + t("Effects", "Effets") + " ∥ 3.5 " + t("Integration", "Intégration"), "5.3 Tests", "5.4 " + t("S7 recipe", "Recette S7"), "6.2 " + t("S7 jury", "Jury S7")],
    foot: t("Zero slack: one week late on the purchase order = one week late at the S7 recipe. That is why R01 is our top risk.",
            "Marge nulle : une semaine de retard sur le bon de commande = une semaine de retard à la recette S7. C'est pour cela que R01 est notre risque n°1."),
    links: [[t("PERT (PDF)", "PERT (PDF)"), lk(lang, "pert")]],
    notes: t("Adel (45 s): follow the red path with the pointer; link it to the risk R01.", "Adel (45 s) : suivre le chemin rouge avec le pointeur ; le relier au risque R01.") },

  { kind: "steer", section: t("Steering", "Pilotage"),
    title: t("Evidence of steering: we replan when facts change", "Preuves de pilotage : on replanifie quand les faits changent"),
    events: [
      ["26/11", t("Teacher feedback: no current on the plateaus", "Retour du prof : pas de courant aux plateaux"), t("Animation fixed (KAN-73), W and dynamic mode added (KAN-74/75/76)", "Animation corrigée (KAN-73), W et mode dynamique ajoutés (KAN-74/75/76)"), "KAN-73"],
      ["03/12", t("Model v1 printed, too small for LEDs", "Maquette v1 imprimée, trop petite pour les LED"), t("New task: model v2, 3× longer and wider, by 22/01 (KAN-81)", "Nouvelle tâche : maquette v2, 3× plus longue et plus large, au 22/01 (KAN-81)"), "KAN-81"],
      ["08/12", t("Louis's review: no test documentation", "Revue de Louis : pas de doc de tests"), t("Test & validation report assigned to Louis (KAN-78)", "Rapport de tests et validation confié à Louis (KAN-78)"), "KAN-78"],
      ["09/12", t("Mid-term grid checked", "Grille mi-parcours vérifiée"), t("All documents v0.2 EN + FR, risks and Gantt/PERT added", "Tous les documents v0.2 EN + FR, risques et Gantt/PERT ajoutés"), "KAN-13"],
    ],
    kpis: [["23 / 81", t("Jira tasks done", "tâches Jira terminées")], ["WB55", t("board flashed and tested", "carte flashée et testée")], ["v0.3", t("PC app", "appli PC")], ["~125 €", t("of 200 € planned", "sur 200 € prévus")]],
    links: [[t("Commits", "Commits"), L.commits], ["Pull requests", L.pulls], ["Jira KAN-79", L.issue("KAN-79")]],
    notes: t("Yahn (1 min): show that the plan is alive: each event changed Jira, the Gantt and the documents the same day.",
             "Yahn (1 min) : montrer que le plan est vivant : chaque événement a modifié Jira, le Gantt et les documents le jour même.") },

  { kind: "demo", section: t("Demo", "Démo"),
    title: t("Where we are: working prototype chain", "Où on en est : la chaîne du prototype fonctionne"),
    img: "app.png", img2: "2026-12-03_maquette_v1_dessus.jpg",
    points: [t("WB55 firmware flashed: reads Vin, computes the model, sends 'CMOS,vin,vout' over USB and Bluetooth",
               "Firmware WB55 flashé : lit Vin, calcule le modèle, envoie « CMOS,vin,vout » en USB et en Bluetooth"),
             t("PC app v0.3: static, dynamic (load capacitance) and board modes", "Appli PC v0.3 : modes statique, dynamique (capacité de charge) et carte"),
             t("Next: Android test, LEDs after the components arrive (08/01)", "Prochaine étape : test Android, LED après réception des composants (08/01)")],
    links: [["Firmware", L.firmware], [t("Apps", "Applications"), L.apps], [t("3D files", "Fichiers 3D"), L.model3d]],
    notes: t("Adel (1 min): live demo of the PC app with the board on COM6 (fallback: screenshot).", "Adel (1 min) : démo en direct de l'appli PC avec la carte sur COM6 (secours : capture d'écran).") },

  { kind: "end", section: t("Conclusion", "Conclusion"),
    title: t("Next steps", "Prochaines étapes"),
    points: [t("18/12 – customer validates the requirements; purchase order signed by the option manager", "18/12 – le client valide les exigences ; bon de commande signé par le responsable d'option"),
             t("Charter signed by the customer and the project manager", "Charte signée par le client et le chef de projet"),
             t("22/01 – model v2 printed · 10/02 – S7 recipe with the 4 effects", "22/01 – maquette v2 imprimée · 10/02 – recette S7 avec les 4 effets")],
    thanks: t("Thank you – questions?", "Merci – des questions ?"),
    notes: t("Donald (30 s): conclude, then everyone answers the questions on his own part.", "Donald (30 s) : conclure, puis chacun répond aux questions sur sa partie.") },
  ];
  return finish(arr, lang);
}

const JQ = q => J + "/issues/?jql=" + encodeURIComponent(q);
function finish(arr, lang) {
  const e = lang === "en", t = (a, b) => (e ? a : b);
  const team = { kind: "team", section: t("The team", "L'équipe"), who: t("Each of us (30 s)", "Chacun (30 s)"),
    title: t("Four engineers, four workstreams", "Quatre ingénieurs, quatre chantiers"),
    people: [
      ["Donald NJAPA", t("Project manager", "Chef de projet"), "3B6FB6",
        t("Planning, Jira & GitHub, ISEN documents, purchases; PC and Android apps", "Planning, Jira et GitHub, documents ISEN, achats ; applis PC et Android"),
        t("Done: charter, WBS, PC app v0.3", "Fait : charte, WBS, appli PC v0.3"), t("Next: BOM + purchase order (18/12), Android test", "Suite : BOM + bon de commande (18/12), test Android"),
        [["Jira KAN-45", L.issue("KAN-45")], [t("Apps", "Applis"), L.apps]]],
      ["Yahn TIENTCHEU KEMMAZE", t("3D scale model", "Maquette 3D"), "2E8B57",
        t("Blender design, fablab printing, photos and poster", "Conception Blender, impression au fablab, photos et poster"),
        t("Done: Blender model, model v1 printed (03/12)", "Fait : modèle Blender, maquette v1 imprimée (03/12)"), t("Next: model v2, 2× larger with LED slots (22/01)", "Suite : maquette v2, 2× plus grande avec logements LED (22/01)"),
        [["Jira KAN-81", L.issue("KAN-81")], [t("3D files", "Fichiers 3D"), L.model3d]]],
      ["Adel ZOGHBI", t("Electronics & firmware", "Électronique et firmware"), "D9822B",
        t("Physical model, components, WB55 firmware (USB + Bluetooth), LED driver", "Modèle physique, composants, firmware WB55 (USB + Bluetooth), driver LED"),
        t("Done: physical model, component register, firmware flashed", "Fait : modèle physique, registre des composants, firmware flashé"), t("Next: wiring diagram, LED effects (Jan.)", "Suite : schéma électrique, effets LED (janv.)"),
        [["Jira KAN-71", L.issue("KAN-71")], ["Firmware", L.firmware]]],
      ["Louis DURAND", t("Quality: reviews & tests", "Qualité : revues et tests"), "888888",
        t("Reviews every document before delivery; test plan and test & validation report", "Relit chaque document avant remise ; plan de tests et rapport de tests et validation"),
        t("Done: review of the v0.1 documents (missing tests found)", "Fait : revue des documents v0.1 (absence de tests relevée)"), t("Next: test & validation report v1 (15/12)", "Suite : rapport de tests et validation v1 (15/12)"),
        [["Jira KAN-78", L.issue("KAN-78")], [t("Documents", "Documents"), e ? L.docsEn : L.docsFr]]],
    ],
    notes: t("Each member presents himself in 30 s: role, what he has done, what comes next. Order: Donald, Yahn, Adel, Louis.",
             "Chaque membre se présente en 30 s : son rôle, ce qu'il a fait, la suite. Ordre : Donald, Yahn, Adel, Louis.") };
  const docs = { kind: "docs", section: t("Graded documents", "Documents évalués"),
    title: t("Our deliverables, one click away", "Nos livrables, à un clic"),
    head: [t("Grid criterion", "Critère de la grille"), t("Document", "Document"), "English", "Français", "Jira"],
    rows: [
      ["1", t("Project charter", "Charte de projet"), "charter", "KAN-11"],
      ["2", t("Requirements (SMART)", "Exigences (SMART)"), "req", "KAN-12"],
      ["3 + 4", t("Risk matrix + action plans", "Matrice des risques + plans d'action"), "risk", "KAN-15"],
      ["5", "RACI", "raci", "KAN-14"],
      ["6", t("Gantt + PERT", "Gantt + PERT"), "gantt", "KAN-16"],
      ["–", t("WBS + dictionary", "WBS + dictionnaire"), "wbs", "KAN-13"],
    ].map(([c, n, k, j]) => [c, n, lk("en", k), lk("fr", k), L.issue(j), j]),
    foot: t("All files (docx / xlsx sources and PDF) are in the GitHub folder docs/gestion-projet, versioned v0.1 → v0.2.",
            "Tous les fichiers (sources docx / xlsx et PDF) sont dans le dossier GitHub docs/gestion-projet, versionnés v0.1 → v0.2."),
    links: [[t("All documents EN", "Tous les documents EN"), L.docsEn], [t("All documents FR", "Tous les documents FR"), L.docsFr]],
    notes: t("Donald (30 s): this slide is our index: each criterion of the grid has its document in English and French, and its Jira task.",
             "Donald (30 s) : cette slide est notre index : chaque critère de la grille a son document en anglais et en français, et sa tâche Jira.") };
  arr.splice(1, 0, team);
  const iTools = arr.findIndex(x => x.kind === "tools"); arr.splice(iTools + 1, 0, docs);
  const WHO = { title: "Donald", hook: "Louis", charter: "Yahn", tools: "Donald", docs: "Donald", wbs: "Yahn", raci: "Louis", risk: "Adel",
                gantt: "Donald", pert: "Adel", steer: "Yahn", demo: "Adel", end: t("Donald + all", "Donald + tous") };
  for (const x of arr) {
    if (x.who) continue;
    if (x.kind === "table") x.who = x.smart ? "Louis" : "Louis";
    else if (x.kind === "image") x.who = x.img.startsWith("wbs") ? "Yahn" : "Donald";
    else x.who = WHO[x.kind];
    // les notes commencent par le nom de l'orateur
    x.notes = x.notes.replace(/^(Donald|Yahn|Adel|Louis)/, x.who.split(" ")[0]);
  }
  return arr;
}
module.exports = { slides, L };
