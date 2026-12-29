#!/usr/bin/env python3
"""IN-186 / IN-188: WhatsApp group info. Mirrors GroupShareFormat.kt and GroupReadParse.kt with fictional
data, and checks the wiring: side menu Messages › Tools, consent every visit, in-memory only, share sheet,
manual fallback, WhatsApp / WhatsApp Business scope. The Kotlin rules also run in
tools/kotlin-checks/GroupShareFormatCheck.kt when kotlinc is present.
Created: 2026-12-29"""
import pathlib, re, shutil, subprocess, sys, tempfile

R = pathlib.Path(__file__).resolve().parent.parent
S = R / "app/src/main/java/tz/sinnovate/messenger"
rd = lambda p: (S / p).read_text(encoding="utf-8")
strip = lambda s: re.sub(r"(?m)(?<!:)//.*$", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
bad = []

def ok(c, s):
    if not c:
        bad.append(s)

# ---- mirror of GroupShareFormat.kt ----
EM = "\u2014"
SEP = " " + EM + " "

def normalize_number(raw):
    s = (raw or "").strip()
    if not s:
        return ""
    d = "".join(ch for ch in s if ch.isdigit())
    if len(d) < 7:
        return ""
    if len(d) == 10 and d.startswith("0"):
        return "+255" + d[1:]
    if len(d) == 12 and d.startswith("255"):
        return "+" + d
    if len(d) == 9 and (d.startswith("6") or d.startswith("7")):
        return "+255" + d
    if s.startswith("+") and 8 <= len(d) <= 15:
        return "+" + d
    if 8 <= len(d) <= 15 and not any(ch.isalpha() for ch in s):
        return "+" + d
    return ""

def looks_like_number(raw):
    s = (raw or "").strip()
    if not s:
        return False
    if not all(ch.isdigit() or ch in "+ -().\u00A0\u202A\u202C" for ch in s):
        return False
    return sum(ch.isdigit() for ch in s) >= 7

def member_line(name, number):
    n = (name or "").strip() or "Unknown"
    return n + SEP + normalize_number(number)

def share_text(group, members):
    title = (group or "").strip() or "Untitled group"
    lines = ["Group: " + title]
    for name, number in members:
        lines.append(member_line(name, number))
    return "\n".join(lines)

ok(normalize_number("0700000001") == "+255700000001", "local 0-prefix becomes +255")
ok(normalize_number("+255 700 000 001") == "+255700000001", "spaced international")
ok(normalize_number("255700000001") == "+255700000001", "255 without plus")
ok(normalize_number("700000001") == "+255700000001", "nine-digit Tanzania mobile")
ok(normalize_number("") == "" and normalize_number("Amina Test") == "", "never invents a number")
ok(member_line("Amina Test", "0700000001") == "Amina Test — +255700000001", "em dash with spaces")
ok(member_line("Juma Sample", "") == "Juma Sample — ", "missing number stays empty after the dash")
text = share_text("Test Group Arusha", [
    ("Amina Test", "0700000001"),
    ("Juma Sample", ""),
    ("Neema Demo", "+255700000003"),
])
lines = text.split("\n")
ok(lines[0] == "Group: Test Group Arusha", "line 1 is Group: name")
ok(lines[1] == "Amina Test — +255700000001", "first fictional member")
ok(lines[2] == "Juma Sample — ", "member with no number")
ok(lines[3] == "Neema Demo — +255700000003", "third fictional member")
ok("Read a WhatsApp group" not in text, "old label is not in the share text")

# ---- mirror of GroupReadParse.kt ----
SKIP = {
    "add members", "add participant", "you", "view all", "see all", "group info", "admin", "group admin"
}

def skip_label(raw):
    t = (raw or "").strip().lstrip("~").strip().lower()
    if not t:
        return True
    if t in SKIP:
        return True
    if re.match(r"^\d+\s+(participants|members|washiriki)$", t):
        return True
    return t.startswith("view all") or t.startswith("see all")

def member_from_row(name, detail=""):
    name_raw = (name or "").strip().lstrip("~").strip()
    detail = (detail or "").strip()
    if not name_raw and not detail:
        return None
    if skip_label(name_raw) and not looks_like_number(name_raw):
        return None
    name_is_num = looks_like_number(name_raw)
    detail_is_num = looks_like_number(detail)
    number = normalize_number(detail) if detail_is_num else (normalize_number(name_raw) if name_is_num else "")
    if name_raw and not name_is_num:
        shown = name_raw
    elif name_is_num:
        shown = name_raw
    else:
        shown = name_raw or detail
    if not shown:
        return None
    return shown, number

ok(member_from_row("Add members") is None, "Add members is not a person")
ok(member_from_row("You") is None, "You is not listed as a member")
got = member_from_row("Amina Test", "+255 700 000 001")
ok(got == ("Amina Test", "+255700000001"), "saved name plus visible number")
got = member_from_row("+255 700 000 002")
ok(got[1] == "+255700000002", "unsaved row that is a number")

# ---- source wiring ----
FMT, PARSE, SES, CON, READ, UI = (strip(rd(p)) for p in (
    "groups/GroupShareFormat.kt", "groups/GroupReadParse.kt", "groups/GroupReadSession.kt",
    "groups/GroupContacts.kt", "groups/GroupMemberReader.kt", "groups/GroupReadActivity.kt"))
FB = strip(rd("overlay/FloatingBubble.kt"))
A11Y = strip(rd("engine/WaAccessibilityService.kt"))
HELP = rd("ui/HelpTexts.kt")
IDX = rd("ui/SearchIndex.kt")
NAV = rd("ui/SearchNav.kt")
MAN = (R / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
STR = (R / "app/src/main/res/values/strings.xml").read_text(encoding="utf-8")

ok("fun text(" in FMT and "Group: " in FMT and "\\u2014" in FMT, "formatter lives in GroupShareFormat")
ok("beginVisit()" in UI and "GroupReadSession.agree()" in UI, "consent is asked on every visit")
ok("I agree" in UI and "Nothing is uploaded by SINNOGRAM" in UI, "consent says what is read and that nothing is uploaded")
ok("WhatsApp group info" in UI and 'TITLE = "WhatsApp group info"' in UI, "screen title is WhatsApp group info")
ok("Read a WhatsApp group" not in UI and "Read a WhatsApp group" not in FB, "old label is gone from the screens")
ok('menuHeading("Messages")' in FB and 'menuHeading("Tools")' in FB, "side menu has Messages then Tools")
ok('menuItem("WhatsApp group info"' in FB, "side menu action is WhatsApp group info")
ok("chatsTools(b)" in FB, "Chats (messaging) screen also shows the Tools group")
ok("Intent.ACTION_SEND" in UI and 'setType("text/plain")' in UI and "Intent.createChooser" in UI, "system share sheet")
ok("Add from phone contacts" in UI and "Type name and number" in UI, "manual fallback")
ok("getSharedPreferences" not in SES and "Prefs" not in SES, "session is not stored in Prefs")
ok("http" not in SES.lower() and "Supabase" not in SES and "LogSync" not in SES, "session never uploads")
ok("com.whatsapp" in READ or "WaListenerService.WA" in READ, "reader is scoped to WhatsApp packages")
ok("GroupReadSession.reading" in A11Y and "harvest" not in A11Y, "the service itself reads no people; only the tick on the bar does")
ok("READ_CONTACTS" in MAN, "contacts permission already declared")
ok('android:name=".GroupReadActivity"' in MAN and 'android:exported="false"' in MAN.split("GroupReadActivity")[1][:200],
   "screen is private to the app")
ok("WhatsApp group info" in STR, "accessibility description names WhatsApp group info")
ok('"drawer_group_info"' in HELP and "WhatsApp group info" in HELP, "help text uses the new label")
ok("screen:group_info" in IDX and '"group_info" -> GroupReadActivity.open' in NAV, "search opens the tool")
ok("Amina Test" in UI and "Test Group Arusha" in UI, "debug demo uses fictional names only")
for real in ("Ismail", "Sinnovate Institute", "+255743"):
    ok(real not in text, "share fixture stays fictional")

# ---- B12: Send to SVT and the link that SVT's button opens ----
import base64
LINK = strip(rd("groups/SvtLink.kt"))
DOOR = strip(rd("groups/GroupInfoLinkActivity.kt"))
def pack(s):
    return base64.urlsafe_b64encode(s.encode("utf-8")).decode().rstrip("=")
sample = share_text("Test Group Arusha", [("Amina Test", "0700000001"), ("Neema Demo", "")])
ok(base64.urlsafe_b64decode(pack(sample) + "=" * (-len(pack(sample)) % 4)).decode("utf-8") == sample, "packed text comes back the same")
ok('BASE = "https://svt-erp.jh.frappe.cloud/svt/support"' in LINK and 'PAGE = "wagnew"' in LINK, "Send to SVT goes to SVT's Add a WhatsApp group only")
ok('"#"' in LINK and "?" not in LINK.split("fun address")[1], "the list travels after #, never in a query")
ok("sendTo(SvtLink::address)" in UI and "Send to SVT" in UI and "Intent.ACTION_VIEW" in UI, "review page has Send to SVT")
ok("intent" not in DOOR.split("onCreate")[1].replace("Intent", "").lower() or "getStringExtra" not in DOOR, "the link door reads nothing from the link")
ok("getStringExtra" not in DOOR and ".data" not in DOOR and "GroupReadActivity.open(this)" in DOOR and "finish()" in DOOR, "the link door only opens the tool")
door = MAN.split('android:name=".GroupInfoLinkActivity"')[1][:700]
ok('android:exported="true"' in door and 'android:scheme="sinnogram"' in door and 'android:host="group-info"' in door and "BROWSABLE" in door, "sinnogram://group-info is declared")

# ---- B16: the bar over WhatsApp, only Group info is read, and the questionnaire ----
BAR = strip(rd("groups/GroupReadBar.kt"))
ok("TYPE_ACCESSIBILITY_OVERLAY" in BAR and "!GroupReadSession.consented || !GroupReadSession.reading" in BAR, "the bar shows only on a consented visit")
ok("svc.whatsAppRoot() == null" in BAR, "the bar stands over WhatsApp only")
for s in ("You chose: ", "✓ Read it", "✕ Not this one", "Check the list", "Stop", "Do not touch the screen"): ok(s in BAR, "the bar says: " + s)
ok(BAR.count("GroupMemberReader.readAll") == 1 and "readAll" in BAR.split("fun read(")[1], "people are read only after the tick")
ok("GroupReadBar.look(this" in A11Y, "the service moves the bar")
ok(READ.index("if (otherScreen(svc, root)) return null") < READ.index("collectNamedRows(root, pkg, rows)"), "the chats list and an open chat are never read")
ok("conversations_row_contact_name" not in READ.split("fun collectNamedRows")[1], "no names from the chats list")
ok('QUESTIONNAIRE + "#g="' in LINK and "Copy the list" in UI and "sendTo(SvtLink::questionnaire)" in UI, "the list goes to the questionnaire, or is copied")
ok("tryRead" not in UI, "no button that cannot see WhatsApp")

# Kotlin check when the compiler is installed
kotlinc = shutil.which("kotlinc")
if kotlinc:
    with tempfile.TemporaryDirectory() as td:
        jar = pathlib.Path(td) / "g.jar"
        srcs = [
            S / "groups/GroupShareFormat.kt",
            S / "groups/GroupReadParse.kt",
            R / "tools/kotlin-checks/GroupShareFormatCheck.kt",
        ]
        r = subprocess.run([kotlinc, *[str(s) for s in srcs], "-include-runtime", "-d", str(jar)],
                           capture_output=True, text=True)
        ok(r.returncode == 0, "kotlinc GroupShareFormatCheck: " + (r.stderr or r.stdout)[-400:])
        if r.returncode == 0:
            j = subprocess.run(["java", "-jar", str(jar)], capture_output=True, text=True)
            ok(j.returncode == 0, "GroupShareFormatCheck: " + (j.stdout + j.stderr)[-400:])
else:
    print("note: kotlinc not installed; Python mirror ran, Kotlin check skipped")

if bad:
    print("\n".join("FAIL: " + b for b in bad))
    sys.exit(1)
print("whatsapp group info in-186 ok")
