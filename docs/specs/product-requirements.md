<!--
  File: docs/specs/product-requirements.md
  Purpose: Read-only mirror of the Google Drive master "SINNOGRAM — Product Requirements & Architecture".
  What it does: PR-01…PR-03 and the target architecture. Never edit here: change the master, then mirror again (docs/sync.md).
  Created: 2026-12-15
-->
Mirrored from https://docs.google.com/document/d/1kz9couS4v0ZdTQJwtm5ZLtPXpo27LCCBEhlAzAPYdJ4/edit on 2026-12-15.

# Product requirements & architecture

## SINNOGRAM | Draft v0.1 | 15 December 2026

# PR-01 — Messaging

WhatsApp assistant receives message, referral metadata and available media; retains course context per conversation.

# PR-02 — Reply controls

Long press floating MFB pauses auto-replies; show visible pause state and explicit resume.

# PR-03 — Assisted reply

Selected message or text opens draft options: polite, professional, serious, casual, short and recommended. Edit or send explicitly.

# Architecture

Channel adapter → context resolver → AI orchestrator → verified business data → response policy → draft/send. Separate tenant data and audit all changes.
