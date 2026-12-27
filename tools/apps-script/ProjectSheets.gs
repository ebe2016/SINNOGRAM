/*
 * File: tools/apps-script/ProjectSheets.gs
 * Purpose: SIN-A08 – Ismail's own Google Apps Script that lets SINNOGRAM read the project sheets live and save his answers.
 * What it does: Reads the Project Directory of the Master Documentation Centre, opens each project's own sheet and returns its
 *               AI Assignment Log and Minutes. Saves an answer as a NEW row in the "Minutes" tab of that project's sheet
 *               (the tab is made on the first answer; no other tab, column or row is added, moved or removed).
 *               For Approved, Rejected and Accepted it also adds the decision to that assignment's "Admin decision" and
 *               "Approval evidence" cells, keeping what was there, and moves "Approval state" on. It keeps no copy.
 *               Every request needs the connection secret; writing also requires the verified Google account of the owner.
 *               One exception (B05): the phone may tick one of Ismail's OWN unfinished rows of the Project Checklist. It writes only
 *               Done and Done on, never words, never another person's row, and it cannot take a tick away.
 *               A decision and its minute are committed together using one atomic Sheets API batch.
 * Owner setup: 1. script.google.com, New project, paste this file, save.
 *              2. Run connect() once and allow access. It asks nothing else and prints "Now deploy".
 *              3. Enable the Advanced Google Sheets service in Apps Script. For read-only mobile access deploy as Me/Anyone.
 *                 This is NOT an authorization for writing: a write needs a Google-authenticated owner session.
 *              4. Copy the web app link (ends with /exec). Put it in place of PASTE_LINK_HERE in connect(), run connect()
 *                 again, and copy the connection code it prints into SINNOGRAM, Projects, Connect the sheets.
 *              New code for a lost phone: run newSecret(), then connect().
 *              Approve from SINNOGRAM (B08, SIN-A13): make a Web client ID in Google Cloud (see docs/SIGN_IN_SETUP.md), put it in
 *              place of PASTE_WEB_CLIENT_ID_HERE below, save, run connect() once more (allow "connect to an external
 *              service"), then Deploy, Manage deployments, Edit, New version. The link and the connection code stay the same.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-27 (B08): a write may also be authorized by a Google sign-in token from SINNOGRAM. The script asks Google
 *          whether the token is genuine, was made for SIGN_IN_CLIENT, is not expired and belongs to OWNER_EMAIL.
 *          The connection code alone still only reads (SIN-A13).
 * Changed: 2026-12-25 (B05): tick_ marks one of Ismail's own assignments as finished (SIN-A08.07).
 * Changed: 2026-12-25 (B04): board_ also returns each project's rows of the "Project Checklist" tab in the master sheet (SIN-A08.06).
 */

var LINK = 'PASTE_LINK_HERE';
var LOG_TAB = 'AI Assignment Log';
var MINUTES_TAB = 'Minutes';
var MINUTE_HEAD = ['Thread ID', 'Minute', 'Date and time (EAT)', 'From', 'To', 'Message', 'Decision', 'Next actor', 'Saved by', 'Client ID'];
var SHARED = 'ALL';
var ZONE = 'Africa/Dar_es_Salaam';
var MAX_CELL = 6000;
// B08 (SIN-A13): the Web client ID (ends with .apps.googleusercontent.com). Not a secret; a Script property SIGN_IN_CLIENT wins.
var SIGN_IN_CLIENT = 'PASTE_WEB_CLIENT_ID_HERE';

// [P001] Owner functions, run by hand in the Apps Script editor
function connect() {
  var props = PropertiesService.getScriptProperties();
  var owner = activeEmail_();
  if (!owner || owner !== String(Session.getEffectiveUser().getEmail() || '').trim().toLowerCase())
    throw new Error('Run connect using the Google account that owns these sheets');
  var configured = props.getProperty('OWNER_EMAIL');
  if (configured && configured !== owner) throw new Error('Only the configured owner may reconnect');
  if (!configured) props.setProperty('OWNER_EMAIL', owner);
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
  Logger.log('Connection code (keep it private; it can read your project sheets):\n' + LINK + '#' + props.getProperty('TOKEN'));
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
    if (body.action === 'board') {
      var board = board_(); board.canWrite = ownerAuthorized_(body) && atomicReady_(); board.canTick = true;
      board.signIn = signInClient_(); board.atomic = atomicReady_();   // B08: lets the phone offer Sign in with Google
      if (body.idToken && !board.canWrite) board.signInError = lastTokenError_;
      return out_(board);
    }
    if (body.action === 'tick') return out_(tick_(body));
    if (body.action === 'minute') {
      if (!ownerAuthorized_(body)) return out_({ ok: false, signIn: true, error: lastTokenError_ || 'Owner Google sign-in required. Open the source sheet to record your decision.' });
      return out_(minute_(body));
    }
    return out_({ ok: false, error: 'unknown action' });
  } catch (err) {
    return out_({ ok: false, error: String((err && err.message) || err).slice(0, 200) });
  }
}
// Identity must come from Google's authenticated session, never from a client field
// or the effective user (an execute-as-owner web app always has the latter).
function activeEmail_() {
  try { return String(Session.getActiveUser().getEmail() || '').trim().toLowerCase(); }
  catch (_) { return ''; }
}
function ownerAuthorized_(body) {
  var wanted = String(PropertiesService.getScriptProperties().getProperty('OWNER_EMAIL') || '').trim().toLowerCase();
  var actual = activeEmail_();
  if (!!wanted && !!actual && actual === wanted) return true;
  return !!wanted && tokenOwner_(body && body.idToken, wanted);
}

// [P002b] B08 (SIN-A13): a Google sign-in token from the phone. Google itself checks the signature (tokeninfo); this script
// then checks who it was made for, that it is still valid, and that it is the owner's verified address. Nothing is stored
// except a short-lived "already checked" mark keyed by a hash of the token.
var lastTokenError_ = '';
function signInClient_() {
  var c = String(PropertiesService.getScriptProperties().getProperty('SIGN_IN_CLIENT') || SIGN_IN_CLIENT || '').trim();
  return /^[0-9]+-[a-z0-9]+\.apps\.googleusercontent\.com$/.test(c) ? c : '';
}
function tokenOwner_(token, wanted) {
  lastTokenError_ = '';
  var client = signInClient_();
  if (!token) return false;
  if (!client) { lastTokenError_ = 'Google sign-in is not set up in the sheet script yet'; return false; }
  token = String(token);
  if (token.length > 4096 || !/^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$/.test(token)) { lastTokenError_ = 'The Google sign-in is not valid'; return false; }
  var key = 'tok_' + Utilities.base64EncodeWebSafe(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, token)).slice(0, 40);
  var cache = CacheService.getScriptCache();
  if (cache.get(key) === wanted) return true;
  var res = UrlFetchApp.fetch('https://oauth2.googleapis.com/tokeninfo', { method: 'post', payload: { id_token: token }, muteHttpExceptions: true });
  if (res.getResponseCode() !== 200) { lastTokenError_ = 'Google did not accept the sign-in. Sign in again'; return false; }
  var t = JSON.parse(res.getContentText() || '{}');
  var now = Math.floor(Date.now() / 1000), exp = Number(t.exp) || 0;
  if (t.aud !== client) { lastTokenError_ = 'The sign-in was made for another app'; return false; }
  if (t.iss !== 'accounts.google.com' && t.iss !== 'https://accounts.google.com') { lastTokenError_ = 'The sign-in is not from Google'; return false; }
  if (exp <= now) { lastTokenError_ = 'The sign-in has expired. Sign in again'; return false; }
  if (String(t.email_verified) !== 'true') { lastTokenError_ = 'This Google address is not verified'; return false; }
  if (String(t.email || '').trim().toLowerCase() !== wanted) { lastTokenError_ = 'Signed in as ' + t.email + '. Only the owner of the sheets may approve'; return false; }
  cache.put(key, wanted, Math.max(1, Math.min(exp - now, 3000)));
  return true;
}
function atomicReady_() {
  return typeof Sheets !== 'undefined' && Sheets.Spreadsheets && typeof Sheets.Spreadsheets.batchUpdate === 'function';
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
  var steps = checklist_();
  var projects = directory_().map(function (p) {
    var mine = steps[plain_(p.key)] || steps[plain_(p.name)] || [];
    if (!p.id) return { key: p.key, name: p.name, url: '', ok: false, steps: mine, error: 'No tracker link in the Project Directory' };
    var url = 'https://docs.google.com/spreadsheets/d/' + p.id + '/edit';
    try {
      var ss = SpreadsheetApp.openById(p.id);
      return { key: p.key, name: p.name, url: url, ok: true, log: log_(ss), minutes: minutes_(ss), steps: mine };
    } catch (err) {
      return { key: p.key, name: p.name, url: url, ok: false, steps: mine, error: String((err && err.message) || err).slice(0, 200) };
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

// [P004b] The Project Checklist of the master sheet, by project. A missing tab simply means no checklist.
function plain_(s) { return String(s || '').toLowerCase().replace(/[^a-z0-9]/g, ''); }
function checklist_() {
  var out = {};
  try {
    var sh = SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('MASTER_ID')).getSheetByName('Project Checklist');
    if (!sh) return out;
    var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'milestone');
    if (!head) return out;
    var cell = function (row, name) { var c = head.col[name]; return c === undefined ? '' : String(row[c]).trim().slice(0, 300); };
    values.slice(head.row + 1).forEach(function (r) {
      var key = plain_(cell(r, 'project'));
      if (!key || !cell(r, 'assignment')) return;
      (out[key] = out[key] || []).push({ milestone: cell(r, 'milestone'), title: cell(r, 'assignment'), who: cell(r, 'who'), start: cell(r, 'start'),
        end: cell(r, 'end'), done: /^(true|yes|✓)$/i.test(cell(r, 'done')), note: cell(r, 'note') });
    });
  } catch (_) { }
  return out;
}

// [P004c] Ismail ticks his own assignment from the phone: Done = TRUE and today's date, nothing else (B05)
function tick_(b) {
  var project = directory_().filter(function (p) { return p.key === b.project; })[0];
  if (!project) return { ok: false, error: 'This project is not in the Project Directory' };
  var lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    var sh = SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('MASTER_ID')).getSheetByName('Project Checklist');
    var values = sh ? sh.getDataRange().getDisplayValues() : [], head = findHead_(values, 'milestone');
    if (!head || head.col['done'] === undefined || head.col['done on'] === undefined) return { ok: false, error: 'The Project Checklist has another layout. Nothing was saved' };
    var is = function (row, name, want) { return String(row[head.col[name]]).trim().slice(0, 300) === String(want || '').trim(); }, found = [];
    for (var r = head.row + 1; r < values.length; r++) {
      var key = plain_(values[r][head.col['project']]);
      if ((key === plain_(project.key) || key === plain_(project.name)) && is(values[r], 'milestone', b.milestone) && is(values[r], 'assignment', b.title)) found.push(r);
    }
    if (found.length !== 1) return { ok: false, error: found.length ? 'Two rows have the same words. Tick it in the sheet' : 'This assignment is no longer in the checklist' };
    var row = values[found[0]];
    if (String(row[head.col['who']]).trim().toLowerCase() !== 'ismail') return { ok: false, error: 'Only your own assignments can be ticked here' };
    if (/^(true|yes|✓)$/i.test(String(row[head.col['done']]).trim())) return { ok: true, repeated: true };
    sh.getRange(found[0] + 1, head.col['done on'] + 1).setValue(Utilities.formatDate(new Date(), ZONE, 'yyyy-MM-dd'));
    sh.getRange(found[0] + 1, head.col['done'] + 1).setValue(true);
    SpreadsheetApp.flush();
    return { ok: true };
  } finally { lock.releaseLock(); }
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
function code_(key) { return key === 'ERMS' ? 'ERM' : key === 'SVT-ERP' ? 'SVT' : key === SHARED ? 'ALL' : key; }

function minute_(b) {
  if (!ownerAuthorized_(b)) return { ok: false, signIn: true, error: lastTokenError_ || 'Owner Google sign-in required' };
  if (!atomicReady_()) return { ok: false, error: 'Enable the Advanced Google Sheets service; nothing was saved' };
  if (KINDS.indexOf(b.kind) < 0) return { ok: false, error: 'unknown kind' };
  if (!/^[A-Za-z0-9-]{8,64}$/.test(String(b.client || ''))) return { ok: false, error: 'client id missing' };
  var text = typedText_(b.text, 4000);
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
    for (var r = 0; r < rows.length; r++) if (rows[r][cc] === b.client) {
      var previous = rows[r], sameThread = b.kind === 'New thread' || previous[tc] === String(b.thread || '').trim();
      if (!sameThread || previous[head.col['decision']] !== b.kind ||
          previous[head.col['message']] !== (text || b.kind + '.') ||
          previous[head.col['next actor']] !== typedText_(b.next, 60))
        return { ok: false, error: 'This retry belongs to a different request; nothing was saved' };
      if (['Approved', 'Rejected', 'Accepted'].indexOf(b.kind) >= 0) {
        var priorTarget = assignment_(ss, previous[tc]);
        if (!priorTarget || priorTarget.col['approval state'] === undefined || priorTarget.col['approval evidence'] === undefined)
          return { ok: false, error: 'Previous decision requires reconciliation; nothing was saved' };
        var state = String(priorTarget.sh.getRange(priorTarget.row, priorTarget.col['approval state'] + 1).getDisplayValue()).trim();
        var evidence = String(priorTarget.sh.getRange(priorTarget.row, priorTarget.col['approval evidence'] + 1).getDisplayValue());
        var marker = 'Minute ' + Number(previous[mc]) + ' of ' + previous[tc] + ', ' + previous[head.col['date and time (eat)']] + ' EAT';
        var consistent = b.kind === 'Approved' ? /approved/i.test(state) :
          b.kind === 'Rejected' ? state === 'Declined' : state === 'Closed approved';
        if (!consistent || evidence.indexOf(marker) < 0)
          return { ok: false, error: 'Previous decision requires reconciliation; nothing was saved' };
      }
      return { ok: true, repeated: true, thread: previous[tc], no: Number(previous[mc]) };
    }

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
    var next = typedText_(b.next, 60);
    var row = [];
    for (var w = 0; w < Math.max(sh.getLastColumn(), MINUTE_HEAD.length); w++) row.push('');
    var put = { 'Thread ID': thread, 'Minute': no, 'Date and time (EAT)': at, 'From': 'Ismail', 'To': next, 'Message': text || b.kind + '.', 'Decision': b.kind,
      'Next actor': next, 'Saved by': 'SINNOGRAM ' + typedText_(b.version, 10), 'Client ID': b.client };
    for (var name in put) row[head.col[name.toLowerCase()]] = put[name];
    var requests = [];
    if (['Approved', 'Rejected', 'Accepted'].indexOf(b.kind) >= 0) {
      if (!target) return { ok: false, error: 'The assignment is missing; nothing was saved' };
      var decision = decisionRequests_(target, b, text, thread, no, at);
      if (!decision.ok) return decision;
      requests = decision.requests;
    }
    // Typed string values never become formulas. The minute and all assignment
    // cell updates succeed or fail as one Sheets API operation, including retries.
    requests.push({ appendCells: { sheetId: sh.getSheetId(), rows: [{ values: row.map(typedCell_) }], fields: 'userEnteredValue' } });
    SpreadsheetApp.flush();
    Sheets.Spreadsheets.batchUpdate({ requests: requests }, id);
    return { ok: true, thread: thread, no: no };
  } finally { lock.releaseLock(); }
}

function assignment_(ss, id) {
  var sh = ss.getSheetByName(LOG_TAB);
  if (!sh) return null;
  var values = sh.getDataRange().getDisplayValues(), head = findHead_(values, 'assignment id');
  if (!head) return null;
  var match = null;
  for (var r = head.row + 1; r < values.length; r++) {
    if (values[r][head.col['assignment id']].trim() !== id) continue;
    if (match) return null; // duplicate ID is ambiguous; never update either row
    match = { sh: sh, row: r + 1, col: head.col };
  }
  return match;
}

// [P006] Validate the current decision state, preserve notes and refuse formulas.
// All three cell changes and the corresponding minute belong to a single batch.
function typedText_(s, max) { return String(s == null ? '' : s).trim().slice(0, max); }
function typedCell_(v) {
  return { userEnteredValue: typeof v === 'number' ? { numberValue: v } : { stringValue: String(v == null ? '' : v) } };
}
function decisionRequests_(t, b, text, thread, no, at) {
  var names = ['assignment status', 'approval state', 'admin decision', 'approval evidence'];
  var cells = {};
  for (var i = 0; i < names.length; i++) {
    var name = names[i], col = t.col[name];
    if (col === undefined) return { ok: false, error: 'Missing decision column; nothing was saved' };
    cells[name] = t.sh.getRange(t.row, col + 1);
  }
  var status = String(cells['assignment status'].getDisplayValue()).trim(), approval = String(cells['approval state'].getDisplayValue()).trim();
  if (typeof b.expectedStatus !== 'string' || typeof b.expectedApproval !== 'string' ||
      status !== b.expectedStatus.trim() || approval !== b.expectedApproval.trim())
    return { ok: false, error: 'Assignment changed since review. Refresh and review it again.' };
  if (/^(closed|cancel|reject|withdrawn|superseded|deferred)/i.test(status) || /^(closed|declined|revoked|rejected)/i.test(approval))
    return { ok: false, error: 'This assignment is closed; nothing was saved' };
  var pending = /pending|await/i.test(approval) || (!approval && /^(proposed|awaiting approval)/i.test(status));
  var completed = /^(completed|done|released|verified|review passed)/i.test(status);
  var to = '';
  if (pending && b.kind === 'Approved') to = 'Scope approved';
  else if (pending && b.kind === 'Rejected') to = 'Declined';
  else if (!pending && completed && /approved/i.test(approval) && b.kind === 'Accepted') to = 'Closed approved';
  if (!to) return { ok: false, error: 'This decision is not valid for the current assignment state' };
  var who = b.kind + ' by Ismail in SINNOGRAM, ' + at + ' EAT';
  var requests = [], entries = {
    'admin decision': who + (text ? ': ' + text : ''),
    'approval evidence': 'Minute ' + no + ' of ' + thread + ', ' + at + ' EAT',
    'approval state': to
  };
  for (var key in entries) {
    var cell = cells[key];
    if (cell.getFormula()) return { ok: false, error: 'A decision cell contains a formula; nothing was saved' };
    var old = String(cell.getDisplayValue()).trim(), line = entries[key];
    var value = key === 'approval state' ? line : (old ? old + '\n' + line : line);
    requests.push({ updateCells: { start: { sheetId: t.sh.getSheetId(), rowIndex: t.row - 1, columnIndex: t.col[key] },
      rows: [{ values: [typedCell_(value)] }], fields: 'userEnteredValue' } });
  }
  return { ok: true, requests: requests };
}
