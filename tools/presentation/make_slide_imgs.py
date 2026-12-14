# -*- coding: utf-8 -*-
"""Images grand format pour les slides : Gantt jusqu'au jury S7, PERT simplifié (EN + FR)."""
import sys, datetime as dt, subprocess, textwrap
sys.path.insert(0, "/home/claude/v02")
from data import *
import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt, matplotlib.dates as md
from matplotlib.patches import Patch
T = {t[0]: t for t in tasks()}
COL = {"donald": "#3B6FB6", "yahn": "#2E8B57", "adel": "#D9822B", "team": "#7B5EA7", "louis": "#888888"}
CRIT = ["2.2", "2.4", "2.5", "4.4", "4.5", "3.5", "5.3", "5.4", "6.2"]
SEL = ["1.2", "1.5", "1.6", "6.1", "2.1", "2.2", "2.4", "2.5", "2.6", "3.2", "3.4", "3.5", "4.1", "4.2", "4.3", "4.4", "4.5", "5.1", "5.2", "5.3", "5.4", "6.2"]

def gantt(lang):
    en = lang == "en"; k = 1 if en else 2
    P = PEOPLE if en else PEOPLE_FR
    fig, ax = plt.subplots(figsize=(16, 6.3), dpi=130)
    plt.rcParams["font.family"] = "DejaVu Sans"
    for i, c in enumerate(SEL):
        t = T[c]; s, e = D(t[5]), D(t[6]) + dt.timedelta(days=1)
        y = len(SEL) - i
        if t[8] == "milestone" and t[5] == t[6]:
            ax.plot(md.date2num(s) + .5, y, marker="D", ms=13, color="#C00000", zorder=5)
        else:
            crit = c in CRIT
            ax.barh(y, (e - s).days, left=md.date2num(s), height=0.62, color=COL[t[3]], edgecolor="#C00000" if crit else "white",
                    linewidth=2.6 if crit else 0.5, alpha=0.55 if t[8] == "done" else 1)
        name = textwrap.shorten(t[k], 30, placeholder="…")
        ax.text(md.date2num(dt.date(2026, 11, 22)), y, f"{c}  {name}  ({P[t[3]]})", ha="right", va="center", fontsize=12,
                color="#C00000" if c in CRIT else "#222831", fontweight="bold" if c in CRIT else "normal")
    hol = (dt.date(2026, 12, 19), dt.date(2027, 1, 4))
    ax.axvspan(md.date2num(hol[0]), md.date2num(hol[1]), color="#E5E7EB", zorder=0)
    ax.text(md.date2num(dt.date(2026, 12, 27)), len(SEL) + 0.9, "Christmas" if en else "Noël", ha="center", fontsize=11, color="#6B7280")
    today = md.date2num(dt.date(2026, 12, 9))
    ax.axvline(today, color="#FF0000", lw=2); ax.text(today, len(SEL) + 0.9, "09/12", color="#FF0000", ha="center", fontsize=11, fontweight="bold")
    for d, lab in [("17/12/2026", "Mid-term" if en else "Mi-parcours"), ("10/02/2027", "S7 recipe" if en else "Recette S7")]:
        x = md.date2num(D(d)); ax.axvline(x, color="#1E2761", lw=1.2, ls="--"); ax.text(x, len(SEL) + 0.9, lab, ha="center", fontsize=11, color="#1E2761", fontweight="bold")
    ax.set_xlim(md.date2num(dt.date(2026, 11, 23)), md.date2num(dt.date(2027, 2, 16)))
    ax.set_ylim(0.3, len(SEL) + 1.4); ax.set_yticks([])
    ax.xaxis.set_major_locator(md.WeekdayLocator(byweekday=0)); ax.xaxis.set_major_formatter(md.DateFormatter("%d/%m"))
    ax.tick_params(axis="x", labelsize=12); ax.grid(axis="x", color="#D5D9E4", lw=0.8)
    for sp in ("top", "right", "left"): ax.spines[sp].set_visible(False)
    leg = [Patch(color=COL["donald"], label="Donald"), Patch(color=COL["yahn"], label="Yahn"), Patch(color=COL["adel"], label="Adel"),
           Patch(color=COL["louis"], label="Louis"), Patch(color=COL["team"], label="Team" if en else "Équipe"),
           Patch(facecolor="white", edgecolor="#C00000", lw=2.5, label="Critical path" if en else "Chemin critique")]
    ax.legend(handles=leg, loc="lower left", ncol=6, fontsize=11.5, frameon=False, bbox_to_anchor=(0, -0.17))
    fig.subplots_adjust(left=0.335, right=0.99, top=0.94, bottom=0.13)
    fig.savefig(f"img/gantt_slide_{lang}.png"); plt.close(fig)

def pert(lang):
    en = lang == "en"; k = 1 if en else 2
    N = ["1.2", "2.2", "2.3", "2.4", "2.5", "2.6", "3.2", "3.4", "4.4", "4.5", "3.5", "5.2", "5.3", "5.4", "6.2"]
    g = ['digraph P { rankdir=LR; nodesep=0.25; ranksep=0.5; bgcolor=white;',
         'node [shape=box, style="rounded,filled", fontname="Arial", fontsize=17, fillcolor="#EEF1F8", color="#1E2761", margin="0.15,0.08"]; edge [color="#777777", arrowsize=0.9, penwidth=1.5];']
    for c in N:
        t = T[c]; crit = c in CRIT
        name = "\\n".join(textwrap.wrap(t[k], 18))
        g.append(f'"{c}" [label="{c}\\n{name}\\n{D(t[5]).strftime("%d/%m")} → {D(t[6]).strftime("%d/%m")}"'
                 + (', fillcolor="#F4CCCC", color="#C00000", penwidth=3, fontcolor="#7A0000"' if crit else "") + "];")
    for c in N:
        for p in T[c][7]:
            if p in N:
                cr = p in CRIT and c in CRIT
                g.append(f'"{p}" -> "{c}"' + (' [color="#C00000", penwidth=4]' if cr else "") + ";")
    g.append("}")
    open(f"/tmp/pert_s_{lang}.dot", "w").write("\n".join(g))
    subprocess.run(["dot", "-Tpng", "-Gdpi=110", f"/tmp/pert_s_{lang}.dot", "-o", f"img/pert_slide_{lang}.png"], check=True)

for l in ("en", "fr"): gantt(l); pert(l)
print("ok")
