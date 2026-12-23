<!--
  File: docs/minutes-inbox-setup.md
  Purpose: What is needed to connect Ismail's SINNOGRAM minutes inbox to the live AI Inbox tab.
  What it does: Records the current gap (private sheet, original inbox layout, no Apps Script deployment)
                and the owner steps. The app keeps the live connection off and uses fictional sample threads.
  Created: 2026-12-23
-->
# Minutes inbox – live connection (not enabled)

SINNOGRAM reads fictional sample threads by default. The live Google Sheet connection is disabled
(`MinutesInboxSources.LIVE_CONNECTION_ENABLED = false`). No secret is stored in the repo.

## Why live access is off

1. The AI Inbox tab is private. An unauthenticated CSV export asks for Google sign-in.
2. The tab is still the original inbox layout (`Inbox ID`, `For AI`, `Action taken`, …). The IN-002
   minute-sheet layout is not in the sheet yet. This change does not alter the sheet.
3. SINNOGRAM has no Google Sheets sign-in. Other sheet features use an Apps Script web app plus a
   secret from GitHub Actions. No such minutes receiver is deployed.
4. Short thread IDs such as T-001 were not decided, so the app does not require them.

## What to do later (owner)

1. Approve and apply the minute-sheet layout on the AI Inbox tab, leaving existing IN-00x rows untouched
   if that is still the rule. Put a summary at the top in fixed rows. Keep one shared tab.
2. Deploy `tools/apps-script/MinutesInbox.gs` as a web app. Store the spreadsheet id only in Script
   properties (`AI_INBOX_SHEET_ID`), never in the Android source. Set `TOKEN`.
3. Add GitHub secrets `SINNOGRAM_MINUTES_URL` (the `/exec` link) and `SINNOGRAM_MINUTES_TOKEN`.
4. In a later change, set `LIVE_CONNECTION_ENABLED` to true after a read/append test. Replies and
   closes must remain new rows; old minutes stay unedited.

Until those steps exist, Ismail uses the sample inbox in SINNOGRAM: ☰ → Minutes inbox.
