<!--
  File: docs/minutes-inbox-setup.md
  Purpose: SIN-A08 – how Ismail connects SINNOGRAM to the project sheets (replaces the IN-002 sample setup).
  What it does: The owner steps, what the script may and may not do, and how to cut access.
  Created: 2026-12-23. Changed: 2026-12-24 (A099).
-->
# Connect the project sheets

1. Open script.google.com in the Google account that owns the sheets, New project, paste `tools/apps-script/ProjectSheets.gs`, save.
2. Run `connect` once and allow access.
3. Deploy › New deployment › Web app. Execute as: Me. Who has access: Anyone. Copy the link that ends with `/exec`.
4. Put that link in place of `PASTE_LINK_HERE`, run `connect` again and copy the connection code it prints.
5. SINNOGRAM › Projects › Connect: paste the code.

"Anyone" is needed because the app is not signed in to Google. Every request still needs the secret in the code. The code can
read the project sheets and approve work, so keep it private. It is not built into the app: the app file is public.

- Reads: the Project Directory, each project's AI Assignment Log and Minutes tab, and the shared rules.
- Writes: a new row in the project's Minutes tab (made on the first answer). For Approved, Rejected and Accepted it also adds a line
  to that assignment's Admin decision and Approval evidence, and moves Approval state on. It never removes or reorders anything.
- Lost phone: run `newSecret`, then `connect`. The old code stops working at once.
