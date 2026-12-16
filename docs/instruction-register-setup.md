<!--
  File: docs/instruction-register-setup.md
  Purpose: LRN-01 (SIN-CR-20261216-001, A087) – one-time owner steps that switch on the Google Sheet sync of the AI
           Instruction Register, the Drive screenshot evidence and the Cloud API bot rules.
  What it does: Lists the sheet / folder IDs, the Apps Script deployment, the two GitHub secrets and the bot config.
  Created: 2026-12-16 (A087)
-->
# Instruction register – setup (owner, once)

Until these steps are done the register works on the phone only (IDs, migration, supervision) and nothing reaches
the sheet. They need the owner's Google account, so they cannot be done by the developer.

1. Open https://script.google.com → **New project** → name it `SINNOGRAM Instruction Register` → paste
   `tools/apps-script/InstructionRegister.gs` (replace everything) → Save.
2. **Project settings → Script properties** → add:
   - `REGISTER_SHEET_ID` = `1E-YXfywEE0NpebCt6Wpcf6Db_m-F5XyDivUBVvxUJ-w` (SINNOGRAM — LRN-01 — AI Instruction Register)
   - `EVIDENCE_FOLDER_ID` = `1fN_6TO7j_X5gVlVo5OWHmse4YO9bALI2` (Instruction Evidence folder)
   - `SUPERVISION_SHEET_ID` = `1Pww_ecRwbGl7jETb3VAbZB1X3p-bl9FFl20UcyjgSW0` (RPT-01.01 report)
   - `TOKEN` = a long random secret (30+ characters)
3. **Deploy → New deployment → Web app**: Execute as **Me**, Who has access **Anyone** → Deploy → allow access →
   copy the `/exec` link.
4. GitHub → `ebe2016/sinnogram` → Settings → Secrets and variables → Actions → add
   `SINNOGRAM_INSTRUCTION_URL` (the `/exec` link) and `SINNOGRAM_INSTRUCTION_TOKEN` (the TOKEN). The next build has
   them built in, so they survive a reinstall. (Quick test without a new build: paste both in the app,
   Settings → AI jobs → Instruction register → Register link → Save link → Sync now.)
5. Cloud API bot (`bot.sinnovateinstitute.ac.tz`): upload `integrations/whatsapp-cloud-bot/answer_first.php`, add
   `SINNO_REGISTER_URL` / `SINNO_REGISTER_TOKEN` to `config.php`, and call the functions as shown in the file header.
6. Check: the register sheet's **Sync log** gets a `push` and a `pull` row and the **Register** tab fills with
   `INS-0001 …` (your current instructions, source `migrated`).
