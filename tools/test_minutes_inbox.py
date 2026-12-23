#!/usr/bin/env python3
"""
File: tools/test_minutes_inbox.py
Purpose: IN-002 – Ismail's minutes inbox in SINNOGRAM (beside the WhatsApp Inbox).
What it does: Mirrors MinutesInbox.kt grouping, highlight, reply-as-new-minute and close rules; checks the
              sample threads follow the minute format; checks live connection stays off; checks wiring
              (screen, drawer, Home, Search, notification tap-through, manifest) and that the WhatsApp
              Inbox tabs are unchanged.
Run: python3 tools/test_minutes_inbox.py
Created: 2026-12-23
"""
import os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/java/tz/sinnovate/messenger")

def rd(n):
    return open(os.path.join(SRC, n), encoding="utf-8").read()

MI = rd("minutes/MinutesInbox.kt")
SRC_IF = rd("minutes/MinutesInboxSource.kt")
SAMPLE = rd("minutes/SampleMinutesSource.kt")
LIVE = rd("minutes/LiveMinutesSource.kt")
NOTIFY = rd("minutes/MinutesInboxNotify.kt")
ACT = rd("minutes/MinutesInboxActivity.kt")
UI = rd("minutes/MinutesInboxUi.kt")
FB = rd("overlay/FloatingBubble.kt")
NS = rd("ui/NavShell.kt")
HELP = rd("ui/HelpTexts.kt")
IDX = rd("ui/SearchIndex.kt")
NAV = rd("ui/SearchNav.kt")
APP = rd("core/App.kt")
MAN = open(os.path.join(ROOT, "app/src/main/AndroidManifest.xml"), encoding="utf-8").read()
GR = open(os.path.join(ROOT, "app/build.gradle.kts"), encoding="utf-8").read()
GS = open(os.path.join(ROOT, "tools/apps-script/MinutesInbox.gs"), encoding="utf-8").read()

fails = []
def ok(c, m):
    if not c:
        fails.append(m)

OWNER = "Ismail"
STATUS_OPEN = "Open"
STATUS_AWAITING = "Awaiting Ismail"
STATUS_APPROVED = "Closed - Approved"
STATUS_REJECTED = "Closed - Rejected"

def is_closed(status):
    s = status.strip()
    return s.lower() in (STATUS_APPROVED.lower(), STATUS_REJECTED.lower()) or s.lower().startswith("closed")

def is_owner(name):
    return name.strip().lower() == OWNER.lower()

def needs_ismail_thread(next_actor, status):
    if is_closed(status):
        return False
    return is_owner(next_actor) or status.strip().lower() == STATUS_AWAITING.lower()

def needs_ismail_minute(to, next_actor, status):
    if is_closed(status):
        return False
    return is_owner(to) or is_owner(next_actor) or status.strip().lower() == STATUS_AWAITING.lower()

def group(rows):
    keyed = any(r.get("threadKey") for r in rows)
    by_subject = (not keyed) and any(r.get("subject") for r in rows)
    buckets = {}
    order = []
    auto = 0
    current = ""
    for row in rows:
        if keyed and row.get("threadKey"):
            key = row["threadKey"].strip()
        elif by_subject and row.get("subject"):
            key = "subject:" + row["subject"].strip().lower()
        elif row.get("minuteNo", 1) <= 1 or not current:
            auto += 1
            current = "thread-%d" % auto
            key = current
        else:
            key = current
        if key not in buckets:
            buckets[key] = []
            order.append(key)
        buckets[key].append(row)
    return [(k, buckets[k]) for k in order]

def next_minute_no(minutes):
    return (max((m["minuteNo"] for m in minutes), default=0) + 1)

# ---- mirrored rules ----
ok(needs_ismail_thread("Ismail", STATUS_OPEN), "next actor Ismail needs him")
ok(needs_ismail_thread("Claude", STATUS_AWAITING), "Awaiting Ismail needs him even if next actor text differs")
ok(not needs_ismail_thread("Claude", STATUS_OPEN), "Claude's turn does not highlight")
ok(not needs_ismail_thread("Ismail", STATUS_APPROVED), "closed approved does not need him")
ok(needs_ismail_minute("Ismail", "Claude", STATUS_OPEN), "minute addressed to Ismail needs him")
ok(not needs_ismail_minute("Claude", "Claude", STATUS_OPEN), "minute for Claude does not notify")

rows = [
    {"threadKey": "", "subject": "Welcome", "minuteNo": 1},
    {"threadKey": "", "subject": "Welcome", "minuteNo": 2},
    {"threadKey": "", "subject": "Hours", "minuteNo": 1},
]
g = group(rows)
ok(len(g) == 2 and len(g[0][1]) == 2 and g[1][0].startswith("subject:"), "group by subject when no thread id")

rows2 = [
    {"threadKey": "", "subject": "", "minuteNo": 1},
    {"threadKey": "", "subject": "", "minuteNo": 2},
    {"threadKey": "", "subject": "", "minuteNo": 1},
]
g2 = group(rows2)
ok([k for k, _ in g2] == ["thread-1", "thread-2"], "without ids, minute 1 starts a new thread")

rows3 = [
    {"threadKey": "alpha", "subject": "A", "minuteNo": 1},
    {"threadKey": "beta", "subject": "B", "minuteNo": 1},
    {"threadKey": "alpha", "subject": "A", "minuteNo": 2},
]
g3 = group(rows3)
ok(len(g3) == 2 and len(dict(g3)["alpha"]) == 2, "group by thread key when present")
ok(next_minute_no(dict(g3)["alpha"]) == 3, "reply uses the next minute number")

# T-001 is optional: grouping still works when the sheet uses other keys or none
ok("T-001" not in MI.split("fun group")[1].split("fun summaryLine")[0], "grouping does not require T-001")

# ---- source mirrors ----
ok("fun needsIsmail(thread: Thread)" in MI and "STATUS_AWAITING" in MI, "needsIsmail matches")
ok("fun newReply(" in MI and "fun newClose(" in MI, "reply and close build a new minute")
ok("require(!isClosed(thread.status))" in MI, "closed threads reject a new reply")
ok("fun isLegacyInboxHeader" in MI and "inbox id" in MI, "legacy inbox header detected")
ok("const val LIVE_CONNECTION_ENABLED: Boolean = false" in SRC_IF, "live connection disabled by default")
ok("SampleMinutesSource" in SRC_IF, "sample source is the default")
ok("https://example.invalid/records/sample-welcome" in SAMPLE, "sample source links are fictional")
ok("IN-001" not in SAMPLE and "1lZEX9aFOSAx" not in SAMPLE and "1lZEX9aFOSAx" not in LIVE, "no live sheet id or IN-00x rows in the app sources")
ok("old minutes" in UI.lower() or "Old minutes stay" in UI, "UI says old minutes stay")
ok("appendMinute" in UI and "closeThread" in UI, "UI reply and close go through the data source")
ok("Close – Approved" in UI and "Close – Rejected" in UI, "Ismail can close Approved or Rejected")
ok("Your turn" in UI, "threads that need Ismail are highlighted")
ok("Source record:" in UI, "thread shows the source record link")
ok("From ${m.from}" in UI and "To ${m.to}" in UI, "minutes show From and To")
ok("Minute ${m.minuteNo}" in UI and "m.at" in UI, "minutes show number and date/time")
ok("m.nextActor" in UI and "m.status" in UI, "minutes show next actor and status")

# notification + tap-through
ok("MinutesInboxActivity::class.java" in NOTIFY and "EXTRA_THREAD" in NOTIFY, "notification opens MinutesInboxActivity")
ok("putExtra(EXTRA_THREAD, thread.key)" in NOTIFY, "notification carries the thread key")
ok("needsIsmail(thread)" in NOTIFY and "needsIsmail(last)" in NOTIFY, "notify when a thread or minute needs Ismail")
ok("openFrom(intent)" in ACT and "openThread(key)" in ACT, "activity opens the thread from the notification extra")
ok("VISIBILITY_PRIVATE" in NOTIFY, "lock screen hides the minute text")

# placement: beside WhatsApp Inbox, not inside it
ok('val INBOX_TABS = listOf(TAB_WAITING, TAB_OFFICER, TAB_HANDLED, TAB_LEADS)' in NS, "WhatsApp Inbox tabs unchanged")
ok("TAB_MINUTES" not in NS, "minutes inbox is not a WhatsApp Inbox tab")
ok('"drawer_minutes_inbox"' in FB and "MinutesInboxActivity.open(host)" in FB, "modules drawer opens the minutes inbox")
ok("home_minutes" in FB and "minute thread" in FB, "Home card opens the minutes inbox")
ok('"screen:minutes_inbox"' in IDX and '"minutes_inbox" -> MinutesInboxActivity.open(c)' in NAV, "Search opens the minutes inbox")
ok('android:name=".MinutesInboxActivity"' in MAN, "activity declared")
ok("MinutesInboxNotify.schedule(this)" in APP, "notification check scheduled on app start")
ok('MINUTES_URL' in GR and "SINNOGRAM_MINUTES_URL" in GR, "live URL comes from the build environment")
ok("LIVE_CONNECTION_ENABLED" in LIVE and "refuseIfOff" in LIVE, "live source refuses while disabled")
ok("sh.appendRow(row)" in GS and ".setValues(" not in GS, "Apps Script appends and never rewrites rows")
ok("original inbox layout" in GS, "Apps Script refuses the original inbox layout")
ok("NOT DEPLOYED" in GS, "Apps Script is not deployed")

for n, s in [
    ("minutes/MinutesInbox.kt", MI),
    ("minutes/MinutesInboxSource.kt", SRC_IF),
    ("minutes/SampleMinutesSource.kt", SAMPLE),
    ("minutes/LiveMinutesSource.kt", LIVE),
    ("minutes/MinutesInboxNotify.kt", NOTIFY),
    ("minutes/MinutesInboxActivity.kt", ACT),
    ("minutes/MinutesInboxUi.kt", UI),
]:
    ok(s.startswith("/*") and "Purpose:" in s[:400] and "Created: 2026-12-23" in s[:800], n + " header")

for k in ("drawer_minutes_inbox", "home_minutes"):
    ok(HELP.count('"%s" to' % k) >= 1, "help text " + k)

if fails:
    print("FAIL test_minutes_inbox:")
    for f in fails:
        print("  -", f)
    sys.exit(1)
print("PASS test_minutes_inbox")
