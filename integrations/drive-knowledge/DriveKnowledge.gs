/*
 * File: integrations/drive-knowledge/DriveKnowledge.gs
 * Purpose: SIN-A32 – lets SINNOGRAM read ONE Google Drive folder (read only).
 * What it does: Lists the files of the folder "SINNOGRAM Knowledge" and returns one file's text or bytes,
 *               only to a caller that has the secret code. It never changes or deletes a file.
 * Setup (in the sinnovate2020 account): script.google.com, New project, paste, save; run setup() once and copy
 *               the secret code from the log; Deploy > New deployment > Web app > Execute as Me, Who has access Anyone;
 *               paste the link (ends with /exec) and the code in SINNOGRAM > Knowledge Center > Connect Google folder.
 * Created: 2027-01-02
 */
var FOLDER_NAME = 'SINNOGRAM Knowledge';

function setup() {
  var p = PropertiesService.getScriptProperties();
  var folder = p.getProperty('FOLDER') ? DriveApp.getFolderById(p.getProperty('FOLDER')) : findOrCreate_();
  p.setProperty('FOLDER', folder.getId());
  if (!p.getProperty('TOKEN')) p.setProperty('TOKEN', Utilities.getUuid() + Utilities.getUuid());
  Logger.log('Folder: ' + folder.getUrl());
  Logger.log('Secret code: ' + p.getProperty('TOKEN'));
}

function findOrCreate_() {
  var it = DriveApp.getFoldersByName(FOLDER_NAME);
  return it.hasNext() ? it.next() : DriveApp.createFolder(FOLDER_NAME);
}

function reply_(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  try {
    var q = JSON.parse(e.postData.contents);
    var p = PropertiesService.getScriptProperties();
    if (!p.getProperty('TOKEN') || q.token !== p.getProperty('TOKEN')) return reply_({ok: false, error: 'Wrong secret code'});
    var folder = DriveApp.getFolderById(p.getProperty('FOLDER'));
    var files = folder.getFiles();
    var out = [];
    while (files.hasNext()) {
      var f = files.next();
      if (f.isTrashed()) continue;
      if (q.action === 'get' && f.getId() === q.id) return reply_(read_(f));
      out.push({id: f.getId(), name: f.getName(), updated: String(f.getLastUpdated().getTime())});
    }
    if (q.action !== 'list') return reply_({ok: false, error: 'File not in the folder'});
    return reply_({ok: true, folder: folder.getName(), account: Session.getEffectiveUser().getEmail(), files: out});
  } catch (err) {
    return reply_({ok: false, error: String(err)});
  }
}

function read_(f) {
  var type = f.getMimeType();
  if (type === MimeType.GOOGLE_DOCS) return {ok: true, text: DocumentApp.openById(f.getId()).getBody().getText()};
  if (type === MimeType.GOOGLE_SHEETS) {
    var text = SpreadsheetApp.openById(f.getId()).getSheets().map(function (s) {
      return s.getName() + '\n' + s.getDataRange().getDisplayValues().map(function (r) { return r.join(' | '); }).join('\n');
    }).join('\n\n');
    return {ok: true, text: text};
  }
  if (type === MimeType.GOOGLE_SLIDES) {
    var slides = SlidesApp.openById(f.getId()).getSlides().map(function (s) {
      return s.getShapes().map(function (h) { return h.getText().asString(); }).join('\n');
    }).join('\n\n');
    return {ok: true, text: slides};
  }
  if (f.getSize() > 8 * 1024 * 1024) return {ok: false, error: 'File larger than 8 MB'};
  return {ok: true, mime: type, base64: Utilities.base64Encode(f.getBlob().getBytes())};
}
