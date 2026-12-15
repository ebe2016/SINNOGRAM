<!--
  File: docs/specs/ai-intelligence.md
  Purpose: Read-only mirror of the Google Drive master "SINNOGRAM — AI Intelligence & Training Specifications".
  What it does: Detailed acceptance criteria for AI-01…AI-10, KB, LRN, RPT, COR, NTF, AUD (Revision 0.2). Never edit here: change the master, then mirror again (docs/sync.md).
  Created: 2026-12-15
-->
Mirrored from https://docs.google.com/document/d/108bF1ZN2x8yYPKfxTryEdXbt0sp_OegmDUNrFE6C0nA/edit on 2026-12-15.

# AI intelligence & training specifications

## SINNOGRAM | Draft v0.1 | 15 December 2026

# AI-01 — Advert recognition

Resolve course from referral ID, advert title, description or media. Screenshot shows repeated clarification despite visible TRA Tax Returns & IDRAS advert. Ask only if match remains ambiguous.

# AI-02 — Pricing

Fetch current price from official course database; never invent a fee. Escalate unavailable or conflicting data.

# AI-03 — Conversation context

Retain resolved course ID across follow-up questions; reset when subject changes.

# AI-04 — Teach AI

Settings → AI Intelligence → Training Centre; contextual Teach AI action from reply button. Store scoped, approved, versioned rules with rollback.

# AI-05 — Media intelligence

Use vision-capable model to extract visible text and evidence; mark uncertainty; do not infer unreadable prices.

# AI-06 — Multi-AI

ChatGPT may invoke Gemini via backend tool for media analysis and Claude for cross-review. Enforce consent, data minimization, timeouts, budget and fallback.

# AI-07 — Advert register

Map campaign/ad IDs and URLs to course IDs; maintain active dates and source links.

# AI-08 — Escalation

Route unresolved requests to Sinnovate Officer; prevent competing automated replies during takeover.

Master implementation tracker: https://docs.google.com/spreadsheets/d/10jyxd-BKOUgYaaZaq9Zk1PKoO-zTh0fWDqLHHU1EtCE/edit

# Revision 0.2 — Approved development scope, 15 December 2026

Master Tracker controls requirement IDs, priority and status. A081 release is baseline evidence, not device verification. Preserve AI-01–08; the following extends them.

# AI-05 / AI-06 — Vision and orchestration

ChatGPT frontline calls application gateway for Gemini image analysis, text extraction, course matching, SVT content, fees, live sessions, policies and lessons. Return structured image evidence, uncertainty and message ID; match to official course ID, never confuse chats or treat advert prices as current facts. Handle missing media, permissions, timeout and ambiguity distinctly. Use bounded retries, fallback, consent, data minimisation and cost limits. Test clear adverts, stale prices and concurrent images.

# AI-09 — Pre-send quality gate

Every AI reply receives deterministic checks; Smart mode requires independent Claude review for prices, dates, payments, legal/tax, ambiguous language/images, known errors and unsupported claims. Offer Basic, Smart, Strict and Human approval modes. Reviewer returns APPROVE/REVISE/BLOCK/ESCALATE with evidence. Maximum two revisions by default; required review failure queues human approval. Revalidate on new customer context. Never bypass factual checks.

# AI-10 — Independent supervisor

Retain A060 hourly post-send review and daily 21:00 EAT reports. Separate Claude supervisor from pre-send reviewer; audit final answers, missed Gemini calls, source retrieval, instruction use, reviewer misses, correction outcomes and recurrence. Daily knowledge and action audits, weekly effectiveness audit; checkpoints and no overlapping jobs.

# KB-01 / KB-02 / KB-03 — Knowledge assurance

Inventory authoritative SVT records and fields (course content/modules, objectives, fees, live sessions, duration, delivery, materials, certificates, links, policies). Track expected, imported, processed, retrievable, tested, verified, stale, missing and failed with source revision and timestamps. Coverage denominators from source inventory; unknown if unavailable. Course-level source comparison, sync/retry, test ChatGPT and request Claude audit. Use actual production retrieval pipeline in sandbox; distinguish source, sync, indexing, retrieval, context and answer failures. Prefer authenticated change events with periodic reconciliation; preserve live sessions and existing freshness policy.

# LRN-01 / LRN-02 / LRN-03 / LRN-04 — Learning and findings

Central registry links existing Instructions, Teach from screenshot, manual training, approved officer replies, documents, SVT and review suggestions. Version, scope, source, approval, conflicts, duplicates, rollback; never auto-activate suggestions. Retrieve relevant approved rules and mandatory controls; external content is untrusted. One mistake/finding register for prevented and sent errors, parent issue plus occurrences, evidence, root cause, responsible party, linked instruction/knowledge/GitHub issue. Track investigation, implementation, verification and customer correction separately. Test original and paraphrased scenarios in sandbox; reopen recurrence. Report not started, in progress, implemented, unverified, verified, blocked and recurring; never equate saved instruction with verified learning.

# RPT-01 — Central Reports & Insights

Main menu Reports; collapsible persistent categories: AI Quality & Training, Messaging, Sales, Marketing, AI Usage & Costs, System & Operations. Show only functional data-backed reports. Date filters, search, drill-down, unresolved counters, exports and permissions. One report registry and shared records. Bell and Settings Past reports deep-link to same records; dismissal does not delete. Preserve 40-day summary retention initially and define privacy-aware issue retention. Show quality and review coverage separately; no invented metrics.

# COR-01 / COR-02 — Customer correction queue

Expose pending corrections from Reply menu, Reports, findings and notifications. Show exact recipient, original message, verified apology/correction and review. User approves exact content and recipient, individually or batch. Bot opens correct chat, verifies original outgoing message, uses native quotation, sends only approved correction, records outcome. Revalidate newer context, invalidate approval on edit, prevent duplicate/concurrent sends; pause/cancel. If original cannot be found or recipient uncertain, block and offer manual alternative. Never blindly retry uncertain sends. Test real Android and supported WhatsApp variants; correction does not close root cause.

# NTF-01 / NTF-02 — Material mistake alerts

Immediate sound, vibration and Android heads-up by default when permitted; dedicated high-importance channel, mute, popup controls, quiet hours, reminders and test notification. Respect OS permissions/DND; no full-screen intent. Hide sensitive lock-screen content; review/correction deep links, no automatic sending.

# AUD-01 / AUD-02 — Activity inspector and supervisory feedback

Expandable observable execution trace: message, Gemini calls/results, source revisions, instructions, draft, validation, reviewer, revision, send and supervisor outcome. No private reasoning or secrets. Findings searchable/filterable by source, agent, severity and status; assign, approve, dispute, link actions/tests and developer issues. Supervisor independently compares official source evidence, audits reviewer and learning. Report pre-send detection, action completion, verification and correction rates with denominators and sample sizes.

# Release acceptance

Implement incrementally; preserve package/signing, data, existing review and quick Reply behavior. Test wrong price/date, language, image routing, knowledge gaps, review outage, duplicates, stale approvals, exact quotation, notifications/mute, recurrence, migration and regression. Update master tracker with commit, release and test evidence; distinguish implemented, tested, released and device verified. No placeholders marked complete.
