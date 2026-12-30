#!/usr/bin/env python3
"""
File: tools/test_message_link_b19.py
Purpose: SIN-A30 (B19) – checks without a phone that a message handed over by a link can never go by itself.
What it does: Reads the Kotlin source: the door only keeps and shows, the sending screen is closed to other apps, one place starts a sending
              and it stands behind the button Send, and "sent" is said only after the verdict. Runs the real rules
              (tools/kotlin-checks/MessageLinkCheck.kt) when kotlinc is installed.
Run: python3 tools/test_message_link_b19.py      Created: 2026-12-30 (B19)
"""
import pathlib, re, shutil, subprocess, sys, tempfile
R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
code = lambda s: re.sub(r"(?m)(?<![:\"])//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
rules, box, door, act, snd = (code(rd(p)) for p in ("sendlink/MessageLinkRules.kt", "sendlink/MessageBox.kt", "sendlink/MessageLinkActivity.kt", "sendlink/MessageSendActivity.kt", "sendlink/MessageSender.kt"))
man = (R / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
bad = []
def ok(c, s):
    if not c: bad.append(s)
# the door
for w in ("CustomerSender", "WaOpen", "fillAndSend", "getStringExtra", "ACTION_SEND"):
    ok(w not in door, "the door does not use " + w)
ok("MessageLinkRules.parse(" in door and "MessageBox.add(" in door, "the door reads by the rules and keeps")
m = re.search(r'android:name="\.MessageLinkActivity"(.*?)</activity>', man, re.S).group(1)
ok('android:scheme="sinnogram"' in m and 'android:host="send-message"' in m and m.count("<data") == 1 and "BROWSABLE" in m, "one link only: sinnogram://send-message")
ok(re.search(r'android:name="\.MessageSendActivity"\s+android:exported="false"', man), "the screen that sends is closed to other apps")
# one place starts a sending, behind the button
uses = [p.name for p in S.rglob("*.kt") for _ in re.finditer(r"MessageSender\.start\(", p.read_text(encoding="utf-8"))]
ok(uses == ["MessageSendActivity.kt"], "one place starts a sending: " + str(uses))
ok(len(re.findall(r"(?<!fun )\bsend\(m\)", act)) == 1 and re.search(r'button\(this, "Send to .*?\) \{ send\(m\) \}', act), "only the button Send leads there")
ok("filterTouchesWhenObscured = true" in act and "shownAt < 800L" in act, "no press through another window, none by surprise")
ok("say(m.text)" in act and "maxLines" not in act and "ellipsize" not in act, "the whole text is shown")
ok(act.index("say(m.text)") < act.index("sendWith(s, m, app)"), "the button stands under the text")
ok(act.index("if (prefs.locked)") < act.index("one(c, it)"), "locked with the PIN: nothing is shown")
ok("Any app or web page can open such a link" in act, "it says who can open such a link")
# before and after
one = snd[snd.index("fun start("):]
start = one[:one.index("private fun follow(")]
for w in ("if (running || CustomerSender.running)", "PhotoReminder.locked(app)", "WaAccessibilityService.instance == null", "PhotoReminder.inCall(app)", "ChatScan.busy", "PhotoReader.busy", "shared(app, name)", "inQuietHours(prefs)", "MessageBox.TRYING"):
    ok(w in start and start.index(w) < start.index("CustomerSender.startText("), "checked before WhatsApp opens: " + w)
ok(one.count("MessageBox.sent(") == 1 and re.search(r"Verdict\.SENT -> \{\s*said = .*\s*MessageBox\.sent\(app, item\)", one), "sent only after the verdict SENT")
ok("listOf(AudiencePools.Member(saved, item.number))" in start and start.count("startText(") == 1, "one person at a time, through the app's own sender")
ok("MessageBox.delete" not in snd, "a message that did not go is never thrown away")
ok("st == TRYING && !MessageSender.running" in box and "if (lost) UNSURE" in box, "stopped in the middle: not certain, never sent")
ok("noBackupFilesDir" in box and '"text"' not in box[box.index("fun sent("):], "private file; of a sent message only a fingerprint stays")
ok("MAX_TEXT = 1500" in rules and "MAX_WAITING = 10" in rules, "the limits")
# the way there
fb = rd("overlay/FloatingBubble.kt")
ok(fb.count("if (toSend > 0)") == 2, "the row stands in both Tools lists, only while one waits")
ok('"messages_to_send" -> MessageSendActivity.open(c)' in rd("ui/SearchNav.kt") and '"screen:messages_to_send"' in rd("ui/SearchIndex.kt"), "found in Search")
ok("sinnogram://send-message?m=" in (R / "docs/message-from-svt.md").read_text(encoding="utf-8"), "the form of the link is written down for SVT")
k = shutil.which("kotlinc")
if k:
    with tempfile.TemporaryDirectory() as td:
        jar = td + "/m.jar"
        r = subprocess.run([k, *map(str, (S / "groups/GroupShareFormat.kt", S / "groups/SvtLink.kt", S / "sendlink/MessageLinkRules.kt", R / "tools/kotlin-checks/MessageLinkCheck.kt")), "-include-runtime", "-d", jar], capture_output=True, text=True)
        ok(r.returncode == 0, "kotlinc: " + r.stderr[-400:])
        if r.returncode == 0:
            j = subprocess.run(["java", "-jar", jar], capture_output=True, text=True); ok(j.returncode == 0, j.stdout[-600:]); print(j.stdout.strip())
else: print("note: kotlinc not installed; the real rules were not run")
if bad:
    print("FAILED:"); [print(" -", x) for x in bad]; sys.exit(1)
print("B19 message from SVT: all checks passed")
