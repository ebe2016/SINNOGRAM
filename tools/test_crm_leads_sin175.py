"""
File: tools/test_crm_leads_sin175.py
Purpose: SIN-A01.01–.06 (A089) – checks for the CRM Leads list.
What it does: Mirrors the pure rules of crm/Leads.kt (topic detection in English and Swahili, interest, merge,
              status order, weekly summary) and checks them on real-looking customer messages; then checks the
              wiring: capture only for 1-to-1 chats in WaListenerService, the Leads tab in the Inbox, the follow-up
              is only typed into WhatsApp (never sent), the Sheet copy is off until a link + secret are set, and the
              Apps Script needs the secret.
Created: 2026-12-18 (SIN-A01, A089)
"""
import pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/tz/sinnovate/messenger"
FAILED = 0


def ok(cond, msg):
    global FAILED
    print(("PASS " if cond else "FAIL ") + msg)
    if not cond:
        FAILED += 1


# ---- mirror of crm/Leads.kt ----
LEADS = (SRC / "crm/Leads.kt").read_text()
TOPICS = []
for name, words in re.findall(r'"([^"]+)" to listOf\(([^)]*)\)', LEADS.split("val TOPICS")[1].split("// [m_crm_Leads_P002]")[0]):
    TOPICS.append((name, re.findall(r'"([^"]*)"', words)))


def topics_of(text):
    t = " " + re.sub(r"[^\w\-]+", " ", text.lower()).strip() + " "
    return [n for n, ws in TOPICS if any((" " + w.strip() + (" " if w.endswith(" ") else "")) in t for w in ws)]


def is_interest(text):
    return bool(text.strip()) and bool(topics_of(text))


def weekly(leads, now):
    WEEK = 7 * 86400000
    n = sum(1 for l in leads if now - l["created"] <= WEEK)
    counts = {}
    for l in leads:
        if now - l["last"] <= WEEK:
            for t in l["topics"]:
                counts[t] = counts.get(t, 0) + 1
    top = ", ".join(f"{k} ({v})" for k, v in sorted(counts.items(), key=lambda kv: (-kv[1], kv[0]))[:3])
    head = "1 new lead this week" if n == 1 else f"{n} new leads this week"
    return head + (" · most asked: " + top if top else "")


ok(len(TOPICS) >= 12, f"topic table read from Leads.kt ({len(TOPICS)} topics)")
cases = [
    ("What is the course duration for TRA Tax Returns?", ["Tax returns", "Course"]),
    ("Habari, ada ya kozi ya PAYE ni shilingi ngapi?", ["PAYE", "Fee", "Course"]),
    ("Nataka kujisajili mafunzo ya IDRAS", ["IDRAS", "Registration", "Course"]),
    ("How much is the Excel class?", ["Excel", "Fee", "Course"]),
    ("I want to pay now via M-Pesa", ["Payment"]),
    ("Please help me with VAT filing", ["VAT"]),
    ("Kodi ya zuio inakatwa vipi?", ["Withholding tax"]),
]
for text, want in cases:
    got = topics_of(text)
    ok(all(w in got for w in want), f"topics of {text!r} include {want} (got {got})")
for text in ["Hi", "Habari", "Asante sana", "OK", "📷", "", "Mambo vipi"]:
    ok(not is_interest(text), f"not a lead: {text!r}")
ok(topics_of("payroll") == [], "'pay ' needs a whole word (payroll is not Payment)")

now = 1_800_000_000_000
leads = [
    {"created": now - 86400000, "last": now - 3600000, "topics": ["PAYE", "Fee"]},
    {"created": now - 2 * 86400000, "last": now - 7200000, "topics": ["PAYE", "Course"]},
    {"created": now - 30 * 86400000, "last": now - 40 * 86400000, "topics": ["Excel"]},
]
ok(weekly(leads, now) == "2 new leads this week · most asked: PAYE (2), Course (1), Fee (1)", "weekly summary: " + weekly(leads, now))
ok(weekly([], now) == "0 new leads this week", "weekly summary with no leads")

# ---- Kotlin wiring ----
WL = (SRC / "engine/WaListenerService.kt").read_text()
hook = WL.split("SIN-A01.01")[1][:500] if "SIN-A01.01" in WL else ""
ok("if (!isGroup)" in hook and "Leads.noteIncoming" in hook, "capture runs only for 1-to-1 chats")
ok("items.forEach" in hook, "capture uses the masked items (ID numbers never stored in leads)")
ok("if (group || !LeadSync.capture(ctx)) return false" in LEADS, "Leads.noteIncoming refuses groups and respects the capture switch")
ok('fun nextStatus(s: String): String = when (s) { NEW -> CONTACTED; CONTACTED -> ENROLLED; else -> NEW }' in LEADS, "status order New → Contacted → Enrolled")
ok("if (old.status == LOST) NEW else old.status" in LEADS, "a lost lead that writes again is New again")
ok("KEEP_MAX = 500" in LEADS and "renameTo" in LEADS, "leads file is bounded and written atomically")
ok("No menu" in LEADS and "never invent fees or dates" in LEADS, "follow-up task forbids menus and invented fees/dates")

NAV = (SRC / "ui/NavShell.kt").read_text()
ok("val INBOX_TABS = listOf(TAB_WAITING, TAB_OFFICER, TAB_HANDLED, TAB_LEADS)" in NAV, "Inbox order: Waiting · Officer · Handled · Leads")
FB = (SRC / "overlay/FloatingBubble.kt").read_text()
ok("NavShell.TAB_LEADS -> renderLeads(b, leadsAll)" in FB, "Leads tab renders the Leads list")
fu = FB.split("private fun leadFollowUp")[1].split("private fun leadsSettings")[0]
ok("WaOpen.open(host, number, l.pkg, textOut)" in fu, "follow-up opens WhatsApp with the text typed in")
ok("RemoteInput" not in fu and "sendReply" not in fu and "a11y" not in fu, "follow-up is never sent automatically")
SYNC = (SRC / "crm/LeadSync.kt").read_text()
ok('fun configured(ctx: Context): Boolean = url(ctx).startsWith("https://") && token(ctx).isNotEmpty()' in SYNC
   and "if (!configured(ctx)) return \"not connected\"" in SYNC, "Sheet copy is off until an https link and a secret are set")
ok('optBoolean("capture", true)' in SYNC, "capture is on by default (phone only)")
GS = (ROOT / "tools/apps-script/LeadsSheet.gs").read_text()
ok("body.token !== token" in GS and "if (!token ||" in GS, "Apps Script refuses calls without the right secret")
ok("deleteRow" not in GS, "Apps Script never deletes rows")
for p in [SRC / "crm/Leads.kt", SRC / "crm/LeadSync.kt", ROOT / "tools/apps-script/LeadsSheet.gs"]:
    head = p.read_text()[:2000]
    ok(all(k in head for k in ("File:", "Purpose:", "What it does:", "Created:")) and "SIN-A01" in head, f"header with SIN-A01 in {p.name}")

print("FAILED: %d" % FAILED if FAILED else "all SIN-A01 checks passed")
sys.exit(1 if FAILED else 0)
