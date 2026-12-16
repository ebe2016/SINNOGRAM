/*
 * File: tools/apps-script/InstructionRegister.gs
 * Purpose: LRN-01 / LRN-05 (SIN-CR-20261216-001) – the Google Apps Script web app that connects SINNOGRAM (and the
 *          WhatsApp Cloud API bot) to the central AI Instruction Register in Google Sheets, with screenshot evidence
 *          in Google Drive.
 * What it does:
 *   - doPost(action = "push"):        upserts instruction rows (INS-NNNN) sent by the app; a changed text or status
 *                                     bumps Version and writes a History row; rows are never deleted.
 *   - doPost(action = "pull") / doGet(action = "rules"): returns the instructions (all rows, or only approved ones
 *                                     for the bot) so every agent uses the same approved rules and a reinstalled
 *                                     phone can restore them.
 *   - doPost(action = "evidence"):    saves a teaching screenshot (base64 JPEG) in the evidence Drive folder and
 *                                     writes its link on the instruction row.
 *   - doPost(action = "supervision"): appends LRN-05 supervision findings (one row per finding).
 *   - Every call is written to "Sync log". A shared secret (TOKEN) is required on every call.
 * Setup (owner, once): script.google.com → New project → paste this file → Project settings → Script properties:
 *   REGISTER_SHEET_ID = 1E-YXfywEE0NpebCt6Wpcf6Db_m-F5XyDivUBVvxUJ-w
 *   EVIDENCE_FOLDER_ID = 1fN_6TO7j_X5gVlVo5OWHmse4YO9bALI2
 *   SUPERVISION_SHEET_ID = 1Pww_ecRwbGl7jETb3VAbZB1X3p-bl9FFl20UcyjgSW0   (RPT-01.01 report sheet; empty = the register's Supervision tab)
 *   TOKEN = a long random secret (also saved as the GitHub secret SINNOGRAM_INSTRUCTION_TOKEN)
 *   Deploy → New deployment → Web app → Execute as: Me, Who has access: Anyone → copy the /exec link into the
 *   GitHub secret SINNOGRAM_INSTRUCTION_URL (and/or Settings → AI setup → Instruction register in the app).
 * Created: 2026-12-16 (A087)
 */

// [IR_P001] Column layout of the Register tab (must match the header row)
var COLS = ['Instruction ID', 'Instruction', 'Scope', 'Source', 'Status', 'Version', 'Created', 'Updated',
            'Approved by', 'Evidence URL', 'Hash', 'Agents', 'Notes'];

// [IR_P002] Read a script property
function prop_(k) { return PropertiesService.getScriptProperties().getProperty(k) || ''; }

// [IR_P003] JSON response helper
function out_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }

// [IR_P004] Open a tab of the register spreadsheet
function tab_(name) { return SpreadsheetApp.openById(prop_('REGISTER_SHEET_ID')).getSheetByName(name); }

// [IR_P005] Write one Sync log row
function log_(action, who, ver, rows, result) {
  try { tab_('Sync log').appendRow([new Date(), action, who || '', ver || '', rows || 0, result || '']); } catch (e) { }
}

// [IR_P006] All Register rows as objects (row = sheet row number)
function rows_() {
  var sh = tab_('Register');
  var v = sh.getDataRange().getValues();
  var list = [];
  for (var i = 1; i < v.length; i++) {
    if (!v[i][0]) continue;
    var o = { row: i + 1 };
    for (var c = 0; c < COLS.length; c++) o[COLS[c]] = v[i][c] instanceof Date ? v[i][c].toISOString() : String(v[i][c]);
    list.push(o);
  }
  return list;
}

// [IR_P007] Convert a row object to the JSON the app reads
function toJson_(o) {
  return { id: o['Instruction ID'], text: o['Instruction'], scope: o['Scope'], source: o['Source'],
           status: o['Status'], version: Number(o['Version'] || 1), created: o['Created'], updated: o['Updated'],
           approvedBy: o['Approved by'], evidence: o['Evidence URL'], hash: o['Hash'], agents: o['Agents'], notes: o['Notes'] };
}

// [IR_P008] Web app entry for POST calls from the app
function doPost(e) {
  var body = {};
  try { body = JSON.parse(e.postData.contents); } catch (x) { return out_({ ok: false, error: 'bad json' }); }
  if (!prop_('TOKEN') || body.token !== prop_('TOKEN')) return out_({ ok: false, error: 'unauthorised' });
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    if (body.action === 'push') return out_(push_(body));
    if (body.action === 'pull') { var all = rows_().map(toJson_); log_('pull', body.device, body.version, all.length, 'ok'); return out_({ ok: true, rules: all }); }
    if (body.action === 'evidence') return out_(evidence_(body));
    if (body.action === 'supervision') return out_(supervision_(body));
    return out_({ ok: false, error: 'unknown action' });
  } catch (x) {
    log_(body.action, body.device, body.version, 0, 'error: ' + x);
    return out_({ ok: false, error: String(x) });
  } finally { lock.releaseLock(); }
}

// [IR_P009] Web app entry for GET (WhatsApp Cloud API bot): ?action=rules&token=…&scope=cloud-bot → approved rules
function doGet(e) {
  var p = e.parameter || {};
  if (!prop_('TOKEN') || p.token !== prop_('TOKEN')) return out_({ ok: false, error: 'unauthorised' });
  var scope = p.scope || 'all';
  var list = rows_().map(toJson_).filter(function (r) {
    return r.status === 'approved' && (r.scope === 'all' || r.scope === scope || scope === 'all');
  });
  log_('rules', p.agent || 'get', '', list.length, 'ok');
  return out_({ ok: true, rules: list });
}

// [IR_P010] Upsert instruction rows; text/status change → Version + 1 and a History row
function push_(body) {
  var sh = tab_('Register');
  var hist = tab_('History');
  var existing = {};
  rows_().forEach(function (o) { existing[o['Instruction ID']] = o; });
  var now = new Date().toISOString();
  var n = 0;
  (body.rules || []).forEach(function (r) {
    if (!r.id || !/^INS-\d{4,}$/.test(r.id)) return;
    var old = existing[r.id];
    var vals = [r.id, r.text || '', r.scope || 'all', r.source || '', r.status || 'draft', r.version || 1,
                r.created || now, r.updated || now, r.approvedBy || '', r.evidence || '', r.hash || '',
                r.agents || '', r.notes || ''];
    if (!old) {
      sh.appendRow(vals);
      hist.appendRow([now, r.id, vals[5], 'created', '', vals[1], vals[4], vals[3], body.device || '']);
      n++;
    } else if (old['Instruction'] !== vals[1] || old['Status'] !== vals[4] || old['Scope'] !== vals[2]) {
      // keep the evidence link already in the sheet when the app does not send one
      if (!vals[9]) vals[9] = old['Evidence URL'];
      vals[5] = Math.max(Number(old['Version'] || 1) + 1, Number(vals[5] || 1));
      vals[6] = old['Created'] || vals[6];
      sh.getRange(old.row, 1, 1, COLS.length).setValues([vals]);
      hist.appendRow([now, r.id, vals[5], 'updated', old['Instruction'], vals[1], vals[4], vals[3], body.device || '']);
      n++;
    }
  });
  log_('push', body.device, body.version, n, 'ok');
  return { ok: true, changed: n, rules: rows_().map(toJson_) };
}

// [IR_P011] Save a teaching screenshot in Drive and link it on the instruction row
function evidence_(body) {
  var folder = DriveApp.getFolderById(prop_('EVIDENCE_FOLDER_ID'));
  var name = (body.id || 'INS-unknown') + '_' + Utilities.formatDate(new Date(), 'Africa/Dar_es_Salaam', 'yyyyMMdd_HHmmss') + '.jpg';
  var blob = Utilities.newBlob(Utilities.base64Decode(body.image || ''), 'image/jpeg', name);
  var file = folder.createFile(blob);
  file.setDescription('SINNOGRAM teaching screenshot for ' + (body.id || '') + (body.note ? ' – ' + body.note : ''));
  var url = file.getUrl();
  var found = rows_().filter(function (o) { return o['Instruction ID'] === body.id; })[0];
  if (found) tab_('Register').getRange(found.row, COLS.indexOf('Evidence URL') + 1).setValue(url);
  log_('evidence', body.device, body.version, 1, 'ok ' + name);
  return { ok: true, url: url };
}

// [IR_P012] Append LRN-05 supervision findings
function supervision_(body) {
  // RPT-01.01: the dedicated report sheet (DOC-02.04); falls back to the register's Supervision tab
  var rid = prop_('SUPERVISION_SHEET_ID');
  var sh = rid ? SpreadsheetApp.openById(rid).getSheets()[0] : tab_('Supervision');
  var f = body.findings || [];
  f.forEach(function (x) {
    sh.appendRow([body.runId || '', new Date(), x.id || '', x.type || '', x.severity || '', (x.instructions || []).join(', '),
                  x.finding || '', x.recommendation || '', x.reviewer || '', x.status || 'open']);
  });
  log_('supervision', body.device, body.version, f.length, 'ok');
  return { ok: true, written: f.length };
}
