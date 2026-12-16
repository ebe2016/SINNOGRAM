<!--
  File: docs/history.md
  Purpose: Implementation history of SINNOGRAM, one line per release commit.
  What it does: Generated from the git log of main (commits whose subject starts with the version). The full
                notes of each version are in RELEASE_NOTES.md and on the GitHub release.
  Created: 2026-12-15
-->
# Implementation history

| Version | Date | Commit | Summary |
|---|---|---|---|
| ver002 | 2026-12-05 | `e2b879f` | rename to SINNO MESSENGER (tz.sinnovate.messenger) and add Check for update |
| ver003 | 2026-12-05 | `5f1de12` | Unanswered screen, WhatsApp chat import, photos for the AI |
| ver004 | 2026-12-05 | `53bf5e6` | live svt.ac.tz courses, Officer to respond tab, tap-to-open, floating SINNO-MSG icon |
| ver005 | 2026-12-05 | `670b307` | panel gear view, Quick actions/Officer/Waiting tabs, reply to open chat (Accessibility), half screen and resize |
| ver006 | 2026-12-05 | `1d600e1` | AI answers from the full text of svt.ac.tz (knowledge base); extra.txt for added blocks; removed structured course-list path |
| ver007 | 2026-12-05 | `e28bba8` | gear beside SINNO reply button to choose Manual or Automatic send; default Automatic |
| ver008 | 2026-12-05 | `2c3f4cd` | Check for updates in the floating panel gear, reusing Updater and Settings install flow |
| ver008 | 2026-12-05 | `e161995` | reply in the customer's language (rule at end of system prompt); no hardcoded Swahili officer line |
| ver008 | 2026-12-05 | `46d5f4a` | match dates in customer questions to the timetable; unique date answers without asking which course |
| ver009 | 2026-12-05 | `4c46a87` | gears on configurable controls; pause length; reply disabled until a chat is open; Check WhatsApp group with invite fallback and Joined badges |
| ver010 | 2026-12-05 | `b549fe3` | sleep schedule (default 00:00–05:00) silences auto-replies and group checks; messages wait, no wake-up burst |
| ver011 | 2026-12-05 | `89ef32e` | default sleep start 00:30; migrate untouched 00:00 unless the user saved a time |
| ver012 | 2026-12-06 | `0ac41c4` | Check WhatsApp group rework (contact info joined detection, Add to groups exact pick, Default group gear, per-step failures) |
| ver013 | 2026-12-06 | `432ea19` | Sleep now until… one-off override (does not change the regular schedule); Wake now clears it |
| ver014 | 2026-12-06 | `ade2075` | floating icon is a system overlay on all apps by default; WhatsApp-only option; overlay-permission prompt instead of a crash |
| ver015 | 2026-12-06 | `5ad3970` | lock-screen controls via notification and showWhenLocked panel (Also on lock screen toggle; no overlay over the keyguard) |
| ver015 | 2026-12-06 | `a793cd1` | confirm-clear, waiting status, info mode, and swipe-to-delete |
| ver015 | 2026-12-06 | `d2f5297` | fix pruneAnswered compile (JSONObject.keys has no toList) |
| ver016 | 2026-12-06 | `806f0a3` | after a reply is sent, optionally check SINNOVATE WhatsApp groups |
| ver016 | 2026-12-06 | `c46d5f4` | fix unused postCheckPerson Triple nullability |
| ver017 | 2026-12-06 | `5d5aee7` | 12/24-hour clock times, and text size lives in the title-bar gear |
| A018 | 2026-12-06 | `8142a85` | new A### numbering, auto update check, overlay steps aside, drawer, profile menu, sleep gear, follow-up handling, reply delay |
| A019 | 2026-12-06 | `1900d93` | (local only, not published): sleep/quiet/auto-off title-bar badge |
| A019 | 2026-12-06 | `023528b` | (local only): settings search, one title-bar gear, sectioned settings |
| A019 | 2026-12-06 | `a87f1ad` | restore floating icon after step-aside; migrate 06:29–05:00 sleep to 00:30–05:00 |
| A020 | 2026-12-06 | `c1519c7` | one complete settings panel in one tap; per-section grey Save; window layout in Display |
| A020 | 2026-12-06 | `e7e277e` | fix SectionSave access to layout params |
| A021 | 2026-12-06 | `450cac8` | drag floating icon to close target; reopen from home, Settings, and launcher shortcut |
| A022 | 2026-12-06 | `00fd5a8` | launcher opens the floating-panel UI; home cards move to Settings; rename to SINNOGRAM |
| A022 | 2026-12-06 | `1292894` | fix refreshEmbedded calling the update/floater strip refresher |
| A023 | 2026-12-06 | `6ebdc14` | unified text size, restore Window size, floater tap opens app, auto-reply catch-up |
| A023 | 2026-12-06 | `47d9a38` | fix Auto-reply status using Stats.day().replies |
| A024 | 2026-12-06 | `4fef831` | floating icon opens via PendingIntent with fallback; AI jobs / AI setup with Connect API |
| A024 | 2026-12-06 | `e1c3ff7` | fix statusLine calls |
| A025 | 2026-12-06 | `6fde289` | install progress, info walkthrough, viewing does not pause auto-reply, contextual tab settings |
| A025 | 2026-12-06 | `2849110` | fix InfoMode.browse visibility and infoButton parameter order |
| A026 | 2026-12-06 | `f64c246` | floating icon cycles full screen, half-screen panel, and icon only |
| A026 | 2026-12-06 | `4aaf050` | live text-size on Settings, General settings menu, filtered Waiting gear, hide groups option |
| A026 | 2026-12-06 | `1325b28` | make section Save buttons tappable, show Saved, then grey until edited |
| A026 | 2026-12-06 | `f9efa25` | block unapproved group auto-replies, queue add-to-group after send, readable Waiting reasons |
| A026 | 2026-12-06 | `d23596a` | fix compile errors in Prefs allow-list strings, row/answerNow calls, and Settings scroll |
| A027 | 2026-12-06 | `aa434d8` | visible install progress from tap, on-screen reply for opened waiting chats, restore panel resize grip |
| A028 | 2026-12-06 | `61dbccc` | in-app notification permission prompt and full-screen title-bar minimize |
| A029 | 2026-12-06 | `f7b03c2` | resume install after unknown-apps permission, Check for update uses Starting download, Later hides the card |
| A030 | 2026-12-06 | `9bf3a27` | in-app Allow-install card before Settings, Play Protect guidance with Retry on blocked installs |
| A031 | 2026-12-06 | `2309393` | Auto Backup + full backup file (merge/replace, auto weekly), restore card, SINNOGRAM account (email code + Google PKCE via Supabase) |
| A032 | 2026-12-06 | `8ef3c4f` | title-bar Auto-reply badge is 😊 when on and 😴 when off, both tappable |
| A033 | 2026-12-06 | `67fe301` | Check setup self-scan (every-open reminder, AI key check), clearer Settings section headings |
| A034 | 2026-12-06 | `5eefa2b` | Settings dropdowns, List/Cards/Steps views, unattended sort, Done/Not now per section, AI problems bell |
| A035 | 2026-12-06 | `ab16744` | How the AI should reply moved inside Settings → AI setup |
| A036 | 2026-12-06 | `993e2c0` | tap Invite (then Send) on WhatsApp's Couldn't add dialog; detect it reliably |
| A037 | 2026-12-06 | `87af890` | icon tap toggles full/icon, half-screen title-bar button, vertical squeeze fixed |
| A038 | 2026-12-06 | `fb187ea` | persona Save keeps drafts and confirms the write; new default allows lists and short paragraphs |
| A039 | 2026-12-06 | `d71142f` | SINNO reply, Reply now and Send course link stay readable and tappable when no chat is open |
| A040 | 2026-12-06 | `53be62b` | one switch to check GROUP 2 after each reply and invite if not joined |
| A040 | 2026-12-06 | `439b851` | drop Prefs helpers that clashed with property setters |
| A041 | 2026-12-06 | `5746cde` | group check right after a sent reply (quiet hours no longer defer it), status line, quoted replies, reopen last chat |
| A042 | 2026-12-06 | `ebe066c` | slim Settings toolbar with progress bar; My order + Reorder sections screen |
| A043 | 2026-12-06 | `c1c2491` | gear beside each Quick actions button and tab heading opens its settings inline |
| A044 | 2026-12-07 | `8e8aaf1` | WhatsApp Business auto-greeting is not a reply; Scan unanswered chats; quiet-hours banner |
| A045 | 2026-12-07 | `615440b` | small inline gears; Scan Waiting list with progress, badges and Reply to all now; activity log in SQLite + Supabase backup |
| A046 | 2026-12-07 | `5329d28` | clearer sign-in explanation in the card and Info walkthrough; Sending… recovers if a request hangs |
| A047 | 2026-12-07 | `2373597` | clearer setup dialog with numbered steps; Accessibility starts with Allow restricted settings; Skip, don't show again |
| A048 | 2026-12-07 | `a3deb24` | late messages, greeting bursts, Rescan all chats, group invite visibility |
| A048 | 2026-12-07 | `7f9d419` | keep earlier release notes |
| A049 | 2026-12-07 | `3478373` | photo reading status + screenshot fallback, new default prompt for photo adverts |
| A050 | 2026-12-08 | `cc07c21` | invite after WhatsApp's 'Couldn't add' dialog, Send group invite now |
| A051 | 2026-12-08 | `792246b` | invite fallback for every add failure; two mutually exclusive invite-mode toggles; invitation-only default |
| A052 | 2026-12-08 | `2857b08` | General settings opens App settings directly; Back returns to the previous screen |
| A053 | 2026-12-08 | `b25891d` | gears inside buttons and cards; quiet-hours windows, random delay and status gear; Group check card with groups list |
| A054 | 2026-12-08 | `2d2f9ec` | tappable Group check and Auto-reply status lines with details sheets, actions and stale-result marking |
| A054 | 2026-12-08 | `f835ff8` | fix logLines call (lambda passed by name) |
| A055 | 2026-12-08 | `104c946` | never invite members or saved contacts, Stop inviting, link-preview wait, invite preview, full number greeting |
| A056 | 2026-12-08 | `82714ca` | stricter membership gate (emoji group names, section below the fold, last-look joined check) |
| A057 | 2026-12-08 | `0cc59b1` | one group per person - any SINNOVATE group joined/invited blocks all groups; scan past Add to groups |
| A058 | 2026-12-08 | `483e7b1` | read Groups in common rows that come after Create group with / Add to groups (WhatsApp Business layout) |
| A059 | 2026-12-09 | `5524a6e` | session dates only from the live timetable - drop passed sessions, match courses by number, next upcoming session per course, snapshot without dates |
| A060 | 2026-12-09 | `84eeff0` | Reply review (Claude) - hourly review of sent AI replies, material mistakes on the bell, daily report with instruction suggestions |
| A061 | 2026-12-09 | `3c82b77` | Save buttons show a lasting Saved ✓ (button + line under it + toast), read the box again on tap, no theme tint |
| A061 | 2026-12-09 | `38c1b90` | clarify release note wording |
| A062 | 2026-12-09 | `bb21663` | invite preview live (message + link), Save state on every invite editor, share sentence cut from link, upgrade check |
| A063 | 2026-12-09 | `a397322` | navigation shell – Home, Inbox, raised Actions bar (app + full-height panel) |
| A064 | 2026-12-09 | `ce489b8` | Inbox – Waiting / Officer / Handled with Open chat, Draft reply, Mark handled / Resolve |
| A065 | 2026-12-09 | `14ac5d6` | compact Actions panel for the small card and half screen (phase 1 step 3) |
| A066 | 2026-12-09 | `f0a55f0` | Home photo fix, issue history, teal/mint/amber, back/TalkBack/large-text pass |
| A068 | 2026-12-10 | `d9a079c` | add campaign workspace and five-button navigation |
| A068 | 2026-12-10 | `beb67c0` | review fixes: header comment on CampaignWorkspace.kt; see-through theme for the save-post share screen |
| A069 | 2026-12-10 | `73227f2` | review fixes: version A069, course payment rule points to svt.ac.tz for now, header comments |
| A070 | 2026-12-10 | `8dd19f6` | Customer buttons – numbered customer menu, how to pay, in-chat registration, paced batch send |
| A071 | 2026-12-10 | `70b0371` | Audience gear → AI rule (polish, apply to AI with confirmation, pools sent with the paced sender) |
| A072 | 2026-12-10 | `126c7f1` | pull-down update panel below the fixed header (Install / Cancel; release never installs) |
| A073 | 2026-12-11 | `d2d90b1` | extra floating buttons – up to 6, each with on/off, action, own send mode, areas and place (edges, free, attached to the main icon); long-press menus |
| A074 | 2026-12-12 | `9b80e91` | Suggest a feature – Settings → About → 💡 Suggest a feature sends an idea (optional screenshot) to the SINNOGRAM feature-requests receiver; link and code from repo secrets |
| A075 | 2026-12-12 | `4e2e5df` | Search SINNOGRAM – from the floating button's long-press menu and the pull-down box; live results under Places / Chats and contacts / Messages / Courses; go there (Settings section blinks) with a 'Bac |
| A076 | 2026-12-13 | `be28035` | ⚙ on Suggest a feature 'Your idea' (voice note, speak to text, take photo, browse screenshot, handwriting to text) and ⚙ on the Actions tab's Quick actions sheet (choose buttons, order, extra tabs) |
| A077 | 2026-12-13 | `c4c81cf` | search bar in the Quick actions editor (filters the buttons to add by name or what they do) |
| A078 | 2026-12-13 | `dc3dc9e` | merge PRs #5 (teach the AI from a screenshot), #7 (reply review checks every part of the question), #10 (interrupted pull collapses), #11 (Read aloud in the Inbox); review fixes and tests; receiver vo |
| A079 | 2026-12-14 | `238025e` | emergency MFB auto-reply switch |
| A080 | 2026-12-14 | `4b1411c` | SINNO reply – polish selected text (Polite / Professional / Casual / Quick reply) and answer a quoted or copied message |
| A081 | 2026-12-14 | `4ff1b10` | Smart Reply Studio – polish typed (unselected) text, quote as polish context, quoted/copied replies use the usual reply rules (answer directive, own-quote follow-up, signature, history/log/review), St |
| A087 | 2026-12-16 | see GitHub release A087 | SIN-CR-20261216-001: AI-11 answer first, LRN-01 instruction register (Google Sheets + Drive evidence), LRN-05 instruction supervision, DOC-01 numbering standard, DOC-02 dedicated sheets |
