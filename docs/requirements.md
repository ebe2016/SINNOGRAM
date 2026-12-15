<!--
  File: docs/requirements.md
  Purpose: Read-only mirror of the SINNOGRAM Master Implementation Tracker (the authoritative register).
  What it does: Copies the 39 requirement rows (ID, name, priority, status, evidence, release, tests) as reconciled on
                2026-12-15. Never edit here: change the Tracker, then mirror again (docs/sync.md).
  Created: 2026-12-15
-->
# Requirements register (mirror)

Mirrored from https://docs.google.com/spreadsheets/d/10jyxd-BKOUgYaaZaq9Zk1PKoO-zTh0fWDqLHHU1EtCE/edit on 2026-12-15
(after the A081 baseline reconciliation). Specifications: `docs/specs/`.

| ID | Requirement | Priority | Status | Evidence / next action | Release / commit | Tests |
|---|---|---|---|---|---|---|
| PR-01 | Messaging adapter | High | In progress | Notification adapter receives text and photos (WaListenerService, A049 photo reading) and keeps per-chat history (ChatStore). Gap: no referral/advert metadata on the notification path; no stored course context per conversation (see AI-03). | A081 4ff1b10 | Static tests only (test_photo_a049.py); not device tested |
| PR-02 | Pause auto-reply via MFB | Critical | Released | MFB long-press menu emergency auto-reply on/off with visible 😊/😴 title badge and explicit resume (A079 f197487; badge A032). Next: device test pause stops automated sends (QA-02). | A079 238025e | Not tested (no automated test for A079) |
| PR-03 | Selected text reply and tones | High | Released | SINNO reply polish of selected/typed text + Smart Reply Studio tones Recommended, Polite, Professional, Serious, Casual, Short answer with editable alternatives and explicit approval (A080 4b1411c, A081 b131940/4ff1b10). | A081 4ff1b10 | Static test test_reply_assist_a080.py passes; not device tested |
| AI-01 | Advert course recognition | Critical | Needs fixing | A049 photo-advert prompt + full svt.ac.tz text in prompt; no deterministic advert→course resolution, so the AI can still ask the customer to repeat the course. Fix with AI-05/06 gateway and AI-07 advert register. | A081 (baseline) | Not tested |
| AI-02 | Verified course pricing | Critical | Needs fixing | Live course records (Supabase courses) are in the prompt (CourseData) but the reply is not checked: a wrong fee can be sent. Next: deterministic price check against the official record before sending (AI-09). | A081 (baseline) | Not tested |
| AI-03 | Conversation context | Critical | Needs fixing | Chat history (ChatStore) + follow-up handling (FollowUp.kt) but no resolved course ID kept per conversation, so follow-ups can lose the course. | A081 (baseline) | Not tested |
| AI-04 | Teach AI and approved rules | High | In progress | Instructions for the AI (Settings → AI setup), Teach from a screenshot (A078), AI rule (A071), Add to instructions from review suggestions (A060). Missing: scoped/approved/versioned rules with rollback (LRN-01). | A081 4ff1b10 | Static tests (test_screenshot_teaching, reviewer tests); not device tested |
| AI-05 | Image and video analysis | Critical | In progress | Photos go to the active provider (ImageUtil, A049 status + screenshot fallback). No dedicated Gemini vision routing, no structured image evidence/uncertainty, no video. | A081 4ff1b10 | test_photo_a049.py passes; not device tested |
| AI-06 | Gemini and Claude delegation | Critical | Not started | Only provider fallback (AiClient.askWithFallback); no callable gateway for ChatGPT → Gemini / Claude. |  | Not tested |
| AI-07 | Advert register | High | Not started | No campaign/ad ID → course ID register. |  | Not tested |
| AI-08 | Officer escalation | High | Released | Officer hand-over tag (ver004), Officer tab/Inbox (A064), AI paused for the chat when the customer asks for an officer (WaListenerService). Next: verify no competing automated reply during takeover on device. | A081 4ff1b10 | Static tests (inbox/officer); not device tested |
| INT-01 | Meta and WhatsApp webhooks | High | Not started | Not in this app: the Meta Cloud API bot is the separate PHP project; SINNOGRAM is the notification-based backup. Needs scope decision. |  | Not tested |
| INT-02 | Website and catalog sync | High | In progress | Periodic sync every 30 min of svt.ac.tz text + live courses/sessions_public (CourseData, Timetable A059). No change events (KB-03). | A081 4ff1b10 | test_timetable_a059.py passes |
| INT-03 | Shared registration | High | In progress | Customer buttons: register step in chat (A070, CustomerFlow); course enrollment plan docs/course-enrollment.md (A069). Not linked to a shared enrollment record. | A070 8dd19f6 | Static test (customer buttons); not device tested |
| INT-04 | Snippe payments | High | Not started | Plan only (docs/course-enrollment.md); AI is told to send people to the course page for payment. |  | Not tested |
| INT-05 | Zoom buttons | High | Not started | No Zoom buttons; AI must never confirm Zoom access. |  | Not tested |
| SOC-01 | Social Media Studio | High | In progress | Posts / Select & Sender / Audience workspace (A068 CampaignWorkspace), AI rule polish + pools (A071). No reels, approval-to-publish or social APIs. | A071 70b0371 | Static tests; not device tested |
| SOC-02 | Advert analytics | High | Not started | No advert analytics. |  | Not tested |
| QA-01 | Regression suite | Critical | Not started | Developer static tests exist (61 tools/test_*.py, docs/acceptance-tests.md) but not the QA-01 advert/price/follow-up scenarios. | docs 514c312 | Not tested |
| QA-02 | Human controls tests | High | Not started | No automated human-controls tests yet. |  | Not tested |
| QA-03 | AI failure tests | High | Not started | Provider failures only feed the bell (AiAlerts); no simulated timeout/low-confidence/budget tests. |  | Not tested |
| QA-04 | Security checks | Critical | In progress | Keys kept on the phone only, never logged (AiAlerts), names/numbers masked for the reviewer (ReplyReviewLogic), secrets in GitHub repo secrets. No webhook layer in this app. | A081 4ff1b10 | Not tested |
| QA-05 | Release gate | Critical | In progress | CI checks version numbering and publishes one APK per version; CLAUDE.md + docs/sync.md define evidence rules. | docs 514c312 | Not tested |
| AI-09 | Pre-send independent quality gate | Critical | Not started | Next batch: deterministic checks (price, date, payment, language) + Basic/Smart/Strict/Human approval modes with Claude APPROVE/REVISE/BLOCK/ESCALATE, fail-closed. |  | Not tested |
| AI-10 | Independent post-send supervisor | Critical | Needs fixing | A060 hourly post-send review + 21:00 EAT daily report operational and preserved (ReplyReview). Missing: separate supervisor auditing Gemini calls, sources, reviewer misses, corrections, recurrence; daily/weekly audits. | A081 (existing review only) | test_reviewer_a060.py passes; not device tested |
| RPT-01 | Central collapsible Reports module | Critical | Not started | Existing pieces to fold in: Stats, daily review reports (40 days), IssueLog, CSV export. |  | Not tested |
| KB-01 | SVT knowledge inventory and coverage audit | Critical | Not started | CourseData downloads sources; no inventory/coverage tracking. |  | Not tested |
| KB-02 | Course-level knowledge inspection and tests | Critical | Not started | No course-level inspection or retrieval tests. |  | Not tested |
| KB-03 | Event-driven knowledge synchronisation | High | Not started | Periodic 30-min refresh only. |  | Not tested |
| LRN-01 | Central instruction registry | Critical | Not started | Channels exist separately (instructions, Teach from screenshot, AI rule, review suggestions); no central registry/versioning. |  | Not tested |
| LRN-02 | Mistake and feedback register | Critical | Not started | Material review findings kept 40 days only. |  | Not tested |
| LRN-03 | Corrective action tracking | Critical | Not started |  |  | Not tested |
| LRN-04 | Regression and recurrence monitoring | High | Not started |  |  | Not tested |
| COR-01 | Customer Correction Queue in Reply menu | Critical | Not started | Building blocks: corrected reply from review, quote reading (A080/A081). |  | Not tested |
| COR-02 | Quote wrong message, apologise and correct | Critical | Not started | Building blocks: quoted replies (A041), ChatOpener. |  | Not tested |
| NTF-01 | Audible material mistake notifications | Critical | Not started | Material finding uses channel 'Reply review (Claude)' at default importance; no sound control. |  | Not tested |
| NTF-02 | Heads-up popup and notification controls | Critical | Not started | No heads-up/popup controls, quiet hours, reminders or test notification for mistakes. |  | Not tested |
| AUD-01 | AI Activity Inspector | High | Not started | Only attempt history (AutoReplyLog) and activity log (LogDb). |  | Not tested |
| AUD-02 | Comprehensive Claude supervision | Critical | Not started |  |  | Not tested |
