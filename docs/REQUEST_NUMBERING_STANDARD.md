<!--
  File: docs/REQUEST_NUMBERING_STANDARD.md
  Purpose: The agreed Sinnovate request numbering format, for every project and every developer / AI agent.
  What it does: States the XXX-A01 format, the project codes, the sequence and sub-item rules, where the register
                lives, and how older numbers are kept (Historical ID column). Lists the requests renumbered so far.
  Created: 2026-12-18 · Corrected: 2026-12-18 20:45 EAT (restored the agreed XXX-A01 format; SIN### withdrawn)
-->
# Sinnovate request numbering — agreed standard

## Format
Every request is numbered **`XXX-A01: Description`**

- **XXX** = the three-letter project or repository code, e.g. **SIN** = SINNOGRAM, **ERM** = ERMS.
- Sequence: **A01 → A02 → … → A99 → B01 → B02 …**, continuing alphabetically, separately for each project code.
- Sub-items: **.01, .02, .03 …** (e.g. `SIN-A03.01`).
- Assigned numbers are **never reused**, even for cancelled, superseded or rejected work.
- A revision keeps its original number; a new independent request takes the next free number for that project.

Examples:

    SIN-A01: CRM Leads Management
    SIN-A02: Rust/Tauri Feasibility Assessment
    ERM-A01: ERMS Update Functionality

## Register and older numbers
- The register is the Google Sheet **Sinnovate Tech Brief** (sheet "Register"). Check it for the next free number
  before issuing one; never guess.
- Numbers used before this standard (e.g. `SIN-175`, `SIN177`, `AI-11.03`) are **not** reused or deleted: they go in
  the register's own **Historical ID** column, and release notes mention them as "Historical IDs".
- Commit messages already pushed keep their old numbers (git history is not rewritten).
- The `SIN###` numbering written here earlier on 18 Dec 2026 was a mistake and is withdrawn.

## Renumbered on 18 Dec 2026

| ID | Description | Project / release | Historical ID |
|---|---|---|---|
| SIN-A01 (.01–.06) | CRM Leads Management | SINNOGRAM A089 | SIN-175 (SIN-175.01–.06) |
| SIN-A02 | Rust/Tauri Feasibility Assessment | SINNOGRAM | — |
| SIN-A03 (.01–.04) | WhatsApp swipe-card (carousel) campaigns – SINNOGRAM screen, JAZAPEPMIS opt-in and licence-server engine (ver011), svt.ac.tz admin page | SINNOGRAM A090 · JAZAPEPMIS 1.0.39 / server ver011 · svt.ac.tz | SIN177 (SIN177.1–.4), SIN-174 |
| SIN-A04 | Code organised into 12 feature folders | SINNOGRAM A089 | SIN-176 |
| ERM-A01 | ERMS Update Functionality | ERMS Reports Helper | — |

## For Claude, ChatGPT, Grok, Codex and developers
Use only `XXX-A01`. Put the same number in commit messages, release notes, code comments and the register row.
