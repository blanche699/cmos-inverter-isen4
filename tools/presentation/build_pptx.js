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
      sl.addText(s.section.toUpperCase(), { x: 0.58, y: 0.04, w: 6, h: 0.24, fontFace: BF, fontSize: 9, bold: true, color: C.grey, charSpacing: 2, margin: 0, isTextBox: true });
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
    if (s.kind === "image" || s.kind === "risk") {
      const big = s.kind === "image" && s.img.startsWith("gantt");
      const iw = big ? 6.6 : (s.kind === "risk" ? 5.4 : 6.9);
      sl.addImage(await fit(s.img, 0.4, 1.0, iw, 3.75));
      bullets(s.side, { x: 0.6 + iw, y: 1.05, w: 9.6 - (0.6 + iw), h: 3.7, fontSize: 11.5 });
    }
    if (s.kind === "raci") {
      const rows = [s.head.map(h => ({ text: h, options: { bold: true, color: C.white, fill: { color: C.navy }, align: "center", fontSize: 9 } }))]
        .concat(s.rows.map(r => r.map((c, j) => j === 0 ? { text: c, options: { bold: true, color: C.navy, fill: { color: C.bg } } }
          : { text: c, options: { align: "center", bold: true, color: c === "-" ? "9AA3B5" : C.white, fill: { color: RACI_COL[c] } } })));
      sl.addTable(rows, { x: 0.4, y: 1.05, w: 9.2, colW: [2.6, ...Array(8).fill(0.825)], fontFace: BF, fontSize: 11, border: { type: "solid", pt: 1, color: C.white }, valign: "middle", rowH: 0.36 });
      sl.addText(s.legend, { x: 0.4, y: 4.12, w: 9.2, h: 0.62, fontFace: BF, fontSize: 10.5, color: C.ink, margin: 0, isTextBox: true });
    }
    if (s.kind === "pert") {
      sl.addImage(await fit(s.img, 0.4, 1.0, 9.2, 2.2));
      const n = s.chain.length, w = 1.08, gap = (9.2 - n * w) / (n - 1);
      s.chain.forEach((c, i) => {
        const x = 0.4 + i * (w + gap);
        sl.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y: 3.35, w, h: 0.62, rectRadius: 0.08, fill: { color: C.red }, line: { color: C.red } });
        sl.addText(c, { x, y: 3.35, w, h: 0.62, fontFace: BF, fontSize: 9, bold: true, color: C.white, align: "center", valign: "middle", margin: 0.02, isTextBox: true });
        if (i < n - 1) sl.addText("›", { x: x + w, y: 3.35, w: gap, h: 0.62, align: "center", valign: "middle", fontSize: 14, color: C.red, margin: 0, isTextBox: true });
      });
      sl.addText(s.foot, { x: 0.4, y: 4.1, w: 9.2, h: 0.6, fontFace: BF, fontSize: 12, bold: true, color: C.navy, margin: 0, isTextBox: true });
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
      sl.addImage(await fit(s.img, 0.4, 1.0, 4.6, 3.0));
      sl.addImage(await fit(s.img2, 5.1, 1.0, 1.6, 3.0));
      bullets(s.points, { x: 6.9, y: 1.0, w: 2.7, h: 3.75, fontSize: 11.5 });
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
