<!--
  File: docs/minutes-inbox-setup.md
  Purpose: SIN-A08 – how Ismail connects SINNOGRAM to the project sheets (replaces the IN-002 sample setup).
  What it does: The owner steps, what the script may and may not do, and how to cut access.
  Created: 2026-12-23. Changed: 2026-12-24 (A099).
-->
# Connect the project sheets

1. In the Google account that owns the sheets, open script.google.com, create a project, paste `tools/apps-script/ProjectSheets.gs`, and enable the Advanced Google Sheets service (Services → Google Sheets API).
2. Run `connect` in that account and allow access. It records the authenticated owner email on the server (never accepts an email from a phone).
3. For **read-only mobile access**, deploy as a web app, Execute as Me, access Anyone. Copy the `/exec` link.
4. Put that link in place of `PASTE_LINK_HERE`, run `connect` again, and paste the private connection code in SINNOGRAM › Projects › Connect.

The connection code allows reading private sheets, not making decisions. The web app checks Google's actual active-user identity against the configured owner on **every write**; neither a claimed name nor the deployment's effective user counts as the writer. The native HTTP connector has no Google owner login yet. If Google cannot identify the active user, in-app write controls remain disabled and the user can open the source sheet in their authenticated Google browser. Do not bypass this check or deploy a separate write endpoint without an independently authenticated owner flow.

- Reads: live Project Directory, project instructions/assignments/minutes, shared rules. No local persistent duplicate.
- Authenticated writes: all decision cells and their corresponding new minute are one Sheets API batch; invalid/stale/closed decisions, duplicate assignment IDs, formula cells and changed retry payloads are refused. Google Sheets access and the enabled advanced service must be tested in a fictional project before real deployment.
- Lost phone: run `newSecret`, then `connect`. The old code stops working. Never embed the connection code in the app or logs visible to others.
