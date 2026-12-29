<!--
  File: docs/acceptance-tests.md
  Purpose: The automated acceptance / regression checks of SINNOGRAM and how to run them.
  What it does: Lists every tools/test_*.py (generated from each file's Purpose line) and the run rules.
  Created: 2026-12-15
-->
# Acceptance and regression tests

**The release gate (29 Dec 2026).** `tools/AGREED.txt` holds every agreed wish with its proof. `python3 tools/release_gate.py` runs all
tests, the real Kotlin rules and the real link server, and says STOP while one proof is missing. GitHub runs it on every pull request and
before every published build. A new wish gets its line and its check before it is built; a line is never deleted, it becomes `LEFT` or
`REPLACED` with the reason. On a computer without `kotlinc` add `--local`.

Limits: many proofs read the source, they do not run the app. A `walk:` proof is only the promise that the emulator looks for those words; the
walk itself runs on the pull request. None of it replaces trying the version on a phone.

Run all of the tests alone:

```bash
for t in tools/test_*.py; do python3 "$t" > /dev/null || echo "FAIL $t"; done
```

Rules
- Every new feature adds a `tools/test_<feature>_<version>.py` that mirrors its pure rules in Python and checks the wiring in the Kotlin source (strings and calls that must exist).
- A test must never pin an exact app version (use "this version or newer"), so later releases keep passing.
- `tools/test_upgrade_keeps_data.py` guards stored settings: after a release that adds Prefs keys, run it with `--update` to add them to `tools/upgrade_baseline.json`; keys are never removed or renamed.
- These are static checks. They do not replace a build (GitHub Actions compiles every push to `main`) or a check on a phone ("device verified" in the tracker needs evidence from the phone).

| Test | What it checks |
|---|---|
| `tools/test_a078_merged_prs.py` | A078: checks for the four merged PRs (#5 teach from a screenshot, #7 reply coverage, |
| `tools/test_actions_a065.py` | A065 – redesign phase 1, step 3: the compact Actions panel (small floating card and half screen). |
| `tools/test_ai_alerts.py` | A034: 🔔 AI problems bell. Mirrors AiAlerts.classify; static checks on wiring. Never stores keys.""" |
| `tools/test_ai_rule_a071.py` | A071 – Audience gear → AI rule: polish options, receiver AI (prompt / instruction) or Customers (pools). |
| `tools/test_auth.py` | A031: Supabase sign-up — email OTP requests and errors, resend cooldown, optional phone + E.164, |
| `tools/test_auto_greeting.py` | A044: a WhatsApp Business auto-greeting is not a reply, and quiet hours queue instead of drop.""" |
| `tools/test_backup_restore.py` | A031: data survives reinstall — backup rules (secrets excluded), secrets moved to sinno_secure, |
| `tools/test_bubble_cycle.py` |  |
| `tools/test_bubble_tap.py` | points = [(t_ms, dx, dy)] after DOWN at t=0; last point is the release (UP).""" |
| `tools/test_chat_scan.py` | A044: Scan unanswered chats – pure rules mirrored from ChatScan.kt plus wiring checks.""" |
| `tools/test_customer_buttons_a070.py` | A070 – Customer quick-action buttons (spec QA-01 … QA-07, 10 Dec 2026). |
| `tools/test_date_match.py` | Mirrors DateMatch.kt (keep in sync). Run: python3 tools/test_date_match.py""" |
| `tools/test_feature_request_a074.py` | A074 – Suggest a feature. Checks the wiring (screen, Settings entry, manifest, build secrets, help texts) and mirrors |
| `tools/test_float_buttons_a073.py` | Checks the A073 extra floating buttons without a phone. |
| `tools/test_general_settings_a052.py` | A052: 'General settings' in the profile menu opens the full App settings screen, not the Profile steps list.""" |
| `tools/test_group_add_after.py` | Mirror of GroupAddAfterReply.kt decision rules (shouldAttempt, resultOf, transient, skip groups).""" |
| `tools/test_group_flow.py` | Mirror of GroupFlow.kt (norm, analyze, selectedOf) tested on the screens Ismail described.""" |
| `tools/test_group_guard.py` | Mirror of GroupGuard.kt: group detection and the hard auto-send rule.""" |
| `tools/test_group_invite_after.py` | A040: one switch to check GROUP 2 after each reply and invite if not joined. |
| `tools/test_header_min.py` | A028: minimize on the full-screen (embedded) title bar goes to icon-only.""" |
| `tools/test_help_texts.py` |  |
| `tools/test_inbox_a064.py` | A064 – redesign phase 1, step 2: the Inbox (Waiting · Officer · Handled) built from the existing records. |
| `tools/test_minutes_inbox.py` | IN-002 – Ismail's minutes inbox beside the WhatsApp Inbox: sample threads, reply as a new minute, close, notification tap-through, live connection off. |
| `tools/test_install_prompts.py` | A030: in-app 'Allow SINNOGRAM to install its updates?' card, Play Protect guidance and |
| `tools/test_invite_a050.py` | A050: WhatsApp's "Couldn't add ... invite them privately" dialog -> our invite message; manual Send group invite now.""" |
| `tools/test_invite_a055.py` | A055: no invite to someone already in the group, none to saved contacts (setting, default ON), none when unsure, |
| `tools/test_invite_a056.py` | A056: a customer who is already in "SINNOVATE INSTITUTE 🎓" must never be invited (emoji suffix, extra whitespace, |
| `tools/test_invite_a057.py` | A057: one group per person. Groups 1 and 2 are ticked; the contact is in group 1 (the WhatsApp Business layout has |
| `tools/test_invite_a058.py` | A058: WhatsApp Business contact info where the "2 Groups in common" heading is followed by "Create group with" and |
| `tools/test_invite_a062.py` | A062: group invite text problems. |
| `tools/test_invite_only_a051.py` | A051: when adding a customer to the group fails, the invite text + link must be sent in the customer's chat. |
| `tools/test_last_chat_quote.py` | A041: post-reply group check runs after a sent reply even in quiet hours; status line; |
| `tools/test_log_backup.py` | A045: activity log in SQLite + Supabase backup (sinno_logs) with RLS; no secrets in code.""" |
| `tools/test_nav_a063.py` | A063 – redesign phase 1, step 1: the navigation shell (Home · Inbox · ＋ Actions). |
| `tools/test_notify_prompt.py` | A028: in-app notification-permission dialog and no raw posts when blocked.""" |
| `tools/test_persona_save.py` | A038: persona Save keeps drafts, confirms the write, new default prompt, and clean() keeps lists and blank lines.""" |
| `tools/test_persona_save_a061.py` | A061: "Instructions for the AI" Save gave no feedback (stayed green, no "Saved" message). |
| `tools/test_photo_a049.py` | A049: photo reading is reliable and visible; screenshot fallback; photo-only messages; prompt upgrade.""" |
| `tools/test_pull_update_a072.py` | A072 – pull-down update panel below the fixed header. Mirrors PullUpdate.kt (gesture state logic) and checks the |
| `tools/test_quick_gears.py` | A043: a ⚙ beside each Quick actions button and tab heading opening an inline settings panel.""" |
| `tools/test_quick_reply_buttons.py` | A039: SINNO reply / Reply now / Send course link stay readable and tappable when no chat is open.""" |
| `tools/test_quick_tabs_a076.py` | checks the wiring in the Kotlin source and mirrors the pure QuickActionTabs editing rules. |
| `tools/test_reply_assist_a080.py` | A080/A081: SINNO reply extras – polish selected (A081: or typed) text, answer a quoted / copied message, in Smart Reply Studio. |
| `tools/test_reply_status.py` | A032: Auto-reply title-bar badge is 😴 when off and 😊 when on (AWAKE visible), |
| `tools/test_rescan_a048.py` | A048: late messages, greeting bursts, re-read on connect, Rescan button, group-invite visibility.""" |
| `tools/test_resize_grip.py` | A027: bottom-right resize grip on the floating and half-screen panel.""" |
| `tools/test_reviewer_a060.py` | A060: Reply review (Claude). Every sent AI reply is recorded; each ended Tanzania hour is reviewed by Claude in one |
| `tools/test_screen_engage.py` | A027: SINNO replies on a waiting chat opened in WhatsApp when RemoteInput is gone.""" |
| `tools/test_search_a075.py` | Checks A075 "Search SINNOGRAM" without a phone. |
| `tools/test_settings_views.py` | A034: Settings dropdowns, View (List / Cards / Steps), Sort, Show only unattended, ✔ Done / ✖ Not now. Static test.""" |
| `tools/test_setup_scan.py` | A033: startup self-scan (Check setup), AI key rules and settings section headings. Static test.""" |
| `tools/test_sleep_now.py` | Mirror of SleepSchedule todayOrTomorrow / tomorrowAt / plusHours / scheduled overlap.""" |
| `tools/test_status_actions_a054.py` | A054: tappable Group check and Auto-reply status lines, details sheets, stale results. |
| `tools/test_tab_settings.py` |  |
| `tools/test_tidy_a066.py` | A066 – Phase 1 tidy-up: Home photo fix, issue history, blueprint colours, back / TalkBack / large text / 360 dp. |
| `tools/test_time_format.py` | Mirror of SleepSchedule parseFlexible / 12h display / window length.""" |
| `tools/test_timetable_a059.py` | A059: session dates come ONLY from the live sessions_public data. Customer asked for the next TRA Tax Returns Filing |
| `tools/test_ui_a053.py` | A053: gears inside buttons/cards, quiet-hours windows, random delay, Group check card + groups list. |
| `tools/test_update_progress.py` | A027: install progress starts from the first tap and is used by every entry point.""" |
| `tools/test_upgrade_keeps_data.py` | UPGRADE CHECK (from the release check): installing a new version over the previous one must keep the user's |
| `tools/test_top_b02.py` | B02, B03: the four agreed styles of the top bar are readable, muted navy comes first, the choice is in Settings, there is no ball in SINNOGRAM, the release tag keeps three digits |
| `tools/test_versioning.py` | Checks the A017..A100, B01..B99, C01.. version numbering against how the apps read release tags. |
| `tools/test_waiting_scan.py` | A045: Scan Waiting list, Reply to all now, progress + badges, smaller inline gears.""" |
| `tools/test_mistake_alerts_a082.py` | NTF-01 / NTF-02 (A082) – checks the material-mistake alerts without a phone. |
| `tools/test_activity_inspector_a083.py` | AUD-01 (A083) – checks the AI Activity Inspector without a phone. |
| `tools/test_studio_voice_reply.py` | Voice language Swahili / English / Automatic, Studio < > tone steps, Reply stays on the open chat. |
| `tools/test_in186_group_info.py` | IN-186 / IN-188 – WhatsApp group info: share text, consent, side-menu placement, in-memory list. |
