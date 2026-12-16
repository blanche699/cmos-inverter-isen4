# -*- coding: utf-8 -*-
"""Génère les reportings hebdomadaires du projet CMOS (groupe 21).

Sorties, à partir de data_reportings.py :
  1. docs/reportings/Reporting_Sxx_Projet_CMOS.pdf         fiche A4 (frise + diagramme Jira)
  2. docs/gestion-projet/fr/..._Reporting_Hebdomadaire_S38-Sxx.xlsx/.pdf   modèle ISEN, un onglet par semaine
  3. docs/gestion-projet/en/..._5.2_ProjectStatusReporting_S38-Sxx.pptx/.pdf  modèle ISEN, une diapo par semaine
  4. docs/reportings/isen-hebdo/XX_EmbeddedSystems_CMOS_WeeklyReporting_Sxx.pdf  la diapo de la semaine seule

Usage : python3 tools/reportings/gen_reportings.py   (depuis la racine du dépôt ; LibreOffice requis)
"""
import copy, glob, os, shutil, subprocess, sys, tempfile
from datetime import date, timedelta

sys.path.insert(0, os.path.dirname(__file__))
from data_reportings import WEEKS, GENERATED_ON

from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.pdfgen import canvas
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.lib.utils import simpleSplit

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
REP = os.path.join(ROOT, "docs", "reportings")
GP = os.path.join(ROOT, "docs", "gestion-projet")

pdfmetrics.registerFont(TTFont("DV", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"))
pdfmetrics.registerFont(TTFont("DVB", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"))

INK = colors.HexColor("#1f2430"); GREY = colors.HexColor("#5f6675")
BLUE = colors.HexColor("#2251cc"); LIGHT = colors.HexColor("#9fb3e6"); TRACK = colors.HexColor("#d9dde6")
GREEN = colors.HexColor("#21875a"); PURPLE = colors.HexColor("#7a46c7"); RED = colors.HexColor("#c8372d")
OWNER_COL = {"donald": colors.HexColor("#2251cc"), "yahn": colors.HexColor("#21875a"),
             "adel": colors.HexColor("#b26b00"), "louis": colors.HexColor("#0f8f9c"),
             "equipe": colors.HexColor("#7a46c7"), "client": colors.HexColor("#c8372d")}
OWNER_NAME = {"donald": "Donald", "yahn": "Yahn", "adel": "Adel", "louis": "Louis", "equipe": "Équipe", "client": "Client"}
MOIS = ["janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."]

def d(x): return x.strftime("%d/%m/%Y")

# ---------------------------------------------------------------- 1. fiche A4
def frise(c, x, y, w, wk):
    a, b = date(2026, 9, 16), date(2027, 6, 4)
    span = (b - a).days
    X = lambda t: x + w * (t - a).days / span
    c.setFillColor(colors.HexColor("#f3f5f9")); c.rect(x - 14, y - 34, w + 28, 92, stroke=0, fill=1)
    c.setFillColor(TRACK); c.roundRect(x, y, w, 9, 3, stroke=0, fill=1)
    c.setFillColor(LIGHT); c.rect(x, y, X(wk["start"]) - x, 9, stroke=0, fill=1)
    c.setFillColor(BLUE); c.rect(X(wk["start"]), y, max(4, X(wk["end"] + timedelta(1)) - X(wk["start"])), 9, stroke=0, fill=1)
    jal = [("Kick-off", date(2026, 9, 16), 1), ("Mi-parcours", date(2026, 12, 17), -1), ("Recette S7", date(2027, 2, 10), 1),
           ("Jury S7", date(2027, 2, 12), -1), ("Livrables", date(2027, 5, 30), 1), ("Recette S8", date(2027, 6, 3), -1)]
    for lab, t, side in jal:
        px = X(t); c.setFillColor(PURPLE)
        p = c.beginPath(); p.moveTo(px, y + 9.5); p.lineTo(px + 4.5, y + 4.5); p.lineTo(px, y - 0.5); p.lineTo(px - 4.5, y + 4.5); p.close()
        c.drawPath(p, stroke=0, fill=1)
        c.setFillColor(GREY); c.setFont("DV", 6.3)
        ty = y + 26 if side > 0 else y - 13
        c.drawCentredString(px, ty, lab); c.drawCentredString(px, ty - 8, t.strftime("%d/%m"))
    c.setFont("DV", 6.3)
    m = date(2026, 10, 1)
    while m <= date(2027, 6, 1):
        c.drawCentredString(X(m), y - 30, MOIS[m.month - 1])
        m = date(m.year + (m.month // 12), m.month % 12 + 1, 1)

def gantt(c, x, y_top, w, wk):
    a = wk["start"]  # 4 semaines à partir du lundi de la fiche
    b = a + timedelta(days=28)
    rows = wk["gantt"]; lw = 112; rh = 13
    h = 22 + rh * len(rows) + 22
    c.setFillColor(colors.HexColor("#f6f7fa")); c.rect(x - 8, y_top - h, w + 16, h, stroke=0, fill=1)
    gx, gw = x + lw, w - lw
    X = lambda t: gx + gw * min(max((t - a).days, 0), 28) / 28
    c.setFont("DV", 6.3)
    for i in range(5):
        t = a + timedelta(days=7 * i); px = gx + gw * i / 4
        c.setStrokeColor(TRACK); c.setLineWidth(0.5); c.line(px, y_top - 12, px, y_top - h + 20)
        c.setFillColor(GREY); c.drawString(px + 2, y_top - 9, t.strftime("%d/%m"))
    today = date(2026, 12, 16) if wk["num"] == 51 else None
    if today and a <= today <= b:
        c.setStrokeColor(RED); c.line(X(today), y_top - 12, X(today), y_top - h + 20)
        c.setFillColor(RED); c.drawString(X(today) + 2, y_top - h + 22, "aujourd'hui")
    for i, (lab, own, s, e) in enumerate(rows):
        yy = y_top - 22 - rh * i
        c.setFillColor(INK); c.setFont("DV", 6.3); c.drawRightString(gx - 6, yy - 3, lab)
        col = OWNER_COL[own]; c.setFillColor(col)
        if e < a or s > b: continue
        if s == e:
            px = X(s); p = c.beginPath(); p.moveTo(px, yy + 4.5); p.lineTo(px + 4.5, yy); p.lineTo(px, yy - 4.5); p.lineTo(px - 4.5, yy); p.close(); c.drawPath(p, stroke=0, fill=1)
        else:
            x0, x1 = X(s), X(e + timedelta(1)); c.rect(x0, yy - 4.5, max(3, x1 - x0), 9, stroke=0, fill=1)
    lx = x + w - 4; c.setFont("DV", 6.3)
    used = []
    for _, o, _, _ in rows:
        if o not in used: used.append(o)
    for o in reversed(used):
        tw = pdfmetrics.stringWidth(OWNER_NAME[o], "DV", 6.3)
        lx -= tw; c.setFillColor(INK); c.drawString(lx, y_top - h + 6, OWNER_NAME[o])
        lx -= 14; c.setFillColor(OWNER_COL[o]); c.rect(lx, y_top - h + 5, 11, 6, stroke=0, fill=1); lx -= 10
    return h, a, b

def section(c, x, y, w, title, col, items):
    lines = []
    for it in items:
        lines += [("• " if j == 0 else "   ") + l for j, l in enumerate(simpleSplit(it, "DV", 8.2, w - 14))]
    h = 15 + 11.3 * len(lines)
    c.setFillColor(col); c.rect(x - 7, y - h + 4, 2, h, stroke=0, fill=1)
    c.setFont("DVB", 9.5); c.drawString(x, y - 6, title)
    c.setFillColor(INK); c.setFont("DV", 8.2)
    for i, l in enumerate(lines): c.drawString(x, y - 19 - 11.3 * i, l)
    return h + 5

def fiche_a4(wk):
    out = os.path.join(REP, f"Reporting_S{wk['num']}_Projet_CMOS.pdf")
    c = canvas.Canvas(out, pagesize=A4); W, H = A4
    c.setTitle(f"Reporting hebdomadaire · Semaine {wk['num']}"); c.setAuthor("Projet CMOS ISEN4, groupe 21")
    x, w = 50, W - 100
    c.setFillColor(BLUE); c.rect(44, H - 30, W - 88, 3, stroke=0, fill=1)
    c.setFillColor(INK); c.setFont("DVB", 17); c.drawString(x, H - 60, f"Reporting hebdomadaire · Semaine {wk['num']}")
    sub = f"Du {d(wk['start'])} au {d(wk['end'])} · Planning complet dans Jira · Équipe : {wk['team']}"
    c.setFillColor(GREY); c.setFont("DV", 8.2)
    for i, l in enumerate(simpleSplit(sub, "DV", 8.2, w)): c.drawString(x, H - 74 - 10 * i, l)
    frise(c, x + 30, H - 150, w - 60, wk)
    c.setFont("DV", 7); c.setFillColor(GREY)
    c.drawString(x, H - 196, "Frise du projet : en bleu foncé la période de cette fiche, en bleu clair le travail déjà fait, losanges = jalons.")
    c.setFillColor(INK); c.setFont("DVB", 9.6)
    y = H - 214
    for l in simpleSplit(wk["headline"], "DVB", 9.6, w): c.drawString(x, y, l); y -= 13
    y -= 4
    y -= section(c, x + 2, y, w, "Réalisé", GREEN, wk["done"])
    y -= section(c, x + 2, y, w, "En cours", BLUE, wk["ongoing"])
    gh, a, b = gantt(c, x + 8, y - 4, w - 8, wk)
    y -= gh + 8
    c.setFont("DV", 7); c.setFillColor(GREY)
    c.drawString(x, y - 2, f"4 semaines dans Jira (du {a.strftime('%d/%m')} au {b.strftime('%d/%m')}) ; les dates viennent des échéances des tickets.")
    y -= 14
    y -= section(c, x + 2, y, w, "À faire ensuite", PURPLE, wk["planned"])
    y -= section(c, x + 2, y, w, "Points bloquants et risques", RED, wk["risks"] + ["Alerte : " + a_[0].lower() + a_[1:] for a_ in wk["alerts"]])
    if y < 50: raise SystemExit(f"S{wk['num']} : la fiche dépasse la page ({y:.0f})")
    c.setFont("DV", 6.8); c.setFillColor(GREY)
    c.drawString(x - 6, 26, "Projet technique ISEN4 · Inverseur CMOS · groupe 21 · Chef de projet : Donald")
    c.drawRightString(W - 44, 26, f"Reporting du {wk['report_date']}" + ("" if wk['report_date'] == GENERATED_ON else f" · reconstitué le {GENERATED_ON} (Jira + GitHub)"))
    c.showPage(); c.save(); return out

# ---------------------------------------------------------------- 2. Excel ISEN (FR)
def excel(last):
    import openpyxl, datetime as dt
    src = sorted(glob.glob(os.path.join(GP, "fr", "XX_EmbeddedSystems_CMOS_Reporting_Hebdomadaire_S38-S*.xlsx")))[-1]
    wb = openpyxl.load_workbook(src)
    for wk in WEEKS:
        name = f"S{wk['num']}"
        if name in wb.sheetnames: del wb[name]
        ws = wb.copy_worksheet(wb["S48"]); ws.title = name
        ws.print_area = f"A1:F29"
        ws.page_setup.orientation = wb["S48"].page_setup.orientation
        ws.page_setup.fitToWidth = 1; ws.sheet_properties.pageSetUpPr.fitToPage = True
        ws["C5"] = dt.datetime.combine(wk["start"], dt.time())
        ws["A9"] = "\n".join(["- " + t for t in wk["done"]] + ["- En cours : " + t for t in wk["ongoing"]])
        for r in range(14, 19):
            for col in "BCDE": ws[f"{col}{r}"] = None
        for i, (lab, p, p1) in enumerate(wk["milestones"]):
            r = 14 + i
            if r > 16:
                for col in "BCDE": ws[f"{col}{r}"]._style = copy.copy(ws[f"{col}16"]._style)
            ws[f"B{r}"] = i + 1; ws[f"C{r}"] = lab; ws[f"D{r}"] = p; ws[f"E{r}"] = p1
            ws[f"D{r}"].number_format = ws[f"E{r}"].number_format = "0%"
        ws["A21"] = "\n".join("- " + t for t in wk["risks"])
        ws["A25"] = "\n".join("- " + t for t in wk["planned"])
        ws["A29"] = "\n".join(["- " + t for t in wk["alerts"]] +
                              [f"- Reporting reconstitué le {GENERATED_ON} à partir de Jira et GitHub ; pourcentages estimés, à valider par Donald"])
        def hgt(txt): return 14 * sum(1 + len(l) // 95 for l in txt.split("\n")) + 12
        for r in (9, 21, 25, 29): ws.row_dimensions[r].height = max(66, hgt(ws[f"A{r}"].value))
    dst = os.path.join(GP, "fr", f"XX_EmbeddedSystems_CMOS_Reporting_Hebdomadaire_S38-S{last}.xlsx")
    wb.save(dst)
    if src != dst: os.remove(src); old_pdf = src[:-5] + ".pdf"; os.path.exists(old_pdf) and os.remove(old_pdf)
    return dst

# ---------------------------------------------------------------- 3. PowerPoint ISEN
def set_items(shape, items):
    """items : liste de textes ; un texte qui commence par '#' est un titre en gras."""
    txb = shape.text_frame._txBody
    ps = txb.findall("{http://schemas.openxmlformats.org/drawingml/2006/main}p")
    def is_bold(p):
        r = p.find(".//{http://schemas.openxmlformats.org/drawingml/2006/main}rPr")
        return r is not None and r.get("b") == "1"
    head = next((p for p in ps if is_bold(p)), ps[0]); item = next((p for p in ps if not is_bold(p)), ps[0])
    head, item = copy.deepcopy(head), copy.deepcopy(item)
    for p in ps: txb.remove(p)
    A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
    for t in items:
        tpl = head if t.startswith("#") else item
        p = copy.deepcopy(tpl)
        runs = p.findall(A + "r")
        for r in runs[1:]: p.remove(r)
        for br in p.findall(A + "br"): p.remove(br)
        runs[0].find(A + "t").text = t.lstrip("#")
        txb.append(p)

def set_title(shape, txt):
    A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
    runs = shape.text_frame._txBody.findall(f".//{A}r")
    runs[-1].find(A + "t").text = txt

def pptx(last):
    from pptx import Presentation
    src = sorted(glob.glob(os.path.join(GP, "en", "XX_EmbeddedSystems_CMOS_5.2_ProjectStatusReporting_S38-S*.pptx")))[-1]
    prs = Presentation(src)
    base = list(prs.slides)[5]  # diapo S48
    for wk in WEEKS:
        s = prs.slides.add_slide(base.slide_layout)
        for ph in list(s.placeholders): ph._element.getparent().remove(ph._element)
        for el in base.shapes._spTree.iterchildren():
            if el.tag.endswith("}nvGrpSpPr") or el.tag.endswith("}grpSpPr"): continue
            s.shapes._spTree.append(copy.deepcopy(el))
        by = {sh.name: sh for sh in s.shapes}
        set_title(by["Rectangle 44"], f"Semaine {wk['num']} – {wk['start'].strftime('%d/%m')} au {d(wk['end'])}")
        set_items(by["AutoShape 3"], ["#Réalisé :"] + wk.get("slide_done", wk["done"]) + ["#En cours :"] + wk.get("slide_ongoing", wk["ongoing"]))
        set_items(by["AutoShape 6"], wk["planned"])
        set_items(by["AutoShape 66"], wk["risks"])
        dec = []
        for t in wk["decisions"]:
            k, _, v = t.partition(" : ")
            hdr = "#Prises :" if k.startswith("Prise") else "#En attente :"
            if hdr not in dec: dec.append(hdr)
            dt_ = k[k.find("(") + 1:k.find(")")] if "(" in k else ""
            dec.append(v[0].upper() + v[1:] + (f" ({dt_})" if dt_ else ""))
        set_items(by["AutoShape 9"], dec)
        set_items(by["AutoShape 8"], wk["alerts"] + [f"Reconstitué le {GENERATED_ON} (Jira + GitHub)"])
    dst = os.path.join(GP, "en", f"XX_EmbeddedSystems_CMOS_5.2_ProjectStatusReporting_S38-S{last}.pptx")
    prs.save(dst)
    if src != dst: os.remove(src); old = src[:-5] + ".pdf"; os.path.exists(old) and os.remove(old)
    return dst

def to_pdf(path):
    out = os.path.dirname(path)
    subprocess.run(["soffice", "--headless", "--convert-to", "pdf", "--outdir", out, path], check=True,
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return path.rsplit(".", 1)[0] + ".pdf"

def split_slides(pdf):
    from pypdf import PdfReader, PdfWriter
    r = PdfReader(pdf); n = len(r.pages)
    for i, wk in enumerate(WEEKS):
        w = PdfWriter(); w.add_page(r.pages[n - len(WEEKS) + i])
        w.write(os.path.join(REP, "isen-hebdo", f"XX_EmbeddedSystems_CMOS_WeeklyReporting_S{wk['num']}.pdf"))

if __name__ == "__main__":
    last = WEEKS[-1]["num"]
    for wk in WEEKS: print(fiche_a4(wk))
    x = excel(last); print(x, to_pdf(x))
    p = pptx(last); pp = to_pdf(p); print(p, pp)
    split_slides(pp)
