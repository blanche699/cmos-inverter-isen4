const pptxgen = require("pptxgenjs");
const sharp = require("sharp");
const path = require("path");
const { slides } = require("./content");
const IMG = f => path.join(__dirname, "img", f);
const C = { navy: "1E2761", blue: "3B6FB6", red: "C0392B", amber: "F2A900", bg: "F5F6FA", ink: "222831", grey: "6B7280", line: "D5D9E4", white: "FFFFFF" };
const HF = "Cambria", BF = "Calibri";
const RACI_COL = { A: C.red, R: C.blue, C: C.amber, I: "9AA3B5", "-": "E5E7EB" };

async function fit(f, x, y, w, h) {
  const m = await sharp(IMG(f)).metadata(); const r = m.width / m.height;
  let W = w, H = w / r; if (H > h) { H = h; W = h * r; }
  return { path: IMG(f), x: x + (w - W) / 2, y: y + (h - H) / 2, w: W, h: H };
}

async function build(lang) {
  const pres = new pptxgen(); pres.layout = "LAYOUT_16x9";
  pres.title = lang === "en" ? "CMOS Inverter – mid-term review – group 21" : "Inverseur CMOS – soutenance mi-parcours – groupe 21";
  pres.author = "Group 21 – NJAPA, TIENTCHEU KEMMAZE, ZOGHBI";
  pres.theme = { headFontFace: HF, bodyFontFace: BF };
  const foot = lang === "en" ? "ISEN Méditerranée – Toulon · Group 21 · CMOS Inverter Simulator & Scale Model · Mid-term review · 17/12/2026" : "ISEN Méditerranée – Toulon · Groupe 21 · Maquette inverseur CMOS · Soutenance mi-parcours · 17/12/2026";
  pres.defineSlideMaster({ title: "CONTENT", background: { color: C.white },
    objects: [
      { rect: { x: 0, y: 5.32, w: 10, h: 0.305, fill: { color: C.navy } } },
      { image: { path: IMG("isen_logo_light.png"), x: 8.25, y: 0.06, w: 1.45, h: 0.346 } },
      { text: { text: foot, options: { x: 0.4, y: 5.32, w: 8, h: 0.305, fontFace: BF, fontSize: 8, color: "C9CFE3", valign: "middle", margin: 0 } } },
      { placeholder: { options: { name: "title", type: "title", x: 0.4, y: 0.32, w: 9.2, h: 0.62, fontFace: HF, fontSize: 24, bold: true, color: C.navy, valign: "middle", align: "left", margin: 0 }, text: "" } },
    ],
    slideNumber: { x: 9.2, y: 5.34, w: 0.5, h: 0.26, fontFace: BF, fontSize: 9, color: C.white, align: "right" } });
  pres.defineSlideMaster({ title: "DARK", background: { color: C.navy }, objects: [ { image: { path: IMG("isen_logo_dark.png"), x: 0.7, y: 0.45, w: 2.6, h: 0.62 } } ] });

  const S = slides(lang);
  let lastSection = null;
  for (const s of S) {
    if (s.section !== lastSection) { pres.addSection({ title: s.section }); lastSection = s.section; }
    const dark = s.kind === "title" || s.kind === "end";
    const sl = pres.addSlide({ masterName: dark ? "DARK" : "CONTENT", sectionTitle: s.section });
    sl.addNotes(s.notes);
    if (!dark) {
      sl.addText(s.title, { placeholder: "title" });
      sl.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 0.4, y: 0.1, w: 0.12, h: 0.12, rectRadius: 0.06, fill: { color: C.amber }, line: { color: C.amber } });
      sl.addText(s.section.toUpperCase(), { x: 0.58, y: 0.04, w: 4.2, h: 0.24, fontFace: BF, fontSize: 9, bold: true, color: C.grey, charSpacing: 2, margin: 0, isTextBox: true });
      sl.addText((lang === "en" ? "Speaker: " : "Présente : ") + s.who, { shape: pres.shapes.ROUNDED_RECTANGLE, rectRadius: 0.11, x: 5.6, y: 0.05, w: 2.4, h: 0.24,
        fill: { color: "FFF4D6" }, line: { color: C.amber, width: 0.75 }, fontFace: BF, fontSize: 9.5, bold: true, color: C.navy, align: "center", valign: "middle", margin: 0 });
    }
    const links = s.links || [];
    // link chips (bottom)
    let lx = 0.4;
    for (const [lab, url] of links) {
      const w = Math.min(2.6, 0.35 + lab.length * 0.075);
      sl.addText([{ text: "↗ " + lab, options: { hyperlink: { url, tooltip: url } } }],
        { shape: pres.shapes.ROUNDED_RECTANGLE, rectRadius: 0.12, x: lx, y: 4.86, w, h: 0.32, fill: { color: "EAF0FA" }, line: { color: C.blue, width: 0.75 },
          fontFace: BF, fontSize: 10, color: C.blue, bold: true, align: "center", valign: "middle", margin: 0 });
      lx += w + 0.12;
    }
    const bullets = (arr, o) => sl.addText(arr.map((t, i) => ({ text: t, options: { bullet: { indent: 14 }, breakLine: i < arr.length - 1 } })),
      Object.assign({ fontFace: BF, fontSize: 13, color: C.ink, valign: "top", paraSpaceAfter: 8, margin: 0.02, isTextBox: true }, o));

    if (s.kind === "title") {
      sl.addShape(pres.shapes.RECTANGLE, { x: 0, y: 0, w: 0.22, h: 5.625, fill: { color: C.amber }, line: { color: C.amber } });
      // motif: two transistors (NMOS blue / PMOS red)
      sl.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 7.4, y: 0.7, w: 1.9, h: 0.55, rectRadius: 0.27, fill: { color: C.red }, line: { color: C.red } });
      sl.addText("PMOS", { x: 7.4, y: 0.7, w: 1.9, h: 0.55, align: "center", valign: "middle", color: C.white, bold: true, fontFace: BF, fontSize: 14, isTextBox: true });
      sl.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 7.4, y: 1.45, w: 1.9, h: 0.55, rectRadius: 0.27, fill: { color: C.blue }, line: { color: C.blue } });
      sl.addText("NMOS", { x: 7.4, y: 1.45, w: 1.9, h: 0.55, align: "center", valign: "middle", color: C.white, bold: true, fontFace: BF, fontSize: 14, isTextBox: true });
      sl.addText(s.title, { x: 0.7, y: 1.6, w: 6.6, h: 1.4, fontFace: HF, fontSize: 36, bold: true, color: C.white, valign: "bottom", margin: 0, isTextBox: true });
      sl.addText(s.sub, { x: 0.7, y: 3.1, w: 8.5, h: 0.45, fontFace: BF, fontSize: 16, color: C.amber, margin: 0, isTextBox: true });
      sl.addText(s.people, { x: 0.7, y: 3.85, w: 8.9, h: 0.35, fontFace: BF, fontSize: 11, color: C.white, margin: 0, isTextBox: true });
      sl.addText(s.client, { x: 0.7, y: 4.25, w: 8.6, h: 0.35, fontFace: BF, fontSize: 11, color: "C9CFE3", margin: 0, isTextBox: true });
    }
    if (s.kind === "hook") {
      sl.addText(s.big, { x: 0.4, y: 1.1, w: 5.6, h: 1.0, fontFace: HF, fontSize: 19, italic: true, color: C.red, margin: 0, isTextBox: true });
      bullets(s.points, { x: 0.4, y: 2.25, w: 5.6, h: 2.5 });
      sl.addImage(Object.assign(await fit(s.img, 6.3, 1.0, 3.3, 3.75), { rounding: false }));
      sl.addText(s.cap, { x: 6.3, y: 4.8, w: 3.3, h: 0.35, fontFace: BF, fontSize: 9, italic: true, color: C.grey, align: "center", margin: 0, isTextBox: true });
    }
    if (s.kind === "charter") {
      const cols = [C.blue, C.red, C.amber, C.navy];
      s.cards.forEach(([h, b], i) => {
        const x = 0.4 + (i % 2) * 4.68, y = 1.1 + Math.floor(i / 2) * 1.85;
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w: 4.52, h: 1.7, fill: { color: C.bg }, line: { color: C.line } });
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w: 0.09, h: 1.7, fill: { color: cols[i] }, line: { color: cols[i] } });
        sl.addText(h, { x: x + 0.25, y: y + 0.12, w: 4.1, h: 0.4, fontFace: HF, fontSize: 15, bold: true, color: cols[i], margin: 0, isTextBox: true });
        sl.addText(b, { x: x + 0.25, y: y + 0.55, w: 4.1, h: 1.05, fontFace: BF, fontSize: 12.5, color: C.ink, valign: "top", margin: 0, isTextBox: true });
      });
    }
    if (s.kind === "tools") {
      const n = s.flow.length, w = 1.42, gap = (9.2 - n * w) / (n - 1);
      s.flow.forEach(([a, b], i) => {
        const x = 0.4 + i * (w + gap);
        sl.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y: 1.05, w, h: 0.72, rectRadius: 0.1, fill: { color: i % 2 ? C.navy : C.blue }, line: { color: C.navy } });
        sl.addText([{ text: a, options: { bold: true, breakLine: true } }, { text: b, options: { fontSize: 9.5 } }],
          { x, y: 1.05, w, h: 0.72, fontFace: BF, fontSize: 11, color: C.white, align: "center", valign: "middle", margin: 0.03, isTextBox: true });
        if (i < n - 1) sl.addText("→", { x: x + w, y: 1.05, w: gap, h: 0.72, align: "center", valign: "middle", fontSize: 16, color: C.amber, bold: true, margin: 0, isTextBox: true });
      });
      s.tools.forEach(([h, b, ls], i) => {
        const x = 0.4 + i * 3.1, y = 2.0;
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w: 2.95, h: 2.72, fill: { color: C.bg }, line: { color: C.line } });
        sl.addText(h, { x: x + 0.15, y: y + 0.1, w: 2.7, h: 0.38, fontFace: HF, fontSize: 16, bold: true, color: C.navy, margin: 0, isTextBox: true });
        sl.addText(b, { x: x + 0.15, y: y + 0.5, w: 2.7, h: 1.45, fontFace: BF, fontSize: 11, color: C.ink, valign: "top", margin: 0, isTextBox: true });
        ls.forEach(([lab, url], j) => sl.addText([{ text: "↗ " + lab, options: { hyperlink: { url, tooltip: url } } }],
          { x: x + 0.15, y: y + 1.98 + j * 0.24, w: 2.7, h: 0.24, fontFace: BF, fontSize: 10.5, bold: true, color: C.blue, margin: 0, isTextBox: true }));
      });
    }
    if (s.kind === "table") {
      let y0 = 1.05;
      if (s.smart) {
        sl.addText(s.smart, { x: 0.4, y: 1.0, w: 9.2, h: 0.3, fontFace: BF, fontSize: 11, bold: true, color: C.red, margin: 0, isTextBox: true });
        y0 = 1.35;
      }
      const ncol = s.head.length;
      const W = ncol === 4 && s.smart ? [0.85, 2.3, 4.25, 1.8] : [2.0, 3.1, 1.35, 2.75];
      const rows = [s.head.map(h => ({ text: h, options: { bold: true, color: C.white, fill: { color: C.navy } } }))]
        .concat(s.rows.map((r, i) => r.map((c, j) => ({ text: c, options: { fill: { color: i % 2 ? C.white : C.bg }, bold: j === 0, color: j === 0 ? C.navy : C.ink } }))));
      sl.addTable(rows, { x: 0.4, y: y0, w: 9.2, colW: W, fontFace: BF, fontSize: s.smart ? 11 : 10, border: { type: "solid", pt: 0.5, color: C.line }, valign: "middle", margin: 0.05 });
      sl.addText(s.foot, { x: 0.4, y: 4.38, w: 9.2, h: 0.42, fontFace: BF, fontSize: 10.5, italic: true, color: C.grey, margin: 0, isTextBox: true });
    }
    if (s.kind === "image" && s.img.startsWith("wbs")) {
      const W = require("./img/wbs.json"), OC = { donald: "3B6FB6", yahn: "2E8B57", adel: "D9822B", team: "7B5EA7", louis: "888888" };
      const groups = W.filter(w => !w.c.includes("."));
      const cw = 1.47, gap = (9.2 - 6 * cw) / 5;
      groups.forEach((g, i) => {
        const x = 0.4 + i * (cw + gap);
        sl.addText([{ text: g.c + "  " + g[lang], options: { bold: true, breakLine: true } }, { text: g.key, options: { fontSize: 8 } }],
          { shape: pres.shapes.ROUNDED_RECTANGLE, rectRadius: 0.06, x, y: 0.98, w: cw, h: 0.52, fill: { color: OC[g.own] }, line: { color: C.navy, width: 0.75 },
            fontFace: BF, fontSize: 9.5, color: C.white, align: "center", valign: "middle", margin: 0.02 });
        const kids = W.filter(w => w.c.split(".")[0] === g.c && w.c.includes("."));
        const bh = Math.min(0.36, (2.82 - 0.04 * (kids.length - 1)) / kids.length);
        kids.forEach((k, j) => {
          const y = 1.58 + j * (bh + 0.04);
          sl.addText(k.c + " " + k[lang] + (k.st === "done" ? " ✓" : ""), { shape: pres.shapes.ROUNDED_RECTANGLE, rectRadius: 0.04, x, y, w: cw, h: bh,
            fill: { color: OC[k.own] }, line: { color: OC[k.own] }, transparency: k.st === "done" ? 25 : 0, fontFace: BF, fontSize: 7.5, color: C.white, align: "left", valign: "middle", margin: 0.03, fit: "shrink" });
        });
      });
      sl.addText(s.side.join("   ·   "), { x: 0.4, y: 4.47, w: 9.2, h: 0.36, fontFace: BF, fontSize: 9, color: C.ink, margin: 0, valign: "middle", isTextBox: true });
    }
    else if (s.kind === "image") {
      sl.addImage(await fit(s.img, 0.4, 0.98, 9.2, 3.45));
      sl.addText(s.side.join("   ·   "), { x: 0.4, y: 4.43, w: 9.2, h: 0.4, fontFace: BF, fontSize: 10.5, color: C.ink, margin: 0, valign: "middle", isTextBox: true });
    }
    if (s.kind === "risk") {
      const H = require("./img/heat.json");
      const IL = lang === "en" ? ["1 Minor", "2 Moderate", "3 Major", "4 Critical"] : ["1 Mineur", "2 Modéré", "3 Majeur", "4 Critique"];
      const PL = lang === "en" ? ["4 Very likely", "3 Likely", "2 Possible", "1 Unlikely"] : ["4 Très probable", "3 Probable", "2 Possible", "1 Peu probable"];
      const col = v => v >= 9 ? "E06666" : v >= 4 ? "F6B26B" : "93C47D";
      const rows = [[{ text: lang === "en" ? "P \\ I" : "P \\ I", options: { fill: { color: C.navy }, color: C.white, bold: true } },
        ...IL.map(x => ({ text: x, options: { fill: { color: C.navy }, color: C.white, bold: true } }))]];
      [4, 3, 2, 1].forEach((p, r) => rows.push([{ text: PL[r], options: { fill: { color: C.navy }, color: C.white, bold: true } },
        ...[1, 2, 3, 4].map(i => { const c = H[p + "," + i] || { b: [], a: [] };
          const runs = []; if (c.b.length) runs.push({ text: c.b.join(" "), options: { bold: true, fontSize: 13, breakLine: c.a.length > 0 } });
          if (c.a.length) runs.push({ text: "(" + c.a.join(" ") + ")", options: { italic: true, fontSize: 10.5, color: "3A3A3A" } });
          return { text: runs.length ? runs : "", options: { fill: { color: col(p * i) }, align: "center" } }; })]));
      sl.addTable(rows, { x: 0.4, y: 1.0, w: 5.9, colW: [1.3, 1.15, 1.15, 1.15, 1.15], rowH: [0.36, 0.78, 0.78, 0.78, 0.78], fontFace: BF, fontSize: 11,
        color: C.ink, border: { type: "solid", pt: 2, color: C.white }, valign: "middle", align: "center" });
      bullets(s.side, { x: 6.55, y: 1.0, w: 3.05, h: 3.75, fontSize: 11.5 });
    }
    if (s.kind === "team") {
      s.people.forEach(([name, role, colr, what, done, next, ls], i) => {
        const x = 0.4 + i * 2.33, y = 1.0, w = 2.2;
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w, h: 3.75, fill: { color: C.bg }, line: { color: C.line } });
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w, h: 0.75, fill: { color: colr }, line: { color: colr } });
        sl.addText([{ text: name, options: { bold: true, fontSize: 12.5, breakLine: true } }, { text: role, options: { fontSize: 10.5 } }],
          { x: x + 0.08, y, w: w - 0.16, h: 0.75, fontFace: BF, color: C.white, valign: "middle", margin: 0, isTextBox: true });
        sl.addText([{ text: what, options: { breakLine: true } }, { text: " ", options: { fontSize: 5, breakLine: true } },
          { text: "✓ " + done, options: { color: "2E8B57", bold: true, breakLine: true } }, { text: " ", options: { fontSize: 5, breakLine: true } },
          { text: "→ " + next, options: { color: C.red, bold: true } }],
          { x: x + 0.1, y: y + 0.85, w: w - 0.2, h: 2.3, fontFace: BF, fontSize: 10.5, color: C.ink, valign: "top", margin: 0, isTextBox: true });
        ls.forEach(([lab, url], j) => sl.addText([{ text: "↗ " + lab, options: { hyperlink: { url, tooltip: url } } }],
          { x: x + 0.1, y: y + 3.2 + j * 0.24, w: w - 0.2, h: 0.24, fontFace: BF, fontSize: 10.5, bold: true, color: C.blue, margin: 0, isTextBox: true }));
      });
    }
    if (s.kind === "docs") {
      const hdr = s.head.map(h => ({ text: h, options: { bold: true, color: C.white, fill: { color: C.navy } } }));
      const L2 = (txt, url) => ({ text: [{ text: "↗ " + txt, options: { hyperlink: { url, tooltip: url } } }], options: { color: C.blue, bold: true } });
      const rows = [hdr].concat(s.rows.map(([c, n, en, fr, jl, jk], i) => [
        { text: c, options: { bold: true, color: C.red, align: "center", fill: { color: i % 2 ? C.white : C.bg } } },
        { text: n, options: { bold: true, color: C.navy, fill: { color: i % 2 ? C.white : C.bg } } },
        Object.assign(L2("PDF EN", en), { options: { color: C.blue, bold: true, fill: { color: i % 2 ? C.white : C.bg } } }),
        Object.assign(L2("PDF FR", fr), { options: { color: C.blue, bold: true, fill: { color: i % 2 ? C.white : C.bg } } }),
        Object.assign(L2(jk, jl), { options: { color: C.blue, bold: true, fill: { color: i % 2 ? C.white : C.bg } } })]));
      sl.addTable(rows, { x: 0.4, y: 1.0, w: 9.2, colW: [1.3, 3.6, 1.4, 1.4, 1.5], rowH: 0.42, fontFace: BF, fontSize: 13, border: { type: "solid", pt: 0.5, color: C.line }, valign: "middle", margin: 0.06 });
      sl.addText(s.foot, { x: 0.4, y: 4.15, w: 9.2, h: 0.55, fontFace: BF, fontSize: 11, italic: true, color: C.grey, margin: 0, isTextBox: true });
    }
    if (s.kind === "raci") {
      const rows = [s.head.map(h => ({ text: h, options: { bold: true, color: C.white, fill: { color: C.navy }, align: "center", fontSize: 9 } }))]
        .concat(s.rows.map(r => r.map((c, j) => j === 0 ? { text: c, options: { bold: true, color: C.navy, fill: { color: C.bg } } }
          : { text: c, options: { align: "center", bold: true, color: c === "-" ? "9AA3B5" : C.white, fill: { color: RACI_COL[c] } } })));
      sl.addTable(rows, { x: 0.4, y: 1.05, w: 9.2, colW: [2.6, ...Array(8).fill(0.825)], fontFace: BF, fontSize: 11, border: { type: "solid", pt: 1, color: C.white }, valign: "middle", rowH: 0.36 });
      sl.addText(s.legend, { x: 0.4, y: 4.12, w: 9.2, h: 0.62, fontFace: BF, fontSize: 10.5, color: C.ink, margin: 0, isTextBox: true });
    }
    if (s.kind === "pert") {
      sl.addImage(await fit(s.img, 0.4, 0.98, 9.2, 3.2));
      sl.addText(s.foot, { x: 0.4, y: 4.22, w: 9.2, h: 0.55, fontFace: BF, fontSize: 12, bold: true, color: C.navy, margin: 0, isTextBox: true });
    }
    if (s.kind === "steer") {
      s.events.forEach(([d, fact, act, key], i) => {
        const y = 1.05 + i * 0.66;
        sl.addShape(pres.shapes.OVAL, { x: 0.4, y: y + 0.08, w: 0.42, h: 0.42, fill: { color: C.amber }, line: { color: C.amber } });
        sl.addText(d, { x: 0.86, y, w: 0.7, h: 0.58, fontFace: BF, fontSize: 11, bold: true, color: C.navy, valign: "middle", margin: 0, isTextBox: true });
        sl.addText([{ text: fact, options: { bold: true, breakLine: true } }, { text: "→ " + act, options: { color: C.grey } }],
          { x: 1.55, y, w: 4.75, h: 0.6, fontFace: BF, fontSize: 10.5, color: C.ink, valign: "middle", margin: 0, isTextBox: true });
      });
      s.kpis.forEach(([v, l], i) => {
        const x = 6.55 + (i % 2) * 1.55, y = 1.05 + Math.floor(i / 2) * 1.35;
        sl.addShape(pres.shapes.RECTANGLE, { x, y, w: 1.45, h: 1.22, fill: { color: C.bg }, line: { color: C.line } });
        sl.addText(v, { x, y: y + 0.1, w: 1.45, h: 0.6, fontFace: HF, fontSize: v.length > 5 ? 19 : 24, bold: true, color: C.red, align: "center", margin: 0, isTextBox: true });
        sl.addText(l, { x, y: y + 0.7, w: 1.45, h: 0.45, fontFace: BF, fontSize: 9.5, color: C.ink, align: "center", valign: "top", margin: 0.02, isTextBox: true });
      });
    }
    if (s.kind === "demo") {
      sl.addImage(await fit(s.img, 0.4, 0.98, 5.6, 3.8));
      sl.addImage(await fit(s.img2, 6.1, 0.98, 1.3, 2.4));
      bullets(s.points, { x: 7.5, y: 1.0, w: 2.1, h: 3.75, fontSize: 10.5 });
    }
    if (s.kind === "end") {
      sl.addShape(pres.shapes.RECTANGLE, { x: 0, y: 0, w: 0.22, h: 5.625, fill: { color: C.amber }, line: { color: C.amber } });
      sl.addText(s.title, { x: 0.7, y: 1.25, w: 8.6, h: 0.6, fontFace: HF, fontSize: 30, bold: true, color: C.white, margin: 0, isTextBox: true });
      sl.addText(s.points.map((t, i) => ({ text: t, options: { bullet: { indent: 16 }, breakLine: i < s.points.length - 1 } })),
        { x: 0.7, y: 2.0, w: 8.6, h: 1.6, fontFace: BF, fontSize: 16, color: C.white, paraSpaceAfter: 10, margin: 0, isTextBox: true });
      sl.addText(s.thanks, { x: 0.7, y: 3.9, w: 8.6, h: 0.9, fontFace: HF, fontSize: 32, bold: true, color: C.amber, margin: 0, isTextBox: true });
    }
  }
  const out = path.join(__dirname, "out", lang === "en" ? "21_EmbeddedSystems_CMOS_MidTermReview_v1.0.pptx" : "21_EmbeddedSystems_CMOS_SoutenanceMiParcours_v1.0_FR.pptx");
  await pres.writeFile({ fileName: out }); console.log(out);
}
(async () => { require("fs").mkdirSync(path.join(__dirname, "out"), { recursive: true }); await build("en"); await build("fr"); })();
