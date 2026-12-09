# -*- coding: utf-8 -*-
"""Analyse des risques (matrice + plans d'action) et Gantt + PERT – EN + FR, v0.2."""
import sys, datetime as dt, subprocess, textwrap
sys.path.insert(0, "/home/claude/v02")
from data import *; from content import *
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter as CL
from openpyxl.drawing.image import Image as XLImage
from openpyxl.worksheet.page import PageMargins
OUT = "/home/claude/v02/out/"
F = lambda c: PatternFill("solid", fgColor=c)
TH = Side(style="thin", color="999999"); BOX = Border(left=TH, right=TH, top=TH, bottom=TH)
HDR = F("1E2761"); WH = Font(name="Arial", bold=True, color="FFFFFF", size=10)
AR = Font(name="Arial", size=9); ARB = Font(name="Arial", size=9, bold=True)
WRAP = Alignment(wrap_text=True, vertical="top"); CEN = Alignment(horizontal="center", vertical="center", wrap_text=True)
def lvl(s): return ("High", "Élevé", "E06666") if s >= 9 else (("Medium", "Moyen", "F6B26B") if s >= 4 else ("Low", "Faible", "93C47D"))

def page(ws, title_rows=None, fit_w=1):
    ws.page_setup.orientation = "landscape"; ws.page_setup.paperSize = ws.PAPERSIZE_A4
    ws.page_setup.fitToWidth = fit_w; ws.page_setup.fitToHeight = 0; ws.sheet_properties.pageSetUpPr.fitToPage = True
    ws.page_margins = PageMargins(left=0.4, right=0.4, top=0.5, bottom=0.5)
    if title_rows: ws.print_title_rows = title_rows

def title(ws, text, sub, ncol):
    ws["A1"] = text; ws["A1"].font = Font(name="Arial", bold=True, size=14, color="1E2761")
    ws["A2"] = sub; ws["A2"].font = Font(name="Arial", italic=True, size=9, color="555555")
    ws.merge_cells(start_row=1, start_column=1, end_row=1, end_column=ncol)
    ws.merge_cells(start_row=2, start_column=1, end_row=2, end_column=ncol)

def header(ws, row, labels, widths=None):
    for i, l in enumerate(labels, 1):
        c = ws.cell(row, i, l); c.fill = HDR; c.font = WH; c.alignment = CEN; c.border = BOX
        if widths: ws.column_dimensions[CL(i)].width = widths[i - 1]

# ======================= RISQUES =======================
def risks(lang):
    en = lang == "en"; k = 0 if en else 1
    wb = Workbook()
    # ---- 1. registre / matrice
    ws = wb.active; ws.title = "Risk register" if en else "Registre des risques"
    title(ws, ("Risk Analysis Matrix – " if en else "Matrice d'analyse des risques – ") + (TITLE_EN if en else "Maquette inverseur CMOS") + (" – group 21" if en else " – groupe 21"),
          ("Version 0.2 – 09/12/2026 – owner: Donald NJAPA – Jira KAN-15. Score = Probability (1-4) × Impact (1-4); High ≥ 9, Medium 4-8, Low ≤ 3." if en else
           "Version 0.2 – 09/12/2026 – responsable : Donald NJAPA – Jira KAN-15. Criticité = Probabilité (1-4) × Impact (1-4) ; élevé ≥ 9, moyen 4-8, faible ≤ 3."), 11)
    H = (["ID", "Type", "Risk", "Cause", "Consequence", "P (1-4)", "I (1-4)", "Score P×I", "Level", "Owner", "Status"] if en else
         ["ID", "Typologie", "Risque", "Cause", "Conséquence", "P (1-4)", "I (1-4)", "Criticité P×I", "Niveau", "Responsable", "Statut"])
    header(ws, 4, H, [6, 13, 30, 30, 30, 7, 7, 9, 9, 11, 11])
    for i, r in enumerate(RISKS):
        row = 5 + i
        vals = [r[0], r[1 + k], r[3 + k], r[5 + k], r[7 + k], r[9], r[10], f"=F{row}*G{row}", None, r[15], r[21 + k]]
        for j, v in enumerate(vals, 1):
            c = ws.cell(row, j, v); c.font = AR; c.alignment = WRAP if j in (3, 4, 5) else CEN; c.border = BOX
        s = r[9] * r[10]; L = lvl(s)
        ws.cell(row, 9, f'=IF(H{row}>=9,"{"High" if en else "Élevé"}",IF(H{row}>=4,"{"Medium" if en else "Moyen"}","{"Low" if en else "Faible"}"))').fill = F(L[2])
        ws.cell(row, 8).fill = F(L[2]); ws.cell(row, 8).font = ARB
        ws.row_dimensions[row].height = 48
    n = len(RISKS); last = 4 + n
    r0 = last + 2
    ws.cell(r0, 1, "Typology:" if en else "Typologie :").font = ARB
    types = sorted(set(r[1 + k] for r in RISKS))
    for i, t in enumerate(types):
        ws.cell(r0 + 1 + i, 2, t).font = AR
        ws.cell(r0 + 1 + i, 3, f'=COUNTIF($B$5:$B${last},B{r0+1+i})').font = AR
    ws.cell(r0, 5, "Summary:" if en else "Synthèse :").font = ARB
    for i, (lab, col) in enumerate([("High" if en else "Élevé", "E06666"), ("Medium" if en else "Moyen", "F6B26B"), ("Low" if en else "Faible", "93C47D")]):
        a = ws.cell(r0 + 1 + i, 5, lab); a.fill = F(col); a.font = ARB
        ws.cell(r0 + 1 + i, 6, f'=COUNTIF($I$5:$I${last},E{r0+1+i})').font = AR
    ws.freeze_panes = "C5"; page(ws, "4:4")

    # ---- 2. heat map (probabilité × impact)
    hm = wb.create_sheet("Heat map" if en else "Carte de chaleur")
    title(hm, "Risk matrix: probability × impact (before → after actions)" if en else "Matrice des risques : probabilité × impact (avant → après actions)",
          "Each cell lists the risks at that position before actions (bold) and after actions (italic, residual)." if en else
          "Chaque case liste les risques à cette position avant actions (gras) et après actions (italique, risque résiduel).", 7)
    hm.column_dimensions["A"].width = 16; hm.column_dimensions["B"].width = 14
    for c in "CDEF": hm.column_dimensions[c].width = 22
    hm.cell(4, 3, "Impact →").font = ARB
    Ilab = (["1 Minor", "2 Moderate", "3 Major", "4 Critical"] if en else ["1 Mineur", "2 Modéré", "3 Majeur", "4 Critique"])
    Plab = (["4 Very likely", "3 Likely", "2 Possible", "1 Unlikely"] if en else ["4 Très probable", "3 Probable", "2 Possible", "1 Peu probable"])
    for j, l in enumerate(Ilab): c = hm.cell(5, 3 + j, l); c.fill = HDR; c.font = WH; c.alignment = CEN
    hm.cell(6, 1, "Probability ↓" if en else "Probabilité ↓").font = ARB
    for i, p in enumerate([4, 3, 2, 1]):
        c = hm.cell(6 + i, 2, Plab[i]); c.fill = HDR; c.font = WH; c.alignment = CEN
        hm.row_dimensions[6 + i].height = 62
        for j, imp in enumerate([1, 2, 3, 4]):
            before = [r[0] for r in RISKS if r[9] == p and r[10] == imp]
            after = [r[0] for r in RISKS if r[23] == p and r[24] == imp]
            txt = ""
            if before: txt += " ".join(before)
            if after: txt += ("\n" if txt else "") + "(" + " ".join(after) + ")"
            c = hm.cell(6 + i, 3 + j, txt); c.alignment = CEN; c.border = BOX; c.font = ARB
            c.fill = F(lvl(p * imp)[2])
    hm.cell(11, 2, ("Bold = before actions; (in brackets) = residual risk after the action plan." if en else
                    "Sans parenthèses = avant actions ; (entre parenthèses) = risque résiduel après le plan d'action.")).font = AR
    page(hm)

    # ---- 3. plans d'action individualisés
    ap = wb.create_sheet("Action plans" if en else "Plans d'action")
    title(ap, "Risk responses: individual action plan per risk" if en else "Réponses aux risques : plan d'action individualisé par risque",
          "Strategy: Avoid / Mitigate / Transfer / Accept. The residual score is the expected score once the actions are done." if en else
          "Stratégie : Éviter / Réduire / Transférer / Accepter. La criticité résiduelle est celle attendue une fois les actions réalisées.", 10)
    H2 = (["ID", "Risk", "Score", "Strategy", "Preventive actions", "Owner", "Deadline", "Trigger (warning sign)", "Contingency plan", "Residual P×I"] if en else
          ["ID", "Risque", "Criticité", "Stratégie", "Actions préventives", "Responsable", "Échéance", "Signal d'alerte", "Plan de secours", "Criticité résiduelle"])
    header(ap, 4, H2, [6, 24, 8, 10, 40, 11, 12, 24, 30, 10])
    for i, r in enumerate(RISKS):
        row = 5 + i
        dl = r[16] if r[16] not in ("Weekly", "Hebdomadaire") else ("Weekly" if en else "Hebdomadaire")
        vals = [r[0], r[3 + k], r[9] * r[10], r[11 + k], r[13 + k], r[15], dl, r[17 + k], r[19 + k], r[23] * r[24]]
        for j, v in enumerate(vals, 1):
            c = ap.cell(row, j, v); c.font = AR; c.border = BOX; c.alignment = CEN if j in (1, 3, 4, 6, 7, 10) else WRAP
        ap.cell(row, 3).fill = F(lvl(r[9] * r[10])[2]); ap.cell(row, 10).fill = F(lvl(r[23] * r[24])[2])
        ap.row_dimensions[row].height = 58
    ap.freeze_panes = "C5"; page(ap, "4:4")
    out = OUT + fname("5", "RiskAnalysis", "AnalyseRisques", "xlsx", lang); wb.save(out); print(out)

# ======================= GANTT + PERT =======================
def schedule():
    T = {t[0]: t for t in tasks()}
    ES = {c: D(t[5]) for c, t in T.items()}; EF = {c: D(t[6]) for c, t in T.items()}
    succ = {c: [] for c in T}
    for c, t in T.items():
        for p in t[7]: succ[p].append(c)
    end = max(EF.values())
    LF = {}
    def lf(c):
        if c in LF: return LF[c]
        LF[c] = min([lf(s) - (EF[s] - ES[s]) - dt.timedelta(days=1) for s in succ[c]] or [end]) if succ[c] else end
        return LF[c]
    for c in T: lf(c)
    slack = {c: (LF[c] - EF[c]).days for c in T}
    return T, succ, slack

CRIT = ["2.2", "2.4", "2.5", "4.4", "4.5", "3.5", "5.3", "5.4", "6.2"]
CHAIN = "2.2 → 2.4 → 2.5 → 4.4 → (4.5 ∥ 3.5) → 5.3 → 5.4 → 6.2"

def gantt(lang):
    en = lang == "en"; k = 1 if en else 2
    T, succ, slack = schedule()
    wb = Workbook(); ws = wb.active; ws.title = "Gantt"
    title(ws, ("Gantt chart – " if en else "Diagramme de Gantt – ") + (TITLE_EN if en else "Maquette inverseur CMOS") + (" – group 21" if en else " – groupe 21"),
          ("Version 0.2 – 09/12/2026 – one column per week (Monday). Red bars = critical path. ◆ = milestone. Source of truth: Jira timeline (KAN)." if en else
           "Version 0.2 – 09/12/2026 – une colonne par semaine (lundi). Barres rouges = chemin critique. ◆ = jalon. Référence : chronologie Jira (KAN)."), 9)
    H = (["WBS", "Task", "Owner", "Jira", "Start", "End", "Days", "Predecessors", "Status"] if en else
         ["WBS", "Tâche", "Responsable", "Jira", "Début", "Fin", "Jours", "Prédécesseurs", "État"])
    header(ws, 4, H, [6, 36, 10, 13, 10, 10, 6, 12, 10])
    start = dt.date(2026, 11, 16); weeks = []
    w = start
    while w <= dt.date(2027, 6, 7): weeks.append(w); w += dt.timedelta(days=7)
    for j, wk in enumerate(weeks):
        col = 10 + j; ws.column_dimensions[CL(col)].width = 3.2
        c = ws.cell(4, col, wk.strftime("%d/%m")); c.font = Font(name="Arial", size=7, bold=True, color="FFFFFF"); c.fill = HDR
        c.alignment = Alignment(text_rotation=90, horizontal="center")
        m = ws.cell(3, col, wk.strftime("%b") if wk.day <= 7 else ""); m.font = Font(name="Arial", size=7, bold=True)
    ws.row_dimensions[4].height = 38
    P = PEOPLE if en else PEOPLE_FR
    BAR = {"donald": "3B6FB6", "yahn": "2E8B57", "adel": "D9822B", "team": "7B5EA7", "louis": "888888"}
    today = dt.date(2026, 12, 9)
    row = 5
    for wbs in WBS:
        if len(wbs) == 5:
            c = ws.cell(row, 1, wbs[0]); ws.cell(row, 2, wbs[k].upper()); ws.cell(row, 4, wbs[4])
            for j in range(1, 10 + len(weeks)): ws.cell(row, j).fill = F("D9DEEF"); ws.cell(row, j).font = ARB
            row += 1; continue
        c0, s, e = wbs[0], D(wbs[5]), D(wbs[6])
        vals = [c0, wbs[k], P[wbs[3]], wbs[4], s, e, f"=F{row}-E{row}+1", ", ".join(wbs[7]), STATUS[wbs[8]][0 if en else 1]]
        for j, v in enumerate(vals, 1):
            c = ws.cell(row, j, v); c.font = AR; c.border = BOX
            c.alignment = WRAP if j == 2 else CEN
            if j in (5, 6): c.number_format = "dd/mm/yy"
        crit = c0 in CRIT
        for jj, wk in enumerate(weeks):
            we = wk + dt.timedelta(days=6)
            if s <= we and e >= wk:
                c = ws.cell(row, 10 + jj)
                if wbs[8] == "milestone" and s == e: c.value = "◆"; c.font = Font(name="Arial", size=9, bold=True, color="C00000"); c.alignment = CEN
                else: c.fill = F("C00000" if crit else BAR[wbs[3]])
            if wk <= today <= we: ws.cell(row, 10 + jj).border = Border(left=Side(style="medium", color="FF0000"))
        if crit: ws.cell(row, 2).font = Font(name="Arial", size=9, bold=True, color="C00000")
        row += 1
    row += 1
    legend = ([("C00000", "Critical path"), ("3B6FB6", "Donald"), ("2E8B57", "Yahn"), ("D9822B", "Adel"), ("7B5EA7", "Team"), ("888888", "Louis")] if en else
              [("C00000", "Chemin critique"), ("3B6FB6", "Donald"), ("2E8B57", "Yahn"), ("D9822B", "Adel"), ("7B5EA7", "Équipe"), ("888888", "Louis")])
    ws.cell(row, 2, "Legend:" if en else "Légende :").font = ARB
    for i, (col, lab) in enumerate(legend):
        ws.cell(row + 1 + i, 1).fill = F(col); ws.cell(row + 1 + i, 2, lab).font = AR
    ws.cell(row + 1, 4, ("Red line = today (09/12/2026). Christmas holidays 19/12/2026 – 03/01/2027: only the component order runs." if en else
                         "Trait rouge = aujourd'hui (09/12/2026). Vacances de Noël du 19/12/2026 au 03/01/2027 : seule la commande des composants avance.")).font = AR
    ws.freeze_panes = "C5"; page(ws, "3:4")

    # ---- PERT sheet: table + image
    pt = wb.create_sheet("PERT")
    title(pt, ("PERT network and critical path" if en else "Réseau PERT et chemin critique"),
          ("Critical path: " if en else "Chemin critique : ") + CHAIN + (" (zero slack: any delay moves the S7 jury)." if en else " (marge nulle : tout retard décale le jury S7)."), 8)
    H = (["WBS", "Task", "Start", "End", "Predecessors", "Successors", "Free slack to S7 (days)", "Critical"] if en else
         ["WBS", "Tâche", "Début", "Fin", "Prédécesseurs", "Successeurs", "Marge (jours)", "Critique"])
    header(pt, 4, H, [6, 36, 10, 10, 14, 14, 12, 9])
    r = 5
    for c0, t in T.items():
        sl = 0 if c0 in CRIT else None
        vals = [c0, t[k], D(t[5]), D(t[6]), ", ".join(t[7]) or "-", ", ".join(succ[c0]) or "-", "", ("Yes" if en else "Oui") if c0 in CRIT else ""]
        for j, v in enumerate(vals, 1):
            c = pt.cell(r, j, v); c.font = AR; c.border = BOX; c.alignment = WRAP if j == 2 else CEN
            if j in (3, 4): c.number_format = "dd/mm/yy"
        if c0 in CRIT:
            for j in range(1, 9): pt.cell(r, j).fill = F("F4CCCC")
        r += 1
    png = pert_png(lang)
    img = XLImage(png); ratio = 1200 / img.width; img.width = 1200; img.height = int(img.height * ratio)
    pt.add_image(img, f"J4")
    page(pt, "4:4")
    out = OUT + fname("6", "Gantt_PERT", "Gantt_PERT", "xlsx", lang); wb.save(out); print(out)
    return png

def pert_png(lang):
    en = lang == "en"; k = 1 if en else 2
    T, succ, slack = schedule()
    g = ['digraph P { rankdir=LR; nodesep=0.15; ranksep=0.45; bgcolor=white;',
         'node [shape=record, fontname="Arial", fontsize=10, style=filled, fillcolor="#EEF1F8", color="#1E2761"]; edge [color="#555555", arrowsize=0.6];']
    for c0, t in T.items():
        crit = c0 in CRIT
        name = "\\n".join(textwrap.wrap(t[k], 22)).replace("|", "/").replace("{", "(").replace("}", ")").replace("<", "").replace(">", "")
        lab = f"{{{c0}|{name}|{D(t[5]).strftime('%d/%m')} → {D(t[6]).strftime('%d/%m')}}}"
        g.append(f'"{c0}" [label="{lab}" {", fillcolor=\"#F4CCCC\", color=\"#C00000\", penwidth=2" if crit else ""}];')
    for c0, t in T.items():
        for p in t[7]:
            crit = p in CRIT and c0 in CRIT
            g.append(f'"{p}" -> "{c0}" {"[color=\"#C00000\", penwidth=2.5]" if crit else ""};')
    g.append("}")
    path = f"/home/claude/v02/pert_{lang}"
    open(path + ".dot", "w").write("\n".join(g))
    subprocess.run(["dot", "-Tpng", "-Gdpi=130", path + ".dot", "-o", path + ".png"], check=True)
    subprocess.run(["dot", "-Tpdf", path + ".dot", "-o", OUT + fname("6", "PERT", "PERT", "pdf", lang)], check=True)
    return path + ".png"

for lang in ("en", "fr"):
    risks(lang); gantt(lang)
