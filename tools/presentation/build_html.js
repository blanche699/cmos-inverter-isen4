const fs = require("fs"), path = require("path");
const { slides } = require("./content");
const img = f => "data:" + (f.endsWith(".png") ? "image/png" : "image/jpeg") + ";base64," + fs.readFileSync(path.join(__dirname, "img", f)).toString("base64");
const esc = s => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
const IMGS = {}; const I = f => { IMGS[f] = IMGS[f] || img(f); return `<img src="${IMGS[f]}" alt="">`; };
const RC = { A: "a", R: "r", C: "c", I: "i", "-": "n" };
const chips = ls => ls && ls.length ? `<div class="links">${ls.map(([l, u]) => `<a href="${u}" target="_blank" rel="noopener">↗ ${esc(l)}</a>`).join("")}</div>` : "";
const ul = a => `<ul>${a.map(x => `<li>${esc(x)}</li>`).join("")}</ul>`;

function render(s, i, n) {
  const logo = (s.kind === "title" || s.kind === "end") ? `<div class="logo d" role="img" aria-label="ISEN Méditerranée"></div>` : `<div class="logo" role="img" aria-label="ISEN Méditerranée"></div>`;
  const head = (s.kind === "title" || s.kind === "end") ? "" : `<div class="sec"><span class="dot"></span>${esc(s.section)}</div><h2>${esc(s.title)}</h2>`;
  let b = "";
  switch (s.kind) {
    case "title": b = `<div class="chipsT"><span class="p">PMOS</span><span class="n">NMOS</span></div><h1>${esc(s.title)}</h1><p class="sub">${esc(s.sub)}</p><p class="ppl">${esc(s.people)}</p><p class="cl">${esc(s.client)}</p>`; break;
    case "hook": b = `<div class="two"><div><p class="big">${esc(s.big)}</p>${ul(s.points)}</div><figure>${I(s.img)}<figcaption>${esc(s.cap)}</figcaption></figure></div>`; break;
    case "charter": b = `<div class="cards">${s.cards.map(([h, t], k) => `<div class="card c${k}"><h3>${esc(h)}</h3><p>${esc(t)}</p></div>`).join("")}</div>`; break;
    case "tools": b = `<div class="flow">${s.flow.map(([a, c]) => `<div><b>${esc(a)}</b><small>${esc(c)}</small></div>`).join("<i>→</i>")}</div>
      <div class="tools">${s.tools.map(([h, t, ls]) => `<div class="card"><h3>${esc(h)}</h3><p>${esc(t)}</p>${ls.map(([l, u]) => `<a href="${u}" target="_blank" rel="noopener">↗ ${esc(l)}</a>`).join("")}</div>`).join("")}</div>`; break;
    case "table": b = `${s.smart ? `<p class="smart">${esc(s.smart)}</p>` : ""}<table><tr>${s.head.map(h => `<th>${esc(h)}</th>`).join("")}</tr>${s.rows.map(r => `<tr>${r.map((c, j) => `<td${j ? "" : ' class="k"'}>${esc(c)}</td>`).join("")}</tr>`).join("")}</table><p class="foot">${esc(s.foot)}</p>`; break;
    case "image": case "risk": b = `<div class="two wide"><figure class="zoom">${I(s.img)}</figure>${ul(s.side)}</div>`; break;
    case "raci": b = `<table class="raci"><tr>${s.head.map(h => `<th>${esc(h)}</th>`).join("")}</tr>${s.rows.map(r => `<tr>${r.map((c, j) => j ? `<td class="${RC[c]}">${esc(c)}</td>` : `<td class="k">${esc(c)}</td>`).join("")}</tr>`).join("")}</table><p class="foot">${esc(s.legend)}</p>`; break;
    case "pert": b = `<figure class="zoom pert">${I(s.img)}</figure><div class="chain">${s.chain.map(c => `<span>${esc(c)}</span>`).join("<i>›</i>")}</div><p class="strong">${esc(s.foot)}</p>`; break;
    case "steer": b = `<div class="two"><div class="tl">${s.events.map(([d, f, a]) => `<div><span class="d">${d}</span><p><b>${esc(f)}</b><br>→ ${esc(a)}</p></div>`).join("")}</div><div class="kpis">${s.kpis.map(([v, l]) => `<div><b>${esc(v)}</b><span>${esc(l)}</span></div>`).join("")}</div></div>`; break;
    case "demo": b = `<div class="three"><figure class="zoom">${I(s.img)}</figure><figure>${I(s.img2)}</figure>${ul(s.points)}</div>`; break;
    case "end": b = `<h1 class="endt">${esc(s.title)}</h1>${ul(s.points)}<p class="thanks">${esc(s.thanks)}</p>`; break;
  }
  const dark = s.kind === "title" || s.kind === "end";
  return `<section class="slide${dark ? " dark" : ""}" data-notes="${esc(s.notes)}">${logo}${head}<div class="body">${b}</div>${chips(s.links)}<footer><span>${dark ? "" : "ISEN Méditerranée – Toulon · Group 21 · CMOS Inverter · Mid-term review"}</span><span>${i + 1} / ${n}</span></footer></section>`;
}

const deck = lang => { const S = slides(lang); return S.map((s, i) => render(s, i, S.length)).join("\n"); };
const html = `<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Group 21 – CMOS Inverter – Mid-term review</title><style>
:root{--navy:#1E2761;--blue:#3B6FB6;--red:#C0392B;--amber:#F2A900;--bg:#F5F6FA;--ink:#222831;--grey:#6B7280;--line:#D5D9E4}
*{box-sizing:border-box}html,body{margin:0;height:100%;background:#0d1230;font-family:Calibri,"Segoe UI",Arial,sans-serif;color:var(--ink)}
#stage{position:fixed;inset:0;display:flex;align-items:center;justify-content:center}
.deck{display:none}.deck.on{display:block}
.slide{display:none;position:relative;width:1280px;height:720px;background:#fff;padding:34px 52px 40px;overflow:hidden;transform-origin:center}
.slide.cur{display:flex;flex-direction:column}
.sec{font-size:13px;letter-spacing:2px;text-transform:uppercase;color:var(--grey);font-weight:700;display:flex;align-items:center;gap:8px}
.dot{width:12px;height:12px;border-radius:50%;background:var(--amber)}
h2{font-family:Cambria,Georgia,serif;color:var(--navy);font-size:34px;margin:8px 0 16px}
.body{flex:1;min-height:0}
ul{margin:0;padding-left:22px;font-size:19px;line-height:1.4}li{margin-bottom:10px}
.two{display:grid;grid-template-columns:1.7fr 1fr;gap:28px;height:100%}.two.wide{grid-template-columns:2.1fr 1fr}
.two.wide ul{font-size:17px}
figure{margin:0;display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:0}
figure img{max-width:100%;max-height:470px;object-fit:contain;border-radius:6px}
figcaption{font-size:13px;color:var(--grey);font-style:italic;margin-top:6px}
.zoom img{cursor:zoom-in}
.big{font-family:Cambria,Georgia,serif;font-style:italic;color:var(--red);font-size:26px;margin:0 0 18px}
.cards{display:grid;grid-template-columns:1fr 1fr;gap:18px}
.card{background:var(--bg);border:1px solid var(--line);border-left:7px solid var(--navy);padding:16px 20px}
.cards .c0{border-left-color:var(--blue)}.cards .c1{border-left-color:var(--red)}.cards .c2{border-left-color:var(--amber)}
.card h3{font-family:Cambria,Georgia,serif;margin:0 0 8px;font-size:22px;color:var(--navy)}.card p{margin:0;font-size:17px}
.flow{display:flex;align-items:center;gap:6px;margin-bottom:20px}.flow div{flex:1;background:var(--blue);color:#fff;border-radius:10px;padding:10px;text-align:center}
.flow div:nth-child(4n+3){background:var(--navy)}.flow i{color:var(--amber);font-style:normal;font-size:24px;font-weight:700}
.flow b{display:block;font-size:16px}.flow small{font-size:13px;opacity:.85}
.tools{display:grid;grid-template-columns:repeat(3,1fr);gap:16px}.tools .card p{font-size:15px;margin-bottom:10px}
.tools a{display:block;color:var(--blue);font-weight:700;text-decoration:none;font-size:15px;margin-top:4px}.tools a:hover{text-decoration:underline}
table{border-collapse:collapse;width:100%;font-size:16px}th{background:var(--navy);color:#fff;text-align:left;padding:8px 10px}
td{padding:8px 10px;border-bottom:1px solid var(--line)}tr:nth-child(even) td{background:var(--bg)}td.k{font-weight:700;color:var(--navy)}
.smart{color:var(--red);font-weight:700;margin:0 0 10px;font-size:16px}.foot{color:var(--grey);font-style:italic;font-size:15px;margin-top:14px}
.raci th{text-align:center;font-size:14px}.raci td{text-align:center;font-weight:700;color:#fff;border:2px solid #fff}.raci td.k{text-align:left;background:var(--bg);color:var(--navy)}
.raci td.a{background:var(--red)}.raci td.r{background:var(--blue)}.raci td.c{background:var(--amber)}.raci td.i{background:#9AA3B5}.raci td.n{background:#E5E7EB;color:#9AA3B5}
.pert img{max-height:300px}.chain{display:flex;align-items:center;gap:4px;margin:14px 0}.chain span{flex:1;background:var(--red);color:#fff;border-radius:8px;padding:10px 4px;text-align:center;font-weight:700;font-size:14px}
.chain i{color:var(--red);font-style:normal;font-size:22px}.strong{font-weight:700;color:var(--navy);font-size:18px}
.tl>div{display:flex;gap:14px;align-items:center;margin-bottom:16px}.tl .d{background:var(--amber);color:var(--navy);font-weight:700;border-radius:20px;padding:8px 12px;min-width:78px;text-align:center}
.tl p{margin:0;font-size:16px;color:var(--grey)}.tl b{color:var(--ink)}
.kpis{display:grid;grid-template-columns:1fr 1fr;gap:14px;align-content:start}.kpis div{background:var(--bg);border:1px solid var(--line);padding:18px 10px;text-align:center}
.kpis b{display:block;font-family:Cambria,Georgia,serif;color:var(--red);font-size:34px}.kpis span{font-size:14px}
.three{display:grid;grid-template-columns:1.6fr .6fr 1fr;gap:20px;height:100%}.three ul{font-size:17px}
.links{display:flex;gap:10px;flex-wrap:wrap;margin:10px 0 14px}.links a{border:1.5px solid var(--blue);background:#EAF0FA;color:var(--blue);font-weight:700;text-decoration:none;border-radius:18px;padding:6px 14px;font-size:15px}
.links a:hover{background:var(--blue);color:#fff}
footer{position:absolute;left:0;right:0;bottom:0;height:34px;background:var(--navy);color:#C9CFE3;display:flex;justify-content:space-between;align-items:center;padding:0 52px;font-size:13px}
.dark{background:var(--navy);color:#fff;border-left:24px solid var(--amber);padding:70px 80px 0}.dark footer{background:transparent}
.dark h1{font-family:Cambria,Georgia,serif;font-size:56px;margin:120px 0 18px;max-width:820px}.dark .sub{color:var(--amber);font-size:24px;margin:0 0 40px}
.dark .ppl{font-size:19px;margin:0 0 8px}.dark .cl{font-size:17px;color:#C9CFE3;margin:0}
.chipsT{position:absolute;right:80px;top:70px;display:flex;flex-direction:column;gap:12px}.chipsT span{width:220px;padding:14px;border-radius:40px;text-align:center;font-weight:700;font-size:20px}
.chipsT .p{background:var(--red)}.chipsT .n{background:var(--blue)}
.dark .endt{margin:110px 0 30px}.dark ul{font-size:24px}.thanks{font-family:Cambria,Georgia,serif;color:var(--amber);font-size:46px;font-weight:700;margin-top:50px}
.logo{position:absolute;top:10px;right:130px;height:44px;width:185px;background:url(${img("isen_logo_light.png")}) no-repeat center/contain}.logo.d{top:44px;left:80px;right:auto;height:72px;width:302px;background-image:url(${img("isen_logo_dark.png")})}
#bar{position:fixed;top:10px;right:14px;display:flex;gap:6px;z-index:5}#bar button{background:#ffffffdd;border:0;border-radius:16px;padding:6px 12px;font-weight:700;cursor:pointer;color:var(--navy)}
#bar button.on{background:var(--amber)}
#notes{position:fixed;left:0;right:0;bottom:0;background:#000c;color:#fff;padding:12px 20px;font-size:16px;display:none;z-index:6}
#lb{position:fixed;inset:0;background:#000e;display:none;align-items:center;justify-content:center;z-index:9;cursor:zoom-out}#lb img{max-width:96vw;max-height:94vh;background:#fff}
@media print{#bar,#notes{display:none}#stage{position:static;display:block}.deck{display:block!important}.slide{display:flex!important;transform:none!important;page-break-after:always}.deck:not(.on){display:none!important}}
</style></head><body>
<div id="bar"><button data-l="en">EN</button><button data-l="fr">FR</button><button id="nb" title="N">Notes</button><button id="fs" title="F">⛶</button></div>
<div id="stage"><div class="deck" id="en">${deck("en")}</div><div class="deck" id="fr">${deck("fr")}</div></div>
<div id="notes"></div><div id="lb"><img alt=""></div>
<script>
let lang=(location.hash.match(/(en|fr)/)||[,"fr"])[1], idx=0, notes=false;
const $=s=>document.querySelector(s);
function slidesOf(){return [...document.querySelectorAll('#'+lang+' .slide')]}
function fit(){const s=Math.min(innerWidth/1280,innerHeight/720)*0.98;document.querySelectorAll('.slide').forEach(e=>e.style.transform='scale('+s+')')}
function show(){document.querySelectorAll('.deck').forEach(d=>d.classList.toggle('on',d.id===lang));
 const S=slidesOf();idx=Math.max(0,Math.min(idx,S.length-1));S.forEach((e,i)=>e.classList.toggle('cur',i===idx));
 document.querySelectorAll('#bar [data-l]').forEach(b=>b.classList.toggle('on',b.dataset.l===lang));
 $('#notes').style.display=notes?'block':'none';$('#notes').textContent=S[idx].dataset.notes;document.documentElement.lang=lang;history.replaceState(null,'','#'+lang+'-'+(idx+1));fit()}
const m=location.hash.match(/-(\\d+)/);if(m)idx=+m[1]-1;
document.querySelectorAll('#bar [data-l]').forEach(b=>b.onclick=()=>{lang=b.dataset.l;show()});
$('#nb').onclick=()=>{notes=!notes;show()};$('#fs').onclick=()=>document.fullscreenElement?document.exitFullscreen():document.documentElement.requestFullscreen();
addEventListener('keydown',e=>{if(['ArrowRight','PageDown',' '].includes(e.key)){idx++;show()}else if(['ArrowLeft','PageUp'].includes(e.key)){idx--;show()}
 else if(e.key==='n'||e.key==='N'){notes=!notes;show()}else if(e.key==='f'||e.key==='F'){$('#fs').click()}else if(e.key==='l'||e.key==='L'){lang=lang==='en'?'fr':'en';show()}else if(e.key==='Escape'){$('#lb').style.display='none'}});
document.addEventListener('click',e=>{const im=e.target.closest('.zoom img');if(im){$('#lb img').src=im.src;$('#lb').style.display='flex';return}
 if(e.target.closest('#lb')){$('#lb').style.display='none';return}
 if(e.target.closest('a,button'))return; if(e.target.closest('#stage')){idx+=(e.clientX>innerWidth/3?1:-1);show()}});
addEventListener('resize',fit);show();
</script></body></html>`;
const out = path.join(__dirname, "out", "21_EmbeddedSystems_CMOS_MidTermReview_v1.0_EN-FR.html");
fs.writeFileSync(out, html); console.log(out, (html.length / 1e6).toFixed(1) + " MB");
