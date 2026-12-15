<!--
  File: docs/sync.md
  Purpose: How docs/ in this repository stays in step with the Google Drive master documentation.
  What it does: Names the master documents, which repo file mirrors each, the direction of changes, when to sync,
                and how a mirror is marked so no second, independent version of the requirements can appear.
  Created: 2026-12-15
-->
# Synchronisation with the Google Drive master documentation

| Master (Google Drive) | Authority | Repo mirror | Direction |
|---|---|---|---|
| Master Implementation Tracker (Sheets) | **Authoritative** register of requirements and progress | `docs/requirements.md` (snapshot table) | Drive → repo (read). Progress updates go **to the Sheet** directly |
| Implementation Roadmap (Docs) | Authoritative plan | `docs/roadmap.md` (snapshot) | Drive → repo |
| AI Intelligence & Training Specifications (Docs) | Authoritative AI spec | `docs/specs/ai-intelligence.md` (snapshot) | Drive → repo |
| Product Requirements & Architecture; Testing, Security & Acceptance; Business Integrations & Social Media Studio; Release & Revision Register (Docs) | Authoritative specs | `docs/specs/*.md` (snapshots) | Drive → repo |
| Full Project Management Centre (folder) | Home of the above + uploads | — | — |
| — | Repo is authoritative | `docs/architecture.md`, `docs/acceptance-tests.md`, `docs/history.md`, `docs/audit-*.md`, `CLAUDE.md` | Repo → tracker (as evidence links) |

Rules
1. Each mirror starts with `Mirrored from <link> on <date> (<revision/version>)`. A mirror is never edited by hand;
   to change a requirement, change the master and mirror again.
2. Sync points: before starting a batch (pull the latest masters), and after each release (write statuses and
   evidence – commit, release tag, tests – into the tracker rows).
3. If the master cannot be opened, the mirror keeps its last date and the problem is reported; no requirement is
   reconstructed from memory.
4. Requirement IDs from the tracker are used in commit messages, RELEASE_NOTES.md and test file names.

Status on 2026-12-15: the masters (owned by sinnovate2020@gmail.com) are shared with the development account
(iomarijani@gmail.com, Editor) and were mirrored on 2026-12-15; the Tracker statuses were reconciled with the A081 code.
