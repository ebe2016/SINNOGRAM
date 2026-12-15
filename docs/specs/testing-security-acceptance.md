<!--
  File: docs/specs/testing-security-acceptance.md
  Purpose: Read-only mirror of the Google Drive master "SINNOGRAM — Testing, Security & Acceptance".
  What it does: QA-01…QA-05. Never edit here: change the master, then mirror again (docs/sync.md).
  Created: 2026-12-15
-->
Mirrored from https://docs.google.com/document/d/1uGR3dcAzxdH7LACNrPcn66ds7rKEGEXdDPYmKTLK4qA/edit on 2026-12-15.

# Testing, security & acceptance

## SINNOGRAM | Draft v0.1 | 15 December 2026

# QA-01 — Regression suite

Advert + How much? resolves correct course and verified fee. Follow-up What does the course include? retains course. Ambiguous advert asks one clarification. Missing price escalates.

# QA-02 — Human controls

Pause stops automated sends; selected-text reply produces editable draft; no send until user confirms in assisted mode.

# QA-03 — Multi-AI failure tests

Simulate timeout, low confidence, conflicting output, missing media and budget exhaustion; use safe fallback.

# QA-04 — Security

Restrict credentials to backend, minimize personal data shared with models, enforce access control, redact logs and validate webhook signatures.

# QA-05 — Release gate

Record requirement ID, test result, commit, release tag and deployment evidence before marking Completed.
