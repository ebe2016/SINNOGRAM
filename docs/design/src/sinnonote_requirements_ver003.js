/*
 * File: sinnonote_requirements_ver003.js
 * Purpose: drawing of the requirements part of SINNONOTE, for Ismail's approval (voice, 29 Dec 2026, 16:37 to 16:39).
 * What it does: a phone that can be used: paste a picture, draw on it, put numbered marks on it, write a line for each mark; every requirement
 *               gets its number and stands in a list with Not done, Done or Seen; it is sent with its pictures and followed.
 * Rules: numbers follow his standard: SIN-A23, and SIN-A23.01, .02 for the marks of one picture; never used twice. Made-up data. Nothing is built or sent.
 * Created: 2026-12-29 (ver003; adds to SINNONOTE_ver002, whose other screens stay as they are)
 */
(() => {
'use strict';
const $ = (s) => document.querySelector(s), esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);
const I = { back: 'M19 12H5M11 6l-6 6 6 6', go: 'M9 6l6 6-6 6', pen: 'M4 20h4L18.5 9.500a2.800 2.800 0 0 0-4-4L4 16z', cam: 'M5 7h2l2-3h6l2 3h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2M12 16a3 3 0 1 0 0-6 3 3 0 0 0 0 6', paste: 'M9 4h6v3H9zM9 5H6v16h12V5h-3M9 12h6M9 16h6', ring: 'M12 5c5 0 9 3 9 7s-4 7-9 7-9-3-9-7 4-7 9-7', arrow: 'M5 19L19 5M10 5h9v9', undo: 'M9 14L4 9l5-5M4 9h10a6 6 0 0 1 0 12h-3', tick: 'M5 12l5 5 9-10', mic: 'M9 5a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0zM5 10a7 7 0 0 0 14 0M12 17v4', plus: 'M12 5v14M5 12h14', send: 'M4 12l16-8-6 16-3-7z', bin: 'M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13', finger: 'M7 11a5 5 0 0 1 10 0c0 4-1 7-2 9M12 11c0 4-1 7-3 9M5 16c1-2 1-3 1-5' };
const ic = (n, s = 22) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" aria-hidden="true"><path d="${I[n]}"/></svg>`;
const A = (a, v = '') => `data-a="${a}" data-v="${esc(v)}"`;
/* 1. Made-up data: a small picture of a page, and requirements */
const shot = (h, b1, b2) => 'data:image/svg+xml,' + encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 520"><rect width="640" height="520" fill="#F2F5F9"/><rect width="640" height="84" fill="#1C3557"/><text x="28" y="54" font-family="sans-serif" font-size="30" font-weight="700" fill="#fff">${h}</text><rect x="28" y="112" width="584" height="120" rx="18" fill="#fff" stroke="#D5DEEA"/><rect x="52" y="140" width="300" height="20" rx="6" fill="#8FA1B5"/><rect x="52" y="178" width="430" height="16" rx="6" fill="#C9D4E0"/><rect x="28" y="256" width="584" height="120" rx="18" fill="#fff" stroke="#D5DEEA"/><rect x="52" y="284" width="240" height="20" rx="6" fill="#8FA1B5"/><rect x="52" y="322" width="380" height="16" rx="6" fill="#C9D4E0"/><rect x="28" y="412" width="284" height="72" rx="18" fill="#1557A8"/><text x="170" y="457" text-anchor="middle" font-family="sans-serif" font-size="26" font-weight="700" fill="#fff">${b1}</text><rect x="328" y="412" width="284" height="72" rx="18" fill="#fff" stroke="#1557A8" stroke-width="3"/><text x="470" y="457" text-anchor="middle" font-family="sans-serif" font-size="26" font-weight="700" fill="#1557A8">${b2}</text></svg>`);
const P1 = shot('Link tools', 'Save', 'Share'), P2 = shot('Tools', 'Open', 'Close');
let R = [
  { no: 'SIN-A23.01', pic: P1, at: [26, 86], t: 'Baada ya kuhifadhi, kitufe kiseme "Saved"', st: 2, a: 'Imefanyika kwenye toleo la mfano. Angalia ukurasa wa Link tools.' },
  { no: 'SIN-A23.02', pic: P1, at: [73, 86], t: 'Kitufe cha Share kionekane muda wote', st: 1, a: 'Imefanyika. Tafadhali kiangalie kwenye simu yako.' },
  { no: 'SIN-A24', pic: P2, at: null, t: 'Mpangilio wa ukurasa wa Tools upangwe upya', st: 0 },
  { no: 'SIN-A25', pic: '', at: null, t: 'Namba ya toleo ionekane juu ya Home', st: 0 },
];
const ST = ['Not done', 'Done', 'Seen'];
let S = { v: 'list', f: 'All', one: 1, sheet: '', d: null, tool: 'mark', next: 26 };
const fresh = () => ({ pic: '', ink: [], marks: [], t: '' });
/* 2. The screens */
const thumb = (r) => r.pic ? `<i class="th" style="background-image:url('${r.pic}')"></i>` : `<i class="th tx">Aa</i>`;
const tag = (n) => `<em class="q q${n}">${n ? ic('tick', 14) : ''}${ST[n]}</em>`;
const picture = (pic, marks, ink = '') => `<div class="cv"><img src="${pic}" alt="The picture of this requirement">${ink}${marks.map((m, k) => `<b class="mk" style="left:${m.x}%;top:${m.y}%">${m.n || k + 1}</b>`).join('')}</div>`;
const V = {
  list: () => { const n = R.filter((r) => !r.st).length, L = R.map((r, k) => [r, k]).filter(([r]) => S.f === 'All' || ST[r.st] === S.f);
    return ['Requirements · SINNOGRAM', 0, `<div class="sum"><div><b>${R.length}</b><small>in all</small></div><div class="w"><b>${n}</b><small>not done</small></div><div class="d"><b>${R.length - n}</b><small>done</small></div></div>
    <button class="quick" ${A('new')}>${ic('paste')}<span>Paste a requirement</span></button>
    <div class="ch">${['All', ...ST].map((x) => `<button ${A('f', x)} aria-pressed="${x === S.f}">${x}</button>`).join('')}</div>
    <section>${L.map(([r, k]) => `<button class="row" ${A('one', k)}>${thumb(r)}<span><small class="no">${r.no}</small><b>${esc(r.t)}</b></span>${tag(r.st)}</button>`).join('') || '<p class="none">Nothing here.</p>'}</section>`]; },
  add: () => { const d = S.d; return ['New requirement', 1, d.pic ? `<div id="board">${picture(d.pic, d.marks, '<canvas id="ink" width="640" height="520"></canvas>')}</div>
    <div class="tl four">${[['mark', 'Number', '<strong>1</strong>'], ['pen', 'Pen', ic('pen')], ['ring', 'Circle', ic('ring')], ['arrow', 'Arrow', ic('arrow')], ['undo', 'Undo', ic('undo')]].map(([k, w, i]) => `<button ${A('t', k)} aria-pressed="${S.tool === k}">${i}${w}</button>`).join('')}</div>
    <p class="note">${d.marks.length ? 'Each number is one requirement. Write what you want.' : 'Tap the place you mean: it gets a number. Tap another place for another requirement.'}</p>
    ${d.marks.map((m, k) => `<div class="ln"><b class="mk s">${k + 1}</b><textarea rows="2" data-m="${k}" aria-label="Requirement ${k + 1}" placeholder="What should change here?">${esc(m.t)}</textarea><button ${A('mic', k)} aria-label="Speak">${ic('mic')}</button><button ${A('del', k)} aria-label="Remove">${ic('bin')}</button></div>`).join('')}
    ${d.marks.length ? '' : `<textarea rows="3" id="dt" placeholder="Or write one requirement for the whole picture">${esc(d.t)}</textarea>`}` :
    `<button class="drop" ${A('paste')}>${ic('paste', 34)}<b>Paste a picture</b><small>The one you copied</small></button><div class="two"><button class="btn" ${A('paste')}>${ic('cam', 20)} Take or choose</button><button class="btn" ${A('say', 'The picture you share from any app opens here')}>${ic('send', 20)} Share here</button></div><textarea rows="4" id="dt" placeholder="Or write a requirement without a picture">${esc(d.t)}</textarea>`,
    `<button class="btn m" ${A('save')}>Save and number</button>`]; },
  one: () => { const r = R[S.one]; return [r.no, 1, `${r.pic ? picture(r.pic, r.at ? [{ x: r.at[0], y: r.at[1], n: r.no.includes('.') ? +r.no.slice(-2) : 1 }] : []) : ''}<section class="pg"><h2>${esc(r.t)}</h2><small>${r.no} · SINNOGRAM · given to Claude</small></section>
    <ol class="way">${['Not done', 'Done by Claude', 'Seen by you'].map((x, k) => `<li class="${k < r.st ? 'ok' : k === r.st ? 'on' : ''}">${x}</li>`).join('')}</ol>${r.a ? `<div class="ans"><b>Claude</b><p>${esc(r.a)}</p></div>` : '<p class="note">Claude writes here when it is done.</p>'}`, r.st === 1 ? `<button class="btn" ${A('no')}>Not right, open again</button><button class="btn m" ${A('yes')}>I have seen it</button>` : '']; },
  sheet: () => ['What Claude reads', 1, `<p class="note">The project's sheet, tab Requirements. The same numbers as on the phone.</p><div class="sc"><table><tr><th>No</th><th>Picture</th><th>Requirement</th><th>Done?</th></tr>${R.map((r) => `<tr><td>${r.no}</td><td>${r.pic ? '<u>open</u>' : ''}</td><td>${esc(r.t)}</td><td>${r.st ? '☑ Yes' : '☐ Not yet'}</td></tr>`).join('')}</table></div><section class="pg"><b>How it works</b><p>1. You save: the words, the number and the picture with its marks go to the sheet.</p><p>2. Before starting, Claude reads every row that is not done.</p><p>3. Claude ticks a row only when it is finished, and says where to see it.</p><p>4. You press "I have seen it", or open it again.</p></section>`],
};
const SH = { ask: () => { const n = S.made; return `<h2>${n.length === 1 ? '1 requirement is' : n.length + ' requirements are'} ready</h2>${n.map((r) => `<div class="kv2"><b>${r.no}</b><span>${esc(r.t)}</span></div>`).join('')}<button class="btn m" ${A('sent')}>${ic('finger')} Send to Claude</button><button class="btn" ${A('later')}>Keep, send later</button><small>The picture goes too. Only this project's people can open it.</small>`; } };
/* 3. What each button does */
const draw = () => { const [h, b, m, f] = V[S.v](), y = $('main') ? $('main').scrollTop : 0, same = draw.v === S.v; draw.v = S.v;
  $('#ph').innerHTML = `<header>${b ? `<button ${A('back')} aria-label="Back">${ic('back')}</button>` : ''}<b>${esc(h)}</b></header><main>${m}</main>${f ? `<footer>${f}</footer>` : ''}${S.sheet ? `<div class="ov"><div class="sh">${SH[S.sheet]()}</div></div>` : ''}`;
  if (same) $('main').scrollTop = y; $('#pick').value = S.v; if ($('#ink')) board(); };
const toast = (w) => { const t = $('#to'); t.textContent = w; t.hidden = false; clearTimeout(toast.x); toast.x = setTimeout(() => (t.hidden = true), 2600); };
const paint = (g, L) => { g.clearRect(0, 0, 640, 520); g.lineWidth = 7; g.lineCap = g.lineJoin = 'round'; g.strokeStyle = '#D6263B'; L.forEach(({ k, p }) => { const a = p[0], z = p[p.length - 1]; g.beginPath(); if (k === 'pen') p.forEach((q, i) => g[i ? 'lineTo' : 'moveTo'](...q)); else if (k === 'ring') g.ellipse((a[0] + z[0]) / 2, (a[1] + z[1]) / 2, Math.abs(z[0] - a[0]) / 2, Math.abs(z[1] - a[1]) / 2, 0, 0, 7); else { const w = Math.atan2(z[1] - a[1], z[0] - a[0]); g.moveTo(...a); g.lineTo(...z); [2.6, -2.6].forEach((d) => { g.moveTo(...z); g.lineTo(z[0] + 30 * Math.cos(w + d), z[1] + 30 * Math.sin(w + d)); }); } g.stroke(); }); };
function board() { const c = $('#ink'), g = c.getContext('2d'), d = S.d; paint(g, d.ink); let now = null; const at = (e) => { const r = c.getBoundingClientRect(); return [(e.clientX - r.left) * 640 / r.width, (e.clientY - r.top) * 520 / r.height]; };
  c.onpointerdown = (e) => { if (S.tool === 'mark') { const [x, y] = at(e); d.marks.push({ x: x / 6.4, y: y / 5.2, t: d.t }); d.t = ''; draw(); setTimeout(() => { const T = document.querySelectorAll('[data-m]'); T[T.length - 1].focus({ preventScroll: true }); }, 60); return; } c.setPointerCapture(e.pointerId); now = { k: S.tool, p: [at(e)] }; d.ink.push(now); };
  c.onpointermove = (e) => { if (now) { now.p.push(at(e)); paint(g, d.ink); } }; c.onpointerup = () => { if (now && now.p.length < 3) { d.ink.pop(); paint(g, d.ink); } now = null; }; }
const DO = {
  back: () => { S.v = 'list'; draw(); }, say: toast, f: (x) => { S.f = x; draw(); }, one: (k) => { S.one = +k; S.v = 'one'; draw(); }, new: () => { S.d = fresh(); S.v = 'add'; draw(); }, paste: () => { S.d.pic = P2; S.tool = 'mark'; draw(); },
  t: (k) => { if (k === 'undo') { if (S.d.ink.length) S.d.ink.pop(); else S.d.marks.pop(); } else S.tool = k; draw(); }, del: (k) => { S.d.marks.splice(k, 1); draw(); }, mic: (k) => { S.d.marks[k].t += 'Mfano wa maneno yaliyosemwa.'; draw(); },
  save: () => { const d = S.d, L = d.marks.length ? d.marks : [{ t: d.t }]; if (L.some((m) => !m.t.trim())) { toast(d.marks.length ? 'Write what each number means' : 'Write what you want'); return; } const no = 'SIN-A' + S.next++;
    S.made = L.map((m, k) => ({ no: L.length > 1 ? no + '.' + String(k + 1).padStart(2, '0') : no, pic: d.pic, at: m.x === undefined ? null : [m.x, m.y], t: m.t.trim(), st: 0 })); S.sheet = 'ask'; draw(); },
  sent: () => { R = [...S.made, ...R]; S.sheet = ''; S.f = 'All'; S.v = 'list'; draw(); toast('Drawing only: nothing was sent'); }, later: () => { DO.sent(); toast('Kept on this phone'); }, yes: () => { R[S.one].st = 2; draw(); }, no: () => { R[S.one].st = 0; R[S.one].a = ''; draw(); toast('Open again. Say what is wrong'); },
};
document.addEventListener('click', (e) => { const b = e.target.closest('[data-a]'); if (b) DO[b.dataset.a](b.dataset.v); });
document.addEventListener('input', (e) => { const t = e.target; if (t.dataset.m) S.d.marks[t.dataset.m].t = t.value; if (t.id === 'dt') S.d.t = t.value; });
$('#pick').onchange = (e) => { S.sheet = ''; S.v = e.target.value; if (S.v === 'add') { S.d = { ...fresh(), pic: P2, ink: [{ k: 'ring', p: [[12, 398], [170, 440], [328, 500]] }], marks: [{ x: 46, y: 74, t: 'Kitufe hiki kiwe kikubwa zaidi' }, { x: 84, y: 34, t: 'Maandishi haya yaondolewe' }] }; } if (S.v === 'one') S.one = R.findIndex((r) => r.st === 1); draw(); };
draw();
})();
