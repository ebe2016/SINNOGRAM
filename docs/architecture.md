<!--
  File: docs/architecture.md
  Purpose: Technical map of the SINNOGRAM source code (modules and what each one is for).
  What it does: Describes the main flows and lists every Kotlin file with its Purpose line (generated from the file
                headers on 2026-12-15, release A081). Regenerate when files are added.
  Created: 2026-12-15
-->
# Technical architecture (A081)

## Feature folders (2026-12-18)
The source files under `app/src/main/java/tz/sinnovate/messenger/` are grouped by feature. The Kotlin package stays
`tz.sinnovate.messenger` for every file, so moving a file between folders never changes the code, the manifest or
the stored data. A new file goes in the folder of the feature it belongs to.

| Folder | What it holds | Files |
|---|---|---|
| `core/` | app basics shared by everything: settings (Prefs), chat history, activity log, version, exports, stats | 11 |
| `engine/` | the auto-reply engine: notifications in, replies out, queues, sleep / quiet hours, on-screen chat work | 18 |
| `ai/` | AI providers, the system prompt, course and timetable knowledge, AI rules and the instruction register | 11 |
| `review/` | quality and alerts: Claude's reply review, the 🔔 bell, Needs attention, mistake alerts, activity inspector | 11 |
| `crm/` | CRM – customers and leads: the Inbox (Waiting, Officer, Handled, Leads), scans, customer buttons, registration, payments, chat import | 16 |
| `minutes/` | IN-002 – Ismail's minutes inbox (AI threads), beside the WhatsApp Inbox; sample data until live sheet access exists | 7 |
| `campaigns/` | campaigns: Posts, Select & Sender, Audience pools | 2 |
| `groups/` | WhatsApp groups: group check, add after reply, invites, WhatsApp group info (IN-186) | 17 |
| `overlay/` | the floating icon (MFB), the extra floating buttons and the lock-screen controls | 10 |
| `ui/` | app shell and shared screen parts: main screen, navigation, Actions sheet, UiKit, Info mode, search | 14 |
| `settings/` | the Settings screens, setup check and notification prompt | 7 |
| `account/` | sign-in, profile and PIN, full backup, Suggest a feature | 9 |
| `update/` | in-app updates: check, download, install progress, pull-down update panel | 10 |
| `photos/` | the photo reminder (SIN-A28): rings when a customer photo waits, reads it after the phone is unlocked | 5 |
| `sendlink/` | a message that SVT hands over by a link (SIN-A30): it waits until Send is pressed; link format in `docs/message-from-svt.md` | 5 |

## Main flows
- **Auto-reply**: WhatsApp notification → `WaListenerService` (filters: groups, sleep, quiet hours, pause, limits)
  → `ChatStore` history → `AiClient.systemFor` (persona, fixed rules, svt.ac.tz text from `CourseData`, live course
  records, next session per course from `Timetable`) → `AiClient.askWithFallback` (chosen provider, then others with
  a key) → reply sent through the notification's RemoteInput → `ReplyReview.record` → log/stats.
- **On-screen work**: `WaAccessibilityService` reads and writes the open chat (SINNO reply, polish, quote,
  course link, group check / invite, chat opener for scans).
- **Post-send review (A060)**: `ReplyReview` (WorkManager, hourly) sends the hour's sent replies to Claude with the
  same knowledge; material mistakes → 🔔 bell + notification; daily report at 21:00 EAT, kept 40 days.
- **Alerts**: `AiAlerts` (provider failures, key problems), `IssueLog` (Needs attention), the 🔔 bell UI.
- **Knowledge**: `CourseData` refreshes every 30 min (site text from the public releases repo `knowledge/`,
  extra.txt, live Supabase `courses` / `sessions_public`); `ScreenshotTeaching` and `AiRule` add instruction lines.
- **Backup / sync**: `FullBackup`, `LogDb` + `LogSync` (Supabase), Android Auto Backup.
- **Update**: `UpdateCheck` / `Updater` / `UpdateProgress` (PackageInstaller) from the public releases repo.

## Files
| File | Lines | Purpose |
|---|---|---|
| `ui/ActionsSheet.kt` | 58 | A065 (redesign phase 1, step 3) – the compact Actions panel of the small floating card and the half-screen panel. |
| `review/AiAlerts.kt` | 188 | Remembers AI failures for the 🔔 bell (A034). |
| `review/AiAlertsUi.kt` | 163 | The 🔔 bell with a count of AI problems, and the list it opens (A034). |
| `ai/AiClient.kt` | 254 | Talks to the AI provider the user chose (OpenAI ChatGPT, Anthropic Claude or Google Gemini). |
| `ai/AiRule.kt` | 99 | Rules for the AI rule screen (A071, Audience → gear → AI rule): the polish options and the instruction |
| `ai/AiRuleActivity.kt` | 395 | The AI rule screen (A071), opened from Audience → gear → AI rule. |
| `core/App.kt` | 98 | Tracks whether a SINNOGRAM screen is actually in the foreground (A026). |
| `ui/AppInfoCards.kt` | 242 | Settings sections that used to live on the A019–A021 launcher home screen (A022). |
| `core/AppVersion.kt` | 48 | The version label shown in the app (A017 … A100, then B01 … B99, C01 …) and how it maps to |
| `campaigns/AudiencePools.kt` | 108 | The people a polished AI-rule message is sent to (A071): the current pool and saved pools. |
| `account/AuthStore.kt` | 137 | Keeps the SINNOGRAM sign-in session on this phone only (A031). |
| `engine/AutoGreeting.kt` | 82 | Tell WhatsApp Business's automatic greeting / away messages apart from a real reply (A044). |
| `engine/AutoReplyLog.kt` | 101 | Visible auto-reply status and a short attempt history (A023). |
| `account/BackupUi.kt` | 137 | Screens for the SINNOGRAM full backup (A031): save, share, choose a file, preview, merge or replace. |
| `overlay/BubbleCycle.kt` | 44 | Decide what a tap on the floating icon should do (A026). |
| `overlay/BubbleTap.kt` | 38 | Decide whether a floating-icon touch is a tap, a drag, or a long press (A023, A024). |
| `campaigns/CampaignWorkspace.kt` | 198 | A068 – the Posts, Select & Sender and Audience pages of the five-button bar, plus the |
| `campaigns/CarouselCampaigns.kt` | 100 | SIN-A03 (A090) – talks to the WhatsApp carousel campaign engine (jazapepmis campaign_api.php): list, send, schedule, pause, Meta approval. |
| `campaigns/CarouselCampaignsActivity.kt` | 180 | SIN-A03 (A090) – the 📲 Carousel campaigns screen (Posts page). |
| `engine/CatchUpReceiver.kt` | 20 | Wake the auto-reply catch-up when a deferred window (sleep, quiet, retry) ends (A023). |
| `crm/ChatImport.kt` | 104 | Understands the text file WhatsApp makes with "Export chat". |
| `engine/ChatOpener.kt` | 81 | Open one WhatsApp chat by name for the scans (A045). |
| `crm/ChatScan.kt` | 282 | "Scan unanswered chats": find customers nobody has replied to yet (A044). |
| `core/ChatStore.kt` | 559 | Keeps the short chat history the AI needs, the activity log, and (ver003) the list of |
| `engine/ClipPeek.kt` | 86 | A080 – reads text you copied in the last 2 minutes, for the SINNO reply button (answer the copied message). |
| `crm/ConfirmClear.kt` | 64 | Optional two-tap confirmation before removing a Waiting or Officer row. |
| `ai/CourseData.kt` | 168 | The AI's knowledge base about Sinnovate Institute (website svt.ac.tz). |
| `crm/CustomerButtons.kt` | 218 | Rules for the customer quick-action buttons (A070): the 8 buttons, the default sets for new and |
| `crm/CustomerButtonsActivity.kt` | 318 | The Customer buttons screen (A070), opened from Actions: the admin side of the customer quick-action |
| `crm/CustomerFlow.kt` | 442 | The customer side of the customer quick-action buttons (A070): what SINNOGRAM answers when a |
| `crm/CustomerSender.kt` | 201 | Sends a customer button (or the menu) from the Customer buttons screen to one chat or to a batch |
| `ai/DateMatch.kt` | 167 | Matches a date named in a customer's message to timetable / session entries. |
| `core/Exports.kt` | 103 | Saves files the user asked for (Waiting/answered list as CSV, settings backup) to the |
| `account/FeatureRequest.kt` | 228 | Sends "Suggest a feature" requests (A074) to the SINNOGRAM feature-requests receiver (a Google Apps Script |
| `account/FeatureRequestActivity.kt` | 563 | The "Suggest a feature" screen (A074), opened from ⚙ Settings → About → 💡 Suggest a feature. |
| `core/FirstRun.kt` | 69 | Tell a fresh install, a restored install and an upgrade apart on the first launch (A031). |
| `overlay/FloatButtons.kt` | 337 | Rules for the extra floating buttons (A073), shown next to the main floating button (MFB). |
| `overlay/FloatButtonsActivity.kt` | 336 | The "Floating buttons" settings screen (A073): the list of extra floating buttons and the editor for one. |
| `overlay/FloatButtonsOverlay.kt` | 284 | Draws the extra floating buttons (A073) as small overlay windows, and the small long-press menus |
| `overlay/FloatingBubble.kt` | 5379 | The floating SINNO-MSG icon (a system overlay) shown on top of other apps. |
| `engine/FollowUp.kt` | 69 | Makes SINNO answer every follow-up message from a customer, not just the last one. |
| `account/FullBackup.kt` | 400 | One "SINNOGRAM full backup" file with everything needed after a reinstall (A031). |
| `groups/GroupAddAfterReply.kt` | 399 | After a 1-to-1 reply is actually sent, queue a WhatsApp group check / invite (A026, A040). |
| `groups/GroupCheck.kt` | 897 | Walks through people who have written in, and adds them to a WhatsApp group |
| `groups/GroupFlow.kt` | 168 | Pure text rules for the "Check WhatsApp group" flow (no Android calls, easy to test). |
| `groups/GroupGuard.kt` | 138 | Robust WhatsApp group detection and the hard rule for when a group may be auto-replied (A026). |
| `groups/GroupInvitePolicy.kt` | 69 | One clear "check the default group after each reply, invite if not joined" policy (A040). |
| `groups/GroupList.kt` | 121 | The list of WhatsApp groups SINNO checks and invites to (A053) – pure logic. |
| `groups/GroupShareFormat.kt` | — | IN-186 – share text: `Group: <name>` then `<Name> — <number>` lines. |
| `groups/GroupReadParse.kt` | — | IN-186 – parse visible WhatsApp Group info rows into a name and members. |
| `groups/GroupReadSession.kt` | — | IN-186 – in-memory list for one WhatsApp group info visit. |
| `groups/GroupContacts.kt` | — | IN-186 – resolve a saved contact name to one phone number. |
| `groups/GroupMemberReader.kt` | — | IN-186 – read Group info through Accessibility, WhatsApp and WhatsApp Business only. |
| `groups/GroupReadActivity.kt` | — | IN-186 / IN-188 – WhatsApp group info: consent, read or type, review, share. |
| `groups/SvtLink.kt` | — | B12 – the address of SVT's "Add a WhatsApp group" with the checked list after the # sign (Send to SVT). |
| `groups/GroupInfoLinkActivity.kt` | — | B12 – answers sinnogram://group-info (SVT's button "Open SINNOGRAM"); only opens WhatsApp group info. |
| `sendlink/MessageLinkRules.kt` | — | B19 (SIN-A30) – which link, number and text are taken from sinnogram://send-message, and when a message counts as sent. |
| `sendlink/MessageBox.kt` | — | B19 – the messages that wait until Send is pressed, in a private file. |
| `sendlink/MessageSender.kt` | — | B19 – sends the one message through CustomerSender after Send is pressed, and looks whether it went. |
| `sendlink/MessageLinkActivity.kt` | — | B19 – the door for the link; it keeps and shows, it never sends. |
| `sendlink/MessageSendActivity.kt` | — | B19 – the screen Messages to send: number, whole text, Send. |
| `links/LinkRules.kt` | — | B13 (SIN-A20) – Link tools: rules for a link's name, the long link, the short link and its message. |
| `links/LinkServer.kt` | — | B13 – talks to the owner's own link server (`server/links/`, guide `docs/LINK_SERVER_SETUP.md`): save, list, delete. |
| `links/LinkToolActivity.kt` | — | B13 – the screens: Shorten a link, Make a page of links, the list, Share, Set up. |
| `ui/HelpTexts.kt` | 516 | Short plain-English explanations for Info mode (the shared 'i' control). |
| `overlay/HomeLaunch.kt` | 119 | Open SINNOGRAM's main screen from the floating icon, reliably (A024). |
| `core/ImageUtil.kt` | 121 | Prepares photos so the AI can look at them. |
| `crm/ImportActivity.kt` | 232 | Brings a WhatsApp "Export chat" into SINNO MESSENGER. |
| `crm/InboxLogic.kt` | 62 | A064 (redesign phase 1, step 2) – the Inbox: Waiting, Officer and Handled, from the records the app already keeps. |
| `crm/Leads.kt` | — | SIN-A01 (CRM – Leads list): leads from customer messages, status, weekly summary, follow-up task. |
| `crm/LeadSync.kt` | — | SIN-A01.05: Leads settings and the copy to the owner's private Google Sheet (tools/apps-script/LeadsSheet.gs). |
| `ui/InfoMode.kt` | 529 | Shared Info mode for the floating panel, the main screen and Settings (A025). |
| `update/InstallPrompts.kt` | 208 | SINNOGRAM's own in-app cards for installing an update (A030). |
| `update/InstallStatusReceiver.kt` | 18 | Receive PackageInstaller session status even if Settings is not in front (A027). |
| `groups/InviteDialog.kt` | 78 | Recognise WhatsApp's "Couldn't add +255… to 1 group. You can invite them privately to join." |
| `groups/InviteGuard.kt` | 60 | A055 – never send a WhatsApp group invitation to someone who is already in the group. |
| `groups/InviteModeUi.kt` | 108 | The two mutually exclusive toggles for "If the customer is not in the group" (A051): |
| `groups/InvitePreview.kt` | 58 | A055 – show exactly what an invitation will say before it goes out. |
| `groups/InviteRecovery.kt` | 55 | Pure rules for "adding the customer to the group failed -> make sure the invite goes out" (A051). |
| `review/IssueLog.kt` | 73 | A066 – "Needs attention" on Home and "Show old issues in history". |
| `engine/LastChat.kt` | 39 | Small pure rules for A041 (mirrored in tools/test_last_chat_quote.py). |
| `overlay/LockActionReceiver.kt` | 27 | Handles Pause / Resume / Sleep / Wake taps on the lock-screen notification. |
| `overlay/LockNotify.kt` | 136 | Lock-screen controls when the floating overlay cannot appear over the keyguard. |
| `overlay/LockPanelActivity.kt` | 181 | A small activity that can appear over the lock screen (setShowWhenLocked). |
| `core/LogDb.kt` | 104 | The activity log in a local SQLite database, queued for the Supabase backup (A045). |
| `core/LogSync.kt` | 175 | Back up the activity log to Supabase and bring it back after a reinstall (A045). |
| `ui/MainActivity.kt` | 173 | Launcher screen of SINNOGRAM (A022). |
| `engine/ManualReplyWatch.kt` | 72 | After a Waiting row is opened, watch the WhatsApp chat for a manual reply (A026). |
| `ui/NavShell.kt` | 107 | A063 (redesign phase 1, step 1) – the navigation shell: Home, Inbox and the raised ＋ Actions button. |
| `settings/NotifyPrompt.kt` | 248 | Ask once, in-app, when SINNOGRAM cannot post a notification (A028). |
| `core/Prefs.kt` | 1213 | Single place that stores and reads every user setting of SINNO MESSENGER. |
| `account/Profile.kt` | 126 | The officer's profile and the PIN lock, kept only on this phone. |
| `account/ProfileActivity.kt` | 335 | "Profile & security" screen, opened from the profile icon in the floating panel. |
| `ai/ProviderConnect.kt` | 163 | One-tap "Connect API" for the AI providers (A024). |
| `update/PullUpdate.kt` | 64 | Rules for the pull-down update panel (A072): how far the panel follows your finger, when a pull starts, |
| `ui/QuickActionTabs.kt` | 140 | A076 – which buttons the Actions tab's "Quick actions" sheet shows, in which order, and in which tab. |
| `ui/QuickActionsEditActivity.kt` | 197 | A076 – the editor opened from the ⚙ on the Actions tab's "Quick actions" sheet. |
| `ui/QuickGearPanels.kt` | 600 | The inline ⚙ settings panels under each Quick actions button and tab heading (A043). |
| `engine/QuietWindows.kt` | 114 | Quiet hours as one or more time windows (A053) – pure logic, no Android calls. |
| `engine/ReplyAssist.kt` | 190 | A080 – rules for the two extras on the "SINNO reply" action (the extra floating buttons whose action is |
| `engine/ReplyQueue.kt` | 77 | Persist auto-reply work across process death and APK updates (A023). |
| `review/ReplyReview.kt` | 412 | "Reply review (Claude)" (A060): Claude checks every reply SINNOGRAM sent, every hour, and writes a |
| `review/ReplyReviewLogic.kt` | 330 | The pure rules of "Reply review (Claude)" (A060), with no Android code, so they can be mirrored |
| `review/ReplyReviewUi.kt` | 238 | Screens of "Reply review (Claude)" (A060). |
| `engine/ReplyStatus.kt` | 195 | The compact title-bar badge that shows why SINNO is not auto-replying, or that it is on (A032). |
| `crm/SavedContact.kt` | 84 | A055 – tell whether a customer's number is saved in the phone's contacts, so invitations can go |
| `ai/ScreenshotTeaching.kt` | 232 | A078 (PR #5) – Settings → AI setup → Instructions for the AI → "Teach from a screenshot". |
| `ui/SearchActivity.kt` | 217 | 🔍 Search SINNOGRAM (A075), opened from the floating button's long-press menu or the box that appears |
| `ui/SearchIndex.kt` | 188 | What the 🔍 Search from the floating button (A075) can find, and how well each thing matches. |
| `ui/SearchNav.kt` | 153 | Takes you to a search result (A075) and shows the "‹ Back to results" chip. |
| `ui/SectionSave.kt` | 252 | A Save button that stays grey until that section's values change. |
| `settings/SettingsActivity.kt` | 1620 | Settings screen (opened with the gear icon). |
| `settings/SettingsQuery.kt` | 99 | Keyword search over Settings and the floating panel's main gear sheet (A019). |
| `settings/SettingsViews.kt` | 610 | The View / Sort / "Show only unattended" options of the Settings screens, and the |
| `settings/SetupScan.kt` | 330 | The "Check setup" self-scan: which things SINNOGRAM needs are missing or off (A033). |
| `settings/SetupScanUi.kt` | 301 | The "Finish setting up SINNOGRAM" reminder and the manual "Check setup" screen (A033). |
| `account/SignUpActivity.kt` | 387 | "Sign in / Sign up" screen for a SINNOGRAM account (A031). |
| `engine/SleepSchedule.kt` | 318 | Overnight silence so the WhatsApp account looks inactive. |
| `core/Stats.kt` | 66 | Small daily counters for "Daily stats" (replies sent, messages received, chats answered). |
| `review/StatusExplain.kt` | 145 | A054 – explain the Group check and Auto-reply status lines in plain words and say what to do. |
| `account/SupabaseAuth.kt` | 213 | Sign-up / sign-in against the SINNOVATE Supabase project with plain HttpURLConnection (A031). |
| `crm/SwipeRevealRow.kt` | 198 | Left-swipe on a Waiting or Officer row to reveal a red delete icon. |
| `settings/TabSettings.kt` | 107 | Maps each main-screen tab to the Settings sections its gear opens (A025). |
| `core/TextScale.kt` | 116 | One text size for every SINNOGRAM screen (A023). |
| `ai/Timetable.kt` | 201 | The ONLY source of session (class start) dates for the AI. |
| `ui/UiKit.kt` | 600 | Shared look and building blocks for the app's screens. |
| `crm/UnansweredActivity.kt` | 407 | Shows every chat whose customer is still waiting for a reply. |
| `update/UpdateCheck.kt` | 108 | Automatic "is there a newer SINNO MESSENGER?" check. |
| `update/UpdateInstallService.kt` | 37 | Keep the A027 install-progress notification visible in the background. |
| `update/UpdateInstalledReceiver.kt` | 18 | Notices when SINNOGRAM has just been replaced by a newer install (A025). |
| `update/UpdateProgress.kt` | 625 | A visible, shared install/update progress indicator (A025, A027). |
| `update/UpdatePullPanel.kt` | 278 | The update panel revealed by pulling down from the top of a main page (A072). It sits directly below the |
| `update/UpdatePullScrollView.kt` | 83 | A069 – pull down from the top to check for updates. A072 – the pull now stretches an update panel |
| `update/Updater.kt` | 177 | Lets SINNO MESSENGER update itself from the public GitHub releases repo. |
| `engine/WaAccessibilityService.kt` | 850 | Lets SINNO MESSENGER work on the WhatsApp chat that is open on screen. |
| `engine/WaListenerService.kt` | 1320 | The engine of SINNO MESSENGER - reads WhatsApp notifications and replies through them. |
| `engine/WaOpen.kt` | 73 | Opens a customer's chat in WhatsApp from SINNO MESSENGER. |
| `crm/WaitingScan.kt` | 171 | "Scan Waiting list" and "Reply to all now" on the Waiting tab (A045). |
| `review/MistakeAlerts.kt` | — | NTF-01 / NTF-02 (A082) – audible, vibrating heads-up alerts for material AI mistakes, with controls. |
| `review/MistakeAlertsActivity.kt` | — | NTF-01 / NTF-02 (A082) – the "Mistake alerts" settings screen. |
| `review/ActivityTrace.kt` | — | AUD-01 (A083) – the observable execution record behind every AI auto-reply. |
| `review/ActivityInspectorActivity.kt` | — | AUD-01 (A083) – the "AI Activity Inspector" screen. |
| `engine/AnswerFirst.kt` | — | AI-11 (A087) – answer the actual question first; menu only after the answer; pre-send "answer-first" check. |
| `ai/InstructionRegister.kt` | — | LRN-01 (A087) – central instruction register (INS-NNNN), migration, recording from every channel, Google Sheet sync (three-way merge), restore after reinstall. |
| `ai/InstructionSupervisor.kt` | — | LRN-05 (A087) – duplicate / conflict / outdated / recurring-mistake checks and Claude's review of the instructions. |
| `ai/InstructionRegisterActivity.kt` | — | LRN-01.12 / LRN-05 (A087) – the "Instruction register" screen. |
| `tools/apps-script/InstructionRegister.gs` | — | LRN-01 (A087) – Apps Script web app between the app / Cloud API bot and the register sheet + Drive evidence. |
| `integrations/whatsapp-cloud-bot/answer_first.php` | — | AI-11.07 / LRN-01.08 (A087) – the same answer-first rule and approved rules for the PHP Cloud API bot. |
