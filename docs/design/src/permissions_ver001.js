/*
 * File: permissions_ver001.js
 * Purpose: drawing for Ismail's approval (29 Dec 2026, 17:51 to 17:54): all permissions in one question, then one page after another.
 * What it does: a phone that can be used. The grey pages are examples of Android's own pages; the orange ring shows where to press.
 * Rules: made-up data, nothing is switched on for real. The words come from permissions_words.json, the same as in the app.
 * Created: 2026-12-29 (ver001)
 */
(() => {
'use strict';
const $ = (s) => document.querySelector(s);
const I = { back: 'M19 12H5M11 6l-6 6 6 6', tick: 'M5 12l5 5 9-10', notif: 'M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4', a11y: 'M12 5.500a1.500 1.500 0 1 0 0-3 1.500 1.500 0 0 0 0 3M4 8l8 1.500L20 8M12 9.500V14l-3 7M12 14l3 7', overlay: 'M4 4h12v12H4zM9 16v4h11V9h-4', usage: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18M12 7v5l3 2', battery: 'M3 8h15v8H3zM21 11v2M6 11v2M9 11v2', post: 'M4 5h16v11H10l-5 4v-4H4z', contacts: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21c0-7 16-7 16 0', photos: 'M4 5h16v14H4zM4 16l5-5 4 4 3-3 4 4', mic: 'M12 14a3 3 0 0 0 3-3V6a3 3 0 0 0-6 0v5a3 3 0 0 0 3 3M6 11a6 6 0 0 0 12 0M12 17v4', install: 'M12 4v11M7 11l5 5 5-5M5 20h14', lock: 'M6 11h12v9H6zM9 11V8a3 3 0 0 1 6 0', group: 'M9 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6M3 19c0-4 12-4 12 0M16 6a3 3 0 0 1 0 5M18 14c2 1 3 2 3 5' };
const ic = (n, s = 20) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" aria-hidden="true"><path d="${I[n]}"/></svg>`;
const IDS = Object.keys(W.perms), QUICK = ['post', 'contacts', 'photos', 'mic'];
let sw = 1, S, on;
const L = (k, o = {}) => W.ui[k][sw].replace(/\{(\w)\}/g, (_, x) => o[x]);
const P = (id) => ({ t: W.perms[id][sw], w: W.perms[id][2 + sw] });
const St = (id) => W.steps[id][4 + sw];
const B = (a, words, cls = 'btn', extra = '') => `<button class="${cls}" data-a="${a}" ${extra}>${words}</button>`;
const off = () => IDS.filter((x) => !on[x]);
/* The way: only what is off, the lock first when a switch that Android blocks is off */
const way = () => { const o = off(), r = []; if (!S.lock && (o.includes('notif') || o.includes('a11y'))) r.push('gate'); ['notif', 'a11y', 'overlay', 'usage', 'battery'].forEach((x) => o.includes(x) && r.push(x)); if (o.some((x) => QUICK.includes(x))) r.push('quick'); if (o.includes('install')) r.push('install'); return r; };
const fresh = () => { on = { battery: false }; IDS.forEach((x) => on[x] = false); S = { v: 'ask', w: [], n: 0, from: 'ask', lock: false, bad: false, back: false, help: false, a: '', pop: false, q: 0, tried: false }; };
const head = (t, a) => `<header>${a ? `<button data-a="${a}" aria-label="Back">${ic('back', 24)}</button>` : ''}<b>${t}</b><span class="lang"><button data-a="en" class="${sw ? '' : 'on'}">EN</button><button data-a="sw" class="${sw ? 'on' : ''}">SW</button></span></header>`;
const row = (id, end = '') => `<div class="pr"><span class="tile">${ic(id)}</span><span><b>${P(id).t}</b><small>${P(id).w}</small></span>${end}</div>`;
const ask = () => head('SINNOGRAM') + `<main><div class="big">${L('askHead')}</div><p>${L('askLine')}</p><section>${off().map((x) => row(x)).join('')}</section><p class="note">${L('askFoot')}</p></main><footer>${B('later', L('later'))}${B('yes', L('yes'), 'btn m')}</footer>`;
/* The small picture: what the Android page looks like, with a ring on the place */
const app = '<b>SINNOGRAM</b>';
const mini = (id) => ({ gate: `<div><b>App info</b><span class="ring" style="padding:0 8px;font-weight:700">⋮</span></div><div style="margin-left:35%"><b class="ring">Allow restricted settings</b></div>`, a11y: `<div><b>Installed apps</b>›</div><div class="ring">${app}<i class="sw"></i></div>`, quick: `<div><b>Allow SINNOGRAM to …?</b></div><div class="ring"><b style="text-align:center">Allow</b></div>`, battery: `<div><b>Let app always run in background?</b></div><div class="ring"><b style="text-align:center">Allow</b></div>`, install: `<div><b>Allow from this source</b><i class="sw ring"></i></div>` })[id] || (QUICK.includes(id) ? mini('quick') : `<div class="ring">${app}<i class="sw"></i></div>`);
const words = (id) => id === 'gate' || id === 'quick' ? { t: W.steps[id][sw], w: W.steps[id][2 + sw] } : P(id);
const step = () => { const id = S.w[S.n]; if (!id) return done(); const x = words(id), m = S.w.length, dlg = id === 'quick' || QUICK.includes(id);
  return head(m > 1 ? L('step', { n: S.n + 1, m }) : L('title'), 'stepback') + `<main>${m > 1 ? `<div class="barp"><i style="width:${S.n / m * 100}%"></i></div>` : ''}<div style="display:flex;gap:12px;align-items:center"><span class="tile">${ic(id === 'gate' ? 'lock' : id === 'quick' ? 'post' : id, 24)}</span><div class="big">${x.t}</div></div><p>${x.w}</p>
${S.back && id === 'gate' && !S.help ? `<div class="warn"><b>${L('gateAsk')}</b>${B('gateyes', L('gateYes'), 'btn m')}${B('gateno', L('gateNo'))}</div>` : ''}${S.help && id === 'gate' ? `<div class="warn"><span>${L('gateHelp')}</span>${B('gatetry', L('gateTry'))}${B('gateyes', L('gateYes'))}</div>` : ''}
${S.bad ? `<div class="warn"><b>${L('still')}</b>${id === 'a11y' || id === 'notif' ? `<span>${L('refused')}</span>${B('lockfirst', L('refusedGo'))}` : ''}</div>` : ''}${id === 'quick' ? `<section>${QUICK.filter((q) => !on[q]).map((q) => row(q)).join('')}</section>` : ''}
<h3>${L('where')}</h3><ol>${St(W.steps[id] ? id : 'one').map((l, i) => `<li><i>${i + 1}</i><span>${l}</span></li>`).join('')}</ol><div class="mini" aria-hidden="true">${mini(id)}</div></main><footer>${B('skip', L('skip'))}${B('open', L(dlg || id === 'battery' ? 'askNow' : 'open'), 'btn m')}</footer>`; };
const done = () => { const n = IDS.length - off().length, all = n === IDS.length; return head(L('title')) + `<main><div class="hero"><span class="tile big" style="${all ? 'background:#EAF7DA;color:#345C0B;border-color:#B5D597' : ''}">${ic(all ? 'tick' : 'lock', 36)}</span><div class="big">${all ? L('doneAll') : L('doneSome', { n, m: IDS.length })}</div><p>${L('doneLine')}</p></div>${all ? '' : `<section>${off().map(rowEnd).join('')}</section>`}</main><footer>${B('finish', L('finish'), 'btn m')}</footer>`; };
const rowEnd = (id) => row(id, on[id] ? `<span class="ok" style="flex:none">${ic('tick', 16)}${L('on')}</span>` : B('one:' + id, L('turnOn'), 'go', `aria-label="${L('turnOn')}: ${P(id).t}"`));
const list = () => { const n = off().length; return head('Settings') + `<main><section style="padding:14px"><div class="big">${L('title')}</div><p style="margin:4px 0 10px">${L('listLine')}</p><b>${n ? L('doneSome', { n: IDS.length - n, m: IDS.length }) : L('doneAll')}</b>${n ? `<div style="margin:10px 0 4px">${B('rest', L('rest', { n }), 'btn m')}</div>` : ''}${IDS.map(rowEnd).join('')}</section></main>`; };
const group = () => head('WhatsApp group info') + `<main><p>${sw ? 'Fungua WhatsApp, chagua group, kisha bonyeza jina la group juu.' : 'Open WhatsApp, pick the group, then tap the group name at the top.'}</p>${on.a11y ? `${B('x', 'Open WhatsApp', 'btn m')}${B('x', 'Read the open Group info')}` : `<div class="warn"><b>${L('needHead', { p: P('a11y').t })}</b><span>${P('a11y').w}</span>${B('one:a11y', L('show'), 'btn m')}</div>${B('x', 'Type name and number')}`}</main>`;
/* Android's own pages, as an example */
const AT = { gate: 'App info', notif: 'Notification access', a11y: 'Accessibility', overlay: 'Display over other apps', usage: 'Usage access', install: 'Install unknown apps' };
const TAG = () => `<div class="tagx">${sw ? 'Mfano wa ukurasa wa Android. Bonyeza palipozungushiwa.' : "An example of Android's page. Press where the ring is."}</div>`;
const android = () => { const id = S.a;
  if (id === 'refuse') return `<header><b>Accessibility</b></header>${TAG()}<div class="ov mid"><div class="dlg"><b>App was denied access</b><span>SINNOGRAM</span><button class="ring" data-a="refused">Close</button></div></div>`;
  if (id === 'gate') return `<header><button data-a="ret">${ic('back', 24)}</button><b>App info</b><button data-a="pop" class="${S.pop ? '' : 'ring'}" style="margin:0" aria-label="More">⋮</button></header>${TAG()}${S.pop ? '<div class="pop"><button class="ring" data-a="locked">Allow restricted settings</button></div>' : ''}<main><div class="it"><span>SINNOGRAM</span></div><div class="it"><span>Notifications</span></div><div class="it"><span>Permissions</span></div><div class="it"><span>Battery</span></div></main>`;
  if (id === 'battery') return `<header><b>SINNOGRAM</b></header>${TAG()}<div class="ov mid"><div class="dlg"><b>Let app always run in background?</b><button data-a="ret">Deny</button><button class="ring" data-a="turn">Allow</button></div></div>`;
  if (id === 'quick' || QUICK.includes(id)) { const q = quickNow(); return `<header><b>SINNOGRAM</b></header>${TAG()}<div class="ov mid"><div class="dlg"><span style="color:#174EA6">${ic(q, 28)}</span><b>${{ post: 'Allow SINNOGRAM to send you notifications?', contacts: 'Allow SINNOGRAM to access your contacts?', photos: 'Allow SINNOGRAM to access photos on this device?', mic: 'Allow SINNOGRAM to record audio?' }[q]}</b><button class="ring" data-a="turn">${q === 'photos' ? 'Allow all' : q === 'mic' ? 'While using the app' : 'Allow'}</button><button data-a="deny">Don’t allow</button></div></div>`; }
  return `<header><button data-a="ret">${ic('back', 24)}</button><b>${AT[id]}</b></header>${TAG()}<main>${id === 'a11y' ? '<div class="it"><span>TalkBack<small>Off</small></span></div>' : ''}<button class="it ring" data-a="turn"><span>${id === 'install' ? 'Allow from this source' : 'SINNOGRAM'}<small>Off</small></span><i class="sw"></i></button><div class="it"><span>Mfano App<small>Off</small></span><i class="sw"></i></div></main>`; };
const quickNow = () => S.a === 'quick' ? S.ql[S.q] : S.a;
const next = () => { S.bad = S.back = S.help = false; S.n++; if (S.n >= S.w.length) S.v = S.multi ? 'done' : S.from; };
const go = (w, from, multi = true) => { Object.assign(S, { w, n: 0, from, multi, v: 'step', bad: false, back: false, help: false }); if (!w.length) S.v = 'done'; };
const leave = () => { S.a = ''; S.pop = false; };
const DO = {
  en: () => sw = 0, sw: () => sw = 1, x: () => {}, later: () => S.v = 'list', yes: () => go(way(), 'ask'), rest: () => go(way(), 'list'), finish: () => S.v = 'list',
  stepback: () => { S.bad = S.back = S.help = false; if (S.n > 0) S.n--; else S.v = S.from; }, skip: () => next(), gateyes: () => { S.lock = true; next(); }, gateno: () => S.help = true, gatetry: () => S.a = 'refuse', refused: () => { leave(); S.help = false; S.back = false; },
  lockfirst: () => { S.lock = false; S.w.splice(S.n, 0, 'gate'); S.bad = false; },
  open: () => { S.a = S.w[S.n]; S.q = 0; S.ql = QUICK.filter((q) => !on[q]); }, pop: () => S.pop = true, locked: () => { leave(); S.back = true; },
  ret: () => { const g = S.a === 'gate'; leave(); if (g) S.back = true; else S.bad = true; },
  turn: () => { const q = S.a === 'quick'; on[QUICK.includes(quickNow()) ? quickNow() : S.a] = true; if (q && ++S.q < S.ql.length) return; leave(); next(); },
  deny: () => { if (S.a === 'quick') { if (++S.q < S.ql.length) return; leave(); next(); } else { leave(); S.bad = true; } } };
const draw = () => { document.documentElement.lang = sw ? 'sw' : 'en'; $('#ver').textContent = sw ? 'PENDEKEZO, toleo la 1, 29 Des 2026. Halijajengwa.' : 'PROPOSED, version 1, 29 Dec 2026. Not built.';
  $('#pick').value = S.v; $('#ph').className = S.a ? 'an' : ''; $('#ph').innerHTML = S.a ? android() : { ask, step, done, list, group }[S.v](); };
document.addEventListener('click', (e) => { const b = e.target.closest('[data-a]'); if (!b) return; const a = b.dataset.a; if (a.startsWith('one:')) { const id = a.slice(4); go((!S.lock && ['notif', 'a11y'].includes(id)) ? ['gate', id] : [id], S.v, false); } else DO[a](); draw(); });
$('#pick').addEventListener('change', (e) => { const v = e.target.value; fresh(); if (v === 'step') go(way(), 'ask'); else if (v === 'done') { IDS.forEach((x) => on[x] = !['usage', 'install'].includes(x)); S.v = v; } else if (v === 'list') { ['notif', 'overlay', 'post', 'battery', 'contacts', 'install'].forEach((x) => on[x] = true); S.v = v; } else S.v = v; draw(); });
fresh(); draw();
window.PERM = { get S() { return S; }, get on() { return on; }, IDS };
})();
