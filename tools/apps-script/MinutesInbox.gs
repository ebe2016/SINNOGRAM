/*
 * File: tools/apps-script/MinutesInbox.gs
 * Purpose: IN-002 – Apps Script web app that would let SINNOGRAM read the AI Inbox minute sheet and append minutes.
 * What it does: NOT DEPLOYED. Lists minute rows and appends a new minute. Never edits an old minute. Never
 *               changes the tab layout. Never touches the original Inbox ID rows. Requires a shared secret.
 * Setup (owner, later, after the minute-sheet layout exists and live access is approved):
 *   1. Convert the AI Inbox tab to the minute-sheet layout (this script does not do that).
 *   2. script.google.com → New project → paste this file.
 *   3. Script properties: AI_INBOX_SHEET_ID = the Requirements & Roadmap spreadsheet id;
 *      AI_INBOX_TAB = AI Inbox; TOKEN = a long random secret.
 *   4. Deploy → Web app → Execute as: Me. Copy the /exec link.
 *   5. GitHub secrets: SINNOGRAM_MINUTES_URL and SINNOGRAM_MINUTES_TOKEN.
 *   6. Only then set MinutesInboxSources.LIVE_CONNECTION_ENABLED = true in a later change.
 * Created: 2026-12-23
 */

function prop_(k) { return PropertiesService.getScriptProperties().getProperty(k) || ''; }
function out_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }

function doGet(e) { return handle_(e && e.parameter ? e.parameter : {}); }
function doPost(e) {
  var body = {};
  try { body = JSON.parse((e && e.postData && e.postData.contents) || '{}'); } catch (err) { body = {}; }
  return handle_(body);
}

function handle_(body) {
  if (!prop_('TOKEN') || body.token !== prop_('TOKEN')) return out_({ ok: false, error: 'unauthorized' });
  var action = body.action || 'list';
  if (action === 'list') return out_(list_());
  if (action === 'append') return out_(append_(body));
  return out_({ ok: false, error: 'unknown action' });
}

function sheet_() {
  var id = prop_('AI_INBOX_SHEET_ID');
  var tab = prop_('AI_INBOX_TAB') || 'AI Inbox';
  if (!id) throw new Error('AI_INBOX_SHEET_ID is not set');
  return SpreadsheetApp.openById(id).getSheetByName(tab);
}

function list_() {
  var sh = sheet_();
  var values = sh.getDataRange().getDisplayValues();
  var csv = values.map(function (row) {
    return row.map(function (cell) {
      var s = String(cell == null ? '' : cell);
      return /[",\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
    }).join(',');
  }).join('\n');
  return { ok: true, csv: csv };
}

// Append only. Never rewrite an existing minute row. Never insert columns or rewrite headers.
function append_(body) {
  var sh = sheet_();
  var headers = sh.getRange(1, 1, 1, Math.max(sh.getLastColumn(), 1)).getDisplayValues()[0]
    .map(function (h) { return String(h || '').trim().toLowerCase(); });
  if (headers.indexOf('inbox id') >= 0 && headers.indexOf('for ai') >= 0) {
    return { ok: false, error: 'original inbox layout; minutes are not appended' };
  }
  var row = [];
  var width = Math.max(sh.getLastColumn(), 10);
  for (var i = 0; i < width; i++) row.push('');
  function put(names, value) {
    for (var n = 0; n < names.length; n++) {
      var idx = headers.indexOf(names[n]);
      if (idx >= 0) { row[idx] = value || ''; return; }
    }
  }
  put(['thread', 'thread id', 'thread key'], body.thread);
  put(['subject', 'thread subject'], body.subject);
  put(['minute', 'minute number', 'minute no'], body.minute);
  put(['date and time', 'date/time', 'datetime', 'date'], body.at);
  put(['from'], body.from);
  put(['to'], body.to);
  put(['message or response', 'message', 'response'], body.message);
  put(['who must act next', 'next actor', 'whose turn'], body.nextActor);
  put(['what they must do', 'next action'], body.nextAction);
  put(['thread status', 'status'], body.status);
  put(['source record', 'source'], body.source);
  put(['implementer', 'who implements'], body.implementer);
  sh.appendRow(row);
  return { ok: true };
}
