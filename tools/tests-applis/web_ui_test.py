#!/usr/bin/env python3
"""Banc de test du simulateur web (CMOS_Inverter_App.html) avec Playwright + Chrome/Chromium.
Usage : python3 web_ui_test.py <CMOS_Inverter_App.html> <dossier_sortie> [chemin_chrome]
Ecrit <sortie>/web_results.txt, les captures dans <sortie>/captures/ et le CSV exporte."""
import sys, os, time, json, pathlib, shutil
from playwright.sync_api import sync_playwright

html, out = sys.argv[1], sys.argv[2]
chrome = sys.argv[3] if len(sys.argv) > 3 else (shutil.which("google-chrome") or shutil.which("chromium") or shutil.which("chromium-browser"))
os.makedirs(os.path.join(out, "captures"), exist_ok=True)
R = open(os.path.join(out, "web_results.txt"), "w", encoding="utf-8")
def log(*a):
    s = " ".join(str(x) for x in a); print(s); R.write(s + "\n"); R.flush()

url = pathlib.Path(html).resolve().as_uri()
PC01 = [(0, 3.30, 0.0, "Bloqué", "Linéaire"), (0.5, 3.30, 0.0, "Bloqué", "Linéaire"), (1, 3.27, 10.5, "Saturé", "Linéaire"),
        (1.3, 3.13, 41.6, "Saturé", "Linéaire"), (1.5, 2.90, 73.3, "Saturé", "Linéaire"), (1.65, 1.65, 97.7, "Saturé", "Saturé"),
        (1.8, 0.40, 73.3, "Linéaire", "Saturé"), (2, 0.17, 41.6, "Linéaire", "Saturé"), (2.3, 0.03, 10.5, "Linéaire", "Saturé"),
        (3.3, 0.00, 0.0, "Linéaire", "Bloqué")]
num = lambda s: float(s.replace(" ", "").replace("\xa0", "").replace(" V", "").replace(" µA", "").replace(",", "."))

with sync_playwright() as p:
    b = p.chromium.launch(executable_path=chrome, args=["--no-sandbox"])
    ctx = b.new_context(viewport={"width": 1366, "height": 768}, accept_downloads=True, locale="fr-FR")
    pg = ctx.new_page()
    console = []
    pg.on("console", lambda m: console.append(f"{m.type}: {m.text}"))
    pg.on("pageerror", lambda e: console.append(f"pageerror: {e}"))
    pg.goto(url); pg.wait_for_timeout(800)
    log("=== Simulateur web :", html)
    log("Titre de la page :", pg.title())

    def set_vin(v):
        pg.eval_on_selector("#vin", "(e,v)=>{e.value=v; e.dispatchEvent(new Event('input',{bubbles:true}));}", str(v))
    def read():
        return pg.evaluate("""()=>({vin:document.getElementById('vinVal').textContent, vout:document.getElementById('vout').textContent,
            id:document.getElementById('idv').textContent, vm:document.getElementById('vm').textContent,
            regN:document.getElementById('regN').textContent, regP:document.getElementById('regP').textContent})""")

    log("\n[PC-01 via l'interface web]")
    ok = 0
    for vin, vo, idu, rn, rp in PC01:
        set_vin(vin); r = read()
        good = abs(num(r["vout"]) - vo) <= 0.02 and abs(num(r["id"]) - idu) <= 1 and r["regN"] == rn and r["regP"] == rp
        ok += good
        log(f"  Vin={vin}: affiche Vin={r['vin']} Vout={r['vout']} Id={r['id']} N={r['regN']} P={r['regP']} -> {'OK' if good else 'KO'}")
    log(f"  {ok}/10 conformes ; VM affiche = {read()['vm']}")
    step = pg.eval_on_selector("#vin", "e=>e.step")
    log(f"  pas du curseur web : {step} V (PC : 1 mV)")

    # porteurs immobiles a Id = 0 : comparaison de deux images du canvas de coupe
    log("\n[Porteurs a Id = 0 (KAN-73 / ANO-06 cote web)]")
    def cut_png():
        return pg.eval_on_selector("#cut", "c=>c.toDataURL()")
    for v in (0, 3.3, 1.65):
        set_vin(v); pg.wait_for_timeout(300); a = cut_png(); pg.wait_for_timeout(500); bb = cut_png()
        log(f"  Vin={v} V : image identique apres 0,5 s = {a == bb}")
    set_vin(1.7); pg.wait_for_timeout(300)
    pg.locator("#cut").screenshot(path=os.path.join(out, "captures/web_coupe_1V70.png"))
    log("  capture : captures/web_coupe_1V70.png (pas de pincement ni d'amincissement du canal attendus a 1,70 V ?)")

    log("\n[Balayage auto]")
    set_vin(0); pg.click("#btnSweep")
    vals = []
    for i in range(70):
        vals.append(float(pg.eval_on_selector("#vin", "e=>e.value"))); pg.wait_for_timeout(100)
    log(f"  7 s : {len(set(vals))} valeurs distinctes, max {max(vals):.3f} V ; echantillons {[round(x,2) for x in vals[::7]]}")
    box = pg.locator("#vin").bounding_box()
    pg.mouse.click(box["x"] + box["width"] * 0.3, box["y"] + box["height"] / 2)
    a = float(pg.eval_on_selector("#vin", "e=>e.value")); pg.wait_for_timeout(1000); c = float(pg.eval_on_selector("#vin", "e=>e.value"))
    log(f"  clic utilisateur sur le curseur : Vin {a} -> {c} 1 s apres (arret={'oui' if a == c else 'NON'}), bouton='{pg.inner_text('#btnSweep')}'")

    log("\n[Lignes série simulées : window.cmosTest]")
    for line in ["CMOS,1650,1712", "CMOS,5500", "CMOS,5501", "CMOS, 1650", "CMOS,1650,", "CMOS,1650", "CMOS,,,", "CMOS,", "CMOS,abc", "CMOS,NaN", "CMOS,1650abc", "CMOS,-500,99999", "CMOS,1000,1200", "CMOS,1e9", "cmos,1650", "INFO,SIM,SWEEP"]:
        n = len(console)
        pg.evaluate("l=>window.cmosTest(l)", line); r = read()
        logtxt = pg.inner_text("#log") if pg.is_visible("#log") else pg.evaluate("()=>document.getElementById('log').textContent")
        log(f"  '{line}' -> Vin={r['vin']} Vout={r['vout']} Id={r['id']} ; nouvelles erreurs console={console[n:]}")
    log("  journal web : " + repr(pg.evaluate("()=>document.getElementById('log').textContent")))
    pg.screenshot(path=os.path.join(out, "captures/web_apres_lignes.png"))

    log("\n[Paramètres hors limites]")
    pg.click("summary:has-text('Paramètres')")
    def param(id_, v):
        n = len(console)
        pg.fill("#" + id_, str(v)); pg.dispatch_event("#" + id_, "change"); pg.wait_for_timeout(200)
        set_vin(1.65); r = read()
        fv = pg.eval_on_selector("#" + id_, "e=>e.value")
        log(f"  {id_}={v} -> champ apres validation={fv!r} {'(REFUSE)' if str(fv) != str(v) and float(fv or 'nan') != float(v) else ''} Vin={r['vin']} Vout={r['vout']} Id={r['id']} VM={r['vm']} N={r['regN']} P={r['regP']} ; erreurs console={console[n:]}")
    param("pVtn", 2.0); param("pVtp", 2.0)
    set_vin(1.0); log("     (Vtn=Vtp=2 V, Vin=1,0 V) ->", read())
    pg.screenshot(path=os.path.join(out, "captures/web_vth2.png"), full_page=True)
    param("pVtn", 0.7); param("pVtp", 0.7)
    param("pKn", 0); param("pKn", 200)
    param("pVdd", 0)
    pg.screenshot(path=os.path.join(out, "captures/web_vdd0.png"), full_page=True)
    param("pVdd", 50); param("pVdd", 3.3)
    param("pLam", 5); param("pLam", 0.05)
    log("  -- valeurs legitimes (doivent etre acceptees) --")
    for idv, v in [("pVdd", 5), ("pVtn", 1.5), ("pVtp", 1.5), ("pVtn", 0.2), ("pVtp", 0.2), ("pLam", 0.2), ("pLam", 0), ("pKn", 20), ("pKn", 1000), ("pKp", 1000), ("pVdd", 2.5), ("pVdd", 3.3), ("pVtn", 0.7), ("pVtp", 0.7), ("pKn", 200), ("pKp", 200), ("pLam", 0.05)]:
        param(idv, v)
    log("  -- saisie au clavier avec une virgule (navigateur en fr-FR) --")
    pg.click("#pVtn", click_count=3); pg.keyboard.type("0,8"); pg.keyboard.press("Tab"); pg.wait_for_timeout(200)
    set_vin(1.65); log("     Vtn tape '0,8' -> champ=" + repr(pg.eval_on_selector("#pVtn", "e=>e.value")) + " ; VM=" + read()["vm"] + " ; journal: " + repr(pg.evaluate("()=>document.getElementById('log').textContent.split('\\n').slice(-2)")))
    pg.click("#pVtn", click_count=3); pg.keyboard.type("0.7"); pg.keyboard.press("Tab"); pg.wait_for_timeout(200)
    log("  journal des refus : " + repr(pg.evaluate("()=>document.getElementById('log').textContent")))

    log("\n[Export CSV]")
    pg.reload(); pg.wait_for_timeout(500)
    with pg.expect_download() as d:
        pg.click("#btnCsv")
    f = os.path.join(out, "web_" + d.value.suggested_filename); d.value.save_as(f)
    raw = open(f, "rb").read(); txt = raw.decode("utf-8")
    lines = txt.lstrip("﻿").split("\r\n")
    import re
    cells = [c for l in lines[1:] for c in l.split(";") if re.match(r"-?\d", c)]
    sci = [c for c in cells if re.search(r"\de-?\d", c, re.I)]
    longd = [c for c in cells if "," in c and len(c.split(",")[1]) > 10]
    log(f"  {d.value.suggested_filename} : {len(lines)-1} lignes, BOM={raw[:3]==b'\xef\xbb\xbf'}, en-tete={lines[0]!r}")
    log(f"  exemples : {lines[1:4]} ; {len(sci)} cellules en notation scientifique (ex. {sci[:2]}), {len(longd)} avec > 10 decimales (ex. {longd[:1]})")
    log(f"  libelles de regime dans le CSV : {sorted(set(l.split(';')[5] for l in lines[1:] if l))} (PC : Bloqué/Linéaire/Saturé)")
    # enregistrement : horodatage
    pg.click("#btnRec"); set_vin(1.2); set_vin(1.3); pg.click("#btnRec")
    with pg.expect_download() as d2:
        pg.click("#btnCsv")
    f2 = os.path.join(out, "web_" + d2.value.suggested_filename); d2.value.save_as(f2)
    log("  enregistrement :", open(f2, encoding="utf-8").read().splitlines()[1:3])

    log("\n[Mise en page]")
    for w, h, name in [(1366, 768, "1366x768"), (1024, 768, "1024x768"), (390, 844, "mobile_390x844")]:
        pg.set_viewport_size({"width": w, "height": h}); pg.wait_for_timeout(400)
        sw = pg.evaluate("()=>document.documentElement.scrollWidth"); sh = pg.evaluate("()=>document.documentElement.scrollHeight")
        csv_vis = pg.evaluate("()=>{const r=document.getElementById('btnCsv').getBoundingClientRect(); return r.bottom<=innerHeight && r.top>=0}")
        log(f"  {name} : largeur du document {sw}px (debordement horizontal={sw > w}), hauteur {sh}px, 'Exporter CSV' visible sans defiler={csv_vis}")
        pg.screenshot(path=os.path.join(out, f"captures/web_{name}.png"))
    ctx2 = b.new_context(viewport={"width": 1366, "height": 768}, color_scheme="dark")
    pd = ctx2.new_page(); pd.goto(url); pd.wait_for_timeout(600)
    pd.screenshot(path=os.path.join(out, "captures/web_sombre.png"))
    log("  capture theme sombre : captures/web_sombre.png")
    log("\nErreurs/avertissements console sur toute la session :", [c for c in console if not c.startswith("log")] or "aucun")
    b.close()
