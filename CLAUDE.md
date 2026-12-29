<!--
  File: CLAUDE.md
  Purpose: Permanent instructions for every developer (human or Claude) working on the SINNOGRAM source code.
  What it does: Says what SINNOGRAM is, how it is built, versioned, tested and released, the coding conventions,
                and the documentation governance (the Google Sheets master tracker is the single source of truth;
                docs/ mirrors it). Read this file first, then docs/README.md.
  Created: 2026-12-15
-->
# SINNOGRAM – developer guide

SINNOGRAM (package `tz.sinnovate.messenger`, formerly SINNO MESSENGER / SINNO_WA_AI) is an Android app for
Sinnovate Institute's WhatsApp Business number. It reads WhatsApp notifications and replies with an AI
(OpenAI ChatGPT, Anthropic Claude, Google Gemini), works on the open chat through Accessibility, and shows a
floating icon (MFB) over other apps. Owner: Ismail Orest Marijani (GitHub `ebe2016`).

## Governance – single source of truth

1. **Master Implementation Tracker (Google Sheets)** is the authoritative requirements and progress register:
   https://docs.google.com/spreadsheets/d/10jyxd-BKOUgYaaZaq9Zk1PKoO-zTh0fWDqLHHU1EtCE/edit
   Every feature, revision, defect and improvement has a unique requirement ID there.
2. **Master Implementation Roadmap**: https://docs.google.com/document/d/1IOzZ7Ps5BBuyWqi0FiQFDJzn4IFZjwGOFOA7KuyqGHw/edit
3. **AI Intelligence & Training Specifications**: https://docs.google.com/document/d/108bF1ZN2x8yYPKfxTryEdXbt0sp_OegmDUNrFE6C0nA/edit
4. **Full Project Management Centre (Drive folder)**: https://drive.google.com/drive/folders/1Ps1ZV4oFctcz7d53X0Z0euFkQrwQPvkc

Rules
- Read the linked specifications, not only the tracker summaries. If a document cannot be opened, report the exact
  access problem and do not invent the missing requirement.
- `docs/` holds read-only mirrors of the master documents plus developer material that has no master (architecture,
  tests, history). Never edit a mirrored requirement in `docs/` first: change the master, then re-sync
  (see `docs/sync.md`). A mirror always states the date it was taken.
- Every commit that implements a requirement names its ID(s) in the commit message and in RELEASE_NOTES.md,
  and the tracker row gets the evidence (commit, release, tests).
- Status words (use exactly these in the tracker): Not started · In progress · Needs fixing · Implemented ·
  Tested · Released · Device verified · Completed · Blocked. Colours: Red = critical issue, Yellow = high-priority
  improvement, Green = verified, Grey = unverified. Never mark a module Completed while any of its requirements is not.
- Never claim "released" without the GitHub release, or "device verified" without evidence from the phone.

## Owner's standing rules (apply to every change)
- Change only what was asked; anything outside the requested scope needs the owner's approval first.
- When given a requirement: draft it, check it against earlier requirements, add what is missing, then build and
  publish a stable release without back-and-forth (stop only for blockers, credentials, destructive changes,
  security risks or business decisions).
- Every code file starts with a header comment: File, Purpose, What it does, Created (date, version).
- Every project is pushed to GitHub `ebe2016`.

## Build and release
- No local Android SDK is needed: GitHub Actions (`.github/workflows/build-apk.yml`) builds every push to `main`,
  checks the version numbering, and publishes `SINNOGRAM_<version>.apk` on this repo and on the public repo
  `ebe2016/sinno-messenger-releases` (secret `RELEASES_TOKEN`), which the in-app updater reads.
- Version: `versionName` `A###` through A100 (A017…A099, then A100), then two-digit `B01`…`B99`, `C01`…
  `versionCode` = letter index × 999 + number (A081 → 81, A100 → 100, B01 → 1000, B02 → 1001, C01 → 1999).
  After A099 the next name is B01, not A101. Bump both, the README title and RELEASE_NOTES.md (newest first, with the Play Protect line) in the
  same commit. One coherent milestone = one release.
- Signing: the committed `app/debug.keystore` (SHA-1 41:B2:B5:F2:F9:8E:D1:C9:7E:85:B5:C2:38:FD:44:FE:CC:27:50:71).
  Never change the package id or the key – that would break updates and wipe data.
- Secrets (feature-request receiver link and code, release token) live in GitHub repo secrets, never in the code.

## Tests
- `tools/test_*.py` – static checks run with `python3` (see `docs/acceptance-tests.md`). Run all before pushing.
- Upgrade safety: `python3 tools/test_upgrade_keeps_data.py` (and `--update` after adding Prefs keys). Prefs keys
  are never renamed or removed; new settings get safe defaults.

## Code map (main pieces)
- Source files are grouped in feature folders (core, engine, ai, review, crm, campaigns, groups, overlay, ui,
  settings, account, update) – same Kotlin package for all; see `docs/architecture.md` → Feature folders.
- `WaListenerService.kt` – the engine: notifications in, AI reply out (RemoteInput), queues, catch-up.
- `AiClient.kt` – providers, fallback, system prompt; `CourseData.kt` / `Timetable.kt` – svt.ac.tz knowledge and
  the only source of session dates.
- `ReplyReview*.kt` – Claude's hourly post-send review and daily report (must stay operational).
- `AiAlerts*.kt` – the 🔔 bell; `IssueLog.kt` – Needs attention history.
- `WaAccessibilityService.kt` – works on the open chat; `FloatingBubble.kt` – the MFB, panels and app shell.
- Two separate group features (B06, Ismail 26 Dec 2026): `GroupKnowledge.kt` (SIN-A11, called SIN-A09 in the B06 release because that number was already taken: reads and backs up the ticked groups, never
  sends) and Group replies (SIN-A10: Off / Ask me / By itself for each group, `Prefs.groupReplyMode`). `GroupHealth.kt` switches on
  what Android allows (muted group, Watch WhatsApp) and tells the rest. Screens: `GroupsActivity.kt`. Keep the two apart.
- `Prefs.kt` – every setting; `ChatStore.kt` / `LogDb.kt` – chat history and activity log.
- Full module list with purposes: `docs/architecture.md`.

## Agreed with the owner, and what still waits
- 29 Dec 2026, 17:51 to 17:54 (by voice, while Android refused Accessibility with "App was denied access"), PERMISSIONS:
  (1) Settings has a part "Ruhusa" (Permissions): every permission shows on or off, with a button that goes straight to its page. The same button
  stands where a feature needs the permission, for example reading a group. (2) All permissions are asked in ONE question; after his yes the app leads him
  from one page to the next and shows where to press. (3) Android lets the app only open the page, never switch it on. For an app from outside the Play Store,
  Android 13 and later first needs "Allow restricted settings" (App info, three dots): lead there first, with one plain line.
  Drawn: `docs/design/SINNOGRAM_PERMISSIONS_ver001.html` and `.png` (made by `docs/design/src/permissions_make.py`; the words are in `permissions_words.json`).
  PROPOSED, WAITING FOR HIS YES. The code is prepared on the branch `claude/permissions` as B17 (SIN-A23): `settings/Permission*.kt`; it does not go to main before his plain yes.
  Checked 29 Dec: every static test, and the code against the Kotlin compiler with the Android 6 classes only. NOT yet: the real Android build, the screen walk (check-pr.yml runs both on a pull request), and any phone.
  Android does not tell an app whether "Allow restricted settings" was given, so the user is asked; on some phones the line under the three dots may show only after Android has refused once (not proved): the page leads there.
  B16 belongs to another chat (branch `claude/b16-saved-links`, Saved links): release that one first, then join main into this branch.
  Check setup (`SetupScanUi`) was left as it was: it still has its own rows for some of the same permissions.
- RULE FOR EVERY SCREEN (29 Dec 2026, 16:50): every part has a title and one line that says what is done there.
- Also WAITING FOR HIS YES, build nothing before it (branch `claude/sinnonote-requirements`): `docs/design/SINNONOTE_REQUIREMENTS_ver003.html`, `docs/design/SINNOGRAM_TOOLS_ver001.html`.
