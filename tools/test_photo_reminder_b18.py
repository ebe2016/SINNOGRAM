#!/usr/bin/env python3
"""
File: tools/test_photo_reminder_b18.py
Purpose: SIN-A28 (B18) – checks the photo reminder against the approved drawing ver004 without a phone.
What it does: Reads the Kotlin source: defaults, the two sounds, what the lock screen shows, that the reader never types or sends, that a
              view-once photo is never opened, how a photo reaches the AI, and that the screens, help and search entries exist.
              The rules themselves run in tools/kotlin-checks/PhotoReminderCheck.kt.
Run: python3 tools/test_photo_reminder_b18.py      Created: 2026-12-30 (B18)
"""
import pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
rules, sound, rem, reader, act = (rd("photos/" + n + ".kt") for n in ("PhotoReminderRules", "PhotoSound", "PhotoReminder", "PhotoReader", "PhotoReminderActivity"))
lis, acc, prefs, helps, app = rd("engine/WaListenerService.kt"), rd("engine/WaAccessibilityService.kt"), rd("core/Prefs.kt"), rd("ui/HelpTexts.kt"), rd("core/App.kt")
man = (R / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
code = lambda s: re.sub(r"//.*", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
bad = []
def ok(c, s):
    if not c: bad.append(s)
for k in ('bool("pr_on", true)', 'bool("pr_arrive", true)', 'int("pr_every", 60)', 'str("pr_from", "07:00")', 'str("pr_until", "22:00")', 'bool("pr_repeat", false)', 'str("pr_lock", "both")', 'str("pr_open", "deep")', 'str("pr_voice", "sw")', 'str("pr_silent", "silent")'):
    ok(k in prefs, "default as drawn: " + k)
ok("Note(1175.0, 0.0, 0.14, 0.35), Note(1175.0, 0.24, 0.14, 0.35)" in sound and "Note(196.0, 0.0, 0.9, 0.5)" in sound, "the two sounds of the drawing")
ok('Locale("sw", "TZ")' in sound and "Locale.ENGLISH" in sound, "Swahili voice, else English")
show = rem[rem.index("    fun show("):rem.index("// The alarm and the Later button")]
ok(".name" not in show.replace("PhotoUnlockActivity::class", "") and "VISIBILITY_PUBLIC" in show, "the notification shows how many, never who")
ok('"Unlock"' in show and '"Later"' in show, "Unlock and Later")
ok("ACTION_USER_PRESENT" in rem and "PhotoReminder.start(this)" in app, "starts after the unlock")
ok("setAndAllowWhileIdle" in rem and "sleeping(p)" in rem, "the schedule; silent at night")
q = rem[rem.index("private fun save("):rem.index("// A chat you answered")]
ok(q.count('.put("') == 7 and "images" not in q, "the list keeps no pictures")
ok("const val COUNTDOWN = 5" in reader and '"Start now"' in reader and '"Not now"' in reader and '"Stop"' in reader, "five seconds, Start now, Not now, Stop")
ok("ACTION_OUTSIDE" in reader and "FLAG_WATCH_OUTSIDE_TOUCH" in reader, "a touch stops it")
for w in ("fillAndSend", "setSearchText", "ACTION_SET_TEXT", ".send(", "writeText", "openFileOutput"):
    ok(w not in code(reader), "the reader never types, sends or keeps a file: " + w)
ok("GroupReadSession.reading" in reader and "ChatScan.busy" in reader and "inCall(app)" in reader, "does not start during other work or a call")
ok("PhotoReminderRules.mayOpen(ids, words)" in acc and '"view_once"' in rules, "a view-once photo is never opened")
ok("photoFromAnotherChat" in reader and "l.size > 1" in reader, "a saved file is used only when it is certain whose it is")
ok("PhotoReminder.note(this, p.chatKey" in lis and lis.count("PhotoReminder.drop(this, p.chatKey)") == 2, "a photo not read is noted; a photo read is dropped")
an = lis[lis.index("fun answerPhotos("):lis.index("private fun parkPhotoAnswer(")]
ok("scheduleStoreChat(" in an and "force" not in an, "the answer goes the usual way with every rule")
ok(lis.count("parkPhotoAnswer(p, text)") == 2, "an answer that cannot be sent waits on the Officer list")
ok(lis.count("ChatScan.busy || PhotoReader.busy") == 2, "no other reply starts while the reader walks through chats")
for a in ("PhotoReminderActivity", "PhotoUnlockActivity", "PhotoReminderReceiver"):
    m = re.search(r'android:name="\.' + a + r'"\s+android:exported="false"', man); ok(m, a + " declared, closed to other apps")
for w in ("Remind me to unlock", "When a photo arrives", "Extra repeat", "Phone locked", "Phone open", "Phone on silent", "Try the sounds", "Or at times I choose", "+ Add a time", "Save"):
    ok(w in act, "on the screen: " + w)
for k in sorted(set(re.findall(r'"(pr_[a-z_]+)"', act))):
    ok(helps.count(f'"{k}" to "') == 2, "help for " + k)
ok('"screen:photo_reminder"' in rd("ui/SearchIndex.kt") and '"photo_reminder" -> PhotoReminderActivity.open(c)' in rd("ui/SearchNav.kt") and "PhotoReminderActivity.open(this)" in rd("settings/SettingsActivity.kt"), "found in Settings and in Search")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B18 photo reminder: all checks passed")
