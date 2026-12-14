// Banc de test du modele physique du simulateur web.
// Extrait le bloc "Modele physique" du fichier HTML (entre les commentaires
// "/* ---------- Modèle physique" et "/* ---------- État") et l'execute dans node.
// Usage : node web_model.js <CMOS_Inverter_App.html> <cases.txt> <sortie.json>
"use strict";
const fs = require("fs"), vm = require("vm");
const [html, casesFile, out] = process.argv.slice(2);
const src = fs.readFileSync(html, "utf8");
const a = src.indexOf("/* ---------- Modèle physique"), b = src.indexOf("/* ---------- État");
if (a < 0 || b < 0) { console.error("Bloc modele introuvable dans " + html); process.exit(2); }
const code = src.slice(a, b) + "\n;this.P=P;this.solve=solve;this.switchPoint=switchPoint;this.mos=mos;";
const ref = (vov, vds, k, lam) => vov <= 0 || vds <= 0 ? 0 : vds < vov ? k*(vov*vds - vds*vds/2)*(1+lam*vds) : 0.5*k*vov*vov*(1+lam*vds);
const num = d => Number.isFinite(d) ? d : String(d);
const res = [];
for (let line of fs.readFileSync(casesFile, "utf8").split("\n")) {
  line = line.trim(); if (!line || line.startsWith("#")) continue;
  const f = line.split("|"); const id = f[0].trim(), params = f[1].trim(), kind = f[2].trim(), inp = (f[3] || "").trim();
  const ctx = {}; vm.createContext(ctx); vm.runInContext(code, ctx);
  const P = ctx.P;
  if (params && params !== "-") for (const kv of params.split(",")) {
    const [n, v] = kv.split("=").map(s => s.trim()); const x = parseFloat(v);
    if (n === "vth") { P.vtn = x; P.vtp = x; } else P[n] = x;
  }
  const t0 = process.hrtime.bigint(); let r = {};
  try {
    if (kind === "solve") {
      const raw = Number(inp); const v = Math.max(0, Math.min(P.vdd, raw)); // setVin() borne Vin avant solve()
      const s = ctx.solve(v);
      r = { vin: num(s.vin), vout: num(s.vout), idA: num(s.id), regN: s.regN, regP: s.regP,
            refIn: num(ref(s.vin - P.vtn, s.vout, P.kn, P.lam)), refIp: num(ref(P.vdd - s.vin - P.vtp, P.vdd - s.vout, P.kp, P.lam)) };
    } else if (kind === "vm") r = { vm: num(ctx.switchPoint()) };
    else if (kind === "monotonic") {
      let prev = NaN, maxUp = 0, maxJ = 0, atUp = -1, atJ = -1; const n = Math.round(P.vdd*1000);
      for (let i = 0; i <= n; i++) { const vin = i/1000, vo = ctx.solve(vin).vout;
        if (!isNaN(prev)) { if (vo - prev > maxUp) { maxUp = vo - prev; atUp = vin; } if (Math.abs(vo - prev) > maxJ) { maxJ = Math.abs(vo - prev); atJ = vin; } }
        prev = vo; }
      r = { maxIncrease: maxUp, atIncrease: atUp, maxJump1mV: maxJ, atJump: atJ };
    } else if (kind === "residual") {
      let w = 0, at = -1, abs = 0; const n = Math.round(P.vdd*1000);
      for (let i = 0; i <= n; i++) { const vin = i/1000, vo = ctx.solve(vin).vout;
        const In = ref(vin - P.vtn, vo, P.kn, P.lam), Ip = ref(P.vdd - vin - P.vtp, P.vdd - vo, P.kp, P.lam), m = Math.max(In, Ip);
        if (m > 1e-15) { const q = Math.abs(In - Ip)/m; if (q > w) { w = q; at = vin; abs = Math.abs(In - Ip); } } }
      r = { maxRelResidual: w, at, absResidualA: abs };
    } else if (kind === "parse") r = { skipped: "parse teste dans le navigateur (web_ui_test.py)" };
  } catch (e) { r = { exception: String(e) }; }
  r.ms = Number(process.hrtime.bigint() - t0) / 1e6;
  res.push(Object.assign({ id, kind, input: inp }, r));
}
fs.writeFileSync(out, JSON.stringify({ label: "web", cases: res }, null, 0).replace(/},{/g, "},\n{"));
console.log("[web] OK -> " + out);
