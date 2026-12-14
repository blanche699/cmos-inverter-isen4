# -*- coding: utf-8 -*-
"""Exigences SMART, WBS (arbre + dictionnaire), RACI – EN + FR, v0.2."""
import sys, copy, os, subprocess, docx
sys.path.insert(0, "/home/claude/v02"); sys.path.insert(0, "/home/claude/zz")
exec(open("/home/claude/zz/common.py").read())
from data import *; from content import *
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_BREAK
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
OUT = "/home/claude/v02/out/"

def tr_labels(d, MAP):
    roots = [d.element.body] + [s.header._element for s in d.sections] + [s.footer._element for s in d.sections]
    for root in roots:
        for pe in root.iter(qn("w:p")):
            p = docx.text.paragraph.Paragraph(pe, None); t = p.text.strip()
            if t in MAP and p.runs:
                p.runs[0].text = MAP[t]
                for r in p.runs[1:]: r.text = ""

def fix_widths(t, W):
    for row in t.rows:
        for c, w in zip(row.cells, W): c.width = Inches(w)
    for gc, w in zip(t._tbl.tblGrid.findall(qn('w:gridCol')), W): gc.set(qn('w:w'), str(int(w * 1440)))

# ---------------- 2. Requirements ----------------
def req(lang):
    en = lang == "en"
    d = docx.Document("/home/claude/zz/2 Requirements Documentation.docx")
    t0, t = d.tables[0], d.tables[1]
    set_cell(t0.rows[1].cells[1], TITLE_EN if en else TITLE_FR)
    set_cell(t0.rows[1].cells[5], DATE_NUM)
    tmpl = copy.deepcopy(t.rows[1]._tr)
    while len(t.rows) - 1 < len(REQ): t._tbl.append(copy.deepcopy(tmpl))
    for i, r in enumerate(REQ, start=1):
        (rid, ren, rfr, sh, cen, cfr, pr, aen, afr, ven, vfr, due, own, jira) = r
        crit = (aen if en else afr) + ("\nDue: " if en else "\nÉchéance : ") + due + (" – Owner: " if en else " – Responsable : ") + own
        vals = [rid, ren if en else rfr, sh if en else sh.replace("customer", "client").replace("Team", "Équipe").replace("Teacher", "Professeur"),
                cen if en else cfr, pr, crit, (ven if en else vfr) + "\nJira: " + jira]
        for ci, v in enumerate(vals): set_cell(t.rows[i].cells[ci], v.split("\n"), bold=False)
    for row in list(t.rows)[len(REQ) + 1:]: row._tr.getparent().remove(row._tr)
    fix_widths(t, [0.65, 2.3, 1.2, 1.1, 0.6, 2.35, 1.6])
    ps = [p for p in d.paragraphs if p.text.strip()]
    def set_par(p, text):
        for r in p.runs[1:]: r._element.getparent().remove(r._element)
        p.runs[0].text = text
    if en:
        set_par(ps[0], "Customer: Yannick MARIETTI. Every requirement is SMART: Specific (one function), Measurable (numeric acceptance criterion), Achievable (checked against the component register, KAN-61), Realistic (within the 200 € budget and the team's skills) and Time-bound (due date and owner). Priority: 1 = must have (customer or ISEN), 2 = should have, 3 = nice to have.")
        set_par(ps[1], "REQ-01 to REQ-05 and REQ-07 come from the customer's project proposal; REQ-10 to REQ-13 are team proposals; REQ-13 follows the teacher's feedback of 26/11/2026. Requirements are tracked in Jira (epic KAN-60) and verified in the test plan (KAN-38). Version 0.2 – 09/12/2026, to be validated by the customer.")
    else:
        set_par(ps[0], "Client : Yannick MARIETTI. Chaque exigence est SMART : Spécifique (une fonction), Mesurable (critère d'acceptation chiffré), Atteignable (vérifiée avec le registre des composants, KAN-61), Réaliste (dans le budget de 200 € et les compétences de l'équipe) et Temporellement définie (échéance et responsable). Priorité : 1 = obligatoire (client ou ISEN), 2 = souhaitable, 3 = optionnelle.")
        set_par(ps[1], "REQ-01 à REQ-05 et REQ-07 viennent du sujet du client ; REQ-10 à REQ-13 sont des propositions de l'équipe ; REQ-13 suit le retour du professeur du 26/11/2026. Les exigences sont suivies dans Jira (epic KAN-60) et vérifiées dans le plan de tests (KAN-38). Version 0.2 – 09/12/2026, à valider par le client.")
        tr_labels(d, {"Project Title:": "Titre du projet :", "Date Prepared:": "Date :", "Requirement": "Exigence", "Stakeholder": "Partie prenante",
                      "Category (software, electrical, human..)": "Catégorie (logiciel, électrique, humain…)", "Priority": "Priorité",
                      "Acceptance Criteria": "Critère d'acceptation (mesurable)", "Validation": "Méthode de", "Method": "validation",
                      "REQUIREMENTS DOCUMENTATION": "DOCUMENTATION DES EXIGENCES"})
    if en: tr_labels(d, {"Acceptance Criteria": "Acceptance Criteria (measurable)"})
    out = OUT + fname("2", "RequirementsDocumentation", "Exigences", "docx", lang); d.save(out); print(out)

# ---------------- 3. WBS ----------------
COL = {"donald": "#3B6FB6", "yahn": "#2E8B57", "adel": "#D9822B", "team": "#7B5EA7", "louis": "#888888"}
def wbs_png(lang):
    en = lang == "en"
    g = ['digraph W { graph [rankdir=TB, splines=ortho, nodesep=0.08, ranksep=0.18, bgcolor=white];',
         'node [shape=box, style="rounded,filled", fontname="Arial", fontsize=10, fontcolor=white, margin="0.08,0.04"]; edge [arrowhead=none, color="#777777"];',
         f'root [label="{TITLE_EN if en else "Maquette inverseur CMOS"}\\n{"group 21" if en else "groupe 21"}", fillcolor="#1E2761", fontsize=13];']
    for grp in groups():
        c, n_en, n_fr, own, key = grp
        g.append(f'g{c} [label="{c}  {n_en if en else n_fr}\\n{key}", fillcolor="{COL[own]}", fontsize=13]; root -> g{c};')
        kids = [t for t in tasks() if t[0].split(".")[0] == c]
        prev = f"g{c}"
        for k in kids:
            name = (k[1] if en else k[2]).replace('"', "'")
            import textwrap; name = "\\n".join(textwrap.wrap(name, 20))
            mark = " ✓" if k[8] == "done" else ""
            g.append(f't{k[0].replace(".", "_")} [label="{k[0]}  {name}{mark}", fillcolor="{COL[k[3]]}", fontsize=12, width=1.9];')
            g.append(f'{prev} -> t{k[0].replace(".", "_")} [style=invis];' if prev != f"g{c}" else f'g{c} -> t{k[0].replace(".", "_")};')
            if prev != f"g{c}": g.append(f'g{c} -> t{k[0].replace(".", "_")} [constraint=false, style=invis];')
            prev = f"t{k[0].replace('.', '_')}"
    g.append("}")
    path = f"/home/claude/v02/wbs_{lang}"
    open(path + ".dot", "w").write("\n".join(g))
    subprocess.run(["dot", "-Tpng", "-Gdpi=160", path + ".dot", "-o", path + ".png"], check=True)
    return path + ".png"

def wbs(lang):
    en = lang == "en"
    png = wbs_png(lang)
    d = docx.Document("/home/claude/zz/3 WBS_Template SH.docx")
    t = d.tables[0]
    set_cell(t.rows[0].cells[1], TITLE_EN if en else TITLE_FR)
    set_cell(t.rows[1].cells[1], "NJAPA Donald")
    set_cell(t.rows[2].cells[1], DATE_NUM)
    p = d.paragraphs[0]
    for r in list(p.runs): r._element.getparent().remove(r._element)
    p.add_run().add_picture(png, width=Inches(9.9))
    leg = d.paragraphs[0].insert_paragraph_before("") if False else None
    p.add_run().add_break(WD_BREAK.PAGE)
    h = d.add_paragraph(); hr = h.add_run("WBS Dictionary" if en else "Dictionnaire du WBS"); hr.bold = True; hr.font.size = Pt(14)
    hdr = ["WBS #", "Work package", "Owner", "Jira", "Start", "End", "Status"] if en else ["N° WBS", "Lot de travail", "Responsable", "Jira", "Début", "Fin", "État"]
    W = [0.6, 3.6, 0.9, 1.5, 0.95, 0.95, 1.1]
    tbl = d.add_table(rows=1, cols=len(hdr)); tbl.autofit = False
    try: tbl.style = d.styles["Table Grid"]
    except KeyError: pass
    for c, txt in zip(tbl.rows[0].cells, hdr):
        c.text = ""; r = c.paragraphs[0].add_run(txt); r.bold = True; r.font.size = Pt(9.5)
    P = PEOPLE if en else PEOPLE_FR
    for w in WBS:
        cells = tbl.add_row().cells
        if len(w) == 5:
            vals = [w[0], w[1] if en else w[2], P[w[3]], w[4], "", "", ""]
        else:
            vals = [w[0], w[1] if en else w[2], P[w[3]], w[4], w[5], w[6], STATUS[w[8]][0 if en else 1]]
        for c, txt in zip(cells, vals):
            r = c.paragraphs[0].add_run(txt); r.font.size = Pt(9.5)
            if len(w) == 5: r.bold = True
    fix_widths(tbl, W)
    tblPr = tbl._tbl.tblPr
    tw = tblPr.find(qn("w:tblW"))
    if tw is None: tw = OxmlElement("w:tblW"); tblPr.append(tw)
    tw.set(qn("w:w"), str(int(sum(W) * 1440))); tw.set(qn("w:type"), "dxa")
    lay = OxmlElement("w:tblLayout"); lay.set(qn("w:type"), "fixed"); tblPr.append(lay)
    for row in tbl.rows:
        for c in row.cells:
            for pp in c.paragraphs: pp.paragraph_format.left_indent = Inches(0); pp.paragraph_format.first_line_indent = Inches(0)
    h.paragraph_format.left_indent = Inches(0)
    note = ("Colour code: blue = Donald (project manager), green = Yahn (3D), orange = Adel (electronics), purple = whole team, grey = Louis (reviews, tests). "
            "✓ = done on 09/12/2026. Each work package is a Jira epic (KAN-1 to KAN-6); the codes in the Jira column link every package to its tasks. "
            "Dates and dependencies are those of the Gantt chart v0.2.") if en else \
           ("Code couleur : bleu = Donald (chef de projet), vert = Yahn (3D), orange = Adel (électronique), violet = toute l'équipe, gris = Louis (revues, tests). "
            "✓ = terminé au 09/12/2026. Chaque lot est un epic Jira (KAN-1 à KAN-6) ; la colonne Jira relie chaque lot à ses tâches. "
            "Les dates et dépendances sont celles du Gantt v0.2.")
    d.add_paragraph(note).paragraph_format.left_indent = Inches(0)
    if not en: tr_labels(d, {"Project Name:": "Nom du projet :", "Project Manager:": "Chef de projet :", "Date:": "Date :",
                             "[Insert appropriate disclaimer(s)]": "Document interne ISEN – groupe 21"})
    else: tr_labels(d, {"[Insert appropriate disclaimer(s)]": "ISEN internal document – group 21"})
    out = OUT + fname("3", "WBS", "WBS", "docx", lang); d.save(out); print(out)

# ---------------- 4. RACI ----------------
def raci(lang):
    en = lang == "en"
    from xlsxml import Book
    b = Book("/home/claude/zz/4 RASIC_Matrix.xlsx"); S = "xl/worksheets/sheet1.xml"
    b.set(S, "A1", ("RACI Matrix – " if en else "Matrice RACI – ") + (TITLE_EN if en else "Maquette inverseur CMOS") + " – group 21" * en + " – groupe 21" * (not en))
    for col, (a, f) in zip("BCDEFGHI", STAKE): b.set(S, f"{col}4", a if en else f)
    st_a = b.style_of(S, "A7")
    rows = []
    for w in WBS:
        if len(w) == 5: rows.append((f"{w[0]}  {(w[1] if en else w[2]).upper()}", None))
        else: rows.append((f"{w[0]}  {w[1] if en else w[2]}", RACI[w[0]]))
    rows.append(("", None))
    rows.append(("R = Responsible (does the work), A = Accountable (one per task, approves), C = Consulted, I = Informed, - = not involved" if en else
                 "R = Réalise, A = Approuve / rend des comptes (un seul par tâche), C = Consulté, I = Informé, - = non concerné", None))
    rows.append(("Version 0.2 – 09/12/2026 – task codes = WBS v0.2 and Jira (KAN)" if en else "Version 0.2 – 09/12/2026 – codes des tâches = WBS v0.2 et Jira (KAN)", None))
    for i, (label, letters) in enumerate(rows):
        r = 6 + i
        b.set(S, f"A{r}", label, style_from=st_a or "none")
        for k, col in enumerate("BCDEFGHI"):
            b.set(S, f"{col}{r}", (letters[k] if letters else ""), style_from=b.style_of(S, f"{col}7"))
    x = b.sheet(S)
    NS = "{http://schemas.openxmlformats.org/spreadsheetml/2006/main}"
    for el in x.iter(NS + "oddHeader"):
        if el.text: el.text = el.text.replace("<Project Name>", "CMOS Inverter Simulator && Scale Model")
    for el in x.iter(NS + "oddFooter"):
        if el.text: el.text = el.text.replace("Date Last Updated:", "Date Last Updated: 09/12/2026").replace("Version:", "Version: 0.2")
    out = OUT + fname("4", "RACI_Matrix", "MatriceRACI", "xlsx", lang); b.save(out); print(out)

for lang in ("en", "fr"):
    req(lang); wbs(lang); raci(lang)
