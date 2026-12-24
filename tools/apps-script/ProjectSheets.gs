/*
 * File: tools/apps-script/ProjectSheets.gs
 * Purpose: SIN-A08 – Ismail's own Google Apps Script that lets SINNOGRAM read the project sheets live and save his answers.
 * What it does: Reads the Project Directory of the Master Documentation Centre, opens each project's own sheet and returns its
 *               AI Assignment Log and Minutes. Saves an answer as a NEW row in the "Minutes" tab of that project's sheet
 *               (the tab is made on the first answer; no other tab, column or row is added, moved or removed).
 *               For Approved, Rejected and Accepted it also adds the decision to that assignment's "Admin decision" and
 *               "Approval evidence" cells, keeping what was there, and moves "Approval state" on. It keeps no copy.
 *               Every request needs the secret that connect() makes. The secret is never written in this file.
 * Owner setup: 1. script.google.com, New project, paste this file, save.
 *              2. Run connect() once and allow access. It asks nothing else and prints "Now deploy".
 *              3. Deploy, New deployment, Web app. Execute as: Me. Who has access: Anyone. Deploy.
 *              4. Copy the web app link (ends with /exec). Put it in place of PASTE_LINK_HERE in connect(), run connect()
 *                 again, and copy the connection code it prints into SINNOGRAM, Projects, Connect the sheets.
 *              New code for a lost phone: run newSecret(), then connect().
 * Created: 2026-12-24 (A099)
 */

var LINK = 'PASTE_LINK_HERE';
var LOG_TAB = 'AI Assignment Log';
var MINUTES_TAB = 'Minutes';
var MINUTE_HEAD = ['Thread ID', 'Minute', 'Date and time (EAT)', 'From', 'To', 'Message', 'Decision', 'Next actor', 'Saved by', 'Client ID'];
var SHARED = 'ALL';
var ZONE = 'Africa/Dar_es_Salaam';
var MAX_CELL = 6000;

// [P001] Owner functions, run by hand in the Apps Script editor
function connect() {
  var props = PropertiesService.getScriptProperties();
  if (!props.getProperty('TOKEN')) newSecret();
  if (!props.getProperty('MASTER_ID')) {
    var found = DriveApp.searchFiles('title = "Sinnovate Master Documentation Centre" and trashed = false and mimeType = "application/vnd.google-apps.spreadsheet"');
    if (!found.hasNext()) throw new Error('The Sinnovate Master Documentation Centre was not found in this Google account.');
    var file = found.next();
    if (found.hasNext()) throw new Error('More than one Sinnovate Master Documentation Centre was found. Set MASTER_ID in Script properties.');
    props.setProperty('MASTER_ID', file.getId());
  }
  var n = directory_().length;
  if (LINK.indexOf('https://') !== 0) { Logger.log('Access is ready, ' + n + ' projects found. Now deploy as a web app, then paste its link in place of PASTE_LINK_HERE and run connect() again.'); return; }
  Logger.log('Connection code (keep it private, it can approve work):\n' + LINK + '#' + props.getProperty('TOKEN'));
}

function newSecret() {
  var s = (Utilities.getUuid() + Utilities.getUuid()).replace(/-/g, '');
  PropertiesService.getScriptProperties().setProperty('TOKEN', s);
}

// [P002] Requests from the phone (POST only, so the secret is never part of a link)
function doPost(e) {
  try {
    var body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    var token = PropertiesService.getScriptProperties().getProperty('TOKEN');
    if (!token || body.token !== token) return out_({ ok: false, error: 'unauthorized' });
    if (body.action === 'board') return out_(board_());
    if (body.action === 'minute') return out_(minute_(body));
    return out_({ ok: false, error: 'unknown action' });
  } catch (err) {
    return out_({ ok: false, error: String((err && err.message) || err).slice(0, 200) });
  }
}
function doGet() { return out_({ ok: false, error: 'unauthorized' }); }
function out_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }

// [P003] The project list comes from the master sheet, never from this file or the app
function directory_() {
  var id = PropertiesService.getScriptProperties().getProperty('MASTER_ID');
  if (!id) throw new Error('Run connect() first');
  var sh = SpreadsheetApp.openById(id).getSheetByName('Project Directory');
  var range = sh.getDataRange(), values = range.getDisplayValues(), rich = range.getRichTextValues(), forms = range.getFormulas();
  var head = findHead_(values, 'project key');
  if (!head) throw new Error('The Project Directory has no "Project key" column');
  var out = [];
  for (var r = head.row + 1; r < values.length; r++) {
    var key = values[r][head.col['project key']].trim();
    if (!key || /companion/i.test(values[r][head.col['record role']] || '')) continue;
    var c = head.col['tracker link'];
    var link = (rich[r][c] && rich[r][c].getLinkUrl()) || (forms[r][c].match(/https:[^"]+/) || [''])[0] || (values[r][c].match(/^https:\S+/) || [''])[0];
    var m = link.match(/\/d\/([A-Za-z0-9_-]+)/);
    out.push({ key: key, name: values[r][head.col['project / record']].trim(), id: m ? m[1] : '' });
  }
  return out;
}

function findHead_(values, first) {
  for (var r = 0; r < Math.min(values.length, 12); r++) {
    var row = values[r].map(function (v) { return String(v).trim().toLowerCase(); });
    if (row.indexOf(first) >= 0) {
      var col = {};
      row.forEach(function (name, i) { if (name && !(name in col)) col[name] = i; });
      return { row: r, col: col };
    }
  }
  return null;
}

// [P004] Read everything live
function board_() {
  var projects = directory_().map(function (p) {
    if (!p.id) return { key: p.key, name: p.name, url: '', ok: false, error: 'No tracker link in the Project Directory' };
    var url = 'https://docs.google.com/spreadsheets/d/' + p.id + '/edit';
    try {
      var ss = SpreadsheetApp.openById(p.id);
      return { key: p.key, name: p.name, url: url, ok: true, log: log_(ss), minutes: minutes_(ss) };
    } catch (err) {
      return { key: p.key, name: p.name, url: url, ok: false, error: String((err && err.message) || err).slice(0, 200) };
    }
  });
  var masterId = PropertiesService.getScriptProperties().getProperty('MASTER_ID');
  var shared = { key: SHARED, name: 'Shared by all projects', url: 'https://docs.google.com/spreadsheets/d/' + masterId + '/edit' };
  try {
    var master = SpreadsheetApp.openById(masterId);
    shared.ok = true; shared.log = []; shared.minutes = minutes_(master); shared.rules = rules_(master);
  } catch (err) { shared.ok = false; shared.error = String((err && err.message) || err).slice(0, 200); }
  return { ok: true, projects: [shared].concat(projects) };
}

var LOG_COLS = {
  id: 'assignment id', req: 'master requirement id', scope: 'deliverable / scope', ai: 'assigned ai', capability: 'capability decision',
  why: 'scrutiny / rationale', blockers: 'alternatives / blockers', criteria: 'acceptance criteria', due: 'due date',
  status: 'assignment status', evidence: 'evidence / artifact', outcome: 'implementation / test outcome', reviewer: 'independent reviewer',
  decision: 'admin decision', next: 'next action', approval: 'approval state', receiptStatus: 'receipt status', receipt: 'receipt evidence / time (eat)'
};

function log_(ss) {
  var sh = ss.getSheetByName(LOG_TAB);
  if (!sh) throw new Error('This sheet has no "' + LOG_TAB + '" tab');
  var range = sh.getDataRange(), values = range.getDisplayValues(), head = findHead_(values, 'assignment id');
  if (!head) throw new Error('The assignment log has no "Assignment ID" column');
  var raw = head.col['due date'] === undefined ? null : range.getValues();
  return values.slice(head.row + 1).map(function (row, n) {
    var o = {};
    for (var k in LOG_COLS) { var c = head.col[LOG_COLS[k]]; o[k] = c === undefined ? '' : String(row[c]).trim().slice(0, MAX_CELL); }
    if (raw) {
      var d = raw[head.row + 1 + n][head.col['due date']];
      if (d instanceof Date) o.due = Utilities.formatDate(d, ZONE, 'yyyy-MM-dd');
    }
    return o;
  }).filter(function (o) { return o.id; });
}

function minutes_(ss) {
  var sh = ss.getSheetByName(MINUTES_TAB);
  if (!sh || sh.getLastRow() < 2) return [];
  var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'thread id');
  if (!head) return [];
  function cell(row, name) { var c = head.col[name]; return c === undefined ? '' : String(row[c]).trim(); }
  return values.slice(head.row + 1).filter(function (r) { return cell(r, 'thread id'); }).map(function (r) {
    return { thread: cell(r, 'thread id'), no: Number(cell(r, 'minute')) || 0, at: cell(r, 'date and time (eat)'), from: cell(r, 'from'), to: cell(r, 'to'),
      text: cell(r, 'message').slice(0, MAX_CELL), kind: cell(r, 'decision'), next: cell(r, 'next actor') };
  });
}

function rules_(ss) {
  var sh = ss.getSheetByName('Core AI Policy');
  if (!sh) return [];
  var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'policy id');
  if (!head) return [];
  return values.slice(head.row + 1).filter(function (r) { return /^GOV-/.test(r[head.col['policy id']]); }).map(function (r) {
    return { id: r[head.col['policy id']], topic: r[head.col['topic']], text: String(r[head.col['required procedure']]).slice(0, MAX_CELL) };
  });
}

// [P005] Save one answer. Words from the phone are always saved as plain text, never as a formula.
var KINDS = ['Approved', 'Rejected', 'Accepted', 'Answer', 'New thread'];
function plain_(s, max) { s = String(s == null ? '' : s).trim().slice(0, max); return /^[=+\-@]/.test(s) ? "'" + s : s; }
function code_(key) { return key === 'ERMS' ? 'ERM' : key === 'SVT-ERP' ? 'SVT' : key === SHARED ? 'ALL' : key; }

function minute_(b) {
  if (KINDS.indexOf(b.kind) < 0) return { ok: false, error: 'unknown kind' };
  if (!/^[A-Za-z0-9-]{8,64}$/.test(String(b.client || ''))) return { ok: false, error: 'client id missing' };
  var text = plain_(b.text, 4000);
  if (!text && (b.kind === 'Answer' || b.kind === 'New thread')) return { ok: false, error: 'Write something first' };
  var id;
  if (b.project === SHARED) id = PropertiesService.getScriptProperties().getProperty('MASTER_ID');
  else directory_().forEach(function (p) { if (p.key === b.project) id = p.id; });
  if (!id) return { ok: false, error: 'This project is not in the Project Directory' };

  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    var ss = SpreadsheetApp.openById(id);
    var sh = ss.getSheetByName(MINUTES_TAB);
    if (!sh) {
      sh = ss.insertSheet(MINUTES_TAB, ss.getNumSheets());
      sh.appendRow(MINUTE_HEAD);
      sh.setFrozenRows(1);
    }
    var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'thread id');
    if (!head) return { ok: false, error: 'The Minutes tab has another layout. Nothing was saved' };
    for (var i = 0; i < MINUTE_HEAD.length; i++)
      if (head.col[MINUTE_HEAD[i].toLowerCase()] === undefined) return { ok: false, error: 'The Minutes tab has no "' + MINUTE_HEAD[i] + '" column. Nothing was saved' };
    var rows = values.slice(head.row + 1), tc = head.col['thread id'], mc = head.col['minute'], cc = head.col['client id'];
    for (var r = 0; r < rows.length; r++) if (rows[r][cc] === b.client) return { ok: true, repeated: true, thread: rows[r][tc], no: Number(rows[r][mc]) };

    var thread = String(b.thread || '').trim();
    var target = null;
    if (b.kind === 'New thread') {
      var max = 0, start = code_(b.project) + '-MIN-';
      rows.forEach(function (x) { if (x[tc].indexOf(start) === 0) max = Math.max(max, Number(x[tc].slice(start.length)) || 0); });
      thread = start + ('00' + (max + 1)).slice(-3);
    } else {
      target = assignment_(ss, thread);
      if (!target && !rows.some(function (x) { return x[tc] === thread; })) return { ok: false, error: 'This thread is no longer in the sheet' };
    }
    var no = 0;
    rows.forEach(function (x) { if (x[tc] === thread) no = Math.max(no, Number(x[mc]) || 0); });
    no += 1;
    var at = Utilities.formatDate(new Date(), ZONE, 'd MMM yyyy, HH:mm');
    var next = plain_(b.next, 60);
    var row = [];
    for (var w = 0; w < Math.max(sh.getLastColumn(), MINUTE_HEAD.length); w++) row.push('');
    var put = { 'Thread ID': thread, 'Minute': no, 'Date and time (EAT)': at, 'From': 'Ismail', 'To': next, 'Message': text || b.kind + '.', 'Decision': b.kind,
      'Next actor': next, 'Saved by': 'SINNOGRAM ' + plain_(b.version, 10), 'Client ID': b.client };
    for (var name in put) row[head.col[name.toLowerCase()]] = put[name];
    sh.appendRow(row);
    var note = '';
    if (target && ['Approved', 'Rejected', 'Accepted'].indexOf(b.kind) >= 0) note = decide_(target, b.kind, text, thread, no, at);
    SpreadsheetApp.flush();
    return { ok: true, thread: thread, no: no, note: note };
  } finally { lock.releaseLock(); }
}

function assignment_(ss, id) {
  var sh = ss.getSheetByName(LOG_TAB);
  if (!sh) return null;
  var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'assignment id');
  if (!head) return null;
  for (var r = head.row + 1; r < values.length; r++)
    if (values[r][head.col['assignment id']].trim() === id) return { sh: sh, row: r + 1, col: head.col };
  return null;
}

// [P006] The decision also goes on the assignment row, added below what is already there
function decide_(t, kind, text, thread, no, at) {
  var who = kind + ' by Ismail in SINNOGRAM, ' + at + ' EAT';
  function add(name, line) {
    var c = t.col[name];
    if (c === undefined) return;
    var cell = t.sh.getRange(t.row, c + 1);
    if (cell.getFormula()) return;
    var old = String(cell.getDisplayValue()).trim();
    cell.setValue(old ? old + '\n' + line : line);
  }
  add('admin decision', who + (text ? ': ' + text.replace(/^'/, '') : ''));
  add('approval evidence', 'Minute ' + no + ' of ' + thread + ', ' + at + ' EAT');
  var c = t.col['approval state'];
  if (c === undefined) return '';
  var cell = t.sh.getRange(t.row, c + 1), old = String(cell.getDisplayValue()).trim();
  var open = !old || /pending|await/i.test(old);
  // the words are the ones the Approval state drop-down allows
  var to = kind === 'Accepted' ? 'Closed approved' : open ? (kind === 'Approved' ? 'Scope approved' : 'Declined') : '';
  if (!to || cell.getFormula()) return '';
  try { cell.setValue(to); SpreadsheetApp.flush(); return ''; }
  catch (err) { return 'Saved, but the Approval state cell was not changed'; }
}
