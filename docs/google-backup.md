<!--
  File: docs/google-backup.md
  Purpose: How the Google-account SINNOGRAM backup is stored and what the owner must set up.
  What it does: Names the Drive location, how AI keys are protected, what is left out, and the
                one-time Google Cloud steps. Not a master-tracker mirror.
  Created: 2026-12-23
-->
# Google-account backup

On a fresh install, **Restore from a backup file?** offers **From Google** when this phone can use a Google account.

## Where it is stored

One file, `sinnogram-google-backup.json`, in the Google account's Drive **appDataFolder**. That folder is hidden in the Drive app and can be read only by SINNOGRAM after the user allows Drive access.

The existing Downloads/SINNO file and Share backup stay as they are. Those files still leave AI keys out.

## How the AI keys are protected

- The Google backup JSON never holds plaintext keys.
- Keys are locked with AES-256-GCM. The lock key is derived with PBKDF2-HMAC-SHA256 (120 000 rounds) from the Google account id.
- A different Google account cannot unlock them.
- Keys are not shown on screen and are not written to logs.
- PIN, lock state and the SINNOGRAM sign-in session stay out of this backup.

Android Auto Backup still excludes `sinno_secure` and `sinno_auth`.

## Owner setup (required before From Google can talk to Drive)

1. Google Cloud project: enable **Google Drive API**.
2. OAuth consent screen: add the Drive `appdata` scope.
3. OAuth client of type **Android**: package `tz.sinnovate.messenger`, SHA-1 `41:B2:B5:F2:F9:8E:D1:C9:7E:85:B5:C2:38:FD:44:FE:CC:27:50:71`.
4. Install a build signed with that key, sign in with the Google account, tap **Save backup to Google** in Profile, then reinstall and use **From Google**.

Until those Cloud steps exist, From Google can open the account picker and then report that Google backup is not set up. Choose file and Start fresh still work.

Not tested on a phone in this change.
