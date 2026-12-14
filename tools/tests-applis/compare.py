#!/usr/bin/env python3
"""Compare les sorties JSON des trois modeles (PC, Android, web) avec les valeurs attendues
du tableau PC-01 du rapport de test v0.3 et entre elles. Ecrit un rapport Markdown.
Usage : python3 compare.py <dossier_out>   (lit model_pc.json, model_android.json, model_web.json)
Code de sortie 1 si une verification attendue echoue (utilisable en non-regression)."""
import json, math, sys, os

out = sys.argv[1]
M = {}
for k in ("pc", "android", "web"):
    p = os.path.join(out, f"model_{k}.json")
    if os.path.exists(p):
        M[k] = {c["id"]: c for c in json.load(open(p))["cases"]}

# Tableau PC-01 (rapport v0.3, p. 7-8) : Vin -> (Vout attendu, Id attendu uA, NMOS, PMOS)
PC01 = [(0, 3.30, 0.0, "off", "lin"), (0.5, 3.30, 0.0, "off", "lin"), (1, 3.27, 10.5, "sat", "lin"),
        (1.3, 3.13, 41.6, "sat", "lin"), (1.5, 2.90, 73.3, "sat", "lin"), (1.65, 1.65, 97.7, "sat", "sat"),
        (1.8, 0.40, 73.3, "lin", "sat"), (2, 0.17, 41.6, "lin", "sat"), (2.3, 0.03, 10.5, "lin", "sat"),
        (3.3, 0.00, 0.0, "lin", "off")]
VM = [("VM_def", 1.65, "Vdd/2 (PC-03)"), ("VM_kp80", 1.44, "kp=80 (PC-14)"), ("VM_kn80", 1.86, "kn=80 (PC-15)"), ("VM_vth1", 1.65, "Vth=1,0 (PC-16)")]
fails = []
L = []
def f(x, d=3):
    if isinstance(x, str): return x
    if x is None: return "–"
    return f"{x:.{d}f}"

L.append("## Tableau PC-01 (tolérances : Vout ±0,02 V, Id ±1 µA, régimes identiques)\n")
L.append("| Vin (V) | Vout att. | Id att. (µA) | Régimes att. | " + " | ".join(f"{k}: Vout / Id / N,P" for k in M) + " | Verdict |")
L.append("|---|---|---|---|" + "---|" * len(M) + "---|")
for vin, vo, idu, rn, rp in PC01:
    key = "PC01_" + (str(int(vin)) if vin == int(vin) else str(vin))
    cells, ok = [], True
    for k, d in M.items():
        c = d.get(key)
        if c is None: cells.append("absent"); ok = False; continue
        v, i = c["vout"], c["idA"] * 1e6
        good = abs(v - vo) <= 0.02 and abs(i - idu) <= 1 and c["regN"] == rn and c["regP"] == rp
        ok &= good
        cells.append(f"{v:.3f} / {i:.2f} / {c['regN']},{c['regP']}")
    if not ok: fails.append(f"PC-01 Vin={vin}")
    L.append(f"| {vin} | {vo:.2f} | {idu:.1f} | {rn},{rp} | " + " | ".join(cells) + f" | {'OK' if ok else 'KO'} |")

L.append("\n## Seuil de basculement VM (tolérance ±0,01 V)\n")
L.append("| Cas | Attendu | " + " | ".join(M) + " | Verdict |")
L.append("|---|---|" + "---|" * len(M) + "---|")
for cid, exp, lab in VM:
    vals = [M[k][cid]["vm"] for k in M]
    ok = all(abs(v - exp) <= 0.01 for v in vals)
    if not ok: fails.append(cid)
    L.append(f"| {lab} | {exp:.2f} | " + " | ".join(f"{v:.4f}" for v in vals) + f" | {'OK' if ok else 'KO'} |")

L.append("\n## Symétrie kn = kp (Id(1,65−d) = Id(1,65+d) et Vout(1,65−d) + Vout(1,65+d) = Vdd)\n")
L.append("| d (V) | " + " | ".join(f"{k}: ΔId (A) / ΣVout−3,3 (V)" for k in M) + " | Verdict |")
L.append("|---|" + "---|" * len(M) + "---|")
for d in ("0.35", "0.65", "0.15", "0.05"):
    cells, ok = [], True
    for k, D in M.items():
        a, b = D[f"SYM_m{d}"], D[f"SYM_p{d}"]
        di, sv = abs(a["idA"] - b["idA"]), a["vout"] + b["vout"] - 3.3
        ok &= di < 1e-9 and abs(sv) < 1e-6
        cells.append(f"{di:.1e} / {sv:.1e}")
    if not ok: fails.append(f"symetrie d={d}")
    L.append(f"| {d} | " + " | ".join(cells) + f" | {'OK' if ok else 'KO'} |")

L.append("\n## Comparaison croisée PC / Android / web (tous les cas « solve » et « vm »)\n")
L.append("| Cas | Entrée | " + " | ".join(M) + " | Écart max |")
L.append("|---|---|" + "---|" * len(M) + "---|")
ids = [c for c in M["pc"] if M["pc"][c]["kind"] in ("solve", "vm")]
for cid in ids:
    cells, vals = [], []
    for k, D in M.items():
        c = D.get(cid, {})
        if "exception" in c: cells.append("EXC " + c["exception"]); continue
        if c.get("kind") == "vm": cells.append(f"VM={f(c['vm'],4)}"); vals.append(c["vm"] if not isinstance(c["vm"], str) else float("nan")); continue
        v = c.get("vout"); i = c.get("idA")
        cells.append(f"Vin={f(c.get('vin'),3)} Vout={f(v,4)} Id={f(i*1e6 if not isinstance(i,str) else i,3)}µA {c.get('regN')},{c.get('regP')}")
        vals.append(v if not isinstance(v, str) else float("nan"))
    nums = [x for x in vals if not math.isnan(x)]
    spread = (max(nums) - min(nums)) if len(nums) == len(vals) and nums else float("nan")
    L.append(f"| {cid} | {M['pc'][cid]['input']} | " + " | ".join(cells) + f" | {spread:.2e} |")

L.append("\n## Monotonie (pas 1 mV) et convergence de la bissection\n")
L.append("| Cas | " + " | ".join(M) + " |")
L.append("|---|" + "---|" * len(M))
for cid in [c for c in M["pc"] if M["pc"][c]["kind"] in ("monotonic", "residual")]:
    row = []
    for k, D in M.items():
        c = D[cid]
        if c["kind"] == "monotonic":
            row.append(f"hausse max {c['maxIncrease']:.1e} V ; saut max {c['maxJump1mV']:.3f} V à {c['atJump']} V ; {c['ms']:.0f} ms")
        else:
            row.append(f"résidu relatif max {c['maxRelResidual']:.1e} (à {c['at']} V, {c['absResidualA']:.1e} A)")
    L.append(f"| {cid} | " + " | ".join(row) + " |")

L.append("\n## parse() (PC et Android)\n")
L.append("| Cas | Entrée | PC | Android |")
L.append("|---|---|---|---|")
for cid in [c for c in M["pc"] if M["pc"][c]["kind"] == "parse"]:
    def show(c):
        return ("EXCEPTION " + c["exception"]) if "exception" in c else json.dumps(c.get("parsed"))
    L.append(f"| {cid} | `{M['pc'][cid]['input']}` | {show(M['pc'][cid])} | {show(M['android'][cid]) if 'android' in M else '–'} |")

L.append("\n**Vérifications attendues en échec : " + (", ".join(fails) if fails else "aucune") + "**\n")
open(os.path.join(out, "physique.md"), "w").write("\n".join(L))
print("\n".join(L))
sys.exit(1 if fails else 0)
