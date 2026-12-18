/*
 * File: tools/apps-script/LeadsSheet.gs
 * Purpose: SIN-A01.05 – the Google Apps Script web app that copies SINNOGRAM's CRM leads into the owner's PRIVATE
 *          Google Sheet (names and phone numbers: keep the Sheet shared with nobody).
 * What it does:
 *   - doPost(action = "leads"): upserts one row per lead (key = the chat key from the phone) in the "Leads" tab:
 *     a changed lead overwrites its row; new leads are added at the bottom; rows are never deleted.
 *   - Every call needs the shared secret (TOKEN); a wrong secret changes nothing.
 * Setup (owner, once):
 *   1. Make a new Google Sheet in your own account (e.g. "SINNOGRAM — SIN-A01 — CRM Leads"); do not share it.
 *   2. Extensions → Apps Script → paste this file → Project settings → Script properties:
 *        TOKEN = a long random secret
 *   3. Deploy → New deployment → Web app → Execute as: Me, Who has access: Anyone → copy the /exec link.
 *   4. In SINNOGRAM: Inbox → Leads → ⚙ Google Sheet → paste the link and the secret → Save.
 * Created: 2026-12-18 (SIN-A01, A089)
 */

// [LS_P001] Column layout of the Leads tab
var LEAD_COLS = ['Key', 'Name', 'Number', 'Status', 'Topics', 'First words', 'Last words', 'Created',
                 'Last message', 'Contacted', 'Updated', 'Device'];

// [LS_P002] JSON response helper
function leadsOut_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }

// [LS_P003] The Leads tab of the sheet this script is bound to (made with a header row on first use)
function leadsTab_() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sh = ss.getSheetByName('Leads') || ss.insertSheet('Leads');
  if (sh.getLastRow() === 0) { sh.appendRow(LEAD_COLS); sh.setFrozenRows(1); }
  return sh;
}

// [LS_P004] Entry point for the app
function doPost(e) {
  try {
    var body = JSON.parse(e.postData.contents || '{}');
    var token = PropertiesService.getScriptProperties().getProperty('TOKEN') || '';
    if (!token || body.token !== token) return leadsOut_({ ok: false, error: 'wrong secret' });
    if (body.action !== 'leads') return leadsOut_({ ok: false, error: 'unknown action' });
    var lock = LockService.getScriptLock();
    lock.waitLock(20000);
    try { return leadsOut_({ ok: true, saved: upsertLeads_(body.leads || [], body.device || '') }); }
    finally { lock.releaseLock(); }
  } catch (err) {
    return leadsOut_({ ok: false, error: String(err) });
  }
}

// [LS_P005] Upsert by Key; returns how many rows were written
function upsertLeads_(leads, device) {
  var sh = leadsTab_();
  var last = sh.getLastRow();
  var keys = last > 1 ? sh.getRange(2, 1, last - 1, 1).getValues().map(function (r) { return String(r[0]); }) : [];
  var now = Utilities.formatDate(new Date(), 'Africa/Dar_es_Salaam', 'yyyy-MM-dd HH:mm');
  var n = 0;
  leads.forEach(function (l) {
    var row = [l.key, l.name, l.number ? "'" + l.number : '', l.status, l.topics, l.first, l.last, l.created,
               l.lastMessage, l.contacted, now, device];
    var i = keys.indexOf(String(l.key));
    if (i >= 0) sh.getRange(i + 2, 1, 1, row.length).setValues([row]);
    else { sh.appendRow(row); keys.push(String(l.key)); }
    n++;
  });
  return n;
}
