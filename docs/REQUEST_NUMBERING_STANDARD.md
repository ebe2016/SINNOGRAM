# Sinnovate Request Numbering Standard

Status: Agreed 18 December 2026. Applies to requirements, issues, recommendations, improvements, innovations and developer handoffs.

## Canonical format
`XXX-A01: Description`

- `XXX`: exactly three uppercase letters identifying the project/repository.
- `A`: alphabetical series; `01`–`99` are two-digit sequence numbers.
- Progression: `A01, A02, ..., A99, B01, ..., B99, C01`.
- Example: `SNG-A01: Improve desktop application performance`.
- Subtasks: `SNG-A01.01`, `SNG-A01.02`, etc., retaining their parent ID.

## Proposed identifiers (verify against existing registers before assigning)
- SNG — SINNOGRAM
- SVT — SVT App
- IDR — IDRAS HELPER
- ERM — ERMS HELPER
- JPM — JAZA PEPMIS
- SIF — SIFA
- SCA — Sinnovate Chartered Accountants
- STI — Sinnovate Institute
- SIN — cross-project/general Sinnovate innovations

## Immutable numbering rules
1. Each project maintains its own independent sequence.
2. Never reuse or renumber an assigned ID. Revisions retain the original ID.
3. Before assigning a new ID, inspect the project's Google Sheet and existing GitHub issues/docs; existing registered identifiers take precedence.
4. Do not assume A01 is available. If existing numbering cannot be verified, mark the proposed ID **PROVISIONAL**, and do not claim it is permanent.
5. Keep priority (P1–P4), status, dates and versions in separate fields; they are not part of the ID.
6. Use the exact same ID in Google Sheets, GitHub issues, PRs, documentation and developer instructions.
7. Keep the project Google Sheet as its project-level tracking register. General/non-project innovations belong in the Google Sheet **Sinnovate Tech Brief** (account: iomarijani@gmail.com). When an innovation relates to an existing project, copy/link it into that project's sheet without creating a conflicting ID.
8. Claude, Codex, ChatGPT and human developers must check the relevant register before proposing a number; do not invent a new numbering system.

## Minimum tracking columns
Reference ID | Description | Project/repository | Type | Priority | Status | Date proposed | Source link | GitHub issue/PR | Owner | Last updated | Notes

## Example
`ERM-A01: Improve ERMS update functionality` is illustrative; verify whether ERM-A01 is already assigned before using it for a new request.

This document defines the convention, not an assertion that any particular feature has been approved or implemented.
