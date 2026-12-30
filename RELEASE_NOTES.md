B19 – A message from SVT: SINNOGRAM shows it, and sends it when you press Send (SIN-A30).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A30 (asked by Ismail on 29 Dec 2026, 23:11 EAT, by voice; his yes 23:12, step 5 of SINNOBOSS).

What is new:
- SVT can hand SINNOGRAM one message: a phone number and the words. The screen Messages to send shows the number, the name you saved for it and the whole text.
- Nothing goes by itself. You press Send; then SINNOGRAM opens that chat in WhatsApp, writes the words and presses Send there. One person at a time.
- Any app or web page can open such a link, so the screen says so. A link with a wrong number, no words or more than 1,500 characters is refused. Hidden signs are taken out: what you read is what goes.
- Afterwards it says Sent, Not sent or Not certain. A message leaves the list only when WhatsApp took it, or when you delete it.
- Phone locked, SINNO accessibility off, SINNOGRAM locked with your PIN, quiet hours, a call or other work in WhatsApp: it says so and the message waits.
- If two people on your phone have the same name, SINNOGRAM does not send, because it could open the wrong chat.
- It warns you when you already sent the same words to the same number.
- While a message waits, a row Messages to send stands under Tools in Chats and in the side menu.
- SVT needs its own button for this; until it has one, nothing changes for you.
- New tests tools/test_message_link_b19.py and tools/kotlin-checks/MessageLinkCheck.kt. No setting is new or renamed.

Package id and signing key are unchanged, so this installs over B18. The release file is SINNOGRAM_B19.apk (exactly one APK).

B18 – Photo reminder: unlock the phone, and the AI reads the customer's photo (SIN-A28).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A28 (asked by Ismail on 30 Dec 2026, 07:51 to 08:05 EAT, by voice; his yes 08:07 to the drawing SINNOGRAM_PHOTO_REMINDER_ver004).

What is new:
- When WhatsApp has not saved a customer's photo, SINNOGRAM rings: when the photo arrives, and then every hour until it is read. No photo, no sound. Photos that come within two minutes make one sound.
- Phone locked: two short beeps and a voice that asks you to unlock the phone (Kiswahili when the phone has that voice, otherwise English). Phone open: one deep sound.
- After you unlock, a bar gives you five seconds: Start now or Not now. Then SINNOGRAM opens the chat, saves the photo, reads it for the AI and brings you back. A touch or Stop ends it. The customer may see blue ticks.
- If the saved picture cannot be used, the opened photo is taken by screenshot. It is kept only in memory and is gone after the answer.
- The answer goes the usual way, with every rule and the check before sending. If WhatsApp gives no way to send it by itself, it waits on the Officer list.
- "View once" photos, videos and stickers are never opened. Nothing rings in Quiet hours, during Sleep or in a call.
- Settings › Photos › Photo reminder: on or off, the schedule (30 min, 1, 2 or 3 hours, or your own times, From and Until), the sounds, the voice, phone on silent, Try the sounds.
- It is on after the update. It needs SINNO accessibility.
- New tests tools/test_photo_reminder_b18.py and tools/kotlin-checks/PhotoReminderCheck.kt; new settings begin with pr_, nothing is renamed.

Package id and signing key are unchanged, so this installs over B16 and B17. The release file is SINNOGRAM_B18.apk (exactly one APK).
B17 – Search shows every sentence and goes to it; the state, usage and three dots of each AI key (SIN-A24, SIN-A25).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A24 (asked by Ismail on 29 Dec 2026, 18:58 EAT) and SIN-A25 (18:59 to 19:00 EAT), both by voice.

What is new:
- Search: under the name of each place stand all its sentences that have your word, with the word highlighted. Press a sentence and SINNOGRAM goes to that very line and lights it up. The same in the box Search settings, with Back to results.
- Search SINNOGRAM has a last row that looks for the word in every setting, also in the words on the buttons.
- AI setup: each AI says its state in plain words: Connected, Disconnected, Key refused or expired, Out of credit, Not tested yet, with the time of the last check.
- Three dots on each AI: State now, Usage, Edit the key, Copy the key, Disconnect. Edit and Copy ask for your fingerprint or PIN first. A copied key leaves the clipboard after one minute.
- Usage is what SINNOGRAM counted on this phone. The bill stands with the provider; a button opens its page.

Package id and signing key are unchanged, so this installs over B16. The release file is SINNOGRAM_B17.apk (exactly one APK).

B16 – A bar over WhatsApp while a group is read, and Saved links that opens and closes (SIN-A19.01, SIN-A22.01).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A22.01 (asked by Ismail on 29 Dec 2026, 18:33 EAT) and SIN-A19.01 (18:38 EAT), both by voice.

What is new:
- WhatsApp group info: a bar of SINNOGRAM stands at the bottom of WhatsApp. When you open a group it shows its name with ✓ Read it and ✕ Not this one. Nothing is read before ✓.
- After ✓ SINNOGRAM opens Group info by itself and counts the people while it reads; then Check the list brings you back. Stop ends it.
- It scrolls the list by itself and reads only the Group info screen: names from the chats list or an open chat no longer slip in.
- The list can go straight to the questionnaire of company registration, or be copied with one press. Send to SVT and Share another way are still there.
- The button Read the open Group info is gone: it could not see WhatsApp while SINNOGRAM was in front. The bar takes its place.
- Link tools has a button Saved links with the number of links you saved. Press it to open the list, press it again to close it.
- With nothing saved it says plainly: Empty. No link is saved yet.
- The button stands on every screen of the tool, so you find your links also while you write a new one, and in Set up.
- Each saved link keeps its buttons Share, Change and Delete. Nothing was removed and no setting was renamed.

Package id and signing key are unchanged, so this installs over B15. The release file is SINNOGRAM_B16.apk (exactly one APK).

B15 – Link tools: Saved, Edit and Copy, and your message stays (SIN-A22).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A22 (asked by Ismail on 29 Dec 2026, 15:19 to 15:23 EAT, by voice).

What is new:
- After Save the page says Saved, with Edit beside it, then Copy the new link and Share.
- Your message is no longer lost: each short link keeps its own message, and what you are writing stays on the phone until you save it or press Clear and start again.
- Your links stay in sight without internet, and only Delete takes one away. They live on your link server, so an update or a new installation of SINNOGRAM does not remove them; after a new installation enter the code in Set up. The message is kept on the server too (index.php version 2 must be uploaded for that).
- The keyboard closes after Save, so it no longer covers Share. A button Set up stands at the end of Link tools.
- The page Tools begins with Link tools and WhatsApp group info, above Apps. Before, they stood far down, under Messages. Nothing was removed.
- New test tools/test_link_saved_b15.py; three new settings (link_messages, link_rows, link_drafts), nothing is renamed.

Package id and signing key are unchanged, so this installs over B14. The release file is SINNOGRAM_B15.apk (exactly one APK).

B14 – The version on Home and at the end of Settings, and the side menu with Tools (SIN-A21).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A21 (asked by Ismail on 29 Dec 2026, 14:19 EAT, by voice: the version number in the heading of Home and at the end of Settings, and a side menu with Tools).

What is new:
- Home shows the version in its heading.
- Every settings screen ends with the version and the build number.
- The three lines ☰ stand at the top left of Home, Chats, Projects and Tools and open the side menu. Before, the side menu could be opened only from inside the profile menu.
- In the side menu Tools stand near the top: WhatsApp group info and Link tools. Everything else follows as before; nothing was removed.
- The page Tools has Link tools and WhatsApp group info too, under Messages.
- Link tools: the i button now explains every step of every screen. Set up lists its five steps, and Copy the code copies the code you typed, to paste in config.php (asked 29 Dec 2026, by voice).
- On a narrow phone, or with large words, the logo on Home gives its room to your name.
- New test tools/test_version_menu_b14.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over B13. The release file is SINNOGRAM_B14.apk (exactly one APK).

B13 – Link tools: a short name for any long link, and a page of links (SIN-A20).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A20 (asked by Ismail on 29 Dec 2026, 09:18 to 09:25 EAT, by voice: a service in SINNOGRAM that shortens any long link and gives it a name, with the link's name and the message chosen by the user, and a "link tree"; address link.svt.ac.tz).

What is new:
- The side menu, under Messages › Tools, and the Chats screen have a new line: Link tools.
- Shorten a link: paste any long link (a Google form, a web app, a video), type a name, write the message. You get a short link such as link.svt.ac.tz/kampuni. Whoever presses it lands on the long link.
- Make a page of links: one name opens a page with a title and up to 30 links, each with its own words.
- The message is yours: {link} marks where the short link goes. Share opens WhatsApp or any other app; Copy takes the short link alone.
- Your links are listed. Each one can be shared again, changed (the name stays, the long link behind it changes) or deleted.
- From any app: Share a link, choose "Shorten with SINNOGRAM", and the long link is already filled in.
- A name already in use is refused. Only web links (http, https) are kept.
- Set up, once: the address of your link server and its code. The code is kept with the other keys on this phone and is not part of a backup.
- The link server is your own: the files are in server/links/ (index.php, .htaccess, config.sample.php), guide in docs/LINK_SERVER_SETUP.md. Until it is on the web and the code is pasted, Link tools opens on Set up and saves nothing.
- New tests tools/test_link_tool_b13.py (it also runs the server with made-up links when php is installed); nothing is renamed.

Package id and signing key are unchanged, so this installs over B12. The release file is SINNOGRAM_B13.apk (exactly one APK).

B12 – WhatsApp group info: read a group and send it to SVT (SIN-A19).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A19 (AI Inbox rows 186 and 188: WhatsApp group info, approved by Ismail 29 Dec 2026, 00:33 to 00:37), and his words of 29 Dec 2026, 08:02 to 08:04: a button in SVT that opens SINNOGRAM, "Build that part in Sinnogram quickly. I don't want manual things."

What is new:
- The side menu has Messages, and under it Tools with WhatsApp group info. The Chats screen shows the same Tools group.
- Every visit starts with a consent screen: what will be read, and that the list stays on this phone until you send or share it.
- After you agree, open WhatsApp, open the group and tap its name. With Accessibility on, SINNOGRAM reads the group name and the member rows of Group info. You can always type the group and add members from contacts or by hand.
- You check the list, then press Send to SVT. SVT opens on "Add a WhatsApp group" with the name and the people filled in; nothing is saved there until you press Save. "Share another way" opens the Android share sheet as before.
- SVT's button "Open SINNOGRAM" opens this tool directly (link sinnogram://group-info). The link carries nothing and the consent screen still comes first.
- The list is kept in memory only for that visit. Tests: tools/test_in186_group_info.py.

Not yet proved on a phone: reading the members of a real group. WhatsApp shows only a name for some people; such a person comes without a number and you write it in.

B11 – SINNONOTE: notes and ideas, by project, and who does them (SIN-A18).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A18 (asked by Ismail on 28 Dec 2026, 11:26 to 11:49 EAT; drawing SINNONOTE_ver002 approved 11:53 EAT; developed by Claude).

What is new:
- Tools has a new line, SINNONOTE. Hold the floating button in any app and choose Write a note to start one at once.
- Type, speak, handwrite (kept as a picture, or read into words), add a photo, scan a page into words, or make a checklist you can tick.
- Every project is a notebook by itself, with Ideas, Improvements, Comments and Meetings. You can add your own notebooks and sections. A note without a project waits on the front page.
- Choose who should do it: Claude, Grok, ChatGPT, yourself, or a developer you add. Send asks for your fingerprint or PIN and saves the words as a new thread in the Minutes of that project's sheet, with that name as the next one to act. The answer comes back to the note.
- Tidy up: your connected AI puts a rough note in order (what, why, done when). You use it or keep yours.
- Search finds any word, project, section or person. Notes can be shared and deleted.
- Notes stay on this phone until you press Send, and are in the full backup. Pictures are never sent. An AI starts when it next reads the sheet, not at once.
- Sending needs the one-time Google sign-in of B08 (docs/SIGN_IN_SETUP.md). Without it, notes work and can be shared.
- Not in this version: tables, recording a meeting, working on one note together, templates.
- New tests tools/test_sinnonote_b11.py and tools/kotlin-checks/NoteRulesCheck.kt; nothing is renamed.

Package id and signing key are unchanged, so this installs over B10. The release file is SINNOGRAM_B11.apk (exactly one APK).

B10 – Message log: read a message after it was deleted (SIN-A15).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A15 (asked by Ismail on 28 Dec 2026, 09:19 EAT; drawing SINNOGRAM_NEEDS_YOU_DESIGN_ver002, screens 2 and 4, approved 09:35 EAT; developed by Claude). Needs you and scheduled replies, from the same drawing, come in later versions.

What is new:
- Tools has a new line, Message log. Every WhatsApp message that arrives from now on is kept in full, in one-to-one chats and in groups.
- When somebody deletes a message, its words stay in the log with "Deleted" and the time SINNOGRAM saw it. "Deleted" shows only those.
- Search finds any word, name or date.
- The log opens with your fingerprint or the phone's PIN, and asks again after a minute away. You can switch that off.
- Messages are kept for 90 days; choose 30 days or 1 year instead. They stay on this phone: the log is not uploaded and the AI does not read it.
- It cannot catch messages that arrive while the phone or SINNOGRAM is off, in muted or archived chats, or in the chat that is open on the screen. Of a deleted photo or voice note it knows only that it was sent.
- Replies, groups and the activity log work as before. New test tools/test_message_log_b10.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over B09. The release file is SINNOGRAM_B10.apk (exactly one APK).

B09 – The floating button rests lower (SIN-A14).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A14 (drawing SVT_SERVICE_FLOW_B_ver001, screen 10, point C, approved by Ismail on 27 Dec 2026, 14:33 EAT; his yes to build it 20:01 EAT; developed by Claude).

What is new:
- The floating button no longer rests on the top strip of the app underneath, so it does not cover the bell or your profile picture, for example in the SVT app.
- If it stands there now, it moves down by itself after the update. If you drop it at the top, it settles just below. Anywhere lower, it stays where you put it.
- Tap, hold, dragging and drag-to-close are unchanged.
- tools/test_bubble_tap.py covers the new rule; nothing is renamed.

Package id and signing key are unchanged, so this installs over B08. The release file is SINNOGRAM_B09.apk (exactly one APK).

B08 – Approve from SINNOGRAM with Google sign-in (SIN-A13).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A13 (asked by Ismail on 27 Dec 2026, 18:18 EAT; drawing SINNOGRAM_READALOUD_APPROVE_ver001 approved 19:41 EAT; Google sign-in chosen 19:56 EAT; developed by Claude).

What is new:
- A project thread that needs you now offers "Sign in with Google" instead of only "Open source sheet". Sign in once with the Google account that owns the sheets.
- After that, Approve, Accept, Reject, Write an answer and New thread work from the phone. Each one first asks for your fingerprint or phone PIN, then saves in the sheet as before (the same minutes and the same decision cells).
- Safety: the sheet script asks Google whether each sign-in is genuine, made for SINNOGRAM, not expired, and the owner's verified address. The connection code alone still only reads. The sign-in is kept in memory only (about one hour) and is renewed quietly. A phone without a screen lock cannot approve.
- "Open source sheet instead" stays available.
- One-time setup is needed before the button appears: two sign-in clients in Google Cloud, then the updated sheet script deployed as a new version. The steps are in docs/SIGN_IN_SETUP.md. Until then the screen is as in B07.
- New test tools/test_owner_signin_b08.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over B07. The release file is SINNOGRAM_B08.apk (exactly one APK).

B07 – Read aloud from the floating button (SIN-A12).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: SIN-A12 (asked by Ismail on 27 Dec 2026, 18:18 EAT; drawing SINNOGRAM_READALOUD_APPROVE_ver001 approved 19:41 EAT; developed by Claude). SIN-A13 (approve from SINNOGRAM) comes in a later version.

What is new:
- Hold the floating button: two new lines in the menu – "Read the whole screen" and "Read a part of the screen".
- Whole screen: SINNOGRAM reads the text on the screen in front, in any app, top to bottom. Buttons, tabs and menus are skipped, so you hear the content.
- A part: the screen dims; drag the box (by its corners or its middle) over what you want read and tap "Read this part", or tap one message to read only that one.
- While it reads: the piece being read is marked on the screen with an amber frame. The bar at the bottom has back, pause / go on, next, speed (0.75×, 1.0×, 1.25×, 1.5×) and stop, plus "Reply to this" (in WhatsApp: opens Smart Reply Studio for that chat), Copy and Share (the piece being read).
- Swahili text is read with a Swahili voice when the phone has one; otherwise with the phone's normal voice (the bar says which).
- Works offline: the text is read on the phone and is not saved or sent. It needs SINNO accessibility on. A screen that is only a picture (a photo or a scanned page) has no text to read.
- New test tools/test_readaloud_b07.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over B06. The release file is SINNOGRAM_B07.apk (exactly one APK).

B06 – Group knowledge and Group replies are two features (SIN-A11, SIN-A10).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Tools has a new part, Groups, with three separate things: Group knowledge, Group replies and Group check. Turning one on never turns on another.
- Group knowledge reads and backs up the groups you tick. It never sends anything. You can search the messages and add older ones from WhatsApp's Export chat.
- What was learned: the AI finds useful questions and answers in those groups. It uses one with customers only after you tap Use it. Names and phone numbers are taken out.
- Group replies has its own switch, and for each group Off, Ask me or By itself. This replaces the old switch Require my approval for group replies.
- Both features are off after this update, also if Reply in group chats was on before. A group that you allowed earlier still says By itself.
- When something is off, SINNOGRAM switches it on where Android allows it and tells you: watching WhatsApp, and a group that is muted. Notification access, Accessibility, battery saving and signing in only you can switch on; a notification opens the right page.
- Replies to customers in their own chats work as before.

Package id and signing key are unchanged, so this installs over B05. The release file is SINNOGRAM_B06.apk.

B05 – Refresh at the top, your own ticks, and a clear Connected (SIN-A08.07).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Refresh is now at the top of Projects, of each project, of the Bell and of the project chats. Beside it you read when the sheets were last read.
- Your own unfinished assignments show in the Bell. In the Bell and in Progress each has a button, I finished this: it ticks the assignment in the Project Checklist sheet with today's date. It works only on your own rows and cannot take a tick away.
- That button needs the new version of your connection script. Until then it says Open the checklist and opens the sheet.
- Connection: a saved code now shows as dots, with Connected and a Disconnect button. The code itself is never shown.
- The reply engine and customer messages work as before.

Package id and signing key are unchanged, so this installs over B04. The release file is SINNOGRAM_B05.apk.

B04 – The progress of each project (SIN-A08.06).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Projects: open a project and Progress comes first. Every milestone shows its assignments, with a green tick for each finished one.
- A Gantt chart stands beside the checklist: a bar for the days of each assignment, and a red line for today.
- Buttons: Everything, Ongoing, Not finished. A second row chooses who does the work: Everyone, Claude, Grok, Gemini or You.
- The list of projects shows how much of each project is finished.
- It reads the Project Checklist tab of your master sheet, where everyone ticks his own work. Your own connection script needs its new version once.
- Minutes, Direction, Concerns and Closed are as before, and so are the reply engine and customer messages.

Package id and signing key are unchanged, so this installs over B03. The release file is SINNOGRAM_B04.apk.

B03 – The agreed SINNOGRAM design, without the ball (SIN-A07.03).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- SINNOGRAM has its own agreed design again. The turning ball is gone from it; it belongs to the SVT app. Quick actions is a plain blue round button with a plus.
- The top bar is muted navy on a warm page. Settings, Text size, Top bar gives three more: Warm white, Pale blue and Dark green-blue.
- Home: a blue card with your name and three numbers, what needs attention, your four inbox lists, your projects and your results.
- The words under the name say if Auto-reply is on. Tap them to change it.
- Search is now a button at the top. The Bell shows a red dot when something needs you.
- Train AI, Posts, Audience, Images and the SVT app are in Tools.
- The reply engine and customer messages work as before.

Package id and signing key are unchanged, so this installs over B02. The release file is SINNOGRAM_B03.apk.

B02 – A low, calm top bar and a round button that turns like a globe (SIN-A07.02).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- The blue at the top is now low and dark, and easier on the eyes.
- Settings, Text size, Top bar: choose Low dark blue, White with a thin blue line, or Soft grey-blue.
- White clouds and soft shadows drift round the round button, so it turns like a globe. It stands still when the phone saves battery.
- The bottom keys are raised, 3D keys. The place you are in is a bright blue key with a bar under its name. The bar is lighter, also in the dark.
- Home is calmer: quiet white tiles instead of blocks of colour, and nothing that is already in the bottom bar. Auto-reply is set in Settings; the small face at the top shows it and opens it. Home speaks of it only when there is a problem.
- Pulling down for Check for update now sticks at first. It opens only when you insist.
- After an update is installed, its words and its notification go away at once.
- Check for update finds this version on every phone, also on A100 and older.
- The reply engine and customer messages work as before.

B01 – Version names roll from A099 to B01.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- After A099 the version name is B01, then B02, and so on up to B99, then C01. A100 stays a readable older name.
- Check for update reads B01 as newer than A099 and A100. Android's versionCode is 1000, so B01 installs over A099 or A100.
- The reply engine, customer messages, package id and signing key work as before.

Package id and signing key are unchanged, so this installs over A099 or A100. The release file is SINNOGRAM_B01.apk.

A100 – Polished look and the SVT app (SIN-A07, SIN-A08).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Home shows three numbers at the top: Reply, Officer and Minutes. Tap a number to open its list.
- Apps: the SVT app opens from Home and from Tools. It opens in your phone's own browser tab, and you sign in there.
- Every project has its own colour, and says "2 need you" in plain words.
- The Bell has the button Open source sheet on what waits for your decision, because decisions are written in the Google Sheet for now.
- Chats: Draft reply is now the main button, and the words no longer touch the edges of the buttons.
- The bottom bar, the reply engine and customer messages work as before.

Package id and signing key are unchanged, so this installs over A099. The release file is SINNOGRAM_A100.apk.

A099 – New look, Projects and the Bell (SIN-A08, SIN-A07).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- A new look in the style of the SVT app, in light and dark. It follows your phone, or choose it in Settings › Text size, on every supported Android version.
- Five places at the bottom: Home, Chats, the round Quick actions button, Projects and Tools. Posts, Audience, Train AI and Images are now in Tools and on Home.
- Projects: every project with its own minutes, direction and concerns, read live from its own Google Sheet. SINNOGRAM keeps no copy of the sheets.
- Threads: the numbered minutes of each task. For now you read them here and record your decision in the project's own Google Sheet, which opens from the thread. Approve, Write an answer and Reject stay off until the app can confirm it is really you signed in to Google.
- The Bell rings only for what needs you: approve, decide, accept finished work, or work that is blocked or late.
- Chats has three categories: Customers (Waiting, Officer, Handled and Leads, as before), Projects and General. Projects and General show the same threads as the Projects place.
- The made-up sample minutes are gone. Until you paste your connection code, Projects says that the sheets are not connected.
- The reply engine and customer messages work as before.

Package id and signing key are unchanged, so this installs over A098. The release file is SINNOGRAM_A099.apk.

A098 – Voice language choice, reply option arrows, Reply stays on the chat, and your minutes inbox.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Voice typing has a language choice: Swahili, English, or Automatic. It starts on Automatic, and the choice is shown as "Voice: Automatic ▾" next to the Studio microphone and under Speak to text in Suggest a feature.
- In Smart Reply Studio, < and > buttons beside the "Recommended" dropdown move back and forth through the reply options.
- Reply no longer leaves the open WhatsApp chat and comes back. It stays on the chat and opens the reply.
- New "Minutes inbox" screen for your AI Inbox minutes, opened from Home, the ☰ menu, Search, or a notification. Threads waiting for you are highlighted. You can reply by adding a new minute, and close a thread as Approved or Rejected.
- The minutes inbox uses fictional sample threads for now. The live connection to the AI Inbox sheet is switched off until it is set up.

Package id and signing key are unchanged, so this installs over A097. The release file is SINNOGRAM_A098.apk.

A097 – Business registration intake in the ☰ menu.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- The ☰ menu at the top left now has its own item, "🏢 Business registration intake (preview)", just below Knowledge / courses. It opens the same preview screen as Settings › AI jobs.
- The intake stays preview only, with fictional data. It is not connected to live WhatsApp chats, and the handoff to the SVT ERP stays off.

Package id and signing key are unchanged, so this installs over A096. The release file is SINNOGRAM_A097.apk.

A096 – AI polish icon on the text you write, and Smart Reply Studio polish fixes.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- A small AI sparkle icon at the right end of the text fields you write in. Tap it to polish that field's text into clear wording, keeping the meaning and the language (English or Kiswahili). Long-press it to undo.
- The icon is on the Ask AI, Edit, Comment and Send to development dialogs, the AI rule boxes, Train AI / Knowledge Center inputs, image title, tags and prompt boxes, the intake answer boxes, settings notes, and the Smart Reply Studio boxes. It is left off passwords, keys, PINs, number, phone and time fields, search boxes, links, emails and IDs.
- Smart Reply Studio polish: Insert only and Send now put the polished text back into WhatsApp. They now check WhatsApp after the Studio closes, and tell you if a tap cannot be applied.
- Smart Reply Studio: a new Copy button under Restore original copies the draft, including your edits.

Package id and signing key are unchanged, so this installs over A095. The release file is SINNOGRAM_A096.apk.

A095 – Business Registration Intake (SIN-ASG-A06-001), Phase 1 preview.

- Open Settings → AI jobs → Business registration intake (preview), or search for Business registration intake.
- Approved English and Kiswahili question bank, adaptive interview, confirmed summary, and mock case handoff.
- Corrected negative-answer routing and case resubmission transitions. Independent source-level review passed; handset verification remains pending.
- Fictional test data only. Do not enter real IDs, ownership details or client documents. Live WhatsApp sends and SVT ERP handoff are disabled in this preview.
- Existing WhatsApp messaging flows are unchanged. The package ID and signing configuration remain unchanged. The APK is SINNOGRAM_A095.apk.

A094 – SIN-A06: command options and Archive on a reply-review "Material mistake".

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A06, SIN-A06.01–SIN-A06.03 (asked by Ismail on 21 Dec 2026 with a screenshot of a Material mistake sheet; developed by Claude).

What is new:
- SIN-A06.01: a ⋮ menu beside the title (the whole finding) and beside each part – Customer wrote, SINNOGRAM replied, Why it is wrong, Better reply, Suggested instruction line. Options: Copy · Edit (Better reply and instruction line; your edited text is kept and used by the other options) · Comment (dated notes shown on the sheet) · Ask AI (ask a question about the mistake; the answer can be copied or sent to the Instructions Centre) · Send to Instructions Centre (a proposal in Train AI → Your Proposals; it gets its permanent number INS-NNNN when you accept it there) · Send to development (a row in the "11 Feature requests" sheet with the finding) · Send to chat (opens the customer's WhatsApp chat with the text typed in; you press Send yourself) · Share.
- SIN-A06.02: Archive at the bottom of the sheet (and beside each finding in the 🔔 list). An archived finding leaves the open list and the 🔔 count but is kept; 🔔 → "Archived (N)" lists them, with Unarchive.
- SIN-A06.03: a History at the bottom of the sheet lists what was done (edited, commented, sent where, archived).
- Nothing is sent to a customer automatically. Dismiss, Open WhatsApp chat and Copy better reply work as before.
- New test tools/test_finding_actions_a094.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A093. The release file is SINNOGRAM_A094.apk (exactly one APK).

A093 – SIN-A05: Smart Reply Studio drafts from your tip or rough idea, typed, spoken, scanned or handwritten.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A05, SIN-A05.01–SIN-A05.04 (asked by Ismail on 21 Dec 2026 with a screenshot: the tip "toa maelezo kuhusu kozi ya tax return" was ignored; developed by Claude).

What is new:
- SIN-A05.01: the box at the top of Smart Reply Studio (Reply tab) is now "💡 Tip / idea for the AI". What you write there is WHAT the reply must say, not only its style. Before, it was treated as style only, so a tip like "explain the tax return course" was ignored.
- SIN-A05.02: ✨ Draft (or Done on the keyboard) writes the reply from your idea, in the customer's language, with facts (course names, fees, dates, links) only from the svt.ac.tz knowledge and live course records; anything not known is left for an officer to confirm. With text typed in the message box, a tip makes a new reply that replaces it; without a tip, the box is polished as before. A tip also works in a chat where no customer message is visible.
- SIN-A05.03: input buttons under the tip: 🎤 speak (voice to text), 📷 scan a page with the camera (printed or handwritten), ✍ write with your finger (handwriting to text), 🖼 pick a picture. The words go into the tip box and the reply is drafted at once. Pictures are only read by your connected AI and are not kept.
- SIN-A05.04: the tone list (Recommended, Polite, …), Regenerate, Restore original, Insert only and Send work as before; nothing is sent without your tap.
- New test tools/test_idea_draft_a093.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A092. The release file is SINNOGRAM_A093.apk (exactly one APK).

A092 – Cloud API bot coexistence: unfinished registration forms expire after 20 minutes, PEPMIS / MENU / RESET leave a form, and the backup-mode switch is clearer.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: split the shared WhatsApp number cleanly so SINNOGRAM and the Cloud API PHP bot (bot.sinnovateinstitute.ac.tz) stop stepping on each other (asked through PEPMIS on 20 Dec 2026). No tracker ID was given for this request.

What is new:
- Registration forms: an unfinished registration form now expires after 20 minutes (it was 24 hours), so an abandoned form no longer traps later messages with "That email does not look right". The payment form inside WhatsApp already expired after 30 minutes and is unchanged.
- Leaving a form: while a registration or payment form is active, RESET now stops it (like CANCEL / STOP / ACHA / SITISHA), and 0 / MENU / MENYU clear it and show the main menu (registration did not accept these before). PEPMIS (alone or followed by more words) clears the form and SINNOGRAM does not answer, so the Cloud API bot can take that message.
- Backup mode: Settings › Backup mode (Cloud API bot) has the switch "Cloud API bot active (backup mode)" with a short explanation. It is the same saved switch as before ("Cloud API bot is active on this number", off by default), so nothing changes until you turn it on. When it is on, SINNOGRAM sends no automatic replies and no customer menus or forms; incoming messages are still logged, leads are still tracked, and Smart Reply Studio still works when you use it yourself.
- New test tools/test_cloud_bot_coexistence_a092.py.

Package id and signing key are unchanged, so this installs over A091. The release file is SINNOGRAM_A092.apk (exactly one APK).

A091 – Train AI (Knowledge Center) and Images: two new bottom-bar tabs, also inside Smart Reply Studio, with cloud suggestions, screenshot teaching, and an AI image studio (Gemini and OpenAI).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: Train AI / Knowledge Center tab, Images tab, Smart Reply Studio tabs, multi-provider image generation and cross-AI editing (asked by Ismail on 20 Dec 2026). No tracker ID was given for this request.

What is new:
- Bottom bar: two new tabs after Audience, 🧠 Train AI and 🖼 Images. The 7-button bar scrolls sideways on narrow screens. Existing tabs and their saved names are unchanged.
- Smart Reply Studio (the reply dialog over WhatsApp) now has three tabs at the top: Reply (unchanged), Train AI and Images. Both use the same screens as the bottom-bar tabs.
- Train AI (Knowledge Center), split in two:
  - Upper part, Cloud suggestions: suggestions from Reply review (daily reports and findings), the Instruction supervisor, draft rules in the Instruction register, and the "✨ Suggest improvements" button. Each one has "Send to proposals ↓" and "Dismiss".
  - "📷 Screenshot & teach" captures the screen through SINNO accessibility (Android 11+, the overlay and dialog step aside for the capture), or "🖼 Gallery" picks a picture. Circle or mark the area, add a note, Analyze; the marked picture is saved in Images (Source) and the suggested rule goes to your proposals.
  - Lower part, Your proposals: edit each proposal, then Accept, Save edit or Reject. Accepting adds the rule to Instructions for the AI through the existing save, so the Instruction register, the Google Sheet and the Cloud API bot stay in sync. Nothing is added without your tap. Accepted rules are listed with their INS-NNNN ID and a Retire button.
  - Proposals are kept in a new file knowledge_center_proposals.json. No setting is renamed.
- Images: a library in a new folder image_library/ with All · Source / Teaching · Generated · For Replies filters, saved prompt ideas, a thumbnail grid and a preview with Mark for Replies, Edit with AI, Share to WhatsApp and Delete.
  - AI Image Studio: generate with Gemini (gemini-2.5-flash-image, default) or OpenAI (gpt-image-1), "✨ Polish prompt" with your configured AI, Generate now or Save for later.
  - Edit with AI: edit any saved image with Gemini or OpenAI (the other provider is preselected); the edited image is saved as a new image linked to the original.
  - Add image from the gallery or by capturing the screen.
- New gallery picker screen ImagePickActivity (works from the app and from the floating panel).
- New test tools/test_knowledge_center_images.py.

Package id and signing key are unchanged, so this installs over A090. The release file is SINNOGRAM_A091.apk (exactly one APK).

A090 – SIN-A03: WhatsApp swipe-card (carousel) campaigns – send, schedule and pause from SINNOGRAM.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A03, SIN-A03.01–SIN-A03.04 (asked by Ismail on 18 Dec 2026: the CRDB-style carousel message for JAZAPEPMIS and svt.ac.tz, with a user option in SINNOGRAM; developed by Claude). Historical IDs: SIN177, SIN177.1–.4 and the working ID SIN-174 (renumbered 18 Dec 2026 to the agreed XXX-A01 format).

What is new:
- SIN-A03.01: Posts page → "📲 Carousel campaigns" opens a new screen listing every WhatsApp carousel campaign from the campaign engine on the JAZAPEPMIS licence server: Meta approval (APPROVED / PENDING / REJECTED), status, audience, time, sent · failed · queued · clicks.
- SIN-A03.02: per campaign: Send now, Schedule (date and time, East Africa Time), Automatic ON (event campaigns), Pause, Send to Meta for approval – each asks first. "Check approvals & send queue" runs the engine once.
- SIN-A03.03: ⚙ on that screen: campaign server address (default https://jazapepmis.svt.ac.tz) and the campaign key (kept in the secure settings file, never in backups). "Design a new campaign" opens svt.ac.tz › Admin › WhatsApp.
- SIN-A03.04: messages go from the WhatsApp Cloud API number, only to people who opted in (JAZAPEPMIS ⚙ › WhatsApp updates, svt.ac.tz profile). The notification auto-reply engine and the CRM Leads list are not changed.
- New settings cc_engine_url (default the engine address) and key_campaign_api (empty). Nothing is renamed; nothing else changes after the update.
- New test tools/test_carousel_campaigns_a090.py.

Package id and signing key are unchanged, so this installs over A089. The release file is SINNOGRAM_A090.apk (exactly one APK).

A089 – SIN-A01: CRM – a Leads list in the Inbox (people who wrote in about a course or a tax topic, follow-ups you send yourself, a private Google Sheet copy). SIN-A04: the code is organised by feature.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-A01, SIN-A01.01–SIN-A01.06 and SIN-A04 (asked by Ismail on 18 Dec 2026; developed by Claude). Historical IDs: SIN-175, SIN-175.01–.06, SIN-176 (renumbered 18 Dec 2026 to the agreed XXX-A01 format). Recorded in "SINNOGRAM – Full History & Roadmap" → 4 Requirements.

What is new:
- SIN-A01.01: when a customer writes in a 1-to-1 chat about a course, a fee, registration, payment, PAYE, IDRAS, VAT, tax returns, income or withholding tax, Excel, audit or accounting (English or Swahili), SINNOGRAM keeps them as a lead: name, number, their first words, their latest words, the topics and the dates. Group chats are never captured. ID numbers typed during registration stay masked.
- SIN-A01.02: Inbox → Leads, after Waiting · Officer · Handled. Each lead shows its status (New, Contacted, Enrolled, Lost), what they asked in their own words and when. Open chat, Remove, and status buttons under each lead. Search (🔍) finds "Leads".
- SIN-A01.03: Draft follow-up – the AI writes one short personal message from the lead's own words (no menu, no invented fees or dates); WhatsApp opens with the message typed in and you tap send yourself. Nothing is sent automatically. The lead becomes Contacted.
- SIN-A01.04: the top of the Leads list shows this week's new leads and the most asked-about topics.
- SIN-A01.05: optional copy to your private Google Sheet: make the web app from tools/apps-script/LeadsSheet.gs in your own Google account (keep the Sheet unshared), then Inbox → Leads → ⚙ → paste the link and the secret. Off until set; the list on the phone works without it.
- SIN-A01.06: tools/test_crm_leads_sin175.py (English + Swahili topic cases, weekly summary, capture only 1-to-1, follow-up never sent automatically, Sheet off until set). Leads are kept in a new file crm_leads.json (and crm_leads_sync.json for the settings); nothing existing is renamed.
- SIN-A04: the 128 source files are grouped into 12 feature folders (core, engine, ai, review, crm, campaigns, groups, overlay, ui, settings, account, update). No change to what the app does.

Package id and signing key are unchanged, so this installs over A088. The release file is SINNOGRAM_A089.apk (exactly one APK).

A088 – SIN-173: answer the customer's question only – no menu before, instead of or after the answer, and no "Hello! How can we help you?" opener. SIN-173 replaces AI-11.03 (and the "menu after the answer" part of AI-11.02).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: SIN-173, SIN-173.01–SIN-173.06 (approved by Ismail on 17 Dec 2026). Supersedes AI-11.03 (A087: first contact got the AI answer with the menu added under it) and the "menu only after the answer" supplement of AI-11.02.

What is new:
- SIN-173.01: a specific question (duration, fee, dates, content, payment … in English or Swahili) is answered directly. Example from 17 Dec: a customer forwarded the Facebook post "Sinnovate Institute – Become an Expert in TRA Tax Returns & IDRAS…" and asked "What is the course duration for TRA Tax Returns?" – the reply is now the duration answer only (5 days, Monday–Friday, 18:00–20:30 EAT on Zoom …), with no menu and no greeting.
- SIN-173.02: the numbered customer-button menu is sent only to a bare greeting ("Hi", "Habari", "Mambo"), an unclear message, or an explicit request (MENU, 0, ORODHA, MENYU …) – also on a new customer's first message. It is never added after an answer. "0" or "menu" now brings the menu at any time, not only right after a list.
- SIN-173.03: new setting (Settings → Customer buttons, under "Send the menu to a new customer's first message"): "After an answer, add one line: Reply 0 for the menu" (Swahili: "Jibu 0 kupata menyu."). Off by default, so nothing changes until you switch it on.
- SIN-173.04: when the customer has already asked something, the reply does not open with "Hello! How can we help you?" or a similar greeting.
- SIN-173.05: before sending, SINNOGRAM removes a menu that the AI added after its answer, and a greeting opener, then the pre-send check (AI-11.05) runs on the answer only; it now also flags "menu added after the answer" and "greeting opener". Reply review (question_coverage) flags a menu sent instead of / after an answer.
- Also in SIN-173: old chatbot menus, greetings, "Reply 0" lines and bare links in the chat are no longer given to the AI as conversation, and the customer's real questions are listed for the AI; when there are several questions, each one is answered (quoting the customer's message when it is not the latest stays as before, SIN-018).
- The same rules are in the WhatsApp Cloud API bot module integrations/whatsapp-cloud-bot/answer_first.php (repository only – not deployed to the bot server).
- SIN-173.06: regression test tools/test_sin173_answer_only_a088.py with this exact conversation, Swahili cases, greeting-only cases (the menu still shows), several questions and an old bot menu above the real question; the PHP module gives the same results.
- New setting cb_menu_hint (default off). Nothing is renamed; nothing else changes after the update.

Package id and signing key are unchanged, so this installs over A087. The release file is SINNOGRAM_A088.apk (exactly one APK).

A087 – SIN-CR-20261216-001: answer the question first, one central AI instruction register (Google Sheets), Claude supervision of the instructions.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: DOC-01.01–DOC-01.07, AI-11.01–AI-11.08, LRN-01.01–LRN-01.12, LRN-05.01–LRN-05.09, DOC-02.01–DOC-02.07 (change request SIN-CR-20261216-001, Master Implementation Tracker).

What is new:
- AI-11 Answer first: every AI (replier, pre-send reviewer, post-send review) now has an ANSWER-FIRST rule: answer the customer's actual question in the first sentence; a menu, list of options or link may only follow the answer.
- AI-11.03/.04: with "Send the menu automatically" on, a new customer whose first message is a real question (English or Swahili) gets the AI's answer with the menu added under it. A greeting on its own ("Hi", "Habari", "Mambo") still gets the menu at once, as before.
- AI-11.05: the pre-send check has a new fixed check "answer-first": a reply that is only a menu when the customer asked a question is corrected or held, never sent.
- AI-11.07: the same rule, same word lists and the approved instructions for the WhatsApp Cloud API bot (integrations/whatsapp-cloud-bot/answer_first.php; to be added to the bot server).
- LRN-01 Instruction register: Settings → AI jobs → "Instruction register". Every instruction line gets a permanent ID (INS-0001 …), source, status, version and dates. Existing instructions are migrated on first start (nothing in them changes). Settings, Teach from a screenshot, AI rule and Reply-review suggestions all record into the register.
- LRN-01: the register is mirrored to the Google Sheet "SINNOGRAM — LRN-01 — AI Instruction Register" every 30 minutes (Apps Script web app tools/apps-script/InstructionRegister.gs). Teaching screenshots are saved in Google Drive and linked to their rule. Rules you approve in the sheet are added; rules you retire in the sheet are removed; draft rows are never activated. After a reinstall the approved rules come back from the sheet.
- LRN-05 Supervision: once a day (and on demand) the approved rules are checked for duplicates, conflicts, past dates, fees that are not in the live course records, rules not reviewed for 180 days, and mistakes that keep coming back in Reply review (3+ in 14 days); then Claude reviews the register and recommends improvements. Findings (SUP-…) are shown in the app and written to the Supervision tab. A recommendation is never applied by itself: copy it, or send it to the sheet as a draft.
- DOC-01: permanent numbering standard (docs/numbering-standard.md) and a build check of reference IDs (tools/test_reference_ids_a087.py).
- DOC-02: Master Sheets Directory and one Google Sheet per application, module and report in the Project Management Centre.
- Unchanged: the hourly Reply review and daily report, the pre-send gate modes, customer buttons, payments, all settings and data.
- To switch on the sheet sync: deploy the Apps Script and add the GitHub secrets SINNOGRAM_INSTRUCTION_URL and SINNOGRAM_INSTRUCTION_TOKEN (or paste the link in the Instruction register screen). Until then the register works on the phone only.
- New tests tools/test_answer_first_a087.py, tools/test_instruction_register_a087.py, tools/test_reference_ids_a087.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A086. The release file is SINNOGRAM_A087.apk (exactly one APK).

A086 – Replies are checked BEFORE they are sent (AI-09 pre-send quality gate).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: AI-09 pre-send review (Master Implementation Tracker, Revision 0.2). Example it prevents: 16 Dec 10:05, a wrong course name and extra agenda items sent to +255 656 387 570.

What is new:
- Settings → AI jobs → "Check replies before sending (AI-09)": Off, Basic (fixed checks only), Smart (recommended; the default when Claude is connected), Strict (also fixes minor issues), Human approval (every reply waits for you).
- Fixed checks on every draft: each TSh amount must be a fee in the live svt.ac.tz course records, each "Course N" must exist, and no class / Zoom link is ever handed out by the AI.
- Independent review before sending: the same Claude reviewer as Reply review, with the same instructions and live knowledge the AI had, judges the draft. Correct = sent. Wrong but fixable = the corrected reply is sent after a second check (at most 2 rounds). Still wrong = HELD: not sent, put on the Officer list with the suggested reply, and the mistake alert rings.
- Fail-closed: if the reviewer cannot be reached, the reply is held, never sent unchecked.
- The AI Activity Inspector now shows real Validation and Independent review steps (no longer "not built").
- Officer hand-overs are not delayed by the review. Customer-button answers (menu, payments) are fixed texts and are not reviewed.
- Unchanged: the hourly Reply review and daily report still check everything that was sent.
- New test tools/test_presend_a086.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A085. The release file is SINNOGRAM_A086.apk (exactly one APK).

A085 – Send a customer button to a number that is not in the list yet.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: INT-03 / INT-04 follow-up (owner request 2026-12-16).

What is new:
- Actions → Customer buttons → Send to customers: under the button choice, type a phone number (for example 0754 123 456) and tap "Send to this number". SINNOGRAM opens that chat in WhatsApp and sends the chosen button (Main menu, Courses, Next sessions, Course content, How to pay or Register; not Login), one chat only.
- When that customer replies with a number from the list, SINNOGRAM recognises it (the list is moved to their chat automatically).
- If the number is saved as a contact, WhatsApp may open it under the contact name; then SINNOGRAM does not send and tells you, so a message never goes to the wrong chat.
- Unchanged: everything in A084 (payments inside WhatsApp), batches and pacing.
- New test tools/test_send_number_a085.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A084. The release file is SINNOGRAM_A085.apk (exactly one APK).

A084 – Pay inside WhatsApp (INT-04): customers on SINNOGRAM's number can pay for a course with the mobile-money PIN prompt, without visiting svt.ac.tz.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: INT-04 Snippe payments (Master Implementation Tracker, Revision 0.2); owner request 2026-12-16 for 0743640640.

What is new:
- Actions → Customer buttons → Mobile-money payments (Snippe): a switch (off by default), your Snippe API key (kept on this phone only, never in backups) and the 10 newest payments.
- With it on, How to pay (PAY / LIPA, or the number from the menu) now: asks for any missing full name and email, shows the course, the live fee from svt.ac.tz (discount price first) and the number that will get the PIN prompt, and asks "1. Send the PIN prompt now / 2. Use another number / 0. Main menu".
- After 1, Snippe sends the M-Pesa / Airtel Money / Mixx by Yas / HaloPesa PIN prompt to that phone. SINNOGRAM checks the payment every 20 seconds for 10 minutes. Paid: the receipt is sent in the same chat, the registration is marked paid, the chat goes on the Officer list ("send joining instructions") and you get a notification. Not completed: the customer is told no money was taken and can reply PAY to try again. Not confirmed after 10 minutes: you get a notification to check the Snippe dashboard.
- A double tap never charges twice (one open prompt per chat; same request key for 10 minutes). A PIN typed in the chat gets a warning and is never repeated. The AI never sends or promises the class link.
- Off = exactly as before (the payment link template or the course page).
- WhatsApp does not allow tap buttons on a normal number, so customers reply with numbers; real buttons stay on the Business API bot (0716733242).
- New test tools/test_snippe_pay_a084.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A083. The release file is SINNOGRAM_A084.apk (exactly one APK).

A083 – AI Activity Inspector (AUD-01): every AI auto-reply, step by step, so you can see exactly where it went wrong.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirement: AUD-01 AI Activity Inspector (Master Implementation Tracker, Revision 0.2).

What is new:
- Settings → AI jobs → 🔎 AI Activity Inspector (also in 🔍 Search). Every AI auto-reply attempt from now on is recorded in order:
  customer message → conversation context → photo → Gemini consultation → SVT knowledge (website text and live timetable, with dates) → instructions (size and version) → draft (which AI, how long, fallback, Officer hand-over) → validation → independent review → revisions (new messages arrived) → sending (notification or open chat; sent, draft, failed or held and why) → post-send supervisor (Claude's hourly Reply review result, joined automatically).
- Each step shows ✓ done, ✗ failed, – skipped, ℹ information or ○ not built yet. "Failed at:" names the first step that went wrong.
- Controls that do not exist yet are shown honestly with their requirement ID: Gemini gateway (AI-06), pre-send checks and review (AI-09), automatic lessons (LRN-01).
- Filters: All, Sent, Failed / held, Mistake found; search by chat name or words. "Clear the record" asks first.
- Only observable evidence is stored, on this phone only, for 14 days (up to 300 attempts): no API keys, no full instructions text, no private AI reasoning.
- Unchanged: replies, sending, the hourly Reply review and the daily report.
- New test tools/test_activity_inspector_a083.py; nothing is renamed.

Package id and signing key are unchanged, so this installs over A082. The release file is SINNOGRAM_A083.apk (exactly one APK).

A082 – Mistake alerts (NTF-01, NTF-02): a material AI mistake now rings, vibrates and pops up, with controls.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Requirements: NTF-01 Audible material mistake notifications · NTF-02 Heads-up popup and notification controls (Master Implementation Tracker, Revision 0.2).

What is new:
- When Reply review (Claude) finds a material mistake in a sent AI reply, the alert now has sound (Android's default notification sound), vibration and a pop-up at the top of the screen by default, on its own "AI mistakes" notification channel. It still goes on the 🔔 bell, and tapping the alert opens that mistake.
- Settings → AI jobs → 🔔 Mistake alerts (also in 🔍 Search):
  - what Android allows right now (notifications off, channel blocked, Do Not Disturb) and a button to Android's own settings for these alerts;
  - Sound on / off (mute) and Choose the sound;
  - Vibrate; Pop-up on screen;
  - Alert quiet hours (off by default): alerts are silent in that window but still go on the bell;
  - Reminders every 15 / 30 / 60 minutes while a mistake is still open (30 by default, at most 6, stop when you dismiss it);
  - Send a test alert.
- The lock screen shows only "An AI mistake needs review" – no customer names or message text. No full-screen alerts; nothing is ever sent to a customer from an alert.
- Unchanged: the hourly Reply review and the 21:00 daily report (the daily report keeps its own notification).
- Developer documentation: CLAUDE.md and docs/ (audit, mirrors of the master documents, architecture, tests, history). New test tools/test_mistake_alerts_a082.py; new settings ma_*; nothing is renamed.

Package id and signing key are unchanged, so this installs over A081. The release file is SINNOGRAM_A082.apk (exactly one APK).

A081 – Smart Reply Studio fixed and finished: polish typed text without selecting it, and quoted / copied replies use your usual reply rules again.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new (SINNO reply button and the main panel's Draft reply / Reply with SINNO):
- Text you typed but did not select is now polished too: the whole box is rewritten in Smart Reply Studio. Selecting part of it still rewrites only that part.
- When you polish, a message you swiped to reply to is now given to the AI as context again (for example "Wrong price. Apologies" under a quoted fee message).
- Answering a quoted or copied message now uses your usual reply AI, rules and knowledge base with the "answer this specific message" task, adds your signature, and is saved to the chat history, log, Officer list and Reply review when sent. Your own quoted message ("You") gets a follow-up instead of being treated as a customer's question. A copied message is quoted in the reply; a swiped one is not quoted twice.
- Tones in the Studio: Recommended, Polite, Professional, Serious, Casual, Short answer. Optional custom instruction changes the style only, never adds facts.
- Unchanged: nothing is sent until you tap Send (Insert only puts it in the box); Cancel leaves the box untouched; if the chat or box changed, nothing is replaced. The Send course link button is unchanged. Setting reply_assist (on) still switches it all off.
- Note: with reply_assist on, a reply button tapped with text in the box now opens the Studio to polish that text instead of replying to the latest message. Empty the box to get the reply to the latest message.

Package id and signing key are unchanged, so this installs over A080. The release file is SINNOGRAM_A081.apk (exactly one APK).

A080 – SINNO reply: polish the text you selected, and answer a quoted or copied message.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new (for the SINNO reply action: the extra floating buttons whose action is "SINNO reply / Draft reply", and the main panel's Draft reply / Reply with SINNO):
- Select (highlight) some of your own text in WhatsApp's message box, then tap the reply button: a small chooser asks Polite, Professional, Casual or Quick reply (or Cancel). SINNO sends only the selected text to your AI (the same provider and key as replies; the key is never shown), together with the quoted message, if there is one, and the recent chat as context. It rewrites the text in that tone without inventing prices, dates or links, and puts the result in place of the selection (or in the whole box when everything was selected). Whether it then also presses Send follows the button's send mode (by default SINNOGRAM's Manual / Automatic setting). Cancel leaves the box untouched. If the box changed while the AI was working, nothing is replaced.
- Nothing selected, the message box empty, and WhatsApp shows a reply quote box (you swiped a message to reply): the button reads the quoted message and its sender (the "You" / name line is not treated as message text) and drafts a reply to that specific message, with your usual reply AI and rules and the rest of the chat as context. If the quote is your own message, it drafts a follow-up to it. WhatsApp already quotes it, so it is not quoted twice.
- No quote box, but you copied text in the last 2 minutes: the copied text is treated as the message to answer. Android only lets the app in front read the clipboard, so SINNOGRAM may flash a see-through screen for an instant to read it (Android 12+ may show "pasted from your clipboard"). The text is not stored.
- Anything else works exactly as before (reply to the latest customer message). Text you typed but did not select also keeps the old behaviour. The Send course link button is unchanged.
- If WhatsApp is still filling in the quote box, SINNO waits a moment; if the quote cannot be read (a photo or voice message with no text), it says so and replies to the latest message.
- Where to see it: Actions tab → Floating buttons → a SINNO reply button → a note under "What the button does"; the reply gear has one switch, "Polish selected text and answer a quoted or copied message" (on). Help (ⓘ) describes both. New setting reply_assist (default on; nothing else changes after the update).
- Limits: the quote is found by WhatsApp's view ids (WhatsApp and WhatsApp Business) with a text-structure fallback; a WhatsApp version that hides the quote text from Accessibility cannot be read. Reading copied text needs Android to allow it (see above).

Package id and signing key are unchanged, so this installs over A079. The release file is SINNOGRAM_A080.apk (exactly one APK).

A078 – Merged: Teach the AI from a screenshot, Read aloud in the Inbox, a reply check for unanswered parts of a question, and a fix for an interrupted pull-down.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Settings → AI setup → Instructions for the AI → "Teach from a screenshot" (PR #5): pick a screenshot, draw a circle or arrow on the part that matters (Undo mark), add a note and tap Analyze. Your selected AI suggests one short instruction; edit it, then tap "Add to instructions". Nothing is saved until you tap that button, the same line is never added twice, and the picture itself is not stored. Needs a connected AI provider that reads pictures.
- Inbox → Waiting and Officer: a "Read aloud" button under each message (PR #11). Your phone reads the message with Android text-to-speech (all waiting messages of that chat, oldest first). Tap "Stop reading" to stop; opening another message stops the first; leaving the list stops it. Nothing is sent.
- Reply review (PR #7): the reviewer now checks every part of the customer's question (for example the fee and the timetable) and marks a reply that leaves a part unanswered as "question_coverage".
- Pull-down update panel (PR #10): if a second finger touches or the gesture is cancelled while pulling, the panel now closes instead of staying half open. Lifting the finger works as before; a pull never installs.
- Not included: PR #8 (pull-down feedback) – A072's update panel already does this, so it was closed.
- No settings change after the update. No new settings; new help text read_aloud.

Package id and signing key are unchanged, so this installs over A077. The release file is SINNOGRAM_A078.apk (exactly one APK).

A077 – New: a search bar in the Quick actions editor.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Actions tab → Quick actions → ⚙ → under "Buttons in …" there is now a 🔍 search bar.
- Type part of a button's name or what it does (for example post, link, pause, sleep) and only the matching buttons show; tick one to add it to the tab. ✕ clears the search.
- The search text stays while you tick or move buttons; changing tab clears it.
- Nothing else changes. New setting help text qa_search; the A076 test now also checks the search.

Package id and signing key are unchanged, so this installs over A076. The release file is SINNOGRAM_A077.apk (exactly one APK).

A076 – New: ⚙ on "Your idea" (Suggest a feature) to choose how you give your idea, and ⚙ on Quick actions to choose its buttons and make extra tabs.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Suggest a feature → ⚙ on the "Your idea" card: tick the input buttons you want under the box (all on at first). Typing always stays.
  - 🎤 Voice note: records up to 2 minutes (the first time Android asks for the microphone). Tap again to stop. ▶ Play and ✖ Remove. It is sent with your idea; a voice note on its own is enough.
  - 🗣 Speak to text: speak and Android types the words into the box.
  - 📷 Take photo: a camera picture becomes the screenshot.
  - 🖼 Browse screenshot: same picker as 📎 Add screenshot.
  - ✍ Handwriting to text: photo of the paper, pick a picture, or write with your finger; the AI from Settings → AI setup reads it and adds the words to the box (check them after).
  - The Screenshot card and the Send card are unchanged.
- Actions tab → Quick actions sheet → ⚙ (top right): opens the Quick actions editor.
  - Tick which buttons show and use ▲ ▼ to set their order. Close always stays at the bottom.
  - Tabs: ＋ Add tab (up to 8), Rename, Delete. "Main" cannot be deleted. Each tab has its own set of buttons; the same button can be in several tabs.
  - With more than one tab, tab chips show at the top of the sheet; it reopens on the last tab you used.
  - Until you change anything, the sheet looks exactly as in A075.
- New permission: microphone (only asked when you tap Voice note).
- New settings files quick_action_tabs and new keys in feature_request (in_*, audio, audio_seconds); nothing is renamed. New test tools/test_quick_tabs_a076.py.
- Note: the voice note is sent as extra fields (audio, audio_mime, audio_seconds). The feature-requests receiver needs an update to save the recording; until then it saves the text and screenshot as before.

Package id and signing key are unchanged, so this installs over A075. The release file is SINNOGRAM_A076.apk (exactly one APK).

A075 – New: 🔍 Search SINNOGRAM. Find any setting, tab, screen, chat, message or course and go straight to it.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Where:
  - Long-press the floating icon → 🔍 Search SINNOGRAM (the menu is now called "Search and floating buttons").
  - Pull down the SINNOGRAM screen: a search box now sits at the top of the pull-down panel, above "Check for updates?". Tap it.
- Results appear while you type, under category headers, best match first:
  - Places: every Settings section, the tabs (Home, Inbox › Waiting / Officer / Handled, Actions, Posts, Select & Sender, Audience) and screens (Customer buttons, Floating buttons, Suggest a feature, Profile, Import chats), each with its path, e.g. "Settings › Floating icon over WhatsApp". Help texts and Settings synonyms count too ("night" finds Sleep schedule).
  - Chats and contacts: by name or number (0757…, +255757… or the last digits).
  - Messages: chats whose saved messages contain the words, with a short piece of the message.
  - Courses: the live svt.ac.tz courses.
- Tap a result to go there. A Settings section is scrolled to and blinks twice; a chat opens in WhatsApp; a course opens its page.
- "‹ Back to results" chip: stays at the top of the screen you landed on for 3 minutes. Tap it to return to the same search and results and pick another; ✕ closes it.
- Your last 10 searches show when the box is empty (Clear forgets them).
- New test tools/test_search_a075.py. New setting search_recent; nothing is renamed.

Package id and signing key are unchanged, so this installs over A074. The release file is SINNOGRAM_A075.apk (exactly one APK).

A074 – New: Suggest a feature. Send your ideas for SINNOGRAM straight from the app.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Where: ⚙ Settings → About → 💡 Suggest a feature (Settings search also finds "suggest", "feature", "idea", "feedback").
- Write your idea (up to 5000 characters). It is kept on this phone while you type, so leaving the screen or a failed send loses nothing.
- 📎 Add screenshot (optional): pick a picture from the phone; it is made smaller (1600 px) before it is sent. ✖ Remove takes it off.
- "Include my name and phone" (on by default): your profile name and the phone you signed in with go with the request. Untick to send without them. The app version is always sent.
- 📨 Send: the idea goes into the "11 Feature requests" tab of the SINNOGRAM roadmap sheet. If it fails, the text stays and Send tries again without making a second copy.
- Test connection checks that the app can reach the receiver. "Sent from this phone" lists your last 20 ideas with their row number.
- The receiver link and its secret code are added when the app is built (GitHub secrets SINNOGRAM_FEATURE_URL and SINNOGRAM_FEATURE_TOKEN); they are not in the source code. A build without them shows "Not set up in this build" and Send stays off.
- No settings are renamed; the draft and the sent list are kept in their own small file. New test tools/test_feature_request_a074.py.

Package id and signing key are unchanged, so this installs over A073. The release file is SINNOGRAM_A074.apk (exactly one APK).

A073 – New: extra floating buttons. Make up to 6 small round buttons that show up where you choose, for example inside a WhatsApp chat.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Where to set them up:
  - Long-press the main floating icon: ＋ New button here · ＋ Show an existing button here · ⚙ All floating buttons.
  - Or: Settings → Floating icon → Floating buttons…, the Actions menu, or the small floating card.
- Each button has:
  - an On switch (activate or deactivate it);
  - what it does: SINNO reply, Send course link, Send group invite, a customer button (menu, courses, next sessions, how to pay, register …), a saved text you write, open Inbox or open SINNOGRAM;
  - its own send mode for buttons that write text: follow SINNOGRAM's setting, write only (you press Send), or write and press Send;
  - a label and an icon;
  - where it shows up: inside one-to-one chats, inside group chats, the WhatsApp chat list, other apps, and the suggested home screen, chats with an unsaved number, and chats waiting for a reply;
  - its place: left, right, top or bottom of the screen, floating on its own (drag it anywhere), or attached to the main floating icon above, below, left or right of it (it moves with the icon).
- Tap a button to run it on the open chat. Long-press it for: ⚙ Edit this button · ＋ Create a button here · Hide in this area · Remove (asks first).
- The buttons follow the main icon: they hide with it, over SINNOGRAM itself, while it is locked and in Info mode. In "WhatsApp only" mode, buttons for the home screen or other apps stay hidden.
- The main floating icon works as before (tap: full screen / back to the icon); only its long press is new.
- New test tools/test_float_buttons_a073.py. New setting fb_buttons (backed up with your settings); nothing is renamed.

Package id and signing key are unchanged, so this installs over A072. The release file is SINNOGRAM_A073.apk (exactly one APK).

A072 – New: pull down to update. Pulling down from the top of a page opens an update panel under the header, and you choose Install or Cancel.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- How to open it: at the top of Home, Inbox, Actions, Posts or Audience (in the app and in the floating panel), drag down.
  - The green header stays where it is.
  - The area under it stretches with your finger, with resistance, and gradually shows "Check for updates?" with Install and Cancel, centred.
  - The page moves down as the panel opens.
- When you let go:
  - not pulled far enough (about 96 dp of panel): the panel slides closed;
  - pulled far enough: it stays open so you can choose.
  - Letting go never installs anything, and never taps a button under your finger.
- Install checks for a new version.
  - If there is one, the panel shows the progress: checking, downloading with a percentage, then Android's installer (the same install path as before).
  - Errors are shown in the panel with Retry. If install permission is off, "Open setting" appears.
  - If you already have the latest version, it says "You're up to date." and closes by itself after a few seconds.
- Cancel (or Close) slides the panel shut.
- Normal scrolling, sideways swipes on list rows and the floating icon work as before; a pull only starts at the very top and clearly downward. The pull is off in Info mode and while SINNOGRAM is locked.
- This replaces the A069 pull-to-check, which started a check as soon as you let go.
- No settings or data change. The upgrade test confirms nothing is renamed.
- New test tools/test_pull_update_a072.py.

Package id and signing key are unchanged, so this installs over A071. The release file is SINNOGRAM_A072.apk (exactly one APK).

A071 – New: AI rule on the Audience page (write, let the AI polish, then save it to the AI or send it to a pool of people).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Audience now has its own gear next to its title, separate from the settings gear in the top bar. It opens a small menu with 🤖 AI rule.
- AI rule has two boxes:
  - Upper box: you write a rule or a message.
  - Lower box ("AI polished"): ✨ Polish asks your AI to polish it, using the same provider and key as replies (the key is never shown). You can edit the result. Copy copies it.
- The gear at the top right of the lower box chooses how it polishes:
  - Auto polish (the default): the AI works out the intention (prompt, instruction, response or message) and picks a fitting tone.
  - Or choose a format (Prompt, Instruction, Response, Message) and a tone (Polite, Professional, Casual, Friendly).
- Receiver: AI or Customers.
  - AI, as an Instruction: the text is added as one more rule at the end of your AI instructions.
  - AI, as a Prompt: the text replaces your AI instructions.
  - Nothing changes until you tap "Apply to the AI…" and confirm a summary of the change. You can always see or edit the instructions in Settings → AI.
  - Customers: build a pool of people.
    - Add people from your chats or from phone contacts, with a search and several ticks at once. SINNOGRAM asks for Contacts permission only when you tap "Add from phone contacts"; without it, chats still work.
    - The same number is never added twice. Tap a person to remove them.
    - Save a pool with a name, then Use, Rename or Delete it later.
- "Send to the pool…" uses the paced sender from A070:
  - one chat at a time, with the same wait (30–90 s) and limit (30 people), which you change in Actions → Customer buttons → Batch pacing;
  - a ban-risk warning and a confirmation first, and a Stop button;
  - it stops at sleep or quiet hours, and the phone must stay unlocked.
- Nothing changes after the update until you use the new screen. New settings: ar_… (polish choice, receiver, the two texts). New file: audience_pools.json. Nothing is renamed (checked by the upgrade test).
- New test tools/test_ai_rule_a071.py.

Package id and signing key are unchanged, so this installs over A070. The release file is SINNOGRAM_A071.apk (exactly one APK).

A070 – New: Customer buttons, a numbered menu your customers reply to (List of courses, Next sessions, How to pay, Register and more).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Actions → 🧾 Customer buttons opens a new screen. It is separate from your own Quick actions, which are unchanged.
- Everything is OFF after the update. Nothing changes until you turn on "Answer customer buttons".
- 8 buttons: Main menu, List of courses, Next sessions, View course content, How to pay, Register, Login and Talk to an officer. Tick which ones are available.
- Default buttons for new customers: Main menu, List of courses, Next sessions, View course content, Register, Talk to an officer.
- Default buttons for existing customers: Main menu, List of courses, Next sessions, View course content, How to pay, Login, Talk to an officer.
- You can give one customer their own buttons ("Buttons…" next to their name). Their own set wins over the default set.
- New or existing is saved once, at the customer's first message. Everyone who wrote before this update counts as existing.
- The menu goes out as numbered text, with your own first and last lines in English. The screen shows a preview.
- A customer's reply of a bare number counts as a menu choice only within 60 minutes of a menu or list sent to that chat. Keywords also work, in English and Swahili, for example MENU, COURSES, REGISTER, KOZI, RATIBA, LIPA, JISAJILI or AFISA. Any other message gets the normal AI reply.
- Next sessions uses the live timetable (as in A059). List of courses and View course content use the live course data and the course page on svt.ac.tz.
- How to pay: the customer picks a course and gets your payment link straight away, with {course} and {phone} filled in. If you set no link, they get the course page. SINNOGRAM never asks for a PIN or password, and warns the customer if one is sent.
- Register: SINNOGRAM asks in the chat, one step at a time, for:
  - name;
  - course, filled in from the course already chosen;
  - email;
  - phone;
  - NIDA number, or a passport number for non-Tanzanians.
- Registrations are kept only on this phone and left out of backups. The NIDA or passport number is never repeated in WhatsApp and is masked in the app and its logs.
- An officer sets each registration's SVT match (Unmatched, Matched or Needs officer) and the SVT id. Nothing is sent to SVT. The "SVT matching service" switch is a placeholder for later and stays off.
- Login sends your portal link (with {svt_id}) only to registered customers marked Matched.
- Talk to an officer puts the chat on the Officer list and pauses the AI for that chat.
- Send a button to one chat, or the menu or general information to a batch of ticked customers:
  - one chat at a time, 30–90 seconds apart, and at most 30 chats per batch (both editable);
  - a WhatsApp ban-risk warning, plus a Stop button;
  - a batch stops at sleep or quiet hours;
  - a batch never sends a payment link or a login link.
- Optional: send the menu automatically to a new customer's first message (off by default).
- New test tools/test_customer_buttons_a070.py. The upgrade test now also covers the new settings (all cb_…, nothing renamed) and the customer files.

Package id and signing key are unchanged, so this installs over A069. The release file is SINNOGRAM_A070.apk (exactly one APK).

A069 – Pull down to check for updates, clearer course payment replies.

- Pull the SINNOGRAM panel down from the top to check for a new version.
- The AI sends people to the course page on svt.ac.tz to register and pay, and hands payment questions to the Officer.
- "Send course link" now has its title in Info mode.
- Added the approved course enrollment and payment plan (docs/course-enrollment.md).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

A068 – Five-button navigation and local campaign tools.

- Home, Inbox, Actions, Posts and Audience are available from the full-screen bottom bar.
- Posts can create and edit local text drafts.
- Select & Sender saves shared text and links and opens Android sharing after preview. Choose recipients and confirm in WhatsApp.
- Audience searches existing customer chats by name or number.

Scheduling, media editing, audience lists and connected publishing are future work.

A067 – Quick actions and Inbox navigation.

- The centre Actions button opens a menu over the current screen. Back closes the menu first.
- Reply actions show whether SINNOGRAM sends automatically or prepares a draft.
- Inbox remembers the last list opened, including Handled.

Package ID and signing key stay the same. The build produces SINNOGRAM_A067.apk.

A066 – Phase 1 tidy-up: a one-tap fix for "Photo could not be read" on Home, an issue history, the teal / mint / amber colours on the new screens, and Back / TalkBack / large text / narrow-screen fixes.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- Home → Needs attention: "Photo could not be read" now shows the cause and the date, and ONE button for the fix: "Open photo permission settings" or "Open WhatsApp storage settings" (or "Show the full reason" when there is no automatic fix), plus Dismiss. Group check problems have Show details and Dismiss. "Invites are running" has ⏹ Stop inviting.
- Home → "Show old issues in history": a list of the problems SINNOGRAM reported (photo not read, Group check problems, Auto-reply errors), newest first, each marked Open (still on Home) or Old (dismissed, fixed or replaced). It keeps the last 60 and starts filling from this version; Back returns to Home.
- Colours on the new screens: dark teal for the main buttons, pale mint for the selected Inbox list and selected bar button, amber with a darker amber text for things you can fix (all text checked for contrast).
- Back button: from the history page it returns to Home, from Inbox / Actions to Home, and from Home it leaves the app as before.
- TalkBack: the selected bar button is announced as selected, section titles are headings, Inbox buttons say which chat they belong to ("Draft reply, Maria"), and the Home cards say "Needs attention".
- Large text and 360 dp wide screens: the Inbox / compact tab chips keep their size and scroll sideways instead of squeezing; the Inbox and Home buttons stack full width when the text is large (or the phone's font size is large); the bar's labels can use three lines.
- Settings, chats, Waiting and Officer entries are untouched. Two new settings keys (the issue history and when you dismissed an issue) are added; nothing is renamed (checked by the upgrade test).
- New test tools/test_tidy_a066.py.

Package id and signing key are unchanged, so this installs over A065. The release file is SINNOGRAM_A066.apk (exactly one APK).

A065 – New: the compact Actions panel on the small floating card and the half-screen panel (redesign, phase 1, step 3 – the last step of phase 1).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new (small floating card and half-screen panel):
- The three tab chips (Quick actions, Officer, Waiting) are replaced by one compact Actions panel:
  - Current chat: the chat open in WhatsApp (or the last chat, which is brought back when you tap an action).
  - A one-line status (Auto-reply, sleeping, or an error – tap it for the details or settings, as before).
  - Then the actions as large buttons (at least 48 dp): Draft reply (in Automatic send mode it says "SINNO reply (sends)"), Send course link, Inbox (Waiting and Officer counts), More actions and Open SINNOGRAM. In a WhatsApp chat the reply and course-link buttons come first.
  - While invites run, ⏹ Stop inviting is always on top.
- Inbox opens the Waiting and Officer lists inside the panel, so you can open a chat without leaving WhatsApp (Handled is in the app's Inbox). More actions shows all the quick actions you had before (Reply now, pause AI for this chat, sleep, group check, status). "‹ Actions" goes back.
- Every button does exactly what it did before (same reply, course link, stop, lists and group checks); only the layout is new. The buttons hidden under "Which quick actions are shown" stay hidden.
- The panel always opens on Actions. The app screen and the full-height panel keep Home · Inbox · ＋ Actions (A063–A064).
- Settings, chats, Waiting and Officer entries are unchanged (checked by the upgrade test).
- New test tools/test_actions_a065.py.

Package id and signing key are unchanged, so this installs over A064. The release file is SINNOGRAM_A065.apk (exactly one APK).

A064 – New: the Inbox – Waiting, Officer and Handled in one place, with Open chat, Draft reply and Mark handled / Resolve on every chat (redesign, phase 1, step 2).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new (app screen and full-height floating panel, under the Inbox button):
- Three lists at the top of the Inbox: Waiting, Officer and Handled, each with its count. The Inbox button reopens the list you used last.
- Waiting: every chat that still needs a reply has three buttons – Open chat (opens it in WhatsApp, as before), Draft reply (the AI writes a reply, you edit it, then it opens in WhatsApp ready to send – the same draft as on the Unanswered screen) and Mark handled. Swipe and Clear still work.
- Officer: each hand-over shows what the customer asked and what the AI said, with Open chat, Draft reply and Resolve.
- Handled (new): chats replied to, marked handled or whose Officer hand-over was resolved in the last 7 days, newest first (up to 50), with how and when. Tap one to open it. Nothing has to be cleared here; old ones simply drop off. A chat that writes again moves back to Waiting.
- Mark handled and Resolve ask "Tap again" first when "Confirm before clearing" is on, like Clear.
- The Inbox uses the same Waiting and Officer records as before; nothing is moved or renamed. Resolving an Officer item now also notes the time on that chat so it can be shown under Handled (a new field; old data is untouched – checked by the upgrade test).
- The small floating card and the half-screen panel are unchanged.
- New test tools/test_inbox_a064.py.

Package id and signing key are unchanged, so this installs over A063. The release file is SINNOGRAM_A064.apk (exactly one APK).

A063 – New: Home, Inbox and ＋ Actions at the bottom of the app (redesign, phase 1, step 1).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What is new:
- A bottom bar with three buttons, on the app screen and on the full-height floating panel: Home, Inbox and a raised ＋ Actions button. It sits above Android's own navigation buttons. Each button is at least 48 dp tall and has a spoken name for TalkBack.
- Home shows what needs you now, each line opens the place to act:
  - Auto-reply on / off and how it sends (tap to pause or change it; an error opens its details).
  - "5 conversations need a reply" (opens Waiting) and the Officer list count (opens Officer).
  - Needs attention: invites running (tap to stop), "Photo could not be read" with its cause and date, AI problems (🔔), and a Group check problem. When nothing is wrong it says so.
  - Recent results: replies sent today and in the last 7 days.
- Inbox holds the Waiting and Officer lists you already have (same records, same swipe, open chat and mark handled). The Inbox button shows how many Waiting chats are still unanswered and reopens the list you used last.
- ＋ Actions opens the Quick actions you already have for the chat open in WhatsApp (SINNO reply, Reply now, Send course link, pause, group check).
- System Back: from Inbox or Actions it goes to Home first; on Home it leaves the app as before.
- The small floating card and the half-screen panel are unchanged (they keep their tabs); the compact Actions panel comes in a later version.
- Nothing you saved changes: the tab you used last is kept; a new install opens on Home. Waiting, Officer, chat history and settings are untouched (checked by the upgrade test).
- New test tools/test_nav_a063.py.

Package id and signing key are unchanged, so this installs over A062. The release file is SINNOGRAM_A063.apk (exactly one APK).

A062 – Fixed: the group invite message. The Preview now follows what you type (message AND link), the Save button shows saved / edited everywhere the invite is edited, and WhatsApp's "Follow this link to join my WhatsApp group:" sentence no longer goes out in invitations.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What was wrong:
- 1. Preview did not update as you typed: it only listened to the message box. The link in the preview was always the link saved earlier, so typing or fixing the link changed nothing.
- 2. Save did not show saved or edited: the Save button on the floating panel's Group check (Save group options) had no saved / edited state at all, and when a save was refused (for example a missing group name) it only flashed a short message, so the button looked unchanged and ✔ Done later said "Fix this section first".
- 3. The sent message showed old text: "Follow this link to join my WhatsApp group: https://chat.whatsapp.com/…?s=sh&p=a&iam=2" is the sentence WhatsApp copies with "Share invite link". It had been pasted into the group's link box, so it was saved as part of the link and was put into every invitation (and the preview showed it, because the preview used the saved link). Also, an older open copy of a Save (Settings page, floating panel or gear) wrote every box back, so it could put an older message or link back over a newer one.

What changed:
- The Preview is rebuilt on every key from the live message box and the live link box.
- A link is now only the web address: if you paste WhatsApp's whole sentence, only https://chat.whatsapp.com/CODE is kept (the share tracking part ?s=sh&p=a&iam=2 is dropped). This is applied when you Save, when a group is added or edited, and again when the invitation text is built, so an old saved link is sent clean too. Saved text in the link box is shown cut down after Save.
- The invitation is still built in one place from the one saved message (and the one-group-per-person rule is unchanged: an automatic invitation carries ONE group link).
- Group check on the floating panel now uses the same Save button as Settings: grey "Saved ✓" when saved, green when you edit the group choice, link, message or either delay, keyboard closes on Save, "No changes to save" when nothing changed. A live Preview is also shown there.
- A refused save now says why, in red under the button (and as a toast): no group name, or a link that is not a web address.
- Save writes only the boxes you changed, so an older open copy can no longer put an old message or link back.
- New tests: tools/test_invite_a062.py and tools/test_upgrade_keeps_data.py (the upgrade check, run in every version and in the build: installing over the previous version keeps settings, chat history and Waiting entries; no renamed settings keys without a migration, no destructive database changes, same package and signing key).

Package id and signing key are unchanged, so this installs over A061. The release file is SINNOGRAM_A062.apk (exactly one APK).

A061 – Fixed: the Save button under "Instructions for the AI" gave no sign that it saved (it stayed green and no "Saved" message appeared).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What was wrong: we found no separate code path for the Steps view; the Save button uses the same code everywhere and does write the text. The confirmation was easy to miss. The button text changed to "Saved" for only 1.2 seconds and then went back to "Save", the small "Saved" toast could be hidden by the keyboard, and there was no message under the button. So it looked as if nothing happened.

What changed:
- After a successful save the button turns grey and says "Saved ✓", and a green "Saved ✓" line appears under the button. Both stay until you edit the text again. A "Saved ✓" toast is also shown, and the keyboard is closed so it is not covered.
- Tapping Save when nothing changed says "This is already the saved text" (other sections: "No changes to save") under the button and as a toast.
- The text in the box is read again when Save is tapped, so the decision uses what is really in the box.
- Theme tint can no longer recolour the button, so grey really looks grey and green really means unsaved changes.
- The same Save behaviour applies in every view (Steps, List, Cards, search results, gear panels and Profile), because all section Save buttons and ✔ Done use the same Save code.
- The instructions are stored exactly as typed, including long text and line breaks, and are what the AI receives.
- New test tools/test_persona_save_a061.py.

Package id and signing key are unchanged, so this installs over A060. The release file is SINNOGRAM_A061.apk (exactly one APK).

A060 – New: Reply review (Claude). Claude checks every AI reply SINNOGRAM sent, each hour, puts material mistakes on the 🔔 bell, and writes a daily report with instruction lines that teach ChatGPT not to repeat them.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What it does:
- Every AI reply that is actually sent is kept for review: auto-replies (notification and on screen), Reply on the floating panel, and AI drafts you send from WhatsApp. It keeps the time, chat, the customer's latest message(s) with a short context, the reply, which AI and model wrote it, and the customer's language.
- Every hour (Tanzania time; when the phone was offline it catches up as soon as it has internet) all unreviewed replies of each finished hour go to Claude in ONE call. Claude gets exactly what the replying AI had: your instructions, the fixed rules, the website text, the live course records and the live block NEXT UPCOMING SESSION PER COURSE. It answers per reply: ok / minor / material, the category, why, a corrected reply and a suggested instruction line.
- Material = a wrong or invented date, fee, link, name or agenda; replying in another language than the customer's latest message; tax advice or figures; a missed hand-over to the Officer; an invite / group mistake (one group per person); contradicting the knowledge base; rude or unsafe content.
- A material mistake appears on the 🔔 bell at once, with a notification. Tapping it shows the customer's message, the reply, why it is wrong, a better reply (Copy), and Open WhatsApp chat (opens the chat only; nothing is typed or sent).
- Daily report at 21:00 Tanzania time (changeable): replies reviewed / OK / minor / material, the material mistakes, recurring patterns and 1–5 suggested instruction lines. Each line has "Add to instructions" (adds it to Instructions for the AI only when you tap it) and Dismiss. Reports are on the bell and in AI jobs → Reply review → Past reports for 40 days, and can be shared as text.
- Settings → AI jobs → "Reply review (Claude)": on/off, report time, Claude model (Claude Haiku 5.5 by default, the cheapest; Claude Sonnet 5.5 optional), status, Run review now and Past reports.
- It needs a Claude key (AI setup → Claude). Without one the row says "Connect Claude in AI setup". It is on by default only when a Claude key is saved; no setting is changed for you. Claude errors (key rejected, quota, no internet, an answer that is not valid JSON) appear on the existing AI problems bell.
- The reviewer never sends anything to customers.
- New test tools/test_reviewer_a060.py.

Package id and signing key are unchanged, so this installs over A059. The release file is SINNOGRAM_A060.apk (exactly one APK).

A059 – Fixed: the AI gave a wrong "next session" date (22 Feb 2027 instead of 11 Jan 2027 for the TRA Tax Returns Filing and IDRAS Portal Management Masterclass). Session dates now come ONLY from the live timetable.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What happened: the same course appears on the timetable under differently worded titles, and the AI also saw the old website snapshot (dates from 5 Dec) and sessions that had already passed. It picked the line whose words matched the customer's message (22 Feb) instead of the soonest upcoming session of that course (11 Jan).

What changed:
- Session dates come only from the live sessions_public records. Every date is removed from the website text snapshot (the timetable page and the "SITE DATABASE" sections) when it is loaded, in the copy inside the app, and in the published knowledge/svt-site.txt. tools/build_knowledge.py no longer writes them and refuses to write a snapshot that contains a session date. The rest of the snapshot (pages, course descriptions, contact information) is kept.
- Sessions before today (Tanzania time) are dropped. A session that starts today still counts as upcoming.
- Courses are matched by course id, then by course NUMBER ("Course 1" / "COURSE 1", any case), then by title keywords against the live courses table (for example IDRAS or tax returns = Course 1). Differently worded titles of the same course are one course.
- The AI now gets a block "NEXT UPCOMING SESSION PER COURSE": the soonest upcoming date of every course plus all its upcoming dates, worked out fresh at every reply. Rules: use only this block for dates; always give the soonest upcoming session; if there is none, say no upcoming date is published yet; never invent a date.
- If the live timetable cannot be downloaded, the last good live copy is still used while it is under 24 hours old. Older (or never downloaded): the AI is told not to give any date and to say the dates will be confirmed. Settings > Knowledge shows whether the live timetable is available.
- New test tools/test_timetable_a059.py.

Please install A059. If an older build is installed, this problem continues.

Package id and signing key are unchanged, so this installs over A058. The release file is SINNOGRAM_A059.apk (exactly one APK).

A058 – Fixed: a contact who is in a SINNOVATE group was still invited when WhatsApp Business shows the "Groups in common" heading ABOVE "Create group with" and "Add to groups", with the group rows below them.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What happened: on the contact info of +255 743 603 583 the order was: "2 Groups in common", then "Create group with ~ Annalee", then "Add to groups", then the rows "SINNOVATE INSTITUTE 🎓" and "SINNOVATE INSTITUTE GROUP 2", then Clear chat, Block and Report. SINNOGRAM read "Create group with" and "Add to groups" as the end of the Groups in common section, so the two SINNOVATE rows under them were never read. It concluded "not in the group" and sent the invitation. This was the same in A055, A056 and A057.

What changed:
- After the "N Groups in common" heading (singular or plural), "Create group with" and "Add to groups" no longer end the section. The rows are read until Clear chat, Block or Report, so group rows that come after those two rows are found.
- The one-group-per-person rule from A057 still applies: being in any SINNOVATE group blocks every invitation and every add.
- The red "⏹ Stop inviting" button beside the floating icon is a window of SINNOGRAM, not of WhatsApp, so it is not read as part of the contact info. It only takes taps on itself.

Please install A058. If an older build is installed, this problem continues.

Package id and signing key are unchanged, so this installs over A057. The release file is SINNOGRAM_A058.apk (exactly one APK).

A057 – Fixed: people already in one SINNOVATE group are no longer invited to another (one group per person).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What happened: a number that was already in SINNOVATE INSTITUTE 🎓 (group 1) was invited to SINNOVATE group 2. Two causes were found:
- On WhatsApp Business the "Groups in common" section can be BELOW "Create group with" and "Add to groups". The scan stopped as soon as it saw "Add to groups", so it never read the group row underneath and treated the person as not joined.
- Since A053 the joined and invited records were kept per group. With groups 1 and 2 both ticked, being in group 1 (or having been invited to group 1) did not stop an invitation to group 2.

What changed (one group per person):
- If a contact is already in ANY SINNOVATE group (a "Groups in common" row whose name contains "sinnovate", ignoring emoji and case, or any group on the configured list), they count as joined for ALL groups and are never invited to or added to another group. The log and status line say "already in <group> – no invite (one group per person)".
- An invitation already sent for one group also blocks invitations for every other group ("invite already sent to <group> – no invite (one group per person)"). The manual forced second tap of ✉ Send invite now is the only bypass.
- The contact-info scan no longer stops at "Add to groups": it keeps scrolling to the end (Clear chat / Block / Report). If the end is not reached and no SINNOVATE group was seen, the invite is skipped ("couldn't confirm membership") instead of being sent.
- Joined and invited are now checked per person, not per group, everywhere: the after-reply queue, automatic checks, manual ✉ Send invite now, the "Couldn't add" fallback and WhatsApp's own Invite button, the Add to groups path, and once more right before the invite text is typed.
- An automatic invitation carries the link of ONE group only (the first ticked group with a link). The forced second tap keeps all links.
- In mode A (check and invite) with several ticked groups, the loop stops after the first group the person is joined to, added to or invited to.

Package id and signing key are unchanged, so this installs over A056. The release file is SINNOGRAM_A057.apk (exactly one APK).

A056 – Fixed: invites sent to people already in the group when the group name has an emoji (e.g. SINNOVATE INSTITUTE 🎓).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Please install this version on the phone. The invite that reached +255 742 169 763 at 3:48 PM said "Hello +255": that is the old greeting bug fixed in A055, so it came from an OLDER build (A054 or earlier). Those builds never checked membership before inviting. From A055 on, SINNOGRAM reads "Groups in common" before every invitation and skips anyone who is already in the group.

What changed in A056 (the membership check is stricter):
- The group name is matched ignoring emoji, symbols, upper/lower case and extra spaces, so "SINNOVATE INSTITUTE 🎓" (with the graduation cap and extra whitespace, as WhatsApp Business shows it) is the same group as "SINNOVATE INSTITUTE". The name is also found when WhatsApp merges the row with its subtitle ("Hussein, +255 626 551 349, …") or shortens it with "…". A longer-named group ("… GROUP 2") is never taken for a shorter one when both are ticked.
- "Not in the group" is now only concluded after the whole Groups in common section was read: "No groups in common", or the rows after it (Create group with, Add to groups, Clear chat, Block, Report) were reached. If the "1 Group in common" heading is seen but its rows are still below the fold, SINNO keeps scrolling; if it cannot reach them the invite is skipped ("skipped – couldn't confirm membership") instead of being sent.
- Right before the invite text is typed, the saved "joined" record is checked once more; a group the customer is recorded in is never sent, and nothing is sent when they are in all of them. Everyone confirmed as joined is remembered so they are never checked again.
- Every way of sending an invitation (after-reply queue, automatic, manual ✉ Send invite now, the "Couldn't add" fallback, WhatsApp's own Invite button) goes through this check, and a failed check never falls back to sending.

Package id and signing key are unchanged, so this installs over A055. The release file is SINNOGRAM_A056.apk (exactly one APK).

A055 – SINNOGRAM no longer invites people who are already in the group or saved in your contacts, there is a ⏹ Stop inviting button, the invite message is previewed, and the greeting shows the full phone number.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Why: invitations were sent to people who had already joined the group. Since A053, "B. Send invitation only" sent the link straight away without opening the contact info, so it could not know who was already a member, and some other paths (the "Couldn't add" dialog, ✉ Send invite now) never checked either. There was also no way to stop invites once they had started, and a greeting like "Hello +255" cut off the rest of an unsaved phone number.

What changed:
- Never invite a member. Before ANY invitation SINNO now reads the customer's contact info, "Groups in common" (including the "N groups in common" list and "See all"; "No common groups" is understood), and matches each ticked group by name (also names WhatsApp shortened with "…"). It invites only to the ticked groups the customer is NOT in, in one message. If they are in all of them nothing is sent and the status says "already in <group> – no invite". If they are in some, only the missing groups' links are sent. Joined members are remembered so they are not re-checked. This applies to A (check and invite) and B (invitation only), the "Couldn't add" dialog (also WhatsApp's own Invite button), the check after a reply, and the manual ✉ Send invite now (also the A054 details sheet). Every invitation goes through one gate that refuses to send unless membership was confirmed.
- If membership cannot be confirmed (contact info would not open, the list could not be read, timeout) the invite is skipped and recorded as "skipped – couldn't confirm membership". 🔁 Retry check reads it again.
- Manual ✉ Send invite now: if the customer is already in the group it says "<name> is already in <group> – no invite. Tap Send group invite now again to send it anyway"; the second tap sends (after the preview).
- Saved contacts. New tick box in the Group check gear: "Invite only numbers not saved as contacts" (ON by default, also after an upgrade). When on, a saved contact is never invited and the log says "saved contact – no invite". SINNO decides from your phone contacts (it asks for Contacts access with an explanation: "Allow contacts access" button in the gear) and otherwise from the chat title (a name = saved, a +number = not saved). If it is unclear, no invite is sent. Untick the box to invite every non-member, saved or not; members are never invited either way. The manual button says the number is a saved contact and needs a second tap.
- ⏹ Stop inviting. A red "⏹ Stop inviting" button appears in TWO places while any invite or group check is running or queued, and is hidden otherwise: (1) on the Quick actions status card, and (2) right beside the floating icon over WhatsApp. Both run the same stop: the current step is cancelled (including the wait before sending and an open preview, nothing is left typed in the chat), the queue is cleared and the log says "stopped by user".
- ⏸ Pause invites / ▶ Resume invites on the status card: queued checks wait without turning Group check off (manual taps still work).
- Wait for the link preview. New setting "Wait for link preview before sending (seconds)" in the Group check gear (default 4, 0 to 15): after the invite text is typed SINNO waits this long so the group's picture loads in the preview, then taps Send. Stop cancels the wait and clears the typed text.
- Invite preview. Under the invite text editor in the Group check gear a live "Preview (what will be sent)" box shows the real message with a sample number (+255 753 676 696) and the links of the ticked groups: one group = just its link; several = one "• Name: link" line each. The same function builds the preview and the message that is sent. The manual ✉ Send invite now opens "Send this invite?" with the recipient and the exact message, buttons Send and Skip. New tick box "Ask me before each automatic invite" (off by default): when on, automatic invites show the same Send / Skip preview on the floating icon and nothing goes out until you tap Send; when off they send without asking, as before.
- Greeting with a phone number. When the chat title is a phone number, {name} is now the COMPLETE number ("Habari +255 753 676 696"), with or without spaces, dashes or +. Saved names still give the first name.
- Status lines: "already in <group> – no invite", "skipped – couldn't confirm membership", "saved contact – no invite", "stopped by user"; tapping › Details explains each. Info mode explains every new tick box, button and the preview.

Needs testing on a phone: Contacts permission, reading Groups in common including See all, the preview wait, Stop during each stage, and the Send / Skip preview over WhatsApp.

Package id and signing key are unchanged, so this installs over A054. The release file is SINNOGRAM_A055.apk (exactly one APK).

A054 – The Group check and Auto-reply status lines can be tapped to see why something happened and what to do. Old results are greyed out and marked.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Why: the status card showed a red "Group check: +255 753 676 696 – failed – failed: select group "SINNOVATE INSTITUTE GROUP 2" – timed out" from 8 Dec 10:03, recorded on A050. There was no way to read the reason or redo it, and nothing said it was old.

What changed:
- The Group check status line on the status card now ends with "› Details" and can be tapped. It opens "Group check details" with:
  - Customer and Group (the ticked groups).
  - Time, and "Recorded by A0xx" (the app version that recorded the result).
  - Result: the stored text.
  - Why: the reason in plain words. It explains each kind of result: could not select the group in time, group grayed out, WhatsApp did not let SINNO add the customer, no invite link, accessibility off, screen off, waiting for sleep or quiet hours, switch off, group chat, invited, added/joined, queued.
  - What to do: the next step.
  - Actions: "✉ Send invite now" (sends your invite message with the links of the ticked groups to that customer's chat, using the normal invite path; because you tapped it yourself it is sent even if the customer was invited before), "🔁 Retry check" (runs the check again for that customer with the current setting A or B), "💬 Open chat" (opens that customer's chat in WhatsApp), "✖ Clear" (hides the line).
  - "Last group-check entries (Activity log)": the last five matching entries, newest first.
- The Auto-reply status line, when it shows an error (for example "Error: Notification gone – reply from WhatsApp"), also ends with "› Details" and opens "Auto-reply error details": customer, time, app version, the error, Why, What to do, and the actions "💬 Open chat to reply", "↩ Reply now", "🔁 Retry", "🔔 Notification access settings" or "♿ Accessibility settings" when that is the cause, and "✖ Clear", plus the last auto-reply entries of the Activity log. The error, its chat, time and app version are now saved, so they survive a restart; a reply that is sent clears it.
- Old results: a result recorded by an older app version (including results stored before A054, which have no saved version) or more than 6 hours old is shown grey and marked "(old, from A050)" when the version is known, "(old, from an earlier version)" when it is not, or "(old)" when it is from this version but too old. A newer check replaces the line.
- Info mode explains the status lines and every button in the details.

Package id and signing key are unchanged, so this installs over A053. The release file is SINNOGRAM_A054.apk (exactly one APK).

A053 – Every ⚙ gear now sits inside its button or card (top right). The status card has a gear for quiet-hours windows, a random reply delay and more. The Group check card only shows its state; its settings, two tick boxes and a list of groups are inside its gear.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What changed:
- Gears inside. The small ⚙ is now in the top-right corner of its button or card, styled like the tab chips: SINNO, reply to this chat / Reply now (the gear is inside Reply now and covers both), Send course link, Pause AI, Sleep now / Wake now, Send to Officer list, Scan unanswered chats, Check WhatsApp group, and the Auto-reply card. Each button keeps its full width and its label stays clear of the gear. The gear still opens its panel under the button; tap it again or ✔ Done to fold it. Info mode still explains every gear.
- Status card gear ("Open a chat in WhatsApp" card). Tap the ⚙ at its top right to open "Status, quiet hours and sleep settings":
  - Send mode: Manual or Automatic.
  - Quiet hours: one or more windows. Each window has a start time, an end time and the days it starts on (Mon–Sun). "＋ Add a quiet-hours window" adds one, "Remove window N" removes one, and start, end and days change at once. A window whose end is before its start runs past midnight (22:00–07:00). Replies are held while ANY window is active. Your earlier single quiet-hours setting becomes window 1 automatically. The card now says "Quiet hours: 2 windows, on".
  - Reply on working days only: tick the days you work; the other days are held all day like a quiet-hours window.
  - Reply delay: "Random reply delay" picks a different number of seconds between the shortest and longest wait for each reply; switch it off to always wait the shortest wait. Defaults stay 10–60 s, random on.
  - Most replies per day (0 = no limit): automatic replies stop for the day when it is reached.
  - Sleep schedule: on/off, start and end.
  Save keeps the typed numbers and the send mode; the windows, days and switches apply at once.
- Group check card. It now only shows whether the check is on or off and a summary such as "Invitation only · 2 groups" (or "Check and invite · 1 group"; "2 of 3 groups" when some groups are unticked). The on/off switch moved inside its ⚙ (top right). The gear panel has:
  - "Group check on" switch.
  - Two tick boxes that exclude each other: "A. Check and invite automatically" (try to add first, send the link if it fails) and "B. Send invitation only" (don't try to add). B is the default; the A051 fallback behaviour (couldn't-add dialog, grayed-out group, permission denial, timeout) is unchanged.
  - I. Groups: a list of groups, each with a name and an invite link. "＋ Add a group", Edit, Delete (asks first). Your existing single group name and link are the first group automatically.
  - II. A tick box per group chooses which groups SINNO checks and invites to. The invite message includes the links of all ticked groups ({link} becomes one line "• Name: link" per group; with one group it is just the link as before). In A, SINNO tries each ticked group and sends ONE invitation with the links of the groups it could not add. The "invited once" record is per group, so ticking a new group later invites customers to that group only. Status lines name the group ("invited to SINNOVATE INSTITUTE GROUP 2", "added to …").
  - The invite message text and WhatsApp's own Invite button option are in the same panel.

Things to know:
- The older one-window quiet-hours fields in Settings and the Sleep panel still work: they change window 1.
- A group that was added by hand is matched by its exact name in "Groups in common"; with one group ticked SINNO still recognises any SINNOVATE group as before.
- When WhatsApp's "Couldn't add" dialog appears outside a check (you tapped Add to groups yourself), SINNO invites to every ticked group the customer was not invited to or in yet.

Package id and signing key are unchanged, so this installs over A052. The release file is SINNOGRAM_A053.apk (exactly one APK).

A052 – "General settings" in the profile menu now opens the App settings screen directly, instead of the Profile steps list.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What went wrong: the profile menu item "⚙ General settings" opened the Profile screen (the numbered steps list with "2 of 16 done"), which only has an "App settings →" button at the bottom. The menu item was wired to the Profile steps screen.

What changed:
- Profile menu → "⚙ General settings" now opens the full App settings screen (all sections, with search), the same screen that "App settings →" opens. Back returns to where you were.
- The bottom button of the tab settings screens (opened by the header ⚙ gear) said "All settings in Profile →" and also led to the Profile steps list. It is now "App settings →" and opens the full App settings screen.
- The Sleeping / Quiet hours status badge also opened the Profile steps list; it now opens App settings at Sleep schedule / Quiet hours.
- Back from App settings returns to the screen it was opened from: if App settings replaced the Profile steps list or a tab settings screen in the same window, Back shows that screen again; otherwise Back leaves settings as before.
- The Profile steps list is unchanged when it is opened on purpose. The 👤 profile icon still opens the profile menu, and "Profile setup" is unchanged.

Package id and signing key are unchanged, so this installs over A051. The release file is SINNOGRAM_A052.apk (exactly one APK).

A051 – When adding a customer to the group fails, SINNOGRAM goes back to their chat and sends the invite text with the link. Two toggles choose "try to add first" or "send group invitation only".

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Why the invite was not sent for +255 657 084 415 (screenshot taken on A049, status "failed: select group "SINNOVATE INSTITUTE GROUP 2" – timed out"): the mode was "Try to add, then send link if it fails". When SINNOGRAM could not select the group in the "Add to groups" picker it stopped with that failure. Only the later step, after the confirm tick (WhatsApp's "Couldn't add" dialog), sent the invite. The same was true in A050.

What changed:
- Every failure in the add flow now falls back to the invite: the group is grayed out or cannot be selected in the picker, permission or admin denial, a timeout ("select group … timed out"), the picker not opening, and the "Couldn't add … You can invite them privately to join" dialog. SINNOGRAM closes the dialog or picker (Cancel / Back), goes back to that customer's chat (opened by phone number, and it checks that the chat on screen is that customer), and sends your invite text with the group link from the message box. It is recorded, so the same person is never invited twice.
- Two toggles replace the dropdown "If the customer is not in the group": "Try to add first, send link if it fails" and "Send group invitation only (don't try to add)". Turning one on turns the other off. "Send group invitation only (don't try to add)" never opens the contact info or the Add to groups picker: it just sends your invite text with the link in the customer's chat. It is the default for new installs, and installs that were still on the old default are switched to it on upgrade unless you picked a mode yourself. If you had chosen "Only mark Not joined", that is kept.
- If no group invite link is saved, the status line says "no invite sent – no invite link set (open Group check and paste it)" instead of "failed". Set the link in the gear next to "Check WhatsApp group" (Group check).
- The old switches "Check only, don't add" and "Send invite link if adding fails" are removed from Settings and the group panel; the two toggles decide this.
- WhatsApp's dialog is now also noticed when it only reports a content change, and all WhatsApp windows are read, so a dialog on top of WhatsApp is not missed.

Package id and signing key are unchanged, so this installs over A050. The release file is SINNOGRAM_A051.apk (exactly one APK).

A050 – When WhatsApp can't add someone to the group ("You can invite them privately"), SINNOGRAM now sends the invite link itself; new "Send group invite now" button.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

What went wrong: the invite step lived only inside a Group check run. If you tapped "Add to groups" in the contact info yourself, SINNOGRAM never saw WhatsApp's "Couldn't add +255… to 1 group. You can invite them privately to join." dialog, so nothing was sent. Inside a Group check run it tapped WhatsApp's own Invite button and, if WhatsApp's Send screen wasn't found, stopped with "failed" instead of sending your invite message with the link.

What changed:
- SINNOGRAM now watches WhatsApp and WhatsApp Business for that dialog (English and Swahili, matched loosely on "invite them privately" and "Couldn't add … invite"). When it appears and the Group check switch is on, it dismisses the dialog (Cancel), opens that contact's chat by the phone number shown in the dialog and sends your invite text with your group link, then records it so the same person is never invited twice. The result shows on the Quick actions status line ("Group check: +255… – invite sent" or "invite NOT sent – reason") and in the Activity log. If the Group check switch is off it only logs that it did not send.
- Default = your own message with the link (set in Group check). A new option in Group check, "Use WhatsApp's own Invite button when it can't add", switches back to WhatsApp's Invite button; that button is also used when no link is saved. If WhatsApp's Invite route doesn't complete, your message with the link is still sent.
- The Group check run uses the same code, so it no longer stops at "failed" after the dialog.
- New button on the Quick actions tab: "✉ Send group invite now". It sends your invite message with the link to the open 1-to-1 chat. If that person was already invited it tells you and sends again only if you tap it a second time. It needs the invite link; it works even when the Group check switch is off.
- Set the link and message in the gear next to "Check WhatsApp group" (Group check).

Package id and signing key are unchanged, so this installs over A049. The release file is SINNOGRAM_A050.apk (exactly one APK).

A049 – Customer photos are read more reliably (with a screenshot fallback and clear reasons); new default instructions for photo adverts and bare greetings.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Photos: your connected AI (Gemini, ChatGPT or Claude, whichever is active) already received photos that WhatsApp auto-downloaded. This version makes that dependable and visible. It uses the existing switch "Let the AI see photos in live messages" (Settings → Photos); there is no new switch.
- Every photo read is written to the Activity log as OK, SKIPPED or FAILED with the reason (never the picture itself) and shown on the Quick actions card with the time.
- If the photo can't be read, the card says why in plain words and offers a one-tap fix: no photo permission, or Android 14+ sharing only "selected photos" (button: Open photo permission settings → choose Allow all); WhatsApp has not saved the photo because media auto-download is off (button: Open WhatsApp → Settings → Storage and data → Media auto-download); another chat sent a photo at the same moment (skipped so photos are not mixed up); or the switch is off.
- SINNOGRAM now looks for the saved photo three times, two seconds apart, because WhatsApp can still be saving it.
- Screenshot fallback: only when the photo file isn't found, SINNOGRAM takes a screenshot of the chat and sends that to the AI instead. Limits: Android 11 or newer; SINNOGRAM Accessibility must be on (after this update turn Accessibility off and on once so Android grants the screenshot ability); the customer's chat must be open on the screen with the screen on, otherwise it cannot see the photo and the log says so. No storage permission is needed for it.
- A photo with no caption still gets a reply: it is treated like any customer message (the AI receives the photo, or is told it can't see it and asks which course they mean).

New default instructions (DEFAULT_PROMPT): for a photo advert the AI names the course it shows, puts fee, duration, schedule and delivery on bullet lines, ends with the svt.ac.tz link and one follow-up question; prices come only from the svt.ac.tz knowledge base (if the advert's price differs, the knowledge base price is used and it says Ismail will confirm); if the course is unclear it lists the main courses and asks which one; a bare "Hello" or "Habari" gets a short welcome and the question "which course?". If you still have the previous default text saved it is upgraded once; if you edited your instructions they are left alone (Settings → AI setup → restore the default text to get the new one).

Package id and signing key are unchanged, so this installs over A048. The release file is SINNOGRAM_A049.apk (exactly one APK).

A048 – Late customer messages are no longer lost; new "Rescan all chats (old and new)" button; group-invite check is now visible and bilingual.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Why a customer's question could sit unanswered while Waiting showed 0 (the IDRAS price question from an ad, asked 2:59 PM):
1. The message reached the phone late (offline or during the app update). WhatsApp keeps the original send time, and SINNOGRAM ignored anything older than its own start. It now accepts the last 6 hours the first time it sees a chat, and re-reads the WhatsApp notifications that are already on the shade whenever it (re)connects.
2. When the WhatsApp Business auto-greeting and a course blurb went out together at 3:25, only the greeting text was recognised; the blurb was taken for a reply from you, which cleared the customer's question and marked the chat answered. Now a greeting also counts if it is within 60 seconds of when SINNOGRAM first saw the message, and messages that follow a greeting within 10 seconds (up to 3) are treated as part of the same burst.
3. Waiting only lists chats whose last message is the customer's. A reply showing the clock icon (not yet sent by WhatsApp) is still counted as a reply, because delivery cannot be checked from notifications. Rescan (below) now reports such chats and does not send a second reply.

Waiting tab – "🔄 Rescan all chats (old and new)": reads WhatsApp's chats list through the last 14 days (so chats from before SINNOGRAM was installed are included), opens unclear chats to confirm (up to 60 per scan, with a progress bar and a Stop button), adds every chat whose last message is from the customer and has no reply to Waiting ("found by scan"), and shows the result count, for example "✔ Scan done – 18 checked, 3 unanswered found". Limits: only what WhatsApp shows in its chats list can be checked, so chats older than 14 days, archived chats and messages WhatsApp has not received yet are not seen. In quiet hours the found chats are held, never sent. The old button is now "Quick scan (last 24 h)".

Group invite after a reply (Group check in the gear): the last Group check result is now always shown on the Quick actions card, including "skipped – switch is off" and "skipped – no invite link set". The invite text is editable and now defaults to English plus Swahili. After a reply SINNOGRAM opens the customer's contact info and looks for "Groups in common" (it does not open the group's member list). If the customer is not in your group it sends ONE invitation with your link and records it, so it never repeats. If WhatsApp does not show enough to be sure, the log and status say "couldn't confirm membership", the customer is treated as not joined and still gets at most one invitation. If no link is set the step is skipped and says so. Set the link and text in Group check.

Package id and signing key are unchanged, so this installs over A047. The release file is SINNOGRAM_A048.apk (exactly one APK).

A047 – Clearer "Finish setting up SINNOGRAM" steps; Accessibility starts with Allow restricted settings; "Skip, don't show again".

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

The setup reminder is rewritten so each item says why it is needed and gives numbered steps. Accessibility (and notification access) on Android 13+ now starts with Step 1: Allow restricted settings (App info → ⋮ → Allow restricted settings, then confirm with your PIN or fingerprint), then Step 2: Turn on Accessibility (Installed apps → SINNOGRAM → On → Allow). On older Android the restricted-settings step is hidden. Accessibility is needed for auto-reply on the open chat, swipe-to-quote and group checks.

The contradictory "(optional) (recommended)" label is gone; recommended items are tagged only "Recommended". The header says "1 step left" or "2 steps left" (never "step(s)"). "Don't ask again" is now "Skip, don't show again".

The dialog has an Info (i) button. The walkthrough covers the header and each item, including why to sign in (so your activity log can be backed up and will survive a reinstall).

Package id and signing key are unchanged, so this installs over A046. The release file is SINNOGRAM_A047.apk (exactly one APK).

A046 – Clearer sign-in explanation on the Sign in / Sign up screen, added to the Info walkthrough; "Sending…" recovers if the request hangs.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

The sign-in card now explains the real steps at the top, above the fields: enter a valid email and, if you want, a mobile number; a 6-digit code is sent to your email; use it to sign in. The mobile number is optional — leave it blank to skip. No SMS is sent. The app does not have a "create a new password" step (you sign in with the email code, or with Google), so the text does not mention a password.

The Info-mode walkthrough on this screen now includes that explanation, plus the Email, Phone, Send code, Google and Later controls (and the code screen). It used to have only two steps, ending at Version, with nothing about how to sign in.

If Send code (or Verify / finishing Google) stays on "Sending…" or "Checking…" because the network call hangs, the button recovers after 40 seconds with "That is taking too long. Check your internet and try again." Timeouts and error messages already cleared it in the usual cases.

Package id and signing key are unchanged, so this installs over A045. The release file is SINNOGRAM_A046.apk (exactly one APK).

A045 – Smaller gears inside the tab chips; "Scan Waiting list" with a progress bar, badges and "Reply to all now"; the activity log is kept in a database and backed up to Supabase.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

1. Gears: the separate row of large gears is gone. Each tab chip (Quick actions, Officer, Waiting) now has a small ⚙ tucked into its top-right corner (16 dp glyph, 36 dp touch area). The gears beside the Quick action buttons are smaller too (16 dp glyph, 40 dp touch area). Tapping still opens that settings panel inline; tap again or ✔ Done to fold.

2. Waiting tab – "🔎 Scan Waiting list": opens every chat on the Waiting list in WhatsApp, one at a time, and checks it. If someone replied since (SINNO or you; a WhatsApp Business auto-greeting does not count) the row turns green ✔ and leaves the red list. If the customer is still waiting, the row shows ⏳ and its last message and reason are refreshed. "Also scan WhatsApp for unanswered chats" runs the A044 chats-list scan from here too. After a scan, "↩ Reply to all now" answers every still-unanswered chat one by one with your normal reply delay between chats. Because you tapped it, quiet hours and sleep do not hold it. Group chats are only answered when group replies are allowed; in Manual send mode each reply is left as a draft.

3. Progress and result: both scans show a progress bar with "Scanning 3 of 12…" and a Stop button. The result stays shown until the next scan: "✔ Scan done – 12 checked, 2 still unanswered" or "⚠ Scan stopped – 5 of 12 not checked" with a Continue button (Waiting scan: Continue checks only the rows not checked). Each Waiting row has a badge: ✔ answered, ⏳ not yet, ❓ not checked. The chats-list scan now reads the whole list first, then opens the unclear chats, so it can count "Checking 3 of 12".

4. Log backup: the activity log (messages in and out, skips, errors, auto-reply attempts, group-check and scan results, auto-greetings, Waiting / answered changes) is now kept in a database on the phone that survives updates. It is also backed up to SINNOGRAM's Supabase under your signed-in account (Profile → sign in), in batches, retried when offline. After a reinstall or on a new phone, signing in with the same account brings back the last 30 days (up to 2000 lines). Only your account can read the rows. Settings → Activity log: "Back up log to Supabase" (on by default), the last sync status, an optional account label (for example your business WhatsApp number) and Sync now. Without sign-in the log stays on the phone and the status says so. Setup: the table is created by supabase/sinno_logs.sql (run once in the Supabase SQL editor); until then the status shows "Log backup: table missing – run setup SQL" and nothing is lost.

Tests: tools/test_waiting_scan.py, tools/test_log_backup.py (plus updated A043/A044 tests). Package id and signing key unchanged, so this installs over A044. The release file is SINNOGRAM_A045.apk (exactly one APK).

A044 – A customer's first message is no longer lost to WhatsApp Business's auto-greeting; new "Scan unanswered chats" button; quiet-hours banner.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Why the 11:11 PM "Hello" never reached Waiting: when WhatsApp Business sends its automatic greeting ("Please pay a visit to our website…" and the course blurb) the notification lists those outgoing messages too. SINNOGRAM treated every outgoing message as "you replied yourself": it threw away the customer's message that came before it, marked the chat answered and paused it. So the chat was in neither Waiting nor the status. Fixed: an outgoing message sent within 60 seconds of the customer's first message in a new chat, or with the same text as a known greeting, is an auto-greeting. It is logged ("Ignored a WhatsApp auto-greeting") and never counts as a reply, so the customer's message stays unanswered in Waiting. A text that goes out as the first message in two different chats is learned as a greeting from then on.

Also fixed so every unanswered message shows in Waiting with its reason:
• Customer messages that arrive in quiet hours, sleep or a pause are now queued to be answered when it ends (before, they were only given a reason).
• A WhatsApp chat notification with no Reply button (some ad chats) is now read and listed in Waiting instead of being skipped.

New Quick action "🔎 Scan unanswered chats" (with its ⚙ panel): opens WhatsApp's chats list through accessibility, scrolls it, and adds every chat in the time window whose last message is from the customer (unread badge, or no delivery tick) to Waiting with the reason "found by scan". Unclear rows are opened to confirm. Then it shows "Scan: 3 unanswered found, queued" as a toast and status line. In quiet hours the chats are held and never sent; otherwise SINNO's normal rules decide, and Reply now always works. Group chats are skipped unless "Reply in group chats" is on. The ⚙ panel sets how far back to scan (6 h to 7 days, 24 h by default), whether chats where only an auto-greeting followed count as unanswered (on), and whether unclear rows are opened to confirm (on). A Stop scan button appears while it runs. Limits: up to 25 chats are opened per scan; it needs accessibility on and the screen on; WhatsApp's own screen layout decides what can be read, so please try it and tell us if rows are missed.

Quiet hours are now obvious on the main screen: "Quiet hours 10 PM–7 AM – replies held" (red while active) with a Turn off / Turn on link. Your stored start and end hours are not changed.

Also: the private README title now shows the current version. Tests: tools/test_auto_greeting.py, tools/test_chat_scan.py. Package id and signing key unchanged, so this installs over A043. The release file is SINNOGRAM_A044.apk (exactly one APK).

A043 – A ⚙ settings gear beside each Quick actions button and each tab heading.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

On the main screen, every Quick actions button that has settings now has a small ⚙ beside it (48 dp, with a spoken description), and each tab heading (Quick actions, Officer, Waiting) has a ⚙ under it. Tap a ⚙ and that item's settings open right there, directly under the button or heading; tap it again, or tap ✔ Done, to fold them. Only one panel is open at a time, and switching tab folds it. The panels use the same settings as the full ⚙ Settings screen, so a change in either place shows in both. Panels with typed fields have a Save button (grey until you change something); ✔ Done saves any pending change and then folds the panel. Switches and dropdowns apply at once. Every panel also has "More settings…", which opens the matching full Settings section.

What each ⚙ shows:
• SINNO, reply to this chat / Reply now: Send mode (Manual / Automatic, with the confirm when switching to Automatic), reply delay shortest/longest, and "Quote the customer's message when it isn't the latest".
• Send course link: your extra course notes for the AI (the link itself comes from the svt.ac.tz course data).
• Pause AI: pause length, "Pause auto-reply after I reply myself" and its length.
• Sleep now until… (or Wake now): Sleep schedule on/off with start and end times, and Quiet hours on/off with start and end hours.
• Send to Officer list: Confirm before clearing, Keep answered chats.
• Check WhatsApp group: the "Check SINNOVATE INSTITUTE GROUP 2 after each reply" switch, the "If the customer is not in the group" dropdown, default group, invite link and invite message. The A040 card stays too.
• Auto-reply: Reply in group chats, Pause after I reply myself, most replies per chat per hour.
• Quick actions tab: which quick-action buttons are shown. Officer tab: Confirm before clearing, Keep answered chats. Waiting tab: those two plus Hide group chats from Waiting and Reply in group chats.
Buttons with no settings (Stop, Share report) have no gear. Time pickers are dropdowns in 30-minute steps here; use the full Settings screen for any other time.

tools/test_quick_gears.py covers the panels, the one-at-a-time rule, the shared settings and the 48 dp gears. Package id and signing key are unchanged, so this installs over A042. The release file is SINNOGRAM_A043.apk (exactly one APK).

A042 – Settings: a slimmer top bar, and your own order for the sections.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

New top bar. The two large boxes and the checkbox above the Settings sections are replaced by one slim row of small buttons: "▤ Steps ▾" (how Settings is shown: List, Cards or Steps), "⇅ Default order ▾" (sorting) and "☐ To do" (tap to show only sections not yet marked ✔ Done; it turns green while on). Under it a thin progress bar fills as you mark sections ✔ Done, with "1 of 16 done" next to it.

Your own order. Tap the sort button and choose "Reorder sections…". A list of all sections on that screen opens: drag ⠿ or use ▲ ▼ to move a section (for example make App updates number 1), then tap Save. Sort switches to "My order" and the numbers follow your order. Reset brings back the default order. Each Settings screen (App settings, Profile, tab settings) keeps its own order. "To do first" is the new name for "Unattended first".

Package id and signing key are unchanged, so this installs over A041. The release file is SINNOGRAM_A042.apk (exactly one APK).

A041 – Group 2 check now runs right after a reply, even in quiet hours; SINNO quotes the message it answers; buttons reopen your last WhatsApp chat.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Group check after each reply. In A040 the check queued after a reply waited for the end of Quiet hours. Quiet hours are a separate setting from the Sleep schedule; they are on by default from 10 PM to 7 AM. So a reply sent at 10:49 PM had its group check pushed to 7 AM. Now a check queued after a reply that was actually sent runs straight away (after the group delay), even in quiet hours or sleep. Only checks that have waited more than 30 minutes still wait for quiet hours or sleep to end. New numbers (for example chats started from an ad) often have no "Groups in common" section; reaching "Add to group" or the end of the contact info without a SINNOVATE group now counts as "not joined" instead of a failed check. A new line on Quick actions, and under the switch in AI jobs, says what happened after the last reply, for example "Group check: Asha – invited", "… – joined", "… – waiting – screen is off" or "… – skipped – invited earlier". The auto-reply status now names the quiet-hours window, for example "Paused (quiet hours 10:00 PM–7:00 AM)". You can change or turn off Quiet hours in ⚙ → Quiet hours.

Quoted replies. A new setting, "Quote the customer's message when it isn't the latest" (on by default, in ⚙ → Auto-reply / Send mode and in AI jobs), applies when the message SINNO answers has other messages or notices below it. SINNO first quotes that message, like swiping right on it in WhatsApp, checks that the quote appears above the message box, then types and sends. It tries a swipe first, then long-press → Reply. If quoting does not work, a normal reply is sent. If the message is already the newest one, no quote is added. This works for replies typed into the open chat; replies sent straight from the notification cannot be quoted.

Last chat. When SINNOGRAM is in front and no WhatsApp chat is showing, "SINNO, reply to this chat", "Reply now" and "Send course link" now bring back the chat you had open in the last 15 minutes. SINNO waits until that chat is in front, then runs the action. The line under the buttons says "Last chat: <name> – tap to use it". "Open a WhatsApp chat first" only shows when no chat was open recently or reopening fails. Going back to WhatsApp's chats list clears it.

The Accessibility service now also asks to perform gestures (for the swipe). If Android turns SINNOGRAM's Accessibility off after the update, turn it on again. tools/test_last_chat_quote.py covers these rules. Package id and signing key are unchanged, so this installs over A040. The release file is SINNOGRAM_A041.apk (exactly one APK).

A040 – One switch to check SINNOVATE INSTITUTE GROUP 2 after each reply, and invite if the customer has not joined.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

The pieces for this used to be spread across Settings: "Add new contacts to group after auto-reply", "After replying: check WhatsApp group", and the Group check card (default group, invite link, "Check only, don't add", "Send invite link if adding fails"). There is now one clear switch at the top of ⚙ → Group check, and the same switch as a row on Quick actions (and in the AI jobs list): "Check SINNOVATE INSTITUTE GROUP 2 after each reply – invite if not joined". Under it, a dropdown "If the customer is not in the group" offers "Send the invite link (don't add)" (the default for a new choice), "Try to add, then send link if it fails", or "Only mark Not joined". The older controls stay in step with this switch, so nothing double-invites.

When the switch is on, after a reply is actually sent to a 1-to-1 customer (auto-reply or a SINNO reply), SINNO looks under Groups in common for the default group (GROUP 2 unless you change it). If they have already joined, they are marked and nothing more is sent. If not, SINNO follows the dropdown: it can send the invite message with the link in that same chat, try WhatsApp's Add to groups and then send the link if adding is blocked, or only mark Not joined. Each customer is invited at most once. The work waits for the group delay and is deferred during sleep and quiet hours. If the invite link is empty while the switch needs it, a warning row with a field and a Save button appears, and Check setup lists "Group invite link" as recommended, with a button that opens Group check.

If you already had "Add new contacts to group after auto-reply" on (it was on by default), this switch is on after the update and set to "Try to add, then send link if it fails", so existing behaviour is kept. Change the dropdown to "Send the invite link (don't add)" if you only want the link, not an add. Choices use dropdowns, not radio buttons.

tools/test_group_invite_after.py covers the switch-to-prefs mapping, migration, invite-on-check-only, INVITED as a finished result, the setup-scan recommended row, and the dropdown labels. A029–A039 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A039. The release file is SINNOGRAM_A040.apk (exactly one APK).

A039 – "SINNO, reply to this chat", "Reply now" and "Send course link" stay fully visible and tappable, even when no WhatsApp chat is open.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Those buttons used to fade to 40% and ignore taps when SINNO could not see an open WhatsApp chat (Accessibility off, not in a chat, or the chat not refreshed yet), which made them look faint and broken. They now stay at full strength. If you tap one and Accessibility is off, a pop-up asks you to "Turn on Accessibility for SINNOGRAM so SINNO can see the open chat", with a button that opens Accessibility settings. If Accessibility is on but no chat is open, SINNO reads the screen once more, then says "Open a WhatsApp chat first, then tap again". A small muted line under the row says "No WhatsApp chat open" when none is detected. While a reply is being written ("Writing…") the buttons stay readable (slightly dimmed, not faded out) and ignore a second tap. The green reply pills keep white text on the same green as the rest of the app.

tools/test_quick_reply_buttons.py covers the three buttons, the Accessibility pop-up, the re-read and toast, the hint line, and that Writing… uses a readable dim instead of a 40% fade. A029–A038 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A038. The release file is SINNOGRAM_A039.apk (exactly one APK).

A038 – Instructions for the AI now save reliably, keep your unsaved edits, and use a new default that allows lists and short paragraphs.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Saving the instructions. The "Instructions for the AI" box (Settings → AI setup) was easy to think of as "not saving": coming back to Settings, or connecting an AI key, rebuilt the screen and threw away unsaved typing, and the grey Save button did nothing when the text matched what was already stored (for example after pasting the default). Unsaved text is now kept when the screen redraws, and also after a rotation or if Android restarts the app; Save stays green until you save or revert. Tapping Save when nothing has changed says "This is already the saved text" (other sections say "No changes to save"). Save now writes the prompt and waits until it is on disk, then reads it back: you only see "Saved" when the stored text matches what you wrote. An empty box stores the default text and says "Empty box – default text restored". If the write does not stick, you get an error and Save stays green. ✔ Done at the end of the section still runs this Save when there are unsaved changes.

New default instructions. The built-in text now asks for short replies (usually one to three sentences, never more than six), no markdown symbols such as ** or #, a • or 1. 2. 3. list when several items are needed, and a blank line between short paragraphs when a reply is longer than about three sentences. Answers still come only from the Sinnovate (svt.ac.tz) knowledge base, in the customer's language, with the same tax and "Ismail will follow up" rules. If you were still on the old default (the one that said "no bullet points"), it is switched to this new text once. A prompt you wrote yourself is left as it is — paste the new default over it if you want the list and paragraph rules. Replies keep line breaks, blank lines and leading • / 1. when they are sent.

tools/test_persona_save.py covers the new default, the one-time migration, drafts and savedInstanceState, the already-saved and empty-box messages, the commit-and-read-back, ✔ Done using the dirty tag, and that clean() and the send path keep lists and blank lines. A029–A037 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A037. The release file is SINNOGRAM_A038.apk (exactly one APK).

A037 – Floating icon and half screen.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Floating icon tap. A tap on the floating icon now only opens SINNOGRAM full screen, and the next tap folds it back to the icon (it no longer goes through half screen). From the half-screen panel a tap on the icon also folds back to the icon.

Half-screen button. The title bar has a new half-screen button (a square with its lower half filled), in the full-screen app and on the movable panel. It shows SINNOGRAM as a panel over the lower half of the screen, with WhatsApp visible above. The ⛶ button on that panel goes back to full screen. Half screen needs the floating icon to be on and "Display over other apps" allowed; otherwise the button says so.

Squeezing. The dotted corner of the half-screen panel now squeezes up and down as well as sideways: drag it up to make the panel shorter, down to make it taller. The panel's top edge stays where it is; drag the header to move the top edge. Scrolling inside the panel no longer takes over the drag. The size and place are remembered.

Package id and signing key are unchanged, so this installs over A036. The release file is SINNOGRAM_A037.apk (exactly one APK).

A036 – Add to group: SINNOGRAM now taps Invite when WhatsApp cannot add someone.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

When WhatsApp says "Couldn't add +255… to 1 group. You can invite them privately to join." (the person's privacy settings block adding), SINNOGRAM used to stop there and could even record the person as added. Now it recognises that message (English and Swahili), taps Invite, then taps Send on WhatsApp's invite screen, and records "invite sent" in the group report. This works without a saved invite link; the saved link is only used when WhatsApp shows no Invite button. It also waits a moment after the group list closes, because that message can appear a second later. People who were already sent an invite are still not invited twice (the "Invite when adding fails" setting still turns this off).

Package id and signing key are unchanged, so this installs over A035. The release file is SINNOGRAM_A036.apk (exactly one APK).

A035 – "How the AI should reply" is now inside Settings → AI setup.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

AI instructions moved. The box with your instructions for the AI (role, tone, language rules, what to say), its "Reset to default text" button and its own Save button now sit inside AI setup, under Main AI and Fallback, headed "✍ How the AI should reply". It is no longer a separate section on the App settings and Profile screens. Searching "how the ai", "instructions", "prompt" or "rules" opens AI setup. The AI jobs row "How the AI should reply" opens AI setup. The Quick actions and Officer tab settings, which have no AI setup, still show it as its own section. Your saved instructions are unchanged.

✔ Done on AI setup now saves both the Main AI choice and the instructions if either was edited.

Package id and signing key are unchanged, so this installs over A034. The release file is SINNOGRAM_A035.apk (exactly one APK).

A034 – Settings: dropdowns instead of big option buttons, three views (List, Cards, Steps), sort by unattended, ✔ Done / ✖ Not now on every section, and a 🔔 bell for AI problems.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Dropdowns. "Default group to add to", "Send mode", "After replying: check WhatsApp group", Group check's "Default group", "Window size", "Where the floating icon shows", "Keep answered chats" and "Pause AI length" are now dropdown boxes instead of large full-width option buttons, so a stray tap can no longer change them. A value only changes when you open the box and pick a different item. Picking Automatic for Send mode asks "Switch Send mode to Automatic?" first (Keep Manual puts it back); Save still applies Send mode, After replying, Group check, Window size and Pause AI length exactly as before.

Settings views. Under the search box there is now a View box and a Sort box (both remembered):
- List (all settings): the long page as before.
- Cards (one at a time): one section per card, like a deck. Drag the ⠿ bar at the top of the card downwards: the card slides down and fades away, and the next card comes in from behind, a little smaller and higher, and settles in front. ◀ Previous / Next ▶ and a position such as "3 / 27" are above the card.
- Steps (open one by one): numbered sections; tap a heading to open it (only one is open at a time) and use Next ▶ to go on.
- Sort: Default order, or Unattended first (sections you have not marked Done come first, done ones last). "Show only unattended" hides the sections you marked Done. A counter shows "12 of 27 done".
Every section now ends with ✔ Done (saves that section if it has unsaved changes, then marks it attended) and ✖ Not now (marks it not attended); the section title shows ✔ Done, ✖ Not now or • To do. Search works in every view: while you search, every matching section is shown and opened, and "Open" buttons bring a hidden section to the front.

🔔 AI problems bell. A small red 🔔 with a number appears in the main screen's title bar (and the floating panel's) and on every Settings screen when an AI is failing: an API key rejected or missing (HTTP 401 / 403, or 400 "API key not valid") for the main AI or a fallback AI that has a key, a saved key that looks wrong, quota used up or rate limited (429), the AI service erroring (5xx), or not reachable (timeout / no internet). A later successful reply from that AI clears it; saving a new key clears an old key problem. Tap the bell for the list: which AI, what went wrong, when (last time, first time, how many times), with Fix AI key (opens Settings → AI setup), Test again (a quick check in the background) and Dismiss. It is hidden when everything works. To see it fire, open Settings → AI setup → "Simulate rejected key"; Dismiss removes the test alert. Key values and the AI's error text are never stored or shown.

tools/test_settings_views.py and tools/test_ai_alerts.py cover the dropdowns, the Automatic confirm, the three views, sort, Done / Not now, search in every view, the failure kinds, clearing on success, the bell in both title bars and the simulate path. A029–A033 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A033. The release file is SINNOGRAM_A034.apk (exactly one APK).

A033 – "Check setup": SINNOGRAM now checks everything it needs and reminds you every time you open it until it is all done. Also clearer Settings sections.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Finish setting up SINNOGRAM (new). Every time you open the app (and when the full screen opens from the floating icon) SINNOGRAM re-checks itself. If anything is missing, one pop-up "Finish setting up SINNOGRAM" lists each missing item with its own fix button that jumps to the exact screen. When you come back, the list re-checks and gets shorter; when everything passes it closes and stops showing (no "All set" pop-up on normal opens). "Later" closes it only until the next open. It waits for the "Restore from a backup file?" card and the one-time sign-up offer, so dialogs never stack, and it never opens twice at once.

What it checks (required items cannot be hidden):
1. Notification access (required) – "Grant notification access" opens SINNOGRAM's own switch (Android 11+) or the list. On Android 13+ a second button, "Allow restricted settings", opens App info with the steps: tap ⋮ (top right) → Allow restricted settings, come back, then grant access.
2. Watch WhatsApp Business (required when WhatsApp Business is installed) – "Turn on" switches it on directly. If neither WhatsApp app is installed you only get an info line.
3. AI key (required) – the key for the AI you picked as Main AI (the same key auto-reply uses first). Missing, blank, spaces, too short or placeholder text (your…, xxx, api_key, <…>, example, …) counts as not set; it also notes if a fallback AI would answer instead. If the key looks fine SINNOGRAM tests it quietly in the background (at most once an hour) and flags it only if the AI provider rejects it. Key values are never shown or logged. "Add AI key" opens Settings at AI setup.
4. Running in the background (required) – "Allow running in background" (battery optimisation) and, if Android restricted the app, "Open App info" (Battery → Unrestricted). Samsung tip: Settings → Battery → Background usage limits → remove SINNOGRAM from Sleeping apps and Deep sleeping apps.
5. Auto-reply switch (recommended) – "Turn on Auto-reply" (only when you tap it) or "Keep off".
6. Notifications (recommended) – "Allow notifications" (the same prompt as before).
7. Display over other apps (recommended, for the floating icon) – "Allow display over other apps".
8. Accessibility (optional) – "Open Accessibility settings" (+ "Allow restricted settings" on Android 13+).
9. Account (optional) – "Sign in / Sign up".
Recommended and optional rows have "Don't ask again" (Keep off for Auto-reply), which hides only that row.

How to use Check setup by hand: Settings → Phone permissions → Check setup, or the floating-icon menu ☰ → Check setup. It shows every row again (even ones you hid), lists the passing checks with ✔, and says "All set ✔" when nothing is missing. If the floating panel is open over another app, a short toast tells you how many steps are left and where Check setup is.

Settings layout. Every setting or group on the Settings screens now has its own bold heading with spacing and a thin line above it, so "Default group to add to" and "Send mode" no longer run together. Headings were added to Auto-reply / Send mode (Auto-reply, Cloud API bot mode, AI used for replies, Add new contacts to a group, Default group to add to, Send mode, After replying: check WhatsApp group), Which chats, Waiting and Officer lists, Floating icon, Photos, Timing and limits, Group check, AI setup, Auto-reply status and the update / reply-delay rows. Search, filters and the Info-mode walkthrough work as before; a heading appears and disappears with its card.

tools/test_setup_scan.py checks the key rules, every check and button label, the first-launch order, the headings and the version. A029–A032 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A032. The release file is SINNOGRAM_A033.apk (exactly one APK).

A032 – Auto-reply status in the title bar is now an emoji: 😊 when Auto-reply is on, 😴 when it is off (messages are recorded but not answered). Both are tappable and open the Auto-reply switch. Sleeping and Quiet hours text badges are unchanged and still take priority.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Title-bar badge. The old "Auto off" text is replaced by 😴 when the Auto-reply switch is off, and the badge is no longer hidden when Auto-reply is on — it shows 😊 instead. Both emoji are on the main screen top bar and the floating bubble title bar (compact and full), sized with the app text size, with the spoken labels "Auto-reply on" and "Auto-reply off: messages recorded, not answered". Tapping either opens the Auto-reply switch in Waiting settings (the same place "Auto off" already went). The badge updates as soon as you flip the switch. Sleeping and Quiet hours stay as the same text pills and still come first when those windows are running.

tools/test_reply_status.py covers the emoji per state, that Auto-reply-on is visible, that both taps open the Auto-reply switch, and that Sleeping / Quiet hours are unchanged. A029–A031 behaviour is otherwise unchanged. Package id and signing key are unchanged, so this installs over A031. The release file is SINNOGRAM_A032.apk (exactly one APK).

A031 – your data survives a reinstall (Android backup + one full backup file), and a SINNOGRAM account (email code or Google).

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store.

Supabase dashboard steps (needed for sign-up to work; project pxukoerbpfjoxogzyvlr):
1. Authentication → Email Templates → "Magic Link" and "Confirm signup": put the code in the email body with {{ .Token }} (for example "Your SINNOGRAM code is {{ .Token }}"). Without it the email has only a link and there is no 6-digit code to type.
2. Authentication → SMTP Settings (Emails): turn on custom SMTP (your own mail server or a provider). Supabase's built-in mailer only sends a few emails per hour.
3. Authentication → URL Configuration → Redirect URLs: add sinnogram://auth-callback (needed for "Sign in with Google" to come back to the app).
4. Authentication → Sign In / Providers: Email and Google must be on (they are on now). Phone stays off; SINNOGRAM never sends SMS.

Data survives reinstall. Android Auto Backup is now on (allowBackup, backup_rules for Android ≤ 11, data_extraction_rules for cloud backup and device transfer on 12+). It keeps settings (sinno_messenger), chat histories (sinno_messenger_chats), stats (sinno_stats) and the data files: Waiting / answered (chats.json), log.jsonl, auto_reply_log.json, reply_queue.json, officer.json, group files, group_add_after_reply.json and the profile photo. Imported chat photos are left out (Android's 25 MB limit). Secrets are never backed up: AI keys, the PIN and lock state moved to their own file (sinno_secure, moved automatically on first run) and the sign-in session is in an encrypted file (sinno_auth); both are excluded.

Full backup file. Profile → Backup and restore: Save full backup to Downloads/SINNO, Share full backup (Drive, WhatsApp…), Restore from a backup file… (opens at Downloads/SINNO, checks the file, shows how many settings, chats, Waiting entries, log lines, queue items and stats it has, then Merge or Replace). Old settings-only backup files still restore. Automatic backup Off / Daily / Weekly (default Weekly) keeps the newest 3 in Downloads/SINNO.

First launch after install. If Android restored your data you see "Restored from backup" once. On a brand-new install you get "Restore from a backup file?" with Choose file and Start fresh.

Account. On first launch SINNOGRAM offers Sign in / Sign up (Later skips it; the app works without an account), and Profile has "Sign in / Sign up". Enter your email (required) and phone (optional, leave blank to skip), tap Send code, and type the 6-digit code from the email. Resend is locked for 60 s with a countdown; Change email goes back. Errors are shown plainly: wrong code, "Code expired, tap Resend", too many tries, no internet. Or tap Sign in with Google (a Chrome Custom Tab; same verified email = same account). A phone number is saved to your account details only (no SMS) and can be changed in Profile. You stay signed in (the session is renewed on each launch); Profile shows your email, phone and Sign out.

tools/test_backup_restore.py and tools/test_auth.py cover the backup rules (secrets excluded), the backup file format, import / merge / replace, the restore card, auto backup, the email-code requests and errors, the resend lock, phone normalising, Google PKCE / redirect and session refresh. A029 / A030 behaviour is unchanged. Package id and signing key are unchanged, so this installs over A030. The release file is SINNOGRAM_A031.apk (exactly one APK).

A030 – in-app "Allow SINNOGRAM to install its updates?" card, Google Play Protect guidance, A029 fixes kept.

If Google Play Protect says "App blocked" or "Unsafe app" when you install: tap More details, then Install anyway (or Install without scanning). SINNOGRAM is safe; it is just not from the Play Store. (First install from Chrome: Play Protect shows its warning before SINNOGRAM can show anything, so these two taps are done on Android's screen.)

Allow install card. Whenever an install or update needs Android's "Install unknown apps" switch and it is off, SINNOGRAM now shows its own card first: "Allow SINNOGRAM to install its updates?" with Accept / Not now. Accept sets the resume flag and opens SINNOGRAM's own "Allow from this source" switch (Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, package:tz.sinnovate.messenger; ACTION_SECURITY_SETTINGS if that screen cannot open). Turn it on, press Back, and the update continues by itself with no second tap on Install. Not now leaves "Install unknown apps is still off" with an Open setting button and no spinner. It is used by the update card Install, the banner, Install / Update now, and Settings Check for update → Update, and also from the floating icon (an overlay card; with only the floating icon running it also continues when the switch comes on; otherwise the card shows the next time the app opens). Android does not let any app turn that switch on for itself; this is the closest it allows.

Play Protect guidance. Just before the APK is handed to Android's installer SINNOGRAM shows the Play Protect tip (with "Don't show again", remembered), and the update card / Settings update section carries the same line. If the installer returns STATUS_FAILURE_BLOCKED or a failure that looks like Play Protect, the card shows "Google Play Protect blocked the install…", the same steps and a Retry button that runs the update again. A user cancel is still shown as Cancelled.

A029 fixes kept: resume after allowing unknown apps, Check for update → Update shows Starting download… first, Later hides the update card until a newer version arrives. tools/test_install_prompts.py covers the card, every entry point, Accept (flag, intent and URI), Not now, the Play Protect message and blocked handling, and regression checks for the three A029 fixes. Package id and signing key are unchanged, so this install goes over the top. The release file is SINNOGRAM_A030.apk (exactly one APK). Old clients, including A029, still see it as newer.

A029 – resume an update after allowing Install unknown apps; Check for update uses the same Starting download… spinner; Later hides the update card.

Unknown apps. If Android has not yet allowed SINNOGRAM to install updates, tapping Install (on the update card, the banner, Install / Update now, or Check for update → Update) no longer leaves a stuck "Starting download…" spinner. It opens the system "Install unknown apps" screen (ACTION_MANAGE_UNKNOWN_APP_SOURCES) and stores a resumeInstallWhenAllowed flag with a timestamp, valid for about ten minutes. The in-app status shows "Install unknown apps is still off" with an Open setting button (no spinner). On the next activity resume (any SINNOGRAM screen, via UpdateProgress.reconcile / resumeIfAllowed), if the flag is still valid and the permission is now on, the same run continues automatically through installLatest — no second tap. If the permission is still off, that clear status and Open setting button stay on screen.

Check for update. The Update button on the Settings "Check for update" dialog now calls UpdateProgress.installLatest with the fetched release, so the first painted frame is "Starting download…" plus a spinner, the same as the update card. Progress stays attached on that card.

Later. The Later button on that dialog now calls UpdateCheck.later (sets updateDismissed and cancels the update-ready notification) and rebuilds Settings, and the floating banner is refreshed, so the card and banner stay hidden until a newer version appears. Manual Check for update can still install a dismissed version.

tools/test_update_progress.py covers all three. Reply delay remains 10 seconds to 1 minute. Package id and signing key are unchanged, so this install goes over the top. The release file is SINNOGRAM_A029.apk (exactly one APK). Old clients, including A028, still see it as newer.

A028 – ask before posting when notifications are blocked, and a minimize button on the full-screen title bar.

Notification permission. When notifications are blocked for SINNOGRAM (NotificationManager.areNotificationsEnabled() is false, POST_NOTIFICATIONS is denied on Android 13 or 14, or an install / fallback / auto-reply-status channel is disabled) and the app needs to post one — install progress, the floating-tap “Tap to open” fallback, auto-reply lock-screen status, or an update ready notice — or the user just ran into the block, an in-app dialog asks “Allow notifications for SINNOGRAM?” with Yes and No. Yes: if POST_NOTIFICATIONS has never been asked, SINNOGRAM requests it; otherwise, or if the permission was permanently denied, it opens the system app-notification settings (ACTION_APP_NOTIFICATION_SETTINGS with EXTRA_APP_PACKAGE), or the channel settings when only that channel is off (ACTION_CHANNEL_NOTIFICATION_SETTINGS), falling back to the app info screen (ACTION_APPLICATION_DETAILS_SETTINGS). No dismisses the dialog and does not auto-nag again in that session, at most once per day, unless you trigger an action that needs a notification again. After you return from the system dialog or settings, if notifications are now allowed, a short “Notifications on ✓” confirmation is shown. If no activity is in front (a service context), nothing is posted raw; the app is opened through a launch-allowed path when possible, otherwise the prompt appears the next time a SINNOGRAM screen opens. tools/test_notify_prompt.py covers the rules.

Full-screen minimize. The full-screen app title bar (MainActivity, the embedded floating-panel UI) now has the same minimize control at the far right as the overlay panel. Tapping it leaves full screen and returns to the floating icon only — the same icon-only state as the third step of the icon tap cycle — without stopping the notification listener, accessibility service, or auto-reply. If the floating icon is turned off or Display over other apps is not allowed, the task is sent to the background instead (moveTaskToBack). Info mode includes the control. tools/test_header_min.py covers the wiring.

Reply delay remains 10 seconds to 1 minute. Package id and signing key are unchanged, so this install goes over the top. The release file is SINNOGRAM_A028.apk (exactly one APK). Old clients, including A027, still see it as newer.

A027 – install progress is visible from the first tap; SINNO replies on a waiting chat opened in WhatsApp; the panel's corner resize grip is back.

Install / update progress. Root cause: tapping Install / Update now called UpdateProgress.installLatest, which set the phase to FETCHING (isBusy = true) and then posted start(); start() began with if (isBusy) return, so the download never started. Only the Settings "Check for update" path called start() directly, and only when a newer versionCode existed. Opening an already-on-A026 client against an A026 tag that had been overwritten therefore looked like "nothing happened". Other contributing causes: overlay Install buttons minimized and opened Settings without starting the progress object first (a missed activity or BAL delay left no UI); the "Tap to install" update notification only ran a re-check (EXTRA_CHECK_UPDATE); notify() returned immediately when POST_NOTIFICATIONS was denied (never requested at runtime on Android 13+); persist(null) was a no-op so Installing / Failed / Cancelled were not saved across a recreate; there was no "Starting download…" or "Opening installer…" phase, so a short 1.3 MB download could finish before any bar appeared and the system installer covered the activity. Progress during an update is always the already-installed app's code.

Fix: installLatest now sets STARTING and fires "Starting download…" (spinner + notification) immediately on the tap, on the main thread, within the same call. start() is allowed to continue from STARTING/FETCHING. Every entry point (Settings Install / Update now, Check-for-update when a newer build exists, the panel Install / Update now and banner, App info Install, the update notification, Retry, and launchInstall / onNewIntent / onResume) uses this one flow. A persistent progress notification is kept up by UpdateInstallService (data-sync foreground service) and re-attaches on any activity resume. POST_NOTIFICATIONS is requested when an Activity is present. After commit, PackageInstaller reports to InstallStatusReceiver (works if Settings is not in front) and the UI shows Verifying…, Opening installer…, then Installed / Failed + Retry / Cancelled. tools/test_update_progress.py covers the isBusy/start contract, the status strings, and the entry points.

Open waiting chat. Root cause: auto-reply could only send through the notification's RemoteInput (latestAction). Opening the chat (from a Waiting row or in WhatsApp) cancelled that notification (onNotificationRemoved REASON_CLICK / APP_CANCEL), the cached action went stale or threw PendingIntent.CanceledException, and the row sat at "opened in WhatsApp, waiting for the next message" or "waiting for a WhatsApp notification to reply through" until a new message arrived. There was no fallback to the accessibility path.

Fix: when a chat with an unanswered waiting entry is open on screen (WaAccessibilityService.readOpenChat) and no live notification action exists, SINNO engages there. The AI reply is generated from the stored history plus the on-screen messages and is typed into WhatsApp's input (fillAndSend). Send is tapped only in Automatic send mode; otherwise the text is left as a draft. The floating panel and the waiting row show "SINNO is replying…". skipReason, the group hard guard (no group send without approval; Reply now counts as a tap approval), quiet hours / sleep, the ignore list, per-chat pause, and the hourly cap are all honoured. A notification reply already in flight is not doubled. If the user starts typing, SINNO backs off and marks the row "replied by you". A "Reply now" button on the floating panel targets the open chat. tools/test_screen_engage.py covers the fallback and the guards.

Resize grip. The bottom-right corner grip (diagonal arrow with dots, ic_resize) is visible again at 40 dp on the floating card and on the half-screen overlay, including the three-state icon cycle and Window size presets. Dragging updates WindowManager LayoutParams width and height live, clamped to a 240×220 dp minimum and to the screen, and the size is saved in Prefs (panelW/panelH or halfW/halfH) and restored. The grip is not on the icon or the header, so a drag is not a tap. Full-screen has no grip.

All A026 behaviour is kept: icon cycle, group approval default on (Waiting gear and General settings, confirm to turn off, per-group allow, hard send guard), tab-scoped gear, profile menu plus General settings, live text-size preview, tappable Save buttons, hide groups from Waiting, add-to-group after 1:1 auto-reply with persisted results and a 4-hour retry, high-contrast waiting reasons, and hiding or minimizing the floater does not stop the notification listener, accessibility service, or auto-reply.

Reply delay remains 10 seconds to 1 minute. Package id and signing key are unchanged, so this install goes over the top. The release file is SINNOGRAM_A027.apk (exactly one APK). Old clients, including A019 and A026, still see it as newer.

A026 – the floating icon cycles full screen, half-screen panel and icon; Waiting gear is filtered; group chats can stay off Waiting; Settings text re-scales as you tap ▼ ▲.

Save buttons. On A025 the section Save buttons often did not respond to taps. Two causes: (1) the A025 Info-mode walkthrough layer is a full-screen overlay on Settings; if it was not fully taken down (the attach path could return early and skip hiding it), its card sat at the bottom of the screen on top of the Save buttons and swallowed the tap. The layer is now always hidden and set not clickable when Info mode is off. (2) The Save button is meant to stay grey and disabled until that section changes, then go grey again after a successful save — but some sections (notably Text size after a live ▼ ▲ preview, which rebuilds the page) recorded the already-previewed value as the saved baseline, so the button never became enabled. The baseline is now the last committed value, so Save turns green and is tappable until you save. After a successful save the button shows "Saved" briefly, then a grey "Save" until you edit that section again.

Add to group after auto-reply. When an auto-reply is actually sent to a 1-to-1 chat, SINNO automatically queues the existing Check WhatsApp group flow (no tap needed). It looks for the number in either SINNOVATE group and adds them only if they are in neither, to the default group (SINNOVATE INSTITUTE GROUP 2 unless you change it in the Waiting/auto-reply gear). Group chats are skipped. The work runs one contact at a time and waits if another group check or UI automation is already running. A persisted per-sender result is stored: ADDED, ALREADY_MEMBER, or FAILED_OR_NOT_ADDED. After the next auto-reply, ADDED and ALREADY_MEMBER are skipped; a missing record or a failed / not-added result runs the check again, at most once per sender per four hours. Each attempt (added / already member / failed or deferred) is written to the auto-reply attempt log, never with API keys. Sleep and quiet hours defer the queue until the window ends. A new switch, "Add new contacts to group after auto-reply", is on by default in Auto-reply / Send mode (Waiting gear).

Group auto-reply safety. Root cause: a WhatsApp group was treated as a 1-to-1 chat whenever the notification lacked EXTRA_IS_GROUP_CONVERSATION or a conversation title (common on a single new message, summaries, catch-up, and restored ReplyQueue jobs). skipReason only blocked groups when that weak flag was set AND the global groups switch was off, and answerNow / force-send skipped skipReason entirely. Fix: group detection now uses the MessagingStyle flag, conversation title, distinct senders, “Name: text” lines, @g.us shortcut/tag JIDs, the chat’s stored group flag (sticky once true), and accessibility group markers; when the evidence is unclear, the chat is treated as a group. A group message is never auto-sent by default. It appears on Waiting as “Group – needs approval” with Approve & send / Edit / Dismiss. A per-group “Allow auto-reply for this group” switch (default off, confirm dialog) is a standing approval for that group only. The global “Reply in group chats” switch alone never sends. A new switch, “Require my approval for group replies” (default on), lives in the Waiting gear and in General settings; turning it off needs a confirm dialog, after which groups may be auto-replied only if the groups switch is also on (still subject to the ignore list, quiet hours and sleep). A hard guard runs immediately before every send (notification RemoteInput, catch-up, Answer all, the force path) and logs “blocked group auto-reply” if the send was not approved by a tap or allow-listed (or, when approval is off, if groups are off). Queued group ReplyJobs are purged on upgrade. The post-auto-reply add-to-group check still skips group chats. tools/test_group_guard.py covers detection and the send rule.

Waiting reason contrast. The status/reason line on Waiting rows (for example “waiting for a WhatsApp notification…”) is no longer faint grey. It is dark, semi-bold, full opacity, and high-contrast (WCAG AA+) on both unanswered (dark red) and replied (dark green) rows.

Manual reply from Waiting. Opening a chat from the Waiting list (panel or Unanswered) watches the open WhatsApp chat for a few minutes. When you send a reply yourself, the row turns green “replied by you” immediately. A manual reply does not pause auto-reply unless you turn on “Pause auto-reply after I reply myself” (default off, in the Waiting gear). Any pending auto-reply to the message you just answered is still cancelled. The same no-pause default applies to manual replies detected later from a notification.

Floating icon cycle. Tap the icon to walk through three states, decided from the real situation each time (not a stored counter), so Back or Home cannot get it out of sync. Icon only opens SINNOGRAM full screen (MainActivity, the same A024 PendingIntent path and "Tap to open" notification fallback). Full screen (a SINNOGRAM activity is resumed) sends the task behind with moveTaskToBack (for example back to WhatsApp) and shows the same panel UI and current tab as a half-screen overlay over that app. The saved window-size preference is not changed; only this cycle step uses half. The floating icon stays on top so it can be tapped again. Half-screen (activity not in front) closes the panel and leaves only the icon; the activity stays in the back. Auto-reply, the listener, waiting chats, timers and other background work are not stopped, paused or reset. From the half-screen panel, an Expand to full screen control in the header, or a double-tap on the header, restores the full-screen app. Foreground is tracked with a resumed-activity counter on the Application (ActivityLifecycleCallbacks), not usage stats. Taps closer than 300 ms, and a tap while the full-screen activity is still mid-launch, are ignored. Drag, drag-to-X and the long-press rule are unchanged. Help: "Tap: open full screen → half screen → close". tools/test_bubble_cycle.py covers the state decision.

Waiting gear (A025 bug). Root cause: the title-bar gear did call openFilter with the current tab, but Settings is singleTop and was often already running as the full, unfiltered screen. The new intent's filter extra was stored in onNewIntent and then ignored: onNewIntent never called build(), and build() did not re-read the extra from the current intent, so the old all-sections layout stayed on screen. Fix: the filter extra is always written (including an empty value for the full screen), build() always reads it from the current intent, onNewIntent rebuilds immediately, and the launch uses SINGLE_TOP|CLEAR_TOP (NEW_TASK only when there is no Activity). The Waiting gear now shows only: auto-reply / send mode, auto-reply status, reply delay and pause, which chats (groups switch, the new hide-groups option, ignore / reply-only lists), quiet hours, sleep, customers waiting, list options, and "All settings in Profile →". Nothing app-wide (text size, updates, AI, floating icon, …). tools/test_tab_settings.py checks this mapping for every tab.

Hide group chats from Waiting. A new option, "Hide group chats from Waiting when groups are off" (default on), sits next to the Reply in group chats switch in the Waiting gear. When it is on and groups are off, new group messages are still logged (IN/SKIP) but are not added to the waiting list; existing stored group chats are hidden from waiting(), waitingUnanswered(), badges and counts; catch-up and the persisted reply queue skip them. Turn the option off to see group chats in Waiting even when auto-reply in groups is off.

Long reasons. Waiting rows and Unanswered cards were truncating reasons such as "waiting for a WhatsApp notification to re…". A tap or a long press on the reason shows the full text in a dialog.

Profile menu. A025 had the profile icon skip the menu and open app-wide settings directly. The icon again opens the same profile menu as before, with every previous option unchanged and in the same order (profile setup, lock / PIN, sign in, daily stats, working hours, export, backup, restore, and the coming-soon items). One new entry, "General settings", opens the app-wide settings (text size, window, floating icon, sleep, AI, updates, and the rest).

Text size live preview. The control is ▼ and ▲ (one step per press) plus presets. Each press immediately re-scales every label and button on the Settings page itself, so the relative size change is visible without leaving and coming back. Scroll position is kept. Tap Save to keep the size (same Save-per-section rule as before).

Reply delay remains 10 seconds to 1 minute. Package id and signing key are unchanged, so this install goes over the top. The release file is SINNOGRAM_A026.apk (exactly one APK). Old clients, including A019, still see it as newer.
