<!--
  File: docs/feature-receiver-voice-notes.md
  Purpose: How to let the "SINNOGRAM feature requests" receiver (Google Apps Script) save the voice notes that
           A076+ send with an idea. The app side is done; only the receiver needs this change.
  Created: 2026-12-13 (A078)
-->
# Saving voice notes in the feature-requests receiver

Since A076 the app sends three extra fields with an idea: `audio` (base64 AAC, at most about 3 MB),
`audio_mime` (`audio/mp4`) and `audio_seconds`. The receiver still saves the text and screenshot but ignores these.

The receiver is the Apps Script project **SINNOGRAM feature requests** in the owner's Google Drive. It must be changed
in the Apps Script editor by the owner; the link and secret code the app uses do not change.

1. Open the project, add this function at the bottom:

```js
// Saves the voice note from SINNOGRAM A076+ into a private Drive folder; returns its link ('' if none).
function saveVoiceNote_(data) {
  if (!data || !data.audio) return '';
  var bytes = Utilities.base64Decode(String(data.audio));
  if (bytes.length > 4 * 1024 * 1024) return 'too large';
  var mime = String(data.audio_mime || 'audio/mp4');
  if (!/^audio\/(mp4|aac|mpeg|ogg|webm)$/.test(mime)) mime = 'audio/mp4';
  var it = DriveApp.getFoldersByName('SINNOGRAM voice notes');
  var folder = it.hasNext() ? it.next() : DriveApp.createFolder('SINNOGRAM voice notes');
  var name = 'voice_' + String(data.id || Date.now()).replace(/[^A-Za-z0-9_-]/g, '') + '.m4a';
  var old = folder.getFilesByName(name);
  if (old.hasNext()) return old.next().getUrl();        // the app may resend the same id: no duplicate file
  return folder.createFile(Utilities.newBlob(bytes, mime, name)).getUrl();
}
```

2. In `doPost`, after the secret code check and the "id already saved" check, call
   `var voice = saveVoiceNote_(data);` and add `voice` and `data.audio_seconds || ''` as two new columns at the
   end of the row it appends (add the headers "Voice note" and "Voice seconds" to the sheet).
3. Deploy → Manage deployments → ✎ Edit the existing web app deployment → Version: **New version** → Deploy.
   (Editing the existing deployment keeps the same URL, so the app needs no new build.) Google asks once to
   allow Drive access for the new folder.

The files stay private to the owner's Drive (nothing is shared).
